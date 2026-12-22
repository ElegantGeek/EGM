# EGM SDK consumer ProGuard / R8 规则（随 AAR 下发给宿主 App）

# 保留注解、方法参数名与运行期注解（反射扫描工具方法 / 推导参数键名依赖）
-keepattributes *Annotation*
-keepattributes MethodParameters
-keepattributes RuntimeVisibleAnnotations
-keepattributes RuntimeVisibleParameterAnnotations

# 保留 Kotlin 元数据：kotlin-reflect 依赖类/方法上的 @kotlin.Metadata 注解读取
# KParameter.name / isMarkedNullable / isOptional / isVararg；R8 不得裁剪该注解与元数据类。
-keep class kotlin.Metadata { *; }

# 注解类型本身保留（RUNTIME 保留，反射读取）
-keep @interface com.elegantgeek.egm.EgmTool
-keep @interface com.elegantgeek.egm.EgmToolParam

# SDK 公共 API 不混淆、不改名
-keep class com.elegantgeek.egm.EgmServer { public *; }
-keep class com.elegantgeek.egm.EgmServer$Builder { public *; }
-keep class com.elegantgeek.egm.EgmStatus { *; }
-keep class com.elegantgeek.egm.EgmException { *; }
-keep class com.elegantgeek.egm.EgmNetworkMode { *; }
-keep class com.elegantgeek.egm.EgmNetworkMode$* { *; }
-keep class com.elegantgeek.egm.EgmNetworks { public *; }
-keep class com.elegantgeek.egm.EgmNetworkAddress { *; }
-keep class com.elegantgeek.egm.EgmNetworkInterface { *; }
-keep class com.elegantgeek.egm.EgmIpFamily { *; }
-keep class com.elegantgeek.egm.EgmClientPrompt { public *; }
-keep class com.elegantgeek.egm.EgmToken { public *; }
-keep class com.elegantgeek.egm.EgmTargetProcess { public *; }
-keep class com.elegantgeek.egm.EgmTargetProcess$Holder { public *; }

# JNI 桥面对象：native 符号按类名 + 方法名绑定，禁止剥离/混淆
-keep class com.elegantgeek.egm.EgmNative { *; }

# JNI 回调链：Rust 按硬编码名 onToolCall 反射调用，接口/实现/注册表不得改名或裁剪
-keep interface com.elegantgeek.egm.EgmToolCallback { *; }
-keepclassmembers class * implements com.elegantgeek.egm.EgmToolCallback { *; }
-keep class com.elegantgeek.egm.RegistryCallback { *; }
-keep class com.elegantgeek.egm.ToolRegistry { *; }

# 宿主 App 持有类上的工具方法注解保留（反射分发需要；参数注解随 RuntimeVisibleParameterAnnotations 保留）
-keepclassmembers class * {
    @com.elegantgeek.egm.EgmTool <methods>;
}
