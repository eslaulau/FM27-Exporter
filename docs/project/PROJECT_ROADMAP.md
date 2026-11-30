**主线输入证据（已完成部分）：** `0x103A10` 将 IP/OOP phase records 和 compact role/duty 写入 MATCH_PLAYER；`0x72B20` 按 slot/team phase 刷新；`0x3793740` 是 PI manager；`0xA8F70` 聚合 role/PI candidates，`0xA77D0/0xA79A0/0xA7D20/0xA8080` 是具体 phase/role/space gates。UI enum → native bit、accepted candidate → action 仍未闭合。

# 项目路线图

路线图按研发依赖排序。不得为了追求扫描数量跳过参数映射和行为验证。

## P0 — 项目治理与证据基线
- [x] 明确双仓库职责与项目成功定义
- [x] 建立证据等级和实验标准
- [ ] 完成历史报告、Artifact、workflow 与游戏 build 的索引
- [ ] 核对旧 workflow 名称与实际任务，避免破坏 Actions 入口

## P1 — 战术输入映射
- [x] 已有角色/职责 compact ID 与主要写入路径研究
- [ ] PI 具体设置到 native 写入字段/条件分支的映射（Run #36 参数向量目的字段已映射，UI 语义未解）
- [ ] TI 到 team/player context 字段和消费者的映射（不要将方向分布 slot modifier 等同于 TI）
- [ ] 角色/职责输入到行为候选生成/评分路径的映射
- [ ] 参数向量与 team coefficient 来源、语义映射（Run #5 固定偏移扫描未找到可信 MATCH_PLAYER 写入者；改走对象身份/指针追踪）

## P2 — 行为机制
- [ ] 将角色/职责/PI/TI 数据路径连接到位置、移动、压迫、传球、射门和防守行为（Run #23/#26 已有候选 context/scorer/dispatcher/coordinator，输入映射仍缺）
- [ ] 区分初始化、阶段刷新、缓存、概率门控与最终行为提交
- [ ] 对关键分支设计动态 trace 或最小对照实验

## P3 — 行为与比赛结果验证
- [ ] 定义可重复实验和 fixture/save 去重策略
- [ ] 将引擎 trace 与 Exporter 比赛统计关联
- [ ] 验证输入变化对行为和比赛表现的因果影响

## P4 — 高胜率战术研发
- [ ] 生成候选战术，保留 recipe/FMF hash 和设计依据
- [ ] 批量测试并按预设指标筛选
- [ ] 独立样本复测，控制过拟合
- [ ] 从原生引擎证据研发全新的四后卫方案；旧 N1/N2/N8 不再作为基线，不做继承/修补/升级

## P5 — 发布与持续回归
- [ ] 形成可复现战术发布包、兼容版本和适用条件
- [ ] 游戏更新后执行参数/行为回归
- [ ] 维护已验证机制与失效机制清单

## 当前下一步

1. 已完成：Run #36 Artifact 交叉核对并整理 index→字段、slot modifier bit→字段及局部消费者；Run #7/#8/#12 的 evaluator、11-slot modifier 和曲线表属于历史已完成研究，不得包装成新发现。
2. 当前执行：Run #56 Artifact 二次分析已确认 `0x48B68D0 → 0x48B2CD0 → MATCH_PLAYER+0x1AA0..+0x1AAF target cache`；`0x1832240A0` 以目标点选择球员，`0x18492A2B0` 将目标-当前坐标转换为方向索引，`0xA7D20/0x874AC0` 将目标点用于 PI/phase spatial gate。下一步追 target cache → live movement command/physics/Transform writer，并对照 IL2CPP dump + fm-ta catalog 映射 managed PI/TI enum/serialization 到 phase record。
3. 将 target cache 的下游位置/速度提交与 Run #23/#26 的 action candidate context（+0x540/+0x548，stride 0xD0）、scorer `0x18474D290`、dispatcher `0x180007760`、spatial coordinator `0x184731980` 对齐；只有对象身份、字段和调用路径吻合时才合并两条候选/运动链。
4. 选择一条最短的 PI/TI → 行为分支链，做最小控制变量验证。
5. 修正 fixture、存档回档分支和实际 tactic version 的可追溯性，再开展胜率比较。


## 2026-11-29 当前执行增量

已复核 `0x182B05590` 对 `MATCH_PLAYER+0x1BB0` 与 `+0x1AA0..+0x1AAC` 的分别复制，确认不能仅凭同对象归属合并 target cache 与 movement record。新报告见 [TargetCacheVsMovementRecordBoundary](FM27_27.1.1_TargetCacheVsMovementRecordBoundary_Run56_20261129.md)。

新增窄范围 Ghidra helper/workflow，直接反编译 `0x182AFB290`、`0x182AFBD40` 及其 tick 上下文；Actions 运行结果待核验。完成后优先追实际 `+0x140/+0x144` 写回，再并行映射 managed PI/TI enum 到 phase record。禁止重扫 Run #56 主体或把尚未确认的 callee 作用写成事实。

## 2026-11-29 优先级细化

Run #36 再检查显示 `0x1842D3910 → 0x182AFB290` 的 callsite 位于 match tick 的事件/记录生产上下文：caller 返回后可能追加 `+0x12F44` 类型 `0x11` 记录。此证据不能定义 callee 的职责。新增 workflow 除定向反编译外，增加 11 个关键偏移的窄 field-xref scan（重点 `+0x140/+0x144` WRITE sites）。

下一步以实际 `+0x140/+0x144` 写入者为锚点反向追对象身份和 caller；先核验 workflow Artifact，再决定是否继续 `0x182AFB290` 分支。详见 [边界复核报告](../reverse-engineering/FM27_27.1.1_TargetCacheVsMovementRecordBoundary_Run56_20261129.md)。

## 2026-11-29 执行增量：字段引用已扫描，定点扩展运行中

Run 46260000574 已成功完成 11 个字段偏移的 Capstone 引用扫描，并反编译五个目标函数。新报告见 [Live XY / Target Cache Field References](../reverse-engineering/FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md)。

当前关键变化：
1. `0x182AFB290` 已确认是按 evaluator 参数、phase 和空间距离对 team 球员筛选/排序的函数，不是 current XY writer；不再追其作为 Transform commit。
2. `0x184865900` 同一 RSI 基址读 `+0x140/+0x144`、写 `+0x1AA0/+0x1AA4`，优先反编译以明确 target-cache 的计算和消费者。
3. 扫描到的 `+0x140/+0x144` WRITE 数量很多，栈与初始化噪声明显；下一轮以对象身份筛选，不能继续扩大偏移全扫。
4. Run 46261766193 已修复 Ghidra seed 参数行并正在执行；完成后先读 Artifact，再决定是否需要新的扫描。

## Run 46261766193：target-cache / movement-record 输入关系已确认

本轮新证据已将研究推进到 E3：
- `0x1832240A0` 调用 `0x1848B2CD0` 时，当前球员的 `+0x1BB0` 地址作为参数传入；返回 16-byte 向量写回同一球员 `+0x1AA0..+0x1AAF`，然后 match context 按目标距离选择球员。
- `0x184865900` 同一对象基址读取 current XY 并更新 target-cache vector，复杂分支还将关联球员的 movement record 传入 target-cache helper。
- `0x1828D1650` 写 `+0x1BB0..+0x1BBC`、设 `+0x1C64=0x5858` 后立即调用 `0x180045AC0`。
- 这证明 movement record 是 target-cache 计算输入之一，但不证明 target-cache / movement record 已提交到物理位置。

