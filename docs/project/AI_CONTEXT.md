# AI_CONTEXT.md — FM27 项目长期协作记忆

> **本文件是 AI 接手本项目时的首要上下文入口。**
> 目的不是代替技术报告，而是防止新对话、上下文压缩或模型切换造成项目目标、关键决策、已知成果和下一步丢失。
> 每次开始新会话先读本文件，再读下方指定的动态资料；每次完成实质工作后更新本文件中的状态和下一步。

**最后核对日期：** 2026-11-30  
**项目主仓库：** https://github.com/eslaulau/FM27-Exporter  
**参数与战术生成仓库：** https://github.com/eslaulau/fm-ta  
**原版比赛仿真仓库：** https://github.com/eslaulau/fm-tactics-lab-

---

## 1. 不可偏离的唯一项目目标

逆向 FM27 原生比赛引擎，找到真正影响比赛结果的战术设置，包括：

- 阵型及有球/无球阵型切换；
- 球员角色与职责；
- 球员指令（PI）；
- 球队指令（TI）；
- 这些输入如何改变引擎内部的行为选择、移动、空间、压迫、传球、射门、防守和比赛事件；
- 哪些组合能够经重复实验获得更高胜率。

最终目标是利用引擎机制研发和验证高胜率战术，尤其持续研究高效四后卫战术。

**不是**为了写一份泛足球理论报告，不是只做赛季数据可视化，不是只分析 XG，也不是只建立一个 FMF 生成器。逆向发现必须最终回到“哪个战术参数通过什么引擎机制改变了什么行为，是否改善比赛结果”。

战术研发以 FM27 游戏引擎实际判定为准，不受现实足球阵型合理性的限制。

**2026-11-29 用户方向重申：** 以原生引擎证据从零研发新的四后卫战术；旧 N1/N2/N8 不再作为设计基线，不做继承、修补或升级。证据链未支持前，不修改或生成最终 FMF。 该方向也已写入 fm-ta 的 `TACTIC_INSTRUCTION_DECISION_LEDGER.md` 顶部：旧版本配置和成绩仅作历史参考，不得作为当前战术父版或直接继承来源。

## 2. 用户明确要求的协作纪律

1. 不要为了附和用户而接受未经验证的说法；必须检查仓库、报告和证据，给出独立判断。
2. 不得偏离“逆向引擎 → 找到有效战术输入 → 验证行为 → 验证胜率”的主线。
3. 用户说“继续”时，基于现有项目状态推进，不要反复询问已经明确的目标。
4. 不要重复扫描已完成的函数、字段、角色目录、PI/TI 菜单、权限和编码。
5. 开始新任务前先检查已有报告、Ghidra 结果、Actions Artifact 和仓库资料，先复用再补缺。
6. 不得把推断说成事实；不得把单场或单个赛季结果说成稳定高胜率。
7. 不得声称已经修改、测试、提交或验证，除非实际执行并核实。
8. 未经明确要求，不要生成或修改用户最终 FMF 战术文件。
9. 保留历史报告、失败记录和旧版战术；不要为整理目录而删除证据。
10. 用户偏好中文、简洁、命令/行动导向；避免冗长重复说明和空泛进度播报。
11. 用户偏好 PowerShell 使用当前目录相对路径；涉及路径时注意用户的工作路径偏好为 D:，不要擅自要求迁移到 C:。
12. 用户不希望反复要求其重新提供已经在项目资料或历史对话中提供的信息。

## 3. 三个仓库的职责边界

### FM27-Exporter（研发主仓库）

负责：
- FM27 原生比赛引擎逆向和运行时追踪；
- 原生结构、字段、函数、调用关系和条件分支；
- 行为机制研究；
- 比赛数据导出、实验、统计和胜率验证；
- 逆向报告、Artifacts、实验登记和项目状态。

### fm-ta（参数与生成仓库）

负责：
- 游戏可见的角色/职责目录；
- PI/TI 参数目录；
- 原生权限和参数编码；
- 合法组合校验；
- 离线 FMF 生成器和战术配方。

**不要在 Exporter 重新建设 fm-ta 已有的参数目录。** Exporter 要研究这些参数如何进入原生引擎，以及它们如何影响行为和结果。fm-ta 不应把未经引擎证据验证的效果假设当作原生规则。

### FM Tactics Lab（仿真执行仓库）

