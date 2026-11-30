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

## 本轮新增：PI phase behavior gate caller trace

报告：[FM27_27.1.1_PIPhaseBehaviorGateCallerTrace_Run46352865754_20261130.md](FM27_27.1.1_PIPhaseBehaviorGateCallerTrace_Run46352865754_20261130.md)

- Run `46352865754` success；Artifact `15347386394`。
- fm-ta 将 `PASSING_RISKS / TAKE_FEWER_RISKS` 映射为 PI option ID 4，并通过 `bits |= 1 << option_id` 编码为 phase mask `0x10`。
- 原生函数 `0x1800A77D0`、`0x1800A79A0`、`0x1800A8080` 读取当前 IP/OOP phase snapshot 的 `0x10` 位；`0x1800A7D20`读取 `0x60` / `0x7C` mask，相关 option IDs 5/6 在当前 PI catalog 中没有已确认 UI 名称，不作命名推断。
- 四个门控由同一协调器 `0x184874AC0` 调用，callsite 分别为 `0x184875807`、`0x18487581F`、`0x184875857`、`0x184875877`。另有 `0x1800A82F0` role/duty/PI gate 和 `0x1800ADEB0` 一同构成短路门控序列。
- 门控结果影响 MATCH_PLAYER `+0x23EF` gate state，且协调器在门控通过后继续调用 `0x1800AD790`、`0x1800B0380`。这证明 named PI → native gate → shared behavior/candidate coordinator；尚未证明实际移动/传球/射门执行或比分影响。

## 当前进行中
- Run `46353430581`：追踪 `0x184874AC0` 的直接调用者，以及 `0x1848853F0`、`0x1800ADEB0`、`0x1800AD790`、`0x1800B0380`、`0x18487F280`、`0x18487EC30`、`0x1848849C0` 的调用/输出关系。
- 目标：确定 coordinator 的上游调度语义、门控通过后的记录/行为输出，并找到通向实际动作执行的下一节点。

## 尚未闭合
- `0x184874AC0` 的上游调用者和准确调度上下文。
- PI gates通过后的实际动作/移动消费者。
- 正式 goal/score writer 及其与具体战术参数的直接数据流。
- 实际行为变化是否稳定影响正式进球、失球和比赛胜负。

## 下一步准则
先下载并分析 Run 46353430581 Artifact，不重复 Run 46352865754。若输出仍停留在缓存、候选或状态标志，继续寻找直接执行消费者；不能连接到具体战术参数和正式结果的分支立即停止并切换其他合格方向。每批结束更新本文件与 CHAT_HANDOFF.md。
