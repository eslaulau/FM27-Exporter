# 原生比赛引擎逆向研究索引

本目录保存 FM27 原生引擎的函数级报告、字段追踪、运行时数据和历史分析。它是证据档案，不是每次开发都要从头执行的扫描任务清单。

## 开始研究前

1. 阅读 [项目章程](../project/PROJECT_CHARTER.md) 和 [证据标准](../project/EVIDENCE_STANDARDS.md)。
2. 查看 [当前项目状态](../project/PROJECT_STATUS.md) 与 [研究资产登记](../project/ASSET_REGISTER.md)。
3. 查看 [CHAT_HANDOFF](../project/CHAT_HANDOFF.md) 中的已知函数、Artifact 和未解决问题。
4. 搜索本目录是否已有目标函数、字段、调用者、消费者和反编译结果。
5. 只有现有静态/动态证据无法回答明确问题时，才设计增量扫描。

## 研究主题入口

| 主题 | 代表报告 | 研究目标 |
|---|---|---|
| 战术输入传播 | FM27_27.1.1_TacticalInputPropagation_Run46227159290_20261129.md | 从战术设置进入原生对象的路径 |
| 输入到行为 | FM27_27.1.1_TacticalInputToBehavior_Run46228652662_20261129.md | 将输入路径连接到行为计算 |
| 参数向量与 slot modifier | FM27_27.1.1_Run36_ParameterVectorAndSlotModifier_Map_20261129.md | index→MATCH_PLAYER 字段、slot modifier bit→字段改动 |
| Tactical input → behavior gates | FM27_27.1.1_TacticalInputPropagation_Run46227159290_20261129.md、FM27_27.1.1_TacticalInputToBehavior_Run46228652662_20261129.md | IP/OOP phase record、PI manager、role/PI candidate aggregator 和 phase/space gates |
| PI/role gate → candidate position | FM27_27.1.1_TacticalInputToPositionConsumer_Run46228652662_20261129.md | 0xA8F70 输出 flag 经 0x48B68D0 转为 candidate position offset |
| Candidate position → target cache | FM27_27.1.1_CandidatePositionToTargetCache_Run56_20261129.md | 0x48B2CD0 写 MATCH_PLAYER+0x1AA0..+0x1AAF；match-level selection、direction 与 PI/spatial consumers |
| 角色职责 | FM27_27.1.1_RoleDutyFieldWriters_Run32_20261129.md、FM27_27.1.1_RoleDutyAndParameterPipeline_Run34_20261129.md | compact ID、写入字段和调用点 |
| 行为候选/评分 | FM27_27.1.1_ActionContextRoleScoring_Run31_20261129.md、FM27_27.1.1_ActionCandidateScoring_Run23_20261129.md | 候选生成、上下文和评分 |
| 移动/空间 | FM27_27.1.1_MovementActionChain_Run56_20261128.md、FM27_27.1.1_CandidatePipeline_PressingGeometry_20261128.md | 空间采样、位置和移动行为 |
| 方向分布/evaluator | FM27_27.1.1_Run_46115767659_CandidateMovementMechanics_20261128.md | Run #7/#8 已确认 11-slot modifier、parameter evaluator、curve table 和 related-player blend |
| 射门决策 | FM27_27.1.1_ShotActionDecision_Run46234414817_20261129.md、FM27_27.1.1_GoalShotDecision_RegistryAndShotResultGate_20261129.md | 射门选择与结果门控 |
| XG/结果结构 | FM27_27.1.1_XGExpectedGoalsSchema_Run46216732243_20261129.md | 结果指标结构和统计边界 |

以上是入口示例，不代表每条链已经完整或达到 E5。

## 历史日志与原始产物

- PROJECT_PROGRESS_LOG.md：持续历史日志，保留原始记录，不作为简洁交接入口。
- FM27_27.1.1_CHAT_HANDOFF_20261129.md：历史交接快照；当前交接以 docs/project/CHAT_HANDOFF.md 为准。
- Ghidra 脚本、workflow Artifacts 和反编译文件按原始 run 保留。新增报告必须登记 build、模块 hash、run ID、Artifact 和证据等级。

## 命名与结论

报告标题应描述研究对象/机制和 run，不用模糊的“最终结论”命名。报告必须区分已确认、推断、未知和下一步。函数地址必须明确 RVA/VA 及其适用 build。


## 2026-11-29 Target cache / movement record 边界复核

- 新增报告：[FM27_27.1.1_TargetCacheVsMovementRecordBoundary_Run56_20261129.md](FM27_27.1.1_TargetCacheVsMovementRecordBoundary_Run56_20261129.md)。
- Run #56 的 `0x182B05590` 复制例程分别调用 `0x1842D2570(param_1+0x1BB0,param_2+0x1BB0,param_3)`，并独立复制 `+0x1AA0/+0x1AA4/+0x1AA8/+0x1AAC`；只证明两块状态分别维护，不证明彼此转换。
- Run #36 的 `0x1842D3910` 在 `0x1842D4C4C` 调用 `0x182AFB290`，首参来自 team 集合指针；callee 本体未在旧 Artifact 中导出，不能推断其 target-cache/Transform 语义。
- 新增 `DecompileNativeFunctionSeeds.java` 与 workflow `fm27-target-cache-live-commit.yml`，只反编译五个函数：`0x182AFB290`、`0x182AFBD40`、`0x1842D58E0`、`0x182B08DF0`、`0x1842D3910`。本轮提交后 Actions 状态和 Artifact 尚未核验。
- 证据等级：字段复制 E3；tick call relation E2；target cache → current XY/Transform 未确认；胜率效果未验证。
- 下一步：先核验新增 run；取得 callee 本体后，以对象身份追 `+0x1AA0`、`+0x1BB0` 和 `+0x140/+0x144` 的直接读写，再接 managed PI/TI enum/serialization。

