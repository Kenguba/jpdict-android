# tests/

## 这个目录是干嘛的

词典核心逻辑的 JVM 单元测试区：远端词典客户端、结果缓存、调度器、MDX 读取器四个测试类，`vectors/` 放测试向量数据。

## 本层底线

- 测试只验证 主模块 `app/` 的核心逻辑，不碰用户数据与密钥；改实现先让对应测试跑红再改，改完回归全套（口径见根 [`AGENTS.md`](../AGENTS.md)）。

## 按需索引

- `DictionaryRemoteClientTest.java`、`DictionaryResultCacheTest.java`、`DictionarySchedulerTest.java`、`MdictReaderTest.java` — 四个测试类
- `vectors/` — 测试向量
