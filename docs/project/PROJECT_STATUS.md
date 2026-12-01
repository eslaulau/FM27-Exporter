# 当前研发状态

> ## 强制边界（最高优先级，不得绕过）
> **它能否帮助证明某项战术参数如何影响比赛胜负？不能，就不做。**
>
> 这是所有研发、逆向、代码修改、实验、分析和文档工作的强制准入条件，不是建议。
> 开始任何工作前，必须明确指出：研究的是哪一项阵型/TI/PI/角色/职责参数，以及本工作将补齐证据链中的哪一环。
> **如果不能明确说明，或证据链关联不直接，立即停止当前分支，不启动、不扩展、不以“可能有用”为理由保留。**
> 停止当前无效分支不等于停止整个项目；仍有其他合格方向时必须继续切换研究。

## 项目分工
- **fm-ta**：已有 IP/OOP 双阶段战术生成器，生成阵型、角色/职责、TI、PI；直接复用。
- **FM27-Exporter（本仓库）**：比赛数据导出、原生引擎逆向、参数效果与赛果验证。

## 项目目标
只破解 FM27 原生比赛引擎中影响胜负计算的阵型/IP-OOP、球队指令（TI）、球员指令（PI）、角色与职责。

唯一证据链：

**战术参数 → 原生引擎计算 → 实际行为/比赛事件 → 正式进球/失球 → 比赛胜负。**

## 已有基础（复用）
- 已有战术参数目录、角色/职责目录、权限/编码和 FMF 生成能力；不重复建设。
- 已确认战术输入进入 IP/OOP phase records、MATCH_PLAYER 状态和部分 PI/角色候选门控的路径。
- 已确认 PI/TI 原生选项查表与应用路径的部分映射。
- 已确认 IP/OOP 角色/职责 compact ID 写入及部分角色适配评分路径。
- E3：PI `减少冒险传球` option ID 4 经 fm-ta one-hot 编码得到 `0x10`；原生 `0x1800A77D0`、`0x1800A79A0`、`0x1800A8080` 读取当前 IP/OOP phase snapshot 的该位。
- E3：四个相关门控由 `0x184874AC0` 串联，调用点闭合；该协调器被 `0x184865900`、`0x184873400`、`0x18496F840` 调用。下游 `0x1800AD790` 修改候选上下文 flags，`0x1800ADEB0`做候选条件验证，`0x1800B0380`写 `MATCH_PLAYER+0x23EF` gate state；`0x18496F840`使用 gate 结果生成空间候选输出记录。见 [PI coordinator output trace](../reverse-engineering/FM27_27.1.1_PIBehaviorCoordinatorOutput_Run46353430581_20261130.md)。

## 尚未证明的关键问题
- `0x1800B73D0` 的实际语义是什么：状态重置、目标提交，还是其他状态更新？
- `0x18498DD30` 与 `0x1848ADE60` 的返回值和副作用是什么？
- `0x1848B68D0` 生成的空间目标是否被提交为实际球员移动，还是只用于候选/关系状态判断？
- PI gate 是否最终改变传球、射门或其他实际动作执行？
- 是否存在从该 PI 分支到正式进球、失球、比分写入的直接数据流？

参数写入、候选评分、XG/射门区域门控、事件统计或位置变化本身均不能证明胜负影响。**位置提交不是所有参数的必经研究节点**；应根据具体参数追踪相应的动作决策、执行、行为或比赛事件消费者。

## 当前判断
已闭合一个具体 PI 选项从 fm-ta 编码映射到原生 phase snapshot，再到多级原生候选门控。Run 46354268683 进一步确认 `0x184856010` 中存在由 phase bit `0x10` 控制的空间目标分支：调用 `0x1848B68D0` 计算目标，并可能进入 `0x1800B73D0`、`0x18498DD30` 等状态处理。证据仍未证明实际移动或动作提交，更没有正式进球/比分或胜负影响。

## 已完成的最新研究：PI 空间目标分支下游边界

- Run [46355139110](https://github.com/eslaulau/FM27-Exporter/actions/runs/46355139110)，Artifact `15348626032`。
- `0x1800B73D0` 已确认是对象关联/上下文迁移更新器：维护 `+0x20C0` 与对端 `+0x2128` 的互指关系，调用关联清理/状态 helper，并复制阶段上下文；不是 live XY、运动记录或动作结果写入。
- `0x1848ADE60` 在该调用链中返回经过位置/时间/阶段条件筛选的相关对象指针；未发现 live XY 或正式动作/比分写入。
- `0x1848B2CD0`/`0x1848B68D0` 输出仍停留在局部空间目标计算与比较；未证实提交到 live movement/action。
- `0x18498DD30` 本次 Ghidra seed 显示 FUNCTION_NOT_FOUND，语义未确认。
- 详细报告：[PIPhaseSpatialTargetDownstreamBoundary](../reverse-engineering/FM27_27.1.1_PIPhaseSpatialTargetDownstreamBoundary_Run46355139110_20261130.md)。

## 当前判断

`减少冒险传球`（option ID 4 / phase bit `0x10`）确实参与 `0x184856010` 的 IP/OOP phase-gated 空间目标/关系状态分支；但该分支目前未闭合到传球选择、实际移动、射门、正式进球/比分或胜负。UI 语义与空间关系分支之间的对应关系也未证明。**停止此空间分支，不重复扫描。**

## 下一步

先闭合 `0x184748AD0` 在 gate 与最终 selector 两处的 ABI/category 参数，确认 category-4 role ID 9 与 non-9 的实际返回因子及条件；再追 `0x18473A8E0` 相关调用点生成的候选 `+0xB4` 代码到具体 handler 和实际球员/球动作消费者。注意最终 selector `0x18474D290` 会重新计算并覆盖 `+0x9C`，不能把 pre-append score 当成最终分数。


## 2026-11-30 新增：角色候选分数的追加前/最终选择生命周期

- 新报告：[RoleCandidateScoreLifecycle_PreAppendVsSelector](../reverse-engineering/FM27_27.1.1_RoleCandidateScoreLifecycle_PreAppendVsSelector_20261130.md)。复用 Run #31 Artifact 15302047678 和 Run #26 Artifact 15300875594，没有重复大范围扫描。
- `0x18473A8E0` 在调用 `0x18473C7C0` 前将局部 `param_6` 候选记录和其他参数放入 outgoing stack slots；gate 接受后，producer 将同一 `param_6` 的 `0xD0) 字节复制进 `context+0x540 + count*0xD0` 并增加 `+0x548)。由于 Ghidra prototype 遗漏 stack args，参数身份是基于 caller ABI/stack-slot 证据，而非仅依赖形式原型。
- `0x18473C7C0` 中 category 4 调用角色因子 helper `0x184748AD0`，将其返回值乘入候选 `+0x9C) 分数并执行阈值/active-record处理；IP role `MATCH_PLAYER+0x22D8)（ID 9=Winger）是该 helper 的直接输入。
- **关键纠偏：** 最终 selector `0x18474D290` 对追加候选重新计算并覆盖 `+0x9C) 分数，再进行胜者比较；它不是直接沿用 pre-append score。selector 同样调用 `0x184748AD0`，但 category-4 最终 ABI 参数及 role-factor 数值贡献仍需进一步闭合。
- 当前已确认的是角色参与候选分数计算及候选接受/选择路径；尚未证明该角色改变最终被选中的动作、实际执行、比赛事件或正式进球/比分。
- 下一批：① byte/ABI核实 `0x18473C7C0` 与 `0x18474D290` 对 `0x184748AD0` 的 category 参数；②闭合 role ID 9 vs non-9 的 category-4 返回因子条件；③只追踪 `0x18473A8E0` 相关调用点实际生成的 `+0xB4) 动作码至对应 handler；④追该 handler 的实际球员/球动作消费者。无单变量比赛测试，无 FMF 修改。

## 2026-11-30 增量：category-4 gate 与最终 selector scoring class 分离