- Target cache / movement record：见 [边界复核报告](FM27_27.1.1_TargetCacheVsMovementRecordBoundary_Run56_20261129.md)。Run #36 进一步确认 `0x1842D3910` 在调用 `0x182AFB290` 后可能写入类型 `0x11` 的 match record；callee 本体未知。新增 workflow 已加入 `+0x140/+0x144` 等 11 个字段偏移的定向引用扫描，run / Artifact 待核验。

## 2026-11-29 Live XY / target-cache field-reference scan

- 新报告：[FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md](FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md)。
- Run 46260000574 成功；扫描 144,876 个 runtime functions、4,279 个候选函数、15,886 条确认内存操作数。
- `0x182AFB290` 反编译后定性为球员筛选/排序，读取 `+0x140/+0x144` 但不写回坐标。
- `0x184865900` 同基址读取 current XY 并写 target cache，是下一轮优先反编译目标。扩展 run 46261766193 的状态以 GitHub Actions 为准。

## 2026-11-29 补充：same-player movement record → target cache

- Run 46261766193 Artifact 15310602233 已确认 `0x1832240A0` 将同一球员 `+0x1BB0` 作为参数传给 `0x1848B2CD0`，并将返回的 target vector 写回同一球员 `+0x1AA0..+0x1AAF`，再更新 match-context selected-player pointers。
- `0x1828D1650` 写 `+0x1BB0..+0x1BBC` 并设置 `+0x1C64=0x5858` 后调用 `0x180045AC0`；后者已加入下一轮定点反编译。
- 当前证据证明 movement record → target-cache calculation 的输入关系（E3），不证明物理/Transform commit。

## 2026-11-29 补充：movement-record consumer 候选收敛

- Run 46262462851 已反编译 `0x180045AC0`；该函数不直接读取 `+0x1BB0/+0x1C64/+0x1AA0`，不能当作 movement-record consumer。
- `0x18481A6A0` 的 +0x1BB0 写入属于 Advanced Shot Zone caller context。
- 下一轮定点目标：`0x180107910`、`0x1848BC3F0`、`0x1848E7EF0`、`0x1848EFBC0`；Run 46263274771 已排队。

## 2026-11-29 补充：movement output builder

- Run 46263274771 已定性 `0x1848BC3F0`（role/phase → spatial candidate vector）、`0x1848E7EF0`（空间/状态 bool gate）、`0x1848EFBC0`（movement record → caller-owned output buffer）。
- `0x1848EFBC0` 尚未证明将输出写入 physics/Transform；下一步必须追直接 caller。
- 新增 `scripts/ghidra/TraceNativeCallGraph.java`，Run 46263959158 已运行以导出直接 caller/callee。

## 2026-11-29 补充：direct caller 追踪工具修正

- Ghidra `-noanalysis` 导入下的 ReferenceManager callgraph 输出为空，不可作为无 caller 的证据。
- 使用 `scripts/engine_analysis/scan_native_direct_callgraph.py` 从 PE runtime-function 表和 Capstone 指令流导出真实 direct CALL edges。
- Run 46265851411 已成功完成 field scan 和 direct-call scan，当前反编译 movement output caller seeds。

## 2026-11-29 补充：movement output direct callers

- Run 46265851411 确认 `0x1848EFBC0` 的直接调用者是 `0x18485B2B0`、`0x184862CB0`、`0x18487FE80`。
- `0x18487FE80` 是 role/phase/spatial candidate gate，七处调用 EFBC0；Run 46266902145 已确认 `0x184865900` 在两处直接调用它。
- 详见报告第 10 节。

## 2026-11-29 补充：movement output upstream coordinator

- Run 46266902145 发现 `0x184865900` 直接调用 `0x18487FE80`、`0x18485B2B0`、`0x1848E7EF0`，是多个 movement-output 分支的共同上游候选（E2）。
- 其自身及其他 parent callers 正在 Run 46267413018 中定向反编译。

## 2026-11-29 补充：per-player orchestration upstream

- Run 46266902145 确认 `0x184865900` 直接调用 `0x18487FE80` 两次，并调用 `0x18485B2B0` 两次。
- `0x184865900` 读取 current XY、更新 target cache，按 role/phase/spatial 分支调用候选 gate。
- 主链继续收敛为 `0x184865900 → 0x18487FE80 → 0x1848EFBC0`；仍需追 caller 的 parent 和最终 live XY/Transform commit。

## 2026-11-29 补充：outer player-state dispatchers

- Run 46267413018 确认 `0x180148310` 与 `0x184856010` 是 `0x184865900` 的直接上游。
- 当前 tactic/role/phase → spatial candidate 链已上溯至外层状态解码和 match/player phase coordinator。
- 详见报告第 12 节。

## 2026-11-29 补充：phase-state conditional transition

- `0x184856010` 在 `0x184865900` 返回 2 时更新 player pointer/clock state 并调用 `0x180148310`。
- `0x180148310` 再 dispatch 到 `0x184865900` 或 `0x18485CA40`。
- 详见报告第 13 节；返回码 2 尚未解释为移动结果。

## 2026-11-29 补充：player-list batch/update drivers

- Run 46268142526 确认 `0x18483A490`、`0x184850710`、`0x180096E00`、`0x1842D7AC0` 调用 `0x184856010`。
- 两个 batch driver 都逐球员读取/复制 `+0x1BB0) movement record；四条路径中 `0x18483B820`、`0x18483CDD0` 是 +0x1BB0 的近端消费者。
- 详见报告第 14 节。

## 2026-11-29 补充：player-update branch parents

- Run 46268559972 找到四个 batch/update drivers 的直接上游：`0x18003FEF0`、`0x1847DDD40`、`0x1842D3910`、`0x180096270`。
- 四条静态分支均进入 `0x184856010)，但尚无动态证据证明它们属于同一 tick execution。
- 详见报告第 15 节。


