# FM27 原生比赛引擎逆向进度摘要

> ## 强制边界（最高优先级）
> **它能否帮助证明某项战术参数如何影响比赛胜负？不能，就不做。**
>
> 只研究阵型/IP-OOP、TI、PI、角色和职责如何进入原生引擎，改变实际决策/动作/比赛事件，并最终影响正式进球、失球和胜负。停止当前无效分支不等于停止整个项目；存在其他合格路径时必须切换。
>
> **禁止单变量比赛测试。** 不得安排只改变一个战术参数的比赛测试。不能可靠归因的结果只能标为假设或未验证。

## 当前游戏基线
- FM27 27.1.1+2511875
- 原生模块：`fm_Data/Plugins/x86_64/game_plugin.dll`
- 分析包 SHA-256：`99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6`
- 直接复用 fm-ta 的 IP/OOP 双阶段战术生成器和现有 PI/TI/角色目录；不重建生成器，不修改 FMF，除非用户明确要求。

## 已确认基础（复用，不重复扫描）
- 战术输入进入 IP/OOP phase records 和 MATCH_PLAYER 状态的部分路径已定位。
- PI/TI 原生选项查表、应用及 IP/OOP 记录传播的部分路径已定位。
- 角色/职责 compact ID 写入及角色适配评分的部分路径已定位。
- 上述输入传播和候选门控证据不等于实际动作、正式进球或胜负证据。

## 新增批次 1：PI phase behavior gate caller trace

报告：[FM27_27.1.1_PIPhaseBehaviorGateCallerTrace_Run46352865754_20261130.md](FM27_27.1.1_PIPhaseBehaviorGateCallerTrace_Run46352865754_20261130.md)

- Run `46352865754` success；Artifact `15347386394`。
- fm-ta 将 `PASSING_RISKS / TAKE_FEWER_RISKS` 映射为 PI option ID 4，并通过 `bits |= 1 << option_id` 编码为 phase mask `0x10`。
- 原生函数 `0x1800A77D0`、`0x1800A79A0`、`0x1800A8080` 读取当前 IP/OOP phase snapshot 的 `0x10` 位；`0x1800A7D20`读取 `0x60` / `0x7C` mask，相关 option IDs 5/6 在当前 PI catalog 中没有已确认 UI 名称，不作命名推断。
- 四个门控由同一协调器 `0x184874AC0` 调用，callsite 分别为 `0x184875807`、`0x18487581F`、`0x184875857`、`0x184875877`。另有 `0x1800A82F0` role/duty/PI gate 和 `0x1800ADEB0` 一同构成短路门控序列。
- 门控结果影响 MATCH_PLAYER `+0x23EF` gate state，且协调器在门控通过后继续调用 `0x1800AD790`、`0x1800B0380`。这证明 named PI → native gate → shared behavior/candidate coordinator；尚未证明实际移动/传球/射门执行或比分影响。

## 新增批次 2：PI behavior coordinator output trace

报告：[FM27_27.1.1_PIBehaviorCoordinatorOutput_Run46353430581_20261130.md](FM27_27.1.1_PIBehaviorCoordinatorOutput_Run46353430581_20261130.md)

- Run `46353430581` success；Artifact `15346849245`。
- `0x184874AC0` 的直接调用者为 `0x184865900`（两个 callsites）、`0x184873400`（一个 callsite）、`0x18496F840`（三个 callsites）。
- `0x1800AD790`修改候选上下文 flags；`0x1800ADEB0`验证候选状态/空间条件；`0x1800B0380`写 `MATCH_PLAYER+0x23EF` gate state。
- `0x18496F840`在调用 PI gate 后继续生成空间候选输出记录，gate 结果影响 `param_5[0x21]` 等候选字段；仍未找到该记录的最终消费者，不能称为实际移动或动作执行。
- 这是 PI → 原生门控 → 候选记录生成的 E3 静态链，不是进球/胜负因果结论。

## 当前进行中
- Run `46354268683`：扫描 `0x18496F840`、`0x184865900`、`0x184873400`、`0x184874AC0` 的直接调用与静态函数指针引用，寻找候选输出记录的 owner/dispatcher 和后续消费者。

## 尚未闭合
- `0x18496F840` 输出记录的实际消费者及执行语义。
- PI gates 是否改变实际球员移动/传球/射门等动作，而非只改变候选记录。
- 正式 goal/score writer 及其与具体战术参数的直接数据流。
- 实际行为变化是否稳定影响正式进球、失球和比赛胜负。

## 下一步准则
先分析 Run 46354268683 Artifact，不重复前两批的 gate callsite 或 coordinator helper 扫描。若指针扫描仍无法定位 owner，转向新的、直接相关的实际动作执行消费者；不将候选记录升级为实际行为或胜负证据。


## 新增批次 3：PI phase position-target trace

报告：[FM27_27.1.1_PIPhasePositionTargetTrace_Run46354268683_20261130.md](FM27_27.1.1_PIPhasePositionTargetTrace_Run46354268683_20261130.md)

- Run `46354268683` success；Artifact `15347726964`。
- 144,876 个 native runtime function 的扫描中，静态绝对函数指针槽位为 0；相关链路由直接调用闭合。
- `0x18496F840` 的直接调用者为 `0x184865900`、`0x184873400`。更高层调用关系包括 `0x180148310` 和 `0x184856010` 调用 `0x184865900`，以及 `0x18487BBD0`、`0x184928A90` 调用 `0x184873400`。
- `0x184856010` 读取当前 IP/OOP phase snapshot 的 `0x10` 位；当该位为 0 且其他计数条件满足时，调用 `0x1848B2CD0`、`0x1848B68D0` 计算空间目标，比较 `MATCH_PLAYER+0x1AA0/+0x1AA4` 缓存位置及相关状态。条件通过后可能调用 `0x1800B73D0`、`0x1848ADE60`、`0x18498DD30`。
- 这是 named PI bit → spatial target builder → state-processing call 的 E3 静态链；尚未证明这些函数提交实际移动/动作，更没有正式进球/比分或胜负结论。

## 当前进行中
- Run `46355139110`：追踪 `0x1800B73D0`、`0x18498DD30`、`0x1848ADE60`、`0x1848B68D0`、`0x1848B2CD0` 及其调用者，判断 PI 控制的空间目标分支是否进入实际行为提交。

## 尚未闭合
- PI bit `0x10` 控制的空间目标是否会改变实际球员移动。
- `0x1800B73D0`、`0x18498DD30`、`0x1848ADE60` 的确切语义。
- 正式 goal/score writer 及其与具体战术参数的直接数据流。
- 实际行为变化是否稳定影响正式进球、失球和比赛胜负。

## 下一步准则
先分析 Run 46355139110 Artifact；只沿已出现的空间目标与状态处理链追踪，不重复前面三批的 PI gate、coordinator 和直接 caller 扫描。若仍只是候选/缓存/状态，不得冒充实际行为，应切换到另一条能直接连接战术参数与动作执行的合格路径。


## 2026-11-30 最新接续：PI41持久状态边界与角色位置候选分支

### PI41状态指针审计 — Run 46375389870

- Run success；Artifact `15356287329`，SHA-256 `49e1e09f78b40c7cb592a8c1974f30354e70505d22e30acb2b7134d9058a749e`。
- 精确代码字节扫描命中 `+0x464/+0x6A8/+0x8EC/+0xB30` 共306条引用，但生成159个READ候选函数，超过120个Ghidra安全上限；该批停在安全阈值，没有反编译。
- 改为追踪 `MATCH_CONTEXT+0x15580` 后得到31条引用、12个非栈读取函数；20个总seed全部解析到精确.pdata范围并成功反编译。
- `0x184959400` 会遍历持久状态的两侧0x244块、0x34步长slot，并计算slot地址用于候选身份/平局比较；未确认读取slot+0x2C。
- `0x1848C7810` 使用state+0xE3C/+0xE44/+0xE48空间标量；`0x18492A2B0` 使用state+0xE20，并读取MATCH_PLAYER+0x22D8的IP role compact ID来构造空间目标候选。两者都没有读取PI41 slot+0x2C。
- PI41目前仍只确认：bit41 → internal code 0x29 → per-player slot+0x2C。没有动作派发、实际移动、正式比赛事件或比分证据。暂停继续扩大PI41扫描。

### 新的高价值分支：角色条件化位置候选

- `0x18492A2B0` 是优先级更高的进攻/位置路径：读取IP role compact ID `+0x22D8`，结合phase context、空间状态和当前球员坐标生成候选目标。
- 已新增精确.pdata工作流：`.github/workflows/fm27-player-position-output-parent-trace.yml`，Run `46376310628`。目标包括 `0x18492A2B0`、其caller `0x1800BC560`，以及 `0x184959400` 的两个caller `0x1800CBBF0/0x1800E7FE0`。当前待检查该Run的artifact。
- 下一验收标准：恢复caller参数/输出记录的数据流，证明候选目标是否进入实际球员位置提交或动作执行；候选生成本身不等于实际移动，更不等于进球或胜负影响。

报告：[FM27_27.1.1_PI41_PersistentStateConsumerBoundary_Run46373433207_20261130.md](FM27_27.1.1_PI41_PersistentStateConsumerBoundary_Run46373433207_20261130.md)。

**本轮无FMF修改、无单变量比赛测试。**


## 2026-11-30 第二轮：角色位置候选输出链 — Run 46376310628

- Run success；Artifact `15356991507`，SHA-256 `187e9324027040c589ce1b81291f72d9a19ef9dbbdcc75f26a488c3cb0a287f8`。
- 40/40 个seed解析到精确.pdata范围；40个函数全部成功反编译，无body mismatch。
- `0x1800BC560` 两次调用 `0x18492A2B0`（callsite `0x1800BEDCB/0x1800BF14E`）。成功时将候选XY写入调用者提供的输出结构，并计算与球员当前XY的距离。这是候选位置输出，不是已提交移动。
- `0x18492A2B0` 按IP role ID `MATCH_PLAYER+0x22D8` 分支：`0x21=FreeRole`、`0x0F=CentreForward`，两者会选择不同的原生空间计算系数；系数净效果尚未确定。
- `0x1848B68D0` 在 `0x1848BC01D` 调用 `0x1800CBBF0`；后者在阶段/时间门控后调用 `0x184959400` 生成候选坐标，并将坐标传给 `0x1800A9E10`。这使 `0x1800A9E10` 成为下一关键边界，尚未反编译。
- `0x1800E7FE0` 调用同一候选函数，但把结果写入缓存结构并设置完成标志，归类为缓存/资格状态，不能当作实际移动。
- `0x1800BC560` 没有发现直接调用者，可能经间接派发；当前不把其输出冒充实际动作。

### 下一项

新增工作流 `.github/workflows/fm27-position-candidate-commit-trace.yml`，Run `46377176506`，追踪 `0x1800A9E10` 及其直接调用链，并保留 `0x1800BC560` 角色候选路径。等待并审查Artifact，判断是否真正写入球员移动/动作目标。

详细报告：[FM27_27.1.1_PositionCandidateOutputParents_Run46376310628_20261130.md](FM27_27.1.1_PositionCandidateOutputParents_Run46376310628_20261130.md)。


## 2026-11-30 第三轮：空间候选描述与目标输出边界 — Run 46377176506

