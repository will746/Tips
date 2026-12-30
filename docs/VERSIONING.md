# 版本管理与发布流程（VERSIONING）

## 版本号规范
Tips 采用 **语义化版本（SemVer）** `MAJOR.MINOR.PATCH`：
- **MAJOR**：不兼容的架构/数据格式/同步协议变更。
- **MINOR**：向下兼容的新功能（如新同步方式、新小部件、新 MD 渲染能力）。
- **PATCH**：Bug 修复、UI/动效打磨、性能优化与文档更新。

Android 的 `VERSION_CODE` 每次正式发版**单调递增 +1**。

## 单一版本源（Single Source of Truth）
所有版本号统一在仓库根目录 [`version.properties`](../version.properties) 维护：

```properties
VERSION_NAME=1.0.0
VERSION_CODE=1
```

`composeApp/build.gradle.kts` 会自动读取该文件并同步到：
- Android：`defaultConfig.versionName` 与 `defaultConfig.versionCode`
- macOS Desktop：`nativeDistributions.packageVersion`

发布新版本时**只需修改 `version.properties`**，不要在 Gradle 脚本里手改硬编码数字。

## 提交规范（Conventional Commits）
- `feat:` 新功能
- `fix:` Bug 修复
- `refactor:` 重构（不改变对外行为）
- `perf:` 性能优化
- `style:` 排版/UI 视觉微调
- `docs:` 文档与变更日志更新
- `test:` 测试增补
- `chore:` 构建/依赖/配置维护

## 正式发布检查清单
1. 更新 `version.properties` 中的 `VERSION_NAME` 与 `VERSION_CODE`（+1）。
2. 将 `CHANGELOG.md` 中 `[Unreleased]` 下的条目归档到 `[X.Y.Z] - YYYY-MM-DD`。
3. 执行验证：
   ```bash
   ./gradlew :composeApp:desktopTest :composeApp:compileDebugKotlinAndroid
   ```
   确认全部单测通过、0 编译错误/警告。
4. 确认工作区无隐私文件与临时产物：
   ```bash
   git status
   ```
5. 提交并打附注标签：
   ```bash
   git commit -am "chore(release): vX.Y.Z"
   git tag -a vX.Y.Z -m "Release vX.Y.Z"
   git -c http.postBuffer=52428800 push origin main --follow-tags
   ```
6. 按需打包正式产物：
   ```bash
   ./gradlew :composeApp:packageDmg
   ./gradlew :composeApp:assembleRelease
   ```
   - macOS 产物：`composeApp/build/compose/binaries/main/dmg/Tips-X.Y.Z.dmg`
   - Android 产物：`composeApp/build/outputs/apk/release/composeApp-release.apk`
7. （可选）在 GitHub Releases 页面基于标签 `vX.Y.Z` 上传安装包并附上 `CHANGELOG.md` 对应段落。
