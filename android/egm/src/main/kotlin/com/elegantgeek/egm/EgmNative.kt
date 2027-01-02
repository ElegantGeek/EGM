package com.elegantgeek.egm

/**
 * JNI 桥面对象。符号契约（14 个导出）：
 * `Java_com_elegantgeek_egm_EgmNative_{create,registerTool,registerResource,registerPrompt,
 * notifyResourceUpdated,validateConfig,upsertTool,unregisterTool,setToolEnabled,listTools,
 * start,stop,status,destroy}`。
 *
 * 跨边界只传 UTF-8 JSON 字符串 + 不透明 jlong 句柄；动态工具 handler 由 native 独立持有 GlobalRef，
 * 生命周期随 native 实例/工具条目释放，不经过静态 `RegistryCallback` 按名查表。
 */
internal object EgmNative {
    init {
        // Android：从 jniLibs 加载；host JVM 冒烟：通过 -Djava.library.path 指向 host 编译的 .so
        System.loadLibrary("egm_jni")
    }

    /** 构造实例。configJson 为服务配置对象；callback 为工具回调。返回句柄 >0，失败返回 0。 */
    external fun create(configJson: String, callback: EgmToolCallback): Long

    /** 注册工具描述（descriptorJson）。须在 start 之前调用。 */
    external fun registerTool(handle: Long, descriptorJson: String)

    /** 注册静态资源描述（descriptorJson）。须在 start 之前调用。 */
    external fun registerResource(handle: Long, descriptorJson: String)

    /** 注册静态提示描述（descriptorJson）。须在 start 之前调用。 */
    external fun registerPrompt(handle: Long, descriptorJson: String)

    /** 运行期插入或替换动态工具（descriptorJson + handler 回调）；未启动或校验失败抛异常。 */
    external fun upsertTool(handle: Long, descriptorJson: String, handler: EgmToolHandler)

    /** 运行期卸载工具；true=已移除，false=不存在；未启动抛异常。 */
    external fun unregisterTool(handle: Long, name: String): Boolean

    /** 运行期设置工具启用状态；true=工具存在且状态已设置，false=不存在；未启动抛异常。 */
    external fun setToolEnabled(handle: Long, name: String, enabled: Boolean): Boolean

    /** 返回运行中注册表全部工具（含禁用项）的 `ToolInfo` JSON 数组（snake_case，按 name 排序）；未启动抛异常。 */
    external fun listTools(handle: Long): String

    /** 运行期广播某资源已更新（notifications/resources/updated）；未启动时抛异常。 */
    external fun notifyResourceUpdated(handle: Long, uri: String)

    /** 配置校验（Rust schema + validate 唯一入口）；非法抛异常，合法返回规范化摘要 JSON。 */
    external fun validateConfig(configJson: String): String

    /** 阻塞至监听就绪后返回；失败由 status 或 Java 异常报告。 */
    external fun start(handle: Long)

    /** 停止服务，释放端口。 */
    external fun stop(handle: Long)

    /** 状态 JSON 字符串。 */
    external fun status(handle: Long): String

    /** 先 stop 再释放句柄与全局引用。幂等。 */
    external fun destroy(handle: Long)
}