当前执行：Run 46262462851 已将 `0x180045AC0` 加入定点反编译，状态执行中。下一步优先检查它对 `+0x1BB0` 和 `+0x1C64` 的读取及下游调用，闭合动作执行/物理位置提交。

## Run 46262462851：排除伪消费者，下一步追四个交叉字段函数

- `0x180045AC0` 没有直接读取 movement record/state/target cache 字段；其主要作用是更新事件/状态计数器，因此 `0x1828D1650` 对它的调用不是已证实的 movement-record consumer。
- `0x18481A6A0` 是 Advanced Shot Zone spatial processor 调用路径中的 movement-like record writer，不作为通用 movement writer。
- 新优先级：`0x180107910`、`0x1848BC3F0`、`0x1848E7EF0`、`0x1848EFBC0`。这些函数同时涉及 current XY、target cache、movement record 或状态字段；Run 46263274771 已提交定向反编译。
- 目标是找出 target cache / movement record 的真实消费端，并验证是否进入速度/加速度积分、physics 或 Unity Transform 写回；不可用字段共现替代因果链。

### 候选再分类

`0x180107910` 通过既有 Run #36/Run #8 call-xrefs 可归入 shot-event / shot-payload 路径（调用 shot-event payload finalizer、clock/phase normalizer 和 movement-history updater），不作为通用移动执行器。Run 46263274771 仍反编译它以确认 shot-event 数据流；通用移动候选优先看 `0x1848BC3F0`、`0x1848E7EF0`、`0x1848EFBC0`。

## Run 46263274771：movement output buffer 已定位，下一步追 caller

- `0x1848BC3F0`：role/phase gate → `0x1800A8F70` / `0x1848B2CD0` → caller-owned spatial candidate vector。
- `0x1848E7EF0`：current XY / target cache / related movement record / state 的布尔空间门控。
- `0x1848EFBC0`：根据 movement record、target cache、current XY 和状态，选择并复制 16-byte movement record 到 caller-owned `*param_5` 输出缓冲；这是目前最接近 command/output 的节点，尚未证明物理写回。
- `0x180107910` 重分类为 MATCH_PLAYER teardown/unregister，不再当作 movement consumer。
- 已新增 `TraceNativeCallGraph.java`，Run 46263959158 正在执行，导出三个关键函数及其 helpers 的直接 caller/callee。下一步反编译 `0x1848EFBC0` 的真实 caller，沿 `param_5` 输出到下游写回。

## 当前执行：movement output direct caller

- 不再使用 `-noanalysis` 下空的 Ghidra ReferenceManager 输出判断无 caller。
- 新 Capstone 工具 `scripts/engine_analysis/scan_native_direct_callgraph.py` 以 PE runtime-function 边界解码真实 direct CALL；workflow Run 46265851411 已完成字段扫描和 direct-call scan，正在反编译 `0x1848EFBC0` 的 caller seeds。
- 下一步读取 Artifact，核实 caller VA/callsite 与参数传递；优先跟踪 `param_5` 输出缓冲区到下游，必要时追 indirect-call dispatch；最终目标仍是 current XY / physics / Unity Transform commit，不是单纯构建调用图。

## 当前最高优先级：上游间接调度与输出参数消费

- Run 46265851411 确认 `0x1848EFBC0` 的三个 direct callers：`0x18485B2B0`、`0x184862CB0`、`0x18487FE80`。
- `0x18487FE80` 是角色/阶段/空间候选门控器，七个 callsites 将 EFBC0 的布尔返回用于候选接受/回退；Run 46266902145 已确认其 direct caller 为 `0x184865900`（两个 callsites），因此不再将其视为尚未找到调用者的函数。
- `0x18485B2B0`、`0x184862CB0` 是状态/动作记录或时间窗/空间 gate，不是物理提交器。
- EFBC0 内部直接调用 `0x1800A8F70` 和 `0x1848B2CD0`，形成 tactic candidate aggregation + target-cache spatial calculation → high-level gate。
- Run 46266902145 正在查三个 gate 函数的绝对 VA/RVA 指针槽与 RIP-relative references；Run 46266986981 修复 Ghidra 环境后正在重试 parent decomp。
- 下一步追 `0x18487FE80` 的 indirect dispatcher/parent function，确认其输出/返回如何进入 action consumer；最终仍要证明 current XY / physics / Transform commit。

## 新增关键节点：`0x184865900` 上游协调函数候选

Capstone direct-call edges 显示 `0x184865900` 直接调用 `0x18487FE80`、`0x18485B2B0`、`0x1848E7EF0`，是当前多个 movement-output 相关分支的共同上游入口（E2，尚未确认其语义）。下一步优先反编译该函数，跟踪其参数/返回值如何选择角色/空间 gate 和 movement output path；同时检查 `0x184856010`、`0x18485CA40`、`0x18487BFE0`、`0x18487F990`、`0x1849812D0` 等 parent callers。

## 新的上游节点：0x184865900

- Run 46266902145 已确认 `0x184865900` 直接调用 `0x18487FE80`（两个 callsites），并调用 `0x18485B2B0`（两个 callsites）。
- 复用既有反编译，`0x184865900` 同时读取 current XY `+0x140/+0x144)、更新 target cache `+0x1AA0..+0x1AAC)，并执行 phase/role/spatial orchestration。
- 新主链：`0x184865900 → 0x18487FE80 → 0x1848EFBC0 → 0x1800A8F70 / 0x1848B2CD0`。仍未闭合 live XY writeback / physics / Transform。
- 已将 `0x184865900` 加入 parent caller scan，workflow commit `dfc25d88186d562f86daaa21f8cd6e59f935a8bb`。下一步定向反编译它的 callers，沿其输出与调度链追踪。

## 外层 player-state dispatch 已向上追一层

- `0x184865900` 由 `0x180148310`（一个 callsite）和 `0x184856010`（三个 callsites）直接调用。
- `0x184856010` 是 match/player phase-state coordinator：根据 clock、`+0x1C64`、role/phase 和空间条件调用 per-player orchestrator；检查返回值 2 并更新 active/related player 状态。
- `0x180148310` 先调用 `0x1848EA3A0` 解码状态，再 dispatch 到 `0x184865900` 或 `0x18485CA40`；后者调用 `0x184862CB0`。
- 当前 E3 主链：`180148310 / 184856010 → 184865900 → 18487FE80 → 1848EFBC0 → 1800A8F70 + 1848B2CD0`。
- Run 46267762126 正在扫描 `0x184856010`、`0x180148310` 的 direct callers 并反编译。

## 新发现：phase coordinator 的状态码触发再 dispatch

