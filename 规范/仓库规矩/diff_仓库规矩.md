# diff_仓库规矩 — jpdict-android

> 本仓差异（自原 `规范/仓库规矩/README.md` 抽离，批 4 · 2026-12-19；单仓维护不跨仓同步）。通用正本见同夹 [`README.md`](README.md)。

1. 保留词典文件与记录、外部 SAF 授权、原子导入与备份、索引与缓存、OCR 离线能力、悬浮交互状态、用户数据及签名/版本兼容；具体契约按需查 [`../../docs/engineering-guidelines.md`](../../docs/engineering-guidelines.md)、[`../../docs/implementation-reference.md`](../../docs/implementation-reference.md) 与 [`../../style.md`](../../style.md)。
2. **⚠️ 自动发布高危**：推 `main` 自动触发正式 Release，非发布提交须防误触。
3. 体积硬限：Git 自有文件 ≤ **35 MiB**，正式 APK ≤ **30 MiB**。
4. 按需工作流：`DEVELOPMENT_ADVERSARIAL_REVIEW.md`（仅明确要求对抗审查）、`.agents/skills/jpdict-release/`（构建发布）、`.agents/skills/jpdict-instruction-audit/`（只读指令审计）。
