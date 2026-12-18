// 顶层构建脚本：这里只声明插件别名，应用到各子模块时再开启。
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose.compiler) apply false
}

// AGP 9 使用内置 Kotlin，不再注册旧版 Kotlin 插件提供的 prepareKotlinBuildScriptModel；
// 部分 Android Studio 版本同步时仍会请求该任务，这里在各模块缺失时补一个空任务作为兼容占位。
gradle.projectsEvaluated {
    allprojects {
        if (tasks.findByName("prepareKotlinBuildScriptModel") == null) {
            tasks.register("prepareKotlinBuildScriptModel") {
                group = "ide"
                description = "Android Studio 同步兼容占位任务（AGP 内置 Kotlin 无需执行实际准备工作）"
            }
        }
    }
}
