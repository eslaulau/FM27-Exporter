# 项目当前状态

**更新时间：** 2026-11-30  
**现有逆向基线：** FM27 27.1.1+2511875（每轮新实验仍需核验模块 hash）  
**主仓库：** FM27-Exporter  
**参数与生成仓库：** fm-ta

## 已有基础（复用，不重做）

- fm-ta 已维护角色/职责、PI/TI、原生权限和编码资料，并提供离线原生 FMF 生成器。
- Run #32–34 已研究角色职责字段写入和 compact ID 转换。
- Run 46227159290 / 46228652662 已建立 tactical input → MATCH_PLAYER IP/OOP phase record → PI/role candidate gates 的路径：tactic loaders `0x2F5BBA0/0xE9AC40/0x1BE6060/0x2B57BA0/0x1028A40`；snapshot writer `0x103A10`；phase/slot refresh `0x72B20`；PI manager `0x3793740`；candidate aggregator `0xA8F70`；PI gates `0xA77D0/0xA79A0/0xA7D20/0xA8080`。详见 TacticalInputToBehavior 报告。
- 已确认 phase records：IP `+0x1278` / raw tactic word `+0x12B8`；OOP `+0x1350` / raw word `+0x1390`；role/duty compact IDs 分别位于 `+0x22D8/+0x22DC/+0x22E0/+0x22E4`。IP/OOP record 和 converter namespace 必须分开。
- PI candidate aggregator `0xA8F70` 读取当前 phase record、调用 common validator `0x4813B90`，使用 mask `0x111248` / `0x208924`；具体 UI bit 映射和最终 action consumer 未闭合。
- 新增直接消费者连接报告：[TacticalInputToPositionConsumer](../reverse-engineering/FM27_27.1.1_TacticalInputToPositionConsumer_Run46228652662_20261129.md)。Run #46228652662 的 xref 确认 `0x48B68D0` 在 `0x1848BA754` 调用 `0xA8F70`；成功输出 word 的 bit `0x4000` 被 caller 消费，用于 candidate position 的有符号坐标偏移（E3）。position result → live position commit 仍未确认。
- 新增二次分析报告：[CandidatePositionToTargetCache](../reverse-engineering/FM27_27.1.1_CandidatePositionToTargetCache_Run56_20261129.md)。复用 Run #56 Artifact 15251543526（SHA-256 `4ccf48200a85b8834cabc8e61b910476d39f7005d35fb76bd25f4793bc7f2eae`）确认 `0x48B2CD0` 多次调用 `0x48B68D0`，并将 16-byte target vector 写入 `MATCH_PLAYER+0x1AA0..+0x1AAF`；`0x1832240A0` 用该 target cache 做 per-player 选择，`0x18492A2B0` 将其与当前坐标差转成方向索引，`0xA7D20/0x874AC0` 也读取目标坐标参与 PI/phase spatial gate（E3）。这仍是目标位置缓存/决策输入，不是 Transform commit。
- `0xA77D0` / `0xA79A0` / `0xA7D20` / `0xA8080` 已确认存在 phase PI、role duty、candidate state、teammate 和 geometry gates。只有已验证分支中的 PI bit `0x10` 对应 Take Fewer Risks=4；不可全局化。
- Run #7/#8 已研究方向分布参数和 0x184704100 evaluator；0x1846E4740 的 11-slot modifier 已确认，0x1848334D0 的 +0x21F8 概率门控更新与 related-player blend 已有历史报告。详见 [Run #56 历史研究主报告](../reverse-engineering/FM27_27.1.1_Run_46115767659_CandidateMovementMechanics_20261128.md)，不要重复函数主体扫描。
- Run #12 已导出 10 组 evaluator 归一化曲线常量；Parameter Source Run #5 扫描了 19,082 个候选函数，但没有证明任何候选是真正 MATCH_PLAYER 参数向量写入者，TEAM +0x149E4..+0x14A00 直接写入数为 0。
- Run #12 的 field-offset xref 中，0x184C1A450 虽命中 +0x480/+0x4A0/+0x4C0，但反编译显示它是大型容器聚合结构（+0x480 对应 param_1[0x90]），不是 MATCH_PLAYER；offset-only 命中必须先做对象身份确认。
- Run #23/#26 已确认 action candidate context、scorer、dispatcher 和 spatial candidate coordinator；战术输入到这些 producer/scorer 的映射仍未完成。
- Run #36 已有成功 Artifact：Run ID 46246494004，Artifact ID 15304975261，名称 Run36_FM27_TacticalTrace.zip。
- 2026-11-29 已下载并核验 Run #36 Artifact（SHA-256 `0986700e0ac3d20ed2c9e75ab9b7e89b0a98b4fc5133cb348aff7943391f17a4`），新增报告 [Run36 参数向量与 slot modifier 映射](../reverse-engineering/FM27_27.1.1_Run36_ParameterVectorAndSlotModifier_Map_20261129.md)。
- `0x18003C720` 的参数 index→MATCH_PLAYER 字段偏移映射已整理；参数 index 的 UI/足球语义仍未解。
- `0x1846E4740` 是 Run #7 已确认的 11-slot 方向分布中心/边界参数 modifier；Run #36 只作字段改动交叉核对。控制字来源和 UI 映射仍未解，不再重扫函数主体。
- `0x1848334D0` 是方向分布概率门控字段更新路径：index `0x42` 写入 `+0x2284`，形成 `+0x2160` 并更新 `+0x21F8`；具体 UI 输入和参数向量来源仍未解。
- Run #36 已有反编译中，`+0x2180` 进入 `0x1847AD440` 候选门槛，`+0x228C` 进入 `0x1847AD440/0x184731980/0x1847A5840/0x184780880` 空间/上下文门槛，`+0x123B` 进入多个位置/时间与动态参数条件；这只是已导出函数中的局部消费者证据，不是完整字段引用扫描。
- `0x184704100` evaluator 已完整解码：signed-byte vector、index 低 8 位、0–14 先乘 5、context flags/team coefficients/phase 修正和 related-player blend；不是 UI enum getter。
- index 0x42 的 evaluator 调用 flags=0x8000000 可触发 related-player blend：根据当前对象 +0x34ED slot index 取关联 MATCH_PLAYER，检查 phase record bit0，再用关联球员 +0x11C8 权重混合同一 index 的 evaluator 结果。该 slot 关系语义仍未确认。
- `0x18003C720` 中还确认条件性 index `0x3C` 会参与 `+0x22B8` 生成；index `0x12` 的实际参数仍为低字节 0x12。
- 现有报告覆盖战术输入传播、角色职责、移动/空间候选链、射门决策和 XG 数据结构等子问题。

## 尚未完成的关键链路

- PI/TI managed enum/serialization → IP/OOP phase record/raw tactic word → 具体 attacking candidate gate 的逐项映射。
- TI 到 team/player tactical record 的写入路径和真实 attacking consumer；不要把方向分布 slot modifier 或 evaluator context flags 当成 TI。
- 角色/职责到行为候选生成与评分的完整语义链。
- `MATCH_PLAYER+0x1AA0..+0x1AAF` target-position cache 如何进入 live movement command/physics/Transform writer；Run #56 已确认其被 `0x1832240A0`、`0x18492A2B0`、`0xA7D20`、`0x874AC0` 消费，但最终位置/速度提交未闭合。同时完成 UI PI/TI bit/role compact ID 映射；Run #23/#26 scorer/dispatcher 作为后续连接点。
- 行为变化与独立比赛样本赛果改善之间的因果验证。
- fixture、存档回档分支和实际 tactic version 的严谨关联。

## 本次治理边界

已建立项目章程、架构、路线图、证据标准、实验标准、状态、交接入口和研究资产登记；Exporter 根 README 已改为完整引擎研发项目入口，fm-ta README 已补充跨仓库职责边界。历史逆向报告、workflow 和 Artifact 均保留；本次未启动重复扫描，未修改或生成用户 FMF。


**战术方向锁定（2026-11-29）：** 从原生引擎证据研发全新的四后卫战术；旧 N1/N2/N8 不再作为设计基线，不做继承、修补或升级。没有证据闭环前不修改/生成最终 FMF。

## 当前风险

- 部分旧 workflow 文件名保留 shot-outcome 等历史命名，需先核实实际任务再迁移；当前不改名，以免破坏 Actions 入口。
- FM27_Role_PI_Permissions.csv 当前为 0 字节，不是有效权限数据源；权限应引用 fm-ta。后续应将它变成来源说明或安全移除，本次不直接删除。
- 历史交接文档和进度日志体积较大；新的交接入口保持精简，详细历史继续保留。


## 2026-11-29 增量：target cache / movement record 边界

- 新报告：[TargetCacheVsMovementRecordBoundary](../reverse-engineering/FM27_27.1.1_TargetCacheVsMovementRecordBoundary_Run56_20261129.md)。复用 Run #56 反编译确认 `0x182B05590` 在同一 MATCH_PLAYER 复制例程中分别处理 `+0x1BB0` movement record（调用 `0x1842D2570`）与 `+0x1AA0..+0x1AAC` target cache；证据只支持两者是独立字段区，不支持把它们合并成同一运动命令链（E3）。
- Run #36 的 `0x1842D3910` 在 callsite `0x1842D4C4C` 调用 `0x182AFB290`，首参来自 team 集合指针；已有 Artifact 未含 callee 本体，不能声称它消费 target cache 或写 Transform。
- 已新增窄范围反编译脚本 `scripts/ghidra/DecompileNativeFunctionSeeds.java` 与 workflow `.github/workflows/fm27-target-cache-live-commit.yml`，目标仅为 `0x182AFB290/0x182AFBD40/0x1842D58E0/0x182B08DF0/0x1842D3910`。本轮尚未核验 Actions run / Artifact，状态为待验证，不得写成成功。
- 本轮未做新 Ghidra 扫描、未做动态实验、未生成/修改 FMF。

## 2026-11-29 补充：0x182AFB290 调用上下文与窄字段扫描

- 重新检查 Run #36 Artifact 的 `0x1842D3910` 反编译：它在 `0x1842D4C4C` 调用 `0x182AFB290`；返回后 caller 在条件分支中向 `+0x12F44` 的记录数组追加类型 `0x11` 的 0x14-byte 记录。该上下文属于 match tick 的事件/记录生产路径，但不能据此定义 callee 职责或排除运动计算（E2）。
- 新报告已补充该证据。新增 workflow 已增加 Capstone 窄字段扫描：`+0x140/+0x144`、target cache `+0x1AA0..+0x1AAC`、movement record `+0x1BB0`、候选状态 `+0x1C44/+0x1C64`、match context `+0x12E98/+0x12E70`。
- Workflow 最新 commit `9302169190ce09cd0658c2997c31f8d722520976`；Actions run / Artifact 当前无法通过已连接 GitHub 工具查询，故待核验。没有声称反编译/字段扫描已执行成功。

## 2026-11-29 增量：Live XY / target-cache field refs（Run 46260000574）

