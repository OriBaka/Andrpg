// Module :core — toàn bộ logic của game, viết bằng Kotlin thuần.
// Module này không phụ thuộc Android nên sau này máy chủ (server) của
// game online cũng có thể dùng lại được.
plugins {
    id("org.jetbrains.kotlin.jvm")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // LibGDX: engine game. "api" để module :android cũng thấy được các lớp của LibGDX.
    api("com.badlogicgames.gdx:gdx:1.14.2")
    api("com.badlogicgames.gdx:gdx-freetype:1.14.2")

    // Thư viện kiểm thử (chỉ dùng khi chạy test trên máy CI)
    testImplementation("junit:junit:4.13.2")
    testImplementation(kotlin("test-junit"))
    testImplementation("com.badlogicgames.gdx:gdx-backend-headless:1.14.2")
    testRuntimeOnly("com.badlogicgames.gdx:gdx-platform:1.14.2:natives-desktop")
}

tasks.test {
    // In kết quả test ra log của GitHub Actions để dễ đọc lỗi.
    testLogging {
        events("passed", "skipped", "failed")
        showStandardStreams = true
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}
