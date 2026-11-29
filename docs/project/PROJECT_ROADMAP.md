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
- [ ] TI 到 team/player context 字段和消费者的映射（slot-scoped modifier 的上游来源未解）
- [ ] 角色/职责输入到行为候选生成/评分路径的映射
- [ ] 参数向量与 team coefficient 来源、语义映射

## P2 — 行为机制
- [ ] 将角色/职责/PI/TI 数据路径连接到位置、移动、压迫、传球、射门和防守行为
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
- [ ] 对四后卫方案建立专项候选线，但不将四后卫预设为唯一研究范围

## P5 — 发布与持续回归
- [ ] 形成可复现战术发布包、兼容版本和适用条件
- [ ] 游戏更新后执行参数/行为回归
- [ ] 维护已验证机制与失效机制清单

## 当前下一步

1. 已完成：下载 Run #36 Artifact 并建立参数向量 index→字段、slot modifier bit→字段映射报告；复用 Run #32–34 结果，不重复全量扫描。
2. 当前执行：定位 `0x1846E4740` 的调用者及其 slot-word 数组构造者，再对照 fm-ta catalog 与 IL2CPP bridge 方法；解决具体 UI PI/TI 选项如何进入该控制字/phase record。
3. 已在 Run #36 反编译中定位 `+0x2180`→`0x1847AD440` 候选门槛、`+0x228C`→多个空间/上下文门槛、`+0x123B`→位置/时间及动态参数条件。`0x184704100` 已确认 signed-byte vector + context-flag evaluator 和 team coefficient 读取；index 0x42 + flags 0x8000000 还会在条件满足时按 related-player +0x11C8 权重混合。下一步要恢复 related slot 语义及 evaluator 上游输入，不将局部反编译引用误称为全量 xref。
4. 选择一条最短的 PI/TI → 行为分支链，做最小控制变量验证。
5. 修正 fixture、存档回档分支和实际 tactic version 的可追溯性，再开展胜率比较。
