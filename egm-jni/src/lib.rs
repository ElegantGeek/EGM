//! EGM JNI 桥（Android / host JVM 共用）。
//!
//! 契约：
//! - 跨边界仅 UTF-8 JSON 字符串 + 不透明 jlong 句柄；无 Kotlin/Java 对象跨边界泄漏。
//! - 导出符号（14）：`Java_com_elegantgeek_egm_EgmNative_{create,registerTool,registerResource,
//!   registerPrompt,notifyResourceUpdated,validateConfig,start,stop,status,destroy,
//!   upsertTool,unregisterTool,setToolEnabled,listTools}`。
//! - 回调在 tokio 工作线程触发；native 线程附着 JVM，Kotlin 异常被捕获为 `Err(String)`，
//!   由 egm-core 映射为原生 MCP `isError = true` 文本结果，不允许 panic/异常跨 FFI 逃逸。
//! - 所有 FFI 入口 `catch_unwind`；句柄表防 double-destroy。

use std::collections::HashMap;
use std::panic::{AssertUnwindSafe, catch_unwind};
use std::sync::{Arc, LazyLock, Mutex};
use std::time::Duration;

use egm_core::{
    CallToolResult, ContentBlock, EgmServerBuilder, PromptRegistration, ResourceRegistration,
    RunningServer, SharedRegistry, ToolHandler, ToolRegistration,
};
use jni::objects::{GlobalRef, JClass, JObject, JString, JValue};
use jni::sys::{jboolean, jlong, jstring};
use jni::{JNIEnv, JavaVM};
use serde_json::{Value, json};

/// 存活句柄集合（防 double-destroy / 野句柄）。
///
/// 表内直接持有 `Arc<Instance>`：查表在锁内 `Arc::clone()`，销毁在锁内
/// `remove` 取出 `Arc` 后于锁外 drop。强计数与存活集合在同一临界区，
/// 消除「裸指针 + 锁外 `increment_strong_count`」的 UAF 窗口。
static LIVE: LazyLock<Mutex<HashMap<jlong, Arc<Instance>>>> =
    LazyLock::new(|| Mutex::new(HashMap::new()));

struct InstanceInner {
    vm: JavaVM,
    callback: jni::objects::GlobalRef,
    builder: Option<EgmServerBuilder>,
    runtime: Option<Arc<tokio::runtime::Runtime>>,
    running: Option<RunningServer>,
    /// 仅运行中才存在：启动后从 [`EgmServer`](egm_core::EgmServer) 克隆的注册表句柄，
    /// 用于运行期资源更新通知与动态工具管理（0.13.0）。
    registry: Option<Arc<SharedRegistry>>,
    join: Option<tokio::task::JoinHandle<()>>,
    registered: Vec<String>,
    destroyed: bool,
}

struct Instance {
    inner: Mutex<InstanceInner>,
}

// ---------------------------------------------------------------------------
// 句柄表
// ---------------------------------------------------------------------------

fn inst_from_handle(handle: jlong) -> Result<Arc<Instance>, String> {
    if handle == 0 {
        return Err("invalid handle 0".to_string());
    }
    let live = LIVE
        .lock()
        .map_err(|_| "live-set lock poisoned".to_string())?;
    live.get(&handle)
        .cloned()
        .ok_or_else(|| "unknown handle".to_string())
}

// ---------------------------------------------------------------------------
// Kotlin 回调
// ---------------------------------------------------------------------------

fn describe_throwable(env: &mut JNIEnv, thrown: &JObject) -> String {
    // Throwable.toString() = "类名: 消息"；getMessage 可能为 null（如 NPE），故优先取 toString。
    env.call_method(thrown, "toString", "()Ljava/lang/String;", &[])
        .ok()
        .and_then(|v| v.l().ok())
        .and_then(|o| env.get_string(&JString::from(o)).ok().map(String::from))
        .unwrap_or_else(|| "kotlin tool exception".to_string())
}

/// 调用挂起的 Java 异常并清除，返回描述串。
///
/// 顺序约束（CheckJNI 下强制）：拿到 pending 异常后，**先 `exception_clear()` 再调用任何 JNI 方法**
/// （`describe_throwable` 内部 `call_method`/`GetObjectClass`）。带 pending exception 调 JNI 在
/// Android debuggable（CheckJNI 开启）下直接 abort 杀进程。`exception_describe()` 为诊断打印，
/// 允许在 clear 之前调用。
fn take_pending_exception(env: &mut JNIEnv) -> Option<String> {
    let thrown = match env.exception_occurred() {
        Ok(t) => t,
        Err(_) => return None,
    };
    if thrown.is_null() {
        return None; // 无挂起异常（exception_occurred 返回 null 引用）
    }
    // 先把异常栈打到 JVM stderr（测试证据），这是 clear 之前唯一允许的 JNI 调用。
    let _ = env.exception_describe();
    // 清除 pending 异常，之后再对 thrown 引用做 toString/getMessage。
    let _ = env.exception_clear();
    let msg = describe_throwable(env, &thrown.into());
    Some(msg)
}

/// 解析 Kotlin 返回载荷：合法 JSON 直接返回；空串 → Null；非 JSON 文本包装为 `{"text": ...}`。
fn parse_payload(s: &str) -> Result<Value, String> {
    let t = s.trim();
    if t.is_empty() {
        return Ok(Value::Null);
    }
    match serde_json::from_str::<Value>(t) {
        Ok(v) => Ok(v),
        Err(_) => Ok(json!({ "text": t })),
    }
}