仓库：[eslaulau/fm-tactics-lab-](https://github.com/eslaulau/fm-tactics-lab-)

负责：双阶段战术板、FMF 导入/导出、原版比赛引擎 host、批量比赛、同 seed A/B 和比赛结果采集。它是动态战术实验执行端，不是参数目录的权威来源，也不是赛季 Exporter。

**关键兼容边界：** 当前仓库 v1112 的 `native/adapter_version.json` 明确为 FM27 `27.0.1+2494687`，reference DLL SHA-256 `f79b0a3413dd0e3f461b0afbc3ff397003f4a26d7525a30717428de6a8b91196`；本项目逆向基线是 `27.1.1+2511875`。不能把旧 adapter 当作当前 build 已兼容。README 还要求打开 Steam 登录；独立 ARTIFACT/Steam 关闭条件尚未在该仓库文档中验收。

**职责闭环：** fm-ta 生成/校验 FMF；FM Tactics Lab 在目标 build 上执行受控模拟；Exporter 做当前 build 的必要逆向、赛季数据与统计验证。

## 4. 当前研究基线与既有成果

现有逆向资料主要以 FM27 27.1.1+2511875 为基线。每次新研究仍必须重新核对游戏 build、目标模块 SHA-256、ImageBase 和地址类型；旧 RVA/偏移不能未经核验沿用。

### 已完成、应直接复用的成果

- fm-ta 已有角色/职责、PI/TI 菜单、权限和编码资料及离线 FMF 生成器。
- 现有目录资料覆盖 79 个原生角色、7 个职责值、17 组/54 个 PI 选项、29 组/103 个 TI 选项；权限和编码映射已有专门资料。数量代表当前资料覆盖，不保证未来游戏版本永远不变。
- Run #32–34 已研究角色职责 compact ID 转换和主要字段写入。
- Run #36 已成功完成一轮 tactical input / match parameter trace：
  - Run ID：46246494004
  - Artifact ID：15304975261
  - Artifact 名称：Run36_FM27_TacticalTrace.zip
  - Artifact 约 2.53 MB；2026-11-29 核验时未过期。
  - Workflow 页面：https://github.com/eslaulau/FM27-Exporter/actions/runs/46246494004
  - Artifact 下载后 SHA-256：`0986700e0ac3d20ed2c9e75ab9b7e89b0a98b4fc5133cb348aff7943391f17a4`。
- 2026-11-29 本轮已实际下载并分析 Run #36 Artifact，新增交叉核对报告（不是首次发现）：
  - `docs/reverse-engineering/FM27_27.1.1_Run36_ParameterVectorAndSlotModifier_Map_20261129.md`
  - `0x18003C720` 已建立 parameter index → MATCH_PLAYER destination offset 的逐项映射；index 语义仍未命名。
  - `0x1846E4740` 是 Run #7 已确认的 11-slot 方向分布中心/边界参数 bitmask modifier；Run #36 对其字段改动作交叉核对。控制字来源/UI 映射仍未确认。
  - `0x1848334D0` 是方向分布概率门控字段更新路径：读取 index `0x42` + flags `0x08000000`，写入 `+0x2284`，形成中间值 `+0x2160` 并更新最终门控字段 `+0x21F8`；具体 UI 输入和向量来源仍未确认。
  - 对 Run #36 已导出的反编译函数做二次检索，发现 `+0x2180` 被 `0x1847AD440` 用于候选门槛；`+0x228C` 被 `0x1847AD440/0x184731980/0x1847A5840/0x184780880` 用于空间/上下文门槛；`+0x123B` 被 `0x1847A5840/0x184731980/0x1848334D0` 用于位置/时间/动态参数条件。这些是已有反编译中的局部消费者，不是完整字段扫描。
  - 同一 Artifact 的 `0x184704100` 完整反编译确认：参数向量值是 signed byte；index 取参数低 8 位；index 0–14 先乘 5，其他 index 不做该缩放；第三参数是 context flags，会调用 team coefficient `+0x149E4..+0x14A00` 等计算。故每次参数研究必须记录 index+flags+caller+phase/context，不能把 index 或 flags 当 UI 指令 ID。
  - `0x18003C720` 的 `0x12` 调用实际 index 是低字节 0x12；evaluator 对参数 ID 的分类判断也只使用低 8 位，旧进度日志中“动态高字节会改变 index”的说法已由完整 evaluator 反编译纠正。另有条件性 index `0x3C` 写入 `+0x22B8`。
  - evaluator flags 还会选择 TEAM 系数区：0x149FC/0x149F0/0x149E8/0x149E4/0x149EC/0x14A00/0x149F8，分别参与不同参数修正公式；系数语义未命名。
  - `0x1848334D0` 以 index 0x42 + flags 0x8000000 调 evaluator；该 flag 在 evaluator 末段可触发 related-player blend：按当前对象 +0x34ED slot index 取另一 MATCH_PLAYER，检查其 phase record bit0，并按相关球员 +0x11C8 权重混合同一 index 的结果。关联 slot 的足球语义未确认。
  - `0x18003C720`、`0x1848334D0`、`0x1846E4740` 的 Run #36 函数主体已提取；`0x184704100` 的完整 evaluator 已由 Run #8 解码。不得为同一问题重复扫描函数主体。

### 历史研究基线（必须先复用，不能包装成新发现）

- **Run #7 / Run #8（2026-11-28）** 已经完整研究方向分布与参数 evaluator，详细记录在 [Run #56 CandidateMovementMechanics，Sections 9–11](../reverse-engineering/FM27_27.1.1_Run_46115767659_CandidateMovementMechanics_20261128.md)：
  - Run #7 Artifact ID 15255297010；Run #8 evaluator Artifact ID 15256007922。
  - 0x1846E4740 已确认是处理 11 个槽位记录的方向分布中心/边界参数位掩码调节器；会修改 +0x2C4/+0x123B/+0x2180/+0x222C/+0x22B8/+0x2270/+0x1216/+0x22A0/+0x228C 等字段。控制字来源/对应 UI 指令仍未知。函数主体和 11 槽位机制已研究，不要重复反编译。
  - 0x184704100 已完整解码为参数 evaluator，不是简单 getter：读取 MATCH_PLAYER+0x480+(signed char)ID，参数字节为 signed byte；ID 0–14 先乘 5；第三参数是组合 context flags，影响 TEAM 系数、阶段/时间和球员状态修正。accessor ID/flags 不是 PI/TI enum。
  - evaluator 有 10 组归一化曲线；Run #12 Artifact ID 15256413119 已导出曲线常量。
  - flags 0x08000000 可触发 related-player 递归计算/加权混合；通过 team +0x34ED 关联 slot 取另一 MATCH_PLAYER，检查其 phase record bit0，并按该球员 +0x11C8 权重混合。关联 slot 的足球语义仍未知。
  - 0x48334D0 对 +0x21F8 的概率门控更新、0x47E44C0 的 Shot Zone 专用调用关系也已有报告；尤其 0x47E44C0 由 Advanced Shot Zone 主处理器 0x481A6A0 调用，不要把它误称为通用跑位装载器。
- **Run #12 / Parameter Source Run #5** 已尝试追 MATCH_PLAYER+0x480..+0x4C4 向量和 TEAM 系数写入源：
  - Run #12 Artifact ID 15256413119；Run #5 Artifact ID 15257309602。
  - Run #5 扫描 19,082 个候选函数、47,355 条字段访问、13,146 个访问函数；排除 248 条 RSP 栈误报和 1,293 条 UnwindInfo 识别的 RBP 栈帧误报。
  - 9 个写入候选反编译后，未证明任何一个是真正 MATCH_PLAYER 参数向量写入者；TEAM +0x149E4..+0x14A00 系数槽位读取存在、直接写入为 0。参数向量/TEAM 系数真实来源仍未找到。
  - Run #12 的偏移 xref 还出现 0x184C1A450 写入 +0x480/+0x4A0/+0x4C0；反编译证明它的 param_1 是含大量三指针容器子对象的大型聚合结构，+0x480 只是 param_1[0x90]，不是 MATCH_PLAYER。偏移命中/字段标签不能替代对象身份验证。
  - 不要重复 Run #5 的全量固定偏移扫描，也不要把 0x41668D0/0x17D6260/0x29D8F80/0x4089740/0x19FDAE0/0x1C83270/0x1CD9400/0x8224B0/0x1519F00 这些候选直接认作 MATCH_PLAYER 写入者。下一步应以 MATCH_PLAYER 对象身份/指针传递为锚点，沿 0xF8050 初始化、0x185090 参数刷新/复制、0x3C720 evaluator 调用链及其 caller/源对象追踪。
- **Run #23 / Run #26** 已建立 action candidate 链（详见 progress log 和对应报告）：
  - player_action_context 候选区 +0x540、count +0x548、stride 0xD0；record action code +0xB4、score +0x9C。
  - 0x184C331D0 初始化候选区；0x18474D290 评分/选择候选；0x180007760 dispatcher 将选中 record 复制到 active action record +0x470。
  - 0x184731980 是空间候选协调器，调用 0x18473A8E0 与 0x1847A3040 等 producer。
  - 已知链不等于战术输入链：角色/职责/PI/TI 如何进入 producer/scorer 的输入仍未解决。不要重复 candidate context 初始化、scorer/producer 已完成的扫描；下一步只连接战术输入到这些消费者。
- **Run #36 新报告是交叉核对与映射整理，不是首次发现**：它补充 0x18003C720 的 index→字段写回、Run #36 反编译中局部下游字段消费者，并把 Run #7/#8/#12 的结论集中起来。报告 FM27_27.1.1_Run36_ParameterVectorAndSlotModifier_Map_20261129.md 已注明历史来源。

### 战术输入 → phase record → 行为候选门控（Run 46227159290 / 46228652662）

这是当前主研发主线，优先级高于单独追参数向量写入源。完整报告：
- [TacticalInputPropagation Run 46227159290](../reverse-engineering/FM27_27.1.1_TacticalInputPropagation_Run46227159290_20261129.md)，Artifact ID 15295699129，SHA-256 ce76f7a70872f68c308cf85f12fc54d3cf6cf072f92c0aaa4ce871747b2bc862。Workflow failure 是 post-analysis 文件名 mismatch，Ghidra 输出和 Artifact 有效，不要为相同工作重跑。
- [TacticalInputToBehavior Run 46228652662](../reverse-engineering/FM27_27.1.1_TacticalInputToBehavior_Run46228652662_20261129.md)，Artifact ID 15296504878，SHA-256 110f83d3eda6d5e3677041107a050827c3497330e7afb3ab261bb95865c9f540；workflow/artifact 成功。

**已确认的输入链：**
- tactic manager/loader：0x2F5BBA0、0xE9AC40、0x1BE6060、0x2B57BA0、0x1028A40。
- 0x103A10 将两套独立 IP/OOP tactical snapshots 写入 MATCH_PLAYER：IP record +0x1278，raw tactic word +0x12B8，compact role/duty +0x22D8/+0x22DC；OOP record +0x1350，raw word +0x1390，compact role/duty +0x22E0/+0x22E4。IP/OOP 使用不同 converter/ID namespace。
- 0x72B20 根据 OOP slot +0x23F1 和 team tactical state 选择/刷新 phase-specific record。
- 0x3793740 是 player-instructions manager 路径，会构建/比较结构化记录；目前没有证明每个命名 PI 到某个行为的 1:1 映射。

**已确认的 PI/role 行为门控：**
- 0xA8F70 是 role/PI candidate aggregator，调用 0x4813B90 common validator，读取 team +0x718 选择的当前 phase record（+0x1278 或 +0x1350），使用 mask 0x111248 和 0x208924；special branches 包括 candidate type 0x80 → 0x36BE0（Half Back / dropping-DM gate）及 0x2000/0x4000 role-specific paths。
- 0xA77D0 读取 phase PI bit 0x10、candidate state +0x23D1、teammate/context 和 geometry；会清除 +0x23EF 或设置 candidate flag 0x100，后续分支可加 0x2。
- 0xA79A0 读取 phase PI bit 0x10、candidate score/distance-like values 和 IP duty +0x22DC；Stopper duty 0x5C 有额外阈值条件。
- 0xA7D20 读取 PI mask 0x60、candidate state 和 spatial/side-anchor 条件；两个 bit 可绕过一个空间拒绝分支，但不等于已证明 cross frequency/target selection。
- 0xA8080 读取 PI bit 0x10，并结合 candidate state、geometry、timing 和 linked-player state 设置行为 gate。
- 0xA7280 是 Tracking Centre Forward 专用 candidate builder；phase/state/ball timing/space gate 后设置 candidate flag 0x20000000 和 type 0x58。
- 0x48B68D0 是 role/duty candidate-position builder；其输出已通过 0x48B2CD0 连接到 MATCH_PLAYER target cache，不再把它描述为只有单函数/无消费者的孤立位置生成器。
- Run #46228652662 Artifact 二次分析已确认 0x48B68D0 在 callsite 0x1848BA754 直接调用 0xA8F70，提供 &fStack_e8 作为输出 word；成功后 caller 读取 bit 0x4000，据 team/player/phase context 计算一个有符号位置偏移并加到 candidate position。该链已把 role/PI gate 接到 candidate-position calculation（E3 静态机制），但 16-byte position result 到 live position commit 尚未闭合。报告：FM27_27.1.1_TacticalInputToPositionConsumer_Run46228652662_20261129.md。
- 0xA8F70 的 OOP candidate branches 还检查 phase word bit 0x2000/0x4000 与 OOP compact role IDs 0x4D/0x58；0x80 branch 调用 0x36BE0。角色 ID 中文/游戏角色映射仍需对照 fm-ta，不能只凭数字推断。
- 注意 0x4000 同时出现在 OOP phase-record bit gate 与 caller 接收的 candidate output word 中；这是不同数据对象的相同数值，不能混为同一个 PI 字段。
- Run #56 Artifact 15251543526 二次分析（SHA-256 `4ccf48200a85b8834cabc8e61b910476d39f7005d35fb76bd25f4793bc7f2eae`）已确认：0x48B2CD0 多次调用 0x48B68D0，并写 16-byte 目标向量到 MATCH_PLAYER +0x1AA0..+0x1AAF；0x1832240A0 调用 wrapper 更新该 cache、设置 +0x23E1 并按目标点距离选择球员；0x18492A2B0 读取 +0x1AA0/+0x1AA4 与当前坐标 +0x140/+0x144 的差，按 pitch grid 和 0x1858B6748 方向表生成方向索引；0xA7D20 和 0x184874AC0 也读取 +0x1AA0 参与 PI/phase spatial gate。完整报告：FM27_27.1.1_CandidatePositionToTargetCache_Run56_20261129.md。
- 这条链证据等级 E3：candidate position → per-player target cache → match-level selection / direction / PI spatial consumers。+0x1AA0..+0x1AAF 是目标位置缓存，不是当前坐标或已证实 Transform；target cache 到 live movement command/physics/Transform writer 仍未闭合。与 +0x1BB0 movement record / 0x61660 链不得未经对象身份核对就合并。
- 0xA77D0 的 bit 0x10 只有在已验证分支中对应 PI_TAKE_FEWER_RISKS=4；严禁把 bit 0x10 推广成所有上下文中的同一 UI PI。

**主线尚未闭合：** managed PI/TI enum/serialized option → IP/OOP phase record → 0xA8F70/0xA77D0 等候选门控 → accepted candidate position → MATCH_PLAYER target cache（+0x1AA0..+0x1AAF）→ live movement command/physics/Transform → shot/goal。当前已闭合到 target cache 及方向/phase spatial consumers，但未闭合到实际移动提交；已有静态链不等于证明胜率效果。

**历史报告的旧战术父版建议已被用户后续方向覆盖：** Run 46227159290 报告中关于 N1 active parent / N2 successor 的建议不再执行；2026-11-29 用户已要求从引擎证据重新研发四后卫战术，旧 N1/N2/N8 不再作为设计基线。

### 已知关键函数/字段（不能无故重复扫描）

- `0x180103A10`：角色/职责 compact field writer。
  - IP role 来源 `param_1+0x1300`，写入 MATCH_PLAYER `+0x22D8`；
  - IP duty 写入 `+0x22DC`；
  - OOP role 来源 `param_3+0x13D8`，写入 `+0x22E0`；
  - OOP duty 写入 `+0x22E4`。
- `0x180104760`：IP role/duty compact ID converter。
- `0x1801043B0`：OOP role/duty compact ID converter。
- `0x184704100`：已完整解码的参数 evaluator；读取 signed-byte MATCH_PLAYER `+0x480+index`，使用 index+context flags+team coefficients+phase/context 计算，不能把 ID/flags 当 PI/TI。
- `0x18003C720`：MATCH_PLAYER parameter vector refresh，涉及多个参数索引和字段刷新。
- `0x1848334D0`：已知读取 index `0x42` + flags `0x08000000`，写 `+0x2284` 并进入概率/参数计算；related-player blend 机制已知，index 语义和上游向量来源仍未知。
- `0x1846E4740`：Run #7 已确认的 11-slot direction-distribution parameter bitmask modifier；控制字生产者/UI 映射未知，函数主体不再重扫。
- `0x18484D320`、`0x184969440`：team-slot role/duty assignment loops。
- `0x18003AD90`：phase/state refresh，混合关联球员参数并刷新多个字段。

Run #36 Artifact 已包含大量反编译、xref 和字段引用数据。后续应先从 Artifact 取证，不要对相同目标做大范围重复扫描。

### 当前真正未解决的关键问题

1. PI：每个具体 UI 指令如何映射到原生字段、参数向量和条件分支；不能把 accessor index 直接当 PI ID。
2. TI：球队指令如何写入 team/player context，以及真正的消费者和计算路径。
3. 角色/职责：compact ID 写入和候选评分链已知，但仍需证明它们如何改变具体候选生成、评分和最终行为。
4. 参数向量：MATCH_PLAYER `+0x480` 的真实写入来源、各索引的足球/UI语义；TEAM `+0x149E4..+0x14A00` 系数区的初始化/写入来源。evaluator 算法已解码，源数据未解。
5. 行为因果：当前已把 candidate position 连到 per-player target cache、match-level player selection、方向索引和 PI/phase spatial gates；仍需追 target cache 到 live movement command/physics/Transform，并将具体 PI/TI 输入变化与跑位、压迫、传球、射门、防守等可观测行为连接起来。
6. 胜率验证：确保比赛 fixture、存档回档分支和每场实际使用的 tactic version 可追溯，避免重复样本和错误归因。

## 5. 当前执行优先级（2026-11-30 架构审计后覆盖旧优先级）

**最高优先级不是继续穷尽所有 PI/TI 内部 bit，而是让现有 FM Tactics Lab 在目标 build 上成为可信的动态实验入口。** 详见 `docs/project/PROJECT_ARCHITECTURE_AND_RESEARCH_PRIORITY_AUDIT_20261130.md`。

### 仓库能力与版本边界

- `fm-ta` 已有双阶段参数目录、权限/编码校验和原生 FMF 生成链；它不是比赛模拟器，也不是自动战术优化器。
- `fm-tactics-lab-` 已有 IP/OOP 双阶段战术板、FMF 导入、原版详细比赛模拟、同 seed A/B 和批量结果采集；但 v1112 adapter 锁定 FM27 `27.0.1+2494687`。
- 当前逆向基线为 FM27 `27.1.1+2511875`。旧 Lab adapter 的 102 项 mapped references / 2 项 unmapped references 不能直接套用到新 build。Steam 关闭、独立 ARTIFACT 版兼容性也尚未由该仓库文档证明。
- `FM27-Exporter` 负责当前 build 的必要引擎逆向、赛季数据导出与统计验证；v1.5.0 Exporter 不导出战术、角色、槽位或对手球员数据。

### 新执行顺序

1. 每轮先核对本文件、PROJECT_STATUS、PROJECT_ROADMAP、ASSET_REGISTER、CHAT_HANDOFF 与对应 Artifact；不得重复已完成函数或扫描。
2. **P0：** 核验/适配 FM Tactics Lab 对 `27.1.1+2511875` 的原版详细比赛入口，并验证用户独立 ARTIFACT 发行版、Steam 关闭的运行约束。只逆向必要的 host ABI、入口、对象布局、初始化和平台依赖；不得盲目沿用 27.0.1 RVA。
3. **P1：** 选一套最小双阶段战术，核验 11 槽 IP/OOP formation、role/duty、实际使用的 PI/TI 和定位球输入在目标 build 中被正确应用/回读。只补齐当前实验涉及的输入映射，不预先穷尽全部 catalog。
4. **P2：** 开始同 seed、同阵容、同对手、同 fixture、同主客场的单变量 A/B；先小批筛选，再用新 seed、多对手、主客场独立复测。记录 W/D/L、进失球、xG/xGA、射门/射正和可用球员事件。
5. **P3：** 只有当输入无法正确传入、行为差异需要解释、或实验提出明确机制问题时，才继续追对应 PI/TI/role/phase consumer。
6. physics/Unity Transform final consumer、所有 PI/TI bit 的穷尽映射、XG/action 的完整内部链均为条件性子研究，不是首轮战术实验前置条件。
7. 旧的 Run 463331 source accessor 分支保留历史证据；不得仅为命名 source group 而重复 function-not-found 路径。

### 仍需保留的技术事实

- 已确认的 PI/TI lookup/applier、IP/OOP slot、role/duty compact ID、phase/sample/coordinate 链继续作为输入验证和机制诊断资产。
- 静态逆向最多支持 E3；必须用模拟器 A/B 才能进入 E4；跨 seed/对手的独立复测才可支持 E5。
- 不把 FMF D3 生成成功当作战术有效，不把旧 27.0.1 模拟结果当作 27.1.1 结论。
- 当前无 E4 动态单变量因果结果、无 E5 稳定胜率结论、无本轮新 FMF 生成。

## 6. 证据等级与研究表达

统一使用 E0–E5：
- E0：假设；
- E1：定位到候选函数/字段；
- E2：确认数据流；
- E3：确认计算机制/条件分支；
- E4：控制变量实验确认行为因果；
- E5：独立样本重复验证稳定效果。

每份报告区分“已确认 / 推断 / 未知 / 下一步”。静态逆向不能直接证明胜率提升。高胜率结论必须报告样本数、胜平负、胜率区间、进失球、对照差异、存档分支和局限。

## 7. 实验数据的特殊注意事项

用户曾说明：同一份存档反复测试，达到某阶段停止游戏、存档分析，再回到原点进行下一轮。因此：
- 同一 fixture 在不同回档分支出现，不能简单计为相互独立样本；
- 必须记录 fixture identity、save snapshot/branch identity；
- 每场实际使用战术由用户明确提供，不允许 Exporter 根据模糊数据猜测；
- 无法确认实际战术版本的比赛，不纳入战术因果分析。

## 8. 项目文档入口（每次会话都要检查）

- 历史研发日志（按目标/Run 搜索，不要从头重做）：docs/reverse-engineering/PROJECT_PROGRESS_LOG.md
- Run #56 历史研究主报告：docs/reverse-engineering/FM27_27.1.1_Run_46115767659_CandidateMovementMechanics_20261128.md
- 关键历史资产：Run #7 Artifact 15255297010；Run #8 Artifact 15256007922；Run #12 Artifact 15256413119；Parameter Source Run #5 Artifact 15257309602。
- 项目文档总入口：docs/project/README.md
- 当前状态：docs/project/PROJECT_STATUS.md
- 路线图：docs/project/PROJECT_ROADMAP.md
- 研究资产登记：docs/project/ASSET_REGISTER.md
- 交接入口：docs/project/CHAT_HANDOFF.md
- 逆向报告索引：docs/reverse-engineering/README.md
- 实验入口：docs/experiments/README.md
- 战术候选入口：docs/tactics/README.md
- 实验模板：docs/project/EXPERIMENT_TEMPLATE.md
- 战术候选模板：docs/project/TACTIC_CANDIDATE_TEMPLATE.md

## 9. 每次对话都必须更新的强制记忆协议

**硬性规则：每一次与用户围绕本项目进行的对话结束前，都必须检查并更新本文件 AI_CONTEXT.md。不能只在完成重要阶段时更新，也不能以“本轮没有代码提交”为理由跳过。**

这里的“每次对话”指每个项目协作会话/新一轮项目交流，不要求每条短消息都制造无意义的 Git 提交；但每轮会话结束前必须完成一次记忆核对，并将本轮新增信息写入本文件。若本轮没有任何新增事实或决策，也要核对当前状态；只有确实无需变更时，才可不产生空提交，并在回复中如实说明已核对、无需修改。

### 会话开始

1. 先读本文件。
2. 读 PROJECT_STATUS、PROJECT_ROADMAP、CHAT_HANDOFF。
3. 根据当前任务读取相关资产登记和具体报告/Artifact。
4. 向用户简短说明：当前目标、已有证据、未解决点、这次准备执行的具体工作。
5. 不要要求用户重复本文件已经明确的项目目标和约束。

### 每轮会话结束前（无例外）

必须先更新并提交本文件 AI_CONTEXT.md，记录本轮新增的事实、决定、研究结果、失败、未完成事项和下一步。即使本轮只是讨论方向，也要记录形成的有效决定。随后按实际变化同步更新：
- 本文件的“当前研究基线”“已完成成果”“未解决问题”“下一步”；
- PROJECT_STATUS.md（若状态有变化）；
- CHAT_HANDOFF.md（若交接信息有变化）；
- 新增报告/Artifact 时更新 ASSET_REGISTER.md；
- 如果变更影响路线优先级，同步更新 PROJECT_ROADMAP.md。

**执行确认：** 本轮结束前必须检查 AI_CONTEXT.md 的 GitHub 最新版本与本轮对话，确认新增信息已写入并提交；回复用户时说明更新了什么及提交结果。不得声称已更新而未实际核验 GitHub 提交。

更新必须基于实际执行结果；失败、取消、无结论的任务也要记录。没有实际完成的工作不得写成完成。

### 上下文不足时

不要猜测，也不要重新发明项目方向。先回到仓库读取上述文档和历史报告；如果关键资源找不到，明确说明缺失项和已经检查过的位置，再决定补救。

---


### 2026-11-29 本轮会话增量（target cache 消费链）

- 复用 Run #56 Artifact 15251543526，未启动新 Ghidra scan；新增报告 `FM27_27.1.1_CandidatePositionToTargetCache_Run56_20261129.md`。
- 已确认 `0x48B2CD0` 调用 `0x48B68D0` 并写入 `MATCH_PLAYER+0x1AA0..+0x1AAF`；`0x1832240A0` 做 per-player target selection；`0x18492A2B0` 将目标点转为方向索引；`0xA7D20/0x184874AC0` 使用目标点进行 PI/phase spatial gate。
- 本轮没有进行动态比赛实验、没有修改引擎代码或用户 FMF。下一步以 +0x1AA0..+0x1AAF 和 +0x12E98/+0x12E70 为锚点追到实际运动/physics/Transform 提交，同时完成 managed PI/TI 映射。
- 同步更新 PROJECT_STATUS、PROJECT_ROADMAP、CHAT_HANDOFF、ASSET_REGISTER、逆向报告索引和 PROJECT_PROGRESS_LOG。

## 10. 近期项目治理变更

2026-11-29 已建立项目章程、架构、路线图、证据标准、实验标准、状态、资产登记、模板和分区索引；Exporter 根 README 已改为完整引擎研发项目入口；fm-ta README 已补充仓库职责边界。历史报告和 workflow 未删除，未启动重复扫描，未修改用户 FMF。

**注意：项目文档治理完成不等于引擎逆向完成。核心研发仍是 PI/TI/角色职责到引擎行为的映射与因果验证。**


## 2026-11-29 最新会话增量：target cache 与 movement record 边界复核

- 新报告：`docs/reverse-engineering/FM27_27.1.1_TargetCacheVsMovementRecordBoundary_Run56_20261129.md`。
- 复用 Run #56 Artifact 15251543526（SHA-256 `4ccf48200a85b8834cabc8e61b910476d39f7005d35fb76bd25f4793bc7f2eae`）中 `0x182B05590` 的反编译，确认同一 MATCH_PLAYER 复制例程分别处理：
  - movement record：调用 `0x1842D2570(param_1+0x1BB0,param_2+0x1BB0,param_3)`；
  - target cache：独立复制 `+0x1AA0/+0x1AA4/+0x1AA8/+0x1AAC` 四个 float lanes。
  证据等级 E3：两块状态在对象复制中分别处理；不证明 target cache 转换为 movement record。
- Run #36 Artifact 15304975261（SHA-256 `0986700e0ac3d20ed2c9e75ab9b7e89b0a98b4fc5133cb348aff7943391f17a4`）显示 `0x1842D3910` 在 callsite `0x1842D4C4C` 调用 `0x182AFB290`；首参来自 match context 的 team 集合指针（+0x15380 或 +0x15388）。旧 Artifact 未包含 callee 本体，故 target cache → 当前坐标/Transform 仍未确认。
- Movement Commit Run #8 Artifact 15258718019 SHA-256 `8671b85490b6a539695ea1243f436ea0f6264c67b8dd7c1962c39de46325df79`；Movement Handoff Run #6 Artifact 15257969048 SHA-256 `6186a067a59de43d4579b13ea3c0ceae9ad6eb18c39770832c5f6f7700e4bb71`；Movement Record Run #5 Artifact 15258786644 SHA-256 `ef3faead65523306d49d860f66f649a6ac7975432cf46dd56a2696a75fb98225`。这些复核仍支持 `+0x1BB0 → 0x4915090 → 0x4911C10 → 0x4863C40` 只闭合到 action/output buffer，不能称为 Transform commit。
- 新增精确反编译工具：`scripts/ghidra/DecompileNativeFunctionSeeds.java`；新增 workflow：`.github/workflows/fm27-target-cache-live-commit.yml`。精确目标 VA：`0x182AFB290`、`0x182AFBD40`、`0x1842D58E0`、`0x182B08DF0`、`0x1842D3910`。Workflow 提交已创建，但本轮尚未读取到 Actions run / Artifact；不能声称反编译成功。待下一轮先核验实际运行状态。
- 本轮未做全量/重复 Ghidra 扫描、未做动态比赛实验、未生成或修改 FMF。胜率效果仍未验证。

### 下一轮最高优先级

1. 先核验 `fm27-target-cache-live-commit.yml` 的 Actions run；若生成 Artifact，读取 5 个精确函数，重点检查 `0x182AFB290` 是否读取/写入 MATCH_PLAYER `+0x1AA0`、`+0x1BB0`、`+0x140/+0x144`，并区分 team/player 对象身份。
2. 若 callee 没有这些字段的直接读写，排除该分支，改从 `+0x140/+0x144` 的真实 WRITE sites 反向追 caller；不再把 `0x182AFB290` 预设为位置应用函数，也不重复 Run #56/Run #8 已完成函数扫描。
3. 并行对照 IL2CPP dump + fm-ta catalog，完成 managed PI/TI enum/serialization → IP/OOP phase record 的逐项映射；不把 evaluator index/context flags 当作 UI 指令 ID。
4. 只有确认 candidate target 与 live XY/physics/Transform 的直接数据流后，才设计单变量动态行为实验；其后再连接 action scorer 和胜率验证。


## 2026-11-29 本轮补充：Run #36 caller 上下文与 live-position field-xref 任务

- 本轮开始时重新读取本文件、PROJECT_STATUS、PROJECT_ROADMAP、ASSET_REGISTER、CHAT_HANDOFF 和 target-cache 边界报告，按现有证据继续；未重复 Run #56 主体扫描。
- 重新下载 Run #36 Artifact 15304975261，SHA-256 `0986700e0ac3d20ed2c9e75ab9b7e89a0b98b4fc5133cb348aff7943391f17a4`。在 `0x1842D3910` 的反编译中再次确认 callsite `0x1842D4C4C → 0x182AFB290`；该调用返回后，caller 在条件分支向 `+0x12F44` 的记录数组追加类型 `0x11` 的 0x14-byte 记录（数组计数 `+0x13E40`）。证据等级 E2：确认调用与 caller 后续记录写入的顺序/上下文；不能据此定义 callee 职责，亦不能声称它写 Transform。
- Run #36 Artifact 没有 `0x182AFB290` 本体。旧 Artifact 也没有直接证明它读写 MATCH_PLAYER `+0x140/+0x144`、target cache `+0x1AA0..+0x1AAC` 或 movement record `+0x1BB0`。不得用函数名/调用者 label 猜测语义。
- 更新 workflow `.github/workflows/fm27-target-cache-live-commit.yml`，commit `9302169190ce09cd0658c2997c31f8d722520976`：在五个函数的 Ghidra 定向反编译之外，新增 Capstone 窄字段引用扫描，目标偏移为 `0x140,0x144,0x1AA0,0x1AA4,0x1AA8,0x1AAC,0x1BB0,0x1C44,0x1C64,0x12E98,0x12E70`。重点找 current XY 的 WRITE sites，并依据寄存器基址/对象上下文区分 MATCH_PLAYER、team 与 match context。
- 当前 GitHub 工具集未提供 workflow run 列表或 dispatch 查询；虽然 workflow 文件已提交，Actions run 和 Artifact 仍待实际核验。本轮不声称 workflow 已成功运行。
- 本轮没有动态比赛实验、没有修改引擎代码、没有生成/修改用户 FMF；胜率因果仍未验证。

### 下一轮最高优先级（更新）

1. 核验 `fm27-target-cache-live-commit.yml` 的真实 Actions run / Artifact。读取 `0x182AFB290`、`0x182AFBD40` 等函数本体，并读取 11 个字段偏移的 xref 输出。
2. 首先按 `MATCH_PLAYER+0x140/+0x144` 的真实 WRITE sites 反向追 caller；比较这些写入者与 `+0x1AA0` target cache、`+0x1BB0` movement record 的基址身份和调用上下文。只有直接数据流闭合才合并链路。
3. 若 `0x182AFB290` 不读写这些字段，停止追该 branch，不因 caller label 或后续事件数组写入而推断。
4. 并行继续 managed PI/TI enum/serialization → phase record 映射；现阶段具体 UI PI/TI 语义未完成，不得提前给战术指令效果结论。
5. 只有行为链闭合后才设计单变量动态实验；胜率需 E5 独立样本验证。

### 2026-11-29 增量：Run 46260000574 已完成字段扫描并定性球员排序函数

- 读取并核对 Run 46260000574（commit `9302169190ce09cd0658c2997c31f8d722520976`），run success；Artifact 15310100270，SHA-256 `5c7529f7226ca08afb1cf85e476be8fdd9472eb444f4f3a23985be4b34caa93a`。
- 本次使用的 engine package SHA-256 `99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6`；game_plugin.dll SHA-256 `4781439443abfb4b8197de03f1bed5b76063c862d014cfe01c5f54d83c9875ee`。
- Capstone 扫描 144,876 runtime functions，4,279 candidate functions decoded，15,886 confirmed memory operands。+0x140/+0x144 WRITE 命中很多，含栈/初始化误报；不可按偏移直接认定 current XY writer。
- 新报告 `docs/reverse-engineering/FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md`。
- `0x182AFB290` 完整反编译后确认是 team 球员筛选/排序路径：按 evaluator index 0x17/0x11/0x43、phase bit、球员当前 XY 和空间距离评分，输出排序球员指针到 match context +0x3E0；读取 +0x140/+0x144，不写回坐标（E3）。停止将其视为 live position/Transform writer。Evaluator index 不是 UI PI/TI ID。
- 新候选 `0x184865900` 在同一 RSI 基址读取 +0x140/+0x144，并写 +0x1AA0/+0x1AA4；需要定向反编译确认 target-cache 计算/调整语义。+0x1AA0/+0x1AA4 的主要 writer 仍包括 `0x1848B2CD0` 和 `0x184865900`。
- 扩展 workflow 第一次（run 46261483407）因 seed-list shell 续行错误将反斜线作为 Ghidra 参数而失败；field scan 已成功并上传 Artifact 15310277530。workflow 已修正为单行 seed list，commit `b35f3f751a5537a30ffbc79aadf210b304049fce`，Run 46261766193 当前执行中（已完成下载、Capstone scan，正在 Ghidra 定向反编译），结果未核验。
- 本轮没有动态比赛实验、没有引擎代码修改、没有 FMF 修改/生成，也没有胜率结论。
- 下一步：读取 Run 46261766193 的最终状态和 Artifact；优先分析 `0x184865900`、`0x1832240A0`、`0x1815B9410`、`0x1817D6260`、`0x1847E44C0`、`0x1828D1650`、`0x18481A6A0`。按对象基址区分初始化/栈/聚合结构；从真实 MATCH_PLAYER +0x140/+0x144 WRITE site 反向追 physics/Transform commit。

### 2026-11-29 增量：Run 46261766193 闭合 movement record → target-cache 的同球员输入链

- Run 46261766193 success；Artifact 15310602233，SHA-256 `a2fa4c3d76d2ac1aead184a407f0c8f578fa50024ba4513f0c0c39427bd4d0ae`；workflow commit `b35f3f751a5537a30ffbc79aadf210b304049fce`；game_plugin.dll SHA-256 `4781439443abfb4b8197de03f1bed5b76063c862d014cfe01c5f54d83c9875ee`。
- 扩展报告 `docs/reverse-engineering/FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md` 已新增第 6 节，完整记录 Run #3 反编译结果。
- `0x184865900` 通过 `param_1[0x50/0x51]` 读取同一对象 `+0x140/+0x144`，通过 `param_1[0x6a8..0x6ab]` 更新同一对象 `+0x1AA0..+0x1AAC` target cache；是复杂 per-player target/spatial candidate 计算函数（E3），不是 live XY commit。其部分分支还把 related-player `+0x1BB0` 地址传给 `0x1848B2CD0`。
- `0x1832240A0` 的同球员输入链已确认：遍历符合状态的 player pointer `lVar19`，调用 `0x1848B2CD0` 时将同一球员 `lVar19+0x1BB0` 作为参数传入；返回 16-byte 向量写回同一球员 `lVar19+0x1AA0`，并设置 `+0x23E1=1`；之后以 target-cache 距离选择球员并更新 match context `+0x12E98/+0x12E70`。证据等级 E3：same-player movement record → target-cache calculation → match-level selection/output。仍不证明物理/Transform commit。
- `0x1828D1650` 确认写入 player-like 对象 `+0x1BB0..+0x1BBC`，设置 `+0x1C64=0x5858`，随后立即调用 `0x180045AC0`。这已成为当前最高优先级 immediate consumer。
- `0x1815B9410` 的 +0x140/+0x144 清零引用属于大型初始化/管理路径候选；`0x1817D6260` 是 0x280 对象构造工厂，均不作为 MATCH_PLAYER live XY writer。
- 新增 workflow seed `0x180045AC0`，commit `81cb4d71625b938b86e718281e4ab9b2db9fc0e0`，Run 46262462851 已完成 Capstone scan，当前正在 Ghidra 定向反编译；状态尚未核验完成。
- 本轮没有动态比赛实验、没有引擎代码修改、没有 FMF 修改/生成、没有胜率结论。
- 下一步：读取 Run 46262462851 Artifact，确认 `0x180045AC0` 是否读取 `+0x1BB0` / `+0x1C64` 并进入 action execution/physics/Transform；若没有，继续沿其实际 callees 和对象指针追踪。

### 2026-11-29 增量：movement-record consumer 反证与下游候选收敛

- Run 46262462851 success；Artifact 15311310242，SHA-256 `789230f374a30665498f8a1aefd073b329699ebe6608e0c7cf0dc55c0cc84f6a`；workflow commit `81cb4d71625b938b86e718281e4ab9b2db9fc0e0`。
- `0x180045AC0` 完整反编译后主要更新 +0x1Exx/+0x22xx 状态/计数器，并派发事件码 0x71..0x7B；本函数没有直接读取 +0x1BB0、+0x1C64、+0x140/+0x144 或 +0x1AA0。因此 `0x1828D1650 → 0x180045AC0` 不是已证实的 movement-record consumption。
- `0x18481A6A0` 写 +0x1BB0..+0x1BBC/+0x1C44/+0x1C64，但复用 Run36 call-xrefs 可确认其 callers 是 `0x1847C58C0` 与 `0x1847FD470`，属于 Advanced Shot Zone spatial processing，不作为通用移动命令 writer。
- 对 Run3 field-xref 按多字段交集筛选，锁定四个下一优先消费者：
  - `0x180107910`：读 +0x140/+0x1BB0，写 +0x1AA0，并设置 +0x1C64=0x71；其 +0x140 WRITE 是栈临时值，不是 current XY writer。
  - `0x1848BC3F0`、`0x1848E7EF0`、`0x1848EFBC0`：均交叉读取 current XY / target cache / movement record / state。
- 已新增报告第 7 节，记录 Run4 的反证与四个候选。
- workflow 已扩展上述四个 VA seeds，commit `6d6c73695311382ae23bb8d1d5b99754a67511cf`；Run 46263274771 已完成 Capstone scan，当前在 Ghidra 定向反编译阶段，Artifact 尚未核验。
- 当前 E3 已确认：同球员 +0x1BB0 作为输入进入 `0x1848B2CD0`，返回向量写回同球员 +0x1AA0，随后用于 match-level selection。仍没有任何已证实的 current XY / Unity Transform commit。
- 下一步读取 Run 46263274771 Artifact，分析四个候选的参数/对象基址、+0x1BB0/+0x1C64 状态分支、+0x1AA0 消费方式和下游调用；若无 physics/Transform 写回，继续从确切消费端向下追。

### 候选再分类（2026-11-29）

- `0x180107910` 虽读 +0x140/+0x1BB0、写 +0x1AA0 并设 +0x1C64=0x71，但复用 Run #36 / Run #8 call-xrefs 可见其调用 `0x1801691C0`（shot-event payload finalizer）、`0x18498D400`（shot-event clock/phase normalizer）和 `0x184709800`（movement-history sample updater）。因此优先按 shot-event / shot-payload 路径理解，不列为通用移动执行器；Run 46263274771 仍会核实其细节。
- 通用移动候选优先看 `0x1848BC3F0`、`0x1848E7EF0`、`0x1848EFBC0`，并根据反编译中的实际调用上下文再分类。

### 2026-11-29 增量：movement output buffer 边界已定位，caller tracing 进行中

- Run 46263274771 success；Artifact 15310689880，SHA-256 `fb554c1460a27a3baf6c517caaee871d57aa79c2524c337bc484591adafd177b`；报告 `FM27_27.1.1_LiveXYTargetCacheFieldReferences_Run46260000574_20261129.md` 第 8 节。
- `0x1848BC3F0` 是 tactical role/phase gate → spatial candidate vector 路径：调用 `0x1800A8F70` 与 `0x1848B2CD0`，返回 caller-owned 4-float vector；不写 current XY。
- `0x1848E7EF0` 是基于 current XY、target cache、related-player movement record 和 `+0x1C64` state 的布尔空间/行为门控；不写 current XY。
- `0x1848EFBC0` 是当前最关键的 output stage：读取 current XY、target cache、movement record 和 state，按条件将选中的 16-byte movement record 复制到 caller-owned `*param_5`，并生成其他 vector outputs；E3。它没有直接写 `+0x140/+0x144`，caller 尚未定位，不能称为物理/Transform commit。
- `0x180107910` 是 MATCH_PLAYER teardown/unregister 路径，清理 team/player registry、related-player links、active pointers/flags；不是 movement consumer。
- 新增 `scripts/ghidra/TraceNativeCallGraph.java`，用于导出直接 callers/callees。Workflow commit `6c4818cf44baea29a832b4473802ff1d4c647eb0`，Run 46263959158 正在执行，目标为 `0x1848EFBC0`、`0x1848BC3F0`、`0x1848E7EF0`、`0x1848B2CD0`、`0x1800A8F70`、`0x1848B68D0`、`0x1848A6E20`。
- 下一步：读取 callgraph Artifact，定位 `0x1848EFBC0` 的真实 caller；反编译 caller 并跟踪 `param_5` output buffer 到下一层消费者/物理写回。

### 2026-11-29 增量：direct caller 追踪工具修正，Run 46265851411 执行中

- Run 46263959158 success，Artifact 15311327622，SHA-256 `5f72967462d00c811a83266d27c25cf27c89561c664947d42134ef5355eebefc`。其 Ghidra decompilation 成功，但 `native-function-callgraph.tsv` 只有表头。原因是 Ghidra 项目采用 `-noanalysis`，ReferenceManager call references 未建立；该空文件不是无 caller 的证据。
- 新增 `scripts/engine_analysis/scan_native_direct_callgraph.py`（commit `e5a2722f3a47108eacdd16eb5c27e3123b84d5dd`）：解析 PE exception-directory runtime-function 边界，使用 Capstone 解码 x64 direct CALL rel32，导出精确直接调用边；不推断 indirect calls。
- workflow 已加入该扫描，并将 `0x1848EFBC0` 的 direct caller VAs 自动附加到 Ghidra decomp seeds。workflow commit `7e0c4bc2e986e2fd11fdbf8ba1353cb42953297f`。
- Run 46265851411：字段扫描成功；direct-call scan 成功；Ghidra 定向反编译仍在进行。Artifact 尚未上传，caller 数量、具体 caller VA/callsite 与反编译结果均待核验。
- 下一步：读取 Run 46265851411 Artifact，确认 `0x1848EFBC0` 的 direct caller 列表及调用参数；检查 `param_5` 对应的输出对象是否被写入 action/physics/Transform 层。若 direct callers 不存在或链路经 indirect dispatch，改查函数指针/虚表调用，不要将 direct-call 缺失误判为没有调用者。

### 2026-11-29 增量：EFBC0 direct callers 已闭合到三个上游 gate，下一步查 indirect dispatch

- Run 46265851411 success；Artifact 15312650831，SHA-256 `16c6bfeb7986a3284bf3f49fb85d32c8e0a8c6a9d94c9f69ab972ae63e87fefc`。
- Capstone direct-call graph 证明 `0x1848EFBC0` 有三个 callers：
  - `0x18485B2B0` @ `0x18485B769`
  - `0x184862CB0` @ `0x1848631B4`
  - `0x18487FE80` @ `0x184880A36`、`0x184880CA1`、`0x184880EC8`、`0x184882EEC`、`0x1848834EC`、`0x1848836DC`、`0x184883BED`
- `0x18487FE80`：角色/阶段/空间候选 gate，检查 player `+0x1C64)、role/phase fields 与候选 flag masks `0x111248`/`0x208924)，七处调用 EFBC0，并按 bool 返回接受候选或走 alternative gate。E3：候选 gate，不是物理/Transform commit。
- `0x18485B2B0`：状态/动作记录处理函数，初始化/写入 0xD0 输出记录，按阶段/时间/空间条件调用 EFBC0；失败时按类型字段分派到多个 action handlers。E3：状态/动作路径，非位置提交。
- `0x184862CB0`：时间窗/空间条件 gate，计算 current XY 与 match spatial anchor 距离后调用 EFBC0；失败走 fallback。E3：高层 gate，非位置提交。
- EFBC0 内部 direct calls：`0x1800A8F70` 两处（role/PI candidate aggregator），`0x1848B2CD0` 一处（target-cache candidate helper）。说明 tactical candidate aggregation 和 target-cache 计算汇入同一候选行为判断；不等同于已证明的运动执行。
- `0x18487FE80` 的 caller count 不能从 Run 46265851411 推断，因为该 run 的 target list 没包含它。Run 46266902145 已确认 `0x184865900` 在 `0x184866ACA`、`0x18486CEC4` 两处直接 CALL `0x18487FE80`；因此当前已闭合到直接上游函数，不再将其标为 indirect-only。
- Run 46266725903 的 Capstone direct-call scan 成功，但 Ghidra step 因缺少 `ghidra/` 目录使 `find` 在 `set -e` 下提前失败；已修正 workflow：commit `6699f6b342aaaed613aa6ca9d79b52e0787cbfbf`，加入 Java 21 setup 与 `mkdir -p ghidra`。修复版 Run 46266986981 queued。
- 新增 `scripts/engine_analysis/scan_native_function_address_refs.py`（commit `c24fa3ceae99d78ba275e02062ef9804bdddde32`），workflow `.github/workflows/fm27-indirect-movement-dispatch-trace.yml`（commit `a1546b82db5e79d37b42f87907519d99eac094a0`）；Run 46266902145 正在扫描 `0x18487FE80`、`0x18485B2B0`、`0x184862CB0` 的绝对 VA/RVA pointer slots 与 RIP-relative code refs。
- 下一步：读取 Run 46266902145 的地址引用 Artifact；同时读取 Run 46266986981 的 Ghidra parent decomp Artifact。先确定 `0x18487FE80` 的上游间接调度函数，再跟踪它的返回值/输出缓冲进入 action consumer。最终目标仍是 MATCH_PLAYER `+0x140/+0x144` live XY writer 与 physics/Unity Transform commit。

