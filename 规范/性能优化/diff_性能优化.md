# diff_性能优化 — jpdict-android

本仓性能差异落点（仅词典查询与词库页，位于 `app/src/main/java/com/yuen/jpdict/`）：
- 词典查询：`DictionaryLookupController.java` 可见区预取（`prefetchVisible`）＋非可见词典延迟加载（`scheduleDeferred`/`loadDeferred`），不抢首帧；`DictionaryRepository.java`（`lookup`/`lookupDocument`）经 `MdictReader.java`/`MdictIndexDecoder.java` 与 `DictionaryReaderPool.java` 复用句柄及 `dict-indexes/*.idx` 磁盘索引缓存（解析与索引 IO 在锁外执行）；`DictionaryResultCache.java` 进程内 LRU（上限 `64` 条 / `2 MiB`，仅缓文本不持 View）；`DictionaryEntryView.java`、`FloatingSearchView.java`、`SearchSuggestionsController.java` 禁止主线程同步建整树。
- 词库页：`DictionaryActivity.java`（`DictionaryPage`）与 `DictionaryListView.java` 拖拽排序仅改 `scaleX`/`scaleY`/`translationY` 合成属性、落位单次提交 `DictionaryRepository.reorder`；导入/删除/索引校验走后台 `DictionaryOperation.java`/`DictionaryOperationService.java`。
