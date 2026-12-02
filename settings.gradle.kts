// Cấu hình các kho chứa thư viện (repository) cho toàn bộ dự án.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Andrpg"

// Dự án gồm 2 module:
//  - :core   : toàn bộ logic game (thế giới, người chơi, vẽ hình). Không phụ thuộc Android.
//  - :android: ứng dụng Android (màn hình khởi động, tài nguyên).
include(":core", ":android")