## 2026-11-29 补充：movement-record phase spatial consumers

- 新报告：[FM27_27.1.1_MovementRecordPhaseSpatialConsumers_Run46268837005_20261129.md](FM27_27.1.1_MovementRecordPhaseSpatialConsumers_Run46268837005_20261129.md)。
- Run 46268837005 Artifact 15312848841：`0x18483CDD0` 选择 IP/OOP phase record 并消费多组 bit masks，与 current XY、related-player movement-record fields、candidate-position/target helpers 一起决定 spatial relationship/assignment 状态。
- E3 机制证据，不是已命名的具体 PI/TI 效果，也不是 live XY/Transform commit；无动态胜率实验。


## 2026-11-29 补充：match update orchestrator

- 新报告：[FM27_27.1.1_MatchUpdateOrchestrator_Run46269159762_20261129.md](FM27_27.1.1_MatchUpdateOrchestrator_Run46269159762_20261129.md)。
- Run 46269159762 确认 `0x1847D6F60 → 0x18003FEF0 → 0x18483A490 → 0x184856010`；上游函数维护 match clock、双队 player list 和 phase/event 状态。
- `0x1847D6F60` 的 direct caller 未定位，故仅标记为 match-level scheduler candidate，不称顶层 Tick。


## 2026-11-29 补充：match update parent and spatial consumers

- 新报告：[FM27_27.1.1_MatchUpdateParentAndSpatialConsumers_Run46269675716_20261129.md](FM27_27.1.1_MatchUpdateParentAndSpatialConsumers_Run46269675716_20261129.md)。
- Run 46269675716 确认 `0x1847C58C0 → 0x1847D6F60 → 0x18003FEF0 → 0x18483A490 → 0x184856010`。C58C0 未找到 direct caller，可能由间接调度进入；top-level tick 未证明。
- Run 46270344994 已完成并新增专项报告；C5350→C58C0 已确认，B2CD0 写入 +1AA0 target cache；Run 46273433077 正在追 C5350 caller 与 +140/+144 writer。


## 2026-11-29 补充：match-state dispatcher 与 target cache

- 新报告：[FM27_27.1.1_MatchStateDispatcherAndTargetCache_Run46270344994_20261129.md](FM27_27.1.1_MatchStateDispatcherAndTargetCache_Run46270344994_20261129.md)。
- Run 46270344994 确认 `0x1847C5350 → 0x1847C58C0 → 0x1847D6F60 → 0x18003FEF0 → 0x18483A490 → 0x184856010`；C5350 按 match state/mode/clock dispatch，最外层 caller 仍未知。
- B2CD0 通过 B68D0 构造 candidate vector 并写 `MATCH_PLAYER+0x1AA0..+0x1AAF` target cache；B68D0 读取 current XY `+0x140/+0x144`，但只写 caller output buffer。两者都不是已证实的 live XY commit。
- Run 46273433077 正在补 C5350 callers 和 `+0x140/+0x144` 明确 WRITE references。


## 2026-11-29：C5350 multi-driver trace

- 新报告：[FM27_27.1.1_MatchStateDriverCallers_Run46273433077_20261129.md](FM27_27.1.1_MatchStateDriverCallers_Run46273433077_20261129.md)。
- Run 46273433077 确认 C5350 有 16 incoming direct CALL sites / 9 caller functions；关键 caller 包括 runtime controller、match state machine、phase/event progression 和 context event simulation。
- 原始 +140/+144 全模块 offset sweep 误报严重，已废弃 first-80 writer seed 策略；下一 workflow 不再做该扫描。
- Run 46274355467 只追 driver parents 和五个窄候选 writer，不做无关扫描。


## 2026-11-29：Match-player position writeback

- 新报告：[FM27_27.1.1_MatchPlayerPositionWriteback_Run46274355467_20261129.md](FM27_27.1.1_MatchPlayerPositionWriteback_Run46274355467_20261129.md)。
- `0x1847CD7D0` 已确认按 match clock 从 player sample buffer 取样并写回 `MATCH_PLAYER+0x140..+0x14C`；C58C0 在 D3650 之后调用 CD7D0。
- Transform/physics/render commit 仍未证明；下一步仅追 D3650、CE1B0 与差异化 CD7D0 callers。


## 2026-11-29：Match-driver parent tree / phase-gated sample

- 新报告：[FM27_27.1.1_MatchDriverParentsAndPhaseSampleGate_Run46274820793_20261129.md](FM27_27.1.1_MatchDriverParentsAndPhaseSampleGate_Run46274820793_20261129.md)。
- C5350 多个 execution context 的 immediate parents 已定位；runtime controller owner 仍有未知 indirect entry。
- `0x184709800` 根据 IP/OOP snapshot bit0 选择传给 `0x1847B9BE0` 的 context buffer，证明 phase bit 进入 sample/spatial behavior 路径；UI 语义未知。
- 下一步只定向反编译 D3650、CE1B0、B9BE0。


## 2026-11-29：Sample-track updater 与 phase-gated producer

- 新报告：[FM27_27.1.1_SampleTrackUpdaterAndClockContext_Run46275545632_20261129.md](FM27_27.1.1_SampleTrackUpdaterAndClockContext_Run46275545632_20261129.md)。
- Run 46275545632 Artifact 15314929981（SHA-256 093c4d5fd0b88844c7c4d570a08e013249b9bd5abc3774b819a301db78b3ebad）。
- D3650 是 match-level clock/state updater；CE1B0 是 sample-track object history updater，不能与 MATCH_PLAYER 的 +170/+180 缓冲区混同；CD7D0 的 player position writeback 结论维持。
- 下一项窄范围任务：反编译/强制识别 184709800 与 1847B9BE0，确认 IP/OOP phase bit0 选定上下文的真实 sample producer。


