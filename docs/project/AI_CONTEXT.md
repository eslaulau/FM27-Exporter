# FM27 项目唯一研发上下文

> ## 强制边界（最高优先级，不得绕过）
> **它能否帮助证明某项战术参数如何影响比赛胜负？不能，就不做。**
>
> 这是所有研发、逆向、代码修改、实验、分析和文档工作的强制准入条件，不是建议。
> 开始任何工作前，必须明确指出：研究的是哪一项阵型/TI/PI/角色/职责参数，以及本工作将补齐证据链中的哪一环。
> **如果不能明确说明，或证据链关联不直接，立即停止当前分支，不启动、不扩展、不以“可能有用”为理由保留。**
> 不得以技术兴趣、逆向完整性、工具便利或未来可能用途作为例外。发生目标偏移时，立即回到本条边界。
>
> 停止当前无效分支不等于停止整个项目。若仍有其他符合准入条件的研究方向，应自动切换到下一条直接相关路径。

## 唯一目标
破解 FM27 原生比赛引擎，找出真正影响比赛胜负计算的战术参数：
- 阵型及有球/无球阵型切换；
- 球队指令（TI）；
- 球员指令（PI）；
- 球员角色与职责。

只研究这些参数如何进入原生比赛计算、改变球员行为/比赛事件，并最终影响胜负。所有工作必须服务于这条链：

**战术参数 → 原生引擎计算 → 行为/比赛事件 → 正式进球/失球 → 比赛胜负。**

不能推进这条链的内容，一律不做。

## 两个项目的职责边界
- **fm-ta（FM Tactics Generator）**：已有的有球/无球双阶段战术生成器，负责生成阵型、角色/职责、球队指令（TI）和球员指令（PI）。直接复用，不在本项目重建生成器或重复建设参数目录。
- **FM27-Exporter**：负责 FM27 比赛数据导出，以及原生比赛引擎逆向与战术效果验证。
- 本项目的研究输入来自 fm-ta 生成的战术参数；研究输出是这些参数在原生引擎中的实际作用及其对比赛事件、赛果的影响。

## 研发纪律
1. 每轮先检查并复用本仓库已有报告、Artifacts、代码、最近提交和 Actions 结果；不重复扫描已确认内容。
2. 只追踪与阵型、TI、PI、角色/职责直接相关的字段、函数、分支和消费者。
3. 不把“参数已写入”“函数已调用”“候选评分”“XG/射门区域门控”“位置缓存”或事件统计当作实际行为或胜负证据。必须确认对应参数进入了实际决策/执行/结果计算，并继续核验正式比赛结果。
4. 不确定的结论标为未知；不得把相关性、函数名或单场结果说成因果事实。
5. 任何不能直接推进上述证据链的工作一律停止，不增加旁支任务。
6. 未经明确要求，不生成或修改最终 FMF 战术。
7. **禁止单变量比赛测试。** 不得为了证明一个参数而安排只改变单一参数的比赛测试。需要赛果验证时，应使用与研究目标相符的多参数战术组合、批量样本和重复比较，并明确记录阵容、对手、主客场、版本及随机性等混杂因素；不能可靠归因时必须标为未验证，不得夸大结论。
8. 不把每批任务数量当作目标。优先组织 3–5 个彼此关联的研究问题；证据允许时可扩展到 6–10 个。若有效方向不足，不得凑数或启动无关扫描。

## 已确认的关键基础（复用）
- 游戏研究基线：FM27 27.1.1+2511875；每轮先核对目标模块版本与 SHA-256。
- 已有角色/职责目录、PI/TI 参数目录、权限/编码及 FMF 生成能力；不重复建设这些目录。
- 已确认战术输入进入 IP/OOP phase records、MATCH_PLAYER 状态及 PI/角色候选门控的部分路径。
- 已确认 PI/TI 原生选项查表与应用路径的部分映射；UI 选项到最终行为消费者仍未完全闭合。
- 已确认 IP/OOP 角色/职责 compact ID 写入及角色适配评分的部分路径；评分与实际比赛胜负之间尚未建立因果证据。
- E3 静态证据：fm-ta 将 PI `PASSING_RISKS / TAKE_FEWER_RISKS` 映射为 option ID 4，并以 `1 << option_id` 编码为 phase PI mask `0x10`；原生门控 `0x1800A77D0`、`0x1800A79A0`、`0x1800A8080` 读取所选 IP/OOP phase snapshot 的该位，且四个相关门控由 `0x184874AC0` 统一串联。
- E3 静态证据：`0x184874AC0` 被 `0x184865900`、`0x184873400`、`0x18496F840` 调用；下游 `0x1800AD790` 修改候选上下文 flags，`0x1800ADEB0`验证候选条件，`0x1800B0380`写 MATCH_PLAYER `+0x23EF` gate state。`0x18496F840`使用 gate 结果构建空间候选输出记录。尚未证明这些记录被选中并执行为实际动作。详见 Run 46353430581 报告。

- E3 静态证据：`0x184856010` 在选定 phase snapshot 的 `0x10` 位为 0 且相关计数条件满足时，调用 `0x1848B2CD0` 和 `0x1848B68D0` 计算空间目标，并比较 `MATCH_PLAYER+0x1AA0/+0x1AA4` 缓存目标；条件通过后会调用 `0x1800B73D0`、`0x1848ADE60` 和 `0x18498DD30`。目前只证明进入空间目标/状态处理分支，不证明实际移动或动作提交。详见 Run 46354268683 报告。
- E3 下游边界（Run 46355139110）：`0x1800B73D0` 已确认执行对象互指关联、旧关联清理和 phase/context 数据迁移，不是 live XY/运动记录/动作提交；`0x1848ADE60` 返回相关对象指针；`0x1848B2CD0/0x1848B68D0` 输出仍停留在局部空间目标比较；`0x18498DD30` 本次未解析为函数。**停止 `减少冒险传球` bit `0x10` 的空间目标支线**，除非未来出现直接动作/移动消费者证据。详见 `FM27_27.1.1_PIPhaseSpatialTargetDownstreamBoundary_Run46355139110_20261130.md`。

