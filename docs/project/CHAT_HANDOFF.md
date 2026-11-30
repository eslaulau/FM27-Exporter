# FM27 项目交接入口

**新对话或模型切换时，第一步必须完整读取 [AI_CONTEXT.md](AI_CONTEXT.md)，然后再读本交接文件和 PROJECT_STATUS.md。AI_CONTEXT 是长期项目记忆的权威入口。**

新会话/开发者先读本文件，再按链接进入详细报告。不要从头扫描仓库。

## 唯一目标

逆向 FM27 原生比赛引擎，找出阵型、角色/职责、PI、TI 对比赛行为和结果的真实影响，使用可重复实验研发高胜率战术。

## 仓库职责

- Exporter：引擎逆向、运行时 trace、数据导出、实验和统计验证。
- [fm-ta](https://github.com/eslaulau/fm-ta)：战术参数目录、原生权限/编码、FMF 生成器。
- 规范入口：[章程](PROJECT_CHARTER.md)、[架构](ARCHITECTURE.md)、[路线图](PROJECT_ROADMAP.md)、[证据标准](EVIDENCE_STANDARDS.md)、[实验标准](EXPERIMENT_STANDARDS.md)。

## 当前基线与既有成果

- 现有研究基线：FM27 27.1.1+2511875；每轮必须核对目标 DLL hash。
- Run #32–34：角色/职责字段写入和 compact ID 转换。
- Run 46227159290/46228652662：tactic loaders → 0x103A10 IP/OOP snapshots → 0x72B20 phase/slot refresh → 0x3793740 PI manager → 0xA8F70 role/PI candidate aggregator → 0xA77D0/0xA79A0/0xA7D20/0xA8080 phase/role/space gates。详细输入和门控结论已存在，禁止重复同一30-seed trace。
- 新增二次分析报告 [TacticalInputToPositionConsumer](../reverse-engineering/FM27_27.1.1_TacticalInputToPositionConsumer_Run46228652662_20261129.md)：0x48B68D0 在 0x1848BA754 直接调用 0xA8F70，成功后消费输出 bit 0x4000 调整 candidate position；下一步追 16-byte result 到 live position commit。
- 本轮复用 Run #56 Artifact 15251543526（SHA-256 `4ccf48200a85b8834cabc8e61b910476d39f7005d35fb76bd25f4793bc7f2eae`）新增 [CandidatePositionToTargetCache](../reverse-engineering/FM27_27.1.1_CandidatePositionToTargetCache_Run56_20261129.md)：`0x48B2CD0` 多次调用 `0x48B68D0` 并写 `MATCH_PLAYER+0x1AA0..+0x1AAF`；`0x1832240A0` 读取/更新该目标缓存并选择球员；`0x18492A2B0` 将目标点与当前坐标差转成方向索引；`0xA7D20/0x874AC0` 也读取目标点参与空间门控。目标缓存到 live Transform/physics commit 仍未闭合。
- Run #7/#8：方向分布参数、0x184704100 evaluator、related-player blend；Run #12：10 组归一化曲线常量；Parameter Source Run #5：参数向量写入源仍未找到（禁止重复固定偏移全量扫描）。详见 [Run #56 历史主报告](../reverse-engineering/FM27_27.1.1_Run_46115767659_CandidateMovementMechanics_20261128.md) 和 docs/reverse-engineering/PROJECT_PROGRESS_LOG.md。
- Run #23/#26：action candidate context、scorer、dispatcher、spatial candidate coordinator 已确认；战术输入到这些路径仍未映射。
- Run #36：成功 Artifact 15304975261，Run36_FM27_TacticalTrace.zip；Run ID 46246494004。
- Run #36 Artifact 已下载并核验 SHA-256 `0986700e0ac3d20ed2c9e75ab9b7e89b0a98b4fc5133cb348aff7943391f17a4`；新报告 [Run36 参数向量与 slot modifier 映射](../reverse-engineering/FM27_27.1.1_Run36_ParameterVectorAndSlotModifier_Map_20261129.md)。
- `0x18003C720` 的 parameter index→MATCH_PLAYER 字段映射已整理；index 语义未确认。
- `0x1846E4740` 是 Run #7 已确认的 11-slot 方向分布中心/边界 modifier；Run #36 只交叉核对逐位字段改动，控制字来源/UI 映射未知，禁止重扫函数主体。
- `0x1848334D0` 是方向分布概率门控更新路径：index `0x42` 写入 `+0x2284`，形成 `+0x2160` 中间值并更新 `+0x21F8`；具体 UI 输入和参数向量来源仍未确认。
- 已在 Run #36 的既有反编译中找到局部消费者：`+0x2180`→`0x1847AD440` 候选门槛；`+0x228C`→`0x1847AD440/0x184731980/0x1847A5840/0x184780880` 空间/上下文门槛；`+0x123B`→`0x1847A5840/0x184731980/0x1848334D0` 的位置/时间/动态计算条件。Run #36 未提供这些偏移的完整 field xref 清单。
- `0x184704100` 的 evaluator 在 Run #8 已完整解码：signed-byte vector、index 低 8 位、index 0–14 ×5、context flags/team coefficients/phase 修正、10 组曲线和 related-player blend；index/flags 不是 UI PI/TI ID。Run #36 对 `0x3C`→`+0x22B8` 等映射作交叉核对。
- 对 index 0x42 的调用 flags 0x8000000 会触发条件性 related-player blend：按 +0x34ED 取得关联 slot，读取该球员 phase record，并用其 +0x11C8 权重混合结果；具体 slot 关系仍未知。
- 重点函数（复用现有报告和 Artifact，不做重复全量扫描）：
  - 0x180103A10：角色/职责 compact field writer；
  - 0x180104760 / 0x1801043B0：IP/OOP role-duty compact ID converter；
  - 0x18003C720：多项 MATCH_PLAYER 参数向量刷新；
  - 0x1848334D0：复杂概率/上下文参数写入；
  - 0x1846E4740：team slot 参数调节；
  - 0x18484D320 / 0x184969440：team slot role-duty assignment loops。

**战术方向锁定（2026-11-29）：** 从引擎证据研发全新的四后卫战术；旧 N1/N2/N8 不再作为基线，不做继承、修补或升级。证据闭环前不修改最终 FMF。

## 当前未知项（优先级）

1. PI：具体 UI 设置到 native 写入字段、消费者与条件分支的映射；参数向量 index→字段已映射，UI 语义未解。
2. TI：球队指令到 team/player context 的写入路径和真实消费者；不要把已知方向分布 slot modifier 直接当成 TI。
3. 角色职责：compact ID 如何改变候选行为生成/评分，而不仅是进入 MATCH_PLAYER。
4. 参数向量：MATCH_PLAYER+0x480 各索引、team coefficient 的来源及语义。
5. 结果验证：将实际战术版本与比赛样本正确关联，避免回档重复样本和误归因。

## 执行纪律

- 先查已有报告、Artifacts、Ghidra 反编译和 xrefs，再决定是否需要新 trace。
- 不重新扫描角色目录、PI/TI 菜单、权限、编码、compact ID 转换器或已覆盖函数。
- 不将 accessor ID 当作 PI/TI ID；不把字段偏移直接命名成足球语义。
- 每个结论标注 E0–E5；静态发现不能直接声称提高胜率。
- 新实验记录 build/hash、输入配方、对照变量、存档/fixture、战术 hash、结果和限制。
- 保留历史报告与失败/取消 run；不得把未完成 run 写成成功。
- 只有用户明确要求时才生成/修改最终 FMF。

## 下一项工作

主线从已确认的 `0xA8F70 → 0x48B68D0 → 0x48B2CD0 → MATCH_PLAYER+0x1AA0..+0x1AAF` 继续：先追 target cache 到 live movement command/physics/Transform writer；同时对照 IL2CPP dump + fm-ta catalog 解出 managed PI/TI enum/serialization 到 phase record 的映射；之后再接 Run #23/#26 candidate scorer/dispatcher。方向分布 evaluator 和 MATCH_PLAYER 参数向量写入源是并行子线，禁止重复 Run #5 固定偏移全量扫描。详见 [PROJECT_ROADMAP.md](PROJECT_ROADMAP.md)。


## 本轮增量（2026-11-29）

- 新增 [TargetCacheVsMovementRecordBoundary](../reverse-engineering/FM27_27.1.1_TargetCacheVsMovementRecordBoundary_Run56_20261129.md)：`0x182B05590` 分别复制 MATCH_PLAYER `+0x1BB0` movement record 与 `+0x1AA0..+0x1AAC` target cache（E3），两者尚无已证实汇合点。
- 新增 targeted Ghidra helper `scripts/ghidra/DecompileNativeFunctionSeeds.java` 和 workflow `.github/workflows/fm27-target-cache-live-commit.yml`；精确反编译目标和 Artifact 状态见报告。Actions 运行尚未核验。

## 本轮补充（2026-11-29）

- Run #36 再核对 `0x1842D3910`：`0x1842D4C4C` 调用 `0x182AFB290`，调用返回后 caller 在条件分支追加 `+0x12F44` 类型 `0x11` 记录。只确认 caller 上下文，不据此认定 callee 是移动提交函数或事件处理器。
- 新增 workflow field-offset scan，覆盖 `+0x140/+0x144`、`+0x1AA0..+0x1AAC`、`+0x1BB0`、`+0x1C44/+0x1C64`、`+0x12E98/+0x12E70`。Actions 状态/Artifact 待核验。
- 下一步先从 current XY 的 WRITE sites 反向追踪；不要仅凭 `0x182AFB290` 的 caller 关系猜测位置提交。

## 最新增量（2026-11-29）：Live XY / target-cache 字段追踪

- Run 46260000574 成功，Artifact 15310100270（SHA-256 `5c7529f7226ca08afb1cf85e476be8fdd9472eb444f4f3a23985be4b34caa93a`），game_plugin.dll SHA-256 `4781439443abfb4b8197de03f1bed5b76063c862d014cfe01c5f54d83c9875ee`。
- 新报告：[Live XY / Target Cache Field References](../reverse-engineering/FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md)。
- `0x182AFB290` 是球员筛选/排序函数：读取当前坐标和 evaluator index 0x17/0x11/0x43，按 phase 和空间条件评分，写 match context `+0x3E0` 球员指针数组；不写当前坐标，不能当 Transform commit。
- `0x184865900` 是优先新目标：同一 RSI 基址读取 `+0x140/+0x144`、写 `+0x1AA0/+0x1AA4`。还未反编译定性。
- Run 46261766193 扩展反编译 workflow 已修正 shell seed 参数并在运行；前一次失败原因为反斜线作为额外 Ghidra 参数传入，field scan 本身成功。
- 下一步先读取扩展 Artifact，定性 `0x184865900`、`0x1832240A0` 和 `+0x1BB0` writer；只认对象身份与直接数据流证据。

## 最新增量：Run 46261766193 已确认 same-player movement record → target cache

- Run 46261766193 success，Artifact 15310602233，SHA-256 `a2fa4c3d76d2ac1aead184a407f0c8f578fa50024ba4513f0c0c39427bd4d0ae`。
- 新报告第 6 节：[Live XY / Target Cache Field References](../reverse-engineering/FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md)。
- `0x1832240A0` 对当前球员 `lVar19` 调用 `0x1848B2CD0`，将同一球员 `lVar19+0x1BB0` 作为输入参数，返回向量写回同一球员 `lVar19+0x1AA0`，并设置 `+0x23E1=1`；之后以目标距离更新 match-context selected-player pointers `+0x12E98/+0x12E70`。E3。
- `0x184865900` 也在同一 player-like 对象上读 `+0x140/+0x144`、写 `+0x1AA0..+0x1AAC`，是复杂 per-player target/spatial candidate function。
- `0x1828D1650` 写 movement record `+0x1BB0..+0x1BBC`、设 `+0x1C64=0x5858`，随后调用 `0x180045AC0`。这就是当前下一项 immediate consumer。
- Run 46262462851 已加入 `0x180045AC0` 的 Ghidra 定点反编译，状态执行中。不要把目前的 E3 输入关系误写成 Transform/physics commit。

## Run 46262462851 新增结论：下一轮已锁定四个消费端

- Run 46262462851 success，Artifact 15311310242，SHA-256 `789230f374a30665498f8a1aefd073b329699ebe6608e0c7cf0dc55c0cc84f6a`。
- `0x180045AC0` 直接不读 `+0x1BB0/+0x1C64/+0x1AA0` 等字段，属于状态/事件更新，不是 movement-record consumer；`0x1828D1650` 的调用关系不证明移动执行。
- `0x18481A6A0` 的 movement-like record 写入属于 Advanced Shot Zone spatial processing。
- Run #3 field-xref 多字段交集锁定：`0x180107910`、`0x1848BC3F0`、`0x1848E7EF0`、`0x1848EFBC0`。
- Run 46263274771 已排队，专门反编译上述四个函数。下一步追 +1BB0/+1C64 → +1AA0 → physics/Transform，不重复广扫。

补充限定：`0x180107910` 虽然读 +0x140/+0x1BB0、写 +0x1AA0 和状态 0x71，但复用 Run #36/Run #8 call-xrefs 可见它调用 `0x1801691C0`（shot-event payload finalizer）、`0x18498D400`（shot-event clock/phase normalizer）及 `0x184709800`（movement-history sample updater）。因此先归入 shot-event / shot-payload 分支，不作为通用移动执行器；Run 46263274771 将用于确认其具体消费方式。通用移动候选优先剩 `0x1848BC3F0`、`0x1848E7EF0`、`0x1848EFBC0`。

## Run 46263274771：movement output buffer 已定位

- Artifact 15310689880，SHA-256 `fb554c1460a27a3baf6c517caaee871d57aa79c2524c337bc484591adafd177b`。
- `0x1848BC3F0` 将 role/phase gate（调用 `0x1800A8F70`）与 target-cache helper `0x1848B2CD0` 结合，输出空间候选向量。
- `0x1848E7EF0` 是 current XY / target cache / related movement record / state 的布尔门控。
- `0x1848EFBC0` 读取 +0x1BB0 和 +0x1C64，按状态/空间条件将 16-byte movement record 复制到 caller-owned `*param_5` 输出缓冲。它是目前最接近 movement command/output 的节点，但没有写 current XY。
- `0x180107910` 是 player teardown/unregister，不是通用 movement consumer。
- 已新增 callgraph script `TraceNativeCallGraph.java`；Run 46263959158 正在执行，输出关键函数的 direct callers/callees。

## 新增：修正 callgraph 证据缺口

- Run 46263959158 Artifact 15311327622 中 `native-function-callgraph.tsv` 只有表头。原因是 Ghidra 项目使用 `-noanalysis`，ReferenceManager call refs 未建立；不可据此声称函数没有 callers。
- 新增 Capstone direct-call scanner `scripts/engine_analysis/scan_native_direct_callgraph.py`，通过 PE exception-directory runtime boundaries + x64 CALL 指令，导出 direct callers/callees。
- Run 46265851411 已完成 field scan 与 direct-call scan，Ghidra caller 定向反编译仍在执行。等 Artifact 后，优先追 `0x1848EFBC0` caller 的 `param_5` output buffer。

## Run 46265851411：EFBC0 的直接调用者

- Artifact 15312650831，SHA-256 `16c6bfeb7986a3284bf3f49fb85d32c8e0a8c6a9d94c9f69ab972ae63e87fefc`。
- `0x1848EFBC0` direct callers：
  - `0x18485B2B0` @ `0x18485B769`
  - `0x184862CB0` @ `0x1848631B4`
  - `0x18487FE80` @ 七处：`0x184880A36`、`0x184880CA1`、`0x184880EC8`、`0x184882EEC`、`0x1848834EC`、`0x1848836DC`、`0x184883BED`
- `0x18487FE80`：角色/阶段/空间候选 gate，调用 EFBC0 并按 bool 结果接受或 fallback；Run 46266902145 已确认其直接调用者是 `0x184865900`，调用点 `0x184866ACA`、`0x18486CEC4`。
- `0x18485B2B0`：状态/动作记录处理；`0x184862CB0`：时间窗/空间 gate。二者均非位置提交。
- EFBC0 内部调用 `0x1800A8F70` 和 `0x1848B2CD0`，连接 tactic candidate gate 与 target-cache 计算。
- Run 46266902145 查 indirect dispatch pointer refs；Run 46266986981 重跑 parent decomp（修复缺少 Java/ghidra 目录问题）。

## 2026-11-29 最新：上游协调函数候选

- Run 46266902145 Artifact 15312612542：`0x184865900` 直接调用 `0x18487FE80`、`0x18485B2B0`、`0x1848E7EF0`，成为多个 movement-output 分支共同上游候选（E2）。
- `0x18485B2B0` 的其他 callers：`0x184856010`、`0x18487BFE0`、`0x18487F990`、`0x1849812D0`；`0x184862CB0` caller 为 `0x18485CA40`。
- RVA_DWORD slots 不是已证实的函数指针表。
- Run 46266986981 反编译失败原因为 workflow 重复 mkdir ghidra，已修复为 mkdir -p。
- Run 46267413018 正在反编译 `0x184865900` 和 parent callers，且增加对 `0x184865900` 的上一层 caller 扫描。

## Run 46266902145：修正 caller 关系并找到上游协调者

- Artifact 15312612542，SHA-256 `bf8cc39cd40a5fd8381f0e83e6986d4a09d0f05bd8e727c2c4a7196dd1f79330`。
- `0x184865900 → 0x18487FE80`：`0x184866ACA`、`0x18486CEC4`。
- `0x184865900 → 0x18485B2B0`：`0x184868BB0`、`0x1848703CF`。
- `0x18485CA40 → 0x184862CB0`：`0x18485CAB6`；其他调用 `0x18485B2B0` 的函数见报告第 11 节。
- `0x184865900` 读取 current XY、更新 target cache，并调用 `0x18487FE80` 做 role/phase/spatial candidate gate。当前链为 `184865900 → 18487FE80 → 1848EFBC0 → 1800A8F70/1848B2CD0`。
- 之前“18487FE80 没有 direct caller”的判断作废：之前扫描 target list 未包含它。RVA DWORD 原始匹配也不是函数指针表证据。
- parent workflow 已修复重复 mkdir，并将 `0x184865900` 加入 target/seed；commit `dfc25d88186d562f86daaa21f8cd6e59f935a8bb`。

## Run 46267413018：已追到两个外层 player-state dispatcher

- Artifact 15312514063，SHA-256 `ce0322f44fa7105193ffebc2d7417d3fdd0adba8afa6ab8d63b22da4f0cc0f43`。
- `0x184865900` 的 direct callers：`0x180148310` @ `0x18014845C`；`0x184856010` @ `0x18485628F`、`0x184856BE0)、`0x184859AC5`。
- `0x184856010`：按 clock、phase、role 和空间状态调用 `0x184865900`，对返回值 2 更新 active/related player pointers；并有 `0x18485B2B0` action-record 分支。
- `0x180148310`：调用 `0x1848EA3A0` 取状态码，按 flags dispatch 到 `0x184865900` 或 `0x18485CA40`；后者调用 `0x184862CB0`。
- Run 46267762126 正在继续追这两个函数的 callers。

## Run 46267855520：phase-state conditional transition

- Artifact 15313125835，SHA-256 `156b7acf34a277bedc2598b09dea2790d4db4371ccb075b350c7a57ccfc48a35`。
- `0x184856010` 在两处调用 `0x180148310`：`0x184859223`、`0x18485A137`。
- `0x184856010` 在三处调用 `0x184865900`：`0x18485628F`、`0x184856BE0)、`0x184859AC5`。
- 当 `0x184865900` 返回 2，phase coordinator 写相关 player pointer、`param_8[0x18]=0xFFFFFFFF)、`MATCH_PLAYER+0x232C) 当前比赛时钟，然后调用 `0x180148310`。返回码含义未确认。
- 下一步：将 `0x184856010` 加入 direct caller scan target，继续找更上层 update driver；追状态和输出到 movement consumer。

