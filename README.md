# jpdict

> 入口：先读根 [`AGENTS.md`](AGENTS.md)（P0/P1 通用红线），再按本页 8 列路由按需加载；本页只做导航不塞规范正文。
> **本仓 P0 红线**：原生 Android Java 应用（离线 OCR、MDX/MDD 词典、悬浮查词、Groq 多语种查询）；**Git ≤35 MiB、APK ≤30 MiB**；**推 `main` 自动发正式 Release（无需发版须 `[skip ci]`）**；保留词典/SAF/原子导入/离线 OCR 既有行为。

## 一、8 列路由总表

| 索引词汇 | 文件全名 | 类别 | 技术栈 | 适用范围 | 必读/按需 | 方向 | 目标路径与停手 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 规范总入口、仓库规矩、删代码、性能、风格、通用前端 | [`规范/README.md`](规范/README.md) | 通用 | Android / Java | 本仓全部规范专题总路由 | 改仓按需 | 向下 | `规范/README.md`（下钻≤1支1层） |
| UI 视觉、深色语义、`docs/style/` | [`style.md`](style.md) | project 项目 | Android UI | 本仓视觉细则 | 改 UI 按需 | 向下 | `style.md`（非 UI 禁读） |
| 架构、35/30 MiB、当前实现、历史验证 | [`docs/README.md`](docs/README.md) | project 项目 | Android / Java | 专题文档目录 | 按专题查 | 向下 | `docs/README.md`（禁通读） |
| 模块开发、脚本、测试、签名 CI | [`app/README.md`](app/README.md) / [`scripts/README.md`](scripts/README.md) / [`tests/README.md`](tests/README.md) / [`signing/README.md`](signing/README.md) | project 项目 | Java / Gradle | 对应源码与 CI 目录 | 涉模块按需 | 向下 | 对应模块 `README.md`（未涉禁读） |
| 通用文档、科普手册 | [`文档/README.md`](文档/README.md) | 通用 | 跨技术栈 | 七仓全文保留科普文档 | 按需 | 向下 | `文档/README.md`（未命中禁读） |
| 对抗式审查 | [`DEVELOPMENT_ADVERSARIAL_REVIEW.md`](DEVELOPMENT_ADVERSARIAL_REVIEW.md) | project 项目 | Android / Java | 仅明确要求对抗式审查时 | 按需 | 向下 | `DEVELOPMENT_ADVERSARIAL_REVIEW.md`（普通开发禁读） |
| 发版 skill、指令审计 skill | [`.agents/skills/jpdict-release/SKILL.md`](.agents/skills/jpdict-release/SKILL.md) / [`jpdict-instruction-audit`](.agents/skills/jpdict-instruction-audit/SKILL.md) | project 项目 | CI / 审计 | 仅发布或只读审计 | 按需 | 向下 | 对应 `SKILL.md`（普通开发禁读） |

## 二、已归档空壳 `diff_`（明示 `diff：无`）

- **diff：无（批 1 归档至 `文档/删除归档/`，原位留指针）**：`规范/协作与效率/diff_协作与效率.md`、`规范/统一风格style/diff_差异化风格.md`、`规范/通用前端/diff_踩坑清单.md`。
