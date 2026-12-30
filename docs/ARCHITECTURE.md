# 架构说明（ARCHITECTURE）

本文档概述 **Tips** 的整体架构、完整源码目录职责及核心运行时机制，供开发者与 AI 助手快速建立心智模型。

## 系统分层

```mermaid
flowchart TD
    subgraph Entry["入口与平台层"]
        AndroidEntry["androidMain: MainActivity / TipsQuickWidgetProvider"]
        DesktopEntry["desktopMain: Main.kt"]
        Bridge["expect/actual PlatformBridge / FullScreenImmersiveDialog / PlatformBackHandler"]
    end

    subgraph State["状态中心"]
        Holder["TipsStateHolder (LRU 缓存 / 自动保存 / 导航栈 / 协程调度)"]
    end

    subgraph Services["纯 Kotlin 核心服务"]
        Vault["VaultService"]
        Parser["MarkdownParserHelper"]
        Search["SearchService"]
        JGit["JGitService"]
        Merge["SyncMergeEngine"]
        Adb["AdbSyncService"]
        Lan["LanSyncService"]
    end

    subgraph UI["Compose UI & 主题层"]
        App["TipsApp (响应式布局 / 抽屉 / 快捷键)"]
        Sidebar["VaultSidebar / RightInspectorSidebar"]
        Workspace["NoteWorkspace (SplitSyncedViewport / EditPane / PreviewPane)"]
        MdComp["MarkdownRichComponents / MarkdownToolbar"]
        Dialogs["SyncDialog / QuickSwitcherDialog / CreateVaultDialog"]
        Theme["ObsidianTheme (5 套 MD3 亮暗色板) / Motion / ObsidianIcons"]
    end

    AndroidEntry --> Bridge
    DesktopEntry --> Bridge
    AndroidEntry --> App
    DesktopEntry --> App
    App --> Holder
    App --> Sidebar
    App --> Workspace
    App --> Dialogs
    Workspace --> MdComp
    UI --> Theme
    Holder --> Bridge
    Holder --> Vault
    Holder --> Parser
    Holder --> Search
    Holder --> JGit
    Holder --> Adb
    Holder --> Lan
    Adb --> Merge
    Lan --> Merge
```

## 完整源码清单与职责

### `composeApp/src/commonMain/kotlin/com/tips/app/`
- `model/Models.kt`：`VaultNode`、`IndexedNote`、`NoteSearchResult`、`OutlineItem`、`GitHistoryResult`、`WorkingTreeChange`、`SyncFileEntry`、`SyncPlanItem`、`SyncProgress`、`SyncExecutionReport`、`AdbDevice`、`LanServerInfo`。
- `platform/PlatformBridge.kt`：`expect` 接口定义——平台判断、默认示例目录、目录选择、横屏控制、外链打开、图片解码、Prefs 持久化、剪贴板、全屏沉浸弹窗 `FullScreenImmersiveDialog` 与返回键处理 `PlatformBackHandler`。
- `state/TipsStateHolder.kt`：集中式响应式状态机（`ViewMode` / 抽屉 / 选区 / 历史 / 脏状态 / 32 条 LRU 内容缓存与 Markdown AST 预解析缓存 / 自动保存 / 导航前后栈 / 冷启动恢复上次仓库与文档）。
- `theme/ObsidianTheme.kt`：`AppThemeStyle`（`NEUTRAL`、`VIOLET`、`FOREST`、`OCEAN`、`WARM`）与 `ObsidianColors` 亮/暗 10 套色板、`LocalObsidianColors`。
- `service/`
  - `VaultService.kt`：本地目录扫描、树构建、排序、创建/重命名/删除/移动与自定义排序读写。
  - `MarkdownParserHelper.kt`：标题大纲提取、`[[Wikilink]]` 解析与预处理、本地图片嵌入提取、标签提取。
  - `SearchService.kt`：预归一化内存索引，支持多关键词、路径/标题模糊子序列、标签与反向链接检索。
  - `JGitService.kt`：基于 JGit 的仓库自动初始化、基线提交、单文件快照、工作区与历史提交 diff（UTF-8 中文路径支持）。
  - `SyncMergeEngine.kt`：目录扫描（跳过 `.tips_backup/` 与隐藏文件）、SHA-256 校验、目录范围过滤、双向/单向合并计划计算与路径安全校验。
  - `AdbSyncService.kt`：桌面端通过 `adb` 检测设备、扫描远端目录并执行同步传输。
  - `LanSyncService.kt`：内置 HTTP 配对服务端/客户端，支持配对码 `ip:port#pin` 解析格式化与差异传输。
