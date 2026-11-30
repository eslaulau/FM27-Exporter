# 研究资产登记与复用索引

本文件登记关键研究资产和入口，避免重复扫描。它不是对全部历史报告的逐项摘要；完整历史保留在 reverse-engineering 目录和 GitHub Actions Artifacts 中。

## 1. 关键逆向报告

| 主题 | 现有资产 | 复用方式 |
|---|---|---|
| 战术输入传播 | FM27_27.1.1_TacticalInputPropagation_Run46227159290_20261129.md | 先从已确认输入路径追踪具体消费者 |
| 输入到行为 | FM27_27.1.1_TacticalInputToBehavior_Run46228652662_20261129.md | 作为参数与行为连接点，不重复其已覆盖部分 |
| 参数向量与 slot modifier | FM27_27.1.1_Run36_ParameterVectorAndSlotModifier_Map_20261129.md | 复用 index→字段映射、slot bit→字段改动；只追上游来源和语义，不重扫函数主体 |
| Tactical input → behavior gates | FM27_27.1.1_TacticalInputPropagation_Run46227159290_20261129.md、FM27_27.1.1_TacticalInputToBehavior_Run46228652662_20261129.md | 复用 IP/OOP phase record、PI manager、role/PI aggregator 与具体 PI gates；只补 UI enum 映射和 candidate→action consumer |
| Tactical PI/role gate → position | FM27_27.1.1_TacticalInputToPositionConsumer_Run46228652662_20261129.md | 0x48B68D0→0xA8F70 直接调用；output bit 0x4000 被用于 candidate position offset |
| Candidate position → target cache | FM27_27.1.1_CandidatePositionToTargetCache_Run56_20261129.md | 0x48B2CD0 将 0x48B68D0 的 16-byte result 写入 MATCH_PLAYER+0x1AA0..+0x1AAF；match selection、direction 和 PI/spatial consumers 已确认 |
| 参数字段下游消费者 | 同上报告第 6 节 | 复用已定位的 `+0x2180/+0x228C/+0x123B` 候选/空间门槛；不把局部反编译引用当作完整 field xref |
| 参数 evaluator 机制 | 同上报告第 3 节 | 复用 signed-byte、index、context flags 与 team coefficient 机制；不要把 index/flags 解释为 UI 指令 ID |
| Related-player parameter blend | 同上报告第 3.2 节 | index 0x42 + flags 0x8000000 可混合关联 slot 同 index 值；后续实验需固定 slot/phase/weight |
| 角色职责写入 | FM27_27.1.1_RoleDutyFieldWriters_Run32_20261129.md | 复用 writer 地址、字段偏移与调用点 |
| 角色职责流水线 | FM27_27.1.1_RoleDutyAndParameterPipeline_Run34_20261129.md | 复用 IP/OOP compact ID 转换与字段写入结论 |
| 角色职责 compact ID | FM27_27.1.1_RoleDutyCompactIds_20261128.tsv | 直接作为已有映射表，不重新提取 |
| 行为候选与角色评分 | FM27_27.1.1_ActionContextRoleScoring_Run31_20261129.md | 继续研究角色如何改变候选生成/评分语义 |
| 移动与空间链 | FM27_27.1.1_MovementActionChain_Run56_20261128.md | 复用已有候选移动/空间链，避免重扫 |
| 方向分布与参数 evaluator | FM27_27.1.1_Run_46115767659_CandidateMovementMechanics_20261128.md | Run #7/#8 已确认 11-slot modifier、evaluator、10 组曲线和 related-player blend；不要重复函数扫描 |
| 参数向量来源扫描 | Parameter Source Run #5 Artifact 15257309602 | 已扫 19,082 函数但未确认 MATCH_PLAYER vector writer；禁止重复固定偏移全量扫描 |
| 射门决策 | FM27_27.1.1_ShotActionDecision_Run46234414817_20261129.md | 仅在连接战术输入和射门选择时继续 |
| XG 数据链 | FM27_27.1.1_XGExpectedGoalsSchema_Run46216732243_20261129.md 等 | 作为结果/质量指标辅助，不取代胜率验证 |

所有路径均位于 docs/reverse-engineering/。

## 2. 已有运行时产物

- Run #36：成功，Run ID 46246494004。
- 运行名称：FM27 tactical input and match parameter trace。
- 工作流文件路径：.github/workflows/fm27-shot-outcome-analysis.yml（文件名沿用历史命名，实际显示名称已改为 tactical input and match parameter trace）。
- 触发 commit：5ec958a0f05085152b0e0322ab57b860b5137b6d。
- Artifact：Run36_FM27_TacticalTrace.zip，Artifact ID 15304975261。
- Artifact 下载后 SHA-256：`0986700e0ac3d20ed2c9e75ab9b7e89b0a98b4fc5133cb348aff7943391f17a4`。
- 历史关键 Artifacts：Run #7 `15255297010`；Run #8 `15256007922`；Run #12 `15256413119`；Parameter Source Run #5 `15257309602`。Artifact 可用性以 GitHub 当前状态为准。
- 新增静态映射报告：`FM27_27.1.1_Run36_ParameterVectorAndSlotModifier_Map_20261129.md`。
- 目标包括 MATCH_PLAYER phase/vector refresh、probability parameter writer、team slot parameter modifier 和 role-duty assignment loops。
- 后续分析必须先检查此 Artifact 中现有反编译、xref 和字段引用，再决定是否需要新的窄范围 trace。

