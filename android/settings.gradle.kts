pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        mavenCentral()
        // 本地 maven：发布后的 :egm AAR 供 demo 引用
        maven { url = uri("${rootProject.projectDir}/maven") }
    }
}

rootProject.name = "egm-android"
include(":egm", ":demo")