- `0x184856010` 在两个分支调用 `0x184865900`；当返回值为 2 时写 player pointer、状态标记与 `MATCH_PLAYER+0x232C) 当前时钟，然后调用 `0x180148310`。
- `0x180148310` 再按状态码与 flags dispatch 到 `0x184865900` 或 `0x18485CA40`。
- 这证明 role/phase/spatial candidate 测试进入一个多阶段 player-state dispatcher；返回码 2 语义未确认，不称为移动成功。
- 下一步扫描 `0x184856010` 的直接 callers，寻找更上层 tick/update driver，并追输出/状态如何进入 movement consumer。


## 2026-11-29 当前最高优先级（更新）

1. Run 46268142526 正在定位 `0x184856010` 的 direct callers；核验 Artifact 后反编译 immediate caller，判断是否为 match tick/scheduler。
2. 从 `0x184856010` / `0x180148310` 的状态分支继续追 caller-owned action/movement output 的消费端，直到找到真实位置/动作提交；不得将 target cache 或 0xD0 output record 当成 Transform commit。
3. 并行对照 fm-ta `catalog.json` 和 IL2CPP bridge method dump，把 managed PI/TI option/enum 映射到 IP/OOP phase record/raw tactic word；不能把 phase record bit 0、evaluator index 或 context flags直接命名为 UI 指令。
4. 行为链闭合后再设计单变量动态比赛实验；胜率需独立样本，禁止从静态反编译直接推断胜率。


## 2026-11-29 当前最高优先级

1. 等待并核验 Run 46268559972 Artifact，反编译 `0x18483A490` 的 direct callers，判断其是否为 simulation tick/update driver。
2. 从 per-player 0xD0 movement/action record 继续追实际 consumer，确认其是否写入 live XY、physics integration 或 Unity Transform。
3. 将已知 managed PI/TI enum/serialization 对照 IP/OOP phase record 和候选门控字段；不重复已完成的目录/编码研究。
4. 只有当输入→行为→可观测结果链闭合后，再进行可追溯的单变量动态比赛实验。

## 下一重点：movement record 的近端消费者

- `0x184856010` 的四个 direct callers 已确认：`0x180096E00`、`0x1842D7AC0`、`0x18483A490`、`0x184850710`。
- `0x18483A490` 和 `0x184850710` 是 player-list batch/update paths；两者都读取/复制各 player `+0x1BB0) 的 0xD0 record，再调用 `0x184856010`。
- `0x180096E00`、`0x1842D7AC0` 也把 `player+0x1BB0) 传给 `0x18483B820)、`0x18483CDD0) 后再进入 `0x184856010)。
- 下一步优先定向反编译 `0x18483B820`、`0x18483CDD0)、`0x184709800`，追 movement record 是否被规范化/转换、写入新状态，是否通向 live XY/physics/Transform。

## Player-update branch 已继续上溯

- 四条 direct-call branches：
  - `18003FEF0 → 18483A490 → 184856010`
  - `1847DDD40 → 184850710 → 184856010`
  - `1842D3910 → 1842D7AC0 → 184856010`
  - `180096270 → 180096E00 → 184856010`
- `18003FEF0` 是 match/player update coordinator；`1847DDD40` 是 player-list batch prep；`1842D3910` 是 player-pair/phase interaction manager；`180096270` 是基于 current XY 的 spatial player update coordinator。
- 下一步先闭合 `+0x1BB0) 近端消费者 `18483B820)、`18483CDD0)、`184709800)，再追四个分支的 callers。


## 2026-11-29 执行优先级更新

- Run 46268837005 已将 `0x18483CDD0` 定性为 phase-record-driven spatial relationship/assignment gate：它消费 IP/OOP snapshot masks、current XY、related-player movement-record fields，并更新 related context/player flags（E3）。这是输入→行为候选/空间关系的一条新闭合支线，不等于 live movement commit。
- 继续 P2：追 `related_context+0x670` 与 `+0x23E0/+0x23E1` 的下游消费者，确认是否形成实际盯防/关联球员选择或仅临时状态；追 `0x1848B68D0/0x1848B2CD0` 输出是否流入移动命令。
- 继续 P1：对照现有 fm-ta catalog / IL2CPP serialization，给 `0x18483CDD0` 使用的确切 IP/OOP record masks 赋予 UI PI/TI 名称；不得仅凭位值猜测。
- Run 46269159762 正在补充 `0x18003FEF0` 的上游 callers 和三个 near-consumer 函数，结果待 Artifact 核验。
- P3/P4 仍未开始：尚无输入变化→可观测行为→比赛结果的 E4 因果实验，也没有 E5 胜率验证；不生成 FMF。


## 2026-11-29：match-level update parent trace

- Run 46269159762 将静态行为更新路径上溯为 `0x1847D6F60 → 0x18003FEF0 → 0x18483A490 → 0x184856010`。
- `0x1847D6F60` 有 match clock、双队 player list、IP/OOP phase snapshot 和 event/clock gate，属于强 match-level update/scheduler candidate；但其 direct caller 和调度频率未确认。
- 当前最高优先级：扫描/反编译 `0x1847D6F60` 的 direct caller；并行追 `+0x670/+0x23E0/+0x23E1) 消费者与 B68D0/B2CD0 输出；保持对 current XY/physics/Transform 写回的独立证据要求。


## 2026-11-29：match update chain upper node and spatial helper outputs