/// 把 Kotlin 返回的 JSON 载荷映射为原生 MCP `CallToolResult`：
/// - 对象 → structured content；
/// - 字符串 → 文本块；
/// - 数组 / 数字 / 布尔 → 文本块（JSON 文本）；
/// - null → 空内容。
fn to_call_tool_result(value: Value) -> CallToolResult {
    match value {
        Value::String(s) => CallToolResult::success(vec![ContentBlock::text(s)]),
        Value::Object(_) => CallToolResult::structured(value),
        Value::Array(_) | Value::Number(_) | Value::Bool(_) => {
            CallToolResult::success(vec![ContentBlock::text(value.to_string())])
        }
        Value::Null => CallToolResult::success(vec![]),
    }
}

fn call_kotlin(inst: &Arc<Instance>, name: &str, args: &Value) -> Result<Value, String> {
    // 取裸 VM 指针后立即释放锁；from_raw 重建 JavaVM，避免锁守护与 JNIEnv 生命周期互锁。
    let vm_ptr = {
        let g = inst.inner.lock().map_err(|_| "lock poisoned".to_string())?;
        g.vm.get_java_vm_pointer()
    };
    let java_vm = unsafe { JavaVM::from_raw(vm_ptr) }.map_err(|e| format!("jni vm: {e}"))?;
    // daemon 附着：线程退出自动 detach；返回的 JNIEnv 仅在本作用域内使用。
    let mut env = java_vm
        .attach_current_thread_as_daemon()
        .map_err(|e| format!("jni attach: {e}"))?;
    let callback = inst
        .inner
        .lock()
        .map_err(|_| "lock poisoned".to_string())?
        .callback
        .clone();

    let args_str = serde_json::to_string(args).map_err(|e| e.to_string())?;

    // 入参 `JString`、返回对象/字符串均为 local ref；包一层本地帧，
    // 帧退出时由 JVM 统一释放，避免常驻 daemon 线程上引用表单调增长。
    let inner: Result<Value, String> = env
        .with_local_frame(
            8,
            |env: &mut JNIEnv| -> Result<Result<Value, String>, jni::errors::Error> {
                let name_j = env.new_string(name)?;
                let args_j = env.new_string(args_str.as_str())?;
                let call = env.call_method(
                    &*callback,
                    "onToolCall",
                    "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;",
                    &[
                        JValue::Object(&JObject::from(name_j)),
                        JValue::Object(&JObject::from(args_j)),
                    ],
                );
                let ret = match call {
                    Ok(r) => r,
                    Err(e) => {
                        let pend = take_pending_exception(env);
                        return Ok(Err(format!("jni call_method 失败: {e}; pending={pend:?}")));
                    }
                };
                if let Some(msg) = take_pending_exception(env) {
                    return Ok(Err(msg));
                }
                let ret_obj = ret.l()?;
                if ret_obj.is_null() {
                    return Ok(Ok(Value::Null));
                }
                let ret_str: String = String::from(env.get_string(&JString::from(ret_obj))?);
                Ok(parse_payload(&ret_str))
            },
        )
        .map_err(|e| e.to_string())?;
    inner
}

/// 动态工具的 Kotlin `EgmToolHandler.call(argumentsJson)` 回调（独立 GlobalRef，不按名字查表）。
fn call_dynamic_handler(
    inst: &Arc<Instance>,
    handler: &GlobalRef,
    args: &Value,
) -> Result<Value, String> {
    let vm_ptr = {
        let g = inst.inner.lock().map_err(|_| "lock poisoned".to_string())?;
        g.vm.get_java_vm_pointer()
    };
    let java_vm = unsafe { JavaVM::from_raw(vm_ptr) }.map_err(|e| format!("jni vm: {e}"))?;
    let mut env = java_vm
        .attach_current_thread_as_daemon()
        .map_err(|e| format!("jni attach: {e}"))?;
    let args_str = serde_json::to_string(args).map_err(|e| e.to_string())?;
    let inner: Result<Value, String> = env
        .with_local_frame(
            8,
            |env: &mut JNIEnv| -> Result<Result<Value, String>, jni::errors::Error> {
                let args_j = env.new_string(args_str.as_str())?;
                let call = env.call_method(
                    handler.as_obj(),
                    "call",
                    "(Ljava/lang/String;)Ljava/lang/String;",
                    &[JValue::Object(&JObject::from(args_j))],
                );
                let ret = match call {
                    Ok(r) => r,
                    Err(e) => {
                        let pend = take_pending_exception(env);
                        return Ok(Err(format!("jni call_method 失败: {e}; pending={pend:?}")));
                    }
                };
                if let Some(msg) = take_pending_exception(env) {
                    return Ok(Err(msg));
                }
                let ret_obj = ret.l()?;
                if ret_obj.is_null() {
                    return Ok(Ok(Value::Null));
                }
                let ret_str: String = String::from(env.get_string(&JString::from(ret_obj))?);
                Ok(parse_payload(&ret_str))
            },
        )
        .map_err(|e| e.to_string())?;
    inner
}

/// 取运行中注册表（未启动/空地址停止态/已销毁均报错；调用方必须在释放 Instance 锁后使用）。
fn running_registry(inst: &Arc<Instance>) -> Result<Arc<SharedRegistry>, String> {
    let g = inst.inner.lock().map_err(|_| "lock poisoned".to_string())?;
    if g.destroyed {
        return Err("instance destroyed".to_string());
    }
    if g.running.is_none() {
        return Err(
            "instance not running; dynamic tool operations require a started server".to_string(),
        );
    }
    g.registry
        .clone()
        .ok_or_else(|| "instance not running; registry unavailable".to_string())
}

