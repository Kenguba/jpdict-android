# app/

## 这个目录是干嘛的

jpdict 的 Android 应用模块：原生 Java 源码与资源都在这里（`src/main` 为正式源码、AndroidManifest 与资源，`src/test`、`src/androidTest` 为模块内测试源码）。模块构建配置在本目录 `build.gradle`。

## 本层底线

- 只写原生 Android Java，不引入 Flutter Runtime 或形式化无收益抽象（全仓红线见根 [`README.md`](../README.md)，细则见 [`规范/仓库规矩.md`](../规范/仓库规矩.md)）。
- 改界面视觉、颜色、手势与交互前先读根目录 [`style.md`](../style.md)。
- 体积硬约束：Git 跟踪自有文件总量 ≤ 35 MiB、每个正式发布 APK ≤ 30 MiB（根 README 硬红线）。

## 按需索引

- 核心逻辑单元测试在根 [`tests/`](../tests/)，配套校验脚本在根 [`scripts/`](../scripts/)