- Run 46269675716 确认 `0x1847C58C0 → 0x1847D6F60 → 0x18003FEF0 → 0x18483A490 → 0x184856010`。
- `0x1847C58C0` 是大型 match-context processor，但 direct-call scan 没找到其 caller；下一步不是重复 direct scan，而是搜 indirect CALL/JMP、函数指针表、vtable/callback 注册及静态引用。
- Run 46270344994 已完成：C5350→C58C0 直接调用已确认；B2CD0→B68D0→+1AA0 target-cache 写入已确认。当前追踪转至 Run 46273433077 的 C5350 caller 与 current XY WRITE sites。
- 并行任务：按 caller 精确追踪 B2CD0/B68D0 输出对象；定位 MATCH_PLAYER `+0x140/+0x144) 写入并跟踪到 physics/Transform；映射 phase masks 到 managed PI/TI serialization。


## 2026-11-29：match-state dispatcher 与 target-cache 写入链

- Run 46270344994 找到 `0x1847C5350 → 0x1847C58C0 → 0x1847D6F60 → 0x18003FEF0 → 0x18483A490 → 0x184856010`。C5350 按 match mode/state/clock dispatch，是更上游 scheduler candidate；其 caller 仍待定位。
- `0x1848B2CD0` 通过 `0x1848B68D0` 生成候选位置并写 MATCH_PLAYER `+0x1AA0..+0x1AAF` target cache；`+0x23E1` 标记缓存有效路径。不得把它当 live XY。
- `0x1848B68D0` 读取 current XY `+0x140/+0x144`，但写入 caller-owned candidate output；live XY commit 仍未闭合。
- 当前最高优先级：Run 46273433077 扫描 C5350 caller 和 current XY offset xrefs，按明确 WRITE operand 反编译候选函数；然后沿其 callers/callees确认 MATCH_PLAYER 对象身份及物理提交。
- 继续把具体 managed PI/TI serialization 连接到 phase gates；完成输入→行为→可观测结果链后才开展单变量动态实验。当前无 FMF 修改、无胜率结论。


## 2026-11-29：C5350 多个 match-state driver 与扫描收敛

- Run 46273433077 确认 `0x1847C5350` 有 16 个 direct CALL sites / 9 个 caller functions。重要路径：runtime controller `0x180E0A3B0/0x180E0B300`、state machine `0x183B2B020`、phase/event progression `0x1832240A0`、context event simulation `0x184C28970`。它们是独立调用上下文，不可直接合并成单一 Tick。
- 发现原始 +140/+144 扫描产生大量跨结构 false positives；已明确废弃按 RVA 取前 80 writer seeds 的方法，并从下一轮 workflow 移除宽泛扫描。
- 下一步仅追九个 driver 的 callers，区分 runtime owner / simulation context；只反编译五个窄候选写入函数 `0x1842D1EE0`、`0x1847CC0C0`、`0x1847CD7D0`、`0x184BF1290`、`0x184559D70`，以确认对象身份后再决定是否为 live XY commit。
- PI/TI phase-mask managed serialization mapping 与动态单变量实验仍未完成；不生成/修改 FMF，不宣称胜率。


## 2026-11-29：首次确认 match-player 位置写回

- Run 46274355467 反编译 `0x1847CD7D0`：遍历 match player array `+0x14EE0`，按 match clock `+0x154EC` 从 player `+0x170/+0x180` 时间序列样本中选择坐标，写入 `MATCH_PLAYER+0x140..+0x14C`。E3：确认位置样本写回 player 当前坐标字段；Transform/physics/render 最终提交未证明。
- 主链：`0x1847C5350 → 0x1847C58C0 → 0x1847D3650 → 0x1847CD7D0 → MATCH_PLAYER+0x140..+0x14C`。
- CD7D0 还由 `0x1842D3910`、`0x180053380`、`0x18007EB10`、`0x1800945C0` 调用；这些状态上下文须分开。
- 下一步定向追 D3650 样本准备、CE1B0 后置样本同步和差异化 callers，回溯样本的上游行为生产者；禁止重复全模块 offset 扫描。


## 2026-11-29：C5350 driver parent tree 与 phase-bit sample gate

- Run 46274820793 已定位各 C5350 driver 的上游父节点：`18324F0C0→1832240A0`；`180885130/183B31190→183B2B020`；`1805D6F30/18324ECB0→184C28970`；`180E5C4C0→1828C1020`；`180C5D6A0→1828CBE50→1828CD300`；test/setup `180C4A620/180EC4410→180C5CFF0`。多个 execution contexts 保持独立；runtime controller 的最外层 owner 未证明。
- `0x184709800` 直接消费 MATCH_PLAYER IP/OOP snapshot bit 0，按 team phase 选择 `+0x1278/+0x1350`，并改变传给 `0x1847B9BE0` 的上下文 buffer；bit0 的 UI 语义未映射。这已建立 tactical phase bit → spatial/sample context 的实际影响路径。
- 与 CD7D0 位置写回结合：phase snapshot → sample/spatial helper → per-player time-indexed sample → MATCH_PLAYER +140..+14C。下一步只追 D3650、CE1B0、B9BE0 三个函数。


## 2026-11-29：样本轨迹对象边界纠正与 phase-gated producer follow-up

- Run 46275545632 / Artifact 15314929981 已成功核验，报告：[SampleTrackUpdaterAndClockContext](../reverse-engineering/FM27_27.1.1_SampleTrackUpdaterAndClockContext_Run46275545632_20261129.md)。
- D3650 被重新定性为 match-clock 驱动的 match-level state/context updater，不是 player coordinate producer。
- CE1B0 首参是独立 sample-track object；其 +0x100/+0xF0 buffer 与 MATCH_PLAYER +0x180/+0x170 不同对象、不同字段空间。CE1B0 维护 track sample history/current sample fields。
- CD7D0 的 per-player sample→MATCH_PLAYER +0x140..+0x14C 写回仍确认；缺样本路径调用 0x184709800，后者按 IP/OOP phase bit0 选择输入向量并调用 0x1847B9BE0。
- 下一步只反编译/强制识别 0x184709800 和 0x1847B9BE0，解决 phase-gated sample producer；新 workflow fm27-phase-sample-producer-trace.yml 已提交，run 待核验。


## 2026-11-29：phase-gated sample synthesis breakthrough

- Run 46277321661 / Artifact 15317081127 成功；报告：[PhaseGatedSampleSynthesis](../reverse-engineering/FM27_27.1.1_PhaseGatedSampleSynthesis_Run46277321661_20261129.md)。
- 0x1847B9BE0 是二维方向查表/量化函数：XY delta→scale/normalize→0x1858B6748 lookup→16-bit direction code；周边角度域按 0x168=360 环绕。
- 0x184709800 是 phase-aware time-indexed sample synthesizer，向 MATCH_PLAYER 扩展 sample buffer base +0x170 写 0x20-byte records；记录含四个 32-bit 分量和 direction metadata。
- IP/OOP phase bit0 选择方向参考向量，B9BE0 的返回方向写入 sample record +0x16；已从 phase gate 接到真实样本记录（E3），但 UI PI/TI 名称未知。
- 下一步追 subobject +0x200 auxiliary vector 与 alternate vector 的 writer/initializer；对照现有 IL2CPP dump 与 fm-ta catalog 映射具体 managed option；再追 sample→runtime movement/physics/Transform，并做单变量动态验证。


## 当前 active follow-up：direction-reference vector source

- Run 46278083279 in progress；workflow：fm27-phase-direction-vector-source.yml。
- 窄字段范围：+0x200/+0x280/+0x1A0 与 phase context +0x1278/+0x1350/+0x718。优先找写入者并保留对象身份，连接到 0x184709800 的 direction-reference vector selection。
- 不重复反编译 0x184709800/0x1847B9BE0；不将 phase bit0 命名成 UI 指令，直到 managed serialization mapping 有证据。


## 2026-11-29：下一阶段改为嵌套 context vector writer（Run 46280162500）

1. Run 46278793177 已完成 corrected-VA 反编译，报告：[FM27_27.1.1_PhaseDirectionVectorWriterCandidateAudit_Run46278793177_20261129.md](FM27_27.1.1_PhaseDirectionVectorWriterCandidateAudit_Run46278793177_20261129.md)。
2. 已纠正对象身份：方向参考向量在 `MATCH_PLAYER+0x80 → +0xE0 context pointer → context +0x153F8 nested object → +0x1A0/+0x200`。不要再把它们称为 MATCH_PLAYER +0x200 auxiliary vector。
3. 已确认 phase bit0 与 context/related-player 条件共同选择两个 nested context vectors 之一；向量进入 0x1847B9BE0 方向查表并写入 sample metadata +0x16。UI PI/TI 语义未知。
4. 当前 active Run 46280162500：扫描 +0x153F8 pointer field 和 nested +0x1A0/+0x200/+0x278/+0x27C；筛选 pointer writer、同函数 nested-vector writer，并追 direct callers。
5. 下一步优先确认 nested context object 的创建/初始化与 vector 写入源；只有对象身份和写入值来源闭合后，才判断其是否受阵型/角色/PI/TI 控制。之后再连接 live movement/physics/Transform 并设计单变量动态实验。
6. 不重复 46278083279 的全模块字段扫描，不重复 0x184709800/0x1847B9BE0 主体反编译；不生成或修改 FMF，不作胜率结论。


## 2026-11-29：nested context spatial reference record initializer

1. Run 46280162500 + 46280772925 已确认 nested context object lifecycle，报告：[FM27_27.1.1_NestedContextSpatialReferenceLifecycle_Run46280162500_46280772925_20261129.md](FM27_27.1.1_NestedContextSpatialReferenceLifecycle_Run46280162500_46280772925_20261129.md)。
2. `context+0x153F8` 指向 0x3B0-byte nested object；0x184C045E0 分配并调用 0x184C04C20，0x184BFECC0 负责销毁。
3. 0x184C04C20 在 nested +0x1A0 调用 0x184C04DA0；0x184C038C0 在 nested +0x1A0 调用 0x184C039C0 处理版本化 stream 路径。
4. +0x1A0/+0x200 强烈指向 0x60-stride spatial reference records 的相邻槽位；由 0x1847AD440 的 slot indexing 和 0x1847BAC10 的双槽选择支持。记录数量/字段布局等待 initializer/serializer helper。
5. 当前 active Run 46281074280：只反编译 0x184C04DA0、0x184C04D60、0x184C039C0 和有限 consumers。
6. helper 完成后，追记录值来源与 owner/context fields，再验证是否连接 formation/role/duty/PI/TI。不得仅凭空间位置/偏移命名战术 UI 选项；不做动态胜率声明，不生成 FMF。


## 2026-11-29：spatial reference record source trace

1. Run 46281074280 已通过初始化器确认两条固定记录：nested +0x1A0 与 +0x200，各 0x60 bytes；报告：[FM27_27.1.1_SpatialReferenceRecordArrayLayout_Run46281074280_20261129.md](FM27_27.1.1_SpatialReferenceRecordArrayLayout_Run46281074280_20261129.md)。
2. 0x184C04DA0 清零两条记录所在的 0xD0-byte 区域，设置 +0x270/+0x278 bounds-like constants 和 +0x280 sentinel。
3. 0x184C039C0 经 stream vtable +0x28 处理 +0x1A0 子对象，调用 0x180182AB0 / 0x180182B50；下一步必须查清这些 helper 的字段读写和数据来源。
4. 当前 active Run 46281472696：反编译 stream helpers 0x180182AB0/0x180182B50 与 match setup helpers 0x184C056A0/0x184C04DE0/0x184C03950/0x184C03CE0。
5. 先确定空间记录的非零值由序列化、match setup 还是运行时战术输入写入；再映射 formation/role/duty/PI/TI。禁止仅凭位置向量猜测 UI 指令。


## 2026-11-29：Spatial record field serialization and source

1. Run 46281472696 已确认两条 0x60-byte records，每条包含六组 3-component values（16-byte stride）；报告：[FM27_27.1.1_SpatialReferenceRecordStreamLayout_Run46281472696_20261129.md](FM27_27.1.1_SpatialReferenceRecordStreamLayout_Run46281472696_20261129.md)。
2. record0：0x180182B50；record1：0x184C039C0 内联读取相同 18 个 dwords；额外 vector-like field nested+0x260 由 0x180182AB0 处理；bounds/state 位于 +0x270..+0x284。
3. 六组数据的语义未知；不得直接命名为球员位置、阵型槽位或 IP/OOP。
4. 当前 active Run 46281869342：追 constructor/serializer/setup/stream helper 的所有直接调用者，找出 stream 的 concrete source 和 record 值上游。无 offset scan。
5. 只有在定位非零值的写入源后，才判断 formation/role/duty/PI/TI 是否参与；随后再做单变量动态实验。


## 2026-11-29：Trace concrete stream owner for spatial records

1. Run 46281869342 已闭合直接调用图，报告：[FM27_27.1.1_SpatialRecordLifecycleCallerGraph_Run46281869342_20261129.md](FM27_27.1.1_SpatialRecordLifecycleCallerGraph_Run46281869342_20261129.md)。
2. 0x184C04DA0 只由 nested object constructor target 0x1977A07B0 调用；0x184C039C0 只由 stream target 0x197798300 调用。暂无其他直接 record setter。
3. 0x184C03540 有 13 个 callers；下一步反编译它们，找出传入 param_2 的 stream object 和 vtable +0x28 concrete implementation。
4. 当前 active Run 46282202987：有限 caller decompilation，不重复 offset scan。
5. 只有定位 stream data source / nonzero record setter 后，才判断是否连接 match setup 或 tactic inputs。


## 2026-11-29：Resolve stream vtable implementation and source buffer

1. Run 46282202987 已反编译 19 个 stream callers/context functions；报告：[FM27_27.1.1_SpatialRecordStreamCallerAudit_Run46282202987_20261129.md](FM27_27.1.1_SpatialRecordStreamCallerAudit_Run46282202987_20261129.md)。
2. 0x1807E67C0 通过 0x181497AF0 等创建 stream wrapper，检查 0x2E706B6D（bytes `mkp.`），随后调用 0x184C03540。仅记录 binary signature，不将其猜成 tactic 文件格式。
3. 其他 12 个 callers 提供同一上下文 stream path；0x180C5CFF0 单独作为 test/setup-oriented 路径。
4. 当前 active Run 46282546960：反编译 stream factories/wrappers，确定 stream vtable slot +0x28 concrete implementation 和底层 buffer owner。
5. 找到 stream data owner 后，判断 spatial record 值来自 tactic config、match setup、save/load 或其他来源；之后才映射 PI/TI/role/formation。


## 2026-11-29：Resolve stream vtable +0x28

1. Run 46282546960 已确认 wrapper vtable = 0x184C3FDC8；报告：[FM27_27.1.1_SpatialRecordStreamWrapper_Run46282546960_20261129.md](FM27_27.1.1_SpatialRecordStreamWrapper_Run46282546960_20261129.md)。
2. 0x181497AF0 和 0x184C039C0 都经 vtable slot +0x28 传输字节，分别用于 header 与 spatial records。
3. 当前 active Run 46282925711：从 vtable 0x184C3FDC8 读取 +0x10/+0x18/+0x20/+0x28/+0x30/+0x38/+0x40 目标地址并反编译。
4. 先确认 +0x28 的 concrete implementation 和 underlying stream/buffer owner，再追 serialized record values 的来源；不猜 `mkp.` 文件语义。


## 2026-11-29：Trace underlying buffer owner

1. Run 46282925711 已解析 wrapper vtable 0x184C3FDC8：slot +0x28=0x180F3F830（有界内存读取），报告：[FM27_27.1.1_StreamWrapperVtable_Run46282925711_20261129.md](FM27_27.1.1_StreamWrapperVtable_Run46282925711_20261129.md)。
2. underlying stream object vtable=0x184CA69A8；对象 +0x10=buffer pointer，+0x18=length；这两个值来自 0x1807E67C0 的 descriptor param_3。
3. 当前 active Run 46283253829：解 underlying vtable +0x08/+0x10 getters，并找 0x1807E67C0 callers 以追 descriptor owner。
4. 追到 buffer owner 后，验证数据来源是 match setup、tactic config、save/load 还是其他；不得仅凭 `mkp.` magic 推断格式。


## 2026-11-29：Priority shift to IP/OOP phase snapshot writers

1. Run 46283253829 已确认 underlying stream vtable 0x184CA69A8 的 +0x08/+0x10 getter 分别返回 buffer pointer/length；报告：[FM27_27.1.1_SpatialRecordBufferSourceTrace_Run46283253829_20261129.md](FM27_27.1.1_SpatialRecordBufferSourceTrace_Run46283253829_20261129.md)。
2. 0x1807E67C0 没有 direct incoming callsite，可能由 indirect callback/registry 调用；暂时封存该通用 memory-buffer 路径，不再投入广泛搜索。
3. 当前主线回到 MATCH_PLAYER+0x1278/+0x1350 phase snapshots，反编译已存在 offset scan 中的高信号 writer candidates。
4. Active Run 46283638508：0x18006BB00、0x18006FFF0、0x180072B20、0x182AF75C0、0x1833E5060 及 consumers/callers。
5. 确认 object identity 和输入字段后，映射到 formation/role/duty/PI/TI；不凭 offset 或 bit 名称猜测。


## 2026-11-29：buffer descriptor source and callgraph correction

1. 报告：[FM27_27.1.1_SpatialRecordBufferDescriptorPath_Run46283253829_46283980630_20261129.md](FM27_27.1.1_SpatialRecordBufferDescriptorPath_Run46283253829_46283980630_20261129.md)。
2. 已确认 descriptor layout：param_3+0x10 buffer pointer，+0x18 length；descriptor object vtable 0x184CA69A8 getters 分别返回 object+0x10/+0x18。
3. 0x180F3F7E0 构造 wrapper，vtable 0x184C3FDC8；slot +0x28 → 0x180F3F830 bounded read；0x1807E67C0 检查 mkp. magic 后调用 0x184C03540 解析 match-context stream。
4. 修正 callgraph 语义：OUT_CALL 是 selected function 的 outgoing callees，IN_CALL 才是 direct callers。Run 46283253829 对 0x1807E67C0 没有 IN_CALL，故 descriptor producer 未找到。
5. 当前 active Run 46284143210 用 Ghidra code/data xrefs 找 indirect callers/function-pointer references；Run 46283638508 并行追 IP/OOP phase snapshot writers。
6. 先定位 descriptor/buffer owner，再追 serialized spatial records 的初始非零值；不可把 mkp. 当 tactic file，不可猜 PI/TI UI 语义。


## 2026-11-29：IP/OOP team slot record source-to-player bridge

1. 报告：[FM27_27.1.1_IPOOPTeamSlotToMatchPlayerSnapshot_Run46283638508_20261129.md](FM27_27.1.1_IPOOPTeamSlotToMatchPlayerSnapshot_Run46283638508_20261129.md)。
2. 已确认 IP source table +0x1938 与 OOP source table +0x1C58，均为 11 records、stride 0x48；OOP 另有 +0x1FBC slot remap。
3. Bulk writers 0x18006BB00/0x18006FFF0 将每条记录的 +0x00 dword 和 +0x40 qword 复制到对应 MATCH_PLAYER IP/OOP snapshot fields；0x184C26A00 成对刷新。
4. 0x180072B20 按 player slot +0x23F1 单人刷新同一数据，说明不是只在序列化加载时填充。
5. 当前 active Runs 46284925285 / 46284918853：扩展 tactical decision trace，包含 slot writers、role/duty converter、slot helpers 和 team/player field scan。
6. 下一步解析 +0x48 record 字段布局、+0x22D8..+0x22E4 compact role/duty IDs 的写入源及 converters，再映射具体 UI PI/TI；禁止按偏移或名字猜测。


## 2026-11-29：team slot qword → role/duty compact fields; PI/TI collection path isolated

1. 报告：[FM27_27.1.1_TeamSlotRoleDutyBitfieldBridge_Run46284925285_20261129.md](FM27_27.1.1_TeamSlotRoleDutyBitfieldBridge_Run46284925285_20261129.md)。
2. IP record +0x40（team +0x1978 + slot*0x48）复制到 MATCH_PLAYER +0x1300；OOP record +0x40（team +0x1C98 + mapped_slot*0x48）复制到 +0x13D8。
3. 0x180103A10/0x180104760/0x1801043B0 已在 Run34 完整研究；当前 run 把这些 role/duty carriers 与 11-slot table 的 +0x40 lane 连接起来。不要重复 compact converter/enum mapping。
4. 当前 active Run 46285846965：反编译 0x181BB07C0、0x180852990、0x184969440、0x18484D320、0x1849812D0 和 0x184848060/0x1848484F0/0x1800773F0/0x18007DBA0，定位 table source writer。
5. 0x182B57BA0 是独立 instruction-collection applier 候选：0x48-byte records + two-byte option pairs → static lookup tables → bitset + per-player helpers。下一步解析其 callers/lookup tables 和 UI option mapping。
6. +0x00 dword phase snapshot 与 +0x40 role/duty qword 必须分开。没有 UI name 之前不把 bit0 当 PI/TI；无动态实验和胜率声明。


## 2026-11-30：从 tactical slot carrier 追到具体编辑/数据来源

1. Run 46286369330 已确认 IP/OOP 11-slot tables 的记录契约：+0x00 selector dword，+0x40 64-bit option carrier，stride 0x48；报告：[FM27_27.1.1_TeamTacticalSlotMutationAndConsumption_Run46286369330_20261130.md](FM27_27.1.1_TeamTacticalSlotMutationAndConsumption_Run46286369330_20261130.md)。
2. 0x184848060 / 0x1848484F0 是 slot mutators，param_3 pair list 以 0x10 stride 存 selector dword + qword option mask；匹配 selector 后写入 record+0x40。IP/OOP mask 分离。
3. 0x18484D320 / 0x184969440 是 IP/OOP consumers；0x180069A30 负责 refresh orchestration。0x1800773F0 / 0x18007DBA0 负责 bitfield normalization。
4. 当前 active Run 46287380710：追 mutator 的额外 direct manager callers，确定 param_3 的实际构造者、编辑路径和输入对象身份。
5. 下一步把 pair-list selector/bitmask 映射到可验证的 UI enum/display string，并闭合 +0x40 到 compact role/duty IDs 的参数身份；然后连接具体 behavior consumers。仍禁止凭 bit 名猜 UI PI/TI。
6. 保持空间记录 loader indirect-xref Run 46285304580 为次优先级，不重复旧扫描。
7. 只有因果链闭合后才做 runtime 单变量实验，最后才生成/修改 FMF。


## 2026-11-30：Role selector conversion and per-slot scoring

1. Run 46287380710 已确认 IP/OOP 11-byte signed inputs（-15..+11）经 lookup 0x184F1A9FC 转为 11 个 slot selector IDs，写入 0x48-stride record +0x00；报告：[FM27_27.1.1_RoleSelectorConversionAndPerSlotOptionScoring_Run46287380710_20261130.md](FM27_27.1.1_RoleSelectorConversionAndPerSlotOptionScoring_Run46287380710_20261130.md)。
2. 0x1800982C0 / 0x18012D9C0 根据 selector 过滤/修复 +0x40 option carrier；0x1828AB4C0 对允许的 option bits 调用 0x181C50090 评分，写入最高分 bit。
3. 当前 active Run 46287888083：导出 lookup table values，追 0x181BCA6D0/0x181BCE1A0 callers，闭合 11-byte input producer。
4. 下一步把 lookup output/selector 和 option bit 映射到可验证的 UI role/duty/PI/TI enum/string；不要从 signed compact values 猜名字。之后追 behavior consumers 并建立单变量动态实验。


## 2026-11-30：paired IP/OOP selector inputs and scoring

1. Run 46287888083 已提取 0x184F1A9FC 27-entry selector lookup；报告：[FM27_27.1.1_RoleSelectorLookupAndPairedInputProvenance_Run46287888083_20261130.md](FM27_27.1.1_RoleSelectorLookupAndPairedInputProvenance_Run46287888083_20261130.md)。
2. 0x180645370 的 0x30-stride source record 同时携带 IP bytes +0x10 和 OOP bytes +0x1B，分别交给 0x181BCA6D0 / 0x181BCE1A0。
3. 0x1828B51C0 根据 flags 调用 0x1828AB4C0 / 0x1828AB8B0；当前需解析 0x181C50090 的打分参数/特征，确定 option scores 如何生成。
4. 结构化数据路径 0x1802B1B00 → 0x1821493B0 → 11-byte buffer → IP selector converter 是 tactic/config import 候选；先追其 callers/outer container，不凭 tag 猜文件格式。
5. 当前 active Run 46288363318：decompile scorer + parser helper and direct callgraph。之后映射 selector and option bits 到 UI enums/strings，再追 behavior consumers。


## 2026-11-30：Separate IP/OOP role-option scoring algorithms

1. Run 46288363318 确认 IP 0x1828AB4C0 与 OOP 0x1828AB8B0 为两套独立解析算法；报告：[FM27_27.1.1_IPOOPRoleOptionScoringAlgorithms_Run46288363318_20261130.md](FM27_27.1.1_IPOOPRoleOptionScoringAlgorithms_Run46288363318_20261130.md)。
2. IP 对 58 个候选 bits 用 0x181C50090 评分并选最大值；OOP 用 0x181003950 比较球员 suitability 并处理 slot conflicts，不调用 IP scorer。
3. 当前 active Run 46288907410：拆 0x181003950、0x181C67680、0x181758940/FE0、0x1818602F0，并交叉核对 0x180103A10 compact role/duty mapping。
4. 之后把 score inputs 和 option bits 映射到 verified UI enum/string，再追到 match behavior consumers；不要直接把 scoring weights 当作 UI 指令。


## 2026-11-30：role suitability score component trace

1. Run 46288907410 success，报告：[FM27_27.1.1_RoleSuitabilityScoreComponents_Run46288907410_20261130.md](FM27_27.1.1_RoleSuitabilityScoreComponents_Run46288907410_20261130.md)；Artifact 15321630500，SHA-256 `8f2dbfaaee3b6e8f844cd35e35f88a20e8627d8f201f69ae33d48b8dac4b4df8`。
2. 0x181758940 selector mask→attribute index max selector；0x181758FE0 selected attribute value and linked-attribute adjustments。
3. 0x181C50090 IP candidate scorer combines selected attribute, 0x181003950 suitability, contextual virtual attributes, selector groups, and context/rank modifiers; returns 1..200. 0x181C67680 is a separate ratio/comparison layer.
4. 0x1818602F0 uses explicit byte-key→rank lookup at param+0xA8, else context fallback for several raw keys. No UI meaning assigned.
5. IP 0x1828AB4C0 / OOP 0x1828AB8B0 remain distinct ranking pipelines.
6. Next bounded task: map the 15-byte attribute context and virtual IDs/mask groups; trace rank lookup population and option-bit behavior consumers. Do not repeat offset scans; do not generate FMF or claim win-rate effects.


## 2026-11-30：Suitability profile producer

1. Run 46288907410 已确认 selector bits → 15-entry rating profile index → max byte rating；报告：[FM27_27.1.1_RoleSuitabilityRatingProfileAndScoreComponents_Run46288907410_20261130.md](FM27_27.1.1_RoleSuitabilityRatingProfileAndScoreComponents_Run46288907410_20261130.md)。
2. 0x181C50090 uses virtual +0x340 profile getter, 0x181758940 index selection, 0x181758FE0 byte read, plus 0x181003950 and player/context modifiers.
3. 0x181003950 is shared IP/OOP suitability evaluator; OOP uses it for slot conflict ranking; IP uses it as a score component.
4. 当前 active Run 46289445355：追 vtable +0x340 profile producer、15-byte profile constructor/field sources，以及 shared suitability caller context。
5. 下一步将 15 profile bytes 对照内部属性/位置枚举，之后再映射到 UI role/PI/TI 与 behavior consumers。不要把 +0x00 selector bits 与 +0x40 role/duty bits 混用。


## 2026-11-30：并行追 PI/TI option collection

- 依据已确认的 0x182B57BA0，启动 Run 46289739916，导出 VA 0x185055108（33×0x18）与 0x1850554F8（17×0x18）两组查表记录，并反编译 per-player application helpers。
- 与 Run 46289445355（15-byte suitability profile producer）并行推进；一个追 PI/TI 应用映射，一个追角色适配评分输入。
- 下一步根据静态表的 option index/ID lists 与 helper 写入目标，建立 instruction ID → option ID → player state/behavior gate 的逐项映射，再匹配 UI string/enum。


## 2026-11-30 当前研发更新：PI/TI UI option → native applier 已部分闭合

- [x] 原生 33-entry team option lookup 与 catalog 29 个已定义 TI 类别逐项精确匹配。
- [x] 原生 17-entry player option lookup 与 catalog 17 个 PI 类别逐项精确匹配。
- [x] `0x182B57BA0` 的 team/per-player record discriminator、pair-list 布局和 IP/OOP PI category routing 已确认。
- [ ] 反编译 `0x182B57BA0` 的 9 个 direct callers，确认 0x48-stride record producer 与 manager object identity。
- [ ] 将 team `+0xE0` bitset 追到真实 team tactical consumers。
- [ ] 将四个 IP/OOP option helpers 的写入与 team slot `+0x1938/+0x1C58`、MATCH_PLAYER phase records 通过同一对象指针闭合。
- [ ] 将每个 PI/TI option bit 连接到 behavior gate / movement / action candidate consumer，再做单变量实验。
- 当前 report: [NativeInstructionOptionTablesAndApplier Run 46289739916](../reverse-engineering/FM27_27.1.1_NativeInstructionOptionTablesAndApplier_Run46289739916_20261130.md)。


## 2026-11-30 当前研发进度：指令记录生命周期与球员 phase snapshot

- [x] 确认 `0x182BBECD0` 将 event payload 追加为 0x48-stride record。
- [x] 确认 `0x182BBF7A0` 删除匹配 record（不是 append），并刷新统一 applier。
- [x] 确认 `0x1803F6FC0` 对记录队列执行过滤/flush，再调用 `0x182B57BA0`。
- [x] 确认 `0x1842F4F90` → `0x180103A10` 的 per-player slot synchronization。
- [x] 确认 `0x180103A10` 将两个 0x48 source records 复制到 MATCH_PLAYER，并更新 IP/OOP role/duty compact IDs。
- [x] 确认 `0x18484D320`、`0x184969440` 从 11-slot structures 准备 candidate/evaluation context。
- [ ] 解析 `0x181BD4A80` event payload 的具体字段与 option producer。
- [ ] 解析 alternate IP/OOP helper callers，并闭合具体 PI option bits 到 `+0x1978) / phase slot carriers。
- [ ] 追 TI +0xE0 bitset 到实际行为消费者。
- [ ] 每次仅改变一个已映射的 PI/TI/role/duty 输入，设计可重复比赛干预；之后才做胜率比较。
- 当前报告：[InstructionRecordLifecycleAndPlayerStatePropagation Run 46290582738](../reverse-engineering/FM27_27.1.1_InstructionRecordLifecycleAndPlayerStatePropagation_Run46290582738_20261130.md)。


