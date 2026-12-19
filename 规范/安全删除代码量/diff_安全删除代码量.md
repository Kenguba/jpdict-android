# 安全删除代码量 · 本仓差异（jpdict-android）

通用流程见同夹 `README.md`，本文件只写本仓不同点。

- Android 资源引用扫描同 Anki-Android 口径：布局/菜单 id、字符串与译文、Manifest 注册、设置键逐类扫。
- 路由与页面层删除先确认入口与返回路径无悬空引用，悬浮窗/覆盖层入口单独核。
- 合入前跑 lint 与 release 打包，真机验进页/返回流畅度后再算闭环。
