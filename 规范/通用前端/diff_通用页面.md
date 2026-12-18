# diff_通用页面 — jpdict-android

本仓差异(由原本仓差异台账按条目分配,单仓独立维护不参与跨仓覆盖同步):

| `CF-PAGE-01` | 通用页面：侧边栏模式页 | `部分实现` | `DrawerModeSettingsActivity.java`（原生 View 原版；已核实底部按钮圆角 `20dp`、预览标题「动态交互预览」） | 阶段二待对齐：Push 描述补「且无遮罩」、长按 `700ms` 静止自动唤醒与触感反馈、暗色模式按钮锁定固定蓝 `#006BFF` |
| `CF-PAGE-02` | 通用页面：滑动分界线与手感页 | `未实现` | 无对应页面（仅 `DrawerMotionController` 硬编码参数） | 阶段二需单独立项新增（预估 `+12~+18 KB`） |
| `x-ui-toolkit` | `CF-PAGE-01` / `CF-PAGE-02` | 采用纯原生 Android Java View（不引入 Jetpack Compose） | 守住本仓源码 $\le 35\text{ MiB}$ / APK $\le 30\text{ MiB}$ 与极致轻量化约束 |
| `x-experience-route` | `CF-PAGE-01` | 点击「立即体验当前方式」调用 `FloatingSearchRoutes.experienceDrawer(this)` | 本仓悬浮查词路由专属 |
| `x-storage-adapter` | `CF-PAGE-01` / `CF-PAGE-02` | 当前通过 `DrawerModeSettings` 读写 `SharedPreferences("drawer_mode")` | 阶段二接入统一设置导入导出时保持逻辑键名一致 |
| `x-sl-pages` | `CF-PAGE-02` | 规划覆盖查词页、词典详情页、悬浮搜索页（待阶段二实装后锁定） | 本仓词典业务路由专属 |