## 3. 已有参数/生成资产（归 fm-ta 管理）

权威资料位于 [fm-ta](https://github.com/eslaulau/fm-ta)：
- 总索引：00_资料总索引与检索规范.md
- 原生权限：02_FM27原生权限规则/
- 编码和导入：03_GEN1编码与导入规则/
- 离线生成器与 catalog：04_离线原生FMF生成器/
- 四后卫持续研发：tactic_development/FM27_EngineDividend_4Back/

Exporter 不复制这些目录。引用其版本/commit，并把其参数定义作为输入映射的对照资料。

## 4. Actions 工作流分组

现有工作流按任务族组织，名称和触发方式均需保留审计：

- 原生参数/角色：fm27-tactical-instruction-decision-trace.yml、fm27-role-duty-source-analysis.yml、fm27-parameter-source-analysis.yml。
- 球员空间/移动：fm27-player-spatial-behavior-analysis.yml、fm27-player-spatial-history-dataflow.yml、fm27-movement-commit-analysis.yml、fm27-movement-handoff-analysis.yml、fm27-movement-record-analysis.yml。
- 行为/动作候选：fm27-action-record-consumer-analysis.yml、fm27-ball-history-analysis.yml、fm27-ball-sample-result-analysis.yml。
- 射门/XG：fm27-shot-outcome-analysis.yml、fm27-goal-shot-decision-analysis.yml 和 fm27-xg-* 工作流。
- 数据导出：fm27-v1.5-cloud-export.yml。
- CI/兼容性：fm27-exporter-pr-validation.yml、validate-local-exporter-v1.5.yml。

工作流文件名不等于研究结论。改名或合并前必须检查 workflow id、workflow_dispatch 输入、脚本路径、artifact 名称、历史 run 链接和其他文件引用。

## 5. 已知治理问题

- FM27_Role_PI_Permissions.csv 当前为 0 字节且仓库代码搜索无引用；真正的权限资料在 fm-ta。本文件应仅作为兼容性来源指针，不再假装是权限表。
- PROJECT_PROGRESS_LOG.md 与旧版 FM27_27.1.1_CHAT_HANDOFF_20261129.md 是历史连续记录；保留原文。日常交接使用 docs/project/CHAT_HANDOFF.md。
- 旧工作流文件名与 display name 不完全一致；暂不移动/删除，待核实所有触发器和消费者后再迁移。
- 任何旧 Artifact 的可用性和保留期限以 GitHub 实际状态为准；文档记录不代表永久保存承诺。


| Target cache / movement record 边界 | FM27_27.1.1_TargetCacheVsMovementRecordBoundary_Run56_20261129.md | `0x182B05590` 将 `+0x1BB0` movement record 与 `+0x1AA0..+0x1AAC` target cache 分开复制；`0x182AFB290` callee 本体待定向反编译 |

新增脚本：`scripts/ghidra/DecompileNativeFunctionSeeds.java`。新增工作流：`.github/workflows/fm27-target-cache-live-commit.yml`。

| Target cache / live XY 字段引用 | FM27_27.1.1_TargetCacheVsMovementRecordBoundary_Run56_20261129.md | Run #36 中 `0x1842D3910` 的 callsite 后续进入事件记录分支；workflow 新增 11 个关键偏移的窄 field-xref scan，Actions 待核验 |

工作流最新更新 commit：`9302169190ce09cd0658c2997c31f8d722520976`。

| Live XY / target-cache field refs | [FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md](../reverse-engineering/FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md) | Run 46260000574 Artifact 15310100270；15,886 条确认内存操作数；`0x182AFB290` 是球员排序非坐标写回；`0x184865900` 同基址读 current XY / 写 target cache，等待扩展反编译 |

| Same-player movement record → target cache | [Live XY / Target Cache Field References](../reverse-engineering/FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md) 第 6 节 | Run 46261766193 Artifact 15310602233；`0x1832240A0` 将同一球员 `+0x1BB0` 传入 `0x1848B2CD0`，返回写回同一球员 `+0x1AA0`；`0x1828D1650` 写 movement record 后调用 `0x180045AC0`，待追 immediate consumer |

| Cross-field movement/target-cache consumers | [Live XY / Target Cache Field References](../reverse-engineering/FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md) 第 7 节 | Run 46262462851 Artifact 15311310242；`0x180045AC0` 排除为直接 movement-record consumer；下一轮目标 `0x180107910`、`0x1848BC3F0`、`0x1848E7EF0`、`0x1848EFBC0` |

| Movement output builder / caller graph | [Live XY / Target Cache Field References](../reverse-engineering/FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md) 第 8 节；`scripts/ghidra/TraceNativeCallGraph.java` | Run 46263274771 Artifact 15310689880；`0x1848EFBC0` 将 movement record 复制到 caller-owned output buffer；Run 46263959158 导出 direct callers/callees |

| Capstone native direct-call graph scanner | `scripts/engine_analysis/scan_native_direct_callgraph.py` | Commit `e5a2722f3a47108eacdd16eb5c27e3123b84d5dd`; PE runtime-function-aware x64 direct CALL edges; Run 46265851411 currently executing caller decompilation |

| Movement output direct callers and indirect-dispatch candidates | [Live XY / Target Cache Field References](../reverse-engineering/FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md) 第 10 节 | Run 46265851411 Artifact 15312650831；三个直接调用者；下一步函数地址引用扫描 Run 46266902145 |

| Movement output upstream caller scan | Report section 10; Artifact 15312612542 / 15312677153 | `0x184865900` directly calls `0x18487FE80`, `0x18485B2B0`, `0x1848E7EF0`; parent decomp retry Run 46267413018 |

| Per-player spatial orchestration caller chain | [Live XY / Target Cache Field References](../reverse-engineering/FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md) 第 11 节 | Run 46266902145 Artifact 15312612542；`0x184865900 → 0x18487FE80 → 0x1848EFBC0` direct call chain |

| Outer player-state dispatchers | [Live XY / Target Cache Field References](../reverse-engineering/FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md) 第 12 节 | Run 46267413018 Artifact 15312514063；`0x180148310`、`0x184856010` → `0x184865900` |

| Conditional player-state dispatch transition | [Live XY / Target Cache Field References](../reverse-engineering/FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md) 第 13 节 | Run 46267855520 Artifact 15313125835；`0x184856010 → 0x180148310` on return status 2 |


## 2026-11-29 最新增量：phase behavior dispatch

- 新报告：[FM27_27.1.1_PhaseBehaviorDispatcher_Run46267413018_20261129.md](../reverse-engineering/FM27_27.1.1_PhaseBehaviorDispatcher_Run46267413018_20261129.md)。
- Run 46267413018 Artifact 15312514063：`0x180148310` 依 team context `+0x718` 选择 IP/OOP phase record，bit 0 dispatch 到 `0x184865900` 或 `0x18485CA40`。
- Run 46267855520 Artifact 15313125835：`0x184856010` 在两个 callsites（`0x184859223`、`0x18485A137`）调用 `0x180148310`；其反编译显示这是更高层 per-player behavior/action coordinator。
- 当前新工作流 Run 46268142526 正在反编译 `0x184856010` 的直接 callers，Artifact 待生成。后续从该 caller 追 match tick/scheduler，再追 action/movement output 到真实执行端。
- Run 46267435765 的 address-slot scan 没有 absolute QWORD function-pointer slot 证据；RVA DWORD raw matches 不得视为 indirect dispatch table。


## 2026-11-29 — Behavior coordinator parent trace

- Report: `docs/reverse-engineering/FM27_27.1.1_BehaviorCoordinatorParents_Run46268142526_20261129.md`.
- Source Artifact: Run 46268142526 / Artifact 15313161424; ZIP SHA-256 `b093bcfa3cbb02151b3671ae47fa6b150bc1ef244aa66f0f13bec3c1be024240`.
- New evidence: `0x18483A490` iterates match context `+0x14648` player pointers (count `+0x147F8`), prepares per-player 0xD0 movement/action records and calls `0x184856010`.
- Current follow-up: Run 46268559972 traces direct callers of `0x18483A490`; currently in progress, no Artifact yet.

| Player-list batch/update drivers and movement-record near consumers | [Live XY / Target Cache Field References](../reverse-engineering/FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md) 第 14 节 | Run 46268142526 Artifact 15313161424；`0x18483A490`、`0x184850710` → `0x184856010)；下一步 `0x18483B820` / `0x18483CDD0` |

| Match/player update branch parent functions | [Live XY / Target Cache Field References](../reverse-engineering/FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md) 第 15 节 | Run 46268559972 Artifact 15313810477；四条 player-update parent branches 汇入 `0x184856010` |


## 2026-11-29 — Movement-record phase/spatial consumer trace

| Asset | Report / Artifact | Result |
|---|---|---|
| Movement-record near consumers and phase-gated spatial assignment | [FM27_27.1.1_MovementRecordPhaseSpatialConsumers_Run46268837005_20261129.md](../reverse-engineering/FM27_27.1.1_MovementRecordPhaseSpatialConsumers_Run46268837005_20261129.md) | Run 46268837005 Artifact 15312848841; ZIP SHA-256 `546ffeb17730d84b4b0961382c61903da3783c2445567c59d392b3b6dfa99232`; `0x18483CDD0` consumes IP/OOP phase-record masks, current XY and movement-record fields in spatial relationship/assignment logic; no Transform commit proven |

| Follow-up outer update and near-consumer trace | Workflow commit `b8000bb7566f28f054dd919ac88f5891481e29c2`; Run 46269159762 | Active at last check; adds caller/consumer seeds `0x18003FEF0`, `0x18483B820`, `0x18483CDD0`, `0x184709800`; results pending |


| Match update orchestrator above player behavior loop | [FM27_27.1.1_MatchUpdateOrchestrator_Run46269159762_20261129.md](../reverse-engineering/FM27_27.1.1_MatchUpdateOrchestrator_Run46269159762_20261129.md) | Run 46269159762 Artifact 15313476742; ZIP SHA-256 `9671615aec45a01bdadc5b2ad9d05005e3966e4c03951d39bf48731465b6e035`; `0x1847D6F60 → 0x18003FEF0 → 0x18483A490); outer caller of `0x1847D6F60` still unknown |

