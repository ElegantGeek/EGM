plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.elegantgeek.egm.demo"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.elegantgeek.egm.demo"
        minSdk = 24
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
            // 双保险：保留 Java 反射可读参数名；SDK 主路径已优先用 Kotlin 元数据参数名。
            javaParameters = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}

dependencies {
    implementation(project(":egm"))
    implementation("androidx.appcompat:appcompat:1.7.1")
}