- Run #2 成功：Artifact 15310100270，SHA-256 `5c7529f7226ca08afb1cf85e476be8fdd9472eb444f4f3a23985be4b34caa93a`；engine DLL SHA-256 `4781439443abfb4b8197de03f1bed5b76063c862d014cfe01c5f54d83c9875ee`。
- Capstone 扫描 144,876 个 runtime functions，解码 4,279 个候选函数，确认 15,886 条内存操作数。+0x140/+0x144 引用量巨大且混有栈/初始化误报，不能按偏移命中直接认定 live coordinate writer。
- 新报告 `FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md`：定向反编译确认 `0x182AFB290` 是结合参数 evaluator index 0x17/0x11/0x43、phase bit 和空间距离对球员筛选/排序的函数，读取 +0x140/+0x144，但不写回坐标（E3）；停止将它当作位置提交候选。
- 新的高价值候选 `0x184865900` 在同一 RSI 基址上读取 +0x140/+0x144 并写 +0x1AA0/+0x1AA4；需要定向反编译以确定 target-cache 计算/调整语义。
- +0x1AA0/+0x1AA4 的写入集中于 `0x1848B2CD0` 与 `0x184865900`；+0x1BB0 仍有多个 writer，但必须先确认对象身份，不得与 target cache 自动合并。
- 扩展 run #3 首次因 shell seed 参数续行错误在 Ghidra 参数解析阶段失败；field scan 已完成并上传部分 Artifact。已修正 workflow：所有 VA seeds 放在同一行，commit `b35f3f751a5537a30ffbc79aadf210b304049fce`，Run 46261766193 正在执行，最终状态待核验。
- 下一步：读取 Run 46261766193 Artifact，检查 `0x184865900`、`0x1832240A0`、`0x1815B9410`、`0x1817D6260`、`0x1847E44C0`、`0x1828D1650`、`0x18481A6A0`；优先按对象基址排除初始化/栈误报，再从真实 +0x140/+0x144 WRITE site 反向追 Transform/physics commit。

### Run 46261766193 新增闭环：movement record → target-cache calculation

- Run 46261766193 success，Artifact 15310602233，SHA-256 `a2fa4c3d76d2ac1aead184a407f0c8f578fa50024ba4513f0c0c39427bd4d0ae`。
- `0x184865900` 明确以 `param_1[0x50/0x51]` 读取同一对象 `+0x140/+0x144)，以 `param_1[0x6a8..0x6ab]` 更新 `+0x1AA0..+0x1AAC` target cache；函数是复杂的 per-player target/spatial candidate 计算路径（E3），不是 live XY commit。
- `0x1832240A0` 对每个满足状态筛选的球员 `lVar19` 调用 `0x1848B2CD0`，明确传入同一球员 `lVar19+0x1BB0`，并将 16-byte 返回向量写回同一球员 `lVar19+0x1AA0`，设置 `+0x23E1=1`；之后按目标距离选择球员并写 match context `+0x12E98/+0x12E70`。E3：已证明 same-player movement record 是 target-cache 计算输入之一，再由 match-level selection 消费；不证明物理/Transform commit。
- `0x1828D1650` 还确认在 player-like 对象写入 `+0x1BB0..+0x1BBC`，设置 `+0x1C64=0x5858`，之后立即调用 `0x180045AC0`。该函数是当前下一项 immediate consumer。
- `0x1815B9410` 的 +0x140/+0x144 命中属于未定型的大型管理/清零路径；`0x1817D6260` 是 0x280 对象构造工厂；均不认作 live XY writer。
- 扩展报告已更新第 6 节。Run 46262462851 已将 `0x180045AC0` 加入定点 Ghidra seed，当前执行中；下一步追它是否消费 +0x1BB0 并推进动作/物理/Transform。

### Run 46262462851：movement-record immediate consumer 已排除，四个交叉消费端已锁定

- Run 46262462851 success，Artifact 15311310242，SHA-256 `789230f374a30665498f8a1aefd073b329699ebe6608e0c7cf0dc55c0cc84f6a`。
- `0x180045AC0` 主要更新 +0x1Exx/+0x22xx 状态和计数器，并派发 `0x71..0x7B` 事件；没有直接读取 `+0x1BB0/+0x1C64/+0x140/+0x144/+0x1AA0`。因此 `0x1828D1650 → 0x180045AC0` 不能作为 movement-record consumption 证据。
- `0x18481A6A0` 虽写 +0x1BB0/+0x1C44/+0x1C64，但 Run #36 call-xrefs 显示调用方是 `0x1847C58C0` 与 `0x1847FD470`，属于 Advanced Shot Zone spatial processing；不泛化为通用移动 writer。
- Run #3 多字段交集锁定四个高价值消费候选：`0x180107910`（读 +0x140/+0x1BB0、写 +0x1AA0、设 +0x1C64=0x71；+0x140 WRITE 是栈临时变量）、`0x1848BC3F0`、`0x1848E7EF0`、`0x1848EFBC0`（均交叉读取 current XY / target cache / movement record / state）。
- 已扩展 workflow，commit `6d6c73695311382ae23bb8d1d5b99754a67511cf`，Run 46263274771 已创建并排队。下一步只看这四个函数的真实数据流与下游调用，优先确认是否进入速度/加速度积分或 Transform 写回。

补充限定：`0x180107910` 虽然读 +0x140/+0x1BB0、写 +0x1AA0 和状态 0x71，但复用 Run #36/Run #8 call-xrefs 可见它调用 `0x1801691C0`（shot-event payload finalizer）、`0x18498D400`（shot-event clock/phase normalizer）及 `0x184709800`（movement-history sample updater）。因此先归入 shot-event / shot-payload 分支，不作为通用移动执行器；Run 46263274771 将用于确认其具体消费方式。通用移动候选优先剩 `0x1848BC3F0`、`0x1848E7EF0`、`0x1848EFBC0`。

### Run 46263274771：战术空间向量、布尔门控、movement output builder 已定性

- Run 46263274771 success，Artifact 15310689880，SHA-256 `fb554c1460a27a3baf6c517caaee871d57aa79c2524c337bc484591adafd177b`。
- `0x1848BC3F0` 根据 player phase/role 位域分支，调用 `0x1800A8F70` role/PI candidate aggregator 和 `0x1848B2CD0` target-cache helper，输出 caller-owned 4-float spatial candidate vector；E3，未写 current XY。
- `0x1848E7EF0` 调用 `0x184800C40`、`0x1848B2CD0`，用 current XY、target cache、related-player movement record 和 +0x1C64 状态做空间/行为 gate，返回 bool；E3，未写 current XY。
- `0x1848EFBC0` 读取 +0x140/+0x144、+0x1AA0、+0x1BB0..+0x1BBC、+0x1C64；根据状态/空间条件把选中的 16-byte movement record 复制到 caller-owned `*param_5` 输出缓冲，并构造其他向量输出。E3：这是目前最接近 movement-command/output 的边界，但 caller 和最终物理/Transform commit 尚未确认。
- `0x180107910` 实际是 MATCH_PLAYER teardown/unregister 路径：解除 team/player registry 和 related-player links、清理 active pointers/flags、调用 finalizer/movement-history cleanup；不是通用移动执行器。
- 新报告第 8 节记录上述结果。已新增 Ghidra script `scripts/ghidra/TraceNativeCallGraph.java`，导出目标函数直接 callers/callees。
- Callgraph workflow commit `6c4818cf44baea29a832b4473802ff1d4c647eb0`，Run 46263959158 已启动；目标函数为 `0x1848EFBC0`、`0x1848BC3F0`、`0x1848E7EF0`、`0x1848B2CD0`、`0x1800A8F70`、`0x1848B68D0`、`0x1848A6E20`。下一步按真实 caller/callee 追 `param_5` 输出缓冲，定位消费端。

### 2026-11-29：movement output caller scan 改用 Capstone direct-call graph

- Run 46263959158 的 Ghidra decompilation 成功，但 `native-function-callgraph.tsv` 只有表头。由于导入采用 `-noanalysis`，ReferenceManager 没有可用的已分析 call references；空文件不是“没有 caller”的证据。
- 新增 `scripts/engine_analysis/scan_native_direct_callgraph.py`：读取 PE exception directory 的 runtime-function 边界，使用 Capstone 解码真实 x64 direct CALL 指令，导出目标函数的直接 callers/callees；不臆测 indirect calls。
- workflow commit `7e0c4bc2e986e2fd11fdbf8ba1353cb42953297f`；Run 46265851411：field scan 与 direct-call scan 已成功，Ghidra 定向反编译仍在运行。caller 数量及调用点待 Artifact 核验。

### Run 46265851411：movement output builder 的直接调用者已定位

- Run 46265851411 success；Artifact 15312650831，SHA-256 `16c6bfeb7986a3284bf3f49fb85d32c8e0a8c6a9d94c9f69ab972ae63e87fefc`。
- Capstone 真实 direct CALL 图确认 `0x1848EFBC0` 有 3 个 caller、9 个 callsites：`0x18485B2B0`（1）、`0x184862CB0`（1）、`0x18487FE80`（7）。
- `0x18487FE80` 是角色/阶段/空间候选门控器：检查 +0x1C64 与 role/phase 状态，在多个分支调用 EFBC0，按布尔结果选择接受/备选路径；检查 flags `0x111248`/`0x208924`。未发现 current XY 写回。后续 Run 46266902145 确认 `0x184865900` 在 `0x184866ACA`、`0x18486CEC4` 两处直接调用它。
- `0x18485B2B0` 属于 0xD0 状态/动作记录处理路径，EFBC0 是特定阶段/时间/空间条件下的 gate；失败后按类型分派到多个 action handlers。
- `0x184862CB0` 属于比赛时间窗/空间条件 gate，失败时走 fallback。
- EFBC0 自身直接调用 `0x1800A8F70` 两次、`0x1848B2CD0` 一次；说明 tactic candidate aggregation 和 target-cache calculation 进入同一高层行为 gate。仍未证明 physics/Transform commit。
- Run 46266725903 的 Capstone direct caller scan 成功，但 Ghidra decomp step 因脚本在 `set -e` 下对不存在的 ghidra 目录执行 `find` 而失败；不是引擎/反编译错误。已修复：加入 Java 21 setup 与 `mkdir -p ghidra`。修复后的 Run 46266986981 已排队。
- 新增函数地址/间接 dispatch 引用扫描器 `scripts/engine_analysis/scan_native_function_address_refs.py`；Run 46266902145 正在扫描 `0x18487FE80`、`0x18485B2B0`、`0x184862CB0` 的 absolute VA/RVA pointer slots 和 RIP-relative code refs。

### Run 46266902145：movement output 的上游协调层已定位

- Capstone direct-call scan：`0x184865900` 直接调用 `0x18487FE80` 两处、`0x18485B2B0` 两处、`0x1848E7EF0` 两处；E2，当前是共同上游协调函数候选。
- `0x18485B2B0` 还由 `0x184856010`、`0x18487BFE0`、`0x18487F990`、`0x1849812D0` 调用；`0x184862CB0` 由 `0x18485CA40` 调用。
- absolute pointer/RVA scan 仅发现三个目标的 RVA_DWORD 编码槽，不能称作函数指针表；直接代码引用已提供明确调用者。
- Run 46266986981 Ghidra 阶段因重复 `mkdir ghidra` 失败，已修正为 `mkdir -p ghidra`。
- 修复后 Run 46267413018 已启动，定向反编译 `0x184865900` 与各 parent caller，并继续导出其上游调用者。

### Run 46266902145：direct caller 进一步上溯至 0x184865900

- Run 46266902145 success；Artifact 15312612542，SHA-256 `bf8cc39cd40a5fd8381f0e83e6986d4a09d0f05bd8e727c2c4a7196dd1f79330`。
- 已确认 `0x184865900 → 0x18487FE80` 两个 direct CALL sites：`0x184866ACA`、`0x18486CEC4`；`0x184865900 → 0x18485B2B0` 两处；另有 `0x184856010`、`0x18487BFE0`、`0x18487F990`、`0x1849812D0` 调用 `0x18485B2B0`；`0x18485CA40 → 0x184862CB0`。
- `0x184865900` 的既有反编译确认其读取 player current XY `+0x140/+0x144)、更新 target cache `+0x1AA0..+0x1AAC)，并在 phase/role/spatial 分支调用 `0x18487FE80`；失败后继续调用 `0x1848B2CD0` 等 spatial helpers。E3：per-player XY/target-cache + role/phase orchestration → candidate gate。
- 更正前一轮误判：Run 46265851411 的 direct-call target list 没有包含 `0x18487FE80`，所以不能据该 run 说它无 caller；Run 46266902145 已证实其 caller 是 `0x184865900`。
- 地址扫描没有发现 absolute QWORD pointer slots；`.xcode` 中的 RVA DWORD 命中仅为原始字节匹配，不作为函数指针表证据。扫描到的 `IMM` 是真实 direct CALL。
- parent workflow 46266986981 因 fallback 内重复 `mkdir ghidra` 失败；已将 fallback 改为 `mkdir -p ghidra`，并新增 `0x184865900` 作为 target/seed，commit `dfc25d88186d562f86daaa21f8cd6e59f935a8bb`。修复后的 workflow run 待核验。

### Run 46267413018：per-player orchestration 的直接上游已找到

- Run 46267413018 success；Artifact 15312514063，SHA-256 `ce0322f44fa7105193ffebc2d7417d3fdd0adba8afa6ab8d63b22da4f0cc0f43`。
- `0x184865900` 的 direct callers：`0x180148310` @ `0x18014845C`；`0x184856010` @ `0x18485628F`、`0x184856BE0)、`0x184859AC5`。
- `0x184856010` 是 match/player phase-state coordinator：按 clock、`+0x1C64`、role/phase 与空间条件分支调用 `0x184865900`；对返回值 `2` 更新 active/related player pointer 和状态字段；并调用 `0x18485B2B0` 处理状态/动作记录。
- `0x180148310` 是外层状态解码/dispatch：先调用 `0x1848EA3A0`，再按状态码与 team/player flags 选择 `0x184865900` 或 `0x18485CA40`；后者调用 `0x184862CB0`。
- 当前主链：`0x180148310 / 0x184856010 → 0x184865900 → 0x18487FE80 → 0x1848EFBC0 → 0x1800A8F70 + 0x1848B2CD0`。E3 静态链；仍未闭合 live XY writeback / physics / Transform。
- Run 46267762126 已加入 `0x184856010`、`0x180148310` 作为 targets 与 caller seeds，正在运行。下一步追这两个外层函数的直接 callers，以及 `0x184865900` 返回值/输出参数的下游消费。