| Match update orchestrator parent trace | Workflow commit `7ee953d7ed370cab947d20fe43cf48e90bcdb41f` | Adds `0x1847D6F60` as direct-call target/seed and decompilation target; Actions run pending at last check |


| Match update upper node and spatial consumers | [FM27_27.1.1_MatchUpdateParentAndSpatialConsumers_Run46269675716_20261129.md](../reverse-engineering/FM27_27.1.1_MatchUpdateParentAndSpatialConsumers_Run46269675716_20261129.md) | Run 46269675716 Artifact 15313242806; ZIP SHA-256 `6958c0152b95e585be234398abf9aa59b0916144a21262531d6f87d0813c9658`; chain `0x1847C58C0 → 0x1847D6F60 → 0x18003FEF0 → 0x18483A490 → 0x184856010`; top-level status unproven |

| Match-state dispatcher / target-cache follow-up | [FM27_27.1.1_MatchStateDispatcherAndTargetCache_Run46270344994_20261129.md](../reverse-engineering/FM27_27.1.1_MatchStateDispatcherAndTargetCache_Run46270344994_20261129.md) | Run 46270344994 / Artifact 15313513038; success; new C5350→C58C0 edge; B2CD0 writes +1AA0..+1AAF target cache, not live XY |


## 2026-11-29 — Match-state dispatcher and target-cache trace

