# jpdict

> 入口：先读根 [`AGENTS.md`](AGENTS.md)（P0/P1 红线），再按本页分组导航按需加载；本页只做导航不塞规范正文。
> 原生 Android Java 应用（离线 OCR、MDX/MDD 词典、悬浮查词、Groq 多语种查询）。**硬红线**：Git ≤35 MiB、APK ≤30 MiB；**推 `main` 自动发正式 Release**。

## 一、必读 / 成对加载（命中任务时）

| 入口 | 触发条件 / 关键词 | 配套 `stack_` / `diff_` | 明确禁读 |
| --- | --- | --- | --- |
| [`规范/仓库规矩/README.md`](规范/仓库规矩/README.md) | 长期开发细则、预算、自动发版 | `diff_仓库规矩.md` | 非改仓开发禁读 |
| [`规范/安全删除代码量/README.md`](规范/安全删除代码量/README.md) | 删代码/资源/减量 | `stack_安卓.md` | 非删除任务禁读 |
| [`规范/统一风格style/README.md`](规范/统一风格style/README.md) | 风格令牌、颜色、间距、输入框 | `diff_多语言风格.md`（`diff_差异化风格`：无） | 非 UI 禁读 |
| [`规范/通用前端/README.md`](规范/通用前端/README.md) | 移动端布局、弹窗、交互、手势 | 同名 `diff_`（`diff_踩坑清单`：无） | 非移动端 UI 禁读 |
| [`规范/性能优化/README.md`](规范/性能优化/README.md) | 动画、卡顿、占位、缓存 | `stack_界面.md` + `diff_性能优化.md` | 纯文档禁读 |
| [`规范/设计模型/README.md`](规范/设计模型/README.md) | 策略/插件/组件抽取 | `diff_设计模型.md` | 一次性小改禁读 |
| [`规范/网盘同步/README.md`](规范/网盘同步/README.md) | 同步/网盘/限流/待同步 | `diff`：无 | 非同步禁读 |

## 二、按需入口与目录分层

| 入口 | 触发条件 / 说明 | 明确禁读 |
| --- | --- | --- |
| [`style.md`](style.md) | 本仓 UI 视觉/深色语义与 `docs/style/` 细则 | 非 UI 禁读 |
| [`docs/README.md`](docs/README.md) | 架构、35/30 MiB、当前实现、历史验证 | 按专题查，禁通读 |
| [`app/README.md`](app/README.md) / [`scripts/README.md`](scripts/README.md) / [`tests/README.md`](tests/README.md) / [`signing/README.md`](signing/README.md) | 对应模块开发与 CI | 未涉模块禁读 |
| [`文档/README.md`](文档/README.md) | 通用文档与科普手册 | 未命中禁读 |
| [`规范/协作与效率/README.md`](规范/协作与效率/README.md) | 派子 Agent / 多 Agent 效率评估（`diff`：无） | 单 Agent 禁读 |
| [`DEVELOPMENT_ADVERSARIAL_REVIEW.md`](DEVELOPMENT_ADVERSARIAL_REVIEW.md) | 仅明确要求“对抗式审查” | 普通开发禁读 |
| [`.agents/skills/jpdict-release/SKILL.md`](.agents/skills/jpdict-release/SKILL.md) / [`jpdict-instruction-audit`](.agents/skills/jpdict-instruction-audit/SKILL.md) | 仅发布或只读指令审计 | 普通开发禁读 |

## 本仓空壳 `diff_` 归档登记（批 1 · 明示 `diff：无`）

> 以下 5 份 `规范/` 下 `diff_` 文件经核验无实质本仓差异，已归档至 `文档/删除归档/` 并在原位留指针；未列出或日后新增实质条目的主题仍按「正本 + `diff_` 成对读取」执行：
- **diff：无（已归档）**：`协作与效率/diff_协作与效率.md`、`统一风格style/diff_差异化风格.md`、`通用前端/diff_踩坑清单.md`