/// 运行期插入或替换工具：解析 descriptor JSON 并构造独立 GlobalRef 动态 handler。
fn upsert_tool_impl(
    env: &mut JNIEnv,
    handle: jlong,
    descriptor: JString,
    handler_obj: JObject,
) -> Result<(), String> {
    let inst = inst_from_handle(handle)?;
    let desc_str: String = String::from(env.get_string(&descriptor).map_err(|e| e.to_string())?);
    let desc: Value =
        serde_json::from_str(&desc_str).map_err(|e| format!("descriptor json: {e}"))?;
    let ToolDescriptor {
        name,
        title,
        description,
        input_schema,
        output_schema,
        annotations,
        meta,
    } = parse_tool_descriptor(&desc)?;
    // 先确认运行态，避免未启动时创建不必要的 GlobalRef。
    let registry = running_registry(&inst)?;
    let handler_ref = env
        .new_global_ref(&handler_obj)
        .map_err(|e| e.to_string())?;
    let weak = Arc::downgrade(&inst);
    let handler: ToolHandler = Arc::new(move |args: Value| {
        let weak = weak.clone();
        let h = handler_ref.clone();
        Box::pin(async move {
            let Some(i) = weak.upgrade() else {
                return Err("instance destroyed".to_string());
            };
            call_dynamic_handler(&i, &h, &args).map(to_call_tool_result)
        })
    });
    let reg = ToolRegistration {
        name,
        title,
        description,
        input_schema,
        output_schema,
        annotations,
        meta,
        handler,
        context_handler: None,
    };
    registry.upsert_tool(reg).map_err(|e| e.to_string())?;
    Ok(())
}

fn unregister_tool_impl(inst: &Arc<Instance>, name: String) -> Result<bool, String> {
    let registry = running_registry(inst)?;
    Ok(registry.unregister_tool(&name))
}

fn set_tool_enabled_impl(
    inst: &Arc<Instance>,
    name: String,
    enabled: bool,
) -> Result<bool, String> {
    let registry = running_registry(inst)?;
    Ok(registry.set_tool_enabled(&name, enabled))
}

fn list_tools_impl(inst: &Arc<Instance>) -> Result<String, String> {
    let registry = running_registry(inst)?;
    serde_json::to_string(&registry.list_tools()).map_err(|e| e.to_string())
}

// ---------------------------------------------------------------------------
// 实例生命周期
// ---------------------------------------------------------------------------

fn create_impl(
    env: &mut JNIEnv,
    config: JString,
    callback: JObject,
) -> Result<Arc<Instance>, String> {
    let config_str: String = String::from(env.get_string(&config).map_err(|e| e.to_string())?);
    // 先校验 JSON 合法（具体语义由 egm-core from_config_json 解析）。
    serde_json::from_str::<Value>(&config_str).map_err(|e| format!("config json: {e}"))?;
    let vm = env.get_java_vm().map_err(|e| e.to_string())?;
    // 先构造 builder 成功再取 GlobalRef：配置非法时提前返回，不留下无人释放的全局引用。
    let builder = EgmServerBuilder::from_config_json(&config_str).map_err(|e| e.to_string())?;
    let cb = env.new_global_ref(&callback).map_err(|e| e.to_string())?;

    let inst = Arc::new(Instance {
        inner: Mutex::new(InstanceInner {
            vm,
            callback: cb,
            builder: Some(builder),
            runtime: None,
            running: None,
            registry: None,
            join: None,
            registered: Vec::new(),
            destroyed: false,
        }),
    });
    Ok(inst)
}

struct ToolDescriptor {
    name: String,
    title: Option<String>,
    description: String,
    input_schema: Value,
    output_schema: Option<Value>,
    annotations: Option<Value>,
    meta: Option<Value>,
}

fn parse_tool_descriptor(desc: &Value) -> Result<ToolDescriptor, String> {
    let name = desc
        .get("name")
        .and_then(Value::as_str)
        .ok_or("descriptor missing name")?
        .to_string();
    let title = desc
        .get("title")
        .and_then(Value::as_str)
        .filter(|s| !s.is_empty())
        .map(str::to_string);
    let description = desc
        .get("description")
        .and_then(Value::as_str)
        .unwrap_or_default()
        .to_string();
    let input_schema = desc
        .get("inputSchema")
        .cloned()
        .unwrap_or_else(|| json!({ "type": "object" }));
    let output_schema = desc.get("outputSchema").filter(|v| !v.is_null()).cloned();
    let annotations = desc.get("annotations").filter(|v| !v.is_null()).cloned();
    let meta = desc.get("meta").filter(|v| !v.is_null()).cloned();
    Ok(ToolDescriptor {
        name,
        title,
        description,
        input_schema,
        output_schema,
        annotations,
        meta,
    })
}

fn opt_str(desc: &Value, key: &str) -> Option<String> {
    desc.get(key)
        .and_then(Value::as_str)
        .filter(|s| !s.is_empty())
        .map(str::to_string)
}

/// 解析资源登记描述符：`{uri,name,title?,description?,mimeType?,content}`。
fn parse_resource_descriptor(desc: &Value) -> Result<ResourceRegistration, String> {
    let uri = desc
        .get("uri")
        .and_then(Value::as_str)
        .filter(|s| !s.is_empty())
        .ok_or("resource descriptor missing uri")?
        .to_string();
    let name = opt_str(desc, "name").unwrap_or_else(|| uri.clone());
    let title = opt_str(desc, "title");
    let description = opt_str(desc, "description");
    let mime_type = opt_str(desc, "mimeType");
    let content = desc
        .get("content")
        .and_then(Value::as_str)
        .unwrap_or_default()
        .to_string();
    Ok(ResourceRegistration {
        uri,
        name,
        title,
        description,
        mime_type,
        content,
    })
}