## 2026-11-30 路线调整：从 target cache 到 live-XY writer

- [x] 完整复核 Run 46261766193 field-offset Artifact；不重复扫描。
- [x] 确认 `0x1832240A0` 在 match update 中调用 `0x1848B2CD0`、写 MATCH_PLAYER target cache `+0x1AA0..+0x1AAF`、设置 `+0x23E1` 并更新 selected-player pointer `+0x12E98/+0x12E70`。
- [x] 确认 Run 46331585455 的 `0x181BD4A80` per-player slot writer 和 alternate IP/OOP helper wrappers。
- [x] Run 46332387871 已完成补充审查；八个候选无新 MATCH_PLAYER writer，不再扩展同类扫描。
- [x] current XY writer 已由 Run 46274355467 的 `0x1847CD7D0` 以 MATCH_PLAYER object identity 证明；Run 46277321661 已连接 phase-gated sample synthesis。
- [ ] 从确认的 current-XY writer 追到 physics/velocity/Unity Transform consumer；不要把 target cache 或 `+0x1BB0` movement record 当成 live position commit。
- [ ] 并行解析 PI record producer `0x181BB5620`（11 callsites）和 `0x18064E000`；继续连接 option payload→IP/OOP slot→behavior gate。
- [ ] 完成输入/行为链后才做单变量动态实验；胜率须用独立 fixture/save branch 样本统计。