### 2026-11-29 增量：movement output 上游协调层候选与 parent trace retry

- Run 46266902145 success；Artifact 15312612542，SHA-256 `bf8cc39cd40a5fd8381f0e83e6986d4a09d0f05bd8e727c2c4a7196dd1f79330`。其 code refs 显示 `0x184865900` 直接调用 `0x18487FE80` 两处、`0x18485B2B0` 两处、`0x1848E7EF0` 两处；E2，当前共同上游协调函数候选。
- `0x18485B2B0` 的其他 direct callers：`0x184856010`、`0x18487BFE0`、`0x18487F990`、`0x1849812D0`；`0x184862CB0` caller 为 `0x18485CA40`。
- Absolute VA/RVA scan 仅发现三个目标各自的 RVA_DWORD 编码槽（位于 .xcode），不证明是 function-pointer table。直接代码引用已确认 direct callers。
- Run 46266986981 的 Ghidra 阶段因 workflow 中先 `mkdir -p ghidra`、后又执行 `mkdir ghidra` 导致失败；已修复为 `mkdir -p ghidra`。
- 修复 workflow commit `693f7cd742643b6388f0295c958bf736b51e9421`；Run 46267413018 已启动。它将定向反编译 `0x184865900`、`0x184856010`、`0x18485CA40`、`0x18487BFE0`、`0x18487F990`、`0x1849812D0` 及 caller seeds，并导出 `0x184865900` 的 direct callers。
- 下一步读取 Run 46267413018 Artifact，确认 `0x184865900` 是否为 per-player behavior/action coordinator，追踪它调用 gate/output builder 的参数和返回值；随后沿输出 buffer 到真正 action/physics consumer。不要把协调器候选直接命名为移动提交器。

### 2026-11-29 增量：0x184865900 已确认是 EFBC0 上游直接协调者

- Run 46266902145 success；Artifact 15312612542，SHA-256 `bf8cc39cd40a5fd8381f0e83e6986d4a09d0f05bd8e727c2c4a7196dd1f79330`。
- 已确认 direct CALL：
  - `0x184865900 → 0x18487FE80`：`0x184866ACA`、`0x18486CEC4`。
  - `0x184865900 → 0x18485B2B0`：`0x184868BB0`、`0x1848703CF`。
  - `0x184856010 → 0x18485B2B0`：`0x184856501`。
  - `0x18487BFE0 → 0x18485B2B0`：`0x18487C8B7`。
  - `0x18487F990 → 0x18485B2B0`：`0x18487FD03`。
  - `0x1849812D0 → 0x18485B2B0`：`0x1849829C5`。
  - `0x18485CA40 → 0x184862CB0`：`0x18485CAB6`。
- 复用 Run 46266691244 对 `0x184865900` 的 Ghidra decomp：该函数读取 player current XY `+0x140/+0x144)，更新 target cache `+0x1AA0..+0x1AAC)，按 role/phase/spatial 条件调用 `0x18487FE80`；若失败继续进行 related-player/target-cache 分支，并调用 `0x1848B2CD0` 等 helper。它也调用 `0x18485B2B0`。
- 当前 E3 静态主链：`0x184865900`（per-player XY/target-cache + role/phase orchestration）→ `0x18487FE80`（多分支 candidate gate）→ `0x1848EFBC0`（movement/target-cache candidate evaluation）→ `0x1800A8F70` + `0x1848B2CD0`。仍未证明输出进入 live XY writer / physics / Unity Transform。
- 更正前一轮误判：Run 46265851411 的 direct-call targets 没包含 `0x18487FE80`，所以当时“0 callers”无效；Run 46266902145 已证明它由 `0x184865900` 直接调用。
- Run 46266902145 的地址扫描没有发现 absolute QWORD function-pointer slots；`.xcode` 中 RVA DWORD 原始命中不是 pointer-table 证据。扫描出的 `IMM` 项是 direct CALL。
- 修复 parent trace workflow 的第二次失败原因：fallback 内重复执行 `mkdir ghidra`（目录已存在）；现已改为 `mkdir -p ghidra`。同一轮加入 `0x184865900` 为 target 与 caller seed，commit `dfc25d88186d562f86daaa21f8cd6e59f935a8bb`，新 run 待核验。
- 地址引用扫描器现已把 RVA DWORD 原始匹配与 absolute QWORD pointer candidate 分开标注，避免误将 code bytes 当函数指针表；相关脚本 commit `5dbe4624822969f39d964257e30b3daf23a9d044`。
- 下一步：读取新 parent trace Artifact，确定 `0x184865900` 的 direct callers；沿其返回值/输出参数继续追至 action consumer，再闭合 MATCH_PLAYER `+0x140/+0x144` 写回与 physics/Transform。

### 2026-11-29 增量：0x184865900 的两个直接上游已定位

- Run 46267413018 success；Artifact 15312514063，SHA-256 `ce0322f44fa7105193ffebc2d7417d3fdd0adba8afa6ab8d63b22da4f0cc0f43`。
- Direct CALL graph：
  - `0x180148310 → 0x184865900` @ `0x18014845C`。
  - `0x184856010 → 0x184865900` @ `0x18485628F`、`0x184856BE0)、`0x184859AC5`。
- `0x184856010` 是 match/player phase-state coordinator：按比赛时钟、player `+0x1C64`、role/phase、空间/related-player 条件调用 `0x184865900`；对返回值 2 更新 active/related player pointer 和状态字段；还调用 `0x18485B2B0`。
- `0x180148310` 是外层状态解码/dispatch：先调用 `0x1848EA3A0`，按状态码和 team/player flags 选择 `0x184865900` 或 `0x18485CA40`；后者调用 `0x184862CB0`。
- 当前 E3 静态主链：`0x180148310 / 0x184856010 → 0x184865900 → 0x18487FE80 → 0x1848EFBC0 → 0x1800A8F70 + 0x1848B2CD0`。这是目前最完整的外层状态 → role/phase → tactical candidate → target-cache/spatial gate 链；尚未闭合 live XY writeback / physics / Transform。
- Run 46267762126 已加入 `0x184856010`、`0x180148310` 作为 targets 和 caller seeds，当前执行中，目标是继续定位两个外层函数的 callers。
- Run 46267435765（修订后的地址引用扫描）success；Artifact 待读取。此前 Run 46266902145 的结果已证实 `0x184865900` direct CALL `0x18487FE80`（两个 callsites）和 `0x18485B2B0`（两个 callsites）；没有 absolute QWORD pointer slots，raw RVA DWORD 不作为指针表证据。
- 下一步：读取 Run 46267762126 Artifact，继续上溯 `0x184856010` / `0x180148310` 的 callers；检查 `0x184865900` 返回值 2 与 output/state buffers 的下游消费者。最终目标仍是找到 MATCH_PLAYER `+0x140/+0x144` 的真实写回和 physics/Unity Transform commit。

### 2026-11-29 增量：IP/OOP phase snapshot 选择已接到行为协调器

- 复用 Run 46267413018 Artifact 15312514063（`FM27-Movement-Output-Parent-Trace`），未重扫已完成函数；engine package SHA-256 `99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6`，game_plugin.dll SHA-256 `4781439443abfb4b8197de03f1bed5b76063c862d014cfe01c5f54d83c9875ee`。
- 新报告：`docs/reverse-engineering/FM27_27.1.1_PhaseBehaviorDispatcher_Run46267413018_20261129.md`。
- `0x180148310` 调用 `0x1848EA3A0` 取得阶段/状态字节；依据 team context `+0x718` 在 MATCH_PLAYER `+0x1278`（已确认 IP phase record）与 `+0x1350`（已确认 OOP phase record）之间选择记录。
- 对所选记录测试 bit 0：bit clear 时更新 `+0x20F0` 并调用 `0x184865900`；bit set 时调用 `0x18485CA40`。直接 CALL `0x180148310 → 0x184865900` 位于 `0x18014845C`。后者是已确认的 per-player role/phase/spatial coordinator。
- 证据等级 E3：IP/OOP snapshot selection 与两条行为分支入口存在静态直接数据流。bit 0 的 managed/UI 语义、状态值含义、两条分支行为差异仍未知；不得将 bit 0 命名为某个 PI/TI。
- Run 46267435765（Artifact 15312623705）对 `0x18487FE80`、`0x18485B2B0`、`0x184862CB0` 的地址引用扫描，只发现 RVA DWORD 原始命中及已知 direct CALL；没有 absolute QWORD function-pointer slot 证据。不能据此宣称已找到间接调度表。
- 已将 `0x180148310` 加入 direct-call scanner target/seed，workflow commit `23c36f06dff19e75a911f1a757222d2e3b754c6e`；Run 46267855520 当前 in progress，Artifact 尚未生成。该 run 用于寻找 `0x180148310` 的直接调用者。
- 下一步最高优先级：先核验 Run 46267855520；反编译它找到的 immediate caller，确认 `0x180148310` 是 match tick、phase scheduler 还是其他协调器；继续追 `0x184865900/0x18485CA40` 的输出到 movement/action consumer。并行映射 managed PI/TI enum/serialization 到 IP/OOP phase record。不得重扫 Run #56、Run #32–36 已完成函数或重新扫描全量固定偏移。
- 本轮未做动态比赛实验、未修改引擎二进制、未生成/修改 FMF；没有胜率结论。


### 2026-11-29 补充：bit-set 分支不是空 fallback

- 复用 Run 46267413018 Artifact 中 `0x18485CA40` 的完整反编译（未启动重复扫描），并补充至 PhaseBehaviorDispatcher 报告第 5 节。
- `0x18485CA40` 先复制 caller 提供的 0xD0-byte action/state record，再调用 `0x184862CB0`；按 team `+0x718` 选择 IP/OOP phase snapshot 并检查 bit 0。
- 它结合 match clock `+0xA3A`、record code `param_7+0x2D`、时间/空间门槛和 player state `+0x1C64`；一个窄分支将 record code 改为 `0x68`，并把 current position `+0x140..+0x14C` 复制到 caller-owned record。另更新 context `+0x599/+0x58C`。
- E3：bit-set branch 是独立的 action/state record processing 路径，不是空 fallback；但 code 0x68 的 UI 语义及 record 到 physics/Transform commit 尚未确认。


### 2026-11-29 增量：Run 46267855520 定位 phase dispatcher 的直接调用者

- Run 46267855520 success；Artifact 15313125835，下载 ZIP SHA-256 `156b7acf34a277bedc2598b09dea2790d4db4371ccb075b350c7a57ccfc48a35`。
- Capstone direct-call graph 确认 `0x184856010 → 0x180148310` 两个 callsites：`0x184859223`、`0x18485A137`。
- `0x184856010` 的反编译显示它是更高层 per-player behavior/action coordinator：多处调用 `0x184865900`；在状态/返回值条件满足时调用 `0x180148310`；还直接调用 `0x18485CA40`、`0x184862CB0` 等 role/phase/spatial helpers。读取 match clock `+0x154EC`、player state `+0x1C64`、current XY、phase snapshots 和 caller-owned output structures。
- E3：phase snapshot dispatcher 已连接到更大的 per-player behavior/action coordinator；该 coordinator 的 match-tick 上游 caller 仍未知，physics/Transform commit 仍未闭合。
- 已将 `0x184856010` 加入 direct-call scanner target/seed，workflow commit `1f0a7fb158cb3b94b6accf76f240256d647efb2f`；等待下一轮 Actions run/Artifact。
- 下一步：定位 `0x184856010` 的 direct callers，反编译 immediate caller 并追到 match tick/scheduler；之后继续追 action/output structures 的实际 consumer。不得将它的缺失 caller 结果从旧扫描误读为无 caller。

### 2026-11-29 增量：phase coordinator 的返回状态触发再 dispatch

- Run 46267855520 success；Artifact 15313125835，SHA-256 `156b7acf34a277bedc2598b09dea2790d4db4371ccb075b350c7a57ccfc48a35`。
- Direct CALL：
  - `0x184856010 → 0x180148310`：`0x184859223`、`0x18485A137`。
  - `0x184856010 → 0x184865900`：`0x18485628F`、`0x184856BE0)、`0x184859AC5`。
  - `0x180148310 → 0x184865900`：`0x18014845C`。
  - `0x184865900 → 0x18487FE80`：`0x184866ACA`、`0x18486CEC4`。
  - `0x184865900 → 0x18485B2B0`：`0x184868BB0`、`0x1848703CF`。
- `0x184856010` 的两个分支先调用 `0x184865900`；当返回值为 2 时，写入 related/active player pointer `param_8[0x13])、`param_8[0x18]=0xFFFFFFFF)、`MATCH_PLAYER+0x232C=current match clock`，随后调用 `0x180148310`。返回码 2 语义未确认，不可标记为“移动成功”。
- `0x180148310` 是状态解码/再 dispatch：调用 `0x1848EA3A0` 取状态，再按 flags 选择 `0x184865900` 或 `0x18485CA40`；后者调用 `0x184862CB0`。
- 当前 E3 状态机主链：`0x184856010 → 0x184865900 → 0x18487FE80 → 0x1848EFBC0 → 0x1800A8F70 + 0x1848B2CD0`。若 `0x184865900` 返回 2，则 `0x184856010 → 0x180148310 → 0x184865900/0x18485CA40`。
- 当前 Run 46267855520 的 target list 未包含 `0x184856010` 本身，因此它的 direct callers 尚未扫描。下一轮必须加入 `0x184856010` 为 target 和 caller seed，找出更上层 tick/update driver，并继续追 `param_8[0x13])、`param_8[0x18])、`+0x232C) 和 0xD0 output buffer。
- 最终目标不变：证明战术/角色/PI/TI 对 movement/action consumer 的因果影响，找到 MATCH_PLAYER `+0x140/+0x144` live XY 写回、physics integration 或 Unity Transform commit；不把 candidate gate/状态码当作物理移动证据。


### 2026-11-29 当前运行状态：Run 46268142526

- Workflow：`fm27-movement-output-parent-trace.yml`，Run #6，链接 https://github.com/eslaulau/FM27-Exporter/actions/runs/46268142526。
- 当前已完成：checkout、Java setup、native package SHA 校验、Capstone direct-call scan。
- 当前正在：Ghidra 定向反编译；目标包含 `0x184856010`，并将它的 direct callers 自动加入 decomp seeds。
- 截至本次 AI_CONTEXT 更新，run 仍为 `in_progress`，Artifact 尚未上传。不得声称 caller 已定位。
- 下一轮先核验该 run 的最终状态与 Artifact；若成功，读取 `0x184856010` 的 direct callers 和反编译结果，沿其上游定位 match tick/scheduler。


### 2026-11-29 增量：Run 46268142526 已完成，定位 match-level per-player loop

- Run 46268142526 success；Artifact 15313161424，Artifact ZIP SHA-256 `b093bcfa3cbb02151b3671ae47fa6b150bc1ef244aa66f0f13bec3c1be024240`。Workflow：https://github.com/eslaulau/FM27-Exporter/actions/runs/46268142526。
- 新报告：`docs/reverse-engineering/FM27_27.1.1_BehaviorCoordinatorParents_Run46268142526_20261129.md`。
- Capstone 确认 `0x184856010` 的四个 direct callers：`0x180096E00`（callsite `0x180096E80`）、`0x1842D7AC0`（`0x1842D7B5B`）、`0x18483A490`（`0x18483A81B`）、`0x184850710`（`0x184851333`）。
- 最高价值发现：`0x18483A490` 遍历 match context `+0x14648` 的 player pointer array，数量由 `+0x147F8` 控制；对每个符合条件的 player 准备 per-player 0xD0 movement/action record（来源 player `+0x1BB0`），调用 `0x18483B820`、`0x18483CDD0` 后进入 `0x184856010`。循环使用 match clock `+0x154EC)、IP/OOP phase snapshot `+0x1278/+0x1350)、current XY `+0x140/+0x144) 参与条件判断。
- E3：`0x184856010` 已连接到 match-level per-player update pass，不是孤立的本地 helper。仍未证明 `0x18483A490` 就是顶层 simulation tick，也未证明 0xD0 output 最终进入 physics/Transform。
- 其他 caller：`0x180096E00` 与 `0x1842D7AC0` 在行为协调后做 action-record post-processing/copy；`0x184850710` 是另一个 multi-player/related-player coordinator。
- 已将 `0x18483A490` 加入 direct-call target 与 Ghidra seed，workflow commit `015fbeafd2388306b6779297f6779c271c2bc788`；等待新 run 定位它的 callers。
- 下一步最高优先级：找 `0x18483A490` 的 immediate callers，判断它是否由 simulation tick/update driver 调度；随后追 0xD0 movement/action record 到真实消费端。禁止重复 Run 46268142526，禁止把 +0x1BB0 误称 live XY，禁止从静态 bit 直接推 PI/TI UI 名称或胜率。