- 新报告：[RoleCategory4GateVsFinalSelectorScoringABI](../reverse-engineering/FM27_27.1.1_RoleCategory4GateVsFinalSelectorScoringABI_20261130.md)。复用 Run #26 Artifact 15300875594 与 Run #31 Artifact 15302047678，直接核对既有 producer/gate/selector/helper 反编译，没有重复扫描。
- 重要区分：最终 selector `0x18474D290` 中，`cVar14` 是动作码家族筛选分类，`bVar22/bStack_119` 才是传给 `0x184748AD0` 的 helper argument 7（评分分类）；两者不能混称 category。
- Selector 调用点的 outgoing stack slots 证明 helper arg7 ← `bVar22`。在该决策块可见的评分分类为 1、2、3、5、6；没有 category 4。射门码 `0x38–0x49) 对应评分分类 1。
- 因此，IP role ID 9/Winger 的 category-4 分支已确认参与 `0x18473C7C0` 的预追加候选 gate；最终 selector 的这些评分分支不会再次以 category 4 调用同一角色分支。预评分不会保留到最终 `+0x9C)，角色影响若能延续，可能是改变候选是否被接受/追加，而非最终分数直接沿用。尚未证明最终胜者因此改变。
- `0x18473A8E0) 读取候选记录 `+0xB4) 动作码，但本函数路径未赋值；动作码来自输入候选描述符，coordinator 侧来源仍待追踪。
- 下一步：追踪 coordinator 传入的候选描述符和 `+0xB4) 初始化；按该具体动作码分别还原 family-filter class 与 scoring class；再追 handler 到实际球员/球动作消费者。若没有直接执行消费者，停止该候选分支并切换到其他有明确战术输入消费者的参数。无单变量比赛测试，无 FMF 修改。

## 2026-11-30 增量：coordinator 候选字节与通用动作 handler

- 新报告：[CoordinatorCandidateByteB4AndGenericDispatch](../reverse-engineering/FM27_27.1.1_CoordinatorCandidateByteB4AndGenericDispatch_20261130.md)。复用 Run #31 Artifact 15302047678。
- 0x184731980 传入 &uStack_1c8 作为 producer 描述符；描述符相对偏移 +0xB4 对应 uStack_114，在调用前设为 0x01010101。0x18473A8E0 读取该字节但本体不赋值，追加到共享候选池时复制原 0xD0 记录，因此本调用路径候选字节保持 0x01。
- 0x01 在 selector 走评分类别 6；0x180007760 将胜者记录复制到 context+0x470 后分派至 0x18000D090 通用 handler，而不是射门 handler。此处仅确认 handler 边界，不代表动作执行。
- 下一步：只追 0x18000D090 的 live player/ball action 提交点与事件生成；若仍未闭合到实际行为，则停止此候选支线并切换参数。比分写入仍是终端缺口；禁止单变量测试，无 FMF 修改。

## 最新增量：停止 Winger 候选评分支线，启动凶狠铲抢 PI 31

- 报告：[RoleCandidateDispatchBoundary_TacklePI31Entry](../reverse-engineering/FM27_27.1.1_RoleCandidateDispatchBoundary_TacklePI31Entry_20261130.md)。
- `0x18000D090 → 0x1800A6AC0` 只确认候选评分，返回整数写入 `+0x9C`；`+0xB4=0x37` 候选由 `0x184BE8E60` 构造并通过同一候选 gate，最终仍进入通用评分 handler。Winger 角色候选分支停止，未证明动作执行。
- 新参数：凶狠铲抢 PI 31（类别13：铲抢）。已确认类别11..14走 OOP PI slot；`0x181AA0C00 → 0x1828BDF20` 为 OOP option 应用入口，后者对 option ID 31 可设置对应 one-hot bit（受 allowed-bit 校验）；`0x180103A10` 将 OOP slot 结构同步至 MATCH_PLAYER OOP 区域。
- 下一步：定位 PI 31 在 OOP phase snapshot 的精确存储位置及实际 reader，再追铲抢动作执行、球权/犯规事件和正式比分。当前只有输入应用/同步证据，没有铲抢行为或赛果证据。

## 2026-11-30 新增：凶狠铲抢 PI31 的 OOP carrier 边界
- 新报告：[TacklePI31_OOPCarrierFieldBoundary](../reverse-engineering/FM27_27.1.1_TacklePI31_OOPCarrierFieldBoundary_20261130.md)。
- `0x1828BDF20` 对 PI option ID 31 的 one-hot 写入 mask 为 `0x80000000`，bitset 指针由 `0x180027B90` 返回；helper 本体尚未核验。
- `0x180103A10` 将 OOP source record `+0x40` qword（`param_3[8]`）复制到 MATCH_PLAYER `+0x1390`。该字段是 PI31 OOP snapshot 的优先核验 carrier，但 bit31 是否精确对应此 qword仍待 `0x180027B90` 返回指针与 xref 证明。
- 未发现 `MATCH_PLAYER+0x1390` bit31 的具体 reader；铲抢决策、执行、球权变化、犯规/牌、正式比分均未证明。下一步仅做 helper 指针核验及 `+0x1390` bit31 reader xref；命中后追实际铲抢。无单变量测试、无 FMF 修改。


## 2026-11-30 当前接续覆盖：PI31 定向 reader 扫描（Run 46361681621）
- 最新活动参数仍为凶狠铲抢 PI31；此前 Winger 候选评分和 PI4 空间目标分支保持停止状态。
- 已修改 `.github/workflows/fm27-instruction-option-tables.yml`，在原有指令应用分析中加入 `0x180027B90` 精确反编译种子，并调用 `scan_native_field_offset_refs.py --offset 0x1390`；将扫描得到的 `MATCH_PLAYER+0x1390` reader 函数动态加入 Ghidra 种子。该 workflow 已由提交 `5647e8bdc875a81487e4d9c0b248e5e295120694` 触发，Run [46361681621](https://github.com/eslaulau/FM27-Exporter/actions/runs/46361681621) 当前运行中。
- **此时尚无新增 reader 结论**：须等 workflow artifact，核对 helper 返回指针、bit31 读者及函数反编译后再定证据等级。不得把扫描命中直接视为 PI31 行为消费者。
- 下一步：下载该 Run 的 `FM27-Instruction-Option-Tables-And-Applier` artifact；优先检查 `0x180027B90`、`+0x1390` READ xrefs、相应函数是否执行 `0x80000000` bit test。只追确认与 MATCH_PLAYER OOP carrier 同一对象且直接读取 PI31 bit 的消费者。无单变量测试、无 FMF 修改。


## 2026-11-30 PI31 carrier 纠错（优先级高于此前 +0x1390 假设）
- 新增反编译 `0x180027B90`（Run 46361681621 / Artifact 15351185820）：它在三指针动态数组中按首 qword key 查找/插入 0x18 字节记录，并返回记录 `+0x08` 的位集 qword 地址；不是固定偏移 accessor。
- `0x1828BDF20` 在 OOP option-specific 路径中调用该 helper，并对返回 qword 执行 `1ULL << option_id`；PI31 写入动态记录 bit31（`0x80000000`）。
- `0x180103A10` 将 OOP source record 的 24-byte 动态 option record 数组复制到 MATCH_PLAYER `+0x13A0` 起始描述符，并复制一份镜像到 `+0x1358`；数组记录步长 `0x18`。`param_3[8]` 另行复制到 `+0x13D8/+0x1390` 并派生 OOP compact role/duty，因此 **`+0x1390` 是 OOP flags/role 镜像，不是 PI31 bitset carrier**。先前 +0x1390 载体假设已正式撤销。
- Run 46361681621 的 `+0x1390` 扫描有 126 个引用，但不构成 PI31 reader 证据；该次动态 seeds 因字面量换行转义错误未成功反编译 readers，已修复脚本。修复后的 workflow 改为扫描 `+0x13A0/+0x13A8/+0x13B0` 与镜像 `+0x1358/+0x1360/+0x1368` 的 READ xrefs，并只将读取函数加入 Ghidra seeds。
- 修复 workflow 提交 `db333c58edef4581c96ac33db93123bd1037f61c`；Run [46362405529](https://github.com/eslaulau/FM27-Exporter/actions/runs/46362405529) 待完成。尚未证明直接 PI31 reader、实际铲抢、球权/犯规/牌或正式比分。下一步按新 artifact 筛选动态数组 READ 消费者，必须确认 MATCH_PLAYER 对象来源、24-byte 记录访问和 bit31 检查。无单变量测试，无 FMF 修改。

## 2026-11-30 新增：PI31 动态数组 reader 边界（Run 46362405529）
- 报告：[TacklePI31_DynamicArrayReaderBoundary](../reverse-engineering/FM27_27.1.1_TacklePI31_DynamicArrayReaderBoundary_Run46362405529_20261130.md)；Artifact `15351317221`；Run success。
- PI31 bitset carrier 已确认是 24-byte 动态记录第二 qword，bit31 mask `0x80000000`；动态数组主描述符位于 MATCH_PLAYER `+0x13A0/+0x13A8/+0x13B0`，镜像位于 `+0x1358/+0x1360/+0x1368`。旧 `+0x1390` 假设已撤销。
- 扫描统计：144,876 个原生运行时函数、230 个候选函数、844 个确认内存操作数；本批 reader 反编译未发现可确认的 bit31 检查或铲抢动作消费者。
- `0x1800B73D0/0x1800BC050` 读取动态数组并通过 `0x180103E60` 复制到镜像，属于对象关联/状态迁移；不是 PI31 行为消费者。
- **当前判断：停止 PI31 分支**（范围限定为本轮字段 xref 与反编译候选集；不声称整个二进制不存在 reader）。铲抢执行、球权/犯规/牌、正式比分及胜负影响均未证明。
- 下一批转向另一个具名 PI/TI：先依据 fm-ta 现有映射锁定 option ID、阶段及具体动作语义，再做定向 reader/动作消费者追踪。禁止单变量比赛测试，不修改 FMF。

## 2026-11-30 下一参数切换：IP「减少射门」PI19
- PI31 分支已停止，详见 [TacklePI31_DynamicArrayReaderBoundary](../reverse-engineering/FM27_27.1.1_TacklePI31_DynamicArrayReaderBoundary_Run46362405529_20261130.md)。
- 新研究参数：IP 球员指令组 ID 6「射门」中的 option ID 19「减少射门」（SHOOTING / SHOOT_LESS_OFTEN）；option ID 18 是「更多射门」。映射来自 fm-ta `catalog.json`（fm-ta main commit `cbb3a0fff0f52b49065723ee777b96acd39671ac`），本轮未修改 fm-ta。
- `0x180103A10` 显示 IP 动态 option 数组主描述符位于 MATCH_PLAYER IP 0x18-byte option-record vector begin/end/capacity `+0x12C8/+0x12D0/+0x12D8`，镜像 `+0x1280/+0x1288/+0x1290`；`+0x12A0/+0x12A8/+0x12B0` 是独立的 0x10-byte-stride vector；与 OOP PI31 的 `+0x13A0/+0x1358` 数组分开。
- `0x1828BD9C0` / `0x1828BEA20` 调用 `0x180093920`；该 helper 作为 IP option record accessor 候选，实际语义待反编译核验。
- 新报告：[IPShootLessPI19_ReaderTraceEntry](../reverse-engineering/FM27_27.1.1_IPShootLessPI19_ReaderTraceEntry_20261130.md)。新 workflow 提交 `d7342664e7806c8b8c13f8196f61eb69837b1166`；Run [46364588791](https://github.com/eslaulau/FM27-Exporter/actions/runs/46364588791) 正在执行 Ghidra 反编译，扫描 IP 数组字段并加入 READ xref 函数 seeds。待 artifact 后判断是否进入真实射门决策/执行；不把写入或候选评分视为射门行为证据。
- 无单变量比赛测试，无 FMF 修改。


## 2026-11-30 PI19 结构纠错
- Run 46364588791 Artifact 15352910473 反编译确认：0x180093920 在 0x18-byte 动态记录中按首 qword key 查找，并返回第二 qword bitset 地址；PI19 option ID 19 对应 bit 19。
- 0x180103A10 的真实 IP option-record vector 为 begin/end/capacity +0x12C0/+0x12C8/+0x12D0，镜像 +0x1278/+0x1280/+0x1288。
- 旧 +0x12A0/+0x12A8/+0x12B0 是另一条 0x10-byte-stride vector，不是 PI option-record vector；Run 46341288092 的负向交集不能关闭 PI19。
- 已提交修正扫描器与 workflow：a63cb8bf28e1d10e70497803c6733b33d9fd2f0d、7483d120741bbda760a1b4009832686947a16d99。新扫描覆盖正确 begin/end/capacity 字段、READ+WRITE 和动态 reader callgraph。
- 尚未确认 bit19 的行为 reader、实际射门执行或正式比分影响；继续核验新 workflow artifact，不做单变量比赛测试，不修改 FMF。


## 2026-11-30 descriptor-base correction (supersedes the immediately preceding offset note)

Re-reading the assignment and subsequent mirror-copy in 0x180103A10 shows that the generic vector-copy helper is called with the address of the vector begin pointer, and the mirror source is read back from that same field. The correct 0x18-byte option-record descriptors are therefore:
- Primary: begin +0x12C8, end +0x12D0, capacity +0x12D8.
- Mirror: begin +0x1280, end +0x1288, capacity +0x1290.
- +0x12C0 and +0x1278 are the adjacent scalar metadata/key fields copied from *param_2; they are not vector begin pointers.
- +0x12A0/+0x12A8/+0x12B0 remains a separate 0x10-byte-stride vector; it is not the 0x18-byte PI option-record array.
The original Run 46364588791 scan offsets for the primary/mirror option-record descriptors were therefore the right descriptor fields, though it also scanned the implicit +0x6D90 default and did not feed dynamic readers into callgraph targets. The workflow commit 7483d120741bbda760a1b4009832686947a16d99 changed the offsets to +0x12C0/+0x12D0 and +0x1278/+0x1288, which is an interim mistake. Run 46366721968 is allowed to finish to recover the new 0x180104010 helper decompilation, but its xref results must not be treated as the final reader set. After it finishes, restore scans to +0x12C8/+0x12D0/+0x12D8 and +0x1280/+0x1288/+0x1290, retaining the READ+WRITE and dynamic-callgraph improvements.


## 2026-11-30 corrected workflow #9 — descriptor offsets restored and direct callers seeded

- Superseding workflow commit: 4d9b491ea8bf3d028f06820c28d83a380888f385. Run [46367696015](https://github.com/eslaulau/FM27-Exporter/actions/runs/46367696015) has been queued.
- Restored the correct primary/mirror 0x18-byte option-record descriptor offsets: +0x12C8/+0x12D0/+0x12D8 and +0x1280/+0x1288/+0x1290. Kept the scanner fix (explicit offsets do not add +0x6D90), READ+WRITE filtering, helper seed 0x180104010, and dynamic reader callgraph targets.
- Added the direct callers of 0x180093920 as Ghidra seeds and callgraph targets: 0x18016EDB0, 0x1828BE450, 0x1828BF080, 0x1848245C0, 0x18484B500, 0x18484EDB0, 0x18492ED70, 0x184991EE0. Existing 0x1848443C0 remains the PI34 structural positive control.
- Run 46366721968 used the interim shifted offsets and is superseded; do not use its descriptor xref set as the final PI19 reader set. Its artifact is not needed for this corrected pass.
- Next: complete Ghidra, inspect 0x180104010 and all accessor callers, identify bit19 readers, then trace the matching caller to shot decision/handler/action. No actual shooting/score effect is claimed yet.


## 2026-11-30 PI19 direct accessor callsite audit

Existing callgraph evidence identifies 11 direct callers / 30 call sites to 0x180093920. 0x1848443C0 is a confirmed dynamic option-bit reader for PI34 (bit34 / option 0x22), serving only as a structural positive control. Eight other direct callers have been added as Ghidra seeds in Run 46367696015; their semantics and any PI19 bit19 check remain unconfirmed. Run 46367696015 is currently at Ghidra decompilation, with no artifact yet. Do not infer PI19 shooting effects from the PI34 control.


## 2026-11-30 Ghidra function-body validation issue found in prior artifact

Review of the actual Run 46364588791 decompilation text shows 149 requested seeds: 148 report `BODY_BYTES=1`, one reports 2687. The 146 successful decompilations and their C output are useful for semantic inspection, but the current script's `getFunctionContaining()` / `createFunction(address, null)` path under `-noanalysis` can leave the Ghidra Function body limited to the first instruction. Therefore `BODY_BYTES=1` must not be interpreted as a true native function length, and a decompiler's apparent control-flow output is not sufficient to validate exact function boundaries. This is a tooling validation defect to fix before accepting new caller bodies as fully bounded evidence.

Ghidra's Function API supports `setBody(AddressSetView)` and FunctionManager supports `createFunction(name, entryPoint, body, source)`. Next instrumentation fix should use the PE x64 Exception Directory (.pdata) runtime-function begin/end ranges to create/replace each seed function body with its exact `[begin, end)` range, disassemble that full range, and emit `ENTRY`, `BODY_START`, `BODY_END`, and `BODY_BYTES` as `end-begin`. Verify no overlapping bodies and preserve per-function decompile timeout/error records. Do not discard the old decompilation results; treat them as provisional until body ranges are validated.


## 2026-11-30 parallel exact-body validation run

- Added `scripts/engine_analysis/extract_native_runtime_function_ranges.py` (commit `6ef9be44555fb6770dd3399aa1ed017a5e8652ca`) to resolve requested VAs against the PE x64 Exception Directory and emit exact `.pdata` `[begin,end)` function ranges.
- Added `scripts/ghidra/CreateAndDecompileNativeSeedsWithRanges.java` (commits `585fea8389c9ba955579889b942ced461c72865f` and null-result guard `77133852fbe4f4af9e55a9a8ad631e5e38102fc4`) to disassemble within the exact range, set the Ghidra Function body explicitly, verify body byte count, then decompile.
- Added independent workflow `.github/workflows/fm27-pi19-accessor-bounded.yml` (commit `9eaf56dd3f418a620a7ac72c8cdf5b96082f739c`), Run [46368887946](https://github.com/eslaulau/FM27-Exporter/actions/runs/46368887946). Native package validation and exact `.pdata` range resolution for all 13 requested seeds completed successfully; step 6 (bounded Ghidra decompilation) is in progress. Artifact not yet available.
- This parallel run targets the 11 direct callers of `0x180093920`, plus the accessor and `0x180104010`. It runs in a separate concurrency group and does not cancel the broader corrected Run 46367696015.
- Broader Run [46367696015](https://github.com/eslaulau/FM27-Exporter/actions/runs/46367696015) has completed step 6 (decompilation) and is now running step 7 (direct-call graph); artifact not yet uploaded. It contains the corrected descriptor scan and the expanded caller seeds.
- No PI19 bit19 behavior reader, shot action execution, or score effect is confirmed yet. Next inspect both artifacts, prioritize the bounded direct-caller decompilation, and reject any function whose exact body-size check fails.


## 2026-11-30 PI19 status after corrected scan and bounded decompilation

- Broad corrected Run 46367696015 completed success, Artifact `15353816172`: correct six descriptor offsets, 237 candidate functions, 710 operands, 104 dynamic reader seeds; Ghidra 146 success / 3 failures. Its callgraph and expanded direct callers are available, but its function body boundaries are not trusted.
- Bounded Run 46368887946 completed success, Artifact `15353347900`: all 13 `.pdata` ranges resolved exactly; all 13 Ghidra functions decompiled with body bytes matching exact `.pdata` size. Sizes are recorded in the PI19 research report.
- New confirmed PI19 read: `0x1828BF080` enumerates dynamic option bitset bits, identifies bit19/option ID 19, calls `0x18484F0E0`, and clears bit19 if validator rejects it. `0x18484B500` performs similar generic bit enumeration/cleanup and reaches option ID 19. This confirms a generic validator/normalizer reader, **not** shot behavior.
- `0x1848245C0`'s `>>0x13` tests are on another 32-bit field, not proven PI record bit19. `0x1848443C0` remains PI34 only.
- Added `0x18484F0E0` to the bounded workflow in commit `947dec2f2fa17781ef14916cf65ae805fa90f1ff`; its next run should classify validator semantics. Next: inspect helper and callers; then trace only a proven behavior reader to shot decision/handler/execution. No score or match-result claim.


## 2026-11-30 latest PI19 validator and xref-quality disposition

- Run 46369445220 success; Artifact 15354116800. Exact `.pdata` range and bounded decompilation succeeded for 14 functions including `0x18484F0E0` (5,675 bytes).
- `0x18484F0E0` explicitly switches on option ID `0x13` (PI19) and validates player/team/match context; it returns whether the option is eligible. `0x1828BF080` uses that result to clear PI19 if rejected. This is confirmed generic eligibility/normalization, not shot behavior.
- Validator callgraph: 12 callers / 40 callsites; addresses and counts are in the research report. Next bounded batch should decompile these callers and classify their roles; only continue if any caller crosses into a true shot/action path.
- Xref audit: 450/710 offset references use RBP/RSP stack bases; only 260 are non-stack, and object identity remains unproven for those. Do not treat raw displacement matches or 104 dynamic seeds as semantic readers. Add stack-base exclusion to scanner later.


## 2026-11-30 branch switch: PI19 stopped, PI41 opened

- PI19 closed: exact-body Run 46370189750 decompiled all 25 seeds successfully. The 12 direct callers of validator `0x18484F0E0` are option validation/compatibility, normalization, option-bit lookup, or settings helpers; no shot/action/score consumer found. PI19's confirmed read is eligibility/cleanup only; do not expand validator callers further without an independent action lead.
- New lead: PI41 `攻击前区` (player instruction group 16, option/bit 41, mask `0x20000000000`) is read in exact-body function `0x1848245C0`; when set it writes internal code `0x29` to a per-player record at `lVar34+0x2C`. PI42 `后插上` maps to `0x2A` in the same function.
- Existing Run #31 documents handler `0x18000CAE0` for code `0x29`, but the same-record lineage from `0x1848245C0`'s `+0x2C` output to the dispatcher is not yet proven.
- First PI41 run 46370714334 failed exact-range validation because `0x18000CAE0` has no `.pdata` entry; that handler is already covered by Run #31 and was removed from the new exact-range batch.
- Corrected PI41 Run 46370938876 is in progress. It includes caller `0x1847DD490`, PI41 reader `0x1848245C0`, coordinator/candidate producer/scorer, dispatcher and downstream processor. Next: close `+0x2C` output record lineage and prove or reject connection to action code 0x29.


## 2026-11-30 PI41 record layout clarification

- `0x1847DD490` exact body 2,219 bytes clears `param_1+0x2D0` for `0x488` bytes, then calls `0x1848245C0(param_1,param_2)`.
- `0x1848245C0` writes two side blocks (`side * 0x244`), each containing per-player slot records with stride `0x34`; PI-derived code is at `slot+0x2C`. Bit41 -> `0x29`; bit42 -> `0x2A`.
- Run 46370938876 Ghidra decompiled the relevant functions, but the callgraph step failed because a shell comment was accidentally included inside the seed heredoc and parsed as a Ghidra VA. Corrected Run 46371415122 removes the comment and asks the direct-callgraph scanner for callers of both `0x1848245C0` and `0x1847DD490`.
- Next: identify the caller that consumes the two-side 0x488 buffer and trace its slot+0x2C reads into action candidate or movement handlers. Do not equate code 0x29 values until same-record lineage is proven.


## 2026-11-30 PI41 caller chain update

- Run 46371415122 success; Artifact 15354093984. All 13 exact-body seeds passed `.pdata` validation.
- Direct call graph: `0x1848245C0` ← `0x1847DD490` (callsite `0x1847DDB8F`); `0x1847DD490` ← `0x1847D3650` (`0x1847D42DF`) and `0x1847D6F60` (`0x1847D774D`).
- `0x1847DD490` initializes the `param_1+0x2D0` 0x488-byte buffer and calls `0x1848245C0` to fill it.
- `0x184731980` calls both `0x180007760` and `0x18000CAE0` on different branches, but no pointer/dataflow link from PI41's slot+0x2C output to either action path is proven.
- Run 46371808480 is the next exact-body batch: it adds `0x1847D3650` and `0x1847D6F60`, and scans their direct callers. Continue tracing the buffer consumers, not just equal numeric code 0x29 values.


## 2026-11-30 PI41 buffer consumers identified

- Run 46371808480 success; Artifact 15354394125; 15/15 exact `.pdata` bodies decompiled.
- `0x1847D3650` calls `0x1847DD490` to build the 0x488 buffer, then immediately calls `0x184993340(lVar23, auStack_7CC)` with that same buffer. Prioritize `0x184993340` as the direct post-builder consumer.
- `0x1847D6F60` calls the same builder, then `0x1847E2780`, copies side blocks to persistent `lVar29+0x8C0/+0xB04`, and calls `0x1847DDD40`/other state update helpers. Treat as a separate cache/update branch until proven behavioral.
- The two builder callers have higher-level callers `0x180053380`, `0x18007EB10`, `0x1800945C0`, `0x1842D3910`, `0x1847C58C0`.
- Run 46372370980 adds `0x184993340`, `0x1847E2780`, `0x1847DDD40`, `0x1847D9AA0`, `0x1847D82E0`, `0x1847D85E0` as exact-body seeds. Next: inspect slot+0x2C reads in `0x184993340` and determine whether code 0x29 reaches an action candidate/handler.


## 2026-11-30 PI41 cache-copy boundary and next orchestration seeds

- Run 46372370980 success; Artifact 15354683324; all 21 `.pdata` seeds passed exact body-size validation.
- `0x184993340` is a cache/persistence copier: copies the 0x488 PI41 buffer from `param_2+0x2D0` into `param_1+0x438`, `+0x8C0`, `+0xB04`; no slot+0x2C behavior read. `0x1847E2780` is a reset/initializer. Do not call these action consumers.
- `0x1847D6F60` also resets and persists two side blocks, then calls `0x1847DDD40`; no direct PI41 slot read confirmed in that function.
- Next Run 46372905890 adds `0x1847C58C0` (caller/orchestrator of both `0x1847D3650` and `0x1847D6F60`) and `0x1847D0E10` (caller of `0x1847DDD40`) to trace upstream/downstream consumers. PI41 still stops at a confirmed internal-code write plus cache copies; actual action path remains open.


## 2026-11-30 PI41 persistent-state lineage and next consumers

- Run 46372905890 success; Artifact 15354594628; 23/23 exact `.pdata` functions.
- `0x1847D3650` and `0x1847D6F60` both use the persistent state object `*(MATCH_CONTEXT+0x15580)`. `0x184993340` copies the PI41 buffer into object offsets `+0x438`, `+0x8C0`, `+0xB04`; these are cache writes, not action reads.
- `0x1847C58C0` orchestrates calls to `0x1847D3650`, `0x1847D6F60`, and `0x1847D0E10`. It also calls `0x1847C82C0`, `0x1847C8120`, `0x1847D6D10`, `0x1847C8EB0`, `0x1847CBE50`, `0x1847C9600`; none yet classified for PI41 slot consumption.
- Run 46373433207 adds those six state/update callees as exact-body seeds and caller targets. Next: inspect for reads of persistent object `+0x438/+0x8C0/+0xB04`, especially slot `+0x2C`, and follow code 0x29 to an action/candidate consumer.


## 2026-11-30 PI41 persistent-state reader audit checkpoint

- Run [46373433207](https://github.com/eslaulau/FM27-Exporter/actions/runs/46373433207) success; Artifact `15355353083`; 29/29 requested `.pdata` ranges resolved, 29 Ghidra decompilations succeeded, 0 failed, exact body sizes matched.
- Inspected the six orchestration/state callees added in this batch: `0x1847C82C0`, `0x1847C8120`, `0x1847C8EB0`, `0x1847CBE50`, `0x1847C9600`, `0x1847D6D10` (plus `0x1847D0E10`). They do not establish a read of the PI41 side-buffer slot `+0x2C` or pointer lineage from persistent state object `*(MATCH_CONTEXT+0x15580)`; treat them as timeline/spatial/event/state orchestration, not PI41 behavior consumers.
- Detailed disposition: [PI41 PersistentStateConsumerBoundary Run46373433207](../reverse-engineering/FM27_27.1.1_PI41_PersistentStateConsumerBoundary_Run46373433207_20261130.md).
- Precision improvement: scanner `scan_native_field_offset_refs.py` now supports repeatable `--exclude-base`; commit `215f118081d55f09d7c24c3ac1bbd84c7c3d8486`. This removes RBP/RSP stack-relative false positives from focused field scans.
- New workflow `.github/workflows/fm27-pi41-state-readers.yml` committed as `da68b00174c5d24872ece658ea0e0c6ed71d232b`. It scans only persistent-state offsets `+0x438/+0x8C0/+0xB04`, keeps READ/READ+WRITE refs whose memory base is not RBP/RSP, then requires exact `.pdata` bodies before Ghidra decompilation. Await its artifact; displacement hits alone are not semantic readers.
- PI41 remains open only for this precise persistent-state reader check. No live action, match event, formal goal/score or win/loss effect is claimed. No single-variable test; no FMF changes.


## 2026-11-30 PI41 exact code-byte reader scan correction

- Rechecked the PI41 buffer geometry against the actual builder/copy decompilations: each player slot is `0x34` bytes and the PI-derived code is at slot `+0x2C`. Scanning only enclosing state block starts `+0x8C0/+0xB04` was too coarse to prove code-byte reads.
- Correct object-relative code-byte offsets are `+0x464`, `+0x6A8`, `+0x8EC`, and `+0xB30` (combined `+0x438` block's two sides plus the two separately persisted side blocks).
- Updated `.github/workflows/fm27-pi41-state-readers.yml` to scan these four exact displacements, exclude RBP/RSP stack operands, include all candidate reader functions up to a 120-seed safety limit, and require exact `.pdata` ranges/full-body Ghidra validation. Workflow path alignment was corrected in follow-up commit.
- Relevant commits: scanner stack-base exclusion `215f118081d55f09d7c24c3ac1bbd84c7c3d8486`; exact code-slot scan `a59591724580eccb5a94b01f15a6cde1bf9416dc`; workflow path alignment `5c78fbf18da4a7ad65d45906775247331cf0250f`; report correction `4805603610e74a2d1763a7ec9bf9f0f6f84ab2a0`.
- The new workflow is expected to run from the workflow-file pushes; artifact is not yet verified. Do not call a displacement hit a semantic reader until the base pointer is proven to derive from the same persistent object and the same side/player slot.
- Prior PI41 action trace Artifact `15355353083` was downloaded and its exact `.pdata` summary rechecked: 29/29 exact entries, 29 bounded Ghidra bodies, zero decompile failures. No actual action/goal/score effect is established.


## 2026-11-30 state-pointer reader scan and parallel vector research

- Side-block offset scan `+0x8C0/+0xB04` (non-stack) found 54 candidates; exact-body review shows offset collisions with unrelated structures. No new PI41 behavior reader confirmed.
- Code-slot offset scan `+0x464/+0x6A8/+0x8EC/+0xB30` found 159 candidates and hit the bounded pass limit; do not use as semantic evidence.
- Run 46375389870 scans the exact `MATCH_CONTEXT+0x15580` pointer field, found 19 non-stack reader functions / 31 references, and is now in Ghidra step 6. Inspect these for the same persistent state object and slot+0x2C reads.
- Parallel movement-vector/parent workflows Runs 46374038894/46374038876/46374038721 completed (Artifacts 15356240925/15356325603/15355866811). Their vector candidates are supporting context only. The apparent bit41 mask in 0x1847AD440 was a substring false positive (larger bit49 mask); not PI41 evidence.
- Parent trace confirms 0x1847C5350 → 0x1847C58C0; still no PI41 code-slot behavior consumer.


## 2026-11-30 latest native-engine checkpoint (supersedes earlier PI41 pending wording)

### PI41 disposition corrected from completed artifact

- Run `46375389870` completed successfully. The exact `MATCH_CONTEXT+0x15580` scan has 31 references and 12 actual reader functions; 20 total seeds resolved to exact .pdata ranges and decompiled 20/20.
- The earlier status line saying “19 non-stack reader functions” was an intermediate candidate count, not the verified final reader count. Use 12 readers from the final Artifact `15356287329`.
- No inspected function reads PI41 slot byte `+0x2C` as behavior input. `0x184959400` enumerates side/slot addresses for candidate identity/tie-break handling; `0x1848C7810` reads spatial scalars; `0x18492A2B0` is a separate role-conditioned position-candidate path.
- Stop broad PI41 scans unless a new data-flow lead appears. No action dispatch, actual movement, formal event, goal, score, or result effect has been proven for PI41.

### Role-conditioned position candidates and spatial output

- Run `46376310628`: 40/40 exact .pdata ranges and 40/40 Ghidra decompilations.
- `0x180BC560` (actual VA `0x1800BC560`) calls `0x18492A2B0` twice and copies successful candidate XY into caller-provided output. `0x18492A2B0` branches on IP role IDs: `0x21=FreeRole`, `0x0F=CentreForward`, selecting distinct spatial coefficients. This is a candidate output, not a movement commit.
- Run `46377176506`: 38/38 exact .pdata ranges and 38/38 decompilations.
- `0x1800A9E10` is a spatial descriptor builder (candidate/reference XY, side data, boundary, distance, direction sector), not a player-position writer.
- `0x1848B68D0` calls `0x1800CBBF0`, `0x1800A9E10`, `0x1800AA080`, and `0x1800CBED0`. The `0x1800CBBF0` branch uses `0x184959400` to generate a candidate coordinate, then builds a descriptor with `0x1800A9E10`.
- `0x1800AFA30` is an upstream spatial-target coordinator: calls `0x1848B68D0`, conditionally calls `0x1800B73D0` and `0x1801302F0`, and finally writes four floats to caller-provided `param_6[0..3]`. The receiving caller and actual movement/action commit are still unproven.
- Run `46377861799` / workflow `.github/workflows/fm27-spatial-target-output-commit-trace.yml` is the current next trace. It targets `0x1800B73D0`, `0x1801302F0`, `0x1800AA080`, `0x1800CBED0`, `0x1800AFA30` and related callers.

Detailed evidence:
- [PI41 persistent-state boundary](../reverse-engineering/FM27_27.1.1_PI41_PersistentStateConsumerBoundary_Run46373433207_20261130.md)
- [Position candidate output parents](../reverse-engineering/FM27_27.1.1_PositionCandidateOutputParents_Run46376310628_20261130.md)
- [Position candidate descriptor/commit trace](../reverse-engineering/FM27_27.1.1_PositionCandidateCommitTrace_Run46377176506_20261130.md)

Current classification: native role/phase inputs → spatial candidate → descriptor → target output. The final player movement/action commit, formal goal/score writer, and match-result effect are not yet closed. No FMF changes and no match tests.


## 2026-11-30 native engine checkpoint — structured per-player behavior output

Verified Run `46377861799`: 42/42 exact .pdata ranges and 42/42 Ghidra decompilations, Artifact `15358035337` (SHA-256 `725e82c9d9a031cca8926d0078ab016ab85b36eae51b55aeefde600dfdb28c66`).

Confirmed chain:
`0x184856010 → 0x18485B2B0 → 0x1800AFA30).