| Asset | Report / Artifact | Result |
|---|---|---|
| Match-state dispatcher parent and target-cache builder | [FM27_27.1.1_MatchStateDispatcherAndTargetCache_Run46270344994_20261129.md](../reverse-engineering/FM27_27.1.1_MatchStateDispatcherAndTargetCache_Run46270344994_20261129.md) | Run 46270344994 / Artifact 15313513038; ZIP SHA-256 `3fed8abbe47249d50efcf563e7b60d4a93d42851c84d73c2d8737369084d2807`; new edge C5350→C58C0; B2CD0 writes +1AA0..+1AAF target cache, not live XY |
| Follow-up current-position writer and match-state parent scan | Workflow commit `0c9095c24cd795d6ea275ae48bb6aeebdb826574`; Run 46273433077 | Active; adds C5350 as direct-call target and scans offsets +140/+144, +1AA0..+1AAC, +1BB0; explicit WRITE candidates will be decompiled |


## 2026-11-29 — C5350 multi-driver and targeted position-writer triage

| Asset | Report / Artifact | Result |
|---|---|---|
| C5350 direct callers and position-field triage | [FM27_27.1.1_MatchStateDriverCallers_Run46273433077_20261129.md](../reverse-engineering/FM27_27.1.1_MatchStateDriverCallers_Run46273433077_20261129.md) | Run 46273433077 / Artifact 15315137109; 16 direct CALL sites across 9 callers; broad offset scan marked noisy and retired |
| Focused driver-parent / position-writer follow-up | Workflow commit `84c462e7f117a40f7f7ca203a3b8b497716549f7`; Run 46274355467 | Active; only driver callers and five candidate writer functions/callers are targeted; no generic offset sweep |


## 2026-11-29 — Match-player position writeback

| Asset | Report / Artifact | Result |
|---|---|---|
| First object-identified match-player position sample writeback | [FM27_27.1.1_MatchPlayerPositionWriteback_Run46274355467_20261129.md](../reverse-engineering/FM27_27.1.1_MatchPlayerPositionWriteback_Run46274355467_20261129.md) | Run 46274355467 / Artifact 15315851370; CD7D0 copies clock-indexed player sample into MATCH_PLAYER +140/+144/+148/+14C; Transform commit remains open |


| Match-driver parent tree and phase-gated sample consumer | [FM27_27.1.1_MatchDriverParentsAndPhaseSampleGate_Run46274820793_20261129.md](../reverse-engineering/FM27_27.1.1_MatchDriverParentsAndPhaseSampleGate_Run46274820793_20261129.md) | Run 46274820793 / Artifact 15315509048; parent edges for C5350 drivers; 184709800 phase-record bit0 selects downstream spatial/sample context |


## 2026-11-29 — Sample-track updater / phase-gated producer follow-up

| Asset | Report / Artifact | Result |
|---|---|---|
| Match-clock state and sample-track updater | [SampleTrackUpdaterAndClockContext](../reverse-engineering/FM27_27.1.1_SampleTrackUpdaterAndClockContext_Run46275545632_20261129.md) | Run 46275545632 / Artifact 15314929981; SHA-256 093c4d5fd0b88844c7c4d570a08e013249b9bd5abc3774b819a301db78b3ebad; D3650 match-level context, CE1B0 track-object history update, CD7D0 player writeback retained |
| Phase-gated sample producer trace | [Workflow](../../.github/workflows/fm27-phase-sample-producer-trace.yml) | Workflow and forced Ghidra function-creation helper committed; Actions run/artifact pending |


## 2026-11-29 — Phase-gated sample synthesis

| Asset | Report / Artifact | Result |
|---|---|---|
| Phase-gated sample synthesis and direction lookup | [PhaseGatedSampleSynthesis](../reverse-engineering/FM27_27.1.1_PhaseGatedSampleSynthesis_Run46277321661_20261129.md) | Run 46277321661 / Artifact 15317081127; SHA-256 ccda6a399d4b6ed75bcc1d1ff0d2e59de126b0fc36981597b701121099bba060; phase bit0 selects direction reference and writes direction code to extended sample record +0x16 |


## 2026-11-29 — Active direction vector source trace

