# GlesCompose 开发与发布规范

- 每次在 `GlesCompose`（`:gles-ui`）中新增或修改供外部项目（如 `BetterHRBUST`）使用的组件/API 时，**必须先递增版本号、完成测试与构建、提交代码并打注解标签 `v<version>`，推送到远端 `origin`（`main` 及对应 tag）**，之后才能在消费方项目中升级版本导包。
- 禁止仅通过 `publishReleasePublicationToMavenLocal` 在本地未推送的情况下直接让 `BetterHRBUST` 等下游项目使用新改动；`mavenLocal()` 仅作为远端推送完成后的构建/导包环节使用。
- 推荐标准流程：
  1. 在 `gles-ui/build.gradle.kts` 中递增 `version`（如 `1.0.8` → `1.0.9`）。
  2. 运行 `.\gradlew.bat :gles-ui:testDebugUnitTest :gles-ui:assembleRelease :demo:assembleDebug`。
  3. 执行 `git commit`、`git tag -a v<version> -m "gles-ui <version>"` 并 `git push origin main v<version>`。
  4. 推送完成后，再在下游项目中更新 `com.glassous:gles-ui:<version>` 依赖（必要时同步执行 `.\gradlew.bat :gles-ui:publishReleasePublicationToMavenLocal`）。
