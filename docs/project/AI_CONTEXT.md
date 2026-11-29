# AI_CONTEXT.md — FM27 项目长期协作记忆

> **本文件是 AI 接手本项目时的首要上下文入口。**
> 目的不是代替技术报告，而是防止新对话、上下文压缩或模型切换造成项目目标、关键决策、已知成果和下一步丢失。
> 每次开始新会话先读本文件，再读下方指定的动态资料；每次完成实质工作后更新本文件中的状态和下一步。

**最后核对日期：** 2026-11-29  
**项目主仓库：** https://github.com/eslaulau/FM27-Exporter  
**参数与战术生成仓库：** https://github.com/eslaulau/fm-ta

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

## 3. 两个仓库的职责边界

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
- 2026-11-29 本轮已实际下载并分析 Run #36 Artifact，新增报告：
  - `docs/reverse-engineering/FM27_27.1.1_Run36_ParameterVectorAndSlotModifier_Map_20261129.md`
  - `0x18003C720` 已建立 parameter index → MATCH_PLAYER destination offset 的逐项映射；index 语义仍未命名。
  - `0x1846E4740` 确认读取按 slot 排列的 32-bit control word，并按 bit 修改多个 MATCH_PLAYER 字段；真实调用者、数组构造者和 UI PI/TI 对应关系仍未确认。
  - `0x1848334D0` 明确读取 parameter index `0x42`，写入 `+0x2284` 并参与后续动态计算，若干路径写入 `+0x2160`；最终行为语义未确认。
  - 对 Run #36 已导出的反编译函数做二次检索，发现 `+0x2180` 被 `0x1847AD440` 用于候选门槛；`+0x228C` 被 `0x1847AD440/0x184731980/0x1847A5840/0x184780880` 用于空间/上下文门槛；`+0x123B` 被 `0x1847A5840/0x184731980/0x1848334D0` 用于位置/时间/动态参数条件。这些是已有反编译中的局部消费者，不是完整字段扫描。
  - 同一 Artifact 的 `0x184704100` 完整反编译确认：参数向量值是 signed byte；index 取参数低 8 位；index 0–14 先乘 5，其他 index 不做该缩放；第三参数是 context flags，会调用 team coefficient `+0x149E4..+0x14A00` 等计算。故每次参数研究必须记录 index+flags+caller+phase/context，不能把 index 或 flags 当 UI 指令 ID。
  - `0x18003C720` 的 `0x12` 调用实际 index 是低字节 0x12；另有条件性 index `0x3C` 写入 `+0x22B8`。报告已修正并加入 evaluator 机制。
  - evaluator flags 还会选择 TEAM 系数区：0x149FC/0x149F0/0x149E8/0x149E4/0x149EC/0x14A00/0x149F8，分别参与不同参数修正公式；系数语义未命名。
  - `0x1848334D0` 以 index 0x42 + flags 0x8000000 调 evaluator；该 flag 在 evaluator 末段可触发 related-player blend：按当前对象 +0x34ED slot index 取另一 MATCH_PLAYER，检查其 phase record bit0，并按相关球员 +0x11C8 权重混合同一 index 的结果。关联 slot 的足球语义未确认。
  - 上述三函数主体已从 Run #36 Artifact 提取，不得为同一问题重复扫描函数主体。

### 已知关键函数/字段（不能无故重复扫描）

- `0x180103A10`：角色/职责 compact field writer。
  - IP role 来源 `param_1+0x1300`，写入 MATCH_PLAYER `+0x22D8`；
  - IP duty 写入 `+0x22DC`；
  - OOP role 来源 `param_3+0x13D8`，写入 `+0x22E0`；
  - OOP duty 写入 `+0x22E4`。