## 2026-11-30 路线纠正：已知 coordinate writeback，回到战术输入因果链

- [x] Run 46274355467：`0x1847CD7D0` 从 MATCH_PLAYER sample buffers 写入 current coordinate fields `+0x140..+0x14C`。
- [x] Run 46277321661：phase bit0 → spatial reference vector select → `0x1847B9BE0` direction lookup → sample metadata `+0x16` / extended buffer `+0x170` → `0x1847CD7D0` coordinate writeback。
- [ ] 将 phase bit0 映射到准确 managed PI/TI/role/duty serialization 和 UI enum；不凭 bit 数值命名。
- [ ] 找出 nested spatial reference records +0x1A0/+0x200 的实际 writer/constructor 和值来源，判断哪些输入受战术状态控制。
- [ ] 解析 `0x181BB5620`、`0x18064E000` record producers，并沿 `0x180645370` paired IP/OOP 11-byte arrays 的上游 owner 追输入来源；不重复已完成的 converter、27-entry lookup、scorer 主体。
- [ ] 把已确认的战术输入接到 candidate gates、direction/sample、player selection 和 action consumers，再做单变量动态行为实验。
- [ ] 后续再追 `+0x140..+0x14C` 坐标更新的 physics/Unity Transform final consumer；它不是当前“坐标写入者尚未找到”的问题。
- Run 46332387871 为本轮启动的补充性 SIMD writer candidate audit；只在产生独立对象身份/消费者证据时采用，不作为最高优先级。