The dispatcher `0x18485B2B0` branches on `param_5[6]`; in selector cases `0x0E/0x0F), it can invoke `0x1800AFA30`, which writes four spatial target floats into its caller-owned structured output record `param_6[0..3]). The dispatcher then calls `0x18485CE60` and `0x18485F3A0` as dedicated postprocessors. Parent `0x184856010` continues into `0x18485A2A0` and per-player state updates. This is a stronger behavior-output link than candidate generation alone, but the final action executor/movement writer and formal event/score chain remain unproven.

Helper classification:
- `0x1800B73D0`: context/player association synchronization.
- `0x1800AA080`: trajectory/path sampling.
- `0x1800CBED0`: smoothed target coordinate + validity marker.
- `0x1801302F0`: alternative direction/range target coordinate + state flags.
None directly writes current player XY.

Current trace: Run `46382496390`, workflow `.github/workflows/fm27-action-record-output-consumer-trace.yml`, examining `0x18485BFE0/0x18485CE60/0x18485F3A0`, parent callers, and record consumers. Inspect artifact before claiming action execution.

Detailed report: [Spatial target to action record](../reverse-engineering/FM27_27.1.1_SpatialTargetToActionRecord_Run46377861799_20261130.md).

No FMF edits; no single-variable match tests; no formal goal, score, or win/loss causality claim.


## 2026-11-30 follow-up — behavior output postprocessors and primary named-role path

Run `46382496390` completed successfully; Artifact `15358074992`, SHA-256 `6847744872bbc362b1d9441449681e37f6fec002408c77d8a6368555898405f4`; 22/22 exact .pdata bodies decompiled.
- `0x184856010 → 0x18485B2B0` at `0x184856501); other direct dispatcher callers: `0x184865900`, `0x18487BFE0`, `0x18487F990`, `0x1849812D0).
- Dispatcher postprocessors: `0x18485CE60` (in-place coordinate record adjustment) and `0x18485F3A0` (further coordinate/phase checks; calls `0x184861990` and `0x18485A2A0`). The shared `0x18485A2A0` is next downstream boundary. No direct write to MATCH_PLAYER current XY `+0x140/+0x144` is established.
- Supporting report: [Spatial target to action record](../reverse-engineering/FM27_27.1.1_SpatialTargetToActionRecord_Run46377861799_20261130.md).

### Primary priority is now the same-record role-score lifecycle

Existing static evidence: `MATCH_PLAYER+0x22D8` IP role ID 9 (Winger) → `0x184748AD0(category=4)` role-dependent factor → `0x18473C7C0` multiplies factor into candidate `+0x9C) and applies acceptance → `0x18473A8E0` appends 0xD0-byte record to `context+0x540) → `0x180007760` calls final scorer/selector `0x18474D290` and dispatches selected record.

Unresolved: whether final scorer preserves, recomputes, or overwrites the role-adjusted score on the same candidate object. New workflow `.github/workflows/fm27-role-candidate-same-record-lifecycle.yml`, Run `46383213087`, is active. Verify exact candidate pointer and `+0x9C/+0xB4` field lineage across gate, append, scorer and selected record.

Do not let the auxiliary spatial-output branch displace this named tactical-input route. PI41 stays paused; no FMF edits; no single-variable match tests; no formal goal/score/result claims.


## 2026-11-30 parallel downstream handoff trace

New workflow `.github/workflows/fm27-behavior-output-downstream-handoff.yml`, Run `46383613801`, traces `0x18485A2A0`, `0x184861990`, both behavior-record postprocessors, their owners, and the established MATCH_PLAYER sample writer `0x1847CD7D0` / sample prep `0x1847D3650` plus current-position application candidate `0x182AFB290`. This is an auxiliary branch to determine whether the structured behavior output reaches movement state. Artifact pending; no semantics assigned until exact-body decompilation.

Primary priority remains Run `46383213087`: same-record lifecycle of named IP role ID 9 → category-4 factor → candidate score `+0x9C` → shared append → final scorer/selector. Confirm pointer identity and whether the final scorer preserves or overwrites the role-adjusted score.



## 2026-11-30 role-score lifecycle correction and next acceptance test

Run `46383213087` (Artifact `15359852056`, SHA-256 `869fa34f0ef939c3b92d28f38fb1f6bd825d84e01d4153aa74dc8d265c2bbafe`) decompiled 28/28 exact .pdata functions.

Correction: `0x18473A8E0`'s producer-owned candidate buffer `param_6` is not passed to `0x18473C7C0`. The gate uses a separate scratch record `pfVar50`; category-4 factor `0x184748AD0) reads IP role ID 9 and adjusts scratch `+0x9C), potentially copying it to action-context `+0x470). Producer later appends its separate `param_6` record to shared array `context+0x540) if gate returns true. In this category-4 branch, the gate's return boolean is derived from scratch attribute `+0xB9 < 'd'`, not the role-adjusted score; the role factor is not proven to control append.

Final scorer `0x18474D290` re-computes shared-array `+0x9C); its generic categories are 1/3/2/5/6, not 4, so the Winger-specific category-4 branch is not applied to the shared-array records. Selector `0x180007760` copies the selected array record over `context+0x470). Do not claim role ID 9 changes final candidate score or selected action.

New bounded workflow `.github/workflows/fm27-role-gate-active-record-readers.yml`, Run `46384519095`, scans non-stack reads of `+0x470` and exact-body decompiles relevant readers. Determine whether the role-adjusted scratch/active record is consumed before selector overwrite. If not, park this route and switch to another named PI/TI/role input directly linked to an action handler.

Detailed correction: [Role gate vs shared-array score](../reverse-engineering/FM27_27.1.1_RoleCandidateGateVsSharedArrayScore_Run46383213087_20261130.md).



## 2026-11-30 behavior-record normalization and executor candidate

Run `46383613801` (Artifact `15358914742`, SHA-256 `c6da8684939d72fcad9c9b18583b0d5a7bef480a312253d1b4a6215f0fadf2a3`) decompiled 28/28 exact .pdata functions.
- `0x18485A2A0` mutates the same 0xD0 behavior record passed through `0x184856010`, adjusting target coordinates/flags and sometimes setting action byte `+0xB4 = 0x58). The same record is checked by the parent after normalization.
- `0x182AFB290` is a proven current-XY sample application routine (`+0x150/+0x154 → +0x140/+0x144)), but only direct callers `0x1842D3910/0x1842D58E0) are found; no link from the behavior record to it.
- Separate wrapper `0x18002DA40` builds a 0xD0 action record via `0x18002DCE0` / `0x184731980`, then passes it to `0x1800A32E0` and updates record metadata. `0x1800A32E0` is not yet decompiled; do not label it executor until verified.
- New workflow `.github/workflows/fm27-action-record-execution-writer-trace.yml`, Run `46385352726`, traces this boundary plus current-position/sample writers.

Detailed report: [Behavior record normalizer and executor boundary](../reverse-engineering/FM27_27.1.1_BehaviorRecordToActionNormalizerAndExecutorBoundary_Run46383613801_20261130.md).



## 2026-11-30 central action-record processor and branch trace

Run `46385352726` (Artifact `15360497586`, SHA-256 `9de0cbb2f654276dd10d97e480a0a24a49469e386a2eb61f1978a58405519112`) decompiled 37/37 exact .pdata bodies.
- `0x1800A32E0` is a central 0xD0 action-record processor switching on `+0xB4), reading current player position and match context, mutating action-record target coordinates/flags/status; no direct current-XY write.
- Direct callers include `0x18002DA40`, `0x180052E80`, `0x180096E00`, `0x1842D7AC0/7C90/7DD0/7F00`, `0x18483A490`, `0x184850710`, `0x184C0DB30`.
- New action branch workflow Run `46386161687` traces `0x1842D8BF0`, `0x1842D80A0`, `0x184782B90`, `0x1847F2FA0`, `0x18482FD50`, `0x184746E70), and related callees/callers.

## 2026-11-30 role active-record reader scan refinement

Initial +0x470 scan Run `46384519095`: 434 candidate functions, 671 confirmed operands, 186 READ-bearing functions; 75 exact bodies decompiled. Global top-frequency sample was dominated by unrelated vtable/object offsets and is inconclusive.

Focused workflow Run `46386383058` selects all READ-bearing functions in the native `0x184000000..0x184FFFFFF` range plus relevant low-address action handlers. Await its artifact before deciding whether the role-adjusted scratch record at context `+0x470) is consumed before selector overwrite.



## 2026-11-30 saved checkpoint — native action-family branch

- Role active-record reader audit Run `46386383058`, Artifact `15361530925`: 434 functions/671 +0x470 operands scanned; 44/44 focused exact-body functions resolved/decompiled. No same-pointer consumer of role-gate action-context `+0x470` was established. `0x1847D82E0`, `0x1847DD490`, `0x184769EB0` are unrelated vector/scratch/spatial uses. Park category-4 Winger scratch route; do not claim global absence of readers.
- Action branch trace Run `46386731315`, Artifact `15361127353`: 24/24 exact-body functions decompiled. `0x1842D8BF0` and `0x1842D80A0` are action-family wrappers sharing spatial/candidate helpers `0x184782B90`, `0x18482FD50`, `0x1847BA760`, `0x1847F2FA0`, `0x184746E70`, `0x183592B70`, `0x18489DC80`. Formal event/goal/score commit remains unproven.
- Run `46386161687` failed at the 110-seed guard (278 seeds); corrected workflow in commit `c5daa853b4061ae27826d725a35a5513964b21a4` caps parent seeds at 70. Repeat Run `46389303891` was queued at checkpoint time.
- Full report: [Action dispatcher branches + role active-record audit](../reverse-engineering/FM27_27.1.1_ActionDispatcherBranchesAndRoleActiveRecordAudit_20261130.md).
- Resume from `0x1842D8BF0/0x1842D80A0`; trace persistent event/action queue and a proven player sample/current-position writer. No FMF changes or match tests.


