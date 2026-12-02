// Module :android — ứng dụng Android thật sự (file APK).
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.andrpg.game"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.andrpg.game"
        minSdk = 26          // Android 8.0 trở lên
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    signingConfigs {
        // Khóa ký "dev" ổn định: do GitHub Actions tạo một lần rồi lưu trong cache
        // (xem .github/workflows/build.yml). Nhờ vậy cài bản mới không cần gỡ bản cũ.
        // Nếu chưa có file thì Android tự dùng khóa debug mặc định.
        getByName("debug") {
            val devKey = rootProject.file("signing/dev.keystore")
            if (devKey.exists()) {
                storeFile = devKey
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
                storeType = "JKS"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Thư mục chứa tài nguyên (font chữ...) và thư viện C (.so) sẽ được đóng gói vào APK
    sourceSets {
        getByName("main") {
            assets.srcDirs("assets")
            jniLibs.srcDirs("libs")
        }
    }
}

val natives by configurations.creating

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":core"))

    // Phần "đuôi" LibGDX dành riêng cho Android + thư viện C đi kèm theo từng dòng chip.
    implementation("com.badlogicgames.gdx:gdx-backend-android:1.14.2")
    implementation("com.badlogicgames.gdx:gdx-freetype:1.14.2")
    natives("com.badlogicgames.gdx:gdx-platform:1.14.2:natives-arm64-v8a")
    natives("com.badlogicgames.gdx:gdx-platform:1.14.2:natives-armeabi-v7a")
    natives("com.badlogicgames.gdx:gdx-platform:1.14.2:natives-x86_64")
    natives("com.badlogicgames.gdx:gdx-freetype-platform:1.14.2:natives-arm64-v8a")
    natives("com.badlogicgames.gdx:gdx-freetype-platform:1.14.2:natives-armeabi-v7a")
    natives("com.badlogicgames.gdx:gdx-freetype-platform:1.14.2:natives-x86_64")
}

// Giải nén các file .so từ JAR của LibGDX vào libs/<abi>/ để Android đóng gói vào APK
val copyAndroidNatives by tasks.registering {
    val nativeFiles = natives
    val libsDir = layout.projectDirectory.dir("libs").asFile
    val fs = project.extensions.findByType(Any::class.java) // unused
    val fileSystemOps = (project as org.gradle.api.internal.project.ProjectInternal).services.get(org.gradle.api.file.FileSystemOperations::class.java)
    val archiveOps = (project as org.gradle.api.internal.project.ProjectInternal).services.get(org.gradle.api.file.ArchiveOperations::class.java)
    doFirst {
        val abis = listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        for (abi in abis) {
            java.io.File(libsDir, abi).mkdirs()
        }
        nativeFiles.files.forEach { jar ->
            val abi = abis.firstOrNull { jar.name.contains("natives-$it") } ?: return@forEach
            fileSystemOps.copy {
                from(archiveOps.zipTree(jar))
                into(java.io.File(libsDir, abi))
                include("*.so")
            }
        }
    }
}

tasks.matching { it.name.startsWith("pre") && it.name.endsWith("Build") }.configureEach {
    dependsOn(copyAndroidNatives)
}
