// 顶层构建脚本：这里只声明插件别名，应用到各子模块时再开启。
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose.compiler) apply false
}