- Run success；Artifact `15356404533`，SHA-256 `ef3a4afe52dc1d21cb3262f260e0cd898c5c52047a6ee4b43023447bf2ba54b5`。
- 38/38 个seed解析到精确.pdata范围，38/38个函数成功反编译。
- `0x1800A9E10` 是空间候选描述构造器：拷贝候选/参考XY，合并侧向数据，计算场地边界、距离和方向扇区；不写球员当前坐标，也不提交移动。
- `0x1848B68D0` 直接调用 `0x1800A9E10`、`0x1800AA080`、`0x1800CBED0` 和 `0x1800CBBF0`。`0x1800CBBF0` 调用 `0x184959400` 生成候选坐标，再经 `0x1800A9E10` 构造描述。
- `0x1800AFA30` 调用 `0x1848B68D0`，进行候选距离/相关球员比较，特定分支调用 `0x1800B73D0` 或 `0x1801302F0`，最后把4个float写入调用者的 `param_6[0..3]`。这是一条空间目标输出链，但仍未证明调用者把它作为实际移动命令提交。
- 新工作流 `.github/workflows/fm27-spatial-target-output-commit-trace.yml`，Run `46377861799`，正在追踪 `0x1800B73D0`、`0x1801302F0`、`0x1800AA080`、`0x1800CBED0` 和 `0x1800AFA30` 的调用链与调用者。

详细报告：[FM27_27.1.1_PositionCandidateCommitTrace_Run46377176506_20261130.md](FM27_27.1.1_PositionCandidateCommitTrace_Run46377176506_20261130.md)。

### PI41纠偏

Run `46375389870` 最终artifact是31条指针引用、12个读取函数；20个seed全部精确解析并反编译。之前“19个读取函数”是中间候选数，已由最终Artifact纠正。PI41没有确认读取slot+0x2C的行为消费者，暂时停止扩大该分支。


## 2026-11-30 第四轮：空间目标进入结构化行为输出记录 — Run 46377861799

- Run success；Artifact `15358035337`，SHA-256 `725e82c9d9a031cca8926d0078ab016ab85b36eae51b55aeefde600dfdb28c66`。
- 42/42 个seed解析到精确.pdata范围；42/42个函数成功反编译；144,876个runtime functions。
- 新确认调用链：`0x184856010 → 0x18485B2B0 → 0x1800AFA30`。其中 `0x18485B2B0` 按 `param_5[6]` 分派行为输出；case `0x0E/0x0F` 在门控后调用 `0x1800AFA30`，将4个float坐标写入调用者提供的结构化 `param_6) 记录。
- `0x18485B2B0` 随后同步记录类型字段 `+0xB4/+0xB5)，调用 `0x18485CE60` 和 `0x18485F3A0` 两个专用后处理器；父级 `0x184856010` 在dispatcher返回后继续调用 `0x18485A2A0` 并更新关联状态。
- 这比单纯候选坐标更接近实际球员行为：坐标已经进入 per-player structured behavior output record，并经过专门后处理；但最终动作执行/球员位置提交/正式比赛事件仍未闭合。
- 辅助函数判定：`0x1800B73D0) 是上下文关联对象切换/同步；`0x1800AA080) 生成路径/轨迹点；`0x1800CBED0) 计算平滑目标坐标并写有效标志；`0x1801302F0) 生成备选方向/距离目标并写状态字段。它们均未直接写球员当前位置。
- 新增工作流 `.github/workflows/fm27-action-record-output-consumer-trace.yml`，Run `46382496390`，正在追踪 `0x18485BFE0/0x18485CE60/0x18485F3A0) 及 `0x18485B2B0) 的调用者和后处理链；待Artifact完成后判断记录是否进入动作执行器。

详细报告：[FM27_27.1.1_SpatialTargetToActionRecord_Run46377861799_20261130.md](FM27_27.1.1_SpatialTargetToActionRecord_Run46377861799_20261130.md)。

**当前分类：** 角色/PI/阶段上下文 → 空间候选 → 结构化 per-player 行为输出记录 → 后处理/状态编排。正式移动命令、比赛事件、进球/比分和胜负影响仍未证明。


## 2026-11-30 第五轮：结构化行为输出后处理链 — Run 46382496390

- Run success；Artifact `15358074992`，SHA-256 `6847744872bbc362b1d9441449681e37f6fec002408c77d8a6368555898405f4`。
- 22/22 个精确.pdata函数解析成功并完成Ghidra反编译。
- 直接调用关系：`0x184856010 → 0x18485B2B0`（callsite `0x184856501`）；其他调用者包括 `0x184865900`、`0x18487BFE0`、`0x18487F990`、`0x1849812D0`。
- dispatcher `0x18485B2B0` 调用 `0x18485CE60`（`0x18485B525`）及 `0x18485F3A0`（`0x18485B549`）。`0x18485CE60` 原地调整输出坐标记录；`0x18485F3A0` 结合控制字节、输入记录和输出坐标继续处理，并调用 `0x184861990`、`0x18485A2A0`。
- `0x18485A2A0` 还由父级 `0x184856010` 在 `0x1848569ED` 调用，是下一条待精确反编译的共享下游边界。上述函数没有直接写MATCH_PLAYER当前XY `+0x140/+0x144) 的证据。
- 这条分支属于结构化 per-player 行为输出与坐标后处理，不能冒充最终移动提交；作为辅助链保留。

报告：[Spatial target to action record](FM27_27.1.1_SpatialTargetToActionRecord_Run46377861799_20261130.md)。

### 当前主攻路线切换：命名IP角色 → 候选评分 → 最终选择

仓库既有报告已证明 `MATCH_PLAYER+0x22D8) 的IP角色ID 9（Winger）在category-4分支进入 `0x184748AD0)，由 `0x18473C7C0) 将因子乘到候选 `+0x9C) 分数并参与接受/active-record选择。真正尚未解决的是：该同一条0xD0候选记录进入 `0x18473A8E0` 的共享数组后，最终 `0x18474D290` 是否保留/重算/覆盖这个分数。
- 新工作流 `.github/workflows/fm27-role-candidate-same-record-lifecycle.yml`，Run `46383213087`，正在追踪producer、gate、scorer、selector、action handler及其直接调用者。
- 验收目标：用指针身份和字段写入链闭合同一条候选记录的 `+0x9C/+0xB4) 生命周期；不以两个不同buffer里的相同偏移推断同一记录。

**主优先级：**完成这条有命名战术输入的因果链，再回到正式动作/进球/比分写入。PI41继续暂停；不修改FMF、不做单变量比赛测试。


## 2026-11-30 第六轮并行追踪：行为输出下游handoff

- 新增工作流 `.github/workflows/fm27-behavior-output-downstream-handoff.yml`，Run `46383613801`。
- 目标包括 `0x18485A2A0`、`0x184861990`、`0x18485CE60`、`0x18485F3A0)、dispatcher owners、MATCH_PLAYER sample writer `0x1847CD7D0`、sample prep `0x1847D3650` 和当前坐标应用候选 `0x182AFB290`。
- 工作流下载原生包步骤进行中；待精确.pdata和Ghidra完成后，只沿已验证的参数/记录指针确认输出是否进入movement sample/current-XY writer，不以调用邻近或偏移相同作为对象身份依据。
- 这是辅助执行路径；主攻仍为 Run `46383213087` 的命名IP角色→candidate score→same-record final selector 生命周期。



## 2026-11-30 第七轮：角色门控记录与共享候选数组分离审计 — Run 46383213087

- Run success；Artifact `15359852056`，SHA-256 `869fa34f0ef939c3b92d28f38fb1f6bd825d84e01d4153aa74dc8d265c2bbafe`。
- 28/28 精确.pdata范围和Ghidra反编译成功。
- 精确调用链：`0x184731980 → 0x18473A8E0 → 0x18473C7C0)；gate以category 4调用 `0x184748AD0)。
- 关键纠偏：producer的0xD0 candidate由自己的 `param_6) 缓冲区构建；调用gate时并未把该candidate指针传入。gate内部 `pfVar50) 是另一条scratch record，role factor作用于该record的 `+0x9C)，达阈值后可复制到action context `+0x470)。producer在gate返回true后才把自己的 `param_6) 单独复制进 `context+0x540 + count*0xD0)。
- gate在该category-4分支的返回bool最终来自scratch record属性 `(pfVar50+0xB9) < 'd')，不是role-adjusted score；当前不能说role factor改变producer append布尔值。
- final scorer `0x18474D290` 对共享数组逐条重算/覆盖 `+0x9C)。其通用category分配是1/3/2/5/6，不调用category-4 role分支。selector `0x180007760` 随后将选中数组记录复制到 `context+0x470`。
- 因此此前“Winger role直接改变producer候选的+0x9C并进入最终选择”的表述过强，已在相关报告增加纠正：目前只确认角色影响独立scratch/active-record评分，不确认其保留至最终数组分数或最终动作。

报告：[Role gate vs shared-array score](FM27_27.1.1_RoleCandidateGateVsSharedArrayScore_Run46383213087_20261130.md)。

### 下一验收：active record +0x470 是否在selector前被读取

新工作流 `.github/workflows/fm27-role-gate-active-record-readers.yml`，Run `46384519095`，只扫描 `+0x470) 非栈读取引用，选取高密度reader及已知writer/调用者做精确.pdata反编译。若无相关reader，category-4 role分支降级为瞬时scratch/active-record副路径，转向其他已经具名且直接进入动作handler的PI/TI/role输入，不再为此分支扩大扫描。


## 2026-11-30 第八轮：行为记录规范化与动作执行入口 — Run 46383613801

- Run success；Artifact `15358914742`，SHA-256 `c6da8684939d72fcad9c9b18583b0d5a7bef480a312253d1b4a6215f0fadf2a3`；28/28精确.pdata及Ghidra成功。
- `0x18485A2A0` 原地规范化0xD0行为记录：坐标 `+0x00..+0x0F)、flags `+0x70)、scalar `+0x84)、action/type `+0xB4)。多条分支会把action/type设置为 `0x58)。它不是当前XY写回器。
- `0x184856010` 在 `0x184856501` 调用dispatcher `0x18485B2B0)，再于 `0x1848569ED/0x184859AE3` 调用 `0x18485A2A0)，将同一个 `param_7) 0xD0记录传入并继续读取其 `+0xB4)，因此该父级路径的记录指针连续性已闭合。
- `0x182AFB290` 确认是另一条真实当前位置样本应用路径：在状态/时间门控下，将球员 `+0x150/+0x154` 样本字段复制到 `+0x140/+0x144)。其直接caller是 `0x1842D3910/0x1842D58E0)，未发现与 `0x18485A2A0` 的指针/调用链连接。不能把两条路径拼接。
- 新发现更高优先级执行入口候选：`0x18002DA40` → `0x18002DCE0`（初始化stack action context并调用 `0x184731980` 生成/选择候选）→ 将0xD0记录传给 `0x1800A32E0)，然后更新记录 `+0x98/+0xB5/+0x68)。`0x1800A32E0` 尚未反编译，不能先称为执行器。
- 新工作流 `.github/workflows/fm27-action-record-execution-writer-trace.yml`，Run `46385352726`，专门追踪 `0x1800A32E0` 与已知position sample writers。

详细报告：[Behavior record normalizer and executor boundary](FM27_27.1.1_BehaviorRecordToActionNormalizerAndExecutorBoundary_Run46383613801_20261130.md)。


## 2026-11-30 第九轮：中央动作记录处理器与动作分支 — Run 46385352726

- Run success；Artifact `15360497586`，SHA-256 `9de0cbb2f654276dd10d97e480a0a24a49469e386a2eb61f1978a58405519112`；37/37精确.pdata和Ghidra成功。
- 确认 `0x1800A32E0` 是中央0xD0行为记录处理器，按record `+0xB4) action/type分支，读取球员当前位置和比赛上下文，修改记录中的目标坐标、flags和状态字段；没有直接写球员当前XY。
- 10个已验证上层调用者包括 `0x18002DA40)、`0x180052E80)、`0x180096E00)、`0x1842D7AC0/0x1842D7C90/0x1842D7DD0/0x1842D7F00)、`0x18483A490)、`0x184850710)、`0x184C0DB30)。多个wrapper在调用后更新同一0xD0记录的 `+0x98/+0xB5/+0x68) 元数据。
- 重要callee包括 `0x1842D8BF0)、`0x1842D80A0)、`0x184782B90)、`0x1847F2FA0)、`0x18482FD50)、`0x184746E70)、`0x183592B70)、`0x184703F10)、`0x18494F820)、`0x1801BB050)等。
- 新工作流 `.github/workflows/fm27-action-dispatcher-branch-consumers.yml`，Run `46386161687`，正在追踪动作专用callee及调用者；下一步判断哪些分支写入持久动作队列/正式比赛事件。