| Asset | Workflow | Status |
|---|---|---|
| Phase-gated direction-reference vector writers | [fm27-phase-direction-vector-source.yml](../../.github/workflows/fm27-phase-direction-vector-source.yml) | Run 46278083279 in progress; narrow offsets +0x200/+0x280/+0x1A0 plus phase refs +0x1278/+0x1350/+0x718 |


## 2026-11-29 — Corrected phase direction vector object audit

| Asset | Report / Artifact | Result |
|---|---|---|
| Corrected-VA candidate decompilation | [FM27_27.1.1_PhaseDirectionVectorWriterCandidateAudit_Run46278793177_20261129.md](FM27_27.1.1_PhaseDirectionVectorWriterCandidateAudit_Run46278793177_20261129.md) | Run 46278793177 / Artifact 15317725291; SHA-256 7d7c966abfbeacf710098f7d1cf268e103f7103a6beadaf8b8145247d25613e5; 27/29 decompiled; corrected vector owner is nested context object reached via context +0x153F8 |
| Context vector writer trace | [Workflow](../../.github/workflows/fm27-context-direction-vector-writer-trace.yml) | Active Run 46280162500; scans +0x153F8 with nested +0x1A0/+0x200/+0x278/+0x27C and traces selected writer callers |


## 2026-11-29 — Nested context spatial reference lifecycle

| Asset | Report / Artifact | Result |
|---|---|---|
| Nested context spatial reference lifecycle | [FM27_27.1.1_NestedContextSpatialReferenceLifecycle_Run46280162500_46280772925_20261129.md](FM27_27.1.1_NestedContextSpatialReferenceLifecycle_Run46280162500_46280772925_20261129.md) | Runs 46280162500 / 46280772925; Artifacts 15317389095 / 15317647388; constructor at 0x184C045E0, initializer entry 0x184C04C20, nested +0x1A0 helper 0x184C04DA0, stream helper 0x184C039C0 |
| Spatial record array helper decompilation | [Workflow](../../.github/workflows/fm27-context-spatial-record-array-init.yml) | Active Run 46281074280; exact helpers 0x184C04DA0 / 0x184C04D60 / 0x184C039C0 |


## 2026-11-29 — Spatial reference record array layout

| Asset | Report / Artifact | Result |
|---|---|---|
| Two-record spatial reference subobject | [FM27_27.1.1_SpatialReferenceRecordArrayLayout_Run46281074280_20261129.md](FM27_27.1.1_SpatialReferenceRecordArrayLayout_Run46281074280_20261129.md) | Run 46281074280 / Artifact 15317727659; 0x184C04DA0 zeroes two 0x60-byte records at nested +0x1A0/+0x200; stream path calls 0x180182AB0 and 0x180182B50 |
| Record source and stream helper decompilation | [Workflow](../../.github/workflows/fm27-spatial-reference-record-source-decompile.yml) | Active Run 46281472696; exact stream/match setup helpers only |


## 2026-11-29 — Spatial record stream field layout

| Asset | Report / Artifact | Result |
|---|---|---|
| Two spatial records and stream fields | [FM27_27.1.1_SpatialReferenceRecordStreamLayout_Run46281472696_20261129.md](FM27_27.1.1_SpatialReferenceRecordStreamLayout_Run46281472696_20261129.md) | Run 46281472696 / Artifact 15318486534; each 0x60 record contains 6 groups of 3 x 32-bit values at 0x10 stride; nested +0x260 has another 3-value field |
| Record lifecycle caller graph | [Workflow](../../.github/workflows/fm27-spatial-record-lifecycle-callgraph.yml) | Active Run 46281869342; direct callers of constructor/serializer/setup/stream helpers only |


## 2026-11-29 — Spatial record lifecycle caller graph

| Asset | Report / Artifact | Result |
|---|---|---|
| Record lifecycle direct call graph | [FM27_27.1.1_SpatialRecordLifecycleCallerGraph_Run46281869342_20261129.md](FM27_27.1.1_SpatialRecordLifecycleCallerGraph_Run46281869342_20261129.md) | Run 46281869342 / Artifact 15318263951; 13 callers of 0x184C03540; record init and stream helpers have only their known constructor/serializer direct callers |
| Stream owner caller decompilation | [Workflow](../../.github/workflows/fm27-spatial-record-stream-caller-decompile.yml) | Active Run 46282202987; decompile 13 context callers and constructor callers |


## 2026-11-29 — Stream caller and binary buffer path

| Asset | Report / Artifact | Result |
|---|---|---|
| Spatial record stream caller audit | [FM27_27.1.1_SpatialRecordStreamCallerAudit_Run46282202987_20261129.md](FM27_27.1.1_SpatialRecordStreamCallerAudit_Run46282202987_20261129.md) | Run 46282202987 / Artifact 15318781552; 13 callers of 0x184C03540 decompiled; one binary buffer path checks `mkp.` header |
| Stream wrapper/vtable decompilation | [Workflow](../../.github/workflows/fm27-spatial-record-stream-wrapper-decompile.yml) | Active Run 46282546960; targeted wrapper/factory decompilation |


## 2026-11-29 — Stream wrapper vtable

