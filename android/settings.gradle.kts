pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        maven("https://maven.aliyun.com/repository/public")
    }
}
dependencyResolutionManagement {
    repositories {
        mavenCentral()
        google()
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/public")
    }
}
rootProject.name = "Mosend"
include(":app")

// prism 设计系统库模块：本地开发用 /workspace/prism-compose/prism（与 adm-coui 共用一份）；
// 仓库里没有上层目录，退回 android/prism 里 vendored 的那份源码，保证 clone 下来能独立构建。
val sharedPrism = file("../prism-compose/prism")
include(":prism")
project(":prism").projectDir = if (sharedPrism.exists()) sharedPrism else file("prism")