报告：[Central action-record dispatcher](FM27_27.1.1_CentralActionRecordDispatcher_Run46385352726_20261130.md)。

## 2026-11-30 第十轮：+0x470 active-record读取审计

- Run `46384519095` 首轮全模块扫描：434候选函数、671条确认操作数、186个READ函数；75/75精确函数反编译。
- 首轮全局top频率样本被大量无关COM/vtable对象偏移污染，不能据此认定action context `+0x470)没有reader。
- 新报告：[Role-gate active-record +0x470 reader scan](FM27_27.1.1_RoleGateActiveRecordReaderScan_Run46384519095_20261130.md)。
- 已将workflow改为只选择native `0x184000000..0x184FFFFFF`区间READ函数及相关低地址action handlers，Run `46386383058`，等待Artifact。
- 角色category-4路径继续保持“独立scratch/active-record分支”分类；在focused reader结果出来前不宣告它被覆盖或已失效。



### 第九轮工作流批次纠偏

- 初次Run `46386161687` 的callgraph扫描成功，发现共享helper fan-in导致278个parent seeds，超过110安全上限；在.pdata/Ghidra前主动终止，不能当作引擎结论。
- 已把父函数收集限制为中央dispatcher `0x1800A32E0` 和两个事件候选helper `0x1842D8BF0/0x1842D80A0` 的直接调用者，同时保留固定callee。
- 修正版Run `46386731315` 已启动，等待Artifact。



## 2026-11-30 第十一轮：角色active-record消费者审计 + 中央动作分支审计

### 1) PI/Role category-4 active record +0x470 审计完成
- Run `46386383058` success；Artifact `15361530925`；SHA-256 `384875ccb5d9a9ee3fdff5642f0d86465911e6b84175117e74a280e0447ac64d`。
- 全模块扫描：144,876 runtime functions；+0x470命中434函数/671条操作数，排除RBP/RSP栈引用。
- 聚焦44个seed：44/44精确.pdata范围，Ghidra全部成功。
- 结论：当前44个精确反编译函数中，没有证据证明role gate写入的同一action-context base +0x470在selector覆盖前被下游读取。
- 已排除几个偏移假阳性：`0x1847D82E0`访问的是match context两个vector descriptor的end/capacity字段；`0x1847DD490`是0x2D0 scratch record初始化并清零+0x470；`0x184769EB0`的lVar17是不同spatial/match object；`0x180007760`是最终selector覆盖active slot；`0x18473C7C0`是role scratch写入点。
- 处理：category-4 Winger role-gate暂时归档为独立transient scratch/active-record评分路径，不再扩展扫描。不是证明全二进制不存在任何reader，只是目前没有闭合同一指针消费者链。

### 2) 中央动作分支consumer审计完成
- Run `46386731315` success；Artifact `15361127353`；SHA-256 `8433818910cdfd2e28e5b82faef0c8e3406aef4d070b8268f8154b71f05a6989`。
- 24/24精确.pdata范围和Ghidra反编译成功。
- `0x1842D8BF0` 与 `0x1842D80A0` 是动作家族wrapper，共享调用 `0x184782B90`、`0x18482FD50`、`0x1847BA760`、`0x1847F2FA0`、`0x184746E70`、`0x183592B70`、`0x18489DC80` 等空间/候选计算helpers。
- 共享helpers还会进入 `0x184709800`、`0x184703F10` 等计算路径。当前artifact尚未证明正式事件/进球/比分提交，也未证明写回球员当前位置样本字段。
- 前一轮Run `46386161687` 的失败原因为seed组合278超过110上限，并非native扫描失败。已将workflow固定callee保留、caller seeds限制为70；修复commit `c5daa853b4061ae27826d725a35a5513964b21a4`，触发Run `46389303891`（本次保存时queued）。已有Run `46386731315`成功结果，无需等待该重复性检查才能继续研发。

总报告：[Action dispatcher branches + role active-record audit](../reverse-engineering/FM27_27.1.1_ActionDispatcherBranchesAndRoleActiveRecordAudit_20261130.md)。

### 下一步
从 `0x1842D8BF0/0x1842D80A0` 的动作家族wrapper继续，追踪持久event/action queue和真正sample/current-position writer；证明对象指针连续后，才接入正式比赛事件、进球、比分。PI41/role scratch支线暂时停放。未修改FMF，未做单变量比赛测试，未修改fm-ta。


### 第十一轮补充：动作分支workflow修复复验成功
- 修复后的Run `46389303891` success；Artifact `15362730637`；SHA-256 `e9719b986c6f794934b084e103326c51d6777a213af193e3507cfc7f84507356`。
- 24/24精确.pdata seed解析成功，0 unresolved；24个函数Ghidra反编译全部完成。
- bounded seed清单与已成功Run `46386731315`一致，确认278-seed溢出已解决。此轮只验证pipeline稳定性，不增加新的引擎行为结论。


## 2026-11-30 第十二轮：动作wrapper审计与Attack Duty具名参数接续

- 动作分支复验Run `46389303891` / Artifact `15362730637`：24/24精确.pdata函数及Ghidra反编译完成。`0x1842D8BF0/0x1842D80A0` 由中央处理器按 `+0xB4` 的 `0x27/0x28` 动作码调用，输出目标向量、距离/角度相关值及状态标志；共享helper `0x183592B70` 明确区分这两个动作码。`0x18482FD50/0x184709800/0x1847BA760` 属于空间插值/轨迹历史处理。当前未闭合到正式事件、进球/比分，亦未证明与 `0x182AFB290` 当前坐标写回器存在同一指针链。该泛化wrapper分支暂时停放，不为未知动作码继续扩大扫描。
- 按“必须绑定具名战术参数”的准入规则，主线切换到 IP **进攻职责（compact ID `0x5F`）**，以 SupportDuty `0x5E` 为对照。既有精确反编译证明 `0x1848B68D0` 按职责选择不同候选位置缩放分支；`0x184856010` 在 `0x18485987D` 调用该函数。另有 `0x184856010 → 0x18485B2B0 → 0x1800AFA30 → 0x1848B68D0` 空间目标输出链，`0x1800AFA30` 将四个目标float写入行为输出记录。
- `0x18485B2B0` 后续调用 `0x18485CE60/0x18485F3A0`；父级 `0x184856010` 将同一0xD0行为记录传入 `0x18485A2A0`（callsite `0x1848569ED`），后者原地调整坐标与 `+0xB4` action/type。当前证据闭合到结构化行为输出和后处理，不等于实际移动/动作执行。
- 新报告：[Action wrapper audit + Attack Duty behavior path](FM27_27.1.1_ActionWrapperAudit_AttackDutyBehaviorPath_20261130.md)。
- 下一步只追同一0xD0记录在 `0x18485A2A0` 后的 `+0xB4` 与目标坐标消费者，核实父级的玩家引用/事件样队列是否连接实际动作或样本写回；必须与 `0x182AFB290` / `0x1847CD7D0` 建立对象指针连续性。若无则停止该分支并切换参数。
- 未修改FMF、fm-ta或比赛存档；未做单变量比赛测试；未宣称进球、比分或胜负因果。


### 第十二轮补充：同一行为记录的父级消费边界
- 对 Run `46383613801` / Artifact `15358914742` 中 `0x184856010` 的完整函数体继续复核：父级在 `0x18485A2A0` 规范化后读取同一记录的 `+0xB4`。动作码 `0x53/0x55/0xBA/0xB4` 会将当前球员指针追加到关联对象 `+0x1FC8 + index*8` 列表，并设置球员反向关联 `+0x20D0`；另一组 `0xAA..0xAF`（排除 `0xAB`）会向父级 `+0xF00` 计数的缓冲区追加 `0x14` 字节、局部类型 `0x0F` 的条目。
- 这证明同一行为记录被父级读取，但当前观察到的是球员关联/列表维护和内部event-like队列插入；不是实际移动、球/人动作、正式比赛事件或比分写入。不能因为字段叫event或存在队列就提升证据等级。
- 报告已补充此边界。下一步只追这两类记录的真实消费者及目标坐标是否到达执行器；若终点仍是关联/通知状态，则停止Attack Duty分支并切换其他具名参数。


### 第十三轮补充：确认event-like缓冲区归属，不是栈变量
- 对 `0x184856010` 完整函数体复核发现，反编译变量名 `lStack_108` 有误导性：函数入口明确赋值 `lStack_108 = param_3`，因此 `+0xF00` 计数及 `+index*0x14` 条目相对调用者传入对象，而不是本函数栈帧。
- 精确caller `0x184850710` 在调用点 `0x184851333` 前设置 `lStack_128 = param_1 + 0x12F40`，并将其作为 `0x184856010` 第三个参数。因此该调用路径下，记录数组起点为 match context `+0x12F40`，计数位于 `+0x13E40`（`0x12F40 + 0xF00`）。`0xAA..0xAF`（排除`0xAB`）在flag gate通过时追加0x14字节条目，首字节`0x0F`，`+4/+5`来自球员`+0x23C7/+0x2CF`，`+6=0`，最多`0xC0`条。
- 这将其升级为**match-context-owned event-like record array**，但尚未证明是正式比赛事件或动作执行。下一轮扫描需同时纳入相对偏移`+0x12F40/+0x13E40`和`+0xF00`，追踪真正读取者。
- 玩家关联列表也已明确：由 `param_1+0x290` 的槽位表解析对象，更新对象`+0x21D8`计数，将当前球员指针写入对象`+0x1FC8 + index*8`，并写回当前球员`+0x20D0`反向指针。仍仅分类为关联状态。
- 详细修订见 [Action wrapper audit + Attack Duty behavior path](FM27_27.1.1_ActionWrapperAudit_AttackDutyBehaviorPath_20261130.md)。


## 2026-11-30 第十三轮：行为队列生产者与球员关联生命周期审计 — Run 46392299931

- Run success；Artifact `15364276790`，SHA-256 `53badb6569e3d9ae614ff0c7a96aff0eb3090509f961d749854bc1312350d128`。扫描`+0xF00/+0x1FC8/+0x20D0`：144,876 runtime functions、432候选函数、571条确认memory operands；聚焦42函数，42/42精确.pdata、42/42 Ghidra反编译。
- `0x184856010`的`lStack_108`是`param_3`别名。caller `0x184850710`在`0x184851333`将`context+0x12F40`作为第三参数传入。该路径数组起点`context+0x12F40`，count`context+0x13E40`，stride`0x14`，capacity`0xC0`。Attack Duty分支在门控通过时为`0xAA..0xAF`（排除`0xAB`）追加本地类型`0x0F`条目。
- 多个producer向相同`+0xF00` count / `index*0x14`布局写入类型`0x4D/0x38/0x1B/0x55/0x31/0x36/0x33/0x51/0x4E/0x3E/0x41/0x08`等。读`+0xF00`往往只是append前读取count，不能称为消费队列。
- `0x18483B820`闭合关联列表移除：读取球员`+0x20D0`，在目标对象`+0x1FC8`列表中删除当前球员，递减`+0x21D8`并清空反向指针。`+0x1FC8/+0x21D8/+0x20D0`是有界球员关联生命周期，不是移动或比赛事件。
- 未找到type `0x0F`的真实消费者，未证明动作执行或正式事件/比分效果。报告：[Behavior queue producer and association lifecycle](FM27_27.1.1_BehaviorQueueProducerAndAssociationLifecycle_Run46392299931_20261130.md)。后续绝对偏移扫描Run `46393118326`进行中。


## 2026-11-30 第十四轮：同一tick owner连接战术行为与位置写回 — Run 46393118326

- Run success；Artifact `15364407565`，SHA-256 `d01e6c7d9154ac0662150211b14d581eabe12b518ca956e877bee95f0cfc7e09`。扫描`+0xF00/+0x12F40/+0x13E40/+0x1FC8/+0x20D0`：495候选函数、776条确认memory operands；69/69精确.pdata、69/69 Ghidra反编译。
- `0x1842D3910`构造共享queue base `param_1+0x12F40`，同一tick orchestrator同时调用两个分支：①callsite `0x1842D5594` → `0x1842D7AC0` → `0x184856010`，后者在Attack Duty相关类型门控后追加type `0x0F`记录；②callsite `0x1842D4604` → `0x1842D58E0` → `0x182AFB290`，后者在tick/status gate下把球员样本`+0x150..+0x15F`复制到当前位置`+0x140..+0x14F`，并独立追加type `0x56`记录。
- 两条路径都接收同一个`context+0x12F40`队列指针。这证明同一tick owner把战术行为记录生产和球员位置样本应用编排在一起，但不证明type `0x0F`导致位置写回；`0x182AFB290`当前观察到的队列访问是count-before-append与写入type`0x56`，没有读取已有type`0x0F`记录。
- 更关键的消费候选：callsite `0x1842D4B8E`，`0x1842D3910`调用`0x1800A1AB0(param_1,...,lVar28,...)`，传入同一个queue base。该函数尚待精确反编译。新workflow Run `46393984464`已加入`0x1800A1AB0`及其他queue helpers固定seed，并加入`+0x21D8`关联计数扫描。
- 报告：[Shared context queue to movement and action orchestrator](FM27_27.1.1_SharedContextQueueToMovementAndActionOrchestrator_Run46393118326_20261130.md)。


## 2026-11-30 第十五轮：队列转发helper与typed producer审计 — Run 46394338168

- Run `46394338168` success；Artifact `15365299228`，SHA-256 `a8ca06eb92b559febcf7242d1628e29d27fda59ab90d7c99c87f560548895547`。扫描六个已知偏移：144,876 runtime functions、533候选函数、1,067条memory operands；92个exact-body seeds，92/92精确`.pdata`、92/92 Ghidra反编译，0失败。
- `0x1800A1AB0`精确函数范围`[0x1800A1AB0,0x1800A1C02)`，338 bytes。它不是队列遍历器：接收共享队列`context+0x12F40`为第三参数，做selected-side object `+0x1BB0`的0xD0快照/状态门控/本地记录准备，然后将同一个队列指针转发给`0x180195AB0(selected_object,param_2,param_3,param_4)`，最后回写快照。没有indexed read/count traversal/type switch。
- 精确确认多种相同layout producer：`0x184C01070`追加type`0x1F`；`0x184C009C0`追加`0x56`；`0x184C10450`追加`0x29`；`0x184C01680`追加`0x2B`；`0x18019CA20`追加`0x55`；`0x184409880`追加`0x1D`。均为count-before-append + 0x14 stride写入，不能当作消费者。
- `0x1847DB200`依据比赛阶段选择多个事件代码并调用`0x180079B40(context+0x12F40,...)`，但`0x180079B40`尚未获得精确`.pdata` body，不将其作为已验证consumer。
- 当前结论：队列是共享的typed record/notification-like bounded array；`0x1800A1AB0`自身不是队列consumer。是否`0x180195AB0`读取队列尚待验证。详细报告：[Queue forwarding helper and typed-record producer audit](FM27_27.1.1_QueueForwardingHelperAndTypedRecordProducerAudit_Run46394338168_20261130.md)。
- 后续Run `46395090597`已加入`0x180195AB0`、`0x18015CBC0`及producer controls的exact seeds，验证是否存在真实读取者。


## 2026-11-30 补充：排除未通过.pdata的队列helper目标 — Run 46395386998

- 为验证`0x1847DB200`调用的`0x180079B40`，新建独立bounded workflow，重新解析同一DLL完整144,876条runtime-function表。目标既不是精确`.pdata`入口，也不在任何已登记`.pdata`函数范围内；workflow在Ghidra前按规范停止。Artifact `15365835485`，SHA-256 `736db72cdba3f9bbce6c50cdf182ca2c19cd72a6da3f103033626b8ab422fd67`。
- 不自行猜测函数体边界，也不将`0x180079B40`列为已验证消费者。它可能是未登记unwind的代码目标或其他目标类型，本轮证据不足以定性。
- 更新队列helper报告第6节。当前仍优先追`0x1800A1AB0 → 0x180195AB0`，对应Run `46395090597`仍在执行92+ bounded exact-body decompilation。


## 2026-11-30 第十六轮：队列指针经行为状态函数继续转发 — Run 46395090597

- Run success；Artifact `15365409674`，SHA-256 `5f15d405aeec471696b391c8ec48228a3087ebeaaebf9b9dbb69d17b15b368c1`。533候选函数、1,067条memory operands；94个exact-body seeds，94/94精确`.pdata`、94/94 Ghidra反编译，0失败。
- `0x180195AB0`精确范围`[0x180195AB0,0x180195FEC)`，1,340 bytes。它没有直接访问队列`+0xF00/+0x12F40/+0x13E40/+0x1FC8/+0x20D0/+0x21D8`，也没有indexed read/type switch；主体处理selected player timing/state及本地行为记录。
- 在明确context gates `(context+0x12ED7)&1 == 0`、`context+0x1556C != 2`、`context+0x1556A == 4`满足时，它将原始`param_3`队列指针继续传给`0x1842DE6D0(param_1,param_3)`。因此指针链`0x1842D3910 → 0x1800A1AB0 → 0x180195AB0 → 0x1842DE6D0`已建立；最后一跳是否读取队列仍待确认。
- 新Run `46395678052`已固定加入`0x1842DE6D0`及邻近`0x1842DE650/0x1842DE5F0`精确seed，查同一base+stride 0x14的indexed read及type `0x0F`分派。
- 报告：[Queue-forwarded behavior state and next consumer candidate](${report})。


## 2026-11-30 第十七轮：队列转发终点未通过.pdata，切换D0行为记录执行链 — Run 46395678052

- Run `46395678052` exact `.pdata` 阶段失败，Artifact `15366665397`，SHA-256 `6523de23840aa6ee44c1d7db985e8eb5dc9aed8096de4c27e2dbaf7a2140da0b`。97个seed中94个精确解析；新增目标`0x1842DE6D0/0x1842DE650/0x1842DE5F0`全部既非精确入口，也不在任何已登记runtime-function范围。Ghidra按规范跳过，未猜测边界。
- 因`0x180195AB0 → 0x1842DE6D0`的最后一跳无法获得可验证函数体，队列转发分支暂停，不再围绕该未验证目标扩张。
- 按交接规范切换到0xD0行为记录的后处理执行链：`0x184856010`在同一记录上调用`0x18485A2A0`；下一轮精确反编译`0x18485A2A0/0x18485CE60/0x18485F3A0/0x18485B2B0`及相关动作分派函数`0x1800A32E0/0x1842D8BF0/0x1842D80A0`。Run `46395899145`已启动。
- 更新报告：[Queue-forwarded behavior state and next consumer candidate](${report})。


## 2026-11-30 第十八轮：闭合Attack Duty行为记录到中央动作分派器的同指针链

- 复核精确函数体`0x1842D7AC0`：先将球员`+0x1BB0`的0xD0字节复制到caller-owned `param_7`；将同一指针作为第7参数传给`0x184856010`生成/规范化行为记录；返回后在callsite `0x1842D7BE5`调用`0x1800A32E0(param_6,param_5,param_1,param_7,param_2,param_4)`，同一`param_7`作为中央分派器第4参数。由此建立真实的指针连续链`0x1842D7AC0 → 0x184856010 → 0x1800A32E0`。
- `0x1800A32E0`读取记录`+0xB4`动作类型；已知`0x27/0x28`分支调用`0x1842D8BF0/0x1842D80A0`进行目标/轨迹记录计算。wrapper之后还更新`+0x98` tick、条件镜像`+0xB4→+0xB5`、球员指针`+0x68`。
- 这是Attack Duty相关行为输出进入原生中央动作分派器的明确证据，强于通知队列路径；但尚未证明最终live player XY/ball state写回、正式事件、进球或比分变化。不能将“进入dispatcher”写成“动作执行完成”。
- 更新报告：[Action wrapper audit + Attack Duty behavior path](FM27_27.1.1_ActionWrapperAudit_AttackDutyBehaviorPath_20261130.md) Section F；[Central action-record dispatcher](FM27_27.1.1_CentralActionRecordDispatcher_Run46385352726_20261130.md) Section 5。
- 后续Run `46396163794`为9个精确函数的独立D0链验证，Run `46396046357`为队列偏移扫描后扩展的bounded批次；两者均处于Ghidra阶段。


## 2026-11-30 第十九轮：D0行为记录到中央动作分派器精确链路复验 — Run 46396163794

- 独立精确workflow成功，Artifact `15366261361`，SHA-256 `1987db2111cf3488d056d13b662d172d507a97b9aebd546e2ff5e5eef2e873f0`。9/9 exact `.pdata`，9/9 Ghidra反编译，0失败。
- 精确函数批次覆盖`0x1842D7AC0`、`0x184856010`、`0x18485B2B0`、`0x18485CE60`、`0x18485F3A0`、`0x18485A2A0`、`0x1800A32E0`、`0x1842D8BF0`、`0x1842D80A0`。
- `0x1842D7AC0`把球员`+0x1BB0`的0xD0字节复制到caller-owned `param_7`，将同一指针交给`0x184856010`，返回后在`0x1842D7BE5`将同一指针作为第4参数交给`0x1800A32E0`。同指针链`0x1842D7AC0 → 0x184856010 → 0x1800A32E0`已闭合。
- 中央分派器读取记录`+0xB4`；`0x27/0x28`分支调用`0x1842D8BF0`，`0x25/0x26`分支调用`0x1842D80A0`。这两个函数做目标/轨迹几何与输出记录修改，不直接写球员当前位置`+0x140/+0x144`。
- 结论升级：命名战术行为生成已到达原生中央动作记录分派器；尚未证明分派后的目标进入球员位置样本写回、球状态、正式比赛事件或比分结果。下一步追踪动作handler输出及分派器返回后的同一player/output pointer。
- 详细报告：[D0 behavior record to central action dispatcher](${report})。
- 宽扫描Run `46396046357`已通过扫描与`.pdata`，正在完成附加候选反编译；本轮独立9函数证据不依赖该批次。


## 2026-11-30 第二十轮：发现逐球员行为记录批量聚合边界

- 对`0x1842D3910`精确反编译复核发现，它不仅逐个调用`0x1842D7AC0/0x1842D7DD0`生成玩家行为记录，还在后续建立52个player scratch slots。Ghidra变量类型为`undefined4*`，索引stride `0xD0`单位对应字节stride `0x340`；每个slot基址承载0xD0字节行为/动作记录及其他scratch元数据，不能误写为52×0xD0字节。
- 每tick owner随后调用`0x184C27DE0`处理成对player scratch，再调用`0x18002D760(result, pairedScratch, playerSlotArrayBase)`处理整组slot；其他分支调用`0x18002CF60`、`0x184991C80`、`0x18484D000`。这是新发现的逐球员行为记录批量聚合/选择候选边界，尚未确认语义或最终状态写入。
- 新增精确函数批次Run `46396888515`，包括`0x18002D760/0x184C27DE0/0x18002CF60/0x18484D000/0x18002D530/0x18002DA40/0x18002DCE0`及位置写回控制`0x1847CD7D0/0x182AFB290`。另一个Run `46396770284`在`.pdata`验证后因工作流扩展被取消，不作为Ghidra结论。
- 详细报告补充见：[D0 behavior record to central action dispatcher](FM27_27.1.1_D0BehaviorRecordToCentralActionDispatcher_Run46396163794_20261130.md) Section 5。


## 2026-11-30 第二十一轮：找到接收live player current-position指针的虚函数回调 — Run 46396888515

- Run `46396888515` success；Artifact `15368680242`，SHA-256 `1f63b242c0f8f34d32ceb470320a3a8b5e388ea8911e9a6adc067fd0b1e2a133`。21/21精确`.pdata`，21/21 Ghidra反编译。
- 复核`0x18002D760/0x184C27DE0/0x18002CF60/0x184991C80`：它们只是按pair record `+0xBC/+0xBD`解析两个player slot，填充player对象及`+0x1BB0` state指针；`0x18002D760`根据52-bit scratch bitset选择原始player state或per-tick slot。不是遍历52槽的executor，也不写当前位置。
- `0x18484D000`根据action record `param_6+0xB4`进入`0x18002D530`。后者精确范围`[0x18002D530,0x18002D75A)`，读取`param_7+0xB4`并调用`0x18002D0F0/0x1842D95F0/0x180099750`等分支；随后加载`context+0x153F0`接口对象并调用vtable slot `+0x48`。该虚函数收到真实player current-position指针`player+0x140`，以及action-derived local struct字段。这是目前最靠近真实执行的native callback边界，但尚未识别slot implementation，不能声称已写位置。
- `0x18484D000`还会条件调用`0x18002DA40`；该wrapper对trajectory进行时间插值写入action record `+0x10`，再调`0x1800A32E0`，仍属记录/轨迹处理。
- 下一轮Run `46397227545`加入`0x18002D0F0/0x1842D95F0/0x180099750/0x1842D99E0/0x1801BC5D0/0x1847E44C0`，追踪动作索引字段和vtable slot `+0x48`实现。
- 报告：[D0 behavior record to central action dispatcher](FM27_27.1.1_D0BehaviorRecordToCentralActionDispatcher_Run46396163794_20261130.md) Section 6。


## 2026-11-30 第二十二轮：同一per-player记录进入大型动作状态机与位置回调

- 复核`0x1842D3910`调用现场，确认slot base `puVar32 + playerIndex*0xD0 + 0x260`（Ghidra `undefined4*`，byte stride `0x340`）先作为`0x1842D7AC0`第7参数写入行为记录；同一slot pointer保存在`uVar15`，随后在callsite `0x1842D5643`作为`0x18484D000`第6参数传入。
- `0x18484D000`把同一D0 record pointer作为第7参数传给`0x18002D530`和`0x1847E44C0`。这证明同一per-player记录在生成/中央分派后，又进入第二条状态机处理路径。
- `0x1847E44C0`精确范围`[0x1847E44C0,0x1847F1E6C)`，55,724 bytes；读取记录`+0xB4`，包含167个switch case labels；使用球员当前位置`+0x140`做几何/距离判断，但当前反编译体没有直接写当前位置或样本字段。`0x27/0x28`分支调用`0x180045730`。
- `0x18002D530`也接收同一D0记录，按`+0xB4`门控后调用`context+0x153F0`对象vtable slot `+0x48`，并把live player current-position pointer `player+0x140`作为参数。实际虚函数实现待识别。
- 两条并行后处理路径已建立：`0x1847E44C0 → 0x180045730`动作类型状态机分支；`0x18002D530 → [vtable+0x48]`位置回调分支。下一Run `46397833519`加入`0x180045730/0x18009D3C0/0x18009AD80/0x180036E30/0x1801A2710`；Run `46397566868`扫描context `+0x153F0`所有权/初始化引用。
- 报告更新：[D0 behavior record to central action dispatcher](FM27_27.1.1_D0BehaviorRecordToCentralActionDispatcher_Run46396163794_20261130.md) Section 7。


## 2026-11-30 第二十三轮：确认动作记录写入player+0x1AE0，接口对象构造入口定位

- Run `46397833519` success；Artifact `15368157308`，SHA-256 `57f510f68590e6c3c2bb9516bdd277b6f7763baaf28001d6f2f0c29c214fb477`。32/32 exact `.pdata`、32/32 Ghidra。
- `0x180045730`是`0x1847E44C0`的`0x27/0x28`分支直接callee，范围`[0x180045730,0x180045ABF)`，911 bytes。它接收同一D0 action record，并在准备目标/轨迹与状态后，把完整0xD0字节复制到球员对象`player+0x1AE0`。这证明player-owned action record slot写入，但不是`+0x140`当前位置或`+0x150`样本写入。下一步扫描`+0x1AE0/+0x1AF0/+0x1B78/+0x1B94/+0x1B95`及原状态块`+0x1BB0/+0x1BC0/+0x1C48/+0x1C64/+0x1C65`读取者。
- Run `46397566868`的`+0x153F0`扫描：120候选、302 memory operands，72/72 exact `.pdata`/Ghidra。`0x184C045E0`分配0x3A0字节对象，调用构造函数`0x184C04B40`，并存入`context+0x153F0`；`0x184BFECC0`负责释放并清零。已找到虚函数调用对象的创建/销毁归属。
- Run `46398121786`因新增相邻目标`0x184C04C20`没有`.pdata`入口而停止，已移除该目标；修正版Run `46398346766`只保留精确构造函数`0x184C04B40`。
- 后续动作slot读取者扫描Run `46398262871`已启动；详细证据补充见：[D0 behavior record to central action dispatcher](FM27_27.1.1_D0BehaviorRecordToCentralActionDispatcher_Run46396163794_20261130.md) Sections 8-9。


## 2026-11-30 第二十四轮：按对象指针类型拆分+0x1AE0访问，锁定接口虚调用thunk

- Run `46398262871`：扫描10个偏移，400候选函数、1,406个memory operands；77/77 exact `.pdata` 与Ghidra。Artifact `15369102098`，SHA-256 `81ead925ebc022113f1b947a0be333069e103c9d78f02ee7929e9967d45c76af`。
- 关键修正：`+0x1AE0`不能跨不同base object按偏移合并。`0x1847E44C0`六个`lea player+0x1AE0`之后均调用`0x184C35210`，只是0xD0记录复制写入；没有形成读取/执行证据。`0x180862590`把同偏移首qword当指针解引用，`0x183795730`将其初始化为0，`0x18006BB00`处理的是序列化字段，`0x18484D320/0x18495E230`对另一大对象同偏移做bitmask更新；这些都不能当作动作记录消费者。
- `0x18084F820`把`+0x1AE0`地址传给`0x180899750/0x18089A370/0x18089A470`；`0x182B05590`把两个对象各自的`+0x1AE0`传给`0x1842D2570`并与其他子块一起复制。它们是待做pointer lineage校验的对象操作候选，不是已确认动作消费者。
- Run `46398346766`：context `+0x153F0`对象构造函数`0x184C04B40`写入vftable `0x184F94038`。Run `46401510031`读取vtable slot `+0x48`：槽地址`0x184F94080`指向thunk `0x1801B0FE0`，第一条指令跳转到`0x186773EF0`。Thunk自身不在`.pdata`中；目标待跟踪。Artifact `15370810463`，SHA-256 `c1579b5e5e36060e26b8c6f41fbee3ad23b024fc4d813d012a85877fed0ec95c`；16/16所选seed精确`.pdata`/Ghidra。
- `0x18002D530`在虚调用时把`param_1+0x140`当前坐标指针、动作派生参数及D0记录传给该接口；它是当前最强的位置应用候选，但必须先反编译thunk跳转目标才能认定写回。
- 后续Run `46401945325`已触发，正在跟踪`0x186773EF0`。详细报告见 [D0 behavior record report](FM27_27.1.1_D0BehaviorRecordToCentralActionDispatcher_Run46396163794_20261130.md) Sections 10-11。

## 2026-11-30 第二十五轮：vtable动作状态进入共享行为队列

- Run `46401945325`完成17/17 exact `.pdata`、17/17 Ghidra；Artifact `15371480546`，SHA-256 `001f19e87b59c09a6c4c1a1f0878a2efd8d4bdd7b61a89b48ea25efd056e38de`。`vtable 0x184F94038 + 0x48` → `0x1801B0FE0` thunk → `0x186773EF0`精确函数体`[0x186773EF0,0x186774230)`。
- `0x186773EF0`不是当前位置写回。它将调用者传入的player+0x140四个float复制到接口对象+0x230..+0x23C，写player指针到+0x240、动作数据指针到+0x248、动作类型/状态标志到+0x254..+0x264，并更新context+0x14EA0相关计数。
- Run `46398346766`的73/73 exact body（Artifact `15368822125`，SHA-256 `cfa6e83474643c4dfd6344acbd80a861dba66ffbce5e31dd8211634a77ea1ae9`）确认接口状态生命周期：`0x1847F5280`把active `+0x230..+0x268`快照到pending `+0x350..+0x38C`；`0x1847DB200`在tick窗口内按门控将pending提升为active；结束/被替代时清理active字段。
- `0x18014E330`直接将接口active状态转成共享队列`context+0x12F40`记录，count `+0x13E40`，stride `0x14`，容量`0xC0`。已确认写入类型`0x06`（action code 0x7D特殊分支）、`0x04`（一般分支）和`0x1B`（附加player/state标记）。`0x1801502A0`按接口状态`+0x260`的1–4分支追加`0x1B`并调用`0x183592380/0x180107910/0x1801519C0`等辅助路径。
- 这建立了`vtable callback → interface active/pending state → typed behavior queue`，但还没有证明队列项已执行为球员移动，也没有正式射门/防守/进球/比分事件结论。
- 修正旧候选：`0x1800A1AB0`并非队列消费者；它复制/比较player+0x1BB0的0xD0状态并按条件回写，属于player action-state synchronization。
- 新工作流Run `46402937244`追踪队列派发helpers：`0x18006C530/0x180071CE0/0x1849812D0/0x182702F60/0x1801519C0/0x180107910`及相关函数。详见报告Sections 12-13。

## 2026-11-30 第二十六轮：共享队列多类型producer盘点，转向读端消费者

- Run `46402937244`：71/71 exact `.pdata`/Ghidra；Artifact `15371906197`，SHA-256 `7c350de47c6a4c6971dc71e08cab3b94814afccfd5ebe3b1cde357b405cd85af`。
- 已确认共享队列schema：`context+0x12F40`，count `+0x13E40`，stride `0x14`，capacity `0xC0`。接口状态producer写入`0x04/0x06/0x1B`，其他producer还写`0x00/0x01/0x02/0x03/0x07/0x08/0x0B/0x0C/0x15/0x16/0x17/0x1A/0x1D/0x1F/0x20/0x24/0x25/0x30/0x4C/0x55/0x56`等类型。
- 重要producer：`0x1800A0AA0`写`03/0B/55/07/0C`；`0x18015F3C0`写`20/30/24/25/17/16/15`；`0x1801519C0`写`1A`；`0x180159F50`写`56`；`0x184C12600`写`00/02`；`0x18019CA20`写`55`；`0x184BFE570`写`01`；`0x184BFF750`写`1B`。leaf helper `0x180079B40`写`4C`，`0x183592380`写`1D/1F`，两者均无exact `.pdata`，仅按可见机器指令分类。
- `0x18006C530/0x180071CE0/0x1849812D0`虽然接收/转发queue pointer，但反编译体没有遍历queue record，不能认作消费者。当前仍未找到读端dispatcher。
- Run `46403669651`开始read-heavy筛选，优先检查`0x18481A6A0/0x180051820/0x180159960/0x183B31640/0x184579960/0x1847C58C0/0x1847D3650/0x1847D6F60/0x18483A490/0x184C10080`，确认是否按index*0x14读取typed record，而非仅读取count准备追加。

## 2026-11-30 第二十七轮：找到共享typed queue的indexed reader

- Run `46403669651`：60/60 exact `.pdata`、60/60 Ghidra；Artifact `15371027668`，SHA-256 `e9754c745092ca30aa4a89c438102b041c7869de1c2f933b72aeac8b76cc5d44`。
- 关键发现：`0x183B31640`是首个确认的indexed queue consumer。它读取`context+0x13E40` count，遍历`context+0x12F40 + index*0x14`，按record type byte switch，处理`02/03/04/06/07/0F/11/13/1A/1B/1D/20/31/4E..57`等类型；`04/06`解析球员ID并调用`0x184585010/0x184584E80`构造事件记录。
- `0x184579960`是第二个indexed queue reader，同样遍历同一队列并按类型调用`0x180A...`输出handler；type `0x20`读取坐标short与flags并映射到`0x1FFF/0x2000`输出码。当前分类为match-event/commentary/output translation，不是位置写回。
- 两个consumer函数体均未直接写球员当前位置`+0x140/+0x144`或样本`+0x150/+0x154`。队列已从假定的movement command queue更准确地分类为typed match-context event/action queue。
- 下一步：精确追踪事件构造helpers`0x184585010/0x184584E80`及关键`0x180A...` handler；并独立追踪`0x1800321F0 → 0x184805260/0x184707AA0/0x1800CA460/0x180033320`位置/轨迹路径，随后寻找正式事件和比分写入。

## 2026-11-30 第二十八轮：修正type 0x56生产者并连接到事件分派

- 对Run `46403669651`的精确函数体复核后，修正上一轮producer归属：type `0x56`实际由`0x180159F50`在每侧/每球员tick更新循环中写入，不是`0x180107910`；`0x1849812D0`也未直接追加共享队列，不能列为producer。
- `0x180159F50`写入type56的0x14记录：`+0` type，`+4` dword事件/计数值，`+8` packed player identity bytes，`+0xA` short delta，`+0xC` branch/side，`+0xD` subtype，`+0xE` flags。
- `0x183B31640` case `0x56`根据`+0x0C/+0x0D/+0x0E`把subtype映射到事件子码：branch0的subtype1–7映射`0x14..0x1D`范围；branch1映射`0x19..0x1F`；branch2映射`0x14/0x1E`，最终调用`0x184585010`。
- 当前确认链：`0x180159960 → 0x180159F50(type56) → 0x183B31640(type/subtype dispatch) → 0x184585010(event record builder)`。子类型含义与正式事件/比分落点仍待确认。

## 2026-11-30 第二十九轮：位置/轨迹helper验证与位置写入扫描

- Run `46404216438`：25/25 exact `.pdata`/Ghidra；Artifact `15370348756`，SHA-256 `29c5a627e28172b734ba1c48c057eb7d336f29ce3ceb3ed18444f944688dc1cd`。
- 精确覆盖`0x1800321F0/0x184805260/0x184707AA0/0x1800CA460/0x180033320/0x184830710/0x184810D90/0x180151200`等轨迹辅助函数。`0x1800321F0`消费interface/path对象位置目标与tick，调用路径/轨迹helper；`0x180151200`计算插值/加权向量并传给interface对象`+0x80`路径子对象。
- 25个函数体没有发现直接写player current position `+0x140..+0x14C`或sample `+0x150..+0x15C`。因此当前只确认target/trajectory计算与path-state更新，未确认真实位置物化。
- Run `46404696410`正在进行：扫描current/sample vector写入，并与player marker `+0x1AE0/+0x1BB0/+0x20D0/+0x23C7/+0x2CF`交叉筛选，固定positive control `0x182AFB290`。

## 2026-11-30 第三十轮：事件record builder thunk与概率门控per-player事件数组

- Run `46405131724`：24/24 exact `.pdata`/Ghidra；Artifact `15371049470`，SHA-256 `ae0a17c1946b84168ef5791e97e1b8456751a7b631219e980a4b309d6031bfd5`。
- `0x184584E80`是5字节jmp thunk到`0x196F6E1A0`；`0x184585010`跳到`0x196F87D10`；`0x184C131C0`跳到`0x1977BD070`。这些目标当前没有exact `.pdata` entry，不能直接给语义；Run `46405518031`跟踪这些目标。
- `0x18610A990`精确函数`[0x18610A990,0x18610AB8B)`，507 bytes：读取`0x180015050`返回的float并与两个全局阈值、player/context gate比较，设置`param_4+0x6D90/+0x6D93` flags；随后扩展`param_4+0x540`的0xD0 stride数组，初始化记录、将事件码`param_5`写入record `+0xB4`，count `+0x548`递增。这是概率/阶段门控的per-player事件记录append，不是scoreboard write。
- `0x1800170A0`执行多个sorted lookup-table binary search，输入含`param_3+0x14/+0x18/+0x1C`浮点；`0x180080320`使用match phase/tick/player-side字段及`0x184BEA770`更新`context+0x15540`等状态。暂不把它们标为xG/正式进球函数。
- 下一步：追踪`0x18610A990` callers、`0x180015050`概率helper，以及per-player event array `+0x540/+0x548`消费者；同时解析事件builder thunk目的地址。

## 2026-11-30 第三十一轮：确认event vector append目标与双事件列表

- Run `46405801792`：27/27 exact `.pdata`/Ghidra；Artifact `15372715258`，SHA-256 `9e826be59aeac0ce6cc9c7860899d69c0b00c1cd4acb0625707b33cde1c02c18`。
- `0x184584E80 → 0x196F6E1A0`已确认是16-byte element stride的generic vector append；`0x184585010 → 0x196F87D10`是24-byte element stride的generic vector append。两者负责增长/复制/释放vector storage并追加记录，不是事件语义函数。
- `0x1845851D0`按阈值移除/压缩16-byte与24-byte event vectors。由此确认`0x183B31640`将typed queue记录转成两个event-list vectors，再由`0x184579960`读取并翻译为输出事件码。
- `0x1977BD070`为31-byte indirect jump-table helper，暂不赋予语义。详细见报告Section20。

## 2026-11-30 第三十二轮：剩余位置写候选排除，保留两个同base待查函数

- Run `46406336872`：17/17 exact `.pdata`/Ghidra；Artifact `15372500727`，SHA-256 `d284b6ae4a0c49d88fb992e9072e9d7932982af623227931d1e0e05aed971390`。
- `0x18004F0F0`是match-state/event producer，向共享queue追加type `0x39`，读取当前位置做几何/状态判断但不写当前位置或样本；`0x18007B6E0`将player current XY复制到`+0x1AB0` previous-position snapshot，并清理另一个auxiliary object，不是位置写回。
- `0x18004AB70`读取当前位置并追加队列类型`0x33/0x14/0x53`，其表面位置写入落在独立`param_7`对象；`0x184915090`使用当前位置与`+0x1BB0`做距离/历史状态比较，`+0x150/+0x158`为辅助指针数据。
- 因此本分支仍只有`0x182AFB290`确认把sample `+0x150..+0x15F`物化到current `+0x140..+0x14F`。sample源写入者未找到。Run `46406924018`追加`0x182FCF080/0x180188410`做同base exact-body复核。

## 2026-11-30 第三十三轮：球员事件数组多生产者确认

- Run `46407331896`：74/74 exact `.pdata`/Ghidra；Artifact `15372142676`，SHA-256 `9b19e56cd750ce131a33df17d4ba51c0db6e712b4eabe2eebd946b20e083d2f8`。
- `0x1800085B0` exact `[0x1800085B0,0x180009171)`：以`param_4+0x540`为vector data、`+0x548`为count、`+0x54C`为capacity，按`count*0xD0`追加记录；一个分支写入record `+0xB4 = 0x29`，其他分支复制完整0xD0记录。与`0x18610A990`共享同类事件数组结构。
- `0x184769EB0` exact `[0x184769EB0,0x18477435D)`：以`lVar17+0x540/+0x548/+0x54C`为vector header，追加`puVar45+0x160`的0xD0记录，同时更新`lVar17+0x470`选中记录。确认它是第三个事件记录producer。
- `0x18610A990`仍是概率/阶段门控producer；不得将整个数组所有记录归因于它。`0x184731980` offset-only命中存在不同base register，不能仅凭偏移交集认定它是该数组消费者。
- Run `46406878600`：19/19 exact `.pdata`/Ghidra；Artifact `15373580625`，SHA-256 `18c9aa743191ac22e694efde375a500f522582c3d4f98ad8db2ee8262dd41fde`。`0x182FCF080`是结构化输入/配置反序列化，`0x180188410`是大对象构造器；两者都不是player position/sample writer。
- 新workflow `fm27-shared-player-event-array-callers.yml` Run `46408684617` 正在进行：直接扫描`0x18610A990/0x1800085B0/0x180014220/0x180015050`及数组辅助函数的callers，随后精确反编译调用者与候选读写者。

## 2026-11-30 第三十四轮：找到共享事件数组评分与最佳候选选择器

- Run `46409294922`：21/21 exact `.pdata`/Ghidra；Artifact `15373713049`，SHA-256 `63a19a14929ca41bfeeb9cfaa1fc3d5a6acaf533cb7eb76095696ee06ccdcee6`。
- `0x18474D290` exact `[0x18474D290,0x18474DC44)`，2,484 bytes。遍历`param_5+0x540`数组，按`+0x548`数量和`0xD0`步长读取；事件码`record+0xB4`决定分类，读取标志`+0x78`、质量/类型`+0xB9/+0xBA`，并更新候选分值`+0x9C`。
- 分值由多个评分helper及位置/比赛阶段条件生成；函数比较候选分值、按flag和质量字段处理平局，返回最佳record索引或`0xFFFFFFFF`。这是已确认的event-array evaluator/selector，不是正式射门/进球/比分写入。
- 新Run `46409844880`增加`0x18474D290` direct rel32 callers扫描，并反编译调用者及评分helper，追踪返回索引的下一跳。

## 2026-11-30 第三十五轮：选择器输入与输出复制源的同指针关系闭合

- Run `46411715753`：25/25 exact `.pdata`/Ghidra；Artifact `15375190999`，SHA-256 `9107f1a93fe04cb7f4e700b238d8ea2d35b1be42fc237b95016f460f047472a6`。
- `0x18474DE70`在`0x18474EE5E`调用`0x18474D290`前，将`R13`放入第五个栈参数，`0`放入第六参数，`R14`放入第七参数。返回有效索引后，使用同一`R13+0x540 + index*0xD0`复制完整record到输出指针。确认selector array owner与copy source是同一指针。
- 纠偏：`0x184731980`的4个已知直接调用点均将`0x18474DE70`的第八参数置零，因此这些调用不会进入其selector/copy分支。不能将其直接标为selector分支的触发者。
- Ghidra data refs：`0x184731980`槽位候选`0x1982E289C`；`0x18474D290`候选`0x1982E2914`；`0x18474DE70`候选`0x1982E2920`；`0x18610A990`候选`0x19830D370`。Run `46412280686`正在追踪这些数据槽与附近函数指针/注册表结构。


### `.pdata`数据引用纠偏
- Run `46412280686` Artifact `15374667615` 的字节dump确认`0x1982E289C/0x1982E2914/0x1982E2920/0x19830D370`均属于PE `.pdata` runtime-function表，12字节结构为Begin RVA / End RVA / UnwindInfo RVA，不是函数指针表。此前把它们列为注册表槽位的假设已撤销。
- 新Run `46413125911`调用仓库现有`scan_native_function_pointer_refs.py`，在非`.pdata`数据区查找目标函数的absolute VA/RVA、slot-relative指针以及RIP-relative indirect call/jump，避免把unwind metadata当成调用链。
## 2026-11-30 第十九轮：项目章程复核与 caller seed 缺口修复

- 重新读取项目章程、唯一研发上下文、状态、路线图、证据标准和实验标准。当前具名主线为 IP Attack Duty `0x5F` vs Support Duty `0x5E`；共享事件数组 selector 只允许做一次有限边界核验，因为它尚未绑定具名战术参数。
- Run `46414344437` / Artifact `15374524878` 虽然成功，但 `seeds.txt` 没有 `0x18007D3B0`。`native-function-dispatch-refs.tsv` 已确认其在 `0x18007D81C` 调用 `0x18474DE70`，但 caller body 未进入 Ghidra exact-body 批次；arg8 未知，不能给出 selector 是否启用的结论。
- 修复 workflow `.github/workflows/fm27-shared-player-event-array-callers.yml`：将 pointer scan TSV 中 `0x18474DE70/0x18474D290` 的 `function_va` owner 纳入 exact `.pdata`/Ghidra seeds。Commit `9de41f14fa12fd2ec9810b98d86b166d45c5c2de`。
- Run `46415605234` 已触发，当前 scan step 运行中，无 artifact。后续检查必须确认 `0x18007D3B0` 出现在 seeds、exact ranges 和 bounded decompilation；然后读取 `0x18007D81C` outgoing stack arg8。
- 同步修订 `AI_CONTEXT.md`（旧 PI31 接续状态标为历史）、`PROJECT_STATUS.md`、`PROJECT_ROADMAP.md` 和 `CHAT_HANDOFF.md`，使唯一上下文与最新保存点一致。
- 本轮没有新增引擎行为结论；没有修改 FMF/fm-ta；没有安排单变量比赛测试。下一项参数研发回到 Attack Duty/Support Duty 已验证的0xD0记录和中央分派器后续动作消费者。

## 2026-11-30 第二十轮：selector caller workflow 转义错误修复

- 检查 Run 46415605234 / Artifact 15376124700（SHA-256 23e44ab006dc489bc390e9156f4f3abb104c8a367bbcf6cea6f7e0cdd988cb46）：job 在 exact .pdata 前失败，根因是 csv.DictReader 的 delimiter 传入两个字符 \\t，导致 Python TypeError。
- 发现同一 heredoc 中 raw.find(b"\\xE8") 也存在转义错误，搜索不到 CALL opcode；尽管 Capstone TSV 有 0x18007D81C → 0x18474DE70 和 owner 0x18007D3B0，direct-call-xrefs.txt 为空。
- commit 4b14f11c92b44d75024223117bae180c0411586f 修复 opcode 搜索、TSV delimiter 和换行分隔。
- commit 52cbcd2da37e89db049961220ceab58c543ca4bb 加入硬断言：已知 caller 0x18007D3B0 必须进入 exact seeds，否则停止，不允许生成缺失 caller 的伪完整结果。
- 新 push 自动触发复跑；run ID/结果待核验。arg8 仍未知，未形成 selector 启用结论。
- 本轮没有新增引擎行为证据；仍以 Attack Duty 0x5F vs Support Duty 0x5E 为具名主线。selector 只允许有限收尾，之后返回 action-specific 消费者。无 FMF/fm-ta 修改、无单变量测试、无赛果结论。

## 2026-11-30 第二十一轮：Attack Duty → action-code 0x58 专用消费者

- 复用既有 artifacts：Run 46382496390 Artifact 15358074992（22/22 exact bodies）；Run 46383613801 Artifact 15358914742（28/28）；Run 46396163794 Artifact 15366261361（9/9）；Run 46397833519 Artifact 15368157308（32/32）；Run 46386731315 Artifact 15361127353（24/24）。没有重复宽扫描。
- 0x18485B2B0 的精确函数体初始化输出记录 +0xB4/+0xB5=0x58/0x58。其 param_5[6]=0x0E/0x0F 空间分支可调用 0x1800AFA30，后者调用 0x1848B68D0；该 helper 已确认区分 IP AttackDuty 0x5F 与 SupportDuty 0x5E 的候选缩放路径。
- 0x184856010/0x18485A2A0 继续处理同一 0xD0 记录；0x1842D7AC0 将同一指针传给 0x1800A32E0。dispatcher case 0x58 调用 0x184996400 作 predicate，若拒绝则把 +0xB4 设为 0x01，若接受则更新 +0x70 flags。0x184996400 不写 live XY/比分。
- per-player slot 的同一记录通过 0x18484D000 进入 0x1847E44C0；其 case 0x58 执行轨迹/方向/距离/时间计算，并在条件路径调用 0x184707560 或 0x1801B66D0。两者是下一项待精确验证的 action-specific consumers。
- 新报告 FM27_27.1.1_AttackDutyActionCode58ConsumerTrace_20261130.md 记录全部 exact ranges、artifacts、已确认/未知边界。
- Run 46416862252 已触发并处于 in_progress，新增 0x184707560 / 0x1801B66D0 及其直接 caller exact seeds；验收其写入和后续调用。Run 46416295816 的 selector caller 修复复跑也仍在运行，但只做有限收尾。
- 没有正式事件、进球/失球、比分或胜负结论；没有 FMF/fm-ta 修改；没有单变量比赛测试。

## 2026-11-30 第二十二轮：selector caller exact-body 收尾并关闭分支

- Run 46416295816 Artifact 15376652692，SHA-256 32548dc8514f80d2408371a193eab136fd46e6178564c58cb7736a83adbf3c03；28/28 exact .pdata，28/28 Ghidra decompilations，无失败或 body mismatch。
- 修复后的脚本成功将 0x18007D3B0 纳入 seeds；exact range [0x18007D3B0,0x18007D8EB)，1339 bytes。callsite 0x18007D81C → 0x18474DE70 的 arg8=RBP；调用后 caller 读取 RBP+0x78/+0x9C。wrapper param_8 非零时调用 0x18474D290 并复制 0xD0 记录。
- 已回答 arg8 问题，但没有 0x18007D3B0/0x184731980 到具名 Attack Duty 0x5F 记录链的直接调用或同记录指针连续性。按项目章程关闭该 selector 分支；不再继续通用候选数组/队列。
- closure report: FM27_27.1.1_SharedEventArraySelectorCaller_Closure_20261130.md。delimiter / CALL opcode / exact seed guard 修复获得 28/28 端到端验证。
- 活动主线转回 Attack Duty action-code 0x58 下游；Run 46416862252 正在精确反编译 0x184707560 / 0x1801B66D0 及直接 caller。

## 2026-11-30 第二十三轮：action-code 0x58 第一批 leaf handler 结果

- Run 46416862252 Artifact 15377282094，SHA-256 a1d443c20a3396b46f284962ffa008feb36c319cbfc0c3915b4b325f11a0478b；26/26 exact .pdata、26/26 Ghidra，无失败。
- 0x184707560 range [0x184707560,0x184707685)，293 bytes：共享上下文对象 refcount + 元数据准备，调用 0x184707690；本体未写 live XY/正式事件。
- 0x1801B66D0 range [0x1801B66D0,0x1801B6774)，164 bytes：调用 0x184805260 构造本地描述符，再调用 0x1800CA460；本体未写 live XY/正式事件/比分。
- direct-callgraph 记录 0x1847E44C0 调用这两个函数的五个 callsites，但本次 exact seeds 未包含 0x1847E44C0，根因是 parser 把 tab 分隔符写成字面 \\t。
- commit b76168e13ff66012fe6c09b4e389ef6d76ef2934 修复为 chr(9)，添加 0x1847E44C0 exact-seed guard，并增加 0x184707690、0x184805260、0x1800CA460 seeds。Run 46417727722 进行复跑。
- 下一步验收三个 leaf helper；若只处理 descriptor/trajectory/history，则按章程关闭 action-code 0x58 子分支。

## 2026-11-30 第二十四轮：action-code 0x58 workflow guard 修正

- 发现 b76168e13ff66012fe6c09b4e389ef6d76ef2934 的 guard 引用了未定义变量 selected；commit bb639f5c32c2a5c6086b831daa230609faac4a28 改为检查 normalized seeds。
- Run 46417727722 被新 push 替代；当前 Run 46417922845 pending。验收必须确认 0x1847E44C0 进入 seeds，并对三个 leaf callees 完成 exact .pdata/Ghidra。

## 2026-11-30 第二十五轮：action-code 0x58 精确验收与位置消费者转向

- Run 46417922845 Artifact 15376549182，SHA-256 8e5490316868cb558b601579db605cad900e4cb65f5e363343553d74de5ec477；73/73 exact .pdata，0 unresolved；确认修复后的 parser/guard 可将 0x1847E44C0 纳入 seeds。
- 0x1847E44C0 exact range [0x1847E44C0,0x1847F1E6C)，55,724 bytes。case 0x58 普通路径调用 0x1847F33C0 [0x1847F33C0,0x1847F5271)，7,857 bytes，写动作/移动 descriptor param_1+0x100..+0x118 和状态标记，不写 live current-position +0x140。
- case 0x58 条件 boundary path 调用 0x1801B66D0 → 0x184805260 / 0x1800CA460；条件 history path调用 0x184707560 → 0x184707690 → 0x1800DD710 / 0x184707AA0。它们是描述符/轨迹/历史安排，不是已证明的最终动作提交。
- 不再扩大通用历史 helper。当前 Run 46419257528 目标 0x18484D000 → 0x18002D530，进一步检查 0x18002D0F0 和 vtable +0x48 target 0x186773EF0，以及是否存在 Attack Duty 同记录桥接。

## 2026-11-30 第二十六轮：位置命令消费者与 action-result gate 取证

- Run 46419257528 Artifact 15377069449，SHA-256 308faca59f3daf52a0d9bd2f55f781d221f1d17ba9030e047ec9d75cf5406d40；75/75 exact .pdata，0 unresolved。
- 0x18484D000 [0x18484D000,0x18484D316) 的 param_6 同时传入 0x18002D530 与 0x1847E44C0，形成局部同指针连续性；上游 caller 仍未知。
- 0x18002D530 [0x18002D530,0x18002D75A) 调用 0x18002D0F0 [0x18002D0F0,0x18002D52E)。0x18002D0F0 根据比赛阶段/时间与 flags 调用 0x180036E30 获取 signed result，条件通过后调用 0x1801A2710。
- 0x186773EF0 [0x186773EF0,0x186774230) 接收当前坐标指针但只复制到接口对象 +0x230..+0x23C，记录 action metadata/time，并更新 match counters；未写传入的 player XY。
- 下一步 Run 46419917873 精确检查 0x180036E30 / 0x1801A2710，并寻找 0x18484D000 的 direct caller，以确认是否能连接 Attack Duty 0x5F 的具名记录。



## 2026-11-30 第二十七轮：action-result 候选选择与上游 record caller

- Run 46419917873 Artifact 15377889939，SHA-256 874846f32b24ed823293248e27ebe991da2b2ad35e60c05859a23080789edc3d；77/77 exact .pdata，0 unresolved，Ghidra 全部成功。
- `0x180036E30` [0x180036E30, 0x1800395F0)，10,176 bytes：候选遍历、条件过滤、PRNG 参与的候选选择/结果返回；不是已证实的正式比赛事件或比分 writer。
- `0x1801A2710` [0x1801A2710, 0x1801A33CC)，3,260 bytes：根据 match/time/type 字段计算上下文分类并写入状态字段，调用记录/输出 helpers；无进球/比分提交证据。
- `0x18484D000` direct callers：`0x180051820`、`0x1842D3910`、`0x1847F5280`、`0x18481A6A0`。上游参数是否来自 Attack Duty 0x5F producer 尚未确认。
- Run 46422466710 已启动，精确 seeds 加入四个 caller 与三个 0x1801A2710 downstream helpers；完成后检查同一 record 指针和生产者来源。若无具名记录桥接，关闭此消费者支线并回到 0x1848B68D0 duty-sensitive direct path。


## 2026-11-30 — 精确种子范围校验修正

- Run 46422466710 的 callgraph 阶段成功，但 exact `.pdata` 阶段按规范拒绝了一个非函数入口 seed：`0x184C34AC0`（84 个请求中 83 个 exact entry，1 个 unresolved）。这不是引擎证据结论，而是种子地址粒度错误；不得通过猜测向前回溯函数边界来伪造 exact range。
- 已从 fixed/required seeds 移除该非入口地址，保留真实 exact seeds `0x1801A33D0`、`0x1842D2830` 及四个 `0x18484D000` direct callers。修正 commit `2ae12e01f23c30b1a332aa94616db72afd7b1b14`。
- 当前唯一活动复跑 Run 46422886964；要求所有 seeds 100% exact `.pdata` 后才进入 Ghidra。失败 Run 46422466710 不作为反编译验收结果。


## 2026-11-30 第二十八轮：action dispatcher consumer branch closure

- Run 46422886964 / Artifact 15379663341；83/83 exact .pdata 与 bounded Ghidra body，0 unresolved；Artifact SHA-256 fcac45d426a760a56c2b8b9fb359ee015f75055b39e39be41234b215648f2f18。
- 0x18484D000 的四个 direct callers（0x180051820、0x1842D3910、0x1847F5280、0x18481A6A0）均将 per-player +0x1BB0 的 0xD0 record 复制到局部记录后传入；该局部 param_6 在 0x18484D000 内部传给 0x18002D530 / 0x1847E44C0 / 条件路径 0x18002DA40。
- 未证明该局部记录与 Attack Duty 0x5F 的 0x184856010 → 0x18485B2B0 → 0x18485A2A0 caller-owned behavior record 同指针；关闭该通用消费者分支。
- 下一目标回到 duty-sensitive action-code 0x58：只扫描 0x1847F33C0 写入的同一 per-player object +0x100..+0x118 七个 descriptor fields 的 non-stack READ consumers，按同一 base register 多字段读取筛选，exact .pdata/Ghidra 验收。报告：FM27_27.1.1_ActionDispatcherBranchConsumerBoundary_Run46422886964_20261130.md。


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


## 2026-11-30 — Run 46429159631 完成；转向 OOP Duty compact consumer

- Run 46429159631 success；Artifact 15382608973，SHA-256 6bb9ca5f22a55b8e753707d19e9af2a836ac17c48e7aed9f7995f834d4c9b1cb；native package SHA-256 99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6。
- 47/47 exact .pdata，0 unresolved，47 个 Ghidra exact bounded bodies 成功。偏移候选语义抽查未证明与 action-code 0x58 的 per-player descriptor 为同一对象；关闭全模块 descriptor-reader 搜索，不推断不存在其他消费者。
- 新增 .github/workflows/fm27-oop-duty-compact-consumers.yml，commit ce3224eac3017a53d1eed37ebf43b4c95b567b34。目标字段 MATCH_PLAYER+0x22E4，筛选同一非栈基址读取 OOP duty 与另一个 role/duty compact 字段的函数，后续 exact .pdata + Ghidra。
- 当前研究方向保持：具名 IP/OOP 战术输入如何改变球员真实比赛决策、动作与比赛结果；本批不修改 FMF/fm-ta，不作表现结论。


## 2026-11-30 — OOP compact ID boundary and raw OOP bitfield trace

- Run 46432101648 success；Artifact 15386190479，SHA-256 5c049bfc051bbe296b03933f6cb450e9e468f898ce7d8af146fe3f578bfd065f；3/3 exact .pdata，0 unresolved。
- MATCH_PLAYER+0x22E4 只有一个直接 reader 0x182B05590；该函数将四个 compact IDs 和 raw phase records 从源 MATCH_PLAYER 复制到目标 MATCH_PLAYER。直接 compact-field 行为消费者支线关闭。
- 新 workflow .github/workflows/fm27-oop-duty-raw-bitfield-consumers.yml，commit 5580f7e2216d01e18a55c64a14301ac37bb97943，Run 46432999761；目标 MATCH_PLAYER+0x13D8 OOP 原始 role-duty qword 与 mask 0x406E00000。


## 2026-11-30 — Raw OOP bitfield batch complete; trace numeric consumer

- Run 46432999761 success；10/10 exact .pdata，10 Ghidra bodies；Artifact 15387110512，SHA-256 efcbfc317420f057dc425bad3f09cbba428d05187f15af3fdc3193ec3309c812。
- 0x1844D99F0 is the strongest candidate: reads param_2+0x13D8 and adds it to a numeric accumulator when param_2+0x1350 selector/type is 2. Return semantics unknown.
- New caller trace workflow .github/workflows/fm27-oop-duty-scoring-consumer-callers.yml; Run 46433744228 currently in progress.


## 2026-11-30 — Compression false positive closed; OOP mirror branch

- Run 46433744228 exact 4/4 bodies showed 0x1844D99F0/0x1844D9870/0x1844837F0 are byte histogram and recursive buffer-partition cost logic. +0x13D8 belongs to a different context layout; close as unrelated.
- New workflow .github/workflows/fm27-oop-duty-mirror-consumers.yml, Run 46434660266, traces MATCH_PLAYER+0x1390 mask/qword readers and verified writer/cloner anchors.


## 2026-11-30 — OOP duty bits proven in position-target calculation

- Run 46434660266 exact 7/7; 0x1848CF7A0 tests +0x1392 bit 23 (OPAttackDuty) and bit 21 (OPDefendDuty), then writes four floats to param_2[0..3].
- This is a named OOP duty → player-specific position-target calculation link. Live movement commit remains pending.
- Caller/output workflow .github/workflows/fm27-oop-duty-movement-target-callers.yml, Run 46435565481.


## 2026-11-30 — Duty target vector propagated through parent planner

- Run 46435565481 exact 2/2; 0x1848B68D0 calls 0x1848CF7A0, consumes its coordinate vector, applies further constraints, writes a final 16-byte vector to caller-provided param_2 and returns it.
- Run 46436526520 traces 0x1848B68D0 upstream callers and output recipient.


## 2026-11-30 — OOP duty position-target upstream trace checkpoint (卡顿保存点)

- Run [46436526520](https://github.com/eslaulau/FM27-Exporter/actions/runs/46436526520) completed successfully. Artifact 15388010401, `FM27-OOP-Duty-Position-Target-Upstream`, ZIP SHA-256 `8c2a4998c44bc9e1974655c420e2f8a3fbf99288f9603e63517f6a43ac72e826`. Native image base `0x180000000`; 26/26 requested seeds resolved to exact `.pdata` ranges, unresolved 0; 26 bounded Ghidra bodies emitted.
- Confirmed chain so far: MATCH_PLAYER OOP duty mirror `+0x1392` bits 23 (OPAttackDuty) and 21 (OPDefendDuty) are tested in `0x1848CF7A0`; it calculates four floats. Its parent `0x1848B68D0` consumes that vector, applies further player/team/boundary constraints, and returns a final 16-byte vector through caller-provided `param_2`.
- Upstream direct-call graph contains 24 direct callers of `0x1848B68D0` (plus one external/indirect-looking entry `0x191F3CC60`). Strongest concrete recipient candidate is `0x180080FF0`: its bounded body calls `0x1848B68D0(lVar19, &fStack_c8, ...)`, computes Euclidean distance from the resulting `fStack_c8/fStack_c4` vector to the current position at `lVar20+0x12D40`, and feeds that distance into subsequent integer candidate scoring/selection branches. This is evidence that the duty-dependent target vector participates in a position/candidate evaluation path; it is NOT yet proof of a live movement command or a committed player position.
- Current proof boundary: OOP Attack/Defend duty → player-specific target-vector calculation → parent planner output → candidate distance/scoring consumer. Still unproven: selected candidate commit into live movement/steering state, actual on-pitch movement, and any formal match event/score consequence. OOP Support Duty bit 22 has not been established in the traced target function; do not infer symmetry.
- Next exact task: trace `0x180080FF0` from the callsite and output vector through winner selection to the first concrete write/dispatch into the same MATCH_PLAYER's live movement/steering state. Track the same `lVar19` player identity and `lVar20` context; distinguish candidate score, temporary vector, queue/telemetry, and actual movement state. Only after a live action is proven should the trace proceed to formal event and scoreboard writers.
- Do not resume broad offset scans, generic event systems, or the closed action-code `0x58` descriptor-reader branch. Do not modify FMF or `fm-ta`; no tactical-performance conclusion is authorized yet.



## 2026-11-30 — OOP Duty live-position writeback and action pipeline milestone

- Integrated report: [OOP Duty to Live Position and Action Pipeline](FM27_27.1.1_OOPDutyToLivePositionAndActionPipeline_20261130.md), 
- Exact chain confirmed: `MATCH_PLAYER+0x1392` OOP Attack bit23 / OOP Defend bit21 → `0x1848CF7A0` → `0x1848B68D0` → `0x180080FF0` candidate scoring/selection → `MATCH_CONTEXT+0x12D58` → `0x1800552E0` → `0x1847F2120` target vector → `0x184707AA0` / `0x184709800` sample update → `0x1847CD7D0` reads same player's sample and writes live `+0x140..+0x14C` position.
- Object identity bridge: `0x1800F8050` appends each MATCH_PLAYER pointer to global list `+0x14EE0`; `0x1847CD7D0` iterates that list. The selected pointer is the same MATCH_PLAYER object whose `+0x80/+0x170` sample is updated and then materialized to live position.
- Selector mode: exact table VA `0x184F9FA10`; all five `0x1848B68D0` callsites in `0x180080FF0` are in mode 2/3 branch. Among `0x1800684E0` callers, `0x1800678B0` can produce 2/3 through a distance-threshold branch; `0x18014FD10` produces 8–16 and is excluded; explicit 1/7/16 callers are excluded.
- Post-writeback action boundary: `0x1847C58C0` calls `0x1847CD7D0` before `0x1847D6F60`; `0x18483A490` builds 0xD0 candidate records and passes the same record pointer to `0x184856010` then `0x1800A32E0`. Exact callsite disassembly confirms record pointer as generator arg7 and dispatcher arg4; dispatcher reads `+0xB4`.
- `0x184848CB0` remains unresolved because it has no exact `.pdata` range; no guessed boundary or body. This does not block the independently confirmed 2/3 mode branch.
- Current boundary: live position writeback and action-record dispatch are proven; formal event/goal/scoreboard causality is not. Next task: identify `record+0xB4` action codes on this exact path and follow only those branches to formal event/result writers. No FMF or `fm-ta` edits.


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
