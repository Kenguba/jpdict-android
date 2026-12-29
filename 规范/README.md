# jpdict-android 规范总路由

> 向上锚点：[`../AGENTS.md`](../AGENTS.md)（P0/P1 通用红线）· [`../README.md`](../README.md)（仓根导航与 35/30 MiB、自动发版红线）。
> 停手与省 token 规则：下钻最多 1 支 1 层；上冒最多 1 层；横向 `hop<=1`；总跳 `<=3`；按 `path+blob SHA8` 去重；`>5KB` 切片禁整读。

| 索引词汇 | 文件全名 | 类别 | 技术栈 | 适用范围 | 必读/按需 | 方向 | 目标路径与停手 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 仓库规矩、长期开发细则、预算、自动发版 | [`仓库规矩/README.md`](仓库规矩/README.md) | 通用 | Android / Java | 配套 `diff_仓库规矩.md` | 改仓必读 | 向下 | `规范/仓库规矩/README.md`（成对读完即停） |
| 多 Agent、派子 Agent、效率评估 | [`协作与效率/README.md`](协作与效率/README.md) | 通用 | 跨技术栈 | 七仓同步（`diff`：无） | 多 Agent 必读 | 向下 | `规范/协作与效率/README.md`（单 Agent 禁读） |
| 删代码、资源清理、减量 | [`安全删除代码量/README.md`](安全删除代码量/README.md) | 通用 | Android / Java | 配套 `stack_安卓.md` | 删改必读 | 向下 | `规范/安全删除代码量/README.md`（非删禁读） |
| 全仓审查优化、进行性能优化、执行性能优化 | [`全仓审查优化/README.md`](全仓审查优化/README.md) | 通用 | Android | +`stack_安卓`（`diff`：无） | 触发句必读 | 向下 | `规范/全仓审查优化/README.md`（单点小改禁读） |
| 性能、动画、卡顿、占位、缓存 | [`性能优化/README.md`](性能优化/README.md) | 通用 | Android / UI | 配套 `stack_界面.md` + `diff_性能优化.md` | 改性能必读 | 向下 | `规范/性能优化/README.md`（纯文档禁读） |
| 风格令牌、颜色、间距、输入框、多语言 | [`统一风格style/README.md`](统一风格style/README.md) | 通用 | Android UI | 含 4 份子表 + `diff_多语言风格.md`（`diff_差异化风格`：无） | 改 UI 必读 | 向下 | `规范/统一风格style/README.md`（非 UI 禁读） |
| 网盘同步、限流、七镜像 | [`网盘同步/README.md`](网盘同步/README.md) | 通用 | 跨技术栈 | 七仓同步（`diff`：无） | 同步必读 | 向下 | `规范/网盘同步/README.md`（非同步禁读） |
| 设计模式、策略、插件、组件抽取、不用审批、自己定设计、冗余代码、重写父类、过度防御、工厂、状态机 | [`设计模型/README.md`](设计模型/README.md) | 通用 | Android / Java | 配套 `diff_设计模型.md`+stack两份 | 新增/重构按需 | 向下 | `规范/设计模型/README.md`（小改禁读） |
| 移动端前端、布局、弹窗、交互、手势 | [`通用前端/README.md`](通用前端/README.md) | stack | Android / 移动端 | 含 4 份正本及同名 `diff_`（`diff_踩坑清单`：无） | 改移动端必读 | 向下 | `规范/通用前端/README.md`（非移动端禁读） |
| 搜索框、光标、视觉中心 | [`搜索框统一风格.md`](搜索框统一风格.md) | 通用 | Web/Android | 全部搜索框统一风格 | 改搜索必读 | 向下 | `规范/搜索框统一风格.md`（即停） |