### Run 46267855520：phase coordinator 返回码触发下一层 dispatcher

- Run 46267855520 success；Artifact 15313125835，SHA-256 `156b7acf34a277bedc2598b09dea2790d4db4371ccb075b350c7a57ccfc48a35`。
- `0x184856010 → 0x180148310`：direct CALL sites `0x184859223`、`0x18485A137`。
- `0x184856010 → 0x184865900`：三个 sites `0x18485628F`、`0x184856BE0)、`0x184859AC5`。
- 在两个分支中，`0x184856010` 调用 `0x184865900`；若返回值为 2，则写相关 player pointer `param_8[0x13]`、`param_8[0x18]=0xFFFFFFFF)、`MATCH_PLAYER+0x232C=current match clock`，随后调用 `0x180148310` 进入下一层 state dispatch。返回 2 的语义仍未命名，不能称为“移动成功”。
- `0x180148310` 再按状态码/flags dispatch 到 `0x184865900` 或 `0x18485CA40`。
- 当前状态机链：`184856010 → 184865900 → 18487FE80 → 1848EFBC0 → 1800A8F70 + 1848B2CD0`；返回码 2 时再走 `184856010 → 180148310 → 184865900/18485CA40`。
- 下一步把 `0x184856010` 加入 direct-call target/seed，找到更上层 tick/update driver；并追踪返回码 2 与输出缓冲进入 movement/action consumer。


## 2026-11-29 最新研发状态

- 已将 phase snapshot → behavior dispatcher 链接入项目状态：`0x180148310` 根据 team `+0x718` 选择 IP `+0x1278` / OOP `+0x1350` snapshot，bit 0 控制 `0x184865900` / `0x18485CA40` 分支。
- `0x184856010` 已确认是更高层 per-player behavior/action coordinator，并在两个直接调用点触发 `0x180148310`；它也多次调用 `0x184865900`。
- 新 workflow Run 46268142526 当前正在定向反编译 `0x184856010` 的 direct callers；等待 Artifact 后确定 match tick/scheduler 上游。
- 尚未证明 caller-owned action/movement output 写入 live XY、physics 或 Unity Transform；尚未完成每个 PI/TI enum 的原生行为映射；没有动态胜率实验结果。


## 2026-11-29 最新进展：行为协调器已定位到比赛级球员循环

- Run 46268142526 成功，确认 `0x184856010` 有四个直接调用者，其中 `0x18483A490` 遍历 match context `+0x14648` 球员数组（count `+0x147F8`），逐个准备 0xD0 movement/action record 并调用行为协调器。
- 证据报告：`FM27_27.1.1_BehaviorCoordinatorParents_Run46268142526_20261129.md`。
- Run 46268559972 正在追 `0x18483A490` 的直接调用者，以定位更上层 simulation tick/update driver。
- 未证明 record 已提交至 physics/Transform；PI/TI 的 UI 语义映射及动态胜率实验仍未完成。

### Run 46268142526：0x184856010 的四个直接上游已定位

- Run 46268142526 success；Artifact 15313161424，SHA-256 `b093bcfa3cbb02151b3671ae47fa6b150bc1ef244aa66f0f13bec3c1be024240`。
- `0x184856010` 的 direct callers：`0x180096E00` @ `0x180096E80`；`0x1842D7AC0` @ `0x1842D7B5B`；`0x18483A490` @ `0x18483A81B`；`0x184850710` @ `0x184851333`。
- `0x18483A490` 遍历 `match+0x14648+index*8` player list，按 slot index 将每个球员 `+0x1BB0) 的 0xD0 record 复制到 batch output，再调用 `0x18483B820`、`0x18483CDD0)、`0x184856010`；依据输出 `+0xB4) 状态分支。E3：player-list batch coordinator。
- `0x184850710` 遍历 `param_2+0x1B0+index*8` player list，读取/复制每个 player `+0x1BB0) record，再调用 `0x184856010`；E3：另一条 player-list update path。
- `0x180096E00`、`0x1842D7AC0` 都先调用 `0x18483B820` 和 `0x18483CDD0)（输入包含 player+0x1BB0），再调用 `0x184856010`；之后根据 `+0xB4) 状态码处理 0xD0 records / event state。
- 当前主链已向上到 player-list batch drivers；下一个最高优先级是 `0x18483B820`、`0x18483CDD0`、`0x184709800`，它们是 +0x1BB0 record 的近端消费者/处理器。Run 46268541425 已在扫描 batch-driver callers。

### Run 46268559972：四条 player-update branch 的上游已定位

- Run 46268559972 success；Artifact 15313810477，SHA-256 `a476c54985cee070ab65c4358adf923e3c8fad35283733baca9eb7edebf5335a`。
- Direct CALL edges：
  - `0x18003FEF0 → 0x18483A490` @ `0x18003FFE6`
  - `0x1847DDD40 → 0x184850710` @ `0x1847DDF0C`
  - `0x1842D3910 → 0x1842D7AC0` @ `0x1842D558F`
  - `0x180096270 → 0x180096E00` @ `0x180096520`
- `0x18003FEF0` 检查 active-player pointer `+0x12E98)、clock/phase，调用 `0x18483A490) 批量处理 player list，再进入 `0x18005DBD0)/`0x180051820)。
- `0x1847DDD40` 初始化 0xD0-stride batch buffer，遍历 match player list `+0x14648)，调用 `0x184850710)。
- `0x1842D3910` 重置 match context arrays，构建 player-pair records，调用 `0x1842D7AC0)、`0x1842D7DD0) 和空间/行为 helpers。
- `0x180096270` 遍历 player list `+0x138)，使用 current XY 与边界阈值，调用 `0x180096E00)。
- 当前多条 E3 静态 player-update 分支均汇入 `0x184856010)，且多处处理 `+0x1BB0) movement records；不能未经动态证据合并为单一 tick path。
- Run 46268837005 正在定向反编译 `0x18483B820)、`0x18483CDD0)、`0x184709800)；下一步检查它们对 `+0x1BB0) 的消费与写回。


### Run 46268837005：movement-record 近端消费者与 phase spatial gate

- Run success；Artifact 15312848841，ZIP SHA-256 `546ffeb17730d84b4b0961382c61903da3783c2445567c59d392b3b6dfa99232`。
- `0x18483B820` 读取 player-like `+0x1C64`、`+0x1BB8)、current XY，并维护 related-object list；未证明它写 current XY。
- `0x18483CDD0` 选择 related player 的 IP/OOP snapshot（`+0x1278/+0x1350)），读取 `0x1C/0x10/0x7C/0x60/0x248/0x124/0x6490/0x11248` 等 masks；结合 current XY、related player `+0x1BB0/+0x1BB4)、`0x1848B68D0` candidate position 与 `0x1848B2CD0` target helper，更新 related context `+0x670) 和 player flags `+0x23E0/+0x23E1)。
- E3：phase-specific tactical state bits 进入 player spatial relationship/assignment gate；具体每个 bit 的 UI 名称、`+0x670) 的业务名、最终 live XY/physics/Transform commit 未确认。
- `0x184709800` 有大量 direct callers，是共享 sample/position processing helper；必须逐调用点区分对象身份，不能把所有调用都归为一个移动系统。
- 新报告：`FM27_27.1.1_MovementRecordPhaseSpatialConsumers_Run46268837005_20261129.md`。
- 本轮没有动态比赛实验、没有修改或生成 FMF，没有胜率结论。

### 当前执行：Run 46269159762

- Workflow commit `b8000bb7566f28f054dd919ac88f5891481e29c2`；Run 46269159762 正在执行。
- 新增对 `0x18003FEF0) 的 parent caller scan，并定向反编译 `0x18483B820)、`0x18483CDD0)、`0x184709800) 及外层 update callers。
- 下一步核验 Artifact，追 `+0x670/+0x23E0/+0x23E1) consumers 和 `0x1848B68D0/0x1848B2CD0) 输出；继续以 MATCH_PLAYER `+0x140/+0x144) 的真实写入为 live position 证据锚点。


### Run 46269159762：行为循环已上溯至比赛更新协调器

- Run success；Artifact 15313476742，ZIP SHA-256 `9671615aec45a01bdadc5b2ad9d05005e3966e4c03951d39bf48731465b6e035`。
- 新 direct CALL：`0x1847D6F60 → 0x18003FEF0` @ `0x1847D7B49`；既有 `0x18003FEF0 → 0x18483A490` @ `0x18003FFE6`；进而 `0x18483A490 → 0x184856010`。
- `0x1847D6F60` 维护 match clock `+0x154EC)，遍历两队 player collections，按 `+0x23C6/+0x1C64) 与 IP/OOP phase snapshots 整理 player lists，并在 clock/event gate 分支调用 `0x18003FEF0)，随后继续 `0x1847DA350) 并写回 `+0x154BC)。E3：match-level update/scheduler candidate。
- 尚未找到 `0x1847D6F60` 的直接 caller，未证明它是最外层 simulation tick 或每帧固定调用；不同 player-update branches 仍须分开。
- 新报告：`FM27_27.1.1_MatchUpdateOrchestrator_Run46269159762_20261129.md`。
- 下一步 workflow commit `7ee953d7ed370cab947d20fe43cf48e90bcdb41f` 已把 `0x1847D6F60` 加入 target/seed/decompile list；Actions run 待核验。