| Asset | Report / Artifact | Result |
|---|---|---|
| Stream wrapper vtable identity | [FM27_27.1.1_SpatialRecordStreamWrapper_Run46282546960_20261129.md](FM27_27.1.1_SpatialRecordStreamWrapper_Run46282546960_20261129.md) | Run 46282546960 / Artifact 15318582966; wrapper vtable 0x184C3FDC8; stream transfer slot +0x28 |
| Vtable slot target decompilation | [Workflow](../../.github/workflows/fm27-stream-wrapper-vtable-decompile.yml) | Active Run 46282925711; reads and decompiles vtable slot targets |


## 2026-11-29 — Stream wrapper read implementation

| Asset | Report / Artifact | Result |
|---|---|---|
| Stream wrapper vtable implementation | [FM27_27.1.1_StreamWrapperVtable_Run46282925711_20261129.md](FM27_27.1.1_StreamWrapperVtable_Run46282925711_20261129.md) | Run 46282925711 / Artifact 15318941803; wrapper +0x28 = 0x180F3F830 bounded memory read; underlying vtable 0x184CA69A8 |
| Underlying buffer owner trace | [Workflow](../../.github/workflows/fm27-spatial-record-buffer-source-trace.yml) | Active Run 46283253829; underlying getters +0x08/+0x10 and callers of 0x1807E67C0 |


## 2026-11-29 — Underlying buffer descriptor and phase snapshot writer trace

| Asset | Report / Artifact | Result |
|---|---|---|
| Underlying memory buffer getters | [FM27_27.1.1_SpatialRecordBufferSourceTrace_Run46283253829_20261129.md](FM27_27.1.1_SpatialRecordBufferSourceTrace_Run46283253829_20261129.md) | Run 46283253829 / Artifact 15319605011; vtable 0x184CA69A8 +0x08/+0x10 return buffer pointer/length |
| IP/OOP phase snapshot writer decompilation | [Workflow](../../.github/workflows/fm27-ip-oop-phase-snapshot-writer-trace.yml) | Active Run 46283638508; decompile high-signal writes to +0x1278/+0x1350 and direct callers |


## 2026-11-29 — Spatial record buffer descriptor path

| Asset | Report / Artifact | Result |
|---|---|---|
| Buffer descriptor and stream wrapper | [FM27_27.1.1_SpatialRecordBufferDescriptorPath_Run46283253829_46283980630_20261129.md](FM27_27.1.1_SpatialRecordBufferDescriptorPath_Run46283253829_46283980630_20261129.md) | Runs 46283253829 / 46283980630; descriptor pointer/length, wrapper, bounded read, mkp. header and nested context parser established |
| Loader function-pointer xrefs | [Workflow](../../.github/workflows/fm27-spatial-record-loader-xrefs.yml) | Active Run 46284143210; code/data refs to loader/context parser |
| IP/OOP phase snapshot writer trace | [Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46283638508) | Active run; targeted phase snapshot writer/consumer branch |


## 2026-11-29 — IP/OOP team slot to player snapshot bridge

| Asset | Report / Artifact | Result |
|---|---|---|
| IP/OOP team slot propagation | [FM27_27.1.1_IPOOPTeamSlotToMatchPlayerSnapshot_Run46283638508_20261129.md](FM27_27.1.1_IPOOPTeamSlotToMatchPlayerSnapshot_Run46283638508_20261129.md) | Run 46283638508 / Artifact 15319063619; 11-slot tables +0x1938/+0x1C58 feed MATCH_PLAYER phase snapshots |
| Expanded tactical instruction/role trace | [Workflow](../../.github/workflows/fm27-tactical-instruction-decision-trace.yml) | Runs 46284925285 / 46284918853; added slot writer/refresh/helper seeds and field scan |


## 2026-11-29 — Team slot role/duty bitfield bridge

| Asset | Report / Artifact | Result |
|---|---|---|
| Team slot +0x40 → role/duty carriers | [FM27_27.1.1_TeamSlotRoleDutyBitfieldBridge_Run46284925285_20261129.md](FM27_27.1.1_TeamSlotRoleDutyBitfieldBridge_Run46284925285_20261129.md) | Run 46284925285 / Artifact 15319663376; IP +0x1978→player +0x1300; OOP +0x1C98→player +0x13D8; same destinations feed compact role/duty writer |
| Team slot source writer trace | [Workflow](../../.github/workflows/fm27-team-slot-record-upstream.yml) | Active Run 46285846965; decompile exact table updater candidates |


## 2026-11-30 — Team tactical slot mutation and consumption

| Asset | Report / Artifact | Result |
|---|---|---|
| Team tactical slot mutation and consumption | [FM27_27.1.1_TeamTacticalSlotMutationAndConsumption_Run46286369330_20261130.md](FM27_27.1.1_TeamTacticalSlotMutationAndConsumption_Run46286369330_20261130.md) | Run 46286369330 / Artifact 15319923280; 11-slot IP/OOP tables, selector +0x00, option carrier +0x40, mutators 0x184848060/0x1848484F0 |
| Tactical slot mutation manager callers | [Workflow](../../.github/workflows/fm27-tactical-slot-mutation-callers.yml) | Active Run 46287380710; traces manager callers and pair-list input provenance |


## 2026-11-30 — Role selector conversion and per-slot option scoring

