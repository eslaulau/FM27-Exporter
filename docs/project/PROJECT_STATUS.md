# 项目当前状态

**更新时间：** 2026-11-29  
**现有逆向基线：** FM27 27.1.1+2511875（每轮新实验仍需核验模块 hash）  
**主仓库：** FM27-Exporter  
**参数与生成仓库：** fm-ta

## 已有基础（复用，不重做）

- fm-ta 已维护角色/职责、PI/TI、原生权限和编码资料，并提供离线原生 FMF 生成器。
- Run #32–34 已研究角色职责字段写入和 compact ID 转换。
- Run #7/#8 已研究方向分布参数和 0x184704100 evaluator；0x1846E4740 的 11-slot modifier 已确认，0x1848334D0 的 +0x21F8 概率门控更新与 related-player blend 已有历史报告。详见 [Run #56 历史研究主报告](../reverse-engineering/FM27_27.1.1_Run_46115767659_CandidateMovementMechanics_20261128.md)，不要重复函数主体扫描。
- Run #12 已导出 10 组 evaluator 归一化曲线常量；Parameter Source Run #5 扫描了 19,082 个候选函数，但没有证明任何候选是真正 MATCH_PLAYER 参数向量写入者，TEAM +0x149E4..+0x14A00 直接写入数为 0。
- Run #12 的 field-offset xref 中，0x184C1A450 虽命中 +0x480/+0x4A0/+0x4C0，但反编译显示它是大型容器聚合结构（+0x480 对应 param_1[0x90]），不是 MATCH_PLAYER；offset-only 命中必须先做对象身份确认。
- Run #23/#26 已确认 action candidate context、scorer、dispatcher 和 spatial candidate coordinator；战术输入到这些 producer/scorer 的映射仍未完成。
- Run #36 已有成功 Artifact：Run ID 46246494004，Artifact ID 15304975261，名称 Run36_FM27_TacticalTrace.zip。
- 2026-11-29 已下载并核验 Run #36 Artifact（SHA-256 `0986700e0ac3d20ed2c9e75ab9b7e89b0a98b4fc5133cb348aff7943391f17a4`），新增报告 [Run36 参数向量与 slot modifier 映射](../reverse-engineering/FM27_27.1.1_Run36_ParameterVectorAndSlotModifier_Map_20261129.md)。
- `0x18003C720` 的参数 index→MATCH_PLAYER 字段偏移映射已整理；参数 index 的 UI/足球语义仍未解。
- `0x1846E4740` 是 Run #7 已确认的 11-slot 方向分布中心/边界参数 modifier；Run #36 只作字段改动交叉核对。控制字来源和 UI 映射仍未解，不再重扫函数主体。
- `0x1848334D0` 是方向分布概率门控字段更新路径：index `0x42` 写入 `+0x2284`，形成 `+0x2160` 并更新 `+0x21F8`；具体 UI 输入和参数向量来源仍未解。
- Run #36 已有反编译中，`+0x2180` 进入 `0x1847AD440` 候选门槛，`+0x228C` 进入 `0x1847AD440/0x184731980/0x1847A5840/0x184780880` 空间/上下文门槛，`+0x123B` 进入多个位置/时间与动态参数条件；这只是已导出函数中的局部消费者证据，不是完整字段引用扫描。
- `0x184704100` evaluator 已完整解码：signed-byte vector、index 低 8 位、0–14 先乘 5、context flags/team coefficients/phase 修正和 related-player blend；不是 UI enum getter。
- index 0x42 的 evaluator 调用 flags=0x8000000 可触发 related-player blend：根据当前对象 +0x34ED slot index 取关联 MATCH_PLAYER，检查 phase record bit0，再用关联球员 +0x11C8 权重混合同一 index 的 evaluator 结果。该 slot 关系语义仍未确认。
- `0x18003C720` 中还确认条件性 index `0x3C` 会参与 `+0x22B8` 生成；index `0x12` 的实际参数仍为低字节 0x12。
- 现有报告覆盖战术输入传播、角色职责、移动/空间候选链、射门决策和 XG 数据结构等子问题。

## 尚未完成的关键链路

- PI 具体 UI 设置到 native 字段/分支的精确映射；Run #36 的参数向量目的字段已映射，但 index 的 UI 语义未映射。
- TI 到 team/player context 的写入路径和真实消费者；不要把已知方向分布 slot modifier 当成 TI。
- 角色/职责到行为候选生成与评分的完整语义链。
- MATCH_PLAYER+0x480 参数向量与 team coefficient 的真实来源和语义；Run #5 固定偏移扫描未找到可确认的 MATCH_PLAYER 写入者，下一步必须按对象身份/指针链追踪。
- 行为变化与独立比赛样本赛果改善之间的因果验证。
- fixture、存档回档分支和实际 tactic version 的严谨关联。

## 本次治理边界

已建立项目章程、架构、路线图、证据标准、实验标准、状态、交接入口和研究资产登记；Exporter 根 README 已改为完整引擎研发项目入口，fm-ta README 已补充跨仓库职责边界。历史逆向报告、workflow 和 Artifact 均保留；本次未启动重复扫描，未修改或生成用户 FMF。


**战术方向锁定（2026-11-29）：** 从原生引擎证据研发全新的四后卫战术；旧 N1/N2/N8 不再作为设计基线，不做继承、修补或升级。没有证据闭环前不修改/生成最终 FMF。

## 当前风险

- 部分旧 workflow 文件名保留 shot-outcome 等历史命名，需先核实实际任务再迁移；当前不改名，以免破坏 Actions 入口。
- FM27_Role_PI_Permissions.csv 当前为 0 字节，不是有效权限数据源；权限应引用 fm-ta。后续应将它变成来源说明或安全移除，本次不直接删除。
- 历史交接文档和进度日志体积较大；新的交接入口保持精简，详细历史继续保留。