/// 解析提示登记描述符：`{name,title?,description?,arguments:[{...}],messages:[{role,text}]}`。
fn parse_prompt_descriptor(desc: &Value) -> Result<PromptRegistration, String> {
    let name = desc
        .get("name")
        .and_then(Value::as_str)
        .filter(|s| !s.is_empty())
        .ok_or("prompt descriptor missing name")?
        .to_string();
    let title = opt_str(desc, "title");
    let description = opt_str(desc, "description");
    let arguments = desc
        .get("arguments")
        .and_then(Value::as_array)
        .cloned()
        .unwrap_or_default();
    let messages = desc
        .get("messages")
        .and_then(Value::as_array)
        .map(|arr| {
            arr.iter()
                .filter_map(|m| {
                    let role = m
                        .get("role")
                        .and_then(Value::as_str)
                        .unwrap_or("user")
                        .to_string();
                    let text = m.get("text").and_then(Value::as_str)?.to_string();
                    Some((role, text))
                })
                .collect()
        })
        .unwrap_or_default();
    Ok(PromptRegistration {
        name,
        title,
        description,
        arguments,
        messages,
    })
}

fn register_tool_impl(env: &mut JNIEnv, handle: jlong, descriptor: JString) -> Result<(), String> {
    let inst = inst_from_handle(handle)?;
    let desc_str: String = String::from(env.get_string(&descriptor).map_err(|e| e.to_string())?);
    let desc: Value =
        serde_json::from_str(&desc_str).map_err(|e| format!("descriptor json: {e}"))?;
    let ToolDescriptor {
        name,
        title,
        description,
        input_schema,
        output_schema,
        annotations,
        meta,
    } = parse_tool_descriptor(&desc)?;

    let weak = Arc::downgrade(&inst);
    let name_h = name.clone();
    let handler: ToolHandler = Arc::new(move |args: Value| {
        let weak = weak.clone();
        let n = name_h.clone();
        Box::pin(async move {
            let Some(i) = weak.upgrade() else {
                return Err("instance destroyed".to_string());
            };
            call_kotlin(&i, &n, &args).map(to_call_tool_result)
        })
    });

    let reg = ToolRegistration {
        name,
        title,
        description,
        input_schema,
        output_schema,
        annotations,
        meta,
        context_handler: None,
        handler,
    };

    let mut g = inst.inner.lock().map_err(|_| "lock poisoned".to_string())?;
    let tool_name = reg.name.clone();
    let builder = g.builder.as_mut().ok_or("instance already started")?;
    builder.register_tool(reg).map_err(|e| e.to_string())?;
    // 登记成功后才写入状态列表，失败不留下幽灵名称。
    g.registered.push(tool_name);
    Ok(())
}

/// 登记一个静态资源（须在 `start` 前调用，作用于装配器）。
fn register_resource_impl(
    env: &mut JNIEnv,
    handle: jlong,
    descriptor: JString,
) -> Result<(), String> {
    let inst = inst_from_handle(handle)?;
    let desc_str: String = String::from(env.get_string(&descriptor).map_err(|e| e.to_string())?);
    let desc: Value =
        serde_json::from_str(&desc_str).map_err(|e| format!("descriptor json: {e}"))?;
    let reg = parse_resource_descriptor(&desc)?;
    let mut g = inst.inner.lock().map_err(|_| "lock poisoned".to_string())?;
    let builder = g.builder.as_mut().ok_or("instance already started")?;
    builder.register_resource(reg);
    Ok(())
}

/// 登记一个静态提示（须在 `start` 前调用，作用于装配器）。
fn register_prompt_impl(
    env: &mut JNIEnv,
    handle: jlong,
    descriptor: JString,
) -> Result<(), String> {
    let inst = inst_from_handle(handle)?;
    let desc_str: String = String::from(env.get_string(&descriptor).map_err(|e| e.to_string())?);
    let desc: Value =
        serde_json::from_str(&desc_str).map_err(|e| format!("descriptor json: {e}"))?;
    let reg = parse_prompt_descriptor(&desc)?;
    let mut g = inst.inner.lock().map_err(|_| "lock poisoned".to_string())?;
    let builder = g.builder.as_mut().ok_or("instance already started")?;
    builder.register_prompt(reg);
    Ok(())
}

/// 运行期广播某资源已更新（`notifications/resources/updated`）；未启动时返回错误。
fn notify_resource_updated_impl(inst: &Arc<Instance>, uri: String) -> Result<(), String> {
    if uri.is_empty() {
        return Err("resource uri must not be empty".to_string());
    }
    let registry = inst
        .inner
        .lock()
        .map_err(|_| "lock poisoned".to_string())?
        .registry
        .clone()
        .ok_or("instance not started; resource update notification requires a running server")?;
    registry.notify_resource_updated(uri);
    Ok(())
}

/// 唯一配置校验入口（Rust schema + validate）：解析并校验 JSON，返回规范化摘要。
fn validate_config_impl(config_json: &str) -> Result<String, String> {
    egm_core::config::validate_config_summary(config_json)
        .map(|v| v.to_string())
        .map_err(|e| e.to_string())
}