## Run 46268142526：phase coordinator 的四个上游

- Artifact 15313161424，SHA-256 `b093bcfa3cbb02151b3671ae47fa6b150bc1ef244aa66f0f13bec3c1be024240`。
- `0x184856010` direct callers：`0x180096E00`、`0x1842D7AC0`、`0x18483A490`、`0x184850710`。
- `0x18483A490` / `0x184850710` 是 player-list batch/update paths；都复制/读取各 player `+0x1BB0) 0xD0 record，再调用 `0x184856010`。
- `0x180096E00` / `0x1842D7AC0` 将 `player+0x1BB0) 交给 `0x18483B820)、`0x18483CDD0)，随后调用 `0x184856010`。
- 下一步：定向分析 `0x18483B820`、`0x18483CDD0)、`0x184709800`，这比继续扩展 phase gate 更接近 movement record 的执行/转换边界。

## Run 46268559972：四条 player-update 分支上溯

- Artifact 15313810477，SHA-256 `a476c54985cee070ab65c4358adf923e3c8fad35283733baca9eb7edebf5335a`。
- `0x18003FEF0 → 0x18483A490`；`0x1847DDD40 → 0x184850710`；`0x1842D3910 → 0x1842D7AC0`；`0x180096270 → 0x180096E00`。
- 这些分支都汇入 `0x184856010)，但不能未经动态证据认定同一 tick path。
- `0x180096270` 明确遍历 player list 并比较 current XY/边界；`0x18483A490` 和 `0x184850710` 处理 player batch records。
- Run 46268837005 正在分析 `0x18483B820)、`0x18483CDD0)、`0x184709800) 的 movement-record 近端消费。


## Run 46268837005：phase-record spatial relationship gate

- Artifact 15312848841，ZIP SHA-256 `546ffeb17730d84b4b0961382c61903da3783c2445567c59d392b3b6dfa99232`。
- `0x18483CDD0` 根据 team `+0x718` 选择 related player IP/OOP record（`+0x1278/+0x1350)），消费多组 bit masks；结合 current XY、related player `+0x1BB0/+0x1BB4)、`0x1848B68D0` candidate position 与 `0x1848B2CD0` target helper，更新 related context `+0x670) 和 player flags `+0x23E0/+0x23E1)。E3：phase state → spatial relationship/assignment gate；UI 名称与物理移动提交未知。
- `0x18483B820` 是 related-object/time/space eligibility coordinator；`0x184709800` 是广泛复用的 sample/position helper，必须按 caller/object context 分析。
- 新报告：`FM27_27.1.1_MovementRecordPhaseSpatialConsumers_Run46268837005_20261129.md`。
- Run 46269159762 正在追 `0x18003FEF0` parent caller 与上述 helper consumers；先核验 Artifact。下一重点：`+0x670/+0x23E0/+0x23E1) 下游消费者、B68D0/B2CD0 输出和 current XY writer。
- 不做 FMF 改动；未运行动态行为/胜率实验。