### Run 46269675716：比赛更新链上溯至 0x1847C58C0

- Run success；Artifact 15313242806，ZIP SHA-256 `6958c0152b95e585be234398abf9aa59b0916144a21262531d6f87d0813c9658`。
- 新 direct CALL：`0x1847C58C0 → 0x1847D6F60` @ `0x1847C6227`。完整静态链：`0x1847C58C0 → 0x1847D6F60 → 0x18003FEF0 → 0x18483A490 → 0x184856010`。
- `0x1847C58C0` 是大型比赛上下文处理函数，清理/重建 `+0x12EE0..+0x12F20` 附近多个动态数组，并调用多种 match/team/player helpers，再进入 `0x1847D6F60`。本轮直接 CALL 扫描未发现它的直接 caller；不排除 indirect function pointer / virtual dispatch / callback 或扫描范围外 caller。因此只称当前已确认 direct-call chain 的上游节点，不认定 top-level Tick。
- 新增目标函数扫描：`0x184709800 → 0x1848B2CD0` @ `0x1848B4A13`；`0x1848BC3F0 → 0x1848B68D0` @ `0x1848B6AC4`。结合 Run 46268837005 现有 caller 证据，两个 helper 都有多个上下文调用者，需逐调用点追踪返回/输出对象，不能称通用 movement integrator。
- 新报告：`FM27_27.1.1_MatchUpdateParentAndSpatialConsumers_Run46269675716_20261129.md`。
- 本轮无动态实验、无 FMF 改动/生成、无胜率结论。

### Run 46270344994 已完成

- Run success；Artifact 15313513038。新增 C5350→C58C0 direct caller，并确认 B2CD0 将 B68D0 输出写入 +1AA0..+1AAF target cache；current XY writer 尚未确认。
- 专项报告：`FM27_27.1.1_MatchStateDispatcherAndTargetCache_Run46270344994_20261129.md`。后续由 Run 46273433077 继续追 C5350 caller 与 +140/+144 writer。


### Run 46270344994：比赛状态调度器与 target cache 机制补充

- Run success；Artifact 15313513038，ZIP SHA-256 `3fed8abbe47249d50efcf563e7b60d4a93d42851c84d73c2d8737369084d2807`。
- 新 direct CALL：`0x1847C5350 → 0x1847C58C0` @ `0x1847C5450`。完整静态链扩展为 `0x1847C5350 → 0x1847C58C0 → 0x1847D6F60 → 0x18003FEF0 → 0x18483A490 → 0x184856010`。
- `0x1847C5350` 按 match state/mode、clock `+0x154EC` 与状态字节 `+0x1556B/+0x1556C` 选择处理分支；state 1 调用 C58C0；处理后更新 state 并遍历 callback/interface list。E3：match-state dispatcher/scheduler candidate；其自身 caller 和最外层 Tick 尚未证明。
- `0x1848B2CD0` 会调用 B68D0 构造 16-byte candidate position，写入 MATCH_PLAYER `+0x1AA0..+0x1AAF`，执行平滑/约束并置 `+0x23E1=1`；`+0x23E0` 参与分支模式控制。该区域是 target-position cache，不是 current XY。
- `0x1848B68D0` 读取 player-like current XY `+0x140/+0x144` 作空间比较，最终写 caller-owned 16-byte output buffer；没有证明它直接写 current XY。
- 新报告：`FM27_27.1.1_MatchStateDispatcherAndTargetCache_Run46270344994_20261129.md`。
- 当前 Run 46273433077 正在执行：扫描 C5350 direct callers，并扫描 `+0x140/+0x144`、target-cache 与 movement-record 字段引用，准备反编译明确 WRITE 候选。


### Run 46273433077：C5350 多入口调用关系已确认

- Run success；Artifact 15315137109；SHA-256 `2284aa0739dd14f95bf7e5fa533ce6b5180ef5ecdcbb5c0c4ec82d2b3ff49929`。
- `0x1847C5350` 收到 16 个 direct CALL sites，来自 9 个 distinct caller functions：`0x180C5CFF0`、`0x180E0A3B0`、`0x180E0B300`、`0x1828C1020`、`0x1828CBE50`、`0x1828CD300`、`0x1832240A0`、`0x183B2B020`、`0x184C28970`。
- `0x180E0A3B0/0x180E0B300` 是 runtime match controller/update path；`0x183B2B020` 是基于 match state/clock 的 state-machine coordinator；`0x1832240A0` 是 phase/event progression；`0x184C28970` 是 context-specific match/event simulation。各路径不能未经动态证据合并成一个 Tick。
- 原始 `+0x140/+0x144` offset sweep 极度嘈杂（+140: 11681 refs / 2063 writes / 1098 funcs），且 first-80 seed 仅按地址排序，已判定不能用于推断 live XY writer。后续工作流移除宽泛 offset sweep，不再重复。
- 狭窄代码区 triage 候选：`0x1842D1EE0`、`0x1847CC0C0`、`0x1847CD7D0`、`0x184BF1290`、`0x184559D70`；均未证实为 MATCH_PLAYER live XY writer。
- 专项报告：`FM27_27.1.1_MatchStateDriverCallers_Run46273433077_20261129.md`。
- 当前 Run 46274355467 将进一步只追上述九个 driver 的 callers，以及五个窄候选 writer 的 callers/decompilation；不再执行宽泛 field-offset scan。


### Run 46274355467：首次确认 MATCH_PLAYER 位置样本写回

- Run success；Artifact 15315851370；SHA-256 `d6287144b1de81f7fd96c73821b8c09200dab49db51a7e054b47c557f00015f0`。
- `0x1847CD7D0` 遍历 match context `+0x14ED8/+0x14EE0` 的 player pointer array，按 match clock `+0x154EC` 从每个 player 的 `+0x180` 四槽环形样本或 `+0x170` 扩展样本缓冲区取值，并写回 player `+0x140/+0x144/+0x148/+0x14C`；同步更新 `+0x220/+0x228/+0x22A` 元数据。
- 关键 direct CALL：`0x1847C58C0 → 0x1847CD7D0` @ `0x1847C59F7`；前一调用为 `0x1847C58C0 → 0x1847D3650` @ `0x1847C59F1`。CD7D0 另由 `0x1842D3910`、`0x180053380`、`0x18007EB10`、`0x1800945C0` 调用。
- E3：已确认 match-player 对象内的位置样本→当前坐标字段写回；未证明最终 Unity Transform/physics/render commit。
- CD7D0 在更新历史样本时调用 `0x184709800`，并在 player loop 后调用多次 `0x1847CE1B0`；样本生产/消费链尚待确认。
- 新报告：`FM27_27.1.1_MatchPlayerPositionWriteback_Run46274355467_20261129.md`。
- 下一重点只定向反编译 `0x1847D3650`、`0x1847CE1B0`，以及差异化 CD7D0 callers；不再执行全模块 offset scan。


### Run 46274820793：C5350 多条 driver 的上游父节点已定位

- Run success；Artifact 15315509048；ZIP SHA-256 `5b8a9866797ca63a262c945f4613efea0ce2575687bbdb4383a7832e9fec9ce9`。
- 新 parent edges：`0x18324F0C0 → 0x1832240A0`；`0x180885130/0x183B31190 → 0x183B2B020`；`0x1805D6F30/0x18324ECB0 → 0x184C28970`；`0x180E5C4C0 → 0x1828C1020`；`0x180C5D6A0 → 0x1828CBE50`；`0x1828CBE50 → 0x1828CD300`；`0x180C4A620/0x180EC4410 → 0x180C5CFF0`。
- `0x180E0A3B0/0x180E0B300` 在 bounded direct-call graph 中仍无 caller，不能称 proven top-level tick。
- 复核既有 `0x184709800` 反编译：在特定对象状态分支中按 team `+0x718` 选择 IP/OOP snapshot `+0x1278/+0x1350`，检查所选 record bit 0，并据此选择传入 `0x1847B9BE0` 的上下文缓冲区（player-context `+0x200` 或 alternate vector）；后续还用 IP/OOP bit 0 与 related-player geometry 改变 sample/assignment metadata。UI PI/TI 名称仍未知。
- 新报告：`FM27_27.1.1_MatchDriverParentsAndPhaseSampleGate_Run46274820793_20261129.md`。
- 下一步只定向反编译 `0x1847D3650`、`0x1847CE1B0`、`0x1847B9BE0`；不重扫旧函数、不做全局 offset scan。


### Run 46275545632：样本轨迹更新与比赛级状态上下文定性

- Run success；Artifact 15314929981；SHA-256 093c4d5fd0b88844c7c4d570a08e013249b9bd5abc3774b819a301db78b3ebad。
- 新报告：[SampleTrackUpdaterAndClockContext](../reverse-engineering/FM27_27.1.1_SampleTrackUpdaterAndClockContext_Run46275545632_20261129.md)。
- D3650 是 match-clock 驱动的比赛级状态/计时上下文更新器，不是坐标样本生成器。
- CE1B0 操作 team/match sample-track 对象（自身 +0x100/+0xF0 buffers、+0xC0..+0xCC 当前样本字段），不是 MATCH_PLAYER；必须与 CD7D0 的 player +0x170/+0x180 buffers 分开。
- CD7D0 对 player 坐标写回结论不变；样本缺失时调用 phase-gated helper 0x184709800。
- 新增下一轮定向 workflow：.github/workflows/fm27-phase-sample-producer-trace.yml，目标仅为 0x184709800/0x1847B9BE0 和有限 callers；状态待核验。
- 下一步追 phase-bit gate 的实际样本生产者，不重复 D3650/CD7D0/CE1B0 主体扫描。


### Run 46277321661：phase-gated sample synthesis 已接入扩展样本写入

- Run success；Artifact 15317081127；SHA-256 ccda6a399d4b6ed75bcc1d1ff0d2e59de126b0fc36981597b701121099bba060。
- 新报告：[PhaseGatedSampleSynthesis](../reverse-engineering/FM27_27.1.1_PhaseGatedSampleSynthesis_Run46277321661_20261129.md)。
- 0x1847B9BE0 已强制创建并反编译：两点 XY 差值→轴向缩放/归一化→二维表 0x1858B6748→16-bit direction code；调用端按 0x168=360 环绕，支持 360-step heading lookup 定性。
- 0x184709800 已确认 phase-aware sample synthesizer：CD7D0 player 路径中 param1=MATCH_PLAYER+0x80；扩展样本 buffer param1+0xF0（base +0x170）写入 0x20-byte sample records，含四个 32-bit 分量及 direction metadata。
- IP/OOP snapshot bit0 在 team phase selector 后选择方向参考向量，调用 B9BE0，返回方向 code 写入 sample record +0x16（E3）。UI PI/TI 语义仍未知。
- 下一步追 subobject +0x200 auxiliary vector 和 alternate vector 的写入/初始化来源，并映射 bit0 到 managed PI/TI；随后闭合 runtime movement/physics/Transform consumer。无动态 toggle、无胜率结论。