## 2026-11-30 当前 active：PI record producer / paired selector owner

- [x] Run 46332387871：八个 SIMD +0x140 候选完成分类，没有新 MATCH_PLAYER writer；确认 0x180188410 → 0x184C045E0 constructor callsites 仅作为 nested subobject initialization lead。
- [ ] 核验 Run 46332808384：反编译 0x181BB5620 / 0x18064E000，追其输入 record 与调用者。
- [ ] 从 0x180645370 的 caller/outer owner 找到 paired IP/OOP 11-byte selector record 的真实来源。
- [ ] 把 PI/TI/role selector 和 option carrier 精确映射到 MATCH_PLAYER phase snapshot bits，特别是 phase bit0 的 managed source。
- [ ] 找出 nested spatial reference +0x1A0/+0x200 的实际值写入者，判断其是否受已映射战术输入控制。
- [ ] 将已闭合 phase/sample 行为与 candidate/action consumers 连接后，设计单变量动态实验；之后才统计独立样本胜率。


## 2026-11-30 当前 active：source accessors 与 selector input outer owners

- [x] Run 46332808384：确认 `0x181BB5620` 批量同步 11 个 IP/OOP records；IP `+0x118`、OOP `+0x438`；OOP remap `+0x79C..+0x7A6`。
- [x] 确认 `0x18064E000` structured parser → `0x181A9E510` record prep → `0x181A9F3B0` slot mapping → `0x181BD4A80` IP record writer。
- [ ] 核验 Run 46333178254：反编译 `0x181BB5F50` / `0x181BB6220`，追 IP/OOP source record getters。
- [ ] 追 `0x182AF18C0` / `0x182BC9560` 的 source owner 与 0..2 group index 语义。
- [ ] 追 `0x180400750` / `0x1805D3BF0` → `0x180645370`，以及 `0x180094020` → `0x1800975C0`，定位 paired IP/OOP 11-byte selector input 的 outer owner。
- [ ] 将 source records、slot remap、team selector/option carrier、MATCH_PLAYER phase snapshot bits 与 managed UI PI/TI enum 对齐；不要按 raw bit 推断名称。
- [ ] 之后才做 phase bit0/vector source 与 behavior consumer 的单变量实验；坐标后的 physics/Unity Transform 是后续路径。