- `ui/`
  - `TipsApp.kt`：桌面宽屏三栏与移动端抽屉布局、全局快捷键（`Cmd/Ctrl+F` 等）、返回键分层拦截。
  - `WelcomeView.kt`：未绑定仓库时的简洁欢迎页。
  - `VaultSidebar.kt`：文件树（层级引导线、折叠/展开、置顶、更多菜单、右侧握柄拖拽排序）、全局搜索、标签浏览、底部仓库切换浮层/主题/配色/同步入口。
  - `RightInspectorSidebar.kt`：大纲（点击定位）、反向链接、Git 文件变更历史与高度自适应 diff 对比弹框。
  - `NoteWorkspace.kt`：顶部栏（路径面包屑、点击标题重命名、预览/分屏/编辑切换、`⋮` 可扩展更多菜单、右侧栏按钮）、页内查找栏 `InNoteFindBar`、`SplitSyncedViewport` 单轴分屏、`EditPane`、`PreviewPane`、`TrackedMarkdownHeading`、移动端悬浮可拖动横竖屏按钮。
  - `MarkdownRichComponents.kt`：`TipsMarkdownTable`（单次布局测宽 + 横向滚动）、`TipsMarkdownBlockQuote`、`TipsMarkdownCodeBlock`、`TipsMarkdownCheckBox`、`TipsMarkdownUnorderedList`、`VaultImageTransformer`、`computePlaceholderSizeSp`、`ImageLightboxDialog`、`MarkdownLiveVisualTransformation`。
  - `MarkdownToolbar.kt`：置顶 `H1–H4` + `MdToolbarFreqStore`（使用频率编码解码与动态排序）动画工具栏。
  - `SyncDialog.kt`：MD3 同步弹窗（USB / 局域网 / Git，圆形设备节点与文件飞行动画，无缝检查态防闪烁）。
  - `CreateVaultDialog.kt` / `QuickSwitcherDialog.kt`：新建仓库与快速切换弹窗。
  - `Motion.kt`：MD3 Expressive 弹簧物理动效 token 与 `springPressScale`。
  - `ObsidianIcons.kt`：自绘轻量矢量图标集。

### `composeApp/src/androidMain/`
- `kotlin/com/tips/app/MainActivity.kt`：Android 入口、边到边沉浸状态/导航栏适配、小部件启动 Intent 路由。
- `kotlin/com/tips/app/platform/PlatformBridge.android.kt`：Android `actual` 实现（SAF 目录选择、SharedPreferences、`BackHandler`、全屏沉浸 Dialog）。
- `kotlin/com/tips/app/widget/TipsQuickWidgetProvider.kt`：2×1 桌面胶囊小部件广播接收与点击路由。
- `res/layout/widget_tips_2x1.xml`、`res/drawable/widget_*.xml`、`res/drawable/ic_widget_*.xml`、`res/values*/colors.xml`：严格仅使用 `@RemoteView` 支持标签的小部件布局与 Tips Logo 紫黑渐变配色。

### `composeApp/src/desktopMain/`
- `kotlin/com/tips/app/Main.kt`：macOS/JVM 窗口入口（顶部沉浸标题栏、自定义图标）。
- `kotlin/com/tips/app/platform/PlatformBridge.desktop.kt`：JVM `actual` 实现（`java.util.prefs`、系统剪贴板、文件对话框、外链打开、Skia 图片解码）。

### 测试目录（`commonTest` / `desktopTest`）
- `JGitServiceTest.kt`、`LanSyncServiceTest.kt`、`MarkdownParserHelperTest.kt`、`SyncMergeEngineTest.kt`、`TipsStateHolderTest.kt`、`VaultAndSearchServiceTest.kt`
- `ui/InNoteFindHelperTest.kt`、`ui/MarkdownImageSizingTest.kt`、`ui/MarkdownToolbarTest.kt`
- `desktopTest/.../ui/SplitScrollSyncHelperTest.kt`

## 核心机制说明

### 1. 冷启动与文档切换性能
- `TipsStateHolder` 维护两个容量为 `32` 的 LRU 缓存：`noteContentCache` 与 `markdownAstCache`。
- 切换笔记时优先命中内存缓存，并后台异步刷新索引与预解析 Markdown AST，保证预览与编辑切换流畅。

### 2. 单轴同步分屏滚动（`SplitSyncedViewport`）
- 早期双 `verticalScroll` + `snapshotFlow` 转发会产生 1–2 帧滞后与父图层重绘。
- 现行方案使用单一 `Modifier.scrollable(Orientation.Vertical)` + 视口高度 `Layout`，左右两栏均通过 `placeRelativeWithLayer(x, y = -offset)` 在独立硬件 `GraphicsLayer` 中同帧平移。
- 标题位置通过 `onPlaced` + `localPositionOf` 记录（滚动时不触发回调），由 `SplitScrollSyncHelper.matchHeadingAnchors` 按归一化标题文本配对插值，避免增删标题导致锚点错位。

### 3. Git 与三模同步
- `JGitService` 自动检查或初始化仓库，处理中文路径 diff 并屏蔽八进制转义。
- `SyncMergeEngine` 以 `relativePath` 为键，结合 SHA-256 校验与方向策略（双向 / 仅推送 / 仅拉取）生成差异计划，覆盖旧文件前自动备份至 `.tips_backup/`（扫描时忽略该目录）。