### 2026-11-29 当前运行状态：Run 46268559972

- Workflow：`fm27-movement-output-parent-trace.yml`，链接 https://github.com/eslaulau/FM27-Exporter/actions/runs/46268559972。
- 目标：新增 `0x18483A490` 为 direct-call target 和 Ghidra seed，定位 match-level per-player loop 的直接调用者。
- 截至本次记录：native package SHA 校验已成功；Capstone direct-call scan 正在执行；Ghidra 反编译与 Artifact 上传待完成。
- Artifact 尚未生成，不得声称已定位 simulation tick/update driver。
- 下一轮先核验 Run 46268559972 最终状态和 Artifact，再反编译 immediate callers。不要重复 Run 46268142526。

### 2026-11-29 增量：0x184856010 的四个上游 player update drivers

- Run 46268142526 success；Artifact 15313161424，SHA-256 `b093bcfa3cbb02151b3671ae47fa6b150bc1ef244aa66f0f13bec3c1be024240`。
- `0x184856010` direct callers：
  - `0x180096E00` @ `0x180096E80`
  - `0x1842D7AC0` @ `0x1842D7B5B`
  - `0x18483A490` @ `0x18483A81B`
  - `0x184850710` @ `0x184851333`
- `0x18483A490` 遍历 `match+0x14648+index*8` player list；按球员 slot index 将各 player `+0x1BB0) 的 0xD0 record 复制到 batch output，调用 `0x18483B820)、`0x18483CDD0)、`0x184856010)，并依据 record `+0xB4) 状态分支。E3：player-list batch/update coordinator。
- `0x184850710` 遍历 `param_2+0x1B0+index*8` player list；读取/复制每个 player `+0x1BB0) record，再调用 `0x184856010)。E3：另一 player-list batch/update path。
- `0x180096E00`、`0x1842D7AC0` 都将 `player+0x1BB0) 交给 `0x18483B820)、`0x18483CDD0)，然后调用 `0x184856010)；根据 `+0xB4) 状态码继续处理 0xD0 records / event state。
- 当前已知状态链：`0x18483A490 / 0x184850710 / 0x180096E00 / 0x1842D7AC0 → 0x184856010 → 0x184865900 → 0x18487FE80 → 0x1848EFBC0 → 0x1800A8F70 + 0x1848B2CD0`。其中 `184856010` 返回状态 2 时会调用 `0x180148310` 再 dispatch。仍未证实 live XY/Transform commit。
- 最高优先级转向 +0x1BB0 的近端消费者：`0x18483B820)、`0x18483CDD0)、`0x184709800)。这些函数被多个 per-player update path 调用，且在进入 phase-state coordinator 前处理 movement record。
- Run 46268541425 已加入 `0x18483A490`、`0x184850710`、`0x1842D7AC0)、`0x180096E00` 的 direct callers scan；随后需要将上述三个近端 helper 加入定向反编译和 direct-call graph。
- 下一步优先看 `0x18483B820)/`0x18483CDD0` 的对象写入、参数来源和 downstream callees，判断是否更新 movement record、目标缓存、速度/加速度或 live XY。不要把 0xD0 record copy 或状态码当成移动提交。

### 2026-11-29 增量：player batch/update drivers 的直接上游

- Run 46268559972 success；Artifact 15313810477，SHA-256 `a476c54985cee070ab65c4358adf923e3c8fad35283733baca9eb7edebf5335a`。
- Direct CALL edges：
  - `0x18003FEF0 → 0x18483A490` @ `0x18003FFE6`
  - `0x1847DDD40 → 0x184850710` @ `0x1847DDF0C`
  - `0x1842D3910 → 0x1842D7AC0` @ `0x1842D558F`
  - `0x180096270 → 0x180096E00` @ `0x180096520`
- `0x18003FEF0)：检查 active player `+0x12E98)、match clock/phase，调用 `0x18483A490) 批量推进 player list，随后 `0x18005DBD0)、`0x180051820)。
- `0x1847DDD40)：初始化 0xD0-stride buffer，遍历 `+0x14648) player list，调用 `0x184850710)。
- `0x1842D3910)：重置 match context arrays，构建 player-pair records，调用 `0x1842D7AC0)、`0x1842D7DD0) 和 spatial/behavior helpers。
- `0x180096270)：遍历 `+0x138) player list，读取 current XY 与边界阈值，调用 `0x180096E00)。
- 当前四条 E3 静态 player-update branches 都汇入 `0x184856010)，但不能未经动态证据合并成单一 tick path。
- 新增 workflow `fm27-movement-record-helper-trace.yml`，Run 46268837005 正在定向反编译 `0x18483B820)、`0x18483CDD0)、`0x184709800) 及其 callers；该三函数是 +0x1BB0 record 的近端消费者/处理器。
- 下一步：读取 Run 46268837005 Artifact，确认 helper 对 `+0x1BB0) 的真实读写和下游 callees；同时继续追 `0x18003FEF0)、`0x1847DDD40)、`0x1842D3910)、`0x180096270) 的更上层 callers。最终目标仍是找到 live XY `+0x140/+0x144` writer 与 physics/Transform commit。


## 2026-11-29 最新增量：Run 46268837005 phase-record spatial consumer

- 已重新核对本文件及 PROJECT_STATUS、PROJECT_ROADMAP、ASSET_REGISTER、PROJECT_PROGRESS_LOG、CHAT_HANDOFF、逆向报告索引；当前研究基线仍为 FM27 27.1.1+2511875，game_plugin.dll SHA-256 `4781439443abfb4b8197de03f1bed5b76063c862d014cfe01c5f54d83c9875ee`，分析包 SHA-256 `99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6`。
- Run 46268559972 success；Artifact 15313810477，ZIP SHA-256 `a476c54985cee070ab65c4358adf923e3c8fad35283733baca9eb7edebf5335a`。direct callers：`0x18003FEF0 → 0x18483A490` @ `0x18003FFE6`；`0x1847DDD40 → 0x184850710` @ `0x1847DDF0C`；`0x1842D3910 → 0x1842D7AC0` @ `0x1842D558F`；`0x180096270 → 0x180096E00` @ `0x180096520`。四条 branch 汇入 `0x184856010`，但无动态证据证明它们同属一个 tick。
- `0x18003FEF0` 检查 active player `+0x12E98)、clock/phase，调用 `0x18483A490` 批量更新 player list，随后调用 `0x18005DBD0` 与 `0x180051820`。可称 outer player/match update orchestrator candidate，不可直接命名顶层 simulation tick。
- Run 46268837005 success；Artifact 15312848841，ZIP SHA-256 `546ffeb17730d84b4b0961382c61903da3783c2445567c59d392b3b6dfa99232`。新报告：`docs/reverse-engineering/FM27_27.1.1_MovementRecordPhaseSpatialConsumers_Run46268837005_20261129.md`。
- `0x18483B820` 读取 player-like `+0x1C64)、`+0x1BB8)、current XY，维护 `+0x20D0/+0x20D8` related-object list，并结合时间/空间/phase gates；未证明它写 live XY。
- `0x18483CDD0` 根据 team `+0x718` 选择 related player IP `+0x1278) / OOP `+0x1350) snapshot，消费 masks `0x1C/0x10/0x7C/0x60/0x248/0x124/0x6490/0x11248)；结合 current XY、related-player `+0x1BB0/+0x1BB4)、`0x1848B68D0` candidate-position helper、`0x1848B2CD0` target helper，更新 related context `+0x670) 与 player flags `+0x23E0/+0x23E1)。E3：phase-specific tactical state 已进入 spatial relationship/assignment decision path。各 mask UI 名称、`+0x670) 语义、输出是否提交 live XY/physics/Transform 仍未知。
- `0x184709800` 有大量 direct callers，传入对象和上下文不同；暂定 shared sample/position processing helper，必须逐调用点区分，不得一概称 movement integrator。
- 本轮无动态比赛实验、无 FMF 修改/生成、无胜率结论。
- 同步更新了 PROJECT_STATUS、PROJECT_ROADMAP、ASSET_REGISTER、PROJECT_PROGRESS_LOG、逆向 README、CHAT_HANDOFF，并新增本轮报告。

### 当前执行状态：Run 46269159762

- Workflow commit：`b8000bb7566f28f054dd919ac88f5891481e29c2`；Run：https://github.com/eslaulau/FM27-Exporter/actions/runs/46269159762。
- 在本轮结束前最后核验状态为 `in_progress`；任务包括扫描 `0x18003FEF0` 的 callers，并反编译 `0x18483B820`、`0x18483CDD0`、`0x184709800` 和选定上游函数。Artifact 未完成，不能声称结果已出。

### 下一轮最高优先级

1. 先核验 Run 46269159762 的最终状态与 Artifact；不要重复 Run 46268837005。
2. 追 `related_context+0x670`、`MATCH_PLAYER+0x23E0/+0x23E1` 的读/写消费者，判断它们代表什么 player relationship/assignment 状态，以及是否驱动后续行为。
3. 追 `0x1848B68D0/0x1848B2CD0` 输出在 caller-owned buffer / action record 中的后续消费；对象身份必须保持明确。
4. 继续从真实 MATCH_PLAYER `+0x140/+0x144` WRITE sites 追 physics/Transform commit；不得把 `+0x1BB0` record、target cache 或状态码当作 live position。
5. 对照 fm-ta catalog 与 IL2CPP serialization，逐项映射本分支所用 IP/OOP masks 的 UI PI/TI 名称；不重复已完成的角色/职责目录和编码研究。
6. 输入→行为→可观测结果链闭合后再做单变量动态比赛实验；E5 独立样本胜率验证仍未开始。旧 N1/N2/N8 不作为战术设计基线，不生成/修改 FMF。


## 2026-11-29 最新增量：Run 46269159762 已上溯至 match-level update orchestrator

