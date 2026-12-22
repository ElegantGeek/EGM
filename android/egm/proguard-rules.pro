# 库自身 ProGuard 规则（未被 android{} 引用）。
# 本 SDK 不做自身混淆；下发给宿主 App 的保留规则全部位于 consumer-rules.pro
# （经 consumerProguardFiles 挂在 build.gradle.kts）。如需调整混淆保留，请改 consumer-rules.pro。