## Run 46269159762：match update scheduler candidate

- Artifact 15313476742，ZIP SHA-256 `9671615aec45a01bdadc5b2ad9d05005e3966e4c03951d39bf48731465b6e035`。
- 新链：`0x1847D6F60 → 0x18003FEF0 → 0x18483A490 → 0x184856010`；callsite `0x1847D7B49` 与 `0x18003FFE6`。
- `0x1847D6F60` 维护 `+0x154EC) match clock、遍历双队 player list、选择 IP/OOP phase snapshots，并在 clock/event gate 调用 `0x18003FEF0)，随后 `0x1847DA350) 并更新 `+0x154BC)。E3：match-level update/scheduler candidate；它自己的 caller 和实际 cadence 未知。
- 新报告：`FM27_27.1.1_MatchUpdateOrchestrator_Run46269159762_20261129.md`。
- Workflow commit `7ee953d7ed370cab947d20fe43cf48e90bcdb41f` 正在等待 Actions run，目标为 `0x1847D6F60) 的 direct caller。
- 下一重点：找到 `0x1847D6F60) parent；追 `+0x670/+0x23E0/+0x23E1) 消费者和 candidate/target helper 输出；继续定位 current XY writer。没有 FMF 改动或胜率实验。


## Run 46269675716：match update chain 上溯

- Artifact 15313242806，ZIP SHA-256 `6958c0152b95e585be234398abf9aa59b0916144a21262531d6f87d0813c9658`。
- 新链：`0x1847C58C0 → 0x1847D6F60 → 0x18003FEF0 → 0x18483A490 → 0x184856010`，C58C0 callsite `0x1847C6227`。
- `0x1847C58C0` 是大型 match context processor，清理/重建多组动态数组并处理 match/team/player state；direct-call scan 未发现 caller，需查 indirect CALL/JMP、vtable、callback/函数指针引用，不能断言无上游或 top-level tick。
- B2CD0/B68D0 新证据：`0x184709800 → 0x1848B2CD0` @ `0x1848B4A13`；`0x1848BC3F0 → 0x1848B68D0` @ `0x1848B6AC4`。其余调用点按既有报告保留，逐 caller追踪。
- 新报告：`FM27_27.1.1_MatchUpdateParentAndSpatialConsumers_Run46269675716_20261129.md`。
- Run 46270344994 已完成（Artifact 15313513038）；新报告 `FM27_27.1.1_MatchStateDispatcherAndTargetCache_Run46270344994_20261129.md`。
- 当前活跃 Run 46273433077：追 C5350 direct caller，并扫描 MATCH_PLAYER `+0x140/+0x144` 明确 WRITE sites；目标缓存 `+0x1AA0..+0x1AAF` 已与 current XY 区分。无 FMF/胜率实验。


## Run 46270344994：match-state dispatcher 与 target-cache builder

- Artifact 15313513038，SHA-256 `3fed8abbe47249d50efcf563e7b60d4a93d42851c84d73c2d8737369084d2807`。
- 新 direct CALL：`0x1847C5350 → 0x1847C58C0` @ `0x1847C5450`；当前静态链：`0x1847C5350 → 0x1847C58C0 → 0x1847D6F60 → 0x18003FEF0 → 0x18483A490 → 0x184856010`。
- C5350 是 match state/mode/clock 驱动的 dispatcher candidate；它自身 caller 和顶层 Tick 仍未知。
- B2CD0 调 B68D0 生成候选位置并写 `+0x1AA0..+0x1AAF` target cache；B68D0 读取 current XY `+0x140/+0x144`，输出写 caller buffer。没有证明 live XY 写回。
- 新报告：`FM27_27.1.1_MatchStateDispatcherAndTargetCache_Run46270344994_20261129.md`。
- 当前 Run 46273433077 正在扫描 C5350 callers 与 `+0x140/+0x144` 等字段引用；完成后优先反编译明确 WRITE 的函数，并确认对象身份和最终 consumer。


## Run 46273433077：C5350 多入口与坐标字段候选

- Artifact 15315137109；SHA-256 `2284aa0739dd14f95bf7e5fa533ce6b5180ef5ecdcbb5c0c4ec82d2b3ff49929`。
- C5350 有 16 个 direct CALL sites / 9 个 callers：`180C5CFF0`、`180E0A3B0`、`180E0B300`、`1828C1020`、`1828CBE50`、`1828CD300`、`1832240A0`、`183B2B020`、`184C28970`。重要分支为 runtime controller、state-machine coordinator、phase/event progression 和 context-specific event simulation。
- 不得将多个调用上下文直接合并成单一 Tick。
- +140/+144 全局 offset sweep 误报严重，first-80 seed 按地址排序，已废弃；下一 workflow 已移除宽扫描。
- 当前 Run 46274355467：只追九个 driver 的 callers，以及五个候选写入函数 `1842D1EE0/1847CC0C0/1847CD7D0/184BF1290/184559D70`；目标是对象身份与真实 live XY commit，不做无关扫描。
- 新报告：`FM27_27.1.1_MatchStateDriverCallers_Run46273433077_20261129.md`。


## Run 46274355467：match-player position writeback 已确认

- Artifact 15315851370；SHA-256 `d6287144b1de81f7fd96c73821b8c09200dab49db51a7e054b47c557f00015f0`。
- `0x1847CD7D0` 遍历 match context `+0x14ED8/+0x14EE0` 的球员列表，按 clock `+0x154EC` 读取 player `+0x170/+0x180` 样本缓冲区，写回 `+0x140/+0x144/+0x148/+0x14C`。
- C58C0 在 callsite `0x1847C59F1` 先调 D3650，再在 `0x1847C59F7` 调 CD7D0；CD7D0 另有 `0x1842D3910`、`0x180053380`、`0x18007EB10`、`0x1800945C0` callers。
- E3：match-player position sample → current coordinate fields writeback 已确认；Unity Transform/physics/render commit 未确认。
- 下一步只追 D3650/CE1B0 与差异化 callers，不再做全模块 offset scan。
- 报告：`FM27_27.1.1_MatchPlayerPositionWriteback_Run46274355467_20261129.md`。


## Run 46274820793：driver parent tree 与 phase-bit sample gate

- Artifact 15315509048；SHA-256 `5b8a9866797ca63a262c945f4613efea0ce2575687bbdb4383a7832e9fec9ce9`。
- C5350 parent edges：`180C4A620/180EC4410→180C5CFF0`；`180E5C4C0→1828C1020`；`180C5D6A0→1828CBE50→1828CD300`；`18324F0C0→1832240A0`；`180885130/183B31190→183B2B020`；`1805D6F30/18324ECB0→184C28970`。
- `180E0A3B0/180E0B300` 无已知 direct caller，不认定 top-level Tick。
- `184709800` 读取所选 IP/OOP record bit0，并据此选择 `1847B9BE0` 的 context input；该 phase bit 已证明进入 spatial/sample behavior gate，UI PI/TI 语义未映射。
- 新报告：`FM27_27.1.1_MatchDriverParentsAndPhaseSampleGate_Run46274820793_20261129.md`。
- 下一步只反编译 `1847D3650/1847CE1B0/1847B9BE0`；不要重复全模块 offset 扫描。


## Run 46275545632：sample-track object 与 match-player 样本分支已分离

- Artifact 15314929981；SHA-256 093c4d5fd0b88844c7c4d570a08e013249b9bd5abc3774b819a301db78b3ebad。
- 报告：[SampleTrackUpdaterAndClockContext](../reverse-engineering/FM27_27.1.1_SampleTrackUpdaterAndClockContext_Run46275545632_20261129.md)。
- D3650 是 match-clock 状态上下文 updater；不是坐标生成器。
- CE1B0 的首参是 sample-track-like object，使用自身 +100/+F0 buffers、+C0..+CC current sample fields；与 MATCH_PLAYER +170/+180 buffers 不同对象。
- CD7D0 的 player branch 从 MATCH_PLAYER +170/+180 取样写 +140..+14C；缺样本时调用 184709800。之后 CE1B0 更新多个 team/match sample tracks。
- 下一项工作：核验 workflow fm27-phase-sample-producer-trace.yml，检查 184709800 和强制识别的 1847B9BE0；禁止重扫 D3650/CD7D0/CE1B0。


## Run 46277321661：phase-gated sample synthesis 已闭合到扩展样本记录

- Artifact 15317081127；SHA-256 ccda6a399d4b6ed75bcc1d1ff0d2e59de126b0fc36981597b701121099bba060。
- 报告：[PhaseGatedSampleSynthesis](../reverse-engineering/FM27_27.1.1_PhaseGatedSampleSynthesis_Run46277321661_20261129.md)。
- 0x1847B9BE0 是二维方向查表/量化函数，不是移动执行器。
- 0x184709800 是 phase-aware sample synthesizer，向 MATCH_PLAYER base +0x170 写 0x20-byte extended sample records。
- IP/OOP phase bit0 选择方向参考向量；B9BE0 direction code 写入 record +0x16。E3：phase gate 已接入真实时间序列样本记录；UI PI/TI 名称仍未知。
- 下一步：追 subobject +0x200 auxiliary vector 和 alternate vector 的 writer/initializer；对照现有 IL2CPP dump/fm-ta catalog 映射 bit0 的 managed option；再追 runtime movement/physics/Transform consumer。禁止重扫 709800/B9BE0 主体。


## 当前 active follow-up：Run 46278083279

- Workflow：[phase direction vector source trace](../../.github/workflows/fm27-phase-direction-vector-source.yml)，当前 queued。
- 只追 +0x200/+0x280 auxiliary vector writers、+0x1A0 alternate vector 和 IP/OOP phase refs；不重扫 709800/B9BE0。
- Artifact 完成后，按对象身份追写入值来源和上游 tactic input。


## 最新交接：Run 46278793177 完成；嵌套 context vector writer 追踪进行中

- 新报告：[FM27_27.1.1_PhaseDirectionVectorWriterCandidateAudit_Run46278793177_20261129.md](../reverse-engineering/FM27_27.1.1_PhaseDirectionVectorWriterCandidateAudit_Run46278793177_20261129.md)。
- Run 46278793177 success；Artifact 15317725291；SHA-256 `7d7c966abfbeacf710098f7d1cf268e103f7103a6beadaf8b8145247d25613e5`。
- 29 个 corrected VA seeds 中 27 个成功；0x18297EB80 指令重叠失败，0x18299E640 timeout。
- 关键对象纠正：在 0x184709800 调用上下文，param_1=MATCH_PLAYER+0x80；param_1+0xE0 是 context pointer，param_1+0xE8 是 associated player/context pointer。方向参考 vectors 在 context +0x153F8 所指 nested object 的 +0x1A0/+0x200，不是 player +0x200。
- phase bit0（IP/OOP snapshot 由 team +0x718 选择）与 context/related-player condition 一起选择 nested vector，调用 B9BE0 得到 heading code 并写 sample +0x16。不要把 bit0 映射成具体 UI PI/TI，尚无 managed serialization 证据。
- 本轮候选反编译没有确认 nested vector writer。0x1847AD440 等已确认是空间/phase consumers；0x1817D6260、0x18018C970 的 +0x200 命中是不同对象/不同字段。
- 当前 active Run 46280162500：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46280162500)。workflow `.github/workflows/fm27-context-direction-vector-writer-trace.yml`，扫描 +0x153F8 pointer 与 nested +0x1A0/+0x200/+0x278/+0x27C，筛选 writers 并追 direct callers。
- 下一步：先核验 Run 46280162500 的 candidate ranking、Ghidra decompilation 和 caller graph；只追对象身份闭合的写入者。禁止重复旧 offset sweep、709800/B9BE0 主体反编译。无动态实验/胜率结论，无 FMF 修改。


## 最新交接：nested context spatial reference initializer

- 报告：[FM27_27.1.1_NestedContextSpatialReferenceLifecycle_Run46280162500_46280772925_20261129.md](../reverse-engineering/FM27_27.1.1_NestedContextSpatialReferenceLifecycle_Run46280162500_46280772925_20261129.md)。
- Run 46280162500 / Artifact 15317389095 / SHA-256 `e86401a4eac4ce095982723cc15ac8d12a28028c56e7d9d47f98177976c7cb1f`；Run 46280772925 / Artifact 15317647388 / SHA-256 `c4dde05a13bae36b6e4a416e73e101ea61509e8a46d9c2384106b23f62859f8c`。
- 0x184C045E0 分配 0x3B0 nested object，调用 0x184C04C20 初始化并写 context+0x153F8；0x184BFECC0 是释放路径。
- 0x184C04C20 thunk target 0x1977A07B0 调用 0x184C04DA0(new+0x1A0)；0x184C038C0 thunk target 0x197798300 调用 0x184C039C0(nested+0x1A0) 处理版本化 stream。
- +0x1A0/+0x200 很可能是 0x60 stride spatial reference records 的相邻槽位；0x1847AD440 按 0x60 stride 索引，0x1847BAC10 选择两槽计算方向。
- 当前 active Run 46281074280：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46281074280)。目标是 decompile 0x184C04DA0、0x184C04D60、0x184C039C0，明确记录构造和加载值来源。
- 不重复全局 offset scan、709800/B9BE0 主体；不映射未证实的 UI PI/TI，不做胜率声明，不生成 FMF。


## 最新交接：两条空间参考记录布局已确认，正在追值来源

- 报告：[FM27_27.1.1_SpatialReferenceRecordArrayLayout_Run46281074280_20261129.md](../reverse-engineering/FM27_27.1.1_SpatialReferenceRecordArrayLayout_Run46281074280_20261129.md)。
- Run 46281074280 / Artifact 15317727659 / SHA-256 `31d6b8a055ef0dc53627b01d305906345259c05e117ca996ff87536b5440f6cd`。
- 0x184C04DA0(nested+0x1A0) 清零 0xD0 bytes，覆盖两条 0x60-byte records：record0 nested+0x1A0，record1 nested+0x200；+0x270/+0x278 是 bounds-like constants，+0x280 是 -1.0f sentinel pair。
- 0x184C039C0 通过 stream vtable +0x28 处理该子对象，调用 0x180182AB0(stream,nested+0x260) 与 0x180182B50(nested+0x1A0,stream)。
- 当前 active Run 46281472696：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46281472696)，反编译上述 stream helpers 与 match setup helpers。
- 下一步只追 record nonzero values 的来源，判断来自 serialized config、match setup 还是 runtime tactic input；不要猜 UI PI/TI。无动态实验/胜率结论，无 FMF 修改。


## 最新交接：空间记录字段布局已拆解，正在追调用者/值来源

- 报告：[FM27_27.1.1_SpatialReferenceRecordStreamLayout_Run46281472696_20261129.md](../reverse-engineering/FM27_27.1.1_SpatialReferenceRecordStreamLayout_Run46281472696_20261129.md)。
- Run 46281472696 / Artifact 15318486534 / SHA-256 `94ab4604553827246be1faa61a840596d48133521c473ea538e1cf0860e92423`。
- 两条固定记录：record0 nested+0x1A0，record1 nested+0x200，各 0x60 bytes；每条含六组 3-component 32-bit values，组步长 0x10。0x180182B50 处理 record0，0x184C039C0 内联处理 record1。nested+0x260 另有 3-component field，由 0x180182AB0 处理。
- 六组数据的语义和 record0/1 的 side/phase 含义未知；不要猜成六名球员或阵型槽位。
- 当前 active Run 46281869342：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46281869342)，追 ctor/serializer/setup/stream helpers 的直接调用者与 concrete stream source，不做新的 offset scan。
- 下一步找非零值的实际上游写入者，再映射 formation/role/duty/PI/TI。无动态实验/胜率结论，无 FMF 修改。


## 最新交接：直接调用图已闭合，正在定位 stream owner

- 报告：[FM27_27.1.1_SpatialRecordLifecycleCallerGraph_Run46281869342_20261129.md](../reverse-engineering/FM27_27.1.1_SpatialRecordLifecycleCallerGraph_Run46281869342_20261129.md)。
- Run 46281869342 / Artifact 15318263951 / SHA-256 `2b843853dac91f87747e1119d7c3f1c3ba61723f68583f37b638ceaaca4acf94`。
- 0x184C04DA0 只有 constructor target 0x1977A07B0 直接调用；0x184C039C0 只有 stream target 0x197798300 直接调用；0x184C03540→0x184C038C0→0x184C039C0。
- 0x184C03540 有 13 个 callers（列表见报告）；下一步通过这些 caller 的 decompilation 定位 param_2 stream object 和 vtable +0x28 实现，判断记录值从 match setup/save/config 哪条路径来。
- 当前 active Run 46282202987：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46282202987)，只做有限 caller decompilation，不做 offset scan。
- 无 UI PI/TI mapping、无动态实验/胜率结论，无 FMF 修改。


## 最新交接：stream callers 已拆解，正在定位具体 stream vtable

- 报告：[FM27_27.1.1_SpatialRecordStreamCallerAudit_Run46282202987_20261129.md](../reverse-engineering/FM27_27.1.1_SpatialRecordStreamCallerAudit_Run46282202987_20261129.md)。
- Run 46282202987 / Artifact 15318781552 / SHA-256 `0216d0f34180cf696a48e377c37ee32032240ce6f4071031a689ba00530d0615`。
- 19 个目标函数全部反编译。0x184C03540 的 13 个直接调用者都把 stream object/wrapper 传入同一序列化路径。
- 0x1807E67C0 创建 stream wrapper，检查 magic 0x2E706B6D（bytes `mkp.`），然后调用 0x184C03540。不要推断 `mkp.` 就是 tactic file。
- 当前 active Run 46282546960：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46282546960)，反编译 stream factories/wrappers，定位 vtable slot +0x28 的具体实现和底层 buffer owner。
- 下一步追 stream data source，判断空间记录来自 match setup、tactic config、save/load 或其他来源。无 UI mapping、无动态实验/胜率结论，无 FMF 修改。


## 最新交接：stream wrapper vtable 已定位，正在解 +0x28

- 报告：[FM27_27.1.1_SpatialRecordStreamWrapper_Run46282546960_20261129.md](../reverse-engineering/FM27_27.1.1_SpatialRecordStreamWrapper_Run46282546960_20261129.md)。
- Run 46282546960 / Artifact 15318582966 / SHA-256 `a568cd04dc73c797ef06e35490668bcf7920831ae090cbfc8dd1247a406ea277`。
- 0x180F3F7E0 thunk target 0x189EB8930 初始化 wrapper，vtable = 0x184C3FDC8，保存底层 stream pointer。
- 0x181497AF0 与 0x184C039C0 都使用 vtable slot +0x28 传输字节；前者读 header，后者处理空间记录字段。
- 当前 active Run 46282925711：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46282925711)，解 vtable 0x184C3FDC8 slots +0x10..+0x40，优先 +0x28。
- 不推断 `mkp.` 是战术文件；无 UI PI/TI mapping、无动态实验/胜率结论，无 FMF 修改。


## 最新交接：stream +0x28 已解析，正在追 buffer owner

- 报告：[FM27_27.1.1_StreamWrapperVtable_Run46282925711_20261129.md](../reverse-engineering/FM27_27.1.1_StreamWrapperVtable_Run46282925711_20261129.md)。
- Run 46282925711 / Artifact 15318941803 / SHA-256 `6c521005dd77f113348f07b18f8b5397007c715c13f78cb99a0ba6ab82670130`。
- wrapper vtable 0x184C3FDC8 slot +0x28=0x180F3F830，执行有界内存读取；slot +0x18=0x180F3F8A0 seek。
- underlying object vtable=0x184CA69A8；对象 +0x10 保存 buffer pointer，+0x18 保存 length，来自 0x1807E67C0 的 descriptor param_3。
- 当前 active Run 46283253829：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46283253829)，解 underlying vtable +0x08/+0x10 并追 0x1807E67C0 的 callers。
- 下一步定位 descriptor buffer owner，判断数据是否来自战术配置/比赛设置/存档；不推断 `mkp.` 语义。无 UI mapping、无动态实验/胜率结论，无 FMF 修改。


## 最新交接：buffer reader 已定位，主线回到 IP/OOP snapshot 写入者

- 报告：[FM27_27.1.1_SpatialRecordBufferSourceTrace_Run46283253829_20261129.md](../reverse-engineering/FM27_27.1.1_SpatialRecordBufferSourceTrace_Run46283253829_20261129.md)。
- Run 46283253829 / Artifact 15319605011 / SHA-256 `4a665ff0abe07855526fb7f5ecc2446eb2196a98a40c442ced36456800e5395a`。
- underlying vtable 0x184CA69A8：+0x08 返回 object+0x10 buffer pointer，+0x10 返回 object+0x18 length；0x1807E67C0 将 descriptor param_3+0x20 和 param_3[6] 写入该对象。direct incoming caller 为空，可能间接注册调用；先封存。
- 当前 active Run 46283638508：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46283638508)，定点反编译 0x18006BB00、0x18006FFF0、0x180072B20、0x182AF75C0、0x1833E5060，核实 MATCH_PLAYER+0x1278/+0x1350 phase snapshot writer 的对象身份和上游输入。
- 不重复 offset scan；无 UI PI/TI mapping、无动态实验/胜率结论，无 FMF 修改。


## 最新交接：空间记录流已追到 buffer descriptor，正在找原始 producer

- 报告：[FM27_27.1.1_SpatialRecordBufferDescriptorPath_Run46283253829_46283980630_20261129.md](../reverse-engineering/FM27_27.1.1_SpatialRecordBufferDescriptorPath_Run46283253829_46283980630_20261129.md)。
- Run 46283253829 Artifact 15319605011 SHA-256 4a665ff0abe07855526fb7f5ecc2446eb2196a98a40c442ced36456800e5395a；Run 46283980630 Artifact 15318789736 SHA-256 3e9f167c65496dded62b3a70afeb9f09b993aaf31e09b44062522fe8eaf386c0。
- 0x1807E67C0 descriptor param_3+0x10 = buffer pointer，+0x18 = length；0x184CA69A8 是 descriptor vtable；0x180F3F7E0 创建 stream wrapper，0x184C3FDC8 是 wrapper vtable，slot +0x28 → 0x180F3F830 bounded read。header magic bytes are mkp.，不能据此断言是 tactic file。
- **callgraph 重要更正：** OUT_CALL 是 selected function 调用的 callee，IN_CALL 才是 caller。Run 46283253829 对 0x1807E67C0 没有 IN_CALL，原始 descriptor producer 未找到；此前 19 个 OUT_CALL 不是 callers。
- 当前 active Run 46284143210：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46284143210)，用 Ghidra code/data xrefs 找 function-pointer refs；Run 46283638508 并行追 IP/OOP phase writers。
- 目标仍是从真实数据源建立 tactical input → native record → behavior/outcome 链；不猜 UI 名称、不宣称胜率、不改 FMF。


## 最新交接：team 11-slot IP/OOP tables 已连到 MATCH_PLAYER

- 报告：[FM27_27.1.1_IPOOPTeamSlotToMatchPlayerSnapshot_Run46283638508_20261129.md](FM27_27.1.1_IPOOPTeamSlotToMatchPlayerSnapshot_Run46283638508_20261129.md)。
- Run 46283638508 / Artifact 15319063619 / SHA-256 \`b15797188c83dfe4bc704c890637cd861af7b364d9fbbd74054a2414b4f8dff5\`。
- IP table +0x1938, stride 0x48 → MATCH_PLAYER +0x1278/+0x12B8/+0x1300；OOP table +0x1C58, stride 0x48, remap +0x1FBC → player +0x1350/+0x1390/+0x13D8。
- Writers: 0x18006BB00 IP; 0x18006FFF0 OOP; paired refresh 0x184C26A00; per-player refresh 0x180072B20.
- 当前 active Runs 46284925285/46284918853：扩展 tactical instruction/role trace，新增 writer/helper seeds 和字段扫描。
- 下一步拆 record +0x00/+0x40 各字段、role/duty compact IDs +0x22D8..+0x22E4、以及上游 tactic manager writers；不要猜 UI 名称。无动态实验/胜率结论，无 FMF 修改。


## 最新交接：team slot qword 已连到 role/duty compact fields

- 报告：[FM27_27.1.1_TeamSlotRoleDutyBitfieldBridge_Run46284925285_20261129.md](FM27_27.1.1_TeamSlotRoleDutyBitfieldBridge_Run46284925285_20261129.md)。
- Run 46284925285 / Artifact 15319663376 / SHA-256 \`9689bf7188a926b9429d9906faaca853e0b3d8da0cd98bf30ace2b839cffadda\`。
- IP record +0x40（team +0x1978）→ MATCH_PLAYER +0x1300；OOP record +0x40（team +0x1C98）→ MATCH_PLAYER +0x13D8。0x180103A10 已知将这些相位 qword 按 role/duty masks 转成 compact IDs +0x22D8/+0x22DC/+0x22E0/+0x22E4；converter 与 enum mapping 不重复。
- +0x00 dword 是独立 phase snapshot，bit0 被 0x184709800 用于空间参考向量选择。
- 0x182B57BA0 另有 0x48-byte instruction records 和 two-byte option pairs，查表后修改 bitset 并调用 per-player helpers；UI PI/TI mapping 未确认。
- 当前 active Run 46285846965：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46285846965)，追 team slot record 的原始 writer 和 caller。
- 下一步闭合 0x18484D320/0x184969440 的传入参数，解析 0x182B57BA0 lookup tables/调用者；不猜 UI 名称、不做未验证胜率声明。


## 最新交接：IP/OOP tactical slot mutator 已找到，追 param_3 来源

- 报告：[FM27_27.1.1_TeamTacticalSlotMutationAndConsumption_Run46286369330_20261130.md](../reverse-engineering/FM27_27.1.1_TeamTacticalSlotMutationAndConsumption_Run46286369330_20261130.md)。
- Run 46286369330 success / Artifact 15319923280 / SHA-256 `81c0e32de198b250002f3132839d8933ee4e4b01f9d807a18262102a611e950a`。
- IP table team+0x1938，OOP table team+0x1C58；各 11 records，stride 0x48。record+0x00 selector dword；record+0x40 option/role-duty carrier qword。
- 0x184848060 (IP) / 0x1848484F0 (OOP) 按 slot 更新记录，param_3 pair list 每 0x10 bytes 为 selector dword + qword option mask；selector 匹配则写入 +0x40，否则生成 fallback bits。
- 0x18484D320/0x184969440 分别消费 IP/OOP table；0x180069A30 refresh orchestration；0x1800773F0/0x18007DBA0 做 phase table bitfield normalization。
- +0x40 qword 已连接到 MATCH_PLAYER phase snapshot 和 compact role/duty ID 转换，但 UI label / 每个 bit 对应的 PI/TI/role 尚未完全确认。
- 当前 active Run 46287380710：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46287380710)，追额外 manager callers 与 pair-list 数据来源。次级 Run 46285304580 追 spatial stream indirect xrefs。
- 不重复 broad scan；先闭合 pair-list 构造与 caller 参数，再映射 UI enums 和 behavior consumers；之后才做单变量动态实验。无 FMF 修改。


## 最新交接：compact role selector → option scoring

- 报告：[FM27_27.1.1_RoleSelectorConversionAndPerSlotOptionScoring_Run46287380710_20261130.md](../reverse-engineering/FM27_27.1.1_RoleSelectorConversionAndPerSlotOptionScoring_Run46287380710_20261130.md)。
- Run 46287380710 success / Artifact 15320627192 / SHA-256 `3e0478d31450b1cc8656ea9a54799cb219be2863546c068f93bef18954d2c570`。
- IP 0x181BCA6D0 / OOP 0x181BCE1A0 接收 11-byte signed inputs（-15..+11），经 0x184F1A9FC lookup 写 selector dword 到各 0x48 slot record +0x00。
- 0x1800982C0/0x18012D9C0 根据 selector 过滤 option bits；0x1828AB4C0 对允许候选调用 0x181C50090 评分，最高分写入 record +0x40。
- +0x40 继续连接 phase-specific MATCH_PLAYER snapshots 和 0x180103A10 compact role/duty fields；UI labels/PI/TI bit meanings 尚未确认。
- 当前 active Run 46287888083：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46287888083)，导出 lookup table 并追输入数组来源。
- 不重做 broad scans；先闭合输入 producer、lookup 值、UI enum/display strings，再追 behavior consumers。无动态胜率结论，无 FMF 修改。


## 最新交接：selector lookup 已导出，IP/OOP 输入同源配对

- 报告：[FM27_27.1.1_RoleSelectorLookupAndPairedInputProvenance_Run46287888083_20261130.md](../reverse-engineering/FM27_27.1.1_RoleSelectorLookupAndPairedInputProvenance_Run46287888083_20261130.md)。
- Run 46287888083 success / Artifact 15320661757 / SHA-256 `fd338450e54e7f94e250d9f5de7c9a846ce4166e63c19b30fefb2e283affbf5c`。
- 0x184F1A9FC 27-entry lookup 已提取；signed input -15..+11 → selector dword，精确表见报告。
- 0x180645370 的 0x30-stride record 内 IP input +0x10、OOP input +0x1B；分别传给 0x181BCA6D0 / 0x181BCE1A0。
- 0x1828B51C0 根据 flags 调用 0x1828AB4C0 / 0x1828AB8B0；0x1802B1B00 → 0x1821493B0 → 11-byte buffer 是 structured tactic/config import 候选，但外层格式未证实。
- 当前 active Run 46288363318：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46288363318)，解析 0x181C50090 scoring、IP/OOP scorer 和 parser helpers。
- 不猜 UI labels；先闭合 scorer 输入/输出和 paired source 的上游 owner，再做 enum/string mapping 与 behavior consumers。


## 最新交接：IP/OOP 角色选项算法已区分，正在拆评分特征

- 报告：[FM27_27.1.1_IPOOPRoleOptionScoringAlgorithms_Run46288363318_20261130.md](../reverse-engineering/FM27_27.1.1_IPOOPRoleOptionScoringAlgorithms_Run46288363318_20261130.md)。
- Run 46288363318 success / Artifact 15321062849 / SHA-256 `7117f5a6d8729b9779f0090ad3cd8d60338c8c11f11f45b042a6d3ed4db38feb`。
- IP：0x1828AB4C0 枚举 58 个 allowed option bits，对每个调用 0x181C50090，取最高分写入 +0x40。
- OOP：0x1828AB8B0 是独立路径，按 11-slot player map，使用 0x181003950(mode=2)比较 suitability 和解决 slot conflicts，最终写 OOP +0x40；不调用 0x181C50090。
- 0x1828B51C0 通过独立 flags 触发两条路径。0x181C50090 综合 selector rating、0x181003950、player metadata/traits 和 conditional modifiers。
- 当前 active Run 46288907410：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46288907410)，拆 0x181003950、0x181C67680、0x181758940/FE0、0x1818602F0。
- 下一步明确 scoring inputs/weights 与 UI enum 映射，再追 option bits 的 behavior consumers；无动态实验/胜率结论，无 FMF 修改。


## 最新交接：role suitability scorer 底层逻辑已拆解

- 报告：[FM27_27.1.1_RoleSuitabilityScoreComponents_Run46288907410_20261130.md](FM27_27.1.1_RoleSuitabilityScoreComponents_Run46288907410_20261130.md)。
- Run 46288907410 success / Artifact 15321630500 / SHA-256 `8f2dbfaaee3b6e8f844cd35e35f88a20e8627d8f201f69ae33d48b8dac4b4df8`。
- 0x181758940 将 selector bitmask 映射到 0..14 属性索引并选最大值；0x181758FE0 读取该属性值，对部分索引按关联属性阈值调整。
- 0x181C50090 是 IP candidate scorer：结合 selected attribute、0x181003950 suitability、虚函数属性 IDs、selector groups、上下文 rank/modifiers，输出 1..200。0x181C67680 是独立的 suitability comparator。
- 0x1818602F0 先查 param+0xA8 byte-key/rank lookup，缺失时按 context fallback；raw keys 尚未映射，不能叫 PI/role。
- IP 0x1828AB4C0 与 OOP 0x1828AB8B0 的评分/排序路径不同，保持分开。
- 下一步追 15 属性 context 构造/填充、虚函数 attribute IDs/selector bits 的 enum 对应、lookup population 和 option-bit behavior consumers。不要重复 broad offset scan。
- 无动态单变量实验/胜率结论，无 Unity final commit，无 FMF 修改。


## 最新交接：selector → 15-slot suitability profile 已定位，正在追 profile 来源

- 报告：[FM27_27.1.1_RoleSuitabilityRatingProfileAndScoreComponents_Run46288907410_20261130.md](../reverse-engineering/FM27_27.1.1_RoleSuitabilityRatingProfileAndScoreComponents_Run46288907410_20261130.md)。
- Run 46288907410 success / Artifact 15321630500 / SHA-256 `8f2dbfaaee3b6e8f844cd35e35f88a20e8627d8f201f69ae33d48b8dac4b4df8`。
- 0x181758940 将 selector dword 的 bits 映射到 15-entry profile index，选出最大 rating；0x181758FE0 读取 profile +0x08..+0x16 byte ratings。
- 0x181C50090 IP scorer 经 virtual +0x340 获取 profile，再调用上述 helper；0x181003950 为 IP/OOP 共用 suitability evaluator，OOP 用它比较候选并处理 slot conflict。
- +0x00 selector 与 +0x40 role/duty qword 是不同字段；只有 +0x40 carrier 可按 RoleDutyCompactIds.tsv 解码。
- 当前 active Run 46289445355：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46289445355)，追 vtable +0x340 profile producer、15-byte profile source 和 shared suitability callers。
- 下一步确认 profile byte names and vtable +0x40 score inputs，再映射 UI and behavior consumers；无动态实验/胜率结论，无 FMF 修改。


## 并行进度：PI/TI option application 与 role suitability profile

- Run 46289739916：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46289739916)，正在导出 0x182B57BA0 使用的两张静态表（0x185055108：33×0x18；0x1850554F8：17×0x18），并拆解 0x1828BED60 / 0x1828BDF20 / 0x1828BEA20 / 0x1828BD9C0。
- 既有静态证据：0x182B57BA0 处理 0x48-byte instruction records 与 2-byte instruction/option pairs；表内 ID 列表决定是否允许应用，之后进入 per-player helper。具体 PI/TI UI label 尚未确认。
- Run 46289445355：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46289445355)，追 15-byte suitability profile producer。
- 两条工作流分别解决指令 option mapping 与 role scoring inputs，不重复旧扫描。


## 2026-11-30 最新接续点：PI/TI lookup 与 applier 已成功

- Run 46289739916 success，Artifact 15321661839，报告：`FM27_27.1.1_NativeInstructionOptionTablesAndApplier_Run46289739916_20261130.md`。
- 33-entry team table 对应 catalog 中 29 个 team instruction categories，全部 native_bit arrays exact match；17-entry player table 对应 17 个 PI categories，全部 option-ID arrays exact match。
- `0x182B57BA0` 处理 0x48-stride records：+0x08=0 team records，+0x08=1 player records。Team pairs +0x28，player pairs +0x10；player pair [option ID, category index]。
- PI categories 11..14 route to OOP slot array `param_1+0x438`; all other PI categories route to IP `param_1+0x118`。IP helpers `0x1828BEA20/0x1828BD9C0`；OOP helpers `0x1828BED60/0x1828BDF20`。
- 9 direct callers await source/manager decompilation; team +0xE0 bitset consumers and helper writes to team table/MATCH_PLAYER phase records remain open.
- Parallel role suitability Run 46289445355 success; report `FM27_27.1.1_SuitabilityProfileProducerTrace_Run46289445355_20261130.md`; +0x340 implementation and profile byte producer unresolved.
- Next highest priority: trace the 9 callers of `0x182B57BA0` and exact object/record ownership, then verify helper outputs into known phase snapshot/role-duty carriers. Do not repeat completed table extraction, catalog comparison, or scorer decompilation.
- No dynamic match experiment, no win-rate claim, no FMF changes.


## 2026-11-30 接续补充：profile caller 复核与新 PI/TI caller trace

- Run 46290018548 success，Artifact 15321881399；报告 `FM27_27.1.1_SuitabilityProfileCallerOwnership_Run46290018548_20261130.md`。六个 `0x1816A6BF0` callers 已 decompile，但只确认它们是 scorer consumers，未找到 virtual +0x340 实现或 15-byte profile writer。profile 任务降为次级。
- PI/TI 主线：Run 46289739916 已精确对照 33-entry/17-entry lookup 与 fm-ta catalog，报告 `FM27_27.1.1_NativeInstructionOptionTablesAndApplier_Run46289739916_20261130.md`。
- Run 46290582738 已排队，workflow commit `e0f74111c2c7605787dec827f10c6e0b97702413`。Targets include all nine direct callers of `0x182B57BA0`, `0x181AA0AE0/0x181AA0C00`, `0x18484D320`, `0x184969440`, `0x180069A30`, `0x180103A10`。
- Next: read Run46290582738 artifact; identify 0x48-stride record source, team +0xE0 bitset consumer, four IP/OOP helper write targets, and exact object continuity to team slots/phase records. No repeat of table extraction/catalog mapping.


## 2026-11-30 最新接续点：Run 46290582738 完成

- Artifact 15322320606；报告 `FM27_27.1.1_InstructionRecordLifecycleAndPlayerStatePropagation_Run46290582738_20261130.md`。
- `0x182BBECD0` append event record to match_state +0x630 +0x2F18; `0x182BBF7A0` removes matching record and compacts same vector; both refresh `0x182B57BA0`. `0x1803F6FC0` filters/flushes queued 0x48 records into applier.
- `0x1842F4F90` calls `0x181BD4A80`, then syncs MATCH_PLAYER through `0x180103A10` using player event payload and match_state +0x1C58 + slot*0x48.
- `0x180103A10` copies source records to MATCH_PLAYER +0x12C0/+0x1398 and refreshes IP/OOP role/duty compact IDs +0x22D8/+0x22DC/+0x22E0/+0x22E4. These are compact role/duty IDs, not PI IDs.
- `0x18484D320`/ `0x184969440` read 11-slot structures +0x1938 and +0x1978 to prepare downstream evaluation context. Exact meanings of masked +0x1978 bits remain unknown.
- Run 46331585455 active, workflow commit `7d1f4dd218599b8d5be188c96127d7e406dd8a10`; target seeds include `0x181BD4A80`, alternate PI helper callers, and additional player snapshot callers. Read its artifact when complete.
- Next: connect event payload→native record field→IP/OOP slot bit→specific behavior consumer. No table re-extraction, no compact enum re-scan, no FMF edits, no win-rate claim.


## 2026-11-30 最新接续点：Run 46331585455 / Run 46261766193 已分析

- Run 46331585455 Artifact 15338486459；报告 `FM27_27.1.1_InstructionRecordSlotAndAlternatePIHelpers_Run46331585455_20261130.md`。
- `0x181BD4A80` 写入 per-player manager record `+0x118+slot*0x48`；`0x181AA0AE0` / `0x181AA0C00` 是 alternate IP/OOP wrappers；`0x183C24A90` / `0x183C23E70` 把 request category/option 接到 IP/OOP slot helper。
- `0x181BB5620` 有 11 个直接 callsites 到 `0x181BD4A80`，是下一步 PI record producer 首要目标；`0x18064E000` 也是 direct caller。不要重复 table extraction、catalog crosswalk 或 role/duty compact mapping。
- Run 46261766193 Artifact 15310602233；报告 `FM27_27.1.1_TargetCacheLiveXYWriterCandidates_Run46261766193_20261130.md`。
- `0x1832240A0` 在 match update 中调用 `0x1848B2CD0` 刷新 per-player target cache `+0x1AA0..+0x1AAF`，设置 `+0x23E1`，并更新 match context `+0x12E98/+0x12E70` selected-player pointer。仍未确认 current XY writer。
- +0x140/+0x144 broad xref 有大量其他对象/栈命中；筛出 8 个 SIMD vector-store candidates，均待确认对象身份。
- Run 46332387871 已完成补充审查，Artifact 15338761970；无新 MATCH_PLAYER coordinate writer，八个候选已分类关闭。
- 当前主线是 PI record source accessors、paired selector outer owner、phase bit0 managed source 与行为消费者；坐标后的 physics/Transform 为后续链。没有动态因果实验、胜率结论或 FMF 修改。


## 2026-11-30 重要优先级纠正（先读）

- **不要再从头寻找 MATCH_PLAYER current-XY writer。** Run 46274355467 已确认 `0x1847CD7D0` 写 `MATCH_PLAYER+0x140..+0x14C`；Run 46277321661 已闭合 phase bit0 → reference vector select → direction lookup → sample buffer `+0x170` → coordinate writeback。
- 尚未闭合：phase bit0 的准确 managed UI PI/TI 来源；nested context spatial records `+0x1A0/+0x200` 的值写入者/上游来源；PI record producer `0x181BB5620`、`0x18064E000`；`0x180645370` paired IP/OOP 11-byte input record 的 outer owner。
- 本轮重查 Run 46261766193 Artifact 属历史复核，不是新发现。其 +0x140 SIMD candidates 不应取代已确认的 CD7D0 sample writeback。
- Run 46332387871 是本轮依据不完整摘要意外启动的补充性候选审查；目前在进行中，不作为下一轮主任务。若完成，仅采纳能证明新对象身份/消费者的部分。
- 下一轮主任务：先从 `0x181BB5620` 和 `0x18064E000` 追 PI record producer，再沿 paired IP/OOP 11-byte arrays 的 caller/owner 追 role selector serialization；并行映射 phase bit0/vector source。不得重做 33/17 tables、27-entry lookup、role-option scoring、`0x184709800`、`0x1847B9BE0`、`0x1847CD7D0` 主体。


## 2026-11-30 最新接续：Run 463323 已完成，Run 463328 已排队

- Run 46332387871 success；Artifact 15338761970；报告 `FM27_27.1.1_LivePositionSIMDWriterCandidateAudit_Run46332387871_20261130.md`。没有新 current-XY writer；`0x180186270/0x180188410` 为对象构造器，`0x1800F7C20` 为 block initializer，`0x1973E26D0` 为 generic context clone；0x180188410 的 caller 0x184C045E0 只保留为 nested-context subobject construction lead。
- 已确认 coordinate sample writeback 仍是 `0x1847CD7D0`；phase bit0→vector selection→direction lookup→extended sample→coordinate writeback 已由 Run 46277321661 闭合。不要再重做 +0x140 scan。
- Run 46332808384 已完成；workflow commit `4cec7713f6fda6c475c5262327494e05a4003848`。反编译目标仅 `0x181BB5620`、`0x18064E000`；callgraph targets 包括 `0x180645370` paired input parser 及已知 selector input routes。
- 下一步先核验 Run 46332808384 Artifact；重点追 event/request payload→0x48 per-player record、manager identity、paired IP/OOP 11-byte source record outer owner。不得重做 33/17 tables、27-entry lookup、role-option scoring、0x184709800、0x1847B9BE0、0x1847CD7D0 主体。


## 2026-11-30 最新：Run 463328 已完成，Run 463331 接续

- Run 46332808384 success；Artifact 15339090577；报告 `FM27_27.1.1_PIRecordProducerAndPairedIPOOOSync_Run46332808384_20261130.md`。
- `0x181BB5620` 批量同步 11 个 IP/OOP slots：IP accessor `0x181BB5F50` → manager `+0x118+slot*0x48`（通过 `0x181BD4A80`）；OOP accessor `0x181BB6220` → manager `+0x438+remapped_slot*0x48`；remap bytes `+0x79C..+0x7A6`。源 group index 0..2，语义未定。
- `0x18064E000` structured parser 使用 `0x181A9E510` / `0x181A9F3B0` 准备 record、映射 slot，再调用 `0x181BD4A80`。它的 direct caller 未找到，不代表未使用。
- `0x181BD4A80` 目前确认 13 direct callsites：11 from `0x181BB5620`，1 from `0x18064E000`，1 from `0x1842F4F90`。
- `0x180645370` callers: `0x180400750` (2 sites), `0x1805D3BF0` (1 site)；`0x1800975C0` caller `0x180094020`；`0x181BCA2A0` callers `0x182F69E40` / `0x18328FB20`。
- Active Run 46333178254，workflow commit `e7bc890a9c442f44cb5a8f224515f6ea9207fd04`。目标仅 source accessors `0x181BB5F50` / `0x181BB6220`、bulk sync callers、paired selector input callers、parser helpers。
- 下一步先核验 Artifact，重点建立 source object→IP/OOP accessor→manager slot records→phase snapshot 的对象身份链。不要重做表格提取、role lookup/scoring 或 phase sample/coordinate writer 主体。


- 状态刷新：Run 46333178254 已进入 in_progress，正在反编译 source accessors 与上游 owner；尚无 Artifact，下一轮先检查其 job/Artifact 状态。

## 2026-11-30 最高优先级交接：不要再默认继续深挖 PI source accessor

先读 [架构与逆向必要性审计](PROJECT_ARCHITECTURE_AND_RESEARCH_PRIORITY_AUDIT_20261130.md)。

- 三仓库职责：
  - [fm-ta](https://github.com/eslaulau/fm-ta)：双阶段参数目录、原生权限、FMF 生成。
  - [fm-tactics-lab-](https://github.com/eslaulau/fm-tactics-lab-)：双阶段战术编辑、原版详细比赛模拟、同 seed A/B、批量结果。
  - Exporter：27.1.1 必要逆向、赛季数据与统计。
- 关键阻塞：FM Tactics Lab v1112 adapter 只声明支持 27.0.1+2494687；当前逆向基线 27.1.1+2511875。Steam 关闭和独立 ARTIFACT 运行也未有文档验收。先解决该兼容问题，旧 build 结果不能作为 27.1.1 战术证据。
- 不需要先完整逆向所有 PI/TI bit 或追完 Unity Transform 才能开始战术实验。只需要当前 build 能运行原版详细比赛、战术输入完整生效/回读，然后开始受控 A/B。
- Run 46333178254 success；Artifact 15339200952；ZIP SHA-256 `b46aef2b300aece198acf8be6d0488c473a9ef2ad9bb0cbc3c9cbc880851b5f0`。source accessors `0x181BB5F50/0x181BB6220` 与 parser helpers `0x181A9E510/0x181A9F3B0` 未被 Ghidra 识别为可反编译函数，`0x18328FB20` timeout；没有新增 PI→行为证据，暂停重复追踪。
- 下一步 P0：核验/适配 27.1.1+2511875 native host、ABI、初始化和用户独立 ARTIFACT/Steam 关闭要求。P1 最小双阶段输入回读。P2 同 seed 单变量 A/B。P3 根据实验问题定向逆向。
- 不生成/修改 FMF，直到实验提出具体候选且用户要求交付；所有历史报告/Artifacts 保留。