| Asset | Report / Artifact | Result |
|---|---|---|
| Compact role selector and per-slot option scoring | [FM27_27.1.1_RoleSelectorConversionAndPerSlotOptionScoring_Run46287380710_20261130.md](FM27_27.1.1_RoleSelectorConversionAndPerSlotOptionScoring_Run46287380710_20261130.md) | Run 46287380710 / Artifact 15320627192; IP/OOP 11-byte inputs map through 0x184F1A9FC to selector dwords; 0x1828AB4C0 scores option bits and writes winner to +0x40 |
| Selector lookup table and caller provenance | [Workflow](../../.github/workflows/fm27-role-selector-lookup-callers.yml) | Active Run 46287888083 |


## 2026-11-30 — Selector lookup and paired IP/OOP input provenance

| Asset | Report / Artifact | Result |
|---|---|---|
| 27-entry selector lookup and paired IP/OOP source record | [FM27_27.1.1_RoleSelectorLookupAndPairedInputProvenance_Run46287888083_20261130.md](FM27_27.1.1_RoleSelectorLookupAndPairedInputProvenance_Run46287888083_20261130.md) | Run 46287888083 / Artifact 15320661757; lookup at 0x184F1A9FC; source records stride 0x30 with IP bytes +0x10 and OOP bytes +0x1B |
| Role option score function and structured parser | [Workflow](../../.github/workflows/fm27-role-option-scorer-parser.yml) | Active Run 46288363318; scorer 0x181C50090, IP/OOP option selectors and parser helpers |


## 2026-11-30 — IP/OOP role option scoring algorithms

| Asset | Report / Artifact | Result |
|---|---|---|
| IP/OOP option scoring algorithms | [FM27_27.1.1_IPOOPRoleOptionScoringAlgorithms_Run46288363318_20261130.md](FM27_27.1.1_IPOOPRoleOptionScoringAlgorithms_Run46288363318_20261130.md) | Run 46288363318 / Artifact 15321062849; IP 0x181C50090 score-max over 58 bits; OOP 0x181003950 candidate ranking/slot conflict path |
| Role suitability score components | [Workflow](../../.github/workflows/fm27-role-suitability-score-components.yml) | Active Run 46288907410; exact scoring dependencies and compact enum bridge |


## 2026-11-30 — Role suitability score components

| Asset | Report / Artifact | Result |
|---|---|---|
| Role suitability score components | [FM27_27.1.1_RoleSuitabilityScoreComponents_Run46288907410_20261130.md](FM27_27.1.1_RoleSuitabilityScoreComponents_Run46288907410_20261130.md) | Run 46288907410 / Artifact 15321630500; selector→attribute max, linked attribute adjustment, IP score composition, separate comparator and context rank fallback |


## 2026-11-30 — Role suitability rating profile

| Asset | Report / Artifact | Result |
|---|---|---|
| Selector and 15-slot suitability profile | [FM27_27.1.1_RoleSuitabilityRatingProfileAndScoreComponents_Run46288907410_20261130.md](FM27_27.1.1_RoleSuitabilityRatingProfileAndScoreComponents_Run46288907410_20261130.md) | Run 46288907410 / Artifact 15321630500; 0x181758940 maps selector bits to profile index, 0x181758FE0 reads profile bytes |
| Suitability profile producer trace | [Workflow](../../.github/workflows/fm27-suitability-profile-producer-trace.yml) | Active Run 46289445355; traces vtable +0x340 producer and profile consumers |


## 2026-11-30 — PI/TI option collection applier

| Asset | Report / Workflow | Result |
|---|---|---|
| Instruction option tables and application path | [Workflow](../../.github/workflows/fm27-instruction-option-tables.yml) | Active Run 46289739916; extracts static tables at 0x185055108 and 0x1850554F8, decompiles 0x182B57BA0 and per-player helpers |


## 2026-11-30 — Suitability profile producer trace

| Asset | Report / Artifact | Result |
|---|---|---|
| Suitability profile producer/caller trace | [FM27_27.1.1_SuitabilityProfileProducerTrace_Run46289445355_20261130.md](../reverse-engineering/FM27_27.1.1_SuitabilityProfileProducerTrace_Run46289445355_20261130.md) | Run 46289445355 / Artifact 15321028466; 18 native seeds decompiled; additional profile consumers and six callers of 0x1816A6BF0 identified; concrete +0x340 implementation/profile-byte producer still unresolved |
| PI/TI option table and applier trace | [Actions](../../actions/runs/46289739916) | Run 46289739916; 33-entry/17-entry option lookup extraction and Ghidra decompilation complete; direct-call trace in progress, Artifact pending |


## 2026-11-30 — Native PI/TI option tables and application

| Asset | Report / Artifact | Result |
|---|---|---|
| Native team/player instruction lookup tables and applier | [FM27_27.1.1_NativeInstructionOptionTablesAndApplier_Run46289739916_20261130.md](../reverse-engineering/FM27_27.1.1_NativeInstructionOptionTablesAndApplier_Run46289739916_20261130.md) | Run 46289739916 / Artifact 15321661839; 29/29 team instruction groups and 17/17 player instruction groups exactly match fm-ta catalog; 0x182B57BA0 distinguishes team vs player records and routes PI categories into IP/OOP slot helpers |


## 2026-11-30 — Suitability profile caller ownership

