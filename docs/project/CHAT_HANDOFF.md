# 项目接续说明

> ## 强制边界（最高优先级，不得绕过）
> **它能否帮助证明某项战术参数如何影响比赛胜负？不能，就不做。**
>
> 这是所有研发、逆向、代码修改、实验、分析和文档工作的强制准入条件，不是建议。
> 开始任何工作前，必须明确指出：研究的是哪一项阵型/TI/PI/角色/职责参数，以及本工作将补齐证据链中的哪一环。
> **如果不能明确说明，或证据链关联不直接，立即停止当前分支，不启动、不扩展、不以“可能有用”为理由保留。**
> 停止当前无效分支不等于停止整个项目；存在其他直接相关的合格方向时必须继续推进。

开始工作先读 [AI_CONTEXT.md](AI_CONTEXT.md)、[PROJECT_STATUS.md](PROJECT_STATUS.md) 和 [PROJECT_ROADMAP.md](PROJECT_ROADMAP.md)，再核对最新 commit、研究报告、Artifacts 与 Actions Runs。

## 项目分工
- **fm-ta**：已有的有球/无球双阶段战术生成器，负责阵型、角色职责、TI、PI；直接复用，不重建。
- **FM27-Exporter（本仓库）**：负责比赛数据导出、原生比赛引擎逆向和战术参数效果验证。

## 唯一目标
破解 FM27 原生比赛引擎，找到真正影响胜负计算的阵型/IP-OOP、球队指令（TI）、球员指令（PI）、球员角色与职责。

唯一证据链：

**战术参数 → 原生引擎计算 → 实际行为/比赛事件 → 正式进球/失球 → 胜负结果。**

## 当前已知

已确认部分战术输入写入、IP/OOP phase record、PI/TI 应用和角色/职责评分路径。PI `减少冒险传球` option ID 4 编码为 phase mask `0x10`，由多个原生 gate 读取并参与 `0x184856010` 的空间目标/关系状态分支。Run 46355139110 已确认 `0x1800B73D0` 是对象关联与上下文迁移更新器，而非实际移动提交；`0x1848ADE60` 返回相关对象指针；空间目标输出仍未证明进入 live movement/action。该 PI 空间分支已停止，详见 [PIPhaseSpatialTargetDownstreamBoundary](../reverse-engineering/FM27_27.1.1_PIPhaseSpatialTargetDownstreamBoundary_Run46355139110_20261130.md)。

## 当前下一批研究方向

优先闭合已确认的 IP 角色→候选评分→动作选择路径，而不是继续泛化枚举 `0x180014220` 的 `+0x6D90` 标志。具体目标：
1. 恢复 `0x18473A8E0 -> 0x18473C7C0` 的 ABI 与候选记录指针身份。
2. 核验候选记录 `+0x9C` 分数、`+0xB4` 动作码在候选 gate 和 `context+0x540` append 之间是否连续。
3. 核验 `0x18474D290` 是否重新计算/覆盖角色调整后的分数。
4. 追踪最终选中记录到动作 handler，再到球员/球实际执行消费者。
5. 正式进球/比分写入仍是终端缺口；候选评分/动作码/事件不能冒充进球。

`0x180014220` bits 17/18 虽进入动作码决策，但尚未追溯到命名战术字段；暂时搁置该子支线。



## 2026-11-30 增量接续：射门动作输入边界与角色候选生命周期

- 新报告：[TacticalInputShotActionBoundaryAndRoleCandidateLifecycle](../reverse-engineering/FM27_27.1.1_TacticalInputShotActionBoundaryAndRoleCandidateLifecycle_20261130.md)（checkpoint）。
- 复用 Run 46234414817、46237081010、46240706565、46353430581 的既有 Artifact；未重复大范围扫描。
- `0x180014220` 由 `0x180020DC0` 和 `0x18610A990` 调用，读取 action context `+0x6D90` 的 bits 17/18 并返回动作码；`'8'` 进入 goal-directed target geometry。但当前尚未将 bits 17/18 追溯到具体命名 PI/角色/职责/TI。
- `0x1847A5840` 填充动作上下文中的位置、阶段、时间、距离、相关球员空间块和多组 `+0x6D90` 状态位；本次检查未发现它直接读取 IP/OOP compact role/duty 字段 `+0x22D8/+0x22DC/+0x22E0/+0x22E4` 或团队槽表 `+0x1938/+0x1C58`。不把这些上下文位误称为具体战术指令。
- 更直接的角色路径：`MATCH_PLAYER+0x22D8`（IP role compact ID，9=Winger）→ `0x184748AD0` category 4 role branch → `0x18473C7C0` 将 factor 乘入候选分数 `+0x9C` 并执行候选接受/active-record处理 → `0x18473A8E0` 将接受候选追加到共享数组；`0x180007760` 后续调用 `0x18474D290` 选择记录、复制到 `context+0x470` 并按动作码分派。
- 证据边界：已确认角色影响候选评分/接受路径；尚未闭合 pre-append score 与最终 selector score 的同一记录字段连续性，也未证明该角色条件候选的 handler 输出进入实际球员/球执行或正式进球/比分写入。
- **下一批优先研究**：恢复 `0x18473A8E0 → 0x18473C7C0` 的 ABI 与候选记录指针身份；验证 `+0x9C`、`+0xB4` 在追加前后的数据连续性；确认 `0x18474D290` 是否重算/覆盖角色因子分数；追踪被选中的候选动作 handler 至实际执行消费者。暂停 `0x180014220` bits 17/18 的命名战术输入支线，除非出现直接字段来源。
- 无单变量比赛测试；无 FMF 生成或修改。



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

## 接续规则
1. 每轮以仓库最新 commit、报告、Artifacts 和 Actions 结果为唯一进度起点。
2. 已完成或明确停止的旧支线不得重复启动，除非出现新的直接证据。
3. 每批优先推进 3–5 个彼此关联的研究目标；数量不是配额，不得凑数。
4. 当前分支不合格时只停止该分支，自动切换到下一个能直接连接具体战术参数与实际行为/正式结果的方向。
5. 复用已有 Artifact，避免重复全量扫描；遇到可修复错误先修复并重试。
6. 每批结束更新研究报告与交接记录，写明新增证据、证据等级、停止理由和下一步具体任务。
7. **禁止单变量比赛测试。** 未来赛果验证必须使用机制相关的多参数战术组合与批量/重复样本；不能可靠归因时保持未验证。
8. 不得声称对话结束后会无限后台运行；只有真实权限障碍或需要用户提供不可替代资料时才暂停。

## 2026-11-30 新增：coordinator 候选 +0xB4 字节和通用分派

- 新报告：[CoordinatorCandidateByteB4AndGenericDispatch](../reverse-engineering/FM27_27.1.1_CoordinatorCandidateByteB4AndGenericDispatch_20261130.md)。
- 0x184731980 将栈描述符 &uStack_1c8 传给 0x18473A8E0；该描述符 +0xB4（uStack_114）调用前初始化为 0x01，producer 只读不写，故本 coordinator 路径的候选动作字节为 0x01。selector 评分类别为 6，最终 dispatcher 进入 0x18000D090 通用 handler，不是射门 handler。
- 尚未确认通用 handler 是否提交 live player/ball action，也未到事件/比分。下一步追其实际动作消费者；若无法闭合则停止该分支并转向其他有明确命名战术输入的直接动作消费者。

## 2026-11-30 接续点：Winger 候选分支停止，转向凶狠铲抢 PI 31

- 最新报告：[RoleCandidateDispatchBoundary_TacklePI31Entry](../reverse-engineering/FM27_27.1.1_RoleCandidateDispatchBoundary_TacklePI31Entry_20261130.md)。
- 角色候选分支的 `0x18000D090` → `0x1800A6AC0` 已确认是候选评分写入 `+0x9C`，没有 live action/比分写入；`+0xB4=0x37` 特殊候选经 `0x184BE8E60` 几何检查后也进入同一候选 gate/通用评分 handler。停止该 Winger 角色候选分支，不重复扩展。
- 下一研究参数：**凶狠铲抢 PI option ID 31（类别13：铲抢）**。已确认 `0x182B57BA0` 将 PI 类别11..14路由到 OOP slot，`0x181AA0C00` 调用 `0x1828BDF20` 应用 OOP option，option ID 31 位于该 helper 的 one-hot 设置范围；`0x180103A10` 同步 OOP slot 记录到 MATCH_PLAYER OOP 状态区。
- 继续任务：①定位 PI31 精确存储字段/数组项；②找读取该字段的原生铲抢决策函数；③追实际铲抢执行及球权、犯规/牌事件；④追到正式进球/比分。若止步候选评分/资格门控则停止该参数分支。无单变量测试，无 FMF 修改。

## 2026-11-30 增量接续：PI31 OOP carrier 字段边界
- 新报告：[TacklePI31_OOPCarrierFieldBoundary](../reverse-engineering/FM27_27.1.1_TacklePI31_OOPCarrierFieldBoundary_20261130.md)。
- `0x1828BDF20` 的 option-specific 路径对 option ID < `0x2B` 设置 `1ULL << option_id`；PI31 对应 mask `0x80000000`。bitset 地址由 `0x180027B90` 返回，本批未反编译该 helper，不能把返回地址直接认定为 slot `+0x40`。
- `0x180103A10` 将 OOP source record 的 `param_3[8]`（record `+0x40` qword）复制到 MATCH_PLAYER `+0x1390`；因此 `+0x1390` 是 PI31 OOP snapshot 的候选 carrier，bit31 对应关系待进一步证明。
- 尚无 `MATCH_PLAYER+0x1390` bit31 reader，更无铲抢行为/球权/犯规/牌/正式比分证据。既有球员—球事件/通知队列不是 PI31 行为消费者，不能替代。
- 下一批严格限定：①反编译 `0x180027B90`，核对 bitset pointer 与 source record `+0x40`；②扫描 MATCH_PLAYER `+0x1390` bit31 的读者；③仅对直接命中者追铲抢决策、执行和对应事件；④无直接 reader 时停止 PI31 分支并自动切换其他具名战术输入。无单变量测试，无 FMF 修改。