fn start_impl(inst: &Arc<Instance>) -> Result<(), String> {
    let (server, builder_backup, registry) = {
        let mut g = inst.inner.lock().map_err(|_| "lock poisoned".to_string())?;
        if g.destroyed {
            return Err("instance destroyed".to_string());
        }
        if g.running.is_some() {
            return Ok(());
        }
        let builder = g.builder.take().ok_or("builder already consumed")?;
        let backup = builder.clone();
        let server = builder.build();
        // 注册表 Arc 共享：装配后克隆一份留在句柄内，供运行期资源更新通知使用。
        let registry = server.registry().clone();
        (server, backup, registry)
    };

    let runtime = match tokio::runtime::Builder::new_multi_thread()
        .enable_all()
        .thread_name("egm-jni-worker")
        .build()
    {
        Ok(rt) => Arc::new(rt),
        Err(e) => {
            if let Ok(mut g) = inst.inner.lock() {
                if !g.destroyed && g.builder.is_none() {
                    g.builder = Some(builder_backup);
                }
            }
            return Err(e.to_string());
        }
    };

    let running_slot = Arc::new(Mutex::new(None::<RunningServer>));
    let err_slot = Arc::new(Mutex::new(None::<String>));
    let join = {
        let slot = running_slot.clone();
        let err = err_slot.clone();
        runtime.spawn(async move {
            match server.start_http().await {
                Ok(r) => *slot.lock().unwrap() = Some(r),
                Err(e) => *err.lock().unwrap() = Some(e.to_string()),
            }
        })
    };
    {
        let mut g = inst.inner.lock().map_err(|_| "lock poisoned".to_string())?;
        if g.destroyed {
            drop(g);
            join.abort();
            let _ = runtime.block_on(join);
            return Err("instance destroyed".to_string());
        }
        g.runtime = Some(runtime.clone());
        g.join = Some(join);
    }

    // 轮询等待监听就绪（上限 ~5s）。
    let mut failure: Option<String> = None;
    let mut ready = false;
    for _ in 0..250 {
        if let Some(e) = err_slot
            .lock()
            .map_err(|_| "lock poisoned".to_string())?
            .clone()
        {
            failure = Some(e);
            break;
        }
        if running_slot
            .lock()
            .map_err(|_| "lock poisoned".to_string())?
            .is_some()
        {
            ready = true;
            break;
        }
        std::thread::sleep(Duration::from_millis(20));
    }
    if failure.is_none() && !ready {
        failure = Some("server did not become ready in time".to_string());
    }

    if failure.is_none() {
        let mut g = inst.inner.lock().map_err(|_| "lock poisoned".to_string())?;
        if g.destroyed {
            failure = Some("instance destroyed".to_string());
        } else {
            let running = running_slot
                .lock()
                .map_err(|_| "lock poisoned".to_string())?
                .take();
            if let Some(mut running) = running {
                let active = running
                    .status_json()
                    .get("running")
                    .and_then(Value::as_bool)
                    .unwrap_or(false);
                if active {
                    g.running = Some(running);
                    g.registry = Some(registry.clone());
                    return Ok(());
                }
                // 空 bindAddresses：不监听、保持停止；不保留 running/registry（JNI stopped 态一致）。
                drop(g);
                let (rt_opt, join_opt) = {
                    let mut g = inst.inner.lock().map_err(|_| "lock poisoned".to_string())?;
                    let rt = g.runtime.take();
                    let j = g.join.take();
                    if !g.destroyed && g.builder.is_none() {
                        g.builder = Some(builder_backup);
                    }
                    (rt, j)
                };
                if let Some(j) = join_opt {
                    if let Some(rt) = &rt_opt {
                        let _ = rt.block_on(j);
                    }
                }
                if let Some(rt) = &rt_opt {
                    let _ = rt.block_on(async { running.shutdown().await });
                }
                drop(rt_opt);
                drop(runtime);
                return Ok(());
            }
            failure = Some("server did not become ready in time".to_string());
        }
    }

    if let Some(err) = failure {
        let (rt_opt, join_opt) = {
            let mut g = inst.inner.lock().map_err(|_| "lock poisoned".to_string())?;
            let rt = g.runtime.take();
            let j = g.join.take();
            if !g.destroyed && g.builder.is_none() {
                g.builder = Some(builder_backup);
            }
            (rt, j)
        };
        if let Some(j) = join_opt {
            j.abort();
            if let Some(rt) = rt_opt.as_ref() {
                let _ = rt.block_on(j);
            }
        }
        if let Some(mut late) = running_slot.lock().ok().and_then(|mut s| s.take()) {
            let rt = rt_opt.as_ref().unwrap_or(&runtime);
            let _ = rt.block_on(async { late.shutdown().await });
        }
        drop(rt_opt);
        drop(runtime);
        return Err(err);
    }
    Ok(())
}

fn stop_impl(inst: &Arc<Instance>) -> Result<(), String> {
    let (runtime, running, join) = {
        let mut g = inst.inner.lock().map_err(|_| "lock poisoned".to_string())?;
        // 停止后清空 registry 句柄：避免 stop 后仍能“成功”触发资源更新通知却无人接收。
        g.registry = None;
        (g.runtime.take(), g.running.take(), g.join.take())
    };
    if let Some(mut running) = running {
        if let Some(rt) = &runtime {
            rt.block_on(async { running.shutdown().await });
        }
    }
    if let Some(join) = join {
        if let Some(rt) = &runtime {
            let _ = rt.block_on(join);
        }
    }
    Ok(())
}

fn status_impl(inst: &Arc<Instance>) -> Result<String, String> {
    let g = inst.inner.lock().map_err(|_| "lock poisoned".to_string())?;
    let v = match &g.running {
        Some(r) => r.status_json(),
        None => json!({ "status": "stopped", "running": false, "registered": g.registered }),
    };
    serde_json::to_string(&v).map_err(|e| e.to_string())
}

fn destroy_impl(inst: &Arc<Instance>) -> Result<(), String> {
    {
        let mut g = inst.inner.lock().map_err(|_| "lock poisoned".to_string())?;
        if g.destroyed {
            return Ok(());
        }
        g.destroyed = true;
    }
    stop_impl(inst)
}

