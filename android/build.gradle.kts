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

    // Thư mục chứa tài nguyên (font chữ...) sẽ được đóng gói vào APK
    sourceSets {
        getByName("main") {
            assets.srcDirs("assets")
        }
    }
}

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
    runtimeOnly("com.badlogicgames.gdx:gdx-platform:1.14.2:natives-arm64-v8a")
    runtimeOnly("com.badlogicgames.gdx:gdx-platform:1.14.2:natives-armeabi-v7a")
    runtimeOnly("com.badlogicgames.gdx:gdx-platform:1.14.2:natives-x86_64")
    runtimeOnly("com.badlogicgames.gdx:gdx-freetype-platform:1.14.2:natives-arm64-v8a")
    runtimeOnly("com.badlogicgames.gdx:gdx-freetype-platform:1.14.2:natives-armeabi-v7a")
    runtimeOnly("com.badlogicgames.gdx:gdx-freetype-platform:1.14.2:natives-x86_64")
}