## 2026-11-29：Phase-gated sample synthesis

- 新报告：[FM27_27.1.1_PhaseGatedSampleSynthesis_Run46277321661_20261129.md](FM27_27.1.1_PhaseGatedSampleSynthesis_Run46277321661_20261129.md)。
- Run 46277321661 Artifact 15317081127，SHA-256 ccda6a399d4b6ed75bcc1d1ff0d2e59de126b0fc36981597b701121099bba060。
- 0x184709800 已定性为 phase-aware time-indexed sample synthesizer；0x1847B9BE0 为二维方向量化 lookup；IP/OOP phase bit0 选择方向参考向量，其 direction code 写入 MATCH_PLAYER 扩展样本记录 +0x16。
- 下一步追辅助向量写入源并完成 bit0 managed PI/TI mapping；之后继续追 sample 到 runtime movement/Transform consumer。


## 当前 active：phase direction vector source trace

- Run 46278083279 in progress；workflow `.github/workflows/fm27-phase-direction-vector-source.yml`。
- 仅扫描 +0x200/+0x280/+0x1A0 与 phase refs +0x1278/+0x1350/+0x718，筛选 vector writer 并反编译有限 caller 集；结果待 Artifact 核验。


## 2026-11-29：Corrected phase direction vector object identity

- 新报告：[FM27_27.1.1_PhaseDirectionVectorWriterCandidateAudit_Run46278793177_20261129.md](FM27_27.1.1_PhaseDirectionVectorWriterCandidateAudit_Run46278793177_20261129.md)。
- Run 46278793177 / Artifact 15317725291（SHA-256 `7d7c966abfbeacf710098f7d1cf268e103f7103a6beadaf8b8145247d25613e5`）完成 corrected-VA decompilation；27/29 成功。
- 纠正：0x184709800 的方向参考向量不是 MATCH_PLAYER 子对象 +0x200；它们位于 `MATCH_PLAYER+0x80 → +0xE0 context pointer → context +0x153F8 nested object → +0x1A0/+0x200`。
- IP/OOP phase snapshot bit0 与 context/related-player 条件共同选择两个 nested vectors；B9BE0 量化方向并把 code 写入 extended sample record +0x16。UI PI/TI 名称仍未知。
- 尚无嵌套向量 writer/initializer。当前 active：[Run 46280162500](https://github.com/eslaulau/FM27-Exporter/actions/runs/46280162500)，object-anchored workflow `fm27-context-direction-vector-writer-trace.yml`。
- 不重复 broad offset scan 或 709800/B9BE0 主体；无动态实验、无胜率结论、无 FMF 修改。


## 2026-11-29：Nested context spatial reference record lifecycle

- 新报告：[FM27_27.1.1_NestedContextSpatialReferenceLifecycle_Run46280162500_46280772925_20261129.md](FM27_27.1.1_NestedContextSpatialReferenceLifecycle_Run46280162500_46280772925_20261129.md)。
- Runs 46280162500 / 46280772925 成功，Artifacts 15317389095 / 15317647388；对象构造、初始化入口和版本化 stream 路径已定位。
- 0x184C045E0 分配 0x3B0 nested object 并存入 context+0x153F8；0x184C04C20 调用 0x184C04DA0 初始化 nested +0x1A0 子对象；0x184C038C0 调用 0x184C039C0 处理该子对象的版本化 stream。
- +0x1A0/+0x200 很可能是 0x60 stride spatial reference records 的相邻槽位；0x1847AD440 与 0x1847BAC10 的消费路径支持此解释。精确布局等待 helper decompile。
- 当前 active：[Run 46281074280](https://github.com/eslaulau/FM27-Exporter/actions/runs/46281074280)，仅追 0x184C04DA0/0x184C04D60/0x184C039C0。
- 尚未映射具体 PI/TI 或阵型/角色输入；无动态实验/胜率结论，无 FMF 修改。


## 2026-11-29：Two fixed spatial reference records identified

- 新报告：[FM27_27.1.1_SpatialReferenceRecordArrayLayout_Run46281074280_20261129.md](FM27_27.1.1_SpatialReferenceRecordArrayLayout_Run46281074280_20261129.md)。
- Run 46281074280 / Artifact 15317727659 confirms two adjacent 0x60-byte records at nested context +0x1A0 and +0x200. 0x184C04DA0 zeroes their 0xC0-byte payload plus 0x10 bytes, then sets bounds/sentinel fields.
- 0x184C039C0 processes the subobject through stream helpers 0x180182AB0 and 0x180182B50; values are still zero at constructor time, so actual nonzero source remains open.
- 当前 active：[Run 46281472696](https://github.com/eslaulau/FM27-Exporter/actions/runs/46281472696)，只反编译 stream 和 match setup helpers。
- 尚未映射具体阵型/角色/PI/TI；无动态实验/胜率结论。


## 2026-11-29：Spatial record stream field layout

- 新报告：[FM27_27.1.1_SpatialReferenceRecordStreamLayout_Run46281472696_20261129.md](FM27_27.1.1_SpatialReferenceRecordStreamLayout_Run46281472696_20261129.md)。
- Run 46281472696 / Artifact 15318486534 确认 record0/record1 各 0x60 bytes；每条有六组 3×32-bit 值，组步长 0x10。额外三分量字段位于 nested+0x260。
- 0x180182B50 处理 record0；0x184C039C0 处理 record1 和 bounds/state；0x180182AB0 处理 +0x260。字段值的具体含义和来源仍未知。
- 当前 active：[Run 46281869342](https://github.com/eslaulau/FM27-Exporter/actions/runs/46281869342)，仅追直接调用者与 stream source，不重复 offset scan。


## 2026-11-29：Record lifecycle direct callers

- 新报告：[FM27_27.1.1_SpatialRecordLifecycleCallerGraph_Run46281869342_20261129.md](FM27_27.1.1_SpatialRecordLifecycleCallerGraph_Run46281869342_20261129.md)。
- Run 46281869342 / Artifact 15318263951 确认 0x184C04DA0 仅由 constructor target 调用，0x184C039C0 仅由 stream target 调用；0x184C03540 有 13 个直接调用者。
- 当前 active：[Run 46282202987](https://github.com/eslaulau/FM27-Exporter/actions/runs/46282202987)，反编译这些 callers，定位 concrete stream owner；不重复 offset scan。


## 2026-11-29：Stream caller and binary buffer path

- 新报告：[FM27_27.1.1_SpatialRecordStreamCallerAudit_Run46282202987_20261129.md](FM27_27.1.1_SpatialRecordStreamCallerAudit_Run46282202987_20261129.md)。
- Run 46282202987 / Artifact 15318781552 decompiled 19 functions; 13 direct callers feed stream wrappers to 0x184C03540.
- 0x1807E67C0 creates a stream wrapper, checks magic 0x2E706B6D (`mkp.` bytes), then deserializes the nested context object. The file format meaning is not inferred.
- 当前 active：[Run 46282546960](https://github.com/eslaulau/FM27-Exporter/actions/runs/46282546960)，追 stream factory 和 vtable+0x28 implementation。


## 2026-11-29：Stream wrapper vtable identified

- 新报告：[FM27_27.1.1_SpatialRecordStreamWrapper_Run46282546960_20261129.md](FM27_27.1.1_SpatialRecordStreamWrapper_Run46282546960_20261129.md)。
- Run 46282546960 / Artifact 15318582966 confirms stream wrapper vtable 0x184C3FDC8; slot +0x28 is the byte-transfer operation used by both header and spatial record serialization.
- 当前 active：[Run 46282925711](https://github.com/eslaulau/FM27-Exporter/actions/runs/46282925711)，读取 vtable slots 并反编译 +0x28 concrete target。


## 2026-11-29：Stream wrapper read method resolved

- 新报告：[FM27_27.1.1_StreamWrapperVtable_Run46282925711_20261129.md](FM27_27.1.1_StreamWrapperVtable_Run46282925711_20261129.md)。
- Run 46282925711 / Artifact 15318941803 confirms wrapper vtable +0x28 = 0x180F3F830, a bounded memory-buffer read; wrapper vtable +0x18 is seek.
- Underlying stream object vtable 0x184CA69A8 stores buffer pointer at +0x10 and length at +0x18; upstream descriptor remains unresolved.
- 当前 active：[Run 46283253829](https://github.com/eslaulau/FM27-Exporter/actions/runs/46283253829)，追 underlying getters 和 descriptor source callers。


## 2026-11-29：Underlying buffer getters and tactical phase writer pivot

- 新报告：[FM27_27.1.1_SpatialRecordBufferSourceTrace_Run46283253829_20261129.md](FM27_27.1.1_SpatialRecordBufferSourceTrace_Run46283253829_20261129.md)。
- Run 46283253829 confirms underlying memory-stream vtable 0x184CA69A8: +0x08 returns buffer pointer; +0x10 returns length. 0x1807E67C0 direct incoming callgraph empty; likely indirect dispatch, so this generic buffer path is parked.
- 当前 active：[Run 46283638508](https://github.com/eslaulau/FM27-Exporter/actions/runs/46283638508)，优先反编译 IP/OOP phase snapshot +0x1278/+0x1350 的高信号 writer candidates。


## 2026-11-29：Buffer descriptor path and corrected caller interpretation

- 报告：[FM27_27.1.1_SpatialRecordBufferDescriptorPath_Run46283253829_46283980630_20261129.md](FM27_27.1.1_SpatialRecordBufferDescriptorPath_Run46283253829_46283980630_20261129.md)。
- 0x1807E67C0 receives a descriptor whose +0x10/+0x18 fields are buffer pointer/length, wraps it through 0x180F3F7E0, and parses a stream with 0x184C03540.
- 0x184CA69A8 is the descriptor vtable; 0x184C3FDC8 is the stream wrapper vtable; wrapper slot +0x28 reaches bounded reader 0x180F3F830.
- Important correction: OUT_CALL edges are outgoing callees, not callers. Run 46283253829 found no IN_CALL to 0x1807E67C0; its original descriptor producer remains unknown.
- Active: [Run 46284143210 xrefs](https://github.com/eslaulau/FM27-Exporter/actions/runs/46284143210) and [Run 46283638508 phase snapshot writers](https://github.com/eslaulau/FM27-Exporter/actions/runs/46283638508).


## 2026-11-29：Team IP/OOP slot records feed live player snapshots

- 报告：[FM27_27.1.1_IPOOPTeamSlotToMatchPlayerSnapshot_Run46283638508_20261129.md](FM27_27.1.1_IPOOPTeamSlotToMatchPlayerSnapshot_Run46283638508_20261129.md)。
- IP team table +0x1938 and OOP table +0x1C58 (both 11 records, 0x48 stride) now statically map to MATCH_PLAYER phase snapshots. OOP uses remap +0x1FBC.
- 0x18006BB00 / 0x18006FFF0 are the bulk IP/OOP writers; 0x184C26A00 refreshes both; 0x180072B20 performs per-player refresh.
- Active expanded tactical trace: [Run 46284925285](https://github.com/eslaulau/FM27-Exporter/actions/runs/46284925285) / [Run 46284918853](https://github.com/eslaulau/FM27-Exporter/actions/runs/46284918853).
- Specific role/duty/PI/TI field meanings remain open pending the source/converter trace.


## 2026-11-29：Team slot role/duty bitfield bridge

- 报告：[FM27_27.1.1_TeamSlotRoleDutyBitfieldBridge_Run46284925285_20261129.md](FM27_27.1.1_TeamSlotRoleDutyBitfieldBridge_Run46284925285_20261129.md)。
- IP table qword lane +0x1978 → MATCH_PLAYER +0x1300; OOP +0x1C98 → +0x13D8. These same phase-specific fields are role/duty bitfield carriers processed by the already-known 0x180103A10 converter writer.
- Current active source-writer trace: [Run 46285846965](https://github.com/eslaulau/FM27-Exporter/actions/runs/46285846965).
- Separate 0x182B57BA0 instruction collection path now identified for PI/TI tracing; option-pair semantics remain unresolved.


## 2026-11-30：Tactical slot record mutation chain

- 新报告：[FM27_27.1.1_TeamTacticalSlotMutationAndConsumption_Run46286369330_20261130.md](FM27_27.1.1_TeamTacticalSlotMutationAndConsumption_Run46286369330_20261130.md)。
- Run 46286369330 / Artifact 15319923280 确认 11-slot IP/OOP table 的 +0x00 selector 与 +0x40 option qword 契约，stride 0x48。
- 0x184848060/0x1848484F0 负责 per-slot 更新；0x18484D320/0x184969440 分别消费 IP/OOP 表；0x180069A30 编排刷新；0x1800773F0/0x18007DBA0 做 bitfield normalization。
- 当前 active：[Run 46287380710](https://github.com/eslaulau/FM27-Exporter/actions/runs/46287380710)，追 mutator manager callers 与 pair-list param_3 来源。
- 当前阶段已经进入 tactical table mutation，不再重复空间记录的基础扫描；尚未完成 UI enum/PI/TI 字符串映射和动态结果验证。


## 2026-11-30：Compact role selector and per-slot option scoring

- 新报告：[FM27_27.1.1_RoleSelectorConversionAndPerSlotOptionScoring_Run46287380710_20261130.md](FM27_27.1.1_RoleSelectorConversionAndPerSlotOptionScoring_Run46287380710_20261130.md)。
- 0x181BCA6D0 / 0x181BCE1A0 把 11 个 signed bytes（-15..+11）经 0x184F1A9FC lookup 转成 slot selector dwords。
- 0x1800982C0 / 0x18012D9C0 对每个 slot 的 selector 过滤 +0x40 option carrier；0x1828AB4C0 调 0x181C50090 评分候选 bits，写入最高分 option。
- 当前 active：[Run 46287888083](https://github.com/eslaulau/FM27-Exporter/actions/runs/46287888083)，导出 lookup 表并追输入数组 producer。
- UI role/duty/PI/TI 映射与动态验证尚未完成。


## 2026-11-30：Selector lookup and paired IP/OOP input provenance

- 新报告：[FM27_27.1.1_RoleSelectorLookupAndPairedInputProvenance_Run46287888083_20261130.md](FM27_27.1.1_RoleSelectorLookupAndPairedInputProvenance_Run46287888083_20261130.md)。
- 0x184F1A9FC 的 27-entry selector lookup 已导出，输入为 signed byte -15..+11；精确映射见报告。
- 0x180645370 的 0x30-stride source record 同时携带 IP 11 bytes (+0x10) 和 OOP 11 bytes (+0x1B)，分别调用两个 phase selector converters。
- 0x1828B51C0 orchestration 调用 0x1828AB4C0 / 0x1828AB8B0；当前 active：[Run 46288363318](https://github.com/eslaulau/FM27-Exporter/actions/runs/46288363318) 解析底层 scorer 0x181C50090。
- UI labels/PI/TI semantics 仍待 enum/string mapping 和 behavior consumers 验证。


## 2026-11-30：IP/OOP role-option scoring algorithms

- 新报告：[FM27_27.1.1_IPOOPRoleOptionScoringAlgorithms_Run46288363318_20261130.md](FM27_27.1.1_IPOOPRoleOptionScoringAlgorithms_Run46288363318_20261130.md)。
- IP 0x1828AB4C0 对最多 58 个候选 option bits 调 0x181C50090 评分并取最高分。
- OOP 0x1828AB8B0 是另一套 11-slot candidate/player ranking + conflict resolution 算法，使用 0x181003950，不调用 IP scorer。
- 当前 active：[Run 46288907410](https://github.com/eslaulau/FM27-Exporter/actions/runs/46288907410)，拆评分 helper 与 compact enum bridge。
- 不将分数函数直接解释为战术指令；UI labels 和 match behavior consumers 仍待映射。


## 2026-11-30：Role suitability score components

- 新报告：[FM27_27.1.1_RoleSuitabilityScoreComponents_Run46288907410_20261130.md](FM27_27.1.1_RoleSuitabilityScoreComponents_Run46288907410_20261130.md)。
- Run 46288907410 / Artifact 15321630500 拆出 selector mask→15 属性索引→最大属性选择，以及部分属性的关联阈值调整。
- IP scorer 0x181C50090 综合属性值、0x181003950 suitability、上下文虚函数属性、selector groups 与 rank modifiers；OOP pipeline 仍独立。
- 具体属性名称、enum/UI labels 和行为消费者尚未映射；下一步追属性上下文构造及 lookup table population。


## 2026-11-30：Selector-to-suitability profile

- 新报告：[FM27_27.1.1_RoleSuitabilityRatingProfileAndScoreComponents_Run46288907410_20261130.md](FM27_27.1.1_RoleSuitabilityRatingProfileAndScoreComponents_Run46288907410_20261130.md)。
- 0x181758940 将 selector bits 映射到 15-slot profile index 并选最大 rating；0x181758FE0 读取 profile byte rating。
- 0x181C50090 通过 virtual +0x340 获取 profile，结合 0x181003950 和 player/context modifiers 评分；OOP 也使用 0x181003950 做候选比较。
- 当前 active：[Run 46289445355](https://github.com/eslaulau/FM27-Exporter/actions/runs/46289445355)，追 profile producer 与 15-byte field source。
- selector +0x00 与 role/duty carrier +0x40 不可混淆。


## 2026-11-30：PI/TI option mapping workstream

- Prior evidence locates the collection applier at 0x182B57BA0 and per-player helpers 0x1828BED60 / 0x1828BDF20 / 0x1828BEA20 / 0x1828BD9C0.
- Active Run 46289739916 extracts static option tables at 0x185055108 and 0x1850554F8 and decompiles application helpers.
- Parallel active Run 46289445355 traces role suitability profile fields.
- Do not guess UI labels until instruction/option IDs are mapped to verified strings/enums.


## 2026-11-30：Instruction slot writer and target-cache live-XY audit

- [FM27_27.1.1_InstructionRecordSlotAndAlternatePIHelpers_Run46331585455_20261130.md](FM27_27.1.1_InstructionRecordSlotAndAlternatePIHelpers_Run46331585455_20261130.md)：Run 46331585455 / Artifact 15338486459；per-player instruction slot writer `0x181BD4A80`、alternate IP/OOP helper paths、team IP slot option carrier interactions。
- [FM27_27.1.1_TargetCacheLiveXYWriterCandidates_Run46261766193_20261130.md](FM27_27.1.1_TargetCacheLiveXYWriterCandidates_Run46261766193_20261130.md)：Run 46261766193 / Artifact 15310602233；`0x1832240A0` match-update target-cache refresh and selected-player pointer path rechecked; coordinate writer was later confirmed as `0x1847CD7D0` in Run 46274355467.
- Supplemental audit [Run 46332387871](https://github.com/eslaulau/FM27-Exporter/actions/runs/46332387871) completed; eight candidates classified and no new MATCH_PLAYER writer found.


## 2026-11-30 研究主线纠正

- 已有报告 [MatchPlayerPositionWriteback Run 46274355467](FM27_27.1.1_MatchPlayerPositionWriteback_Run46274355467_20261129.md)：`0x1847CD7D0` 已确认写 MATCH_PLAYER `+0x140..+0x14C`。
- 已有报告 [PhaseGatedSampleSynthesis Run 46277321661](FM27_27.1.1_PhaseGatedSampleSynthesis_Run46277321661_20261129.md)：phase bit0 已接到 reference-vector selection、direction lookup 和 extended sample buffer，再进入 coordinate writeback。
- 当前不再寻找首个 current-XY writer；主线改为 phase bit/UI serialization mapping、PI record producers、paired IP/OOP selector input owner、spatial reference value source 和 behavior consumers。


## 2026-11-30：SIMD writer candidate audit closed

- [FM27_27.1.1_LivePositionSIMDWriterCandidateAudit_Run46332387871_20261130.md](FM27_27.1.1_LivePositionSIMDWriterCandidateAudit_Run46332387871_20261130.md)：Run 46332387871 / Artifact 15338761970；8 candidate functions classified; no new MATCH_PLAYER coordinate writer; object initializer and generic clone false positives rejected.
- Active PI producer trace [Run 46332808384](https://github.com/eslaulau/FM27-Exporter/actions/runs/46332808384)：targets `0x181BB5620` / `0x18064E000` and paired selector input callers.


## 2026-11-30：PI record producer and paired IP/OOP synchronization

- [FM27_27.1.1_PIRecordProducerAndPairedIPOOOSync_Run46332808384_20261130.md](FM27_27.1.1_PIRecordProducerAndPairedIPOOOSync_Run46332808384_20261130.md)：Run 46332808384 / Artifact 15339090577；11-slot IP/OOP record sync and structured-data IP update paths established.
- Active source-owner trace [Run 46333178254](https://github.com/eslaulau/FM27-Exporter/actions/runs/46333178254)：decompiles IP/OOP source accessors, bulk-sync callers, paired selector outer callers, and parser helpers.


## 2026-11-30 — Run 46422886964 完成：关闭 0x18484D000 通用消费者支线

- Run 46422886964 success；Artifact 15379663341；Artifact SHA-256 fcac45d426a760a56c2b8b9fb359ee015f75055b39e39be41234b215648f2f18；83/83 exact .pdata，83/83 bounded Ghidra bodies，0 unresolved。Native package SHA-256 99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6。
- 0x18484D000 四个 direct callers 为 0x180051820、0x1842D3910、0x1847F5280、0x18481A6A0。四条调用路径都把球员对象 +0x1BB0 的 0xD0 记录复制到局部记录后传入；0x18484D000 内部再将该局部 param_6 同指针传给 0x18002D530 与 0x1847E44C0，并在条件成立时传给 0x18002DA40。
- 没有 caller 证明该局部记录与 Attack Duty 0x5F / Support Duty 0x5E 经 0x184856010 → 0x18485B2B0 → 0x18485A2A0 传递的 caller-owned behavior record 是同一指针。相同 0xD0 大小和 +0xB4 action byte 不构成同记录证据。按章程关闭 0x18484D000 通用消费者支线，不再扩展 +0x1BB0 caller 集合。
- 0x1801A33D0 为 bounded-vector/range insertion/timeline segment helper；0x1842D2830 为时间索引空间/轨迹计算 helper；二者均未证明正式事件或比分写入。0x180036E30 为候选过滤/PRNG 选择；0x1801A2710 为比赛状态分类/记录输出，不是已确认 goal/score writer。
- 新报告：FM27_27.1.1_ActionDispatcherBranchConsumerBoundary_Run46422886964_20261130.md。
- 回到唯一具名参数主线：IP/OOP Attack Duty compact ID 0x5F vs Support Duty 0x5E。下一批只检查 action-code 0x58 的 0x1847F33C0 在同一 per-player object 写入的 +0x100..+0x118 descriptor fields 的真实 READ consumers；扫描排除 RBP/RSP，并按同一 base register 上至少两个不同字段 READ 收敛候选，再 exact .pdata + Ghidra。该任务补齐“具名职责参数→动作记录→后续动作/移动消费者”链，不进行通用位置/事件扫描。
- 无 FMF/fm-ta 修改，无比赛测试，无正式进球/比分/胜负因果结论。


## 2026-11-30：Attack Duty 0x5F / Support Duty 0x5E action-code 0x58 descriptor consumers

- 分支边界报告：[ActionDispatcherBranchConsumerBoundary Run 46422886964](FM27_27.1.1_ActionDispatcherBranchConsumerBoundary_Run46422886964_20261130.md)。该报告关闭未证明同记录身份的 0x18484D000 / +0x1BB0 通用消费者路径。
- 当前定向 reader 批次：Run 46425820558，扫描 0x1847F33C0 写入的 per-player +0x100/+0x108/+0x110/+0x118 四个 qword 槽及 +0x114 内部 float 读点；排除 RBP/RSP 并按同一 base register 多字段 READ 收敛。未完成前不宣称发现真实动作消费者。


## 2026-11-30：OOP Duty compact-field consumer trace

- 上一批 action-code 0x58 descriptor reader Run 46429159631 完成 47/47 exact .pdata 与 Ghidra bodies；候选未建立同一 MATCH_PLAYER/action-record 身份，停止该全模块偏移扫描。
- 新增 workflow：.github/workflows/fm27-oop-duty-compact-consumers.yml，聚焦 MATCH_PLAYER+0x22E4 OOP Duty compact ID，并与 IP/OOP role-duty 字段同基址读取关系交叉验证。
- 研究要求：exact .pdata、完整 Ghidra body、同一 MATCH_PLAYER 指针连续性，以及真实无球决策/动作写入；偏移命中本身不构成战术因果。


## 2026-11-30：OOP Duty compact field boundary and raw bitfield trace

- [OOP Duty compact-field boundary Run 46432101648](FM27_27.1.1_OOPDutyCompactFieldBoundary_Run46432101648_20261130.md)：+0x22E4 的唯一直接 reader 是 MATCH_PLAYER 克隆函数，不是行为消费者。
- 当前原始字段追踪 workflow：.github/workflows/fm27-oop-duty-raw-bitfield-consumers.yml，Run 46432999761；聚焦 +0x13D8 OOP 原始 role-duty qword 与 mask 0x406E00000。


## 2026-11-30：OOP raw duty numeric consumer candidate

- Raw OOP field trace [Run 46432999761](https://github.com/eslaulau/FM27-Exporter/actions/runs/46432999761) produced 10/10 exact Ghidra bodies; 0x1844D99F0 incorporates +0x13D8 into a numeric return path under selector/type 2.
- Active caller trace [Run 46433744228](https://github.com/eslaulau/FM27-Exporter/actions/runs/46433744228) verifies callers and the returned scalar's use.


## 2026-11-30：OOP duty mirror-field consumers

- [OOP compact/raw field boundary report](FM27_27.1.1_OOPDutyCompactFieldBoundary_Run46432101648_20261130.md) now closes the +0x13D8 compression false positive: +0x13D8 in 0x1844D99F0 belongs to a byte-buffer partition/cost context, not proven MATCH_PLAYER.
- Active [mirror-field trace Run 46434660266](https://github.com/eslaulau/FM27-Exporter/actions/runs/46434660266) examines MATCH_PLAYER+0x1390 readers and the exact writer/cloner identity anchors.


## 2026-11-30：OOP duty position-target path

- OOP Attack Duty (bit 23) and OOP Defend Duty (bit 21) are explicitly tested in 0x1848CF7A0, which computes a four-float player-specific output vector.
- Active [caller/output trace Run 46435565481](https://github.com/eslaulau/FM27-Exporter/actions/runs/46435565481) verifies whether this vector reaches live movement state.


## 2026-11-30：OOP duty target vector propagation

- 0x1848CF7A0 output is consumed by parent 0x1848B68D0, which combines/clamps the coordinates and returns a final 16-byte vector. Active [upstream trace Run 46436526520](https://github.com/eslaulau/FM27-Exporter/actions/runs/46436526520).


## 2026-11-30：OOP duty target-vector caller boundary (保存点)

- [OOP Duty Position-Target Upstream Trace](FM27_27.1.1_OOPDutyPositionTargetUpstreamTrace_20261130.md)：Run 46436526520 / Artifact 15388010401，26/26 exact .pdata 与 bounded Ghidra bodies。
- 已确认 OOP Attack Duty bit 23 / OOP Defend Duty bit 21 进入 0x1848CF7A0 的球员位置目标计算，经 0x1848B68D0 父级规划器输出；0x180080FF0 将该向量与当前位置计算距离并用于候选评分/选择。
- 尚未证明候选获选后写入 live movement/steering state；下一步只追 0x180080FF0 的胜出候选提交点，保持同一 MATCH_PLAYER 身份。之后才追正式比赛事件/比分。



## 2026-11-30 — OOP Duty → live position → action-record pipeline

- [OOP Duty to Live Position and Action Pipeline](FM27_27.1.1_OOPDutyToLivePositionAndActionPipeline_20261130.md)：integrates exact player identity from OOP duty bits through candidate scoring, target vector, MATCH_PLAYER sample, live XY writeback, and the post-writeback action-record/central-dispatch boundary.
- Confirmed live writeback: selected MATCH_PLAYER `+0x80/+0x170` sample → `0x1847CD7D0` → `MATCH_PLAYER+0x140..+0x14C`.
- Exact ABI proof: `0x18483A490` passes the same 0xD0 record pointer to `0x184856010` and then `0x1800A32E0`; action type is read at record `+0xB4`. Selected-player pointer is used through context/filtering; do not claim it is a standalone generator argument.
- Next: identify action code(s) produced on this exact caller path and follow only those dispatcher branches to formal event and scoreboard writers.
