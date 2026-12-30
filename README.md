# Tips

轻量、零登录、零 Xcode 的跨平台 Markdown 笔记应用，基于 **Compose Multiplatform** 构建，面向 **Android** 与 **macOS Desktop (JVM)**。

## 核心特性

- **仓库与文件树管理**
  - 支持本地 Vault 目录读写、多级折叠树状层级线、置顶、重命名、新建文件/文件夹与拖拽排序。
  - 快速全局检索（支持多关键词、路径/标题模糊匹配、标签与反链）以及页内查找高亮跳转（`Cmd/Ctrl+F`）。
- **编辑 / 分屏 / 预览**
  - **实时 Markdown 编辑**：语法高亮、置顶 `H1–H4` 与按使用频率动态排序的格式工具栏。
  - **单轴同步分屏预览**：基于单一 `ScrollableState` 与独立硬件图层（`placeRelativeWithLayer`），按归一化标题锚点同帧同步滚动，无滞后与回环抖动。
  - **Material Design 3 排版**：章节呼吸间距、`H1/H2` 淡分割线、圆角色调代码块（语言标签 + 一键复制）、圆角行内代码、柔和引用块、横向可滚动多行 GFM 表格、圆角任务勾选框与已完成项删除线、双链 `[[Wikilink]]` 与本地图片灯箱预览。
  - 移动端支持悬浮可拖动横/竖屏切换与系统返回键手势分层回退。
- **Git 历史与差异对比**
  - 内置 JGit，自动检查并初始化仓库，支持单文件版本快照、工作区改动与历史提交 diff 对比（完整 UTF-8 中文路径支持）。
- **多端同步**
  - 支持 **USB (ADB)**（桌面端）、**局域网直连**（复制配对码一键绑定）与 **Git** 同步。
  - 自动扫描差异并支持按目录范围选择同步，覆盖前自动备份旧版至 `.tips_backup/`。
- **Android 桌面小部件 & 主题**
  - 提供 2×1 胶囊快捷小部件（新建笔记 / 打开目录树）。
  - 内置 5 套 Material Design 3 主题配色（默认灰白、紫罗兰、森林绿、海盐蓝、暖纸棕），支持亮/暗模式平滑切换。

## 本地运行与构建

要求：JDK 17、Android SDK（构建 Android 端时需要）。

```bash
# 运行全部桌面端单元测试
./gradlew :composeApp:desktopTest

# 启动 macOS 桌面端预览
./gradlew :composeApp:run

# 打包 macOS DMG
./gradlew :composeApp:packageDmg

# 构建 Android Release APK
./gradlew :composeApp:assembleRelease
```

## 文档与版本管理

- [AGENTS.md](AGENTS.md)：AI 协作快速上手指南（技术栈版本、文件定位表、关键约束与历史踩坑）。
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)：系统分层图、完整源码职责清单与核心机制说明。
- [docs/DESIGN_AND_CONVENTIONS.md](docs/DESIGN_AND_CONVENTIONS.md)：MD3 排版/配色规范与编码测试约定。
- [docs/VERSIONING.md](docs/VERSIONING.md)：语义化版本、单一版本源（`version.properties`）与发版流程。
- [CHANGELOG.md](CHANGELOG.md)：版本变更记录。

## 目录结构

- `composeApp/src/commonMain`：跨平台核心业务逻辑、数据模型、同步引擎、MD3 主题与 Compose UI。
- `composeApp/src/androidMain`：Android 入口、平台桥接、沉浸式全屏灯箱与 2×1 桌面小部件。
- `composeApp/src/desktopMain`：macOS/JVM 桌面端入口与平台桥接。
- `composeApp/src/commonTest` / `desktopTest`：单元测试（解析、检索、JGit、同步合并、工具栏、分屏滚动等）。