fn throw_new(env: &mut JNIEnv, msg: &str) {
    let _ = env.throw_new("java/lang/RuntimeException", msg);
}

// ---------------------------------------------------------------------------
// JNI 导出符号
// ---------------------------------------------------------------------------

/// 创建一个 EGM 服务器实例，返回不透明句柄；失败返回 `0` 并抛 Java 异常。
///
/// # Safety
/// `env` 必须是当前线程有效的 `JNIEnv`；`config`、`callback` 必须是当前帧内
/// 有效的局部引用。返回的非零句柄在 `destroy` 之前必须保持存活，调用方不得
/// 自行释放其指针。
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_com_elegantgeek_egm_EgmNative_create(
    mut env: JNIEnv,
    _class: JClass,
    config: JString,
    callback: JObject,
) -> jlong {
    let outcome = catch_unwind(AssertUnwindSafe(|| {
        match create_impl(&mut env, config, callback) {
            Ok(inst) => {
                let handle = Arc::as_ptr(&inst) as jlong;
                match LIVE.lock() {
                    Ok(mut live) => {
                        live.insert(handle, inst);
                        handle
                    }
                    Err(_) => {
                        // 锁中毒时绝不能返回未登记句柄（调用方无法 destroy，GlobalRef 泄漏）。
                        drop(inst);
                        throw_new(&mut env, "live-set lock poisoned");
                        0
                    }
                }
            }
            Err(e) => {
                throw_new(&mut env, &e);
                0
            }
        }
    }));
    outcome.unwrap_or(0)
}

/// 向指定实例登记一个工具描述符（JSON 字符串）。
///
/// # Safety
/// `env` 必须有效；`handle` 必须是 `create` 返回且尚未 `destroy` 的存活句柄；
/// `descriptor` 为当前帧内有效局部引用。
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_com_elegantgeek_egm_EgmNative_registerTool(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
    descriptor: JString,
) {
    let _ = catch_unwind(AssertUnwindSafe(|| {
        if let Err(e) = register_tool_impl(&mut env, handle, descriptor) {
            throw_new(&mut env, &e);
        }
    }));
}

/// 向指定实例登记一个静态资源描述符（JSON 字符串）；须在 `start` 之前调用。
///
/// # Safety
/// `env` 必须有效；`handle` 必须是 `create` 返回且尚未 `destroy` 的存活句柄；
/// `descriptor` 为当前帧内有效局部引用。
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_com_elegantgeek_egm_EgmNative_registerResource(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
    descriptor: JString,
) {
    let _ = catch_unwind(AssertUnwindSafe(|| {
        if let Err(e) = register_resource_impl(&mut env, handle, descriptor) {
            throw_new(&mut env, &e);
        }
    }));
}

/// 向指定实例登记一个静态提示描述符（JSON 字符串）；须在 `start` 之前调用。
///
/// # Safety
/// `env` 必须有效；`handle` 必须是 `create` 返回且尚未 `destroy` 的存活句柄；
/// `descriptor` 为当前帧内有效局部引用。
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_com_elegantgeek_egm_EgmNative_registerPrompt(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
    descriptor: JString,
) {
    let _ = catch_unwind(AssertUnwindSafe(|| {
        if let Err(e) = register_prompt_impl(&mut env, handle, descriptor) {
            throw_new(&mut env, &e);
        }
    }));
}

/// 运行期广播某资源已更新；未启动时抛 Java 异常。
///
/// # Safety
/// `env` 必须有效；`handle` 必须是存活的有效句柄；`uri` 为当前帧内有效局部引用。
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_com_elegantgeek_egm_EgmNative_notifyResourceUpdated(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
    uri: JString,
) {
    let _ = catch_unwind(AssertUnwindSafe(|| {
        let uri_str: String = match env.get_string(&uri) {
            Ok(s) => String::from(s),
            Err(e) => {
                throw_new(&mut env, &format!("jni uri: {e}"));
                return;
            }
        };
        if let Err(e) = inst_from_handle(handle)
            .map_err(|e| e.to_string())
            .and_then(|i| notify_resource_updated_impl(&i, uri_str))
        {
            throw_new(&mut env, &e);
        }
    }));
}

/// 校验 JSON 配置（Rust schema + validate 唯一真源）；非法抛 Java 异常，合法返回规范化摘要 JSON。
///
/// # Safety
/// `env` 必须有效；`config_json` 必须是有效 JNI 字符串。
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_com_elegantgeek_egm_EgmNative_validateConfig(
    mut env: JNIEnv,
    _class: JClass,
    config_json: JString,
) -> jstring {
    let out = catch_unwind(AssertUnwindSafe(|| -> Result<String, String> {
        let raw: String = env
            .get_string(&config_json)
            .map_err(|e| format!("jni configJson: {e}"))?
            .into();
        validate_config_impl(&raw)
    }));
    match out {
        Ok(Ok(ok)) => env
            .new_string(ok)
            .map(|s| s.into_raw())
            .unwrap_or(std::ptr::null_mut()),
        Ok(Err(e)) => {
            throw_new(&mut env, &e);
            std::ptr::null_mut()
        }
        Err(_) => {
            throw_new(&mut env, "validateConfig panicked");
            std::ptr::null_mut()
        }
    }
}

/// 运行期插入或替换动态工具；未启动/句柄非法抛 Java 异常。
///
/// # Safety
/// `env` 必须有效；`handle` 必须是存活句柄且服务器处于运行态；`descriptor` 与 `handler`
/// 为当前帧内有效局部引用。
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_com_elegantgeek_egm_EgmNative_upsertTool(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
    descriptor: JString,
    handler: JObject,
) {
    let _ = catch_unwind(AssertUnwindSafe(|| {
        if let Err(e) = upsert_tool_impl(&mut env, handle, descriptor, handler) {
            throw_new(&mut env, &e);
        }
    }));
}

