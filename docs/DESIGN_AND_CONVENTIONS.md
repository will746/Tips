# 设计规范与编码约定（DESIGN & CONVENTIONS）

## Material Design 3 视觉原则
- **无边框色调层级**：减少硬线条边框，主要通过 tonal surface（`canvas` → `sidebar` → `surfaceContainer` → `surfaceHigh`）建立层次。
- **8dp 间距节奏**：组件间距、内边距与标题呼吸留白遵循 4/8dp 体系。
- **弹簧动效**：交互反馈使用 `Motion.kt` 中的 `TipsMotion` 弹簧参数与 `springPressScale`；**禁止**将颜色动画目标设为 `Color.Transparent`（避免插值黑帧），统一使用同色相 `alpha = 0f`。
- **统一色板**：所有颜色取自 `LocalObsidianColors.current`（`ObsidianTheme.kt`），禁止在 UI 组件中散落硬编码 hex 色值：
  - `NEUTRAL`（默认灰白）
  - `VIOLET`（紫罗兰）
  - `FOREST`（森林绿）
  - `OCEAN`（海盐蓝）
  - `WARM`（暖纸棕）
  - 以上 5 套均提供亮/暗双模式（共 10 套）。

## Markdown 预览排版规范
| 元素 | 规范 |
|---|---|
| 标题间距（非首块） | `H1 +16dp / H2 +12dp / H3 +8dp / H4–H6 +4dp`（首行标题 `0dp`） |
| 标题层级 | `H1 / H2` 底部加 `1dp` 淡 `border` 细线；`H5` 紧凑加粗（`14/14.5sp`）；`H6` 标签化字距（`0.6sp`，`textMuted`） |
| 列表 | 无序按层级 `•` / `◦` / `▪`（`start = 6dp, end = 14dp`）；有序保留真实起始序号（最小宽 `22dp`，`end = 10dp`）；项间距上 `5dp` / 下 `8dp`；缩进 `20dp` |
| 引用块 `>` | `surfaceContainer` 柔和底色、`8dp` 圆角、左侧 `3dp` 淡 `textMuted` 竖线 |
| 代码块 | `surfaceContainer` 底色、`12dp` 圆角、横向滚动、语言标签 + 右上角一键复制（反馈「已复制」） |
| 行内代码 | `textPrimary` 柔化前景色 + 色调胶囊底色 + `RoundedCornerSpanPainter(4.sp)` |
| 分割线 `---` | `1dp` 淡 `border`（深色 `0.36f` / 浅色 `0.34f`），上下 `12dp` 留白 |
| 链接 | 默认无下划线仅用 `accent` 色，悬停/按压显示下划线 |
| 任务列表 | `5dp` 圆角勾选框（已完成 `accent` 底 + `canvas` 色对勾）；已完成正文 `textMuted` + 删除线，子列表样式独立 |
| 表格 | 单次测量均衡行高 + 斑马纹 + 独立横向滚动条（桌面支持拖拽） |
| 宽屏阅读宽度 | 标准模式上限 `960dp`（「宽屏阅读」开关可扩展铺满） |
| 本地图片 | `PlaceholderConfig.size` 必须按 `sp` 计算（`computePlaceholderSizeSp`），使用 `ContentScale.Fit`，点击弹出沉浸灯箱 |

## 编码与测试约定
1. **逻辑与 UI 分离**：复杂纯计算逻辑抽取为 `internal object` / 顶层纯函数，放在可被 JVM 单测直接覆盖的模块中（如 `SplitScrollSyncHelper`、`InNoteFindHelper`、`MdToolbarFreqStore`、`computePlaceholderSizeSp`）。
2. **平台边界清晰**：平台 API 一律通过 `PlatformBridge` 的 `expect/actual` 隔离，禁止在 `commonMain` 直接依赖 Android Framework 或 Swing API。
3. **测试先行与脱敏**：变更纯算法或同步/解析/状态逻辑时同步补充单测；所有测试用例使用通用虚构数据，禁止包含任何个人隐私路径、真实笔记名称或设备标识。
4. **保持低内存与轻量构建**：严禁引入重型图标库（如 `materialIconsExtended`）；保持 `gradle.properties` 低内存设置。