Workflow maintenance follow-up: corrected bounded action-branch workflow Run `46389303891` completed successfully (Artifact `15362730637`; 24/24 exact `.pdata`, 24/24 Ghidra, zero unresolved). The 278-seed overflow is resolved; this adds pipeline confidence, not new engine semantics.


## 2026-11-30 当前接续状态（覆盖旧的待办描述）

- 动作wrapper `0x1842D8BF0/0x1842D80A0` 的24函数精确复验已完成；它们处理 `0x27/0x28` 的目标/轨迹计算，但未证明具名战术输入、正式事件或当前坐标写回。该泛化分支停放。
- 当前具名参数主线：IP进攻职责 `0x5F` vs 支援职责 `0x5E`。`0x1848B68D0` 中存在职责分化的空间候选缩放；`0x184856010` 直接调用该函数，并通过 `0x18485B2B0 → 0x1800AFA30` 生成结构化行为目标。行为记录经 `0x18485CE60/0x18485F3A0` 后处理，再由同一父级送入 `0x18485A2A0` 原地规范化。
- 已确认范围仅为“职责输入 → 空间候选/目标 → 0xD0行为记录 → 后处理/规范化”。尚未确认目标进入真实移动样本、实际球员/球动作执行、正式比赛事件或比分。
- 下一步：追踪同一0xD0记录在 `0x18485A2A0` 之后的读取/分派；对照 `0x182AFB290`（当前XY样本应用）和 `0x1847CD7D0`（样本写入）时，必须证明对象指针连续，不能凭偏移相同拼接。若此参数没有直接动作消费者，按准入规则停止并切换其他具名TI/PI/角色参数。
- 详细报告：[Action wrapper audit + Attack Duty behavior path](../reverse-engineering/FM27_27.1.1_ActionWrapperAudit_AttackDutyBehaviorPath_20261130.md)。


### Attack Duty路径的最新边界补充
`0x184856010` 在 `0x18485A2A0` 之后确实读取同一0xD0记录的 `+0xB4`：码 `0x53/0x55/0xBA/0xB4` 更新玩家关联列表（对象 `+0x1FC8`、玩家反向指针 `+0x20D0`）；码 `0xAA..0xAF`（排除 `0xAB`）进入父级计数缓冲区 `+0xF00`，追加本地类型 `0x0F` 的event-like条目。现阶段分类为关联/通知队列，不是实际动作或正式比赛事件。下一步需追这些条目的真正消费者，并证明目标坐标是否传入动作执行器。


### Match-context event-like缓冲区所有者已进一步确定
`0x184856010` 中的 `lStack_108` 实际是第三参数 `param_3` 的别名，不是栈变量。调用者 `0x184850710` 在 `0x184851333` 将 `context+0x12F40` 作为该参数传入。因此该路径下条目数组位于match context `+0x12F40`，计数位于 `+0x13E40`；符合条件的 `0xAA..0xAF`（除`0xAB`）记录会追加0x14字节本地类型`0x0F`条目（最多`0xC0`条）。它是上下文持有的event-like数组，但真实消费者及其正式比赛语义尚未确定。下一步需扫描`+0x12F40/+0x13E40`消费者并建立同一上下文指针链。


### 行为队列/关联生命周期审计（Run 46392299931）
已确认`0x184850710 → 0x184856010`传入`context+0x12F40`；数组count在`+0x13E40`，stride`0x14`，容量`0xC0`。Attack Duty路径追加type`0x0F`；其他producer也向相同布局追加多种类型。`+0xF00`读取常是count-before-append，不是队列消费。
`+0x1FC8/+0x21D8/+0x20D0`已由`0x184856010`添加、`0x18483B820`移除闭合为球员关联列表。当前没有type`0x0F`消费者或动作执行证据。报告：[Behavior queue producer and association lifecycle](../reverse-engineering/FM27_27.1.1_BehaviorQueueProducerAndAssociationLifecycle_Run46392299931_20261130.md)。


### 共享队列与位置写回的同tick编排链（Run 46393118326）
`0x1842D3910`把`context+0x12F40`作为同一队列指针，同时传给Attack Duty行为链`0x1842D7AC0 → 0x184856010`和位置样本应用链`0x1842D58E0 → 0x182AFB290`。后者确实把球员样本`+0x150..+0x15F`写入当前位置`+0x140..+0x14F`，并追加type`0x56`记录；前者可追加type`0x0F`。这是同一tick owner的共享上下文编排，不是type`0x0F`触发位置写回的因果证明。
`0x1842D3910`在`0x1842D4B8E`还调用`0x1800A1AB0`并传入相同队列指针。该函数是当前最高优先级消费者候选，等待Run `46393984464`的精确反编译。
详细报告：[Shared context queue to movement and action orchestrator](../reverse-engineering/FM27_27.1.1_SharedContextQueueToMovementAndActionOrchestrator_Run46393118326_20261130.md)。


### 队列转发helper复核（Run 46394338168）
`0x1800A1AB0`精确反编译确认并非队列遍历器。它对selected-side object的`+0x1BB0`做0xD0快照与门控，然后将同一个`context+0x12F40`指针转发给`0x180195AB0`；本函数没有indexed queue read或type dispatch。相同队列中已确认多个producer写入type`0x1F/0x56/0x29/0x2B/0x55/0x1D`。故当前结构更稳妥地称为typed record/notification-like bounded array，不能称作动作执行队列。后续精确反编译`0x180195AB0`，确认是否存在消费路径。
报告：[Queue forwarding helper and typed-record producer audit](../reverse-engineering/FM27_27.1.1_QueueForwardingHelperAndTypedRecordProducerAudit_Run46394338168_20261130.md)。


### 队列helper边界验证补充
`0x180079B40`经独立workflow检查完整144,876条`.pdata`表后，既非精确入口，也不位于任何已登记runtime-function范围内。按规范停止Ghidra，不猜函数边界、不认定其为消费者。继续追`0x1800A1AB0 → 0x180195AB0`；Run `46395090597`仍在反编译。


### 最新队列指针链（Run 46395090597）
`0x180195AB0`没有直接遍历队列，但在明确context状态门控通过时，将从`0x1800A1AB0`接收的同一队列指针转发给`0x1842DE6D0`。已建立`0x1842D3910 → 0x1800A1AB0 → 0x180195AB0 → 0x1842DE6D0`指针链；尚未证明末端读取队列。下一步只追`0x1842DE6D0`和相邻状态helper。报告：[Queue-forwarded behavior state and next consumer candidate](../reverse-engineering/${report})。


### 队列分支边界已确认，当前切换0xD0行为记录执行链
`0x1842DE6D0/0x1842DE650/0x1842DE5F0`均无法在完整`.pdata`表中解析为入口或包含函数体，未反编译、未猜边界。`0x180195AB0`的队列转发链暂时停在该不可验证目标。当前改追`0x184856010 → 0x18485A2A0`的同一0xD0行为记录后处理，以及`0x1800A32E0/0x1842D8BF0/0x1842D80A0`动作分派。Run `46395899145`进行中。报告：[Queue-forwarded behavior state and next consumer candidate](../reverse-engineering/${report})。


### 重要进展：Attack Duty行为记录已进入中央动作分派器
`0x1842D7AC0`将同一个caller-owned 0xD0记录传入`0x184856010`生成/规范化，随后在`0x1842D7BE5`将同一指针作为第4参数传入`0x1800A32E0`。中央分派器按记录`+0xB4`动作类型选择分支；`0x27/0x28`分支调用`0x1842D8BF0/0x1842D80A0`。这已闭合命名战术行为到原生动作分派边界，但还未证明最终球员/球状态写回或正式比赛事件。报告见Action wrapper audit Section F及Central action-record dispatcher Section 5。


### 原生动作分派边界已确认（Run 46396163794）
9/9精确函数反编译成功。`0x1842D7AC0`将同一个0xD0行为记录指针先传入`0x184856010`生成/规范化，再于`0x1842D7BE5`将同一指针传入`0x1800A32E0`中央动作分派器。分派器按记录`+0xB4`选择动作族，`0x27/0x28`调用`0x1842D8BF0`，`0x25/0x26`调用`0x1842D80A0`。这些handler当前已证实为目标/轨迹计算，不是最终球员位置写回。仍需追踪dispatcher返回后同一player/output pointer到具体状态写入函数。报告：[D0 behavior record to central action dispatcher](../reverse-engineering/${report})。


### 新发现：逐球员行为记录批量聚合候选边界
`0x1842D3910`初始化52个per-player scratch slots（每slot byte stride `0x340`，基址承载0xD0行为记录及其他元数据），逐玩家调用`0x1842D7AC0/0x1842D7DD0`生成记录；随后调用`0x184C27DE0`处理成对scratch，再调用`0x18002D760`处理整组slot。该函数可能是记录聚合/选择边界，但语义和最终写入尚未证明。Run `46396888515`正在精确验证这些helpers并对照`0x1847CD7D0/0x182AFB290`位置写回函数。


### 最新执行候选：`0x18002D530` 的 vtable +0x48 回调
Run `46396888515` 21/21精确反编译。pair helper `0x18002D760/0x184C27DE0/0x18002CF60/0x184991C80`已归类为player state指针解析，不是执行器。更重要的是`0x18484D000 → 0x18002D530`：后者读取action record `+0xB4`，并调用`context+0x153F0`接口对象的vtable `+0x48`；该调用明确接收真实player current-position指针`player+0x140`及action-derived字段。slot实际实现和写回效果待查。Run `46397227545`正在反编译其直接callee。


### 同一球员行为记录进入两个后处理执行候选
`0x1842D3910`把slot base传给`0x1842D7AC0`生成0xD0记录，再将同一slot指针作为`0x18484D000`第6参数。`0x18484D000`将其作为第7参数分别传给大型状态机`0x1847E44C0`和`0x18002D530`。前者读取`+0xB4`并有167个switch case，`0x27/0x28`调用`0x180045730`；后者读取`+0xB4`并通过`context+0x153F0` vtable `+0x48`调用，参数含`player+0x140`。实际位置写回仍未证明。追踪Run `46397833519`和vtable ownership scan Run `46397566868`进行中。


### 动作记录写入球员对象的持久槽位
`0x180045730`在`0x27/0x28`动作分支中将同一0xD0行为记录复制到`player+0x1AE0`。这是球员对象内动作记录槽写入，尚未证明它被何函数消费或转成当前位置/样本。Run `46398262871`追踪该槽位及字段读取者。

### context+0x153F0接口对象归属已定位
`0x184C045E0`分配0x3A0对象并调用`0x184C04B40`构造，存入`context+0x153F0`；`0x184BFECC0`销毁并清零。Run `46398346766`精确反编译构造函数，以解析vtable slot `+0x48`实现。


### 动作记录消费者审计：按对象类型隔离
Run `46398262871`的77个精确函数体显示，`0x1847E44C0`的六处`player+0x1AE0`均是传给`0x184C35210`的0xD0字节复制写入；全局相同偏移的其他命中属于指针字段、序列化字段、bitmask对象或批量对象复制，不能混为动作记录消费者。目前仍没有确认该D0记录的下游执行读取者。

### context接口vtable slot +0x48
构造函数`0x184C04B40`设置vftable `0x184F94038`；slot `+0x48`位于`0x184F94080`，指向thunk `0x1801B0FE0`，该thunk跳转到`0x186773EF0`。`0x18002D530`通过此slot并传入当前坐标指针`param_1+0x140`。目标函数体仍待精确`.pdata`/Ghidra验证；暂不声称它完成坐标写回。

### 已建立：接口动作状态到行为队列的写入链
`0x186773EF0`经vtable slot `+0x48`写入context接口对象active state（+0x230..+0x268）；`0x1847F5280`快照到pending `+0x350..+0x38C`，`0x1847DB200`在tick窗口内提升回active。`0x18014E330`与`0x1801502A0`读取active state并向共享队列`context+0x12F40`追加`0x06/0x04/0x1B`类型记录。队列后续派发与实际移动仍在追踪中。

### 当前未确认
队列记录的消费函数、真实球员动作/位置样本写入、射门/防守结果、正式进球和比分写入。`0x1800A1AB0`已重新归类为player+0x1BB0 action-state同步函数，不是队列消费者。

### 共享队列producer已盘点，消费者仍待确认
Run `46402937244`（71/71 exact bodies）确认`context+0x12F40`为stride `0x14`、capacity `0xC0`的typed queue，producer已写入多种类型（`00/01/02/03/04/06/07/08/0B/0C/15/16/17/1A/1B/1D/1F/20/24/25/30/4C/55/56`等）。多个函数只是count-before-append或队列producer；尚无indexed reader/dispatcher结论。Read-heavy候选由Run `46403669651`追踪。

### 已找到typed queue的indexed consumer
`0x183B31640`按`index*0x14`遍历`context+0x12F40`，按类型分派并解析球员ID，调用`0x184585010/0x184584E80`构造事件记录；`0x184579960`也遍历同一队列并将记录映射到`0x180A...`输出handler。当前定位为match-event/commentary/output pipeline，尚非球员位置执行器。下一步追踪事件记录构造与正式事件/比分写入，同时独立追踪movement trajectory helper链。

### Type 0x56事件链已连接
`0x180159F50`是type `0x56`的实际队列producer；`0x183B31640`按`+0x0C/+0x0D/+0x0E`分支映射到事件子码并调用`0x184585010`。此前把`0x180107910`和`0x1849812D0`归为type56/08 producer的结论已撤销：它们的精确函数体没有直接追加共享队列。

### 位置/轨迹分支现状
Run `46404216438`（25/25 exact bodies）确认`0x1800321F0`和`0x180151200`等函数计算插值/目标向量并更新interface/path子对象；没有在这些函数体中发现对player current position `+0x140..+0x14C`或sample `+0x150..+0x15C`的直接写入。真实位置writer仍未定位。Run `46404696410`正在按player结构marker交叉筛选位置写者。

### 概率门控per-player事件记录
`0x18610A990`会按概率阈值/比赛阶段gate设置flags，并向`param_4+0x540`的0xD0 stride数组追加一条记录，count位于`+0x548`，事件码写入record `+0xB4`。这可能是关键的per-player事件存储，但目前未证明它代表射门、xG或进球，也未找到scoreboard写入。

### Event-list vectors结构已确认
`0x184584E80`最终跳到16-byte元素vector append helper `0x196F6E1A0`；`0x184585010`跳到24-byte元素vector append helper `0x196F87D10`；`0x1845851D0`负责按阈值过滤/压缩两类event vectors。共享queue consumer `0x183B31640`将typed queue entries转换成这两类event-list records，`0x184579960`再做输出码映射。仍不是正式scoreboard writer。

### 位置候选复核结果
`0x18004F0F0`、`0x18007B6E0`、`0x18004AB70`、`0x184915090`均未证实为当前位置/样本写入者：分别属于事件队列producer、辅助对象清理/previous-position snapshot、读取位置的事件producer、以及几何/历史状态检查。当前唯一确认的current position materializer仍是`0x182AFB290`。

### 球员事件数组：多生产者已确认，消费者仍待定位
`+0x540` data pointer、`+0x548` count、`+0x54C` capacity、0xD0 stride的事件数组至少由`0x1800085B0`、`0x184769EB0`、`0x18610A990`三个函数写入。`0x1800085B0`有分支直接生成event code `0x29`，另有分支复制完整record；`0x184769EB0`复制候选record并维护`+0x470`选中记录；`0x18610A990`走概率分类门控。下游真正读取该数组并转成射门/进球/比分的消费者尚未确认。

### 共享事件数组已定位评分与选择边界
`0x18474D290`是已确认的0xD0事件记录评估/最佳候选选择器：按`+0xB4`事件码分类，基于位置/阶段和多个评分helper更新record `+0x9C`，再比较`+0x78` flags、`+0xB9/+0xBA`字段，返回最佳记录索引。它将多生产者事件数组连接到候选选择，但尚未证明后续触发真实球员动作、正式射门或进球。

### 最佳候选记录复制链的指针连续性已证明
`0x18474DE70`调用`0x18474D290`时将`R13`作为事件数组owner传入；选择器返回索引后，wrapper用同一`R13+0x540+index*0xD0`复制完整记录。指针连续性已确认。当前限制是`0x184731980`四个已知调用点均把wrapper第八参数设为0，因此不会触发selector/copy分支；真正启用该分支的间接/注册表调用者仍待定位。


### 间接调用追踪纠偏
此前Ghidra DATA references `0x1982E289C/0x1982E2914/0x1982E2920/0x19830D370`已确认是`.pdata` runtime-function entries，不是注册表/函数指针槽。当前没有静态证据证明`0x18474DE70`非空输出分支的独立调用者；已启动非执行数据区absolute VA/RVA、slot-relative pointer及RIP-indirect call扫描。

## 2026-11-30 增量：共享事件数组 selector 的真实 caller 尚待核验