- `0x180104760`：IP role/duty compact ID converter。
- `0x1801043B0`：OOP role/duty compact ID converter。
- `0x184704100`：参数 evaluator/accessor；读取 MATCH_PLAYER `+0x480+index` 向量，具体 index 语义尚未完全确定。
- `0x18003C720`：MATCH_PLAYER parameter vector refresh，涉及多个参数索引和字段刷新。
- `0x1848334D0`：复杂概率/上下文参数 writer，需继续解析输入来源和语义。
- `0x1846E4740`：team-slot parameter modifier，需继续解析上下文和真实含义。
- `0x18484D320`、`0x184969440`：team-slot role/duty assignment loops。
- `0x18003AD90`：phase/state refresh，混合关联球员参数并刷新多个字段。

Run #36 Artifact 已包含大量反编译、xref 和字段引用数据。后续应先从 Artifact 取证，不要对相同目标做大范围重复扫描。

### 当前真正未解决的关键问题

1. PI：每个具体 UI 指令如何映射到原生字段、参数向量和条件分支；不能把 accessor index 直接当 PI ID。
2. TI：球队指令如何写入 team/player context，以及真正的消费者和计算路径。
3. 角色/职责：已知 compact ID 写入对象，但仍需证明它们如何改变候选行为生成、评分和最终行为。
4. 参数向量：MATCH_PLAYER `+0x480` 各索引的语义、来源、flags 和 team coefficient。
5. 行为因果：将输入变化与跑位、压迫、传球、射门、防守等可观测行为连接起来。
6. 胜率验证：确保比赛 fixture、存档回档分支和每场实际使用的 tactic version 可追溯，避免重复样本和错误归因。

## 5. 当前执行优先级

**下一步首选：追出 Run #36 slot-scoped 32-bit control word（`0x1846E4740`）的构造者/调用者，并与托管层 PI/TI 桥接字段对照；不要重扫该函数主体，也不要再做大而全扫描。**

执行顺序：
1. 读取 docs/project/PROJECT_STATUS.md、PROJECT_ROADMAP.md、ASSET_REGISTER.md 和本文件。
2. 复用新报告中的 Run #36 parameter index→field map、slot modifier bit map，以及 Run #32–34 角色职责写入证据；只补 `0x1846E4740` 上游构造者/调用者和托管层映射。
3. 以 fm-ta `catalog.json` 的 PI/TI option ID、phase、native_bit 及已有托管层桥接提取脚本为对照，定位 slot word/phase record 的写入者；不能把 slot word bit 直接等同 catalog native_bit。
4. 沿已定位字段查找消费者和条件分支；确认上下文、阶段、球员/球队系数等影响因素。复用 Run #36 已有反编译中对 `+0x2180/+0x228C/+0x123B` 的局部消费者证据；注意 Run #36 的 field-offset-xrefs.tsv 未对这些偏移做全量字段扫描，不能称为完整 xref 清单。
5. 只在已有证据不足时，设计最小增量 Ghidra/动态 trace；禁止重扫 `0x18003C720`、`0x1848334D0`、`0x1846E4740` 函数主体。
6. 选一条最短、可证伪的 PI/TI → 引擎计算 → 行为链做单变量验证。
7. 对 index 0x42 这条 related-player blend，后续必须固定关联 slot/phase 和 +0x11C8 权重，才能设计可解释的对照实验。\n8. 最后再把行为变化与可追溯比赛样本和胜率结果关联。

不要把 XG 模型、通用 action chain 或数据导出本身当成当前主线；它们只在帮助解释战术输入影响行为和结果时使用。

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

## 10. 近期项目治理变更

2026-11-29 已建立项目章程、架构、路线图、证据标准、实验标准、状态、资产登记、模板和分区索引；Exporter 根 README 已改为完整引擎研发项目入口；fm-ta README 已补充仓库职责边界。历史报告和 workflow 未删除，未启动重复扫描，未修改用户 FMF。

**注意：项目文档治理完成不等于引擎逆向完成。核心研发仍是 PI/TI/角色职责到引擎行为的映射与因果验证。**
