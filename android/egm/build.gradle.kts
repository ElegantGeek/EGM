plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("maven-publish")
}

android {
    namespace = "com.elegantgeek.egm"
    compileSdk = 35

    defaultConfig {
        minSdk = 24
        consumerProguardFiles("consumer-rules.pro")
        // 本期仅出 arm64-v8a；收敛 ABI，避免其他架构设备安装后 UnsatisfiedLinkError。
        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
            // 保留 Java 反射可读的参数名（工具描述 schema 的参数键名依赖它）
            javaParameters = true
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.all {
            // host 编译的 cdylib（EGM/target/debug/libegm_jni.so）供 JVM 冒烟加载
            it.systemProperty("java.library.path", "${rootProject.projectDir}/../target/debug")
        }
    }
}

dependencies {
    api("org.jetbrains.kotlin:kotlin-stdlib:2.4.20")
    api("org.jetbrains.kotlin:kotlin-reflect:2.4.20")
    // 本地 JVM 单测（:egm:testDebugUnitTest）用真实 org.json；Android 运行时由系统框架提供 org.json
    testImplementation("org.json:json:20180813")
    testImplementation("junit:junit:4.13.2")
}

val aarReleasePath = layout.buildDirectory.file("outputs/aar/egm-release.aar")

publishing {
    publications {
        create<MavenPublication>("release") {
            groupId = "com.elegantgeek.egm"
            artifactId = "egm"
            version = "0.10.1"
            artifact(aarReleasePath) {
                extension = "aar"
            }
            pom {
                name.set("EGM Android SDK")
                description.set("Kotlin facade AAR for the EGM (Elegant Geek MCP) SDK")
                licenses {
                    license {
                        name.set("Apache-2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                    }
                }
                // 运行期依赖：stdlib + reflect（ToolRegistry 用 kotlin-reflect 读取可空/默认值信息）
                withXml {
                    val deps = asNode().appendNode("dependencies")
                    listOf("kotlin-stdlib", "kotlin-reflect").forEach { artifact ->
                        val d = deps.appendNode("dependency")
                        d.appendNode("groupId", "org.jetbrains.kotlin")
                        d.appendNode("artifactId", artifact)
                        d.appendNode("version", "2.4.20")
                        d.appendNode("scope", "api")
                    }
                }
            }
        }
    }
    repositories {
        maven { url = uri("${project.rootProject.projectDir}/maven") }
    }
}

// 发布前先产出 release AAR
tasks.matching { it.name.startsWith("publish") }.configureEach {
    dependsOn(tasks.named("assembleRelease"))
}

tasks.register("printTestCp") {
    doLast {
        configurations.forEach { c ->
            if (c.name.contains("UnitTestCompile") || c.name.contains("UnitTestRuntime")) {
                println("CONF " + c.name)
                c.files.forEach { println("CP: " + it) }
            }
        }
    }
}