## 2026-11-30 优先级重排：先恢复当前 build 仿真闭环

审计报告：[PROJECT_ARCHITECTURE_AND_RESEARCH_PRIORITY_AUDIT_20261130.md](PROJECT_ARCHITECTURE_AND_RESEARCH_PRIORITY_AUDIT_20261130.md)。

- [x] 核对 fm-ta：双阶段参数目录/权限/原生 FMF 生成已存在，不另建生成器。
- [x] 核对 FM Tactics Lab：已有 IP/OOP 战术板、FMF 导入、原版详细比赛模拟、同 seed A/B、批量结果。
- [x] 发现兼容性断层：Lab v1112 adapter = 27.0.1+2494687；Exporter 研究目标 = 27.1.1+2511875；Steam 关闭/独立 ARTIFACT 尚未验证。
- [x] Run 46333178254 已成功结束；Artifact 15339200952。两个候选 source accessors 与两个 parser helpers 未能反编译，`0x18328FB20` timeout；该 source-owner 支线不再重复。
- [ ] **P0**：核验/适配 FM Tactics Lab 对 27.1.1+2511875 的引擎 host/ABI/初始化/平台依赖；验证用户独立 ARTIFACT、Steam 关闭运行与自然终场。
- [ ] **P1**：最小战术输入回读，核验实验涉及的 11-slot IP/OOP formation、role/duty、PI/TI 和定位球配置。
- [ ] **P2**：启动同 seed、同阵容、同对手、同主客场的单变量 A/B；先筛选后跨 seed/对手复测。
- [ ] **P3**：按实验异常和明确假设，定向补充 PI/TI/role/phase 行为机制逆向。

**暂停项（保留资产，不删除）：** 全量 PI/TI bit 穷尽映射、source group 命名、所有 movement/physics/Unity Transform final consumer、与当前实验无关的 XG/action internals。除非它们阻塞当前 build 适配或实验解释，不再作为前置任务。
