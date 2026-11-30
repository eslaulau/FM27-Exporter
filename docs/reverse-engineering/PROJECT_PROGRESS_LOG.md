# FM27 原生引擎逆向项目进度日志

> 本文件是项目的持续进度台账。每轮推进均在本文件追加日期条目，并同步更新相关分析报告/脚本；不得只在对话里报告进展。
>
> 当前基线：FM27 27.1.1+2511875；目标模块 fm_Data/Plugins/x86_64/game_plugin.dll；所有函数地址均为该 DLL 的 RVA，ImageBase 为 0x180000000。

## 项目目标与推进标准

本项目不是先猜战术，也不是用现实足球理论解释引擎。目标是从 FM27 原生比赛引擎中确认：

1. 战术输入（阵型、位置、角色、职责、个人指令、团队指令）被读取/映射的位置；
2. 原生结构体中的输入字段、派生字段及状态门控；
3. 这些值如何进入候选行为、方向/位置计算、传球/射门选择；
4. 计算结果如何影响事件质量、射门结果与比赛结果；
5. 形成可复核的“战术设置 → 引擎内部数值 → 球员行为/决策 → 比赛结果”因果链后，再反向设计四后卫战术。

**证据规则：**直接内存读写、函数调用、数值计算和数据结构是已确认事实；UI 语义、角色/职责映射、最终行为效果和胜率影响，在得到映射或实测前一律标注为未确认。不得把偏移名称或函数名称当作充分证据。

---

## 2026-11-28：Run #7 完成，方向分布参数上游初始化链开始收敛

### 工作流与产物

- GitHub Actions：[Run #7 — Trace MATCH_PLAYER direction distribution field producers](https://github.com/eslaulau/FM27-Exporter/actions/runs/46124508570)
- Run ID：46124508570；Run number：7；状态：completed / success
- 触发 Commit：ffd0c7bdf55fd200df78172a4d93385ab3e56511
- Artifact：FM27-Native-Hotspots，ID 15255297010
- Artifact SHA-256：7596b26c66518b15e207b9403bce18d159e0733898d82a47fd4312199bb821ef
- Artifact 大小：1,261,823 bytes
- Ghidra：12.2；本轮脚本从 PE Exception Directory / .pdata 修正原生函数边界，保持前几轮验证过的函数体和 CALL xref 提取方式。
- 结果文件：native-hotspot-summary.txt、native-hotspot-decompilations.txt、native-hotspot-xrefs.txt、direction-generator-fields/match-player-field-xrefs.json。

Run #7 的扫描统计：
- PE runtime function ranges：144,876
- candidate functions：1,686
- scanned functions：1,679
- scanned code：14,275,767 bytes
- field references：11,722
- unique consumer functions：1,106

### 新增确认：方向分布参数上游写入者已有可反编译函数体

Run #7 已成功恢复并反编译以下重要函数：
- 0x48334D0：MATCH_PLAYER 方向分布概率门控字段写入者，函数体 10,271 bytes；
- 0x46E4740：方向分布中心/边界参数更新者，函数体 906 bytes；
- 0x47E44C0：方向分布第二阶段门控字段写入者，函数体 6,058 bytes；
- 0x3BDB0：方向分布次级概率字段写入者，函数体 2,393 bytes；
- 0x3C720：方向分布基础字段初始化器，函数体 3,093 bytes；
- 0xF8050：球员/移动上下文的次级参数写入者，函数体 9,435 bytes；
- 0x452FF10：方向分布字段批量初始化器，函数体 24,143 bytes；
- 0x4969440：派生字段范围写入者，函数体 9,921 bytes；
- 0x3798830：派生字段系数写入者，函数体 665 bytes。

### 新增确认：0x3C720 是多字段基础初始化器，但 UI 语义尚未解码

0x3C720 不是单一参数的搬运函数。它多次调用 0x4704100，以不同的数值 ID 和 flag 组合读取参数，然后写入多个方向分布基础字段。例如：

| accessor ID | 输出字段 | accessor flags |
|---:|---:|---:|
| 0x20 | MATCH_PLAYER+0x22B0 | 0x200500 |
| 0x21 | MATCH_PLAYER+0x228C | 0x8200500 |
| 0x14 | MATCH_PLAYER+0x2208 | 0x8200500 |
| 0x23 | MATCH_PLAYER+0x21A0 | 0x8200500 |
| 0x18 | MATCH_PLAYER+0x2184 | 0x200500 |
| 0x36 | MATCH_PLAYER+0x2228 | 0x200400 |
| 0x33 | MATCH_PLAYER+0x2188 | 0x200002 |
| 0x3D | MATCH_PLAYER+0x2C5 | 0x200100 |
| 0x39 | MATCH_PLAYER+0x2C7 | 0x200100 |
| 0x35 | MATCH_PLAYER+0x2C6 | 0x200100 |
| 0x31 | MATCH_PLAYER+0x2C8 | 0x200100 |
| 0x2C | MATCH_PLAYER+0x2170 | 根据分支为 0x201000 或 0x200000 |
| 0x38 | MATCH_PLAYER+0x2280 | 0x8008000 |
| 0x15 | MATCH_PLAYER+0x21F4 | 0x200100 |

后续还会写入 +0x2238、+0x227C、+0x2174、+0x21C0、+0x2298、+0x218C、+0x221C、+0x226C、+0x223C、+0x2278、+0x217C、+0x21BC 等字段。函数还根据比赛上下文、+0x21F8、球员状态以及球队扩展标志调整部分数值。

**严格结论：**0x3C720 证明这些方向分布字段由一个多参数访问器按 ID/flags 取得基础值，再经上下文修正写入；但仅凭 ID 数值和 flag 不能把它们命名为“压迫”“站位”“传球风险”或某个 PI。必须先解码 0x4704100 的查值规则，再与托管枚举/战术输入表对齐。

### 新增确认：0x48334D0 是上下文与概率状态混合的复杂写入器

0x48334D0（10,271 bytes）：
- 从 MATCH_PLAYER 周边上下文对象读取多个基线参数（包括 +0x2198、+0x21B0、+0x21B4、+0x219C、+0x2284、+0x2288、+0x22B4 等）；
- 调用 0x4704100，参数 ID 为 0x42、flags 为 0x8000000；
- 按阶段/侧向/球队及球员状态、概率阈值、比例缩放和若干条件分支，多次更新 MATCH_PLAYER+0x21F8；
- 在特定分支中消费与 0x45AC0 相同家族的 seeded PRNG 状态。

因此 +0x21F8 确实是条件驱动的概率门控字段，不是简单的静态属性映射；但它的基础来源、各分支的足球语义和对具体角色的影响尚未建立。

### 新增确认：0x46E4740 更像跨槽位的分布参数调节器

0x46E4740 遍历球队的 slot-record 指针数组，并根据输入的 bit flags 改动对应记录内的若干字段，例如：
- +0x2C4、+0x123B、+0x2180
- +0x22A0、+0x228C
- +0x222C、+0x22B8

它会按位标志对参数做增减并限制在边界内。这是一个有状态的参数调节路径，不应直接等同于某个具体战术指令。需要继续追踪调用者提供的 bitset、更新数组如何生成，以及这些更新何时作用于球员槽位。

### 当前保留的行为链

~~~text
角色/职责/个人指令/团队战术（上游 UI 映射仍待解码）
                  ↓
0x4704100：按 ID + flags 读取匹配参数（本轮定位，待反编译）
                  ↓
0x3C720 / 0x48334D0 / 0x46E4740 / 0x47E44C0 / 0x3BDB0
                  ↓
MATCH_PLAYER +0x2170 / +0x21F0 / +0x21F8 / +0x228C / +0x22A0 / +0x22B0
                  ↓
0x45AC0：消费 seeded PRNG，生成 +0x1E40 / +0x1E54 等派生参数
                  ↓
0x496F840：360 方向环的候选方向采样与角度惩罚
                  ↓
0x492D060：最近对手位置/朝向参与的空间投影
                  ↓
0x494F820：历史时间样本、插值、距离和角度容差验证
                  ↓
候选行为/位置选择（还需连到真正的最终位置提交点）
~~~

### 射门/xG 线索的边界维持不变

0x4C01760、0x4D1F0、0x164680、0x166400、0x1691C0 仍只证明 XG/射门事件分类、几何标记、球员关联、统计更新和事件登记；**尚未发现最终 xG 概率公式，也未证明 XG_SHOT_DATA 的实际数值 payload 是在这些函数中写入。**继续将 xG 概率公式和事件/UI 记账逻辑严格区分。

### 下一轮执行项（Run #8）

优先级按“是否能解码战术输入的来源”排序：

1. 新增反编译 0x4704100：确定 accessor 如何根据 ID/flags 取得值，是否映射到角色、职责、PI、TI 或球员/比赛状态。
2. 反编译 0x4815250、0x4822D50：它们是方向参数初始化路径的同层 helper；确认它们是数值转换、状态读取还是上下文检查。
3. 追踪 0x3C720 的调用者和参数对象来源，并将 accessor ID 与托管枚举、导出配置/战术结构对应。
4. 追踪 0x46E4740 的 bitset 生产者，确认这些增减操作由什么比赛状态触发。
5. 在获得 UI/托管侧映射后，制作小范围对照表：每个 UI 设置改变时，哪些 native ID/offset 发生变化；避免只依赖静态代码猜测。
6. 只有完成输入映射，才继续将候选行为与最终球员坐标/动作提交点连接，继而研究传球、射门质量与赛果。

Run #8 不重复全量 IL2CPP/字段扫描；复用当前 .pdata 范围、字段 scanner 与热点 Ghidra 快速工作流。


### 本轮补充：Run #7 原生参数路径细化

已将 Run #7 的函数级细节同步追加到主分析报告第 10 节：
- 报告：[Run #56 / CandidateMovementMechanics（已追加 Run #7）](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_Run_46115767659_CandidateMovementMechanics_20261128.md)
- 报告更新 Commit：`6663af86f89e046d099b4559bd4e6142f93b5e26`
- 新增内容：`0x3C720` 的 accessor ID/flags → MATCH_PLAYER 字段表；`0x48334D0` 对 `+0x21F8` 的状态依赖更新；`0x46E4740` 的 11 槽位位掩码参数调节；`0x47E44C0` 与 `0x481A6A0` 的 Shot Zone 直接调用关系。

**防止误归因的关键修订：**`0x47E44C0` 的直接 caller 是 Advanced Shot Zone 主处理函数 `0x481A6A0`，所以不得把它简单标成通用跑位/战术参数加载器。后续必须区分一般球员参数初始化与 Shot Zone 专用空间处理。

### Run #8 状态（本轮提交后）

- Workflow：[Run #8](https://github.com/eslaulau/FM27-Exporter/actions/runs/46126771752)
- Commit：`c6afa51c23f3a73ee007ea3c8d06ee8c79d446cb`
- 最近一次查询仍显示 `in_progress`，卡在热点 Ghidra 反编译步骤；字段扫描、Java 21 和 Ghidra 下载均已成功，Artifact 尚未生成。
- 目前不将它写成成功或失败。完成后必须读取 Artifact 的实际反编译和 xref，再记录结果。


### 再核对发现：MATCH_PLAYER 初始化入口与概率量修正

主分析报告第 10.6–10.7 节再次补充了 Run #7 的两条关键路径：
- `0xF8050`：在一个函数中注册球员比赛对象到 team 集合、绑定两套槽位记录、写入 side/OOP slot，并用 seeded PRNG 初始化多组字段。当前把它列为 **MATCH_PLAYER 实例初始化候选入口**；尚未把它定性成已证实的 C++ constructor，等待调用者/调用约定确认。
- `0x3BDB0`：先将 `+0x2230` 复制到 `+0x21F0`，再按比赛阶段、两队时间/状态和多个内部参数进行调整、缩放及 0–100 钳制；直接 caller 为 `0x185090`。这是一段上下文修正，不是已确认的 PI/TI 数值直通映射。
- 详细报告更新 Commit：`778ce5b4ed50c48b643fe7d74750395dc2c9eb3f`。

下一阶段要把创建时的初始化（`0xF8050`）与初始化之后的参数刷新（`0x3C720/0x3BDB0/0x48334D0`）分开追踪。Run #8 已将 `0x4815250` 等 helper 加入反编译目标，用于验证这条链。


## 2026-11-28：Run #8 完成，转向追踪参数源数据（Run #12 进行中）

### Run #8 已确认成功

- Workflow：[Run #8](https://github.com/eslaulau/FM27-Exporter/actions/runs/46126771752)，Run ID `46126771752`，success
- Commit：`c6afa51c23f3a73ee007ea3c8d06ee8c79d446cb`
- Artifact：`15256007922`，1,282,754 bytes
- SHA-256：`7440afdec86a144395120bc1a212c0b8302815fb339a820a22595ae6f3b1cb6b`
- 输出目录：`native-hotspot-summary.txt`、`native-hotspot-decompilations.txt`、`native-hotspot-xrefs.txt`、`direction-generator-fields/`
- 本轮函数体：`0x4704100` 2,354 bytes；`0x4815250` 1,422 bytes；`0x4822D50` 2,185 bytes；`0x4984DD0` 132 bytes；`0x47F1E70` 679 bytes。

**修正此前对 accessor 的理解：**`0x4704100` 不是“读取战术枚举”的简单 getter，而是参数值计算器。它读取 `MATCH_PLAYER+0x480+(signed char)ID` 的参数字节；当 ID ≤ `0x0E` 时先乘以 5，其余 ID 保留原尺度。当前已看到的调用 ID 达到 `0x44`。因此不能把这些 ID 直接对应到 TeamInstruction / PlayerInstruction。

### Run #8 核心公式已解码

第三参数是组合 flags，控制以下修正项：
- 球员时间/阶段字段 `+0x1228) 与球队系数 `+0x149FC`；
- 球员 `+0x21F8/+0x21FC/+0x21F0/+0x22A8/+0x2214/+0x2234` 分别与球队系数 `+0x149F0/+0x149E8/+0x149EC/+0x149E4/+0x14A00/+0x149F8` 组合；
- 有效 OOP 槽位、当前阶段 PI 记录及 `+0x21CC` 门控；
- 部分 flags 附加常数、按 ID 类别变换值；
- `param_3 & 0x3FF) 最低置位 bit 选择 `VA 0x18507A440` 的 10 组非线性归一化曲线之一（每组 12 bytes）；
- 特定 flags 下通过 team `+0x34ED` 关联索引递归计算另一球员的同一参数，再按其 `+0x11C8` 权重与本球员值混合。

由此得到的正确数据链是：

```text
MATCH_PLAYER +0x480..+0x4C4 参数字节向量
                   +
TEAM +0x149E4..+0x14A00 系数候选区
                   +
球员时间/阶段/PI/槽位/球队状态
                   ↓
0x4704100 动态参数值计算器（flags + 参数类别 + 曲线 + 关联球员混合）
                   ↓
0x3C720 / 0x48334D0 等初始化或刷新函数
                   ↓
MATCH_PLAYER 的 +0x2170/+0x21F0/+0x21F8/+0x22A0 等派生字段
                   ↓
0x45AC0 / 0x496F840 / 0x492D060 / 0x494F820
                   ↓
候选方向、空间投影和候选时空验证
```

**未确认：**`+0x480..+0x4C4` 字节向量的真正语义（是否包含球员属性、角色参数、配置参数或组合数据）；team 系数块各字段写入来源；10 个曲线表项具体常量；任何 UI 指令的一一映射。

### 同轮 helper 的准确边界

- `0x4815250` 组合两侧团队统计子对象、活动球员槽位、球员 `+0x22F8` 权重、双方时间/阶段字段和多个 team 数值，产出 0–100 的相对指标；目前不能擅自命名为控球率、压迫或实力值。
- `0x4822D50` 仅在 team `+0x1556E == 1` 时生成扩展模式状态 bitmask；由时间、阶段、对手和比赛状态共同决定。
- `0x4984DD0` 是双方时间/阶段先后比较器。
- `0x47F1E70` 是状态/历史记录容器更新，不等于最终球员移动指令。

### 相关仓库提交

- 主分析报告新增 Section 11：`0408e14e0f93006c798a757c64717ad10a684de1`
- Ghidra 参数向量/队伍系数写入者自动 seeds 与归一化曲线导出：`7adc3e15545a850aaa46fe6827f8b9d9265a5cec`
- 扩展字段扫描器：`f93364af559445415d063df7260b985d9d232333)
- 修正包装脚本换行：`2af97d1bd8ac179fe998830bf16a60d69c064c7f`
- 工作流调用扩展扫描器：`1276d6572dd3f7c24263f17532fbac291a188bc4`
- 将 accessor 函数名改为中性、符合证据的 `MATCH_PLAYER_PARAMETER_VECTOR_VALUE_EVALUATOR`：`84d94c7b2b129cf1d9526e86d216097ffebd8a13`
- 工作流监听 scanner 的源文件变化：`3d41e89eacf353667426a02d3afd162bd7e90392`

### 失败/取消工作流如实记录

- Run #9（`46127545533`）被更新工作流时的 `concurrency.cancel-in-progress` 取消；不产生有效分析结论。
- Run #10（`46127579330`）在扫描器导入时失败：包装文件生成了字面量 `\\n`，导致 Python `SyntaxError`，不是扫描结果或引擎错误。
- Run #11（`46127754952`）再次被 Run #12 的新工作流运行取消。
- Run #12（[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46127758872)）使用修复后的脚本和最新工作流；最近一次查询为 in progress，正在执行参数向量/系数区扫描，尚无有效结果。

### Run #12 预期交付 / 下一步

1. 直接找出 `+0x480..+0x4C4` 参数向量固定偏移的写入函数与批量拷贝函数。
2. 找出 `+0x149E4..+0x14A00` 8 个系数候选字段的生产者/初始化器。
3. 从 `parameter-constant-tables.txt` 读取 `VA 0x18507A440` 的 10 行常量，确认曲线公式参数。
4. 检查新自动 seeds 的函数体与 caller/callee，建立数据从初始化/托管结构传到 MATCH_PLAYER 的路径。
5. 在数据源确立后，再尝试对应到托管层的角色/职责/PI/TI；不得先猜 UI 语义。


### 本轮继续推进：补齐 `0x3C720` 参数索引落点表

在 Run #8 的真实伪代码中，进一步逐项核对了参数 ID → evaluator flags → MATCH_PLAYER 写回字段，已将表格加入主报告 Section 11.7：
- 例：`0x20 → +0x22B0`、`0x21 → +0x228C`、`0x44 → +0x22A0`；
- 同一索引在不同上下文可复用，如 `0x3D` 写入不同字段；
- `+0x22B8` 在某个状态分支使用动态参数 `0x3C`，否则来自直接公式；
- `+0x2238` 使用动态高字节参数，不能仅按低字节把它当成固定 `0x12`。

这一步只确认数值数据流落点，不把参数命名成某项角色、属性或 PI/TI。
- 主报告更新 Commit：`a40db2b6afff8661d35db51ef185134ecf1028d6`

### Run #12 最新状态快照

- Workflow：[Run #12](https://github.com/eslaulau/FM27-Exporter/actions/runs/46127758872)
- 参数字节/球队系数扫描：success
- Ghidra 12.2 下载：success
- Ghidra 热点反编译：in progress
- Artifact：尚未生成；本轮没有新增数据源结论。


## 2026-11-28：Run #12 完成；候选位置机制更清楚；参数源扫描已开始纠正栈帧误报

### Run #12 实际结果

- Workflow：[Run #12](https://github.com/eslaulau/FM27-Exporter/actions/runs/46127758872)，success
- Artifact：`15256413119`，3,399,576 bytes
- SHA-256：`9c51c6ece6e594f511767e66c42c26d1bcdd96ceadd2c0a4cbbdca68545cb742`
- 主报告新增 Section 13，Commit：`758c2f50401274a8ab6ba70d1d21d36208005021`

### 实质结论 A：10 组非线性归一化曲线常量已解出

曲线表在 RVA `0x507A440`，每项 12 bytes。字段位置现已按反编译指令确认：
- +0 divisor
- +1 slope
- +2 intercept
- +3 denominator
- +4 bias
- +8 int32 threshold

10 组数值已经全部写入主报告 Section 13.1。这里纠正了最初导出脚本的标签错误：+3 是 denominator，不是 bias。曲线计算为：

```text
q = min(value, value * value / divisor)
value = bias + (q * slope + intercept) / denominator
if value >= threshold:
    value = threshold + 2 * (value - threshold)
```

低 10-bit 曲线 selector 为 0 时走独立的 `(value + 3) / 5` 路径。

### 实质结论 B：TEAM 系数块读多写零，写入源尚未找到

本轮固定偏移字段扫描：
- `TEAM+0x149E4`：R×1，W×0
- `+0x149E8`：R×3，W×0
- `+0x149EC`：R×3，W×0
- `+0x149F0`：R×5，W×0
- `+0x149F4`：R×3，W×0
- `+0x149F8`：R×3，W×0
- `+0x149FC`：R×3，W×0
- `+0x14A00`：R×3，W×0

发现三处读取同一系数块的参数计算器：
- `0x4704100`；
- `0x474F370`；
- `0x475D640`。

已把后三处的反编译种子加入专项 Ghidra 脚本。TEAM 系数槽位可能通过更大对象复制、配置解包或外部初始化写入，但目前没有直接写者证据。

### 重要质量修正：Run #12 动态写入者列表存在 RBP 栈帧误报

Run #12 自动选出的最高命中函数 `0x46A8C40` 有大量表面上的 `+0x480) 写入，但指令基址是 RBP，函数序言将 RBP 设为 RSP，即这些是栈局部变量。字段 scanner 只知道位移，不知道对象类型，因此不能把这些函数当成 MATCH_PLAYER 参数源。

已修正 `TraceParameterSources.java`：
- 排除 RSP 栈引用；
- 仅当函数前 12 条指令证实 RBP 被设为 RSP 栈帧时，才排除 RBP 命中；
- 没有栈帧证据的 RBP 引用保留，避免误删真实对象基址寄存器；
- 增加 evaluator seeds `0x4704100`、`0x474F370`、`0x475D640`；
- 修复摘要中 CALLEE 数量受 CALLER 循环变量覆盖的计数错误。

代码 Commit：`dbec035a901c54a35e8a76541a261daede92d5d7`

### 参数源专项 Run #2

- Workflow：[Focused Parameter Source Run #2](https://github.com/eslaulau/FM27-Exporter/actions/runs/46129258995)
- 当前状态：字段扫描仍在执行；尚无 Ghidra Artifact。
- 目标：只保留结构基址可信的参数向量/TEAM 系数写入候选，然后反编译写入者和三个参数计算器变体。
- Run #1 已成功，但未使用栈帧过滤；其动态写入者候选不作为有效结论。

### 球员行为链下一目标保持不变

当前已确认：
`0x45AC0 → 0x496F840 候选位置/方向记录 → 0x494F820 历史样本与时空验证 → 0x4865900/0x4873400 阶段/OOP 候选筛选 → 0x4874AC0 候选状态/PI gate`。

仍未确认的是**被接受的候选位置被谁提交为球员移动目标/运动状态**。下一轮要把调用者/间接调用/对象记录消费者连起来；与此同时，只继续追参数源，不扩展到无关模块。


## 2026-11-28：Movement Commit Run #2/#3 完成；候选排名与接受链推进一层；参数源扫描改用 UnwindInfo

### Movement Commit Run #2：此前超时的大型消费者成功反编译

- Workflow：[Run #2](https://github.com/eslaulau/FM27-Exporter/actions/runs/46129914873)，success
- Artifact：`15256934221`，307 KB；SHA-256 `42d5f78f74fd6b1122bf2f286ddd5334d692ae49642a98b96a136053852d0b23`
- 提升 Ghidra timeout 后，`0x4936080`（53,578 bytes）完整反编译，约 6,417 行 C 伪代码。

**新增机制证据：**
- `0x4936080` 初始化多槽输出候选记录；
- 遍历多组历史时间/候选位置样本；
- 使用 360 单位角度表计算候选相对方向；
- 以位置距离、角度差、tick/phase、球队状态、球员状态和 PI/OOP 槽位状态等共同更新复合累计代价；
- 对候选执行 `0x494DA10` 额外时空门控；
- 只有候选代价改善时才覆盖输出记录中的坐标/方向/距离/flags；
- 返回输出候选结构，未在本函数中发现 `MATCH_PLAYER+0x140/+0x144` 当前位置写回。

这说明它是候选位置/轨迹排名器，不是最终移动执行器。

### Movement Commit Run #3：找到候选排名器唯一直接 caller

- Workflow：[Run #3](https://github.com/eslaulau/FM27-Exporter/actions/runs/46130255627)，success
- Artifact：`15256564698`，308,866 bytes
- SHA-256：`bbb07ef46c0ddf189c2ccee7384c0b01a39b0699cee12f9457bca2efc203b9ba`
- Scanner：144,876 runtime functions；13 个目标；191 个候选 caller；444 个 CALL/JMP/Jcc；14 个静态函数指针命中。

**唯一直接调用点：**
- `0x4936080` 的直接 caller 是 `0x48ADC70)；
- CALL site RVA `0x48ADCF5)；
- caller range `0x48ADC70–0x48ADE5F)。

`0x48ADC70` 的接受流程：
1. 调用 `0x4936080` 写本地候选输出；
2. 读取候选区间/状态值，结合 TEAM 当前 tick `+0x154EC)、候选边界及若干 flags 判断；
3. 失败分支可能清除参数 flags 后递归重试；
4. 接受分支调用 `0x4C35210(dst, candidate, 0xF0)` 将候选记录传给上层输出缓冲区。

`0x4C35210` 在大量不同模块中以 `(dst, src, size)` 形式调用，size 包括 `0xC0/0xD0/0xF0)、`count*4`、`count*0x10` 等；它没有独立 `.pdata` 函数边界。当前只能标为**通用内存/记录复制辅助入口候选**，不能命名为 Movement Director 或最终移动提交函数。

### Movement Commit Run #4 正在进行

- Workflow：[Run #4](https://github.com/eslaulau/FM27-Exporter/actions/runs/46130539648)
- 新增扫描目标：`0x48ADC70` 和 `0x4C35210)；
- 目标：找出 `0x48ADC70` 的 match tick/player update caller，以及 `0x4C35210` 的函数边界/调用者特征；
- 当前 Ghidra 反编译步骤 in progress，尚无 Artifact。

### 参数源专项 Run #4 失败于过滤质量，不是引擎分析

- Workflow：[Parameter Source Run #4](https://github.com/eslaulau/FM27-Exporter/actions/runs/46129581510)，success
- Artifact：`15257088899`，2,198,011 bytes；SHA-256 `3131dd7c873146907049d9c8a8bfe27b49c2546b92e616bc5ecb75da4e870def`
- 实际 scanner 统计：RSP base refs 排除 248；通过旧 prologue 识别的 RBP 栈帧 refs 为 0；保留 RBP refs 1,300。
- 最高命中 `0x46A8C40` 有 262 个表面写引用，全部为 `[RBP+offset]`。其 Ghidra 伪代码中有大量栈局部变量，故这些命中不是 MATCH_PLAYER 参数向量写入。
- 其他 8 个最高命中候选也同样全部是 RBP 基址；无一个 TEAM 系数字段有直接写操作。

**质量修复：**不能只根据前 12/32 条指令来判断 RBP 栈帧。现已改用 Windows x64 PE `.pdata` 对应的 UNWIND_INFO：
- header 第 4 byte 的 low nibble 是 frame register；
- register id 5 = RBP；
- 若 UnwindInfo 声明 RBP frame register，则过滤该函数全部 RBP+offset 目标命中；
- 无 frame register 的函数才回退检查前 32 条 prologue 指令。
- 修正 Commit：`1e11d5a018fa28b2203edd8155326e7b4033910b`

参数源专项 Run #5：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46130421400)，目前扫描成功，Ghidra 反编译 in progress。完成前不认定参数向量写入源已找到。

### 本轮分析报告与记录提交

- Movement Commit 新增 Section 15（Run #2/#3 的候选排名/接受链）：`91cf12d8027f394617fa56dbf9c2dfc8ea864b52`
- UnwindInfo 过滤机制记录（Section 13.7）：`165e96659e0bb935e7f1a32e8984468985b72d67`
- 本项目持续台账在本次再追加上述工作流结果、当前状态和下一步，不将未完成运行写成结论。

### 下一步只做两条直接任务

1. **球员移动提交：**由 Run #4 追 `0x48ADC70` 的直接 caller 和接受记录的后续消费者；定位真正每 tick 运动状态/目标位置写回字段。不要把 `0x4C35210` 当作运动算法。
2. **战术参数来源：**等 Run #5 检查 UnwindInfo 过滤后的真实对象基址候选；无可信固定偏移写入时，改从 `0xF8050`、`0x185090`、`0x3C720` 的对象初始化和数据复制源追踪参数向量。TEAM 系数块目前读多写零，继续沿整块对象复制/配置装载查找。

行为链闭合后立即转向射门/传球结果实际计算与比分事件写入，不做无关系统扩展。


## 2026-11-28：Movement Handoff Run #1 完成；找到候选记录写入 MATCH_PLAYER 的状态区

### Movement Handoff Run #1

- Workflow：[FM27 player movement handoff Run #1](https://github.com/eslaulau/FM27-Exporter/actions/runs/46130992721)，success
- Artifact：`15257522846`，56,533 bytes
- SHA-256：`f2cb26d7a9507e7544be185edb81d9ce435ca52fe76638f92e1f812c032d7fd4`
- 代码 Commit：`19e2fcc9b15c9a3a5f67ccd1cb5acb962cdd0395`（Ghidra handoff 脚本）；Workflow Commit：`3199465d724348bad4cade6b20bf7083d3ad0a97`

### 关键新证据

**1. `0x644B0` 实际从两侧 11 人槽位中挑选 MATCH_PLAYER**

遍历 MATCH 对象 `+0x15380/+0x15388`，每个 team record 的球员数组位于 `+0x138)，数量字段在 `+0x72E`。筛选 `MATCH_PLAYER+0x23C6)、`+0x1C64) 当前状态、球员时间/索引、阶段 PI、球队阶段和目标距离。以多个空间/时间/状态量累计代价 `fVar26)，选择最合适的 `MATCH_PLAYER*` 返回。

这把候选阶段处理从“作用于某个抽象候选”变成“对双方 11 人位置槽中某一个具体 MATCH_PLAYER 选取待处理对象”。

**2. `0x61660` 把通过验收的候选写入选中球员内部状态区**

- 调用 `0x644B0` 取得选中 MATCH_PLAYER；
- 检查双方团队的排期/时间窗口；
- 调用 `0x48ACFD0` 生成候选位置；
- 后者经 `0x48ADC70 → 0x4936080` 完成候选排名和时间/状态验收；
- 验收成功时，对 0xD0-byte 候选记录执行后处理，再复制到 `MATCH_PLAYER+0x1BB0)；
- 写 `MATCH_PLAYER+0x1C44 = candidate_index`；
- 写 `MATCH_PLAYER+0x1C64 = 0x72`；
- 更新 MATCH 级环形计数。

这是首次直接看到候选生成/验收后的数据，实际落入具体 MATCH_PLAYER 内部记录，而不只是停留在局部缓冲区。

**目前仍然不能说已经写入球员 Transform。**`+0x1BB0) 是一个 0xD0-byte 的候选/运动状态记录，`+0x1C64=0x72) 是当前确认的后续状态标签。下一步必须找到谁读取这个状态和记录并把它转成真实移动目标/运动量。

### 主技术报告更新

- 新增 Section 16（0x644B0 选择球员 → 0x61660 接纳候选 → MATCH_PLAYER+0x1BB0 记录写入）。
- 报告 Commit：`af1d899aa65a04fddf4d4ee309dce50c97db0255`

### Parameter Source Run #5 完成：过滤器有效，但真实数据源仍未证明

- Workflow：[Parameter Source Run #5](https://github.com/eslaulau/FM27-Exporter/actions/runs/46130421400)，success
- Artifact：`15257309602)，2,069,929 bytes
- SHA-256：`f2efba892e825aaa5f8d894bd1ac5021c61183061bc137cceb5c10d197b1b2b8`
- scanner 处理 19,082 个候选函数、47,355 条字段访问、13,146 个访问函数；
- RSP 栈基址误报过滤 248 条；
- UnwindInfo 确认的 RBP 栈帧误报过滤 1,293 条；
- 非栈帧 RBP 保留 7 条。

虽然识别出 9 个固定偏移写入候选（`0x41668D0)、`0x17D6260)、`0x29D8F80)、`0x4089740)、`0x19FDAE0)、`0x1C83270)、`0x1CD9400)、`0x8224B0)、`0x1519F00)），但逐个反编译后确认它们的对象身份尚未证明；至少 `0x41668D0` 是创建 0x808-byte record 的配置/记录容器路径，`0x8224B0` 是大型结构初始化器，`0x4089740` 操作另一种带 +0xA0 子对象的记录。不能因为它们也有 +0x480 等偏移就认定为 MATCH_PLAYER 参数向量写入者。

TEAM `+0x149E4..+0x14A00` 系数区仍为读多写零。

**因此参数源问题尚未解决。**下一轮以明确的 MATCH_PLAYER 指针传递链为锚点，追踪 `0xF8050` 的玩家对象、`0x185090` 的复制源和 `0x3C720` 同一个 player pointer，不再把同偏移其他类当作写入证据。

- 主报告 Section 13.8 Commit：`2fe80cd6dc89240e434a9e63b8f839564714ca0a`

### 下一轮锁定两件事

1. 对 `MATCH_PLAYER+0x1BB0..+0x1C80` 的候选记录进行定向读写扫描，重点找谁读取 `+0x1C64 == 0x72)，并追它连接到移动目标、速度/加速度或 Transform 的具体路径。
2. 对参数向量只做带对象身份的指针追踪，从 MATCH_PLAYER 初始化/复制路径找到真正填充 `+0x480..+0x4C4) 的来源；TEAM 系数块以整体初始化/复制方式继续追。

在闭合这两条之后，继续进入传球/射门结果和比分事件写入机制。


### 下一轮实现已提交：MATCH_PLAYER movement record 专项扫描

为追踪 `MATCH_PLAYER+0x1BB0) 的 0xD0-byte 候选记录，已提交三项专项文件：
- 字段扫描器：`scripts/engine_analysis/scan_movement_record_fields.py`，Commit `2fe4ab92d3baa6da61002ff953b33c769ebd445f`；
- Ghidra 消费者/写入者追踪脚本：`scripts/ghidra/TraceMovementHandoff.java)，Commit `8bfc500db527da3690357273383f4d5990a71be9`；
- 专项工作流：`FM27 per-player movement record consumer trace)，Commit `68b8e080a2bbfc8aa11f2b56c21dec352c06c521`。

目标字段包括：
`+0x1BB0) 记录起始、`+0x1C34/+0x1C3C) 距离/辅助值、`+0x1C44) 候选时间索引、`+0x1C60) 方向索引、`+0x1C64) 状态码，以及记录尾部状态成员。

Run #1 曾尝试按显式函数反编译，但没有读取 movement record 的 field-xref 清单；新增 Run #2 已把字段 scanner 输出作为输入，自动挑选读写这些候选记录成员的函数并进行 Ghidra 反编译。

- 专项 Run #2：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46131546936)，当前 in progress；
- 同一工作流之前的 Run #1：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46130992721)，success，但仅包含显式 handoff seeds；
- Run #2 成功后优先检查谁读取 `+0x1C64 == 0x72)，以及是否把 `+0x1BB0) 内的坐标/方向数据转换为运动目标、速度/加速度或 Transform。

**边界：**当前只证明候选状态记录被写入 MATCH_PLAYER；最终运动提交尚未确认。不得把它说成 Transform 已更新。


### 本轮代码核验更正：Handoff 后处理 CALL 目标地址漏写前缀 4

重新逐条核对 Run #3 的原生 CALL xref 后，发现早先 Ghidra seeds 把 `0x61660` 的两个调用目标少写了前缀 `4`：
- site RVA `0x61971` 实际 call target = `0x47F2120`，不是 `0x7F2120`；
- site RVA `0x61999` 实际 call target = `0x4707AA0`，不是 `0x707AA0`。

Run #3 曾反编译的 `0x7F20E0`、`0x707A30` 与 handoff 无关，相关解释全部撤回。已修正 Ghidra 脚本：
- Commit：`a9f7ed19c873c4fd2ece745be776ab19c4a29dbc`
- 技术报告更正 Commit：`374179a3a0ed2e8356cb2cb0f06ee899a6e2f5fd)

### Movement Record consumer Run #2：脚本编译错误已修复，Run #3 重新运行

- Run #2：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46131546936)，失败原因：`ranges` 声明为 `Map)，但脚本调用 `floorEntry()`；这是 Java 编译错误。
- 修正：将类型改为 `NavigableMap<Long,long[]>`，Commit 同上 `65422b3b14e41fb1ebf6aa4b2be4f19645074c8e`（注意本地址修复后另有 Handoff 目标更正；Run #3 的 head commit 是 `65422b3b14e41fb1ebf6aa4b2be4f19645074c8e`）。
- 当前 Movement Record consumer Run #3：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46131767534)，字段扫描已成功，Ghidra 消费者反编译进行中。
- Handoff Run #3：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46131767568)，success，Artifact `15257951656)，但其后处理目标曾用错 RVA；因此本轮仅使用其确认的 `0x61660 → 0x644B0 / 0x48ACFD0) CALL xrefs，不采用误标的两个后处理函数。

### 下一步

1. 检查 Handoff Run #4（修正 0x47F2120/0x4707AA0）新 Artifact，确认真实 helper 逻辑。
2. 检查 Movement Record consumer Run #3，对 `+0x1BB0) 记录读取函数进行 Ghidra 反编译，找到 state `0x72) 的消费者和最终 movement/transform update。
3. 将确认的字段消费链补进主报告；若只看到记录复制/队列管理，不把它当作运动执行。


## 2026-11-28：Movement Record Run #3 完成，候选记录消费者已生成四分量下游输出

### Run #3 与 Artifact

- Workflow：[Per-player movement record consumer Run #3](https://github.com/eslaulau/FM27-Exporter/actions/runs/46132062768)，success
- Artifact：`15258218044`，601,709 bytes
- SHA-256：`76eb398464d8c1910696481a49d195bacb6db8a1c15db69fb8f555b5cf75d168`
- Ghidra 脚本使用已经确认的 MATCH_PLAYER movement-record 字段清单，自动筛选多字段消费者并反编译。
- 主技术报告 Section 17 Commit：`e4671c31c4a6e8c8c9b4607888cc6334a00afc50`

### 新确认的两个关键消费者

**1. `0x4915090)：读取并解包 MATCH_PLAYER movement record**
- 读取 player `+0x1BB0/+0x1BB8) 候选 XY，`+0x1C3C) 辅助距离，`+0x1C40/+0x1C44) 时间/候选索引，`+0x1C64) 状态；
- 同时检查当前 tick、阶段 PI、OOP slot、球场边界、与关联球员候选时间/空间冲突和历史样本；
- 接受时将记录解包到调用者的 param_7：候选 XY、距离、候选 index、映射后的状态标签和侧向标记；
- 函数本身没有写 player 当前 XY +0x140/+0x144。

**2. `0x4911C10)：验收结果位 + 四分量输出记录**
- 在入口调用 `0x4915090)，把其结果更新到调用者 flag 结构 `param_5+0x10) 的 bit 0x200；
- 对已接受候选执行更多阶段、时间、空间、球场边界、历史轨迹和其它球员冲突检查；
- 满足条件时写入输出结构 `param_8)：多分支生成四个 float 分量 `param_8[4..7])，写入阈值 `+0x24)、状态标签 byte `+0x2D) 和距离/向量/时间辅助字段 `+0x1C/+0x1D/+0x21)；
- 输出的四分量是候选/动作输出记录，不是已证明的 Transform 写回。

**调用关系边界：**
- 机器 xref 已确认 `0x4911C10 → 0x4915090)，call site RVA `0x4911C8D)；
- `0x4911C10) 暂未发现直接 CALL caller；可能通过间接指针/vtable/回调，但需要 Run #5 静态指针结果验证；
- `0x489DEA0)（36,736 bytes）是 `0x4865900) 调用的另一条大型 per-player 更新函数，不是 `0x4911C10) 的直接 caller；
- `0x489DEA0) 处理候选缓冲区/时间/空间状态，但没有凭偏移足够证据将它判为最终 Transform 写入器。

### Run #5 正在追实际调用者/输出消费者

- Workflow：[Movement Commit Run #5](https://github.com/eslaulau/FM27-Exporter/actions/runs/46132797258)
- 新目标包括 `0x4915090)、`0x4911C10)、`0x489DEA0)、`0x61660)、`0x47F2120)、`0x4707AA0)；
- 扫描直接 CALL/JMP/Jcc 和非执行区静态绝对 VA / RVA 函数指针；
- 当前字段扫描/调用扫描步骤仍在执行，尚无有效 Artifact。
- 目标：找出谁调用 `0x4911C10)、谁接收 `param_8[4..7])、是否把它传到 Movement Director/physics 或最终 Transform 更新。

### 本轮严格结论

现在已形成更完整的中间链：
`0x61660) 将候选记录写入 MATCH_PLAYER → `0x4915090) 读取/解包和验收 → `0x4911C10) 生成四 float 候选/动作输出和结果标志。

**最终球员 Transform 或实际速度/运动状态写回仍未定位**，因此目前还不能说已证明真实移动执行。下一步继续找四分量输出的消费者，之后再把角色、职责、PI/TI 与移动执行联系起来。


## 2026-11-28：Movement Action Chain 补齐（Unified Run #56 + 专项 Commit #8 / Handoff #6 / Record #5）

本节以已下载的四份 Actions Artifact 逐项核对，不把不同工作流各自的 Run number 混为一套编号。

### 工作流与产物

- Unified Engine Run #56：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46115767659)，Run ID `46115767659`，success；16 个主要步骤均完成。
  - Artifact `15251543526`，29,859,099 bytes，SHA-256 `4ccf48200a85b8834cabc8e61b910476d39f7005d35fb76bd25f4793bc7f2eae`。
  - Commit：`050e90d1ad96850c5daad77f4b4ff68d7f99c6ad`。
- Movement Commit Run #8：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46133501677)，Run ID `46133501677`，success。
  - Artifact `15258718019`，995,508 bytes，SHA-256 `8671b85490b6a539695ea1243f436ea0f6264c67b8dd7c1962c39de46325df79`。
  - Commit：`aa0b984c9262cdf04aa6261037208b102e4d1b3f`。
- Movement Handoff Run #6：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46133487111)，Job success，但 Ghidra 控制台尾部有 `ConcurrentModificationException`，且本轮没有传入 movement-record field TSV；只采纳生成成功的显式 seed 反编译和可核实 xref，不将其描述为完整 consumer pass。
  - Artifact `15257969048`，160,227 bytes，SHA-256 `6186a067a59de43d4579b13ea3c0ceae9ad6eb18c39770832c5f6f7700e4bb71`。
  - Commit：`d434cd7ea11f1c4131296c1c23e9f0c96a115fff`。
- Movement Record Run #5：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46133487021)，success。
  - Artifact `15258786644`，653,830 bytes，SHA-256 `ef3faead65523306d49d860f66f649a6ac7975432cf46dd56a2696a75fb98225`。
  - Commit：`d434cd7ea11f1c4131296c1c23e9f0c96a115fff`。

详细分析报告：[MovementActionChain Run #56 / Commit #8 / Handoff #6 / Record #5](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_MovementActionChain_Run56_20261128.md)，Commit：`3d7b0b8ffe101a3a072bc937f5b6a6886dcb458d`。

### 新确认：Match tick 调用候选 handoff

Movement Commit Run #8 的机器 CALL xref：
- `0x3FEF0 → 0x5DBD0`，site `0x40001`；
- `0x5DBD0 → 0x61660`，sites `0x5E050`、`0x5FC1C`。

这确认 `0x61660` 的候选状态 handoff 由 match-candidate tick dispatcher `0x5DBD0` 在 tick 流程中调用。它和此前确认的 `0x61660 → MATCH_PLAYER+0x1BB0` 写入链相连。

### 新确认：movement record → action output dispatcher

机器 CALL xref 确认：
- `0x4862CB0 → 0x4863C40`（两处）；
- `0x4862CB0 → 0x4915090`；
- `0x4863C40 → 0x4911C10`；
- `0x4863C40 → 0x4915090`（两处）；
- `0x4911C10 → 0x4915090`；
- `0x4915090 → 0x4863C40`（一处直接 CALL；尚不把它解释为普通递归，需继续解码具体分支）。

Handoff Run #6 中 `0x4863C40` 的反编译显示：它根据输入 flag 在 `0x4911C10` 动作候选构建和 `0x4915090` movement-record 判定之间分派；部分分支再次执行记录验收，并输出坐标/向量、阈值和状态标签等缓冲区字段。它读取当前球员位置相关字段 `MATCH_PLAYER+0x140/+0x144` 用于空间比较，但该函数内未见写入这两个字段。

`0x4911C10` 构造四 float 分量的候选/动作输出与元数据；`0x4915090` 读取 `MATCH_PLAYER+0x1BB0` 记录，结合 tick、阶段、PI/OOP、边界、历史样本及关联球员冲突进行验收并向调用者输出候选信息。

**严格结论：**已从“候选记录被写入 MATCH_PLAYER”推进到“match tick 驱动 handoff，并有候选记录 reader / action builder / dispatcher 形成下游输出缓冲区”的中间链。仍未证明当前坐标、速度/加速度或 Unity/native Transform 的最终写回。

### 新确认：Movement Director 的空间映射层

Run #56 对 `MATCH_MOVEMENT_DIRECTOR` vtable 15 槽进行分析。slot 7（`0x4993230`）是 FNV-1a 风格 32-bit key 的 hash/map 查找；命中项的类型 byte 位于 `entry+0x14`，类型不是 10 时调用 `0x492D060`，未命中/类型 10 则复制 fallback coordinate record。

`0x492D060` 按类型 0–9 选择 Director 内部几何/锚点数据，使用 side 分组记录生成坐标，计算并归一化空间方向后做投影；在较新版本分支中，还扫描对方 11 个位置槽寻找最近对手，并使用对手朝向 `+0xA0/+0xA4` 调整目标点，最终调用 `0x492D840` 后处理。

这确认存在“键映射 → 类型选择 → 几何投影/对手近邻修正”的空间变换层。类型 0–9 尚无 UI/战术语义映射，不得直接把它们命名为角色或跑位指令。

### Movement Record Run #5 扫描覆盖

- PE runtime functions：144,876；
- 候选函数 572，扫描 566；
- 原始命中 2,445；代码扫描量 5,870,779 bytes；
- movement-record 字段引用 2,091，唯一消费者函数 295；
- 选出 32 个动态 Ghidra seeds（候选集合 244 个）。

新增候选消费者覆盖 `0x489DEA0`、`0x48ECA60`、`0x481A6A0`、`0x48A8440`、`0x4878680`、`0x4829050`、`0x496F840`、`0x4856010`、`0x4917C20` 等。此扫描扩大了记录消费者样本，但不构成最终 Transform 写入证据。

### 主线现状与下一轮（修正）

当前已确认中间链：

```text
0x3FEF0 → 0x5DBD0 (match-candidate tick)
                 ↓
              0x61660
                 ↓
MATCH_PLAYER+0x1BB0 / +0x1C64 state
                 ↓
0x4915090 (record decision/reader)
                 ↓
0x4911C10 (4-float action candidate builder)
                 ↓
0x4863C40 (movement decision/action output dispatcher)
                 ↓
action/output buffer
```

独立的 Movement Director 空间链：
``0x4993230`` hash lookup → type 0–9 → `0x492D060` spatial projection → `0x492D840` post-transform。两条链是否在实际运动写回点汇合，尚未证明。

下一轮不再重复全量扫描，锁定：
1. 在字段扫描器加入 `MATCH_PLAYER+0x140/+0x144` 当前 XY 候选偏移；筛选同一函数中同时访问 movement-record 字段与当前 XY 写入字段的函数，并另行检查两坐标均为写访问的候选。
2. 修复 `TraceMovementHandoff.java` 的 caller 集合迭代并发修改问题：在遍历 callers 前复制稳定快照；恢复完整动态 consumer pass。
3. 对坐标写入候选反查 caller，确认是否来自 `0x4863C40`、`0x4911C10`、`0x4915090` 或 match tick/update 路径；仅有 +0x140/+0x144 偏移不能证明对象身份。
4. 并行保留战术参数数据源问题：继续追 `MATCH_PLAYER+0x480..+0x4C4` 参数向量及 TEAM `+0x149E4..+0x14A00` 系数区的真实初始化/复制路径。
5. 移动执行链闭合后，转向传球、射门质量和比分事件写入机制，再用真实赛季数据反向设计四后卫战术。



### 当前续接任务：实际坐标写入点专项扫描（已提交，Actions 运行中）

为解决本日志前文反复标记的“最终 Transform/速度写回未定位”，本轮已把下一步转成字段级定位，而不是再重复全量引擎扫描：

- 修改 `scripts/engine_analysis/scan_movement_record_fields.py`，加入 `0x140`、`0x144` 两个当前坐标候选偏移；字段名明确标为 candidate，避免仅凭偏移就假定对象身份。
  - Commit：`7c775dfad3425d56ec254a3ba427ffd9c9ed6d79`。
- 修改 `scripts/ghidra/TraceMovementHandoff.java`：把函数按“记录字段 + 当前 XY 写入”“同一基址寄存器共现”“X/Y 两字段同时写入”评分；优先反编译候选坐标 writer；新增 match tick 上游 caller seed `0x3FEF0`。
  - 同时修复 caller 集合遍历中的并发修改：遍历前复制 `callers` 快照，防止 `collect()` 在遍历中继续向原集合加入 caller。
  - Commit：`19a4e4a0355e010f767722d8b54f78880ba930d2`。
- Movement Record consumer Run：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46136282836)，Run ID `46136282836`，当前 `in_progress`，正在执行新增字段扫描。
- Movement Handoff Run：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46136282842)，Run ID `46136282842`，当前 `in_progress`，正在执行修复后的 Ghidra handoff 反编译。

本轮筛选只是定位候选，不会将全模块任意 `+0x140/+0x144` 访问自动归因给 MATCH_PLAYER。最终结论必须结合相同对象基址、函数调用关系和输出缓冲区来源判断。待 Artifact 生成后，优先检视写访问（W）候选以及它们是否由 `0x4863C40 / 0x4911C10 / 0x4915090` 或 tick/update 链调用。


### 动作输出缓冲区的 XY 计算细节（反编译复核）

对 `0x4911C10` 特定状态分支再次逐指令核对：函数先调用 `0x4986090` 家族 helper 取得内部表索引，从表项 `+0xA0` 读取 64-bit 二维偏移，再分别与 `MATCH_PLAYER+0x140/+0x144` 当前 XY 相加，写入调用者 `param_8[4]/[5]`；同一分支将 `MATCH_PLAYER+0x148/+0x14C` 写入 `param_8[6]/[7]` 并继续经过状态/速度门控。

这使 `param_8[4]/[5]` 可以在该分支下被确认是“当前球员 XY + 内部偏移表二维向量”的候选目标坐标，而不是实际当前 XY 写回。内部索引/表的 UI 语义和输出记录最终消费者仍未破解。技术报告已补充该细节。


### Handoff 修复后 Run #7 已完成：tick 上游 caller 得到反编译

- Workflow：[Movement Handoff Run #7](https://github.com/eslaulau/FM27-Exporter/actions/runs/46136282842)，Run ID `46136282842`，success。
- Artifact：`15260420090`，200,845 bytes，SHA-256 `e2c907f0e21a81ca51091ab48f2bc9eb4dc384b251fbd68f96838cf5067a9766`。
- 本轮新增 seed `0x3FEF0`，函数体 1,824 bytes；`TraceMovementHandoff.java` caller 稳定快照修复生效，Ghidra 控制台无 `ConcurrentModificationException`。
- 反编译 `0x3FEF0` 显示它先执行常规 match update 与状态/时间检查，在处理相关 player/record 上下文后，依次调用 `0x83A490`、`0x5DBD0`、`0x51820`。机器 xref 直接确认 `0x3FEF0 → 0x5DBD0`（site `0x40001`）。
- `0x5DBD0` 内两处调用 `0x61660`（sites `0x5E050`、`0x5FC1C`），本轮再次核实。
- 本工作流仍未传入 dynamic movement-record TSV（摘要为 `MOVEMENT_FIELD_TSV_MISSING`），所以只用于校验 handoff / tick 调用者，坐标 writer 搜索由 Record Run #6 承担。

**下一项坐标 writer 扫描状态：**Movement Record Run #6 [Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46136282836) 已完成新增字段扫描步骤，当前 Ghidra 在反编译候选 reader/writer，Artifact 尚未生成。


### Position writer 候选突破：Movement Record Run #6（尚待调用入口验证）

- Workflow：[Movement Record Run #6](https://github.com/eslaulau/FM27-Exporter/actions/runs/46136282836)，success。
- Artifact：`15259702827`，1,045,237 bytes；SHA-256 `71a5a1f48e28b0ee430a7ac500fc1ad6508bcc7e7cf437d0c0217d8da30cf0d4`。
- 新增 scanner 同时分析 `MATCH_PLAYER+0x140/+0x144` 和 `+0x1BB0..+0x1C7C` movement record 字段。
- 候选统计：632 个 ranked functions；292 个 movement-record field functions；343 个 position-write functions；40 个动态函数进入 Ghidra 优先反编译。
- 只有一个函数满足“movement record + position write + 同一基址寄存器”最高强度条件：`0x2AFB290`，函数体 2,279 bytes。

**0x2AFB290 新证据：**
- 机器指令显示同一基址寄存器上写入 `+0x140`、`+0x1BB0`、`+0x1BC0)、状态 `+0x1C64` 及 `+0x1C6C/+0x1C70`；同时读取 `+0x1C44) 和 `+0x140`。
- 伪代码明确遍历 team/player pointer 数组（`param_1+0x138`，计数 `+0x72E`），并逐个处理 player 对象。
- 根据 player 时间字段（`puVar6[0x82]`，偏移 `+0x208`）与 match tick（`+0x154EC`）比较，在时间条件满足时把缓存数据 `+0x150/+0x158` 复制到活动字段 `+0x140/+0x148`。
- 同函数还使用二维差值查 `0x1858B6748` 方向表，更新每球员方向缓存；并写入 movement record 与状态标签。

该函数因此是目前最高置信度的“每球员位置状态 + movement record 更新”候选。但它的 Ghidra 直接 CALL caller 计数为 0，且尚未证明它就是 `0x61660` 候选 handoff 的下游 consumer；必须继续检查间接入口、vtable/静态函数指针与 match update caller。

详细报告：[PositionWriterCandidate 0x2AFB290](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_PositionWriterCandidate_0x2AFB290_20261128.md)，Commit `a94f884de99b05278b133cbb92e185942e25ae5f`。

### 下一轮调用图与 post-handoff 消费者扫描

- Movement Commit Run #10：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46136817103)，修复 shell continuation 后执行 `0x2AFB290`、`0x51820`、`0x83A490` 的 CALL/JMP/static pointer 扫描，目前 Ghidra 正在反编译 caller。
- Handoff Run #8：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46136666185)，success；Artifact `15259403569`，212,259 bytes。
  - `0x3FEF0` 再次确认调用顺序 `0x83A490 → 0x5DBD0 → 0x51820)。
  - `0x51820) 有 25 个 direct callees，并且是 `0x3FEF0) 的直接 callee。
  - 它读取 `MATCH_PLAYER+0x1BB0/+0x1BB4` 等 movement record 字段，依据双方 tick/阶段/slot 状态与位置边界进行判断；随后组织玩家/记录上下文并调用 `0x84D000`、`0x5AFE0`、`0x47E44C0`、`0x2B08DF0` 等后续处理函数。
  - `0x83A490) 是时间/任务队列预处理路径：钳制更新参数并处理队列记录；暂不能命名为 movement 算法。
- Handoff Run #9：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46136889150)，正在反编译上述 `0x51820) 后续消费者。
- Movement Record Run #7：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46136889158)，重新运行动态 writer/consumer seeds；Run #6 曾在新增 post-handoff seeds 时被新提交取消，不产生部分结论。

**脚本/工作流修复记录：**
- 加入 `+0x140/+0x144` 和同基址优先级评分：`7c775dfad3425d56ec254a3ba427ffd9c9ed6d79`、`19a4e4a0355e010f767722d8b54f78880ba930d2`。
- 修复 Handoff caller 集合并发修改：`19a4e4a0355e010f767722d8b54f78880ba930d2`。
- 扩展 match tick pre/post handoff seeds：`4cbd98090049d12f0d5b6ba1e7bd513eef0d7e3f`。
- 扩展 post-handoff record consumers：`8ebca595907802c1430ef5710eed617caeaa639f`。
- Movement Commit workflow 增加 position-writer target，shell continuation 修正：`2c233c436e8c0ff13515cb046966478857cfaad5`、`8cbf5ba49b5fc3b74d567d9b38f1883752706bb3`、`9ce61d276bbc9976da6bb3ebeaaad5228e1b464a`。前两次工作流分别因并发取消/错误续行未产生有效扫描结果；当前以 Run #10 结果为准。



### Run #10 caller 扫描：Position writer 候选存在两个真实直接调用者

- Workflow：[Movement Commit Run #10](https://github.com/eslaulau/FM27-Exporter/actions/runs/46136817103)，success；Artifact `15260112078`，996,063 bytes。
- Scanner 统计：27 个目标；144,876 runtime functions；6,158 个候选函数解码；确认 19,789 个 CALL/JMP/Jcc；28 个静态函数指针命中。
- 新确认 `0x42D3910` 在 CALL site `0x42D4C4C` 调用 `0x2AFB290`。
- 新确认 `0x42D58E0` 在 CALL site `0x42D5BEB` 调用 `0x2AFB290`。
- `.xcode` 区域还有 module-relative 32-bit 静态引用指向 `0x2AFB290`。
- 这纠正了单独 Ghidra 引用表的 `CALLERS=0`：全模块 Capstone 直接扫描找到了两个真实调用点。现阶段仍待反编译这两个 caller 以及它们的上游 caller，才能确认是否接入 match tick 主链。
- 同轮还确认 `0x3FEF0 → 0x51820`（site `0x4002E`），`0x3FEF0 → 0x83A490`（site `0x3FFE6`）；`0x83A490` 另有 `0x7DACE0` 与 `0x83BBC0` 两组直接调用者。

修复 Ghidra caller 优先级筛选器，将 `MATCH_PLAYER_MOVEMENT_RECORD_AND_POSITION_WRITER`、`MATCH_UPDATE_POST_HANDOFF_STAGE` 和 `MATCH_UPDATE_PRE_HANDOFF_STAGE` 加入最高优先级，Commit `d07e7bbec8dc9f02b063762b024c2f8049881684`。Movement Commit Run #11：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46137041278)，专门反编译以上 caller。

Position writer 专项报告已同步更新，Commit 见报告末尾。


### Run #9 行为计算器细化：0x47E44C0 的方向/对手轨迹计算已解码

Movement Handoff Run #9（Workflow `46136889150`，Artifact `15260231729`）对 `0x47E44C0` 的完整反编译进一步确认：

- `0x51820`（match tick post-handoff stage）直接在 CALL site `0x51F6F` 调用 `0x47E44C0`。
- 函数入口读取 player `+0x1C64/+0x1C6C` 状态以及 match tick `+0x154EC)，以角色/阶段和多个时间窗口决定是否计算。
- 通过 `0x47F1E70` 取得指定时间样本的二维位置，与 player 当前 `+0x140/+0x144` 比较；按二维差值查询 `0x1858B6748` 方向表。
- 将当前与候选方向索引做 360 单位环绕差，只有最小差值小于 `0x5B`（91 个方向单位）时，才进入方向偏移计算。
- 从 `0x185890D98` 方向/距离表取二维偏移，叠加到候选位置；随后遍历对方球队位置槽（容器 `+0x388`、数量 `+0x730`），结合 opponent `+0x1C64/+0x1C6C` 状态、时间，以及 `0x47F1E70` / `0x48A6E20` 的预测数据进行时空冲突检查。

这说明 `0x47E44C0` 是 **match tick 中的 per-player 方向/轨迹空间行为计算器**，包含候选位置计算、方向容差和对手预测位置筛选。UI role/PI/duty 语义及最终输出接收点仍待确认。详见 MovementActionChain 报告 Section 7–8。

### Run #7 对 0x2AFB290 的边界修订

Movement Record Run #7（Workflow `46136889158`，Artifact `15260027793`）再次反编译 `0x2AFB290`：
- `+0x23C6 == 1` 状态分支主要刷新方向缓存和 movement record；
- 另一个 `+0x1233 > 0x84` 分支在 player `+0x208` 时间早于当前 match tick 时，把缓存 `+0x150..+0x15F` 应用到活动位置区 `+0x140..+0x14F`；
- 同函数写入 `+0x1BB0/+0x1BC0` 与 `+0x1C64/+0x1C6C/+0x1C70)。

因此将 `0x2AFB290` 定义为“按状态/时间门控的运动记录更新与缓存位置应用器”，而不是直接宣称是 `0x61660` 的最终候选提交器。它有两个真实 CALL callers（`0x42D3910`、`0x42D58E0`），其上游是否接入 handoff 主线仍待反编译。

### Run #11 caller 反编译优先级修正

Run #11（Workflow `46137041278`，Artifact `15260182294`）扫描成功，确认目标 caller xrefs 仍为：
- `0x42D3910 → 0x2AFB290`（site `0x42D4C4C`）；
- `0x42D58E0 → 0x2AFB290`（site `0x42D5BEB`）。

但 Ghidra xref-decompile 的 160 函数上限被大量泛化 `CANDIDATE_POSITION_RECORD_COPY_OR_TRANSFORM` 调用点占满，两个关键 caller 未进入伪代码输出。已把 `MATCH_PLAYER_MOVEMENT_RECORD_AND_POSITION_WRITER` 精确标签升级为优先级 -10（高于普通候选/复制引用），Commit `9e07bcc71b7e8ce6fa50a1d30734bbe2a740fc54`。Movement Commit Run #12：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46137296905)，将重新专门反编译这两个 caller。


### Run #12：0x2AFB290 已连接到 match-level tick/update routine

- Workflow：[Movement Commit Run #12](https://github.com/eslaulau/FM27-Exporter/actions/runs/46137296905)，success。
- Artifact：`15260501406`，1,022,188 bytes；SHA-256 `c03ae634ba1ac7a2dbf7dafe97f2851c07aa6cfda5dac0acc37f205534d4c44f`。
- 精确升级 position writer caller 的 Ghidra 优先级后，成功反编译 `0x42D3910` 和 `0x42D58E0`。

**新确认的调用关系：**
- `0x42D3910` 在 site `0x42D4C4C` 直接调用 `0x2AFB290`。
- `0x42D3910` 在 site `0x42D45FF` 调用 `0x42D58E0`。
- `0x42D58E0` 在 site `0x42D5BEB` 再调用 `0x2AFB290`。

**0x42D3910 的功能证据：**
- 读取 match 当前 tick `+0x154EC)、双方 team 对象 `+0x15380/+0x15388) 和 player arrays（team `+0x138`、count `+0x72E`）。
- 遍历球员槽、读取 player 状态（包括 `+0x23C6`）并调用 per-player/team update helpers。
- 操作 match update/event queue（`+0x12EE0..+0x12F30`、`+0x13E40)），按时间窗口、双方活动/待更新计数分支，写入事件 type `0x11/0x12) 等。
- 在更新分支直接调用 `0x2AFB290`，也会调用 `0x42D58E0` 子阶段。

**0x42D58E0 的功能证据：**
- 读取 match tick 与当前 team/player 上下文，处理事件 type `0x13) 及下一更新窗口；
- 在对应更新分支再次调用 `0x2AFB290)；
- 后续对 `+0x23C6 == 1` 的 player 调用历史/时间样本 helper `0x19E0)。

这使 `0x2AFB290` 从字段写入候选升级为**已确认被 match-level update routine 及其子阶段调用的每球员运动记录/缓存位置更新器**。它按 player state 与时间条件维护方向缓存、movement record，并在特定分支将缓存位置 `+0x150..+0x15F` 应用到活动位置区 `+0x140..+0x14F)。

详细报告：[MatchTickPositionUpdater Run #12](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_MatchTickPositionUpdater_Run12_20261128.md)，Commit `dc3aae23d192d250ebc6635067e046c4438fd00a`。

**关键未闭合点仍保留：**`0x61660` 将候选记录写入 `+0x1BB0)，`0x51820` 读取该记录并调用 `0x47E44C0)；`0x42D3910 → 0x2AFB290` 是 match-level updater 的另一条已证实调用链。尚无直接证据说明 `0x61660` 写入的记录由 `0x2AFB290` 哪个分支读取并提交。两段链可能在共享 player state/时间队列中汇合，但不能提前画成直接边。

### Run #13 / #14：追踪 match-level updater 的上游调度入口

为定位 `0x42D3910` 的 caller，已在 `fm27-movement-commit-analysis.yml` 添加目标 `0x42D3910`、`0x42D58E0)、`0x3FEF0`，并将其 caller 伪代码优先级提升到 generic record-copy references 之前。

- Run #13：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46137512772)，由 workflow target 更新触发；
- Run #14：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46137515853)，由优先级修复触发；后续以包含两项更新的最新运行产物为准。

下一轮只追 `0x42D3910` 的直接 caller / 函数指针 / vtable scheduler，并确认是否进入 `0x3FEF0`、`0x5DBD0` 或其他 match tick 调度路径。


### Run #14 修正记录：Shell 续行符统一修复，Run #15 重新执行

- Run #14：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46137515853)，失败发生在 Capstone 扫描启动参数解析阶段，日志明确报 unrecognized arguments: backslash。
- 不是二进制、函数地址或 Capstone 解码失败；原因是 target 列表末尾出现双反斜杠，Shell 把一个字面量反斜杠传给 Python。
- 已将整个 target block 统一规范为：每个中间 --target 行末恰好一个反斜杠，最后一个 --target 0x3FEF0 行不加反斜杠。
- 修正 Commit：ca03622b30fcf619895032b5cd30fbbaf78239d3。
- Run #15：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46137627515)，当前 queued；本轮将以修正后的 target block 为准。
- Run #13（46137512772）被 Run #14 的新提交取消，无有效 Artifact。

下一轮目标保持不变：直接/静态查找 0x42D3910、0x42D58E0、0x3FEF0 的上游调用者和调度指针，确认 match-level movement updater 的顶层入口；不再重复字段扫描或全量 IL2CPP。


## 2026-11-28：Shot/XG 事件链核对（Native Hotspots Run #7）——已排除“事件记录器就是概率公式”的误归因

### Artifact

- Workflow：[Native Hotspots Run #7](https://github.com/eslaulau/FM27-Exporter/actions/runs/46124508570)，success。
- Artifact：`15255297010`，1,261,823 bytes。
- SHA-256：`7596b26c66518b15e207b9403bce18d159e0733898d82a47fd4312199bb821ef`。

### 已确认：0x4C01760 是 XG_SHOT_DATA 事件/统计写入路径，不是已经解出的 xG 公式

`0x4C01760`（788 bytes）在主分支：
- 将 match `+0x148B0` 的计数/值累加到 team `+0x70C` 和 player `+0x21C4)；
- 调用 `0x498D400` 取一个 32-bit 值，将返回值传给 `0x166400`；
- 调用 `0x4D1F0` 构建/标记 shot event context；
- 调用 `0x164680` 根据球位置设置几何区域 bitmask；
- 调用 `0x1691C0` 去重并完成 shot event payload 的创建/通知。

目前无法把 `0x498D400` 返回值命名为 xG，因为该 target 当前无独立 .pdata 函数体，且尚未定位其 enclosing code/value source。

### Supporting functions 的边界

- `0x166400`（133 bytes）：将 value、side 和类别/标志封装为短记录，追加至 400-byte 上限的 team stat/event buffer；不计算 value。
- `0x4D1F0`（645 bytes）：通过 `0x4D480` 取得上下文容器，以 key 二分查找，再设置记录 bit flags；是上下文标记，不是概率公式。
- `0x164680`（494 bytes）：以球的二维坐标与球门区域边界比较，形成目标/区域 bitmask；是几何分类，没有读到得分概率计算。
- `0x1691C0`（1,019 bytes）：根据 side、区域、时间 key、player 等信息去重/分配/登记 shot event payload；是 event finalizer，不是射门结果物理模型。

### 重要更名/防止误归因：0x481A6A0

`0x481A6A0`（21,842 bytes）虽被 RTTI/seed 名称标记为 Advanced Shot Zone processor，但它实际包含 per-player space/candidate 计算：
- 调用 `0x47E44C0` 做方向/对手预测位置空间冲突计算；
- 处理时间样本、球员/球队状态、空间历史 helper；
- 写球员 `+0x1BB0..+0x1C65` 周边 movement/candidate record；
- 调用 `0x4D1F0` 做事件/上下文标记。

它是 **shot-zone-associated spatial/player candidate processor**，与球员空间行为主线相连；不能把函数名称中的 Shot Zone 当作 xG probability 计算证据。

### RTTI 找到下一批真正贴近球路/结果的目标

Run #56 RTTI map 确认：
- `simatch::XG_SHOT_DATA` vtable `0x4F94388`，方法 `0x1B6490`、`0x28D6F60`、`0x28D6FB0`；
- `simatch::UBALL_KICK_SAMPLE_DATA::EVENT_T` vtable `0x5205250`，方法 `0x42D2440`；其 vtable 在 `0x3E4E0`、`0x5DBD0`、`0x19EDD0` 被引用/构造；
- `simatch::USET_PIECE_ATTEMPT_DATA::EVENT_T` vtable `0x520E820`，方法 `0x42DDC80`；
- `simatch::USET_PIECE_OUTCOME_DATA::EVENT_T` vtable `0x4F94318`，方法 `0x28D6E30`。

这些方法目前只作事件类入口，不把它们当作物理公式。下一步沿球踢出样本的创建者/消费者，定位球速、轨迹、门将拦截与球门越线结果计算。

详细技术报告：[ShotEvent_XGBoundary Run #7](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_ShotEvent_XGBoundary_Run7_20261128.md)，Commit `9b6c4c271f7de93f7dbd2becb76e269963a54045`。

### Shot/result 线下一轮只做四个方向

1. 解析 `0x498D400` 的 enclosing code/实际返回值来源。
2. 追踪 `0x3E4E0`、`0x19EDD0`、`0x5DBD0` 与 `0x42D2440` 的 ball-kick sample 创建/消费关系。
3. 追踪 XG_SHOT_DATA 方法 `0x1B6490/0x28D6F60/0x28D6FB0`，确认是否只是序列化与事件分发。
4. 追踪定位球 attempt/outcome 方法 `0x42DDC80`、`0x28D6E30`，识别真实 shot attempt/outcome 的公共计算入口。



## 2026-11-28：移动状态机扫描续行符故障修复 + 射门结果专线启动

### Movement Commit Run #15 的最终失败原因与修复

- Run #15：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46137993578)，失败在调用 Capstone 脚本前的命令行解析阶段。
- 日志显示 0x47C5350 与 0x47C58C0 两条新 target 行尾是双反斜杠，导致 shell 把字面量反斜杠传入 Python，报 unrecognized arguments: backslash。
- 这不是 Ghidra、PE 包、Capstone 或 RVA 识别错误。
- 已重新规范整个 target 参数块，每个中间参数行恰好一个 shell continuation，最后的 0x3FEF0 行无 continuation。
- 修正 Commit：afbcf3820c23728fc23d40cecbbb02926fef9af1。
- 新运行 Movement Commit Run #16：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46138521235)，已启动，当前以该轮为准。

### Shot Outcome / Ball-Kick 独立工作流

为避免射门结果分析与移动状态机扫描互相取消，新增独立工作流：
- Workflow：FM27 shot outcome and ball-kick mechanics；
- Workflow Run #1：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46138404863)，目前 Ghidra 反编译步骤 in progress；
- 已完成 FM27 native package 校验、原生 CALL/JMP/静态指针扫描、Java 21 与 Ghidra 12.2 下载；
- 新增脚本 scripts/ghidra/TraceShotOutcomeMechanics.java 与 workflow .github/workflows/fm27-shot-outcome-analysis.yml。

第一批目标包括：
- 0x498D400：XG event writer 获取的 unresolved 32-bit value 来源；
- 0x3E4E0、0x19EDD0、0x5DBD0、0x42D2440：ball-kick sample 事件生产/消费链；
- 0x1B6490、0x28D6F60、0x28D6FB0：XG_SHOT_DATA 虚表方法；
- 0x42DDC80、0x28D6E30：定位球 attempt/outcome 事件；
- 0x4C01760、0x164680、0x1691C0：射门区域与事件记账路径。

这条专线必须区分事件/统计登记与实际球路、门将拦截、射门得分概率；未解出数值来源前不把它叫做 xG 公式。


## 2026-11-28：Shot Outcome Run #1 产物核实；新增匹配 tick 的方向/轨迹行为计算证据

### Run #1 Artifact

- Workflow：[Shot Outcome Run #1](https://github.com/eslaulau/FM27-Exporter/actions/runs/46138404863)，success。
- Artifact：`15261245259`，342,398 bytes（压缩包内容 2.37 MB）。
- Ghidra 完成 18 个 seed/enclosing functions、4 个 caller、96 个 direct callees 的反编译。

### 重要标签纠正：0x42D2440 只是事件对象 release callback

RTTI 表中 `simatch::UBALL_KICK_SAMPLE_DATA::EVENT_T` vtable `0x5205250` 只有一个方法 `0x42D2440`。它执行的是线程局部内存池/SList 回收、引用计数递减与 free/cleanup，不是射门/球路计算。之前 workflow label `BALL_KICK_SAMPLE_EVENT_HANDLER` 已修正为 `BALL_KICK_SAMPLE_EVENT_OBJECT_RELEASE_CALLBACK`。

vtable 的引用出现在 `0x3E4E0)、`0x19EDD0)、`0x5DBD0)；这三处才是事件 producer 侧真正应分析的函数。

### 新确认的主线行为计算

**0x5DBD0 match-candidate tick 同时调用：**
- `0x3E4E0)：sites `0x5DF73)、`0x5FB13)、`0x60E90)；
- `0x19EDD0)：sites `0x5E628)、`0x5FDCA)。

因此候选 handoff `0x61660)、方向/空间预测 `0x19EDD0)、轨迹样本更新 `0x3E4E0) 都进入同一 match tick orchestrator `0x5DBD0)。

**0x3E4E0（5,001 bytes）**：
- 读取 match tick `+0x154EC) 与 sample/event subscription list `+0x15588)；
- subscriber flag `0x80) 满足时，通过 `0x42D5DF0) 发送 UBallKickSample event，携带当前 sample/time payload；
- 管理有界的 time-indexed sample buffer，推进历史样本（`0x47BA760)；
- 用 2D delta + `0x1858B6748) 查表量化方向；
- 应用 pitch/boundary/time 条件，把位置、方向及辅助样本写入 `+0x6C0..+0x6F4) 内部记录。

更准确分类：**match 时间序列轨迹/样本状态构造器**，条件性发出 Ball Kick Sample event；不能仅因事件名把整个函数叫作球飞行模拟。

**0x19EDD0（3,938 bytes）**：
- 读取 match tick、当前球员 `+0x140/+0x144) 与目标/参考位置；
- 通过 `0x1858B6748) 对球员到目标点的方向进行量化/缓存；
- 根据球员状态、阶段和样本时间门控决定是否重算；
- 使用 LCG-like 更新（`state * 0x5851F42D4C957F2D + increment)）生成方向扰动；
- 结合 `0x185890D98) 距离/方向表得到二维偏移，叠加到候选目标点；
- 检查边界与相邻对象冲突，并调用 `0x4707560/0x4707690) 处理目标/空间上下文；
- 写入时间、状态、位置样本记录，并在特定分支调用 `0x3E4E0) 更新轨迹序列。

更准确分类：**球员方向/空间预测与候选点生成器**，包含方向量化、确定性扰动、距离缩放向量、边界/空间冲突检查。这是决定球员行为的实际计算机制，且在 match tick 内执行。

详见 [ShotEvent_XGBoundary 技术报告 Section 7–9](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_ShotEvent_XGBoundary_Run7_20261128.md)。

### 修复无 .pdata 叶函数的反编译缺口

`0x498D400)、`0x1B6490)、`0x28D6FB0) 没有单独的 PE .pdata entry。新 Ghidra fallback 对可执行地址做有限范围 disassembly，并在 RET/IRET/JMP 停止，尝试把这类小型 leaf helper 纳入反编译：
- Script Commit：`31cd34d97de8dd9f11fff1311b8029d782d22d6d)；
- Target label correction Commit：`1c5bbd1c0d3a45e018a8a2bc3c817cbcd9a7103b)；
- 新 Shot Outcome Run #2 由提交自动触发，以新 Artifact 验证 `0x498D400) 的数值来源。

**结果计算边界：**当前尚未找到真实 xG 概率公式、球飞行物理、门将拦截/扑救和球门越线结果公式。0x4C01760 仍是射门事件/统计记账路径；必须先解出 0x498D400 和 ball/goalkeeper outcome 计算。


### Run #16 新突破：已找到调用 match state machine 的目标 tick 推进循环

- Movement Commit Run #16：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46138521235)，success；Artifact `15259919842`，1,092,104 bytes；SHA-256 `47f011f2d502b0cdaed0b4ff7d254e9ad4fd1de468faaa3e602212018d8a1fbf`。
- 新 caller `0x28C1020` 在 call site `0x28C1060` 调用 `0x47C5350`。

**0x28C1020 的执行逻辑：**
- 从 match context 取得 match object，读取当前 tick `+0x154EC)；
- 若目标 tick 参数 `param_2) 已小于/等于当前 tick 则返回；
- 否则循环调用 `0x47C5350(match, 0, -1)`，每轮检查 stop/error flag `+0x15500 & 4)，并根据状态调用 `0x47C33F0)；
- 循环直到目标 tick 被推进或 stop/error flag 置位；
- 随后处理 match event/task queue `+0x14EA0) 和对外 time fields。

这是一个按目标 tick 驱动比赛状态机的循环入口，而非仅更新 UI 时间。

**0x47C5350 状态机：**
- `MATCH+0x1556C) 当前状态，`+0x1556B) 下一状态；
- 状态切换时先执行旧状态退出 helper，再执行新状态进入 helper；
- state 1 调用 `0x47C58C0)；
- **state 2 调用 `0x42D3910)**；
- state 3 调用 `0x53380)；
- state 4 调用 `0x7EB10)；
- state 5 推进 tick/time 并滚动 match update buffer。

至此位置更新链已连到目标 tick 推进：
`0x28C1020 → 0x47C5350 → state 2 → 0x42D3910 → 0x2AFB290)。

详细报告：[MatchTickPositionUpdater Run #12, Section 6](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_MatchTickPositionUpdater_Run12_20261128.md)。

**下一轮只追两个点：**
1. `0x28C1020) 的真实上游 simulation scheduler/caller。
2. 在 `0x5DBD0) 中按 player pointer、tick/sample index 对照 `0x61660)、`0x19EDD0)、`0x3E4E0) 的实际数据流，证明候选记录与轨迹样本何处汇合。


### Shot Outcome Run #2：已解决 0x498D400，证明它不是 xG 概率值

- Workflow：[Shot Outcome Run #2](https://github.com/eslaulau/FM27-Exporter/actions/runs/46138739934)，success。
- Artifact：`15260975972`，343,441 bytes；SHA-256 `1fed689e2a3ab78c50d897fb39f024d4f18109c7bd24e649d8cebdb2e7cd0678`。
- 无 .pdata leaf fallback 成功反编译：
  - `0x498D400)：83 bytes；
  - `0x1B6490)：5 bytes；
  - `0x28D6FB0)：3 bytes。

**0x498D400 的真实语义：**
- 读取 `MATCH+0x1556A) 比赛阶段/分段、`+0x15500 & 4) stop/error、`+0x1556C) 当前状态、`+0xA38 bit0) 模式位，以及调用者传入的 `MATCH+0x15464) 时间值。
- stop/error 或 phase 5 时返回 `MATCH+0x15546)；
- phase >9 通常返回 90，state2 且 `+0xA38 bit0 == 0) 返回120；
- 其余 phase 依据 time counter 算 bucket 并按相位 cap：
  - phase1 = 45；
  - phase2 = 90；
  - phase3/9 = 106..120；
  - phase4/5 = state-dependent 90/120；
  - phase7 = 46..90；
  - phase8 = 91..105；
  - default = 1..45。
- 计算包含 `0x1E00000) 时间单位除数，不读射手属性、射门距离/角度、门将位置或概率输入。

因此 `0x498D400` 是**比赛阶段/时间边界值提供器**，`0x4C01760` 把它写进统计/事件队列不表示它计算 xG。原先 unresolved xG value provider 的标签已纠正。

**XG_SHOT_DATA vtable 三个方法亦非公式：**
- `0x1B6490)：refcount release/free；
- `0x28D6F60)：0x38-byte clone/copy constructor，复制六个 qword 并设置 vtable；
- `0x28D6FB0)：返回 type ID 2。
- 定位球 attempt/outcome vtable 方法 `0x42DDC80)、`0x28D6E30) 也是 release/pool cleanup callbacks。

详见 ShotEvent_XGBoundary 技术报告 Section 10，报告更新 Commit `e8d69ac6eb5449928036c0e29d0352e08eab44e8`。

**修正后的研究方向：**不再花时间反编译事件析构/复制/type getter 作为计算公式；下一轮从 ball state/ball-slice simulation、踢球速度与轨迹、射手-球接触、门将拦截/扑救、球门线穿越判定和真正 shot-zone numeric scorer 追结果。


## 2026-11-28：Run #17 确认目标 tick 推进请求由 match 事件/订阅路由器分派

### Workflow / Artifact

- Movement Commit Run #17：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46138896866)，success。
- Artifact：15260667174，1,094,290 bytes；SHA-256 7d6e1b7f44555e997e835673430bc29159c3d7a2afecd45e3e88436406fb7191。
- 原生扫描 33 targets、144,876 runtime function rows、6,172 candidate functions decoded、19,815 confirmed CALL/JMP/Jcc sites、36 static pointer hits。
- Ghidra 找到并反编译 0xE5C4C0，该函数以两个 call site 调用 0x28C1020。

### 0xE5C4C0 的真实作用

这是一个 match 事件/订阅对象路由器，而不是最顶层 match simulator：
- 从消息结构 param_2+0x0C 读取 message type；
- 遍历 param_1[1]..param_1[2] 已注册对象数组，按 entry 的 +0x140 对象 ID 匹配消息 param_2+0x10；
- 匹配后管理引用计数，并根据消息类型路由到不同 handler；
- message type 0x6D75636D 在 site 0xE5C70C 调用 0x28C1020(lVar10, *(param_2+0x20))；
- message type 0x73637373 在 site 0xE5C79F 经 subtype bitmask 过滤后调用 0x28C1020(lVar10, iVar4)；
- 同一函数也路由 0x28C1C20、0x28C1E60、0x28C1FB0、0x28C2100、0x28C4250 等处理函数。

因此当前已确认的推进链上再多一层：
0xE5C4C0（match 消息/订阅路由）→ 0x28C1020（按目标 tick 推进）→ 0x47C5350（状态机）→ state 2 的 0x42D3910 → 0x2AFB290（球员运动记录/缓存位置更新）。

原生静态指针扫描还发现：
- .text section RVA 0x55B5484 有 module-relative pointer → 0x28C1020；
- .xcode section RVA 0x18249DDC 有 module-relative pointer → 0x28C1020。
这可能属于消息表/调度结构，尚未解析，不能写成额外直接调用。

详细报告：[TickEventRouter Run #17](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_TickEventRouter_Run17_20261128.md)，Commit f9c8f90e7efe88ab7a128dd3eac789a7f022fd6c。

### 新增独立的 native simulator / ball physics 定位工作流

此前 simatch::MATCH::play 出现在 native DLL 的字符串审计结果中；package audit 的目标词还包含 iterate_one_slice。这提供了比 Unity FM.Match.Ball 视觉 API 更直接的 native 引擎定位线索。

新增：
- scripts/engine_analysis/scan_native_engine_string_xrefs.py：精确定位 match/ball 相关原生字符串，扫描 RIP-relative code refs 与静态 VA/RVA pointers，映射到 PE .pdata 函数边界。Commit e11fd8e0314f951dceea1bc2a5d843dcd3299f9c。
- scripts/ghidra/DecompileMovementXrefFunctions.java：将 MATCH::PLAY、MATCH_BALL、ITERATE_ONE_SLICE 和 match tick event router caller 设为最高优先级。Commit d8da8e2cba8c5713b16c84753d0fa7041fdc54a5。
- Workflow：[Native simulation entry and ball physics Run #1](https://github.com/eslaulau/FM27-Exporter/actions/runs/46139378029)，独立 concurrency group，当前 queued/running。

本轮目标是把 simatch::MATCH::play、MATCH_BALL::iterate_one_slice、match_ball_path 和球速/球位/门将/球门线相关原生字符串引用，映射到真正的 native caller 函数，再反编译其实际公式。字符串命中本身不视为物理公式证据。

### 下一轮优先顺序

1. 取回 Native simulation/ball physics Run #1，核对 MATCH::play 和 iterate_one_slice 的字符串 xref 对应函数；
2. 继续找 0xE5C4C0 的上游消息投递者/生产者，直到能确认目标 tick request 的最上层来源；
3. 以 MATCH_BALL / ball velocity / ball position 真实读写者为锚，定位每 slice 的球状态积分、接触/碰撞、门将拦截和越线结果；
4. 同步对照 0x5DBD0 与 0x61660/0x19EDD0/0x3E4E0 的同一 player pointer、tick 和 sample index，确认候选运动记录如何被状态机消费。



## 2026-11-28：Native Ball Trace Run #1 — false-positive cleanup and high-value player spatial calculator

### Ball/match string trace result

- Native simulation / ball trace Run #1：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46139378029)，success。
- Artifact `15261181409`，940,341 bytes；SHA-256 `477bb0ad2df628bbced01cbb062a7af1caa53ba49c7837c0d6c3a56bf02e67b1`。
- String scan：13 target terms, 37 string hits, 89 RIP-relative code xrefs, zero static data-section string pointers.
- `MATCH_BALL::iterate_one_slice` at RVA `0x5205224) and `iterate_one_slice` at `0x5205230) have no direct code xrefs in this build; no method body has been identified from that string.
- `simatch::MATCH::play` at `0x4F93A46) has one reference at `0x47C57FA) inside the `0x47C5350) state machine's assertion/debug branch; this is not the MATCH::play implementation.
- `match_ball_path` at `0x4DEFB48) is referenced from `0xBA0690), a 40,777-byte settings registry initializer; it's a configuration key, not physics.
- `ball_position` and `ball_velocity` strings have no code xrefs.
- Therefore **no true ball-slice integrator, ball velocity solver, collision, goalkeeper save, or goal-line result function has yet been confirmed**.

### Main value from this run: 0x4769EB0 spatial candidate generator

RVA `0x4769EB0), body 41,653 bytes, currently has a high-confidence player spatial/directional candidate generation role:
- reads player current XY `+0x140/+0x144);
- creates a relative vector to a slot-dependent tactical reference in associated team/match data around `+0x153F8 + 0x1A0 + slot*0x60);
- quantizes normalized geometry with `0x1858B6748) (360-unit angle domain);
- reads match tick `+0x154EC) and invokes time-indexed history helper `0x47BA760);
- uses deterministic pseudo-random state update `state * 0x5851F42D4C957F2D + increment);
- combines direction/radius lookup `0x185890D98) to build many candidate offsets;
- evaluates candidate points through `0x47797E0`, `0x47643B0), `0x4746E70), `0x4748AD0), `0x4774360) and other helpers;
- constructs 0xD0-byte candidate records, scores with local score around `+0x1FC), stores a best candidate around context `+0x470), and appends records into a buffer around `+0x540) with count `+0x548).

The exact semantics of that 0xD0 record and the shared object at `+0x6D60/+0x6D64) are still unresolved. The MATCH_BALL type-name reference does not on its own prove this is a ball physics function.

### 0x47797E0 trajectory interpolation / candidate evaluation helper

- Reads player movement-history samples using ring metadata around `+0x160/+0x170/+0x180), current index `+0x200), sample time `+0x208), interpolation fraction `+0x204).
- Samples are 0x20-byte stride, with current/next tick interpolation.
- Uses match tick `+0x154EC), computes Euclidean distance and angle with `0x1858B6748), and writes an angular-difference field around its output structure `+0x70).
- Reads associated coordinates from `+0x6D60/+0x6D64), but pointer identity is not proven.

Classification: time-indexed position interpolation / trajectory evaluator, called by `0x4769EB0); not a confirmed ball-state integrator.

### 0x48DAFB0 tactic/phase movement candidate gate

- Reads player current XY `+0x140/+0x144), movement state `+0x1BB4), movement candidate record `+0x1BB0) via `0x48B2CD0), role/phase records `+0x1350/+0x1278), match phase `+0x1556A), tick `+0x154EC), side/orientation.
- Uses tactic/PI flag words from `param_1+0x4D4) or `+0x49E), with many masks including `0x4000`, `0x3323`, `0x3FE0`, `0x60`, `0x7C`; these are not yet all mapped to specific PI/role UI labels.
- Applies match-state, time-window, spatial-distance, opponent/player relationship and boundary conditions.
- Writes eligibility/reason flags into caller output `param_5+0x40), including `0x1000`, `0x20080`, `0x20180).

Classification: player movement/action candidate role/phase/tactic eligibility gate. This is the clearest current path connecting tactical flags to spatial action candidate acceptance, but exact enum meanings remain to be mapped.

### Other high-priority behavior candidates

- `0x48CF7A0` (42,965 bytes): position/phase behavior gate, many position/tick fields.
- `0x48B2CD0` (15,359 bytes): candidate movement-record filter, reads `+0x23E0), phase and OOP fields.
- `0x48BC3F0` (21,028 bytes): role/tactic/slot spatial processing, reads compact role IDs and slot remap.
- `0x4785150` (22,052 bytes): phase/movement state helper.

Detailed report: [PlayerSpatialBehavior Run #1](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_PlayerSpatialBehavior_Run1_20261128.md)，Commit `b506a902a3d53dffc3bc0f51ccca236ca970804d`。

### New focused behavior workflow

- Workflow：[Player Spatial Behavior Run #1](https://github.com/eslaulau/FM27-Exporter/actions/runs/46139910958)，currently running.
- It scans CALL/JMP/static pointer references to `0x4769EB0)、`0x47797E0)、`0x4785150)、`0x48DAFB0)、`0x48CF7A0)、`0x48B2CD0)、`0x48BC3F0)、`0x47BA760)、`0x19EDD0)、`0x3E4E0)、`0x47E44C0)、`0x48A6E20)、`0x4863C40)、`0x4911C10) and decompiles their prioritized callers.
- Script commit for caller priority: `64c38553b6e7edbb68bc7baf140bc7873b2abc42`; workflow commit `b3ede20d97ee78ed948d5108bff71a71b8116e0c`.
- The new workflow is dedicated to connecting spatial candidate generation to role/phase/PI gates and subsequent action output; no extra full-package string sweep.



### Player Spatial Behavior Run #1：已找到方向候选生成与角色/PI 门控的直接调用关系

- Workflow：[Player Spatial Behavior Run #1](https://github.com/eslaulau/FM27-Exporter/actions/runs/46139910958)，success。
- Artifact：`15261213098`，849,111 bytes；SHA-256 `1000bf61b02f76661f6d9f62717aabe44655252637175e8885e3664439a0979b`。
- Ghidra 反编译 32 个优先 caller functions；原生 CALL/JMP scanner 输出 14 个目标的直接调用与静态引用。

**A. 方向候选生成链：**
- `0x475E750 → 0x4769EB0)，site `0x47610D0)；
- `0x4769EB0 → 0x47797E0)，sites `0x476ED9D)、`0x4770B8E)。

`0x475E750` 会先检查 player `+0x23DB)、active phase records `+0x1350/+0x1278)、MATCH `+0x1556A/+0x154EC) 与多个 flag/mode 值，再遍历 player/target references，进行 pitch-side/time-window/distance 约束；条件满足时调用 `0x4769EB0)，将返回的 candidate-success byte 合并到本轮结果。候选生成器不是孤立的数学函数，而是在 phase/tactic-aware player decision loop 中执行。

**B. 角色/PI/空间资格门控链：**
- `0x487BFE0 → 0x48DAFB0)，site `0x487C07B)；
- `0x487BFE0` 同时调用 `0x48B2CD0)（movement-record filter）及 `0x48B68D0)（role/tactic spatial processor）。

`0x48DAFB0` 读取 active phase record、player current XY `+0x140/+0x144)、movement state `+0x1BB4)、MATCH phase `+0x1556A)、tick `+0x154EC)，并应用 role/PI flag masks、时间窗、空间距离及边界条件；再调用 `0x48B2CD0) 过滤/构建候选 movement record，最后设置调用者的候选/资格结果位 `param_5+0x40)。

**C. 角色/战术空间处理的上游扇入：**
- `0x48B68D0 → 0x48CF7A0)，site `0x48B6B2A)；
- `0x48B68D0 → 0x48BC3F0)，site `0x48B6AC4)；
- `0x48CF7A0 → 0x48BC3F0)，site `0x48D74BF)；
- `0x48B68D0) 的 direct callers 包括 `0x483CDD0)、`0x4850710)、`0x4856010)、`0x4864AB0)、`0x487BFE0)、`0x48EFBC0)、`0x497DC20)。

这表明 role/tactic spatial processor 是多条球员行为分支共用的处理节点；下一轮重点追它从候选 builder、角色分派器和 match tick 取到的参数。

详细报告：[PlayerSpatialBehavior Run #1](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_PlayerSpatialBehavior_Run1_20261128.md)，最新报告更新 Commit `f093fd2b8be3d8d040fe158d45335d15ccc99357`。

### Player Spatial Behavior Run #2：沿直接调用者继续向上追

- Workflow：[Run #2](https://github.com/eslaulau/FM27-Exporter/actions/runs/46140237314)，当前 Ghidra 反编译运行中。
- 新加精确 targets：`0x475E750)、`0x487BFE0)、`0x48B68D0)、`0x4856010)、`0x4865900)、`0x483CDD0)、`0x4850710)、`0x48EFBC0)、`0x497DC20)。
- 目标：确认方向候选生成和 role/PI spatial gate 分别由哪条 match/player/tick pipeline 进入；确认输出如何流到 `0x61660)、`0x4911C10) 或 `0x2AFB290) 的位置状态更新。未做全量扫描。



### 战术指令位掩码初步映射：native gate ↔ managed PlayerInstruction enum

在同一包的 `il2cpp/dump.cs`（TypeDefIndex 248）中，`PlayerInstruction` 枚举为 0–42。native movement gate 从 active phase records `MATCH_PLAYER+0x1350/+0x1278` 读取大块 bit mask。

此前独立 native 函数已验证：
- `PI_TAKE_FEWER_RISKS=4) ↔ `0xA79A0` 检查 bit `0x10`；
- `PI_CROSS_OFTEN=5)、`PI_CROSS_LESS_OFTEN=6) ↔ `0xA7D20` 检查 mask `0x60)；
- 另有 ID 2 的直接关联证据。

因此当前 spatial gate 的 mask 可以按位拆解为候选 instruction IDs：
- `0x4000` → bit14 → `PI_DRIBBLE_LESS)；
- `0x3FE0` → bits5–13 → Cross Often/Less Often、Cross From Deep/Byline、Near/Far/Centre/Target Man、Dribble More；
- `0x3323` → bits0,1,5,8,9,12,13 → PI_NONE、Pass Shorter、Cross Often、Cross From Byline、Near Post、Target Man、Dribble More；
- `0x7C` → bits2–6 → Pass More Direct、Take More/Fewer Risks、Cross Often/Less Often；
- `0x60` → bits5–6 → Cross Often/Less Often。

其中 4/5/6 位有独立 native gate 验证；ID2 有先前相关验证；其他位目前为“按同一 bitset 表示推导”的强假设，需要 Run #2 反编译具体分支确认字段身份后才升级为最终结论。详细映射已写入 PlayerSpatialBehavior 报告 Section 9。

**战术意义边界：**现在能把一部分 native movement gate 的掩码候选对到具体个人指令枚举，但尚未证明对应指令会提高某种跑位/进球表现；必须继续追该位如何影响候选生成和输出，再用模拟/赛季数据验证。


### Player Spatial Behavior Run #2：候选状态更新层与角色/PI门控连接已闭合到上层分派器

- Workflow：[Player Spatial Behavior Run #2](https://github.com/eslaulau/FM27-Exporter/actions/runs/46140237314)，success。
- Artifact：15260639050，1,170,685 bytes；SHA-256 d0e7b5065e1447d340b1d5465787e70461e918a05dafdf50e1bb814cf7da8c62。
- 60 个 caller 函数完成反编译。

A. 方向候选分支的上游：
- 0x474F370 → 0x475E750，site 0x475A86A。
- 0x474F370（23,417 bytes）先准备 player/related-player、active phase PI record、MATCH phase/tick、player current XY、slot tactical anchor、到 reference point 的距离、time window 和 opponent/teammate context，再调用方向候选 dispatcher 0x475E750。
- 0x475E750 进一步调用 0x4769EB0；因此这是先由 player/tactic/spatial/time 条件生成输入上下文，再执行方向/距离候选计算的真实调用链。

B. Candidate-state update loop：
- 0x148310 → 0x4865900，site 0x14845C；
- 同 loop 的 alternate path 调用 0x485CA40 和 phase refresh helper 0x800C40。

0x148310 根据 candidate state helper 0x8EA3A0 返回的 state code (2/3/4) 和 active phase record +0x1278/+0x1350 的 bit 0，选择标准 candidate builder 0x4865900 或 alternate builder 0x485CA40。state 3 还清除 MATCH_PLAYER+0x23D4 bit 4 并调用 0x800C40 刷新 phase/tactical state。

C. 0x4865900 是完整候选状态 builder：
- 调用 0x487BFE0 两处，后者又调用 0x48DAFB0 角色/PI/空间资格 gate；
- 调用 0x4873400 OOP candidate filter、0x4874AC0 phase candidate processor、0x496F840 candidate arbitration；
- 还调用 0x48B2CD0 movement-record filter、0x489DEA0 per-player candidate update、0x48ACFD0 candidate acceptance/output 等，以及 history/space helper；
- 0x4856010 和 0x148310 都直接调用 0x4865900。

这证明 role/PI/phase gate、OOP candidate filter、phase candidate processor、candidate arbitration、movement-record filter 被一个候选状态 builder 协同组织，而非彼此无关的孤立函数。

D. 共享角色/战术空间 helper 具有多个行为分支 caller：
- 0x487BFE0 callers：0x4865900（两处）、0x487BBD0、0x4928A90、0x0A7080；
- 0x48B68D0 有多个直接 callers，包含 0x487BFE0、0x48B2CD0、0x483CDD0、0x4850710、0x4856010、0x4864AB0、0x48EFBC0、0x49059D0、0x4911C10、0x497DC20 等。

详细报告：[PlayerSpatialBehavior Run #1, Sections 10–11](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_PlayerSpatialBehavior_Run1_20261128.md)，最新报告更新 Commit e6f93978656a291f58319f38dff4b52b8204f060。

当前两条空间行为支路：

text:

0x474F370 tactical/player/time/spatial context builder
  → 0x475E750 phase-aware directional dispatcher
  → 0x4769EB0 direction/distance candidate generator
  → 0x47797E0 time-sample interpolation / angular evaluator

0x148310 candidate-state update loop (states 2/3/4)
  → 0x4865900 central candidate-state builder
      → 0x487BFE0 role/PI/phase movement gate
          → 0x48DAFB0 eligibility
          → 0x48B2CD0 movement-record filter
          → 0x48B68D0 role/tactic spatial processor
      → 0x4873400 OOP candidate filter
      → 0x4874AC0 phase candidate processor
      → 0x496F840 candidate arbitration
      → history/action/acceptance helpers
  → alternate branch 0x485CA40

两条支路都能读到比赛时间、阶段和球员空间信息，但方向候选 0xD0 记录何时被接受并变成 MATCH_PLAYER+0x1BB0/动作输出还未完全证明。下一轮只追 0x474F370、0x148310、0x4856010 的直接 caller，及 0xD0 记录 copy/accept 的共享 player pointer，不重复全量扫描。


### 重要新增：0x48B68D0 的角色/职责 compact ID 直接改变空间计算数值

Run #2 的 0x48B68D0 伪代码中，读取 param_1[0x22D] 指向结构的两个整数：
- +0x8：值 0x10 或 0x31；
- +0xC：值 0x5F 或 0x5E。

这四个值与此前由 native mapper 0x104760 明确解码的 IP role/duty compact-ID map 精确吻合：
- role 0x10 = BallPlayingGoalkeeper（带球门将）；
- role 0x31 = NoNonsenseGoalkeeper（清道夫门将）；
- duty 0x5F = AttackDuty（进攻职责）；
- duty 0x5E = SupportDuty（支援职责）。

**数值计算效果：**
- 默认一个基准空间距离参数为 10.973；
- role 0x10（带球门将）分支把该基准改为 5.4864；
- role 0x10 或 duty 0x5F（进攻职责）会进入专门的候选距离/半径分支；
- role 0x10 与 role 0x31 还分别选择不同的常数系数；
- duty 0x5E（支援职责）选择另一支基准空间系数；
- 之后系数与候选/参考点的空间距离相乘，再结合 0x185890D98 方向/距离查表生成向量，叠加到候选四分量输出；
- 同一分支还受 MATCH phase +0x1556A、side/orientation +0x15560/+0x15550/+0x15428、tick +0x154EC 和候选坐标影响。

这证明该共享空间计算并非仅用 role/duty 做准入判断；role/duty compact ID 会改变候选空间偏移的数值系数。当前例子明确覆盖门将角色和部分职责，不能推广为所有前场/后卫角色均采用同一规则。下一轮应追 param_1[0x22D] 的结构来源，并扩大到四后卫 IP 的角色/职责 compact ID 组合。

详见 PlayerSpatialBehavior 报告 Section 12，最新更新 Commit c01828a8e66c75a7aafa35c674fb3d44b43de672。



### 角色/职责字段对象身份进一步确认：MATCH_PLAYER+0x1168

Run #2 将 0x48B68D0 的角色/职责分支与真实 MATCH_PLAYER 对象连接起来：

- 0x487BFE0 的第一个参数是 MATCH_PLAYER（同函数读取 +0x1350/+0x1278 active phase records、+0x23E0 候选资格门、+0x1BB0 movement record、+0x140/+0x144 当前 XY）。
- 该函数把相同的 param_1 直接传给 0x48B68D0。
- 0x48B68D0 读取 param_1[0x22D]，即 MATCH_PLAYER+0x1168 指针；再读取这个对象 +0x8 与 +0xC。
- +0x8 中的 0x10/0x31，与 mapper 0x104760 的 IP role compact IDs 完全对应 BallPlayingGoalkeeper / NoNonsenseGoalkeeper。
- +0xC 中的 0x5F/0x5E，与 IP duty compact IDs 完全对应 AttackDuty / SupportDuty。

因此当前可以把 MATCH_PLAYER+0x1168 暂命名为 role/duty context pointer，其中 +0x8 为 role compact ID，+0xC 为 duty compact ID。其精确分配/初始化 writer 尚未定位，类名仍未知。

这使角色/职责数值几何路径有了强对象身份：role/duty 与 phase record、movement record、candidate gate、current XY 都来自同一个 MATCH_PLAYER 上下文，而不是无关对象的偏移碰撞。报告新增 Section 13，Commit abdc619db57f7133f9ccb608ae9e6c40cc420f95。

下一轮优先找 MATCH_PLAYER+0x1168 的写入/复制函数，统计四后卫 IP、防守中场、边后卫/翼卫、中前场角色在 0x48B68D0 中触发的不同常数/几何分支。


### Player Spatial Behavior Run #3：确认候选接受后实际写入 MATCH_PLAYER+0x1BB0

- Workflow：[Player Spatial Behavior Run #3](https://github.com/eslaulau/FM27-Exporter/actions/runs/46140745259)，success。
- Artifact：15260849168，1,331,577 bytes；SHA-256 2b3a8cff222d17fddc12a14980c08a0d34e3ec851be2f95234c0b75c4c6c6027。
- Native scan：33 targets、144,876 runtime functions、320 decoded candidates、909 confirmed CALL/JMP sites、33 static pointer hits；Ghidra decompiled 68 selected callers。

**A. 同一 match tick 内的调用边**
- 0x5DBD0 → 0x61660：sites 0x5E050、0x5FC1C；
- 0x61660 → 0x48ACFD0：site 0x6180D；
- 0x48ACFD0 另有来自 0x4865900、0xB1370、0xB8700、0x48ABB00、0x4917C20、0x498E580 的多处直接调用，是共享 candidate acceptance/output helper。

**B. 0x61660 的实际写入已从伪代码确认**
1. 根据双方 team 的有效时间窗与当前 match tick +0x154EC 选择 player 对象 lVar10；
2. 初始化一个栈上 0xD0-byte candidate/result record；
3. 调用 0x48ACFD0(player, candidate/phase context, history/time context)；
4. 返回值为 -1 时，本分支不提交；
5. 返回值不为 -1 时：
   - 计算 360-unit wrapped direction；
   - 取方向/偏移表 0x185890DA0 调整候选 XY 与辅助向量；
   - 调用 0x47F2120 和 0x4707AA0 进行空间/历史后处理；
   - 将完整 0xD0 bytes 复制到 MATCH_PLAYER+0x1BB0；
   - 写 MATCH_PLAYER+0x1C64 = 0x72；
   - 写 MATCH_PLAYER+0x1C44 = accepted candidate index；
   - 更新 MATCH+0x15450 + (index % 0x1E0) 环形计数。

因此现在已经直接证明：match tick candidate → acceptance helper → postprocess → persistent MATCH_PLAYER movement record。不再只是字段共现或函数名推断。

**C. 候选生成和记录提交的两条分支**
- 方向/几何支路：0x474DE70 → 0x474F370 → 0x475E750 → 0x4769EB0 → 0x47797E0；
- tick 接受/提交支路：0x5DBD0 → 0x61660 → 0x48ACFD0 → (+0x47F2120 / 0x4707AA0) → MATCH_PLAYER+0x1BB0；
- 中央状态 builder 也会调用共享 acceptance helper：0x4865900 → 0x48ACFD0；
- 0x4856010 会调用 0x148310 和 0x4865900。

**证据边界：**0x61660 的 0xD0 record 与 0x4769EB0 的候选 record 大小相同、语义域相符，但还没有直接证明两者是同一条数据指针/同一份记录；要继续看 0x48ACFD0 本体、输入输出和共享 buffer 来源，不能提前合并为一条链。

详细报告：[PlayerSpatialBehavior Run #1 Sections 14–15](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_PlayerSpatialBehavior_Run1_20261128.md)，报告更新 Commit 3148d3a42efaf9abdf8bc6c530499fe42ed3f5e4。

### 角色/职责对象与 acceptance helper 的下一轮目标
- 已确认 MATCH_PLAYER+0x22D0..+0x22DF 是 IP role/duty 16-byte block；+0x22D8=IP role compact ID，+0x22DC=IP duty compact ID。
- 已证明这些 compact IDs 会改变 0x48B68D0/0x48EFBC0/0x48BC3F0 的空间几何分支。
- 下一轮定位 +0x22D0 整块/其两个整数的写入者，追溯 role/duty 设置进入球员对象的来源。+0x1168 不再视为 role pointer。
- 同时直接反编译 0x48ACFD0，明确 -1 拒绝条件、返回 index 语义、候选结构字段读写，以及其是否接受/复制 0x4769EB0 产生的候选。



### Run #4：直接解码候选接受器，并追 MATCH_PLAYER+0x1168 写入者（进行中）

本轮只解决两个仍未闭合的输入/输出点：

1. **共享候选接受器本体**
   - 新增 Ghidra exact-target seed script：scripts/ghidra/DecompileNativeTargetSeeds.java；
   - 直接从 PE Exception Directory 定位并反编译 0x48ACFD0，输出接受条件、-1 拒绝路径、返回 index 的语义及读取/写入的 0xD0 record 字段；
   - Script commit：fcc43a51e921b71f919d0110b0b445b349691ba8。

2. **角色/职责 context pointer**
   - 在 scripts/engine_analysis/scan_native_match_player_fields.py 中加入 MATCH_PLAYER+0x1168，标签 MATCH_PLAYER_ROLE_DUTY_CONTEXT_POINTER；
   - 扫描它的所有读/写指令，并按 .pdata 函数边界反编译 writer/initializer；
   - Scanner commit：46a74808e1e016ff91280c1be089c0949e40b8ac；
   - 将该字段访问函数提升到 Ghidra decomp 优先级最前，commit：f9ee949ab495af39ebbe3d06214ca031a6188dab。

对应 Player Spatial Behavior Run #4：
- Workflow：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46141386961)，已运行到 MATCH_PLAYER+0x1168 字段扫描步骤；
- Workflow wiring commit：1ddf7b40a89ff5eec420544a3f71d95feacca8d0；
- 后续以该轮 Artifact 为准。其他由共享脚本变化触发的外围 workflow 不代替本轮结论。

本轮预期输出：
- 0x48ACFD0 的完整伪代码与 incoming callers；
- MATCH_PLAYER+0x1168 的读/写引用表、写入函数列表及初始化路径；
- 对已确认的角色/职责数值几何分支，补齐结构身份和写入来源。


### 四后卫相关 IP 角色的更多 native 分支：0x48B68D0

重新扫描 Run #2 的 0x48B68D0 伪代码，并与 Run #54 包内 native converter 0x104760 产生的 IP compact-ID 表对照，发现该函数还显式检查以下角色：

- 0x12 = AdvancedCentreBack（进阶中后卫）：active phase record bit 0x10 置位时，进入 0x4814870 专门 helper 分支；
- 0x30 = InsideFullBack（内收边后卫）：在 phase-record mask 0x60 清零且其他组合条件满足时，进入专门分支；
- 0x23 = HalfBack（半后卫/拖后中场角色）：在 active flag word 的高位/符号位条件满足时触发专门分支；
- 0x2F = WideCentreBack（宽中后卫）：在 auxiliary context/role 条件成立时，被显式排除于一个候选分支；
- 0x10 = BallPlayingGoalkeeper（带球门将）：已量化出 10.973 → 5.4864 基准几何距离变化，并走专用系数表；
- 0x31 = NoNonsenseGoalkeeper（清道夫门将）：选择与 0x10 不同的几何系数表。

0x12/0x30/0x23/0x2F 的 compact ID 与角色名来自已验证的 native mapper 0x104760，不是按数值猜测；但这些角色目前只确认了专门控制流分支，尚未解出它们的具体偏移系数/方向变化。量化数值仅对 0x10 门将分支有直接证据。

这表明共享空间 processor 确实针对进阶中后卫、宽中后卫、内收边后卫、半后卫等四后卫/双后腰相关角色做差异化处理。暂时不能说哪个角色最强；下一轮要抽取各分支具体修改的向量分量、距离阈值、方向/样本参数，再用本地比赛引擎验证。

详细记录见 PlayerSpatialBehavior 报告 Section 15，更新 Commit cca1b44b66c10a76824a28c80b4e67e9a351a07e。


### 角色专属距离阈值新增：0x48EFBC0 / 0x48BC3F0

从 Run #2 伪代码进一步确认：

**0x48EFBC0**
- 读取 MATCH_PLAYER+0x22D0 role/duty block 中的 +0x8，即 MATCH_PLAYER+0x22D8 IP role compact ID。
- 识别 0x21 FreeRole、0x23 HalfBack、0x33 PlaymakingWingBack、0x2C InsideWingBack、0x10 BallPlayingGoalkeeper、0x31 NoNonsenseGoalkeeper。
- 在一条角色门控路径中，基础距离参数为 35.0；role 0x10（带球门将）改为 45.0；role 0x31 走独立特殊路径。
- 随后的 pitch anchor 距离比较又单独使用 15.0（role 0x10）与 30.0（非 0x10）两档。
- 35/45 与 15/30 是同一 role-gated path 内的不同比较阈值，不能合并叫作一个移动半径。

**0x48BC3F0**
- 从 +0x22D8 role compact ID 上下文明确检查：
  - 0x12 AdvancedCentreBack（进阶中后卫）；
  - 0x16 BoxToBoxMidfielder（全能中场）；
  - 0x2E BoxToBoxPlaymaker（全能组织核心）；
  - 0x18 WideCentralMidfielder（宽中场）。
- 0x12 有专门 mode/slot branch；0x16 与 0x2E 进入相关的侧向/槽位条件分支；0x18 选择 fVar15 的附加常量分支。
- 函数使用球队半场/场地宽度和槽位参考点计算，属于角色敏感的战术空间几何，不是 UI 显示逻辑。

当前已在多处原生计算函数明确看到四后卫相关角色：Advanced Centre-Back、Wide Centre-Back、Inside Full-Back、Inside Wing-Back、Playmaking Wing-Back、Half-Back，以及两种门将角色；其中已量化的数值参数目前主要集中在门将分支。普通 Full Back、Wing Back、Advanced Wing Back 仍需在其他函数/caller 中单独搜索。

详见 PlayerSpatialBehavior 报告 Section 16，更新 Commit e93f40b7af061d5b12be5d23eee70dad033f23e4。


## 2026-11-28 Run #4 完成：接受器解码、角色/职责块布局纠正

### Run #4 Artifact

- Workflow：[Player Spatial Behavior Run #4](https://github.com/eslaulau/FM27-Exporter/actions/runs/46141386961)，success。
- Artifact ID：15261584965；name FM27-Player-Spatial-Behavior-Trace；size 2,247,462 bytes。
- 精确 Ghidra seed pass 成功定位并反编译 0x48ACFD0：body 3,219 bytes / 700 instructions；incoming references 22。
- +0x1168 字段扫描：144,876 runtime function entries；1,607 candidate functions；扫描 1,601 个；10,667 field references / 1,060 unique functions。

### A. 0x48ACFD0 的实际作用：时间/历史样本候选解析与输出构造

0x48ACFD0 输入包括 player、candidate/phase context、time-indexed history context、mode flags、match candidate/time buffer、player movement-record base，以及一个 0xD0-byte output record。

内部首先调用 0x782B90 更新/校验 player movement context，再调用 0x48ADC70 尝试获取已准备的 candidate record。若 helper result flag 非零，就把位置、向量、方向、时间字段复制进输出记录并返回 helper 给出的 index/value。

否则根据 MATCH tick +0x154EC、param_3 的时间窗口/历史样本有效性筛选；计算和 MATCH_PLAYER+0x23C0 相关的动态时间/距离阈值，并调用 0x494AA30 解析时间索引候选；其他分支读取/插值历史样本、解出 360-bin direction，并填充 0xD0 输出记录。

常见失败结果为 -1；成功值被调用者用作候选/样本索引或时间 key。当前没有证据把该返回值认定为评分分数。

### B. 0x61660 对 0x48ACFD0 的精确调用参数

在 machine CALL site 0x6180D：
- RCX = selected MATCH_PLAYER；
- RDX = candidate/phase context param_2；
- R8 = history/time context param_3；
- R9D = 0x290C0；
- stack arg5 = 0；
- stack arg6 = MATCH+0x12D40；
- stack arg7 = MATCH_PLAYER+0x1BB0；
- stack arg8 = local 0xD0 output record。

0x290C0 置位 bits 6、7、12、15、17。此模式下 bit 0x40 已置位，0x6000 mask 未置位；高位分支启用，再由 param_2+0x50 bit2 决定是否进入有界坐标的特殊历史样本路径。

返回 -1 时不提交；非 -1 时，0x61660 对输出向量做后处理、调用 0x47F2120 和 0x4707AA0，再将 0xD0 bytes 写入 MATCH_PLAYER+0x1BB0，并写 +0x1C64=0x72 和 +0x1C44=返回索引。返回值是用于提交的候选/样本 index 或 time key，不是已证实的移动评分。

### C. 关键字段解释纠正：IP role/duty 在 +0x22D0 block，不是 +0x1168 指针

0x48B68D0 的 Ghidra signature 将 param_1 声明为指向 16-byte record 的指针，因此 param_1[0x22D] = base + (0x22D * 16) = base + 0x22D0。
- +0x8 读取的是 MATCH_PLAYER+0x22D8：IP role compact ID；
- +0xC 读取的是 MATCH_PLAYER+0x22DC：IP duty compact ID。

此前把 param_1[0x22D] 误读为 8-byte pointer 索引，错误地推导成 MATCH_PLAYER+0x1168 指针。该解释已作废。+0x22D0 是 16-byte role/duty data block，不是 pointer。

### D. +0x1168 字段扫描的边界

Run #4 共得到 10,667 个 +0x1168 displacement references，但多个写入命中是 RBP-relative stack temporary：
- 0xF09300 将 param_1+0x3F8 写到本地栈结构 +0x1168；
- 0x2AF29D0 将 +0x1168 用作局部索引/计数；
- 0x2B1C9E0 和 0x4214F60 的 +0x1168 也在 RBP-relative stack frame；
- 0x7F9180 将其第一个对象参数的 +0x1168 清零，但对象类身份尚未确定。

因此 +0x1168 已重命名为 MATCH_PLAYER_FIELD_1168_UNRESOLVED，不能用这些同偏移命中当作 role/duty pointer writers。

### E. 下一轮重定向

- 字段扫描器将 +0x1168 标为 unresolved，并新增 +0x22D0 标签 MATCH_PLAYER_IP_ROLE_DUTY_CONTEXT_BLOCK：commit 5748a44047c753e838af9049ca8b50f4a72b3062。
- Ghidra caller priority 增加 +0x22D0 block writer：commit f575c8925f01cc2258179a1bb26b22bc34ea9c02。
- 精确 seed 增加 0x48ADC70、0x494AA30、0x98CE50、0x98C940、0x47BA760：commit ca9be3492eb8dfdcbbe0e07b101b4e92662cf1ca。
- Workflow 更新 path filters 与扫描阶段：commit 00dc53e9b1aa7180ad44f45ca4ee2bc0599a5435。

下一轮以 +0x22D0 整块 writer、0x48ADC70 prepared candidate builder 和 0x494AA30 sample/index resolver 为主，不重复整个引擎扫描。


### Player Spatial Behavior Run #5：接受器内部 helper + 正确 IP role/duty block writer（进行中）

- Workflow：[Run #5 Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46142217816)，原生扫描及 +0x22D0 字段扫描成功，Ghidra 反编译进行中。
- 本轮 exact seeds：0x48ACFD0、0x48ADC70、0x494AA30、0x98CE50、0x98C940、0x47BA760。
- 角色/职责字段扫描新增 0x22D0 作为 16-byte IP role/duty context block；保留 +0x22D8/+0x22DC 两个 32-bit ID 字段；0x1168 已改为 unresolved。
- 本轮目标：确认整块 0x22D0 的写入者（含 SIMD/16-byte copy）、0x48ADC70 的候选输出记录构造方式，以及 0x494AA30 的 sample/index resolve 规则。
- 这轮不会再追 +0x1168 的“角色指针”假设；相关旧结论已在 PlayerSpatialBehavior 报告 Section 17 和本日志的 Run #4 correction 中明确作废。


### Player Spatial Behavior Run #5：IP role/duty compact-ID 写入者与 +0x22D0 空间参数区分

- Workflow：[Run #5 Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46142217816)，success。
- Artifact：15262975293，2,489,355 bytes；SHA-256 a27a7c6804ccc6000b7ecfed29c284ef79093d5d9e50bc8c847970557eadf47e。
- 扫描统计：144,876 runtime function entries；1,612 candidate functions；1,606 decoded；10,759 memory-operand refs / 1,062 unique functions。

**A. 两个 IP compact ID 的实际写入者已找到**
- MATCH_PLAYER+0x22D8（IP role compact ID）：
  - writer 0x103A10, site 0x103BA5: mov [rsi+0x22d8], eax
  - copy writer 0x2B05590, site 0x2B058E5。
- MATCH_PLAYER+0x22DC（IP duty compact ID）：
  - writer 0x103A10, site 0x103BCE: mov [rsi+0x22dc], eax
  - copy writer 0x2B05590, site 0x2B058F2。

当前扫描没有发现其他 +0x22D8/+0x22DC 的直接写入点。0x103A10 是主要 compact-ID assignment path，0x2B05590 是 broad MATCH_PLAYER tactic-state copy/clone path。

**B. +0x22D0 是另一个空间/上下文参数，不是 role ID**
- writer 0x3AD90，sites 0x3B056、0x3B3C9；
- writer/smoother 0x3BAF0，site 0x3BC0D；
- copy 0x2B05590，site 0x2B073E0；
- 另有 RBP-relative stack hit 0x703999，不是 MATCH_PLAYER。
0x3AD90 根据 OOP slot +0x23F1 选择 TEAM+0x1820+slot*0x10 的 slot record，读取 +0x9/+0xA/+0xB 与 TEAM+0x18D0 configuration，并写出 MATCH_PLAYER+0x22D0 及邻近的 +0x22C0/+0x22C8/+0x22CC/+0x22BC 参数。
0x3BAF0 根据 team-side extension mode 与 player +0x11A4/+0x11A8/+0x11AC/+0x11B4 输入，对 +0x22D0/+0x22C0/+0x22C8 做平滑/插值。

因此布局应写成：
- +0x22D0：独立空间/上下文数值参数（精确语义待确定）；
- +0x22D8：IP role ID；
- +0x22DC：IP duty ID；
- +0x22E0/+0x22E4：OOP role/duty IDs。

**C. 下一轮精确反编译已提交**
新增 exact seeds：0x103A10（role/duty ID writer）、0x2B05590（player tactic-state copy）、0x3AD90（spatial context builder）、0x3BAF0（parameter smoother）。
Seed script commit：bf68f8f2264ab8a29452e2ab8df6281954732db0。

**D. 候选 helper 反编译结果**
- 0x48ADC70：495 bytes / 122 instructions；构建/复制 prepared candidate structure，有 0xF0-byte copy path、time-window/flags check；
- 0x494AA30：12,244 bytes / 2,522 instructions；time-indexed candidate/sample resolver，读 player/match tick、16-byte vector、history/time state 和方向表 0x1858B6748；
- 0x47BA760：1,185 bytes / 249 instructions，推进 time-indexed history samples；
- 0x98CE50/0x98C940 没有 exact .pdata function entry，这轮未由 seed script 建函数。

**证据边界：**0x48ADC70 的 0xF0 prepared candidate record 与 0x61660 的 0xD0 commit record 尚不能视为同一结构。下一轮要解 0x103A10 的参数来源/转换器调用，并明确 0x494AA30 的返回 index 和 +0x1C44 的关联。


### 战术快照 → IP/OOP compact role/duty ID 的生成机制已确认（Parameter Sources Artifact）

Run ID：46142174288，Artifact 15262341217，2,080,516 bytes；Parameter Sources 工作流 success。
本轮反编译 0x103A10（1,094 bytes）和 0x72B20（1,049 bytes），完成了 role/duty compact-ID 的来源追踪。

**A. 0x103A10：从战术快照位字段生成 IP 角色与职责**
- 参数：param_1 = MATCH_PLAYER destination；param_2 = IP tactical snapshot；param_3 = OOP tactical snapshot。
- 复制 IP snapshot records 到球员 +0x12C0/+0x12C8/+0x12E8 及 secondary/mirror +0x1278/+0x1280。
- 从 param_2[8] 读取 64-bit IP tactic flag word，保存到 MATCH_PLAYER+0x1300，并镜像到 +0x12B8。
- IP role：MATCH_PLAYER+0x22D8 = 0x104760(param_2[8] & 0x3FB7B49A90FDEFF)。
- IP duty：如果 bit34 未置位，调用 0x104760((uint)param_2[8] & 0x06E00000)；如果 bit34 置位，默认 AttackDuty 0x5F，并结合 bit23、team/player state (MATCH_PLAYER+0x298)+0x1925 和 mask 0x06200000，选择 DefendDuty 0x5B 或 SupportDuty 0x5E。
- 因此 role/duty 是从 phase/tactic snapshot 的 64-bit 位字段直接导出，不是另一个 +0x1168 指针对象。

**B. OOP compact role/duty 同样来自 OOP snapshot**
- param_3[8] 复制到 +0x13D8，并镜像到 +0x1390。
- OOP role：+0x22E0 = 0x1043B0(param_3[8] & 0x3FFBF81FFFFF)。
- OOP duty：+0x22E4 = 0x1043B0(param_3[8] & 0x0406E00000)。

**C. 0x72B20：按球员槽与 OOP extended mode 选择 team phase/slot records**
- 读取 player OOP slot +0x23F1。
- 从 TEAM+0x1938 + slot*0x48 选择基本 IP/OOP slot records。
- 以 TEAM+0x1FBC slot remap 选择 mapped records +0x1C58。
- MATCH+0x1556E/+0x15575 extended-mode 时，额外选择 TEAM+0x1978/+0x1C98 的 extended OOP records。
- 刷新球员 +0x1278/+0x1350 的 phase record，+0x12B8/+0x1300 的 IP 64-bit tactic flags，+0x1390/+0x13D8 的 OOP flags。
- 随后 0x103A10 将这些快照转成角色/职责 compact IDs，供 0x48B68D0、0x48EFBC0、0x48BC3F0 等空间行为函数直接读取。

**意义：**现在已经有完整结构链：
TEAM slot/phase tactic records → 0x72B20 选择/刷新 → IP/OOP 64-bit tactic snapshot → 0x103A10 + 0x104760/0x1043B0 → MATCH_PLAYER compact role/duty IDs (+0x22D8/+0x22DC/+0x22E0/+0x22E4) → role-specific spatial calculation branches。

详细报告：[PlayerSpatialBehavior Sections 18–19](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_PlayerSpatialBehavior_Run1_20261128.md)，当前报告 SHA 362529280e935aa9fc9240aa89572a29e7a557c9。

**下一轮重点：**
1. 扫描 0x103A10 的直接 caller，确定何时刷新角色/职责 compact IDs。
2. 精确反编译 0x104760 与 0x1043B0，将 managed role/duty 位枚举映射到 compact IDs。
3. 追每个具体 role flag / PI flag 如何影响 0x48B68D0、0x48EFBC0、0x48BC3F0 的几何系数、阈值和输出向量。


### Run #6：确认 0x103A10 的三个直接 caller，角色/职责快照刷新并非只发生在初始化

- Workflow：[Player Spatial Behavior Run #6](https://github.com/eslaulau/FM27-Exporter/actions/runs/46142736667)，success。
- Artifact：15263075801，2,502,565 bytes；SHA-256 dff69cf52cbaf16943691f6559e362b5add7a315a088d83592d9660196b595c7。
- 精确重建/反编译 0x103A10、0x2B05590、0x3AD90、0x3BAF0；0x103A10 incoming refs 为 5（4 个 CALL + 1 个 data ref）。

**0x103A10 的直接 callers：**
- 0x42F6660 → 0x103A10，site 0x42F6898；
- 0x42F72A0 → 0x103A10，site 0x42F76A3；
- 0x49812D0 → 0x103A10，sites 0x4981FBB、0x49848DF；
- data reference at RVA 0x18177E90。

这证明角色/职责 compact-ID 刷新有三个真实调用场景，而不是只在 MATCH_PLAYER 构造时赋值。下一轮将直接反编译这三个 caller。

**0x103A10 的精确输入/输出映射：**

| 输入 | 存入球员对象 | compact ID 输出 |
|---|---|---|
| IP snapshot param_2[8] (64-bit flag word) | +0x1300 / +0x12B8 mirror | +0x22D8 IP role / +0x22DC IP duty |
| OOP snapshot param_3[8] (64-bit flag word) | +0x13D8 / +0x1390 mirror | +0x22E0 OOP role / +0x22E4 OOP duty |

转换关系：
- IP role = 0x104760(param_2[8] & 0x3FB7B49A90FDEFF)；
- IP duty 若 bit34 clear，则 0x104760((uint)param_2[8] & 0x06E00000)；若 bit34 set，先默认为 AttackDuty 0x5F，并受 bit23、mask 0x06200000 和 player/team state +0x1925 影响，可选 DefendDuty 0x5B 或 SupportDuty 0x5E；
- OOP role = 0x1043B0(param_3[8] & 0x3FFBF81FFFFF)；
- OOP duty = 0x1043B0(param_3[8] & 0x0406E00000)。

**0x72B20 slot/phase refresh：**读取 MATCH_PLAYER+0x23F1 OOP slot，按 TEAM+0x1938/+0x1978 与 mapped/extended records +0x1C58/+0x1C98（每槽 0x48 bytes）刷新 player phase/snapshot fields；在 MATCH+0x1556E/+0x15575 extended mode 下切换扩展 OOP record。它刷新 +0x1278/+0x1350 phase records、+0x12B8/+0x1300 IP flags 及 +0x1390/+0x13D8 OOP flags。它与 0x103A10 的调用顺序仍待 caller 级验证。

详细报告：[PlayerSpatialBehavior Sections 19–20](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_PlayerSpatialBehavior_Run1_20261128.md)，更新 Commit b95f68009742617d70954716014124428f6acfaf。

### Run #7：角色/职责转换器与快照 writer caller 定向追踪

- Workflow：[IP/OOP Role Duty Source Run #1](https://github.com/eslaulau/FM27-Exporter/actions/runs/46143402798)，运行中。
- 精确 targets：0x104760、0x1043B0、0x42F6660、0x42F72A0、0x49812D0、0x72B20、0xF8050，以及已确认的 0x103A10/0x2B05590。
- 目标：把 64-bit IP/OOP snapshot masks 映射到具体 managed role/duty compact IDs，并确认三个 refresh caller 的执行时机。



### Player Spatial Behavior Run #7：三个角色快照刷新调用者已反编译

- Workflow：[Player Spatial Behavior Run #7](https://github.com/eslaulau/FM27-Exporter/actions/runs/46143364637)，success。
- Artifact：15262364438，2,530,496 bytes；SHA-256 4e16c5fbc93ac28760c6bbdd3f4df0853e0378e8575f039d6a4fff9b1394a139。
- 同一轮又核对了 Run #7 Role Duty Source Trace Artifact：15262966180，63,985 bytes；SHA-256 53e76e28b6a8645b126549bbbe0af22b0fe3ab4d7a91bddccb411027d14f594a。

**A. 三个刷新 caller 的执行顺序：**
- 0x42F6660 选中 side/slot 和 player 后，按 TEAM+0x1938+slot*0x48 取 IP slot record，按 TEAM+0x1FBC remap 后从 TEAM+0x1C58+mapped_slot*0x48 取 OOP record；在 site 0x42F6898 调 0x103A10(player, IP, OOP)，紧接 site 0x42F68BC 调 0x72B20，再进入 PLAYER_SPATIAL_CONTEXT_PARAMETER_BUILDER 和 0x48B68D0 等空间/行为路径。
- 0x42F72A0 在另一类 player refresh/copy 分支上，于 site 0x42F76A3 调 0x103A10(player, saved player phase records +0x1278/+0x1350)，紧接 site 0x42F76AB 调 0x72B20，之后继续进入 0x48B68D0、0x707690、0x7F2120 等运动/空间处理。
- 0x49812D0 在团队/球员 slot population loop 内两次调用 0x103A10（sites 0x4981FBB、0x49848DF），并在不同 slot refresh 分支调用 0x72B20（sites 0x4982011、0x4982243、0x4984963）；其中激活 player slot 后写 +0x23C6=1、+0x23F1=slot，再刷新空间上下文。

这证明 compact role/duty ID 的赋值/刷新紧邻后续空间行为计算，不是只在球员创建时执行一次。

### IP/OOP compact role/duty 转换表已版本化

此前 Unified Native Engine Analysis 的完整 native-score Ghidra 输出已含 converter bodies：
- 0x104760：1,374 bytes，IP role/duty primary decoder；
- 0x1043B0：890 bytes，OOP role/duty secondary decoder。

这两个函数没有单独 PE .pdata 条目，但其完整函数体已在 unified native-score trace 中解出，并由 derive_role_duty_compact_ids.py 生成 104-row exact mapping table。专门 workflow 的首次 fallback 不应被当作完整函数体：其 37/50-byte truncated output 见下文已明确作废。

新增版本化映射文件：
- [FM27_27.1.1_RoleDutyCompactIds_20261128.tsv](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_RoleDutyCompactIds_20261128.tsv)
- Commit：aa1d6bc3cf2bb41a06e9a6921a9a577e1bbea3fa。

**关键转换规则：**
- IP role：0x104760 对 mask 中的单一角色位做精确匹配；返回 IP compact ID 0x01..0x33（no-role 0），未识别组合返回 0。
- IP duty：Defend 0x200000→0x5B；Stopper 0x2000000→0x5C；Covering 0x4000000→0x5D；Support 0x400000→0x5E；Attack 0x800000→0x5F；Float 0x400000000→0x60。
- OOP role：0x1043B0 使用独立 ID 段 0x34..0x5A，分别覆盖门将、清道夫门将、门线门将、中卫及职责变体、边后卫/翼卫、后腰、中场、前腰、边前卫、边锋和中锋。
- OOP duty：Defend 0x200000→0x5B；Support 0x400000→0x5E；Attack 0x800000→0x5F；Stopper/Covering/Float 对应 mask 在该转换函数中都 fall through to 0。这个结论只限定 0x1043B0 映射表，不扩大为游戏 UI 的通用限制。

### Run #8 / #9：无 .pdata 多分支 converter 的函数体恢复修正

- Run #8 Workflow：[Role Duty Source Run #2](https://github.com/eslaulau/FM27-Exporter/actions/runs/46144035317)，success，Artifact 15262704472。
- 首版 bounded linear fallback 只在第一个 RET 停止，分别创建 IP/OOP converters 37/50 bytes，不完整，明确作废。
- 修正 commit daec403c3dbdc7261d999403749f9f1008dd2fd5。
- 新版不在线性代码流中遇到第一个 RET 即截断，而是使用 Ghidra DisassembleCommand 的 follow-flow 地址集合收集所有可达 switch 分支，再剔除与相邻已定义函数重叠的区间。
- 修正 commit 5fa66a276e18c6660f429143fbcb6380cc8628ea。
- Run #9 Workflow：[Role Duty Source Run #3](https://github.com/eslaulau/FM27-Exporter/actions/runs/46144284102)，当前执行中；以该轮验证 0x104760/0x1043B0 能否独立重建为完整 1,374/890-byte 函数体。

详细角色/职责来源与行为链更新见 [PlayerSpatialBehavior Sections 21–22](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_PlayerSpatialBehavior_Run1_20261128.md)，报告 Commit 7fded6b1cfc7280fef745268a6c8bd1a3d0a689b。



## 2026-11-28 — Recovery checkpoint: exact role/duty conversion restored; spatial field correction; active runs preserved

This entry is the durable resume point if the chat disconnects. The authoritative long-form record remains PROJECT_PROGRESS_LOG.md and the linked technical reports.

### A. Role Duty Source Run #3 is now complete — the no-.pdata converters were independently reconstructed

- Workflow: [IP/OOP Role Duty Source Run #3](https://github.com/eslaulau/FM27-Exporter/actions/runs/46144284102), success.
- Artifact: 15263375456, 65,843 bytes.
- SHA-256: dcb7e697386bd71bee019f48e968274b9200170835912d0cb4d55e830f562b4f.
- Ghidra successfully created complete control-flow functions despite the lack of separate PE .pdata entries:
  - 0x104760 IP compact-ID converter: 1,374 bytes, 283 instructions, 7 reachable ranges;
  - 0x1043B0 OOP compact-ID converter: 890 bytes, 193 instructions, 8 reachable ranges.
- Same run also decompiled 0x103A10, 0x2B05590, 0x3AD90, 0x3BAF0, 0x42F6660, 0x42F72A0, 0x49812D0 and 0x72B20.
- The earlier linear fallback that stopped on the first RET and returned only 37/50 bytes remains invalid. The flow-based disassembler now follows all reachable switch/multi-return paths and reproduces the full converter bodies.
- The full mapping remains versioned in [FM27_27.1.1_RoleDutyCompactIds_20261128.tsv](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_RoleDutyCompactIds_20261128.tsv).

### B. Mandatory field correction: +0x22D0 spatial block is not a role/duty pointer

Earlier analysis of an expression resembling param_1[0x22D] mistakenly treated it as a pointer to a role/duty structure. That interpretation is withdrawn.

Confirmed MATCH_PLAYER layout:
- +0x22D0: 16-byte spatial/context parameter block, produced by 0x3AD90 and smoothed by 0x3BAF0;
- +0x22D8: IP role compact ID;
- +0x22DC: IP duty compact ID;
- +0x22E0: OOP role compact ID;
- +0x22E4: OOP duty compact ID.

0x103A10 derives and writes the four compact IDs from the IP/OOP 64-bit tactical snapshots. 0x72B20 refreshes the phase/slot tactical records. 0x3AD90 and 0x3BAF0 manage the distinct spatial context block. Do not conflate the two data paths.

The previous PlayerSpatialBehavior report Section 12's pointer-based explanation is superseded by new Section 23, including an explicit correction notice. Updated report commit: 4f25e4be7033d6fa920080dcb2365c3404e03075.

### C. Snapshot source and refresh chain — confirmed

IP:
- input 64-bit IP snapshot word at param_2[8];
- copied to MATCH_PLAYER +0x1300 and mirrored at +0x12B8;
- role: 0x104760(mask 0x3FB7B49A90FDEFF) → +0x22D8;
- duty: 0x104760(mask 0x06E00000) in the standard branch, or state-dependent 0x5B/0x5E/0x5F logic when bit 34 is set → +0x22DC.

OOP:
- input 64-bit OOP snapshot word at param_3[8];
- copied to +0x13D8 and mirrored at +0x1390;
- role: 0x1043B0(mask 0x3FFBF81FFFFF) → +0x22E0;
- duty: 0x1043B0(mask 0x0406E00000) → +0x22E4.

Snapshot refresh callers:
- 0x42F6660 → 0x103A10 at 0x42F6898; then 0x72B20 at 0x42F68BC;
- 0x42F72A0 → 0x103A10 at 0x42F76A3; then 0x72B20 at 0x42F76AB;
- 0x49812D0 → 0x103A10 at 0x4981FBB and 0x49848DF; 0x72B20 at 0x4982011, 0x4982243, 0x4984963.
These are live update/population/refresh paths, not only object construction.

### D. Spatial role/duty computation path to retain

- 0x474F370 builds player/target/phase/tick/distance context → 0x475E750 → 0x4769EB0 directional/distance candidate generator → 0x47797E0 sample interpolation/angle evaluator.
- 0x148310 candidate-state loop chooses standard 0x4865900 or alternate 0x485CA40 from state 2/3/4 and active phase-record bit 0.
- 0x4865900 coordinates 0x487BFE0 role/PI/phase gate, 0x4873400 OOP filter, 0x4874AC0 phase processor, 0x496F840 arbitration, 0x48B2CD0 movement-record filter and acceptance/history helpers.
- 0x487BFE0 → 0x48DAFB0 role/PI/space eligibility; it also invokes 0x48B2CD0 and 0x48B68D0 role/tactic spatial processor.
- 0x48B68D0 → 0x48CF7A0 / 0x48BC3F0; multiple candidate/role paths share this processor.
- The previous numeric geometry interpretation from Section 12 must be re-read against the corrected fields +0x22D8/+0x22DC, and against the distinct spatial parameter block +0x22D0. Do not claim the old “role/duty numeric coefficient” example is proven until this is reverified using the correct field loads.

### E. Active workflow state at this checkpoint

All three runs have completed their scan stages and are in Ghidra/call-graph decompilation with no failed steps:
- Player Spatial Behavior / role-duty readers: [Run 46144641243](https://github.com/eslaulau/FM27-Exporter/actions/runs/46144641243), active Ghidra decompile step: prioritized spatial behavior callers; exact new scan step included MATCH_PLAYER role-duty block writers at +0x22D0.
- Movement candidate-to-commit trace: [Run 46144641263](https://github.com/eslaulau/FM27-Exporter/actions/runs/46144641263), active Ghidra decompile step: movement candidate callers and one-hop call graph.
- Native simulation / ball trace: [Run 46144641264](https://github.com/eslaulau/FM27-Exporter/actions/runs/46144641264), active Ghidra decompile step: native simulation entry and ball/string reference functions.

These three workflows were triggered by the latest priority update commit 05bde7d24c1f. Their groups are independent; current jobs were all in progress and no artifact had uploaded at checkpoint time. Re-query the same run IDs before launching replacements; don't cancel or duplicate them.

### F. Next work — strict priority order

1. Finish the three active Ghidra runs and inspect artifacts:
   - +0x22D0 field writers/readers are spatial-context only; role/duty IDs are +0x22D8/+0x22DC/+0x22E0/+0x22E4.
   - prioritize role compact-ID reads inside 0x48B68D0, 0x48EFBC0, 0x48BC3F0; extract exact branches and coefficients using correct MATCH_PLAYER offsets;
   - inspect the movement trace to identify where candidate 0xD0/0xF0 records become +0x1BB0 and which output reaches +0x140/+0x144;
   - inspect native sim trace for any new ball state/physics fields or simulation-entry caller.
2. Trace each IP compact role and duty into concrete spatial coefficient/threshold branches, beginning with four-defender roles: FullBack 0x02, WingBack 0x04, Advanced Wing-Back 0x26, Inside Wing-Back 0x2C, Wide Centre-Back 0x2F, Inside Full-Back 0x30, Overlapping Centre-Back 0x32, Playmaking Wing-Back 0x33; then two midfielders and front three.
3. Separately trace the +0x22D0 spatial-context block producer 0x3AD90, its source TEAM slot/config fields +0x1820/+0x18D0, and smoother 0x3BAF0. The block likely modifies per-player spatial geometry, but do not infer its UI meaning without a full reader/writer map.
4. Prove the candidate record join: 0x4769EB0 candidate record → 0x48ADC70 prepared output (0xF0) → 0x61660 accepted commit record (0xD0) or other final consumer. Keep the two record sizes separate until byte-level copy/dataflow proves equivalence.
5. Continue shot outcome work only once the player/tactic/position chain is closed; the XG label has already been disambiguated as phase/time metadata, not probability.

### G. Project guardrails

- Goal stays exactly: reverse-engineer FM27's native calculations that determine player behavior and match outcomes, then reverse-design tactics from those mechanisms.
- Work from native disassembly/decompilation, exact xrefs, field dataflow and tactic snapshots; distinguish confirmed evidence from hypotheses.
- No real-football theory substitution, no speculative meta tactic, and no claims of xG/ball physics unless the formulas and their callers are proven.
- Preserve build/version baseline FM27 27.1.1+2511875, game_plugin.dll, ImageBase 0x180000000, all reported addresses are RVAs.
- Keep this progress log updated after each major artifact and explicitly label superseded hypotheses so future turns don't repeat or revive them.



## 2026-11-28 — Recovery checkpoint: latest role branches, accepted-record consumer, and sample-ring findings

This entry preserves the current state after the chat interruption. Resume from the listed workflow runs and artifacts; do not repeat the broad scans already completed.

### 1. Spatial Role/PI Run #12 — compact role branches verified at the correct fields

- Workflow: [Player Spatial Behavior field/run #12](https://github.com/eslaulau/FM27-Exporter/actions/runs/46144641243), success.
- Artifact: 15263636085, 2,944,427 bytes.
- SHA-256: 81824059652b570b1c1627c7b80aa6500b7e60fa86287946f9422f0ecafc56a6.
- Field scan: 144,876 runtime functions; 1,612 candidate functions; 11,944 raw displacement hits; 10,759 precise Capstone field accesses; 1,062 unique functions with fields; 130 callers decompiled.
- Ghidra output: local /mnt/data/fm27_resume/spatial_run12/native-rtti-caller-decompilations.txt.
- Key function: 0x48BC3F0, decompilation starts around line 66518.

The role compact-ID TSV is authoritative. Correct OOP IDs:
- 0x3A OPWideCentreBack;
- 0x3F OPHoldingFullBack;
- 0x44 OPDroppingDefensiveMidfielder;
- 0x4D OPTrackingAttackingMidfielder;
- 0x4F OPSplittingOutletAttackingMidfielder;
- 0x51 OPTrackingWideMidfielder;
- 0x54 OPTrackingWinger;
- 0x58 OPTrackingCentreForward;
- 0x5A OPSplittingOutletCentreForward.

An earlier informal summary incorrectly treated 0x58/0x4D as 0x5A/0x4F. The TSV mapping above supersedes that mistake.

Correct IP IDs:
- 0x12 AdvancedCentreBack;
- 0x16 BoxToBoxMidfielder;
- 0x18 WideCentralMidfielder;
- 0x23 HalfBack;
- 0x2E BoxToBoxPlaymaker;
- 0x2F WideCentreBack;
- 0x30 InsideFullBack;
- 0x32 OverlappingCentreBack;
- 0x33 PlaymakingWingBack.

What 0x48BC3F0 proves:
- It reads compact role IDs from MATCH_PLAYER+0x22D8 (IP) and +0x22E0 (OOP), and initializes a four-float output buffer at param_2[0..3].
- It branches on IP Half-Back +0x22D8 == 0x23; eligibility uses phase records, related-player references, side/match phase and position/time constraints.
- It branches on OOP Dropping Defensive Midfielder +0x22E0 == 0x44 and OOP tracking/splitting-outlet roles 0x4D, 0x4F, 0x51, 0x54, 0x58, 0x5A. These branches combine match phase, side orientation, active phase flags, target/peer positions and time windows.
- For OOP 0x5A (Splitting Outlet Centre Forward) or 0x4F (Splitting Outlet Attacking Midfielder), it selects different internal candidate/action mode bit patterns using phase, side, player state, active tactic flags and position thresholds.
- OOP 0x58 (Tracking Centre Forward) and 0x4D (Tracking Attacking Midfielder) have distinct branches; they are not the splitting-outlet roles.
- It also checks related players with IP roles 0x16 and 0x2E, and one branch checks the current IP role 0x12 (Advanced Centre-Back).

Interpretation boundary: these role branches change candidate/movement-mode bit patterns and spatial/peer eligibility gates. Decompiler variables fVar15/fVar22/fVar57 are used as integer bitfields in several branches despite being propagated as floats; this is not proof that their arithmetic terms are literal movement distances or scoring weights. Do not reuse the old Section 12 “role changes numeric radius” explanation; that was based on the withdrawn +0x22D0 pointer interpretation. The correct interpretation uses +0x22D8/+0x22E0 and remains conservative until downstream semantics are confirmed.

### 2. Movement Commit Run #20 — confirmed downstream copy of the accepted +0x1BB0 record

- Workflow: [Movement Commit Run #20](https://github.com/eslaulau/FM27-Exporter/actions/runs/46144641263), success.
- Artifact: 15263520821, 1,124,030 bytes.
- SHA-256: 608017560e23131f3d2f112111bf2a6f1d7fe0120f1ece5c62e8011d2a85aa46.
- Local decomp: /mnt/data/fm27_resume/movement20/head_856010.txt, function 0x4856010.

0x4856010 has a conditional downstream record-consumer branch:
- checks phase/state code in range 0x38..0x49 from param_4[0x2F][4];
- requires MATCH_PLAYER+0x1C64 == 0xC0 (signed char -0x40);
- requires current match tick below *(param_4[0x2C]+4) + 4;
- copies exactly 0xD0 bytes from MATCH_PLAYER+0x1BB0 to caller buffer param_7 using native copy helper 0x4C35210;
- copies player +0x22F0 as additional metadata into param_7[9].

Other branches in the same update routine pass MATCH_PLAYER+0x1BB0 (or a related player's +0x1BB0) into 0x48B2CD0 and role/tactic spatial processing. This proves a real downstream consumer of the 0x61660 accepted player movement record, beyond the 0x4915090 reader. It does not yet prove that this 0xD0 record is byte-identical to the 0x4769EB0 directional candidate record or the 0x48ADC70 prepared 0xF0 record. Keep those structures separate until field-by-field dataflow proves equivalence.

### 3. MATCH history/sample-ring Run #2 — confirmed generic time-indexed sample-stream writer

- Workflow: [MATCH_BALL History Run #2](https://github.com/eslaulau/FM27-Exporter/actions/runs/46145169610), success.
- Artifact: 15263980255, 9,713,910 bytes.
- SHA-256: a26041ee33fa75ed37f9250de68de8af209986dcef637420556bd971010eb3a1.
- The first workflow run 46145145791 was canceled after malformed field arguments; it is invalid. Fixed workflow commit: afc1d476c43aabb6891a3ac2c5eb6597997e8819.
- Scanner: scripts/engine_analysis/scan_native_ball_history_fields.py, commit 2da765ed6fca1104b1ab04b6d459c8cf5503a480.
- Fixed workflow: .github/workflows/fm27-ball-history-analysis.yml, commit afc1d476c43aabb6891a3ac2c5eb6597997e8819.
- Local artifact directory: /mnt/data/fm27_resume/ball_history_run2/.

Field scanner stats:
- 144,876 PE runtime-function entries;
- 14 displacement targets;
- 38,866 candidate functions, 38,859 scanned;
- 59,297,638 bytes scanned;
- 168,882 raw displacement hits;
- 195,161 decoded field-operand accesses across 33,519 unique functions.

Important caveat: offsets are common across multiple native object layouts. A raw displacement hit is not proof that the containing object is MATCH_BALL. The scanner's synthetic field labels are candidate labels only; require a common base register and actual type/caller context before declaring class identity.

The strongest history/sample functions:
- 0x3E4E0: all 14 watched fields in the same function, 25 reads + 25 writes; already known as a time-indexed trajectory/sample builder that conditionally emits UBallKickSample event payload through 0x42D5DF0.
- 0x30890: all 14 watched fields in the same function, 39 exact decoded accesses; 30 share RDX as history-subobject base. It calls 0x30E00 (reset/init), 0x3F870 (sample conflict helper), and 0x47BA760 (history ring advance).
- 0x30E00: all 14 fields, reset/initializer logic.
- 0x17D6260, 0x479AEB0, 0x479CC50, 0x2A94950, 0x299E640, 0x4AB70 and other large functions appear in the ranked field list, but are not yet proven consumers of the same subobject; next run must verify common base-register/type/caller paths.

0x30890 sample-stream behavior:
- Receives a sample/history object through param_1; its inner history ring is *param_1.
- Uses a 0x0C-byte ring metadata table from inner offset +0xA0, sequence counter +0x6B0, and bounded 0x40-byte entries beginning at +0x6C0.
- Entry writes include:
  - +0x6D0: input reference/time-like 64-bit value;
  - +0x6D8: sample time value plus a base offset;
  - +0x6DC: auxiliary input;
  - +0x6E0..+0x6EF: 16-byte vector/sample data (in initial branches zeroed, in other branches copied from a previous/interpolated entry);
  - +0x6F0: weight/fraction (often 1.0, may be param_4);
  - +0x6F4: entry flags (0 or 7).
- +0x88 marks the stream valid.
- For nonzero param_4, it reads current match tick from param_1[0x4F]+0x154EC, advances history via 0x47BA760 until time is covered, caps history advancement/sample window to at most four samples, picks a ring segment via +0xA4/+0xA6, calls 0x3F870 conflict helper, then appends/interpolates new 0x40-byte entries.
- This is a genuine bounded time-indexed spatial/history stream writer. Its class identity and whether this is a ball history ring versus a player/trajectory sample ring are not yet proven. Do not call it the ball physics integrator.

Native xrefs from the 0x30890 seed:
- 0x30890 → 0x30E00 at 0x308E7 (JMP);
- 0x30890 → 0x3F870 at 0x309F1 (CALL);
- 0x30890 → 0x47BA760 at 0x30D91 (CALL).
No external direct caller is yet in the current Ghidra target graph because 0x30890 was not included as an explicit scanner target. The next run must target 0x30890 and find its callers.

### 4. Next exact task

1. Add 0x30890 as an explicit target to the history trace and scan its direct callers.
2. Seed/decompile 0x4AB70, 0x17D6260, 0x479AEB0, 0x479CC50, 0x2A94950 and 0x299E640 only after verifying they access the same object base as 0x30890. Prioritize 0x30890, 0x30E00, 0x3E4E0 and 0x47BA760 above generic offset hits.
3. Establish history object class identity using constructor/vtable or RTTI xrefs. If the ring belongs to player-position samples rather than MATCH_BALL, relabel it correctly.
4. Continue role branches in 0x48BC3F0 using exact TSV mappings, following the output candidate/action bitmask into consumers. Do not infer these as numeric scoring or distance coefficients.
5. Keep ball velocity/acceleration, collision/contact, goalkeeper save and goal-line outcome math open; no true ball physics integrator has yet been confirmed.



### Sample-ring Run #3 — 新增 0x30890 精确调用者追踪（已启动）

- Workflow：[MATCH_BALL History Run #3](https://github.com/eslaulau/FM27-Exporter/actions/runs/46145957244)，当前运行中。
- 目标新增：0x30890（time-indexed sample/history stream writer）、0x17D6260、0x479AEB0、0x479CC50、0x2A94950、0x299E640、0x4AB70。
- 目标优先级：将 history sample ring writer 与同一类 sample field consumers 提到 Ghidra caller 列表前部，避免大量泛化 displacement hit 抢占 160 函数反编译名额。
- Workflow commit：ea97ca4d1c53fcb9315f22dc882ca00c9ea1de8c。
- Ghidra caller-priority commit：3393cfb20382241e5711acf68923a7e13de0f16e。
- 目标：通过 0x30890 的直接调用者和 0x4AB70 等候选函数的相同基址/同一历史 ring 结构访问，确定该 history object 的真实类身份及数据来源；若最终是球员轨迹样本而非 MATCH_BALL，则修正命名，不把它误当成球物理。
- 共享 DecompileMovementXrefFunctions.java 的优先级变更也触发了相邻 spatial/movement/native-ball 工作流重跑：Runs 46145962049、46145962041、46145962034 均已 queued；以各自最新成功 Artifact 为准，不与当前 history run 混用。



### Run #12 deeper decomp pass: 0x48BC3F0 role gates feed a two-dimensional spatial output

The end of 0x48BC3F0 was re-read from the full Ghidra body, beyond the initial role comparisons.

- Its fVar22 value is used as a packed bitfield even though Ghidra propagates it as float.
- IP/OOP compact role IDs, active phase PI masks, side/orientation, time and peer-player checks contribute to fVar22.
- The end of the function consumes fVar22 bit groups 0x1, 0x1C, 0xE0, 0x700 and 0x3800 to choose a coefficient/interpolation path.
- With none of those groups set, an integer baseline 0x32 or 0x3C is selected and passed through subsequent normalization.
- It produces two spatial output components: the first is a bounded directional/reference adjustment; the second blends two candidate/reference Y values using the mode-dependent coefficient and PI/peer context.

This is a much stronger dataflow result than “role is tested”: compact roles and PI state choose a candidate mode bitfield which changes the subsequent two-dimensional spatial output construction. Still unresolved are the user-facing meaning of each bit group, units of global constants and the final consuming position/Transform writer. 0x32/0x3C must not be labelled as meters/degrees/percentages yet.

Detailed report update: PlayerSpatialBehavior Section 26, commit f411d29d7e58f093922876c76b43d641b57c5350.



### 0x48BC3F0 caller follow-through: role-selected output flows into tactical-anchor spatial comparisons

Run #12's caller decomp confirms:
- 0x48B68D0 calls 0x48BC3F0 at 0x48B6AC4 and receives its two computed spatial components in local fStack_e8/fStack_e4.
- Depending on the active phase-record bit-0 condition, it either forwards this output to 0x48CF7A0 or retains it in its own candidate/context flow.
- It then loads two side/slot-dependent tactical reference points around MATCH+0x153F8 +0x1A0/side-stride.
- For each anchor it computes relative XY, normalizes/quantizes direction using 0x1858B6748 and calls 0x47C2EF0 to compare/evaluate the candidate/reference point.
- The selection path is further gated by active phase flags, side, match phase and time.

This strengthens the confirmed chain:
compact role IDs + phase PI flags → 0x48BC3F0 candidate/action mode and 2D spatial output → 0x48B68D0 tactical anchor comparison / 0x48CF7A0 secondary processing.

Still not proven: direct write to current position +0x140/+0x144, exact units of the anchor metric, or semantics of 0x47C2EF0's return. Detailed report Section 27, commit 3c5ddcea7b1cbe803e2ea26d963062e66a983070.


## 2026-11-28 — Recovery checkpoint: 0x30890 is used by a per-player spatial path; MATCH_BALL label downgraded

This is the durable resume point for the current sample-ring investigation. The main project purpose remains unchanged: reverse engineer FM27 native player-behavior and match-result calculations, then reverse-design tactics from proven mechanisms.

### 1. Run #3 direct CALL result — three real callers of 0x30890

- Workflow: [MATCH_BALL History Run #3](https://github.com/eslaulau/FM27-Exporter/actions/runs/46145957244), success.
- Artifact: 15263458848, 9,716,459 bytes.
- SHA-256: d6ec56a864d90b1e6084b5bcd33bc22a0fd445f62ca3a11d4ed48af48e2971e5.
- Native direct CALLs:
  - site 0x4C113, caller 0x4AB70–0x4D1E8;
  - site 0x47C8779, caller 0x47C8520–0x47C8A7E;
  - site 0x47F5FFD, caller 0x47F5280–0x47F6741.

### 2. First caller decoded: 0x4AB70 proves a player spatial use

The body of 0x4AB70 uses MATCH_PLAYER-like fields:
- current XY +0x140/+0x144;
- active phase/tactic records +0x1350 and +0x1278;
- player state byte +0x23DC;
- match/team/peer context +0x280/+0x288/+0x290;
- match phase +0x1556A and tick +0x154EC;
- tactical anchor table based around MATCH+0x153F8 +0x1A0 + slot*0x60.

It sets pcStack_98 to (char *)(param_1 + 0x23DC) and performs a substantial set of per-player spatial, phase, time, orientation and peer-player checks.

At the end of a state branch, when *pcStack_98 != 0, it calls:

    0x30890(param_4, param_4 + 0x170, param_6 + 0x10, *(float *)(param_6 + 0x90))

Immediately afterwards it updates match time bookkeeping and clears a per-player output pointer at param_7 + 0x140.

This proves 0x30890 is used from an actual per-player spatial/tactical processing path. It is not merely an orphaned utility found because its offsets happened to match the sample-ring scan.

### 3. Corrected classification of the history ring

The 0x30890 outer context contains:
- inner history-ring pointer at *context;
- match pointer at context[0x4F], from which it reads current tick +0x154EC;
- ring header table at inner storage +0xA0, with 0x0C-byte segment descriptors;
- sample sequence at +0x6B0;
- 0x40-byte samples beginning at +0x6C0 + sequence*0x40;
- valid flag at +0x88.

The writer supports a reset/seed path and a nonzero update path:
- reset/seed path calls 0x30E00 and initializes reference/time, auxiliary field, vector data, weight 1.0 and flags 0;
- update path advances samples using 0x47BA760, caps historical advancement to four samples, selects a ring segment using +0xA4/+0xA6, calls 0x3F870 for conflict handling, and writes/merges sample entries containing vector/time/auxiliary/weight/flags.

The field scan's previous labels MATCH_BALL_HISTORY_* were conveniences only. Offsets overlap across layouts. The caller evidence now proves at least one use from player behavior; it does not prove the ring is a MATCH_BALL object or a physical ball-flight path. Until RTTI / constructor / common-base references establish its class, use the neutral name:

**MATCH-clocked spatial/history sample-ring writer (0x30890).**

The independent 0x3E4E0 function can emit a UBallKickSample event to registered listeners, but the event name alone does not prove 0x30890 stores ball-only history. Do not merge those structures without proving common object and inner-ring pointer identity.

Detailed report: [SpatialHistoryRing 0x30890 Run #3](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_SpatialHistoryRing_0x30890_Run3_20261128.md), commit 3abf3d353323b3e633b9ad633f2573d0ae3ac37a.

### 4. Two caller bodies still need exact focused decompilation

The 0x47C8520 and 0x47F5280 functions are proven direct callers, but the broad 160-function Ghidra priority list did not include their decompilation. A new small workflow now targets only 0x30890 incoming CALLs so it can decompile all three direct callers without repeating the 59 MB field scan or competing with thousands of generic offset matches.

- Workflow: [Spatial History Ring Caller Run #1](https://github.com/eslaulau/FM27-Exporter/actions/runs/46146729841), currently running.
- It reuses the exact direct caller scanner for target 0x30890 only.
- It passes the resulting small xref table to Ghidra, which should decompile 0x4AB70, 0x47C8520 and 0x47F5280.
- Workflow commit: 2c8eacb8975ddd3fc810d1a0ad6dba7b5b1f0206.
- This is intentionally a focused caller trace; it does not repeat the broad offset scan.

### 5. Next steps after Run #1 finishes

1. Inspect argument construction in 0x47C8520 and 0x47F5280; identify whether they pass the same outer history context and inner ring pointer as 0x4AB70.
2. Follow their callers one level up only if object provenance is not established.
3. Cross-check the ring's constructor/reset helper 0x30E00, the generic updater 0x30890, the 0x3E4E0 trajectory/event builder and the 0x5DBD0 tick dispatcher. Keep them separate until common-base pointer evidence proves shared storage.
4. If every 0x30890 caller is a player spatial/movement path, relabel the ring as player trajectory/history, not MATCH_BALL. If one verified caller passes a distinct ball context, document a shared generic ring helper with separate object instances.
5. Continue the candidate-record join: 0x61660 writes MATCH_PLAYER+0x1BB0; 0x4856010 has a conditional 0xD0-byte downstream copy. Keep this record distinct from 0x4769EB0's ranked candidate and 0x48ADC70's 0xF0 prepared record until byte-level dataflow is proven.
6. Continue role → candidate-mode → spatial output work from 0x48BC3F0 through 0x48B68D0 and 0x47C2EF0; do not call packed mode bits scores or distances without decoding their downstream meaning.

### Guardrails

- Do not infer a physical ball integrator from the strings MATCH_BALL, iterate_one_slice, UBallKickSample, or displacement labels.
- Do not revive the withdrawn +0x22D0 role-pointer/radius hypothesis. Correct fields remain IP role/duty +0x22D8/+0x22DC, OOP role/duty +0x22E0/+0x22E4, and +0x22D0 is a distinct 16-byte spatial/context block.
- No xG formula, ball velocity/acceleration solver, collision/contact, goalkeeper save or goal-line outcome formula has yet been proven.
- Preserve the exact build baseline and record every new artifact/run in this log.



### Spatial History Ring Caller Run #1 — 原生扫描成功，Ghidra 标签过滤问题已修复

- Run #1: [Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46146729841), scan success, but Ghidra decompile did not select any caller; Artifact 15263667529 was only 4,709 bytes.
- Failure reason: the new target label SPATIAL_HISTORY_RING_SAMPLE_WRITER had default decompiler priority 9 and was excluded by the script's existing priority <= 7 filter. This was a caller-selection configuration issue, not an RVA/xref/decompilation failure.
- The artifact still confirmed the three direct CALL xrefs to 0x30890:
  - 0x4C113 from 0x4AB70;
  - 0x47C8779 from 0x47C8520;
  - 0x47F5FFD from 0x47F5280.
- Fixed by prioritizing SPATIAL_HISTORY_RING_SAMPLE_WRITER at priority -26 in DecompileMovementXrefFunctions.java.
- Fix commit: ebf28555c49f43044752d4d578bcd3e3ad54f7fc.
- Re-run [Spatial History Ring Caller Run #2](https://github.com/eslaulau/FM27-Exporter/actions/runs/46146905784) is running, and will decompile the exact three caller bodies.
- Because the Ghidra priority script is shared, the same commit also triggered the spatial behavior, movement commit and native simulation workflows (runs 46146905796, 46146905794, 46146905834). Treat them as independent runs; no result should be merged until each Artifact is inspected.


### Spatial History Ring Caller Run #2：两处剩余调用者确认样本环服务于球员空间/移动历史

- Workflow：[Spatial History Ring Caller Run #2](https://github.com/eslaulau/FM27-Exporter/actions/runs/46146905784)，success。
- Artifact：15264267023，42,349 bytes；SHA-256 00df5e0cada147b1cdc27ee0dfcbcb83a937622cfb784758b2b58429ec65764c。
- Ghidra 精确反编译了全部三个直接调用者：0x4AB70、0x47C8520、0x47F5280。

0x47C8520：
- context 参数 +0x102/+0x103 是球队/球员槽位选择；context+0x278 指向 match。
- 读取 MATCH+0x154EC 当前 tick，并用 MATCH+0x15380[side] -> team+0x138[player_slot] 得到实际 MATCH_PLAYER。
- 通过 0x184914F00 读取该球员在当前 tick 的时间位置样本；经 0x1800C6BC0 调整后形成四浮点空间向量，再调用 0x30890 写入历史样本环。
- 更新球员 +0x2350 的样本/tick 状态。

0x47F5280：
- 从 MATCH+0x12E98 取得球员上下文；MATCH tick 为 +0x154EC。
- 在事件/状态字节为 5 或 6 的分支，调用 0x182B08730(player, sample_buffer, current_tick) 生成 16-byte 样本。
- 调用 0x30890(param_3,param_3+0x170,sample_buffer,0)，以 weight/fraction=0 进入 reset/seed 路径。
- 将 player+0x1BB0 的 0xD0-byte accepted movement record 复制到局部记录，并交给后续 movement/action helper（0x1842D7F00、0x18002CF60、0x18484D000）。

结合 0x4AB70（读取 MATCH_PLAYER+0x140/+0x144、+0x1350/+0x1278、状态 +0x23DC，并在 per-player spatial/tactical branch 调用 0x30890），现在可以确定：

**0x30890 是被球员空间/移动行为流程实际使用的 MATCH-clocked per-player spatial/history sample-ring writer。**

因此，历史扫描器输出中的 MATCH_BALL_HISTORY_* 只是基于偏移的临时标签，不能作为对象类型证据。0x30890 的实际外层 context RTTI 名仍待追，但至少已确认它能存储球员时间位置样本；不能再把它宣称为 MATCH_BALL 专属历史/球飞行记录。

0x3E4E0 仍需与 0x30890 分开：前者在特定订阅标志下会发出 UBallKickSample event，但还没有证明两者的 inner storage pointer 相同。event 名称不等于球物理公式。

专项报告：[SpatialHistoryRing 0x30890 Run #3, Sections 7–8](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_SpatialHistoryRing_0x30890_Run3_20261128.md)，更新 commit f554875b1b628a1b367f40e6c16c3d747fae6e71。

### 下一轮：追三个样本向量生产/读取函数

- 0x182B08730：0x47F5280 使用它从 MATCH_PLAYER 与 match tick 构造 16-byte seed sample。
- 0x184914F00：0x47C8520 使用它读取球员在指定 match tick 的时间位置样本。
- 0x1800C6BC0：0x47C8520 在写入样本环前调用它调整样本向量。
- 继续按同一 player pointer/tick/sample index 对照 MATCH_PLAYER+0x1BB0 与样本环，确认 accepted record 如何进入历史流，以及历史流如何参与后续 +0x140/+0x144 位置更新。
- 不重复 59 MB displacement scan；只做三个 helper 的 direct caller/callee dataflow。

### Spatial History Caller Run #2 — 已确认同一环形流接收球员位置与移动记录

- Workflow：[Spatial History Ring Caller Run #2](https://github.com/eslaulau/FM27-Exporter/actions/runs/46146905784)，success。
- Artifact：15264267023，42,349 bytes；SHA-256 00df5e0cada147b1cdc27ee0dfcbcb83a937622cfb784758b2b58429ec65764c。
- 精确反编译 0x4AB70、0x47C8520、0x47F5280 三个直接调用者。

0x47C8520 证明：
- 参数 context 的 +0x102/+0x103 选择 side/team 与 player slot；context+0x278 是 match pointer。
- 从 MATCH+0x15380[side] -> team+0x138[player_slot] 解析实际 MATCH_PLAYER。
- 调用 0x184914F00 从 player+0x80 的时间索引数据中读取当前 tick 样本；调用 0x1800C6BC0 调整采样向量；随后调用 0x30890 写入 per-player history ring。
- 回写 player+0x2350 样本/tick 状态。

0x47F5280 证明：
- 在 match 事件/状态字节 5 或 6 时，使用 MATCH+0x12E98 指向的 MATCH_PLAYER-like 对象。
- 调用 0x182B08730(player,current_tick) 生成 16-byte 样本；用 0x30890(context,context+0x170,sample,0) 初始化/播种历史环。
- 同分支把 player+0x1BB0 的 0xD0-byte accepted movement record 复制到局部缓冲区，并交给 0x1842D7F00、0x18002CF60、0x18484D000 等后续 movement/action helper。

0x4AB70 是另一个 per-player spatial/tactical updater：读取当前 XY、phase tactic records、player+0x23DC 状态、match tick、tactical anchors 和 peer players，在特定 player-state 分支调用 0x30890。

因此 0x30890 的语义现在明确为：**per-player、MATCH-clocked spatial/movement history sample-ring writer**。前面字段扫描的 MATCH_BALL_HISTORY_* 是偏移临时标签，不是 RTTI 类身份；不再将它称为 MATCH_BALL 专属球轨迹。

0x3E4E0 仍需单独处理：它有自己的 time-indexed sample 逻辑，也会在订阅条件满足时发 UBallKickSample event；尚无证据证明 0x3E4E0 的 inner ring pointer 与 0x30890 完全相同。

详情见 [SpatialHistoryRing 0x30890 Run #3, Sections 7–8](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_SpatialHistoryRing_0x30890_Run3_20261128.md)，报告 commit f554875b1b628a1b367f40e6c16c3d747fae6e71。

### 新的 sample dataflow 专线：从历史环追到样本生产者/读取者

- 新脚本：scripts/ghidra/TraceSpatialHistoryDataflow.java，commit 2a009c1af52f78bde6a569bac50278d159abf0c7。
- 新 Workflow：[Player Spatial History Dataflow Run #1](https://github.com/eslaulau/FM27-Exporter/actions/runs/46147314148)，用于精确反编译 seed functions、它们的 caller 和 direct callees。
- 目标函数：0x2B08730（当前 tick 16-byte sample builder）、0x4914F00（player time-position reader）、0xC6BC0（spatial sample adjuster）、0x30890（history ring writer）、0x30E00（ring reset）、0x3F870（sample conflict resolver）、0x47BA760（history advance）、0x47C8520、0x47F5280、0x4AB70、0x61660 和 0x4856010。
- 目标是沿同一 player pointer、current match tick、+0x1BB0 accepted record 和 sample vector，验证 candidate/handoff → sample history → sample reader 的字段级流向；不重复 59 MB displacement scan。
- Workflow commit：74d5c07845893fa41aa47b20911a740eaf00050e。

下一步：先检查 Run #1 Artifact，重点核实 0x2B08730、0x4914F00、0xC6BC0 的真实参数/读写字段；然后把 sample-history 输出与 0x2AFB290 的 +0x140/+0x144 位置应用分支对照。球物理速度/加速度/碰撞/门将扑救依然未证实，不能把 per-player history ring 当成 ball flight solver。

## 2026-11-28 — Spatial History Dataflow Run #1: sample source, tick reader and spatial adjustment decoded

### Workflow / Artifact
- Workflow: [Player Spatial History Dataflow Run #1](https://github.com/eslaulau/FM27-Exporter/actions/runs/46147314148), success.
- Artifact: 15264461536, 286,582 bytes; SHA-256 a376718f2e16c28be251f6758c079ff98f4bc9bf8116fa2b31abb861d0221a9b.
- Decompiled 12 exact seeds, 2 unique direct callers and 74 direct callees.
- Local unpacked decompilation: /mnt/data/fm27_spatial_history_run1/spatial-history-decompilations.txt; xrefs: spatial-history-xrefs.txt.

### 1. 0x4914F00 — tick-indexed player position sample reader
Prototype: reader(sample_component, requested_match_tick). Its caller passes MATCH_PLAYER+0x80.
- +0x180: sample time/index boundary;
- +0x188: upper sample boundary/cache endpoint;
- +0xE0: MATCH pointer; current tick at MATCH+0x154EC;
- +0xF0: optional heap-backed sample buffer;
- +0x100: inline four-entry sample ring, 0x20-byte stride.
Earlier requested ticks are clamped to no earlier than current match tick minus four and read from +0x100+(tick%4)*0x20. Later ticks are clamped to +0x188 unless that boundary is negative, then read from the heap buffer at +0xF0 with 0x20-byte stride. The lazily allocated heap buffer is 0x9600 bytes and is zero-initialized.
This is a tick-indexed player spatial/position sample reader, not a ball-slice method. Its four-entry inline ring and 0x20 stride are distinct from 0x30890's 0x40-byte history stream.

### 2. 0x2B08730 — four-component sample constructor
Prototype: builder(MATCH_PLAYER, out4, tick).
- Calls 0x4914F00(MATCH_PLAYER+0x80, tick) to obtain the player's four-component time-indexed spatial sample.
- Reads a direction index from signed short MATCH_PLAYER+0x228.
- Loads a four-component direction/offset vector from 0x185890DA0 + direction_index*0x10.
- Scales a four-lane value derived from MATCH_PLAYER+0x6C by global constant 0x184C609A4.
- Adds the history sample vector, direction lookup vector and scaled player scalar lanes into four output floats.
This is the exact seed sample used by 0x47F5280 before calling 0x30890 with weight/fraction zero. It is a per-player four-dimensional spatial sample constructor, not a physical ball trajectory.

### 3. 0xC6BC0 — phase/side/tactical-anchor direction-vector adjustment
Prototype: adjust(MATCH_PLAYER, out4, direction_index).
- Reads MATCH context via player+0x280, phase +0x1556A, side/orientation +0x15560 and team relation +0x15428.
- Reads current player XY +0x140/+0x144; obtains direction vector from 0x185890DA0 + direction_index*0x10.
- Loads side/slot tactical anchor from MATCH+0x153F8 and an anchor around +0x1A0 with 0x60 slot stride.
- Applies phase/side-specific Y-boundary and X-coordinate checks, compares player-to-anchor Euclidean distance with global 0x184C5ECEC, and compares wrapped angular difference against 0x59 (89 bins in the 360-bin direction domain).
- Depending on these tests, divides direction-vector components by one of two global constants 0x184C9CD50 or 0x184C5ECE8, returns three adjusted components and zeroes the fourth.
This is a concrete spatial correction based on current position, phase, side, tactical anchor and relative angle. Units of the global coefficients remain unresolved.

### 4. 0x47C8520 — combines the time sample reader and tactical adjustment, then updates the history ring
- Resolves a MATCH_PLAYER from MATCH+0x15380[side] -> TEAM+0x138[player_slot].
- Reads current match tick +0x154EC.
- Reads player's time-indexed sample via 0x4914F00(player+0x80,tick).
- Gets a short direction index through 0x472F270(player+0x80).
- Calls 0xC6BC0(player,&adjustment4,direction_index).
- Adds the adjustment vector to the sampled four-float position plus a phase/interpolation vector.
- Passes the resulting 4D vector to 0x30890 and updates player +0x2350 sample/tick metadata.
Confirmed dataflow: MATCH_PLAYER+0x80 time samples -> tick sample read -> direction/anchor correction -> adjusted 4D vector -> per-player history ring 0x30890.

### 5. 0x47F5280 — current-tick seed path joins +0x1BB0 accepted movement record
In event/state values 5 or 6 it calls 0x2B08730(player, sample16, MATCH+0x154EC), passes the 16-byte sample to 0x30890(..., weight=0) to seed/reset the per-player ring, copies the player's +0x1BB0 accepted movement record (0xD0 bytes), and hands record/sample to downstream movement/action helpers.
This establishes that accepted movement record and current-tick spatial sample coexist in the same event/state path. It still does not prove the sample equals the final active player location +0x140/+0x144.

### 6. Native caller counts and next priorities
- 0x4914F00: 32 direct CALL sites across 21 caller functions. Notable callers: 0x2B08730, 0x47C8520, 0x4865900, 0x4874AC0, 0x48CF7A0, 0x4911C10 (three sites), 0x4917C20 and 0x4986F50.
- 0xC6BC0: 7 direct CALLs across 6 functions: 0x137B70, 0x1A45E0, 0x47C8520, 0x47DC370 (two sites), 0x47E44C0 and 0x4936080.
- 0x2B08730: one direct caller, 0x47F5280 at site 0x47F5FE8.

### 7. Next exact run
Prioritize 0x4911C10 (movement action output builder; reads 0x4914F00 at three sites), 0x4865900, 0x4874AC0 and 0x48CF7A0 (candidate/phase stages reading tick-position samples), 0x47DC370/0x47E44C0/0x4936080 (other callers of 0xC6BC0), and 0x472F270 (direction index getter).
Also scan precise MATCH_PLAYER readers/writers for +0x6C and +0x228, which feed 0x2B08730. These are unresolved source fields; do not yet label them speed or facing.
No broad native string sweep or 59 MB history-ring displacement scan should be repeated. Focus on action-output sample reads, direction index and the two source fields.
## 2026-11-28 — Recovery checkpoint: sample vector construction and next field-source trace

### New Run #1 findings consolidated
- 0x4914F00 reads time-indexed MATCH_PLAYER spatial samples through component MATCH_PLAYER+0x80. It chooses between a 4-entry inline ring (+0x100, 0x20 stride) and a heap-backed sample array (+0xF0, 0x20 stride), using requested tick, current match tick (+0x154EC), and time boundaries +0x180/+0x188.
- 0x2B08730 obtains that sample, reads direction index from MATCH_PLAYER+0x228, adds direction/offset vector from 0x185890DA0 + index*0x10, and adds a four-lane scalar contribution derived from MATCH_PLAYER+0x6C times constant 0x184C609A4. Result: four-float per-player spatial sample.
- 0xC6BC0 reads MATCH_PLAYER current XY +0x140/+0x144, match phase/side, tactical anchor around MATCH+0x153F8 +0x1A0+slot*0x60, and direction LUT 0x185890DA0. It applies phase/side/position/distance/angle gates and returns a four-lane direction adjustment scaled by one of two global constants. Units remain unknown.
- 0x47C8520 resolves the selected MATCH_PLAYER from MATCH team/slot arrays, reads the player tick sample via 0x4914F00, gets a direction index from 0x472F270, obtains the adjustment from 0xC6BC0, adds the vectors, and writes the result to the per-player history ring 0x30890.
- 0x47F5280 in event/state values 5/6 builds a 16-byte current-tick sample with 0x2B08730, seeds the ring via 0x30890(weight=0), and copies MATCH_PLAYER+0x1BB0 (0xD0 bytes) into downstream movement/action processing.
- 0x4914F00 has 32 direct CALL sites across 21 caller functions; notably 0x4911C10 calls it 3 times, 0x4865900, 0x4874AC0 and 0x48CF7A0 also call it. 0xC6BC0 has 7 direct callsites across six functions, including 0x47C8520, 0x47DC370 (twice), 0x47E44C0 and 0x4936080.
- Spatial History Dataflow Run #1: [Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46147314148), success; Artifact 15264461536, 286,582 bytes; SHA-256 a376718f2e16c28be251f6758c079ff98f4bc9bf8116fa2b31abb861d0221a9b.

### Next exact run: source fields + action output consumer
- Added field labels to scan_native_match_player_fields.py for player +0x6C, +0x80, +0x140, +0x144, +0x208, +0x228, +0x1BB0, +0x1BB4 and +0x2350. These are candidate labels, to be confirmed from shared base register and caller class context.
- Scanner update commit: 9712e40ccee103850fa482d9bc48b330960ba356.
- Added Ghidra decompilation priority for these fields and the sample/action consumers: fe24e5311210125afa967176f15f5da9988b18da.
- Added extra exact seeds to TraceSpatialHistoryDataflow.java: 0x4911C10 (action output builder), 0x4865900, 0x4874AC0, 0x48CF7A0, 0x47DC370, 0x47E44C0, 0x4936080, 0x472F270, 0x4917C20 and 0x47BEB40. Commit 415652f49df40f4f83e3fef7051477ad7b5d103b.
- New workflow [Player Sample Source Field Run #1](https://github.com/eslaulau/FM27-Exporter/actions/runs/46147977708), currently in progress; workflow commit 9f0e1a5ab6dfccc26a65d2f0c05dfdde0e445803.

### Important current running jobs
Because shared Ghidra/field scripts trigger multiple path-filtered workflows, these runs are in parallel. Check their exact run IDs before replacing or starting duplicates:
- Player Sample Source Field Run #1: 46147977708 (queued).
- Spatial History Dataflow updated caller/decompiler priority rerun: 46147950762.
- Player Spatial Behavior run: 46147950673.
- Native simulation/ball trace rerun: 46147950669.
- Candidate-to-movement commit trace rerun: 46147950666.
- Movement record consumer field rerun: 46147894349.
- Additional package/hotspot/parameter analysis workflows were automatically triggered by the field scanner commit: 46147894262, 46147894236, 46147894231. Do not treat these as new independent project milestones unless their outputs add relevant evidence.

### Next priority
1. Retrieve run 46147977708; inspect actual base-register reads/writes for +0x6C, +0x80, +0x228, +0x2350 and +0x1BB0. Verify whether the same MATCH_PLAYER base is used; no semantic naming without this proof.
2. Decompile 0x4911C10 and follow its three 0x4914F00 reads into the 4-float action output and decision/acceptance result. Check whether any read sample pointer is the same player+0x80 component.
3. Decompile 0x472F270 to determine how the direction index is generated and stored at player+0x228.
4. Compare 0x47C8520's output and 0x47F5280's seeded sample with 0x2AFB290's cache-to-active-position copy (+0x150..+0x15F -> +0x140..+0x14F). No direct Transform commit is proven yet.

Do not repeat the broad 59 MB history displacement scan. Do not call +0x6C speed or +0x228 facing until their writer/dataflow proves it. Ball-flight physics, collision, keeper save and xG formulas remain unresolved.
### Run #1 additional finding: time sample entry carries a 16-bit direction field at +0x14

- Ghidra decompiled 0x472F270 (body 390 bytes), directly called by 0x47C8520.
- 0x472F270 repeats the sample selection logic of 0x4914F00: inline four-sample ring at component +0x100 with 0x20-byte stride for near-history ticks, or heap-backed array +0xF0 with the same stride for later ticks; clamps by current MATCH tick +0x154EC and component bounds +0x180/+0x188.
- Unlike 0x4914F00 (which returns the selected entry pointer), 0x472F270 returns the unsigned 16-bit value at selected entry +0x14.
- Since 0x4914F00 returns the entry pointer and 0x2B08730 consumes its first 16 bytes as four floats, confirmed minimum layout is: +0x00..+0x0F four float spatial/sample vector; +0x14..+0x15 a 16-bit direction/heading-like index. +0x10..+0x13 and +0x16..+0x1F remain unresolved.
- 0x47C8520 calls 0x4914F00 for the four-float sample, then calls 0x472F270 and feeds its 16-bit result into 0xC6BC0 as direction index. Its Ghidra decompilation shows only one argument to 0x472F270 though the callee takes a tick integer second parameter; verify EDX at call site 0x47C872C before asserting both reads use exactly the same tick argument.
- This strengthens the time sample -> directional adjustment path; it does not prove the direction field is degrees or radians, only a 16-bit index into the 360-bin direction table.

Detailed report update: [SpatialHistoryRing 0x30890 Run #3, Section 9](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_SpatialHistoryRing_0x30890_Run3_20261128.md), commit c944812bbc7d41488e5fd4be251f8e8b27785bc0.

## 2026-11-28 — Focused checkpoint: player sample vector formula and final position commit stage

### A. Sample vector formula now directly decoded

- Workflow: [Player Spatial History Dataflow Run #1](https://github.com/eslaulau/FM27-Exporter/actions/runs/46147314148), success.
- Artifact: 15264461536, 286,582 bytes; SHA-256 a376718f2e16c28be251f6758c079ff98f4bc9bf8116fa2b31abb861d0221a9b.
- Report update: [SpatialHistoryRing Run #3, Section 9](https://github.com/eslaulau/FM27-Exporter/blob/main/docs/reverse-engineering/FM27_27.1.1_SpatialHistoryRing_0x30890_Run3_20261128.md).

0x182B08730 (98 bytes) is a player tick-sample vector builder:
- calls 0x184914F00(player+0x80, match_tick) to fetch the 4-component sample for that player and tick;
- selects a 16-byte vector/table entry from 0x185890DA0 using signed short player+0x228;
- reads player+0x6C and multiplies by constant 0x184C609A4, inserted into a SIMD lane/vector;
- component-wise adds the historical sample, orientation-table vector and scaled SIMD term to produce four output components.

0x184914F00 (386 bytes) reads player's time-indexed sample:
- for recent/backward ticks, uses a four-entry inline ring at context+0x100 with 0x20-byte entries and clamps older lookups near MATCH tick -4;
- for the current/newer tick range, lazily allocates a 0x9600-byte pooled history region at context+0xF0 and selects 0x20-byte sample records by tick offset from context+0x180;
- the returned sample pointer feeds 0x182B08730.

0x1800C6BC0 (652 bytes) constructs a phase/side/tactical-anchor-dependent direction adjustment:
- reads match phase +0x1556A, side/orientation +0x15560/+0x15428, player current XY +0x140/+0x144, tactical anchor table around MATCH+0x153F8+0x1A0 and side stride 0x60;
- uses direction LUT 0x185890DA0, calculates player-to-anchor distance and wrapped angular separation in a 360-unit domain;
- selects a normalization constant based on phase, side, pitch boundary, anchor distance and angle; outputs normalized direction components.

0x47C8520 combines current tick sample and anchor adjustment, then 0x30890 writes the per-player spatial-history ring. Exact sample units remain unresolved. Do not label the +0x6C scalar as speed/velocity yet.

### B. Final current-position commit stage is identified but body still needs proof

- Earlier native target scan identifies 0x2AFB290 as MATCH_PLAYER_MOVEMENT_RECORD_AND_POSITION_WRITER (working label, not yet a confirmed semantic name).
- The latest movement call graph proves 0x42D3910 calls 0x2AFB290 from the match-level player movement tick stage.
- 0x42D58E0 also calls 0x2AFB290 from a phase/team-selected movement tick subroutine.
- Run 22 Artifact 15263554791 was reviewed; these callers show exact tick/phase/team selection context, but the actual 0x2AFB290 body was not in the broad caller artifact.

A dedicated exact-seed run has therefore been added:
- Workflow: [Final Player Position Commit Trace #1](https://github.com/eslaulau/FM27-Exporter/actions/runs/46148133424), queued/running at checkpoint time.
- Target seeds: 0x2AFB290, 0x42D3910, 0x42D58E0, 0x61660, 0x4856010, 0x489DEA0, 0x4915090, 0x4911C10, 0x4863C40 and 0x4769EB0.
- Goal: verify literal writes to MATCH_PLAYER+0x140/+0x144 or final Transform/cache; trace their source record and state/tick/phase/role gates.
- Seed script commit c23c0bc26f46af518de8ba10f018a677a0fd6f86; decompiler priority commit 28a21cc16b2d5a894b28814cdcf96e6ae1cc0e1b; workflow commit 207104a9e5a6ec83abafe9ed41aa0a58b866e1fa.

### C. Direction guardrails

Project goal remains to uncover FM27 native calculations that determine player behavior and match outcomes, then reverse-design tactics from verified calculations. No generic football theory, no platform/login work, and no broad string/displacement scans unless they directly identify an outcome calculation.

Immediate sequence:
1. Decompile 0x2AFB290; confirm current XY field writes and their input pointer/record.
2. Connect its record input to 0x61660 -> MATCH_PLAYER+0x1BB0, candidate selection at 0x4915090/0x4911C10, and candidate generation at 0x4769EB0 / role-dependent spatial output at 0x48BC3F0.
3. Decode the source of player+0x6C, player+0x228, and the four-lane sample record only if needed to explain final position deltas.
4. Once position commit is closed, move to the actual match-result path (shot/contact/outcome/goalkeeper/goal-line calculations), not more history-ring infrastructure.

## 2026-11-28 — Player sample source fields partial Artifact: exact readers confirmed, source writers still open

### Field scan Run #1 result
- Workflow: Player Sample Source Field Run #1 [Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46147977708). It was cancelled after the field scan step completed; Ghidra and caller scan were skipped. The partial Artifact is valid for native displacement/Capstone field-access evidence only.
- Artifact: 15264497545, 5,731,776 bytes; SHA-256 72def6e6b9d38ee923d9897e1fba69fcc2c20a40adcb1ec875906df4b0e8874b.
- Scan summary: 144,876 runtime functions; 63,794 candidates; 63,787 scanned; 57,481,700 bytes; 159,939 raw hits; 140,287 decoded field references; 58,348 unique functions.
- Local files: /mnt/data/fm27_player_sample_fields_partial/player-sample-fields/match-player-field-xrefs.tsv and match-player-field-consumer-functions.tsv.

### 1. Candidate writers/readers of player +0x6C and +0x228
Selected field access results (not all base identities proven):
- +0x6C: 3,061 decoded field accesses. High-volume functions include 0x4936080 (37 references, 36 reads + 1 write; largely base R14), 0x4865900 (13 reads, base R13/Rsi), 0x489DEA0 (18 mixed refs), 0x48EFBC0 (26 refs), 0x4886850 (18 refs), 0x491B350 (18 refs), 0x30F5AE0 (field-count cluster 26), and 0xB886E0 (53 references, 49 reads + 4 writes; all based on RBP).
- +0x228: 4,708 decoded references. High-volume candidates include 0x30F5AE0 (154, 112 writes + 42 reads, largely RBP), 0x26D1E90 (122, 120 writes + 2 reads, RBP), 0x48DAFB0 (66 reads), 0x489DEA0, 0x48BC3F0 and 0x48C1650.
- +0x2350: only 28 references, concentrated in 0x5DBD0, 0x19EDD0, 0x2B05590, 0x47C8520, 0x47E44C0, 0x42D3910 and a few others. This strongly supports a specialized per-player sample/tick metadata field, but exact field semantics still need caller-level confirmation.
- +0x1BB0: 274 decoded references; high-use readers include 0x4936080, 0x4865900, 0x4915090, 0x4856010, 0x48B2CD0 and related candidate/action functions.

These counts are raw per-offset candidates; the same displacement can occur in local stack objects or different classes. The next Ghidra pass must verify same-base register and class/caller context before promoting any offset to a MATCH_PLAYER semantic field.

### 2. Exact action-builder evidence from Movement Record Consumers Run #2
- Workflow: [Movement record consumers / field rerun](https://github.com/eslaulau/FM27-Exporter/actions/runs/46147894349), success.
- Artifact: 15264970454, 1,098,009 bytes; SHA-256 c37a8dbeb96853ae26a59a50b9ce7453f495158b8337f299d7c40f769860d3c1.
- Local decomp: /mnt/data/fm27_moveconsumers_run2/movement-handoff-decompilations.txt; isolated sections: 184936080.txt, 1847e44c0.txt, 184865900.txt, 184911c10.txt.

Confirmed in function 0x4911C10 (MATCH_PLAYER movement action output builder):
- Reads player current four-coordinate context +0x140..+0x14F, active phase record and match tick.
- Uses 0x4914F00 three times: one read for a next-tick sample (MATCH+0x154EC + 1) and additional reads in separate branch paths.
- Reads current player short direction at +0x228, calculates wrapped difference in a 360-bin domain (0x168), and compares against angular thresholds 0x25 / 0x5A depending on state gates.
- A conditional branch compares player scalar +0x6C times global constant 0x184C594D0 against candidate/record value +0x1BB8; on passing, it modifies the four-component output vector +4..+7 and candidate metadata. This confirms +0x6C is a numeric motion/candidate threshold input, but its writer and semantic name are unresolved; do not call it speed without proof.
- The action builder therefore directly combines the tick-indexed sample reader with current direction and candidate-record thresholds. The samples are not merely event metadata.

Confirmed in function 0x4865900:
- It reads +0x6C, +0x80, +0x140/+0x144, +0x208, +0x228, +0x1BB0/+0x1BB4 and tactical fields in one large candidate-state function; it calls 0x4914F00 on player+0x80 at least once.
- It compares player scalar +0x6C multiplied by 0x184C594D0 against movement-record value +0x1BB8 in a candidate eligibility branch, independently reinforcing the +0x6C/+0x1BB8 threshold relationship.

### 3. Direction field result from 0x472F270
- 0x472F270 repeats the sample-selection/clamping logic of 0x4914F00 but returns a 16-bit value at selected entry +0x14.
- Since 0x4914F00 returns the 0x20-byte entry pointer and 0x2B08730 consumes its first 16 bytes as a four-float vector, the currently proven minimum entry layout is +0x00..+0x0F four floats and +0x14..+0x15 a 16-bit direction/heading-like index. +0x10..+0x13 and +0x16..+0x1F remain open.
- 0x47C8520 calls both the reader and 0x472F270, then sends the latter result to 0xC6BC0. Ghidra omits the second formal argument to 0x472F270 in the caller decompilation, so call-site EDX must be checked before saying both use exactly the same tick.

### 4. Next exact field-writer decomp pass
Prioritize seeds for field source provenance:
- 0x30F5AE0: large function with repeated writes to +0x228 and many other sample/tactic fields in one body.
- 0x26D1E90: large function with 120 writes to +0x228 (many set to -1), possible reset/initializer.
- 0xB886E0: +0x6C reader/writer with all 53 refs sharing RBP.
- 0x4936080, 0x4865900, 0x489DEA0, 0x48EFBC0, 0x4886850, 0x491B350: behavior/candidate readers with multiple sample fields.
- 0x4911C10: action builder to examine three 0x4914F00 call paths and output construction.
- 0x472F270 and 0x47C8520: confirm direction sample index and the second call parameter via disassembly.

Do not repeat field scan if the artifact is still available. Use its xref TSV as Ghidra input and explicitly seed the functions above. Then trace writer(s) of +0x6C/+0x228 and whether these are fields on the same MATCH_PLAYER base.

## 2026-11-28 — Sample field Run #2: rejected stack-frame false positives; targeted true-object candidates

### Run #2 Artifact
- Workflow: [Player Spatial History Dataflow Run #2](https://github.com/eslaulau/FM27-Exporter/actions/runs/46148612717), success.
- Artifact: 15264708746, 764,945 bytes; SHA-256 b35a048b25475ddce604fc7f1d45129f010bdbff723ae4f618549c77e90ee0e7.
- Local unpack: /mnt/data/fm27_spatial_history_run2/spatial-history-decompilations.txt, spatial-history-xrefs.txt.
- Ghidra decompiled the exact prior sample reader/action consumers plus candidate field-source functions, including 0x30F5AE0, 0x26D1E90 and 0xB886E0.

### 1. Critical false-positive rejection
Raw displacement-based scans reported many writes to +0x228 and +0x6C. Instruction-level operand inspection shows:
- 0x30F5AE0: writes such as `mov dword ptr [rbp+0x228], 0x50746370`, and subsequent local status/number writes; all 0x228 hits use RBP as stack-frame base. These are local variables / stack-allocated data, not proven MATCH_PLAYER writes.
- 0x26D1E90: 120 writes to [rbp+0x228], setting values including -1, loop indices and small flags; all use RBP and are stack-frame/local-object writes. Ghidra decompilation timed out on this 106 KB function. Do not classify it as a player direction-index writer.
- 0xB886E0: the +0x6C writes/reads all use RBP and form a local integer/control field; not a MATCH_PLAYER+0x6C writer.
These three high-count candidates are explicitly downgraded to stack/local-structure false positives for the target player fields. Never use count of an offset displacement alone as evidence.

### 2. New object-base candidates for direction and sample scalar fields
The partial sample-field artifact shows functions where the same non-stack base register is used for current XY and +0x228, or +0x6C and player position. These are the next candidates to verify with Ghidra caller/class context:
- 0x70A070: RSI accesses +0x140 and +0x228 (writes to +0x228 and accesses another object at +0x228); likely context/field-writer candidate, not yet named.
- 0x80B2E0: RSI writes +0x228; base identity not yet known.
- 0x821BD0: RCX writes +0x140/+0x144/+0x228; object initializer candidate.
- 0x3FC0940: RSI reads/writes +0x228 and reads/writes +0x140; candidate.
- 0x3FC42A0: RDI reads/writes +0x228 and +0x140; candidate.
- 0x26844B0: RDI reads player-position-like +0x140/+0x144 and writes +0x6C; scalar writer candidate.
- 0x8479A0: RBX writes +0x6C while reading +0x140; candidate.
- 0x42D2DD0: RSI writes +0x140 and +0x6C; candidate.
- 0x268B330: R12 writes +0x140/+0x144/+0x228/+0x6C; candidate.
- 0xD1E740: RSI writes +0x228 while reading +0x140; candidate.
All remain candidates until their base pointer is proven to be MATCH_PLAYER (e.g. access to +0x280 match pointer, +0x22D8 role, +0x1BB0 record, or a known caller passing an actual MATCH_PLAYER pointer).

### 3. Run #3 targeted re-decompile in progress
To avoid repeating the broad 57 MB field scan, exact seed targets were added to TraceSpatialHistoryDataflow.java and the caller-priority matcher:
- 0x70A070, 0x3FC0940, 0x3FC42A0, 0x26844B0, 0x821BD0, 0x80B2E0, 0x8479A0, 0x42D2DD0, 0x268B330, 0xD1E740, plus previous sample/action targets.
- Seed script commit: 55dbfa71b0a315905f10366aa1dfb7d89452976e.
- Caller priority commit: 4b616cd79354daa6ce337a2c440b4d7f560aef21.
- Workflow: [Player Spatial History Dataflow Run #3](https://github.com/eslaulau/FM27-Exporter/actions/runs/46149407147), currently running.
- The shared Ghidra script commit also triggered independent reruns: spatial behavior 46149420588; sample field scan 46149420578; native sim/ball trace 46149420576; final position commit 46149420573; history-ring caller trace 46149420595; movement commit 46149420608. Re-query and use their own artifacts; no cross-run result mixing.

### 4. Next tasks after Run #3
1. Verify whether 0x70A070 / 0x3FC0940 / 0x3FC42A0 / 0x26844B0 etc. dereference an actual MATCH_PLAYER pointer or a caller-supplied player. Treat all as unresolved otherwise.
2. For +0x228, trace writer source and correlate with the confirmed consumer chain: 0x472F270 reads selected 0x20-byte sample entry +0x14 as a 16-bit direction index; 0x2B08730 reads MATCH_PLAYER+0x228 as a short direction input to 0x185890DA0.
3. For +0x6C, only claim a numeric scalar input: 0x2B08730 adds +0x6C-derived scalar lanes, and 0x4911C10/0x4865900 compare it (times global scale 0x184C594D0) against movement-record +0x1BB8. Do not rename +0x6C as speed or stamina until writer/attribute mapping proves it.
4. Verify output path of 0x4911C10 and cache writer 0x2AFB290. No direct current-position commit from the sample ring to +0x140/+0x144 is proven yet.

Do not repeat the broad field scan. The correct next move is object-base and caller proof for these exact candidates.

## 2026-11-28 — Position cache and candidate-handoff dataflow follow-up

Reference report: [FM27_27.1.1_PositionCache_CandidateHandoff_Run_461494_20261128.md](FM27_27.1.1_PositionCache_CandidateHandoff_Run_461494_20261128.md)

The following workflows, previously listed as running at the end of the prior log entry, are now confirmed successful:
- Spatial history dataflow Run #3: [46149407147](https://github.com/eslaulau/FM27-Exporter/actions/runs/46149407147), Artifact `15265500981`.
- Position commit trace: [46149420573](https://github.com/eslaulau/FM27-Exporter/actions/runs/46149420573), Artifact `15265211161`.
- Player spatial behavior trace: [46149420588](https://github.com/eslaulau/FM27-Exporter/actions/runs/46149420588), Artifact `15265745391`.
- Movement commit trace: [46149420608](https://github.com/eslaulau/FM27-Exporter/actions/runs/46149420608), Artifact `15265255605`.
- Native simulation / ball trace: [46149420576](https://github.com/eslaulau/FM27-Exporter/actions/runs/46149420576), Artifact `15264744567`.

### Confirmed position cache application path
Machine CALL xrefs confirm:
- `0x42D3910` CALLs `0x2AFB290` at `0x42D4C4C`.
- `0x42D58E0` CALLs `0x2AFB290` at `0x42D5BEB`.

In `0x2AFB290`, the function traverses the match player-pointer array at `match+0x138`, count `match+0x72E`. A state/time-gated path checks player `+0x208` against match tick `+0x154EC`. When `-1 < player+0x208 < match tick`, two qword copies update the active block:
- `player+0x140..+0x147 <- player+0x150..+0x157`
- `player+0x148..+0x14F <- player+0x158..+0x15F`

Correction to any shorthand that called this `+0x150/+0x154`: the two source qword starts are `+0x150` and `+0x158`; overall source region is `+0x150..+0x15F`. The producer is not yet found. Do not equate this routine with the full movement trajectory generator or a Unity Transform update.

### Confirmed but separate candidate handoff
`0x5DBD0` calls `0x61660`; accepted-path logic in `0x61660` calls `0x48ACFD0`, constructs a four-float spatial output using `0x185890DA0`, calls `0x47F2120` and `0x4707AA0`, copies a `0xD0` record to player `+0x1BB0`, and writes candidate/state fields `+0x1C44` and `+0x1C64=0x72`. This does not prove that the `+0x1BB0` record generates the `+0x150..+0x15F` cache block; keep both chains separate until the producer/consumer link is traced.

`0x48ACFD0` calls `0x48ADC70` and `0x494AA30`; the latter is a 12,244-byte time-indexed candidate-index resolver that reads match tick, player coordinates and phase/time context. Exact candidate formula/weights remain open.

### Tactic input state writer
`0x103A10` copies phase role/duty context and invokes `0x104760` / `0x1043B0` to write compact IP/OOP role-duty IDs at player offsets `+0x22D8/+0x22DC` and `+0x22E0/+0x22E4`. Behavior consumers already read these compact IDs. Its incoming receiver/player identity remains to be proven; IP and OOP compact-ID namespaces remain distinct.

### Targeted follow-up committed
- Added `+0x150` and `+0x158` cache-block head/tail labels to `scripts/engine_analysis/scan_native_match_player_fields.py` (commit `131512a622dcb543bc90d1f8dc716cfd02e12529`).
- Added focused decompilation targets `0x4C80`, `0x48ACFD0`, `0x48ADC70`, `0x494AA30`, `0x47F2120`, and `0x4707AA0` to `TracePlayerPositionCommit.java` (commit `f2c7a5aa678cc1338bc5e866629faf61122f179b`).
- Active targeted runs: [Position Commit 46151111444](https://github.com/eslaulau/FM27-Exporter/actions/runs/46151111444) and [Sample Field Trace 46151106928](https://github.com/eslaulau/FM27-Exporter/actions/runs/46151106928). Other workflows were triggered because they share the field-scan script; their results must be checked independently and not mixed.

### Next
1. Identify real MATCH_PLAYER writers of `+0x150` and `+0x158` using same-base-register and caller/object-identity proof.
2. Verify whether `0x4C80` is an actual current-player XY writer.
3. Decompose `0x494AA30` into candidate index, temporal window, spatial threshold and conflict gates.
4. Connect candidate/action output to the cache writer only after direct dataflow evidence. No tactic effectiveness conclusions yet.


### 追加纠错：0x4C80 写的是 player+0x80 时间位置样本子对象

- `0x42D3910` 在 `(match+0xAD0)&8` 条件下，从 `match+0x15360` 与 `match+0x15368` 取对象并调用 `0x42DDE90`。
- `0x42DDE90` 读取对象 `+0x280` 的 match pointer、对象当前坐标 `+0x140/+0x144`，之后调用 `0x4C80(object+0x80, sample, direction/time_index)`。
- 因此 `0x4C80` 的基址是 `MATCH_PLAYER+0x80` 的内嵌时间位置样本子对象。函数内写入的相对 `+0x140/+0x148/+0x150/+0x158` 换算成 MATCH_PLAYER 根对象偏移是 `+0x1C0/+0x1C8/+0x1D0/+0x1D8`。
- 纠正分类：`0x4C80` 是球员时间位置样本子对象的初始化/写入路径，不是 MATCH_PLAYER 当前 XY writer，也不是 MATCH_PLAYER 根对象 `+0x150..+0x15F` 缓存块的 producer。
- 它与 `0x4914F00(player+0x80, tick)` 的时间位置样本 reader 形成 writer→reader 方向的连接；`0x2B08730` 消费该历史样本并与方向 LUT、球员 scalar 组合成四 float sample vector。样本单位及所有 slot 规则仍待解码。
- 专项报告补充： [Position Cache / Candidate Handoff](FM27_27.1.1_PositionCache_CandidateHandoff_Run_461494_20261128.md)。
- 核心规则：offset 相同不代表对象成员相同；所有字段解释必须先还原 base pointer。后续 `+0x150/+0x158` 缓存字段扫描必须证明基址为 MATCH_PLAYER 根对象，而非 `player+0x80` 内嵌子对象。


## 2026-11-28 — Movement record decision gates, role ID map and next spatial consumers

Reference: [Position Cache / Candidate Handoff report](FM27_27.1.1_PositionCache_CandidateHandoff_Run_461494_20261128.md), sections 8–11.

### 0x4915090 candidate record decision gate

Movement Record Consumer Run [46151106991](https://github.com/eslaulau/FM27-Exporter/actions/runs/46151106991), Artifact `15265522744`, confirms `0x4915090` reads player accepted movement record `+0x1BB0`, current XY `+0x140/+0x144`, state `+0x1C64`, candidate index/time `+0x1C44/+0x1C3C`, sample/time context and match tick `+0x154EC`. It is a decision/validation reader that returns pass/fail and fills a caller output record; it does not write final XY.

Directly observed gates:
- one-shot/re-entry flag `param_5+0x10 & 0x100` and eligible player-state codes;
- candidate index/time relative to player time `+0x200`, counters `+0x1E40/+0x1E48` and match tick;
- Euclidean distance between accepted record XY `+0x1BB0/+0x1BB4` and side-selected tactical anchor `match+0x153F8+0x1A0+side*0x60`, compared with global threshold `0x184F84A78`;
- two related-player candidate conflicts using `param_6[0x26]`, `param_6[0x2C]`, their state/index/time and thresholds `0x184C609A4` / `0x184C594D0`;
- phase/side-dependent pitch-boundary checks via match `+0x1556A/+0x15560`, and in some branches future samples at tick +4/+8/+12;
- additional veto helpers including `0xB8700` and `0x782B90`.

The precise units of global thresholds are unknown; do not label them metres/yards. `0x4911C10` consumes this decision output for action-output construction and `0x4863C40` dispatches output, but their buffer still has no proven direct connection to root player active XY/cache writer.

### 0x4936080 multi-sample ranker

`0x4936080` is a 53,578-byte function that initializes multiple 16-byte candidate slots, builds several direction indices from spatial points and reference coordinates using `0x1858B6748`, normalizes scaled deltas when they exceed internal X/Y limits (~150/~200 scan units), and branches on candidate phase/tick/state/side/team relations. It constructs candidate-space/time output slots with score/constraint metadata. Total scoring formula and priority comparison remain open; internal constants are not yet mapped to UI instructions.

### Role/duty compact-ID map completed

Unified native engine Run [46151106940](https://github.com/eslaulau/FM27-Exporter/actions/runs/46151106940) completed success, Artifact `15265973374`. Verified map summary:
- 103 enum entries; 100 mapped; 3 zero fallbacks.
- IP helper `0x104760`: 56 explicit mappings.
- OOP helper `0x1043B0`: 42 explicit mappings.
- IP duties include Defend `0x5B`, Stopper `0x5C`, Covering `0x5D`, Support `0x5E`, Attack `0x5F`, Float `0x60`.
- IP/OOP role-duty compact IDs are distinct namespaces; never copy IDs between phases.

### Next targeted trace

Added four seeds to `TracePlayerPositionCommit.java`, commit `690023e58e2dbc19741f4d7690198297580e73a8`:
- `0x497C730`: post-arbitration spatial/candidate reader (reads current position and candidate-related fields);
- `0x492A2B0`: reads current XY and IP role ID `+0x22D8` through same RDI base register;
- `0x49263E0`: position/time/phase context reader candidate;
- `0x48A8440`: accepted movement record spatial consumer.

Workflow [46151996390](https://github.com/eslaulau/FM27-Exporter/actions/runs/46151996390) is running. The hotspot workflow [46151106952](https://github.com/eslaulau/FM27-Exporter/actions/runs/46151106952) is also still in Ghidra decompilation and has not uploaded its artifact; do not report its results as complete.


### 补充：0x4911C10 将候选验收结果转成四分量动作输出

0x4911C10（13,028 bytes）首先调用 0x4915090 并按返回值更新调用上下文 param_5+0x10 的 0x200 状态位。随后基于内嵌历史样本上下文 player+0x80，调用 0x4914F00 读取 match tick+1 位置样本；必要时调用 0x47BA760 推进历史 ring。它比较样本、当前位置与候选点的二维距离，将坐标差缩放后使用方向 LUT 0x1858B6748 求方向索引，并在 0x168（360 index units）循环域内计算角度差，以 0x5B（91 index units）等阈值分支。多个分支将空间偏移与当前 XY 相加，写入调用者动作输出缓冲区 param_8[4]/[5]（目标 XY）；param_8[6]/[7] 为伴随的运动/向量分量。此函数构造动作输出，不直接写 MATCH_PLAYER 当前坐标，也未证明直接提交到 Transform。

详见专项报告第 12 节。后续沿 0x4863C40 查动作输出接收者，并验证是否进入根 player 的缓存/位置写入路径。


## 2026-11-28 — Per-player movement gates and shot-event mechanics

Detailed report: [Position Cache / Candidate Handoff report](FM27_27.1.1_PositionCache_CandidateHandoff_Run_461494_20261128.md), sections 13–15.

### Run 46151996390: per-player movement orchestration

Run [46151996390](https://github.com/eslaulau/FM27-Exporter/actions/runs/46151996390) completed success; Artifact `15265954020`.

- `0x489DEA0` (36,736 B) is a per-MATCH_PLAYER update orchestrator, direct caller `0x486699E`. It coordinates tick/time/sample-ring state, predictive candidate states, neighboring players and candidate validation. It directly calls `0x48A8440` (at `0x489F6E1`) and `0x497C730` (at `0x48A234A`, `0x48A33AD`, `0x48A46CC`).
- `0x48A8440` checks accepted movement record `+0x1BB0`, current root XY `+0x140/+0x144`, candidate index/state/counters, phase PI record, match tick, history ring, pitch boundaries and neighbor records. It is a spatial/temporal candidate gate, not a coordinate writer.
- `0x497C730` chooses phase PI data from `+0x1350` / `+0x1278`, checks PI masks `0x10/0x60/0x7C), candidate eligibility `+0x23E0), current XY, side-selected tactical anchor, candidate point, phase tick, pitch edge and neighbors. It emits combined result bitsets (including `0x800004200`, `0x80000C200`) that affect the caller candidate state; the bit semantics are not fully mapped.
- `0x492A2B0` reads root player current XY and IP role compact ID `+0x22D8) through same RDI base; ID `0x21` maps to IP FreeRole and triggers a dedicated branch in its spatial parameter routine. Dynamic call owner is not yet identified; no claim on how the branch changes final movement.
- `0x49263E0` reads time-position history, match tick, phase and space/role context, with projection/distance/temporal gates; dynamic owner remains unresolved.

### Run 46151106952: native shot / event hotspots

Run [46151106952](https://github.com/eslaulau/FM27-Exporter/actions/runs/46151106952) completed success; Artifact `15265763286`.

- `0x481A6A0` processes spatial/phase/tick contexts and generates `ADVANCED_SHOT_ZONE_AREA_INFO` 0x30-byte records (vtable `0x4F81528`), appends to the match shot-zone collection and calls `0x4D1F0`. It is an advanced shot-zone spatial record processor, not established as xG or goal probability calculation.
- `0x4C01760` updates team/player event-count fields and writes shot event/payload context, calls `0x498D400`, `0x166400`, `0x164680`, `0x1691C0` and related link/context helpers.
- `0x164680` classifies a target/keeper-relative 2D point into 64-bit region flags; bit semantics still require mapping.
- `0x1691C0` de-duplicates event payloads by player/team/side/type and tick window then dispatches through an event-owner virtual function.
- `0x498D400` has no .pdata runtime-function row. Its two direct call sites from `0x4C01760` are verified, but the provider itself was not decompiled. It remains an explicit gap; no xG formula has been claimed.

### Consolidated remaining gaps

1. Close movement: follow `0x4911C10` output-buffer receiver to the root-player cache producer `+0x150..+0x15F`; keep nested `player+0x80` sample offsets distinct.
2. Close results: recover `0x498D400` code and trace shot/ball trajectory, keeper interaction, and final goal/no-goal result.
3. Only after these paths are closed, map quantitative outputs to role/PI/TI and validate against actual match/season outcomes before constructing tactics.


## 2026-11-28 — 角色敏感方向搜索与 per-player 空间候选门控（Run #46151996390）

专项细节见 Position Cache / Candidate Handoff 报告第 16 节。

### 本轮确认

- Workflow 46151996390 success，Artifact 15265954020，SHA-256 8b3f269c7ec2cdd9b252c5f8381945a59d9f679f5da109b52e9755cb1c164765。
- 0x489DEA0 是 per-player movement-candidate 更新/协调函数，直接调用 0x48A8440 和 0x497C730；其已知上游链包含 0x4865900 → 0x489DEA0。
- 0x48A8440 和 0x497C730 是读取 accepted movement record、当前坐标、phase PI、邻近球员状态和 pitch/tactical anchor 的时空 gate，不是坐标写入器。
- 0x492A2B0 是角色敏感方向/目标点搜索函数：以球员当前 XY 和方向索引为基准，在 360-domain 角度环上按 +0x1E4C 决定的步长扫描候选方向，按场地边界、战术锚点、方向连续性、球员密度、时间/状态和 phase PI 组合项评分，再输出四浮点目标向量。
- 0x492A2B0 直接读取 IP role ID +0x22D8：0x21=FreeRole 进入独立系数分支；0x2D=WideForward 与 0x0A=InsideForward 在指定 build/侧向/几何条件下进入附加缩放分支。角色映射来自 FM27_27.1.1_RoleDutyCompactIds_20261128.tsv。
- 0x492A2B0 caller 尚未识别；当前不将其与 0x489DEA0 或 0x4911C10 画成已闭合因果链。内部系数数值、+0x1E4C 语义、输出 receiver 仍未破解。

### 新一轮精确追踪

- 将 0x492A2B0、0x49263E0、0x497C730、0x48A8440、0x4936080 和样本 ring reader/writer/helper 纳入原生 CALL/JMP scanner。
- 将这些 target 的 incoming callers 设为优先 Ghidra 反编译对象。
- 新增 0x92CC70、0x92CEB0、0x800C40、0x8B2CD0 helper decompilation seeds，追踪输出指针、角色评分输入和候选向量来源。
- 保留 0x4C80 的嵌入式 player+0x80 component 身份，不再将该函数无条件标注为 root-player direct writer；同时追它的非零调用路径 0x42DDE90 和两个直接 caller 候选 0x33320/0x96270。


## 2026-11-28 — Decoded 0x498D400: shot event clock/phase normalizer, not xG

Run [46152699439](https://github.com/eslaulau/FM27-Exporter/actions/runs/46152699439) completed success; Artifact `15266760591`. Old superseded run `46152691333` was cancelled by the shot-workflow concurrency group.

### Key correction

The no-.pdata leaf `0x498D400` is now decoded (83 bytes). Its inputs are match context and a time value. It reads match phase/mode byte `+0x1556A`, flags `+0x15500`, `+0x15546`, `+0x1556C`, `+0xA38`, and an elapsed time scalar. It returns a phase-clamped time value, with branches corresponding to 45, 90, 46–90, 91–105, and 106–120 minute windows; some match/competition states override with `match+0x15546`. The precise semantic names of each phase enum remain to be verified from writers.

It is therefore **not an xG probability/scorer**. Rename concept to `SHOT_EVENT_CLOCK_PHASE_VALUE_NORMALIZER`. `0x4C01760` passes one return into the team-event queue `0x166400` and stores another byte in the shot event payload. The `XG_SHOT_DATA` naming is not evidence that this helper computes xG.

### New supporting mechanisms

- `0x4D930` writes selected shot context record `+0x44 = match tick (+0x154EC)`, `+0x6C = phase time boundary/current minute encoding`, `+0x6D = sub-minute slice`. This independently confirms shot context has time/phase metadata.
- `0x164870` is a 22-byte no-.pdata leaf called by `0x164680`; it checks absolute value of one coordinate component against `_DAT_184E2168C`. It is a secondary target/keeper region geometry threshold, not by itself enough to name a specific goal-mouth region.
- `0x4C01A80` records at most 192 0x14-byte player-link slots, storing type `0x1E`, player side `+0x23C7` and phase `+0x2CF`.
- `0x4D480` creates/looks up sorted tick-indexed event context records via `0xA2960`, writes current player XY or historical sample-ring XY, distance to side-selected tactical anchor, optional interpolated/extrapolated second XY and side/pitch flags. `0x4D930` appends tick/time metadata.

### Current separation of shot mechanisms

1. `0x481A6A0`: advanced shot-zone spatial record generator.
2. `0x164680 → 0x164870`: target/keeper-relative geometric region bit classifier.
3. `0x498D400`, `0x4D480`, `0x4D930`, `0x4C01A80`, `0x1691C0`: shot event time/phase, position context, player links and payload processing.

Actual xG/shot-quality probability, ball trajectory physics, goalkeeper save response and goal/no-goal outcome calculation remain unresolved. Continue from the actual kick action and its ball-kick sample numerical outputs rather than further treating event metadata as a shot quality formula.

Detailed evidence and address-level notes: [Position Cache / Candidate Handoff report, section 16](FM27_27.1.1_PositionCache_CandidateHandoff_Run_461494_20261128.md#16-run-46152699439-0x498d400-+-xg-label-correction).


## 2026-11-28 — Focused 0x3E4E0 caller provenance / UBallKickSample event trace started

The native string/RTTI scan is not sufficient to identify the ball integrator. Prior evidence remains:
- `MATCH_BALL::iterate_one_slice` and `iterate_one_slice` have no direct code xrefs.
- `ball_position` and `ball_velocity` strings have no code xrefs.
- `match_ball_path` is a config key referenced from a settings-registry initializer, not a physics routine.
- `0x3E4E0` is reused by player/tactical sample paths; it is not established as a ball-only integrator.
- It has 26 direct CALL sites in the current static call scan. On one conditional branch it calls `0x42D5DF0` to publish a `UBALL_KICK_SAMPLE_DATA` event; the event name alone does not identify the object or establish ball physics.

### Targeted follow-up

- `scripts/ghidra/TraceShotOutcomeMechanics.java` now imports direct caller function RVAs from the Capstone `native-target-call-xrefs.tsv` for targets `0x3E4E0` and `0x42D5DF0`, so Ghidra will decompile callers even when the -noanalysis project has not populated incoming references. Commit `11ddb9fb4947285013d3d9bc685ab1fcaaeb487a`.
- The generic sampler is relabelled `GENERIC_MATCH_CLOCKED_TIME_POSITION_SAMPLE_WRITER`; `0x42D5DF0` is a candidate event publisher seed, not yet classified. The workflow scan now includes it. Commit `d436a2daef6ed9d8e2a46a0f4598540382a64724`.
- Workflow: [Shot outcome and ball-kick trace / 46153576348](https://github.com/eslaulau/FM27-Exporter/actions/runs/46153576348), completed successfully (its results are summarized below).

### Specific questions to resolve from this artifact

1. For each direct caller of `0x3E4E0`, what is the true base object type and where do its input XYZ/velocity vectors originate?
2. Does `0x42D5DF0` construct/dispatch a ball-kick sample, merely publish a generic movement sample, or do both depending on context?
3. Is there a caller path where the same base object is demonstrably a native match-ball instance (constructor/vtable/RTTI/common-base proof)?
4. Only if a ball-specific object path is proven, trace its state update, contact/collision, goalkeeper response and goal-line/shot-result decisions. Do not infer these from profiler strings or event type names.


## 2026-11-28 — 收敛角色搜索 caller、动作输出父链与球路径核心候选（Run #461528）

六条 workflow 已完成并下载核对：history ring 15266606123；spatial behavior 15266179645；sample fields 15266302868；position commit 15266581274；movement commit 15266600632；native sim/ball trace 15266930230。

新增机器调用证据：0x492A2B0 的两个直接 caller site（0xBEDCB、0xBF14E）都位于 0xBC560–0xC09A5；0x485CA40 在 0x485CAB6 调用 0x4862CB0；0x4862CB0 再调用候选验收器 0x4915090 和 action-output dispatcher 0x4863C40；dispatcher 调用 0x4911C10 构造四浮点动作输出。尚无直接证据证明该输出已提交根 player 当前坐标或 +0x150..+0x15F cache。

`match_ball_path` 字符串引用位于注册函数 `0xBA0690`（settings registry initializer），不是球物理计算入口，已从球物理目标中撤销。

`0x3E4E0` 的实际事件发布调用为 `FUN_1842D5DF0(plVar15,7)`，正确 DLL RVA 是 `0x42D5DF0`。它是通用事件订阅分发器；事件类型 7 的 listener callback 才是后续追踪对象。

本轮已提交下一轮分析改动：位置线新增 0xBC560、0x485CA40、0x4862CB0 seeds 并修复 caller label priority；射门/球线新增 0xBA0690、0x2D5DF0、0x4D930 seeds，修正 XG_SHOT_DATA 误导性标签，并对 0x42D5DF0 明确标为未验证候选。

下一轮唯一优先问题：解出 0xBC560 两个方向搜索调用的参数和门控；解出 0x4862CB0 动作输出 buffer 的接收者；解出 0xBA0690 的实际数值计算与输出消费者，并追踪 0x2D5DF0 的事件订阅者。

## 2026-11-28 — Run 46153576348: 26 generic sample callers recovered; UBallKickSample is an event channel

Run [46153576348](https://github.com/eslaulau/FM27-Exporter/actions/runs/46153576348) completed success; Artifact `15267395387`. Focused Ghidra imported native Capstone direct CALL xrefs for `0x3E4E0` and `0x42D5DF0`.

- Native scan: 172 candidate functions decoded, 342 confirmed CALL/JMP sites.
- `0x3E4E0`: 26 direct call sites imported across 23 unique caller functions.
- `0x42D5DF0`: 13 direct call sites.
- `SCANNER_CALLERS_IMPORTED=39`; `CALLERS_DECOMPILED=28`.

`0x3E4E0` receives a sample-context object whose `+0x4F) points to match, reads match tick `+0x154EC), takes a four-float spatial vector and a scalar, scales/normalizes X/Y deltas, quantizes direction through LUT `0x1858B6748`, and maintains a match-clocked `0x40)-byte sample ring. It is a generic spatial/time sample writer, not a proven ball integrator.

On a conditional branch it publishes `UBALL_KICK_SAMPLE_DATA::EVENT_T`: checks match subscriber list `+0x15588), subscriber flag `entry+0x44 & 0x80), creates payload with RTTI `0x185205250), magic `0x426c4b7300000000) and scalar `param_5), then calls `0x42D5DF0(list,7,event)`. `0x42D5DF0` is the generic dispatcher: checks `1 << event_id` bit and invokes listener vtable `+0x10`. Event subscriber/callback implementations remain unmapped; the event name alone does not prove the ring context is MATCH_BALL.

New object-identity correction: clone/relocation routine `0x28D3D80` remaps `match+0x153C8` by indexing cloned team player arrays using target object's `+0x2CF` and `+0x23C7`, confirming this is a player/player-derived actor pointer, not ball. Thus `0x19EDD0` is player/actor spatial prediction context, not proof of ball physics.

`0x42DBA60` reads a MATCH_PLAYER-shaped first parameter (`+0x140/+0x144) XY, `+0x280) match, `+0x23C7) side, `+0x2CF) phase, `+0x21C4) stats) and supplies a separate sample-context parameter `param_4` to `0x3E4E0`; ownership of param_4 is unresolved. Targeted upstream trace [46154099511](https://github.com/eslaulau/FM27-Exporter/actions/runs/46154099511) completed successfully; Artifact `15267111391`.

Movement output edge: [Run 46153936976](https://github.com/eslaulau/FM27-Exporter/actions/runs/46153936976), Artifact `15267101180`, contains `0x4863C40` action-output builder candidate, calling `0x4911C10)/`0x4915090`; one static pointer at `.xcode:0x1825D158` labels it `MOVEMENT_DECISION_ACTION_OUTPUT_DISPATCHER`. Its caller and position-cache receiver remain unresolved.

Detailed address-level record: [Position cache / candidate handoff report, sections 17+](FM27_27.1.1_PositionCache_CandidateHandoff_Run_461494_20261128.md#17-run-46153576348-26-caller-recovery-and-uballkicksample-event).


## 2026-11-29 — 新增 MATCH_BALL 时间样本更新入口，撤销配置字符串误判

复核 Run 46153936923 / Artifact 15266717938：`0x47C5350` 在 match phase `+0x1556C == 1` 时进入 `0x47C58C0`。该函数取 `*(match+0x12A40)` 对象，并在 tick/未来样本处理路径中反复调用 `0x47BA760`。该目标方法具有 MATCH_BALL RTTI 引用。

`0x47BA760` 读取/推进 MATCH_BALL 对象内以 `*param_1` 为根的时间索引 ring；记录步长 `0x40`，向量样本通过场地尺度缩放、必要时降尺度、方向 LUT `0x1858B6748` 量化，并计算 3D 向量长度后更新当前样本索引/相对位置。它直接调用 `0x47BC8A0` 与 `0x47BAC10`，现已加入 Ghidra target list。

`0xBC560` 的解码进一步确认：同一分支内两次调用 `0x492A2B0`，两次都输出到保存的临时目标点；第一次失败且球员候选计数 `+0x3C7` 或步长 `+0x1E4C` 未达到 6 会终止该分支；达阈值则以另一标志重试，成功后把四浮点目标写入 `*param_7` 并计算相对当前 XY 的距离/评分。

纠错：`match_ball_path` 是 `0xBA0690` settings registry initializer 中的配置键，不是球物理计算。`0x3E4E0` 调用 `0x42D5DF0`（ImageBase `0x180000000`），不是 `0x2D5DF0`；后者已从 targets 中删除。`0x42D5DF0` 是通用 match-event subscription dispatcher。

本轮代码改动：位置分析脚本新增 `0x47C5350/0x47C58C0/0x47BA760/0x47BC8A0/0x47BAC10/0x47D3650/0x47C9600` seeds 与 scanner targets；shot trace 移除错误的 `0xBA0690` 和 `0x2D5DF0` targets，并把 `0x42D5DF0` 重命名为 generic subscription dispatcher。


## 2026-11-29 — MATCH_BALL 样本进入球员候选可达性公式（Run #46206321495）

新产物 Artifact 15288345940（Position Commit trace）确认：`0x4936080` 候选 builder 在 `0x4937DE4` 调用 `0xC6A70(MATCH_BALL, match_tick)`，随后 `0x4937E32` 调用 `0xC6E50(candidate_player, candidate_context, MATCH_BALL, future_tick)`；若 C6E50 返回 false，候选分支清除 mask bit `0x2000` 并走失败路径。第二次 `0xC6A70` 调用在 `0x4938953`，受 candidate mask `0x400` 分支控制。

`0xC6E50` 比较距离/时间需求与个体可用移动阈值：`required_rate = distance × C_distance / (delta_tick × C_tick)`；distance 由 `0x48A6E20` 读取 MATCH_BALL 的时间样本和球员候选位置，在 side/phase/player relation 上下文筛选后计算二维欧氏距离。allowance 使用 match 配置 `+0x14A60` 的 `+0x0C/+0x34` 字段和 player 派生量；player 派生量来自虚表 `+0x30`（部分对象缓存 `+0x442`）、match 标定值 `+0x14978`、player `+0x56/+0x2C6/+0x2CE`，存于 player `+0x2B4`。delta tick 大于 0 时以 `allowed_rate > required_rate` 返回布尔值。

这建立了一个真实的量化行为机制：ball sample position/time + candidate player position + future tick + player movement capability → candidate accepted/vetoed。它证明球的位置/时间直接参与球员行为门控，但不能单凭这一条得出最佳角色/PI。

本轮新增独立 Ghidra seeds/workflow targets：`0xC6A70`、`0xC6E50`、`0x48A6E20`、`0x47C8120`、`0x47C82C0`，确保参数、caller 和 return consumers 能单独还原；下一轮追 MATCH_BALL 样本更新、接触/碰撞、门将、球门线和比分结果消费者。


## 2026-11-29 — 角色/职责 compact ID 已连到原生行为分支

Run `46206989914`（Player Spatial Behavior, Artifact `15288012099`）和其字段 xref 确认 `MATCH_PLAYER+0x22D0` 是 IP role/duty context，四个运行时 compact 字段由 `0x103A10` 写入：
- `+0x22D8`：有球角色 ID；`0x104760` 将输入枚举 bitmask 映射为 compact ID。
- `+0x22DC`：有球职责 ID；普通职责经 `0x104760` 转换，并包含特殊角色状态分支。
- `+0x22E0`：无球角色 ID；`0x1043B0` 转换。
- `+0x22E4`：无球职责 ID；`0x1043B0` 转换。

经核对 `FM27_27.1.1_RoleDutyCompactIds_20261128.tsv` 的精确映射：IP `FreeRole=0x21`、`InsideForward=0x0A`、`WideForward=0x2D`；IP duties `DefendStopper=0x5C`、`Support=0x5E`、`Attack=0x5F`。OOP `TrackingAttackingMidfielder=0x4D`、`TrackingCentreForward=0x58`。

字段扫描捕获到具体原生消费者的比较指令：
- `0xBC560` 比较 IP role `+0x22D8 == 0x15`（BallWinningMidfielder）；其方向搜索调用链还会进入角色敏感 `0x492A2B0`。
- `0xA79A0` 比较 IP duty `+0x22DC == 0x5C`（DefendStopperDuty）。
- `0x48B68D0` 检查 IP roles `0x12`（AdvancedCentreBack）、`0x10`（BallPlayingGoalkeeper）、`0x2F`（WideCentreBack），并显式比较 duties `0x5F`（Attack）、`0x5E`（Support）；同一函数还检查 OOP roles `0x35`（SweeperKeeper）、`0x36`（LineKeeper）。
- `0xA8F70` 对 OOP role `+0x22E0` 比较 `0x58`（TrackingCentreForward）与 `0x4D`（TrackingAttackingMidfielder）。

这一步证明角色/职责 compact IDs 真实进入 movement/candidate/phase 行为代码，而不只是战术界面的标签。当前只确认了条件分支使用哪些 ID；每个分支具体生成哪种位置目标、改变哪个候选位/输出向量，必须通过本轮新增 Ghidra seeds 进一步解码，不能仅凭 enum 名称推测。

### 动作输出目前的证据界限

`0x4863C40` 由 `0x4862CB0` 的 pipeline 调用，且在 `.xcode` 静态表 `0x1825D158` 有 `MOVEMENT_DECISION_ACTION_OUTPUT_DISPATCHER` 函数指针。其解码签名接收 player、ball/sample context 和多个输出缓冲区；它会调用 `0x4911C10`（动作输出构造）与 `0x4915090`（候选验收），向 `param_7` 结构写四浮点位置/向量、flag、tick/状态信息，并根据 MATCH_BALL 的未来样本进行额外分支。但仍未证明这个结构最终提交到 MATCH_PLAYER 当前坐标 `+0x140/+0x144` 或缓存 `+0x150..+0x15F`。

下一轮优先反编译 `0xA79A0`、`0xA8F70`、`0x48B68D0`，把每个 compact ID 比较条件映射到返回位/输出字段；同时沿函数表 `0x1825D158` 查 `0x4863C40` 间接调用者和 `param_7` 接收者，闭合动作到位置提交。


## 2026-11-29 — 角色/职责开始改变候选位移数值；动作记录应用链的新入口

`0x48B68D0` 是由 `0x4850710`、`0x4856010`、`0x4911C10`、`0x497C730`、`0x4864AB0`、`0x48EFBC0` 等多个阶段直接调用的 directional spatial candidate builder。其 `param_1+0x22D0` 战术角色/职责上下文包含 IP role ID (+8) 与 duty ID (+0xC)，OOP role ID 从 `+0x22E0` 区域传入；具体条件会调整候选方向位移幅度或改变候选门控。

### 已解出的数值分支（单位尚未映射）

- IP BallPlayingGoalkeeper `role=0x10`：候选点与当前参考点的平面距离先减 `10.973`；此角色分支把该偏移常数改为 `5.4864`。同一角色还进入专门的 phase/side/目标高度相关缩放分支，并应用独立全局乘数 `UNK_184F945F0`。
- IP duty Attack `0x5F` 与 IP role BallPlayingGoalkeeper `0x10` 共用特殊候选评分/位移缩放路径；其他角色/职责调用 `0x8CEAC0` 校验后选取基础系数。
- IP duty Support `0x5E` 在普通职责路径中选择另一项全局系数（`UNK_184E51DC0` 的索引 1 vs 0）。
- OOP Sweeper Keeper `0x35`、Line Keeper `0x36` 在其门将候选路径中分别乘以 `UNK_184F81C90`、`UNK_184F84EEC`；这会进入方向 LUT 取样的位移幅度。
- IP NoNonsenseGoalkeeper `0x31` 在同一大函数的另一段候选修正中使用专属乘数 `UNK_184F84EEC`。
- IP AdvancedCentreBack `0x12` 在 phase PI mask `0x10` 条件满足时调用 `0x4814870`；该 helper 若返回 true，候选路径即被跳过。
- IP WideCentreBack `0x2F` 在一个匹配状态/PI/上下文条件组合的候选拒绝表达式中作为例外值；本轮已将 `0x4814870` 加入反编译种子，并会对 `0x2F` 的完整条件继续还原。

这些是原生代码中实际的数值系数/分支，不是根据角色名推断的足球行为。系数的游戏空间单位、全局常数数值，以及每个候选向量最终如何转换为玩家位置还未完全映射，因此不能现在就把它们当作战术排名结论。

### 动作输出进入球员对象的下一段

`0x4850710` 遍历 match player slot，按 `slot = side + phase*0x1A` 定位动作表记录；先调用 `0x4856010` 生成该球员行为/候选结果，再做全局后处理 `0x85E350`。每个表槽以 `0xD0` 字节为 stride，结果随后被复制到 `MATCH_PLAYER+0x1D50`（`memcpy` 长度 `0xD0`），并调用 `0x11D910(player, match_context, tactic_context, action_record)`。这已经把“生成动作记录”推进到“将动作记录应用到球员状态”的明确候选入口。

`0x11D910` 是否把该记录写入 `MATCH_PLAYER+0x140/+0x144` 当前坐标，写入 `+0x150..+0x15F` 缓存，还是转交给 Unity/其他运动子系统，仍未证明。已将 `0x11D910`、`0x85E350`、`0xA32E0` 和 `0x4850710` 加入下一轮 caller/decompile targets。

### 球碰撞/比赛结果线

`0x47BC8A0`（MATCH_BALL sample contact/collision preprocessor）对球时间样本执行逐步位置/速度更新。它读取 world `+0x11ED0` 的碰撞几何记录（stride `0x60`），对法线点积/负向穿入条件进行纠正，按碰撞记录类型调用 `0xD6FE0` / `0xD77F0`，并通过 `0x28BD0` 等几何辅助对新位置/速度作修正。可确认这是 MATCH_BALL 时间样本的环境几何接触/碰撞响应；当前未证明这些碰撞记录包括球员/门将，也未确认 goal-line crossing 或进球比分判定。

原生字符串扫描以前的 `goalkeeper_save`、`goal_line`、`shot_result` 未发现代码引用。新一轮额外扫描明确加入 `GOAL_SCORED/GOAL_EVENT/MATCH_GOAL/SCORE_CHANGE/SCORE_UPDATE/GOALKEEPER_SAVE/GOALKEEPER_CONTACT/BALL_CONTACT/BALL_COLLISION/CROSSBAR/GOALPOST/NET_CONTACT` 等精确键，作为查找线索而非预设语义。


## 2026-11-29 — 中断恢复检查点：球员动作应用器与 MATCH_BALL/比分计算链

### 当前项目主线（不可偏离）

查明 FM27 原生比赛引擎中决定球员行为和比赛结果的数值计算链；先闭合 tactic enum → native role/duty/PI inputs → player candidate/decision → action record → actual player position，再闭合 ball state/sample → movement/shot/contact → final goal/score outcome。只有在输入、输出、调用者和消费者都由原生代码证据确认后，才反向设计并做赛季验证战术。当前不交付未经机制验证的战术结论。

### 最新仓库状态

- 当前 main HEAD：`05f519c46fb3ec90260bf947ad31dd404d40f05e`（修复原生球/比分字符串扫描 workflow 的 Bash line continuation）。
- 上一个机制代码提交：`bf66e3db849df806b514fcba92a4c52d123680b9`（新增 `0x11D910` action-record applier、`0x85E350` action table postprocessor、`0xA32E0` action row finalizer、`0x4814870` role candidate gate 的反编译/调用追踪目标）。
- 进度日志与本报告是本项目后续迭代的恢复入口。

### 最新已完成的可复用 Actions 产物

| Run | 状态 | Artifact | 已确认内容 |
|---|---|---|---|
| `46208350026` | success | `15287574808`（940,447 bytes） | Native ball/string scan，27 个检索词、37 个字符串命中、89 个代码引用；新增 `GOAL_*`、`SCORE_*`、keeper/contact/crossbar/net 等词未出现对应字符串命中。不能据此否定算法存在，接下来从数值字段与结果消费者追踪。 |
| `46208257598` | success | `15288404077`（1,141,873 bytes） | 候选→动作调用关系、`0x4863C40` 的 action-output dispatcher 和 `.xcode` 函数指针表映射。 |
| `46208257573` | success | `15288093419`（9,035,052 bytes） | MATCH_PLAYER role/duty 字段写入者/消费者、候选空间行为调用关系。 |
| `46208257572` | success | `15288648016`（42,350 bytes） | history ring 的直接调用者身份。 |

### 仍在运行的两条关键任务（此检查点时）

- [Run `46208257568`](https://github.com/eslaulau/FM27-Exporter/actions/runs/46208257568)：位置/动作应用链；Ghidra 正在反编译 position writer、tick stage 和 candidate caller graph（已完成 package verification、native CALL scan、Java/Ghidra setup；尚未上传 artifact）。它包含 `0x11D910`、`0x85E350`、`0xA32E0`、`0x4850710` 等新目标。**此任务完成后首先取 artifact，不要重复发起同样的全量任务。**
- [Run `46208257601`](https://github.com/eslaulau/FM27-Exporter/actions/runs/46208257601)：player sample/accepted-record field source trace；Ghidra 正在反编译 sample field readers 和 action output callers（此检查点时 7/11 steps 已完成）。

### 已确认的核心机制（不要重复研究起点）

1. 战术配置被 `0x103A10` 转为 MATCH_PLAYER 四个 compact IDs：IP role `+0x22D8`、IP duty `+0x22DC`、OOP role `+0x22E0`、OOP duty `+0x22E4`；转换器为 `0x104760`（IP）和 `0x1043B0`（OOP），映射表 `FM27_27.1.1_RoleDutyCompactIds_20261128.tsv`。
2. `0x492A2B0` 是 360-domain 角色敏感方向候选搜索，两个直接调用点位于 `0xBC560`；`0xBC560` 会在不同标志下重试并将四浮点目标点写入候选输出上下文。
3. `0x4936080` 通过 `0xC6A70` 确认/推进 MATCH_BALL 时间样本，并通过 `0xC6E50` 对候选球员目标执行距离/时间/个体移动能力可达性门控；false 会拒绝候选并清除状态 bit `0x2000`。距离由 `0x48A6E20` 从 MATCH_BALL 时间样本和候选位置计算。
4. MATCH_BALL tick 侧：`0x47C5350 → 0x47C58C0 → 0x47BA760`。`0x47BA760` 推进 MATCH_BALL 时间索引样本 ring，并调用 `0x47BC8A0`、`0x47BAC10`。`0x47BC8A0` 处理 MATCH_BALL 的时间样本，并有 world collision geometry 子路径；目前未证明其包含 player/keeper contact 或 goal-line 判定。
5. `0x48B68D0` 是多个候选/动作阶段共用的空间候选生成/变换器；具体 IP role/duty/OOP role 会选用不同的位移/评分缩放分支。已解得 IP BallPlayingGoalkeeper `0x10` 的一个平面距离偏移常数从 `10.973` 改为 `5.4864`，IP AttackDuty `0x5F` 与它走特殊分支，SupportDuty `0x5E` 选不同系数；OOP SweeperKeeper `0x35` / LineKeeper `0x36` 走不同乘数。常数单位与最终角色效益仍未确认。
6. `0x4850710` 遍历 player slots，调用 `0x4856010` 与相关候选/空间函数，生成每槽 `0xD0` 字节动作记录，经后处理后复制至 player `+0x1D50`，并调用 `0x11D910(player, match_context, tactic_context, action_record)`。**`0x11D910` 是否写入 root position `+0x140/+0x144` 或 movement cache `+0x150..+0x15F` 是当前最关键未闭合边。**
7. `0x3E4E0` 是通用 match-clocked spatial sample ring writer；其 `UBALL_KICK_SAMPLE_DATA` 是事件类型，事件 ID 7 通过 `0x42D5DF0` 通用 listener dispatcher 分发。不能仅凭事件名认定这是 ball physics。
8. `0xBA0690` 的 `match_ball_path` 字符串只是 settings registry initializer 配置键，已撤销其球物理身份；`0x42D5DF0` 是通用 event dispatcher，不是 ball solver；`0x498D400` 是 shot event clock/phase normalizer，不是 xG。

### 工作流卡顿原因与执行纪律

- 修改公共 `DecompileMovementXrefFunctions.java` 会触发多个 workflow 的 `push.paths`，使多个大型 Ghidra 项目同时启动；部分任务在 Ghidra decompilation step 停留较久。这是本轮并发过量的主要风险，不是引擎分析本身卡死。
- Native string scan 的一次失败是 YAML/Bash continuation 错误：`shot_result` 后缺 `\`，造成下一行 `--term` 被当成 shell 命令。已在 `05f519c` 修复；替代 Run `46208350026` 已 success。
- 后续修改优先只提交 progress/report 文档，不触发 workflow；分析代码修改应尽量集中到一个明确 target workflow。不要同时更改多个 workflow 共同依赖的 shared Ghidra script 后任由所有工作流全量并发。
- 不再重新扫描已完成的 role field / sample field / history ring；下载并复用已有 artifacts。只对剩余 unresolved call edges 做窄范围补充。

### 下一步（恢复顺序）

1. 取 Run `46208257568` artifact，检查 `0x11D910` 的完整 decompilation：确认它读取 `player+0x1D50` 哪些字段，是否写 `+0x140/+0x144`、`+0x150..+0x15F`、`+0x80` sample component，或调用其他运动系统。追它所有 caller 和直接 callees。
2. 若 `0x11D910` 不写根坐标，则从其写入对象/虚表函数继续追，直到找到 MATCH_PLAYER active XY 的实际 writer；沿 `0x2AFB290`、`0x42D3910`、`0x42D58E0` 对齐同一 player pointer 与 tick。
3. 取 Run `46208257601` artifact，检查哪些 native functions读取/写入 `+0x1BB0` accepted movement record、`+0x1D50` action record 和 `+0x140/+0x144` active coordinates，构建真正的接受→应用→提交链。
4. MATCH_BALL 线暂不再搜关键词；沿 `0x47BC8A0` / `0x47BAC10` 写入的球样本/状态字段找 consumer、碰撞响应、射门/触球记录、比分状态写入者。用数值字段和 event callback vtable tracing，不依赖名字命中。
5. 把已确认的 role/duty branch、ball-reachability gate 与 action position commit 完全对齐，再建立可测试的 tactic hypotheses；每条 hypothesis 对应具体 native input、期望行为变量和真实比赛指标。未闭合结果链前不宣称任何角色/PI/TI 组合最佳。


## 2026-11-29 — 首次闭合候选动作到 MATCH_PLAYER 实际位置写入（Run 46208257568 / 46208257601）

### 产物

- Position/action trace Run `46208257568`, Artifact `15288876598`（2,647,986 bytes）。
- Player sample source/field trace Run `46208257601`, Artifact `15288896548`（8,949,577 bytes）。
- 本轮检查本地解压产物：`/mnt/data/fm27-live-review/action-record-applier-trace/` 与 `/mnt/data/fm27-live-review/sample-field-consumer-trace/`。

### 1. `0x945C0 → 0x96270 → 0x4C80` 是真实的 per-player active position writer path

`0x47C5350` match-state dispatcher 在 phase `+0x1556C == 5` 分支调用 `0x945C0`。`0x945C0` 初始化空间/样本 context，更新两队 player slot 状态、ball context 与未来样本窗口，然后调用 `0x96270` 两次（sites `0x94CB2`、`0x94F57`），分别处理 match 的 player-list context。

`0x96270` 从 `param_1+0x138 + slot*8` 逐个取 MATCH_PLAYER root pointer。每个 player 读取 root `+0x140/+0x144` 当前 XY、`+0x150..+0x15F` 的位置/运动缓存、`+0x208/+0x210` 时间索引与候选时间、`+0x23C4/+0x23C6/+0x23C7` 状态/side context、`+0x280` match 等字段。它依据玩家类型/阶段/当前候选记录/场地和 team context 形成四浮点目标样本。

当 `player+0x208 == -1` 等特定候选样本无效条件成立时，`0x96270` 调 `0x96E00` 重新生成 player movement/action candidate。这个 wrapper 依次调用 `0x83B820`、`0x83CDD0`、`0x856010`，处理 player 的 accepted movement record `+0x1BB0` 和 candidate context，再经 `0xA32E0` 整理输出动作记录。`0x96270` 读取 `0x96E00` 生成的四浮点目标，并进行当前点/目标点距离、future tick 余量、场地边界及状态门控。

通过空间/时间门控后，`0x96270` 调 `0x4C80(player+0x80, &target, 0x5A)`，之后清理 `player+0x1BB0` accepted movement record。两个调用点均在 `0x945C0` 函数体内。

### 2. `0x4C80` 的组件偏移已准确映射到 MATCH_PLAYER root 坐标

`0x4C80` 的 `param_1` 是嵌入的 player sample component。当 caller 传 `player+0x80` 时：
- component `+0xC0/+0xC8` = MATCH_PLAYER root `+0x140/+0x148`：四浮点样本的前两个 64-bit 槽，包含当前 XY；
- component `+0xD0/+0xD8` = MATCH_PLAYER root `+0x150/+0x158`：同一四浮点样本复制到位置缓存向量；
- 它另写 ring sample、direction/time index、tick metadata。

因此 `0x96270 → 0x4C80(player+0x80)` 是从候选目标到 MATCH_PLAYER 当前坐标字段和位置缓存字段的明确 native write path，不只是意图记录或 caller output buffer。

### 3. `0x2AFB290` 是另一个条件式 position-cache → current-position commit stage

`0x2AFB290` 被 `0x42D3910`（site `0x42D4C4C`）和 `0x42D58E0`（site `0x42D5BEB`）调用。其循环中，若 player state byte `+0x1233 > 0x84`、player time index `+0x208` 已有效且小于 `match+0x154EC` 当前 tick，则执行：

`player+0x140..+0x14F ← player+0x150..+0x15F`

随后进入该 player 的当前 tick position/spatial update path。它为“缓存向量变成当前 active position”提供另一条明确证据。此函数不读 `player+0x1D50`，所以不可把 `0x11D910` 写入动作记录直接画成 `0x2AFB290` 的输入；中间的 cache producer/consumer 要单独闭合。

### 4. 对 `0x11D910` 的重新定性

`0x11D910` 有两个直接 caller：`0x4850710`（site `0x4852BB2`）和 `0x42D7AC0`（site `0x42D7B96`）。它写动作记录 type `0x6E`、四浮点目标/位移向量、direction LUT 派生量、scalar 与 flags 到 `player+0x1D50` 的 0xD0-byte record。函数自身没有写 `player+0x140/+0x144` 或 `+0x150/+0x158`。因此它应被标注为 player action-record encoder/finalizer，不是 active position writer。

`0x42D7AC0` 被 `0x42D3910` 调用。该 match/tick 阶段先根据 `player+0x1BB0` accepted record 与若干候选门控整理 `player+0x1D50`，随后 `0x42D3910` 再调用 `0x2AFB290`。这说明二者在同一 tick orchestration 中出现，但 action record 到 position cache 的直接因果关系仍未证明。

### 5. 现在已经闭合与仍待闭合的因果关系

已闭合：`role/duty/PI + player/match/ball sample context → 0x856010 candidate/action computation → 0x96E00 candidate output → 0x96270 spatial/time/range gate → 0x4C80(player+0x80) → root +0x140 current XY and +0x150 cache`。

尚未完全闭合：
- `0x4850710 → 0x11D910 → player+0x1D50` action record 的消费者；它是否影响 `0x96270`、+0x150 cache 或另一套运动动作执行器。
- `0x2AFB290` cache→current commit stage 与 `0x96270` direct component writer 两条路径何时各自生效、是否在不同 player state/duty/phase 使用。
- 不同 compact role/duty/PI 在 `0x856010`/`0x48B68D0` 的具体系数和 candidate branch 如何改变最终 target vector；数值单位和输出效益需对齐实战数据。
- MATCH_BALL collision/keeper/goal-line/score result 的最终消费者仍未闭合。

### 下一步

1. 追 `0x42D7AC0` / `0x11D910` 写入 `player+0x1D50` 的所有直接/间接读者，确定它和 `+0x150` cache 的关系。
2. 把 `0x96270` 的候选分支与 `0x856010`/`0x48B68D0` role/duty/PI 的输出字段做逐项匹配，列出条件→目标点→距离/时间门控→位置写回。
3. 对比 `0x96270` 与 `0x2AFB290` 两个写入/提交路径的 phase、state、time gate；不把同一字段写入的不同阶段混为一谈。
4. 最后继续球状态到碰撞/门将/比分的结果链。完成结果消费者后才进入四后卫战术反向组合和比赛验证。


## 2026-11-29 — 下一轮窄范围追踪：MATCH_PLAYER +0x1D50 action record 的所有消费者

前一轮已确认 `0x11D910` 将 0xD0-byte action record 写到 `MATCH_PLAYER+0x1D50`，但本函数自身不写活动坐标；当前真正的位置写入由 `0x96270 → 0x4C80(player+0x80)` 完成。为补齐两条链之间的缺口，新建独立扫描器 `scan_native_action_record_fields.py`，只扫描 root offset `+0x1D50`，并沿用现有 Ghidra caller decompiler 中已存在的 `PLAYER_ACTION_RECORD_APPLIER` 优先级。

新增独立 workflow `.github/workflows/fm27-action-record-consumer-analysis.yml`，只由该 workflow 和 wrapper 脚本变更触发；不修改共享 Ghidra 脚本、不触发其他多个 Ghidra workflow。目标包括 `0x11D910`、`0x42D7AC0`、`0x4850710`、`0x96E00`、`0x96270`、`0x945C0`、`0x4C80`、`0x2AFB290`、`0x42D3910`。

新 workflow 输出必须回答：哪些函数读/写 `player+0x1D50`；它的 0xD0 record 哪些字段被使用；是否将 action vector 复制/转换到 root `+0x150/+0x158` 或直接传给下一层 movement executor；`0x42D7AC0` 的 accepted record path 和 `0x4850710` phase action-table path 是否最终汇入同一个 movement cache writer。


## 2026-11-29 — `+0x1D50` action record 的真实读取分支与球碰撞辅助函数定位

### 专项 workflow

Run [46209300006](https://github.com/eslaulau/FM27-Exporter/actions/runs/46209300006) completed success; Artifact `15288778933` (312,307 bytes)。仅扫描 MATCH_PLAYER root `+0x1D50`，未触发共享 Ghidra 扫描链。文件清单/现场分析在恢复容器 `/mnt/data/fm27-live-review/action-record-consumer-latest/`。

### 1. 已确认 `0x4856010` 是 +0x1D50 action record 的实际消费者

字段扫描的机器指令 xref 中，`0x4858967` 位于函数 `0x4856010`，指令为 `lea rdx,[rsi+0x1D50]`。Ghidra decompile 将 `rsi` 识别为 MATCH_PLAYER root；在该函数内，当 `param_8[0x15]+8 == param_1` 且 `player+0x1C64 == 'n'`（byte `0x6E`）时，执行 `memcpy(param_7, player+0x1D50, 0xD0)`，将已缓存动作记录原样拷入本轮 output record。该条件分支绕过其后常规候选生成流程。

这证明 +0x1D50 是一个可被下一轮 per-player action generator 复用的 0xD0-byte action-state/output cache。它并非纯日志或仅由 `0x11D910` 单向写入的死记录。但 `0x4856010` 将记录复制到 `param_7`，后续由 `0x4850710` 的 action-table/postprocessor 链处理；当前未证明该 0xD0 record 直接写入 `+0x150..+0x15F` 或 `+0x140..+0x14F`。

### 2. `+0x1D50` 的写入、读取、克隆角色分工

- `0x4850710` 每队/阶段遍历 player slots，调用 `0x4856010` 得到 0xD0 action output，经过 `0x85E350` 后复制到 player `+0x1D50`，并经 `0x11D910` 写入 action type `0x6E` 与目标/向量/方向字段。
- `0x42D7AC0` 从 accepted movement record `+0x1BB0` 构造另一条 per-player action output；满足其条件时同样复制 `0xD0` 到 `player+0x1D50` 并调用 `0x11D910`。它由 `0x42D3910` 调用。
- `0x2B05590` 在 player/match clone state copy 时调用 `0x42D2570`，把源/目标 player 的 `+0x1D50` 子结构按相同机制复制/重定位；这说明 action state 作为球员状态的一部分参与 clone。
- field scanner 同时命中若干 `+0x1D50` 位移，但多数属于栈局部变量、allocator 容量/结束指针或其他类型对象（例如 `0xBA0690` 中 `rsp+0x1D50`），不能当成 MATCH_PLAYER action record 读者。当前确认的 player-root 实际 consumer 是 `0x4856010`，clone/copy path 是 `0x2B05590`→`0x42D2570`。

### 3. MATCH_BALL 几何碰撞链的进一步分类

`0x47BC8A0` 读取 `world+0x11ED0` 的 collision proxy/geometry collection；记录以 `0x60` 为步长，包含 geometry instance/part index、边界/法线、四边形顶点与 radius/plane 参数。它先按候选球 sample segment 检查法线平面穿入与边界，再对几何对象的 virtual slot `+0x10` 返回值分支处理。返回类别 2 进入 `0xD6FE0`，类别 3 进入 `0xD77F0`；类别 1 走额外的 sample/segment intersection path。

`0xD6FE0` 使用 geometry record 的 4 个顶点 `+0x90..+0xA8`、face normal/plane，以及球 sample 的 current/previous position/velocity 计算扫掠线段与多边形面的交点/覆盖关系；必要时调用 `0xD77F0` 做后续相交处理。

`0xD77F0` 依据 geometry record 的法线、顶点和 `+0x60` 半径参数解扫掠球体/胶囊式的接触交点；有效接触时调用 `0x184BEB910` 生成修正响应，并向调用者输出接触位置、法线/方向和命中标记。`0x47BC8A0` 再用这些输出修正时间样本的 position/velocity，最后将样本记录写回 0x40-byte ring。

因此当前确认的是 **MATCH_BALL sample → pitch/world collision geometry contact → corrected trajectory sample**。几何代理的具体 RTTI 类型与是否涵盖 goal posts/net/player bodies 尚未完成枚举；不能因此声称已破解门将扑救或进球结果。

`0x47BAC10` 在 `0x47BA760` 完成一个时间批次的样本推进后执行：读取 ball sample ring 及 future sample/tick span，比较球样本相对双方 anchor `match tactical context +0x1A0/+0x200` 的距离/方向，并用方向 LUT `0x1858B6748` 在 0x168=360 index 环内比较角差；更新 sample-context `+0x2F6/+0x2F7` 等预测/阶段状态 flag。其 flag 的语义尚未解码，暂标为 trajectory/anchor postprocessor，不命名成进球/射门判定器。

### 4. 本轮实际推进与剩余缺口

已推进：`+0x1D50` 从单向 action-record writer，推进为 `writer → cached record → 0x4856010 conditional reuse → action-table output` 的闭环；独立证明它不是 active player XY writer。球侧推进为 collision proxy → polygon/swept-volume contact helpers → corrected MATCH_BALL sample ring。

仍未闭合：
- `0x4856010` 的 `param_7` output 何时在 `0x85E350` 中被改变，哪些 `0xD0` 字段最终成为下一轮动作命令；它与 `0x96270 → 0x4C80` 坐标更新路径是否有关，尚未建立直接 memcpy/call dataflow。
- `0xD77F0 → 0x184BEB910` 的响应是否覆盖球门柱/门网/球员身体等对象类别；当前只确认通用几何接触响应。
- MATCH_BALL 的 sample-context flags `+0x2F6/+0x2F7` 后续消费者、球员/门将触球 callback、goal-line crossing 和 team score/stat writer 仍未知。

### 下一步

1. 反编译 `0x85E350`、`0xA32E0`、`0x42D2570`，精确解 action record 的字段复制、类型 `0x6E` 和 `0x1C64=='n'` 条件的输入/输出语义。
2. 查 `0x4856010` 输出 record 与 `0x96270` / `0x4C80` 的 shared output/table consumer；只在确认字段传递或同一对象指针后合并链路。
3. 沿 `0x184BEB910` 和 world geometry proxy vtables 分类碰撞对象，优先确认 goal frame/net 与 player/keeper body collider 是否在 `world+0x11ED0` 体系中。
4. 找 sample flags `+0x2F6/+0x2F7` 和 team score/stat fields 的真实 readers/writers；不用更多关键词扫描替代数据流追踪。


## 2026-11-29 — 建立 MATCH_BALL sample-context flag 的专用读写追踪任务

`0x47BAC10` 对其 sample-context `param_1` 写入 `+0x2F6` 与 `+0x2F7`；调用方 `0x47BA760` 在推进后续样本时用 `+0x2F7`、`+0x2F9` 和 ring status `*param_1+0x88` 作为终止/继续条件。另有多个候选构建/预测调用者读取这两个 flag，但它们的对象身份和语义不能只按位移推断。

新增长度受限的 field scanner `scan_native_ball_sample_fields.py`，只扫描 sample-context offsets `+0x2F4/+0x2F6/+0x2F7/+0x2F9/+0x29C/+0x2A0`；并建立独立 workflow `.github/workflows/fm27-ball-sample-result-analysis.yml`，只由自身 wrapper/workflow 触发，避免修改共享 Ghidra 脚本造成 workflow fanout。

目标包括 `0x47BA760`、`0x47BAC10`、`0x47BC8A0`、`0xD6FE0`、`0xD77F0`、`0x4BEB910`（由 VA `0x184BEB910` 减 ImageBase `0x180000000` 得到的 RVA）、`0x47C58C0`、`0x47D3650`、`0x47C9600`、`0x42D5DF0`、`0x42D2440`、`0x4936080`、`0xC6A70`、`0xC6E50`。

本任务只回答 flags 的真实写入者/读取者、对象类型、设置条件和导致的后续分支，以及几何接触响应函数的真实消费者。不得将 `+0x2F6/+0x2F7` 直接命名为进球、出界或门将触球标志，直到关联到比分或碰撞对象 RTTI。


## 2026-11-29 — MATCH_BALL flag 写入条件初步解码与错误事件目标排除

`0x47BAC10` 写入 sample-context `+0x2F6` 的真实路径进一步拆分：
- 只有在 `param_1+0x29C == -1`、match flags `match+0x15501 & 3 == 0`，并且 sample mode `param_1+0x2F4` 过初始 gate 时，才进入对应的预测窗口分支；另外要求 sample ring 尚未置终止 byte `*param_1+0x88`。
- 在 `+0x2F6` 更新阶段，若 ball sample XY 到两个 side-specific match anchors (`match tactical context+0x1A0` 与 `+0x200`) 任一距离小于全局阈值，当前分支将 `uVar11` 保持为 1；若两侧均超出阈值，则继续使用 direction LUT `0x1858B6748` 对 sample→anchor 角度与当前方向索引 `param_6+0x14` 比较，并结合 `param_6+2` 的时间/距离窗口确定是否置 1，失败则清 0。最终 `param_1+0x2F6 = uVar11`。
- 若 `+0x2F6 == 0` 且 `+0x2F7 == 0`、时间索引仍无效，函数继续计算由 `match+0x15298/+0x152AC` 选取的动态预测偏移，并检查未来点是否通过 pitch/space 矩形边界；通过后 `param_1+0x2F7 = 1`。
- `0x47BA760` 的未来样本循环会把 `+0x2F7`、`+0x2F9` 和 ring status `*param_1+0x88` 作为停止/继续条件。上述字段现阶段只命名为 trajectory sample postprocess/terminal control flags，不命名为 goal/out-of-play/keeper flags。

另外复核旧 shot trace：`0x42D2440` 是对象池/事件对象释放回调（依赖 TLS + free-list、`InterlockedPushEntrySList` 与计数递减），不是 UBallKickSample listener callback；`0x42D5DF0` 才是泛化 event-list dispatcher。`0x166400` 是 bounded event/stat queue writer，当前只确认写入 8-byte records（时间/侧别相关字段）到 owner `+0x4C8` 队列，不能命名成 goal-score writer。`0x42DDC80` / `0x28D6E30` 在现有反编译中也是对象池 release callbacks，不是 set-piece outcome calculator。

新 workflow Run `46209909894`（ball sample flags and result consumers）已完成字段扫描与 native call scan，正在 Ghidra decompile；等待 Artifact 来确认所有 +0x2F6/+0x2F7 readers/writers 与 geometry response consumer。


## 2026-11-29 — `0x4943510` 将 MATCH_BALL future sample/`+0x2F6` 接入球员动作与射门空间分支

已有 Position Commit Artifact 反编译到 `0x4943510`（2581 bytes）。这个函数以球员/MATCH_PLAYER context、MATCH_BALL sample context、候选/对侧对象和时间标量为输入。若 sample context `+0x2F6==1`，它首先推进 `0x47BA760`，直到 `+0x2F6` 清零、`+0x2F9` / ring status `*param_2+0x88` 终止，或没有更多样本。

在一个按 side/对手对象分流的分支中，它取 match tick 和下一个可用的 ball ring record（样本 `+0x690` 向量及对应时间/位置分量），再与球员候选点比较。对两侧分别选择 `match tactical context+0x1A0 + side*0x60` 的 anchor；当 candidate/player 与未来 ball sample 到 anchor 的距离关系不满足时返回 false。其他分支检查玩家当前 XY/heading（player `+0x140/+0x144/+0x228`）、phase PI masks `match/player +0x1278/+0x1350`、样本 tick、角度差 360 LUT，以及候选球员/对手的空间关系，最终返回 bool。

直接 CALL caller（来自 machine xref/decompiled caller output）至少包括：`0x4850710`（per-player action table orchestrator）、`0x4863C40`（movement action output dispatcher）、`0x4853D20`（candidate pipeline）、`0x481A6A0`（advanced shot-zone spatial processor）、`0xB8700`（candidate/history spatial gate）、`0xA6310`、`0xAC1F0`、`0x4838FB0`、`0x483B820`。因此这是共享的 player-vs-ball/time/anchor predicate，实际参与 per-player action generation 与 shot-zone spatial analysis，而不仅是 MATCH_BALL 内部 sample update。

目前可闭合的跨对象链条：`MATCH_BALL sample ring + flags/time → 0x4943510 (player candidate + side anchor + phase/PI + heading test) → per-player action/movement/shot-space caller result`。它尚未证明射门概率或进球结果；需要继续看 `0x4943510` 的 bool 返回如何改变调用者 candidate flags/score，并将其与此前 `0xC6E50` 距离/时间 reachability gate 对齐。

专用 field scan Run `46209909894` 仍在 Ghidra 阶段；完成后需下载 Artifact 并校验 `+0x2F6/+0x2F7` 的全部 consumers/writers，之后再更新此节的语义边界。


## 2026-11-29 — MATCH_BALL → 两球员交互事件 → 玩家/球队表现累计（Artifact 15289986003）

### 直接调用链

`0x1A6E70` 是 player-ball sample interaction orchestrator。其输入包括当前 MATCH_PLAYER（root `+0x280` match、`+0x288` team、`+0x290` opponent team、当前 XY `+0x140/+0x144`）、另一个球员/对侧对象、MATCH_BALL time-sample context 和 candidate/spatial context。其主要调用顺序包含 `0x4943510`（球 future sample 与球员候选/side anchor/PI 的关系 predicate）、`0x47F2120/0x47F33C0`（空间候选辅助）、`0x1A87E0`（球样本/方向关系状态更新）、`0x139230`（player/ball spatial interaction candidate）、`0x1A7980`（双球员/球样本事件统计处理）。

原生 xref 证据：
- `0x1A6E70 → 0x4943510 / 0x1A87E0 / 0x139230 / 0x1A7980 / 0x47BA760 / 0x4D1F0`。
- `0x1A6E70` 在 call sites `0x1A7666`、`0x1A77DB` 分别调用 `0x1A87E0`、`0x1A7980`；`0x1A7980` 再在 `0x1A7A54`、`0x1A7C1F` 两处分支调用 `0x1A7FB0`。

### `0x1A87E0`：球样本与球员方向对齐状态

`0x1A87E0` 持续读取 MATCH_BALL sample ring，并与球员当前/预测空间方向计算角差（方向 LUT `0x1858B6748`，360-index domain）。当角差大于 `0x5A`（90°）且 sample-context `+0x2F6==1`，它清除 `+0x2F6`。它还更新 match recent-player/object slots `+0x12EA8/+0x12EB8`，并置 match state byte `+0x15572=1`。这把 `+0x2F6` 的一个消费者条件具体化为 trajectory direction 与当前 player interaction heading 的一致性 gate；不是进球/出界标志。

### `0x1A7980`：双球员事件条件、统计和事件 payload

`0x1A7980` 读取 ball sample context `+0x2F6/+0x2F7/+0x2F9/+0x29C/+0x2A0`，在 sample-active 条件下循环调用 `0x47BA760` 前进球样本。主要分支结合 match sample tick、样本时间、双方球员对象与 match mode（`match+0x1556A != 4` 的常规比赛路径）处理双方 player/team fields。

一个确认的双球员统计路径：
- 取 match config `match+0x148A0` 与 `+0x148D4` 两个增量；分别增加 `param_7 player+0x21C4` / `param_7 team+0x70C` 与 `param_1 player+0x21C4` / `param_1 team+0x70C`。
- 记录 match tick `match+0x15494=match+0x154EC`、涉及球队指针 `match+0x15410=param_7+0x288`，并增加 `param_1 player+0x215C`。
- 通过 `0x1691C0` 派发携带双方 side/phase/player refs 和比赛时间的 event payload；另经 `0x011450` 发出 event code `0x0C`。
- 写 owner event queue `param_2+0xF00` 中的 0x14-byte event records：type `0x31` 的 subcodes `4`、`5`，以及 type `0x55` 的 packed side/phase/flag codes。`0x1691C0` 做 payload dedup/dispatch；这些都是 interaction/stat events，不是 scoreboard writer 的证据。
- 后续 `0x1A7FB0` 负责按球未来样本、时间和 player-derived factors 做细分表现评分。

### `0x1A7FB0`：依赖球未来样本的分级表现/交互计算

1. 先基于 sample context `+0x29C/+0x2F7/+0x2F9`、ring terminal byte `*context+0x88`，推进 `0x47BA760` 直到取得有效 future tick/sample 或终止；若有效样本 tick `iVar9`，比较它与 match tick `+0x154EC`，并要求 tick gap 小于 `9` 的分支才令 `bVar5=true`。
2. 从 sample ring 的 `0x40`-byte records 读取 4-float vector（主要数据位于 record `+0x690..+0x69C`）；比较其中的垂直/相对高度量与 player/team 侧的 match field `match+0x12E14 + side*0x20`。
3. 生成归一化评分因子：player/context factors 来自 `sample context+0x2A4/+0x2DC/+0x2B4/+0x5A` 的组合；外层比赛配置来自 `match config+0x14A60` 的 `+0x44/+0x54` 两个阈值并做线性归一化/封顶；额外乘 `param_4` 派生量、模式/侧别全局系数以及 `_DAT_184C8D850` 等全局权重。未恢复到属性命名映射前，不擅自把这些字段叫跳跃、弹跳、争顶或预判。
4. 评分量按全局阈值分支，分别累加：
   - 高阈值分支：`player+0x21C4 += match+0x148F8`，`player+0x215C++`，对方 team aggregate `+0x708 += match+0x149BC`（clamp 0..10000），经 `0x011450` 发事件码 `0x30B`。
   - 低/常规分支：`player+0x21C4` 与 `team+0x70C` 按 `match+0x148E4` 或 `+0x148DC` 累加；对方 aggregate `+0x708` 按 `+0x149C4` 累加；事件队列 type `0x31` subcode `0x0B` 或 `3` / `0x20002` 取决于后续状态位。
   - 中间分支：`player+0x21C4` 与 `team+0x70C` 按 `match+0x148F4` 累加，`player+0x21E8++`，对方 team aggregate `+0x708` 按 `match+0x149C0` 增加；事件 type `0x31` subcode `0x20B`。
   - 其他边界分支还可发 type `0x31` subcodes `0x201`、`0x301`、`2` 或相邻 event code `0x30B`。事件码语义尚未由 enum/string table 映射。

### 证据边界

`player+0x21C4`、`player+0x215C`、`player+0x21E8`、`team+0x70C` 和 opponent aggregate `team+0x708` 当前应称为 performance/interaction accumulators。虽然它们由比赛事件分支按权重递增，尚无证据表明它们就是正式比分字段或赛季数据中同名统计；不要把 `0x30B` 或 `0x31` 的子码直接命名成进球、争顶成功或抢断。

`0x1A6E70 → 0x1A87E0 → 0x1A7980 → 0x1A7FB0` 现在建立了 ball future sample/方向关系、球员/对侧球员条件、比赛时间窗口与 player/team performance event scoring 之间的原生因果链。下一步需要映射 `+0x21C4/+0x215C/+0x21E8/+0x70C/+0x708` 的实际统计定义，反查它们在 exporter/赛季记录中的映射，并向上追 `0x1A6E70` caller、向下追 `0x011450` event code/score state consumers。


## 2026-11-29 — 建立球员—球交互事件/表现统计字段的独立追踪任务

新建 `scan_native_player_ball_event_fields.py`，将现有 PE/Capstone field scanner 限定到 player/team/match interaction fields：`player+0x21C4/+0x215C/+0x21E8`、`team+0x70C/+0x708`、`match+0x15494/+0x15410/+0x15572/+0x12EA8/+0x12EB8/+0x15398/+0x15118`。

新增独立 workflow `.github/workflows/fm27-player-ball-event-analysis.yml`，追踪 `0x1A6E70/0x1A87E0/0x1A7980/0x1A7FB0`、`0x011450`、`0x1691C0`、`0x166400`、`0x079980`、`0x4D1F0`、`0x4943510`、`0x139230`、`0x13F820`、`0x195AB0`、`0x4C01760` 与 `0x47C58C0` 的 direct callers/static pointers/field consumers。

目的：解出各个 +0x21C4/+0x70C 等累计字段的读取者、清零时点、输出/UI/exporter 对应；解事件码 `0x0C/0x30B/0x31/0x55/0x75` 的 dispatch 和语义；寻找真正 match score/goal result writer。字段名仍保持中性 performance/interaction accumulator，不按外观或事件名称猜测正式统计含义。

## 2026-11-29 — 进球向第一项可测试结果：IP AttackDuty 与 SupportDuty 的原生空间分支

### 项目范围再次收敛

只研究能改变己方进球机会、射门选择/质量或正式进球结果的原生计算。研究对象限定为进攻阵型/站位、IP role/duty、PI、TI、跑位/接应、传球/盘带、射门/shot-zone、门将/球路和正式进球判定。一般防守/逼抢、环境碰撞和统计事件，只有直接接入己方进球链才追踪。

### 已有部分结果，可现在开始 A/B

- IP duty compact IDs：AttackDuty `0x5F`；SupportDuty `0x5E`。
- `0x48B68D0` 是多个 movement/action/candidate 阶段共用的空间候选生成/变换函数。它读取当前球员战术上下文与候选位置，使用方向 LUT 生成/缩放候选位移。
- 原生反编译显示 IP AttackDuty `0x5F` 进入一个特殊评分/缩放分支；IP SupportDuty `0x5E` 进入另一组全局系数分支。这证明两种职责改变原生候选空间计算，不是纯 UI 标签差异。
- 具体系数值、单位、最终净位移方向还未完全解出；不声称 AttackDuty 必然更容易进球。

首个低成本试验已写入 `FM27_27.1.1_GoalAttack_Test_01_AttackDuty_vs_SupportDuty.md`：
- A 组：当前四后卫基线 tactic，不改。
- B 组：选一个现有前场宽位攻击角色，保持角色不变，只切换 IP Support ↔ Attack duty；首轮只改一个位置，TI、PI、OOP 职责和阵型全部不动。
- 每组先做 10 场联赛 pilot，比较 xG/90、禁区内射门/90、禁区触球/90、射门质量及进球/90。小样本只作方向筛选，不能单凭进球数下结论。

### PI 交叉发现的正确解读

- `PI_CROSS_OFTEN=5` 对应 `0x20`；`PI_CROSS_LESS_OFTEN=6` 对应 `0x40`。
- `0xA7D20` 检查 mask `0x60`；两种 PI 任一置位都会绕过该函数后段的一组空间拒绝条件。
- 这只证明它们改变一个空间候选 gate；两个位在这一 gate 内效果相同，尚不能证明经常传中比少传中产生更多/更好传中。先不将其当作正向测试结果，继续追 actual crossing action selector。

### 球样本与射门空间的现有连接

- Run `46209909894` 已完成 success，Artifact `15289986003`。
- `0x4943510` 读取 MATCH_BALL future sample、玩家 XY/heading、phase PI 和候选空间关系并返回条件结果；direct callers 中包含 `0x481A6A0`（advanced shot-zone spatial processor）和 per-player action/candidate callers。
- `0x4943510` 不是 xG/shot probability；当前未确认它的返回值具体怎样改变 shot-zone target/score。

### 下一步（只追进球链）

1. 直接反编译 `0x481A6A0`，恢复其调用 `0x4943510` 的返回条件如何改变 shot-zone candidate/target/score。
2. 单独反编译 `0x4943510` 本体和最主要 caller，确定哪些 PI/位置/朝向/球轨迹条件会通过或拒绝进攻候选。
3. 从 shot-zone 往下追射门目标/质量、门将/球路因素和正式 goal/score writer。
4. 将可证实的输入映射为具体 TI/PI/IP role/duty，并继续以短周期 A/B 结果筛选。

**证据等级：** AttackDuty/SupportDuty 两种原生分支已确认；哪种更好尚待 A/B；射门质量和最终进球判定仍未破解。


## 2026-11-29 — 交互累计字段生命周期：0x4AB70 清零/按 tick 分桶归一化，0x4F0F0 清理活跃交互态

Run `46211274983` / Artifact `15290315303` 的字段 xref 与 Ghidra decomp 确认：

### 1. `0x4AB70` 的真实 reset/normalization 行为

`0x4AB70`（RVA，函数范围 `0x4AB70–0x4D1E8`）在其 per-interaction processing 中从 `match/player context` 取得一侧 team object，并读取 `team+0x72E` 的有效 player-slot count。它按 team player pointer array `team+0x138 + index*8`，每次 8 名、尾部按余数遍历，将所有有效球员的 root `+0x21C4` 写 0；随后将该 team 的 `+0x70C` 写 0。这个 reset 路径在函数内部是明确的，而不只是字段 scan 命中。

`0x4AB70` 后续会根据对侧/最近球员位置、当前球员 XY、方向 LUT `0x1858B6748`、side anchor `match+0x153F8+0x1A0+side*0x60`、时间 tick、阶段与玩家状态，对 `player+0x21C4` 和 `team+0x70C` 累加配置权重；也会对 opponent `team+0x708` 的值做读取、clamp/增量，并写 interaction event queue type `0x53` 等记录。

当 `FUN_184703F10(player,...)` 返回 false 时，函数记录 `player+0x2314 = match tick`，复制当前 position `+0x140/+0x144` 至 `+0x1AB0`，清 `+0x21A4`，再把 `player+0x21C4` 除以依赖上次 tick `player+0x2318` 的 divisor：
- 上次 tick 距当前少于/等于 4 ticks：divisor `10`；
- 上次 tick 距当前约 4–12 ticks：divisor `2`；
- 上次 tick 更早（超过约 12 ticks）：divisor `3`。

这是按交互最近时间分段的归一化，不等同于比分或直接等同 1–10 球员评分。上述 `+0x21C4/+0x70C` 应继续中性命名为 interaction/performance accumulators，直到找到正式统计 getter/export mapping。

### 2. `0x4F0F0` 是交互生命周期收尾/状态清理，不是直接 counter reset

`0x4F0F0` 在球员状态变化/交互收尾路径中：
- 先将 match `+0x15572` interaction-active byte 清 0；若 match `+0x15398` 当前交互球员 phase 与 param1 phase 不同，则清该 pointer。
- 将 team `+0x6E4` 与 player `+0x2318` 设为当前 match tick；增加 team `+0x6F0`、`+0x6EC` 等计数/状态值，并把部分 team event 记入 0x14-byte event queue（类型 `0x14`、`0x39`）。
- 在 `FUN_1800505B0` 返回 true 时，将 opponent team `+0x708 + match+0x149B0` clamp 到 0..10000。
- 调用 `0x4D1F0` 更新 event/spatial context；清 `player+0x23DD/+0x23D7` 等活跃状态，并在部分分支推进 match recent-event ring `+0x15450`。

`0x4F0F0` 没有直接把 `player+0x21C4` 清零，故应与 `0x4AB70` 的 per-team accumulator reset 分开看：一个处理交互周期/球队累计与归一化，一个收尾 match interaction-active state、recency 和 queue event。

### 3. `0x78AE0`：side-anchor + ball sample mode 触发的主动交互事件

`0x78AE0` 要求 match `+0x12E80` active interaction pointer、`+0x15118` 状态 bit、recent player `+0x12EA8`、ball sample mode `context+0x2F4`（0x38–0x49 区间）、ball/player 目标距离和时间条件满足后，调用 helper/事件路径。它在对应的两个分支中调用 `0x79980(match_or_player_context, 1, player)`，并按 config `match+0x1489C/+0x14894/+0x14898` 更新 `player+0x21C4`、team `+0x70C`，写事件队列 type `0x34`。这证明 `0x79980` 不是“event code 75 handler”；此处入参实际为 code/selector `1`，原 target label 已纠正为 unresolved generic helper。

### 4. 下一轮必须直接反编译的函数

当前 artifact 中只有这些函数的 callers，而没有这些 target 自己的 body：`0x79980`、`0x11450`、`0x1691C0`、`0x166400`、`0x5D880`、`0x2F300`。这些是解码 event code 与计数 getter/writer 的下一个最小切口。不要再跑大范围 field scan；直接把这些 seed 函数及 `0x4AB70/0x4F0F0/0x78AE0/0x1A7980/0x1A7FB0` 作为 exact Ghidra targets，并导入已有 CALL xrefs 反编译直接 callers。

### 5. 语义边界

本轮证明了 interaction accumulators 的 reset、增加、按时间归一化、team/opponent aggregate 处理与 event queue 记录。它们可能参与每段 match phase 的表现计算，但还没有证明是正式球员评分、官方统计列或 scoreboard。正式比赛 goals/assists、team score 和 detailed stats 目前仍来自 exporter 解析的 match report 数据；需要将这些 accumulator 的读取/导出映射或 score-event writer 找到后才可对齐。

## 2026-11-29 — 开始第一轮进球向实测，同时启动射门区域原生链专项反编译

### 首项可实测假设

已创建专题方案 `FM27_27.1.1_GoalAttack_Test_01_AttackDuty_vs_SupportDuty.md`。依据现有原生反编译，IP AttackDuty `0x5F` 和 SupportDuty `0x5E` 在共享候选空间生成器 `0x48B68D0` 中进入不同的评分/缩放分支。此事实支持单变量 A/B，但不预设哪种职责进球更多。

试验仅切换一个现有前场宽位角色的 IP 职责；保持角色、阵型、TI、PI、OOP 和首发不变。先分别跑 10 场，筛选 xG/90、禁区射门/90、禁区触球/90、xG/shot、射门/90 和进球/90。pilot 结果不能当作最终统计结论。

### 射门区域 / 进球链专项任务

新增：
- `scripts/ghidra/TraceGoalShotDecision.java` — commit `63ed91b712646145de42cb5d8862c765c1baae89`
- `.github/workflows/fm27-goal-shot-decision-analysis.yml` — commit `f2dfffad2f8651001e6a610f58497db6528e0f1e`

这是一条独立 workflow，只分析：
- `0x481A6A0` advanced shot-zone spatial processor；
- `0x4943510` player/ball future-sample spatial predicate；
- `0x48B68D0` role/duty candidate position builder；
- `0x4850710` per-player action table；
- `0x4863C40` action output dispatcher；
- `0x4853D20` candidate pipeline；
- `0x4C01760` shot event writer；
- 上述函数的直接 callers 和部分 direct callees。

本 workflow 使用已校验的 FM27 native package SHA256，单独 concurrency group，不改动其他 workflow 共用的 Ghidra 脚本，避免触发无关工作流。脚本已提交；提交后本次工具检查未能取得对应 run ID / job 状态，因此不得宣称该 workflow 已成功执行。需要后续从 Actions 页面核对执行和 artifact。

### 当前可用机制结果

- 已确认：AttackDuty 与 SupportDuty 进入不同原生空间候选分支。
- 已确认：`0x4943510` 把 MATCH_BALL future sample、球员位置/朝向、phase PI 与候选空间关系结合，且 caller 包含 `0x481A6A0`。
- 待验证：shot-zone processor 如何使用 `0x4943510` 的结果影响候选/射门选择。
- 未破解：射门质量公式、门将/射门球路与正式进球判定。

### 执行纪律

接下来只保留会改变己方进球机会、射门选择/质量或正式进球的分支。暂不追踪 performance/interaction accumulators 的生命周期、一般事件队列、纯防守/逼抢或环境碰撞。它们若没有直接连接射门/进球，停止投入。


## 2026-11-29 — Run 46212070549：射门区域候选开始接入 MATCH_BALL 未来轨迹门控

### 本轮已完成证据（不是最终射门概率公式）

- Run `46212070549` success；Artifact `15290059063`，413,904 bytes；SHA-256 `5be54444e4e6d56c95f775b805245eec0809c6f74fb20ed7de2bfb96dd32ddae`。
- 7个seed，75个native候选函数解码、161个确认CALL/JMP站点、7个静态指针命中。
- `0x481A6A0`（body 21,842 bytes）5次直接调用 `0x4943510`，sites：`0x481BFB1/0x481C526/0x481DA80/0x481EC73/0x481F986`。
- `0x481A6A0` 有两个高层caller：`0x47C58C0`（site `0x47C6EA6`）及 `0x47FD470`（site `0x47FD743`）。
- 在 shot-zone candidate 分支中，`0x4943510` 的 false 返回会进入当前candidate跳过/拒绝分支；另有分支把它纳入组合gate后才复制0xD0记录并进入下游动作/事件helper。因此该predicate是候选筛选，不是纯诊断查询。

### `0x4943510` 当前可确认的计算输入

- MATCH_BALL future sample：`sample+0x2F6` 激活时，通过 `0x47BA760` 推进样本ring，直至flag清除或 `+0x2F9` / ring `+0x88` 终止。
- 选择match tactical context `+0x153F8` 中两侧anchor（首记录 `+0x1A0`，side stride `0x60`）。
- 比较 player/reference point（sample-context `+0x2E/+0x174`）到对应side-anchor的距离；reference point 超过 radius `fVar20` 时reject。
- 读取未来球样本向量（record around `+0x690`）；若未来球点到同一anchor的距离比 player/reference point 更远，则reject。
- 其他分支读取 MATCH_PLAYER 当前XY `+0x140/+0x144)、heading `+0x228)、phase PI `+0x1278/+0x1350)、状态 `+0x23D6)、future sample mode/time，并通过 360-angle LUT `0x1858B6748` 做方向差/时间窗口gate。
- final bool 由 player `+0x23C0)、player state `+0x1E40)、sample mode/time、caller scalar 和全局阈值组合而来。常量数值/单位及所有branch完整truth-table尚未恢复。

这比“球轨迹与射门空间有关”的泛泛结论更具体：引擎在shot-zone候选阶段确实使用player位置、heading、phase PI、未来球样本和side-anchor关系进行时空筛选。但尚未证明所有候选都是射门动作，也没有xG公式或最终进球概率。

### Shot/event writer 的上游切口

- `0x4C01760` 当前分析body显示对player `+0x21C4` / team `+0x70C` 加config-driven increment，写player state bit `+0x23D4 & 0x08`，并关联 `0x4D1F0`、`0x4C01A80`、`0x4C01AC0`、match event queue及 `0x1691C0` event payload dispatch。
- 它的三个直接CALL site均位于 `0x15F3C0`：`0x162AC3`、`0x1630AE`、`0x1644CA`。
- 这些目前只能称为表现累计/event records；尚无正式goal/score writer证据，不能将其称为比分写入者。

### 下一轮更窄的原生分析

已更新专用脚本与独立workflow，commit `19e66e8d5f4deb79e1827411e8355a85952b9aa6`；新Run `46212955470` 当时为 in_progress：
- `0x15F3C0` shot/event record upstream caller；
- `0x47FD470` second shot-zone caller；
- `0x481FCC0` / `0x49534D0` candidate decision/validator；
- `0x4C01A80` / `0x4C01AC0` / `0x4C01B70` / `0x4C0E480` downstream helpers；
- `0x137890` / `0x1AE980` spatial/action branch helpers。
目标是确认实际shot attempt创建、球路/门将/结果事件边界和goal commit；不依靠名字推断。

### 已交付的第一项可测试结果

N8-T01 A/B两份FMF均完成D3：
- A Support：Run `46212585424` / Artifact `15290262538` / FMF SHA-256 `2fba1eab5016e2e325a29fa291401b193687c9be221ef5b2496784371a105044`。
- B Attack：Run `46212566424` / Artifact `15290645468` / FMF SHA-256 `2fbb3d4f0026454c4060f5b6c79d1f5ebc9b9d6e26fc43f0517488c69a1d4d46`。
- A/B 逐字段差异只有slot 7 / IP / AMR / PlaymakingWinger duty：Support `0x400000` vs Attack `0x800000`；其他21个phase、PI、29组TI、mental 4、IP/OOP位置和style一致。两份D3八项独立回读均PASS。
- 共同carrier为已验证V0.9 native carrier；它只负责格式兼容，不改变N8战术配方。
- 游戏内D4导入和D5比赛结果仍待验证。试验方案和构建哈希见 `fm-ta/tactic_development/FM27_EngineDividend_4Back/N8_T01_AMR_PlaymakingWinger_AttackDuty_DESIGN_AND_AUDIT.md`。

本项目下一步仍只盯进球链；先取Run `46212955470` artifact，不重复本轮Ghidra任务。

## 2026-11-29 — RTTI 确认 XG_SHOT_DATA 对象并将它接入 shot-zone tick 数据流

### 新的关键直接证据

Run `46212955470` 的反编译显示 `0x4C01760` 在 `param_6 == 0` 分支分配 `0x38)-byte 对象并写入 vtable `0x4F94388`。独立 RTTI vtable map 将此 vtable 明确标识为 `simatchshared::XG_SHOT_DATA`，有三个 vtable slots：
- `0x1B6490`
- `0x28D6F60`
- `0x28D6FB0`

该对象经 `0x080B40(MATCH+0x14A68, &object, 0x0B, 1)` 加入 MATCH 自有 collection。创建入口 `0x4C01760` 的 caller `0x15F3C0` 直接 CALL sites 为 `0x162AC3`、`0x1630AE)、`0x1644CA`。

同一比赛 tick/shot-zone orchestrator `0x47C58C0` 先调用 `0x481A6A0` advanced shot-zone processor，再调用 `0x47C9D50(MATCH+0x14A68,current_tick)` 更新该 collection。这是目前找到的 XG-named record 与 shot-zone tick 之间最直接连接。

### 证据边界

- **已确认：** RTTI class 名是 `simatchshared::XG_SHOT_DATA`；0x4C01760 分配并初始化0x38字节实例；它被放进MATCH+0x14A68、类别参数0x0B的集合；集合由 shot-zone tick 路径按当前tick更新。
- **尚未确认：** 0x38 payload 中哪个字段是每次射门的xG数值；是否由vtable methods计算；对象如何关联射门事件/射手/射门位置/属性；最终xG如何被汇总；它是否参与正式scoreboard / goal result。
- **不能宣称：** xG公式已破解、0x4C01760本身就是射门概率计算或比分写入者。

### Run 46213277521 — 专门破解 XG_SHOT_DATA 的下一轮

已提交独立目标扩展，当前Ghidra阶段：
- `0x15050` 第二个 XG_SHOT_DATA 对象创建/构建入口；
- `0x1B6490`、`0x28D6F60`、`0x28D6FB0` 三个RTTI虚表槽；
- `0x47C9D50` collection tick update；
- `0x836550)、`0x0974B0` collection remove/clear paths；
- `0x47C58C0` shot-zone + XG collection tick orchestrator。

Run: https://github.com/eslaulau/FM27-Exporter/actions/runs/46213277521

下一步必须读取该Artifact的0x15050与vtable反编译，恢复0x38 payload的字段读写及collection的消费者。若不能找到xG数值字段和计算器，则继续从调用者/配置参数往下追，不得把RTTI类名等同于已解出的公式。

专题报告：`FM27_27.1.1_ShotZoneSpatialGate_Run_46212070549_20261129.md`。


## 2026-11-29 — XG_SHOT_DATA builder已恢复一组真实射门几何/遮挡特征（Run 46213277521）

### Run / Artifact
- Run `46213277521` success；Artifact `15290458340`，617,295 bytes，SHA-256 `bc3faa39366b53d9523c96bfaaeb89c48dfdb321453504cfd5b9cbf9d80c76b3`。
- 25 seed functions、52 incoming callers、48 direct callees完成反编译。

### 重要结论：真正计算特征的是 0x15050，不是XG_SHOT_DATA的虚表方法

RTTI类为 `simatchshared::XG_SHOT_DATA`，0x15050会分配0x38字节实例，结合比赛/球样本、候选/当前球员、攻击方向锚点和双方球员位置写入特征：

- `obj+0x0C)：落入候选射门通道/投影区域且通过状态过滤的对手数量，经全局常量归一化。
- `obj+0x10)：候选位置到攻击方向锚点的方向差，按 `max(0,90°-bearing_error)` 并经全局常量归一化。
- `obj+0x14)：球员 `MATCH_PLAYER+0x228` heading 与攻击方向差，按 `max(0,180°-heading_error)` 归一化。
- `obj+0x18)：由候选/参考点到攻击锚点的距离和未知全局尺度形成的夹限数值。
- `obj+0x1C)：每名合格对手的接近/遮挡因子计算后取最大值；单人项包括相对距离归一化并平方。
- `obj+0x20)：四分量空间向量中的一项除以全局常量。
- `obj+0x24)：根据收集到的区间对计算 `1 - sum(interval spans)/(sample-defined span)`；无可用区间时一条分支写1，另一个无效分支写0。其具体语义仍待消费者解码。
- `obj+0x34)：由MATCH_BALL样本类别与 `obj+0x24` 阈值产生的离散分类码。
- `obj+0x35/+0x36/+0x37)：侧别、球员/比赛记录关联状态、一个锚点Y/球员字段条件标志。

这确认 XG_SHOT_DATA 不是空壳类：`0x15050` 将射门方向开口、球员朝向、进攻通道中的防守者数量和相对接近度、球样本区间等空间特征写入记录。**仍未发现这些特征被组合成最终 xG 概率的公式**；不能把任一偏移当作xG数值。

### 调用/存储链
- `0x0800320` 两次调用 `0x15050`，将结果用 `0x080B40` 加入 `MATCH+0x14A68` 的类别 `0x15) 和 `0x17)。
- `0x610A990` 调用 `0x15050`（side/mode参数为1），读取对象 `+0x2C) 做阈值分支，随后初始化0xD0字节 player action/event record。
- `0x4C01760` 是另一个只初始化对象的 creator，加入同一 MATCH collection 的类别 `0x0B)；不要把它与0x15050的完整特征 builder 混淆。
- `0x47C58C0` shot-zone tick流程在 `0x481A6A0` 后调用 `0x47C9D50(MATCH+0x14A68,current_tick)`。
- 三个XG vtable方法中，`0x28D6F60) 是0x38-byte clone/copy，`0x28D6FB0) 固定返回2，`0x1B6490) 只作flag辅助；不是 xG数值公式。

### 当前证据等级
- **已确认：** XG_SHOT_DATA中包含由几何、heading、对手遮挡、球未来样本区间构成的多个特征。
- **推测：** 这组字段构成射门质量/xG模型输入；字段与射门评价直接相关，但最终消费路径尚未看到。
- **未破解：** 字段尺度/单位、object+0x2C 的准确作用、特征组合公式、概率校准、官方xG导出对应和最终进球判定。

### Run 46213831971 — 当前在跑的精准消费追踪
新任务已加入 `0x170A0)（XG feature registry dispatch）、`0x80B40)（MATCH category insert）、`0x80320)、`0x610A990)、`0x47C9D50)、`0x47CAC90)、`0x47CA550)、`0x47CFD80) 等目标，追踪上述对象的注册、存储、tick更新和实际消费者。
- Run: https://github.com/eslaulau/FM27-Exporter/actions/runs/46213831971
- 该任务在进度记录时刚进入 package verification；不得提前声称成功。完成后先取Artifact，不做重复扫描。

### 已可测试项保持不变
A/B测试：N8 slot7 / IP / AMR / PlaymakingWinger / Support vs Attack；两份FMF D3已通过，唯一差异为职责。游戏内导入和10场pilot仍待用户执行；不因新增XG研究而再增加第二项战术变量。


### 0x170A0 / object+0x2C — 新发现的高优先级评分字段边界

在完整核对 `0x15050` 的对象分配、字段初始化和两个上游 caller 后，新增一个更强的定位：

- `0x15050` 创建对象时把0x38-byte payload的 `+0x2C` 所在区域初始化为0；其可见的直接字段写入集中在 `+0x0C/+0x10/+0x14/+0x18/+0x1C/+0x20/+0x24/+0x34..+0x37)。
- 在返回前，builder将 object pointer 传给 `FUN_1800170A0(_DAT_18587e3e8, context, object, uVar19)`。
- caller `0x0800320) 在 `0x15050` 返回后立即读取 `object+0x2C`，用于是否把记录写入 MATCH 类别 `0x15/0x17) 的阈值判断。
- caller `0x610A990) 同样在 builder 返回后读取 `object+0x2C`，以它改变 match event/action flags。

因此 `0x170A0) 或它调用的子函数**可能**在0x15050返回前填充 +0x2C（或影响该字段的结果）；它是当前追查最终 xG/shot-quality 输出的首要目标，但在读到它的写入逻辑前，不把 +0x2C 命名为xG probability。

Run `46213831971` 专项新增了 `0x170A0)、`0x080B40)、`0x080320)、`0x610A990) 和 `0x47C9D50)相关管理/调用者，完成后应首先检查：
1. `0x170A0) 是否直接/间接写第三参数对象 `+0x2C)；
2. 它的子函数是否读取 `+0x0C/+0x10/+0x14/+0x18/+0x1C/+0x20/+0x24)并输出一个score；
3. 输出是否 clamp/归一化至0..1，caller阈值和后续消费者是否把它当作 shot-quality / xG value；
4. `0x080B40)类别 `0x15/0x17/0x0B)的消费者是否回读该字段。


## 2026-11-29 — 已破解 XG feature weighted-logistic 评分器主体（Run 46213831971）

### Run / Artifact
- Run 46213831971 success；Artifact 15291207026，635,678 bytes；SHA-256 40186e6bff7503f427c5ac3f1142c379bef729abc41bac09b8cfdbc4921bc960。

### 关键确认：0x170A0 是评分器，不是 registry list manager
- 函数：0x170A0，XG_SHOT_DATA_FEATURE_REGISTRY_DISPATCHER。
- 输入模型 key：MATCH+0xA3A。0x15050 将 (uint *)(param_2+0xA3A) 作为 param_4 传入；评分器读取 *param_4，用于三组有序 model/config 表查找。
- 另一个模型选择键是 XG_SHOT_DATA+0x34，即 builder 生成的类别码。模型配置会按类别提供 feature-index list、权重数组、bias、scale 和输出尺度/分母。
- 对命中的配置，评分器执行：
  z = model_scale × (Σ(feature[index_i] × weight_i) + bias)
  再用指数近似（多项式 + LUT）执行 sigmoid/logistic 型输出，结构为 output_scale / (exp(z) + denominator_constant)。常量和模型符号方向由配置控制，因此此阶段只声称 weighted-linear + sigmoid-like evaluator，不称为所有模型统一的标准 xG 公式。
- 最终数值写入 *param_2、XG_SHOT_DATA+0x30、XG_SHOT_DATA+0x2C。

### 7个特征索引→对象偏移
| index | offset | 当前已知特征 |
|---:|---:|---|
|0|+0x18|候选/参考点到攻击锚点的距离派生项|
|1|+0x1C|通道内对手最大接近/遮挡项|
|2|+0x0C|通道内有效对手数量归一化|
|3|+0x10|候选射门方向角度开口（90°差值窗口）|
|4|+0x14|射手heading与攻击方向对齐（180°差值窗口）|
|5|+0x20|归一化空间向量分量|
|6|+0x24|MATCH_BALL未来球样本区间/span派生项|

配置决定每个 category 实际选择哪些 feature 及其系数；不能默认每个 category 使用全部7项。

### 下游消费者
- 0x0800320 builder 返回后读取 +0x2C，与全局阈值比较，决定将记录放入 MATCH collection category 0x15/0x17。
- 0x610A990 同样读取 +0x2C，影响 per-player action/event flags。
- 因而该 score 已参与比赛运行时控制路径，不只是展示缓存；但尚未和官方赛后 xG 导出字段一一对应。

### 对引擎战术的价值
已确认链：
role/duty/PI → candidate/action position → 0x15050 射门几何/遮挡/方向/球样本特征 → 0x170A0 加权 sigmoid score → +0x2C/+0x30 → threshold/action flags。

因此 N8-T01 的 AMR Attack vs Support A/B 是有效的第一项进球向测试，因为职责会改变上游原生候选空间和可能进入XG特征构建器的位置输入。仍未知哪一组更好，必须以比赛 xG/禁区射门/实际进球验证。

### 下一轮只攻剩余数据，不再重复数学主体
1. 找到 _DAT_18587E3E8 XG registry 的初始化/数据导入者；
2. 抽取 MATCH+0xA3A model keys、category codes、feature selector lists、weights、bias、scale、output constants；
3. 映射 +0x2C/+0x30 至官方 FM exporter/比赛统计字段；
4. 将具体 TI/PI/role/duty 输入逐项映射至7项特征，再迭代 A/B。


## 2026-11-29 — 当前最新任务：抽取 XG Registry 权重与模型 key（Run 46214434242）

- Workflow: [FM27 XG model registry and coefficients trace](https://github.com/eslaulau/FM27-Exporter/actions/runs/46214434242)
- 已提交代码：
  - `scripts/engine_analysis/scan_native_xg_registry_refs.py` — 定向扫描 RIP-relative XG registry/模型常量引用，以及 MATCH 结构字段位移 `+0xA3A)。
  - `scripts/ghidra/TraceXGModelRegistry.java` — dump registry global / 相关全局常量并反编译引用函数。
  - `.github/workflows/fm27-xg-model-registry-analysis.yml` — 独立窄范围工作流。
- 本检查点状态：game package SHA256校验通过；原生全函数数据引用扫描步骤正在执行；尚无artifact。不可宣称已取得模型权重。
- 目标：恢复 `_DAT_18587E3E8) Registry 初始化/加载函数、`MATCH+0xA3A) key 的读写路径、7项 feature selectors / weights / bias / model scale / output constants。已解出的 `0x170A0) 加权sigmoid主体不再重复扫描。


## 2026-11-29 — Managed XG match-story chart bridge已定位到具体记录提取方法

### Managed metadata证据
从 Run #56 IL2CPP dump（Artifact `15251543526`）确认：
- 类型 `FM.UI.FMXGMatchStoryChart`，TypeDefIndex 2377，继承 `SITwoTeamMatchChart`。
- UXML serialized data有明确 `XGDataBindingPath`（tooltip: Path to bind the XG data）、XG chart datapoint template和datapoint binding name。
- 内部 `DataPoint`：XPosition float offset 0、YPosition float offset 4、ScoreChanged bool offset 8、DynamicRef offset 0x10。
- `DataPoint` ctor RVA `0x971270`。

### 关键managed method RVAs（GameAssembly.dll）
- `0x97E1D0` BindChartData；`0x980450` UnbindChartData；`0x97F850` OnChartDataValueChanged。
- `0x97F060` ExtractGraphPointsFromRecordList(List<TypedValue>, List<DataPoint>, Color)。
- `0x980A00` HomeChartData getter；`0x978CE0` AwayChartData getter。
- `0x9736B0` XGDataBindingPath getter；`0x980A50` XGDataBindingPath setter。
- `0x984B00` UXML CreateInstance；`0x9850E0` UXML Deserialize。

### 当前含义
**已确认：** 游戏内存在专用XG match-story chart；它从 TypedValue records 抽取 chart point X/Y floats。
**未确认：** X/Y分别映射到哪些 TypedValue fields；Y是否对应 native `XG_SHOT_DATA+0x2C/+0x30`、是否是 per-shot score或累积xG；绑定路径和数据生产者仍未解。

### 正在执行的managed桥接trace
- Run `46215059404`：[Actions](https://github.com/eslaulau/FM27-Exporter/actions/runs/46215059404)，状态在提交时为 queued。
- 独立导入 `GameAssembly.dll`，只反编译XG chart bind/callback/extract/datapoint和直接caller/callee。
- 专题报告：`FM27_27.1.1_ManagedXGChartBridge_20261129.md`。


## 2026-11-29 — 游戏内累计XG图表的实际数据映射已解出（Run 46215059404）

- Run 46215059404 success；Artifact 15290723703，9,580 bytes；SHA-256 818433f4371c2eb55fff81c16ec7f05eba5de09a4144c48cd130209b5e505eef。
- 0x97E1D0按chart +0x3E0的XGDataBindingPath订阅TypedValue dataset，callback handle保存在+0x380。
- 0x97F850收到新TypedValue dataset后清空home/away points list (+0x3C8/+0x3D0)，读取home/away两个record list (hash keys 0x4C596852/0x58726834)，分别调用0x97F060。
- 0x97F060逐条读取TypedValue：hash 0x43554D57得float增量fVar10并累加到fVar11；hash 0x6D637574得integer X value；hash 0x5144664C/备用0x6F676538得ScoreChanged bool。
- DataPoint坐标：XPosition = integer / chart +0x394；YPosition = running cumulative sum of float increments / chart +0x390。
- chart默认 +0x390=2.5 (Y轴量程)、+0x394=90.0 (X轴量程)，回调会根据数据调整量程。故已确认游戏界面使用**累计XG曲线**，不是把单次射门分数直接作为Y。
- **未确认：** per-record float hash的准确属性名及它是否直接来自native XG_SHOT_DATA +0x2C/+0x30；中间可能有native aggregation / event-to-TypedValue转换。
- 实战价值：N8-T01 A/B pilot可以直接记录终场累计XG、半场/全场变化和进球前后曲线增长；不要只用实际进球数判定。
- 专题报告：FM27_27.1.1_ManagedXGChartBridge_20261129.md 第6节。


## 2026-11-29 — 战术研发方法修订：不做单变量测试，改为整套战术优化

用户明确要求：**不要做单变量测试。**

- 停止N8-T01 AMR Support vs Attack单职责A/B路线，不再要求导入两份FMF、分别跑10场或提交两组数据。
- N8-T01文件和D3构建记录保留为历史技术产物；不删除，但不再列作当前待执行测试。
- 战术研发以完整版本为单位，综合多个位置的角色/职责、PI和允许调整的TI；在固定四后卫与OOP结构限制下，以原生计算链直接形成多因素联动方案。
- 完整赛季的积分、实际进球、xG、射门质量、机会分布、失球和累计xG曲线用于整套战术诊断；不把某个单独PI/职责的贡献做单变量归因。

### Run 46214917825：XG Registry 生命周期精确追踪
- Run success；Artifact `15291192774`，477,604 bytes；SHA-256 `b088959555540387fa39999437c6008e5eb918755aafe3c86a519013bbe30255`。
- 数据引用扫描：144,876个runtime functions；8,644条数据引用；1,806个唯一引用函数。
- XG registry全局 `_DAT_18587E3E8` 在静态文件映像全0，说明依赖运行时构造；其直接代码引用只有 `0x15050`、`0x4BF94C0`、`0x4C13940`。
- `0x4BF94C0` 是singleton初始化函数：分配0x50字节，写vtable并清零成员指针；通过 `0x4BF9590` 的准备检查后调用 `0x4BF9DF0`、`0x4BF9AE0`、`0x4BF95D0`、`0x4BF9610`、`0x4BF9680`、`0x4BF96C0`、`0x4BF95A0`、`0x4BF9700` 等初始化/注册/完成函数。
- `0x4C13940` 释放singleton中的三个容器并释放0x50对象，将全局指针置零。
- 具体模型selector/权重/bias/scale尚未提取；下一轮应定点追上述初始化子函数及其配置源，不重复全量扫描。

### Run 46215059404：游戏内累计XG曲线数据路径
- Run success；Artifact `15290723703`；SHA-256 `818433f4371c2eb55fff81c16ec7f05eba5de09a4144c48cd130209b5e505eef`。
- `0x97E1D0`绑定XGDataBindingPath；`0x97F850`更新home/away TypedValue记录；`0x97F060`逐条读取TypedValue并生成曲线点。
- hash `0x43554D57` 的float增量逐条累加成Y；hash `0x6D637574`的integer作为X；`0x5144664C/0x6F676538`的bool标记ScoreChanged。
- DataPoint的Y是running cumulative float sum，X是整数时间/分钟值；默认X轴90、Y轴范围2.5。已确认这是**累计xG曲线**，不是单次射门score直接作图。
- 尚未证明图表TypedValue float直接等于native `XG_SHOT_DATA+0x2C/+0x30`，中间仍可能有汇总/事件转接层。

### 下一阶段主线
1. 定点反编译 `0x4BF94C0` 调用的Registry准备/注册子函数，提取真实类别配置、feature selector、权重、bias和scale；
2. 把阵型/位置/角色职责/PI/TI的输入路径接入7个XG几何特征；
3. 按整套战术的多位置联动关系直接设计新版本；
4. 用完整赛季结果及累计XG曲线整体评价，不进行单变量A/B。


### Run 46215416251：Registry注册内部结构已有进一步结果

- Run success；Artifact `15291960477`，17,175 bytes；SHA-256 `807cc6a772c38d74a9672c0087d11e7afef427e329c1cdca54adbf5a4eb2f2d1`。
- `0x4BF9590` 是一段大型运行时资源/配置就绪检查器：通过数据系统读取结构化条目，处理字符串/类型化数值字段，并验证模型类别标签；反编译明确出现 `regular`、`volley`、`header` 等类别名。当前只确认它在校验配置结构，不把这些标签等同于所有 xG model category。
- `0x4BF9DF0` 创建并初始化 0x150 字节的辅助配置对象 `DAT_18587E3F0`，其中多个字段引用编译进模块的常量/描述符。
- `0x4BF9AE0` 遍历 27 个静态条目（循环索引0..26），从 `0x1850E0A00` 与 `0x1850E0ADC` 两组数据读取编号与参数，调用 `0x4BF9B80` 生成/解析该项结果，再写入传入配置对象中按编号索引的表。
- `0x4BF95D0/0x4BF9610/0x4BF9680/0x4BF96C0/0x4BF95A0/0x4BF9700` 分别惰性分配大小为 `0x20/0x20/0x330/0x7A8/0xE10/0x10` 的对象，并调用不同 helper 做初始化/注册。它们是模型注册表子系统的多个独立容器/提供者，不是一个简单权重数组。
- 本轮还确认注册表销毁会分别释放 `+0x08/+0x20/+0x38` 三组容器；每组用不同元素析构器。
- **未取得：** 真实每个category的feature selector/weights/bias/model scale；目前知道加载和注册路径，不知道27项表的语义以及它们是否就是权重配置。

下一轮精确追 `0x4BF9B80` 和表 `0x1850E0A00/0x1850E0ADC`，并追六个注册helper背后的descriptor/provider内容；不重复大函数0x4BF9590的整段反编译。


## 2026-11-29：Run #3 完成，确认 XG 注册表 27 行映射结构；Run #4 专项导出进行中

### Run #3 产物与状态

- Workflow：[Run #3 — XG model registry and coefficients trace](https://github.com/eslaulau/FM27-Exporter/actions/runs/46215632172)，Run ID `46215632172`，success。
- Artifact：`15291971265`，`FM27-XG-Model-Registry-Trace`，490,924 bytes。
- Artifact SHA-256：`bed03e29c4ffc921e4db259b87d54eb93ec1ee124e8ea05ef2f938b2293f98b3`。
- 反编译输出：57 个函数；全局 xref 扫描继续得到 1,806 个唯一 caller。该轮脚本的 direct-child 枚举因 Ghidra function body/调用引用恢复方式限制，`REGISTRY_CHILDREN_CONSIDERED=0`，不能认为已经解析了全部注册器 helper。
- 数据导出只覆盖注册表 singleton/vtable 和几何常量，未导出 `0x1850E0A00` 与 `0x1850E0ADC` 两张行表；因此本轮并未拿到 27 行的原始内容。

### 新确认：27 行是注册映射记录，不是已证实的 27 个权重

`0x4BF9AE0` 的直接反编译：

1. 循环索引 `i=0..26`，共 27 行。
2. 第一张表基址 `0x1850E0A00`，每行步长 8 bytes：
   - `tableA[i*8 + 0]`：一个 byte 槽位 ID；
   - `tableA[i*8 + 4]`：一个 DWORD 参数。
3. 第二张表基址 `0x1850E0ADC`，每行步长 8 bytes：
   - `tableB[i*8]`：另一个 DWORD 参数。
4. 对每行调用 `0x4BF9B80(&out, argA, argB)`。
5. 将 parser 输出的 8-byte 值和 4-byte 值，分别写到目标对象：
   - `object + 8 + ID*12`；
   - `object + 0x10 + ID*12`。

因此当前已确认的是：27 行元数据经 `0x4BF9B80` 转换后写入按 12-byte 槽位组织的注册记录。**尚未确认**每个 ID 的名称、两个 DWORD 参数的语义，以及解析器是否将它们转换为模型特征索引/权重/其他模型元数据；不能把表直接称为 XG 系数表。

### 注册生命周期补充

`0x4BF94C0` 的反编译显示，ready-check 通过后依序：
- 创建/准备配置对象；
- 处理上述 27 行；
- 调用 helper `0x180121A60(0x1B010001)`；目前只确认调用时传入该常量，函数是否加载 XG 资源及常量具体语义尚未确认；
- 初始化多个 feature/resource registration helper（`0x4BF95D0`、`0x4BF9610`、`0x4BF9680`、`0x4BF96C0`、`0x4BF95A0`、`0x4BF9700`）。

这说明该 helper 位于注册器初始化调用序列中；不能仅凭参数常量称它为 XG 资源加载器，也不能据此断言它加载了模型权重。

### Run #4：专门导出静态行表并反编译 parser / resource helpers

- Workflow：[Run #4 — XG model row tables and parser trace](https://github.com/eslaulau/FM27-Exporter/actions/runs/46216040091)。
- 新脚本：`scripts/ghidra/TraceXGModelTables.java`。
- 将单独导出：
  - `0x1850E0A00`，27×8 byte 行表；
  - `0x1850E0ADC`，对应 27×8 byte 参数表；
  - ready-check descriptor 常量区 `0x1850E0650`；
  - feature-set D descriptor `0x184C5A969`；
  - registry parser `0x4BF9B80`、相关注册 helper，以及资源加载入口 `0x180121A60`。
- Run #4 artifact 完成后，必须先解读每行槽位 ID、参数值、parser 的类型/转换语义和资源注册方式；之后才能决定这些数据是否与 XG feature selectors/weights 对应。

**当前证据等级：**27 行字段布局与写入公式 = 已确认；每行具体含义与 XG 权重映射 = 未破解。

## 2026-11-29：Run #5 成功，模型 schema 引用路径定位；Run #6 反编译中

### Run #5 — 全原生模块的 XG schema / consumer xref

- Workflow：[Run 46216287887](https://github.com/eslaulau/FM27-Exporter/actions/runs/46216287887)，success。
- Artifact：`15291264421`，`FM27-XG-Model-Consumers-Trace`，4,760 bytes。
- SHA-256：`2706f662866f1f28647ed10c8ec80a3ce9637e00faad28947e91f06e413e7c56`。
- Capstone 扫描完全解码 144,876 个 runtime functions，命中 60 条目标 RIP-relative references，32 个唯一 caller，未跳过超大函数。

#### 27-slot 配置对象的引用边界

- `_DAT_18587E3F0`（RVA `0x587E3F0`）唯一直接 RIP-relative 引用出现在：
  - `0x4BF94C0`：初始化时读取指针并传给 27-row writer；
  - `0x4BF9DF0`：对象检查/分配/写回；
  - `0x177BF3B0`：清理路径读取并置空。
- 全部 144,876 个 runtime functions 未找到其它直接 RIP-relative 读取。
- 静态表 A `0x50E0A00` 只有 `0x4BF9AE0` 中的填表引用；表 B 在同一个循环中通过 table-A 地址的偏移访问，故没有独立的 RIP-relative xref。
- 证据边界：这不等于证明该对象绝对没有被消费（指针可能经间接路径传播），但现有证据不支持把 27 组 pair 当成 `0x170A0` 的实时 logistic 系数。已确认用途仍限于构建 27×12-byte indexed records。

#### 真正的 Expected Goals schema xrefs

- `0x128400` 是六类模型标签与若干特征 key 的共同引用 caller：`obscured_regular`、`obscured_volleys`、`obscured_headers`、`open_goal_regular`、`open_goal_volleys`、`open_goal_header_visible`，以及遮挡距离、射门与球门之间人数、射门位置角度、球员朝向角度等字符串。
- `0x3ADECD0` 引用 `expected_goals/models`、`version_number`、`coefficients`、`shot_type`、`intercept`。
- `0x3ADF110` 是第二个 `coefficients` 引用 caller。
- 这首次将 Expected Goals schema 的数据标签映射到三个原生函数；尚未解码函数具体如何解析/验证字段，也未证明 coefficients 已被传入 `0x170A0`。

#### Provider globals xrefs

- `0x587E3F8` 初始化 `0x4BF95D0`；其他引用 caller `0xF8050/0x42F6660/0x42F72A0/0x4822100/0x49812D0`。
- `0x586CA08` 初始化 `0x4BF9610`；其他 caller `0x338160/0x41C460/0xF93160`，cleanup `0x4C13790`。
- `0x587E400` 初始化 `0x4BF9680`；其他 caller `0x455F450`，cleanup `0x4C13880`。
- `0x5883DF8` 初始化 `0x4BF96C0`；其他 caller `0x14C480`，cleanup `0x177D5390`。
- `0x5883E00` 初始化 `0x4BF95A0`；其他 caller `0x187AB0`，cleanup `0x4C13800`。
- `0x587E408` 初始化 `0x4BF9700`；cleanup `0x4C13900`。
- 以上仍属 provider lifecycle / usage xrefs；provider 的功能身份必须从具体 consumer 反编译确认，不能按注册顺序命名模型内容。

### Run #6 — schema parser / model validator 反编译

- Workflow：[Run 46216620565](https://github.com/eslaulau/FM27-Exporter/actions/runs/46216620565)，当前检查点为 in_progress。
- 目标：`0x128400`、`0x3ADECD0`、`0x3ADF110`、`0x4BF9590`、`0x4BF94C0`、`0x4BF9DF0`、`0x4BF9AE0`、`0x4BF9B80`、`0x180121A60` 及若干 provider helpers / direct callers。
- 核心问题是解析 `coefficients` 的函数怎样形成实际索引/权重记录，并如何按六个模型类别分派。Run 完成后先读取 artifact，再决定下一次更窄的追踪。
- 专题报告：[XG Model Schema References — Run 46216287887](FM27_27.1.1_XGModelSchemaReferences_Run46216287887_20261129.md)。

**阶段结论：** `0x170A0` 的加权评分主体已确认；实际 coefficients 与六类 model configs 仍未取得。27-slot table 不能误称为 weights；下一步以 schema parser 的真实输出结构及 `0x170A0` 对应 provider 消费者为主线。

## 2026-11-29：Run #7 后的 XG schema 路径纠偏；Run #8 正在追 validator dispatch

### Run #7 — schema key handles / provider consumers（success）

- Workflow：[Run 46216981853](https://github.com/eslaulau/FM27-Exporter/actions/runs/46216981853)，success。
- Artifact：`15292381828`，`FM27-XG-Schema-Consumers-Trace`，78,430 bytes；SHA-256 `7c3cb8dc2d56cc694b5b6fb39b68ee873648675b78332a3aa7eed80d96bb05be`。
- 全模块扫描：144,876 runtime functions decoded；116 target RIP-relative refs；32 unique functions。
- `0x1858DBE18`…`0x1858DBE78` 这 13 个 key handle 的直接读取者是 `0x122B00`，不是 XG validator `0x128400`。`0x3ADF110` 的 descriptor `0x1858DBE10` 内容开头为 `player_ratings_data`、`role_data`、`role_lookup_data`、`start_value`、`role`、`positive_multiplier`、`negative_multiplier`、`expected_score_data`；key 字符串涉及 version/name/firstname/secondname/number/index/ishometeam/job/jobtype/playerstatsscope/onepergender/playerimportance/value/age/values/dbcs/url/fileName/databaseVersion。这是独立的 player-rating/role-data schema 路径，**不是 XG 模型系数解析器**。
- `0x4BFB570` 初始化的 `0x330` provider schema 则包含比赛表现字段（passes/crosses/tackles/interceptions/clearances/dribbles/distance_run/pressures/sprints）和球员属性字段（acceleration/pace/stamina/strength/dribbling/heading/technique/aggression/anticipation/bravery/concentration/decisions/dirtiness/flair/positioning/vision/work_rate）。它也不属于 XG model coefficients 路径。
- XG 的正确 schema 入口仍是 `0x3ADECD0` 注册 `expected_goals/models` 与四个 root keys，`0x128400` 读取这些 key 并验证六类模型及 feature names。
- 专题报告已更正：[Expected-goals schema trace](FM27_27.1.1_XGExpectedGoalsSchema_Run46216732243_20261129.md)；[XG schema references](FM27_27.1.1_XGModelSchemaReferences_Run46216287887_20261129.md)。

### 结构对应与对象身份边界

- `0x128400` 的 `param_1` 通过 sorted container pairs `+0x20/+0x28`、`+0x08/+0x10`、`+0x38/+0x40` 写入 model/category/feature records；`0x170A0` 从相同的三个偏移执行查找。
- `0x15050` 将全局 `_DAT_18587E3E8` 传给 `0x170A0`。因此 XG validator 和 evaluator 有强结构对应；但是尚未证明 validator 的运行时 `param_1` 就是该 singleton。不要把“相同偏移布局”提升为“同一指针已证实”。
- 修订报告：[XG schema-to-evaluator link](FM27_27.1.1_XGSchemaToEvaluator_Link_Run46216732243_20261129.md)。

### Run #8 — validator callback/dispatch 与 insert helpers

- Workflow：[Run 46217319214](https://github.com/eslaulau/FM27-Exporter/actions/runs/46217319214)，最近检查点为 in_progress。
- 新脚本：`scripts/ghidra/TraceXGValidatorDispatch.java`。目标包括 root schema descriptor `0x183ADEC90`、所有 `0x180128400` references、`0x180128400` validator、`0x1803ADECD0` root registration、`0x1804997EC0` descriptor registrar、`0x180122B00`（独立 player-rating branch 对照）、`0x180170A0` evaluator、`0x18015050` feature builder、三个 insert helpers `0x184BFD4F0/0x184BFD670/0x184BFD3C0`。
- 目标是确认 root descriptor 怎样登记 `0x128400` 回调，运行时传入什么 `param_1`，并恢复三种 map record 的结构。
- 完成后先取 Artifact；不要重新跑已成功的 Run `46216981853`。

**证据状态：** XG root model validator 与加权 evaluator 的 container-offset 匹配 = 已确认；`param_1` 是否就是 `_DAT_18587E3E8` = 未确认；六类模型实际 coefficients/bias 与 category lookup = 仍待取得。27-slot table、`0x3ADF110` player-rating schema、`0x4BFB570` match-stat schema 均不得当作 XG 权重。

## 2026-11-29：Run #8/#9/#10 完成；XG evaluator 三类记录结构恢复，Run #11/#12 追配置框架与 model-key

### Run #8 — validator / insert helpers / evaluator decompilation

- Workflow：[Run 46217319214](https://github.com/eslaulau/FM27-Exporter/actions/runs/46217319214)，success；Artifact `15292256650`。
- `0x128400` validator inserts into sorted record arrays at `param_1+0x08`、`+0x20`、`+0x38`; matching offsets are read by `0x170A0` evaluator.
- `0x4BFD4F0`、`0x4BFD670`、`0x4BFD3C0` are sorted dynamic-array insertion helpers; record stride 0x20 in first two maps and 0x10 in output parameter map; each helper uses its first DWORD/byte region as sort key, with remaining payload moved/copied.
- `0x170A0` lookup: top-level key `*param_4`; nested key `XG_SHOT_DATA+0x34` byte.
- `0x15050` stores pointer to `MATCH+0xA3A` in temporary context `+0x110`, then passes that pointer to `0x170A0` as `param_4`; therefore `*param_4` is the match-level XG model/config key. Actual writers/value are not yet traced.

#### Confirmed payload roles of the three evaluator maps

| Registry member | Per-category payload | Meaning |
|---|---|---|
| `+0x08/+0x10` | 0x20-byte record; vector begin `+0x08`, end `+0x10` | Byte array of feature selector IDs 0–6 |
| `+0x20/+0x28` | 0x20-byte record; vector begin `+0x08`, end `+0x10` | Float coefficient array, positionally paired with selector bytes |
| `+0x38/+0x40` | 0x10-byte record | output scale `+0x04`, encoded input scale `+0x08`, bias/intercept `+0x0C` |

Formula structure:

```
weighted_sum = Σ(feature[selector[i]] * coefficient[i])
z = input_scale * (weighted_sum + bias)
xg_score = output_scale / (exp_approx(z) + fixed_denominator)
```

If the top-level key or one of the per-category records is absent, `0x170A0` returns 0.0. It writes the score into `XG_SHOT_DATA+0x2C` and `+0x30`. The encoded input scale is DWORD-XOR-decoded with constant at `0x184C5AD40`; denominator is at `0x184C58A74`.

### Run #9 — callback table false positive resolved as `.pdata`

- Workflow：[Run 46217536330](https://github.com/eslaulau/FM27-Exporter/actions/runs/46217536330)，success；Artifact `15292951028`。
- The one Ghidra DATA reference to `0x180128400` in the limited `-noanalysis` project points to a PE x64 `.pdata` `RUNTIME_FUNCTION` record: Begin RVA `0x128400`, End RVA `0x12AC2F`, UnwindInfo RVA `0x572DF50`.
- `0x183ADEC90` is the static destructor/release helper for root path global `_DAT_185890D70`; it is not the XG validator callback descriptor.
- Important boundary: Run #9 used `-noanalysis`; its single reference was not a full-module reference census.

### Correct seven-feature mapping (replace previous draft labels)

| Selector | Exact schema key | `XG_SHOT_DATA` field |
|---:|---|---:|
| 0 | `normalised_distance_to_goal` | `+0x18` |
| 1 | `normalised_distance_to_closest_occluding_player` | `+0x1C` |
| 2 | `normalised_players_between_shot_and_goal` | `+0x0C` |
| 3 | `transformed_angle_from_shot_location_to_centre_of_goal` | `+0x10` |
| 4 | `transformed_angle_from_player_facing_to_centre_of_goal` | `+0x14` |
| 5 | `normalised_height_of_ball` | `+0x20` |
| 6 | `fraction_of_goal_visible` | `+0x24` |

Corrections: `+0x20` is normalised ball height, not a spatial vector; `+0x24` is fraction of goal visible, not future-sample span. The feature builder sets `+0x24=1.0` on the no-obstruction/no-visibility-sample branch.

### Run #10 — whole-module caller / raw-pointer scan

- Workflow：[Run 46217917788](https://github.com/eslaulau/FM27-Exporter/actions/runs/46217917788)，success；Artifact `15293007073`，SHA-256 `9be7385f16cc2d4103a2b821a403e25b14f4af323b9e773bc5fecc16b63e9545`。
- All 144,876 PE runtime functions were decoded; 0 oversized functions skipped.
- Search for `0x128400`: direct CALL=0; instruction immediate/RIP-relative address ref=0; absolute VA qword=0; raw RVA DWORD matches=7.
- One raw DWORD hit is the known `.pdata` runtime-function record. Six other DWORD hits are at `.text` raw offset `0x4DD5D67` and `.tls$` offsets `0x1794EB8D/0x1795F3A7/0x17965B65/0x179ABACD/0x179BAC7B`; these are not yet classified as pointers/callbacks.
- Conclusion: no ordinary direct code reference found across all functions. Do not conclude that no caller exists; relative pointer tables or framework dispatch may still be involved.
- Full report: [XG Validator Full Module Refs](FM27_27.1.1_XGValidatorFullModuleRefs_Run46217917788_20261129.md).

### Current follow-ups

- Run `46218244923`: repeats the full-module scan with raw-match byte context and runtime-function ownership classification.
- Run `46218274914`: scans all accesses to `MATCH+0xA3A` and global XG registry `_DAT_18587E3E8`.
- Run `46218328659`: decompiles generic configuration accessors used by validator (`0x12B6C0`, `0x12BC10`, `0x12AC30`, `0x127410`, `0x12B080`, `0x12B400`, `0x12B560`, `0x12BE60`) to track how `expected_goals/models` is retrieved and traversed.

### Evidence boundary

- Confirmed: XG evaluator maps contain selector bytes, float coefficient arrays, and output-scale/input-scale/bias parameters; the evaluator key comes from `MATCH+0xA3A`; all seven feature names and field mappings are exact.
- Still unresolved: runtime value/writers of `MATCH+0xA3A`; the actual numeric coefficients and intercept/scale values; validator `param_1` identity vs `_DAT_18587E3E8`; full dispatch/callback source for `0x128400`; six model categories' exact data assignments.
- Do not use `_DAT_18587E3F0` 27-slot table, `0x3ADF110` player-rating schema, or `0x4BFB570` match stats/player attributes as XG coefficients.
- Tactical work remains complete-tactic integrated design and season-scale evaluation only; no isolated single-variable tests.

## 2026-11-29：Run #11–#13 完成；XG model-version key 已定位到四字节 version tuple（本次暂停检查点）

### Run #11 — MATCH+0xA3A field references and registry singleton references

- Workflow：[Run 46218274914](https://github.com/eslaulau/FM27-Exporter/actions/runs/46218274914)，success。
- Artifact：`15293146397`，`FM27-XG-Match-Model-Key-Trace`，21,678 bytes；SHA-256 `cdb77bcfdb5c787e4a700902084d5a29d830f7ee69954ad4b7ad7f8ac7bb9c04`。
- 扫描完整解码 144,876 个 runtime functions，匹配 `MATCH+0xA3A` displacement 共 660 条指令、291 个函数。
- 重要读写点：
  - `0x28D3D80`：从 source 对象读取 `+0xA3A)，复制到 destination 对象；这是 MATCH state copy/clone path。
  - `0x32240A0`：若对象 `+0xA3D` byte 小于 `0x1C)，则向 `+0xA3A` 写入 `0x1C000000`。
  - `0x4C28970`：创建/复制对象后执行同样的 `<0x1C` 检查与 `0x1C000000` fallback。
- 未发现其他直接 DWORD store 指令写入该偏移；不能排除 bulk-copy / generic memory helper 写入，但以上是扫描到的显式 store sites。
- 这 660 条指令里大量是针对相同结构偏移的读取/比较，不能把每条都当作模型键写入。

### Run #12 — version_number converter and MATCH key writer decompilation

- Workflow：[Run 46218687691](https://github.com/eslaulau/FM27-Exporter/actions/runs/46218687691)，success。
- Artifact：`15292653928`，`FM27-XG-Match-Key-Writers-Trace`，41,817 bytes；SHA-256 `d46480cebae0ce98ae5c012c8ec5209bf0bad40571165c9d89d2d52b35e1a1fb`。
- `0x128400` 在读取每个 model entry 的 `version_number` 后，先将局部 4-byte key 初始化为 `0x1B010001)，再调用 `0x12B080(&key, version_value)`。
- `0x12B080` 对 version object 做四个 nested property lookup，使用运行时 key handles `0x18588FA38`、`0x18588FA40`、`0x18588FA48`、`0x18588FA50`；依次写入 `param_1[3])、`[2])、`[1])、`[0]`。
- 每个子项支持多种 scalar typed-value 分支，转换为 0–255 byte；对于缺失/unsupported/sentinel 项，保留输入预置的 byte。
- 因此 Expected Goals schema 的 `version_number` 形成四组件、打包成 DWORD 的 model lookup key。四个子属性的字符串名称仍未恢复。
- 两个不同默认值必须严格区分：
  - validator local fallback：`0x1B010001`；
  - MATCH object fallback：`0x1C000000`。
- 两者不是同一数值；当前运行时 `version_number` 是否最终解析为 `0x1C000000)，以及 validator map key 是否与 MATCH field 精确一致，仍未证实。
- `0x28D3D80` 只是 copy source value；两个初始化函数写入的是 fallback，不是从当前 config 动态解析得到的值。
- 专题报告：[XG Model Version Key](FM27_27.1.1_XGModelVersionKey_Run46218687691_20261129.md)。

### Run #13 — expected-goals generic config accessors

- Workflow：[Run 46218328659](https://github.com/eslaulau/FM27-Exporter/actions/runs/46218328659)，success。
- Artifact：`15292608462`，`FM27-XG-Config-Accessors-Trace`，30,832 bytes；SHA-256 `3abb55e72b144c85971f93c4fdfcc242023a916b98620bed61ba2ca5f3864bfa`。
- 已确认配置路径及常规访问链：
  - `0x12B6C0`：通过配置管理器取得 `expected_goals/models` 对应对象。
  - `0x12BC10`：建立配置遍历/iterator 对象。
  - `0x12AC30`：从配置 entry collection 读取条目。
  - `0x127410`：根据 interned key 在 sorted nested-property table 查找属性。
  - `0x12B080`：将 `version_number` 四个子属性转换为 packed 4-byte key。
- `0x3ADECD0` 注册根 path 与 `version_number`、`coefficients`、`shot_type`、`intercept` 四个 root keys。
- `0x3ADF110`、`0x122B00` 和 `0x4BFB570` 的 player-rating/role/match-stat/player-attribute schema 路径已排除，不是 XG model coefficient parser。

### Run #10 follow-up — raw RVA matches classification

- Workflow：[Run 46218244923](https://github.com/eslaulau/FM27-Exporter/actions/runs/46218244923)，success。
- Artifact：`15291874692`，`FM27-XG-Validator-Reference-Scan`，1,790 bytes；SHA-256 `e8dd8d8567636225c18df815412bc9903526a3ed327631eea5f692ebb529078b`。
- 对 `0x128400` 的 6 个额外 raw RVA 命中均不落在有效 PE runtime-function body；5 个位于 `.tls$` section，1 个位于 `.text` 的非 executable raw subrange。
- 这些是未分类 raw-data hits；没有证据认定为 callback/function pointers。唯一已解释的命中仍是 `.pdata` RUNTIME_FUNCTION record。
- 全模块仍无 direct CALL、instruction-level immediate/RIP-relative address reference 或 absolute VA qword 指向 `0x128400`。不能据此声称框架没有间接 dispatch。

### 当前原生 XG 证据链（可恢复摘要）

1. `0x15050` 建立 XG_SHOT_DATA 特征；调用 `0x170A0`，传入 `MATCH+0xA3A` 地址作为 top-level key。
2. `0x170A0` 以 `*param_4` 搜 top-level model/version key，再用 `XG_SHOT_DATA+0x34` category byte 搜类别模型。
3. 三组 map：
   - registry `+0x08/+0x10)：feature selector byte vector；
   - registry `+0x20/+0x28)：对应 float coefficient vector；
   - registry `+0x38/+0x40)：output scale、XOR-encoded input scale、bias/intercept。
4. 公式结构：`weighted_sum = Σ(feature[selector[i]] × coefficient[i])`；`z = input_scale × (weighted_sum + bias)`；`xg = output_scale / (exp_approx(z) + fixed_denominator)`。
5. 七个精确 feature key/offset 以 handoff 第29节和报告 `FM27_27.1.1_XGSchemaToEvaluator_Link_Run46216732243_20261129.md` 为准。
6. Expected-goals validator `0x128400` 从 `expected_goals/models` 读取配置并插入同样偏移结构的三组 sorted maps；但 validator 的 runtime `param_1` 是否等于 evaluator 使用的 `_DAT_18587E3E8`，仍未证实。

### 下次恢复的唯一优先顺序

1. 追踪四个 version subkey handles `0x18588FA38`…`0x18588FA50` 的注册点，恢复真实字段名。
2. 恢复当前 `MATCH+0xA3A` 的真实 runtime value，并确认 validator 生成的 `version_number` DWORD 是否与它相同。
3. 找出六个 `XG_SHOT_DATA+0x34` category codes 对应的模型 entry，并提取三张 map 的 selector arrays、weights、scale/bias。
4. 再判断能否以真实引擎模型机制反推完整四后卫 tactic。

### 本次暂停状态

- 所有最近工作流均已完成，当前没有挂起/运行中的 Actions job。
- 代码脚本、专题报告、进度日志及交接文档已提交到 `eslaulau/FM27-Exporter`。
- 用户明确禁止单变量战术试验；继续先做机制闭环，之后直接设计一套多位置协同的完整四后卫战术，用完整赛季评价，不安排单项 A/B。


## 2026-11-29 — XG shot-model category IDs connected to the native classifier

- New report: [FM27_27.1.1_XGShotModelCategoryIds_Run46217319214_20261129.md](FM27_27.1.1_XGShotModelCategoryIds_Run46217319214_20261129.md).
- From the `0x128400` validator's direct string comparisons, six model category strings map to numeric nested category IDs:
  - `open_goal_regular=5`, `open_goal_volleys=6`, `open_goal_header_visible=7`
  - `obscured_regular=8`, `obscured_volleys=9`, `obscured_headers=10`
- `0x15050` writes its computed classifier byte to `XG_SHOT_DATA+0x34` and immediately calls `0x170A0`; the evaluator uses that byte as the nested category key. The classifier reads `XG_SHOT_DATA+0x24` (already mapped to fraction of goal visible) and other context/threshold branches.
- This closes the six named model-label → native category-ID → evaluator-key mapping. It does **not** recover the model-version subkeys, actual numeric coefficients/scales, or official shot/goal outcome consumer.
- Focused next task: workflow Run `46220486302` traces references and initializer functions for `0x18588FA38/40/48/50`, the four dynamic subkey handles. Do not repeat existing full-module scans.
- Method constraint remains: no single-variable tactic tests; only one complete coordinated four-defender tactic after the native scoring and goal-result chain is sufficiently established.


## 2026-11-29 — XG version-number subkey writer recovered

- Run [46220486302](https://github.com/eslaulau/FM27-Exporter/actions/runs/46220486302) success; artifact `15294335651`; full-runtime scan decoded 144,876 / 144,876 functions, 16 direct refs, 4 unique owners.
- Direct writer is `0x1836C7430`. It writes the four handles from calls to `FUN_183585850` using source addresses `0x185090C08`, `0x185090C15`, `0x185090C25`, `0x185090C33`, in order, into globals `0x18588FA38/40/48/50`.
- Reader is `0x12B080`, which performs four nested lookups and packs their converted low bytes into `param_1[3..0]`.
- New report: [FM27_27.1.1_XGVersionSubkeyHandles_Run46220486302_20261129.md](FM27_27.1.1_XGVersionSubkeyHandles_Run46220486302_20261129.md).
- Remaining immediate task: dump the four static source strings, verify byte order, and compare config key against live MATCH `+0xA3A`. The fallback seeds `0x1B010001` and `0x1C000000` are still distinct and must remain so until proven equal.

## 2026-11-29 — version_number subkey names decoded

- Focused Ghidra-only string dump [Run 46221015912](https://github.com/eslaulau/FM27-Exporter/actions/runs/46221015912), artifact `15293354443`, confirmed the four exact fields and byte order:
  - `version_year` → byte 3; `version_release` → byte 2; `version_major` → byte 1; `version_minor` → byte 0.
- Packed key formula: `(year<<24) | (release<<16) | (major<<8) | minor`.
- Validator seed `0x1B010001` is `27.1.0.1`; the MATCH initialization fallback `0x1C000000` is `28.0.0.0`.
- Previously recovered MATCH writers `0x32240A0` and `0x4C28970` write the 28.0.0.0 fallback when the year byte at `MATCH+0xA3D` is below 28. This is a conditional fallback/floor, not proof that the loaded model config is 28.0.0.0.
- Subkey path is now decoded; next task is to find the source of the `expected_goals/models` config data and get the actual `version_number` tuple, then extract the matching six model records' selector/weight/scale payloads.
- Do not repeat the full reference scan or string dump. Keep the next analysis focused on config-provider/resource loading and the live model records; then continue to shot-result/scoreboard consumers.


## 2026-11-29 — Static XG model archive decoded; native coefficient divisor confirmed

- Extraction workflow [Run 46222861992](https://github.com/eslaulau/FM27-Exporter/actions/runs/46222861992) succeeded; artifact `15293949030` contains the full machine-readable dataset. The workflow extracts `shared/data/simatch.fmf`, parses the embedded FMF manifest, decompresses the chunked Zstandard JSB members and validates the complete JSB parse.
- Verified archive: 315 manifest entries; 17 model-version folders; all 187 model JSB files decoded; each JSB's `version_number` matches its containing folder. Source SHA-256 `6fc7b8a856b08d485d90a4287340a02324e39921415d38d3a1c38d80ae05c745`. `simatchshared.fmf` has no expected-goals model entries.
- Native coefficient/intercept divisor is now read directly from plugin RVA `0x4EE9D98`: IEEE-754 float32 `10,000,000.0`. Validator `0x128400` divides both signed integer coefficient entries and intercepts by this value.
- Latest archive folder: `27.0.3.26`, packed key `0x1B00031A`. This is the latest XG resource model, not the game patch number. Full 11-model raw coefficient snapshot: [FM27_XG_Model_27_0_3_26.json](FM27_XG_Model_27_0_3_26.json). Detailed report: [FM27_27.1.1_XGModelData_27.0.3.26_Run46222405958_20261129.md](FM27_27.1.1_XGModelData_27.0.3.26_Run46222405958_20261129.md).
- Static version-selection inference: MATCH initializers `0x32240A0` and `0x4C28970` write query key `0x1C000000` when the year byte at `MATCH+0xA3D` is below 28; `0x4C28970` clones the prior key via `0x28D3D80` then applies the same fallback. Evaluator `0x170A0` uses floor-style sorted lookup (greatest model key <= request), so those paths select packaged model `27.0.3.26`. This is a conditional static-code inference, not runtime memory capture; constructor-to-match call chain still needs confirmation.
- Evaluator constants confirmed from plugin: scale-XOR mask starts at RVA `0x4C5AD40` (first DWORD `0x80000000`); additive denominator at RVA `0x4C58A74` is `1.0f`. Per-category input/output scales are still not recovered.
- Naming issue remains open: package path and JSB `shot_type` are `open_goal_headers`, while native validator category descriptor uses `open_goal_header_visible` (category 7). Keep this discrepancy explicit; do not silently normalize it.
- Next: confirm real constructor/caller path for MATCH fallback; recover per-category selector/weight/scale records; resolve the open-goal header label; follow XG score fields to shot result and official score. No one-variable tactical tests.


## 2026-11-29 — XG version-number subkey names decoded; checkpoint saved

- Narrow Ghidra string-dump workflow [Run 46221015912](https://github.com/eslaulau/FM27-Exporter/actions/runs/46221015912) completed successfully; artifact `15293354443`.
- The four version-number property names are now directly read from native static data:
  1. `0x185090C08` = `version_year`
  2. `0x185090C15` = `version_release`
  3. `0x185090C25` = `version_major`
  4. `0x185090C33` = `version_minor`
- In `0x12B080`, these values are converted/clamped to bytes and stored as `param_1[3]` = year, `param_1[2]` = release, `param_1[1]` = major, `param_1[0]` = minor. Therefore the resulting DWORD's little-endian byte order is `[minor, major, release, year]`.
- This explains the seeded validator key `0x1B010001` as bytes `[1,0,1,27]` (year=27, release=1, major=0, minor=1), but does **not** prove the live parsed config version or MATCH `+0xA3A` value equals that seed. MATCH fallback `0x1C000000` remains distinct.
- Do not launch another broad scan. Next core task is to verify the actual model version value and connect it to the live MATCH key, then extract only the six category records' selectors/weights/scales/bias from the existing three maps. After that, trace the XG score consumer into shot outcome and official goal/score. No unrelated scans and no single-variable tactic tests.
- New handoff/report update is committed with this checkpoint.


## 2026-11-29 — XG evaluator parameters and feature geometry recovered; registry/shot-result trace queued

### New evidence from existing successful artifacts

- Run `46217319214` artifact `15292256650` decompiles `0x184BF94C0` (registry initializer). It allocates the global `_DAT_18587E3E8` as a 0x50-byte object and calls `0x184BF9590(global)`.
- `0x184BF9590` is recorded as a 5-byte function/thunk. Its decompiler output is the same `expected_goals/models` parser body as `0x180128400`, which writes the three model maps at registry offsets `+0x08/+0x10`, `+0x20/+0x28`, and `+0x38/+0x40`. This strongly indicates the registry initializer passes the same global object into the validator/parser; the exact 5-byte branch target is being verified in the new focused run.
- `0x180015050` passes `_DAT_18587E3E8` to `0x1800170A0`. Therefore the registry global created by `0x184BF94C0` is the object consumed by the live XG evaluator, subject only to closing the 5-byte thunk target.
- The `0x128400` parser's per-category parameter record initializes output scale at `+0x04 = 1.0f`, encoded input scale at `+0x08 = 1.0f`, then stores normalized intercept at `+0x0C`. The evaluator XORs the input-scale bits with `0x80000000`, producing effective input scale `-1.0f`; output scale remains `1.0f`. The effective model is standard logistic: `1 / (1 + exp(-(weighted_sum + intercept)))`. This resolves the earlier uncertainty about category-specific scale values: these fields are initialized to fixed defaults, not loaded as per-category JSB fields.
- The feature builder `0x15050` further resolves the normalized geometry:
  - `XG_SHOT_DATA+0x18`: `clamp(1 - shot_distance/60, 0, 1)`, goal proximity.
  - `+0x10`: centrality/opening factor derived from `1 - shot_angle/90`, clamped at zero.
  - `+0x14`: player-facing alignment derived from `1 - facing_angle/180`.
  - `+0x0C`: players between shot and goal, normalized by 22.
  - `+0x1C`: maximum normalized proximity factor for players intersecting the shot-to-goal corridor; closer occluders increase this penalty feature.
  - `+0x24`: visible fraction of goal; unobstructed/no-sample branch writes 1.0.
  - `+0x20`: normalized ball-height feature, used especially by volley/header categories.
- The six named native model categories remain IDs 5–10 as recorded above. The packaged `open_goal_headers` versus validator `open_goal_header_visible` discrepancy remains unresolved.
- Existing run `46213277521` confirms `0x080320` reads `XG_SHOT_DATA+0x2C`, inserts a typed XG record of category `0x15`, and uses thresholds 0.15 and 0.95 for subsequent record/event branches. `0x610A990` also reads `+0x2C` for player-action flags. These are confirmed XG consumers, not proof of the official goal/score writer.

### New focused workflow

- Commit `b4b34dc708cdb0400a9e07c9415bb2209099eecc` adds targets to `TraceGoalShotDecision.java`: `0x128400`, `0x4BF94C0`, `0x4BF9590`, `0x4BFD4F0`, `0x4BFD670`, `0x4BFD3C0`, and `0x1699D0`.
- Run `46223656271` is queued/in progress at this checkpoint. It is intended to verify the registry thunk and map insertion helpers, and decompile the shot-result threshold helper called by `0x4C01B70`. Check its artifact before launching another analysis.

### Current conclusions and next steps

- Confirmed: XG registry global creation; evaluator consumes that global; fixed scale defaults and standard logistic form; seven feature construction formulas; XG score is consumed by event/action classification.
- Pending direct closure: exact `0x4BF9590` jump destination; helper-C map record field layout; live MATCH model key versus packaged model-version floor selection; `open_goal_headers` alias.
- Still unclosed: native shot outcome → ball/keeper interaction → official goal/score writer. Do not equate XG score thresholds, event categories, or interaction/statistics accumulators with a goal or scoreboard update.
- Tactical constraint remains: no single-variable A/B or pilot testing. Once the shot-result/goal chain and attack candidate mapping are sufficiently established, synthesize one integrated four-defender tactic using coordinated role/duty/PI/TI changes and evaluate the complete season.


## 2026-11-29 — Registry insertion helpers and shot-result gate traced

- Focused workflow [Run 46223656271](https://github.com/eslaulau/FM27-Exporter/actions/runs/46223656271) completed successfully. Artifact [FM27-Goal-Shot-Decision-Trace, ID 15295171361](https://github.com/eslaulau/FM27-Exporter/actions/runs/46223656271/artifacts/15295171361), SHA-256 `8f9747676403f0c5a1795e42e0277631f1448bb652ae085373ed9a343fce31d9`. Ghidra decompiled 40 seeds, considered 60 incoming callers and 56 direct callees. One caller decode warning at `0x1800B1370`; artifact upload succeeded.
- The parser path associated with `0x184BF9590` calls three distinct insertion helpers: `0x184BFD4F0` coefficient map, `0x184BFD670` feature map, and `0x184BFD3C0` category-parameter map. The registry still uses three map/container pairs at `+0x08/+0x10`, `+0x20/+0x28`, and `+0x38/+0x40`. Helper bodies confirm ordered contiguous map-like storage and 0x20-byte entry stride; the helpers alone do not establish every entry field's semantic meaning.
- **Thunk not yet byte-level closed:** Ghidra reports `0x184BF9590` as a 5-byte thunk-sized entry, but this artifact does not emit its raw instruction bytes and decoded jump destination. Do not claim the exact branch target is confirmed. Add a narrow instruction-byte output pass; no broad scan.
- `0x1801699D0` (`SHOT_RESULT_THRESHOLD_HELPER`) is now decompiled. It compares an object field at `param+0x80` with two context IDs, validates an index at `+0x20C` against bounds at `+0x200/+0x208`, lazily allocates a 0x9600-byte table at `+0x170`, then tests low two bits of the indexed 0x20-byte record's byte at `+0x18`. Caller `0x184C01B70` combines the helper result with a float threshold comparison. This is a shot-zone/result eligibility gate, **not** proof of official goal determination.
- The surrounding pipeline now has a clearer set of named stages: role/duty candidate-position builder `0x1848B68D0`, player-action orchestrator `0x184850710`, player candidate pipeline `0x184853D20`, future player/ball spatial predicate `0x184943510`, shot-zone candidate validator `0x1849534D0`, advanced shot-zone spatial processor `0x18481A6A0`, candidate decision helper `0x18481FCC0`, and shot-zone event dispatcher `0x184C0E480`.
- Detailed checkpoint: [FM27_27.1.1_GoalShotDecision_RegistryAndShotResultGate_20261129.md](FM27_27.1.1_GoalShotDecision_RegistryAndShotResultGate_20261129.md).
- Next: emit raw bytes and decoded branch destination for `0x184BF9590`; trace who writes bits 0/1 in the `+0x170` table; follow `0x184C0E480` into ball/keeper resolution and authoritative match-score mutation. Only then map role/duty candidate positioning to shot geometry. Do not equate XG/event flags with official goals, and do not run isolated one-variable tactical tests.


## 2026-11-29 — AttackDuty/SupportDuty native spatial branches mapped; XG thunk closed

- Goal/shot trace follow-up [Run 46224083821](https://github.com/eslaulau/FM27-Exporter/actions/runs/46224083821) completed successfully; artifact 15295092619, SHA-256 7ba54fa353e8d2d57904e05929b6b298ede77291656d37bf82e25aa1aa87fac4.
- The new raw entry-byte output closes the registry thunk exactly: RVA 0x4BF9590 bytes E9 6B EE 52 FB; signed rel32 destination is 0x180128400. This is the expected_goals/models parser body. Do not schedule more scans for this edge.
- Reused existing player-position artifact [Run 46208257568](https://github.com/eslaulau/FM27-Exporter/actions/runs/46208257568), artifact 15288876598, rather than rerunning Ghidra. Direct decompilation of 0x1848B68D0 confirms:
  - IP AttackDuty compact ID 0x5F enters a special candidate-position scaling path (also used by the BallPlayingGoalkeeper role branch).
  - IP SupportDuty compact ID 0x5E selects an alternate coefficient from the ordinary branch's two-entry table at UNK_184E51DC0.
  - Candidate radial distance is reduced by a base offset (10.973 normally; 5.4864 for BallPlayingGoalkeeper), and a positive excess is multiplied by context/global scale, quantized through direction LUT 0x1858B6748, then added to the candidate output vector.
  - The exact global coefficients/units are not yet decoded; therefore this proves different native candidate branches, not that AttackDuty is always longer, more forward, or better.
- The same artifact confirms 0x18492A2B0 scans a 360-index directional domain, with search step selected from MATCH_PLAYER +0x1E4C; it checks pitch bounds, tactical-anchor geometry, direction continuity, time/history, and player density. IP FreeRole compact ID 0x21 selects a separate global coefficient; IP WideForward 0x2D and InsideForward 0x0A have extra score/geometry branches under build/context gates.
- The current N8 candidate already combines five IP Attack-duty slots with one IP Support-duty AMR and an AML InsideForward. This gives the design a mechanism-grounded interpretation; it does not prove N8 optimal. N8 D1-D3 remains built/read-back; D4/D5 are not verified. User constraint remains: no single-variable Attack-vs-Support A/B.
- Detailed report: [FM27_27.1.1_AttackDutySpatialBranch_RoleDirectionSearch_20261129.md](FM27_27.1.1_AttackDutySpatialBranch_RoleDirectionSearch_20261129.md).
- Project direction reaffirmed: offense-first. Next work is narrowly recover the four coefficient globals and helper 0x184814870, then trace candidate outputs into action choice and pass/shot generation. No more XG registry work, no broad scans, and no unrelated defensive systems unless they directly change our attacking opportunities. Use this evidence to produce one integrated four-defender tactic version and evaluate the whole season.

- Active-parent correction (2026-11-29): the current `eslaulau/fm-ta` project README identifies **N1 (4-1-2-3)** as the active candidate. N8 is an archived 4-2-3-1 historical build and must not be treated as the current parent. The attack-duty report was amended accordingly; apply native findings to a complete next version derived from the actual N1 parent and obey `TACTIC_FIXED_CONSTRAINTS.md` (allowed IP formations, fixed OOP slots, mentality 4, fixed 15 red-box TI).


## 2026-11-29 — Spatial constants and AdvancedCentreBack gate resolved; N2 mapped

- Focused workflow [Run 46225104853](https://github.com/eslaulau/FM27-Exporter/actions/runs/46225104853) completed successfully; artifact [15295648058](https://github.com/eslaulau/FM27-Exporter/actions/runs/46225104853/artifacts/15295648058), SHA-256 `0b57b53b72dd6d796faf86bf1069c436a787a9794bbb065c2dd1677b97b3734f`. The artifact includes the complete position-commit decompilation, address resolution, call xrefs, and `attack-role-spatial-constants.txt`.
- Verified primary values: AttackDuty candidate scale `_DAT_184F6CB54 = 0.45000002`; SupportDuty table at `0x184E51DC0` = `[0.15, 0.30]`, with SupportDuty compact ID `0x5E` selecting `0.30` in the ordinary branch. These are context-dependent branches, not directly comparable universal duty multipliers.
- Direction-search values: IP FreeRole compact ID `0x21` selects `_DAT_184CA58E0 = 0.25`; default selects `_DAT_184C609A4 = 0.50`. Other adjacent data words are not assigned semantics without a proven read site.
- `0x184814870` is an AdvancedCentreBack-specific candidate gate (IP role compact ID `0x12`) with phase, PI, team-role-conflict, time/vertical-geometry, and candidate-index/helper checks. It is not a reason to introduce AdvancedCentreBack into the current four-defender N1/N2 line.
- Tactical cross-reference: existing N2 is the integrated successor recipe whose actual parent is N1. It changes AMR from InsideWinger Support to InsideForward Attack while retaining AML InsideForward Attack; this aligns both flanks with the InsideForward-specific direction-search branch and AttackDuty candidate path when their context gates allow. N2 already has D1-D3 build/readback (Run `45957641658`, FMF SHA-256 `dd15cb0fed579eccd6fc479c33d3d205388ae3b44990f08f2a5942bedc94f9ed`); D4/D5 remain unverified. This is mechanism alignment, not season-performance proof.
- N2 design audit updated in `eslaulau/fm-ta` commit `201fc11251631b6a77adf14f9b6c591c7c4323b9`.
- Active baseline correction remains: N1 (4-1-2-3) is the D5 parent/current baseline; N8 is historical/archived. N2 is the next complete integrated candidate derived from N1. No single-variable A/B work is authorized.
- Next narrow research step: trace accepted candidate records through `0x48A8440` / `0x4856010`, `0x4911C10`, and `0x4863C40` into pass/shot candidate selection. No XG registry reruns or broad scans.

## 2026-11-29 — Tactical instruction / player instruction / role decision trace started

- Position/action follow-up [Run 46226238510](https://github.com/eslaulau/FM27-Exporter/actions/runs/46226238510) completed successfully; artifact `15295787872`, SHA-256 `3c2e598948a8cc326024a43c2b1b91dc02851b2dddedf6d55fa5d54d77a08832`.
- Review of its xrefs shows the newly targeted movement helpers remain embedded in ball-time/sample, player-distance and phase/context evaluation paths. The artifact does **not** establish that these helpers select passes or shots, nor does it map a specific PI/TI to a resulting action. Do not keep extending this branch under pass/shot labels without new evidence.
- Mainline is now redirected to tactical-input data flow: tactic loading → role/duty and player-instruction state propagation → native PI/role/duty behavior gates → candidate/action consumers. Existing verified native seeds include `0x103A10`, `0x72B20`, `0x1028A40`, `0x4BF67E0`, `0x104760`, `0x1043B0`, `0x4813B90`, `0xA8F70`, `0xA77D0`, `0xA7D20`, `0xA82F0`, `0xA8080`, `0x48B68D0`, and `0x492A2B0`.
- Added focused Ghidra script `scripts/ghidra/TraceTacticalInstructionDecision.java` and workflow `.github/workflows/fm27-tactical-instruction-decision-trace.yml`. The run after the artifact filename correction is [46227159290](https://github.com/eslaulau/FM27-Exporter/actions/runs/46227159290); it is in progress at this checkpoint.
- This pass is intended to close which loaded tactical fields and PI/role/duty flags reach the native behavior gates. It is not yet a tactical performance claim. After the artifact is inspected, only the instruction branches with a traceable effect on attacking movement, passing, dribbling, shot creation or shot quality will remain in scope.
- Current tactical artifact remains N2, built from active parent N1; no replacement tactic or unverified performance claim is introduced by this reverse-engineering pass.

## 2026-11-29 — Tactical input propagation and native behavior gates recovered

- Run [46227159290](https://github.com/eslaulau/FM27-Exporter/actions/runs/46227159290) produced artifact `15295699129` (`FM27-Tactical-Instruction-Decision-Trace`, SHA-256 `ce76f7a70872f68c308cf85f12fc54d3cf6cf072f92c0aaa4ce871747b2bc862`). The job was marked failure only because the workflow attempted to `cat native-target-seed-summary.txt`, while the script actually writes `native-score-tactic-summary.txt`. Ghidra completed and the artifact contains five analysis files. The workflow filename check has now been corrected.
- The pass analyzed 30 seeds, 176 unique direct calls and 64 direct callees; two prioritized incoming callers were decompiled.
- `0x103A10` directly copies IP/OOP tactical records into MATCH_PLAYER: IP record `+0x1278`, flags `+0x12B8`, role/duty IDs `+0x22D8/+0x22DC); OOP record `+0x1350`, flags `+0x1390`, role/duty IDs `+0x22E0/+0x22E4`. Compact IDs are produced by `0x104760` (IP) and `0x1043B0` (OOP).
- `0x72B20` selects and refreshes phase/slot-specific tactical records using player OOP slot `+0x23F1` and team tactical state, then regenerates the four compact role/duty IDs. This confirms distinct IP/OOP tactical-state propagation.
- `0xA8F70` consumes the current-phase record and calls `0x4813B90` for role/PI candidate validation; it combines masks `0x111248` / `0x208924` with candidate types and writes behavior flags. Specialized branches include Half Back/dropping-DM gate `0x36BE0`.
- `0xA77D0` uses candidate state `+0x23D1`, phase bit `0x10`, teammate/context and geometry gates; it can reject by clearing `+0x23EF` or add candidate flags `0x100` / `0x2`. The full UI enum mapping for all bits remains pending.
- `0xA7280` is a phase/time/space-gated Tracking Centre Forward candidate builder; its accepted path writes flag `0x20000000` and candidate type `0x58`.
- Detailed report: [FM27_27.1.1_TacticalInputPropagation_Run46227159290_20261129.md](FM27_27.1.1_TacticalInputPropagation_Run46227159290_20261129.md).
- Next: map exact managed PI/TI enum values and serialized fields to these native phase records/masks; then trace only attacking candidate flags to their consumers and resulting positions/actions. Do not restart XG scans, broad engine scans, or isolated one-variable tactic tests. Active tactic parent remains N1; N2 is the integrated successor candidate, N8 is archived.


## 2026-11-29 — Tactical snapshot propagation into role/PI behavior gates

- Run [46227159290](https://github.com/eslaulau/FM27-Exporter/actions/runs/46227159290) produced a usable artifact (`15295699129`, 330,682 bytes) despite a workflow post-analysis failure caused only by a nonexistent `native-target-seed-summary.txt` cat command. The Ghidra outputs themselves are valid; do not repeat this pass.
- Direct `0x103A10` decompilation confirms separate IP/OOP tactic snapshot copies into MATCH_PLAYER: IP phase record `+0x1278`, IP compact role/duty `+0x22D8/+0x22DC); OOP phase record `+0x1350), OOP compact role/duty `+0x22E0/+0x22E4). IP/OOP use different converters and bit masks.
- `0xA77D0`, `0xA79A0`, `0xA7D20), and `0xA8080` consume phase-selected PI records, candidate state and spatial/time context. `0xA79A0` also reads IP duty `+0x22DC), establishing a PI × duty × candidate-context gate. The `0xA7D20` `0x60` mask is a shared spatial-gate condition, not proof of different Cross Often / Cross Less Often execution frequency.
- Report: [FM27_27.1.1_TacticalInputPropagation_Run46227159290_20261129.md](FM27_27.1.1_TacticalInputPropagation_Run46227159290_20261129.md).
- Fixed workflow's nonexistent artifact-file check and expanded incoming-caller targets. Commits: `0adf8a08d2f5031979a47132bcee1ce6d94f4cf8` (caller targets), `02a640cea93e37c7d4d898dda4fc7658a0c0a64f` (workflow fix). Corrected runs [46228650545](https://github.com/eslaulau/FM27-Exporter/actions/runs/46228650545) and [46228652662](https://github.com/eslaulau/FM27-Exporter/actions/runs/46228652662) were queued/in progress at this checkpoint; inspect the final run/artifact before further changes.
- Next: use the corrected incoming-caller decompilation to find who writes IP/OOP snapshots and phase PI arrays; map only instruction bits that reach attacking movement/pass/dribble/shot branches. No isolated one-variable tests and no premature tactic rewrite.


## 2026-11-29 — Tactical input → behavior trace Run 46228652662

- Successful workflow: https://github.com/eslaulau/FM27-Exporter/actions/runs/46228652662
- Artifact ID: `15296504878`; SHA-256: `110f83d3eda6d5e3677041107a050827c3497330e7afb3ab261bb95865c9f540`.
- Ghidra pass: 30 seed functions, 176 unique direct calls, 64 direct callees; prioritized caller decompilation yielded 3 functions.
- Confirmed phase-separated tactical snapshot path: `0x103A10` writes IP record `MATCH_PLAYER+0x1278` and OOP record `+0x1350`; compact IP role/duty `+0x22D8/+0x22DC`, OOP role/duty `+0x22E0/+0x22E4`. Converters/ID spaces are separate.
- Confirmed PI × candidate × spatial gates: `0xA77D0`, `0xA79A0`, `0xA7D20`, `0xA8080`; `0xA8F70` aggregates role/PI candidates. These are conditional gates, not direct universal action mappings.
- Detailed report: [Tactical input to behavior trace](FM27_27.1.1_TacticalInputToBehavior_Run46228652662_20261129.md).
- Next pass expands the trace to attacking movement, live position-state commit, pressing spatial evaluation, candidate arbitration and shot-quality configuration. Code commit: `00dcb85ee31253d3bec82901bfb7fba89ccd2f51`.


## 2026-11-29 — Attacking movement decision trace Run 46229275691

- Successful workflow: https://github.com/eslaulau/FM27-Exporter/actions/runs/46229275691
- Artifact ID `15296722940`; SHA-256 `67140a2dc98fd54f805a2a304427ebf102752fbe31b8b01bfdf1036a8e107dd4`.
- Ghidra analyzed 45 seed functions, 290 unique direct calls, 96 direct callees and 9 prioritized incoming callers.
- Confirmed chain `0x4862CB0 → 0x4863C40 → 0x4911C10`: tracking/forward-run pipeline into phase/flag-gated movement decision and a large spatial/temporal candidate routine. It reads live positions, candidate eligibility `+0x23E0`, time windows, teammate/opponent references and pitch geometry.
- Correction: `0x2AFB290` is NOT a proven live-coordinate commit. It builds per-player movement context/position-history cache and emits 0x14-byte event records to match output array `+0xF00`; writes match timing `+0x12EC4`. Seed label corrected.
- Detailed report: [Attacking movement decision trace](FM27_27.1.1_AttackingMovementDecision_Run46229275691_20261129.md).
- Next helper expansion code commit: `5485526c5bac80fbfe7463a921a99966f479eda5`. It adds candidate selector, target generator, spatial filters, phase/space constraints and position-history helpers for direct decompilation and incoming callers.
- Remain focused on tactic instruction → candidate/destination → live movement/action → pass/dribble/cross/shot → XG/official goal. Do not generate tactics from unverified assumptions or detour into unrelated defensive-only code.


### Helper expansion retry status

- Run [46229873924](https://github.com/eslaulau/FM27-Exporter/actions/runs/46229873924) failed before Ghidra execution due to literal `\\n` sequences inserted in the Java caller-target array. Only a console-log artifact was uploaded; it contains no reverse-engineering results.
- Fixed Java source newlines in commit `b8c72d7de6055e2ac732a46f7545841bbe1178e2`; expanded bounded callee capacity to 112 in commit `71cf7fce93a419bed2a2e98ec7dcb8e9b2ce4fa1`.
- Corrected run [46230030285](https://github.com/eslaulau/FM27-Exporter/actions/runs/46230030285) is queued. Do not interpret the failed run as an engine finding.


### Ghidra movement helper retry — corrected status

- Run `46229873924` and run `46230030285` both failed before Ghidra script execution because the Java caller-target array retained literal backslash-n tokens. Run `46230030285` artifact `15297756107` contains only the console log; no reverse-engineering findings.
- Corrected the source with an explicit split on the literal backslash-n sequence, producing real Java line breaks. Fix commit: `10652bd8fa2be76bfa37dd0279e5209e6e6f68a7`.
- Third retry [46230174967](https://github.com/eslaulau/FM27-Exporter/actions/runs/46230174967) is queued. Inspect its Ghidra step and artifact before extending conclusions.


### Ghidra helper trace — fourth retry

- Run `46230174967` failed at script compilation, not analysis: six Java `println("\\n...")` output strings were split into literal newlines by the earlier broad replacement. Artifact `15298040178` contains only the Ghidra console log.
- Fixed the output-string escapes specifically, retaining the corrected caller-target array. Commit: `38a5732c036084af333e653feeadb7075f672f46`.
- Run [46230482840](https://github.com/eslaulau/FM27-Exporter/actions/runs/46230482840) passed Ghidra download and is executing the decompilation step. Await artifact verification before claiming new findings.


### Successful attacking movement helper trace — 2026-11-29

- Run [46230482840](https://github.com/eslaulau/FM27-Exporter/actions/runs/46230482840) succeeded; artifact `15297806813`, SHA-256 `11f02adf2f8e681be1ada72bbcdb00a12915b7ad77a87fcb527c6205730e32e7`.
- Scope: 59 seed functions, 313 unique direct calls, 112 direct callees, 22 prioritized incoming callers.
- Confirmed: movement update stage `0x4911C10` is a multi-stage candidate-evaluation path; `0x49534D0` and `0x4943510` select IP/OOP tactical snapshots via team phase state `+0x718` and gate movement by phase, pitch-relative geometry, tactical anchors, player state and role/candidate class. These are spatial feasibility/phase gates; exact UI instruction mapping and direct scoring impact remain unproven.
- `0x48A6E20` reads movement history and returns a distance-like scalar; it is not the final coordinate writer. `0x2AFB290` remains context/history/event-cache construction. Final live coordinate/state commit remains open.
- Next: trace the actual candidate commit after `0x4911C10`, map role/duty and PI snapshot fields, then connect forward runs to pass/cross/shot selection and the existing xG/official-goal pipeline. No unrelated scans or speculative tactic recommendations.


## 2026-11-29 — XG scale initialization closed; config templates audited

- Extended `scripts/engine_analysis/extract_fm27_xg_model_data.py` to retain the 11 JSB members under `expected_goals/models/configs` instead of skipping that directory. Code commit: `40fda425ae717a7ba81a45bc54c96a4b89f21a08`.
- Re-extraction succeeded: Run [46231888967](https://github.com/eslaulau/FM27-Exporter/actions/runs/46231888967), artifact `15298232561`. All 11 config JSBs decode successfully; their coefficients, intercept and version tuple are all zero. They are schema/default templates, not the live versioned model payloads.
- Reused the existing validator artifact `15292256650`; no new Ghidra scan was needed. The `0x128400` decompilation initializes the 0x10-byte category parameter record with output scale `+0x04 = 1.0f`, stored input scale `+0x08 = 1.0f`, and normalized intercept at `+0x0C`. The evaluator XORs the input-scale word with `0x80000000`, making the effective input scale `-1.0f`.
- Therefore the effective category formula is `xg = 1 / (1 + exp(-(weighted_sum + normalized_intercept)))`; the native exponential approximation remains the implementation detail. This closes the previously open input/output scale question for records built by this validator.
- Detailed report: [XG scale initialization and config audit](FM27_27.1.1_XGScaleInitialization_Run46231888967_20261129.md).
- **Next mainline:** stop further model/config extraction. Trace `XG_SHOT_DATA+0x2C/+0x30` consumers into shot outcome, ball/keeper resolution, and the authoritative match goal/score mutation. Once that chain is closed, map the shot-feature inputs and shot-creation branches back to TI/PI/IP role-duty. No single-variable tests; N1 remains the active four-defender parent, N2 the integrated successor candidate, N8 archived.


## 2026-11-29 — XG downstream event consumers and cumulative aggregation

- Reused existing Ghidra artifact `15295092619` (`FM27_XG_ShotResult_Trace.zip`); no repeated archive extraction or broad scan.
- Confirmed `0x180015050 → 0x1800170A0` builds the XG object and writes the model result to `+0x2C/+0x30`.
- `0x180080320 MATCH_XG_SHOT_EVENT_AND_RECORD_SETUP` always inserts event type `0x15); XG >= native threshold T1 (`_DAT_184C5ED60`) adds type `0x17); XG >= T2 (`_DAT_184C72E98`) dispatches type `0x2F` through `0x1801691C0`. T1/T2 numeric values and event labels remain unresolved.
- `0x18610A990 XG_SHOT_DATA_TO_PLAYER_ACTION_ADAPTER` reads `+0x2C` and sets action-context flags at `param_4+0x6D90) when T1/T2 are crossed. This proves XG influences action-state classification, not yet official goal determination.
- `0x180080B40 MATCH_TYPED_XG_DATA_COLLECTION_INSERT` combines sequential XG values using `new_total = 1 - (1 - previous_total) * (1 - shot_xg)`; it writes the incremental delta to object `+0x30` and updates the match accumulator at `MATCH+0x448`. This is cumulative XG telemetry, not the scoreboard.
- Detailed report: [XG downstream event consumers and aggregation](FM27_27.1.1_XGShotEventConsumer_20261129.md). Report commit: `c1b05b2ab81b4e5b225ac694ed9ba23afb8fed01`.
- **Next bounded target:** follow type `0x2F) subscribers and the `0x18610A990` action flags to their first meaningful consumers; locate the authoritative score/goal mutation. Do not treat event telemetry or cumulative XG as official goals. No tactic changes; N1 active parent, N2 integrated successor, N8 archived.


### Follow-on: event queue/callback layer

- The same artifact decompiles `0x1801691C0` as an event queue layer: it deduplicates matching event identity records within a ±20-engine-time-unit window, appends a 0x28-byte event record, resolves player references, then invokes a virtual callback at `event_hub+0x18` vtable slot `+0x38` for accepted event kinds.
- It does not contain an authoritative scoreboard write. The callback implementation and the XG-generated type `0x2F` subscriber are still unresolved.
- `0x18015F3C0 SHOT_EVENT_ACTION_ORCHESTRATOR` is a second high-priority producer with multiple calls to the same dispatcher; it is not yet proven to be the goal writer.
- Next: resolve the event-hub vtable slot `+0x38`, trace the `0x2F) subscriber and compare it with the `0x18015F3C0` event producer. Keep score mutation as the final proof target.


## 2026-11-29 — XG producer/action consumer caller expansion queued

- Extended `scripts/ghidra/TraceShotOutcomeMechanics.java` with exact seeds for `0x15050`, `0x170A0`, `0x80B40`, `0x80320`, `0x610A990`, and the XG tick collection update/pre-update/maintenance/per-tick functions `0x47C9D50/0x47CAC90/0x47CA550/0x47CFD80`.
- Expanded the Capstone caller import focus to include `0x1691C0`, `0x80320`, `0x610A990`, `0x80B40`, `0x170A0`, and `0x15050`, so producer and consumer callers are decompiled alongside the event subscription dispatcher and its callers.
- Updated `.github/workflows/fm27-shot-outcome-analysis.yml` with the matching exact targets. Script commit: `5805e261a1c7e64016b948f1238b11c15b5d0a6f`; workflow commit: `7bd5199bba0bb7be6b721e0c7f3e29185528a5c2`.
- The push-path workflow is expected to execute from the workflow-file change; its run ID/artifact has not yet been confirmed in this checkpoint. Do not claim new native findings until its artifact is inspected.
- This is a bounded extension of the existing shot-outcome analysis, not a repeat of XG model extraction. It is designed to resolve the `event_hub+0x18` virtual callback chain and the first callers of XG action-state flags.
- Next: inspect the new artifact; determine whether `0x42D5DF0` is the `event_hub+0x18` vtable slot `+0x38` implementation or merely an adjacent subscription path; follow its subscribers and `0x6D90` high-bit consumers. Then trace the authoritative goal/score writer. No tactical edits; N1/N2/N8 baseline unchanged.


### Focused pass refinement — shot action/result helper fan-out

- Extended the same shot-outcome pass with the direct helper targets called by `0x18015F3C0 SHOT_EVENT_ACTION_ORCHESTRATOR`: `0x180168020`, `0x180167D20`, `0x180165CF0`, `0x184C00E20`, `0x184C00E60`, and `0x184C01070`. These are labeled as helper candidates only; none is presumed to write the score.
- Added those helpers to the caller-import focus so their upstream caller provenance can be inspected together with XG event/action consumers. Script commit: `30b2eb8041a9a3750958478153b10e4ceedabcc9`; workflow commit: `45f168d6a51ff88e5fa1c71768cb659c47ad226d`.
- Verification note: the commit status endpoint currently returns `pending` with zero check runs/statuses; the new workflow artifact is therefore not yet verified. Do not repeat this analysis pass or infer findings until a real run/artifact is available.
- Continue to distinguish the event orchestrator's emitted event IDs (e.g. `0x27`, `0x24`, `0x25`) from score mutation. Next evidence must show a helper/subscriber writing authoritative team score or invoking the goal-line/keeper outcome path.


## 2026-11-29 — Caller-import gap corrected; focused workflow run 16 started

- Review found six helper RVAs had been added as Ghidra decompilation seeds but omitted from both the Capstone target list and the Ghidra scanner-caller focus set. This meant their direct caller chains could be missed. Corrected both sides.
- Script commit: `0b34b2376dde98866afa53562a651435ef2e2bf1`; workflow commit: `37013c6e98f1902d9ea044fabb97870f2155e8b3`.
- GitHub Actions run `46233955013` (run #16, push event) is now confirmed and started. Current job `shot-outcome` is `in_progress`; checkout has completed and native-package download is next. Artifact not yet available.
- Next: monitor run 16; after artifact upload inspect `native-target-call-xrefs.tsv`, `shot-outcome-xrefs.txt`, `shot-outcome-decompilations.txt`, and summary. Specifically resolve helper callers, event-hub callback implementation and XG action-flag consumers. Do not claim official goal writer until score mutation is directly demonstrated.


## 2026-11-29 — Run 16 analyzed; action-code and event-writer pass queued

- Run `46233955013` (#16) completed successfully; artifact `15298653594`, SHA-256 `4f18995eb0f345cea70decf8ddd6f30f838a43072b52cf7e9e5514a7f0a64ceb`. Full report: [FM27_27.1.1_ShotOutcome_Run46233955013_20261129.md](FM27_27.1.1_ShotOutcome_Run46233955013_20261129.md).
- New confirmed function semantics: `0x180168020` emits timed action-state events `0x11–0x1A` through `0x180169150`; `0x180167D20` propagates a derived value across active players and appends compact records; `0x180165CF0` is a generic 12-byte record-buffer append; `0x184C00E20/0x184C00E60` write event types `0x2E/0x1C`; `0x184C01070` writes type `0x1F` context telemetry. None is a confirmed score writer.
- Dispatcher distinction corrected: `0x1842D5DF0` is a subscription-list dispatcher that calls subscriber vtable slot `+0x10`; it is not the unresolved `0x1801691C0` payload dispatcher callback at object `param_1+0x18`, vtable slot `+0x38`.
- `0x18610A990` calls `0x180014220` when action selector is `'8'` before it builds the current XG object, then sets high action flags in `param_4+0x6D90` from current XG thresholds. The helper `0x180014220` reads prior context bits and returns an action/event code; it is now an explicit next target.
- Follow-up pass added exact seeds `0x14220`, `0x15F3C0`, `0x169150`, and corrected `focusTargets` to include all six helper RVAs. Script commit `0c743b6e26854527b53aaa1d6d9583a454e63e4e`; workflow commit `8532efe9e34212b71a14e0b2689eff30863f701c`. Run #17 was superseded/cancelled by run #18; run `46234414817` (#18) is queued.
- Next: inspect run #18 artifact; resolve `0x180014220` action-code output, timed event writer IDs, argument provenance for `0x1801691C0`, and its callback vtable slot. Official score/goal writer remains unproven. N1/N2/N8 tactical baseline unchanged.


## 2026-11-29 — Accuracy correction: helper caller filter applied in Run 18, not Run 16

- Review of the exact Run 16 script/artifact found that the six helper functions were indeed Ghidra seeds and Capstone `--target` entries, but the Ghidra `focusTargets` list still omitted them. Therefore Run 16's report must not claim that scanner-derived caller import for those six helpers was complete.
- Corrected report `FM27_27.1.1_ShotOutcome_Run46233955013_20261129.md` to state this limitation explicitly.
- The corrected `focusTargets` now includes all six helper RVAs, plus the next targets `0x14220`, `0x15F3C0`, and `0x169150`. Script commit `0c743b6e26854527b53aaa1d6d9583a454e63e4e`; workflow commit `8532efe9e34212b71a14e0b2689eff30863f701c`.
- Run #18 (`46234414817`) is currently in progress and is the first pass with the corrected caller-import filter. Do not attribute its results to Run 16.


## 2026-11-29 — Added direct structure-offset consumer scanner

- Added `scripts/engine_analysis/scan_native_field_offset_refs.py` (commit `aac01fcd3d11444ccd34585d705a4c437aba972c`). It uses PE runtime-function boundaries, a raw little-endian displacement prefilter, and Capstone operand decoding to report confirmed x64 memory operands referencing exact structure offsets.
- Initial intended target is `0x6D90`, the player-action flag word written by `0x18610A990`; the scanner can accept multiple `--offset` values and records access mode, function RVA, instruction RVA, base/index registers and bytes.
- This is a new, bounded way to enumerate all code consumers of the flag field, including functions that do not directly call XG helpers. It has been added as a script only; it has not yet been run against the native DLL. Integrate it into the next workflow pass after Run #18 finishes so the current Ghidra job is not cancelled.
- Run #18 (`46234414817`) remains the first pass with corrected helper `focusTargets` and explicit seeds `0x14220`, `0x15F3C0`, `0x169150`.


## 2026-11-29 — Run 18 closes action-code branch; field-consumer scan added to Run 20

- Run `46234414817` (#18) succeeded; artifact `15298863664`, SHA-256 `45f4ab88cc24319671dd85a7c0675195cfc49860b79f8622b4348f0c0f6bcbc4`. Report: [FM27_27.1.1_ShotActionDecision_Run46234414817_20261129.md](FM27_27.1.1_ShotActionDecision_Run46234414817_20261129.md), commit `143088449d9818659cc88bc0bc5cc1ab20eb4072`.
- Confirmed `0x180014220` is a context-dependent action-code helper called by `0x180020DC0` and `0x18610A990`. `0x180020DC0` dispatches the returned code; its `case '8'` is a goal-directed shot-target geometry branch using keeper/goal context and `0x1800248F0`/`0x1847B9680` checks. Other codes dispatch to distinct action handlers. Do not assign UI names to all codes yet.
- Confirmed `0x180159960` invokes `0x18015F3C0` in the normal match-tick path; `0x184BE5E80` invokes it in an alternate mode. `0x180169150` is a thin wrapper into `0x1801691C0`.
- Added field-offset scanner `scripts/engine_analysis/scan_native_field_offset_refs.py` and wired it into the next workflow. It scans exact `+0x6D90` memory operands, maps them to native functions, and Ghidra imports those field consumers. The same pass seeds the `0x180020DC0` action dispatcher and its branch helpers. Script commit `e6a77a9a4ad99eca113f7f0c715bfa015d239cc2`; workflow commit `bc7095263adbf29c502bbf74b4652bf4f6f23dfc`.
- Run #19 was superseded/cancelled by run #20. Run `46234949691` (#20) is in progress; native package and Capstone scan completed, and Ghidra decompilation is underway. Its artifact is not yet available.
- Next: inspect Run 20 field-offset output and imported functions, prioritize readers/writers of bits 31/32 at `+0x6D90`, then trace the shot-target branch into its final shot event and the official scoreboard writer. N1/N2/N8 tactical baseline unchanged.


### Event hub object provenance narrowed

- `0x18015F3C0` loads its event-hub object from `MATCH+0x14EA0` (`param_1[0x29D4]`) and passes it into `0x1801691C0`.
- `0x1801691C0` dereferences `event_hub+0x18`, then calls that object's vtable `+0x38`; other functions query the same interface through vtable `+0x30`. The next pass should scan writes/references to match offset `0x14EA0` to find its constructor/initializer and concrete interface type.


## 2026-11-29 — Run 20 finds two direct XG-flag consumers; Run 23 queued

- Run #20 `46234949691` succeeded; artifact `15299785743`, SHA-256 `4605a89f66667bd1f498df01bcdb7a10cfbec469184b3518d4c3d0a6e2793e50`. Report: [FM27_27.1.1_XGFlagConsumers_Run46234949691_20261129.md](FM27_27.1.1_XGFlagConsumers_Run46234949691_20261129.md), commit `a2163e2e8235b750579b3cb5de65ec3d846126e3`.
- Field scanner found 205 confirmed memory operands referencing `PLAYER_CONTEXT+0x6D90`, across 37 unique functions. Two direct high-bit consumers are confirmed:
  - `0x180020DC0` maps source bit 31 to action-context bit 45 (`0x200000000000`) and source bit 32 to bit 46 (`0x400000000000`), then prepares the context for `0x18000F340`.
  - `0x1800CD950` tests mask `0x180000000` and changes its returned output factor `*param_2` (including a branch that doubles the factor). The meaning of that factor is not yet established; recover its callers before labeling it shot success or goal probability.
- Producer remains `0x18610A990`: T1 sets bit 32; T2/context override sets bits 31+32. This is the first confirmed XG output → player flags → action context and output-factor chain.
- Added the next pass: explicit seeds `0xCD950`, `0xF340`, `0x47B8320`, `0x4799140`, `0x4C331D0`; expanded the field scanner to `+0x14EA0` to find the event-hub pointer initializer; Ghidra now imports `+0x14EA0` references as well. Scanner commit `aac01fcd3d11444ccd34585d705a4c437aba972c`; Ghidra script commit `21eed730bd6bf417bf90118aa9e52cc8036664bb`; workflow commit `81b16f423f51257bda161a1f47db51a0ae88ab15`.
- Run #21 and #22 were superseded by the latest caller-filter correction. Run #23 `46235865616` is pending and will be the first run with all new targets included in `focusTargets`.
- Next: inspect Run #23 artifact; resolve callers of `0x1800CD950` to determine the factor's consumer, trace `0x18000F340` output-context bits 45/46, and identify WRITE sites for match offset `+0x14EA0` to recover the event-hub initializer and vtable `+0x38` implementation. Official scoreboard mutation remains unproven. N1/N2/N8 baseline unchanged.


### Follow-on: direct XG factor caller resolves candidate scoring

- `0x1800CD950` is called by `0x18474D290`, which loops over candidate action records at `param_5+0x540` (0xD0-byte records; count `+0x548`). Candidate code is at `+0xB4`.
- Codes `0x38–0x49` (ASCII `'8'–'I'`) are classified as category 1 and routed through `0x1800CD950`. Its output factor is combined with match/candidate terms and written as an integer score to candidate `+0x9C`; the selector compares these scores and retains the best candidate.
- This proves the XG threshold flag path modifies candidate-action scoring for the same `'8'–'I'` family generated by `0x180014220`; code `'8'` is the goal-directed target branch. Do not equate candidate score directly with official goal probability until the final result path is closed.


### Run #23 execution state

- Run `46235865616` (#23) is confirmed `in_progress`; native package, Capstone scan, Java setup and Ghidra download completed; Ghidra decompilation is running. No artifact uploaded yet.
- This is the first run with the corrected `focusTargets` including `0xCD950`, `0xF340`, `0x47B8320`, `0x4799140`, and `0x4C331D0`, plus both field offsets `0x6D90` and `0x14EA0`.


## 2026-11-29 — Run 23 completed: XG flags alter action-candidate ranking; reset tactical design baseline

- Run #23 `46235865616` succeeded; artifact `15300052505`, SHA-256 `348e3ba0c90297c1677ba05162b3a4efd38a228b8c6cdd842cf93ee9e305203f`. Report: [FM27_27.1.1_ActionCandidateScoring_Run23_20261129.md](FM27_27.1.1_ActionCandidateScoring_Run23_20261129.md), report commit `55381bb3466adbc18dfce5916cee1665e3b71224`.
- Run #23 confirms `0x18474D290` is a candidate-action scorer/selector. It iterates records at `player_action_context+0x540`, count `+0x548`, stride `0xD0`; action code is record `+0xB4`, score `+0x9C`. Codes `0x38–0x49` (`'8'–'I'`) use `0x1800CD950`'s XG-gated factor. That factor contributes to candidate score and selection, not proven goal probability.
- `0x184C331D0` initializes the same context: `+0x540` points to embedded candidate storage `+0x550`, `+0x548` is initialized, `+0x550` region size `0x6840` is cleared, and `+0x6D90` is initialized. This links candidate records and XG/action flags within one native player-action context.
- `0x18000F340` has direct callers `0x180007E60` and `0x180020DC0`; it consumes match/player/action context and updates action vector fields. `0x1847B8320` and `0x184799140` process geometry/action-result vectors. Their exact field semantics and official result roles remain pending.
- Run #23 field scan: `+0x6D90` has 205 refs (150 READ, 55 WRITE); `MATCH+0x14EA0` has 217 refs, all READ, so no event-hub initializer was found. Pause broad event-hub pursuit.
- **User direction reset (2026-11-29): old tactics are out of scope as design baselines.** Do not continue N1/N2/N8 inheritance, repair, or upgrade. The project must derive a new four-defender tactic from native FM27 engine evidence: tactical formation/IP-OOP role+duty/PI/TI → native action context → candidate generation/scoring/arbitration → actual player action/shot → keeper/ball/result/official goal. Do not alter any FMF tactic until this evidence chain supports the design.
- Next focused targets: `0x180007E60`; scorer branches `0x184748AD0`, `0x184740B50`, `0x18495B300`, `0x1800CCB80`; direct callers and candidate record writers for `0x18474D290`; upstream action dispatcher callers `0x180007760` and `0x180026430`. Trace record `+0xB4/+0x9C` writers and context `+0x540/+0x548/+0x550` lifecycle. Avoid repeating full module scans.


### Run 25 queued: trace candidate producers and scoring branches

- Added focused Ghidra targets for `0x180007E60`, `0x18007760`, `0x18026430`, `0x18474D290`, `0x184748AD0`, `0x184740B50`, `0x18495B300`, and `0x1800CCB80`.
- Extended the structure-offset scan with `+0x540` and `+0x548` to find candidate-array pointer/count consumers and writers. Existing `+0x6D90` / `+0x14EA0` scans remain; the latter has so far produced reads only.
- Ghidra script commit: `9657c287849e2182b31f657e2b78f4a45ecd6fc0`; workflow commit: `41cb1b43da3fe61f055ccb43eb23435f7dc34d66`.
- Run #25 `46236997979` is queued/pending at last check. Run #24 was triggered by the intermediate script-only commit; the workflow concurrency policy will supersede it with #25. Inspect #25 artifact before asserting any new findings.


### Run 25 shell failure and Run 26 correction

- Run #25 `46236997979` reached the Capstone scan successfully (70 targets, 622 confirmed call/jump sites) but stopped before Ghidra because the newly added offset lines contained doubled shell continuation backslashes. This was a workflow YAML quoting/continuation defect, not a native-analysis or scanner failure.
- Corrected the continuation characters in workflow commit `7743b41be156768192e45ed54281f61d27095af9`. Run #26 `46237081010` was queued at the last check; inspect its completion/artifact before further changes.


### Run #26 completed: spatial candidate production and scoring chain

- Run #26 `46237081010` succeeded; artifact `15300875594`, SHA-256 `fc3ecb57d859e85249c4727977f229c77f18f9320f7fdee41ad2dc5362672cb0`. Workflow commit `7743b41be156768192e45ed54281f61d27095af9`.
- Report: [FM27_27.1.1_ActionCandidateProducers_Run26_20261129.md](FM27_27.1.1_ActionCandidateProducers_Run26_20261129.md).
- Candidate context lifecycle confirmed: `+0x540` points to `+0x550) storage, `+0x548` is count/capacity metadata, stride `0xD0), action code `+0xB4), score `+0x9C). Initializer `0x184C331D0` clears `0x6840) bytes at `+0x550) and initializes `+0x6D90`.
- Two candidate appenders identified: `0x18473A8E0` and `0x1847A3040`. Both construct spatial/directional candidates, apply angular/position/time/eligibility checks, append records to `+0x540), and increment `+0x548). `0x18473A8E0` invokes eligibility gate `0x18473C7C0`; `0x1847A3040` invokes geometry gate `0x184744090`.
- Scorer `0x18474D290` applies shared factor `0x184748AD0) and category factors: category 1 `0x1800CD950`, category 2 `0x1800CCB80`, category 3 `0x18495B300`, category 4 `0x184740B50`. It combines factors with context multipliers `+0x14A30/+0x14A34/+0x14A38/+0x14A3C`, writes integer score `+0x9C), and selects the highest-scoring candidate with flag/attribute tie-breaks.
- Dispatcher `0x180007760` calls the scorer, copies the selected `0xD0)-byte record to active action record `+0x470), and dispatches code families including `0x02–0x22` to `0x180007E60` and `0x38–0x49` to `0x180020DC0`.
- Run #26 scanned 144,876 runtime functions; 70 named targets; 317 decoded target candidates; 622 confirmed call/jump sites. Field references: `+0x540` 561, `+0x548` 480, `+0x6D90` 205, `+0x14EA0` 217.
- Still unknown: exact action-code labels; all candidate field semantics; mapping from formation/IP-OOP role+duty/PI/TI to these producer/scorer inputs; final ball/keeper/official-score writer. No FMF changed.
- Added focused next-pass targets `0x18473A8E0`, `0x1847A3040`, `0x18473C7C0), `0x184744090`; Ghidra now imports only `+0x548) WRITE refs to locate additional candidate appenders without repeating broad flag/event scans. Script commit `374d75063eee37c0538959f1ba32425f8e7887c7`; workflow commit `a1ad09540f2ea995cabea82d93a57cd7b7ce6fa7`.
- Next: recover upstream callers and parameter provenance for the two producers; inspect eligibility/geometry gates; map action codes to concrete handlers; then connect tactical fields into native candidate creation/scoring.


### Additional Run #26 analysis: candidate-generation coordinator

- Inspection of the already-decompiled caller `0x184731980` shows it orchestrates both spatial candidate producers: repeatedly calls `0x18473A8E0` during a distance/geometry search loop and calls `0x1847A3040` on separate context branches.
- One early `0x1847A3040` path is gated by match/player state flag `param_1+0x2024 & 0x10000`; later branches invoke it again conditionally. The coordinator also reads action-context flags around `+0x6D90/+0x6DB4`.
- This establishes an upstream spatial candidate search coordinator, not just two unrelated appenders. Report amended: [ActionCandidateProducers Run #26](FM27_27.1.1_ActionCandidateProducers_Run26_20261129.md).
- Run #28 is already running with producers and their gates as explicit targets. Do not interrupt it; add `0x184731980` and its direct callers in the following pass.


### Focused follow-up queued: coordinator and count-increment writers

- Run #28 was superseded/cancelled when the focused target set was expanded; no result is claimed from that cancelled run. Run #29 was likewise cancelled by the next immediate workflow update.
- Static field-offset evidence in Run #26 shows the candidate-context `+0x548` count is incremented inside coordinator `0x184731980` and also at native RVAs `0x1800085B0` and `0x18001EFB0`. These two additional functions are **candidate writer leads only** until Ghidra confirms that their base pointer is the same player-action context and that they append 0xD0-byte records.
- To avoid the previous noisy scan of all `+0x548` writes (many unrelated objects share this offset), the Ghidra import now filters specifically for `inc dword ptr [...+0x548]` sites. It adds targets `0x184731980`, `0x1800085B0`, and `0x18001EFB0` alongside the two known spatial producers and gates.
- Script commit: `3156a112a33aaa06ae0ceb679aab73e813f4db17`; workflow commit: `ae97fb153f893f726fbde797a1e700559d8cc8a2`.
- Current workflow: [Run #30](https://github.com/eslaulau/FM27-Exporter/actions/runs/46239895150), in progress. Package verification is running; scanner/Ghidra are pending.
- Next: let Run #30 finish; validate pointer provenance for the two extra count writers; trace direct callers/argument origins of `0x184731980`; then map role/duty and tactical setting fields into this coordinator and candidate records. No FMF changes.


## 2026-11-29 — Run #30 completed: two more candidate producers proven in the shared action buffer

- Run #30 `46239895150` completed successfully; artifact `15301623170`, SHA-256 `70a434b15d92373b055ddeec8df335b64dab850bdcbad8c5cee59fb5ce5bca17`.
- Full report: [FM27_27.1.1_CandidateAppendProducers_Run30_20261129.md](FM27_27.1.1_CandidateAppendProducers_Run30_20261129.md); report commit `b984522f236618b52d8b04036867cb1fe1abe12d`.
- **Major resolution:** `0x1800085B0` and `0x18001EFB0` are not offset-collision false positives. Both append full `0xD0)-byte records to the same player-action candidate buffer used by the known producers/scorer: context `+0x540` pointer, `+0x548` count, `+0x54C` capacity metadata; record stride `0xD0`.
- `0x1800085B0` is called three times by coordinator `0x184731980`; it writes candidate action code `0x29` in one branch and has another branch that builds a temporary candidate, calls `0x184744090`, copies the accepted record into the shared buffer and increments the same count.
- `0x18001EFB0` is called twice by `0x184731980`; it builds a direction/position candidate using the 360-direction lookup table `0x1858B6748`, clamps/adjusts the target using player, opponent, phase and field context, writes action code `0xA6`, then appends the same `0xD0)-byte record.
- Coordinator `0x184731980` now has four confirmed candidate producer families under one action search: `0x18473A8E0`, `0x1847A3040`, `0x1800085B0`, `0x18001EFB0`. It subsequently calls the candidate dispatcher/scorer `0x180007760` and action-context path `0x180007E60`.
- Run metrics: 144,876 runtime function ranges; 77 targets; 330 decoded candidate functions; 641 confirmed call/jump sites; 85 static pointer hits.
- **Still unknown:** UI/action semantics of codes `0x29` and `0xA6`; precise mapping from formation/IP-OOP role+duty/PI/TI to coordinator and producer inputs; which selected candidates execute as actual actions; official goal/score writer. No FMF was changed.
- Next: trace coordinator's direct caller `0x18002DCE0` and its arguments; follow action codes `0x29` and `0xA6` through scorer/dispatcher to execution; map the proven native compact role/duty fields and phase PI pointers into these branches. Avoid broad offset scans and do not design a tactic before this input→candidate→action chain is mapped.


### Immediate follow-up: candidate codes now have distinct dispatcher paths; Run #31

- Re-read the recovered dispatcher `0x180007760` against the newly identified candidate codes:
  - selected code `0xA6` is copied directly from the selected `0xD0)-byte candidate into the action output buffer `param_6`;
  - selected code `0x29` calls handler `0x18000CAE0);
  - code families `0x02–0x22` route to `0x180007E60), and `0x38–0x49` route to `0x180020DC0).
- Added this dispatch evidence to the Run #30 report; follow-up report commit `181332e463ffc32efdfb915f63f2d5688b073444`.
- Added focused Ghidra targets for coordinator caller `0x18002DCE0), handler `0x18000CAE0), and fallback dispatcher `0x18000D090). Script commit `62ef4e8ab5bf2746ff588edfd01f81b406ae161e`; workflow target-list commit `be87cc5e5347a475d94cbd1059d04cc8a53eecff`.
- Run #31 `46240706565` is in progress; native package scan, Capstone scan, Java setup and Ghidra download passed; Ghidra decompilation is running. It is using the script targets from commit `62ef4e8`; inspect its artifact before claiming the new caller/handler results.
- Next: use `0x18002DCE0` argument provenance to identify which parameter is the player-action context and where the role/duty/phase instruction inputs enter; then map `0x18000CAE0` behavior for code `0x29`. The `0xA6` branch already has a direct selected-record → action-output copy path, but its UI meaning remains unknown.


## 2026-11-29 — Run #31: action-context initialization and direct IP-role scoring input

- Run #31 `46240706565` succeeded; artifact `15302047678`, SHA-256 `2fcf7ede5d7c242185a500dd32fc090596ffb6877c857375db5021dbd1552421`.
- Full report: [FM27_27.1.1_ActionContextRoleScoring_Run31_20261129.md](FM27_27.1.1_ActionContextRoleScoring_Run31_20261129.md), commit `af9009dd56346ffd48870cd104854bef5cc6508b`.
- `0x18002DCE0) builds a stack-local action scratch context and calls coordinator `0x184731980). Its local layout aligns with the shared candidate array: pointer at context `+0x540) to embedded `+0x550) storage; count/capacity metadata at `+0x548); storage cleared for `0x6840); initial action flags at `+0x6D90 = 0x810000). Incoming reference to wrapper is a data pointer at `0x181766FC); registration owner not resolved.
- Coordinator invokes `0x1847A5840), which populates the action context with position/time/phase/spatial fields, including `+0x6D60/+0x6D68), `+0x6D98), `+0x6DD0), `+0x6DDC), and calls `0x1847AC490` three times to build related spatial context blocks.
- **Direct tactical role → candidate scoring evidence:** `0x184748AD0`, a category-specific factor called by scorer `0x18474D290`, reads `MATCH_PLAYER+0x22D8` (confirmed IP role compact-ID field). For candidate category 4, it branches on `IP role ID != 9`; the native IP converter map says compact ID `9` = Winger. This is a direct role-conditioned score-factor branch. Its overall favorable/unfavorable effect remains unproven because the branch depends on candidate geometry, phase and context and its final factor combination still needs tracing.
- `0x18000CAE0` is a five-byte leaf/thunk called for action code `0x29`; its decompiler-associated pseudo-body suggests conditional record rewrite and a call to `0x1800A6AC0`, but the thunk destination must be byte-verified before assigning semantics.
- Run #32 launched from combined commit `56b5eee5b5ee5babacacceba6b517536576bd3f2`; workflow `46242135938` was queued at first check. New targets: `0x1847A5840`, `0x1847AC490`, IP/OOP converters `0x104760/0x1043B0), and `0x1800A6AC0`; field scan expanded to MATCH_PLAYER `+0x22D8/+0x22DC/+0x22E0/+0x22E4`.
- Next: identify exact writers/phase mapping for the four compact-ID fields; trace role/duty and PI data into `0x1847A5840)/`0x1847AC490); complete category-4 score-factor truth table and its contribution to final candidate score; verify code-29 thunk target. No FMF modified.


### Run #31 deeper cross-caller confirmation: IP role factor is multiplied into candidate score +0x9C

- Further inspection of the second direct caller `0x18473C7C0) proves the role-sensitive helper is not merely a side check.
- At call site `0x184740657), `0x18473C7C0) explicitly sets the seventh stack argument to `4` before calling `0x184748AD0`.
- The returned factor is multiplied into the candidate's existing score field `+0x9C), rounded, and clamped to at least 1. The adjusted score is compared with current selection threshold `action_context+0x50C` and tie-break byte `+0x52A`; a winning record is copied into active record `+0x470`.
- Therefore the direct chain is: `MATCH_PLAYER+0x22D8) (IP role compact ID; 9 = Winger) → `0x184748AD0(category=4)` → factor → candidate score `+0x9C` → acceptance/active action selection.
- Winger ID 9 skips the non-Winger-specific geometry branch; other IP role IDs enter it and may be sent to an alternate factor path when phase/side/position gates pass. Numeric factor by role/context remains to be tabulated.
- Report addendum commit `2747fb6328d7571ff4050c2ba758ab8968e22d8a`.


## 2026-11-29 — Run #32: four role/duty fields mapped to their native writer and copy paths

- Run #32 `46242135938` succeeded; artifact `15302542457`, SHA-256 `9cc6917dc2579b39528c52d48b08a56ca182ad460d1cdb10ac1c493f0fb81c4e`.
- Full report: [FM27_27.1.1_RoleDutyFieldWriters_Run32_20261129.md](FM27_27.1.1_RoleDutyFieldWriters_Run32_20261129.md), commit `350acf0cd5f44eb752e81930c52c01d9c311163f`.
- Field scan: 144,876 runtime-function entries; 744 functions decoded; 1,736 confirmed memory operands across offsets `+0x540/+0x548/+0x6D90/+0x14EA0/+0x22D8/+0x22DC/+0x22E0/+0x22E4`.
- Confirmed field reference counts: `+0x22D8` IP role = 191 (189 reads, 2 writes); `+0x22DC` IP duty = 6 (4 reads, 2 writes); `+0x22E0` OOP role = 73 (70 reads, 3 writes); `+0x22E4` OOP duty = 3 (1 read, 2 writes).
- Primary writer candidate `0x180103A10` explicitly writes all four fields in one function range (`0x103A10–0x103E56`). This is the next exact decomp target.
- Player copy function `0x182B05590` reads all four values from one player object and writes them to another.
- Function `0x180185090` contains `movups [rsi+0x22D8], xmm0`, a 16-byte store candidate; decompile to verify its initialization/copy context.
- Direct consumers: `0x1848B68D0) reads IP duty IDs Attack `0x5F)/Support `0x5E) and IP role IDs such as AdvancedCentreBack `0x12), BallPlayingGoalkeeper `0x10), WideCentreBack `0x2F); `0x1800A79A0) checks IP Stopper duty `0x5C). OOP role `+0x22E0) has a broad consumer set across spatial/defensive functions. The scan found no independent semantic consumer for OOP duty `+0x22E4) beyond its copy path; this is not proof of no effect.
- Run #33 next targets: `0x180103A10), `0x182B05590), `0x180185090), upstream team/slot functions `0x1842F6660), `0x1842F72A0), `0x1849812D0), and phase refresh helper `0x180072B20). Goal: recover IP/OOP slot record → native converter → MATCH_PLAYER compact field provenance.
- No FMF modified.


## 2026-11-29 — Run #34: role/duty bitfield → compact IDs → live parameter evaluator

- Run #34 `46244083151` succeeded; artifact `15302623617`, SHA-256 `1648536f92f13018001b3d9da3bb8db3366ffb11c79b1a717a8af0d6bf6b3c2b`.
- Full report: [FM27_27.1.1_RoleDutyAndParameterPipeline_Run34_20261129.md](FM27_27.1.1_RoleDutyAndParameterPipeline_Run34_20261129.md), commit `2807587bc8c39f40287e5f9c72c774c1b688f464`.
- **Exact four-field writer confirmed:** `0x180103A10` reads IP source bitfield at `+0x1300` and OOP source bitfield at source record `+0x13D8`. IP role mask `0x3FB7B49A90FDEFF` → converter `0x180104760` → MATCH_PLAYER `+0x22D8`; IP duty mask `0x6E00000) plus special branch → `+0x22DC`; OOP role mask `0x3FFBF81FFFFF` → converter `0x1801043B0` → `+0x22E0`; OOP duty mask `0x406E00000` → same OOP converter → `+0x22E4`.
- Writer call sites establish it is part of slot/phase construction: `0x18484D320`, `0x184969440`, `0x1849812D0`, `0x1842F6660), and `0x1842F72A0`. In particular, `0x18484D320` and `0x184969440` repeat it across multiple player slots; slot records use `0x48)-byte stride.
- `0x184704100` dynamically evaluates a value from MATCH_PLAYER `+0x480+index` using parameter index, context flags and match/player state. It has many callers including `0x18003C720`, `0x18003AD90`, and `0x1848334D0`.
- `0x18003AD90` blends current/related-player values using related-player `+0x11C8`, writes live fields around MATCH_PLAYER `+0x21A8..+0x21B8), calls `0x1848334D0` and `0x18003BDB0`, conditionally refreshes via `0x18003C720`, and calls the evaluator for parameter index `0x2B`. This is a high-value player/team context → match-parameter bridge, but not yet a named team-instruction effect.
- Next: trace serialized tactic/formation/PI sources into bitfields `+0x1300/+0x13D8`; map compact IDs to UI role/duty names; decompile `0x1848334D0` and `0x18003C720` to map `+0x480) vector indices; then trace those named parameters to first behavior consumers. No FMF changed.

## 2026-11-29：Run #36 交叉核对、历史成果恢复与研发优先级校正

本轮未启动新的 Ghidra 扫描，也未修改引擎代码或用户 FMF。工作以下载并复用既有 Artifacts、核对历史报告和纠正长期记忆为主。

### Run #36 Artifact 复核
- Run ID：46246494004；Artifact ID：15304975261；文件：Run36_FM27_TacticalTrace.zip。
- 下载后 SHA-256：`0986700e0ac3d20ed2c9e75ab9b7e89b0a98b4fc5133cb348aff7943391f17a4`。
- 新增交叉核对报告：[FM27_27.1.1_Run36_ParameterVectorAndSlotModifier_Map_20261129.md](FM27_27.1.1_Run36_ParameterVectorAndSlotModifier_Map_20261129.md)。
- 报告整理 `0x18003C720` 的 parameter index→MATCH_PLAYER 字段写回映射，并从 Run #36 已导出反编译中补充 `+0x2180/+0x228C/+0x123B` 的局部下游消费者。
- Run #36 对 `0x1846E4740` 的逐位字段效果是交叉核对；该 11-slot 方向分布中心/边界参数 modifier 已在 Run #7 研究，不是本轮首次发现。
- `0x1848334D0` 是方向分布概率门控字段更新路径：index `0x42` + flags `0x08000000` 写入 `+0x2284`，中间计算使用 `+0x2160`，最终修正 `+0x21F8`。

### 历史研究恢复与冲突校正
- 重新核对 Run #7/#8/Run #12 与 Run #56 历史报告：`0x1846E4740` 的 11-slot modifier、`0x184704100` evaluator、10 组曲线、related-player blend 均已有历史结论；不得重复扫描或包装成新发现。
- Run #8 已完整解码 evaluator：读取 `MATCH_PLAYER+0x480+(signed char)ID` signed-byte vector；ID 0–14 先乘 5；第三参数是组合 context flags，会选择 TEAM coefficient 和 phase/time/player 修正。ID/flags 不等于 PI/TI enum。
- Run #12 Artifact ID `15256413119` 已导出 10 组归一化曲线常量；本轮报告将曲线表整理为可查表形式。
- 历史日志曾把 `0x3C720` 的 ID `0x12` 调用描述为动态高字节参数。重新核对 `0x184704100` 完整反编译后，确认 evaluator 的参数 ID 阈值、switch、分类位掩码均使用低 8 位；该调用选取 index `0x12`，高位不改变 index/类别分支。Run36 报告已记录此校正。
- `0x1848334D0` 调用 evaluator 时传入 flags `0x08000000`，会在关联 slot 有效、相关 phase record bit0 未置位时递归计算关联球员同一 index，并按关联球员 `+0x11C8` 权重混合。关联 slot 的足球语义仍未知。

### 参数向量写入源的既有失败结果（不可重复）
- 已下载 Parameter Source Run #5 Artifact ID `15257309602`，SHA-256 `f2efba892e825aaa5f8d894bd1ac5021c61183061bc137cceb5c10d197b1b2b8`。
- Run #5 扫描 19,082 个候选函数、47,355 条字段访问、13,146 个访问函数；排除栈帧误报后反编译 9 个 writer 候选，仍未证明任何一个是真正 MATCH_PLAYER 参数向量写入者；TEAM `+0x149E4..+0x14A00` 直接写入数为 0。
- 不重复 Run #5 的固定偏移全量扫描，不把其 9 个候选 writer 当成 MATCH_PLAYER 向量源。下一步按 MATCH_PLAYER 对象身份/指针传递追踪 `0xF8050` 初始化、`0x185090` 刷新/复制、`0x3C720` evaluator 调用链和上游源对象。

### 已有行为候选链和战术方向
- Run #23/#26 已确认 candidate context `+0x540`、count `+0x548`、stride `0xD0`、action code `+0xB4`、score `+0x9C`；初始化 `0x184C331D0`、scorer `0x18474D290`、dispatcher `0x180007760`、spatial coordinator `0x184731980` 及 producer `0x18473A8E0/0x1847A3040`。后续只连接战术输入，不重扫这条候选链。
- 用户 2026-11-29 再次明确：以原生引擎证据从零研发新的四后卫战术；旧 N1/N2/N8 不再作为基线，不继承、不修补、不升级；证据闭环前不修改/生成最终 FMF。

### 下一步（本轮重新核对后调整优先级）
1. 主线从 Run 46228652662 继续：对照 IL2CPP dump + fm-ta catalog 解出 managed PI/TI enum/serialization，映射到 IP/OOP phase record（+0x1278/+0x1350）和 raw tactic words（+0x12B8/+0x1390）。
2. 追 `0xA8F70` 的 attacking candidate flags 到 immediate consumer/accepted position/action record；优先 inside-forward/wide-forward/forward-run 与 pass/shot-related branches，复用 `0xA77D0/0xA79A0/0xA7D20/0xA8080` 已有结论，不重扫原函数。
3. 将已确认 PI/role gates 连接到 Run #23/#26 的 candidate scorer/dispatcher 和 movement/shot-quality pipeline；随后识别实际 team instruction fields 及其 attacking consumers。
4. MATCH_PLAYER `+0x480` 参数向量和 TEAM coefficient source 保留为并行子线；不重复 Run #5 固定偏移全量扫描，只有对象身份追踪的新证据才继续。

### 补充：Run #12 参数偏移扫描的对象身份误报

从 Run #12 Artifact 的 match-player-field-xrefs-ghidra.tsv 复核到 RVA 0x4C1A450 对 +0x480/+0x4A0/+0x4C0 有写访问。检查同 Artifact 的完整反编译后，确认 VA 0x184C1A450 的 param_1 是大型聚合容器结构，连续包含多个三指针子容器；+0x480 对应 param_1[0x90]，不是 MATCH_PLAYER 参数向量。
这再次证明：偏移命中和 MATCH_PLAYER_FIELD 标签不能替代对象身份验证。不得据此把 0x184C1A450 认作 MATCH_PLAYER writer；后续应追真实 MATCH_PLAYER 指针及其源对象。
### 2026-11-29 补充：战术输入主线重新锁定

- 重新完整核对 [TacticalInputPropagation Run 46227159290](FM27_27.1.1_TacticalInputPropagation_Run46227159290_20261129.md) 与 [TacticalInputToBehavior Run 46228652662](FM27_27.1.1_TacticalInputToBehavior_Run46228652662_20261129.md)。两份报告已有 tactic loaders → 0x103A10 IP/OOP snapshots → 0x72B20 phase/slot refresh → 0x3793740 PI manager → 0xA8F70 role/PI aggregator → 0xA77D0/0xA79A0/0xA7D20/0xA8080 phase/role/space gates 的证据。
- IP record 为 MATCH_PLAYER +0x1278、raw tactic word +0x12B8、role/duty compact +0x22D8/+0x22DC；OOP record 为 +0x1350、raw word +0x1390、role/duty compact +0x22E0/+0x22E4。两阶段必须分开处理。
- 0xA8F70 读取当前 phase record，调用 0x4813B90 common validator，使用 mask 0x111248/0x208924；具体 UI bit mapping 和 accepted candidate 的 downstream consumer 尚未闭合。
- 0xA77D0/0xA79A0/0xA7D20/0xA8080 已确认 PI/role/space gates；PI bit 0x10 只在已验证分支对应 Take Fewer Risks=4，不可推广为全局映射。
- TacticalInputPropagation 报告的 workflow failure 是 post-analysis 文件名 mismatch，Artifact 有效；TacticalInputToBehavior workflow 和 Artifact 成功。两者都不要重复同一 30-seed trace。
- 报告中旧的 N1 active parent / N2 successor 建议被用户 2026-11-29 新方向覆盖。fm-ta 的 TACTIC_INSTRUCTION_DECISION_LEDGER.md 顶部已添加 supersession notice：历史版本仅作历史数据，不再作为当前父版/设计基线。
- 本轮未启动新的 Ghidra 扫描、未改引擎代码、未生成/修改 FMF；更新了 AI_CONTEXT、PROJECT_STATUS、PROJECT_ROADMAP、CHAT_HANDOFF、ASSET_REGISTER、逆向索引和 fm-ta 历史账本说明。
### 2026-11-29 补充：PI/role candidate gate 已连接到 candidate position

- 下载并复核 TacticalInputToBehavior Artifact 15296504878（SHA-256 `110f83d3eda6d5e3677041107a050827c3497330e7afb3ab261bb95865c9f540`），未进行新扫描。
- 在 native-score-tactic-xrefs.txt 中确认直接 CALL：`0x1848B68D0` 的 callsite `0x1848BA754` → `0x1800A8F70`。
- `0x48B68D0` 通过 `&fStack_e8` 接收 aggregator 输出 word；成功后读取 bit `0x4000`，结合 team/player/phase state 计算有符号位置偏移并加到 candidate position 的一个坐标分量。
- `0xA8F70` 的 OOP candidate branches 检查 phase bits `0x2000/0x4000` 与 OOP compact role IDs `0x4D/0x58`；`0x80` 分支调用 `0x36BE0`。这些 role ID 的 UI/中文角色映射仍需 fm-ta 对照。
- 新报告：[FM27_27.1.1_TacticalInputToPositionConsumer_Run46228652662_20261129.md](FM27_27.1.1_TacticalInputToPositionConsumer_Run46228652662_20261129.md)。证据等级 E3（静态分支和位置算术）；16-byte position result 到 live position commit、managed UI PI/TI 到 phase bit 的映射仍未确认。
- 下一步：追 `0x48B68D0` 返回的 16-byte position result 到 live position commit；再把 managed PI/TI enum/serialization 对照 phase record；随后连接 Run #23/#26 candidate scorer/dispatcher。参数向量写入源作为并行子线。

### 2026-11-29 补充：candidate position 已进入 per-player target cache 与方向消费者

- 下载并复核 Run #56 Artifact 15251543526，SHA-256 `4ccf48200a85b8834cabc8e61b910476d39f7005d35fb76bd25f4793bc7f2eae`；本轮没有新 Ghidra scan。
- Run #56 的直接 CALL xref 证实 `0x48B68D0` 不止一个调用者：`0x48B2CD0` 有 7 个 callsites；另有 `0x4856010`、`0x48EFBC0`、`0x4850710`、`0x12CAC0`、`0x80FF0`、`0x49812D0`、`0xE4120` 等调用者。详细地址见新报告。
- `0x48B2CD0` 多次调用 `0x48B68D0`，并把 16-byte 目标位置向量写入 `MATCH_PLAYER+0x1AA0..+0x1AAF`；后续按 phase、team state、时间、候选状态和几何条件对目标点进行平滑/调整。
- `0x1832240A0` 调用 `0x48B2CD0`，将结果写入 per-player target cache，设置 `MATCH_PLAYER+0x23E1=1`，再根据目标点与参考位置的距离选择球员并写 match context `+0x12E98/+0x12E70`。
- `0x18492A2B0` 调用 `0x48B2CD0` 后，读取 `+0x1AA0/+0x1AA4` 与当前坐标 `+0x140/+0x144` 的差，缩放到 pitch grid 并通过 `0x1858B6748` 方向表生成方向索引。
- 已有 `0xA7D20` 和 `0x184874AC0` 也读取 `+0x1AA0`，将目标点与关联球员位置结合 phase PI / candidate state 做 spatial gate。由此确认 role/PI gate → candidate position → target cache → direction/phase spatial consumers 的 E3 静态链。
- 新报告：[FM27_27.1.1_CandidatePositionToTargetCache_Run56_20261129.md](FM27_27.1.1_CandidatePositionToTargetCache_Run56_20261129.md)。
- 边界：`+0x1AA0..+0x1AAF` 是目标位置缓存，不是当前坐标或已证实的 Transform；target cache → live movement command/physics/Transform writer 仍未闭合。与 `+0x1BB0` movement record / `0x61660` 链不得未经对象身份核对就合并。
- 下一步：以 `MATCH_PLAYER+0x1AA0..+0x1AAF` 为锚点，追所有真实读写者和 match selected-player pointer `+0x12E98/+0x12E70` 到运动/physics tick；并行对照 `+0x1BB0` movement record 链，只有指针/字段/callsite 对得上才合并。随后再完成 managed PI/TI enum/serialization 映射。
undefined

### 2026-11-29 补充：0x182AFB290 caller 上下文与字段扫描

- 重新下载 Run #36 Artifact 15304975261（SHA-256 `0986700e0ac3d20ed2c9e75ab9b7e89a0b98b4fc5133cb348aff7943391f17a4`），复核 `0x1842D3910`：在 callsite `0x1842D4C4C` 调用 `0x182AFB290`；返回后 caller 的条件分支会向 `+0x12F44` 记录数组追加类型 `0x11` 的记录。该 caller 处于 match tick 事件/记录生产上下文，但 callee 职责仍未知（E2）。
- Run #36 Artifact 未包含 `0x182AFB290` 函数体，因此不能把它定性为位置写回函数，也不能据 caller 后续逻辑排除其内部运动作用。
- workflow `fm27-target-cache-live-commit.yml` 更新 commit `9302169190ce09cd0658c2997c31f8d722520976`，新增 11 个偏移的 Capstone scan：`0x140,0x144,0x1AA0,0x1AA4,0x1AA8,0x1AAC,0x1BB0,0x1C44,0x1C64,0x12E98,0x12E70`，用于定位 current XY 写入者并区分对象身份。
- 当前连接的 GitHub 工具未提供 workflow run 列表/dispatch 查询，因此本轮无法验证新增 workflow 是否已运行或 Artifact 是否生成。不得把待核验任务写成成功。
- 下一步：取得 workflow Artifact 后优先按 `+0x140/+0x144` WRITE sites 反向追 caller；再核对 `+0x1AA0` target cache 与 `+0x1BB0` movement record 的基址对象身份。若 `0x182AFB290` 没有直接相关读写，则停止追这条 branch。

### 2026-11-29：Live XY / target-cache field reference Run 46260000574

- Workflow run 46260000574 success；Artifact 15310100270，SHA-256 `5c7529f7226ca08afb1cf85e476be8fdd9472eb444f4f3a23985be4b34caa93a`。Engine package SHA-256 `99f5207337e1f9cad84a4771ec08df6c9c9e34bea7c33ace7668124ca6bbb8d6`；game_plugin.dll SHA-256 `4781439443abfb4b8197de03f1bed5b76063c862d014cfe01c5f54d83c9875ee`。
- Capstone scan：144,876 runtime functions；4,279 candidate functions decoded；15,886 confirmed memory operands。
- `0x182AFB290` 使用 evaluator index 0x17/0x11/0x43、phase bit、球员坐标与空间距离对队内球员排序，输出 match context `+0x3E0` 指针数组；没有写 `+0x140/+0x144`。E3 静态机制，不是 live position commit。
- `0x184865900` 在 RSI 基址读取 `+0x140/+0x144` 并写 `+0x1AA0/+0x1AA4`，列为下一优先目标；target cache 与 current XY 的数据关系仍需完整反编译。
- 扩展 run 46261483407 因 seed list shell continuation 被解析为额外参数 `\\` 而失败；field scan 和 Artifact 上传成功。workflow 已修正为单行 seed list，commit `b35f3f751a5537a30ffbc79aadf210b304049fce`，run 46261766193 执行中。
- 不做动态比赛实验，不做胜率推断；下一步先消费扩展 Artifact。

### 2026-11-29：Run 46261766193 同球员 movement record → target cache

- Run 46261766193 success，Artifact 15310602233，SHA-256 `a2fa4c3d76d2ac1aead184a407f0c8f578fa50024ba4513f0c0c39427bd4d0ae`；game_plugin.dll SHA-256 与 Run #2 相同：`4781439443abfb4b8197de03f1bed5b76063c862d014cfe01c5f54d83c9875ee`。
- `0x184865900` 通过 `param_1[0x50/0x51]` 读取同一对象 current XY `+0x140/+0x144`，通过 `param_1[0x6a8..0x6ab]` 更新 target cache `+0x1AA0..+0x1AAC`；含 phase/role/state/geometry gate 和多个 target candidate branches（E3）。
- `0x1832240A0` 遍历两队 player list，对符合状态的 player `lVar19` 调 `0x1848B2CD0`，明确传入 `lVar19+0x1BB0`，将返回 16-byte 向量写回 `lVar19+0x1AA0` 并设置 `+0x23E1=1`；后续根据 target-cache 距离选择球员并写 `+0x12E98/+0x12E70`。这是 same-player movement-record → target-cache calculation → match-level selection 的 E3 静态链。
- `0x1828D1650` 对另一 side 的 active player pointer 写 `+0x1BB0/+0x1BB4/+0x1BB8/+0x1BBC`，设置 `+0x1C64=0x5858`，之后立即调用 `0x180045AC0`；该 helper 已加入下一轮定点反编译。
- `0x1815B9410` 是大规模初始化/清零管理路径候选，不是 current XY writer；`0x1817D6260` 是 0x280 大小对象构造工厂，也不是 MATCH_PLAYER writer。
- Run 46262462851（commit `81cb4d71625b938b86e718281e4ab9b2db9fc0e0`）正在运行，目标为 `0x180045AC0` immediate consumer。

### 2026-11-29：Run 46262462851 immediate consumer 检查

- Run 46262462851 success；Artifact 15311310242，SHA-256 `789230f374a30665498f8a1aefd073b329699ebe6608e0c7cf0dc55c0cc84f6a`。
- `0x180045AC0` 的 2,293 行反编译显示其主要更新 +0x1Exx/+0x22xx 状态与计数器，调用事件/状态 helper；没有直接读取 `+0x1BB0/+0x1C64/+0x140/+0x144/+0x1AA0`。因此不是已证实的 movement-record consumer。
- `0x18481A6A0` 写 movement-like record，但 Run #36 call-xrefs 显示两个 caller `0x1847C58C0` 和 `0x1847FD470`，归入 Advanced Shot Zone spatial processing，不泛化为通用移动。
- 交叉字段候选：`0x180107910` 读取 +0x140/+0x1BB0，写 +0x1AA0 和状态 0x71；`0x1848BC3F0`、`0x1848E7EF0`、`0x1848EFBC0` 同时读取 current XY / target cache / movement record / state。
- workflow commit `6d6c73695311382ae23bb8d1d5b99754a67511cf`，Run 46263274771 已排队。

- 追加限定：`0x180107910` 的既有 caller/callee xrefs 指向 shot-event payload finalizer、shot-event clock/phase normalizer、movement-history sample updater；将其归入 shot-event 路径而非通用移动执行器。

### 2026-11-29：Run 46263274771 movement output builder

- Run 46263274771 success；Artifact 15310689880，SHA-256 `fb554c1460a27a3baf6c517caaee871d57aa79c2524c337bc484591adafd177b`。
- `0x1848BC3F0`：按 role/phase flags 选择空间候选分支，调用 `0x1800A8F70` 和 `0x1848B2CD0`，返回 caller-owned vector。
- `0x1848E7EF0`：利用 current XY、target cache、related-player movement record 和 state 生成 bool spatial/behavior gate。
- `0x1848EFBC0`：根据 state/space conditions 将选中的 16-byte `+0x1BB0` movement record 复制到 caller-owned `*param_5` output buffer；未发现 current XY writeback。
- `0x180107910` 重分类为 MATCH_PLAYER teardown/unregister。
- 新增 `TraceNativeCallGraph.java`；workflow commit `6c4818cf44baea29a832b4473802ff1d4c647eb0`，Run 46263959158 执行中。

### 2026-11-29：direct-call graph 工具修正

- Run 46263959158 Artifact 15311327622：Ghidra decompilation 成功；ReferenceManager 输出只有表头。根因是 `-noanalysis` 导入，不能把空结果解释为没有 callers。
- 新增 `scripts/engine_analysis/scan_native_direct_callgraph.py`，解析 PE exception directory runtime functions，Capstone 解码 direct `CALL rel32`，导出 callers/callees 与 `0x1848EFBC0` caller seeds。
- workflow commit `7e0c4bc2e986e2fd11fdbf8ba1353cb42953297f`；Run 46265851411 的 field scan、direct-call scan 已成功；Ghidra 定向反编译仍进行中。

### 2026-11-29：Run 46265851411 direct callers

- Run 46265851411 success；Artifact 15312650831，SHA-256 `16c6bfeb7986a3284bf3f49fb85d32c8e0a8c6a9d94c9f69ab972ae63e87fefc`。
- Direct CALL scanner 确认 `0x1848EFBC0` 的 callers 为 `0x18485B2B0`、`0x184862CB0`、`0x18487FE80`；其中最后一个有七处调用。
- `0x18487FE80` 是角色/阶段/空间 gate，按 EFBC0 的 bool 返回走接受/备选分支；后续地址引用扫描确认 `0x184865900` 在两个 callsites 直接调用它。
- `0x18485B2B0` 为状态/动作记录处理，`0x184862CB0` 为时间窗/空间 gate；均未发现 current XY / Transform commit。
- 新增函数地址引用扫描器；Run 46266902145 进行间接 dispatch pointer scan。修复 parent trace workflow 的 Ghidra 目录与 Java setup，Run 46266986981 重试中。

### 2026-11-29：movement output 上游协调层

- Run 46266902145 success；Artifact 15312612542，SHA-256 `bf8cc39cd40a5fd8381f0e83e6986d4a09d0f05bd8e727c2c4a7196dd1f79330`。发现 `0x184865900` 直接调用 `0x18487FE80`、`0x18485B2B0`、`0x1848E7EF0`。
- Parent direct-call Artifact 15312677153，SHA-256 `37e7b212d8b1d43c029fe76866447bb5535cb0ceb1227ae97d12d40969b895e8`：记录 `0x18485B2B0` 的四个额外 parent callers 和 `0x184862CB0` 的 caller `0x18485CA40`。
- RVA_DWORD data slots 不足以证明 function-pointer dispatch。
- Run 46266986981 因重复 mkdir ghidra 失败；workflow 已修复，Run 46267413018 执行中。

### 2026-11-29：Run 46266902145 地址引用复核

- Run 46266902145 success；Artifact 15312612542，SHA-256 `bf8cc39cd40a5fd8381f0e83e6986d4a09d0f05bd8e727c2c4a7196dd1f79330`。
- `0x184865900` direct CALL `0x18487FE80` at `0x184866ACA` / `0x18486CEC4`；direct CALL `0x18485B2B0` at `0x184868BB0` / `0x1848703CF`。
- `0x18485CA40` direct CALL `0x184862CB0` at `0x18485CAB6`。
- `0x184865900` 已有 decomp 显示它读 current XY、写 target cache，并执行 role/phase/spatial orchestration；因此将其升级为 EFBC0 上游关键协调函数。
- 纠正：先前 0x18487FE80 direct caller=0 的说法不成立，因为前次扫描 target list 未包含该函数。
- 地址扫描的 raw RVA DWORD 匹配不作为 pointer-table 证据；没有 absolute QWORD function-pointer slots。

### 2026-11-29：Run 46267413018 outer dispatchers

- Run 46267413018 success；Artifact 15312514063，SHA-256 `ce0322f44fa7105193ffebc2d7417d3fdd0adba8afa6ab8d63b22da4f0cc0f43`。
- `0x184865900` 的 direct callers 是 `0x180148310` 与 `0x184856010`；后者三个 callsites。
- `0x184856010` 按比赛时钟、phase、role 和空间条件调用 per-player orchestrator，检查返回值 2 并更新 active/related player state。
- `0x180148310` 调用 `0x1848EA3A0` 解码状态，再 dispatch 到 `0x184865900` 或 `0x18485CA40`。
- Run 46267762126 已加入两个外层函数作为 target/caller seed，继续上溯。

### 2026-11-29：IP/OOP phase snapshot → behavior dispatcher

- 复用 Run 46267413018 Artifact 15312514063，新增报告 `FM27_27.1.1_PhaseBehaviorDispatcher_Run46267413018_20261129.md`。
- `0x180148310` 根据 team context `+0x718` 选择 IP record `+0x1278` 或 OOP record `+0x1350`；选中记录 bit 0 控制调用 `0x184865900` 或 `0x18485CA40`。直接调用点 `0x18014845C`。
- 这将已知 IP/OOP tactical snapshot 接到 per-player behavior coordinator 的入口，证据 E3；bit 0 和状态字节的 UI 语义尚未确定。
- Run 46267435765 地址引用 Artifact 15312623705 没有 absolute QWORD function-pointer slots，只有原始 RVA DWORD 命中和已知 direct CALL；不据此推断存在间接 dispatch table。
- 已把 `0x180148310` 加入 direct-call scan target/seed。workflow commit `23c36f06dff19e75a911f1a757222d2e3b754c6e`，Run 46267855520 in progress，等待 Artifact。
- 下一步：定位 `0x180148310` 的 immediate caller，追阶段调度上下文；随后闭合行为输出至 live movement/action consumer，并行映射 managed PI/TI serialization。无动态实验、无 FMF 改动、无胜率结论。


### 2026-11-29：0x18485CA40 alternate action-record branch

- 复用 Run 46267413018 Artifact 的已有反编译，无新扫描。
- `0x18485CA40` 复制 0xD0-byte caller action/state record，调用 `0x184862CB0`，按 IP/OOP snapshot bit 0、match clock、action-record code、time/space threshold 和 `+0x1C64` 状态处理。
- 一个窄分支将 action-record code 改为 `0x68`，并复制 current position `+0x140..+0x14C` 到 caller-owned record；这仍不是已证实的 physics/Transform commit。
- code 0x68 与 context `+0x599/+0x58C` 的业务语义待确认。


### 2026-11-29：Run 46267855520 — phase dispatcher caller

- Run 46267855520 success；Artifact 15313125835，ZIP SHA-256 `156b7acf34a277bedc2598b09dea2790d4db4371ccb075b350c7a57ccfc48a35`。
- 两个 direct CALL site 证明 `0x184856010` 调用 `0x180148310`：`0x184859223`、`0x18485A137`。
- `0x184856010` 是更高层 per-player behavior/action coordinator，多处调用 `0x184865900`，并按状态/返回值条件调用 phase dispatcher `0x180148310`；还使用 `+0x154EC` match clock、`+0x1C64` player state、phase snapshots 和 caller-owned output。
- E3：phase dispatcher 接入 per-player behavior/action coordinator；其上游 tick/scheduler caller 尚未定位。
- Workflow commit `1f0a7fb158cb3b94b6accf76f240256d647efb2f` 将 `0x184856010` 加入 direct-call target/seed，下一轮查它的 callers。

### 2026-11-29：Run 46267855520 conditional phase dispatch

- Run 46267855520 success；Artifact 15313125835，SHA-256 `156b7acf34a277bedc2598b09dea2790d4db4371ccb075b350c7a57ccfc48a35`。
- `0x184856010 → 0x180148310` 在两个 sites；`0x184856010 → 0x184865900` 在三个 sites。
- `0x184865900` 返回 2 时，`0x184856010` 更新 related player pointer、状态槽与 match clock，再进入 `0x180148310` dispatcher。
- 状态码 2 语义未确认；不能等同移动成功或 Transform commit。


### 2026-11-29：Run 46268142526 — per-player behavior coordinator 上游

- Run 46268142526 success；Artifact 15313161424，ZIP SHA-256 `b093bcfa3cbb02151b3671ae47fa6b150bc1ef244aa66f0f13bec3c1be024240`。
- `0x184856010` 四个 direct callers：`0x180096E00`、`0x1842D7AC0`、`0x18483A490`、`0x184850710`。
- `0x18483A490` 是 match-level player loop：遍历 match context `+0x14648` 的 player pointer array（count `+0x147F8`），对当前 player 从 `+0x1BB0` 准备 0xD0 record，调用 `0x18483B820`、`0x18483CDD0`，再调用 `0x184856010`；使用 match clock `+0x154EC)、IP/OOP snapshots 和 current XY gates。
- E3：行为协调器处于 match-level per-player update pass；尚未证明该函数就是顶层 tick，也未闭合 record 到 physics/Transform。
- 新报告：`FM27_27.1.1_BehaviorCoordinatorParents_Run46268142526_20261129.md`。
- 已将 `0x18483A490` 加入 direct-call target/seed，workflow commit `015fbeafd2388306b6779297f6779c271c2bc788`，等待下一轮 callers。

### 2026-11-29：Run 46268142526 player batch drivers

- Run 46268142526 success；Artifact 15313161424，SHA-256 `b093bcfa3cbb02151b3671ae47fa6b150bc1ef244aa66f0f13bec3c1be024240`。
- `0x184856010` 的 direct callers：`0x180096E00`、`0x1842D7AC0`、`0x18483A490`、`0x184850710`。
- `0x18483A490` 遍历 match player list，将每名球员 `+0x1BB0) 0xD0 record 复制到 slot buffer，再调用 `0x18483B820`、`0x18483CDD0)、`0x184856010`。
- `0x184850710` 遍历另一 player list，同样读取/复制 `+0x1BB0) record 并调用 `0x184856010`。
- `0x180096E00` 与 `0x1842D7AC0` 也先调用 `0x18483B820)/`0x18483CDD0)，再进入 `0x184856010`。
- 下一步聚焦 +0x1BB0 近端消费者 `0x18483B820)、`0x18483CDD0)、`0x184709800`。

### 2026-11-29：Run 46268559972 player-update branch parents

- Run 46268559972 success；Artifact 15313810477，SHA-256 `a476c54985cee070ab65c4358adf923e3c8fad35283733baca9eb7edebf5335a`。
- `0x18003FEF0 → 0x18483A490` @ `0x18003FFE6`。
- `0x1847DDD40 → 0x184850710` @ `0x1847DDF0C`。
- `0x1842D3910 → 0x1842D7AC0` @ `0x1842D558F`。
- `0x180096270 → 0x180096E00` @ `0x180096520`。
- 四条 player-update branches 汇入 `0x184856010)，仍需区分不同上下文，不做动态路径合并。


### 2026-11-29：Run 46268837005 — movement-record near consumers / phase spatial assignment

- Run success；Artifact 15312848841，Artifact ZIP SHA-256 `546ffeb17730d84b4b0961382c61903da3783c2445567c59d392b3b6dfa99232`。
- Capstone direct-call graph 有 869 条边；`0x18483B820` 与 `0x18483CDD0` 的 direct callers 均包括 `0x180096E00`、`0x1842D7AC0)、`0x18483A490`。说明多个 player-update branch 共用这两个 near helpers。
- `0x18483B820` 读取 player-like `+0x1C64)、`+0x1BB8)、current XY `+0x140/+0x144)，维护 `+0x20D0/+0x20D8) related-object list，并按 phase/time/space 条件分支；没有证明它写 live XY。
- `0x18483CDD0` 根据 team `+0x718) 选择 related player IP `+0x1278) / OOP `+0x1350) snapshot，消费 masks `0x1C/0x10/0x7C/0x60/0x248/0x124/0x6490/0x11248)；使用 `0x1848B68D0` candidate position、related player `+0x1BB0/+0x1BB4)、current XY，部分路径调用 `0x1848B2CD0)，并更新 related context `+0x670) 与 player flags `+0x23E0/+0x23E1)。
- E3：IP/OOP tactical phase state 已被证明进入 spatial relationship/assignment decision；UI 名称、具体语义和到 live movement/physics/Transform commit 未确认。
- `0x184709800` 的 direct callers 非常多，且传入对象子区与上下文不同；暂列 shared sample/position processing helper，不统一认作 movement integrator。
- 新报告：`docs/reverse-engineering/FM27_27.1.1_MovementRecordPhaseSpatialConsumers_Run46268837005_20261129.md`。
- 本轮没有动态比赛实验、没有 FMF 修改/生成，没有胜率结论。

### 2026-11-29：Run 46269159762 — focused parent/consumer follow-up

- workflow commit `b8000bb7566f28f054dd919ac88f5891481e29c2`；Run 46269159762 在本轮结束时 in progress。
- 新 target/caller seeds：`0x18003FEF0`、`0x18483B820`、`0x18483CDD0`、`0x184709800`；Ghidra targets 同步包含三个 helper 与 outer caller。
- 下一轮先检查 run/artifact，不要重跑 Run 46268837005；优先追 `+0x670/+0x23E0/+0x23E1) 的下游消费者及 B68D0/B2CD0 的返回值流向。


### 2026-11-29：Run 46269159762 — match update orchestrator parent

- Run success；Artifact 15313476742，ZIP SHA-256 `9671615aec45a01bdadc5b2ad9d05005e3966e4c03951d39bf48731465b6e035`。
- Capstone direct-call graph 1,252 edges；确认 `0x1847D6F60 → 0x18003FEF0` @ `0x1847D7B49`，并复核 `0x18003FEF0 → 0x18483A490` @ `0x18003FFE6`。
- `0x1847D6F60` 的反编译显示：match clock `+0x154EC)，两队 player collections 遍历，按 player state `+0x23C6/+0x1C64) 和 phase snapshot `+0x1278/+0x1350) 建立 player subsets；在 clock/event-gated branch 调用 `0x18003FEF0)，随后调用 `0x1847DA350) 并将 clock 写入 `+0x154BC)。
- E3：这是 match-level update/scheduler candidate，位于 player-list behavior loop 上游；尚未找到它自己的 caller，不能称为顶层 simulation tick。
- 新报告：`docs/reverse-engineering/FM27_27.1.1_MatchUpdateOrchestrator_Run46269159762_20261129.md`。
- workflow commit `7ee953d7ed370cab947d20fe43cf48e90bcdb41f` 已将 `0x1847D6F60` 加入 direct-call target/seed 与 Ghidra decompile；run pending at last check。


### 2026-11-29：Run 46269675716 — match update upper node and spatial helper trace

- Run success；Artifact 15313242806，ZIP SHA-256 `6958c0152b95e585be234398abf9aa59b0916144a21262531d6f87d0813c9658`。
- 新 direct CALL `0x1847C58C0 → 0x1847D6F60` @ `0x1847C6227`；静态链进一步扩展为 `0x1847C58C0 → 0x1847D6F60 → 0x18003FEF0 → 0x18483A490 → 0x184856010`。
- `0x1847C58C0` decomp 是大型 match context processor，维护/清理 `+0x12EE0..+0x12F20) 附近多个动态数组，处理 match/team/player state 并调用 D6F60。Capstone 扫描未发现 direct caller；可能由 indirect call/vtable/callback 进入，不能据此断言无 caller或顶层 tick。
- 新扫描 spatial helper：`0x184709800 → 0x1848B2CD0` @ `0x1848B4A13`；`0x1848BC3F0 → 0x1848B68D0` @ `0x1848B6AC4`。多个旧 caller 已在 Run 46268837005 反编译中确认，必须逐 caller追对象和输出，不能统一视为 movement commit。
- 新报告：`docs/reverse-engineering/FM27_27.1.1_MatchUpdateParentAndSpatialConsumers_Run46269675716_20261129.md`。
- Run 46270344994 已成功并产出 Artifact 15313513038；C5350→C58C0 direct edge、B2CD0 target-cache writer 结果见本节上方及专项报告。后续由 Run 46273433077 追 C5350 callers 和 live XY WRITE xrefs。


### 2026-11-29：Run 46270344994 — match-state dispatcher 与 target cache

- Run success；Artifact 15313513038；ZIP SHA-256 `3fed8abbe47249d50efcf563e7b60d4a93d42851c84d73c2d8737369084d2807`。
- 新 direct CALL：`0x1847C5350 → 0x1847C58C0` @ `0x1847C5450`；由此扩展静态链为 `C5350 → C58C0 → D6F60 → 03FEF0 → 83A490 → 856010`（完整地址见专项报告）。
- C5350 根据 match state/mode、clock 和 state bytes 选择 handler；mode/state 1 调用 C58C0，随后更新 state 并遍历 callback/interface collection。E3：match-state dispatcher/scheduler candidate；caller/Tick 未确认。
- B2CD0 的缓存命中分支可直接返回 MATCH_PLAYER `+0x1AA0..+0x1AAF`；刷新分支调用 B68D0 并写入该 cache，应用约束/平滑，设置 `+0x23E1`。B68D0 读取 `+0x140/+0x144` 作为空间输入并写 caller output buffer；未证明 live XY 写回。
- 报告：`FM27_27.1.1_MatchStateDispatcherAndTargetCache_Run46270344994_20261129.md`。
- Run 46273433077（commit `0c9095c24cd795d6ea275ae48bb6aeebdb826574`）正在扫描 C5350 callers 与 live XY/target-cache/movement-record field xrefs；重点是明确 WRITE sites。


### 2026-11-29：Run 46273433077 — C5350 多入口与 current-XY offset 误报排除

- Run success；Artifact 15315137109；ZIP SHA-256 `2284aa0739dd14f95bf7e5fa533ce6b5180ef5ecdcbb5c0c4ec82d2b3ff49929`。
- `0x1847C5350` 有 16 个 incoming direct CALL sites，9 个 caller functions：`180C5CFF0`、`180E0A3B0`、`180E0B300`、`1828C1020`、`1828CBE50`、`1828CD300`、`1832240A0`、`183B2B020`、`184C28970`（完整 VA 见专项报告）。
- `180E0A3B0/180E0B300` 显示 runtime match controller/update path；`183B2B020` 是 match clock/state machine coordinator；`1832240A0` 与 `184C28970` 处理 match phase/event progression。它们是多种驱动入口，不是已证明同一个 top-level Tick。
- 原始 field-offset scan 对 +140 产生 11681 references / 2063 writes / 1098 functions；其中 stack 临时量和无关结构大量混入。first-80 seed 仅按地址排序，方法废弃，不再使用。
- 狭窄候选写入函数：`1842D1EE0`（16-byte vector @ +140）、`1847CC0C0`（vector @ +140）、`1847CD7D0`（vector @ +140）、`184BF1290`（scalar @ +140）、`184559D70`（dword @ +144）；对象身份未确认。
- 报告：`FM27_27.1.1_MatchStateDriverCallers_Run46273433077_20261129.md`。
- Run 46274355467 已触发；删除宽泛 offset scan，定向追九个 driver caller 与上述五个 candidate writers/callers。


### 2026-11-29：Run 46274355467 — match-player position sample writeback

- Run success；Artifact 15315851370；ZIP SHA-256 `d6287144b1de81f7fd96c73821b8c09200dab49db51a7e054b47c557f00015f0`。
- `0x1847CD7D0` 遍历 match context `+0x14ED8/+0x14EE0` player array，读取 match clock `+0x154EC)，从 player `+0x180` 四槽环形 sample 或 `+0x170` 扩展 sample buffer 选取时间对应样本，写回 player `+0x140/+0x144/+0x148/+0x14C`，并更新 `+0x220/+0x228/+0x22A`。
- C58C0 在 `0x1847C59F1` 调用 D3650，随后在 `0x1847C59F7` 调用 CD7D0；CD7D0 还被 `0x1842D3910`、`0x180053380`、`0x18007EB10`、`0x1800945C0` 调用。
- E3：确认 player object 内的 time-indexed position sample → current coordinate fields 写回；尚未证明 Unity Transform/physics/render commit。
- CD7D0 更新 sample 时调用 `0x184709800`，player loop 后调用多次 `0x1847CE1B0`。新报告：`FM27_27.1.1_MatchPlayerPositionWriteback_Run46274355467_20261129.md`。
- 下一步只追 D3650/CE1B0 及不同 CD7D0 callers，不做新的全模块 offset scan。


### 2026-11-29：Run 46274820793 — driver parent tree / phase-bit sample gate

- Run success；Artifact 15315509048；ZIP SHA-256 `5b8a9866797ca63a262c945f4613efea0ce2575687bbdb4383a7832e9fec9ce9`。
- C5350 driver parents：`180C4A620/180EC4410→180C5CFF0`；`180E5C4C0→1828C1020`；`180C5D6A0→1828CBE50→1828CD300`；`18324F0C0→1832240A0`；`180885130/183B31190→183B2B020`；`1805D6F30/18324ECB0→184C28970`。
- `180E0A3B0/180E0B300` 当前 bounded graph 无 direct callers，保持 unknown entry status。
- `0x184709800` 的既有 decomp 显示：按 team `+0x718` 选 IP/OOP record `+0x1278/+0x1350`，读取 bit0，决定调用 `0x1847B9BE0` 时传入 player context `+0x200` 或 alternate vector；在另一路径 bit0 与 related-player geometry 参与 sample/assignment metadata 更新。bit0 UI 语义未知。
- 报告：`FM27_27.1.1_MatchDriverParentsAndPhaseSampleGate_Run46274820793_20261129.md`。
- 下一步只追 D3650/CE1B0/B9BE0 三个函数，连接 sample preparation、phase-gated helper 与 player position history；不再做全模块 offset scan。


### 2026-11-29：Run 46275545632 — sample-track updater / match-clock context

- Run success；Artifact 15314929981；ZIP SHA-256 093c4d5fd0b88844c7c4d570a08e013249b9bd5abc3774b819a301db78b3ebad。
- 新报告：FM27_27.1.1_SampleTrackUpdaterAndClockContext_Run46275545632_20261129.md。
- C58C0 先在 0x1847C59EC 调 D3650，再在 0x1847C59F7 调 CD7D0。D3650 是 match-clock 驱动的 match-level state/context updater，不是坐标样本生产者。
- CE1B0 的首参是 sample-track-like object；其 +0x100 inline ring、+0xF0 extended buffer、+0xC0..+0xCC current sample fields 属于 track object。不能与 MATCH_PLAYER 的 +0x180/+0x170 sample buffers 混淆。
- CD7D0 对 MATCH_PLAYER 的位置样本写回仍为 E3：从 player +0x180/+0x170 取样，写 +0x140..+0x14C；缺失样本时调用 0x184709800。之后 CD7D0 另更新多个 team/match track objects。
- B9BE0 在 Ghidra 仍未识别为函数体，但 direct-call graph 记录 156 callers；新增 forced-create/decompile helper 与窄 workflow，目标 0x184709800/0x1847B9BE0。等待 Actions 核验。
- 下一步只追 phase-gated sample producer；不重复 D3650/CD7D0/CE1B0 主体，不做全模块 offset sweep。


### 2026-11-29：Run 46277321661 — phase-gated sample synthesis

- Run success；Artifact 15317081127；ZIP SHA-256 ccda6a399d4b6ed75bcc1d1ff0d2e59de126b0fc36981597b701121099bba060。
- 报告：FM27_27.1.1_PhaseGatedSampleSynthesis_Run46277321661_20261129.md。
- 强制创建成功识别 0x1847B9BE0（196 bytes）：输入两点 XY，按轴缩放/归一化后查 0x1858B6748 二维表返回 16-bit direction code；外围角度域 0x168=360。
- 0x184709800 是 phase-aware sample synthesizer。CD7D0 路径首参为 MATCH_PLAYER+0x80；向 param1+0xF0（MATCH_PLAYER base +0x170）扩展 buffer 写入 0x20-byte records，包含四个 32-bit 分量、float、16-bit metadata 和 packed flags。
- IP/OOP snapshot bit0 经 team +0x718 选相应 +0x1278/+0x1350 phase record，选择方向参考向量；B9BE0 结果写入 sample record +0x16。E3：phase bit0→direction vector choice→direction metadata→time-indexed sample。
- 不把 B9BE0 定义为 movement integrator；不为 bit0 猜测 UI 指令名。下一步追 auxiliary vector +0x200 与 alternate vector 的 writers/initializers，并映射 managed option；然后找 runtime consumer 与做动态单变量测试。


### 2026-11-29：active follow-up — phase direction vector source

- Workflow .github/workflows/fm27-phase-direction-vector-source.yml，commit 5789053a8530b3d78457407e1fdce999df781c7a；Run 46278083279 in progress。
- 定向扫描字段 +0x200/+0x280/+0x1A0、+0x1278/+0x1350/+0x718；筛选 +0x200/+0x280 writer，phase context refs 优先，最多 32 个 writer seeds；并纳入 0x184709800/0x1847B9BE0 有限 direct callers。
- 目标：查清 phase bit0 选中的辅助向量与 alternate vector 的写入/初始化来源。待 Artifact 后判断，不提前声称结果。


### 2026-11-29：Run 46278793177 — corrected-VA vector candidate decompilation and object correction

- Run success；Artifact 15317725291；SHA-256 `7d7c966abfbeacf710098f7d1cf268e103f7103a6beadaf8b8145247d25613e5`；workflow https://github.com/eslaulau/FM27-Exporter/actions/runs/46278793177。
- 29 个 corrected VAs 中 27 个成功反编译；0x18297EB80 指令重叠失败，0x18299E640 timeout。
- 新报告：FM27_27.1.1_PhaseDirectionVectorWriterCandidateAudit_Run46278793177_20261129.md。
- 纠正 0x184709800 的对象归属：param_1=MATCH_PLAYER+0x80 sample subobject；param_1+0xE0=context pointer；param_1+0xE8=associated player/context object。lVar18 = *(context+0x153F8) 是嵌套 context object；两个方向参考向量分别位于 nested object +0x1A0 和 +0x200。旧“player subobject +0x200 auxiliary vector”描述错误，已由新报告取代。
- phase snapshot bit0（IP/OOP record 由 team +0x718 选择）与 context +0x15560/related-player condition 共同选择 nested +0x1A0 或 +0x200；随后调用 0x1847B9BE0，方向 code 写入 sample record +0x16。E3 static path；UI PI/TI mapping 未知。
- 0x1847AD440 消费 nested +0x1A0 vector array（slot stride 0x60）用于空间候选 gate；0x18481A6A0 与 0x18003FEF0 等为相关 consumers。没有确认 nested vector writer。
- 候选误报排除：0x1817D6260 的 +0x200 是 allocator 新对象字段初始化；0x18018C970 的 +0x200 是重复布局中的 byte state field；两者均非目标向量 writer。
- 新 object-anchored workflow `.github/workflows/fm27-context-direction-vector-writer-trace.yml` 已提交；active Run 46280162500。它扫描 context +0x153F8 与 nested +0x1A0/+0x200/+0x278/+0x27C，并对同函数 pointer/vector writer 候选追 direct callers。
- 下一步只分析 Run 46280162500 的 pointer/vector writer candidates；不重复上一轮 offset sweep 或 709800/B9BE0 主体。无 UI 指令映射、无 Unity final commit、无动态实验/胜率结论、无 FMF 修改。


### 2026-11-29：Runs 46280162500 / 46280772925 — nested context object lifecycle

- Combined report：FM27_27.1.1_NestedContextSpatialReferenceLifecycle_Run46280162500_46280772925_20261129.md。
- Run 46280162500 / Artifact 15317389095 / SHA-256 `e86401a4eac4ce095982723cc15ac8d12a28028c56e7d9d47f98177976c7cb1f`；Run 46280772925 / Artifact 15317647388 / SHA-256 `c4dde05a13bae36b6e4a416e73e101ea61509e8a46d9c2384106b23f62859f8c`。
- 0x184C045E0 分配 0x3B0 nested object，调用 0x184C04C20(new_object, context)，再写入 context+0x153F8；0x184BFECC0 对应释放。
- 0x184C04C20 thunk target 0x1977A07B0 调用 0x184C04DA0(new_object+0x1A0) 初始化 nested spatial subobject；0x184C038C0 thunk target 0x197798300 调用 0x184C039C0(nested+0x1A0) 处理 versioned stream/serialization。
- 0x184C03540 在 +0x153F8 null 时构造对象，并调用 0x184C038C0；生命周期已静态闭合。
- +0x1A0/+0x200 是 0x60 stride spatial reference records 的相邻记录的强候选解释：0x1847AD440 以 +0x1A0 + slot*0x60 索引；0x1847BAC10 选择 +0x1A0/+0x200 并计算 XY delta/heading。具体记录数量/字段等 helper 完成。
- 当前 active Run 46281074280，workflow `.github/workflows/fm27-context-spatial-record-array-init.yml`，仅 decompile 0x184C04DA0、0x184C04D60、0x184C039C0 和有限 consumers。
- 下一步只追空间记录初始化/序列化，不重扫 709800/B9BE0 或 broad offsets。无 PI/TI mapping、无 Unity final commit、无动态实验/胜率、无 FMF 修改。


### 2026-11-29：Run 46281074280 — two fixed spatial reference records confirmed

- Report：FM27_27.1.1_SpatialReferenceRecordArrayLayout_Run46281074280_20261129.md。
- Artifact 15317727659；SHA-256 `31d6b8a055ef0dc53627b01d305906345259c05e117ca996ff87536b5440f6cd`。
- 0x184C04DA0(param_1=nested+0x1A0) zeroes 0xD0 bytes, then sets relative +0xD0/+0xD8/+0xE0. This covers two 0x60-byte records at nested +0x1A0 and +0x200 plus 0x10 extra bytes; record0 and record1 are fixed adjacent slots.
- Nested +0x270/+0x278 contain bounds-like constants read by consumers; +0x280 initialized to two -1.0f sentinels. Do not assign UI labels yet.
- 0x184C039C0 processes nested+0x1A0 through stream vtable +0x28 and calls 0x180182AB0(stream,nested+0x260) plus 0x180182B50(nested+0x1A0,stream). Exact stream helpers are next.
- Active Run 46281472696: `.github/workflows/fm27-spatial-reference-record-source-decompile.yml`; finite decompilation of stream and match setup helpers.
- Next: trace nonzero record values into serialization or match setup, then test whether any source is formation/role/PI/TI. No UI mapping, no dynamic match experiment, no win-rate claim, no FMF changes.


### 2026-11-29：Run 46281472696 — spatial record serialization fields

- Report：FM27_27.1.1_SpatialReferenceRecordStreamLayout_Run46281472696_20261129.md。
- Artifact 15318486534；SHA-256 `94ab4604553827246be1faa61a840596d48133521c473ea538e1cf0860e92423`。
- 0x180182B50 处理 record0（nested+0x1A0）的 18 个 dwords：6 组，每组 3 个 32-bit 分量，组步长 0x10；0x184C039C0 以同样模式处理 record1（nested+0x200）。两条记录各 0x60 bytes。
- 0x180182AB0 处理 nested+0x260 的另一个 3-component field；+0x270..+0x284 是 bounds/state fields。
- 不将六组字段直接解释成六名球员/六个阵型位置；record0/record1 的 side/phase 意义未知。
- 当前 active Run 46281869342：`.github/workflows/fm27-spatial-record-lifecycle-callgraph.yml`，只追 ctor/serializer/setup/stream helpers direct callers，定位 concrete stream source 和记录值来源。
- 无用户战术输入映射、无 PI/TI/role mapping、无动态实验/胜率结论、无 FMF 修改。


### 2026-11-29：Run 46281869342 — record lifecycle direct caller graph

- Report：FM27_27.1.1_SpatialRecordLifecycleCallerGraph_Run46281869342_20261129.md。
- Artifact 15318263951；SHA-256 `2b843853dac91f87747e1119d7c3f1c3ba61723f68583f37b638ceaaca4acf94`。
- 0x184C04DA0 的唯一 direct caller 是 0x1977A07B0 constructor target；0x184C039C0 的唯一 direct caller 是 0x197798300 stream target。0x184C03540 调用 0x184C038C0，后者再调用 0x184C039C0。
- 0x180182AB0 / 0x180182B50 仅由 0x184C039C0 调用；当前没有发现独立的 direct native tactical setter。
- 0x184C03540 有 13 个直接调用者：0x1807E67C0、0x180C5CFF0、0x180C67B80、0x180E09020、0x180E0B620、0x180E0DFC0、0x1822B7830、0x1822BA360、0x1828188C0、0x1828C2280、0x1828C4D80、0x1828CCDF0、0x1918F2DE0。
- 当前 active Run 46282202987：反编译这些 callers 和构造对象 callers，定位 param_2 stream object / vtable+0x28 的 concrete implementation。
- 不重复 field offset scan；无 PI/TI mapping、无动态实验/胜率结论、无 FMF 修改。


### 2026-11-29：Run 46282202987 — stream caller decompilation

- Report：FM27_27.1.1_SpatialRecordStreamCallerAudit_Run46282202987_20261129.md。
- Artifact 15318781552；SHA-256 `0216d0f34180cf696a48e377c37ee32032240ce6f4071031a689ba00530d0615`；19/19 requested functions decompiled.
- 0x1807E67C0 constructs a stream wrapper via 0x1800C62B0 / 0x180F3F7E0 / 0x181497AD0 / 0x181497AF0, checks 0x2E706B6D (little-endian `mkp.`), then passes stream object to 0x184C03540.
- 12 additional direct callers pass stream wrappers to the same context serialization/loading path; 0x180C5CFF0 retained separately as test/setup-oriented.
- Stream virtual slot +0x28 implementation and underlying buffer/data owner still unknown.
- Active Run 46282546960: decompile stream factories/wrappers; no offset scan. No tactic UI mapping, no dynamic win-rate experiment, no FMF change.


### 2026-11-29：Run 46282546960 — stream wrapper and vtable

- Report：FM27_27.1.1_SpatialRecordStreamWrapper_Run46282546960_20261129.md。
- Artifact 15318582966；SHA-256 `a568cd04dc73c797ef06e35490668bcf7920831ae090cbfc8dd1247a406ea277`。
- 0x180F3F7E0 thunk target 0x189EB8930 creates wrapper with vtable 0x184C3FDC8 and stores underlying stream pointer at wrapper +0x18.
- 0x181497AF0 calls vtable slot +0x28 for 1/2/4-byte header reads; 0x184C039C0 uses same slot for spatial record field transfer. Concrete target unresolved.
- Active Run 46282925711: Ghidra vtable dump/decompile for 0x184C3FDC8 slots +0x10 through +0x40; prioritize +0x28. No offset scan.
- No tactic UI mapping, no dynamic experiment/win-rate result, no FMF modification.


### 2026-11-29：Run 46282925711 — stream wrapper vtable resolved

- Report：FM27_27.1.1_StreamWrapperVtable_Run46282925711_20261129.md。
- Artifact 15318941803；SHA-256 `6c521005dd77f113348f07b18f8b5397007c715c13f78cb99a0ba6ab82670130`。
- vtable 0x184C3FDC8: +0x10→0x1801EE3E0 cursor getter; +0x18→0x180F3F8A0 seek; +0x20→0x1801EE3F0 zero; +0x28→0x180F3F830 bounded memory read.
- 0x180F3F830 obtains underlying length via underlying vtable +0x10, buffer base via +0x08, copies bytes at cursor and advances wrapper+0x20.
- 0x1807E67C0 underlying object vtable 0x184CA69A8; object+0x10 receives descriptor+0x20 buffer pointer; object+0x18 receives descriptor[6] length.
- Active Run 46283253829: underlying vtable getter decompile and direct callers of 0x1807E67C0; trace descriptor owner. No offset scan.
- No tactic input mapping, no dynamic match experiment/win-rate result, no FMF modification.


### 2026-11-29：Run 46283253829 — underlying memory buffer descriptor

- Report：FM27_27.1.1_SpatialRecordBufferSourceTrace_Run46283253829_20261129.md。
- Artifact 15319605011；SHA-256 `4a665ff0abe07855526fb7f5ecc2446eb2196a98a40c442ced36456800e5395a`。
- underlying vtable 0x184CA69A8：slot +0x08→0x1807E7E30 returns object+0x10 buffer base; slot +0x10→0x1807E7E40 returns object+0x18 length; slot +0x18→0x1800E85E0 no-op.
- 0x1807E67C0 stores descriptor param_3+0x20 and param_3[6] into these fields. Direct incoming callgraph empty; likely indirect registration/callback. Park this generic stream path pending later xref.
- Re-prioritized tactical state: active Run 46283638508 decompiles existing scan's +0x1278/+0x1350 writers: 0x18006BB00, 0x18006FFF0, 0x180072B20, 0x182AF75C0, 0x1833E5060 and consumers/callers. No offset scan.
- No UI PI/TI mapping, no dynamic experiment/win-rate result, no FMF modification.


### 2026-11-29：Runs 46283253829 / 46283980630 — descriptor and stream path

- Report：FM27_27.1.1_SpatialRecordBufferDescriptorPath_Run46283253829_46283980630_20261129.md。
- Run 46283253829 Artifact 15319605011 SHA-256 4a665ff0abe07855526fb7f5ecc2446eb2196a98a40c442ced36456800e5395a；Run 46283980630 Artifact 15318789736 SHA-256 3e9f167c65496dded62b3a70afeb9f09b993aaf31e09b44062522fe8eaf386c0。
- 纠正 direct-callgraph：OUT_CALL 是所选函数发出的调用，IN_CALL 才是 callers。Run 46283253829 对 0x1807E67C0 只有 OUT_CALL、没有 IN_CALL；movement-output-caller-seeds 为空。此前把 19 个 OUT_CALL 当作 loader callers 的解释错误，已在报告中明确废止。
- 0x1807E67C0 param_3+0x10/+0x18 是 buffer pointer/length；descriptor object vtable 0x184CA69A8 的 +0x08/+0x10 getters 返回这两个字段。0x180F3F7E0 创建 wrapper vtable 0x184C3FDC8，slot +0x28 → 0x180F3F830 bounded read。
- 0x1807E67C0 检查 mkp. magic 后调用 0x184C03540(match-context object, stream,...). 0x1807E6610 是 downstream cache path，不是原始 descriptor producer。
- 当前 active Run 46284143210：Ghidra xrefs；Run 46283638508：IP/OOP phase snapshot writers。下一步追 descriptor 创建者和 record nonzero value source。
- 未证明 tactic UI source、PI/TI mapping、dynamic outcome effect；不生成 FMF。


### 2026-11-29：Run 46283638508 — team IP/OOP slot records feed MATCH_PLAYER phase snapshots

- Report：FM27_27.1.1_IPOOPTeamSlotToMatchPlayerSnapshot_Run46283638508_20261129.md。
- Artifact 15319063619；SHA-256 \`b15797188c83dfe4bc704c890637cd861af7b364d9fbbd74054a2414b4f8dff5\`。
- IP team table +0x1938, stride 0x48: dword +0x00 → player +0x1278/+0x12C0; qword +0x40 → player +0x12B8/+0x1300。
- OOP team table +0x1C58, stride 0x48; remap +0x1FBC: dword +0x00 → player +0x1350/+0x1398; qword +0x40 → player +0x1390/+0x13D8。
- 0x18006BB00 IP writer; 0x18006FFF0 OOP writer; 0x184C26A00 paired refresh; 0x180072B20 per-player refresh.
- 这建立了 team slot record → phase-specific MATCH_PLAYER snapshot 的 E3 static bridge；role/duty/PI/TI 语义和上游 UI writer 未确认。
- Expanded workflow active runs 46284925285/46284918853，新增 writer/refresh/helper seeds 和 team/player field scan。
- 无 runtime intervention、无单变量实验/胜率结论、无 FMF 修改。


### 2026-11-29：Run 46284925285 — team slot qword connects to role/duty carriers

- Report：FM27_27.1.1_TeamSlotRoleDutyBitfieldBridge_Run46284925285_20261129.md。
- Artifact 15319663376；SHA-256 \`9689bf7188a926b9429d9906faaca853e0b3d8da0cd98bf30ace2b839cffadda\`。
- IP +0x1978 lane copies to MATCH_PLAYER +0x12B8/+0x1300; OOP +0x1C98 lane copies to +0x1390/+0x13D8. The same destinations are used by known role/duty writer 0x180103A10, which masks/converts them to +0x22D8/+0x22DC/+0x22E0/+0x22E4. Converter/enum mappings were already documented in Run34 and compact ID TSV; this is the new source bridge.
- +0x00 dword remains separate phase snapshot bitfield consumed by 0x184709800.
- 0x182B57BA0 decomp shows a separate 0x48-stride instruction collection with two-byte option pairs, static lookup tables and per-player application helpers; semantic mapping pending.
- Active Run 46285846965 traces source-table writer candidates and direct callers; no repeated broad scan.
- No PI/TI UI pair mapping, no dynamic outcome experiment, no win-rate claim, no FMF modification.


### 2026-11-30：Run 46286369330 — 11-slot tactical table mutation contract

- Report：FM27_27.1.1_TeamTacticalSlotMutationAndConsumption_Run46286369330_20261130.md。
- Artifact 15319923280；SHA-256 `81c0e32de198b250002f3132839d8933ee4e4b01f9d807a18262102a611e950a`。
- IP/OOP tables：team+0x1938 / team+0x1C58；11 records；stride 0x48；record +0x00 selector/key dword；+0x40 option carrier qword。
- 0x184848060 IP / 0x1848484F0 OOP slot mutators compare selector IDs and copy pair-list qword into record+0x40 (pair stride 0x10); otherwise apply slot/category fallback rules. Allowed masks differ by phase.
- 0x18484D320 consumes IP table; 0x184969440 consumes OOP table and maps each player by MATCH_PLAYER+0x23F1. 0x180069A30 orchestrates reset/normalize/consume sequence.
- 0x1800773F0 / 0x18007DBA0 normalize/propagate duty-related bitfields across 11 records.
- 0x40 carrier is already connected by Run 46284925285 to MATCH_PLAYER phase snapshots and 0x180103A10 compact role/duty IDs. Still not all caller arguments/UI enum labels closed.
- Active Run 46287380710: decompile direct callers 0x1800982C0, 0x181BCA6D0, 0x1828AB4C0, 0x1834690B0, 0x18012D9C0, 0x181BCE1A0, 0x1828AB8B0 and exact pair-list source. Secondary Run 46285304580 continues loader indirect xrefs.
- No runtime intervention, win-rate evidence or FMF changes.


### 2026-11-30：Run 46287380710 — selector conversion and option candidate scoring

- Report：FM27_27.1.1_RoleSelectorConversionAndPerSlotOptionScoring_Run46287380710_20261130.md。
- Artifact 15320627192；SHA-256 `3e0478d31450b1cc8656ea9a54799cb219be2863546c068f93bef18954d2c570`。
- 0x181BCA6D0 IP / 0x181BCE1A0 OOP 接收 11 个 signed bytes，范围 -15..+11，查 0x184F1A9FC + (value+15)*4 得 selector dword，写入 IP base +0x118 + slot*0x48 / OOP base +0x438 + slot*0x48。
- IP 调 0x1800982C0 per slot；OOP 调 0x18012D9C0 per slot。两个 helper 根据 selector 过滤可用 option bits，规范化 +0x40 carrier。
- 0x1828AB4C0 按 slot 找候选 player/role object，virtual +0x678 获取评分 context，对允许 bit 调 0x181C50090，取最高分并写入 slot +0x40。
- 当前 active Run 46287888083：提取 27-entry lookup table 并追两个 11-byte converter 的 direct callers/输入 producer。
- 不猜 UI label；无动态实验/胜率结论，无 FMF 修改。


### 2026-11-30：Run 46287888083 — selector lookup and paired IP/OOP source

- Report：FM27_27.1.1_RoleSelectorLookupAndPairedInputProvenance_Run46287888083_20261130.md。
- Artifact 15320661757；SHA-256 `fd338450e54e7f94e250d9f5de7c9a846ce4166e63c19b30fefb2e283affbf5c`。
- Extracted 27 dwords at VA 0x184F1A9FC; signed input domain -15..+11, lookup index value+15. Exact mapping is in report; values are selector bitfields, not UI labels.
- 0x180645370 迭代 0x30-stride records; IP input bytes at record+0x10, OOP at +0x1B; calls 0x181BCA6D0 and 0x181BCE1A0 respectively on same local manager object.
- 0x1802B1B00 uses a type/key-gated structured decode path, 0x1821493B0 populates 11-byte data, then IP converter consumes it. Treat as parser candidate; outer file identity pending.
- 0x1828B51C0 calls 0x1828AB4C0 / 0x1828AB8B0 under flags; active Run 46288363318 decompiles 0x181C50090 scoring and parser helper.
- No UI labels, dynamic experiment, win-rate claim or FMF change.


### 2026-11-30：Run 46288363318 — separate IP/OOP role-option scoring

- Report：FM27_27.1.1_IPOOPRoleOptionScoringAlgorithms_Run46288363318_20261130.md。
- Artifact 15321062849；SHA-256 `7117f5a6d8729b9779f0090ad3cd8d60338c8c11f11f45b042a6d3ed4db38feb`。
- 0x1828B51C0 分别触发 IP 0x1828AB4C0 与 OOP 0x1828AB8B0。
- IP 0x1828AB4C0 根据 selector 构建允许位集合，枚举 58 个候选 bit，调用 0x181C50090 打分并选择最高值写入 +0x40。
- 0x181C50090 综合 selector-dependent rating lookup、可选 0x181003950 suitability、player metadata/trait flags 和条件修正。
- OOP 0x1828AB8B0 不调用 0x181C50090；按 11-slot player mapping，使用 0x181003950(mode 2)比较 suitability、解决 slot conflict，再构造 OOP carrier qwords。
- Active Run 46288907410：分解 0x181003950 / 0x181C67680 / 0x181758940 / 0x181758FE0 / 0x1818602F0，并核对 compact enum bridge。
- 无 UI labels/PI/TI bit mapping、无动态实验/胜率结论、无 FMF 修改。


### 2026-11-30：Run 46288907410 — role suitability scoring components

- Report：FM27_27.1.1_RoleSuitabilityScoreComponents_Run46288907410_20261130.md。
- Artifact 15321630500；SHA-256 `8f2dbfaaee3b6e8f844cd35e35f88a20e8627d8f201f69ae33d48b8dac4b4df8`。
- 0x181758940 将 selector mask 中置位的 bits 映射到属性索引 0..14，并取最大属性值对应索引；0x181758FE0 读取该属性值并对部分索引应用关联属性阈值修正。
- 0x181C50090 是 IP 候选评分主路径，使用 selector 属性、0x181003950 suitability、虚函数属性 IDs 0x42/0x3B/0x41/0x3E/0x3F、selector mask group 与 context rank/modifiers，输出 1..200。
- 0x181C67680 是独立 suitability comparator；0x1818602F0 优先读取 param+0xA8 显式 byte-key/rank 表，否则按 context 做 fallback。原始 ID 未映射，不得标注为 UI 指令。
- IP 0x1828AB4C0 使用 0x181C50090；OOP 0x1828AB8B0 使用不同 suitability/ranking path。两条链保持分开。
- 下一步：属性 context 的构造/填充来源、15 属性顺序、虚函数属性 ID 和 mask bits enum mapping、0x1818602F0 lookup population，以及 option bit 的 behavior consumers。
- 无动态单变量比赛实验/胜率结论，无 Unity final commit 证明，无 FMF 修改。


### 2026-11-30：Run 46288907410 — selector-to-profile rating mapping

- Report：FM27_27.1.1_RoleSuitabilityRatingProfileAndScoreComponents_Run46288907410_20261130.md。
- Artifact 15321630500；SHA-256 `8f2dbfaaee3b6e8f844cd35e35f88a20e8627d8f201f69ae33d48b8dac4b4df8`。
- 0x181758940 maps selector bits to 15-entry profile indices and selects the maximum rating; 0x181758FE0 reads byte ratings at profile +0x08..+0x16, with special threshold/neighbor handling.
- 0x181C50090 IP score obtains profile through virtual +0x340, selects index, reads rating, then adds 0x181003950 suitability and player/context modifiers.
- 0x181003950 shared IP/OOP suitability evaluator, mode2 virtual +0x40 candidate rating, age/state/context modifiers, return clamp 1..200.
- 0x181C67680 alternate IP scoring mode; 0x1818602F0 metadata key/value fallback resolver.
- Active Run 46289445355: trace profile producer and direct callers to identify 15 profile byte sources/names.
- Do not decode selector +0x00 using role/duty TSV for +0x40. No UI labels/dynamic experiment/win-rate/FM F changes.


### 2026-11-30：PI/TI option applier targeted run launched

- Prior static evidence in Run 46284925285: 0x182B57BA0 processes 0x48-byte instruction records and 2-byte instruction/option pairs; static table lookups at 0x185055108 and 0x1850554F8; per-player helpers 0x1828BED60 / 0x1828BDF20 / 0x1828BEA20 / 0x1828BD9C0.
- New Run 46289739916: extracts both static lookup tables (33×0x18 and 17×0x18) and decompiles applier, helpers, manager, and behavior-gate candidates.
- Parallel Run 46289445355 continues suitability-profile producer trace.
- No UI PI/TI names assigned yet; await table values and exact writes.


### 2026-11-30：Run 46289739916 — UI PI/TI lookup 与 native applier crosswalk 已闭合

- Workflow success；Artifact 15321661839；SHA-256 `fe5649ae7e516865d5841d4467e56c02abe96ed7ff0d564442721fcdd3fa8907`。
- 新报告：`FM27_27.1.1_NativeInstructionOptionTablesAndApplier_Run46289739916_20261130.md`。
- 从 DLL 提取 team table VA `0x185055108`（33×0x18）和 player table VA `0x1850554F8`（17×0x18）。逐项对照 fm-ta catalog：29/29 populated team groups 的 native_bit arrays 完全一致；17/17 player groups 的 option-ID arrays 完全一致。Team table index 直接对应 catalog team instruction ID；player table index 对应 PI category ID。
- `0x182B57BA0`：处理 0x48-stride instruction records，+0x08=0 是 team records，+0x08=1 是 per-player records。Team pair-list at +0x28，按 33-entry native_bit table 选择并更新 +0xE0 bitset。Per-player player index at +0x01，pair-list at +0x10，pair byte0=option ID、byte1=PI category index。
- PI category 11..14（逼抢、盯人、铲抢、指定盯防）分流到 OOP `param_1+0x438`；其余 PI 类别分流到 IP `param_1+0x118`。IP helper pair `0x1828BEA20/0x1828BD9C0`；OOP helper pair `0x1828BED60/0x1828BDF20`。
- 9 direct callers: `0x1803F6FC0`, `0x182703550`, `0x18270BA80`, `0x18270BBD0`, `0x18270BD10`, `0x182BBECD0`, `0x182BBF7A0`, `0x1842F4B00`, `0x1842F4F90`。尚未反编译 caller，不确认 source/manager object identity。
- 不将 param_1+0x118/+0x438 与 team +0x1938/+0x1C58 仅凭偏移/布局相似而合并。team +0xE0 source/destination semantics 仍需 caller/consumer 验证。
- Run 46289445355 的 profile producer trace 同轮成功，Artifact 15321028466；已另有报告。+0x340 vtable implementation / 15-byte producer 仍未知。
- 无动态 match intervention、无胜率结果、无 FMF 修改/生成。


### 2026-11-30：Run 46290018548 — suitability profile caller ownership

- Workflow success；Artifact 15321881399；SHA-256 `7a93cf1baf494bcf6eec8858d9a0c24921e6898e05aba98fd45d04d8c3228208`。
- 报告：`FM27_27.1.1_SuitabilityProfileCallerOwnership_Run46290018548_20261130.md`。
- 六个 `0x1816A6BF0` direct callers 全部完成定向反编译：`0x1825CC020` @ `0x1825CCD18`；`0x1825FF270` @ `0x1825FF4CA`；`0x182F56BA0` @ `0x182F5737B`；`0x182F57DB0` @ `0x182F58113`；`0x182F5AE90` @ `0x182F5B20D`；`0x183147780` @ `0x183147A69`。
- 结果：确认六者为 profile-dependent scoring consumers/caller contexts；没有解析 virtual +0x340 的 concrete implementation、15-byte profile constructor/writer 或 virtual +0x40 candidate-rating implementation。该 run 不产生新的 UI/role semantics。
- 新增下一轮 PI/TI caller trace：更新 `.github/workflows/fm27-instruction-option-tables.yml`，加入 0x182B57BA0 九个 callers、0x181AA0AE0/0x181AA0C00 共享 helper callers、0x18484D320/0x184969440/0x180069A30/0x180103A10 下游 seeds。Commit `e0f74111c2c7605787dec827f10c6e0b97702413`；Run 46290582738 queued。
- 下一步读取新 Artifact，追 record producer/manager、team +0xE0 bitset consumers、四个 IP/OOP helper writes，并闭合到已知 slot/phase record。不要重复 Run462897 的 table extraction/catalog match。


### 2026-11-30：Run 46290582738 — instruction record lifecycle and player-state propagation

- Workflow success；Artifact 15322320606；ZIP SHA-256 `eb43d225697c909411e37984fc661c9bd4abe4112b73233698ed3ead5c96d23f`。
- 报告：`FM27_27.1.1_InstructionRecordLifecycleAndPlayerStatePropagation_Run46290582738_20261130.md`。
- 34 个函数定向反编译，direct-call graph 796 rows。确认 `0x182B57BA0` 九个 direct callers。
- `0x182BBECD0` 向 match_state +0x630 +0x2F18 的 vector 追加 0x48 record（payload: +0x50 2-byte field、+0x10 discriminator、+0x18/+0x20 与 +0x30/+0x38 pair-list ranges、+0x48 state byte），然后 refresh applier。
- `0x182BBF7A0` 按 event key 反向查找并删除匹配 0x48 records、压缩 vector，再 refresh applier。明确不是 appender。
- `0x1803F6FC0` 读取同一 vector，以 `0x182B57310` 过滤并复制到临时 0x48-stride array，再调用 `0x182B57BA0`。
- `0x1842F4F90` 的 per-player path：`0x181BD4A80` 更新 manager +0x4EE；refresh instruction applier；随后 `0x180103A10(MATCH_PLAYER,event payload +0x18,match_state +0x1C58+slot*0x48)` 同步球员战术 slot。
- `0x180103A10` 将两个 0x48 source records 复制到 MATCH_PLAYER +0x12C0 与 +0x1398；通过 `0x180104760` / `0x1801043B0` 刷新 IP/OOP role/duty compact IDs +0x22D8/+0x22DC/+0x22E0/+0x22E4，与既有 Run #32–34 映射一致。
- `0x18484D320` 读取 team 11-slot records +0x1938 和 flags +0x1978，并在 11 个 callsites 刷新 MATCH_PLAYER snapshots；`0x184969440` 也构造基于相同 11-slot 数据的 evaluation context。
- 32 个 direct callsites to `0x180103A10` across 10 caller functions. Additional helper callers: IP normalization `0x183C24A90/0x1848443C0`，IP apply `0x183C23E70)，OOP helper pair `0x181AA0C00`。
- 新 run 46331585455 已由 workflow commit `7d1f4dd218599b8d5be188c96127d7e406dd8a10` 触发，当前 in_progress；目标为 `0x181BD4A80`、alternate helper callers、额外 player snapshot callers。Artifact 待完成。
- 下一步解析 event payload 字段和具体 PI option bits，追到 +0x1978/phase slot carriers 与行为消费者；TI +0xE0 bitset 消费者也仍待闭合。
- 无动态 match intervention、无胜率结论、无 FMF 生成/修改。


### 2026-11-30：Run 46261766193 — target-cache refresh and live-XY writer audit

- Workflow success；Artifact 15310602233；ZIP SHA-256 `a2fa4c3d76d2ac1aead184a407f0c8f578fa50024ba4513f0c0c39427bd4d0ae`。
- 12 targeted functions decompiled; narrow offset scan decoded 4,279 candidate functions / 15,886 confirmed memory operands across 144,876 runtime functions.
- `0x1832240A0` full decompilation confirms match-update path: advances `0x1847C5350`, iterates active players, calls `0x1848B2CD0`, writes returned 16-byte target to player `+0x1AA0..+0x1AAF`, sets `+0x23E1=1`, then updates selected-player pointer in match context `+0x12E98` or `+0x12E70`.
- `+0x140/+0x144` refs are numerous and heterogeneous; no current-XY writer identity confirmed. Eight non-stack 16-byte SIMD stores were selected as E1 candidates: `0x180004C80`, `0x1800F7C20`, `0x180186270`, `0x180188410`, `0x1847CC0C0`, `0x1847CD7D0`, `0x184BF9DF0`, `0x1973E26D0`.
- Report: `FM27_27.1.1_TargetCacheLiveXYWriterCandidates_Run46261766193_20261130.md`. No broad scan will be repeated.

### 2026-11-30：Run 46331585455 — per-player instruction slot writer and alternate PI helpers

- Workflow success；Artifact 15338486459；ZIP SHA-256 `5ad2a9078ec4a7d3e17876067bb2b1c13567fbc7b181190978d16280a8cdadda`。
- 45 Ghidra functions decompiled; direct-call graph 1,048 rows.
- `0x181BD4A80` writes manager per-player 0x48 records at `+0x118+slot*0x48`, slot 0..10; copies embedded 0x10-stride array and trailing qword.
- `0x181AA0AE0` and `0x181AA0C00` are alternate IP/OOP PI wrappers. `0x183C24A90` resolves a player slot and applies an IP option through `0x1828BEA20`; `0x183C23E70` is an OOP clear/refresh path through `0x1828BD9C0`.
- `0x1848443C0` interacts with team IP slot table `+0x1938`, qword carrier +0x40, and a 0x18-stride slot list; constant `0x22` remains unmapped.
- `0x181BB5620` has 11 direct calls to `0x181BD4A80`; it is the next PI producer target. Manager `+0x118`, team `+0x1938`, and MATCH_PLAYER phase records remain separate until pointer identity proves otherwise.
- Report: `FM27_27.1.1_InstructionRecordSlotAndAlternatePIHelpers_Run46331585455_20261130.md`.

### 2026-11-30：Run 46332387871 launched — targeted live-position vector writer trace

- Workflow file: `.github/workflows/fm27-live-position-writer-candidates.yml`; commit `388f9f8e938077e222bdbd78167825435bb8f4d3`.
- Run 46332387871 in_progress at handoff. Seeds: eight high-signal SIMD +0x140 writers; direct-call targets include those writers, `0x1832240A0`, `0x1848B2CD0`, `0x184865900`.
- This run deliberately omits another field-offset scan; reuse Run 46261766193 xrefs. Next: verify workflow conclusion/artifact, then establish base object identity for each vector store.
- No live XY writer, physics/Transform commit, dynamic behavior experiment, win-rate result, or FMF modification has been proven.


### 2026-11-30 记忆核对纠正：coordinate writeback 与当前主线

- 复核 AI_CONTEXT.md 第 631–730 行：Run 46274355467 已经以 MATCH_PLAYER object identity、match clock 和 per-player sample/ring/extended buffer 证明 `0x1847CD7D0` 写回 `+0x140..+0x14C`；Run 46277321661 已证明 phase bit0 选择方向参考向量，经 `0x1847B9BE0` 方向查表写入 sample metadata `+0x16`，再进入 `+0x170` extended sample buffer，最后由 CD7D0 写回坐标。
- 因此 Run 46261766193 的 +0x140 writer candidate audit 是历史复核；8 个 SIMD stores 不是比 CD7D0 更高优先级的坐标 writer 线索。不要重做 broad offset scan，也不要把坐标写入者当作尚未发现。
- 目前仍缺 phase bit0 的 managed PI/TI/UI 对应、nested spatial records +0x1A0/+0x200 的实际值来源、PI record producer `0x181BB5620`/`0x18064E000`，以及坐标写回后的 physics/Unity Transform consumer。
- Run 46332387871 是本轮在历史核对完成前启动的补充性 SIMD candidate audit，当前 in_progress；如产物成功，只作为补充证据审查，不改变主线优先级。
- 下一轮应优先追 PI producer 和 paired IP/OOP selector input owner，并行追 phase bit/vector source；复用现有 33/17 tables、27-entry lookup、role-option scoring、phase sample synthesizer、coordinate writeback 结果，不重复主体反编译。


### 2026-11-30：Run 46332387871 completed — SIMD candidates classified

- Workflow success；Artifact 15338761970；ZIP SHA-256 `6f7bacb812eb15e0dc8bae9de077e43a53b544c1c1b7dea94e39484be44b28dd`；8 targeted functions decompiled；direct-call graph 471 rows（85 IN_CALL、386 OUT_CALL）。
- `0x180186270` / `0x180188410` use vtable `0x18507A228` and are object initializers; their +0x140 stores are not MATCH_PLAYER current XY. `0x180188410` has 10 callers, including two calls from nested-context construction `0x184C045E0`; this is only a subobject-construction lead.
- `0x1800F7C20` initializes 16-byte blocks; `0x1973E26D0` clones a context-like object; `0x184BF9DF0` initializes a global singleton. None is proven as a MATCH_PLAYER writer.
- `0x1847CD7D0` remains the known coordinate sample writer; `0x1847CC0C0` is a sample consumer called twice by `0x1847CBE50`. `0x180004C80` has 12 callers and calls `0x1847B9BE0` for 360-step direction normalization; UI semantics unknown.
- Report: `FM27_27.1.1_LivePositionSIMDWriterCandidateAudit_Run46332387871_20261130.md`. This closes the supplemental candidate pass; do not repeat it.

### 2026-11-30：Run 46332808384 launched — PI record producers and paired selector input

- Workflow `.github/workflows/fm27-pi-record-producer-trace.yml` commit `4cec7713f6fda6c475c5262327494e05a4003848`；Run 46332808384 queued.
- Decompile only `0x181BB5620` and `0x18064E000`; direct-call graph traces these plus `0x180645370` and known paired IP/OOP selector input routes. No table extraction, broad offset scan, or re-decompilation of known lookup/scorer/synthesis bodies.
- Next: read Artifact; resolve record producers and outer owner of paired 11-byte selector record; connect actual managed input to team slots/phase snapshots.


### 2026-11-30：Run 46332808384 completed — 11-slot IP/OOP record synchronizer

- Workflow success；Artifact 15339090577；ZIP SHA-256 `d3fe762873a635c9cecfcd4f3d6a3ace8eed84de0afda636ea665f0c731796ff`；2 targeted functions decompiled；direct-call graph 861 rows（40 IN_CALL、821 OUT_CALL）。
- `0x181BB5620` iterates 11 slots and copies paired records from source object group index 0..2: IP via `0x181BB5F50` and shared writer `0x181BD4A80` to manager `+0x118+slot*0x48`; OOP via `0x181BB6220` to manager `+0x438+remapped_slot*0x48`.
- OOP slot remap bytes are manager `+0x79C..+0x7A6`; this is slot mapping, not an option bitset. The source group index's semantic meaning is unknown.
- `0x18064E000` parses structured input, prepares records via `0x181A9E510`, maps slot index via `0x181A9F3B0`, then updates the shared IP record writer. No bounded direct caller was found.
- `0x181BD4A80` has 13 direct callsites: 11 from `0x181BB5620`, 1 from `0x18064E000`, 1 from `0x1842F4F90`.
- Paired selector callers: `0x180645370` ← `0x180400750` (2 sites), `0x1805D3BF0`; `0x1800975C0` ← `0x180094020`; `0x181BCA2A0` ← `0x182F69E40`, `0x18328FB20`.
- Report: `FM27_27.1.1_PIRecordProducerAndPairedIPOOOSync_Run46332808384_20261130.md`.

### 2026-11-30：Run 46333178254 launched — IP/OOP source accessors and selector outer owners

- Workflow `.github/workflows/fm27-pi-source-accessor-owner-trace.yml` commit `e7bc890a9c442f44cb5a8f224515f6ea9207fd04`; Run 46333178254 in_progress.
- Decompile only `0x181BB5F50`, `0x181BB6220`, `0x182AF18C0`, `0x182BC9560`, `0x180400750`, `0x1805D3BF0`, `0x180094020`, `0x181A9E510`, `0x181A9F3B0`, `0x182F69E40`, `0x18328FB20`.
- Direct-call graph targets the accessors, `0x181BB5620`, `0x181BD4A80`, `0x180645370`, `0x1800975C0`, `0x181BCA2A0`, and `0x18064E000`. No broad scan or repeated table extraction.
- Next: establish source object ownership, accessor semantics, and paired IP/OOP selector record outer owner; map to managed UI values only when evidence supports it.


- Status refresh: Run 46333178254 moved from queued to in_progress; Ghidra decompilation is active and no Artifact is available yet.

### 2026-11-30：Run 46333178254 完成；项目架构审计重排研发优先级

- Run 46333178254 success；Artifact 15339200952；ZIP SHA-256 `b46aef2b300aece198acf8be6d0488c473a9ef2ad9bb0cbc3c9cbc880851b5f0`。
- Ghidra 对 `0x181BB5F50`、`0x181BB6220`、`0x181A9E510`、`0x181A9F3B0` 返回 FUNCTION_NOT_FOUND；`0x18328FB20` decompile timeout。Direct-call graph 仍确认两个 source accessor 被 `0x181BB5620` 各调用 11 次，但没有形成 source group 语义或 PI→行为新证据。
- 完成三仓库审计：fm-ta 有 IP/OOP 原生 FMF 生成；fm-tactics-lab- 有双阶段编辑、FMF 导入、原版详细比赛模拟和同 seed A/B；Exporter 负责引擎逆向和赛季数据。
- 发现关键 build mismatch：FM Tactics Lab v1112 adapter 明确为 27.0.1+2494687（reference DLL SHA `f79b0a3413dd0e3f461b0afbc3ff397003f4a26d7525a30717428de6a8b91196`）；Exporter 当前研究基线为 27.1.1+2511875。Steam 关闭/独立 ARTIFACT 运行未获验证。
- 新审计报告：`docs/project/PROJECT_ARCHITECTURE_AND_RESEARCH_PRIORITY_AUDIT_20261130.md`。
- 结论：不需完整逆向所有 PI/TI bit 或追完 physics/Unity Transform 才开始首轮战术实验。最高优先级改为当前 build 仿真端适配与输入回读，然后开展同 seed 控制变量 A/B；深层逆向改为按实验问题触发。
