# MGC 7.2 场景网格加载优化（2026-11-08）

本次重写场景网格 JSON 缓存的解析路径：Rust/Serde 流式读取坐标与组 ID，经 JNI 一次返回紧凑 `int[]`，Java 重建原有 `Grid` 对象。保留网格层数、坐标、分组集合和单元格迭代顺序；不改变可视距离、500 米限制、刷怪规则、区域事件或玩家存档。未配置原生库时仍走原有 Gson 路径，配置了无效库路径则首次使用时报错，不静默切换。

## 实机定位

对运行中的 7.2 Java 服务录制 120 秒 JFR，覆盖本机账号进入场景及跑图、战斗。只统计 `jdk.ExecutionSample`，排除网络等待类的 `NativeMethodSample`：377 个 CPU 执行样本中，126 个（33.42%）包含 `SceneScriptManager.getGroupGrids`，125 个（33.16%）叶节点是 `HashMap.TreeNode.find`。本段录制的最大热点是首次读取场景网格；这不代表已加载场景持续战斗时的热点占比。

根因是 `GridPosition.hashCode()` 把针对 `long` 的 `value ^ (value >>> 32)` 用在 `int` 上。Java 的 int 位移距离只取低 5 位，`>>> 32` 等于 `>>> 0`，导致全部网格坐标的哈希值为 0。先修正这个错误，再比较 Java 与 Rust。

本机原始录制与统计在忽略目录 `local/rust-hotspots-playing.jfr`、`local/rust-hotspots-playing-summary.txt`。

## 同数据对比

环境：Windows x64，AMD Ryzen 9 7940HX（16 核 / 32 线程），Java 21.0.13.0.2，Rust 1.97.1 release。输入为实际 `cache/scene3_grid.json`（3,510,209 字节）。独立 JVM，`-Xms512m -Xmx2g`，计时包含文件读取、解析、JNI 数组传输和完整 Java 对象重建。操作系统文件缓存已热，结果不是冷磁盘读取时间。运行时游戏仍在活动，有调度波动。

| 实现 | 加载耗时中位数 | 当前线程 Java 堆分配 / 次 |
| --- | ---: | ---: |
| 原版 Java（哈希全为 0） | 7,548.448 ms | 56.56 MB |
| 仅修正哈希的 Java / Gson | 25.687 ms | 55.72 MB |
| 修正哈希 + Rust 流式解析及预分配 | 17.517 ms | 19.46 MB |

原版预热 3 次、测量 9 次；两个修复版预热各 20 次、测量各 31 次，表中为排序后的中位数。原版每次解析已执行数万次相同操作。原始逐轮记录：`local/scene-grid-benchmark/original.csv`、`fixed-java-final.csv`、`rust-final.csv`；迭代期间的早期结果也保留在同目录。

相对原版约 **431 倍**，主要收益来自修复哈希错误。相对已修正的 Java，Rust 路径耗时减少 **31.8%**（约 1.47 倍），Java 堆分配减少 **65.1%**。后者含 Java 容器按已知大小预分配的收益，不能归因于语言本身。堆分配指标不包含 Rust 临时内存，不能解释为进程总内存减少 65%。没有测量 FPS、全服吞吐或端到端登录时间，不将模块结果外推到这些指标。

## 验证与复现

Rust 2 个定向测试、Java/JNI 4 个测试通过；后者逐一比较本机全部 37 份已有场景网格缓存的层数、坐标、组 ID 集合和单元格顺序，并验证格式错误会抛出 `IOException`。Java 编译及优化版 JAR 打包通过。

本机已通过控制台 `stop` 正常停服并启动 `grasscutter-rust-grid-7.2.0.jar`，本地启动脚本已加入原生库参数。重连后确认游戏服务进程实际载入 `mgc_scene_grid.dll`，本机账号重新进入场景 3；这是运行冒烟验证，不作为同负载加速比。原版 JAR 保留作为基准对照。

```powershell
# 普通 Java 构建不要求安装 Rust；以下参数启用原生库构建和 JNI 测试。
./gradlew.bat test --tests emu.grasscutter.utils.NativeSceneGridTest -PrustSceneGrid -PexcludeTags=integration
./gradlew.bat buildRustSceneGrid jar '-PjarFilename=grasscutter-rust-grid-7.2.0' -PskipHandbook

# 原版对照必须使用未修改 GridPosition 的原始 7.2 JAR。
./tools/performance/benchmark-scene-grid.ps1 -JavaHome '<JDK21目录>' -Modes original -Warmups 3 -Rounds 9
./tools/performance/benchmark-scene-grid.ps1 -JavaHome '<JDK21目录>' -Modes fixed-java,rust -Warmups 20 -Rounds 31

# 运行源码或已打包服务，二选一。
./gradlew.bat run -PrustSceneGrid
java '-Dastaps.rustSceneGrid=<绝对路径>/native/scene-grid/target/release/mgc_scene_grid.dll' -jar grasscutter-rust-grid-7.2.0.jar

# 复核 JFR；不要把网络等待当成 CPU 热点。
java tools/performance/SummarizeJfr.java local/rust-hotspots-playing.jfr
```

原生调用使用 `GetByteArrayElements`，解析期间允许 Rust 分配内存；不持有 JNI critical region。接口约束参见 [Oracle JNI 数组访问规范](https://docs.oracle.com/en/java/javase/21/docs/specs/jni/functions.html#getbytearrayelements)。