## 2026-11-30 最新保存点：PI31 OOP reader 扫描已触发
- 当前唯一活动参数：凶狠铲抢 PI31（option ID 31，OOP 类别13）。Winger 候选评分/通用 handler 与 PI4 空间目标支线均已停止。
- 已更新 `.github/workflows/fm27-instruction-option-tables.yml`：新增 helper seed `0x180027B90`，并运行 `scan_native_field_offset_refs.py --offset 0x1390`，将命中的 reader 函数自动加入 Ghidra decompilation seeds。
- Workflow 触发提交：`5647e8bdc875a81487e4d9c0b248e5e295120694`；Run [46361681621](https://github.com/eslaulau/FM27-Exporter/actions/runs/46361681621) 正在执行。当前步骤已完成 native package 下载校验、选项表提取、PI applier/helper decompilation，正在执行 caller/helper callgraph；最终 artifact 尚未上传。
- 接续动作：先检查 Run 46361681621 状态和 artifact；下载 `FM27-Instruction-Option-Tables-And-Applier`，从 helper `0x180027B90` 确认返回 bitset 指针，再从 `+0x1390` READ xrefs 中筛选真正检查 mask `0x80000000` 的函数。只有找到直接 PI31 reader 才追铲抢决策、动作执行、球权/犯规/牌事件与正式比分。
- 不能把 `+0x1390` 的一般读取、角色 compact ID 派生、状态同步、事件队列或候选评分写成铲抢执行。若无直接 reader，停止 PI31，自动换到其他具名战术参数。无单变量测试，无 FMF 修改。


## 2026-11-30 PI31 carrier 纠错（优先级高于此前 +0x1390 假设）
- 新增反编译 `0x180027B90`（Run 46361681621 / Artifact 15351185820）：它在三指针动态数组中按首 qword key 查找/插入 0x18 字节记录，并返回记录 `+0x08` 的位集 qword 地址；不是固定偏移 accessor。
- `0x1828BDF20` 在 OOP option-specific 路径中调用该 helper，并对返回 qword 执行 `1ULL << option_id`；PI31 写入动态记录 bit31（`0x80000000`）。
- `0x180103A10` 将 OOP source record 的 24-byte 动态 option record 数组复制到 MATCH_PLAYER `+0x13A0` 起始描述符，并复制一份镜像到 `+0x1358`；数组记录步长 `0x18`。`param_3[8]` 另行复制到 `+0x13D8/+0x1390` 并派生 OOP compact role/duty，因此 **`+0x1390` 是 OOP flags/role 镜像，不是 PI31 bitset carrier**。先前 +0x1390 载体假设已正式撤销。
- Run 46361681621 的 `+0x1390` 扫描有 126 个引用，但不构成 PI31 reader 证据；该次动态 seeds 因字面量换行转义错误未成功反编译 readers，已修复脚本。修复后的 workflow 改为扫描 `+0x13A0/+0x13A8/+0x13B0` 与镜像 `+0x1358/+0x1360/+0x1368` 的 READ xrefs，并只将读取函数加入 Ghidra seeds。
- 修复 workflow 提交 `db333c58edef4581c96ac33db93123bd1037f61c`；Run [46362405529](https://github.com/eslaulau/FM27-Exporter/actions/runs/46362405529) 待完成。尚未证明直接 PI31 reader、实际铲抢、球权/犯规/牌或正式比分。下一步按新 artifact 筛选动态数组 READ 消费者，必须确认 MATCH_PLAYER 对象来源、24-byte 记录访问和 bit31 检查。无单变量测试，无 FMF 修改。

## 2026-11-30 最新接续：PI31 定向 reader 扫描完成并停止
- Run [46362405529](https://github.com/eslaulau/FM27-Exporter/actions/runs/46362405529) 已 success；Artifact `15351317221`。
- 报告：[TacklePI31_DynamicArrayReaderBoundary](../reverse-engineering/FM27_27.1.1_TacklePI31_DynamicArrayReaderBoundary_Run46362405529_20261130.md)。
- 已确认：`0x180027B90` 返回 24-byte 动态记录的第二 qword bitset 地址；PI31 写入 bit31（`0x80000000`）。数组主描述符 `+0x13A0/+0x13A8/+0x13B0`，镜像 `+0x1358/+0x1360/+0x1368`。
- 本轮扫描 230 个候选函数、844 个确认内存操作数；未找到可确认的 bit31 专用 reader 或铲抢动作消费者。代表性 `0x1800B73D0/0x1800BC050` 是 24-byte 数组复制及对象关联状态迁移。旧 `+0x1390` carrier 假设继续撤销。
- **PI31 分支停止**：结论只限本轮定向 xref/反编译候选范围，不等于证明整个二进制绝无 reader。没有铲抢执行、球权/犯规/牌或正式比分证据。
- **下一步**：从 fm-ta 现有参数目录中选一个不同且映射明确的 PI/TI，确认 option ID、IP/OOP 阶段与具体动作语义后，再定向追 reader→动作执行→事件/正式结果。不要重跑 PI31/Winger/PI4 旧分支；无单变量测试，无 FMF 修改。

## 2026-11-30 下一参数切换：IP「减少射门」PI19
- PI31 分支已停止，详见 [TacklePI31_DynamicArrayReaderBoundary](../reverse-engineering/FM27_27.1.1_TacklePI31_DynamicArrayReaderBoundary_Run46362405529_20261130.md)。
- 新研究参数：IP 球员指令组 ID 6「射门」中的 option ID 19「减少射门」（SHOOTING / SHOOT_LESS_OFTEN）；option ID 18 是「更多射门」。映射来自 fm-ta `catalog.json`（fm-ta main commit `cbb3a0fff0f52b49065723ee777b96acd39671ac`），本轮未修改 fm-ta。
- `0x180103A10` 显示 IP 动态 option 数组主描述符位于 MATCH_PLAYER `+0x12C8/+0x12D0/+0x12D8`，镜像位于 `+0x1280/+0x1288/+0x1290`；与 OOP PI31 的 `+0x13A0/+0x1358` 数组分开。
- `0x1828BD9C0` / `0x1828BEA20` 调用 `0x180093920`；该 helper 作为 IP option record accessor 候选，实际语义待反编译核验。
- 新报告：[IPShootLessPI19_ReaderTraceEntry](../reverse-engineering/FM27_27.1.1_IPShootLessPI19_ReaderTraceEntry_20261130.md)。新 workflow 提交 `d7342664e7806c8b8c13f8196f61eb69837b1166`；Run [46364588791](https://github.com/eslaulau/FM27-Exporter/actions/runs/46364588791) 正在执行 Ghidra 反编译，扫描 IP 数组字段并加入 READ xref 函数 seeds。待 artifact 后判断是否进入真实射门决策/执行；不把写入或候选评分视为射门行为证据。
- 无单变量比赛测试，无 FMF 修改。


## 2026-11-30 连续接续审计：PI19 历史路线去重与 workflow 缺口

- 当前活动 Run：[46364588791](https://github.com/eslaulau/FM27-Exporter/actions/runs/46364588791)，commit `d7342664e7806c8b8c13f8196f61eb69837b1166`；已完成 DLL 校验与 option table 提取，Ghidra decompile 步骤仍在运行，artifact 尚未产生。
- 本轮复用既有报告而未重复扫描：`ShootingPIToShotDecision_Disposition_Run46341288092`、`InstructionRecordLifecycleAndPlayerStatePropagation_Run46290582738`、`ShotActionDecision_Run46234414817`、`GoalShotDecision_RegistryAndShotResultGate`。
- **去重警告：** Run 46341288092 已停止过 PI19 的 MATCH_PLAYER `+0x12A0/+0x12A8/+0x12B0` 向量到已知 shot/action pipeline 的路径；当前 Run 46364588791 改扫 `+0x12C8/+0x12D0/+0x12D8` 与镜像 `+0x1280/+0x1288/+0x1290`。Run 46290582738 描述 `0x180103A10` 将 IP 源记录复制到 MATCH_PLAYER `+0x12C0` 起始区域。必须用本轮 artifact 核对真实 descriptor、步长和对象身份；不能将两个偏移集合默认为同一向量，也不能重复宣称 PI19 已接入射门链。
- **workflow 缺口：** 第 6 步动态 xref reader seeds 只进入 Ghidra decompilation；第 7 步 callgraph 的 target 列表是硬编码的，未包含动态 readers。下一次 workflow 修订应从 xref JSON 读取 reader VA 并传入 direct-callgraph 的 `--target`。同时把 access filter 从严格等于 `READ` 改为识别含 READ 的 `READ+WRITE`，避免漏掉读改写访问。
- **下一批任务（连续推进，不等待空转）：** ①核验 Run 46364588791 artifact 与 Ghidra 输出；②对齐 `0x180093920`、`0x180103A10` 及 `+0x12A0/+0x12C8` 结构；③查 option 19/bit19 的真实读取；④把命中的 reader 加入 callgraph 并追射门动作消费者；⑤若证据显示与已停止的旧路径重复则停止 PI19，自动切换到下一个具名战术参数。
- 没有新增实际射门、正式进球、比分或赛果证据。禁止单变量比赛测试，不生成或修改 FMF。


## 2026-11-30 PI19 artifact correction and corrected reader scan

- Run 46364588791 completed success; Artifact 15352910473 (7db81ae3...).
- 0x180093920: sorted 0x18-byte record lookup by first qword key; returns second qword (record+8) bitset pointer. 0x1828BD9C0 applies 1ULL << option_id; PI19 is bit 19 in that qword. Ghidra reports BODY_BYTES=1 despite long decompilation; verify function boundary.
- 0x180103A10 exact IP vector layout: primary begin/end/capacity +0x12C0/+0x12C8/+0x12D0; mirror +0x1278/+0x1280/+0x1288. +0x12A0/+0x12A8/+0x12B0 is a different 0x10-byte-stride vector, sourced from +0x12E8/+0x12F0/+0x12F8.
- This corrects Run 46341288092's mistaken +0x12A0 PI-vector assumption. Its negative result does not close PI19. Do not repeat that scan.
- Old Run 46364588791 scanned wrong descriptor fields (missed +0x12C0/+0x1278; included +0x12D8/+0x1290) and included implicit default +0x6D90; 146 decompilations succeeded, 3 failed. No direct bit19 reader/action consumer confirmed from this artifact.
- Corrective commits: scanner a63cb8bf28e1d10e70497803c6733b33d9fd2f0d; workflow 7483d120741bbda760a1b4009832686947a16d99. New workflow scans the correct six descriptor fields, accepts READ+WRITE, includes 0x180104010, and passes dynamic reader VAs to callgraph targets.
- Next 3–5 tasks: check corrected workflow run/artifact; verify 0x18-record traversal and bit19 readers; filter serialization/copy/lifecycle/local-stack references; follow true readers into shooting decision/action handler; if no action consumer exists, stop PI19 and switch to another named tactical parameter. No single-variable tests, no FMF changes.


## 2026-11-30 descriptor-base correction — workflow run #8 is interim

- Correct 0x18-byte PI option-record descriptors from 0x180103A10: primary begin/end/capacity = +0x12C8/+0x12D0/+0x12D8; mirror = +0x1280/+0x1288/+0x1290. Adjacent +0x12C0/+0x1278 are scalar metadata, not begin pointers.
- +0x12A0/+0x12A8/+0x12B0 is a separate 0x10-byte-stride vector, not the PI option-record array. Thus the old Run 46341288092 negative +0x12A0 result still does not close PI19.
- Correction: workflow commit 7483d120741bbda760a1b4009832686947a16d99 shifted the descriptor offsets by 8 bytes in the wrong direction. Run 46366721968 is in progress; let it finish to obtain the 0x180104010 helper decompilation, but do not treat its field xrefs as final. Immediately after completion, restore the correct six descriptor offsets while keeping READ+WRITE filtering, removal of implicit +0x6D90, and dynamic reader callgraph integration.
- No direct bit19 behavior reader, actual shot execution or score mutation is yet confirmed.


## 2026-11-30 accessor direct-caller targets

- Reused the existing Run 46364588791 callgraph; no rescan. 0x180093920 has 11 direct callers: 0x18016EDB0, 0x1828BD9C0, 0x1828BE450, 0x1828BEA20, 0x1828BF080, 0x1848245C0, 0x1848443C0, 0x18484B500, 0x18484EDB0, 0x18492ED70, 0x184991EE0.
- Positive control 0x1848443C0 walks team slot records at +0x1938, obtains the same 0x18-byte option-record bitset, tests bit34 (0x400000000), and conditionally clears option ID 0x22 through 0x1828BEA20. This is a direct dynamic-option consumer for specific marking (PI34), not PI19/shot evidence.
- Next batch should seed/decompile the remaining direct accessor callers, classify setter/normalizer/reader, and isolate any actual bit19 consumer before tracing a shooting action. Do not treat the PI34 positive control as proof for PI19.


## 2026-11-30 corrected workflow #9 — descriptor offsets restored and direct callers seeded

- Superseding workflow commit: 4d9b491ea8bf3d028f06820c28d83a380888f385. Run [46367696015](https://github.com/eslaulau/FM27-Exporter/actions/runs/46367696015) has been queued.
- Restored the correct primary/mirror 0x18-byte option-record descriptor offsets: +0x12C8/+0x12D0/+0x12D8 and +0x1280/+0x1288/+0x1290. Kept the scanner fix (explicit offsets do not add +0x6D90), READ+WRITE filtering, helper seed 0x180104010, and dynamic reader callgraph targets.
- Added the direct callers of 0x180093920 as Ghidra seeds and callgraph targets: 0x18016EDB0, 0x1828BE450, 0x1828BF080, 0x1848245C0, 0x18484B500, 0x18484EDB0, 0x18492ED70, 0x184991EE0. Existing 0x1848443C0 remains the PI34 structural positive control.
- Run 46366721968 used the interim shifted offsets and is superseded; do not use its descriptor xref set as the final PI19 reader set. Its artifact is not needed for this corrected pass.
- Next: complete Ghidra, inspect 0x180104010 and all accessor callers, identify bit19 readers, then trace the matching caller to shot decision/handler/action. No actual shooting/score effect is claimed yet.


## 2026-11-30 callsite audit and positive-control boundary

- Recounted Run 46364588791 callgraph TSV: 0x180093920 has 11 direct callers and 30 direct CALL sites. Caller counts: 0x18016EDB0(1), 0x1828BD9C0(4), 0x1828BE450(3), 0x1828BEA20(3), 0x1828BF080(3), 0x1848245C0(7), 0x1848443C0(1), 0x18484B500(5), 0x18484EDB0(1), 0x18492ED70(1), 0x184991EE0(1).
- Decompilation of 0x1848443C0 confirms a real dynamic option-bit reader: team-slot 0x18-byte record vector, bit34 mask 0x400000000, and option ID 0x22 passed to 0x1828BEA20. This is PI34 only, a positive control for reader structure—not PI19 evidence.
- Corrected Run 46367696015 seeds the remaining eight direct accessor callers. Its Ghidra decompile is still in progress; no artifact or bit19 conclusion yet.


## 2026-11-30 Ghidra function-body validation gate

- Audited Run 46364588791 artifact: 149 requested seeds, 148 report BODY_BYTES=1 and one BODY_BYTES=2687. This strongly indicates the `-noanalysis` + `disassemble(entry)` + `createFunction(entry,null)` workflow is creating one-instruction function bodies for most seeds; decompiler C output can still exist but function boundary metadata is not reliable.
- Ghidra Function API provides `setBody(AddressSetView)` and FunctionManager provides `createFunction(name, entry, body, source)`. Next tooling task: derive exact function `[begin,end)` from PE x64 Exception Directory (.pdata), disassemble the complete range, set exact Ghidra body, and report start/end/byte count. Keep the old artifact provisional; do not treat `BODY_BYTES=1` as native function size.
- This is a tooling correctness fix, not PI19 evidence. The corrected Run 46367696015 still needs its own artifact and direct-caller inspection.


## 2026-11-30 latest parallel validation runs

- Run 46367696015: corrected broad PI19 workflow; Ghidra decompilation step 6 completed, direct-callgraph step 7 in progress; artifact pending.
- Run 46368887946: independent bounded direct-caller workflow; native package validation and exact `.pdata` range resolution for all 13 seeds succeeded; bounded Ghidra step 6 in progress; artifact pending.
- New exact range extractor commit `6ef9be44555fb6770dd3399aa1ed017a5e8652ca`; bounded Ghidra script commits `585fea8389c9ba955579889b942ced461c72865f` and `77133852fbe4f4af9e55a9a8ad631e5e38102fc4`; workflow commit `9eaf56dd3f418a620a7ac72c8cdf5b96082f739c`.
- The `.pdata` parser has passed against the actual FM27 binary for 13 exact seeds. Do not treat a decompilation as validated unless its Ghidra body byte count equals the `.pdata` range size.
- Next: inspect bounded caller bodies and classify each direct accessor caller; then inspect the broad workflow's corrected xrefs and callgraph. No PI19 action/score conclusion yet.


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



## 2026-11-30 resume checkpoint — action-family branch

**Resume from the sole repository `eslaulau/FM27-Exporter`; target FM27 27.1.1+2511875.**

Completed evidence:
- Run `46386383058`, Artifact `15361530925`: focused +0x470 scan/decompilation, 44/44 exact .pdata functions. No same-pointer reader for role-gate action-context `+0x470` was established. Treat `0x1847D82E0` as vector descriptor synchronization, `0x1847DD490` as scratch-record initialization, and `0x184769EB0` as a different spatial object. Park the category-4 Winger role scratch branch.
- Run `46386731315`, Artifact `15361127353`: 24/24 exact action-dispatcher branch functions decompiled. Continue with `0x1842D8BF0` and `0x1842D80A0` and their shared helpers `0x184782B90`, `0x18482FD50`, `0x1847BA760`, `0x1847F2FA0`, `0x184746E70`, `0x183592B70`, `0x18489DC80`.
- Run `46386161687` failed only due to seed cap (278 > 110). Workflow was fixed in commit `c5daa853b4061ae27826d725a35a5513964b21a4` by bounding caller seeds to 70; Run `46389303891` queued at checkpoint time.

Detailed report: [Action dispatcher branches + role active-record audit](../reverse-engineering/FM27_27.1.1_ActionDispatcherBranchesAndRoleActiveRecordAudit_20261130.md).

Next: prove whether the action-family wrapper/callees enqueue a persistent action/event, update a player movement sample, or call a real movement/action writer. Follow the same record/object pointer across the boundary. Only after that trace connect to formal match events, goals, score and results. Do not resume PI41 broad scans, Winger scratch scans, single-variable match tests, FMF edits, `fm-ta` edits, or the abandoned local simulator path.


Workflow maintenance follow-up: corrected bounded action-branch workflow Run `46389303891` completed successfully (Artifact `15362730637`; 24/24 exact `.pdata`, 24/24 Ghidra, zero unresolved). The 278-seed overflow is resolved; this adds pipeline confidence, not new engine semantics.


## 2026-11-30 latest resume — named Attack Duty behavior path

Repository remains `eslaulau/FM27-Exporter`; target build FM27 27.1.1+2511875. Strict admission rule applies: every new task must name the TI/PI/role/duty parameter and identify the missing link in `parameter → native calculation → actual behavior/event → official goal/score/result`.

### Completed this round
- Rechecked Run `46389303891` / Artifact `15362730637`: 24/24 exact `.pdata` bodies and 24/24 Ghidra decompilations. `0x1842D8BF0/0x1842D80A0` calculate `0x27/0x28` target/trajectory values and flags; no tactical-input source or formal action/score effect is established. Park this generic branch.
- Switch to named IP Attack Duty compact ID `0x5F` vs Support Duty `0x5E`. Existing exact-body evidence in `FM27_27.1.1_AttackDutySpatialBranch_RoleDirectionSearch_20261129.md` proves `0x1848B68D0` selects distinct spatial candidate scaling branches by duty.
- `0x184856010` calls `0x1848B68D0` at `0x18485987D`; the behavior output chain is `0x184856010 → 0x18485B2B0 → 0x1800AFA30 → 0x1848B68D0`. `0x1800AFA30` writes four target floats into the caller-owned behavior record.
- The record is postprocessed by `0x18485CE60/0x18485F3A0`; parent `0x184856010` then passes the same 0xD0 record to `0x18485A2A0` (callsite `0x1848569ED`), which can modify target coordinates and action/type `+0xB4` in place.
- Current evidence ends at structured behavior output and normalization. It does not prove live movement, action execution, formal event, goal, score, or result effect.

### Next bounded task
Trace the same 0xD0 record after `0x18485A2A0`: follow `+0xB4` and target coordinates into any concrete player/ball action executor. Compare with `0x182AFB290` and `0x1847CD7D0` only if object-pointer continuity can be proven. Treat player-reference lists and event-like queues as association/notification state until a true action consumer is demonstrated. If the named duty branch does not reach an action consumer, stop it and switch to another named tactical parameter; no broad generic `+0xB4` scan.

Report: [Action wrapper audit + Attack Duty behavior path](../reverse-engineering/FM27_27.1.1_ActionWrapperAudit_AttackDutyBehaviorPath_20261130.md).
No FMF changes, no fm-ta changes, no single-variable match tests, no abandoned simulator work.


### 最新补充：同一0xD0记录已到达父级类型分派，但尚未到动作执行
Run `46383613801` / Artifact `15358914742` 的 `0x184856010` 反编译显示：`0x18485A2A0` 规范化后，父级读取同一记录 `param_7[0xB][4]`。`0x53/0x55/0xBA/0xB4` 进入球员关联列表（目标对象 `+0x1FC8`，球员反向关联 `+0x20D0`）；`0xAA..0xAF`（排除 `0xAB`）追加本地类型 `0x0F` 的0x14字节条目到父级 `+0xF00` 缓冲区。这是同一记录的真实父级消费，但只能分类为关联/通知队列，不能称为动作执行或正式比赛事件。下一步追这些队列的真实消费者，验证目标坐标是否传到执行器。


### 2026-11-30 latest pointer-lineage correction: context-owned event-like array
The `lStack_108` local in `0x184856010` is not stack memory: function entry assigns `lStack_108 = param_3`. Caller `0x184850710` assigns `lStack_128 = param_1 + 0x12F40` and passes it as arg3 to `0x184856010` at `0x184851333`. Therefore on this caller path the array begins at match-context `+0x12F40`, with its count at `+0x13E40` (`+0xF00` relative to the passed pointer). Codes `0xAA..0xAF` except `0xAB`, under the parent's flag gate, append a 0x14-byte local type-`0x0F` entry (fields at +0/+4/+5/+6); maximum count `0xC0`. This is a match-context-owned event-like array, but no formal match-event semantics or executor is established.

The association list is separate: resolve a slot object from `param_1+0x290`, increment `+0x21D8`, write current player pointer at `+0x1FC8 + index*8`, and set current player's reverse pointer `+0x20D0`. Treat as association state.

The active workflow Run `46392299931` currently scans `+0xF00/+0x1FC8/+0x20D0`. The next bounded extension must add absolute context offsets `+0x12F40/+0x13E40` so consumers that address the parent object directly are not missed. Report updated: [Action wrapper audit + Attack Duty behavior path](../reverse-engineering/FM27_27.1.1_ActionWrapperAudit_AttackDutyBehaviorPath_20261130.md).


### Run 46392299931 — behavior queue and association audit
Artifact `15364276790`, SHA-256 `53badb6569e3d9ae614ff0c7a96aff0eb3090509f961d749854bc1312350d128`; 144,876 runtime functions, 432 candidates, 571 operands, 42/42 exact `.pdata` and Ghidra bodies.
- `0x184856010` arg3 is match-context `+0x12F40` on caller `0x184850710` at `0x184851333`; queue count is at `+0x13E40`, stride `0x14`, cap `0xC0`. Attack Duty path appends local type `0x0F` for `0xAA..0xAF` except `0xAB` under its flag gate.
- Multiple other native producers append other types to the same bounded layout. `+0xF00` reads are often count-before-append, not queue consumption.
- `0x18483B820` removes reciprocal player associations; `+0x1FC8/+0x21D8/+0x20D0` is association bookkeeping. No type-0x0F consumer or action/official event/score effect is proven.
- Report: [Behavior queue producer and association lifecycle](../reverse-engineering/FM27_27.1.1_BehaviorQueueProducerAndAssociationLifecycle_Run46392299931_20261130.md). Follow-up Run `46393118326` scans absolute context offsets `+0x12F40/+0x13E40`.


### Run 46393118326 — shared queue now linked to same-tick movement + behavior orchestration
Artifact `15364407565`, SHA-256 `d01e6c7d9154ac0662150211b14d581eabe12b518ca956e877bee95f0cfc7e09`; scan 5 offsets, 495 candidate functions, 776 operands; 69/69 exact `.pdata` and Ghidra bodies.
- `0x1842D3910` creates `lVar28 = context+0x12F40`. Callsite `0x1842D5594` passes this to `0x1842D7AC0 → 0x184856010`; Attack Duty path appends local type `0x0F` under its type/flag gate.
- Same owner calls `0x1842D58E0` at `0x1842D4604`, which passes the same queue base to `0x182AFB290`. This is the confirmed player position materializer: under tick/status gates it copies player sample `+0x150..+0x15F` to current position `+0x140..+0x14F`, and independently appends type `0x56` to the same queue.
- This proves same-tick orchestration and a shared context pointer, not that type `0x0F` causes the position writer. `0x182AFB290` only reads queue count before appending; it does not read/dispatch existing type `0x0F` records in the inspected body.
- At callsite `0x1842D4B8E`, `0x1842D3910` also calls `0x1800A1AB0` with the same queue base. This is the highest-priority queue-consumer candidate. Run `46393984464` adds exact seeds for `0x1800A1AB0`, `0x180079B40`, `0x184808E10`, `0x18003AD90`, `0x180069A30`, `0x18019CA20`, `0x182AFB290`, and association count `+0x21D8`.
- Report: [Shared context queue to movement and action orchestrator](../reverse-engineering/FM27_27.1.1_SharedContextQueueToMovementAndActionOrchestrator_Run46393118326_20261130.md).


### Run 46394338168 — queue forwarding helper audit
Artifact `15365299228`, SHA-256 `a8ca06eb92b559febcf7242d1628e29d27fda59ab90d7c99c87f560548895547`; six offsets, 533 candidates, 1,067 operands; 92/92 exact `.pdata`, 92/92 Ghidra bodies.
- `0x1800A1AB0` exact range `[0x1800A1AB0,0x1800A1C02)`, 338 bytes. It snapshots selected-side object `+0x1BB0` (0xD0), checks gates and prepares local state, then forwards the same queue pointer `context+0x12F40` as arg3 to `0x180195AB0(selected_object,param_2,param_3,param_4)`. No indexed queue reads/count traversal/type switch in `0x1800A1AB0` itself.
- Exact typed producers: `0x184C01070` type `0x1F`; `0x184C009C0` type `0x56`; `0x184C10450` type `0x29`; `0x184C01680` type `0x2B`; `0x18019CA20` type `0x55`; `0x184409880` type `0x1D`. All are count-before-append + 0x14 stride writes.
- `0x1847DB200` calls `0x180079B40(context+0x12F40,...)` with phase-selected event codes, but `0x180079B40` has no verified exact `.pdata` body yet.
- Treat the shared array as typed-record/notification-like, not an action queue, until a real reader is proven. Follow-up Run `46395090597` adds `0x180195AB0`, `0x18015CBC0`, and producer controls. Report: [Queue forwarding helper and typed-record producer audit](../reverse-engineering/FM27_27.1.1_QueueForwardingHelperAndTypedRecordProducerAudit_Run46394338168_20261130.md).


### Run 46395386998 — reject unbounded queue helper target
A separate exact-range workflow parsed the full 144,876-entry `.pdata` table for `0x180079B40`. It is neither an exact entry nor inside any recorded runtime-function range; the workflow stopped before Ghidra. Artifact `15365835485`, SHA-256 `736db72cdba3f9bbce6c50cdf182ca2c19cd72a6da3f103033626b8ab422fd67`. Do not guess its body boundary or treat it as a verified consumer. It may be non-unwind-annotated code or another target type; not decided. Queue report updated. Continue exact-body trace `0x1800A1AB0 → 0x180195AB0`; Run `46395090597` still decompiling its bounded batch.


### Run 46395090597 — exact queue pointer forwarded to 0x1842DE6D0
Artifact `15365409674`, SHA-256 `5f15d405aeec471696b391c8ec48228a3087ebeaaebf9b9dbb69d17b15b368c1`; 533 candidates, 1,067 operands; 94/94 exact `.pdata`, 94/94 Ghidra bodies.
- `0x180195AB0` exact range `[0x180195AB0,0x180195FEC)`, 1,340 bytes. No direct queue field accesses or indexed reads/type dispatch. It processes selected-player timing/state and local behavior state.
- Under gates `(context+0x12ED7)&1 == 0`, `context+0x1556C != 2`, `context+0x1556A == 4`, it forwards the unchanged queue pointer as arg2 to `0x1842DE6D0(param_1,param_3)`.
- Proven pointer chain: `0x1842D3910 → 0x1800A1AB0 → 0x180195AB0 → 0x1842DE6D0`; last function's queue semantics pending.
- Follow-up Run `46395678052` includes exact seeds `0x1842DE6D0`, `0x1842DE650`, `0x1842DE5F0`. Report: [Queue-forwarded behavior state and next consumer candidate](../reverse-engineering/${report}).


### Run 46395678052 — stop queue branch at non-.pdata target; pivot to 0xD0 record
Artifact `15366665397`, SHA-256 `6523de23840aa6ee44c1d7db985e8eb5dc9aed8096de4c27e2dbaf7a2140da0b`. Of 97 seeds, 94 exact `.pdata` entries resolved; `0x1842DE6D0`, `0x1842DE650`, `0x1842DE5F0` had no exact entry and no containing runtime-function range. Ghidra was skipped. Do not guess bodies. Queue branch pauses at this boundary.

Pivot: trace the same 0xD0 behavior record after `0x18485A2A0` from parent `0x184856010`; follow action type byte `+0xB4` and target coordinates into actual executor, cross-check central dispatcher `0x1800A32E0` and wrappers `0x1842D8BF0/0x1842D80A0`. Active Run `46395899145` includes exact seeds `0x18485A2A0`, `0x18485CE60`, `0x18485F3A0`, `0x18485B2B0`, `0x1800A32E0`, `0x1842D8BF0`, `0x1842D80A0`, `0x1842D7AC0`.
Report updated: [Queue-forwarded behavior state and next consumer candidate](../reverse-engineering/${report}).


### New confirmed same-record handoff: Attack Duty → central action dispatcher
Exact wrapper `0x1842D7AC0` copies player `+0x1BB0` (0xD0 bytes) into caller-owned `param_7`, passes that exact pointer to `0x184856010` for behavior generation/normalization, then calls `0x1800A32E0` at `0x1842D7BE5` with the same pointer as dispatcher arg4. Thus the pointer-continuous chain is `0x1842D7AC0 → 0x184856010 → 0x1800A32E0`. The dispatcher reads record `+0xB4`; its `0x27/0x28` branch calls `0x1842D8BF0/0x1842D80A0` for target/trajectory calculations. Wrapper later updates tick `+0x98`, conditional type mirror `+0xB5`, player pointer `+0x68`.

This confirms the named Attack Duty behavior record reaches the native central action dispatcher. It does NOT prove final live player XY/ball state, formal event, goal, score, or result effect. Next trace the same record/action-specific outputs into concrete player/ball state writers, with exact pointer continuity. Reports: [Action wrapper audit](../reverse-engineering/FM27_27.1.1_ActionWrapperAudit_AttackDutyBehaviorPath_20261130.md) §F; [Central dispatcher](../reverse-engineering/FM27_27.1.1_CentralActionRecordDispatcher_Run46385352726_20261130.md) §5.

Active bounded workflows: Run `46396163794` (9 exact D0 chain seeds), Run `46396046357` (offset-guided batch).

### Run 46396163794 — exact D0 behavior record → central dispatcher chain
Artifact `15366261361`, SHA-256 `1987db2111cf3488d056d13b662d172d507a97b9aebd546e2ff5e5eef2e873f0`; 9/9 exact `.pdata`, 9/9 Ghidra bodies.
- Exact functions: `0x1842D7AC0`, `0x184856010`, `0x18485B2B0`, `0x18485CE60`, `0x18485F3A0`, `0x18485A2A0`, `0x1800A32E0`, `0x1842D8BF0`, `0x1842D80A0`.
- `0x1842D7AC0` copies player `+0x1BB0` into caller-owned 0xD0 `param_7`, passes same pointer to `0x184856010`, then at `0x1842D7BE5` passes the same pointer as arg4 to `0x1800A32E0`. Same-record chain is proven.
- Dispatcher reads record `+0xB4`; action codes `0x27/0x28` call `0x1842D8BF0`, `0x25/0x26` call `0x1842D80A0`. Those handlers calculate target/trajectory outputs; they do not directly write player current XY `+0x140/+0x144`.
- Next: trace action-handler output and dispatcher return to a concrete player sample/current-position or ball-state writer, preserving pointer lineage. No formal event/goal/score/result effect proven.
- Report: [D0 behavior record to central action dispatcher](../reverse-engineering/${report}). Broad scan Run `46396046357` passed scanning and exact `.pdata`, still decompiling extra candidates.


### New next-stage lead: per-player D0 record batch aggregation
`0x1842D3910` initializes 52 per-player scratch slots at local `puVar32+0x260`. Ghidra's base is `undefined4*`, so index stride `0xD0` means byte stride `0x340`; each slot begins with a 0xD0 behavior/action record plus additional scratch metadata. At `0x1842D5594` it calls `0x1842D7AC0` for one player's slot and `0x1842D7DD0` for the paired path. It then calls `0x184C27DE0` on paired-player scratch and `0x18002D760(result, pairedScratch, slotArrayBase)` on the full per-player array. Other branches use `0x18002CF60`, `0x184991C80`, and `0x18484D000`.

This is a candidate aggregation/selection boundary, not yet proven executor. Run `46396888515` includes those exact seeds plus `0x18002D530`, `0x18002DA40`, `0x18002DCE0`, and known sample/current-position writers `0x1847CD7D0`/`0x182AFB290`. Run `46396770284` was cancelled during Ghidra after exact `.pdata` resolution when the workflow was expanded; do not count it as a decompilation result. Report updated: [D0 behavior record to central action dispatcher](../reverse-engineering/${report}) §5.


### Run 46396888515 — pair helpers classified; virtual live-position callback found
Artifact `15368680242`, SHA-256 `1f63b242c0f8f34d32ceb470320a3a8b5e388ea8911e9a6adc067fd0b1e2a133`; 21/21 exact `.pdata` and Ghidra bodies.
- `0x18002D760`, `0x184C27DE0`, `0x18002CF60`, `0x184991C80` resolve pair-record player indices `+0xBC/+0xBD`, fill player pointers and `+0x1BB0` state pointers, selecting per-tick scratch slots through a 52-bit bitset. They are pair-state resolvers, not executors.
- `0x18484D000 → 0x18002D530`: action record pointer is passed as `param_7`; callee reads `+0xB4`, branches through `0x18002D0F0`, `0x1842D95F0`, or `0x180099750`, then calls vtable slot `+0x48` on interface object `context+0x153F0`. The virtual call receives live player current-position pointer `player+0x140` plus action-derived fields. This is the strongest execution candidate so far, but actual vtable implementation and write effect are not yet proven.
- `0x18484D000` also conditionally calls `0x18002DA40`, which interpolates trajectory into record `+0x10` then calls central dispatcher; no direct current-position write shown.
- Active Run `46397227545` adds direct callees `0x18002D0F0`, `0x1842D95F0`, `0x180099750`, `0x1842D99E0`, `0x1801BC5D0`, `0x1847E44C0`.
- Report: [D0 behavior record to central action dispatcher](../reverse-engineering/${report}) §6.


### Run 46397227545 — same per-player record enters two post-generation paths
Artifact `15369520430`, SHA-256 `ce48b0c9f10bdf80eafe2cc6fb70e1742fa7a659b049312cd0d15981c7c81b0c`; 27/27 exact `.pdata` and Ghidra bodies.
- `0x1842D3910` computes per-player slot `puVar32 + playerIndex*0xD0 + 0x260` (base type `undefined4*`, byte stride `0x340`), passes it as arg7 to `0x1842D7AC0`, retains same pointer as `uVar15`, then passes it as arg6 to `0x18484D000` at `0x1842D5643`.
- `0x18484D000` forwards the same D0 record as arg7 to `0x18002D530` and `0x1847E44C0`.
- `0x1847E44C0` exact range `[0x1847E44C0,0x1847F1E6C)`, 55,724 bytes; reads record `+0xB4`, has 167 switch cases, reads player current XY `+0x140` for geometry but no direct current-XY/sample assignment in this body. Codes `0x27/0x28` call `0x180045730`.
- `0x18002D530` also reads record `+0xB4`, calls `context+0x153F0` interface vtable `+0x48` and passes `player+0x140` as an argument. Implementation not yet resolved.
- Next: Run `46397833519` traces `0x180045730` and direct helpers; Run `46397566868` scans all context `+0x153F0` references to find interface ownership/initializer and vtable implementation. Report §7: [D0 behavior record to central action dispatcher](../reverse-engineering/${report}).


### Run 46397833519 — action record is persisted at player+0x1AE0
Artifact `15368157308`, SHA-256 `57f510f68590e6c3c2bb9516bdd277b6f7763baaf28001d6f2f0c29c214fb477`; 32/32 exact `.pdata`, 32/32 Ghidra.
- `0x180045730` is the direct callee of `0x1847E44C0` action types `0x27/0x28`. It receives the same D0 action record and copies 0xD0 bytes into player object `+0x1AE0` after target/trajectory and state preparation. This is a confirmed player-owned action-record slot write, not current XY `+0x140` or sample `+0x150`.
- Run `46398262871` scans `+0x1AE0/+0x1AF0/+0x1B78/+0x1B94/+0x1B95` and source block `+0x1BB0/+0x1BC0/+0x1C48/+0x1C64/+0x1C65` for readers/promotion/materialization.

### Run 46397566868 — interface object ownership
Scan `context+0x153F0`: 120 candidates, 302 operands, 72/72 exact `.pdata` and Ghidra. `0x184C045E0` allocates a 0x3A0 object, calls constructor `0x184C04B40`, stores pointer at `context+0x153F0`; `0x184BFECC0` frees and clears it. Follow-up Run `46398346766` adds exact constructor seed; invalid adjacent target `0x184C04C20` removed after no `.pdata` entry.

Report sections 8-9: [D0 behavior record to central action dispatcher](../reverse-engineering/${report}).

### Run 46398262871 / 46398346766 / 46401510031 — typed +0x1AE0 audit and vtable thunk
- Run `46398262871`, Artifact `15369102098`, SHA-256 `81ead925ebc022113f1b947a0be333069e103c9d78f02ee7929e9967d45c76af`: 77/77 exact `.pdata` + Ghidra bodies. `0x1847E44C0` has six `player+0x1AE0` LEA sites, all followed by `0x184C35210` record-copy calls. No downstream read/dispatch proven.
- Offset collision warning: `0x180862590` dereferences `+0x1AE0` as a pointer; `0x183795730` initializes it to zero; `0x18006BB00` serializes it; `0x18484D320/0x18495E230` bitmask-update another large object; `0x18084F820` and `0x182B05590` pass same numeric offset to generic object helpers. Do not merge these with the action record without same-base pointer lineage.
- Run `46398346766`, Artifact `15368822125`, SHA-256 `cfa6e83474643c4dfd6344acbd80a861dba66ffbce5e31dd8211634a77ea1ae9`: exact constructor `0x184C04B40` writes vftable `0x184F94038`.
- Run `46401510031`, Artifact `15370810463`, SHA-256 `c1579b5e5e36060e26b8c6f41fbee3ad23b024fc4d813d012a85877fed0ec95c`: vtable slot `0x184F94080` points to thunk `0x1801B0FE0`, whose first instruction jumps to `0x186773EF0`. Thunk is not a `.pdata` entry. `0x18002D530` invokes this slot with `player+0x140`, action-derived arguments, and the D0 record.
- Run `46401945325` follows the thunk destination and is still in progress at checkpoint. Continue by verifying the target's exact `.pdata` body, then determine whether it writes live current XY or only an intended destination.
- Full detail: [D0 behavior record report](../reverse-engineering/FM27_27.1.1_D0BehaviorRecordToCentralActionDispatcher_Run46396163794_20261130.md), Sections 10-11.

### Run 46401945325 — vtable slot resolves to action-state registration function
Artifact `15371480546`, SHA-256 `001f19e87b59c09a6c4c1a1f0878a2efd8d4bdd7b61a89b48ea25efd056e38de`; 17/17 exact `.pdata` and Ghidra bodies. Vtable `0x184F94038 + 0x48` → thunk `0x1801B0FE0` → `0x186773EF0`, exact range `[0x186773EF0,0x186774230)`, 832 bytes. It stores caller's player+0x140 vector at interface+0x230..+0x23C, player pointer at +0x240, action-data pointer at +0x248, and action/status fields +0x254..+0x264. It does not write player current XY.

### Interface active/pending state and typed behavior queue
Run `46398346766`, Artifact `15368822125`, SHA `cfa6e83474643c4dfd6344acbd80a861dba66ffbce5e31dd8211634a77ea1ae9`, 73/73 exact bodies. `0x1847F5280` snapshots active `+0x230..+0x268` to pending `+0x350..+0x38C`; `0x1847DB200` promotes pending back to active at tick gate. `0x18014E330` writes queue records types `0x06`, `0x04`, `0x1B` to `context+0x12F40`, count `+0x13E40`, stride `0x14`, capacity `0xC0`. `0x1801502A0` state `+0x260` cases 1-4 also write `0x1B` and call queue helpers.

Run `46402937244` is the next exact-body batch for queue dispatch helpers. `0x1800A1AB0` is reclassified as `player+0x1BB0` state copy/compare/update, not a queue consumer.

Report Sections 12-13: [D0 behavior record report](../reverse-engineering/FM27_27.1.1_D0BehaviorRecordToCentralActionDispatcher_Run46396163794_20261130.md).

### Run 46402937244 — typed queue producer inventory
Artifact `15371906197`, SHA-256 `7c350de47c6a4c6971dc71e08cab3b94814afccfd5ebe3b1cde357b405cd85af`; 71/71 exact `.pdata` and Ghidra bodies. Shared queue: `context+0x12F40`, count `+0x13E40`, stride `0x14`, capacity `0xC0`. Producer types observed include `00/01/02/03/04/06/07/08/0B/0C/15/16/17/1A/1B/1D/1F/20/24/25/30/4C/55/56`. Key producers: `0x1800A0AA0`, `0x18015F3C0`, `0x1801519C0`, `0x180159F50`, `0x184C12600`, `0x18019CA20`, `0x184BFE570`, `0x184BFF750`; leaf helpers `0x180079B40` (type4C) and `0x183592380` (types1D/1F) have no exact `.pdata` entry.
- `0x18006C530/0x180071CE0/0x1849812D0` accept/forward queue pointers but do not iterate queue records in inspected bodies. Do not classify as consumers.
- Run `46403669651` prioritizes read-side candidates: `0x18481A6A0`, `0x180051820`, `0x180159960`, `0x183B31640`, `0x184579960`, `0x1847C58C0`, `0x1847D3650`, `0x1847D6F60`, `0x18483A490`, `0x184C10080`.

### Run 46403669651 — indexed queue consumer found
Artifact `15371027668`, SHA-256 `e9754c745092ca30aa4a89c438102b041c7869de1c2f933b72aeac8b76cc5d44`; 60/60 exact `.pdata` and Ghidra bodies.
- `0x183B31640` exact body `[0x183B31640,0x183B3310A)`: iterates queue `context+0x12F40` with count `+0x13E40`, stride `0x14`; switches on types `02/03/04/06/07/0F/11/13/1A/1B/1D/20/31/4E..57`; resolves packed player IDs and calls `0x184585010/0x184584E80` to create event records.
- `0x184579960` exact body `[0x184579960,0x18457BAA8)`: second queue reader, maps types to `0x180A...` output handlers; type `0x20` maps coordinate/flag payloads to output codes `0x1FFF/0x2000`. Treat as event/commentary output translation, not direct position execution.
- Neither body directly writes player current XY or sample XY. Next: exact event record helpers `0x184585010/0x184584E80` and key `0x180A...` handlers; parallel movement path `0x1800321F0 → 0x184805260/0x184707AA0/0x1800CA460/0x180033320`.

### Type 0x56 producer correction
Correction to the earlier producer inventory: type `0x56` is written by `0x180159F50` (called by `0x180159960`), not `0x180107910`. `0x1849812D0` also does not directly append to the shared queue. The 0x56 payload is `+0` type, `+4` dword index/value, `+8` packed player identity, `+0xA` short delta, `+0xC` branch, `+0xD` subtype, `+0xE` flags. `0x183B31640` maps branch/subtype combinations to event subcodes `0x14..0x1F` and calls `0x184585010`. Full details: report Section 16.

### Run 46404216438 — movement/trajectory helper batch
Artifact `15370348756`, SHA-256 `29c5a627e28172b734ba1c48c057eb7d336f29ce3ceb3ed18444f944688dc1cd`; 25/25 exact `.pdata` and Ghidra bodies. `0x1800321F0` uses interface/path object position/target/tick and calls `0x184805260`, `0x184707AA0`, `0x1800CA460`, `0x180033320`; `0x180151200` computes an interpolated vector and updates path subobject `+0x80`. None of the 25 exact bodies directly writes player current XY `+0x140..+0x14C` or sample XY `+0x150..+0x15C`.
- Run `46404696410` scans current/sample vector writes intersected with player markers `+0x1AE0/+0x1BB0/+0x20D0/+0x23C7/+0x2CF`, fixed positive control `0x182AFB290`.

### Run 46405131724 — per-player event record append
Artifact `15371049470`, SHA-256 `ae0a17c1946b84168ef5791e97e1b8456751a7b631219e980a4b309d6031bfd5`; 24/24 exact `.pdata`/Ghidra bodies. `0x18610A990` exact range `[0x18610A990,0x18610AB8B)`, 507 bytes. It applies probability/phase gates, sets flags at `param_4+0x6D90/+0x6D93`, appends a 0xD0 record to array `param_4+0x540`, stores event code at record `+0xB4`, increments count `+0x548`. Not yet labelled xG/shot/goal/score.
- Event record builder thunks: `0x184584E80 → 0x196F6E1A0`; `0x184585010 → 0x196F87D10`; `0x184C131C0 → 0x1977BD070`. Destinations have no exact `.pdata` entry so far. Run `46405518031` follows them.

### Run 46405801792 — event vector append targets verified
Artifact `15372715258`, SHA-256 `9e826be59aeac0ce6cc9c7860899d69c0b00c1cd4acb0625707b33cde1c02c18`; 27/27 exact `.pdata`/Ghidra bodies. `0x184584E80 → 0x196F6E1A0` is a generic 16-byte vector append routine; `0x184585010 → 0x196F87D10` is a generic 24-byte vector append routine. `0x1845851D0` compacts/removes records from both vectors by threshold. `0x183B31640` therefore transforms queue records into two event-list vectors; `0x184579960` later maps them to output IDs. `0x1977BD070` is a 31-byte indirect-jump helper, semantics unresolved.

### Run 46406336872 — position candidate follow-up
Artifact `15372500727`, SHA-256 `d284b6ae4a0c49d88fb992e9072e9d7932982af623227931d1e0e05aed971390`; 17/17 exact `.pdata`/Ghidra. `0x18004F0F0` is a type-0x39 queue/event producer, not a position writer. `0x18007B6E0` copies player current XY to previous-position snapshot `+0x1AB0` and clears a separate auxiliary object. `0x18004AB70` reads player XY and writes through separate `param_7` object while appending queue records. `0x184915090` reads current XY and historical `+0x1BB0`; `+0x150/+0x158` are auxiliary pointers. `0x182AFB290` remains the only confirmed current-position materializer; source sample writer unknown.
- Run `46406924018` adds `0x182FCF080` and `0x180188410` for exact same-base review.

## 2026-11-30 19:17 +0800 — session checkpoint (user requested stop/save after UI hang)

### Authoritative direction
- Continue only in `eslaulau/FM27-Exporter`, target FM27 `27.1.1+2511875` native engine.
- Research chain: tactical parameters → native calculation → player action → shot/defensive outcome → formal goal/conceded goal → score/result.
- No FMF edits, no `fm-ta` edits, no match test until native causal evidence supports it. Do not resume FM Tactics Lab/Steam bridge.
- Separate confirmed findings from candidate/hypothesis; exact `.pdata` and Ghidra body validation required.

### New verified findings in this session
- Run `46405131724`, Artifact `15371049470`, SHA-256 `ae0a17c1946b84168ef5791e97e1b8456751a7b631219e980a4b309d6031bfd5`: `0x18610A990` appends a probability/phase-gated 0xD0 per-player event record to `param_4+0x540`, count `+0x548`, event code at record `+0xB4`; not proven xG/shot/goal/score.
- Run `46405801792`, Artifact `15372715258`, SHA-256 `9e826be59aeac0ce6cc9c7860899d69c0b00c1cd4acb0625707b33cde1c02c18`: thunk destinations verified as generic 16-byte and 24-byte vector appenders (`0x196F6E1A0`, `0x196F87D10`); `0x1845851D0` compacts both event vectors. Shared queue consumer `0x183B31640` turns typed queue entries into these event vectors; `0x184579960` maps later output codes. Not formal score.
- Run `46406336872`, Artifact `15372500727`, SHA-256 `d284b6ae4a0c49d88fb992e9072e9d7932982af623227931d1e0e05aed971390`: position candidates `0x18004F0F0`, `0x18007B6E0`, `0x18004AB70`, `0x184915090` rejected as actual current/sample position writers after typed-pointer review. `0x182AFB290` remains the only confirmed current-position materializer from sample `+0x150..+0x15F` to current `+0x140..+0x14F`; source sample writer unknown.
- Run `46406646929`, Artifact `15372066495`, SHA-256 `29015747eafd301dbd9dd56837dbe00138a2f87eef43f10018feb54311fa0852`: probability path clarified. `0x180015050` is a multi-stage positional/action probability routine; `0x180014220` classifies event/player flags and returns compact event codes (e.g. `0x3D/0x3E/0x42/0x43`); `0x1800170A0` performs sorted lookup-table binary searches. `0x18610A990` uses the classifier for incoming event byte ASCII `'8'`, then applies thresholds/gates and appends the 0xD0 record. Semantics still unnamed; do not call probability xG.

### Position candidate lineage workflow
- New workflow `.github/workflows/fm27-position-candidate-followup.yml` was added. Run `46406336872` provided the first exact follow-up; the workflow was extended with `0x182FCF080` and `0x180188410` for a further same-base check.
- Latest observed run for that workflow: `46406878600`. Artifact listing returned artifact `15373580625` (`FM27-Position-Candidate-Lineage-Run46406878600.zip`); artifact download was attempted but the response did not yield inspectable file contents in the interrupted session. Treat this run as pending inspection, not as completed evidence.
- A separate workflow `.github/workflows/fm27-per-player-event-array-consumers.yml` was added to scan `+0x540/+0x548/+0x6D90/+0x6D93` readers and callers of `0x18610A990`. Its latest run/result was not yet inspected.
- The previous next-run idea `46406924018` in the earlier handoff was superseded in the visible workflow list by run `46406878600`; verify the actual run list before assuming a run ID.

### Immediate resume sequence
1. Inspect Run `46406878600` jobs and Artifact `15373580625`; download again if needed and verify exact `.pdata`/Ghidra counts before interpreting `0x182FCF080` and `0x180188410`.
2. Find the latest run of `fm27-per-player-event-array-consumers.yml`; inspect its scan summary, exact ranges and decompilation. Prioritize actual indexed reads of the `+0x540` array and calls to/from `0x18610A990`.
3. Continue tracing the 0xD0 event record fields and downstream consumer toward formal shot/goal/score. No xG label until proven.
4. Update the detailed reverse-engineering report plus `PROJECT_PROGRESS_LOG.md`, `PROJECT_STATUS.md`, `PROJECT_ROADMAP.md`, and this handoff with verified artifact IDs/hashes and exact-body counts.

### User-facing constraint
User requested save after the interface appeared stuck. Do not restart broad scans or launch unrelated work on resume; first inspect the two existing workflows/artifacts above.

### Latest continuation: shared player event array has multiple producers
Run `46407331896`, Artifact `15372142676`, SHA-256 `9b19e56cd750ce131a33df17d4ba51c0db6e712b4eabe2eebd946b20e083d2f8`; 74/74 exact `.pdata`/Ghidra. `0x1800085B0` uses `param_4+0x540/+0x548/+0x54C` as data/count/capacity, appends 0xD0 records, and one branch writes record `+0xB4=0x29`. `0x184769EB0` appends 0xD0 candidate records to `lVar17+0x540`, increments `+0x548`, and updates selected record `+0x470`. `0x18610A990` is a separate probability/phase-gated producer. Array consumer not yet proven.
- Position follow-up Run `46406878600`, Artifact `15373580625`, SHA-256 `18c9aa743191ac22e694efde375a500f522582c3d4f98ad8db2ee8262dd41fde`; 19/19 exact bodies. `0x182FCF080` is a structured input deserializer and `0x180188410` an object constructor, not position writers.
- New workflow `.github/workflows/fm27-shared-player-event-array-callers.yml`, Run `46408684617`, was in progress at checkpoint. First inspect its completion/artifact. It scans direct callsites to event producers/classifier/helpers and decompiles the callers plus candidate consumers.

### Active caller-trace run update — 2026-11-30 19:27 +0800
- Initial Run `46408684617` failed before `.pdata` resolution because the direct-call scan included generic `memcpy` target `0x184C35210`, producing 5,911 candidate caller bodies. This was a workflow scope issue, not a native-engine finding.
- Workflow corrected in commit `566d7219dd2ab9fdad9469564f95c6fbde08e0ac` to scan direct callsites only for four semantic targets (`0x18610A990`, `0x1800085B0`, `0x180014220`, `0x180015050`).
- The first Capstone full-function scan was slow, so commit `c16f91f72a14cd1d0fea8098284514389687c814` replaced it with a raw executable-section `E8 rel32` scan and runtime-function owner mapping.
- Corrected Run `46409294922`: native package download succeeded, direct-call discovery succeeded, exact `.pdata` range resolution succeeded; Ghidra decompilation step 7 was still in progress at handoff update. Await artifact before interpreting caller edges. This is the active run.

### Latest finding — shared event candidate selector
Run `46409294922`, Artifact `15373713049`, SHA-256 `63a19a14929ca41bfeeb9cfaa1fc3d5a6acaf533cb7eb76095696ee06ccdcee6`; 21/21 exact `.pdata` and Ghidra bodies. `0x18474D290` exact range `[0x18474D290,0x18474DC44)`, 2,484 bytes, iterates `param_5+0x540` records at 0xD0 stride using count `+0x548`; categorizes by record `+0xB4`, updates score `+0x9C` via position/phase/scoring helpers, compares flags `+0x78` and quality/type `+0xB9/+0xBA`, returns best record index or `0xFFFFFFFF`. Confirmed evaluator/selector, not a formal shot/goal/score writer.
- New active workflow `.github/workflows/fm27-shared-player-event-array-callers.yml`, Run `46409844880`, adds `0x18474D290` as a semantic direct-call target and adds score helpers `0x184740B50`, `0x18495B300`, `0x1800CCB80`, `0x1800CD950` to exact decompilation seeds. Next inspect caller return-index use.

### Latest verified pointer lineage — selector result copied from same event array
Run `46411715753`, Artifact `15375190999`, SHA-256 `9107f1a93fe04cb7f4e700b238d8ea2d35b1be42fc237b95016f460f047472a6`; 25/25 exact `.pdata` and Ghidra bodies. At `0x18474EE5E`, `0x18474DE70` passes `R13` as selector argument 5 and zero as argument 6. After the selector returns a valid index, the wrapper copies from `R13+0x540+index*0xD0`, proving same-pointer continuity.
- Gating correction: all four direct callsites from `0x184731980` set wrapper argument 8 to zero; they do not execute the selector/copy branch. Data-reference slot leads: `0x1982E289C→0x184731980`, `0x1982E2914→0x18474D290`, `0x1982E2920→0x18474DE70`, `0x19830D370→0x18610A990`.
- Active Run `46412280686` adds memory dumps and Ghidra references to those slot addresses and nearby slots to find the function table/registration dispatcher. Inspect its artifact first.

### Correction: apparent function table slots were `.pdata`, not dispatch data
Run `46412280686`, Artifact `15374667615`, SHA-256 `c14c3a1c2934cecb46379ab100299f9f57f76f921ef4d8d0e108d311b8b72dc1`, memory dumps show `0x1982E289C/0x1982E2914/0x1982E2920/0x19830D370` are PE `.pdata` runtime-function records (12-byte Begin RVA / End RVA / UnwindInfo RVA), not function-pointer/registration table slots. Withdraw the table hypothesis.
- Active Run `46413125911` now invokes existing `scripts/engine_analysis/scan_native_function_pointer_refs.py` to search non-executable data sections for absolute VA/RVA and slot-relative encodings of `0x18474DE70`, `0x18474D290`, and related event functions, plus RIP-relative indirect call/jump sites. Inspect `pointer-scan-summary.txt`, `native-function-dispatch-refs.tsv`, and `function-pointer-caller-seeds.txt` in its artifact.

## 2026-11-30 19:53 +0800 — 用户再次请求卡顿时保存进度

- 已重新核对仓库默认分支当前交接文件、Actions 最新运行与现存研究报告；本次没有启动新扫描，也没有更改 FMF/fm-ta。
- 当前仓库最新 HEAD：`66d40cdab8e0998c343a80827b13888ed8c92f00`。
- 当前唯一活动研究工作流：[`46413125911`](https://github.com/eslaulau/FM27-Exporter/actions/runs/46413125911)，名称 `FM27 shared player event array callers and readers`。Native package 下载校验已通过；步骤“Scan native indirect calls and static function-pointer slots”仍在运行；后续 direct callers、精确 .pdata、Ghidra decompile 和 artifact upload 尚未开始。当前没有 artifact，不能对该轮结果作语义结论。
- 该轮研究目标：查找 `0x18474DE70`、`0x18474D290` 等事件候选选择/复制函数的非执行数据区函数指针引用、RIP-relative indirect call/jump 调用点，以定位 selector 返回索引被启用的真实调用者。此前确认的 `.pdata` 地址不是注册表，已撤销该假设。
- 最近已验证的基线仍是 Run `46411715753` / Artifact `15375190999`（25/25 exact .pdata + Ghidra）：`0x18474DE70` 将同一事件数组 owner 指针传给 `0x18474D290`，selector 返回有效索引后从同一 `owner+0x540+index*0xD0` 复制记录；但已知 `0x184731980` 的四个直接调用点均把 wrapper arg8 设为 0，不会走 selector/copy 分支。
- 之前的 PI31、PI19、Winger candidate、PI4 spatial-target 等旧分支按交接记录停止；不得重复启动。事件数组消费者、正式射门/进球/比分写入仍未确认。候选选择/事件队列不能冒充实际射门或正式比分。
- 恢复顺序：先检查 Run `46413125911` 是否完成；完成后下载并核对 artifact 的指针扫描摘要、候选调用点、精确 `.pdata` 范围与 Ghidra 反编译。若无真实调用者或仅命中无关数据，明确停止该分支并切换到能直接连接命名战术参数与实际行为的研究方向。完成前不要启动新一轮扫描。
- 研发边界保持不变：唯一仓库 `eslaulau/FM27-Exporter`，目标 FM27 `27.1.1+2511875`；不修改 FMF/fm-ta，不做单变量比赛测试，不把未经验证的候选写成结论。


## 2026-11-30 20:00 +0800 — Run 46413125911 完成与新 caller 定向追踪

- Run [46413125911](https://github.com/eslaulau/FM27-Exporter/actions/runs/46413125911) success；Artifact `15375123566`，SHA-256 `f4b2099ab44df538a406863fdeb6d79347e43ed2f2ca6034ba4b0b0b823bc2be`。
- 指针扫描：144,876 个 runtime functions，`STATIC_POINTER_SLOTS=0`，32 条直接引用记录。未发现目标函数的静态数据区函数指针槽；静态注册表假设在本扫描范围内关闭，不推断所有动态间接调用都不存在。
- 新发现：`0x18474DE70` 除了 `0x184731980` 的四个调用点，还被 `0x18007D3B0` 在 `0x18007D81C` 直接调用。其 wrapper 内部在 `0x18474EE5E` 调用 selector `0x18474D290`，selector 返回非负索引后从同一 `R13+0x540+index*0xD0` 复制 0xD0 字节。
- 已知 `0x184731980` 四处调用的 wrapper arg8=0，不进入 selector/copy 分支；新 caller `0x18007D3B0` 的 arg8 尚未核验，因此不能声称它启用了分支。
- 报告：[SharedPlayerEventArrayCallerBoundary_Run46413125911](../reverse-engineering/FM27_27.1.1_SharedPlayerEventArrayCallerBoundary_Run46413125911_20261130.md)。
- **工作流修复**：此前 caller-resolution 的 `semantic_targets` 漏掉 `0x18474DE70`，导致新 caller 没有被加入 exact `.pdata`/Ghidra seeds。现已补入该 target，提交后自动触发下一轮；新 artifact 必须反编译 `0x18007D3B0` 并核对 callsite `0x18007D81C` 的 outgoing arg8，以及 wrapper/selector 同一记录后续去向。
- 如果 arg8=0 或复制记录只进入评分/候选/通知路径，立即停止此候选分支，切换到能直接连接命名 PI/TI/角色参数与实际动作的方向。无 FMF/fm-ta 修改，无单变量比赛测试。

## 2026-11-30 20:15 +0800 — 连续研发接续点

### 章程与唯一上下文
- 已复核 `PROJECT_CHARTER.md`、`AI_CONTEXT.md`、`PROJECT_STATUS.md`、`PROJECT_ROADMAP.md`、`EVIDENCE_STANDARDS.md`、`EXPERIMENT_STANDARDS.md`。
- 唯一准入条件：每项任务必须绑定具名阵型/IP-OOP、TI、PI、角色或职责，明确补齐证据链哪一环；无直接联系就停止该分支并切换，不得为了凑多项任务扩展无关逆向。
- 当前具名参数主线：IP Attack Duty compact ID `0x5F` vs Support Duty `0x5E`。已确认职责敏感空间候选缩放、0xD0行为记录生成/规范化、同一记录进入中央分派器 `0x1800A32E0`。尚未确认具体实际动作完成、正式比赛事件或比分效果。

### 最近一轮核验与修复
- Run `46414344437` success，Artifact `15374524878`，digest `sha256:a697c35fafe1dc582dea84a5adc935b0739c3a2c57c2d16deaaa14cbe8c244c5`。
- Artifact 中 exact ranges 为 25/25，但 `seeds.txt` 不含 `0x18007D3B0`；尽管 dispatch refs 记录 `0x18007D81C → 0x18474DE70`，caller body 未被 Ghidra 反编译。wrapper arg8 未知，不能关闭或确认 selector/copy 分支。
- Workflow 修复 commit：`9de41f14fa12fd2ec9810b98d86b166d45c5c2de`。修复逻辑从 `native-function-dispatch-refs.tsv` 读取 `0x18474D290/0x18474DE70` 的 `function_va`，将真实 caller owner 纳入 exact `.pdata`/Ghidra seeds。
- 新 Run `46415605234` 当前 in_progress，尚无 artifact。先等待并检查 jobs/artifact；验收必须看到 `0x18007D3B0` exact range/body，并核对 `0x18007D81C` outgoing stack arg8。

### 下一批任务顺序（彼此相关，不凑数）
1. 完成 Run `46415605234` caller body/arg8 核验；若 arg8=0，关闭 wrapper selector 分支。
2. 只有 arg8 非零才追 selector copy record 的同指针下游；若仅评分/候选/通知/统计，仍关闭。
3. 立即返回 Attack Duty `0x5F` vs Support Duty `0x5E`：从已确认的同一0xD0行为记录和中央分派器，追对应 action-specific handler 的实际动作/事件消费者。
4. 区分动作类别，不强制所有参数经过位置写回；跑位/站位才追对应坐标样本，传球/射门/防守则追各自动作执行与事件。
5. 正式进球/失球、比分和胜负仍是终端缺口；无 E4/E5 证据不得宣称行为因果或胜率改善。

### 研发纪律
- 目标 build：FM27 `27.1.1+2511875`；核对 native package/module SHA。
- 每个函数必须 exact `.pdata` 范围 + 完整 Ghidra body；区分确认/推断/未知。
- 不修改 FMF/fm-ta，不做单变量比赛测试，不把 workflow success、候选评分、缓存、event-like queue 或 dispatcher call 写成正式行为/赛果。
- `AI_CONTEXT.md` 已将旧 PI31 接续段落标为历史保存点，最新接续信息已写入文件末尾。

## 2026-11-30 20:30 +0800 — caller-resolution 脚本修复后的接续点

- 上次 Run 46415605234 failure，Artifact 15376124700，SHA-256 23e44ab006dc489bc390e9156f4f3abb104c8a367bbcf6cea6f7e0cdd988cb46。失败根因不是引擎：Python TSV delimiter 错误写成两个字符 \\t；同一脚本 CALL opcode 搜索也错误写成 b"\\xE8"。
- 已修复：commit 4b14f11c92b44d75024223117bae180c0411586f 改用 bytes.fromhex("E8")、正确 tab delimiter 和 newline；commit 52cbcd2da37e89db049961220ceab58c543ca4bb 增加 0x18007D3B0 exact-seed 必须存在的断言。
- 最新 push 已自动触发同一 workflow；新 run ID 尚待核验。恢复时先检查该 run，不要再开重复任务。必须核对 0x18007D3B0 的 exact .pdata 范围与完整 Ghidra body，再读 0x18007D81C 的 outgoing arg8。
- selector/candidate-array 分支仍不是具名战术参数主线，仅做最后一次有限收尾；若 arg8=0，立即关闭。若非零，也只在同指针记录进入具体动作消费者时继续。
- 主要研发仍是 IP Attack Duty 0x5F 对照 Support Duty 0x5E：已确认职责敏感空间候选、0xD0记录生成/规范化和进入中央 dispatcher；尚未确认具体动作、正式比赛事件、进球/比分。selector 收尾后直接追 action-specific handler，不扩展通用队列/位置扫描。

## 2026-11-30 20:45 +0800 — Attack Duty action-code 0x58 接续点

- 新报告：FM27_27.1.1_AttackDutyActionCode58ConsumerTrace_20261130.md。已复用现有 exact-body artifacts，未重复大扫描。
- 当前证据：0x18485B2B0 初始化记录 +0xB4/+0xB5 为 0x58；空间目标分支经 0x1800AFA30 → 0x1848B68D0，具名 Attack Duty 0x5F 与 Support Duty 0x5E 在 0x1848B68D0 走不同缩放路径。记录经过 0x184856010/0x18485A2A0 后，由 0x1842D7AC0 同指针进入 0x1800A32E0。
- dispatcher 的 0x58 case 调用 0x184996400 作位置/方向/时间 gate；这不是动作执行。相同 per-player slot 记录也到 0x1847E44C0 的 0x58 case；该分支做轨迹/目标计算并条件调用 0x184707560 或 0x1801B66D0。
- 当前定向运行：Run 46416862252（action dispatcher branch consumers）in_progress，扩展 exact seeds 到 0x184707560 / 0x1801B66D0，并包含直接 caller 0x1847E44C0。先检查此 run 的 exact .pdata、完整 Ghidra bodies 和调用写入；不要再开重复任务。
- 另一个 selector 有限收尾 Run 46416295816 仍在运行；它不属于具名参数主线。仅在其完成后检查 caller 0x18007D3B0 的 arg8，之后关闭不合格分支。
- 尚无 action-code 0x58 的游戏显示名称、live player/ball state 提交、正式事件、进球/比分或胜负结论。禁止单变量比赛测试；不修改 FMF/fm-ta。

## 2026-11-30 21:00 +0800 — selector 分支关闭，主线恢复到 action-code 0x58

- Run 46416295816 Artifact 15376652692（SHA-256 32548dc8514f80d2408371a193eab136fd46e6178564c58cb7736a83adbf3c03）已完成核心取证：28/28 exact .pdata、28/28 Ghidra bodies；caller 0x18007D3B0 exact range [0x18007D3B0,0x18007D8EB)。
- callsite 0x18007D81C 的 arg8 = RBP；调用后直接读取 RBP+0x78/+0x9C。wrapper param_8 非零时调用 selector 0x18474D290 并复制选中 0xD0 记录。arg8 不是零常量。
- 但无证据把 selector caller 0x18007D3B0/0x184731980 接到具名 Attack Duty 0x5F 记录链；按章程关闭，不继续泛化候选数组/队列。报告 FM27_27.1.1_SharedEventArraySelectorCaller_Closure_20261130.md。
- 下一步只看 Run 46416862252：0x1847E44C0 的 action-code 0x58 case 调用的 0x184707560 与 0x1801B66D0；确认它们的 exact body、写入对象和后续调用。若只是轨迹/历史 bookkeeping，立即关闭该子分支，选择另一个已有明确战术参数的直接动作消费者。

## 2026-11-30 21:15 +0800 — action-code 0x58 leaf handler 接续

- Run 46416862252 Artifact 15377282094（SHA-256 a1d443c20a3396b46f284962ffa008feb36c319cbfc0c3915b4b325f11a0478b），26/26 exact .pdata 与 Ghidra。
- 0x184707560 [0x184707560,0x184707685) 是 refcount/context wrapper，调用 0x184707690；0x1801B66D0 [0x1801B66D0,0x1801B6774) 调用 0x184805260 和 0x1800CA460。两者本体都没有证明 live player/ball state 或正式事件提交。
- direct-callgraph 显示 0x1847E44C0 是这两个函数的 caller，但 Run 464168 exact seeds 漏了它，因为 Python TSV parser 用了错误的 \t 转义。已用 commit b76168e13ff66012fe6c09b4e389ef6d76ef2934 修复为 chr(9)，并加 hard guard。
- 当前 Run 46417727722 正在运行，目标 exact decompile 0x184707690、0x184805260、0x1800CA460，且必须包含 0x1847E44C0。先检查该 artifact，不要再启动重复扫描。
- 如果三个 helper 仍只做描述符/轨迹/历史处理，则停止 0x58 子分支，转向另一个与 Attack Duty 直接关联的动作消费者。

## 2026-11-30 21:20 +0800 — 当前 workflow 复跑 ID

- b76168e13ff66012fe6c09b4e389ef6d76ef2934 的 guard 存在未定义变量，已由 bb639f5c32c2a5c6086b831daa230609faac4a28 修正为检查 seeds 集合。
- Run 46417727722 已被后续 push 替代；当前只跟踪 Run 46417922845。完成后先确认 0x1847E44C0 在 seeds.txt，再验收三个 leaf callee 的 exact ranges/bodies。

## 2026-11-30 21:35 +0800 — 当前接续点：具名位置消费者

- Run 46417922845 / Artifact 15376549182，SHA-256 8e5490316868cb558b601579db605cad900e4cb65f5e363343553d74de5ec477；73/73 exact .pdata，确认 0x1847E44C0 已进入 seeds。
- case 0x58 普通路径是 0x1847E44C0 → 0x1847F33C0 [0x1847F33C0,0x1847F5271)，写动作/移动描述符 +0x100..+0x118 和时间状态，不写当前 XY +0x140。边界路径 0x1801B66D0 → 0x184805260/0x1800CA460；条件历史路径 0x184707560 → 0x184707690。它们均未证明最终物理位置或正式事件。
- 不再扩展轨迹/历史通用 helpers。当前只跟踪 Run 46419257528：0x18484D000、0x18002D530、0x18002D0F0、0x186773EF0。验收时检查 0x18002D530 的 +0xB4 record 是否与具名 Attack Duty 0x5F 同记录，以及 vtable +0x48 的实际 target 是否写入 live position。若无同记录桥接则按章程关闭。

## 2026-11-30 21:50 +0800 — 当前接续点：action-result gate + 上游同记录验证

- Run 46419257528 Artifact 15377069449（SHA-256 308faca59f3daf52a0d9bd2f55f781d221f1d17ba9030e047ec9d75cf5406d40），75/75 exact .pdata。
- 0x18484D000 内部将同一 param_6 record 传给 0x18002D530 与 0x1847E44C0；但 0x18484D000 上游 caller 未查明，不能将其直接等同 Attack Duty 0x5F 记录。
- 0x18002D530 → 0x18002D0F0；后者调用 0x180036E30 做 signed result gate，条件通过后调用 0x1801A2710。待精确分类这两个函数是否生成正式动作/事件。
- vtable target 0x186773EF0 接收位置指针但只把坐标复制到接口对象 +0x230..+0x23C 和写命令 metadata；不写 live XY。停止把它当作位置提交器。
- 当前唯一批次 Run 46419917873：精确反编译 0x180036E30、0x1801A2710；补查 0x18484D000 direct caller。若无 Attack Duty 0x5F 同记录桥接，关闭此路径，回到 duty-sensitive 直接动作消费者。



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


## 2026-11-30 — 最新接续点：OOP Duty compact-field consumers

- 上一批 Run 46429159631 已 success，Artifact 15382608973，SHA-256 6bb9ca5f22a55b8e753707d19e9af2a836ac17c48e7aed9f7995f834d4c9b1cb；47/47 exact .pdata、47 个完整 Ghidra bodies、0 unresolved。
- action-code 0x58 写入的 +0x100/+0x108/+0x110/+0x114/+0x118 全模块 reader 候选未建立同一 MATCH_PLAYER/action-record 身份。停止此扫描分支；不要再扩大偏移扫描。
- 已新增 .github/workflows/fm27-oop-duty-compact-consumers.yml，commit ce3224eac3017a53d1eed37ebf43b4c95b567b34。研究字段是 MATCH_PLAYER+0x22E4 OOP duty compact ID，筛选同一非栈基址还读取 +0x22D8/+0x22DC/+0x22E0 中至少一个的函数。
- 下一步：检查该 workflow 自动触发的唯一 run；核对候选数、RVA→VA、exact .pdata、Ghidra body 数；然后从最强候选确认 +0x22E4 读取是否落在真实 MATCH_PLAYER 对象上，是否进入无球决策/动作，而非快照/序列化。不要重启 0x58 reader，不要修改 FMF/fm-ta。


## 2026-11-30 — 接续点：OOP 原始职责位字段

- Run 46432101648 success，Artifact 15386190479，SHA-256 5c049bfc051bbe296b03933f6cb450e9e468f898ce7d8af146fe3f578bfd065f；3/3 exact .pdata。
- +0x22E4 仅有一个直接读取函数 0x182B05590；完整函数体表明它从源 MATCH_PLAYER 克隆四个 compact IDs 及 IP/OOP 状态字段到目标对象，不是 OOP 行为决策。报告：FM27_27.1.1_OOPDutyCompactFieldBoundary_Run46432101648_20261130.md。
- 当前唯一活动批次 Run 46432999761：追 MATCH_PLAYER+0x13D8 原始 OOP role-duty qword，比较 mirror +0x1390/source record +0x1398，使用 OOP duty mask 0x406E00000。先验收 exact .pdata 和 Ghidra，再看是否进入真实无球决策。


## 2026-11-30 — 最新接续点：0x1844D99F0 caller trace

- Raw OOP bitfield Run 46432999761 success；10/10 exact .pdata，10 个完整 Ghidra bodies；Artifact 15387110512，SHA-256 efcbfc317420f057dc425bad3f09cbba428d05187f15af3fdc3193ec3309c812。
- 0x1844D99F0（1101 bytes）在 param_2+0x1350 类型为 2 时，把 param_2+0x13D8 加入数值累加器并返回 ulonglong；这只是高信号候选，返回值语义未知。
- 当前 Run 46433744228 追 0x1844D99F0 和 0x1844837F0 的直接调用者，验收 exact .pdata 和完整反编译。优先确认返回值是否进入 OOP 行为决策，而不是 telemetry/统计。


## 2026-11-30 — 接续点：OOP mirror +0x1390

- 已关闭 0x1844D99F0：Run 46433744228 证明其调用链是字节直方图与缓冲区递归分段/压缩代价算法，不是 MATCH_PLAYER 行为评分。Artifact 15387145987。
- 当前 Run 46434660266：追 MATCH_PLAYER+0x1390 mirror，重点 0x1800AD790（mask 0x20080120）、0x18487EC30、0x18487F280、0x1848CF7A0、0x180072B20，并带上 writer/cloner 作身份锚点。
- 下一步核对 exact .pdata/Ghidra，逐函数判断是否是 MATCH_PLAYER 同一对象上的 OOP duty 位测试，是否进入实际无球决策，而不是快照或拷贝。


## 2026-11-30 — 最新接续点：OOP duty → position target

- Run 46434660266 success，7/7 exact .pdata/Ghidra。0x1848CF7A0 明确测试 MATCH_PLAYER+0x1392 的 0x80（OPAttackDuty bit23）和 0x20（OPDefendDuty bit21），两者属于 0x406E00000 OOP duty mask。
- 0x1848CF7A0 以球员当前位置和比赛空间上下文计算，向 param_2[0..3] 写入四个 float。当前只证明位置目标计算，尚未证明 live movement commit。
- Run 46435565481 追它的直接调用者与输出向量接收方；重点确认 param_2 是什么对象/结构，以及四个 float 是否进入实际移动命令。


## 2026-11-30 — 接续点：追 0x1848B68D0 的上游接收者

- Run 46435565481 success：0x1848B68D0 是 0x1848CF7A0 的唯一直接 caller。子函数输出进入父级位置规划器，经过进一步约束后写入调用者传入的 param_2 16-byte vector 并返回。
- 当前 Run 46436526520 追 0x1848B68D0 的直接调用者和返回向量接收方；最终目标是定位 live movement/target state 写入，不能停在局部 vector。


## 2026-11-30 — OOP duty position-target upstream trace checkpoint (卡顿保存点)

- Run [46436526520](https://github.com/eslaulau/FM27-Exporter/actions/runs/46436526520) completed successfully. Artifact 15388010401, `FM27-OOP-Duty-Position-Target-Upstream`, ZIP SHA-256 `8c2a4998c44bc9e1974655c420e2f8a3fbf99288f9603e63517f6a43ac72e826`. Native image base `0x180000000`; 26/26 requested seeds resolved to exact `.pdata` ranges, unresolved 0; 26 bounded Ghidra bodies emitted.
- Confirmed chain so far: MATCH_PLAYER OOP duty mirror `+0x1392` bits 23 (OPAttackDuty) and 21 (OPDefendDuty) are tested in `0x1848CF7A0`; it calculates four floats. Its parent `0x1848B68D0` consumes that vector, applies further player/team/boundary constraints, and returns a final 16-byte vector through caller-provided `param_2`.
- Upstream direct-call graph contains 24 direct callers of `0x1848B68D0` (plus one external/indirect-looking entry `0x191F3CC60`). Strongest concrete recipient candidate is `0x180080FF0`: its bounded body calls `0x1848B68D0(lVar19, &fStack_c8, ...)`, computes Euclidean distance from the resulting `fStack_c8/fStack_c4` vector to the current position at `lVar20+0x12D40`, and feeds that distance into subsequent integer candidate scoring/selection branches. This is evidence that the duty-dependent target vector participates in a position/candidate evaluation path; it is NOT yet proof of a live movement command or a committed player position.
- Current proof boundary: OOP Attack/Defend duty → player-specific target-vector calculation → parent planner output → candidate distance/scoring consumer. Still unproven: selected candidate commit into live movement/steering state, actual on-pitch movement, and any formal match event/score consequence. OOP Support Duty bit 22 has not been established in the traced target function; do not infer symmetry.
- Next exact task: trace `0x180080FF0` from the callsite and output vector through winner selection to the first concrete write/dispatch into the same MATCH_PLAYER's live movement/steering state. Track the same `lVar19` player identity and `lVar20` context; distinguish candidate score, temporary vector, queue/telemetry, and actual movement state. Only after a live action is proven should the trace proceed to formal event and scoreboard writers.
- Do not resume broad offset scans, generic event systems, or the closed action-code `0x58` descriptor-reader branch. Do not modify FMF or `fm-ta`; no tactical-performance conclusion is authorized yet.



## 2026-11-30 — Latest saved point: OOP Duty live XY + action-record boundary

- Read integrated report: `docs/reverse-engineering/FM27_27.1.1_OOPDutyToLivePositionAndActionPipeline_20261130.md`.
- Confirmed live-position chain: OOP Attack/Defend duty bits → target vector → candidate score/selection → same MATCH_PLAYER `+0x80/+0x170` sample update → `0x1847CD7D0` writes `+0x140..+0x14C`.
- Same object identity is established through `0x1800F8050` global-list insertion at `+0x14EE0` and `0x1847CD7D0` global-list iteration.
- Post-writeback, `0x18483A490` prepares per-candidate 0xD0 records. Exact disassembly: same record pointer is generator arg7 at `0x18483A81B`, then dispatcher arg4 at `0x18483A848`; dispatcher reads `record+0xB4`.
- ABI nuance: selected player is stored at MATCH_CONTEXT `+0x12D58`, used for sample initialization/filtering; not proven as a standalone generator argument. Keep that distinction.
- Next: resolve `record+0xB4` action code(s) for this exact caller path and follow only those dispatcher branches to formal event and scoreboard/result writers. No FMF/`fm-ta` edits.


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