| Asset | Report / Artifact | Result |
|---|---|---|
| Six direct callers of profile-dependent scorer | [FM27_27.1.1_SuitabilityProfileCallerOwnership_Run46290018548_20261130.md](../reverse-engineering/FM27_27.1.1_SuitabilityProfileCallerOwnership_Run46290018548_20261130.md) | Run 46290018548 / Artifact 15321881399; six callers decompiled; confirmed score-consumer contexts, but no concrete +0x340 vtable implementation/profile-byte producer found |
| PI/TI instruction-record caller and slot-consumer trace | [Actions](../../actions/runs/46290582738) | Run 46290582738 queued; decompiles nine 0x182B57BA0 callers, shared applier callers, and known IP/OOP slot consumers/writers |


## 2026-11-30 — Instruction record lifecycle and player-state propagation

| Asset | Report / Artifact | Result |
|---|---|---|
| Instruction record lifecycle and player-state propagation | [FM27_27.1.1_InstructionRecordLifecycleAndPlayerStatePropagation_Run46290582738_20261130.md](../reverse-engineering/FM27_27.1.1_InstructionRecordLifecycleAndPlayerStatePropagation_Run46290582738_20261130.md) | Run 46290582738 / Artifact 15322320606; event append/removal, queue filter/flush, player slot sync, MATCH_PLAYER IP/OOP compact role/duty refresh, and downstream 11-slot evaluation context confirmed |
| Event payload and alternate IP/OOP helper caller trace | [Actions](../../actions/runs/46331585455) | Run 46331585455 in progress; decompiles 0x181BD4A80, alternate helper callers, and additional MATCH_PLAYER snapshot paths |


## 2026-11-30 — PI slot writer and live-position candidate audit

| Asset | Report / Artifact | Result |
|---|---|---|
| Instruction slot writer and alternate PI helpers | [FM27_27.1.1_InstructionRecordSlotAndAlternatePIHelpers_Run46331585455_20261130.md](../reverse-engineering/FM27_27.1.1_InstructionRecordSlotAndAlternatePIHelpers_Run46331585455_20261130.md) | Run 46331585455 / Artifact 15338486459; 45 functions decompiled, 1,048-row callgraph; per-player manager slot writer and alternate IP/OOP helper paths confirmed |
| Historical target-cache/live-XY re-audit | [FM27_27.1.1_TargetCacheLiveXYWriterCandidates_Run46261766193_20261130.md](../reverse-engineering/FM27_27.1.1_TargetCacheLiveXYWriterCandidates_Run46261766193_20261130.md) | Run 46261766193 / Artifact 15310602233 rechecked only; superseded by Run 46274355467 coordinate writeback and Run 46277321661 phase-gated sample chain |
| Live-position SIMD candidate audit | [FM27_27.1.1_LivePositionSIMDWriterCandidateAudit_Run46332387871_20261130.md](../reverse-engineering/FM27_27.1.1_LivePositionSIMDWriterCandidateAudit_Run46332387871_20261130.md) | Run 46332387871 / Artifact 15338761970; eight candidates classified; no new MATCH_PLAYER writer; constructor/initializer false positives rejected |


## Priority correction

Run 46274355467 and Run 46277321661 already establish MATCH_PLAYER coordinate sample writeback and its phase-gated direction/sample source chain. The Run 46261766193 audit is historical re-validation, not the first coordinate-writer discovery. Current assets should be used to map exact managed PI/TI inputs and spatial reference sources, not repeat +0x140 writer scans.

| PI record producer and paired selector input trace | [Workflow](../../actions/runs/46332808384) | Run 46332808384 completed; targets only unresolved PI record producers 0x181BB5620 / 0x18064E000 and direct callers of paired selector input paths |

| PI record producer and paired IP/OOP sync | [FM27_27.1.1_PIRecordProducerAndPairedIPOOOSync_Run46332808384_20261130.md](../reverse-engineering/FM27_27.1.1_PIRecordProducerAndPairedIPOOOSync_Run46332808384_20261130.md) | Run 46332808384 / Artifact 15339090577; confirms 11-slot IP/OOP record sync, OOP remap, structured parser path; source accessors remain open |
| PI source accessor and selector outer owner trace | [Workflow](../../actions/runs/46333178254) | Run 46333178254 in_progress; decompiles source getters and upstream selector record owners |

## 2026-11-30 项目架构与仿真必要性审计

| 资产 | 位置 | 用途/边界 |
|---|---|---|
| 项目架构与逆向必要性审计 | [PROJECT_ARCHITECTURE_AND_RESEARCH_PRIORITY_AUDIT_20261130.md](PROJECT_ARCHITECTURE_AND_RESEARCH_PRIORITY_AUDIT_20261130.md) | 三仓库能力、仿真端 build 不匹配、最小必要逆向范围与新优先级 |
| 双阶段参数与 FMF 生成器 | [fm-ta](https://github.com/eslaulau/fm-ta) | IP/OOP 配方、角色职责、PI/TI 权限与原生 FMF；不是比赛模拟器 |
| 原版比赛仿真与 A/B | [fm-tactics-lab-](https://github.com/eslaulau/fm-tactics-lab-) | 双阶段编辑、FMF 导入、原版详细比赛批量模拟；当前 adapter 仅 27.0.1+2494687 |
| Run 463331 source accessor trace | [Actions](../../actions/runs/46333178254) / Artifact 15339200952 | completed/success；accessor/parser helper 未反编译，source-owner 分支暂停，不重复相同目标 |