- Run [46413125911](https://github.com/eslaulau/FM27-Exporter/actions/runs/46413125911)，Artifact `15375123566`：静态函数指针槽为 0；发现 `0x18007D3B0` 在 `0x18007D81C` 直接调用 `0x18474DE70`。既有 `0x184731980` 四个调用点 arg8=0，不会走 selector/copy。
- 新 caller 的 arg8 和复制记录后续动作去向未证明。详见 [SharedPlayerEventArrayCallerBoundary](../reverse-engineering/FM27_27.1.1_SharedPlayerEventArrayCallerBoundary_Run46413125911_20261130.md)。
- 已修正 caller workflow：把 `0x18474DE70` 加入 semantic direct-call targets，使其直接 caller 被加入 exact `.pdata` 和 Ghidra seeds。等待自动触发的定向复核结果；不得把发现调用点写成已启用 selector。


## 2026-11-30 20:15 +0800 — 章程复核与 selector caller 取证缺口修复

- 重新核对 `PROJECT_CHARTER.md`、`AI_CONTEXT.md`、`PROJECT_STATUS.md`、`PROJECT_ROADMAP.md`、`EVIDENCE_STANDARDS.md`、`EXPERIMENT_STANDARDS.md`。最高准入边界不变：必须绑定具名阵型/TI/PI/角色/职责，并明确补齐“参数→原生计算→对应行为/事件→正式赛果”的哪一环；不合格分支停止并自动切换。
- 复核 Run `46414344437` / Artifact `15374524878`：作业成功，25/25 requested seeds 精确解析并反编译，但 `seeds.txt` 不含新 caller `0x18007D3B0`。虽然 `native-function-dispatch-refs.tsv` 确认 `0x18007D81C` 调用 `0x18474DE70`，该 caller 的函数体未进入 exact Ghidra 批次。因此 wrapper arg8 仍未知；不得把成功状态写成验证完成。
- 修复 `.github/workflows/fm27-shared-player-event-array-callers.yml`：在 exact seed 生成阶段读取 Capstone pointer scan 的 `native-function-dispatch-refs.tsv`，将 selector/wrapper `0x18474D290/0x18474DE70` 的 `function_va` owner 纳入 exact `.pdata`/Ghidra seeds。Workflow fix commit：`9de41f14fa12fd2ec9810b98d86b166d45c5c2de`。
- 新 Run `46415605234` 已由该 commit 自动触发；当前状态 in_progress，尚无 artifact。唯一验收点：必须在 exact ranges 与 bounded decompilation 中看到 `0x18007D3B0`，检查 callsite `0x18007D81C` 的 outgoing stack arg8。若 arg8=0，或复制记录不进入具体动作消费者，立即关闭该通用 selector 分支。
- 具名主线恢复依据：IP Attack Duty compact ID `0x5F` 对照 Support Duty `0x5E`。已有证据闭合职责敏感空间候选计算、0xD0行为记录生成/规范化及同一记录进入 `0x1800A32E0` 中央动作分派器；尚无最终动作、正式比赛事件、进球/失球或比分因果证据。selector 收尾后回到该参数路径，逐一验证对应 action-specific 消费者，不扩展无参数归属的通用系统。
- 已同步修订 `AI_CONTEXT.md`，将旧 PI31 接续说明标为历史保存点，并写入当前恢复顺序，避免唯一上下文与较新的状态/交接文档冲突。
- 无 FMF/fm-ta 修改；无单变量比赛测试；无正式赛果结论。

## 2026-11-30 20:30 +0800 — selector caller 工作流错误定位与修复

- Run 46415605234 failure，Artifact 15376124700，SHA-256 23e44ab006dc489bc390e9156f4f3abb104c8a367bbcf6cea6f7e0cdd988cb46。失败发生在 caller-resolution Python 脚本：TSV delimiter 被写成两个字符 \\t，Python 报 delimiter 长度必须为 1；exact .pdata 与 Ghidra 步骤因此被跳过。
- 同批脚本的 CALL opcode 查找也使用了错误转义 b"\\xE8"，实际搜索的是字面字符而非 E8。artifact 的 Capstone TSV 仍记录 0x18007D81C → 0x18474DE70、owner 0x18007D3B0，但直接调用xref输出为空。
- 修复 commit 4b14f11c92b44d75024223117bae180c0411586f：改为 bytes.fromhex("E8")、真实 tab delimiter 和正确的换行参数。
- 防回归 commit 52cbcd2da37e89db049961220ceab58c543ca4bb：添加硬断言，要求已知 owner 0x18007D3B0 必须进入 exact seeds；缺失即失败，不允许产出误导性成功结果。
- 最新修复已推送并触发同一工作流新运行；新 run ID 尚待读取。arg8 仍未知，selector 是否执行仍未定论。
- 继续顺序：先验收新 run 的 exact .pdata + Ghidra body 和 callsite 0x18007D81C outgoing arg8；仅在 arg8 非零时追复制记录。该分支结束后返回 Attack Duty 0x5F/Support Duty 0x5E 的 action-specific 消费者。无 FMF/fm-ta 修改，无比赛测试，无赛果结论。

## 2026-11-30 20:45 +0800 — Attack Duty 行为记录进入 action-code 0x58 专用分支

- 新增报告：[Attack Duty action-code 0x58 consumer trace](../reverse-engineering/FM27_27.1.1_AttackDutyActionCode58ConsumerTrace_20261130.md)。本轮复用 Run 46382496390 / 46383613801 / 46396163794 / 46397833519 / 46386731315 的 exact-body artifacts，无重复宽扫描。
- 0x18485B2B0 exact body 初始化 0xD0 行为记录 +0xB4/+0xB5=0x58/0x58；空间分支 param_5[6]=0x0E/0x0F 可调用 0x1800AFA30，后者通过具名职责消费者 0x1848B68D0 生成目标。0x5F AttackDuty 与 0x5E SupportDuty 选择不同候选缩放路径。
- 同一记录通过 0x184856010/0x18485A2A0，之后由 0x1842D7AC0 传给 0x1800A32E0。central dispatcher case 0x58 调用 0x184996400 进行位置/方向/时间 predicate；返回 false 时把 +0xB4 改为 0x01，返回 true 时更新记录 flags。该 helper 是门控，不是执行器。
- per-player slot 的同一记录也进入 0x1847E44C0；其 case 0x58 做时间索引轨迹、目标方向和球员相对位置计算，并在条件路径调用 0x184707560 / 0x1801B66D0。两者尚未 exact-body 复核，实际状态提交未知。
- 定向 workflow [Run 46416862252](https://github.com/eslaulau/FM27-Exporter/actions/runs/46416862252) 已触发，当前 in_progress；新增上述两个 handler 及其直接 caller 的 exact-body seeds。验收重点是两者是否写 live player/ball state 或正式事件；若仅轨迹/历史状态则停止该子分支。
- 未确认 action-code 0x58 的 UI 语义；未确认实际动作完成、正式比赛事件、进球/失球、比分或赛果影响。无 FMF/fm-ta 修改，无比赛测试。

## 2026-11-30 21:00 +0800 — selector caller 取证完成并按章程关闭

- Run [46416295816](https://github.com/eslaulau/FM27-Exporter/actions/runs/46416295816) Artifact 15376652692，SHA-256 32548dc8514f80d2408371a193eab136fd46e6178564c58cb7736a83adbf3c03；28/28 exact .pdata、28/28 Ghidra bodies。已知 caller 0x18007D3B0 range 为 [0x18007D3B0,0x18007D8EB)，1339 bytes。
- callsite 0x18007D81C → 0x18474DE70 的第 8 参数精确为 RBP；调用后 caller 立即访问 RBP+0x78 与 RBP+0x9C。wrapper 的 param_8 非零时调用 0x18474D290 并复制 0xD0 记录到 param_8。因此 arg8 不是零常量，先前工作流缺口已补齐。
- 但未发现 0x18007D3B0 / 0x184731980 与 Attack Duty 0x5F 具名链之间的直接调用或同记录指针连续性。按项目章程，关闭 selector 分支，不再追泛化候选数组或队列。详见 [selector caller closure report](../reverse-engineering/FM27_27.1.1_SharedEventArraySelectorCaller_Closure_20261130.md)。
- delimiter、CALL opcode 和 exact-seed guard 修复经 28/28 artifact 端到端验证。
- 当前唯一活动定向逆向任务为 Run [46416862252](https://github.com/eslaulau/FM27-Exporter/actions/runs/46416862252)：追 Attack Duty action-code 0x58 的 0x184707560 / 0x1801B66D0。

## 2026-11-30 21:15 +0800 — action-code 0x58 第一批 leaf handler 分类

- Run [46416862252](https://github.com/eslaulau/FM27-Exporter/actions/runs/46416862252) 成功，Artifact 15377282094，SHA-256 a1d443c20a3396b46f284962ffa008feb36c319cbfc0c3915b4b325f11a0478b；26/26 exact .pdata、26/26 Ghidra bodies。
- 0x184707560 [0x184707560,0x184707685) / 293 bytes：引用计数/上下文元数据 wrapper，调用 0x184707690；本体无 live XY、球状态或正式事件写入。
- 0x1801B66D0 [0x1801B66D0,0x1801B6774) / 164 bytes：调用 0x184805260 构造本地描述符，再调用 0x1800CA460；本体无 live XY、正式事件或比分写入。
- direct-callgraph 给出 0x1847E44C0 → 0x184707560（0x1847EFAB6、0x1847F04A5）及 → 0x1801B66D0（0x1847EAAF6、0x1847EFA3F、0x1847F0426）。但 Run 464168 的 exact seed list 漏掉 0x1847E44C0，原因是 TSV split 的 tab 转义错误。
- commit b76168e13ff66012fe6c09b4e389ef6d76ef2934 修复 TSV parser（chr(9)）、增加 0x1847E44C0 exact-seed 断言，并增加 leaf callees 0x184707690 / 0x184805260 / 0x1800CA460。Run [46417727722](https://github.com/eslaulau/FM27-Exporter/actions/runs/46417727722) 正在复跑。
- 下一步检查三个 leaf callee 的 exact body 和写入对象；若仅描述符/轨迹/历史 bookkeeping，则关闭 action-code 0x58 子分支。当前仍无正式比赛事件、进球/比分或胜负结论。

## 2026-11-30 21:20 +0800 — action-code 0x58 workflow guard 修正

- 复核发现 commit b76168e13ff66012fe6c09b4e389ef6d76ef2934 的 guard 使用了未定义变量 selected。commit bb639f5c32c2a5c6086b831daa230609faac4a28 已修为对 seeds 中小写地址集合进行检查。
- Run 46417727722 被后续 push 替代；当前 Run [46417922845](https://github.com/eslaulau/FM27-Exporter/actions/runs/46417922845) pending。验收要求：seeds 包含 0x1847E44C0，exact .pdata/Ghidra 同时覆盖 0x184707690、0x184805260、0x1800CA460。

## 2026-11-30 21:35 +0800 — action-code 0x58 验收并转向位置消费者

- Run [46417922845](https://github.com/eslaulau/FM27-Exporter/actions/runs/46417922845) 成功，Artifact 15376549182，SHA-256 8e5490316868cb558b601579db605cad900e4cb65f5e363343553d74de5ec477；73/73 exact .pdata，0 unresolved。TSV parser 与 required-seed guard 已端到端验证。
- 0x1847E44C0 case 0x58 普通路径 → 0x1847F33C0 [0x1847F33C0,0x1847F5271)，7,857 bytes；更新动作/移动描述符和时间历史（param_1+0x100..0x118 等），不写 live current-position +0x140。
- 条件边界路径：0x1801B66D0 → 0x184805260 / 0x1800CA460；条件历史路径：0x184707560 → 0x184707690 → 轨迹/历史 helpers。没有证明正式事件/比分或最终 XY 提交，停止泛化 helper 追踪。
- 当前定向批次 Run [46419257528](https://github.com/eslaulau/FM27-Exporter/actions/runs/46419257528)：检查 0x18484D000 → 0x18002D530 的记录消费路径、0x18002D0F0、vtable target 0x186773EF0 的 exact bodies 与直接 caller。

## 2026-11-30 21:50 +0800 — 位置命令记录器与 action-result gate 分类

- Run [46419257528](https://github.com/eslaulau/FM27-Exporter/actions/runs/46419257528) 成功，Artifact 15377069449，SHA-256 308faca59f3daf52a0d9bd2f55f781d221f1d17ba9030e047ec9d75cf5406d40；75/75 exact .pdata，0 unresolved。
- 0x18484D000 [0x18484D000,0x18484D316) 将同一 param_6 record 指针传给 0x18002D530（0x18484D0CC）和 0x1847E44C0；局部同指针连续性成立，但其上游 caller 尚未找到。
- 0x18002D530 → 0x18002D0F0；0x18002D0F0 对 match/time 条件做 gate，调用 0x180036E30，按结果/flags 调用 0x1801A2710。待确认是否正式事件提交。
- 0x186773EF0 接收 current-position pointer 后仅复制其数据到 interface object +0x230..+0x23C，并记录 action metadata/time；不写传入的 player XY，归类 pending-command recorder。更新的 +0x14EA0 counters 语义未知。
- 当前 Run [46419917873](https://github.com/eslaulau/FM27-Exporter/actions/runs/46419917873)：exact bodies 0x180036E30 / 0x1801A2710，且补查 0x18484D000 direct callers，验证其 param_6 是否来自具名 Attack Duty 0x5F producer。



## 2026-11-30 — Run 46419917873 精确反编译验收与上游参数追踪

- Run 46419917873 成功，Artifact 15377889939，SHA-256 874846f32b24ed823293248e27ebe991da2b2ad35e60c05859a23080789edc3d；77/77 requested seeds 获得 exact `.pdata` 范围，0 unresolved，Ghidra 精确反编译完成。原生包 SHA-256 仍为 99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6。
- `0x180036E30` range [0x180036E30, 0x1800395F0)，10,176 bytes：遍历候选项、执行条件过滤/概率门控并使用 PRNG 选择/返回候选结果。它属于候选结果选择逻辑；不能认定为正式比赛事件或比分提交器。
- `0x1801A2710` range [0x1801A2710, 0x1801A33CC)，3,260 bytes：读取比赛状态/时间/类型信息，计算并写入上下文分类字段（含 +0x2021、+0x23C6），并调用若干记录/输出辅助函数；当前函数体没有证明进球或比分提交。
- `0x18484D000` 的直接 caller 已定位为 `0x180051820`、`0x1842D3910`、`0x1847F5280`、`0x18481A6A0`。仍须反编译这些 caller 的完整函数体，确认调用点传入的 `param_6` 是否来自 Attack Duty `0x5F` 具名记录生产路径；不能仅凭调用关系认定同指针桥接。
- 下一批 Run 46422466710（commit 4b3b14629e739f0cc7b34dd21bb284aa874c5516）已增加上述四个 caller 及 `0x1801A33D0`、`0x184C34AC0`、`0x1842D2830` 的精确 seeds。当前处于 action-specific callgraph 追踪阶段，未完成前不得宣称成功或启动重复批次。
- 若 caller 参数链不能回溯至 `0x1848B68D0` / `0x18485B2B0` / `0x184856010` 的 Attack Duty `0x5F` 同一记录，则快速关闭 `0x18484D000` 消费者支线，回到 duty-sensitive 直接动作路径；不得扩展通用位置、事件或队列系统。


## 2026-11-30 — 精确种子范围校验修正

- Run 46422466710 的 callgraph 阶段成功，但 exact `.pdata` 阶段按规范拒绝了一个非函数入口 seed：`0x184C34AC0`（84 个请求中 83 个 exact entry，1 个 unresolved）。这不是引擎证据结论，而是种子地址粒度错误；不得通过猜测向前回溯函数边界来伪造 exact range。
- 已从 fixed/required seeds 移除该非入口地址，保留真实 exact seeds `0x1801A33D0`、`0x1842D2830` 及四个 `0x18484D000` direct callers。修正 commit `2ae12e01f23c30b1a332aa94616db72afd7b1b14`。
- 当前唯一活动复跑 Run 46422886964；要求所有 seeds 100% exact `.pdata` 后才进入 Ghidra。失败 Run 46422466710 不作为反编译验收结果。


## 2026-11-30 — Run 46422886964 完成：关闭 0x18484D000 通用消费者支线

- Run 46422886964 success；Artifact 15379663341；Artifact SHA-256 fcac45d426a760a56c2b8b9fb359ee015f75055b39e39be41234b215648f2f18；83/83 exact .pdata，83/83 bounded Ghidra bodies，0 unresolved。Native package SHA-256 99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6。
- 0x18484D000 四个 direct callers 为 0x180051820、0x1842D3910、0x1847F5280、0x18481A6A0。四条调用路径都把球员对象 +0x1BB0 的 0xD0 记录复制到局部记录后传入；0x18484D000 内部再将该局部 param_6 同指针传给 0x18002D530 与 0x1847E44C0，并在条件成立时传给 0x18002DA40。
- 没有 caller 证明该局部记录与 Attack Duty 0x5F / Support Duty 0x5E 经 0x184856010 → 0x18485B2B0 → 0x18485A2A0 传递的 caller-owned behavior record 是同一指针。相同 0xD0 大小和 +0xB4 action byte 不构成同记录证据。按章程关闭 0x18484D000 通用消费者支线，不再扩展 +0x1BB0 caller 集合。
- 0x1801A33D0 为 bounded-vector/range insertion/timeline segment helper；0x1842D2830 为时间索引空间/轨迹计算 helper；二者均未证明正式事件或比分写入。0x180036E30 为候选过滤/PRNG 选择；0x1801A2710 为比赛状态分类/记录输出，不是已确认 goal/score writer。
- 新报告：FM27_27.1.1_ActionDispatcherBranchConsumerBoundary_Run46422886964_20261130.md。
- 回到唯一具名参数主线：IP/OOP Attack Duty compact ID 0x5F vs Support Duty 0x5E。下一批只检查 action-code 0x58 的 0x1847F33C0 在同一 per-player object 写入的 +0x100..+0x118 descriptor fields 的真实 READ consumers；扫描排除 RBP/RSP，并按同一 base register 上至少两个不同字段 READ 收敛候选，再 exact .pdata + Ghidra。该任务补齐“具名职责参数→动作记录→后续动作/移动消费者”链，不进行通用位置/事件扫描。
- 无 FMF/fm-ta 修改，无比赛测试，无正式进球/比分/胜负因果结论。


## 2026-11-30 — 下一批唯一活动任务：action-code 0x58 descriptor reader

- Workflow: .github/workflows/fm27-action58-descriptor-consumers.yml；commit db49bd0d58177422e7a4d229405d94065791a2d9；Run [46425274800](https://github.com/eslaulau/FM27-Exporter/actions/runs/46425274800) queued/in progress。
- 研究参数仍为 IP/OOP Attack Duty compact ID 0x5F vs Support Duty 0x5E；本批补齐 duty-sensitive behavior record 经 action-code 0x58 写入 per-player descriptor 后，是否有真实动作/移动消费者读取这些输出字段。
- 仅扫描 0x1847F33C0 写入的 +0x100/+0x104/+0x108/+0x10C/+0x110/+0x114/+0x118；排除 RBP/RSP，按同一 base register 至少读取两个不同字段筛选 reader；之后 exact .pdata + bounded Ghidra。固定锚点 0x1847E44C0、0x1847F33C0。
- 不启动其它 workflow；等本批 artifact 后只检查同一 MATCH_PLAYER 对象身份和字段读者。若无具名动作消费者，关闭 action-code 0x58 descriptor 子分支，切换下一个已映射战术参数，不扩大通用 movement/event 系统。


## 2026-11-30 — action-code 0x58 字段范围精确化

- 复核既有 Run 46417922845 的 0x1847F33C0 完整函数体：[0x1847F33C0, 0x1847F5271)，7,857 bytes。确认它从 param_3[0..3] 写四个 64-bit 槽到同一 param_1 对象 +0x100、+0x108、+0x110、+0x118；另读取 +0x114（位于 +0x110 槽内）。没有证据表明 +0x104 或 +0x10C 是该函数写出的独立字段。
- 因此撤回上一版 workflow 对 +0x104/+0x10C 的扫描，保留准确字段 +0x100/+0x108/+0x110/+0x114/+0x118。修正 commit 3583d30681d6226dea597e6d425ffd279cd62aea。
- 旧 Run 46425274800 仅代表被 supersede 的较宽字段扫描，不采纳其结果；当前唯一批次 Run 46425621993（pending）按精确字段重新执行。验收仍需 non-stack、同一 base register 多字段 READ、exact .pdata 与完整 Ghidra body。


## 2026-11-30 — action-code 0x58 scan workflow shell fix

- Run 46425621993 failed before scanning because the two descriptor-offset command lines contained a doubled trailing backslash; bash passed a literal backslash argument to argparse. No field-xref or engine evidence was produced.
- Fixed the continuation to one shell backslash per line. Commit 07184709e9ecaa88c2d3db9a20c8f871c2b37057. Verified every workflow continuation line now ends in exactly one backslash.
- Current sole run: 46425820558 (queued). It uses the verified descriptor offsets +0x100/+0x108/+0x110/+0x114/+0x118 only; the canceled 46425274800 and failed 46425621993 are not evidence runs.


## 2026-11-30 — action-code 0x58 reader 筛选收敛（当前活动批次）

- Run [46425820558](https://github.com/eslaulau/FM27-Exporter/actions/runs/46425820558) 已完成字段扫描，但筛选因候选超过 100 主动失败；这不是扫描失败。原生包 SHA-256 校验通过；20,305 个函数完成解码，确认 23,207 条内存引用，字段分布：+0x100 6050、+0x108 8244、+0x110 3403、+0x114 591、+0x118 4919。Artifact 15380512736，SHA-256 1418119653ab123ae2c2a8e6916017a4fb0a417a6bf06d97deab7d68df983585。
- 从完整 xref 按同一非栈 base register 分组后，收敛规则改为必须 READ +0x114 且五个字段中至少四个不同 offset；实际得到 96 个函数（再加两个固定锚点，总种子不超过 100）。+0x114 是写入函数在 +0x110 槽内读取的浮点字段，较普通宽泛双字段条件更贴近本对象的描述符形状。
- 工作流修订 commit 14ec617bc977db6054ed55773010f7abc8d0f1d1；新规则：non-stack same-base READ，包含 +0x114 且至少四个不同 descriptor offsets。当前唯一活动批次 Run [46426739872](https://github.com/eslaulau/FM27-Exporter/actions/runs/46426739872)，正在重新扫描；待 exact .pdata 与 Ghidra 完成后才判断字段是否进入真实动作消费者。
- Run 46425820558 的候选上限失败不构成引擎语义证据；不使用其结果宣称存在消费者。研究目标仍为 Attack Duty 0x5F vs Support Duty 0x5E，且不扩展通用 movement/event 分支。


## 2026-11-30 — descriptor reader 候选语义清洗与 RVA/VA 修复

- Run [46426739872](https://github.com/eslaulau/FM27-Exporter/actions/runs/46426739872) 字段扫描成功；失败发生于 .pdata 阶段。Artifact 15381142886，SHA-256 b737e5d215d79c36c733f73900c99eab61d399646b6b51af9e08517bde4675ca。98 个种子中仅两个固定锚点解析成功，原因已核实：scan 输出 function_rva，而 extractor 明确要求 VA；此前将 RVA 原样写入 seeds 是地址空间错误，不是二进制/运行时函数表异常。
- 复用该 artifact 的完整 xref 重新筛选时发现 Capstone 将 LEA 地址计算也标记为 READ；例如 RVA 0x1717D0 仅有对 +0x100/+0x108/+0x110/+0x114 的 LEA，没有数据读取。将 LEA 排除后，满足“同一非栈基址读取 +0x114 且至少四个不同字段”的真实数据读取候选由 96 降为 45 个函数（再加两个固定锚点）。该离线重筛只用于修正规则，不作为 Ghidra 语义证据。
- 修复 RVA→VA：按 PE ImageBase 0x180000000 转换，报告同时保留 selected_reader_function_rvas 与 selected_reader_function_vas。提交 16d2d5f7b52ebe1a76c179b136c07e8f89eb2d02。
- 修复 LEA 误判：候选分组只接受 access 含 READ 且 mnemonic != lea。提交 1eb3b81a3650f86eb69b149fce8dadc675166fb7。地址修复版 Run 46428814753 因新提交触发 concurrency 被取消，不采纳；当前唯一活动 Run [46429159631](https://github.com/eslaulau/FM27-Exporter/actions/runs/46429159631)，使用两项修正后的筛选规则。
- 仍需以新批次 exact .pdata 及完整 Ghidra body 结果确认候选，随后核对同一 MATCH_PLAYER 对象身份；不得把字段 xref 数量或候选排名解释为战术因果。


## 2026-11-30 — 当前进度：完成 0x58 reader 验收，转向 OOP Duty

- Run 46429159631 成功：47/47 exact .pdata、47 个 Ghidra bounded bodies、0 unresolved；Artifact 15382608973，SHA-256 6bb9ca5f22a55b8e753707d19e9af2a836ac17c48e7aed9f7995f834d4c9b1cb。
- 0x58 descriptor 偏移 reader 候选不能证明同一 MATCH_PLAYER/action-record 身份；停止该扫描支线，不声称已经找到或排除所有消费者。
- 下一具名参数：MATCH_PLAYER+0x22E4 OOP Duty compact ID。已新增 workflow .github/workflows/fm27-oop-duty-compact-consumers.yml（commit ce3224eac3017a53d1eed37ebf43b4c95b567b34），筛选 OOP duty 与其他 role/duty compact 字段的同基址读取者，逐一 exact .pdata/Ghidra 验收。
- 主线验收仍是“具名战术输入→同一球员对象→native 决策→实际动作/位置写入→正式比赛事件/比分”。不得以偏移相同、候选数组或 telemetry 代替因果证据。


## 2026-11-30 — OOP Duty compact boundary verified; raw field trace active

- Run 46432101648: 3/3 exact .pdata and Ghidra bodies; Artifact 15386190479, SHA-256 5c049bfc051bbe296b03933f6cb450e9e468f898ce7d8af146fe3f578bfd065f.
- MATCH_PLAYER+0x22E4 has one direct reader, 0x182B05590; its exact body copies source MATCH_PLAYER compact role/duty fields to destination MATCH_PLAYER. No direct OOP behavior decision is established from this compact field.
- Current task Run 46432999761 traces raw OOP role/duty qword MATCH_PLAYER+0x13D8 (mirror +0x1390, source record +0x1398), with mask 0x406E00000. Workflow .github/workflows/fm27-oop-duty-raw-bitfield-consumers.yml.


## 2026-11-30 — OOP duty raw-field candidate under caller verification

- Run 46432999761 success：10/10 exact .pdata，10 个 Ghidra bodies；Artifact 15387110512，SHA-256 efcbfc317420f057dc425bad3f09cbba428d05187f15af3fdc3193ec3309c812。
- Candidate 0x1844D99F0 reads MATCH_PLAYER-like param_2+0x1350 and adds param_2+0x13D8 to a numeric accumulator when selector/type equals 2. Its ulonglong return semantics remain unknown.
- Active Run 46433744228 traces direct callers of 0x1844D99F0 and helper 0x1844837F0; do not claim score/action causality until caller-side use is proven.


## 2026-11-30 — OOP raw +0x13D8 false positive closed; mirror +0x1390 trace active

- Run 46433744228 proved 0x1844D99F0 belongs to byte-buffer partition/compression logic: 0x1844D9870 compares full-range and split-range costs, while 0x1844837F0 builds byte histograms. Its param_2+0x13D8 is not proven MATCH_PLAYER. Closed as unrelated.
- New bounded OOP mirror reader trace: MATCH_PLAYER+0x1390; targets 0x1800AD790, 0x18487EC30, 0x18487F280, 0x1848CF7A0, 0x180072B20, plus writer/cloner anchors. Run 46434660266.


## 2026-11-30 — OOP Attack/Defend duty position-target path identified

- Run 46434660266 success, 7/7 exact .pdata and Ghidra bodies; Artifact 15386178114, SHA-256 60d2e9ab5a80eda7e92b0c79e01f2ea27868b0e8946197a7da87344207dffe40.
- Function 0x1848CF7A0 reads MATCH_PLAYER+0x1390 and explicitly tests bit 23 (OPAttackDuty) and bit 21 (OPDefendDuty), both inside mask 0x406E00000. It writes four float values to output vector param_2[0..3].
- Current proof reaches player-specific position-target calculation, not yet live movement/position commit. Caller/output trace Run 46435565481 is active.


## 2026-11-30 — OOP duty target vector enters parent position planner

- Run 46435565481 success: 0x1848B68D0 is the direct caller of 0x1848CF7A0. The child vector is passed via stack buffer, then the parent combines/clamps it and writes a final 16-byte vector to caller-provided param_2.
- Current upstream caller/output recipient trace: Run 46436526520. Live movement commit remains unproven.


## 2026-11-30 — OOP duty position-target upstream trace checkpoint (卡顿保存点)

- Run [46436526520](https://github.com/eslaulau/FM27-Exporter/actions/runs/46436526520) completed successfully. Artifact 15388010401, `FM27-OOP-Duty-Position-Target-Upstream`, ZIP SHA-256 `8c2a4998c44bc9e1974655c420e2f8a3fbf99288f9603e63517f6a43ac72e826`. Native image base `0x180000000`; 26/26 requested seeds resolved to exact `.pdata` ranges, unresolved 0; 26 bounded Ghidra bodies emitted.
- Confirmed chain so far: MATCH_PLAYER OOP duty mirror `+0x1392` bits 23 (OPAttackDuty) and 21 (OPDefendDuty) are tested in `0x1848CF7A0`; it calculates four floats. Its parent `0x1848B68D0` consumes that vector, applies further player/team/boundary constraints, and returns a final 16-byte vector through caller-provided `param_2`.
- Upstream direct-call graph contains 24 direct callers of `0x1848B68D0` (plus one external/indirect-looking entry `0x191F3CC60`). Strongest concrete recipient candidate is `0x180080FF0`: its bounded body calls `0x1848B68D0(lVar19, &fStack_c8, ...)`, computes Euclidean distance from the resulting `fStack_c8/fStack_c4` vector to the current position at `lVar20+0x12D40`, and feeds that distance into subsequent integer candidate scoring/selection branches. This is evidence that the duty-dependent target vector participates in a position/candidate evaluation path; it is NOT yet proof of a live movement command or a committed player position.
- Current proof boundary: OOP Attack/Defend duty → player-specific target-vector calculation → parent planner output → candidate distance/scoring consumer. Still unproven: selected candidate commit into live movement/steering state, actual on-pitch movement, and any formal match event/score consequence. OOP Support Duty bit 22 has not been established in the traced target function; do not infer symmetry.
- Next exact task: trace `0x180080FF0` from the callsite and output vector through winner selection to the first concrete write/dispatch into the same MATCH_PLAYER's live movement/steering state. Track the same `lVar19` player identity and `lVar20` context; distinguish candidate score, temporary vector, queue/telemetry, and actual movement state. Only after a live action is proven should the trace proceed to formal event and scoreboard writers.
- Do not resume broad offset scans, generic event systems, or the closed action-code `0x58` descriptor-reader branch. Do not modify FMF or `fm-ta`; no tactical-performance conclusion is authorized yet.



## 2026-11-30 — OOP Duty live position path established; action-result trace pending

- Status: OOP Attack/Defend duty bits are now connected to same-player live position writeback, not merely a target vector or candidate score.
- The exact MATCH_PLAYER pointer is preserved from team candidate selection through `MATCH_CONTEXT+0x12D58`, its `+0x80/+0x170` sample, global player list `+0x14EE0`, and `0x1847CD7D0` writeback to `+0x140..+0x14C`.
- A downstream action-record boundary is also proven: `0x18483A490` → `0x184856010` → `0x1800A32E0`, with the same 0xD0 record pointer and action type at `+0xB4`.
- Not yet proven: which action code(s) on this exact path lead to formal match events, goals, score changes, or results.
- Next: trace the record `+0xB4` value(s) from this exact callsite into the corresponding dispatcher branch and formal event/result writer.


## 2026-12-01 — Saved checkpoint: OOP Duty action 0x58 acceptance gate

- Integrated evidence report: `docs/reverse-engineering/FM27_27.1.1_OOPDutyToLivePositionAndActionPipeline_20261130.md` (latest file SHA `e84d7699b611c6457463c902c155c41c27300bce`). It now includes the action-record producer ABI and the exact `0x184996400` acceptance-gate trace.
- Run `46449611665` completed successfully; artifact `15393562329`; exact `.pdata` and Ghidra bodies: 5/5. Run `46447939835` completed successfully; artifact `15393436003`.
- Proven producer path: `0x18483A490` passes the same 0xD0 record to `0x184856010` (arg7), which calls `0x18485B2B0` with that record (arg6); then the same record goes to `0x1800A32E0` (arg4). The producer reads the record's `+0xB4` type after the helper returns.
- `0x18485B2B0` defaults record `+0xB4` to `0x58` (word `0x5858`), with a narrow alternate condition writing `0x0101`. Its target-generation branch calls `0x1848B68D0` with the candidate player and copies the resulting 16-byte target block into the same record.
- Central dispatcher `0x1800A32E0` sends type `0x58/0x6F` through `0x184996400`. The gate checks player state, phase/context flags, movement descriptor consistency, optional heading difference, live-position-to-target distance and target bearing. A failed gate downgrades record type to `0x01`; a passed gate retains the candidate action and updates flags.
- Critical limit: this proves a candidate-action acceptance/suppression gate, not a formal match event, persistent steering write, goal, or scoreboard change. Known player-context persistence copy at `+0x15170` is gated to types `0x02..0x22`, not type `0x58`.
- Next task: trace the same local 0xD0 record after the `0x1800A32E0` gate through the rest of `0x18483A490`; identify its first downstream consumer and whether target/flags/tick/player pointer reach persistent movement or steering state. If discarded, close the 0x58 branch at this gate and resume from the independently proven live XY writeback chain. No broad generic event/telemetry scans; no FMF or `fm-ta` edits.


## 2026-12-01 — OOP duty 0x58 same-player sample path milestone

- Integrated report: `docs/reverse-engineering/FM27_27.1.1_OOPDutyToLivePositionAndActionPipeline_20261130.md`, latest commit `c3b6beaa71b04803aba91d0057f0aff5e6c51c0a`.
- Newly connected: `0x18483A490` passes candidate MATCH_PLAYER `lVar28` as arg1 and its exact local 0xD0 record as arg7 to `0x1847E44C0`; the same record is then passed to `0x1800A32E0`. Thus the per-player state machine sees action type 0x58 before the central dispatcher/gate.
- In `0x1847E44C0 case 0x58`, the same player pointer reaches `0x1847F2120` and `0x1847F33C0`. `0x1847F33C0` uses player `+0x80` sample storage and context `+0x170`, calls `0x184709800` for sample/history maintenance, and writes descriptor slots `+0x100..+0x118`.
- Existing `0x1847CD7D0` live-position writer reads the same MATCH_PLAYER sample area and writes live `+0x140..+0x14C`. Object identity is consistent through the global MATCH_PLAYER pointer list. Exact duty-target-to-sample-slot flow and same-cycle readback are still pending; no score/event claim.
- Ordering nuance: `0x1847E44C0` runs before `0x1800A32E0` in `0x18483A490`. The later `0x184996400` downgrade does not prove rollback of the earlier player-state/sample update.
- New exact ABI workflow created: `.github/workflows/fm27-oop-duty-action58-player-sample-writeback.yml`, commit `74a8a849f616c03287f4220d8bbbb1c95e678712`; Run `46543388652` is queued. It resolves exact .pdata/Ghidra bodies and disassembles callsite argument windows for `0x18483A490 → 0x1847E44C0 → 0x1847F2120/0x1847F33C0 → 0x184709800` plus `0x1847C58C0 → 0x1847CD7D0`.
- Next: inspect Run `46543388652` and artifact; verify the target descriptor's qwords and exact sample slots written, then verify `0x1847CD7D0` consumes those slots. If this closes, move to next named tactical input; no FMF/`fm-ta` edits.


## 2026-12-01 — Run 46543388652 exact ABI / live XY consumer update

- Run `46543388652` succeeded; Artifact `15437866467`; artifact SHA-256 `30ea561986dc4e3c7ad55a8cdb3e75c2b238eee42cd1958e472570072072e1b4`; exact .pdata/Ghidra coverage 37/37, unresolved 0; native package SHA remains `99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6`.
- Exact ABI: `0x18483A490 → 0x1847E44C0` at `0x18483ADF8`; RCX=R15 candidate MATCH_PLAYER, stack arg7 `[RSP+0x30]=RBP` is the same local 0xD0 record. Same record later reaches `0x1800A32E0`.
- Inside the action 0x58 branch, `0x1847E44C0 → 0x1847F2120` at `0x1847E85C4` and `→ 0x1847F33C0` at `0x1847E85E6`; both use RCX=RSI, same player pointer. It also calls `0x184709800` at `0x1847E8634` with RCX=player+0x80, RDX=context+0x170, R8=player+0x80, R9D=-1, stack args context+0x12D40 and zero.
- `0x1847CD7D0` exact body `[0x1847CD7D0,0x1847CE1AE)`, 2,526 bytes: iterates global MATCH_PLAYER list `+0x14EE0`, calls `0x184709800` on each player's `+0x80` sample structure, selects ring/history sample at player `+0x180+(tick%4)*0x20` (or overflow history `+0x170`), and writes four floats to live `+0x140..+0x14C`.
- Confirmed same-player sample/history object and live XY consumer. Still unproven that duty-derived target vector becomes those four sample floats: the immediate sample source is context `+0x170`, while record-derived descriptor also enters `0x1800DD710/0x1800CA460`. Same-cycle ordering and match event/score effects remain unproven.
- Report updated: `docs/reverse-engineering/FM27_27.1.1_OOPDutyToLivePositionAndActionPipeline_20261130.md`, commit `fd7c4fb4728db99724818ac3663e6ba0c057e738`.
- Next focused workflow: `46544711423`, `.github/workflows/fm27-oop-duty-action58-target-to-sample-helpers.yml`. It traces only `0x1847F33C0/0x1847E44C0 → 0x1800DD710/0x1800CA460/0x184709800`, with exact .pdata entry disassembly. If target data does not reach sample coordinates, close this branch at scheduling/descriptor state and move to next direct duty consumer. No broad scans or FMF/`fm-ta` changes.


## 2026-12-01 — OOP duty descriptor → sample-coordinate builder handoff

- Run `46544711423` succeeded; Artifact `15439080368`; SHA-256 `bf2743505f6458783958df51262c75d74704d964d8b509c2182f0b774207c1b4`; exact .pdata/Ghidra 7/7, unresolved 0; native package SHA verified.
- Exact `0x1847F33C0 → 0x1800CA460` callsite `0x1847F4BA6`: RCX is candidate `player+0x80` sample object; R9 is the same player's `+0x100` descriptor generated in the 0x58 state path. Stack args select `0x1800CA460 param_8 == NULL` branch.
- `0x1800CA460` stores that `param_4=player+0x100` descriptor pointer in its local request structure and calls `0x184707AA0(param_1, ..., param_3, &uStack_88)`. This is the next direct descriptor consumer.
- `0x1800DD710` writes its own `param_3` vector to sample ring slots `+0x100+(tick%4)*0x20`, but the call from `0x1847F33C0` supplies `player+0x150`, not the duty descriptor. Keep this separate; do not claim it is the duty target sample.
- Report updated: `docs/reverse-engineering/FM27_27.1.1_OOPDutyToLivePositionAndActionPipeline_20261130.md`, commit `0be1c7d93d36986a5080a05111c1ee35aaac4399`.
- Next exact workflow: `46545623503`, `.github/workflows/fm27-oop-duty-action58-sample-coordinate-builder.yml`, commit `d409ca7317ed28b0e47b7ae2799ea3cf9a108402`. It decompiles `0x184707AA0` and direct callees and verifies the `0x1800CA460 → 0x184707AA0` ABI. Determine whether the descriptor is dereferenced into sample coordinates; if not, close this branch and move to the next direct OOP duty consumer. No generic scans, FMF/`fm-ta` edits, or match-result claims.


## 2026-12-01 — OOP duty descriptor reaches the sample-ring record

- Run `46545623503` succeeded; Artifact `15438468400`; SHA-256 `a41c2c6d99e5d36b147899390aa8d8c78634860dbca6454938004b7a4119418f`; exact .pdata/Ghidra 6/6, unresolved 0; native package SHA verified.
- `0x1847F33C0` passes the same player's `+0x100` descriptor and `+0x80` sample object to `0x1800CA460`. `0x1800CA460` saves its incoming descriptor pointer as local `uStack_a8` and calls `0x184707AA0` at exact callsite `0x1800CA7E6`.
- `0x184707AA0` exact body `[0x184707AA0,0x1847097FE)`, 7,518 bytes; its fifth argument is a four-qword pointer. It reads `param_5+0x1F` as a flag and copies `param_5[0..3]` into `param_1[0x10..0x13]`. With `param_1=player+0x80`, this writes the 32-byte ring record at `player+0x180`.
- The established `0x1847CD7D0` reader selects `player+0x180+(tick%4)*0x20` and writes four sample floats to live `player+0x140..+0x14C`. This is a concrete descriptor-to-sample-ring-to-live-position candidate chain.
- Final ABI detail pending: exact full-entry disassembly must confirm RDI at `0x1800CA7E6` is the saved `player+0x100` descriptor pointer placed in stack arg5. Four qwords' scalar interpretation and same-tick ring index/order also pending.
- Report updated: `docs/reverse-engineering/FM27_27.1.1_OOPDutyToLivePositionAndActionPipeline_20261130.md`, commit `9cd3bc22d1a4f86a40630e3065bbd07ed44a81b1`.
- Next run `46546340383`, workflow `.github/workflows/fm27-oop-duty-action58-sample-ring-commit-abi.yml`, commit `fe355bb69bda3f3cf6efbe83df88f2f2a1fe1e2a`, disassembles the full exact `.pdata` body of `0x1800CA460` to validate the RDI/stack-arg5 lineage. If proven, close duty-target→sample-ring→live-XY and move to the next named tactical parameter. No broad scans, FMF/`fm-ta` edits, or match-result claims.


## 2026-12-01 — Final descriptor→sample-ring ABI closure and case attribution correction

- Run `46546340383` succeeded; Artifact `15438024608`; SHA-256 `acf67856ac96a4431bcec6a8fc3aeb66f267a869ace573310a7067fec2609a33`; exact .pdata/Ghidra 5/5, unresolved 0; native package SHA verified.
- Full exact-entry disassembly of `0x1800CA460`: `0x1800CA473 mov r14,r9` saves arg4; `0x1800CA501 mov rdi,r14` preserves it; `0x1800CA7D1 mov [rsp+0x20],rdi` passes it as arg5 to `0x184707AA0` at `0x1800CA7E6`. Thus `184707AA0 param_5 == 1800CA460 param_4` is proven.
- `0x1847F33C0 → 0x1800CA460` at `0x1847F4BA6` supplies arg4=`player+0x100`, arg1=`player+0x80`. `0x184707AA0` copies `param_5[0..3]` into `param_1[0x10..0x13]`, i.e. same player's 32-byte sample record at `+0x180`; it then calls `0x184709800` for sample-history maintenance. `0x1847CD7D0` reads `player+0x180+(tick%4)*0x20` and writes live `+0x140..+0x14C`.
- Corrected case attribution: action `0x58` does **not** call `0x1847F2120`; it builds local target/trajectory data from its 0xD0 record and reaches shared tail `0x1847E4A5D → 0x1847F33C0`. Nearby calls `0x1847E85C4 → 0x1847F2120` and `0x1847E85E6 → 0x1847F33C0` belong to adjacent action `0x62` and are excluded. The exact 0x58 callsite passes the same player in RCX, local target block in R8, record-derived metadata in R9, and match context in RDX/stack arg5.
- Closed mechanism boundary: OOP duty input → same candidate 0xD0 action record → action `0x58` shared tail → same-player `+0x100` descriptor → `0x1800CA460` → `0x184707AA0` → same-player sample ring `+0x180` → `0x1847CD7D0` live XY `+0x140..+0x14C`.
- Remaining task: exact same-tick scheduler ordering and ring cursor/index. Formal match event/goal/scoreboard effect remains unproven. Do not reopen action `0x62` or generic event scans.
- Integrated report latest commit: `2fb530f91404218f3b831b6ed74330224f7b6845`.
- Next: trace only direct callers/common coordinator of `0x18483A490` and `0x1847CD7D0`, and the ring index behavior in `0x184709800`. If same-tick consumption is proven, close this mechanism and move to next named tactical parameter. No FMF/`fm-ta` changes.


## 2026-12-01 — Final descriptor-to-sample-ring ABI closure

- Run `46546340383` succeeded; Artifact `15438024608`; SHA-256 `acf67856ac96a4431bcec6a8fc3aeb66f267a869ace573310a7067fec2609a33`; exact .pdata/Ghidra 5/5, unresolved 0; native package SHA verified.
- Full exact-entry disassembly of `0x1800CA460`: `0x1800CA473 mov r14,r9` saves arg4; `0x1800CA501 mov rdi,r14` preserves it; `0x1800CA7D1 mov [rsp+0x20],rdi` passes it as arg5 to `0x184707AA0` at `0x1800CA7E6`. Therefore `184707AA0 param_5 == 1800CA460 param_4` is exact.
- `0x1847F33C0 → 0x1800CA460` at `0x1847F4BA6` supplies arg4=`player+0x100`, arg1=`player+0x80`. `0x184707AA0` copies `param_5[0..3]` into `param_1[0x10..0x13]`, i.e. the same player's 32-byte sample record at `+0x180`; it then calls `0x184709800` for sample-history maintenance. `0x1847CD7D0` reads `player+0x180+(tick%4)*0x20` and writes live `+0x140..+0x14C`.
- Correct action-case attribution: type `0x58` builds its local target/trajectory block from the 0xD0 record and reaches shared tail `0x1847E4A5D → 0x1847F33C0`. The nearby `0x1847E85C4 → 0x1847F2120` and `0x1847E85E6 → 0x1847F33C0` are action `0x62`, excluded from type-0x58 proof.
- Closed data-object chain: OOP duty input → same candidate 0xD0 action record → action `0x58` shared tail → same-player `+0x100` descriptor → `0x1800CA460` → `0x184707AA0` → same-player sample ring `+0x180` → `0x1847CD7D0` live XY `+0x140..+0x14C`.
- Remaining: exact same-tick scheduling order and ring cursor/index for this candidate. Formal match event/goal/scoreboard effect remains unproven. No broad scans or FMF/`fm-ta` changes.
- Integrated report latest commit: `f02374a5745f41ddc1361063d190285459e83bb3`.
- Next: trace only direct callers/common coordinator of `0x18483A490` and `0x1847CD7D0`, then ring cursor/index in `0x184709800`. If same-tick consumption is proven, close this mechanism and move to next named tactical parameter.


## 2026-12-01 — Bounded same-tick scheduler trace started

- New workflow `.github/workflows/fm27-oop-duty-action58-scheduler-order.yml`, commit `0fcc6fa966717f405877843c8b3cbfa5a080d247`, Run `46547679292` queued.
- Scope is limited to direct callers of `0x18483A490` (duty-driven candidate action generation) and `0x1847CD7D0` (live XY writeback), then one caller level above those functions. It decompiles only this bounded exact-.pdata caller/coordinator set. No broad scheduler/event scans.
- Goal: establish whether the sample ring record produced by the type-0x58 path is consumed by `0x1847CD7D0` in the same match tick or a later tick, and resolve `tick%4` versus the ring cursor fields `+0x180/+0x188/+0x18C`.
- If a common coordinator/order is not found within this bounded direct-caller set, record that limitation and move to the next named tactical parameter rather than broadening indiscriminately.


## 2026-12-01 — Evidence ledger indexed; action-0x58 callsite attribution corrected

- Integrated report latest commit: `ec52e6068d0fa37db7a3b9abc37bf6f1e401bd46`; evidence ledger now indexes Runs `46543388652`, `46544711423`, `46545623503`, `46546340383` and their exact artifact hashes.
- Important branch correction preserved in the report: type `0x58` reaches `0x1847F33C0` through shared tail `0x1847E4A5D`; the nearby `0x1847F2120` call at `0x1847E85C4` belongs to action type `0x62`, not type `0x58`. The 0x58 evidence uses only the exact shared-tail callsite.
- The exact RDI lineage in `0x1800CA460` is closed: incoming arg4 → R14 → RDI → stack arg5 to `0x184707AA0`. The fifth argument is therefore the same player's `+0x100` descriptor; the callee copies its four qwords into the same player's `+0x180` sample record.
- Current active workflow: Run `46547679292`, `.github/workflows/fm27-oop-duty-action58-scheduler-order.yml`, bounded direct-caller/common-coordinator trace for `0x18483A490` and `0x1847CD7D0`. It has not yet completed.


## 2026-12-01 — User-requested checkpoint: scheduler trace paused in Ghidra decompilation

- Last confirmed integrated reverse-engineering report SHA: `4d8e69129418a3df36e22fef7f5e52b14f5c5af6`; it includes the duty target → 0x58 record → same-player `+0x100` descriptor → `0x184707AA0` → sample-ring `+0x180` → live XY `+0x140..+0x14C` chain, plus the correction that nearby `0x1847F2120` calls belong to action `0x62`, not `0x58`.
- Evidence ledger now indexes the latest four successful artifacts: Run `46543388652` (37/37 exact .pdata/Ghidra), `46544711423` (7/7), `46545623503` (6/6), and `46546340383` (5/5 with full exact-entry disassembly). Artifact digests and IDs are in the integrated report.
- Current active workflow: Run `46547679292`, `.github/workflows/fm27-oop-duty-action58-scheduler-order.yml`, commit `0fcc6fa966717f405877843c8b3cbfa5a080d247`. It has successfully completed exact native package verification, direct-caller discovery for `0x18483A490` and `0x1847CD7D0`, one-level caller discovery, and bounded seed construction. At checkpoint time it is still in **Decompile exact action, writeback and coordinator functions**; no artifact or final conclusion exists yet. Do not treat the run as completed.
- Resume instruction: inspect Run `46547679292` status first. If it succeeds, examine the artifact's exact .pdata/Ghidra function bodies to establish same-tick order and ring cursor/index only. If it fails or yields no shared coordinator, stop this branch at the bounded caller boundary; do not expand to generic schedulers.
- After this narrow check, close the OOP-duty movement path and move to the next named tactical parameter, starting with a directly evidenced input consumer. Do not change FMF or `fm-ta`; do not claim match events, goals, scores, or win-rate effects without a separate proven chain and controlled validation.


## 2026-12-01 — Superseding correction: OOP 0x58 descriptor does not prove sample-ring coordinates

- The exact prototype of `0x184707AA0` declares `param_1` as `undefined8 *`. With `param_1=player+0x80`, writes to `param_1[0x10..0x13]` resolve to player `+0x100..+0x118`, **not** player `+0x180`. Its fifth argument is exactly the same player's `+0x100` descriptor (verified through `0x1847F33C0 → 0x1800CA460 → 0x184707AA0` full-entry ABI). The prior claim that the four qwords were written into the `+0x180` sample ring is withdrawn.
- Separately, `0x1847CD7D0` consumes the player's independent sample ring at `+0x180+(tick%4)*0x20` (or overflow history) and writes live XY `+0x140..+0x14C`. The inspected `0x1800DD710` ring writer receives `player+0x150` at the `0x1847F33C0` callsite; no exact value flow from the duty-generated descriptor `+0x100` to these sample coordinates is proven.
- The OOP duty 0x58 position-effect branch is therefore stopped at **same-player descriptor/stage generation and history-helper calls**. It is not confirmed to move the player or influence formal match events, goals, score or results.
- Scheduler run `46547679292` succeeded: Artifact `15438943677`, ZIP SHA-256 `2e704d252662bfa6d939d3895710bfe272cea809cff7053c3efa277a3dca1499`; native package SHA-256 `99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6`; exact .pdata/Ghidra 11/11, unresolved 0. In `0x1847C58C0`, `0x1847D3650` runs at `0x1847C59F1`, then live XY writer `0x1847CD7D0` at `0x1847C59FC`; later `0x1847D6F60` runs at `0x1847C622C`. That later branch calls `0x18003FEF0` at `0x1847D7B49`, which calls candidate generator `0x18483A490` at `0x18003FFE6`. Therefore candidate generation occurs after the same coordinator invocation's XY writeback; this establishes order only, not a later-tick consumption.
- New integrated report: `docs/reverse-engineering/FM27_27.1.1_OOPDutyToLivePositionAndActionPipeline_20261130.md`, commit `27da50db65d18eabd5ff5efafad01e5015d9470d`. This supersedes earlier 0x58 descriptor→sample-ring→live-XY claims.
- Next research focus returns to the named IP Attack Duty compact ID `0x5F` vs Support Duty `0x5E` same-caller-owned 0xD0 record in `FM27_27.1.1_ActionWrapperAudit_AttackDutyBehaviorPath_20261130.md`. Follow that exact record after `0x1800A32E0` into a specific action consumer. Do not reopen generic position/sample readers, event-array selector, PI19 or PI31. No FMF/`fm-ta` changes; no one-variable match tests; no formal score claims.


## 2026-12-01 — Selected-player OOP-duty branch closed at descriptor preparation

- Run `46550634430` succeeded; Artifact `15439928327`; ZIP SHA-256 `286c91e68fa2c4e01d34927056269540c71bc6b73f4de740988f8a6526669737`; exact .pdata/Ghidra 15/15, unresolved 0; native package SHA verified.
- Separate selected-player path: `0x1800684E0` calls `0x180080FF0`, stores returned MATCH_PLAYER at context `+0x12D58), and passes same pointer as arg3 to `0x1800552E0`. Match-update path `0x18003FEF0` also reads that pointer and calls `0x1800552E0` with it.
- Exact ABI: `0x1800684E0 → 0x1800552E0` callsite `0x180068740` has stack arg6 `[RSP+0x28]=0); `0x18003FEF0 → 0x1800552E0` callsite `0x1800401A5` also has stack arg6 zero. In exact callee `0x1800552E0`, arg6==0 enters the descriptor-preparation branch (`0x1847F2120/0x184805260/0x1800CA460/0x184707AA0)); the `0x184707690` ring-writer branch only occurs when arg6!=0.
- The arg6==0 path's `0x184707AA0` qword writes target player `+0x100..+0x118), not ring `+0x180). This confirms duty-sensitive selection and descriptor preparation, not sample-ring insertion or live XY change.
- Integrated OOP report updated: `docs/reverse-engineering/FM27_27.1.1_OOPDutyToLivePositionAndActionPipeline_20261130.md`, commit `05f68f58ff7f35dbee01993ad90401d008e560e6`. All OOP position/sample-reader branches are now stopped; no generic ring scans.
- Resume the saved named IP Attack Duty compact ID `0x5F` vs Support Duty `0x5E` path. Current active workflow Run `46551318695`, file `.github/workflows/fm27-ip-duty-record-normalizer-dispatch.yml`, commit `070b030ca001b93d5f5ca0d8eaf06b05e0015e46`, is processing the same 0xD0 record through producer, normalizer `0x18485A2A0), wrapper `0x1842D7AC0), and central dispatcher `0x1800A32E0). Inspect its artifact; next prove the duty-derived target fields and normalized action code stay pointer-continuous through dispatch. No generic scans, FMF/`fm-ta` edits, or match-result claims.


## 2026-12-01 — IP Attack Duty same-record normalization/dispatch confirmed; pre-dispatch handler active

- Named input remains IP Attack Duty compact ID `0x5F` vs Support Duty `0x5E`. Existing exact body of `0x1848B68D0` compares these IDs and selects different scaling/coefficient paths used in native spatial target calculations.
- Run `46551318695` succeeded; Artifact `15440664011`; ZIP SHA-256 `c184d83a5b4fed338e28cd330aae14d45c9af4240d508df7ea6be5d35d78032c`; exact .pdata/Ghidra 16/16; native package SHA verified.
- Same-record handoff: `0x184856010` calls `0x18485A2A0` at `0x1848569ED` and `0x184859AE3`; full caller ABI windows put RDI into outgoing stack arg5 `[RSP+0x20]` immediately before the normalizer call. This is the caller-owned `param_7` 0xD0 behavior record. The normalizer's arg5 is the 16-byte-chunk record base; it updates target floats and the action byte at `+0xB4` in place (including conditional type-0x58 writes).
- Parent reads the same record's action byte after normalization. Codes `0x53/0x55/0xBA/0xB4` feed player-association bookkeeping; codes `0xAA..0xAF` except `0xAB` can add an internal context record; these are not action/event proof.
- Wrapper `0x1842D7AC0` passes the same output record from `0x184856010` as arg4 to `0x1800A32E0` at `0x1842D7BE5`. Central type `0x58/0x6F) invokes `0x184996400`; false downgrades type to `0x01), true retains it while updating record flags. This is an acceptance/suppression gate, not yet an action executor. Type `0x58) is excluded from the wrapper's persistent record-copy ranges `0x02..0x22` and `0x38..0x49`.
- Detailed report: `docs/reverse-engineering/FM27_27.1.1_ActionWrapperAudit_AttackDutyBehaviorPath_20261130.md`, commit `57b8ec2197571dabce1e20566778a75e97bdf4dc`.
- Pre-dispatch handler workflow Run `46552300074` completed with a script failure only in Capstone import (`X86_OP_IMM` imported from wrong module); exact decompilation had succeeded 6/6. Fixed workflow commit `4f70ab7ee6da7ebf233f58b02e4e4ab8f7db8d24` triggered Run `46552799997`, which additionally includes exact target handlers `0x184993770` and `0x18011D910` in the seed set. It is active; inspect its final artifact before conclusions.
- Next decision: if pre-dispatch handlers do not commit or execute the same 0x58 record, close this IP-duty branch at the central acceptance gate and switch to another named tactical parameter with a directly proven action consumer. Do not reopen generic event/position scans. No FMF/`fm-ta` changes, no match trials, no performance/score claims.


## 2026-12-01 09:5x JST — Saved checkpoint: IP Duty same-record → pre-dispatch type 0x6E → persistent snapshot

This entry supersedes earlier statements that the IP Duty trace stopped at the type-0x58 central acceptance gate and the prior handoff that Run 46552799997 was still active. The project charter remains the highest gate: only research that directly advances a named tactical parameter → native behavior/action → match event/result chain is admitted.

### Confirmed since the previous checkpoint

- The named comparison remains IP Attack Duty compact ID `0x5F` vs IP Support Duty `0x5E`; `0x1848B68D0` selects different spatial scaling/coefficient branches.
- Run `46551318695` succeeded (Artifact `15440664011`, ZIP SHA-256 `c184d83a5b4fed338e28cd330aae14d45c9af4240d508df7ea6be5d35d78032c`; native package SHA `99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6`; exact .pdata/Ghidra 16/16): the same caller-owned 0xD0 record is passed through `0x184856010` and the in-place normalizer `0x18485A2A0` (both exact normalizer callsites preserve RDI as stack arg5), then through wrapper `0x1842D7AC0` into central dispatcher `0x1800A32E0`.
- Run `46554006444` succeeded after fixing pre-dispatch scan direction/seed handling (Artifact `15441379965`; downloaded artifact SHA-256 `1cbb94c81982e5bbf8262e89b13011bbd013f497307226f149105506e46fa273`).
- Run `46555515118` succeeded (Artifact `15443700918`; downloaded ZIP SHA-256 `dd237311f6879c77a0ad71637d02f1c82d94ee755effde01cd4f09fad5da8bbd`; 7/7 exact .pdata entries, unresolved 0). Exact wrapper order: `0x184856010` → `0x184993770`; if AL=true, copy the same 0xD0 working record to player `+0x1D50` at `0x1842D7B85`; then call `0x18011D910` at `0x1842D7B96` with the same working record; then dispatch that same pointer through `0x1800A32E0` at `0x1842D7BE5`.
- Exact `0x18011D910` range `[0x18011D910,0x18011DAE1)`: writes working record `+0xB4=0x6E`, constructs four floats from incoming arg3 `+0x170` relative to player live XY `+0x140`, writes them to record `+0x00..+0x0F`, and also changes record `+0x84)/`+0x70`. The meaning of type 0x6E and its dispatcher jump-table destination are not yet established.
- Exact `0x184993770` range `[0x184993770,0x184993827)`: checks record `+0xB4) against `0x2A) and may call `0x184709800` with the player's `+0x80) object and incoming arg3 `+0x170). It does not pass the record's target vector as the sample-helper coordinates; do not call this live-position application.
- Run `46554757597` succeeded (Artifact `15443420562`; downloaded ZIP SHA-256 `fc97c280c9af602cf2408db94fcbf3f0fe28736ebaad9004f5eaff782491d316`). Targeted `+0x1D50` scan: 144,876 runtime functions; 31 candidate functions / 24 confirmed memory operands; 15 exact seeds .pdata/Ghidra 15/15. Most references are false positives from other object layouts (dynamic-array capacity triples and unrelated subsystem fields).
- One relevant same-layout object-copy path exists: `0x182B05590` copies player-like subobjects at `+0x1BB0), `+0x1D50), `+0x1AE0), `+0x19D0) through the same helper `0x1842D2570`. This shows the snapshot participates in same-layout copy lifecycle, but it does not prove a native action consumer reads/executes it.

### Current evidence boundary

**Confirmed:** IP duty differential → spatial scaling → same 0xD0 record → in-place normalization → pre-dispatch transformation to action type 0x6E → same record reaches central dispatcher. When the pre-dispatch boolean passes, the pre-transform 0xD0 record is copied to player `+0x1D50` before the working record is transformed.

**Not confirmed:** action-code 0x6E's case/handler; use of the `+0x1D50) snapshot by an actual action executor; player/ball state mutation; formal match event, goal, score or result effect. No win-rate claim.

### One next bounded task

Resolve exact .pdata/body and ABI for helper `0x1842D2570`, called by `0x182B05590` on paired same-layout player subobjects `+0x1BB0` and `+0x1D50`. Determine whether it simply clones/normalizes the record or hands the +1D50 snapshot into an active behavior consumer. Then resolve the central dispatch jump-table entry for type `0x6E` from the full `0x1800A32E0` table. Only follow the exact destination of that entry; do not resume displacement-only generic scans.

No FMF/`fm-ta` changes, no match interventions, no unrelated tool work, and no score/result claims. Detailed report: `docs/reverse-engineering/FM27_27.1.1_IPDutyPersistentRecordAndType6Reentry_20261201.md` (commit `bfd6bd63d17d0cdc6684c56a818e28c044f9dac9`). Integrated duty report: `docs/reverse-engineering/FM27_27.1.1_ActionWrapperAudit_AttackDutyBehaviorPath_20261130.md` (commit `b4f2e8cd11ad22f35d83d0fdaf409980d745771a`).


## 2026-12-01 09:51 JST — Superseding correction: +0x1D50 has a confirmed behavior-record re-entry consumer

Run `46555696299` succeeded; Artifact `15444040071`; downloaded ZIP SHA-256 `fe9597f3e0457e95a59c1cab423d5bece8adf1666d708a35a2d4cb53f56327dc`; native package SHA `99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6`; exact .pdata/Ghidra 5/5, unresolved 0.

### Confirmed correction to prior +0x1D50 boundary

- Exact body of `0x184856010` directly tests `MATCH_PLAYER+0x1C64 == 0x6E` (Ghidra char `'n'`) and, when true, copies `0xD0` bytes from the same player's `+0x1D50` into current caller-owned behavior output `param_7`.
- Therefore `+0x1D50` is a confirmed same-player persistent behavior-record **re-entry source** inside the named per-player behavior generator. This supersedes the previous statement that its consumer had not been confirmed.
- Keep two numerically equal 0x6E fields separate: `0x18011D910` sets working-record `+0xB4=0x6E`; `0x184856010` checks player-state `+0x1C64=0x6E` before reloading `+0x1D50`. No dataflow edge from the first write to the second state field is proven.
- Exact +0x1C64 scan: 144,876 functions; 253 candidate functions; 965 confirmed memory operands; 25 direct writes. No direct immediate 0x6E store. A priority register-fed writer is `0x18481A6A0), instruction RVA `0x481E915`: `mov byte ptr [rsi + 0x1c64], al`.

### New next task — trace the state producer, not another offset scan

Resolve exact .pdata/body of `0x18481A6A0` and its direct callers. Trace the source of AL and prove whether it can be 0x6E for the same MATCH_PLAYER object. Follow only exact same-object value flow. If that state producer is not linked to the current duty record, stop. Do not repeat the +0x1D50 offset scan or reopen OOP position branches.

Detailed report: `docs/reverse-engineering/FM27_27.1.1_IPDutyPersistentRecordAndType6Reentry_20261201.md`, latest addendum commit `c35edcec764b06abc05b16c6fdc12387ca3ab16e`. Integrated duty report: `docs/reverse-engineering/FM27_27.1.1_ActionWrapperAudit_AttackDutyBehaviorPath_20261130.md`, update commit `0019060ae1650f1d5635c26f7d98e6c3f84e1a47`.

The named IP Attack Duty `0x5F` vs Support Duty `0x5E` path remains active. No FMF/`fm-ta` edits, no match interventions, no formal event/goal/score/result or win-rate claims.


## 2026-12-01 — IP Duty +1BB0 action-byte provenance and persistent-record copy boundary

- Named input: IP Attack Duty compact ID \`0x5F\` versus IP Support Duty compact ID \`0x5E\`. The already-proven same-record path remains: \`0x1848B68D0\` selects different spatial scaling branches; the caller-owned 0xD0 behavior record passes through \`0x184856010\`, normalizer \`0x18485A2A0\`, and wrapper \`0x1842D7AC0\`.
- Layout correction: \`MATCH_PLAYER+0x1C64 == MATCH_PLAYER+0x1BB0+0xB4\`. The \`0x6E\` check in \`0x184856010\` reads the action byte inside the stored \`+0x1BB0\` 0xD0 input record. When it equals \`0x6E\`, the generator reloads the same player's \`+0x1D50\` 0xD0 snapshot into its current output record.
- Run \`46558855015\`, Artifact \`15445020842\`: exact writer \`0x18481A6A0\` and its two direct callers were decompiled. At store \`0x18481E915\`, the byte comes from stack local \`[rsp+0x68]\`; the local was loaded from \`BL\`, explicitly set to \`0x82\` at \`0x18481E744\`. This writer does not produce \`0x6E\`; close this writer candidate. Direct callers: \`0x1847C58C0\` and \`0x1847FD470\`.
- Exact type-\`0x6E\` dispatcher slot: \`0x1800A32E0\` reads action byte \`record+0xB4\`, subtracts 2, and indexes a signed-relative jump table. Type \`0x6E\` uses index \`0x6C\`, slot VA \`0x18520E6A0\`, and resolves to \`0x1800A61FB\`, the same target as the out-of-range default. There is no type-specific \`0x6E\` action handler in this dispatcher.
- Run \`46559972949\`, Artifact \`15444848177\`: \`0x1842D2570\` has no independent \`.pdata\` entry and is not inside another registered runtime function. It was not represented as a Ghidra/.pdata function. Its bounded 89-instruction leaf disassembly, from the call entry through the first RET, shows source record \`+0xB4\` copied to destination \`+0xB4\`, plus pointer remapping for \`+0x60\` and \`+0x68\`; all pre-RET branch targets stay inside the bounded block.
- Exact caller \`0x182B05590\` invokes that helper for paired source/destination subrecords \`+0x1BB0\`, \`+0x1D50\`, \`+0x1AE0\`, and \`+0x19D0\`. Direct caller \`0x182AFC710\` invokes \`0x182B05590\` across its pointer slots. This establishes action-byte propagation in an object-copy path, not the original producer of \`0x6E\`.
- Run \`46561130355\`, Artifact \`15444699828\`, performed the corrected intersection scan: 19,445 direct calls to helper \`0x184C35210\`; 259 non-stack references to \`+0x1BB0\`; 23 functions had a nearby \`+0x1BB0\` reference and direct helper call; 44 callsites were direction-classified (29 \`READ_INPUT_1BB0\`, 2 \`WRITE_INPUT_1BB0\`, 1 \`READ_SNAPSHOT_1D50\`, 1 \`WRITE_SNAPSHOT_1D50\`, 14 unresolved). All 24 selected function seeds resolved to exact \`.pdata\` entries, unresolved 0.
- Two destination-\`+0x1BB0\` writes were confirmed: \`0x1800A1AB0\` at \`0x1800A1BF8\` (copies a stack-local 0xD0 buffer back into \`[RSI+0x1BB0]\`); and \`0x184C0E300\` at \`0x184C0E34D\` (copies the function's incoming source pointer in RDX into \`[R14+0x1BB0]\`). These are new direct writer candidates, not yet proof that either sets byte \`+0xB4\` to \`0x6E\`.
- Run \`46561130355\` failed only in the Ghidra step before decompilation: the workflow read stale key \`candidate_writer_functions\`, whereas the produced JSON correctly uses \`confirmed_destination_1bb0_writer_functions\`. It is a workflow/report-key bug, not a native-analysis failure.
- Corrected workflow commit: \`191e0d7bfe3ff0ce6424736abc7f7fe1d0fecdb3\`. New Run \`46561706731\` is the current retry; inspect its final artifact and exact-body results before attributing semantics to either writer.
- Evidence boundary remains: type \`0x6E\` is a persistent input-record marker read from \`MATCH_PLAYER+0x1BB0+0xB4\`; one alternative field writer \`0x18481A6A0\` writes \`0x82\`; the central dispatcher routes \`0x6E\` to its default; and the object-copy helper propagates the action byte. The two newly found writeback callers still need exact bodies and source-byte lineage. Do not claim a player action, formal match event, goal, score or result effect yet.
- No FMF or \`fm-ta\` changes; no match interventions; no general memcpy caller expansion. Next: complete exact decompilation of the two \`+0x1BB0\` writeback callers, trace the source byte at record \`+0xB4\`, and stop this subbranch if neither writes \`0x6E\`.
