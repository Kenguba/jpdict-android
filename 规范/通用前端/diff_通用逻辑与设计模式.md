# diff_通用逻辑与设计模式 — jpdict-android

本仓差异(由原本仓差异台账按条目分配,单仓独立维护不参与跨仓覆盖同步):

| `CF-LOG-01` | 分层返回与插件化预返回 | `部分实现` | 仅 API 33+ `OnBackInvokedCallback` 转发 `finishPage`，无显式分层栈与预返回偷看插件 | 阶段二按需补齐 |
| `CF-LOG-02` | 三区存储隔离与页面缓存 | `未实现` | 各模块直连 `SharedPreferences` + 内存缓存 `DictionaryResultCache` | 阶段二收口 `KeyValueStore` 抽象 |
| `CF-LOG-03` | 设置导入导出（四入口）+ 自适应增量备忘录 | `未实现` | 仅有词库 ZIP 备份 `DictionaryBackup.java`，不含应用设置 JSON 导入导出与增量备忘录 | 阶段二需单独立项新增（预估 `+8~+14 KB`） |
| `CF-PAT-01` | 四项通用设计模式与六大原则检查点 | `部分实现` | 抽屉三模式已落地策略枚举，存储抽象/备忘录/插件开关尚未齐平 | 随阶段二逐步齐平 |
| `x-` 槽位 / 标识 | 归属条目 | 本仓具体差异 | 理由 |
| `x-jpdict-core-engine` | 业务红线 | MDX/MDD 词库解析、离线 OCR、悬浮窗服务、词库 ZIP 备份不纳入通用规范 | 词典仓核心业务引擎 |