- Run 46269159762 success；Artifact 15313476742，ZIP SHA-256 `9671615aec45a01bdadc5b2ad9d05005e3966e4c03951d39bf48731465b6e035`；Workflow https://github.com/eslaulau/FM27-Exporter/actions/runs/46269159762。
- 新报告：`docs/reverse-engineering/FM27_27.1.1_MatchUpdateOrchestrator_Run46269159762_20261129.md`。
- Capstone direct CALL 确认 `0x1847D6F60 → 0x18003FEF0` @ `0x1847D7B49`；Run 46268559972 已确认 `0x18003FEF0 → 0x18483A490` @ `0x18003FFE6`；Run 46268142526 已确认 `0x18483A490 → 0x184856010` @ `0x18483A81B`。当前静态路径：`0x1847D6F60 → 0x18003FEF0 → 0x18483A490 → 0x184856010`。
- `0x1847D6F60` 反编译显示：维护 match clock `+0x154EC)，遍历两队 player collections，按 `+0x23C6/+0x1C64) player state 和 IP/OOP phase snapshots `+0x1278/+0x1350) 建立 player subsets；在 clock/event-gated branch 调用 `0x18003FEF0`，随后调用 `0x1847DA350` 并写 clock `+0x154BC`。E3：match-level update/scheduler candidate。尚未找到 `0x1847D6F60` 自身 direct caller，未证明最外层 simulation tick 或准确 cadence。
- Run 46268837005 的 phase spatial gate 结论仍有效：`0x18483CDD0` 选择 IP/OOP record 并消费多个 masks，结合 current XY、related-player movement-record fields 和 `0x1848B68D0/0x1848B2CD0` 更新 related context/player flags；详见 `FM27_27.1.1_MovementRecordPhaseSpatialConsumers_Run46268837005_20261129.md`。不代表 live XY commit。
- 同步更新 PROJECT_STATUS、PROJECT_ROADMAP、ASSET_REGISTER、PROJECT_PROGRESS_LOG、逆向 README、CHAT_HANDOFF；新增 match update orchestrator 报告。

### 当前执行状态：Run 46269675716

- Workflow commit：`7ee953d7ed370cab947d20fe43cf48e90bcdb41f`；Run：https://github.com/eslaulau/FM27-Exporter/actions/runs/46269675716。
- 本轮最后核验状态为 `in_progress`。已将 `0x1847D6F60` 加入 direct-call target、caller seed 和 Ghidra decompile list，目标是找到它的直接上游并确认是否还有更外层 match scheduler。
- Artifact 尚未生成；不能声称已定位 top-level tick。

### 下一轮最高优先级

1. 先核验 Run 46269675716 的最终状态与 Artifact；不要重跑 Run 46269159762。
2. 若找到 `0x1847D6F60` caller，反编译 immediate parent 并确认其是否维护 match clock/phase 或驱动 simulation update；如果无 caller，先检查 target list/scan scope 是否完整，不可直接断言无 caller。
3. 并行追 `related_context+0x670`、`MATCH_PLAYER+0x23E0/+0x23E1` 的下游读写与 B68D0/B2CD0 输出消费。
4. 继续从 MATCH_PLAYER `+0x140/+0x144` 的真实 WRITE sites 找 physics/Transform commit；不要将 `+0x1BB0`、target cache 或状态码误作 live position。
5. 用 fm-ta catalog + IL2CPP dump 精确映射本分支 IP/OOP masks 的 managed PI/TI 来源；不要重做已完成的参数目录/角色职责目录。
6. 输入→行为→可观测结果链闭合后才设计单变量动态实验；E5 胜率验证未开始。旧 N1/N2/N8 不作为父版，不生成/修改 FMF。


## 2026-11-29 最新增量：Run 46269675716 上溯至大型 match context processor

- Run 46269675716 success；Artifact 15313242806；ZIP SHA-256 `6958c0152b95e585be234398abf9aa59b0916144a21262531d6f87d0813c9658`；Workflow https://github.com/eslaulau/FM27-Exporter/actions/runs/46269675716。
- 新报告：`docs/reverse-engineering/FM27_27.1.1_MatchUpdateParentAndSpatialConsumers_Run46269675716_20261129.md`。
- Capstone direct CALL 新确认 `0x1847C58C0 → 0x1847D6F60` @ `0x1847C6227`；此前已确认 `0x1847D6F60 → 0x18003FEF0 → 0x18483A490 → 0x184856010`。当前已证静态链：`0x1847C58C0 → 0x1847D6F60 → 0x18003FEF0 → 0x18483A490 → 0x184856010`。
- `0x1847C58C0` 是大型 match-context processor，decomp 显示维护/清理/重建 `+0x12EE0..+0x12F20` 附近动态数组，执行多种 match/team/player helpers 并调用 D6F60。当前 native direct-call scan 未发现 C58C0 的直接 caller；不能据此断言它无 caller，可能是 indirect CALL/JMP、virtual dispatch、callback 或超出扫描范围。它是当前 direct-call chain 的最上层已证节点，不是已确认 top-level simulation tick。
- 本轮加入 B2CD0/B68D0 target scan：`0x184709800 → 0x1848B2CD0` @ `0x1848B4A13`；`0x1848BC3F0 → 0x1848B68D0` @ `0x1848B6AC4`。结合 Run 46268837005，B2CD0/B68D0 由多个 caller 在不同上下文使用，必须按对象身份逐条追踪，不得统称 movement integrator/commit。
- 无动态比赛实验，无 FMF 修改或生成，无胜率结论。
- 已同步更新 PROJECT_STATUS、PROJECT_ROADMAP、ASSET_REGISTER、PROJECT_PROGRESS_LOG、逆向 README、CHAT_HANDOFF；新增报告。

### Run 46270344994 已完成

- Workflow commit：`d54bf941a10dec78b737ad9b09bfcec4eaf47a9f`；[Run 46270344994](https://github.com/eslaulau/FM27-Exporter/actions/runs/46270344994)。
- Run success；Artifact 15313513038，SHA-256 `3fed8abbe47249d50efcf563e7b60d4a93d42851c84d73c2d8737369084d2807`。新 caller、状态调度器和 target-cache 结果见本文件后续“最新增量”章节。当前活跃 run 已更新为 46273433077。

### 下一轮最高优先级

1. 首先核验 Run 46270344994 状态与 Artifact；不重复 Run 46269675716。
2. 若 C58C0 仍无 direct caller，使用 Ghidra reference search / absolute pointer scan / indirect CALL-JMP / vtable / callback 注册点确认其进入方式；direct-call scan 无 caller 不等于无 caller。
3. 逐 caller 跟踪 B2CD0/B68D0 的输入输出结构和同一对象数据流，判断是否到达 movement command 或位置写回。
4. 定位 MATCH_PLAYER `+0x140/+0x144` 的真实 WRITE sites，沿调用链追 physics/velocity/Transform；不要把 `+0x1BB0` action record 当成 live XY。
5. 对照 fm-ta catalog 与 IL2CPP serialization 精确映射 `0x18483CDD0` 消费的 IP/OOP phase masks 到 UI PI/TI；不要仅凭 bitmask 猜名。
6. 输入→行为→可观测结果链闭合后再开展单变量动态实验，随后 E5 独立样本胜率验证。当前没有足够证据生成/修改 FMF，也没有任何新胜率结论。


## 2026-11-29 最新增量：Run 46270344994 找到 match-state dispatcher，并确认 target-cache 写入者

- 已重新读取 AI_CONTEXT 与 PROJECT_STATUS、PROJECT_ROADMAP、ASSET_REGISTER、PROJECT_PROGRESS_LOG、逆向 README、CHAT_HANDOFF；本轮继续以 FM27 27.1.1+2511875 为静态逆向基线。
- Run 46270344994 success；Artifact 15313513038，ZIP SHA-256 `3fed8abbe47249d50efcf563e7b60d4a93d42851c84d73c2d8737369084d2807`；[Workflow](https://github.com/eslaulau/FM27-Exporter/actions/runs/46270344994)。
- 新 direct CALL：`0x1847C5350 → 0x1847C58C0` @ `0x1847C5450`。当前静态链扩展为 `0x1847C5350 → 0x1847C58C0 → 0x1847D6F60 → 0x18003FEF0 → 0x18483A490 → 0x184856010`。
- `0x1847C5350` 是按 match state/mode、clock `+0x154EC` 和状态字段 `+0x1556B/+0x1556C` 选择处理分支的 dispatcher；state 1 调 C58C0，之后更新 state 并遍历 callback/interface collection。E3：match-state scheduler/dispatcher candidate；其自身 caller 和最外层 simulation Tick 未证明。
- `0x1848B2CD0` 是 target-cache manager：可读取有效缓存 `+0x1AA0..+0x1AAF`；刷新时调用 B68D0 构造 16-byte candidate vector，写回 `+0x1AA0..+0x1AAF`，执行约束/平滑并设置 `+0x23E1=1`；`+0x23E0` 参与模式分支。该缓存不是 current XY。
- `0x1848B68D0` 读取 player-like `+0x140/+0x144` 作空间比较，构造 caller-owned 16-byte output vector；没有证明它直接写 MATCH_PLAYER current XY。
- 新报告：`docs/reverse-engineering/FM27_27.1.1_MatchStateDispatcherAndTargetCache_Run46270344994_20261129.md`。
- 同步更新 PROJECT_STATUS、PROJECT_ROADMAP、ASSET_REGISTER、PROJECT_PROGRESS_LOG、逆向 README、CHAT_HANDOFF。
- 当前活跃 Run 46273433077；workflow commit `0c9095c24cd795d6ea275ae48bb6aeebdb826574`；[Run](https://github.com/eslaulau/FM27-Exporter/actions/runs/46273433077)。native package verification 与 direct-call scan 已成功；field-offset scan 正在运行；Ghidra decompile/Artifact pending。该 run 新增 C5350 direct caller target，并扫描 offsets `0x140/0x144/0x1AA0/0x1AA4/0x1AA8/0x1AAC/0x1BB0`，将明确 WRITE 的 current-XY offset candidate functions 送入 Ghidra。
- 下一步：先核验 Run 46273433077；读取 C5350 callers 与 field-offset references；优先反编译对 `+0x140/+0x144` 有明确 WRITE 的函数，沿其调用链确认 MATCH_PLAYER 对象身份、物理/速度更新和 Unity Transform consumer。不得将 target cache、candidate output、`+0x1BB0` record 误称 current position commit。
- 无动态比赛实验、无 FMF 修改/生成、无胜率结论。旧 N1/N2/N8 仍不作为新战术父版。


## 2026-11-29 最新进度覆盖：Run 46273433077 已完成，宽泛 offset 扫描已废弃

- 已重新读取本文件以及 PROJECT_STATUS、PROJECT_ROADMAP、ASSET_REGISTER、PROJECT_PROGRESS_LOG、CHAT_HANDOFF；FM27 27.1.1+2511875 / `game_plugin.dll` 为当前分析基线。
- Run 46273433077 success；Artifact 15315137109；SHA-256 `2284aa0739dd14f95bf7e5fa533ce6b5180ef5ecdcbb5c0c4ec82d2b3ff49929`；[Run](https://github.com/eslaulau/FM27-Exporter/actions/runs/46273433077)。
- C5350 `0x1847C5350` 发现 16 个 incoming direct CALL sites / 9 个 distinct callers：`0x180C5CFF0`、`0x180E0A3B0`、`0x180E0B300`、`0x1828C1020`、`0x1828CBE50`、`0x1828CD300`、`0x1832240A0`、`0x183B2B020`、`0x184C28970`。
- 重点分流：`0x180E0A3B0/0x180E0B300` runtime match controller/update path；`0x183B2B020` match-clock/state-machine coordinator；`0x1832240A0` phase/event progression；`0x184C28970` context-specific event simulation；`0x180C5CFF0` 带 test-match/setup 特征。不得将它们直接合并为单一 top-level Tick；每条路径的 owner/cadence 尚待确认。
- 该 run 的 +140/+144 全模块 offset sweep 被证实噪声巨大（+140 11681 refs / 2063 writes / 1098 funcs），first-80 seed 仅按地址排序。已明确废弃该 writer seed 方法，且后续 workflow 删除全局 offset scan；不要再重复。
- 窄候选 position-field writer 仅用于定向确认：`0x1842D1EE0` @ `0x1842D214A`（16-byte +140 write）、`0x1847CC0C0` @ `0x1847CC183`（16-byte +140 write）、`0x1847CD7D0` @ `0x1847CD9E3`（16-byte +140 write）、`0x184BF1290` @ `0x184BF13B6`（scalar +140 write）、`0x184559D70` @ `0x18455A10B`（dword +144 write）。全部仍是 E1/E2 candidates，未证实写 MATCH_PLAYER live XY。
- 报告：`docs/reverse-engineering/FM27_27.1.1_MatchStateDriverCallers_Run46273433077_20261129.md`。
- 已同步更新 PROJECT_STATUS、PROJECT_ROADMAP、ASSET_REGISTER、PROJECT_PROGRESS_LOG、逆向 README、CHAT_HANDOFF。
- 当前唯一活跃 follow-up：Run 46274355467（最新 workflow commit `84c462e7f117a40f7f7ca203a3b8b497716549f7`；[Run](https://github.com/eslaulau/FM27-Exporter/actions/runs/46274355467)）。该 workflow 已删除宽泛 offset scan，只追九个 C5350 drivers 的 callers，并定向反编译五个 candidate writers/callers。native package 与 direct-call scan 已成功；Ghidra decompile 正在运行；Artifact pending。前一个 run 46274329112 因同 concurrency group 被后续 commit 正常取消，不使用其结果。
- 下一步：核验 Run 46274355467，分析九个 drivers 的上游调用者，判断哪个是 runtime owner、哪个是 match/event sub-simulation；同时检查五个 position writer candidate 的对象身份/读写语义。只保留证据相关工作，不再做无差别 field scan。
- 当前仍未证明最终 live XY/physics/Unity Transform commit，未完成 managed PI/TI serialization → IP/OOP masks 映射；未做动态单变量实验、未生成/修改 FMF、无胜率结论。


## 2026-11-29 最新突破：首次确认 MATCH_PLAYER 坐标样本写回（Run 46274355467）

- Run 46274355467 success；Artifact 15315851370；ZIP SHA-256 `d6287144b1de81f7fd96c73821b8c09200dab49db51a7e054b47c557f00015f0`；[Run](https://github.com/eslaulau/FM27-Exporter/actions/runs/46274355467)。
- `0x1847CD7D0` 是首个有对象身份与时钟/样本数据流支持的 MATCH_PLAYER current-coordinate writeback 候选（E3）：从 match context `+0x14ED8/+0x14EE0` 遍历 player pointers；读取 match clock `+0x154EC`；从 player `+0x180 + (clock%4)*0x20` 四槽样本或扩展 buffer `+0x170` 选取对应样本；写入 player `+0x140/+0x144/+0x148/+0x14C`，并更新 `+0x220/+0x228/+0x22A`。
- C58C0 在 callsite `0x1847C59F1` 先调 `0x1847D3650`，随后在 `0x1847C59F7` 调 `0x1847CD7D0`。CD7D0 的其他 direct callers：`0x180053380` @ `0x1800533C6`、`0x18007EB10` @ `0x18007EBFA`、`0x1800945C0` @ `0x18009466E`、`0x1842D3910` @ `0x1842D3A0A`。
- CD7D0 条件调用 `0x184709800` 更新 per-player sample/history storage；player loop 后调用多个 `0x1847CE1B0` 同步 team/player-associated sample tracks。D3650 的语义与样本源头尚待反编译。
- 新报告：`docs/reverse-engineering/FM27_27.1.1_MatchPlayerPositionWriteback_Run46274355467_20261129.md`。
- 重要区分：已确认 player object 内位置样本→`+0x140..+0x14C` 当前坐标字段写回；尚未证明这些字段随后进入 Unity Transform/physics/render final commit。
- 全模块 +140/+144 offset scan 已废弃；不再重复。位置写回证据来自对象数组、match clock、per-player sample buffer 与具体四分量写指令的闭环。
- 已同步更新 PROJECT_STATUS、PROJECT_ROADMAP、ASSET_REGISTER、PROJECT_PROGRESS_LOG、逆向 README、CHAT_HANDOFF。
- 当前 Run 46274820793（workflow commit `1add12c87f7cc3a0e85182ac7d2df46a25f55ba1`）正在执行；[Run](https://github.com/eslaulau/FM27-Exporter/actions/runs/46274820793)。该 run 已删除宽泛 field scan，收窄至九个 C5350 driver parents、五个 writer candidates 及战术下游相关节点。
- 下一步只需定向追 D3650/CE1B0 和 CD7D0 的不同调用上下文；随后回溯样本历史的真正行为生产者。当前仍未证明 Unity Transform/physics/render commit，也未完成 managed PI/TI→IP/OOP mask mapping、动态单变量实验与 E5 胜率验证。未修改/生成 FMF；无胜率结论。


## 2026-11-29 最新增量：Run 46274820793 已完成；下一轮仅追三个样本函数

- Run 46274820793 success；Artifact 15315509048；SHA-256 `5b8a9866797ca63a262c945f4613efea0ce2575687bbdb4383a7832e9fec9ce9`；[Run](https://github.com/eslaulau/FM27-Exporter/actions/runs/46274820793)。
- C5350 driver parent edges 已确认：`0x180C4A620/0x180EC4410 → 0x180C5CFF0`；`0x180E5C4C0 → 0x1828C1020`；`0x180C5D6A0 → 0x1828CBE50 → 0x1828CD300`；`0x18324F0C0 → 0x1832240A0`；`0x180885130/0x183B31190 → 0x183B2B020`；`0x1805D6F30/0x18324ECB0 → 0x184C28970`。runtime controller `0x180E0A3B0/0x180E0B300` 在 bounded graph 无 direct caller，不认定 top-level Tick。
- 对既有 `0x184709800` decomp 的新定向复核：在特定状态分支，按 team `+0x718` 选择 IP/OOP phase snapshot `MATCH_PLAYER+0x1278/+0x1350`，读取 bit 0，并据此选择传给 `0x1847B9BE0` 的上下文向量（player context `+0x200` 或 alternate vector）；后续还有 bit0 与 related-player geometry 联合改变 sample/assignment metadata 的分支。已证明 phase record bit 进入 spatial/sample behavior path；bit0 对应的 UI PI/TI 名称仍未知。
- 新报告：`docs/reverse-engineering/FM27_27.1.1_MatchDriverParentsAndPhaseSampleGate_Run46274820793_20261129.md`。
- 已同步 PROJECT_STATUS、PROJECT_ROADMAP、ASSET_REGISTER、PROJECT_PROGRESS_LOG、逆向 README、CHAT_HANDOFF。
- 当前唯一 active follow-up：Run 46275545632，workflow commit `1d8b6227433f2d9192a232e0c01b334d94af1f81`；[Run](https://github.com/eslaulau/FM27-Exporter/actions/runs/46275545632)。此 workflow 已收敛到五个直接相关函数：`0x1847C58C0`、`0x1847D3650`、`0x1847CD7D0`、`0x1847CE1B0`、`0x1847B9BE0`；只反编译这五个及其有限 direct callers，不再扫描其他 offset 或重做大范围 movement caller 列表。
- 下一步：核验 Run 46275545632；从 D3650 追样本准备，从 CE1B0 追后置 sample-track 更新，从 B9BE0 追 phase-bit 选定上下文的实际空间/行为作用。将结果接回已确认链 `IP/OOP snapshot → 184709800 phase bit → sample/history → 1847CD7D0 → MATCH_PLAYER+0x140..+0x14C`。
- 仍未证明 Unity Transform/physics/render 最终提交；bit0 UI 语义和其余 phase masks 未映射；动态单变量实验/E5 独立样本胜率验证未开始。未生成/修改 FMF，无胜率结论。


## 2026-11-29 最新增量：Run 46275545632 已核验；样本轨迹对象边界已纠正

- Run 46275545632 success；Artifact 15314929981；ZIP SHA-256 093c4d5fd0b88844c7c4d570a08e013249b9bd5abc3774b819a301db78b3ebad；Workflow https://github.com/eslaulau/FM27-Exporter/actions/runs/46275545632。本轮已实际下载并核验 SHA-256。
- 新报告：docs/reverse-engineering/FM27_27.1.1_SampleTrackUpdaterAndClockContext_Run46275545632_20261129.md。
- 0x1847C58C0 在 0x1847C59EC 先调用 0x1847D3650，随后在 0x1847C59F7 调用 0x1847CD7D0。
- 修正 D3650 语义：0x1847D3650 是 match-clock 驱动的比赛级状态/计时上下文更新器，读 clock +0x154EC、clock-keyed table +0x15250 和状态/RNG 字段，周期性更新 +0x129A0/+0x129A4 等标量；不是 per-player coordinate sample producer。字段足球语义未命名。
- 关键对象边界修正：0x1847CE1B0 的首参是 sample-track-like 对象，不是 MATCH_PLAYER。CD7D0 以 team/match track 对象指针（例如 context+0x153F0/+0x15350/+0x15358/+0x15360/+0x15368 派生对象的 +0x80）调用 CE1B0。CE1B0 使用自身 +0x100 四槽样本、+0xF0 扩展 buffer、+0x180/+0x188/+0x194 索引状态，将样本回填到 track 对象 +0xC0..+0xCC 和 +0x1A8/+0x1AA/+0x1A0；缺失样本时调用 0x184709800。这些偏移不可与 MATCH_PLAYER +0x180/+0x170 混同。
- CD7D0 对 MATCH_PLAYER 的独立路径仍然成立：player array context+0x14EE0，每个 player 从 +0x180 ring 或 +0x170 extended buffer 读取样本，写 +0x140/+0x144/+0x148/+0x14C 并维护 +0x220/+0x228/+0x22A。缺失样本时通过 0x184709800；随后另行更新多个 sample-track objects。
- 0x1847B9BE0 在本 Artifact 仍为 Ghidra FUNCTION_NOT_FOUND，但 Capstone direct-call graph 有 156 个调用点。不得据此推断语义或称其不存在。
- 已新增定向 workflow .github/workflows/fm27-phase-sample-producer-trace.yml 和 Ghidra helper scripts/ghidra/CreateAndDecompileNativeSeeds.java：只追 0x184709800/0x1847B9BE0 及有限 direct callers，并在 Ghidra 未识别函数时尝试 disassemble/createFunction。Workflow 已提交，Actions run 待核验。
- 当前下一步唯一最高优先级：核验 phase-sample-producer workflow；反编译 0x184709800 与强制创建的 0x1847B9BE0，追清 phase bit0 选择的向量如何产生 player/track sample。不要重复 D3650、CD7D0、CE1B0 主体反编译。
- 仍未证明 MATCH_PLAYER +0x140..+0x14C 到 Unity Transform/physics/render 的最终提交；phase bit0 UI PI/TI 名称未知；未进行动态单变量实验或 E5 胜率验证；未生成/修改 FMF，无胜率结论。


## 2026-11-29 最新突破：phase-gated sample synthesis 已接入 MATCH_PLAYER 扩展样本（Run 46277321661）

- Run 46277321661 success；Artifact 15317081127；ZIP SHA-256 ccda6a399d4b6ed75bcc1d1ff0d2e59de126b0fc36981597b701121099bba060；[Workflow](https://github.com/eslaulau/FM27-Exporter/actions/runs/46277321661)。已下载并核验 digest。
- 新报告：docs/reverse-engineering/FM27_27.1.1_PhaseGatedSampleSynthesis_Run46277321661_20261129.md。
- Ghidra forced-create helper 成功在 0x1847B9BE0 建立函数体（196 bytes）。函数签名为 float*、float* 输入，返回 16-bit lookup value；按两点 XY 差值乘轴向尺度，必要时 power-of-two normalize，再从 0x1858B6748 的二维表读取 16-bit direction code。周围逻辑以 0x168=360 环绕，证据支持 360-step heading/direction lookup；它不是运动积分器，也不是 PI/TI accessor。
- 0x184709800 已完整反编译并定性为 phase-aware time-indexed sample synthesizer/updater。在 CD7D0 调用上下文中首参为 MATCH_PLAYER+0x80；使用 sample state +0x180/+0x184/+0x188/+0x18C，extended buffer pointer +0xF0（即 MATCH_PLAYER base +0x170），更新当前样本字段 +0xA0..+0xBC（即 base +0x120..+0x13C），并在扩展缓冲区写 0x20-byte sample record：四个 32-bit 分量 +0x00..+0x0C、float +0x10、16-bit +0x14/+0x16、byte +0x18、packed metadata +0x19..+0x1F。
- 在关联对象 mode +0x2CE==4 的分支中，按 team +0x718 选择 IP snapshot +0x1278 或 OOP snapshot +0x1350，读取 bit0；bit0 与 related-context condition 决定传给 0x1847B9BE0 的方向参考向量（player auxiliary vector subobject +0x200 或 alternate preselected local vector）。返回 direction code 写入 sample record +0x16。E3：phase bit0 已连接到方向参考向量选择、方向量化及扩展样本记录的实际写入。
- 新闭环：IP/OOP phase snapshot bit0 → 0x184709800 vector select → 0x1847B9BE0 2D direction lookup → sample record direction metadata +0x16 → MATCH_PLAYER extended sample buffer +0x170 → 0x1847CD7D0 → MATCH_PLAYER current coordinate +0x140..+0x14C。
- 不得把 0x1847B9BE0 叫作“移动执行器”；它是二维方向查表/量化 helper。也不能把 phase bit0 命名成 pressing/run wide/hold position 等 UI 指令，UI serialization mapping 未完成。扩展样本 +0x170 writer 已证实；四槽 ring +0x180 的所有写入来源未全部确认。CE1B0 仍是不同 sample-track object updater。
- **当前最高优先级：** 追踪 player auxiliary vector（0x184709800 首参 subobject +0x200）及 alternate preselected vector 的真实写入/初始化来源；并用现有 IL2CPP dump + fm-ta catalog 将 phase bit0 映射到具体 managed PI/TI option。然后闭合 sample→runtime movement/physics/Transform consumer，最后做单变量动态实验。不要重扫 709800/B9BE0/D3650/CD7D0/CE1B0 主体。
- 仍无 Unity Transform/physics/render final commit 证据；未做 live toggle、独立比赛样本或胜率验证；未生成/修改 FMF，无胜率结论。


## 2026-11-29 当前 active follow-up：phase direction vector source trace

- 新 workflow 已提交：.github/workflows/fm27-phase-direction-vector-source.yml；commit 5789053a8530b3d78457407e1fdce999df781c7a；[Actions run 46278083279](https://github.com/eslaulau/FM27-Exporter/actions/runs/46278083279) 已启动，当前 direction-vector-source job 正在执行窄字段扫描（后续 direct-call trace 与 Ghidra decompile 尚待完成）。
- 本轮只扫描与 phase/direction vector 有关的窄字段：+0x200、+0x280、+0x1A0、+0x1278、+0x1350、+0x718；只反编译 +0x200/+0x280 写入候选、与 phase context 有交集者优先，以及 0x184709800/0x1847B9BE0 的有限直接调用者。不是全模块无差别 offset sweep。
- 目的：定位 0x184709800 选择的 player auxiliary vector（首参 subobject +0x200）和 alternate vector（match/team context object +0x1A0）的真实 writer/initializer，确认它们是否受角色/PI/TI输入控制。
- 等待 run 46278083279；完成后优先分析对象身份、写入值来源和上游战术输入，不重复 0x184709800/0x1847B9BE0 主体反编译。


## 2026-11-29 最新增量：方向向量 writer 候选筛选完成；VA/RVA 错误已纠正并重跑

- Run 46278083279 success；Artifact 15317270905；ZIP SHA-256 64e208c7403bdbf3851f5833231ad0033cbca26e92875958e851dfdfd6582076。窄字段扫描统计：runtime functions 144,876；candidate functions 5,726；decoded 5,726；confirmed memory operands 23,093。offset refs：+0x200 4,265、+0x280 8,318、+0x1A0 6,190、+0x718 1,820、+0x1278 1,219、+0x1350 1,076。
- 重要质量纠正：本轮 workflow 将扫描器输出的 function_rva 直接作为 VA 传入 Ghidra，导致 writer seeds 解析到错误地址空间；因此该 run 的 decompilation **不能用于确认向量 writer 语义**。不要引用其 `FUNCTION_NOT_FOUND_AFTER_CREATE` 结果作为函数不存在证据。
- 根据 TSV 原始访问记录，筛得值得优先验证的 writer/phase-overlap 候选（以下为 RVA，需加 ImageBase 0x180000000 转换为 VA）：RVA 0x481A6A0 写 +0x200 且同函数涉及 +0x1278/+0x1350/+0x718；RVA 0x47AD440 写 +0x1A0 且同函数涉及 phase refs、+0x200/+0x280；RVA 0x17D6260 写 +0x200/+0x280 且涉及 +0x718；RVA 0x2A10230 写 +0x280 且涉及 +0x1278；另有 RVA 0x854C90、0x225F2D0、0x297EB80、0x1C83270、0x1948F0、0x299E640 等候选。字段共现只是候选筛选，不代表语义/数据依赖已证实。
- 已新增 corrected workflow `.github/workflows/fm27-phase-vector-writer-decompile.yml`，commit 7a0a4e1c3dfe413c0e8e2a348dd8ad2dbb203ce4；使用正确 VA：0x18481A6A0、0x1847AD440、0x1817D6260、0x182A10230、0x180854C90、0x18225F2D0、0x18297EB80、0x181C83270、0x1801948F0、0x18299E640、0x180559860、0x18018C970、0x182302240、0x181CD9400、0x182A94950，以及已知样本调用者。修复 native package extraction loop 后触发新 run。
- 当前 active：Run 46278793177，workflow `FM27 phase direction vector writer decompile (VA-corrected, extraction-fixed)`，in progress（Ghidra 正在执行 corrected VA seeds）；[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46278793177)。下一步只检查该 run 的 Ghidra 函数创建/反编译结果，并追最强 writer 候选中的实际向量赋值来源。
- 不重复 Run 46278083279 字段扫描；不重扫 0x184709800/0x1847B9BE0 主体。仍未证明向量受具体 PI/TI 控制、phase bit0 UI 映射未知、无 Unity Transform/physics 最终提交证据、无动态实验或胜率结论、无 FMF 生成/修改。


## 2026-11-29 重要对象归属纠正：phase direction vectors 位于 nested context object

- Run 46278793177 success；Artifact 15317725291；ZIP SHA-256 `7d7c966abfbeacf710098f7d1cf268e103f7103a6beadaf8b8145247d25613e5`；[Workflow](https://github.com/eslaulau/FM27-Exporter/actions/runs/46278793177)。
- 新报告：`docs/reverse-engineering/FM27_27.1.1_PhaseDirectionVectorWriterCandidateAudit_Run46278793177_20261129.md`。
- 29 个 corrected-VA seeds 中 27 个完成反编译；0x18297EB80 因 instruction overlap 失败，0x18299E640 timeout。两项均为 Ghidra 工具限制，不代表函数不存在。
- **纠正此前 Run 46277321661 段落中的对象标签：** 0x184709800 的 param_1 是 MATCH_PLAYER+0x80 sample subobject；param_1+0xE0 提供 context pointer，param_1+0xE8 提供 associated player/context object。lStack_220=context pointer；lVar18=*(lStack_220+0x153F8) 指向 nested context object。方向参考向量位于该 nested object 的 +0x1A0 和 +0x200，**不是 MATCH_PLAYER/subobject +0x200**。不得再称为 player auxiliary vector。
- 在 0x184709800 的 mode +0x2CE==4 分支中，按 associated object/team +0x718 选择 IP snapshot +0x1278 或 OOP snapshot +0x1350，读取 bit0；bit0 与 context +0x15560 及 related-player condition 共同决定选择 nested +0x1A0 或 +0x200。selected vector 进入 0x1847B9BE0，方向 code 写 sample record +0x16。UI PI/TI 语义仍未知。
- 0x1847AD440 消费 nested +0x1A0 vector array（slot stride 0x60）进行空间候选 gate；0x18481A6A0、0x18003FEF0、0x1800408D0、0x1800644B0 也提供相关 consumer context。本轮没有确认 nested vector writer/initializer。
- 排除两个明显误报：0x1817D6260 的 +0x200 写入来自新分配对象初始化；0x18018C970 的 +0x200 是 clone struct 中的 byte state field。offset 共现不等于对象身份。
- 新增 object-anchored workflow：`.github/workflows/fm27-context-direction-vector-writer-trace.yml`；当前 active Run 46280162500：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46280162500)。该 run 扫描 context +0x153F8 pointer 与 nested +0x1A0/+0x200/+0x278/+0x27C，筛选 pointer writers 和同函数 nested-vector writers，并追 selected candidates 的 direct callers。
- **下一步唯一最高优先级：** 核验 Run 46280162500；以 `MATCH_PLAYER+0x80 → +0xE0 context pointer → +0x153F8 nested object` 为对象身份锚点，找到 +0x1A0/+0x200 向量真实 writer/initializer，追赋值源和上游输入。然后验证其是否受 formation/role/duty/PI/TI 控制。不要重扫 709800/B9BE0 主体或做无差别 offset sweep。
- 仍未完成 managed PI/TI serialization → phase bit mapping；未证明 vectors 由具体战术输入控制；未证明 Unity Transform/physics final commit；无动态单变量实验、无 E5 胜率结论；未生成/修改 FMF。


## 2026-11-29 新进展：nested context spatial reference object lifecycle 已闭合到 helper

- Run 46280162500 success / Artifact 15317389095 / SHA-256 `e86401a4eac4ce095982723cc15ac8d12a28028c56e7d9d47f98177976c7cb1f`。
- Run 46280772925 success / Artifact 15317647388 / SHA-256 `c4dde05a13bae36b6e4a416e73e101ea61509e8a46d9c2384106b23f62859f8c`。
- 报告：`docs/reverse-engineering/FM27_27.1.1_NestedContextSpatialReferenceLifecycle_Run46280162500_46280772925_20261129.md`。
- 对象生命周期：0x184C045E0 分配 0x3B0 bytes nested object，调用 0x184C04C20(new,context)，写入 context+0x153F8；0x184BFECC0 调用 cleanup 并释放 pool object。
- 0x184C04C20 thunk target 0x1977A07B0 在构造时调用 0x184C04DA0(new_object+0x1A0)；0x184C038C0 thunk target 0x197798300 调用 0x184C039C0(nested+0x1A0) 处理 versioned stream/serialization。0x184C03540 在 +0x153F8 null 时触发构造并随后调用 stream path。
- 结构解释更新：nested +0x1A0 是一组 0x60-stride spatial reference records 的起点；+0x200 很可能是第二条记录（+0x1A0+0x60），不是另一个独立向量。证据：0x1847AD440 用 player slot *0x60 索引；0x1847BAC10 在 +0x1A0/+0x200 间选择并计算 XY delta/heading；0x184709800 phase gate 也在两者间选择。记录总数和字段布局仍待 helper decomp。
- 候选误报控制：0x184BF1290、0x18003E4E0、0x1800F8050、0x1801A5210、0x1847BAC10 的偏移共现不构成目标记录写入证据；后几者主要为消费者/候选处理路径。
- 当前 active Run 46281074280：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46281074280)。workflow `.github/workflows/fm27-context-spatial-record-array-init.yml` 只反编译 0x184C04DA0、0x184C04D60、0x184C039C0 和有限交叉核验函数。
- **下一步唯一最高优先级：** 拆解 0x184C04DA0 的记录数组构造，0x184C039C0 的 stream 字段读写，以及它们调用的具体 helper；确定记录的值来自静态默认值、match setup、还是可变战术/球员输入。随后再映射到 formation/role/duty/PI/TI。不得猜测 UI 语义。
- 未证明具体 PI/TI 输入映射、未证明记录由战术 UI 直接改变、未证明 Unity final commit；无动态单变量实验/胜率结论；无 FMF 生成/修改。


## 2026-11-29 最新：spatial reference record array layout 已由 initializer 确认

- Run 46281074280 success；Artifact 15317727659；SHA-256 `31d6b8a055ef0dc53627b01d305906345259c05e117ca996ff87536b5440f6cd`。
- 报告：`docs/reverse-engineering/FM27_27.1.1_SpatialReferenceRecordArrayLayout_Run46281074280_20261129.md`。
- 0x184C04DA0 的 param_1=nested+0x1A0；清零 0xD0 bytes 后设置 relative +0xD0/+0xD8/+0xE0。由此确认两条相邻固定 0x60-byte records：record0 nested+0x1A0..+0x1FF；record1 nested+0x200..+0x25F；清零区额外覆盖 0x10 bytes。
- nested +0x270/+0x278 是消费者读取的 bounds-like constants；+0x280 初始化为两个 -1.0f sentinel。具体物理/UI 名称未知。
- 0x184C039C0 对 nested+0x1A0 子对象执行 stream operations（vtable +0x28），并调用 0x180182AB0(stream,nested+0x260) 与 0x180182B50(nested+0x1A0,stream)。record nonzero values 尚未定位。
- 当前 active Run 46281472696：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46281472696)。workflow `.github/workflows/fm27-spatial-reference-record-source-decompile.yml` 只反编译 0x180182AB0、0x180182B50、0x184C056A0、0x184C04DE0、0x184C03950、0x184C03CE0 和有限上下文函数。
- **下一步最高优先级：** 拆 stream helpers，确定两条空间记录的非零值来源；检查 match setup helper 是否把 formation/role/PI/TI 输入转成这些记录。只有看到字段来源和写入链后再映射 UI 名称。
- 未证明任何具体 PI/TI/formation/role 影响；未证明 Unity final commit；无动态单变量实验/胜率结论；无 FMF 生成/修改。


## 2026-11-29 最新：spatial record stream layout 已拆解，下一步追调用者和值来源

- Run 46281472696 success；Artifact 15318486534；SHA-256 `94ab4604553827246be1faa61a840596d48133521c473ea538e1cf0860e92423`。
- 报告：`docs/reverse-engineering/FM27_27.1.1_SpatialReferenceRecordStreamLayout_Run46281472696_20261129.md`。
- record0 = nested+0x1A0，record1 = nested+0x200；各 0x60 bytes。每条记录包含六组 3-component 32-bit values，组步长 0x10。0x180182B50 处理 record0；0x184C039C0 处理 record1。另有 nested+0x260 三分量字段由 0x180182AB0 处理；+0x270..+0x284 为 bounds/state。
- 六组字段的语义未知；record0/record1 的 team/side/phase 对应关系未知。禁止直接解释成六名球员、六个阵型位置或两种战术阶段。
- stream helper 使用 vtable +0x28 传输 32-bit 字段；这是 serialized field path，不等于已找到 tactical UI source。0x184C056A0 等 match setup helpers 尚未给出 formation/role/PI/TI 写入链。
- 当前 active Run 46281869342：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46281869342)。workflow `.github/workflows/fm27-spatial-record-lifecycle-callgraph.yml` 只扫描指定 constructor/serializer/setup/stream targets 的 direct callers；不重做 offset scan。
- **下一步最高优先级：** 定位 stream interface 的 concrete implementation/owner，追 0x184C039C0 的输入数据源；同时检查 0x184C04DA0/0x184C039C0 的其他 direct callers，找出非零记录值由谁写入。只有源头闭合后再映射 formation/role/duty/PI/TI。
- 无具体 UI 指令映射、无动态单变量实验/胜率结论、无 Unity final commit、无 FMF 生成/修改。


## 2026-11-29 最新：spatial record constructor/stream direct callers 已闭合

- Run 46281869342 success；Artifact 15318263951；SHA-256 `2b843853dac91f87747e1119d7c3f1c3ba61723f68583f37b638ceaaca4acf94`。
- 报告：`docs/reverse-engineering/FM27_27.1.1_SpatialRecordLifecycleCallerGraph_Run46281869342_20261129.md`。
- Direct call graph：0x184C04DA0 唯一直接调用者为 0x1977A07B0（nested object constructor target）；0x184C039C0 唯一直接调用者为 0x197798300（nested stream target）；0x184C03540→0x184C038C0→0x184C039C0。0x180182AB0 和 0x180182B50 仅由 0x184C039C0 调用。
- 0x184C03540 有 13 个直接调用者（完整列表在报告）。它们是下一步定位 stream owner 的最小 caller 集。
- 当前 active Run 46282202987：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46282202987)。workflow `.github/workflows/fm27-spatial-record-stream-caller-decompile.yml` 反编译这些 callers、0x1828D3D80、0x18454B090 和核心 stream/context functions。
- **下一步最高优先级：** 从 13 个 callers 找出传给 0x184C03540 的 param_2 stream interface 实例，定位 vtable slot +0x28 的具体实现，判断其输入来自 match setup、tactic configuration、save/load 或其他数据源；再追非零空间记录的写入来源。
- 无具体 formation/role/duty/PI/TI 映射、无动态单变量实验/胜率结论、无 Unity final commit、无 FMF 生成/修改。


## 2026-11-29 最新：spatial record stream caller 已拆解，正在定位 stream vtable

- Run 46282202987 success；Artifact 15318781552；SHA-256 `0216d0f34180cf696a48e377c37ee32032240ce6f4071031a689ba00530d0615`。
- 报告：`docs/reverse-engineering/FM27_27.1.1_SpatialRecordStreamCallerAudit_Run46282202987_20261129.md`。
- 19 个目标函数全部反编译。0x184C03540 的 13 个 direct callers 均将 stream object/wrapper 传入统一 context serialization/loading path。
- 0x1807E67C0 通过 0x1800C62B0、0x180F3F7E0、0x181497AD0、0x181497AF0 构造 stream wrapper，检查 0x2E706B6D（little-endian bytes `mkp.`），再调用 0x184C03540。该签名只作为字节证据，不能据此认定为 tactic file。
- 其他 callers：0x180C67B80、0x180E09020、0x180E0B620、0x180E0DFC0、0x1822B7830、0x1822BA360、0x1828188C0、0x1828C2280、0x1828C4D80、0x1828CCDF0、0x1918F2DE0；0x180C5CFF0 单独标记 test/setup-oriented。
- 当前 active Run 46282546960：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46282546960)。workflow `.github/workflows/fm27-spatial-record-stream-wrapper-decompile.yml` 反编译 stream factories/wrappers。
- **下一步最高优先级：** 从 0x181497AF0 / 0x181497AD0 / 0x180F3F7E0 等确定 stream object vtable，解析 vtable slot +0x28 的 concrete implementation，并追到底层 buffer/data owner；判断 spatial record values 是否来自 tactic config、match setup、save/load 或其他输入。
- 不推断 `mkp.` 为战术文件；无具体 PI/TI/role/formation mapping、无动态实验/胜率结论、无 Unity final commit、无 FMF 修改。


## 2026-11-29 最新：stream wrapper vtable 定位完成，正在解析 slot +0x28

- Run 46282546960 success；Artifact 15318582966；SHA-256 `a568cd04dc73c797ef06e35490668bcf7920831ae090cbfc8dd1247a406ea277`。
- 报告：`docs/reverse-engineering/FM27_27.1.1_SpatialRecordStreamWrapper_Run46282546960_20261129.md`。
- 0x180F3F7E0 thunk target 0x189EB8930 创建 stream wrapper，vtable 指针为 0x184C3FDC8，底层 stream pointer 存于 wrapper +0x18。
- 0x181497AF0 与 0x184C039C0 都经 vtable slot +0x28 传输字节；前者用于 header fields，后者用于空间记录数据。slot concrete target 尚未确认。
- 当前 active Run 46282925711：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46282925711)。新增 Ghidra script `scripts/ghidra/DumpVtableSlotsAndDecompile.java`，读取 vtable 0x184C3FDC8 的 +0x10/+0x18/+0x20/+0x28/+0x30/+0x38/+0x40 目标并反编译。
- **下一步最高优先级：** 解析 slot +0x28 的 concrete implementation、wrapper 的 underlying stream source、以及 buffer data owner；之后追空间记录非零值是否来自 match setup/tactic config/save data。不要推断 `mkp.` 文件语义。
- 无具体 formation/role/duty/PI/TI mapping、无动态实验/胜率结论、无 Unity final commit、无 FMF 修改。


## 2026-11-29 最新：stream wrapper read implementation 已确认

- Run 46282925711 success；Artifact 15318941803；SHA-256 `6c521005dd77f113348f07b18f8b5397007c715c13f78cb99a0ba6ab82670130`。
- 报告：`docs/reverse-engineering/FM27_27.1.1_StreamWrapperVtable_Run46282925711_20261129.md`。
- wrapper vtable 0x184C3FDC8：+0x10→0x1801EE3E0 cursor getter；+0x18→0x180F3F8A0 seek；+0x20→0x1801EE3F0；+0x28→0x180F3F830 bounded memory read。
- 0x180F3F830 通过 underlying vtable +0x10 取 buffer length、+0x08 取 base address，按 wrapper+0x20 cursor 拷贝并推进。
- 0x1807E67C0 创建的 underlying object vtable=0x184CA69A8；object+0x10 接收 descriptor param_3+0x20 的 buffer pointer；object+0x18 接收 descriptor param_3[6] 的 length。具体 descriptor owner 未知。
- 当前 active Run 46283253829：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46283253829)。workflow `.github/workflows/fm27-spatial-record-buffer-source-trace.yml` 解 underlying vtable +0x08/+0x10 getters，并追 0x1807E67C0 direct callers。
- **下一步最高优先级：** 找出 descriptor param_3 的来源和 buffer owner，判断其字节是否来自 match setup、tactic config、save/load 或其他数据。不要将 `mkp.` 签名直接解释为 tactic 文件。
- 无具体 formation/role/duty/PI/TI mapping、无动态实验/胜率结论、无 Unity final commit、无 FMF 修改。


## 2026-11-29 最新：底层 buffer descriptor 已确认；主线转向 phase snapshot writers

- Run 46283253829 success；Artifact 15319605011；SHA-256 `4a665ff0abe07855526fb7f5ecc2446eb2196a98a40c442ced36456800e5395a`。
- 报告：`docs/reverse-engineering/FM27_27.1.1_SpatialRecordBufferSourceTrace_Run46283253829_20261129.md`。
- underlying vtable 0x184CA69A8：+0x08→0x1807E7E30 返回 object+0x10 buffer pointer；+0x10→0x1807E7E40 返回 object+0x18 length；+0x18→0x1800E85E0 no-op。0x1807E67C0 将 descriptor param_3+0x20 和 param_3[6] 写入这两个字段。direct incoming callgraph empty，可能是 indirect callback/registry；该通用 stream path 暂时封存。
- **主线重新聚焦战术状态字段**：MATCH_PLAYER+0x1278/IP snapshot 与 +0x1350/OOP snapshot。复用 Run 46278083279 的既有 xref scan，最高信号 writer candidates：
  - RVA 0x6BB00→VA 0x18006BB00：11 次 +0x1278 writes；
  - RVA 0x6FFF0→VA 0x18006FFF0：11 次 +0x1350 writes；
  - RVA 0x72B20→VA 0x180072B20：同时写两个字段；
  - RVA 0x2AF75C0→VA 0x182AF75C0：动态索引写 +0x1278；
  - RVA 0x33E5060→VA 0x1833E5060：mask update +0x1278。
- 当前 active Run 46283638508：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46283638508)。workflow `.github/workflows/fm27-ip-oop-phase-snapshot-writer-trace.yml` 反编译这些 writers、phase consumers 和有限 direct callers；不重做 offset scan。
- **下一步最高优先级：** 确认这些写入是否落在 MATCH_PLAYER 对象，拆解 11-write snapshot initializer 和 dynamic-index bitmask writers，再沿上游找 role/duty/PI/TI 数据来源。不要把 +0x1278/+0x1350 或 bit0 直接映射成 UI 选项。
- 无具体 formation/role/duty/PI/TI mapping、无动态单变量实验/胜率结论、无 Unity final commit、无 FMF 修改。


## 2026-11-29 最新：spatial record buffer descriptor path 已确认；direct caller 解释已纠正

- 报告：docs/reverse-engineering/FM27_27.1.1_SpatialRecordBufferDescriptorPath_Run46283253829_46283980630_20261129.md。
- Run 46283253829 success；Artifact 15319605011；SHA-256 4a665ff0abe07855526fb7f5ecc2446eb2196a98a40c442ced36456800e5395a。
- Run 46283980630 success；Artifact 15318789736；SHA-256 3e9f167c65496dded62b3a70afeb9f09b993aaf31e09b44062522fe8eaf386c0。
- **必须更正先前 callgraph 说明：** scan_native_direct_callgraph.py 的 OUT_CALL 是 selected target function 发出的调用；IN_CALL 才是该 target 的 direct caller。Run 46283253829 的 graph 对 0x1807E67C0 有 19 条 OUT_CALL、0 条 IN_CALL，caller-seed file 为 0 bytes。因此此前把 19 个 OUT_CALL 说成 loader callers 是错误的，不能继续沿用。
- 0x1807E67C0 param_3 descriptor：+0x10 buffer pointer，+0x18 length；param_3[0..7] 是附加 metadata。创建 descriptor object（vtable 0x184CA69A8，object+0x10 pointer、+0x18 length）；0x180F3F7E0 创建 stream wrapper（vtable 0x184C3FDC8，wrapper+0x18 持有 descriptor）；wrapper +0x28 → 0x180F3F830 bounded read。Descriptor vtable +0x08/+0x10 getters 分别返回 object+0x10/+0x18。
- 0x1807E67C0 检查 little-endian 0x2E706B6D (mkp.) header 后调用 0x184C01BA0 取得 match-context object，再调用 0x184C03540(context,stream,...)；随后进入 0x1807E6610 downstream cache path。mkp. 仅是签名字节，不可直接称为 tactic file。
- 0x1807E6610 维护 +0x40/+0x48 两个 0x1E10 cache slots，调用 0x1807FAAB0；这不是 descriptor producer。
- 当前 active Run 46284143210：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46284143210)，通过 Ghidra references 找 0x1807E67C0/0x184C03540/0x1807E6610 的 code/data/function-pointer refs；Run 46283638508：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46283638508)，追 IP/OOP phase snapshot writers/consumers。
- **下一步优先级：** 先解析 loader entry 的 code/data xrefs（直接调用扫描无法覆盖 indirect/function-pointer dispatch），找 param_3 descriptor creator 和底层 buffer owner；并行解析 phase snapshot writer，确认 phase bits 的写入来源。随后把真实来源与 spatial record 结构连接起来，再映射 formation/role/duty/PI/TI。
- 仍无具体 UI PI/TI/role/formation mapping，无动态单变量比赛实验/胜率结论，无 Unity final movement commit，无 FMF 生成/修改。


## 2026-11-29 最新突破：team IP/OOP 11-slot tables → MATCH_PLAYER phase snapshots

- 报告：docs/reverse-engineering/FM27_27.1.1_IPOOPTeamSlotToMatchPlayerSnapshot_Run46283638508_20261129.md。
- Run 46283638508 success；Artifact 15319063619；SHA-256 \`b15797188c83dfe4bc704c890637cd861af7b364d9fbbd74054a2414b4f8dff5\`。
- IP source table = team/tactical object +0x1938，11 records，stride 0x48。每条 record +0x00 dword 写入 MATCH_PLAYER +0x1278/+0x12C0；record +0x40 qword 写入 +0x12B8/+0x1300。
- OOP source table = team/tactical object +0x1C58，11 records，stride 0x48；OOP remap = +0x1FBC。record +0x00 dword 写入 MATCH_PLAYER +0x1350/+0x1398；record +0x40 qword 写入 +0x1390/+0x13D8。
- 0x18006BB00 = IP bulk propagation；0x18006FFF0 = OOP bulk propagation；0x184C26A00 = paired refresh orchestrator；0x180072B20 = per-player refresh, reads player slot +0x23F1 and team object pointer +0x298.
- 0x184709800 之前已证明读取 MATCH_PLAYER +0x1278 或 +0x1350 的 bit0，并根据 team context +0x718 选择 phase branch。现在两套字段的上游来源已连接到 team 11-slot tables。
- Direct callers: 0x18006BB00/0x18006FFF0 are called by 0x180069A30, 0x180092BB0, 0x184C26A00. 0x180072B20 has multiple player refresh callers.
- **项目方向推进：** 这比 serialized match-context stream 更接近真实战术输入。下一步必须解析 team slot record +0x00/+0x40、+0x22D8..+0x22E4 compact role/duty IDs、0x18492ED70/0x18484EDB0/0x1800C5580 helpers，并追 tactic manager/PI manager 上游写入者。
- 当前 active Runs 46284925285 和 46284918853：workflow .github/workflows/fm27-tactical-instruction-decision-trace.yml 已扩展 snapshot writers、paired refresh、slot helpers、caller context，并新增 scan_native_match_player_fields.py 对 team/player tactical fields 做定向扫描。
- 不把 +0x00 bit0 直接命名为 UI instruction；不把 +0x40 qword 直接命名为 role/duty，需 converter/field writer 证明。
- 无动态干预、无单变量比赛实验/胜率结论、无 Unity final commit 证明、无 FMF 生成/修改。


## 2026-11-30 持续推进：已触达 tactical instruction/role 原始链

- 高信号报告：docs/reverse-engineering/FM27_27.1.1_IPOOPTeamSlotToMatchPlayerSnapshot_Run46283638508_20261129.md。Run 46283638508 / Artifact 15319063619 / SHA-256 b15797188c83dfe4bc704c890637cd861af7b364d9fbbd74054a2414b4f8dff5。
- 已确认 11-slot IP/OOP source tables 到 MATCH_PLAYER phase snapshots 的桥：IP table +0x1938, stride 0x48；OOP table +0x1C58, stride 0x48, remap +0x1FBC。Bulk writers 0x18006BB00/0x18006FFF0；paired refresh 0x184C26A00；per-player refresh 0x180072B20。
- 当前 tactical trace Run 46284925285：https://github.com/eslaulau/FM27-Exporter/actions/runs/46284925285。已完成 focused team/player field scan（scan_native_match_player_fields.py），正在执行 TraceTacticalInstructionDecision.java。扩展 seeds 包含 0x18006BB00、0x18006FFF0、0x184C26A00、0x180069A30、0x180092BB0、0x18492ED70、0x18484EDB0、0x1800C5580、0x1800C1900、0x18006C530、0x180071CE0，以及 tactic/PI manager、role/duty converters 和 behavior gates。
- duplicate Run 46284918853 已因 concurrency group 被取消；以 Run 46284925285 为有效 run。
- buffer loader function-pointer xref workflow：Run 46285304580：https://github.com/eslaulau/FM27-Exporter/actions/runs/46285304580，已修复 Ghidra ReferenceIterator traversal；正在分析 0x1807E67C0 / 0x184C03540 / 0x1807E6610 的 code/data refs。此前 Run 46284143210 已被后续修正版 run 取代并取消。
- 下一步优先级：从 46284925285 产物确认 +0x1938/+0x1C58 记录内部字段、compact role/duty IDs +0x22D8..+0x22E4 的读写者与 converters，并追源表的上游 writer。只把已闭合的数据流映射到 UI PI/TI/角色/职责；不做未经验证的 UI 命名。
- 未做动态单变量 match intervention；无胜率结论；无 FMF 修改。


## 2026-11-29 新增：team slot +0x40 qword → role/duty compact fields bridge

- 报告：docs/reverse-engineering/FM27_27.1.1_TeamSlotRoleDutyBitfieldBridge_Run46284925285_20261129.md。
- Run 46284925285 success；Artifact 15319663376；SHA-256 9689bf7188a926b9429d9906faaca853e0b3d8da0cd98bf30ace2b839cffadda。
- IP table record +0x40（team +0x1978 + slot*0x48）经 0x18006BB00/0x180072B20 复制到 MATCH_PLAYER +0x12B8/+0x1300；OOP record +0x40（team +0x1C98 + mapped_slot*0x48）经 0x18006FFF0/0x180072B20 复制到 +0x1390/+0x13D8。
- 已知 0x180103A10 的 role/duty writer 将相同 phase-specific carrier qwords 转成四个 compact IDs：IP role mask 0x3FB7B49A90FDEFF → 0x180104760 → +0x22D8；IP duty mask 0x6E00000（bit0x22 特殊分支）→ +0x22DC；OOP role mask 0x3FFBF81FFFFF → 0x1801043B0 → +0x22E0；OOP duty mask 0x406E00000 → +0x22E4。Run34 与 RoleDutyCompactIds TSV 已完整记录 enum/compact mapping；不重复该研究。
- **边界：** 已证明源表 qword 和 role/duty carrier destination 的对象字段连接；0x18484D320/0x184969440 对 0x180103A10 的具体传入指针身份仍要在下一轮 caller decompile 中闭合，不能夸大为全部参数来源已完全闭合。
- record +0x00 dword 仍是独立 phase snapshot（IP +0x1278 / OOP +0x1350），0x184709800 消费 bit0 选择空间参考向量；不得与 +0x40 role/duty qword 混为一谈。
- 0x182B57BA0 的 0x48-stride instruction collection / two-byte option pairs / static lookup / per-player helper chain 是 PI/TI 高价值候选，但 category/option → UI mapping 未证实。
- 当前 active Run 46285846965：https://github.com/eslaulau/FM27-Exporter/actions/runs/46285846965，专门 decompile team table source writers/builders 及其 callers。Run 46285304580 的 loader xrefs 是次优先级分支。
- 下一步：闭合 +0x1938/+0x1C58 源表 writer 和 0x18484D320/0x184969440 参数来源；解析 0x182B57BA0 的 lookup tables/callers，映射 PI/TI；再跟到 behavior consumers。无动态 match intervention、无胜率结论、无 FMF 修改。


## 2026-11-30 最新进展：team IP/OOP tactical slot mutation 已找到

- 报告：`docs/reverse-engineering/FM27_27.1.1_TeamTacticalSlotMutationAndConsumption_Run46286369330_20261130.md`。
- Run 46286369330 success；Artifact 15319923280；SHA-256 `81c0e32de198b250002f3132839d8933ee4e4b01f9d807a18262102a611e950a`。
- IP table base team+0x1938；OOP table base team+0x1C58；两者均 11 records，stride 0x48。record +0x00 是 selector/key dword，record +0x40 是 64-bit option/role-duty carrier。
- 0x184848060 = IP slot mutator，allowed mask 0x3FB7B49A90FDEFF；0x1848484F0 = OOP slot mutator，allowed mask 0x3FFBF81FFFFF。两者 param_3 pair-list 按 0x10 stride：selector dword at +0, qword option mask at +8；匹配 selector 后写 record+0x40。未匹配时按 selector/category fallback rules 生成 bits。每个 slot 按 base+slot*0x48。
- 0x18484D320 消费 IP table；0x184969440 消费 OOP table，后者按 MATCH_PLAYER+0x23F1 映射当前 player 到 slot，读取 selector/qword。0x180069A30 将 reset、normalization 和 consumers 编排在 tactical refresh path。
- 0x1800773F0 / 0x18007DBA0 分别对 IP/OOP qword +0x40 执行 constrained bitfield normalization/propagation。
- 已有 Run 46284925285 的链继续成立：+0x40 qword 经 IP/OOP refresh 写入 MATCH_PLAYER phase-specific fields，再由 0x180103A10 转为 compact role/duty IDs。当前新增了 qword 进入 table 的 pair-list contract；仍需闭合 param_3 pair-list 的 producer 和具体 manager/caller 参数来源。
- 当前 active Run 46287380710：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46287380710)，decompile mutator callers 0x1800982C0、0x181BCA6D0、0x1828AB4C0、0x1834690B0、0x18012D9C0、0x181BCE1A0、0x1828AB8B0 等，并追 pair-list producer。次级 active Run 46285304580：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46285304580)，追旧 spatial loader 的 indirect refs。
- **下一步最高优先级：** 解析 0x184848060/0x1848484F0 的 param_3 pair-list 由谁构造、具体 caller object 身份、selector IDs 从哪里来；然后把 selector/qword bits 逐项映射到 UI enum/display string，再连接 behavior consumers。不要凭位掩码猜 PI/TI 名称。
- 目前没有完成每个 bit 的 UI PI/TI/role 标签映射；无动态单变量 match intervention、无胜率结论、无 Unity final commit 证明、无 FMF 生成/修改。


## 2026-11-30 最新：compact role selector → per-slot option scoring 已确认

- 报告：`docs/reverse-engineering/FM27_27.1.1_RoleSelectorConversionAndPerSlotOptionScoring_Run46287380710_20261130.md`。
- Run 46287380710 success；Artifact 15320627192；SHA-256 `3e0478d31450b1cc8656ea9a54799cb219be2863546c068f93bef18954d2c570`。
- 0x181BCA6D0（IP）与 0x181BCE1A0（OOP）接收 11 个 signed bytes，有效域 -15..+11；两者通过 27-entry lookup at 0x184F1A9FC 将每个 byte 转成 32-bit selector dword，写入各自 0x48-stride records 的 +0x00。
- IP records base = param_1+0x118；OOP records base = param_1+0x438。IP 后续 per-slot 0x1800982C0；OOP 后续 per-slot 0x18012D9C0。两者按 selector 构建 allowed option-bit set，校验/重建 record +0x40 qword。
- 0x1828AB4C0 逐 slot 查找 player/role object，通过 virtual method +0x678 获取 scoring context，枚举 selector 允许的 bits，对每个候选调用 0x181C50090，保留最高分并写回 record +0x40。此为 score-based per-slot option selection 的静态证据；具体 bit 语义待映射。
- 与此前 Run 46284925285 结果连接：team IP/OOP +0x40 carrier → MATCH_PLAYER phase-specific fields → 0x180103A10 → compact role/duty IDs。当前链条已经覆盖 compact selector、slot allowed mask、option scoring、player phase fields；仍须闭合这些 manager object 与 team tactical object 的身份，以及 selector/option bits 到 UI labels 的映射。
- 当前 active Run 46287888083：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46287888083)。workflow `.github/workflows/fm27-role-selector-lookup-callers.yml` 导出 0x184F1A9FC 27-entry lookup table，并反编译 0x181BCA6D0 / 0x181BCE1A0 direct callers，寻找 11-byte input producer。
- **下一步最高优先级：** 读取 lookup 27 项实际值；追两个 converter 的上游 caller，识别输入 11-byte array 的构造来源；将 selector dword 与已知 compact role/duty enum 对照；再解析 0x181C50090 的评分特征/参数和 option bit 对应的行为消费端。不要先猜 UI role/PI/TI 名称。
- 无动态单变量 match intervention、无胜率结论、无 Unity final commit 证明、无 FMF 生成/修改。


## 2026-11-30 最新：27-entry selector lookup 与 paired IP/OOP input record 已确认

- 报告：`docs/reverse-engineering/FM27_27.1.1_RoleSelectorLookupAndPairedInputProvenance_Run46287888083_20261130.md`。
- Run 46287888083 success；Artifact 15320661757；SHA-256 `fd338450e54e7f94e250d9f5de7c9a846ce4166e63c19b30fefb2e283affbf5c`。
- 0x184F1A9FC 的 27-entry dword lookup 已从 DLL 提取；signed input domain -15..+11，index=value+15。完整值表在 report。输出是 selector bitfield，不能直接命名为 UI role。
- 0x180645370 处理 0x30-byte-stride source records；同一记录包含 IP 11-byte selector input at +0x10 和 OOP 11-byte input at +0x1B，分别调用 0x181BCA6D0(local,record+0x10,...) 和 0x181BCE1A0(local,record+0x1B)。这确认 IP/OOP selector arrays are paired within one source record。
- 其他输入路径：0x1800975C0 选择候选 11-byte array 后调用 IP converter；0x181BCA2A0 manager initializer 调 converter；0x183C17190 从 manager tree 取 input；0x1802B1B00 经过 type/key-gated structured decode (0x1821493B0) 产生 11-byte local data，再传 IP converter。raw constants 0x74616354/0x636f6d70/0x70727479/0x4D644454 仍只记录数值，不先解读为文件格式标签；外层 container/caller 尚未闭合。
- 0x1828B51C0 是 option scoring orchestrator：param_4 调 0x1828AB4C0，param_5 调 0x1828AB8B0；具体 scorer 0x181C50090 仍待解析。
- 当前 active Run 46288363318：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46288363318)。workflow `.github/workflows/fm27-role-option-scorer-parser.yml` 定向 decompile scorer、IP/OOP selectors、orchestrator 和 structured parser helper。
- **下一步最高优先级：** 拆 0x181C50090 的评分特征/参数，理解 0x1828AB4C0/AB8B0 如何将 selector 转成具体 option bit；追 0x180645370 paired record 的外层 owner与 0x1802B1B00 parser caller；随后映射 enum/string/UI labels 和 behavior consumers。
- 无具体 UI role/duty/PI/TI label mapping，无动态单变量 match intervention、无胜率结论、无 Unity final commit 证明、无 FMF 生成/修改。


## 2026-11-30 最新：IP/OOP role-option scoring algorithms 已分离

- 报告：`docs/reverse-engineering/FM27_27.1.1_IPOOPRoleOptionScoringAlgorithms_Run46288363318_20261130.md`。
- Run 46288363318 success；Artifact 15321062849；SHA-256 `7117f5a6d8729b9779f0090ad3cd8d60338c8c11f11f45b042a6d3ed4db38feb`。
- 0x1828B51C0 以 param_4/param_5 分别触发 IP 0x1828AB4C0 和 OOP 0x1828AB8B0；不是同一算法的两个 mask 版本。
- IP 0x1828AB4C0 枚举 selector 允许的 58 个候选 bits，每个候选调用 0x181C50090(player/role context, selector, candidate qword, ..., mode=2, scoring context)，选择最高分并写入 slot +0x40。
- 0x181C50090 由 selector-dependent rating lookup (0x181758940/0x181758FE0)、可选 0x181003950 suitability、多个 player metadata/trait fields、selector-mask adjustments 组合评分；param_10 是可选 trace collector。具体虚函数属性名/系数需继续拆。
- OOP 0x1828AB8B0 不调用 0x181C50090；它读取 11-slot player mapping、用 vtable +0x678 获取 candidate contexts、通过 0x181003950(mode=2)比较 suitability，排序/解决 slot conflict，再生成 OOP +0x40 carrier qwords。
- 0x1802B1B00 的 type/key-gated structured branch 经 0x1821493B0 构建 11-byte input 并交给 IP converter；raw constants 0x74616354/0x636f6d70/0x70727479/0x4D644454 暂不赋予文本/FourCC 含义，外层格式/文件身份未证实。
- 当前 active Run 46288907410：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46288907410)，workflow `.github/workflows/fm27-role-suitability-score-components.yml` 定向拆 0x181003950、0x181C67680、0x181758940/0x181758FE0、0x1818602F0、0x180103A10。
- **下一步最高优先级：** 解析 IP scorer 的底层 rating/suitability components 和 OOP ranking shared function；映射 score inputs to exact attribute/enum fields；再把 selector and option bit 对应到 UI names 和 actual behavior consumers。保持 IP/OOP 分开分析。
- 无具体 UI PI/TI label mapping、无动态单变量比赛干预/胜率结论、无 Unity final commit 证明、无 FMF 生成/修改。


## 2026-11-30 最新检查点：role suitability scorer components 已拆解（Run 46288907410）

- 报告：`docs/reverse-engineering/FM27_27.1.1_RoleSuitabilityScoreComponents_Run46288907410_20261130.md`。
- Run 46288907410 success；Artifact 15321630500；ZIP SHA-256 `8f2dbfaaee3b6e8f844cd35e35f88a20e8627d8f201f69ae33d48b8dac4b4df8`。
- `0x181758940(attribute_context, selector_mask)`：枚举 0x1..0x4000 的 one-hot bits，将置位 bit 映射至属性索引 0..14，取被选属性中最高 byte 值对应索引。它是 selector→attribute-index max selector，不是 role-name lookup。
- `0x181758FE0(attribute_context,index,mode=1)`：读取选中属性值；索引 6/7/8/9/11/13 等存在关联属性阈值修正（20、17 等），说明部分属性存在 linked-attribute cap/adjustment。15 个属性的名字/顺序仍未映射。
- `0x181C50090`：IP candidate scoring routine。param_2 selector mask；param_3 optional comparison context；param_4 additional mode; param_6 candidate scoring mode; param_7 role/player context; param_10 optional trace collector。以 0xDC 为初始 factor，使用 0x181758940/0x181758FE0 的选中属性；调用 0x181003950 产生 suitability-like scores并按 mode 比较/混合；再应用 context virtual attributes IDs 0x42/0x3B/0x41/0x3E/0x3F、selector mask groups 0x1B00/0x19B6C/0x11248/0x8924、context rank 与 relation-list adjustments；最后输出 1..200 bounded score。不是简单线性加权和，原始 IDs/常量尚未语义映射。
- `0x181C67680`：独立 suitability comparator，调用两次 0x181C50090，结合虚函数 +0x48 的候选 rating、selector-selected attribute 和 mask group 做比值/差异修正；语义名尚未证实。
- `0x1818602F0`：先查 param_1+0xA8 显式 byte-key→rank lookup；无命中时对 raw keys 0x18/0x19/0x04/0x01 执行 context-dependent fallback，输出小 rank 值。不可先标为 role/PI/TI。
- IP/OOP 算法分离保持：IP 0x1828AB4C0 枚举允许 option bits 并调用 0x181C50090；OOP 0x1828AB8B0 走 0x181003950 suitability + conflict resolution，不调用 IP candidate scorer。
- **当前检查点：** Run 46288907410 已完成并分析，尚无新 active run。下一步最高优先级是有限定向追踪： (1) 15-byte attribute context 的 constructor/population 与 enum/string metadata；(2) virtual attribute IDs 与 selector mask bits 的 enum mapping；(3) 0x1818602F0 的 +0xA8 lookup population/key source；(4) IP/OOP option bits 的下游 behavior consumers。完成这些映射后才进入单变量动态比赛干预。
- 禁止重复 broad offset scan；不猜 UI labels；不声称胜率提升；不生成/修改 FMF。
- 本检查点无动态单变量比赛实验、无 measured win-rate、无 Unity final commit proof。


## 2026-11-30 最新：selector → 15-slot suitability profile 内部路径已确认

- 报告：`docs/reverse-engineering/FM27_27.1.1_RoleSuitabilityRatingProfileAndScoreComponents_Run46288907410_20261130.md`。
- Run 46288907410 success；Artifact 15321630500；SHA-256 `8f2dbfaaee3b6e8f844cd35e35f88a20e8627d8f201f69ae33d48b8dac4b4df8`。
- 0x181758940 将 selector dword 的有效 bits 映射到 15-entry profile index，并选择 profile byte rating 最大的索引；0x181758FE0 根据 index 读取 profile +0x08..+0x16 的 byte ratings，部分字段有条件邻接值合并/阈值处理。
- 0x181C50090：player/role vtable +0x340 → profile pointer → 0x181758940 → 0x181758FE0 → base score；可选调用 0x181003950 并结合 player metadata/traits/context adjustments。
- 0x181003950 是 IP/OOP shared suitability evaluator，mode2 使用 player virtual +0x40 candidate-specific rating，另有 age/player state/competition/context adjustments，结果 1..200。OOP 0x1828AB8B0 用它比较候选；IP 0x181C50090 用作 score component。
- 0x181C67680 是 IP alternate score path；0x1818602F0 是 metadata key/value resolver。
- 重要字段边界：selector dword at slot +0x00 → profile category/index；option qword at +0x40 → role/duty bit carrier；compact IDs at MATCH_PLAYER +0x22D8/+0x22DC/+0x22E0/+0x22E4。不得因数值位重叠把 +0x00 selector 按 RoleDutyCompactIds.tsv 解码。
- 当前 active Run 46289445355：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46289445355)，workflow `.github/workflows/fm27-suitability-profile-producer-trace.yml` 追 vtable +0x340 profile producer、15-byte profile constructor/field sources，以及 0x181003950 callers。
- **下一步最高优先级：** 找出 profile 15 个 byte fields 的 producer 和语义；确认 vtable +0x40 candidate rating method的实际类/字段来源；随后把 profile/selector 和 +0x40 option qword 与 UI enum/behavior consumers 连接。
- 无具体 UI role/PI/TI label mapping、无动态单变量比赛干预/胜率结论、无 Unity final commit 证明、无 FMF 生成/修改。


## 2026-11-30 会话核对：恢复上下文并确认两条未完成研发任务

- 本轮按本文件协议重新核对 `PROJECT_STATUS.md`、`PROJECT_ROADMAP.md`、`ASSET_REGISTER.md`、`CHAT_HANDOFF.md`，并复核最近逆向报告；没有重做已完成的 scorer、selector lookup、role/duty compact mapping 或 movement target-cache 扫描。
- 复核 Run 46288907410 报告：15-slot profile selector 映射、`0x181758940` / `0x181758FE0` 字段读取、`0x181C50090` IP 评分路径已确认；15 个 profile byte 的生产者/语义仍未知。
- Run 46289445355（`fm27-suitability-profile-producer-trace.yml`）状态核验为 in_progress。Native package 校验和 Ghidra 定向反编译步骤已成功，正在执行 profile/suitability helper direct-call trace；尚无 Artifact，不能报告新反编译发现。
- 在最近提交列表发现并核验更直接覆盖 UI 指令映射的 Run 46289739916（`fm27-instruction-option-tables.yml`）。它提取 33-entry 与 17-entry instruction option lookup tables 的步骤已完成；当前 Ghidra 正在反编译 `0x182B57BA0`、PI manager `0x183793740`、loader 和已知 PI/role candidate gates；caller graph 与 Artifact 尚未完成。此任务直接对应 PI/TI option → native application path，优先级高于继续扩展角色评分函数。
- Run 46240706565（历史 shot-outcome run31）已确认 success，Artifact 15302047678；其结果已在既有报告中，不作为本轮新发现，也不重跑。
- 本轮没有新完成的引擎反编译证据、没有动态比赛干预/胜率结果、没有生成或修改 FMF。两个当前 active run 的结论均保持“待 Artifact 核验”。
- 下一步：先读取 Run 46289739916 Artifact，解析 33/17 项 lookup table 与 `0x182B57BA0` 的 0x48-stride instruction collection / two-byte option pairs / per-player application helpers，按实际 caller 和对象身份连接 UI PI/TI option 到 team/player records；再读取 Run 46289445355 Artifact，映射 15-slot profile producer 与 virtual `+0x40` candidate-rating source。之后只补齐二者共同缺失的 option-bit → behavior consumer，不重复已经完成的 compact role/duty 与 score consumer扫描。


## 2026-11-30 并行任务：PI/TI option mapping 已启动

- 当前 active Run 46289739916：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46289739916)，workflow `.github/workflows/fm27-instruction-option-tables.yml`。
- 既有 Run 46284925285 已反编译 0x182B57BA0：它遍历 0x48-byte instruction records 和 2-byte instruction/option pairs；检查静态表 VA 0x185055108（33 entries，stride 0x18）与 VA 0x1850554F8（17 entries，stride 0x18）；按 instruction ID/option ID 调用 0x1828BED60、0x1828BDF20、0x1828BEA20、0x1828BD9C0。
- Run 46289739916 将导出这两张表的 record pointers/counts/list contents，并重新定向反编译 applier、per-player helpers、PI/TI manager 0x183793740/0x183795150 和 behavior candidate gates 0x184813B90/0x1800A8F70 等。
- 并行 active Run 46289445355：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46289445355)，追 15-byte suitability profile producer/field sources。
- **下一步 PI/TI 主线：** 把 instruction ID + option ID pair 通过静态允许列表映射到具体 per-player helper 写入字段，再连接 candidate behavior gates 和 verified UI strings/enums。不要把 table index 直接命名为 UI PI/TI。
- 无动态实验/胜率结论，无 FMF 修改。


## 2026-11-30 会话增量：Run 46289445355 已完成并分析

- Run 46289445355 success；Artifact 15321028466，SHA-256 `9c6e9d9599bb28989f1e66cf7be74757e471322bc487726b9f1ec73a9453ce37`；分析包 SHA-256 `99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6`。
- 新报告：`docs/reverse-engineering/FM27_27.1.1_SuitabilityProfileProducerTrace_Run46289445355_20261130.md`。
- 18 个指定 native seeds 全部成功 Ghidra decompile；Capstone direct-call graph 输出成功。
- 新增确认：`0x1816A6BF0` 是额外 profile-dependent score consumer：virtual `+0x340` 获取 profile，调用 `0x181758940` / `0x181758FE0`，再与 `0x181003950`、`0x18166B6C0` 和后续 virtual adjustment 组合，score 中间值 clamp 1..200 后乘 base factor。它有六个 direct callers：`0x1825CC020`、`0x1825FF270`、`0x182F56BA0`、`0x182F57DB0`、`0x182F5AE90`、`0x183147780`。这些 callers 的 object/vtable identities 未解。
- `0x181758940` 与 `0x181758FE0` 分别在本次 target callgraph 中出现 20/16 个 direct call sites，说明 profile helper pair 不只服务于此前分析的 `0x181C50090`；但 callsite count 不能当作不同 UI profile 数量。
- 该 Artifact 仍未确认 virtual `+0x340` 的具体实现、15 个 profile byte 的写入者/语义，也未确认 virtual `+0x40` candidate-rating method 的实现；报告明确保留这些未知项。
- 资产登记已追加 Run 46289445355 报告与 Artifact。
- 当前 Run 46289739916（PI/TI option table/applier）仍 in_progress：33-entry 与 17-entry lookup extraction 已成功，18 个 Ghidra target decompilation 已成功，direct-call graph 步骤正在执行，Artifact 尚未上传。它是下一步最高优先级，因为直接连接 UI PI/TI option → native application/phase records。
- 下一步：先读取 Run 46289739916 Artifact，分析 33/17 项表、`0x182B57BA0` 及 per-player helpers/callers；以真实对象身份连接 option pair → team/player instruction records → phase/candidate gates。然后再对 Run 46289445355 的六个 callers 做最小定向 vtable trace；不重复 profile/scorer 函数主体。
- 本轮未做动态比赛干预、未得出胜率结论、未生成或修改 FMF。


## 2026-11-30 最新增量：Run 46289739916 完成原生 PI/TI 查表与应用映射

- Run 46289739916 success；Artifact 15321661839，SHA-256 `fe5649ae7e516865d5841d4467e56c02abe96ed7ff0d564442721fcdd3fa8907`；分析包 SHA-256 `99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6`。
- 新报告：`docs/reverse-engineering/FM27_27.1.1_NativeInstructionOptionTablesAndApplier_Run46289739916_20261130.md`。
- DLL 静态表 `0x185055108`（33×0x18）与 `0x1850554F8`（17×0x18）已提取；与 fm-ta `catalog.json` 精确比对：33-entry team table 中 29 个已定义类别全部匹配相同 catalog ID 的 `native_bit` 顺序；17-entry player table 的 17 类全部匹配相同 catalog ID 的 option-ID 顺序。空 team table index 为 0、2、13、14。UI 类别标签和 option label 已可从 catalog 精确回填，不再是未知猜测。
- 重要编码边界：team table 值是 `native_bit`；player table 值是 catalog PI option ID，不能混用。
- `0x182B57BA0` 的 Ghidra 反编译与 direct-call graph 确认：遍历 0x48-stride records，以 +0x08 discriminator 区分 team record (0) 和 per-player record (1)。Team records 的 pair-list 位于 +0x28，使用 33-entry table，将选中的 native_bit 从 `param_2+0xE0` context 处理到 `param_1+0xE0` bitset；pair 第二 byte 是 table alternative selector，不是 PI option ID。Per-player records 的 player index 在 +0x01，option pair list 在 +0x10；pair byte0=PI option ID、byte1=PI category index 0..16。
- Per-player path 根据 player `+0x23F1` slot（可经 context +0x79C remap）选择 11-slot array：PI category 11..14（逼抢、盯人、铲抢、指定盯防）进入 OOP `param_1+0x438`；其他 0..10、15、16 进入 IP `param_1+0x118`。IP helpers 为 `0x1828BEA20` / `0x1828BD9C0`；OOP helpers 为 `0x1828BED60` / `0x1828BDF20`。
- `0x182B57BA0` 有 9 个 direct callers：`0x1803F6FC0`、`0x182703550`、`0x18270BA80`、`0x18270BBD0`、`0x18270BD10`、`0x182BBECD0`、`0x182BBF7A0`、`0x1842F4B00`、`0x1842F4F90`。这些 caller 的 manager/source object 身份尚待定向反编译。
- 已确认 `0x182B57BA0` 调用四个 IP/OOP helpers；它们还有 `0x181AA0C00` 或 `0x181AA0AE0` 的其他 direct callers。不要未经对象身份验证合并为同一调用上下文。
- `0x183793740` PI manager 在当前 direct-CALL graph 中无直接 caller；可能为 virtual/indirect invocation，不代表无使用。
- 该结果把 UI PI/TI option category → native lookup → team bitset/per-player IP/OOP slot applier 链推进到 E3；仍未证明所有写入与 team +0x1938/+0x1C58 物理对象同一，也未完成各 PI/TI 的最终行为消费者和动态因果实验。
- 下一步最高优先级：定向反编译 `0x182B57BA0` 的 9 个 direct callers，追 record owner/producer；追 `param_1/param_2+0xE0` team bitset 的下游 consumers；核实四个 helpers 写入的 slot +0x40 carriers 是否与已知 team slot 表及 MATCH_PLAYER phase records 同一对象；再把选项连接到已知 behavior gates。
- 本轮仍无动态比赛干预/胜率结论、无 FMF 生成或修改。


## 2026-11-30 增量：profile caller ownership 复核与 PI/TI caller trace 启动

- Run 46290018548 success；Artifact 15321881399，SHA-256 `7a93cf1baf494bcf6eec8858d9a0c24921e6898e05aba98fd45d04d8c3228208`。新报告：`FM27_27.1.1_SuitabilityProfileCallerOwnership_Run46290018548_20261130.md`。
- 该 run 成功反编译 `0x1816A6BF0` 的六个 direct callers：`0x1825CC020`、`0x1825FF270`、`0x182F56BA0`、`0x182F57DB0`、`0x182F5AE90`、`0x183147780`；callsite 已记录在报告。
- 结论是这些函数确为 profile-dependent scorer 的上游调用者/评分上下文，但仍未解析 virtual `+0x340` 的具体 vtable implementation，也未找到 15-byte profile 的 constructor/writer 或 virtual `+0x40` candidate-rating implementation。此为有用的排除/边界结果，不把这些 callers 误称为 profile producers。
- 已在 `.github/workflows/fm27-instruction-option-tables.yml` 增加 `0x182B57BA0` 的 9 个 direct callers、两个共享 helper callers（`0x181AA0AE0`/`0x181AA0C00`）及下游 slot/role writers/consumers（`0x18484D320`、`0x184969440`、`0x180069A30`、`0x180103A10`）作为 Ghidra seeds 和 callgraph targets。
- 该 workflow 更新 commit `e0f74111c2c7605787dec827f10c6e0b97702413`；新 Run 46290582738 已排队，待完成并读取 Artifact。它是当前最高优先级 active task：追 instruction record producer → PI/TI applier → IP/OOP slot carriers → MATCH_PLAYER phase snapshots。
- Run 46289739916 的完整报告已完成：29/29 team groups 和 17/17 player groups 与 fm-ta catalog 精确匹配；`0x182B57BA0` team/per-player records、IP/OOP routing 已确认。不要重复表提取或 catalog 对照。
- 下一步：核验 Run 46290582738；追 9 个 caller 的 record source/manager object，team +0xE0 bitset consumers，四个 helper 写入字段，并通过同一对象指针闭合到已知 team slot/phase record。profile vtable producer 仍保留为次级任务。
- 本轮无动态比赛干预、无胜率结论、无 FMF 修改/生成。


## 2026-11-30 最新增量：Run 46290582738 完成记录生命周期与球员状态传播追踪

- Run 46290582738 success；Artifact 15322320606；ZIP SHA-256 `eb43d225697c909411e37984fc661c9bd4abe4112b73233698ed3ead5c96d23f`；引擎分析包 SHA-256 `99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6`。
- 新报告：`docs/reverse-engineering/FM27_27.1.1_InstructionRecordLifecycleAndPlayerStatePropagation_Run46290582738_20261130.md`。
- Artifact 有 34 个定向反编译目标和 796 行 native direct-call graph；`0x182B57BA0` 的九个直接调用者全部核实。
- 重要更正：`0x182BBECD0` 是在 match state `+0x630+0x2F18` vector 中追加 0x48-stride instruction event record 的函数；`0x182BBF7A0` 是按事件键反向搜索并删除匹配记录、压缩 vector 的函数，不是 appender。两者均在修改后触发 `0x182B57BA0` refresh。此前任何将两者都描述为 append 的临时说法以本报告更正为准。
- `0x1803F6FC0` 是 queue filter/flush：从同一 vector 遍历 0x48 records，以 `0x182B57310` 过滤，复制接受项到临时数组，再通过 virtual vtable slot `+0x28` 获得 context 并调用 `0x182B57BA0`。
- `0x1842F4F90` 是 player slot update path：调用 `0x181BD4A80` 更新 manager `+0x4EE` 状态，刷新 instruction records，再调用 `0x180103A10(MATCH_PLAYER, event_payload+0x18, match_state+0x630+0x1C58+slot*0x48)` 同步该球员的战术槽数据。
- `0x180103A10` 将两个 0x48-stride source records 复制进 MATCH_PLAYER `+0x12C0` 与 `+0x1398`，并重算四个 compact identifiers：IP role `+0x22D8`、IP duty `+0x22DC`、OOP role `+0x22E0`、OOP duty `+0x22E4`。转换器分别是 `0x180104760` 和 `0x1801043B0`，与 Run #32–34 的既有 compact ID 映射吻合；这些是 role/duty compact IDs，不是 PI option IDs。
- `0x18484D320` 使用 11-slot team records `+0x1938+slot*0x48`、slot flags `+0x1978+slot*0x48` 和 MATCH_PLAYER refs 建立候选/evaluation context；其中 11 个 callsites 调用 `0x180103A10` 刷新球员快照，随后进入 `0x18495F4F0` 等候选路径。 `0x184969440` 也从相同 11-slot 结构读取 role/duty compact values 与 masked 64-bit slot flags。
- `0x180103A10` 在 direct-call graph 中有 32 个调用点，来自 10 个函数；已确认 caller 包含 `0x1842F4B00`、`0x1842F4F90`、`0x18484D320`、`0x184969440`。
- 新增 helper 调用关系：`0x1828BEA20` 另有 callers `0x183C24A90`、`0x1848443C0`；`0x1828BD9C0` 另有 caller `0x183C23E70`；OOP helpers `0x1828BED60/0x1828BDF20` 另有 caller `0x181AA0C00`。这些调用上下文尚未完整命名。
- 不能把 `+0x1978` 的 masked bits 直接称作某个 PI 类别；其精确 bit→UI PI/TI mapping 仍待确认。也不能把 compact role/duty ID 当成 PI ID。
- 下一轮最高优先级 Run 46331585455 已启动，workflow commit `7d1f4dd218599b8d5be188c96127d7e406dd8a10`；目标包括 `0x181BD4A80`、四个 alternate IP/OOP helper callers、额外 player snapshot callers。当前状态 in_progress，反编译正在执行，Artifact 尚未生成。
- 下一步读取 Run 46331585455 Artifact，确定 event payload→per-player record 的具体写入语义、alternate helper callers 的上下文，并将具体 PI option 位追到行为消费者。不要重跑 33/17 table extraction、role/duty compact conversion 或 Run 462905 的相同函数主体。
- 本轮无动态 match intervention、无胜率结论、无 FMF 生成/修改。


## 2026-11-30 本轮新增：Run 46331585455 PI slot/helper trace 与 Run 46261766193 target-cache/live-XY 复核

### Run 46331585455 — PI record slot writer 与 alternate helpers

- Workflow success；Artifact 15338486459；ZIP SHA-256 `5ad2a9078ec4a7d3e17876067bb2b1c13567fbc7b181190978d16280a8cdadda`；Workflow commit `7d1f4dd218599b8d5be188c96127d7e406dd8a10`。
- 新报告：`FM27_27.1.1_InstructionRecordSlotAndAlternatePIHelpers_Run46331585455_20261130.md`。
- 45 个指定 Ghidra 函数成功反编译；direct-call graph 1,048 rows（188 IN_CALL、860 OUT_CALL）。
- `0x181BD4A80` 对 slot index 0..10 写入 per-player manager record `param_1+0x118+slot*0x48`；复制 0x48 record 标量、内嵌 0x10-stride array（source record +0x28/+0x30，destination +0x28/+0x30/+0x38）及尾部 qword +0x40。它是 record slot writer，不是最终 behavior consumer。
- `0x181BD4A80` 的 callers 包括 `0x1842F4F90`、`0x18064E000` 和 `0x181BB5620`；后者在 callgraph 中有 11 个 callsites，尚未反编译，是最强 record producer 候选。
- `0x181AA0AE0` 是 alternate IP wrapper：验证 option/category，迭代 option IDs，调用 `0x1828BEA20`，并经 `0x1828BD9C0` 应用/清理 category state。
- `0x181AA0C00` 是 alternate OOP wrapper：使用 `0x180027A60/0x180027B90` eligibility path，调用 `0x1828BED60/0x1828BDF20`。mask `0xFFFFFFFBF91FFFFF` 是内部允许位过滤器，不是 UI 指令 ID。
- `0x183C24A90` 将 request option 值与解析出的球员 slot 接到 IP record `manager+0x118+slot*0x48`，调用 `0x1828BEA20`；`0x183C23E70` 是 OOP slot/category clear/refresh 路径。具体 request caller 与 UI label 尚未闭合。
- `0x1848443C0` 访问 team IP 11-slot table `+0x1938` 和 record +0x40 option carrier，维护 slot 内 0x18-stride list，并在 player/slot 匹配分支调用 `0x1828BEA20(slot,0x22,0)`。常量 0x22 尚未映射为 UI 名称。
- 这些结果不能把 manager `+0x118`、team slot `+0x1938`、MATCH_PLAYER phase records 仅凭布局相似就认定为同一对象。PI 位到具体行为仍未闭合。

### Run 46261766193 — target cache refresh 与 live XY writer audit

- Workflow success；Artifact 15310602233；ZIP SHA-256 `a2fa4c3d76d2ac1aead184a407f0c8f578fa50024ba4513f0c0c39427bd4d0ae`；workflow head `b35f3f751a5537a30ffbc79aadf210b304049fce`。
- 新报告：`FM27_27.1.1_TargetCacheLiveXYWriterCandidates_Run46261766193_20261130.md`。
- 窄目标字段 scan 覆盖 144,876 runtime functions，Capstone 解码 4,279 candidate functions，确认 15,886 memory operands。+0x140 有 11,681 refs、+0x144 有 1,960 refs；两者大量命中栈、容器、指针及其他对象，不能 offset-only 判定 current XY writer。
- 完整反编译 `0x1832240A0` 确认它位于 match update/tick 路径：推进 `0x1847C5350`，遍历 active player objects，调用 `0x1848B2CD0` 生成 16-byte target vector，写入 player `+0x1AA0..+0x1AAF`，设置 `+0x23E1=1`，并按 target/reference distance 更新 match context `+0x12E98` 或 `+0x12E70` 的 selected-player pointer。
- `0x184865900` 包含大量 +0x140/+0x144 spatial reads，但没有证明对 MATCH_PLAYER current XY 的写入。
- 从 +0x140 scan 中筛出 8 个高信号 16-byte SIMD store 候选：`0x180004C80`、`0x1800F7C20`、`0x180186270`、`0x180188410`、`0x1847CC0C0`、`0x1847CD7D0`、`0x184BF9DF0`、`0x1973E26D0`。均仅为 E1 候选，尚未证明 base object 是 MATCH_PLAYER。
- `+0x1BB0` movement record 与 `+0x1AA0` target cache 保持独立；本轮未找到 current XY→physics/Transform commit。

### 当前 active task

- 新 workflow：`.github/workflows/fm27-live-position-writer-candidates.yml`，commit `388f9f8e938077e222bdbd78167825435bb8f4d3`。
- Run 46332387871 后续已成功完成，Artifact 15338761970；八个 SIMD 候选均未形成新 MATCH_PLAYER writer。该 supplemental audit 已关闭，报告见 `FM27_27.1.1_LivePositionSIMDWriterCandidateAudit_Run46332387871_20261130.md`。
- 其后 Run 46332808384 已完成 0x181BB5620/0x18064E000 record producer trace；当前 active 是 Run 46333178254，见本文件最新章节。
- 仍无 E4 动态因果实验、无 E5 独立样本胜率结论、无 FMF 生成或修改。


### 2026-11-30 优先级纠正：current-XY writeback 已在历史成果中确认

- 完整核对本文件第 631–730 行历史增量后，确认此前已完成：Run 46274355467 的 `0x1847CD7D0` MATCH_PLAYER coordinate sample writeback；Run 46277321661 的 phase bit0 → vector select → direction lookup → extended sample → coordinate writeback。故本轮不能把“寻找首个 +0x140 writer”作为研发主线。
- 本轮重新下载 Run 46261766193 Artifact 15310602233 只是历史复核；其 +0x140 候选列表已被更早的对象身份链取代，不作为新发现或下一轮主任务。
- 本轮新建 Run 46332387871 是在未完整读取上述历史章节前启动的补充性候选审查。它没有重复 broad offset scan，但不是当前最高优先级；如成功，只保留能补充对象身份的独立证据，不得覆盖 462743/462773 的既有结论。
- 下一轮应回到 PI/TI/role serialization、phase bit/vector source 和 behavior consumer；优先追 `0x181BB5620`、`0x18064E000` 的记录生产者及 `0x180645370` paired input record 的上游 owner。

## 2026-11-30 最新接续：Run 463323 已完成，PI producer trace 463328 已启动

- Run 46332387871 success；Artifact 15338761970；SHA-256 `6f7bacb812eb15e0dc8bae9de077e43a53b544c1c1b7dea94e39484be44b28dd`；报告 `FM27_27.1.1_LivePositionSIMDWriterCandidateAudit_Run46332387871_20261130.md`。
- 八个候选均未产生新的 MATCH_PLAYER current-XY writer。`0x180186270` / `0x180188410` 是同 vtable `0x18507A228` 的对象构造器；`0x1800F7C20` 是 16-byte block initializer；`0x1973E26D0` 是 generic context clone；`0x184BF9DF0` 是 global singleton initializer。`0x1847CD7D0` 仍是 Run 46274355467 已确认的 sample→coordinate writer。
- `0x180188410` 有两个来自 nested context construction entry `0x184C045E0` 的 callsites；仅作为 subobject initialization lead，不证明它写 nested spatial records `+0x1A0/+0x200`。
- `0x180004C80` 有 12 个 direct callers，并在方向缺失/越界时调用 `0x1847B9BE0`，随后按 0x168（360）归一化角度；没有 UI/PI/TI 语义映射。
- Run 463323 为补充候选审查，已关闭；不再重复这八个函数或同类 +0x140 scan。
- 当前 active/queued：Run 46332808384，workflow `.github/workflows/fm27-pi-record-producer-trace.yml`，commit `4cec7713f6fda6c475c5262327494e05a4003848`。仅反编译 `0x181BB5620` 与 `0x18064E000`，并追 `0x180645370`、`0x1800975C0`、`0x181BCA2A0`、`0x183C17190`、`0x1802B1B00`、`0x1821493B0` 的 direct callers；不重复 paired record parser、27-entry lookup、scorer 或 phase sample bodies。
- 下一步读取 Run 46332808384 Artifact，追 event/request payload→per-player 0x48 record producer、manager identity，以及 paired IP/OOP 11-byte selector input 的 outer owner；再将 managed PI/TI/role inputs 精确映射到 phase snapshots，特别是 bit0。

## 2026-11-30 最新：Run 463328 已完成，Run 463331 已启动

### Run 46332808384 — PI record producer and paired IP/OOP sync

- Workflow success；Artifact 15339090577；ZIP SHA-256 `d3fe762873a635c9cecfcd4f3d6a3ace8eed84de0afda636ea665f0c731796ff`；报告 `FM27_27.1.1_PIRecordProducerAndPairedIPOOOSync_Run46332808384_20261130.md`。
- `0x181BB5620` 是 11-slot IP/OOP record synchronizer。源对象 collection 在 `param_1+0x1020..+0x1028`，source group index 0..2；每个 slot 0..10 通过 `0x181BB5F50(source,group,slot)` 取得 IP record，调用 `0x181BD4A80(manager,slot,record)` 写入 manager `+0x118+slot*0x48`；通过 `0x181BB6220(source,group,remapped_slot)` 取得 OOP record，复制到 manager `+0x438+remapped_slot*0x48`。
- OOP remap bytes 在 manager `+0x79C..+0x7A6`，共 11 项；0xFF 表示回退到原 slot。此 remap 是槽位映射，不是 PI option bitset。source group 的语义标签未确定。
- `0x181BB5620` direct callers：`0x182AF18C0`、`0x182BC9560`；accessors `0x181BB5F50` / `0x181BB6220` 尚未反编译。
- `0x18064E000` 是另一条 structured-data→IP record update path：解析输入树，`0x181A9E510` 准备 record，`0x181A9F3B0` 将 metadata 映射为 slot index，随后 `0x181BD4A80(manager,slot,record)`；它的 bounded direct caller 未找到，不能据此判断未使用。
- `0x181BD4A80` 本轮确认 13 个 direct callsites：11 来自 `0x181BB5620`，1 来自 `0x18064E000`，1 来自 `0x1842F4F90`。因此 IP manager slot writer 至少有 bulk sync、structured parser、match/player event 三类入口。
- `0x180645370` callers 已缩小为 `0x180400750`（2 sites）和 `0x1805D3BF0`（1 site）；`0x1800975C0` caller 为 `0x180094020`（4 sites）；`0x181BCA2A0` callers 为 `0x182F69E40`、`0x18328FB20`。
- 仍未映射 UI option 名称、source group 语义、paired 11-byte selector owner 或 phase bit0 managed source；不可据原始字节/槽位命名。

### 当前 active Run 46333178254

- Workflow `.github/workflows/fm27-pi-source-accessor-owner-trace.yml`；commit `e7bc890a9c442f44cb5a8f224515f6ea9207fd04`；Run 46333178254 in_progress。
- 只反编译 `0x181BB5F50`、`0x181BB6220`、`0x182AF18C0`、`0x182BC9560`、`0x180400750`、`0x1805D3BF0`、`0x180094020`、`0x181A9E510`、`0x181A9F3B0`、`0x182F69E40`、`0x18328FB20`；并追 source accessors、`0x181BB5620`、`0x181BD4A80`、`0x180645370`、`0x1800975C0`、`0x181BCA2A0` 的 caller graph。
- 不重做 33/17 option tables、27-entry role lookup、role-option scoring、`0x184709800`/`0x1847B9BE0`/`0x1847CD7D0` 主体或任何 broad offset scan。
- 下一步读取 Artifact，建立 source object→IP/OOP accessors→11-slot manager records→phase snapshots 的对象身份链，再对照 managed UI enum/PI/TI input。


- Status refresh: Run 46333178254 has started; decompilation of the 11 targeted source/owner functions is in progress. No Artifact is available yet.

## 2026-11-30 项目架构与研究必要性审计（覆盖此前静态逆向优先级）

- 新报告：`docs/project/PROJECT_ARCHITECTURE_AND_RESEARCH_PRIORITY_AUDIT_20261130.md`。
- 明确三仓库：`fm-ta` 负责双阶段配方/FMF；`fm-tactics-lab-` 负责原版详细比赛批量模拟/A-B；`FM27-Exporter` 负责 27.1.1 必要逆向、赛季数据与统计验证。
- 结论：不需要先完整逆向所有 PI/TI bits 或追完 physics/Unity Transform 才开始战术实验。当前真正前置条件是 FM Tactics Lab v1112 从 27.0.1+2494687 适配/验证到 27.1.1+2511875，并确认用户独立 ARTIFACT、Steam 关闭约束。之后只核验实验实际使用的输入，立即开展同 seed A/B。
- Run 46333178254 已 completed/success，Artifact 15339200952，ZIP SHA-256 `b46aef2b300aece198acf8be6d0488c473a9ef2ad9bb0cbc3c9cbc880851b5f0`。`0x181BB5F50`、`0x181BB6220`、`0x181A9E510`、`0x181A9F3B0` 未形成可反编译函数；`0x18328FB20` decompile timeout。此 run 没有建立新的 PI→行为或胜率证据，source-accessor 命名支线暂停，不重复相同函数查找。
- 旧未解决 PI/TI/phase/physics 项保留为条件性研究 backlog，不再作为首轮战术实验前置条件。