具体地址、结构和证据以对应逆向报告为准，不在本文件重复堆积。

## 当前唯一研发重点
复用 fm-ta 已有的 IP/OOP 双阶段战术生成能力，从具体战术参数出发，确认它在 FM27 原生引擎中被哪个实际决策/计算消费者读取，以及是否改变与该参数对应的实际球员行为、比赛事件和正式结果。不同参数应追踪各自对应的消费者，不得把某个通用系统（例如位置提交）设为所有参数的必经节点。

赛果验证必须遵守“禁止单变量比赛测试”的纪律：优先研究有明确机制联系的多参数组合及批量样本，利用重复样本、匹配条件和已有比赛数据评估结果；如果设计无法区分混杂因素，就保留为假设，不宣称已证明因果关系。

**历史接续方向（PI31，已被后续 PROJECT_STATUS/CHAT_HANDOFF 保存点覆盖）：** 旧记录曾将凶狠铲抢 PI31（OOP 类别13）列为唯一活动参数；该记录不是当前恢复起点。恢复时必须以本文件末尾的最新保存点、`PROJECT_STATUS.md` 和 `CHAT_HANDOFF.md` 的最新时间戳为准，禁止从旧 PI31 扫描状态重启。



## 2026-11-30 新增：角色候选分数的追加前/最终选择生命周期

- 新报告：[RoleCandidateScoreLifecycle_PreAppendVsSelector](../reverse-engineering/FM27_27.1.1_RoleCandidateScoreLifecycle_PreAppendVsSelector_20261130.md)。复用 Run #31 Artifact 15302047678 和 Run #26 Artifact 15300875594，没有重复大范围扫描。
- `0x18473A8E0` 在调用 `0x18473C7C0` 前将局部 `param_6` 候选记录和其他参数放入 outgoing stack slots；gate 接受后，producer 将同一 `param_6` 的 `0xD0) 字节复制进 `context+0x540 + count*0xD0` 并增加 `+0x548)。由于 Ghidra prototype 遗漏 stack args，参数身份是基于 caller ABI/stack-slot 证据，而非仅依赖形式原型。
- `0x18473C7C0` 中 category 4 调用角色因子 helper `0x184748AD0`，将其返回值乘入候选 `+0x9C) 分数并执行阈值/active-record处理；IP role `MATCH_PLAYER+0x22D8)（ID 9=Winger）是该 helper 的直接输入。
- **关键纠偏：** 最终 selector `0x18474D290` 对追加候选重新计算并覆盖 `+0x9C) 分数，再进行胜者比较；它不是直接沿用 pre-append score。selector 同样调用 `0x184748AD0`，但 category-4 最终 ABI 参数及 role-factor 数值贡献仍需进一步闭合。
- 当前已确认的是角色参与候选分数计算及候选接受/选择路径；尚未证明该角色改变最终被选中的动作、实际执行、比赛事件或正式进球/比分。
- 下一批：① byte/ABI核实 `0x18473C7C0` 与 `0x18474D290` 对 `0x184748AD0` 的 category 参数；②闭合 role ID 9 vs non-9 的 category-4 返回因子条件；③只追踪 `0x18473A8E0` 相关调用点实际生成的 `+0xB4) 动作码至对应 handler；④追该 handler 的实际球员/球动作消费者。无单变量比赛测试，无 FMF 修改。

**重要纠偏：不要求每项参数都追到“实际位置提交”函数。** 位置提交只是某些跑位/站位参数可能涉及的一种下游表现；其他参数应追踪各自对应的动作决策、执行、事件生成或结果计算消费者。位置变化本身也不等于胜负因果证据。

## 连续执行与跨轮次接续
1. 每轮开始先读取本文件及 PROJECT_STATUS.md、PROJECT_ROADMAP.md、CHAT_HANDOFF.md，并核对仓库最新 commit、相关报告、Artifacts 和 Actions 结果；以仓库实际记录作为唯一进度起点。
2. 识别任务状态：已完成、进行中、失败、停止、待研究。复用已有证据，只补缺口；不得重复已完成扫描或重新启动明确停止的旧支线，除非出现新的直接证据。
3. 每批自主推进一组相互关联的研究目标，通常 3–5 项，必要时扩展到 6–10 项；数量是规划参考，不是硬性配额。无合格新方向时如实说明，不凑任务。
4. 当前分支失败或不合格时，只停止该分支；若还有其他直接连接战术参数与实际行为/正式结果的路径，自动切换，不等待用户再次发送“继续”。
5. 遇到可修复的脚本、解析或工作流错误，先检查错误原因并在权限及工具能力允许范围内修复重试；不得把可修复错误直接报告为项目终止。
6. 每批完成后更新相关研究报告和 CHAT_HANDOFF.md，记录新增证据、证据等级、失败/停止分支、未解决缺口和下一批具体研究目标。不得把重复读取、重复扫描或重复结论计为进展。
7. 仅在需要用户提供不可替代资料、遇到当前工具权限无法绕过的真实障碍，或不存在任何合格后续方向时暂停并说明。不得声称能在对话结束后无限后台运行。

## 每轮结束
只更新：新增的战术参数证据、已闭合的行为/胜负链、仍未解决的关键问题、停止的研究分支及理由、下一项直接推进该链的工作。不要把无关扫描过程写入本文件。


## 2026-11-30 增量：coordinator 候选 +0xB4 与通用分派