/// 运行期卸载工具；true=已移除，false=不存在；未启动/句柄非法抛 Java 异常。
///
/// # Safety
/// `env` 必须有效；`handle` 必须是存活句柄且服务器处于运行态；`name` 为当前帧内有效局部引用。
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_com_elegantgeek_egm_EgmNative_unregisterTool(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
    name: JString,
) -> jboolean {
    let outcome = catch_unwind(AssertUnwindSafe(|| -> Result<bool, String> {
        let inst = inst_from_handle(handle)?;
        let name_str: String = String::from(env.get_string(&name).map_err(|e| e.to_string())?);
        unregister_tool_impl(&inst, name_str)
    }));
    match outcome {
        Ok(Ok(v)) => jboolean::from(v),
        Ok(Err(e)) => {
            throw_new(&mut env, &e);
            jboolean::from(false)
        }
        Err(_) => {
            throw_new(&mut env, "unregisterTool panicked");
            jboolean::from(false)
        }
    }
}

/// 运行期设置工具启用状态；true=工具存在且已设置，false=不存在；未启动抛 Java 异常。
///
/// # Safety
/// `env` 必须有效；`handle` 必须是存活句柄且服务器处于运行态；`name` 为当前帧内有效局部引用。
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_com_elegantgeek_egm_EgmNative_setToolEnabled(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
    name: JString,
    enabled: jboolean,
) -> jboolean {
    let outcome = catch_unwind(AssertUnwindSafe(|| -> Result<bool, String> {
        let inst = inst_from_handle(handle)?;
        let name_str: String = String::from(env.get_string(&name).map_err(|e| e.to_string())?);
        set_tool_enabled_impl(&inst, name_str, enabled != 0)
    }));
    match outcome {
        Ok(Ok(v)) => jboolean::from(v),
        Ok(Err(e)) => {
            throw_new(&mut env, &e);
            jboolean::from(false)
        }
        Err(_) => {
            throw_new(&mut env, "setToolEnabled panicked");
            jboolean::from(false)
        }
    }
}

/// 返回运行中注册表全部工具（含禁用项，`ToolInfo` JSON 数组，snake_case，按 name 排序）。
///
/// # Safety
/// `env` 必须有效；`handle` 必须是存活句柄且服务器处于运行态。
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_com_elegantgeek_egm_EgmNative_listTools(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
) -> jstring {
    let outcome = catch_unwind(AssertUnwindSafe(|| -> Result<String, String> {
        let inst = inst_from_handle(handle)?;
        list_tools_impl(&inst)
    }));
    match outcome {
        Ok(Ok(json)) => env
            .new_string(json)
            .map(|s| s.into_raw())
            .unwrap_or(std::ptr::null_mut()),
        Ok(Err(e)) => {
            throw_new(&mut env, &e);
            std::ptr::null_mut()
        }
        Err(_) => {
            throw_new(&mut env, "listTools panicked");
            std::ptr::null_mut()
        }
    }
}

/// 启动指定实例的 HTTP 服务；失败抛 Java 异常。
///
/// # Safety
/// `env` 必须有效；`handle` 必须是存活的有效句柄。
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_com_elegantgeek_egm_EgmNative_start(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    let _ = catch_unwind(AssertUnwindSafe(|| match inst_from_handle(handle) {
        Ok(inst) => {
            if let Err(e) = start_impl(&inst) {
                throw_new(&mut env, &e);
            }
        }
        Err(e) => throw_new(&mut env, &e),
    }));
}

/// 停止指定实例在途的服务与运行时。
///
/// # Safety
/// `env` 必须有效；`handle` 必须是存活的有效句柄。
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_com_elegantgeek_egm_EgmNative_stop(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    let _ = catch_unwind(AssertUnwindSafe(|| {
        if let Ok(inst) = inst_from_handle(handle) {
            if let Err(e) = stop_impl(&inst) {
                throw_new(&mut env, &e);
            }
        }
    }));
}

