# diff_设计规范UI-UX-IxD — jpdict-android

本仓差异(由原本仓差异台账按条目分配,单仓独立维护不参与跨仓覆盖同步):

| `CF-UI-01` | `shareStyle` 令牌代码化与策略风格包 | `未实现` | 仅有 `规范/统一风格style/README.md` 文档，`diff_差异化风格.md` 空白；代码仍用旧 `AppTheme.java` | 阶段二需评估轻量化代码化，严守体积红线 |
| `CF-UI-02` | 弹窗圆角动态取设备屏幕圆角 | `未实现` | `AppTheme.dialog()` 当前固定 `24dp` | 阶段二补 API 31+ 动态取屏角、低版本回退 `rdDlg` |
| `CF-UX-01` | 全应用滚动时不显示滚动条 | `已实现` | `DrawerModeSettingsActivity.java` 等处 `ScrollView` / `HorizontalScrollView` 显式关闭滚动条 | — |
| `CF-UX-02` | 触控热区下限与底部安全留白 | `部分实现` | 常规控件 `44~52dp`，无独立手势热区配置与统一底部安全留白断言 | 阶段二统一 `tp48` 与底部安全区口径 |
| `CF-IXD-01` | 长按抑制、非线性缓动、删除先撤回 | `部分实现` | `DrawerMotionController` 弹簧已实现（硬编码 $\omega=25/26, \zeta=0.89/0.87$），其余交互分散 | 阶段二补长按触感反馈与统一撤回条 |
| `CF-IXD-02` | iOS 与 Android 平台差异 | `部分实现` | 当前仅 Android 工程 | 后续扩展 iOS 时按正本 `[iOS]` 栏实施 |