- 新报告：[CoordinatorCandidateByteB4AndGenericDispatch](../reverse-engineering/FM27_27.1.1_CoordinatorCandidateByteB4AndGenericDispatch_20261130.md)。复用 Run #31 Artifact 15302047678 的既有反编译，没有重新扫描。
- 0x184731980 通过 outgoing stack slot 将 &uStack_1c8 传入 0x18473A8E0 的描述符参数。相对该描述符基址，uStack_114 位于 +0xB4，且初始化为 0x01010101；producer 对 param_6+0xB4 只读不写，故此 coordinator 路径进入候选池的 +0xB4 为 0x01。
- 该具体动作字节在 0x18474D290 中走默认评分类别 6；经 0x180007760 后分派到 0x18000D090 通用 handler，而不是 0x180020DC0 射门 handler。不要把此路径与 0x38–0x49 射门动作候选混为一谈。
- 0x18000D090 当前只确认接收选中记录并进行坐标/目标与状态计算；实际 live action 提交、事件和正式比分仍未确认。下一步仅追此 handler 的实际动作消费者；若不能闭合，停止该角色候选支线并切换到其他有明确命名战术输入的直接动作消费者。无单变量测试、无 FMF 修改。

## 2026-11-30 增量：角色候选评分边界关闭，切换凶狠铲抢 PI 31

- 新报告：[RoleCandidateDispatchBoundary_TacklePI31Entry](../reverse-engineering/FM27_27.1.1_RoleCandidateDispatchBoundary_TacklePI31Entry_20261130.md)。复用 Run #31 Artifact 15302047678 与 Run 46331585455 Artifact 15338486459。
- `0x18000D090` 调用 `0x1800A6AC0` 并将返回整数写入记录 `+0x9C`；`0x1800A6AC0` 是候选评分函数，不是 live player/ball action 提交。Coordinator 的 `+0xB4=0x37` 特殊候选经 `0x184BE8E60` 几何检查和候选 gate 后，仍进入 `0x180007760 → 0x18000D090`。该 Winger 角色候选分支停止，不宣称行为或赛果影响。
- 新研究输入：凶狠铲抢 PI option ID 31，类别索引 13（铲抢）。`0x182B57BA0` 将 PI 类别 11..14 路由到 OOP slot；`0x181AA0C00` 是 OOP PI option wrapper；`0x1828BDF20` 在 option-specific 路径中对 option ID 小于 `0x2B` 设置 one-hot bit；`0x180103A10` 将 OOP slot 结构同步到 MATCH_PLAYER OOP 区域。
- 证据边界：已确认目录身份、OOP 应用入口和结构同步；尚未证明 PI 31 位/条目在 MATCH_PLAYER 中的精确位置、具体 reader、铲抢执行、球权/犯规事件或正式比分。下一步只追 PI 31 的具体存储位置及铲抢动作消费者；不重复已完成的指令目录扫描。无单变量测试，无 FMF 修改。

## 2026-11-30 增量：PI31 OOP carrier 字段边界
- 新报告：[TacklePI31_OOPCarrierFieldBoundary](../reverse-engineering/FM27_27.1.1_TacklePI31_OOPCarrierFieldBoundary_20261130.md)。复用 Run 46331585455 Artifact 15338486459 与既有球员—球事件链报告。
- `0x1828BDF20` 对 option ID < `0x2B` 执行 `1ULL << option_id` one-hot 写入；PI31 对应 mask `0x80000000`。其通过 `0x180027B90` 取得 bitset 指针，但该 helper 本体尚未核验，故不能断言返回指针就是 slot `+0x40`。
- `0x180103A10` 将 OOP source record `param_3[8]`（record `+0x40` qword）复制到 MATCH_PLAYER `+0x1390`，并同步 OOP arrays/role-duty。`+0x1390` 是 PI31 OOP carrier 的优先核验字段，PI31 bit31 与该字段的精确对应仍属 E2/强支持，待 helper/xref 闭合。
- 尚未找到 `MATCH_PLAYER+0x1390` bit31 的 reader；没有铲抢决策/执行、球权/犯规/牌或正式比分证据。球员—球事件链不能替代 PI31 行为消费者。下一步：核验 `0x180027B90` 返回指针、扫描 `+0x1390` bit31 读者，命中后只追铲抢执行与对应事件。无单变量测试、无 FMF 修改。