/// 返回指定实例的状态 JSON（`jstring`）；句柄无效时返回错误 JSON。
///
/// # Safety
/// `env` 必须有效；`handle` 必须是存活的有效句柄。返回字符串为新分配的
/// 局部引用，由 JVM 在当前帧结束时回收。
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_com_elegantgeek_egm_EgmNative_status(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
) -> jstring {
    let out = catch_unwind(AssertUnwindSafe(|| -> String {
        match inst_from_handle(handle).and_then(|i| status_impl(&i)) {
            Ok(s) => s,
            Err(e) => json!({ "running": false, "error": e }).to_string(),
        }
    }))
    .unwrap_or_else(|_| "{\"running\":false}".to_string());
    env.new_string(out)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

/// 销毁指定实例，释放其 `Arc` 与回调全局引用；幂等，重复调用安全。
///
/// # Safety
/// `env` 必须有效；`handle` 可为 `0` 或野句柄（被忽略）。销毁成功后该句柄
/// 不得再传入任何其它导出函数。
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_com_elegantgeek_egm_EgmNative_destroy(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    let _ = catch_unwind(AssertUnwindSafe(|| {
        if handle == 0 {
            return;
        }
        let owned = {
            let mut live = match LIVE.lock() {
                Ok(l) => l,
                Err(_) => return,
            };
            live.remove(&handle)
        };
        // 已销毁/野句柄：`remove` 返回 None，幂等返回。
        let Some(inst) = owned else { return };
        if let Err(e) = destroy_impl(&inst) {
            throw_new(&mut env, &e);
        }
        // `inst` 在此 drop，释放最后一个 Arc 与 GlobalRef；
        // 实例已从存活表移除，不再有并发查表能拿到它。
    }));
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::json;

    #[test]
    fn parse_payload_maps_valid_json_null_and_plain_text() {
        assert_eq!(parse_payload("").unwrap(), Value::Null);
        assert_eq!(parse_payload("null").unwrap(), Value::Null);
        assert_eq!(parse_payload(r#"{"a":1}"#).unwrap(), json!({"a": 1}));
        assert_eq!(
            parse_payload("plain text").unwrap(),
            json!({"text": "plain text"})
        );
    }

    #[test]
    fn kotlin_payload_to_call_tool_result_contract() {
        let structured = to_call_tool_result(parse_payload(r#"{"a":1}"#).unwrap());
        let sj = serde_json::to_value(&structured).unwrap();
        assert_eq!(sj["structuredContent"]["a"], 1);

        let text_obj = to_call_tool_result(parse_payload("hello").unwrap());
        let tj = serde_json::to_value(&text_obj).unwrap();
        assert_eq!(tj["structuredContent"]["text"], "hello");

        let text = to_call_tool_result(Value::String("hello".into()));
        let tj = serde_json::to_value(&text).unwrap();
        assert_eq!(tj["content"][0]["text"], "hello");
        assert!(tj.get("structuredContent").is_none());

        let scalar = to_call_tool_result(parse_payload("42").unwrap());
        let cj = serde_json::to_value(&scalar).unwrap();
        assert_eq!(cj["content"][0]["text"], "42");

        let empty = to_call_tool_result(Value::Null);
        let ej = serde_json::to_value(&empty).unwrap();
        assert_eq!(ej["content"].as_array().unwrap().len(), 0);
    }

    #[test]
    fn parse_tool_descriptor_defaults_and_required_name() {
        assert!(parse_tool_descriptor(&json!({})).is_err());
        let d = parse_tool_descriptor(&json!({
            "name": "demo_add",
            "title": "",
            "description": "加法",
            "inputSchema": {"type": "object"},
            "outputSchema": null,
            "annotations": {"readOnlyHint": true}
        }))
        .unwrap();
        assert_eq!(d.name, "demo_add");
        assert_eq!(d.title, None);
        assert_eq!(d.description, "加法");
        assert_eq!(d.input_schema["type"], "object");
        assert_eq!(d.output_schema, None);
        assert_eq!(d.annotations.unwrap()["readOnlyHint"], true);

        let minimal = parse_tool_descriptor(&json!({"name": "minimal"})).unwrap();
        assert_eq!(minimal.input_schema, json!({"type": "object"}));
        assert_eq!(minimal.description, "");
    }

    #[test]
    fn parse_tool_descriptor_carries_meta_when_present_and_null_when_absent() {
        let with_meta = parse_tool_descriptor(&json!({
            "name": "meta_tool",
            "meta": {"egm/taskSupport": "optional"}
        }))
        .unwrap();
        assert_eq!(with_meta.meta, Some(json!({"egm/taskSupport": "optional"})));

        let null_meta = parse_tool_descriptor(&json!({
            "name": "null_meta_tool",
            "meta": null
        }))
        .unwrap();
        assert_eq!(null_meta.meta, None);

        let absent = parse_tool_descriptor(&json!({"name": "absent_meta_tool"})).unwrap();
        assert_eq!(absent.meta, None);
    }

    #[test]
    fn parse_resource_descriptor_maps_fields_and_requires_uri() {
        assert!(parse_resource_descriptor(&json!({})).is_err());
        assert!(parse_resource_descriptor(&json!({"uri": ""})).is_err());

        let full = parse_resource_descriptor(&json!({
            "uri": "resource://note/readme",
            "name": "readme",
            "title": "说明",
            "description": "静态说明文本",
            "mimeType": "text/markdown",
            "content": "# Hello"
        }))
        .unwrap();
        assert_eq!(full.uri, "resource://note/readme");
        assert_eq!(full.name, "readme");
        assert_eq!(full.title.as_deref(), Some("说明"));
        assert_eq!(full.description.as_deref(), Some("静态说明文本"));
        assert_eq!(full.mime_type.as_deref(), Some("text/markdown"));
        assert_eq!(full.content, "# Hello");

        let minimal = parse_resource_descriptor(&json!({"uri": "resource://x"})).unwrap();
        assert_eq!(minimal.name, "resource://x");
        assert_eq!(minimal.title, None);
        assert_eq!(minimal.description, None);
        assert_eq!(minimal.mime_type, None);
        assert_eq!(minimal.content, "");
    }

    #[test]
    fn parse_prompt_descriptor_maps_arguments_and_messages() {
        assert!(parse_prompt_descriptor(&json!({})).is_err());

        let full = parse_prompt_descriptor(&json!({
            "name": "greet",
            "title": "问候",
            "description": "生成问候语",
            "arguments": [
                {"name": "name", "description": "用户名", "required": true}
            ],
            "messages": [
                {"role": "user", "text": "你好，{name}"}
            ]
        }))
        .unwrap();
        assert_eq!(full.name, "greet");
        assert_eq!(full.title.as_deref(), Some("问候"));
        assert_eq!(full.description.as_deref(), Some("生成问候语"));
        assert_eq!(full.arguments.len(), 1);
        assert_eq!(full.arguments[0]["name"], "name");
        assert_eq!(
            full.messages,
            vec![("user".to_string(), "你好，{name}".to_string())]
        );

        let minimal = parse_prompt_descriptor(&json!({"name": "plain"})).unwrap();
        assert_eq!(minimal.title, None);
        assert!(minimal.arguments.is_empty());
        assert!(minimal.messages.is_empty());
    }
}
