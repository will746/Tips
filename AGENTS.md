# AGENTS.md — AI 协作快速上手指南

本文件专为后续接手的 AI 编码助手编写，目标是让你在**无需全量扫描仓库**的情况下，快速掌握 Tips 的技术栈、模块定位、验证命令与历史踩坑约束。

深入细节请参阅：
- 架构与文件清单：[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
- 设计规范与编码约定：[docs/DESIGN_AND_CONVENTIONS.md](docs/DESIGN_AND_CONVENTIONS.md)
- 版本与发布流程：[docs/VERSIONING.md](docs/VERSIONING.md)
- 变更日志：[CHANGELOG.md](CHANGELOG.md)

## 项目身份
- **名称**：Tips（轻量、零登录、零 Xcode 的 Obsidian-lite Markdown 笔记应用）
- **平台**：Android（`minSdk 26` / `targetSdk 35`）与 macOS Desktop（JVM 17）
- **唯一版本源**：根目录 `version.properties`（`VERSION_NAME` / `VERSION_CODE`）

## 技术栈与关键依赖版本
| 组件 | 版本 |
|---|---|
| Kotlin Multiplatform | `2.1.21` |
| Compose Multiplatform | `1.8.2` |
| Android Gradle Plugin | `8.5.2` |
| Gradle Wrapper | `8.13` |
| JDK | `17`（macOS 构建/运行需指定 JDK 17） |
| `com.mikepenz:multiplatform-markdown-renderer-m3` | `0.35.0` |
| `org.eclipse.jgit:org.eclipse.jgit` | `6.10.1.202505221210-r` |
| `org.jetbrains.kotlinx:kotlinx-coroutines-*` | `1.10.2` |
| `androidx.activity:activity-compose` | `1.9.3` |

## 常用模块速查（改什么 → 改哪个文件）
| 需求 | 首选文件 |
|---|---|
| 数据模型（节点、搜索、Git、同步） | `composeApp/src/commonMain/kotlin/com/tips/app/model/Models.kt` |
| 全局状态、缓存、自动保存、返回/导航 | `composeApp/src/commonMain/kotlin/com/tips/app/state/TipsStateHolder.kt` |
| 主框架、快捷键（`Cmd/Ctrl+F`）、抽屉 | `composeApp/src/commonMain/kotlin/com/tips/app/ui/TipsApp.kt` |
| 工作区顶栏、`⋮` 更多菜单、页内查找、分屏同步滚动、预览配置 | `composeApp/src/commonMain/kotlin/com/tips/app/ui/NoteWorkspace.kt` |
| 自定义 MD 组件（表格、引用块、代码块、任务框、图片灯箱、实时高亮） | `composeApp/src/commonMain/kotlin/com/tips/app/ui/MarkdownRichComponents.kt` |
| 格式工具栏与使用频率排序 | `composeApp/src/commonMain/kotlin/com/tips/app/ui/MarkdownToolbar.kt` |
| 左侧文件树 / 检索 / 标签 / 底部切换 | `composeApp/src/commonMain/kotlin/com/tips/app/ui/VaultSidebar.kt` |
| 右侧大纲 / 反链 / Git 历史对比 | `composeApp/src/commonMain/kotlin/com/tips/app/ui/RightInspectorSidebar.kt` |
| USB / LAN / Git 同步弹窗 UI | `composeApp/src/commonMain/kotlin/com/tips/app/ui/SyncDialog.kt` |
| 5 套 MD3 亮/暗配色与动效 token | `theme/ObsidianTheme.kt`、`ui/Motion.kt` |
| 自定义矢量图标（无 `materialIconsExtended`） | `composeApp/src/commonMain/kotlin/com/tips/app/ui/ObsidianIcons.kt` |
| 平台桥接（文件选择、图片解码、Prefs、返回键、沉浸灯箱） | `platform/PlatformBridge*.kt` |
| Android 2×1 桌面小部件 | `androidMain/kotlin/com/tips/app/widget/TipsQuickWidgetProvider.kt`、`androidMain/res/layout/widget_tips_2x1.xml` |
| Git / 同步 / 检索 / 解析核心服务 | `service/JGitService.kt`、`SyncMergeEngine.kt`、`AdbSyncService.kt`、`LanSyncService.kt`、`SearchService.kt`、`MarkdownParserHelper.kt`、`VaultService.kt` |

## 常用验证与构建命令
```bash
# 快速验证（推荐每次改动后执行）
./gradlew :composeApp:desktopTest :composeApp:compileDebugKotlinAndroid

# 启动桌面端快速预览（UI 迭代首选，无需每次打 DMG）
./gradlew :composeApp:run

# 仅跑单元测试
./gradlew :composeApp:desktopTest

# 正式打包（按需）
./gradlew :composeApp:packageDmg
./gradlew :composeApp:assembleRelease
```

## 关键约束与历史踩坑（请勿回退）
1. **保持低内存配置**：保留 `gradle.properties` 中的 `org.gradle.daemon=false` 与低堆配置；**禁止**引入 `materialIconsExtended`，图标统一在 `ObsidianIcons.kt` 维护。
2. **禁止动画过渡到 `Color.Transparent`**：Compose 动画插值透明色会先经过黑色通道导致闪烁；请使用同色相 `alpha = 0f`。
3. **分屏滚动必须保持单轴架构**：`NoteWorkspace.kt` 的 `SplitSyncedViewport` 使用单一 `Modifier.scrollable` + 左右独立硬件图层 `placeRelativeWithLayer` + `onPlaced`；**不要**改回双 `verticalScroll` + `snapshotFlow` 异步互转（会产生 1–2 帧滞后与 CPU 重绘）。
4. **图片占位符单位是 `sp` 不是 `px`**：`multiplatform-markdown-renderer` 的 `createImageInlineTextContent` 将 `PlaceholderConfig.size` 按 `sp` 解析，高倍率 Android 屏会放大截断；务必保留 `computePlaceholderSizeSp` + `ContentScale.Fit`。
5. **Android 小部件仅限 `@RemoteView` 标签**：`widget_tips_2x1.xml` 只能使用 `FrameLayout` / `LinearLayout` / `ImageView` 等受支持标签，**禁止**使用 `<View>`（部分 ROM如 HyperOS 会抛 `InflateException`）。
6. **无边框 MD3 色调风格**：遵循“少线条边框，多背景色点缀”，弹窗与卡片优先使用 tonal `surfaceContainer` / `surfaceHigh` 区分层级。
7. **测试数据脱敏**：所有 `commonTest` / `desktopTest` 用例一律使用通用示例文本，禁止写入真实个人路径、设备序列号或隐私内容。