## 2026-11-30 PI31 carrier 纠错（优先级高于此前 +0x1390 假设）
- 新增反编译 `0x180027B90`（Run 46361681621 / Artifact 15351185820）：它在三指针动态数组中按首 qword key 查找/插入 0x18 字节记录，并返回记录 `+0x08` 的位集 qword 地址；不是固定偏移 accessor。
- `0x1828BDF20` 在 OOP option-specific 路径中调用该 helper，并对返回 qword 执行 `1ULL << option_id`；PI31 写入动态记录 bit31（`0x80000000`）。
- `0x180103A10` 将 OOP source record 的 24-byte 动态 option record 数组复制到 MATCH_PLAYER `+0x13A0` 起始描述符，并复制一份镜像到 `+0x1358`；数组记录步长 `0x18`。`param_3[8]` 另行复制到 `+0x13D8/+0x1390` 并派生 OOP compact role/duty，因此 **`+0x1390` 是 OOP flags/role 镜像，不是 PI31 bitset carrier**。先前 +0x1390 载体假设已正式撤销。
- Run 46361681621 的 `+0x1390` 扫描有 126 个引用，但不构成 PI31 reader 证据；该次动态 seeds 因字面量换行转义错误未成功反编译 readers，已修复脚本。修复后的 workflow 改为扫描 `+0x13A0/+0x13A8/+0x13B0` 与镜像 `+0x1358/+0x1360/+0x1368` 的 READ xrefs，并只将读取函数加入 Ghidra seeds。
- 修复 workflow 提交 `db333c58edef4581c96ac33db93123bd1037f61c`；Run [46362405529](https://github.com/eslaulau/FM27-Exporter/actions/runs/46362405529) 待完成。尚未证明直接 PI31 reader、实际铲抢、球权/犯规/牌或正式比分。下一步按新 artifact 筛选动态数组 READ 消费者，必须确认 MATCH_PLAYER 对象来源、24-byte 记录访问和 bit31 检查。无单变量测试，无 FMF 修改。

## 2026-11-30 PI31 定向 reader 扫描结论（Run 46362405529）
- 新报告：[TacklePI31_DynamicArrayReaderBoundary](../reverse-engineering/FM27_27.1.1_TacklePI31_DynamicArrayReaderBoundary_Run46362405529_20261130.md)。Run 成功，Artifact `15351317221`。
- 复核 `0x180027B90`：24-byte 动态记录首 qword 为 key，第二 qword 为 bitset；PI31 写入 bit31 / `0x80000000`。扫描覆盖 `MATCH_PLAYER+0x13A0/+0x13A8/+0x13B0` 与镜像 `+0x1358/+0x1360/+0x1368`。
- 230 个候选函数均解码，844 个内存操作数得到确认；本批反编译的字段 reader 中未发现可确认的 bit31 专用检查或铲抢动作消费者。代表性 `0x1800B73D0/0x1800BC050` 是 24-byte 数组复制/关联状态迁移，不是动作执行。
- **PI31 reader 分支停止**：仅表示本轮定向 xref 范围未找到直接消费者，不宣称二进制全局不存在 reader。不得重复泛化扫描；除非出现新直接证据。
- 下一批从 fm-ta 现有参数映射中选定不同的、option ID/阶段身份明确且能关联具体动作的 PI/TI 输入。无单变量比赛测试、无 FMF 修改。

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


## 2026-11-30 state-pointer reader scan and parallel vector research

- Side-block offset scan `+0x8C0/+0xB04` (non-stack) found 54 candidates; exact-body review shows offset collisions with unrelated structures. No new PI41 behavior reader confirmed.
- Code-slot offset scan `+0x464/+0x6A8/+0x8EC/+0xB30` found 159 candidates and hit the bounded pass limit; do not use as semantic evidence.
- Run 46375389870 scans the exact `MATCH_CONTEXT+0x15580` pointer field, found 19 non-stack reader functions / 31 references, and is now in Ghidra step 6. Inspect these for the same persistent state object and slot+0x2C reads.
- Parallel movement-vector/parent workflows Runs 46374038894/46374038876/46374038721 completed (Artifacts 15356240925/15356325603/15355866811). Their vector candidates are supporting context only. The apparent bit41 mask in 0x1847AD440 was a substring false positive (larger bit49 mask); not PI41 evidence.
- Parent trace confirms 0x1847C5350 → 0x1847C58C0; still no PI41 code-slot behavior consumer.


## 2026-11-30 最新恢复点：章程核对与有限收尾

- 唯一准入规则仍是：每项逆向必须明确绑定阵型/IP-OOP、TI、PI、角色或职责，并说明补齐证据链的哪一环；无法直接连接就停止分支并切换其他具名参数。
- 当前最近的具名参数主线是 IP 进攻职责 compact ID `0x5F` 对照支援职责 `0x5E`。已确认 `0x1848B68D0` 的职责分化空间候选缩放、行为目标输出进入同一 0xD0 记录，并经 `0x1842D7AC0 → 0x184856010 → 0x1800A32E0` 同指针进入中央动作分派器；尚未证明分派后的实际动作、正式比赛事件、进球/失球或比分效果。详细证据见 `FM27_27.1.1_ActionWrapperAudit_AttackDutyBehaviorPath_20261130.md` 与 `PROJECT_STATUS.md` 最新段落。
- 共享事件数组 selector `0x18474D290/0x18474DE70` 不是已绑定具名战术参数的主线，只允许做一次有限边界核验：检查新 caller `0x18007D3B0` 在 `0x18007D81C` 调用时 wrapper arg8 是否非零，以及复制记录是否进入具体动作消费者。若未绑定参数或仅为候选/评分/通知/统计，立即关闭该支线。
- Run `46414344437` / Artifact `15374524878` 已成功，但 artifact 的 exact seed 列表没有 `0x18007D3B0`；其 caller body 因而未被反编译，不能得出 arg8 结论。已在 commit `9de41f14fa12fd2ec9810b98d86b166d45c5c2de` 修复 workflow：从 `native-function-dispatch-refs.tsv` 读取 selector/wrapper 的 `function_va`，把真实 caller owner 加入 exact `.pdata`/Ghidra seeds。Run `46415605234` 正在执行；完成后先核验 `0x18007D3B0` 的 exact range、完整 body 和 outgoing stack arg8。
- 若 selector 分支不合格，下一项直接回到 Attack Duty `0x5F` vs Support Duty `0x5E`：从已验证的同一0xD0记录和中央分派器出发，检查 action-specific 输出如何进入对应实际动作/事件消费者；不再扩展通用队列/位置扫描。不同动作参数分别追对应消费者，不强制经过位置写回。
- 研发纪律：FM27 `27.1.1+2511875`；每轮核对 native package/module SHA；exact `.pdata` 与完整 Ghidra body；结论按 E0–E5 分级；禁止单变量比赛测试；不修改 FMF 或 fm-ta；不把候选评分、缓存、event-like 队列或分派器调用冒充动作完成/正式赛果。

## 2026-11-30 最新修正：selector caller 工作流脚本错误

- Run 46415605234 已结束为 failure；不是 FM27 引擎或 Ghidra 失败，而是在 exact-range 步骤之前的 Python caller-resolution 脚本报错：csv.DictReader 的 delimiter 写成两个字符 \\t，长度为 2。Artifact SHA-256：23e44ab006dc489bc390e9156f4f3abb104c8a367bbcf6cea6f7e0cdd988cb46。
- 同一脚本的 raw.find(b"\\xE8") 也错误地搜索字面字符串，而非 x64 CALL opcode。artifact 中 Capstone TSV 已有 0x18007D81C → 0x18474DE70、owner 0x18007D3B0，但 direct-call-xrefs 文件为空；失败原因已定位。
- 修复 commit 4b14f11c92b44d75024223117bae180c0411586f：改用 bytes.fromhex("E8")、真实 tab delimiter、正确换行分隔。
- 防回归 commit 52cbcd2da37e89db049961220ceab58c543ca4bb：增加硬性断言，若已知 caller 0x18007D3B0 未进入 exact .pdata/Ghidra seeds，工作流立即失败并给出明确错误。
- 最新修复已推送，工作流由 push 自动触发；需取得新 run ID 后核对 exact range、完整 Ghidra body、0x18007D81C outgoing arg8。当前仍没有 selector 是否启用的结论。
- 本次没有新增引擎行为证据。selector 分支仍是有限收尾；完成后必须返回 Attack Duty 0x5F vs Support Duty 0x5E 的 action-specific 消费者。

## 2026-11-30 新增：Attack Duty 行为记录 action-code 0x58 下游

- 新报告：FM27_27.1.1_AttackDutyActionCode58ConsumerTrace_20261130.md。复用既有 exact-body artifacts，不重复扫描。
- 0x18485B2B0 初始化 0xD0 输出记录 +0xB4/+0xB5=0x58/0x58；在 param_5[6]=0x0E/0x0F 的空间目标分支，目标生成路径可进入 0x1800AFA30 → 0x1848B68D0。后者是具名职责消费者：IP Attack Duty 0x5F 与 Support Duty 0x5E 选择不同候选缩放路径。
- 同一记录经过 0x184856010/0x18485A2A0，随后由 0x1842D7AC0 传入 0x1800A32E0。dispatcher 有 case 0x58/0x6F，调用 0x184996400 作几何/时间/位置 predicate；该 helper 不是执行器。
- 同一 per-player slot 记录也经 0x18484D000 传入 0x1847E44C0；该 state machine 有 case 0x58，并在条件分支调用 0x184707560 或 0x1801B66D0。两者尚未精确反编译，不能判断是否提交 live player/ball state。
- 新定向 workflow Run 46416862252 正在运行：增加 0x184707560/0x1801B66D0 exact seeds，并收集它们的直接 caller（预期包括 0x1847E44C0）。验收必须 exact .pdata + 完整 Ghidra body。
- 当前仍无正式比赛事件、进球/失球、比分或胜负因果结论。主线仍是 Attack Duty 0x5F vs Support Duty 0x5E；不做单变量比赛测试，不修改 FMF/fm-ta。

## 2026-11-30 selector caller 有限收尾完成：转回 Attack Duty 主线

- Run 46416295816 已产出 Artifact 15376652692，SHA-256 32548dc8514f80d2408371a193eab136fd46e6178564c58cb7736a83adbf3c03。28/28 exact .pdata，28/28 Ghidra bodies；0x18007D3B0 已进入 seeds，range [0x18007D3B0,0x18007D8EB)，1339 bytes。
- 精确 callsite 0x18007D81C → 0x18474DE70 的 arg8 = RBP，不是 0 常量；调用后 caller 立即读取 [RBP+0x78] 与 [RBP+0x9C]。wrapper 的 param_8 非零时会调用 0x18474D290，并把选中 0xD0 记录复制到 param_8。故 arg8 问题已回答。
- 但 selector 直接调用者 0x18007D3B0 / 0x184731980 与当前 Attack Duty 0x5F → 0x1848B68D0 → 0x184856010 → 0x1800A32E0 / 0x1847E44C0 主链之间，没有直接调用边或同记录指针连续性证据。按章程关闭该 selector 分支，不继续通用候选数组/队列研究。
- closure 报告：FM27_27.1.1_SharedEventArraySelectorCaller_Closure_20261130.md。此前修复的 delimiter / CALL opcode scan / exact-seed guard 已在本次 28/28 artifact 中得到端到端验证。
- 唯一活动逆向任务转为 Run 46416862252：对 Attack Duty action-code 0x58 分支的 0x184707560 与 0x1801B66D0 做 exact-body 取证。

## 2026-11-30 action-code 0x58 第一批 leaf handler 结果与 parser 修复

- Run 46416862252 成功，Artifact 15377282094，SHA-256 a1d443c20a3396b46f284962ffa008feb36c319cbfc0c3915b4b325f11a0478b；26/26 exact .pdata、26/26 Ghidra。
- 0x184707560 exact range [0x184707560,0x184707685)，293 bytes：只做共享上下文对象引用计数/元数据组装，调用 0x184707690；本体无 live XY、球状态或正式事件写入。
- 0x1801B66D0 exact range [0x1801B66D0,0x1801B6774)，164 bytes：调用 0x184805260 组装本地描述符，再调用 0x1800CA460；本体无 live XY、正式事件或比分写入。
- direct-callgraph 记录 0x1847E44C0 在 0x1847EFAB6/0x1847F04A5 调用 0x184707560，在 0x1847EAAF6/0x1847EFA3F/0x1847F0426 调用 0x1801B66D0。既有 Run 46397833519 已有该 state machine exact body。
- Run 464168 的 parent-seed 扩展仍遗漏 0x1847E44C0：工作流 TSV parser 把 tab 当作字面 \\t。commit b76168e13ff66012fe6c09b4e389ef6d76ef2934 改用 chr(9)，并增加 0x1847E44C0 必须进入 exact seeds 的硬断言；同时加入 leaf callees 0x184707690、0x184805260、0x1800CA460。
- Run 46417727722 正在复跑。下一步只检查这三个 leaf callee 是否触及 live player/ball state 或正式事件；若仍为描述符/轨迹/历史处理，关闭 0x58 子分支。

## 2026-11-30 parser guard follow-up

- Workflow commit b76168e13ff66012fe6c09b4e389ef6d76ef2934 修复 tab parser 并加入 leaf callees，但第一版 exact-seed guard 引用了未定义变量。commit bb639f5c32c2a5c6086b831daa230609faac4a28 已改为检查 {seed.lower() for seed in seeds}。
- Run 46417727722 被后续 push 替代；当前复跑 Run 46417922845 pending/in_progress。验收时必须看到 0x1847E44C0 在 seeds.txt，并且该函数与 0x184707690/0x184805260/0x1800CA460 全部 exact .pdata/Ghidra。

## 2026-11-30 action-code 0x58 精确验收完成；转向具名位置消费者

- Run 46417922845 成功，Artifact 15376549182，SHA-256 8e5490316868cb558b601579db605cad900e4cb65f5e363343553d74de5ec477；73/73 exact .pdata ranges，0 unresolved。确认 0x1847E44C0 已进入 seeds，range [0x1847E44C0,0x1847F1E6C)，55,724 bytes。三个 leaf：0x184707690 [0x184707690,0x184707A97)，0x184805260 [0x184805260,0x1848055CC)，0x1800CA460 [0x1800CA460,0x1800CAAD0)。
- 更正 case 0x58 的精确调用关系：普通路径为 0x1847E44C0 case 0x58 → 0x1847F33C0（range [0x1847F33C0,0x1847F5271)，7,857 bytes）。它更新实体动作/移动描述符及时间历史，写 param_1+0x100..0x118 等，不写 live current-position param_1+0x140；属 movement/action-state scheduling，不是最终物理位移。
- case 0x58 的条件边界分支调用 0x1801B66D0 → 0x184805260 + 0x1800CA460；另一条件历史路径调用 0x184707560 → 0x184707690 → 0x1800DD710/0x184707AA0 等。当前没有 live XY、正式事件或比分提交证据。停止扩展这些通用历史 helper。
- 当前下一条具名位置候选链：0x18484D000 → 0x18002D530。0x18002D530 已知读取 record +0xB4，并条件调用 0x18002D0F0；另一个条件分支通过 match context vtable +0x48 传入 player current-position pointer param_1+0x140 和 param_6 action fields。该 vtable target 0x186773EF0 的精确 body/对象身份/提交语义待确认。
- Run 46419257528 正在对 0x18002D0F0、0x18002D530、0x186773EF0、0x18484D000 及有限 caller 集合做 exact .pdata/Ghidra；不启动重复批次。
- 完整结果见 FM27_27.1.1_AttackDutyActionCode58ConsumerTrace_20261130.md。

## 2026-11-30 位置命令消费者验收与 action-result gate

- Run 46419257528 成功，Artifact 15377069449，SHA-256 308faca59f3daf52a0d9bd2f55f781d221f1d17ba9030e047ec9d75cf5406d40；75/75 exact .pdata，0 unresolved。
- 0x18484D000 exact body [0x18484D000,0x18484D316) 在同一函数中读取 param_6+0xB4，将同一 param_6 指针传给 0x18002D530（callsite 0x18484D0CC），随后也传给 0x1847E44C0。局部同指针连续性成立；但 0x18484D000 的上游 caller 尚未定位，因此还不能认定 param_6 就是 Attack Duty 0x5F 产生的对象。
- 0x18002D530 [0x18002D530,0x18002D75A) 调用 0x18002D0F0 [0x18002D0F0,0x18002D52E)，后者检查 match/time gates，调用 0x180036E30 获取有符号结果，再按 action flags 调用 0x1801A2710。后两者 exact bodies 待 Run 46419917873。
- 0x186773EF0 [0x186773EF0,0x186774230) 接收 current-position pointer，但只将其四个 float 复制到接口对象 +0x230..+0x23C，并写 action metadata +0x240..+0x264 / 时间戳；不修改传入的 live position。另更新 match counters +0x14EA0 的 +0xC4/+0xC5/+0xC8。分类为 pending-command recorder，不是物理位移提交。
- 当前唯一活动批次 Run 46419917873：精确检查 0x180036E30、0x1801A2710，并补查 0x18484D000 的 direct caller，建立/否定它与 Attack Duty 0x5F 记录的同指针桥接。不要扩展通用位置/事件系统。
- 详见 FM27_27.1.1_AttackDutyActionCode58ConsumerTrace_20261130.md。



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


## 2026-11-30 — Run 46429159631 验收：0x58 descriptor reader 子分支停止扩展

- Run [46429159631](https://github.com/eslaulau/FM27-Exporter/actions/runs/46429159631) success；Artifact 15382608973，名称 FM27-Action58-Descriptor-Consumers，SHA-256 6bb9ca5f22a55b8e753707d19e9af2a836ac17c48e7aed9f7995f834d4c9b1cb。Native package SHA-256 99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6。
- 47/47 seeds 均解析到 exact .pdata，unresolved 0；Ghidra 完成 47 个精确范围函数体反编译，无 DECOMPILE_FAILED / BODY_SIZE_MISMATCH。
- Reader 选择规则已排除 LEA，并要求同一非栈 base register 读取 +0x114 和至少四个描述符偏移。该规则仍只按结构偏移筛选，不能证明这些函数读的是 0x1847F33C0 写入的同一个 per-player 对象。
- 语义抽查：0x184551AA0 的 +0x110/+0x114/+0x118 等字段属于其内部生成/累计的参数化记录，反复调用 0x184558DA0 读取属性索引；0x18230D320 对由 0x18125D8E0 取得的空间记录执行位置分量累加；0x1817581E0 处理 SIMD 浮点数组；0x1819EC080 将另一对象字段复制到大块接口/快照结构。它们的偏移重合不能建立与 action-code 0x58 descriptor 的同对象关系。
- 因此关闭“按 +0x100..+0x118 跨全模块寻找通用 reader”的扫描支线；不是证明全模块不存在消费者，而是当前候选没有通过同一 MATCH_PLAYER/action-record 身份门槛。不得继续扩大偏移扫描、不得将候选函数解释为球员动作或比赛结果。
- 下一具名输入改为 MATCH_PLAYER+0x22E4 OOP Duty compact ID，比较同一 MATCH_PLAYER 上 +0x22D8/+0x22DC/+0x22E0/+0x22E4 四个 IP/OOP role-duty compact 字段。新 workflow：.github/workflows/fm27-oop-duty-compact-consumers.yml，commit ce3224eac3017a53d1eed37ebf43b4c95b567b34。它先筛选同一非栈 base register 同时读取 OOP duty 与至少一个其他 role/duty 字段的函数，再 exact .pdata 与完整 Ghidra；不把 IP Attack Duty 0x5F 的既有结论直接套到 OOP。
- 仍须证明 OOP duty 字段来源、同一球员对象连续性、实际无球决策/动作写入，最终才追正式事件与比分。无 FMF/fm-ta 修改，无比赛测试，无战术表现结论。


## 2026-11-30 — OOP Duty compact ID reader boundary; raw bitfield trace active

- Run 46432101648 success；Artifact 15386190479，SHA-256 5c049bfc051bbe296b03933f6cb450e9e468f898ce7d8af146fe3f578bfd065f；3/3 exact .pdata，0 unresolved。Native package SHA-256 99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6。
- MATCH_PLAYER+0x22E4 直接字段扫描共 3 条引用：0x180103A10 写入；0x182B05590 读取源对象并写入目标对象。0x182B05590 完整函数体证明它复制四个 role/duty compact IDs、IP/OOP 原始状态记录和 +0x13D8 OOP qword；+0x22E4 的读取属于 MATCH_PLAYER 状态克隆，不是无球决策消费者。
- 初始 Run 46431504180 因将 0x1801043B0/0x180104760 两个非 exact .pdata converter 地址作为 seeds 而失败；已从 seeds 移除，未猜测回溯函数入口。
- 当前转向原始 OOP duty 来源 MATCH_PLAYER+0x13D8（mirror +0x1390，source record +0x1398），OOP duty mask 0x406E00000。新 workflow .github/workflows/fm27-oop-duty-raw-bitfield-consumers.yml，commit 5580f7e2216d01e18a55c64a14301ac37bb97943，Run 46432999761。
- 下游仍要求同一 MATCH_PLAYER 指针、原始 duty 位进入 OOP 决策/动作写入；不能把 compact ID 克隆、快照或字段重叠视为战术效果。


## 2026-11-30 — OOP raw duty bitfield consumer found; caller trace active

- Run 46432999761 success；Artifact 15387110512，SHA-256 efcbfc317420f057dc425bad3f09cbba428d05187f15af3fdc3193ec3309c812；10/10 exact .pdata，10 个完整 Ghidra bodies。
- 最强候选 0x1844D99F0（[0x1844D99F0,0x1844D9E3D)，1101 bytes）读取 param_2+0x1350 类型；当类型为 2 时，把 param_2+0x13D8 的 qword 加入数值累加器，再形成 ulonglong 返回值。其语义尚未命名，不能先称为评分。
- 0x1800B73D0/0x1800BC050 为 OOP 快照传播；0x182B05590 为 MATCH_PLAYER 克隆；0x18083E6C0 初始化；0x180854C90 复制结构；0x18289E970/0x1828AD3F0 的 +0x13D8 是另一对象的数组指针布局；0x1861EA960 为快照刷新。均不当作 OOP 行为消费者。
- 当前直接调用者追踪 Run 46433744228，workflow .github/workflows/fm27-oop-duty-scoring-consumer-callers.yml，目标 0x1844D99F0 和 helper 0x1844837F0。下一步验证返回值接收方与真实决策/动作链。


## 2026-11-30 — Close +0x13D8 compression false positive; OOP mirror readers active

- Run 46433744228 success；Artifact 15387145987，SHA-256 c5e4d1f52f1e033ab8ff143fd9555f5377729634f3d2a90331ff0250cef56f82；4/4 exact .pdata 和完整 Ghidra bodies。
- 0x1844D99F0 的直接调用链证明它属于字节缓冲区分段/压缩代价计算：0x1844D9870 对完整范围与左右半段调用三次，比较整体代价与左右代价之和，必要时递归切分并记录边界；0x1844837F0 构建 256 项字节频率直方图。param_2+0x1350 是算法选择字段，不是已证明的 MATCH_PLAYER。关闭该 false positive，不把其 accumulator 称为球员评分。
- 下一条 OOP 线索转到 MATCH_PLAYER+0x1390 mirror：0x1800AD790 对其执行 mask 0x20080120 的 dword test；0x18487EC30/0x18487F280/0x1848CF7A0 读取 qword；0x180072B20 是已知逐球员刷新路径。新 workflow .github/workflows/fm27-oop-duty-mirror-consumers.yml，commit 3952f2a5aa154683e43bd6d9486beb1eba754024，Run 46434660266。


## 2026-11-30 — OOP Attack/Defend duty bits enter position-target calculation

- Run 46434660266 success；Artifact 15386178114，SHA-256 60d2e9ab5a80eda7e92b0c79e01f2ea27868b0e8946197a7da87344207dffe40；7/7 exact .pdata、7 个完整 Ghidra bodies。
- 0x1848CF7A0（43,031 bytes）读取 MATCH_PLAYER+0x1390 mirror，明确测试 +0x1392 的 0x80（bit23=OPAttackDuty）与 0x20（bit21=OPDefendDuty）；两位均属于 OOP duty mask 0x406E00000。函数使用球员当前位置和比赛/空间上下文计算，并在末尾写出 param_2[0..3] 四个 float。
- 这建立了“具名 OOP duty 位→同一球员的坐标/位置目标计算”证据；还未证明输出向量被提交为 live position 或移动命令。
- 其他镜像读者 0x1800AD790/0x18487EC30/0x18487F280 测试的 0x20080120/0x90 与 OOP duty mask 不重叠；0x180072B20 是快照刷新/字段复制。
- 当前 caller/output trace Run 46435565481，workflow .github/workflows/fm27-oop-duty-movement-target-callers.yml；下一步追 param_2 四个 float 的调用者接收与 native movement state 写入。


## 2026-11-30 — Duty-dependent target vector reaches parent position planner

- Run 46435565481 success；Artifact 15387595104，SHA-256 ac6c0fc1b8e2e4ac5da5cdd5eb95d9a4678d280afc7cc4fa9898317a64380203；2/2 exact .pdata，2 个完整 bodies。
- 唯一直接 caller 是 0x1848B68D0，callsite 0x1848B6B2A。它把栈输出缓冲区传给 0x1848CF7A0；随后继续进行球员/球队/边界约束，合并并裁剪坐标，写入调用者提供的 param_2 16-byte vector，再返回该向量指针。
- 因此 OOP Attack/Defend duty 影响的坐标向量会进入父级位置规划器输出，不是被丢弃的临时值；但仍未证明该返回向量被提交为 live position 或 native movement command。
- 当前追踪 0x1848B68D0 的上游 caller 和输出接收者：Run 46436526520，workflow .github/workflows/fm27-oop-duty-position-target-upstream.yml。


## 2026-11-30 — OOP duty position-target upstream trace checkpoint (卡顿保存点)

- Run [46436526520](https://github.com/eslaulau/FM27-Exporter/actions/runs/46436526520) completed successfully. Artifact 15388010401, `FM27-OOP-Duty-Position-Target-Upstream`, ZIP SHA-256 `8c2a4998c44bc9e1974655c420e2f8a3fbf99288f9603e63517f6a43ac72e826`. Native image base `0x180000000`; 26/26 requested seeds resolved to exact `.pdata` ranges, unresolved 0; 26 bounded Ghidra bodies emitted.
- Confirmed chain so far: MATCH_PLAYER OOP duty mirror `+0x1392` bits 23 (OPAttackDuty) and 21 (OPDefendDuty) are tested in `0x1848CF7A0`; it calculates four floats. Its parent `0x1848B68D0` consumes that vector, applies further player/team/boundary constraints, and returns a final 16-byte vector through caller-provided `param_2`.
- Upstream direct-call graph contains 24 direct callers of `0x1848B68D0` (plus one external/indirect-looking entry `0x191F3CC60`). Strongest concrete recipient candidate is `0x180080FF0`: its bounded body calls `0x1848B68D0(lVar19, &fStack_c8, ...)`, computes Euclidean distance from the resulting `fStack_c8/fStack_c4` vector to the current position at `lVar20+0x12D40`, and feeds that distance into subsequent integer candidate scoring/selection branches. This is evidence that the duty-dependent target vector participates in a position/candidate evaluation path; it is NOT yet proof of a live movement command or a committed player position.
- Current proof boundary: OOP Attack/Defend duty → player-specific target-vector calculation → parent planner output → candidate distance/scoring consumer. Still unproven: selected candidate commit into live movement/steering state, actual on-pitch movement, and any formal match event/score consequence. OOP Support Duty bit 22 has not been established in the traced target function; do not infer symmetry.
- Next exact task: trace `0x180080FF0` from the callsite and output vector through winner selection to the first concrete write/dispatch into the same MATCH_PLAYER's live movement/steering state. Track the same `lVar19` player identity and `lVar20` context; distinguish candidate score, temporary vector, queue/telemetry, and actual movement state. Only after a live action is proven should the trace proceed to formal event and scoreboard writers.
- Do not resume broad offset scans, generic event systems, or the closed action-code `0x58` descriptor-reader branch. Do not modify FMF or `fm-ta`; no tactical-performance conclusion is authorized yet.



## 2026-11-30 — Authoritative continuation: OOP Duty live-position/action path

- Current focus remains the named OOP Attack Duty bit23 / OOP Defend Duty bit21 on MATCH_PLAYER `+0x1392`; do not switch to unrelated parameters or generic event scans.
- Confirmed chain: `0x1848CF7A0` computes duty-sensitive target vector; `0x1848B68D0` plans/clamps it; `0x180080FF0` uses target distance in candidate score and returns selected MATCH_PLAYER; `0x1800684E0` stores it at MATCH_CONTEXT `+0x12D58`; `0x1800552E0` → `0x1847F2120` generates target; `0x184707AA0/0x184709800` updates selected player's `+0x80/+0x170` sample; `0x1847CD7D0` reads the same player's sample from the global MATCH_PLAYER list and writes live position `+0x140..+0x14C`.
- The identity bridge is proven by `0x1800F8050` appending the MATCH_PLAYER pointer to context `+0x14EE0`, which `0x1847CD7D0` iterates.
- Selector target calculation is gated to modes 2/3. Exact mode table is at VA `0x184F9FA10`; `0x1800678B0` can produce 2/3 by a distance-threshold branch. `0x18014FD10` produces modes 8–16; other callers with 1/7/16 do not trigger this branch.
- After position writeback, match update continues into `0x1847D6F60` and `0x18483A490`. That routine builds 0xD0 per-candidate records; exact disassembly proves the same record pointer is passed to `0x184856010` (arg7) and then `0x1800A32E0` (arg4). Dispatcher reads action type at record `+0xB4`. The selected player pointer is used via MATCH_CONTEXT `+0x12D58` for sample initialization and candidate filtering; it was not shown as a standalone register argument to `0x184856010`.
- Unresolved `0x184848CB0`: no exact `.pdata` range; do not guess/decompile.
- Next exact task: identify the `+0xB4` action code(s) generated on this caller path, then trace only those dispatcher branches to formal match-event and scoreboard/result writers. No FMF/`fm-ta` changes; no performance/result claim yet.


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