### 当前 active：phase direction vector source trace

- Workflow commit 5789053a8530b3d78457407e1fdce999df781c7a；Run 46278083279 in progress：https://github.com/eslaulau/FM27-Exporter/actions/runs/46278083279。
- 只追 phase/direction vector 相关字段 +0x200/+0x280/+0x1A0 和 phase snapshot +0x1278/+0x1350、team phase +0x718；优先反编译 vector writer 与 0x184709800/0x1847B9BE0 的有限 callers。
- 目标是定位辅助向量及 alternate vector 的真实写入源，不重扫 sample synthesizer 主体。


## 2026-11-29：Run 46278793177 完成；方向参考向量对象归属纠正

- Run 46278793177 success；Artifact 15317725291；ZIP SHA-256 `7d7c966abfbeacf710098f7d1cf268e103f7103a6beadaf8b8145247d25613e5`；[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46278793177)。
- 新报告：[FM27_27.1.1_PhaseDirectionVectorWriterCandidateAudit_Run46278793177_20261129.md](FM27_27.1.1_PhaseDirectionVectorWriterCandidateAudit_Run46278793177_20261129.md)。
- 29 个 corrected-VA seeds 中 27 个完成反编译；0x18297EB80 因指令重叠失败，0x18299E640 超时，均属工具限制，不代表函数不存在。
- 重要对象身份纠正：0x184709800 中 `param_1` 为 MATCH_PLAYER+0x80 sample subobject；`param_1+0xE0` 提供 context pointer，`param_1+0xE8` 提供 associated player/context object；方向参考向量实际位于 context pointer 所指对象的 `+0x153F8` 嵌套对象中的 `+0x1A0/+0x200)，不是 MATCH_PLAYER 自身的 +0x200。旧“player auxiliary vector”描述由新报告纠正。
- IP/OOP phase record bit0（由 team +0x718 选择 +0x1278/+0x1350）与 context/related-player 条件共同决定选择嵌套对象 +0x1A0 或 +0x200；所选向量进入 0x1847B9BE0 方向查表，结果进入扩展样本记录 +0x16。UI PI/TI 语义仍未知。
- 0x1847AD440、0x18481A6A0、0x18003FEF0、0x1800408D0、0x1800644B0 是相关空间/阶段消费者；本轮没有确认嵌套向量的 writer/initializer。0x1817D6260 的 +0x200 写入是新分配对象初始化；0x18018C970 的 +0x200 是结构复制中的单字节状态字段；不能作为向量 writer。
- 新增 object-anchored workflow `.github/workflows/fm27-context-direction-vector-writer-trace.yml`。当前 active Run 46280162500：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46280162500)。本轮扫描 +0x153F8 context pointer 与嵌套 +0x1A0/+0x200 及边界 +0x278/+0x27C，筛选同函数上下文引用和向量写入，并追候选 writers 的 direct callers。
- 不重扫 0x184709800/0x1847B9BE0 主体，不重复上一轮全局 offset scan。仍未映射具体 UI PI/TI、未证明 vector 由战术输入写入、未证明 Unity Transform/physics final commit；无动态单变量实验、无胜率结论、未生成/修改 FMF。


## 2026-11-29：nested context spatial record 生命周期已定位

- 新报告：[FM27_27.1.1_NestedContextSpatialReferenceLifecycle_Run46280162500_46280772925_20261129.md](../reverse-engineering/FM27_27.1.1_NestedContextSpatialReferenceLifecycle_Run46280162500_46280772925_20261129.md)。
- Run 46280162500 success / Artifact 15317389095 / SHA-256 `e86401a4eac4ce095982723cc15ac8d12a28028c56e7d9d47f98177976c7cb1f`；Run 46280772925 success / Artifact 15317647388 / SHA-256 `c4dde05a13bae36b6e4a416e73e101ea61509e8a46d9c2384106b23f62859f8c`。
- 0x184C045E0 是 MATCH_CONTEXT+0x153F8 nested object 构造器：分配 0x3B0 bytes，调用 0x184C04C20 初始化，再存入 +0x153F8；0x184BFECC0 是对应析构/释放路径。
- 0x184C04C20 thunk target 0x1977A07B0 的构造体中，调用 0x184C04DA0(new_object+0x1A0) 初始化空间参考记录子对象；0x184C038C0 thunk target 0x197798300 则调用 0x184C039C0(nested+0x1A0) 处理该子对象的版本化 stream/serialization 路径。
- 0x184C03540 在 +0x153F8 为空时构造 nested object，并随后调用 0x184C038C0；对象生命周期已静态闭合。+0x1A0 与 +0x200 更可能是同一组 0x60 stride spatial reference records 的相邻记录，而非两个独立向量：0x1847AD440 按 0x60 stride 索引，0x1847BAC10 选择/读取 +0x1A0 或 +0x200。
- 当前 active Run 46281074280：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46281074280)。仅反编译 0x184C04DA0、0x184C04D60、0x184C039C0 及有限交叉核验函数；不重复字段扫描。
- 尚未映射空间记录到具体阵型/角色/职责/PI/TI；尚无战术 UI 指令因果链、Unity final commit、动态单变量实验或胜率结论；无 FMF 修改。


## 2026-11-29：两条空间参考记录的固定布局已由初始化器确认

- 新报告：[FM27_27.1.1_SpatialReferenceRecordArrayLayout_Run46281074280_20261129.md](../reverse-engineering/FM27_27.1.1_SpatialReferenceRecordArrayLayout_Run46281074280_20261129.md)。
- Run 46281074280 success / Artifact 15317727659 / SHA-256 `31d6b8a055ef0dc53627b01d305906345259c05e117ca996ff87536b5440f6cd`。
- 0x184C04DA0(nested+0x1A0) 将 0xD0 bytes 区域清零，随后初始化 nested +0x270/+0x278/+0x280。零区覆盖两条相邻的 0x60-byte records：record0 +0x1A0..+0x1FF，record1 +0x200..+0x25F，另含 0x10 bytes。
- +0x278/+0x27C 被空间消费者用作 bounds/limits；+0x280 初始化为两个 -1.0f sentinel。具体 UI 语义未知。
- 0x184C039C0 通过 stream vtable +0x28 处理 +0x1A0 子对象，调用 0x180182AB0(stream,nested+0x260) 与 0x180182B50(nested+0x1A0,stream)。实际 stream helper 和 match setup 值来源待追。
- 当前 active Run 46281472696：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46281472696)，有限反编译 0x180182AB0、0x180182B50、0x184C056A0、0x184C04DE0、0x184C03950、0x184C03CE0 等；不重做 broad scan。
- 仍未映射这些记录到 formation/role/duty/PI/TI，也无动态实验、胜率或 FMF 修改。


## 2026-11-29：空间参考记录序列化字段已拆到 6×3 分量

- 新报告：[FM27_27.1.1_SpatialReferenceRecordStreamLayout_Run46281472696_20261129.md](../reverse-engineering/FM27_27.1.1_SpatialReferenceRecordStreamLayout_Run46281472696_20261129.md)。
- Run 46281472696 success / Artifact 15318486534 / SHA-256 `94ab4604553827246be1faa61a840596d48133521c473ea538e1cf0860e92423`。
- 0x180182B50 对 record0（nested+0x1A0）读取/写入 18 个 32-bit 值：6 组，每组 3 个分量，内存步长 0x10；record1（nested+0x200）由 0x184C039C0 以同样字段模式处理。每条记录大小 0x60。
- nested+0x260 另有 3 个 32-bit 分量，由 0x180182AB0 处理；+0x270..+0x284 为 bounds/state 字段。
- 已知结构为两个固定 0x60-byte spatial records，每条含六个 3-component values；具体六项语义、record0/record1 的 side/phase 含义均未知。不能猜成六个球员位置或两套阵型。
- 当前 active Run 46281869342：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46281869342)，仅追 0x184C04DA0/0x184C039C0/0x184C03540/0x180182B50 等的直接调用者和 stream source；不重做 offset scan。
- 仍未找到用户战术输入→记录值的写入链；无 PI/TI/role mapping、无动态实验/胜率结论、无 FMF 修改。


## 2026-11-29：记录构造/序列化直接调用链已闭合；正在追 stream owner

- 新报告：[FM27_27.1.1_SpatialRecordLifecycleCallerGraph_Run46281869342_20261129.md](../reverse-engineering/FM27_27.1.1_SpatialRecordLifecycleCallerGraph_Run46281869342_20261129.md)。
- Run 46281869342 success / Artifact 15318263951 / SHA-256 `2b843853dac91f87747e1119d7c3f1c3ba61723f68583f37b638ceaaca4acf94`。
- 0x184C04DA0 的唯一直接调用者是构造 thunk target 0x1977A07B0；0x184C039C0 的唯一直接调用者是 stream thunk target 0x197798300。0x184C03540 调用 0x184C038C0，后者再调用 0x184C039C0；记录 stream helpers 0x180182AB0/0x180182B50 均只由 0x184C039C0 调用。
- 0x184C03540 有 13 个直接调用者，详见报告；这些 caller 将用于定位 param_2 的 concrete stream object/vtable +0x28 实现。
- 当前 active Run 46282202987：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46282202987)，只反编译 13 个 0x184C03540 callers、2 个 0x184C045E0 callers 和相关 stream/context routines；不做 offset scan。
- 尚无 formation/role/duty/PI/TI 写入映射；无动态实验/胜率结论、无 FMF 修改。


## 2026-11-29：stream caller 路径已拆解，下一步锁定 vtable +0x28

- 新报告：[FM27_27.1.1_SpatialRecordStreamCallerAudit_Run46282202987_20261129.md](../reverse-engineering/FM27_27.1.1_SpatialRecordStreamCallerAudit_Run46282202987_20261129.md)。
- Run 46282202987 success / Artifact 15318781552 / SHA-256 `0216d0f34180cf696a48e377c37ee32032240ce6f4071031a689ba00530d0615`；19 个目标函数全部反编译成功。
- 0x184C03540 的 13 个 callers 都把 stream object/wrapper 传入同一上下文序列化/加载路径。0x1807E67C0 是一条明确的 binary-buffer 路径：创建 stream wrapper，检查 32-bit header `0x2E706B6D`（little-endian bytes `mkp.`），再将 stream object 传给 0x184C03540。暂不推断该格式就是 tactic 文件。
- 其他 callers 包含 0x180C67B80、0x180E09020、0x180E0B620、0x180E0DFC0、0x1822B7830、0x1822BA360、0x1828188C0、0x1828C2280、0x1828C4D80、0x1828CCDF0、0x1918F2DE0；0x180C5CFF0 单独标记为 test/setup-oriented。
- 当前 active Run 46282546960：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46282546960)，有限反编译 0x181497AD0/AF0、0x180F3F7E0、0x180C08DD0、0x1800C62B0、0x1834C3E60 等 stream factory/wrapper，锁定 vtable slot +0x28 的实现；不做 offset scan。
- 尚无 stream source → tactic UI 输入映射；无动态实验/胜率结论、无 FMF 修改。


## 2026-11-29：stream wrapper vtable 已定位，待解 +0x28 目标

- 新报告：[FM27_27.1.1_SpatialRecordStreamWrapper_Run46282546960_20261129.md](../reverse-engineering/FM27_27.1.1_SpatialRecordStreamWrapper_Run46282546960_20261129.md)。
- Run 46282546960 success / Artifact 15318582966 / SHA-256 `a568cd04dc73c797ef06e35490668bcf7920831ae090cbfc8dd1247a406ea277`；19 个函数全部成功反编译。
- 0x180F3F7E0 thunk target 0x189EB8930 初始化 stream wrapper，写入 vtable `0x184C3FDC8`，并保存 wrapped stream pointer。
- 0x181497AF0 使用该 wrapper 的 vtable slot +0x28 读取 1/2/4-byte header fields；0x184C039C0 使用同一 slot 传输空间记录字段。slot +0x28 是当前具体字节传输入口，但目标函数指针尚未解出。
- 当前 active Run 46282925711：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46282925711)，Ghidra script 读取 vtable 0x184C3FDC8 的多个 slot，优先解 +0x28 并反编译目标；不做 offset scan。
- 不将 `mkp.` 推断为 tactic 文件；无 UI PI/TI mapping、无动态实验/胜率结论、无 FMF 修改。


## 2026-11-29：stream wrapper +0x28 已解析为有界内存读取

- 新报告：[FM27_27.1.1_StreamWrapperVtable_Run46282925711_20261129.md](../reverse-engineering/FM27_27.1.1_StreamWrapperVtable_Run46282925711_20261129.md)。
- Run 46282925711 success / Artifact 15318941803 / SHA-256 `6c521005dd77f113348f07b18f8b5397007c715c13f78cb99a0ba6ab82670130`。
- vtable 0x184C3FDC8 的 slot +0x28 → 0x180F3F830：从 underlying buffer 按 cursor 复制指定字节、检查长度并推进 cursor；+0x18 → 0x180F3F8A0 为 seek；+0x10 返回 cursor。
- 0x1807E67C0 创建的 underlying stream object 使用 vtable 0x184CA69A8；object +0x10 接收 descriptor param_3+0x20 的 buffer pointer，object +0x18 接收 param_3[6] 的 length。wrapper 只负责读取这段内存。
- 当前 active Run 46283253829：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46283253829)，解 underlying vtable 0x184CA69A8 的 +0x08/+0x10 getters，并追 0x1807E67C0 的 direct callers，找到 descriptor param_3 的上游 owner；不做 offset scan。
- 仍未确定 buffer 内容是否为战术输入；无 UI PI/TI mapping、无动态实验/胜率结论、无 FMF 修改。


## 2026-11-29：底层 buffer descriptor 已定位；优先转向 IP/OOP snapshot 写入者

- 新报告：[FM27_27.1.1_SpatialRecordBufferSourceTrace_Run46283253829_20261129.md](../reverse-engineering/FM27_27.1.1_SpatialRecordBufferSourceTrace_Run46283253829_20261129.md)。
- Run 46283253829 success / Artifact 15319605011 / SHA-256 `4a665ff0abe07855526fb7f5ecc2446eb2196a98a40c442ced36456800e5395a`。
- underlying vtable 0x184CA69A8：+0x08→0x1807E7E30 返回 object+0x10 buffer pointer；+0x10→0x1807E7E40 返回 object+0x18 length；+0x18→0x1800E85E0 no-op。确认底层是 pointer/length memory buffer descriptor。
- 0x1807E67C0 将 param_3+0x20 写入 underlying object+0x10，将 param_3[6] 写入 object+0x18；direct callgraph 未找到 0x1807E67C0 的直接 caller（caller seed 空），说明可能由间接注册/回调调用，不能据此判断无引用。此 stream 路径暂时封存，后续如需要再做函数指针/注册表 xref。
- **更贴近战术状态的当前主线**：复用旧 offset scan，针对 MATCH_PLAYER+0x1278/+0x1350 的高信号 writers 做定点反编译：0x18006BB00（11 次 +0x1278 写入）、0x18006FFF0（11 次 +0x1350）、0x180072B20（两字段写入）、0x182AF75C0（动态索引 +0x1278）、0x1833E5060（掩码更新 +0x1278）。
- 当前 active Run 46283638508：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46283638508)，只 decompile phase snapshot writers/consumers/callers，不做 offset scan。
- 尚未确认上述 writers 的对象身份、UI 指令含义和战术输入来源；无动态实验/胜率结论、无 FMF 修改。


## 2026-11-29：空间记录流已追到 descriptor 与内存缓冲区；原始调用者仍待定位

- 新报告：[FM27_27.1.1_SpatialRecordBufferDescriptorPath_Run46283253829_46283980630_20261129.md](../reverse-engineering/FM27_27.1.1_SpatialRecordBufferDescriptorPath_Run46283253829_46283980630_20261129.md)。
- Run 46283253829 / Artifact 15319605011 / SHA-256 4a665ff0abe07855526fb7f5ecc2446eb2196a98a40c442ced36456800e5395a；Run 46283980630 / Artifact 15318789736 / SHA-256 3e9f167c65496dded62b3a70afeb9f09b993aaf31e09b44062522fe8eaf386c0。
- 重要更正：direct-callgraph 的 OUT_CALL 是所选函数向外调用的 callee；IN_CALL 才是 direct caller。Run 46283253829 只有 19 条 OUT_CALL、0 条 IN_CALL，caller seed 文件为空。因此并未找到 0x1807E67C0 的 direct callers；此前将 19 个 OUT_CALL 解释为 callers 的记录作废。
- 0x1807E67C0 接收 descriptor param_3：+0x10 是 buffer pointer，+0x18 是 buffer length；创建 descriptor object vtable 0x184CA69A8，字段 +0x10/+0x18 保存 pointer/length。
- 0x180F3F7E0 创建 stream wrapper（vtable 0x184C3FDC8，wrapper+0x18 持有 descriptor object）；slot +0x28 → 0x180F3F830 bounded read。parser 检查 little-endian magic 0x2E706B6D（字节 mkp.），再调用 0x184C03540 处理 match-context stream。
- 0x1807E6610 是下游 cache/asset processing 路径，维护两个 0x1E10 object slots；不等于 descriptor 原始生产者。
- 当前 active Run 46284143210：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46284143210)，通过 Ghidra references 查找 0x1807E67C0/0x184C03540/0x1807E6610 的 code/data/function-pointer xrefs；另有 Run 46283638508 追 IP/OOP phase snapshot writers。
- 未证明 descriptor/buffer 来自 tactic UI；无 formation/role/duty/PI/TI mapping、动态实验、胜率结论或 FMF 修改。


## 2026-11-29：球队 11 槽位数据已连接到球员 IP/OOP 阶段快照

- 报告：[FM27_27.1.1_IPOOPTeamSlotToMatchPlayerSnapshot_Run46283638508_20261129.md](../reverse-engineering/FM27_27.1.1_IPOOPTeamSlotToMatchPlayerSnapshot_Run46283638508_20261129.md)。
- Run 46283638508 success / Artifact 15319063619 / SHA-256 \`b15797188c83dfe4bc704c890637cd861af7b364d9fbbd74054a2414b4f8dff5\`。
- IP 表：team/tactical object +0x1938，11 records，stride 0x48；record +0x00 dword → MATCH_PLAYER +0x1278/+0x12C0，record +0x40 qword → player +0x12B8/+0x1300。
- OOP 表：team/tactical object +0x1C58，11 records，stride 0x48；remap +0x1FBC；record +0x00 dword → player +0x1350/+0x1398，record +0x40 qword → player +0x1390/+0x13D8。
- 0x18006BB00 是 IP bulk propagation，0x18006FFF0 是 OOP bulk propagation；两者共同由 0x184C26A00 refresh orchestrator 调用。0x180072B20 是 per-player refresh，按 player slot +0x23F1 读取对应 team records。
- 当前 active：Run 46284143210（loader xrefs）；Run 46284925285 / 46284918853（扩展 tactical instruction/role trace，含字段扫描 +0x1938/+0x1C58/+0x22D8..+0x22E4 和已确认 writers/helpers）。
- 目前只证明 team slot record → phase snapshot 的静态数据流；记录内部具体 role/duty/PI/TI 语义和 UI 上游 writer 仍待证实。无动态实验、胜率结论或 FMF 修改。


## 2026-11-29：team slot +0x40 qword 与 IP/OOP role-duty compact fields 已接上

- 新报告：[FM27_27.1.1_TeamSlotRoleDutyBitfieldBridge_Run46284925285_20261129.md](../reverse-engineering/FM27_27.1.1_TeamSlotRoleDutyBitfieldBridge_Run46284925285_20261129.md)。
- Run 46284925285 success / Artifact 15319663376 / SHA-256 \`9689bf7188a926b9429d9906faaca853e0b3d8da0cd98bf30ace2b839cffadda\`。
- IP table record +0x40（team +0x1978 + slot*0x48）经 bulk refresh 写到 MATCH_PLAYER +0x12B8/+0x1300；OOP table record +0x40（team +0x1C98 + mapped_slot*0x48）写到 +0x1390/+0x13D8。
- 已知 native writer 0x180103A10 将同一对 phase-specific qwords作为 role/duty bitfield carrier：IP role mask 0x3FB7B49A90FDEFF → 0x180104760 → +0x22D8；IP duty mask 0x6E00000（另有 bit0x22 special case）→ +0x22DC；OOP role mask 0x3FFBF81FFFFF → 0x1801043B0 → +0x22E0；OOP duty mask 0x406E00000 → +0x22E4。完整 enum/compact mapping 已由 Run34 与 TSV 记录，不重复研究。
- 这建立了 team slot +0x40 qword → MATCH_PLAYER role/duty carrier fields → compact IDs 的强结构桥；0x18484D320 等调用点的具体参数指针身份将在下一轮直接反编译闭合。
- +0x00 dword 仍是另一组 phase snapshot，0x184709800 使用 bit0 选空间参考向量；不要与 +0x40 role/duty qword 混淆。
- 0x182B57BA0 另发现 0x48-stride instruction collection 和双字节 option pairs，通过静态查表改 bitset 并调用 per-player helpers；PI/TI/combined semantics 未确认。
- 当前 active Run 46285846965：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46285846965)，针对 +0x1938/+0x1978/+0x1C58/+0x1C98/+0x1FBC 的候选 writers/builders 反编译和 caller graph；Run 46285304580 仍在追通用 loader code/data xrefs（次优先级）。
- 无具体 PI/TI pair→UI mapping、无动态单变量实验/胜率结论、无 FMF 修改。


## 2026-11-30：11-slot IP/OOP tactical table mutation contract 已拆解

- 新报告：[FM27_27.1.1_TeamTacticalSlotMutationAndConsumption_Run46286369330_20261130.md](../reverse-engineering/FM27_27.1.1_TeamTacticalSlotMutationAndConsumption_Run46286369330_20261130.md)。
- Run 46286369330 success；Artifact 15319923280；SHA-256 `81c0e32de198b250002f3132839d8933ee4e4b01f9d807a18262102a611e950a`。
- IP table = team+0x1938；OOP table = team+0x1C58；每张表 11 records，stride 0x48。record +0x00 是 32-bit selector/key；record +0x40 是 64-bit option/role-duty carrier。
- 0x184848060 (IP) / 0x1848484F0 (OOP) 是真实 slot mutators：按 slot*0x48 寻址；接受 selector+0x08 qword pair list，selector 匹配后将 qword 写入 record+0x40；无匹配时按 slot/category 规则构造 fallback bits。IP/OOP 使用不同 allowed masks。
- 0x18484D320 消费 IP 表；0x184969440 消费 OOP 表，OOP consumer 按 MATCH_PLAYER+0x23F1 找 player slot，再读取 selector 和 qword。0x180069A30 将两张表的 reset、normalization、consumer 调用编排在 tactical refresh path。
- 0x1800773F0 / 0x18007DBA0 分别对 IP/OOP +0x40 carrier 执行 bitfield normalization/propagation；不是 selector/value 的唯一源头。
- 当前 active Run 46287380710：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46287380710)，反编译 0x1800982C0、0x181BCA6D0、0x1828AB4C0、0x1834690B0、0x18012D9C0、0x181BCE1A0、0x1828AB8B0 等直接 manager callers，闭合 pair-list param_3 来源。
- 次级 active Run 46285304580：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46285304580)，继续追 spatial record loader 的 indirect/function-pointer refs。
- 当前已连接 slot +0x40 carrier → MATCH_PLAYER phase-specific fields → 0x180103A10 compact role/duty IDs；UI 选项文字和 bit 语义仍未逐项确认。
- 无动态单变量 match intervention、无胜率结论、无 FMF 修改。


## 2026-11-30：11-byte role selector → slot option scoring chain 已闭合到评分器入口

- 新报告：[FM27_27.1.1_RoleSelectorConversionAndPerSlotOptionScoring_Run46287380710_20261130.md](../reverse-engineering/FM27_27.1.1_RoleSelectorConversionAndPerSlotOptionScoring_Run46287380710_20261130.md)。
- Run 46287380710 success；Artifact 15320627192；SHA-256 `3e0478d31450b1cc8656ea9a54799cb219be2863546c068f93bef18954d2c570`。
- IP 0x181BCA6D0 / OOP 0x181BCE1A0 均接收 11-byte signed compact input（有效域 -15..+11），通过 0x184F1A9FC 的 27-entry dword lookup 转成 selector IDs，写入各自 0x48-stride slot record +0x00。
- IP path 随后 reset/normalize，再调用 0x1800982C0(slot 0..10)；OOP path 调用 0x18012D9C0 per-slot option filter（decomp visible calls 0..9；slot10 handling需核对完整控制流）。
- 0x1800982C0 / 0x18012D9C0 读取 selector +0x00 和 carrier +0x40，按 selector 过滤允许的 option bits，并在必要时重建/规范化。
- 0x1828AB4C0 遍历 11 slots，取得 player/role scoring context（virtual +0x678），枚举 selector 允许的候选 bits，调用 0x181C50090 打分，保留最高分并写入 slot +0x40。
- 这连接了 compact input → selector lookup → per-slot allowed option → scoring → option qword；+0x40 继续连接之前的 MATCH_PLAYER phase propagation 与 0x180103A10 compact role/duty IDs。具体 UI role labels / PI/TI bits 尚未逐项解码。
- 当前 active Run 46287888083：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46287888083)，提取 0x184F1A9FC 27-entry lookup values，并追 0x181BCA6D0/0x181BCE1A0 的 direct callers 与输入数组 producer。
- 无动态单变量比赛实验、无胜率结论、无 FMF 修改。


## 2026-11-30：27-entry selector lookup 已导出，IP/OOP 输入在同一源记录中配对

- 新报告：[FM27_27.1.1_RoleSelectorLookupAndPairedInputProvenance_Run46287888083_20261130.md](../reverse-engineering/FM27_27.1.1_RoleSelectorLookupAndPairedInputProvenance_Run46287888083_20261130.md)。
- Run 46287888083 success；Artifact 15320661757；SHA-256 `fd338450e54e7f94e250d9f5de7c9a846ce4166e63c19b30fefb2e283affbf5c`。
- VA 0x184F1A9FC 的 27-entry dword lookup 已提取；索引 = signed input +15，输入范围 -15..+11。精确映射见报告表格，不能把输出 selector dword 直接命名为 UI role。
- 0x180645370 解析 0x30-stride source records，同一 record 内 IP 11-byte input 在 +0x10，OOP 11-byte input 在 +0x1B；同一处理分支依次调用 0x181BCA6D0(local,record+0x10,...) 与 0x181BCE1A0(local,record+0x1B)。这是 paired IP/OOP source record 的直接证据。
- 其他入口：0x1800975C0 从候选 11-byte arrays 中选择后调用 IP converter；0x181BCA2A0 初始化 manager 后调用 converter；0x183C17190 从 manager/tree 取 11-byte data；0x1802B1B00 存在 type/key-gated structured-data decode branch，经 0x1821493B0 解码后把 11-byte local buffer 交给 IP converter。该结构解析路径的外层格式/文件身份仍未证实。
- 0x1828B51C0 按 param_4/param_5 flags 调用 0x1828AB4C0 / 0x1828AB8B0，构成 IP/OOP score-based option selection 的 orchestration。
- 当前 active Run 46288363318：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46288363318)，拆解 0x181C50090 score function、IP/OOP scorer、1828B51C0 orchestrator 和 structured parser helpers。
- 无具体 UI role/duty/PI/TI label 映射，无动态单变量比赛实验/胜率结论，无 FMF 修改。


## 2026-11-30：IP/OOP 角色选项解析算法已分开

- 新报告：[FM27_27.1.1_IPOOPRoleOptionScoringAlgorithms_Run46288363318_20261130.md](../reverse-engineering/FM27_27.1.1_IPOOPRoleOptionScoringAlgorithms_Run46288363318_20261130.md)。
- Run 46288363318 success；Artifact 15321062849；SHA-256 `7117f5a6d8729b9779f0090ad3cd8d60338c8c11f11f45b042a6d3ed4db38feb`。
- 共用编排器 0x1828B51C0 通过 param_4/param_5 分别触发 IP 0x1828AB4C0 与 OOP 0x1828AB8B0；两者算法不同。
- IP 0x1828AB4C0 枚举 0..57 候选 option bits，按 selector 生成 allowed mask，对每个候选调用 0x181C50090 并取最高分，写入 slot +0x40。
- 0x181C50090 组合 selector-dependent base rating（0x181758940/0x181758FE0）、可选 0x181003950 suitability、多个 player metadata/trait flags 与 selector-dependent adjustments；返回整数分数。精确属性/系数名待 helper 解码。
- OOP 0x1828AB8B0 不调用 0x181C50090；它建立 11-slot player context，使用 0x181003950(mode=2)比较候选 suitability、解决 slot conflict，再构造 OOP qword 并写入 +0x40。
- 0x1802B1B00 structured decode branch 经 0x1821493B0 构建 11-byte array 后交给 IP converter；raw tag constants 只保留数值，外层文件身份未证明。
- 当前 active Run 46288907410：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46288907410)，拆解 0x181003950、0x181C67680、0x181758940/FE0、0x1818602F0，并核对 compact enum bridge。
- 无 UI role/duty/PI/TI 名称映射、无动态单变量比赛实验/胜率结论、无 FMF 修改。


## 2026-11-30：role suitability scorer 底层属性选择与评分组件已拆解

- 新报告：[FM27_27.1.1_RoleSuitabilityScoreComponents_Run46288907410_20261130.md](../reverse-engineering/FM27_27.1.1_RoleSuitabilityScoreComponents_Run46288907410_20261130.md)。
- Run 46288907410 success / Artifact 15321630500 / SHA-256 `8f2dbfaaee3b6e8f844cd35e35f88a20e8627d8f201f69ae33d48b8dac4b4df8`。
- 0x181758940 将 selector bitmask 映射到 0..14 属性索引，并在选中的属性中取最大值；0x181758FE0 读取所选属性值，对部分索引根据关联属性阈值执行调整。具体属性名/顺序仍待 constructor/population/string metadata 映射。
- 0x181C50090 是 IP candidate scoring path：结合 selector-selected attribute value、0x181003950 suitability score、角色/球员上下文虚函数属性（原始 IDs 0x42/0x3B/0x41/0x3E/0x3F）、selector mask group、contextual rank 和关系修正，最终返回 1..200 bounded score。不是简单线性权重表。
- 0x181C67680 是另一层 suitability comparator：调用两次 0x181C50090 并结合属性/selector context 做比值与修正。
- 0x1818602F0 先查 param+0xA8 byte-key→rank lookup，缺失时对 keys 0x18/0x19/0x04/0x01 使用上下文 fallback；不得先命名为 PI/role。
- IP/OOP 分离仍成立：IP 0x1828AB4C0 使用 0x181C50090 给候选 option bits 评分；OOP 0x1828AB8B0 使用 0x181003950 suitability 排序/冲突处理。
- 下一步：追 15 属性上下文构造/填充和字符串/enum 表；解析虚函数 attribute IDs 与 selector mask bit groups；追 0x1818602F0 lookup population/key source；再连接 option bits 到 behavior consumers/UI labels。无新 active run，作为本次卡顿恢复后的检查点。
- 尚无具体 UI role/duty/PI/TI label mapping；无动态单变量 match intervention、无胜率结论、无 Unity final commit 证明、无 FMF 生成/修改。


## 2026-11-30：selector → 15-slot suitability profile 的内部映射已定位

- 新报告：[FM27_27.1.1_RoleSuitabilityRatingProfileAndScoreComponents_Run46288907410_20261130.md](../reverse-engineering/FM27_27.1.1_RoleSuitabilityRatingProfileAndScoreComponents_Run46288907410_20261130.md)。
- Run 46288907410 success；Artifact 15321630500；SHA-256 `8f2dbfaaee3b6e8f844cd35e35f88a20e8627d8f201f69ae33d48b8dac4b4df8`。
- 0x181758940 将 selector dword 的有效 bits 映射到 15-entry profile index，并从 profile 中选取 rating 最大的索引；0x181758FE0 按 index 读取 profile +0x08..+0x16 的 byte ratings，部分索引有邻接字段阈值修正。
- 0x181C50090 的 IP score path 已明确：virtual +0x340 获取 profile → 0x181758940 选 index → 0x181758FE0 读 rating → base score，再结合 0x181003950 suitability 与 player/context modifiers。
- 0x181003950 是 IP/OOP 共用 suitability evaluator；mode 2 通过 virtual +0x40 取得候选特定评分，并加入年龄/球员状态/上下文修正，结果 clamp 到 1..200。OOP 0x1828AB8B0 使用它做候选比较和冲突处理。
- 0x181C67680 是 IP alternate scoring mode，复用 profile helpers 和 0x181C50090，并组合额外虚函数评分。
- 0x1818602F0 是 key/value metadata resolver，当前只记录 key 0x61/99 和 metadata ID 分支，不赋予 UI 名称。
- 注意：+0x00 selector dword 与 +0x40 role/duty qword 是不同字段；不要把 selector 的 bit 直接按 RoleDutyCompactIds.tsv 解码。+0x40 carrier 的精确 role/duty bits 仍由该 TSV 映射。
- 当前 active Run 46289445355：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46289445355)，追 virtual +0x340 profile producer/15-byte profile constructor 与 0x181003950 的 direct callers。
- 未确认 15 个 profile bytes 的人类可读名称；无 PI/TI UI bit 映射、无动态比赛实验/胜率结论、无 FMF 修改。


## 2026-11-30：PI/TI 指令应用链进入定向拆解（并行任务）

- 依据 Run 46284925285 的既有静态证据，0x182B57BA0 遍历 0x48-byte instruction records 和 2-byte instruction/option pairs；使用两组静态 lookup tables（VA 0x185055108，33×0x18；VA 0x1850554F8，17×0x18）做类别/选项校验，再调用 per-player helpers 0x1828BED60、0x1828BDF20、0x1828BEA20、0x1828BD9C0。
- 新 active Run 46289739916：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46289739916)。该 workflow 将从 DLL 导出两张静态表的指针/计数/条目，并反编译 instruction applier、per-player helpers、PI/TI manager 和 behavior candidate gates。
- 同时保留 active Run 46289445355：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46289445355)，继续追 15-byte suitability profile 的构造来源。两个任务互不重复。
- 目标是把每个 instruction ID + option ID 映射到具体 UI PI/TI，再连到实际行为门控；在表内容与字符串/枚举证据闭合前，不猜 UI 名称。


## 2026-11-30 增量：原生 PI/TI lookup 与 applier 已建立 UI crosswalk

- Run 46289739916 success；Artifact 15321661839，SHA-256 `fe5649ae7e516865d5841d4467e56c02abe96ed7ff0d564442721fcdd3fa8907`。
- 原生 33-entry team instruction table 与 fm-ta catalog 的 29 个已定义 team instruction groups 完全匹配；原生 17-entry player instruction table 与 17 个 player instruction groups 完全匹配。类别/选项 UI 中文标签可从 catalog 精确映射。
- `0x182B57BA0` 区分 0x48-stride team/per-player instruction records；team record 使用 native_bit table 和 +0xE0 bitset；per-player record 按 player slot 将 PI option pair 分流到 IP/OOP 11-slot arrays，调用四个不同 helpers。
- IP PI 类别为 index 0..10、15、16；OOP PI 类别为 index 11..14（逼抢、盯人、铲抢、指定盯防）。此为当前静态 applier 路由，不等于已证明每个选项的行为效果。
- 详细映射见 [NativeInstructionOptionTablesAndApplier](../reverse-engineering/FM27_27.1.1_NativeInstructionOptionTablesAndApplier_Run46289739916_20261130.md)。
- 未解决：9 个 direct callers 的 record producer/manager identity；team +0xE0 bitset consumers；四个 helpers 与 team +0x1938/+0x1C58 及 MATCH_PLAYER phase fields 的同对象证明；具体 behavior consumer 和动态实验。


## 2026-11-30 最新状态

- **已完成**：Run 46290582738。确认 `0x182BBECD0` append 0x48-stride event records；`0x182BBF7A0` removes matching records；`0x1803F6FC0` filters/flushes pending records；这些路径刷新 `0x182B57BA0`。
- **已完成**：`0x1842F4F90` 将 player slot update 送入 `0x180103A10`；后者把两条 phase-specific 0x48 records 同步到 MATCH_PLAYER，并刷新 IP/OOP role/duty compact IDs `+0x22D8/+0x22DC/+0x22E0/+0x22E4`。
- **已完成**：`0x18484D320`、`0x184969440` 读取 11-slot tactical state，构建后续 candidate/evaluation contexts；`0x18484D320` 有 11 个 player snapshot refresh callsites。
- **进行中**：Run 46331585455，目标为 event payload helper `0x181BD4A80`、alternate IP/OOP helper callers `0x183C24A90/0x183C23E70/0x1848443C0/0x184844CCD`，以及额外 MATCH_PLAYER snapshot callers。Artifact 待生成。
- **未完成**：PI option bit→具体 slot flag→具体 movement/action candidate behavior 的一一对应；TI bitset downstream consumers；动态单变量 match intervention；胜率验证。
- 不重复原生 33/17 表和 catalog crosswalk，不重复 compact role/duty enum mapping，不生成/修改 FMF。


## 2026-11-30 最新状态：target-cache update 与 PI slot writer

- **已完成**：Run 46261766193（Artifact 15310602233）。完整反编译 `0x1832240A0` 确认 match update 路径会调用 `0x1848B2CD0` 生成 16-byte target vector，写入球员 `+0x1AA0..+0x1AAF`、设置 `+0x23E1`，并更新 match context `+0x12E98/+0x12E70` selected-player pointer。
- **历史复核**：Run 46261766193 的 +0x140/+0x144 field scan 不是 current-XY writer 的最终证据；Run 46274355467 已确认 `0x1847CD7D0` 写 MATCH_PLAYER `+0x140..+0x14C`，Run 46277321661 已闭合 phase-gated sample path。
- **已完成**：Run 46331585455（Artifact 15338486459）。`0x181BD4A80` 写入 manager per-player 11-slot record `+0x118+slot*0x48`；`0x183C24A90` 与 `0x183C23E70` 接入 alternate IP/OOP helper paths；`0x1848443C0` 访问 team IP slots 与 option carrier。
- **未解决**：`0x181BB5620`（11 callsites）和 `0x18064E000` record producer payload；manager `+0x118`、team `+0x1938`、MATCH_PLAYER phase record 的对象身份连续性；PI option bit→行为消费者。
- **已完成**：Run 46332387871，八个 SIMD 候选已分类，没有新 current-XY writer；已作为补充审查关闭。
- **下一优先级**：追 PI record source accessors、paired IP/OOP selector input outer owners 与 phase bit0 managed source；坐标后的 physics/Transform consumer 为后续链。静态结果不能当作行为因果或胜率证据。


## 2026-11-30 记忆核对纠正：current-XY writer 已有历史 E3 证据

- 更早的 Run 46274355467 已确认 `0x1847CD7D0` 从 MATCH_PLAYER sample/ring/extended buffer 读取样本，并写回 `+0x140/+0x144/+0x148/+0x14C`；Run 46277321661 已闭合 phase bit0 影响方向参考向量、direction lookup 和扩展样本 metadata，再由 CD7D0 写回坐标。
- 因此“寻找第一个 +0x140 写入者”已完成，不得作为未解决任务。尚未完成的是 phase bit0 与具体 managed PI/TI/UI option 的映射、spatial reference vector 的上游写入来源，以及坐标样本更新后的 physics/Unity Transform 消费链。
- Run 46261766193 本轮重新核验属于历史 Artifact re-audit，不是新坐标写回发现；报告中的 8 个 SIMD stores 仅保留为补充 E1 候选。
- Run 46332387871 已在本轮启动，为补充性候选审查；不得让其取代 PI/TI serialization 和 phase-vector source 的主线。


## 2026-11-30 补充候选审查结束 / PI producer 主线启动

- **已完成**：Run 46332387871（Artifact 15338761970）。八个 +0x140 SIMD candidates 全部反编译；没有新 MATCH_PLAYER coordinate writer。`0x180186270/0x180188410` 是对象构造器，`0x1800F7C20` 是块初始化，`0x1973E26D0` 是 generic context clone；`0x1847CD7D0` 仍是已确认的 current-coordinate writer。
- **补充线索**：`0x180188410` 被 `0x184C045E0` 两次调用，可能帮助核对 nested-context subobject construction，但不能直接认定为 spatial record writer。
- **进行中**：Run 46332808384（workflow commit `4cec7713f6fda6c475c5262327494e05a4003848`），只追 PI record producers `0x181BB5620` / `0x18064E000` 和 paired IP/OOP selector input callers；不重复静态表和 converter 主体。
- **当前优先级**：managed PI/TI/role input → team slot/phase snapshot → phase bit/vector/sample behavior；坐标之后的 physics/Unity Transform consumer 为后续链，不再寻找首个坐标写入者。


## 2026-11-30：PI record producer 已闭合到 source accessor 层

- **已完成**：Run 46332808384（Artifact 15339090577）。`0x181BB5620` 确认为 11-slot IP/OOP record synchronizer：IP accessor `0x181BB5F50` → manager `+0x118`；OOP accessor `0x181BB6220` → manager `+0x438`，并使用 `+0x79C..+0x7A6` 11-byte remap。source group index 范围 0..2，语义未命名。
- **已确认**：`0x181BD4A80` 有 13 个 direct callsites：11 来自 bulk synchronizer `0x181BB5620`，1 来自 structured-data parser `0x18064E000`，1 来自 `0x1842F4F90` event update path。
- **已确认**：`0x18064E000` 解析结构化输入，`0x181A9E510` 准备记录、`0x181A9F3B0` 映射 slot index，再调用 `0x181BD4A80`。bounded direct caller 未找到，可能为 indirect/callback path。
- **paired selector input**：`0x180645370` 的 callers 为 `0x180400750`（两处）与 `0x1805D3BF0`；`0x1800975C0` caller 为 `0x180094020`；`0x181BCA2A0` callers 为 `0x182F69E40` 与 `0x18328FB20`。
- **进行中**：Run 46333178254（workflow commit `e7bc890a9c442f44cb5a8f224515f6ea9207fd04`），追 IP/OOP source accessors、bulk synchronizer callers、paired selector input outer owners 及 structured parser helpers。
- **未解决**：source group 语义、UI option label、paired 11-byte input owner、phase bit0 managed source、slot records 到 phase snapshots 的完整对象身份映射。静态证据尚未证明行为/胜率因果。


## Run 46333178254 状态刷新

- GitHub Actions 已由 queued 进入 **in_progress**；当前正在执行 11 个定向函数的 Ghidra decompilation，direct-call graph 与 Artifact 尚待完成。

## 2026-11-30 架构审计：修正研发优先级

**当前最高优先级：目标 build 的原版详细比赛仿真入口，而不是继续无边界追 PI/TI 内部 bit。** 完整审计见 [项目架构与逆向必要性审计](PROJECT_ARCHITECTURE_AND_RESEARCH_PRIORITY_AUDIT_20261130.md)。

- `fm-ta` 已有 IP/OOP 双阶段参数目录、权限校验与 FMF 生成；不需要重建生成器。
- `fm-tactics-lab-` 已有双阶段战术板、FMF 导入、原版详细比赛模拟、同 seed A/B、批量比赛和结果统计；但当前 v1112 adapter 明确锁定 `27.0.1+2494687`，reference DLL SHA-256 `f79b0a3413dd0e3f461b0afbc3ff397003f4a26d7525a30717428de6a8b91196`。
- Exporter 当前研究 build 是 `27.1.1+2511875`。尚未证明 Lab adapter 能在该 build、用户独立 ARTIFACT 版及 Steam 关闭条件下运行。旧 build 模拟结果不得用于当前 build 战术结论。
- **判断**：不需要完整映射所有 PI/TI bit 或追完 Unity Transform 才开始第一轮实验。先解决模拟器 build/platform 兼容，随后核验实际实验使用的双阶段输入，再用同 seed 控制变量 A/B。
- Run 46333178254 completed/success，Artifact 15339200952，SHA-256 `b46aef2b300aece198acf8be6d0488c473a9ef2ad9bb0cbc3c9cbc880851b5f0`；两个 source accessors 与两个 parser helpers 未能反编译，`0x18328FB20` timeout。该支线暂停，不重复同样 function-not-found 研究。
- 仍无 E4 动态单变量因果实验、无 E5 独立样本胜率结论；没有本轮新 FMF。
