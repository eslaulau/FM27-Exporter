# FM27 项目架构与逆向研究必要性审计（2026-11-30）

## 审计问题

判断当前为了研发高胜率 FM27 双阶段战术，是否必须继续逐项追踪所有 PI/TI bit、11-slot source accessor、phase record、candidate gate、movement/physics/Transform 等原生内部细节；以及现有生成器、模拟器、Exporter 各自已经能做什么。

## 审计结论

**不需要把所有原生内部机制完整逆向后才开始战术实验。当前的深层静态逆向已经超过了启动首轮战术 A/B 实验所需的最低门槛。**

项目实际缺口不是“没有双阶段生成器”，也不是“没有批量比赛工具”，而是：现有 FM Tactics Lab 仿真适配器仍明确锁定 FM27 27.0.1+2494687；当前逆向目标和用户当前游戏 build 是 27.1.1+2511875。现有公开源码没有证明该模拟器已适配 27.1.1，更没有证明可在用户的独立 ARTIFACT 发行版、Steam 关闭情况下运行。

因此，新的优先顺序应是：
1. 核验/恢复一个针对当前 27.1.1+2511875、符合用户独立运行约束的原版详细比赛仿真入口；
2. 验证战术输入确实完整进入原生引擎；
3. 立即用同 seed、同阵容、同对手、同主客场条件做批量 A/B 实验；
4. 只有在输入不一致或行为指标无法解释时，再对对应的 PI/TI/role/phase 内部函数做定向逆向。

不再把“完整映射所有 PI/TI 内部 bit”或“追到 Unity Transform 最终写入”作为首轮战术实验的前置条件。

---

## 一、仓库职责核对

### A. `eslaulau/fm-ta`：双阶段战术参数目录与原生 FMF 生成器

核对文件：
- `AGENTS.md` SHA `b85ccd514e57502d97b1027068bdf8bb161e133e`
- `README.md` SHA `4a1404fd00394977b05d1661817a91b45b2ce855`
- `04_离线原生FMF生成器/catalog.json`（README 指定的权威 catalog）

已具备：
- IP/OOP 双阶段战术方案、11 个槽位、角色/职责、PI/TI 参数目录和权限校验；
- JSON 配方、原生 FMF 构建、D3 二进制回读；
- 29 个球队指令组、17 个球员指令组的目录与权限资料；当前生成器对 PI 实际序列化只覆盖 `PI_MAP` 中已映射的子集，不能说所有目录选项都已写入支持。

边界：
- 这是设计/参数目录/文件生成链，不是比赛模拟器，也不是自动战术搜索/优化器。
- D3 构建成功只证明 FMF 结构和当前映射范围的回读，不证明比赛效果。

### B. `eslaulau/fm-tactics-lab-`：原版比赛引擎批量仿真与 A/B 工具

核对文件：
- `README.md` SHA `662939a10ce755adeaab73ac500e0aa42f18e86f`
- `docs/SIMULATION_FIDELITY.md` SHA `fe64388e5b3c6933c91d8f472cbcdff1de84b63e`
- `native/adapter_version.json` SHA `4db5798aa174839c6914bb191cf0fc604a8d9e03`
- `src/fm27_phase_inputs.py` SHA `c5c645dabc2732d4a0a61d26a1743757bbcfb528`
- `src/fm27_simulator.py` SHA `74a2fe597350753b2d124fb059a0afbcd971e19a`

已具备：
- 双阶段战术板，可分别编辑 IP/OOP 阵型、球队指令和球员角色；
- 导入/导出 FMF；
- 同 seed A/B 对照、批量运行、主客场/对手/种子复测；
- 原生详细比赛循环和原生比分、xG、射门、控球、传球等结果采集；
- 快速模式仍执行完整详细比赛循环，主要区别是事件采集范围；
- 有实验输入、逐场结果、汇总和历史管理。

重要限制：
- `native/adapter_version.json` 明确锁定 `27.0.1+2494687`，reference DLL SHA-256 为 `f79b0a3413dd0e3f461b0afbc3ff397003f4a26d7525a30717428de6a8b91196`，映射引用 102 项，另有 2 个未映射引用。
- 当前 FM27-Exporter 逆向基线是 `27.1.1+2511875`。两个 build 不同，不能把旧 adapter 的地址、结构或兼容结论直接用于新 build。
- README 当前要求启动前打开 Steam 并登录；尚无公开证据证明该 fork 已在用户的独立 ARTIFACT build、Steam 关闭条件下通过完整比赛测试。
- `SIMULATION_FIDELITY.md` 明确限定：使用原版详细比赛计算不等于复现完整游戏外围比赛任务；没有同一场比赛的游戏内配对时，不承诺与游戏界面/度假/即时结果完全等价。
- `src/fm27_simulator.py` 的低层 scenario CLI 对 bundled PKM 有输入限制；实际 UI 的完整实验路径仍应按 app 入口核对，不可把 CLI 单独当成全部能力。

### C. `eslaulau/FM27-Exporter`：赛季数据导出、数据诊断与引擎逆向

核对依据：
- 项目 README / Exporter v1.5.0 contract；
- `docs/project/AI_CONTEXT.md` 与当前 reverse-engineering reports。

已具备：
- 赛季数据导出、比赛/球员统计与版本追踪；
- 27.1.1 原生 DLL 静态逆向、函数调用关系、数据结构与行为候选机制研究。

边界：
- v1.5.0 Exporter 明确不导出或推断比赛战术、定位球、tactic slots、roles、opponent player data；每场实际使用战术必须另外提供。
- Exporter 不是战术生成器，也不是批量原生比赛模拟器。

---

## 二、当前静态逆向成果是否必要

### 对首轮战术 A/B 实验：已足够的部分

以下成果有助于确认输入和理解引擎，但不需要继续逐项穷尽后才可开始实验：
- 33-entry 原生球队指令表、17-entry 球员指令表与 fm-ta catalog 的 crosswalk；
- `0x182B57BA0` 的 team/per-player instruction record applier；
- IP/OOP 11-slot manager/snapshot 路由；
- 角色/职责 compact IDs 与 MATCH_PLAYER 字段；
- 角色/PI candidate gate 与部分 candidate-position/target-cache 路径；
- phase-gated direction/sample/coordinate update 的 E3 静态链。

这些证据已能告诉我们“参数如何被表示/部分传递”，但尚未提供每个选项的动态效果和胜率。

### 当前不值得继续无边界深挖的部分

在模拟器 build 兼容和输入回读未完成前，以下任务不应继续作为主线：
- 逐个追完所有 PI option bit 到每一个下游 helper；
- 为了命名 source group 而无限追 source accessor；
- 先追完全部 movement record → physics → Unity Transform，再开始比赛实验；
- 继续扩展与当前战术假设无关的 XG/action event/role-suitability 内部支线。

这些内容可保留为待查资产；只有当实验出现明确问题、需要解释特定行为，或 27.1.1 adapter 适配确实依赖相应结构时，再按单一问题定向调用。

### 仍然必要的最小逆向范围

1. **版本适配：** 27.1.1+2511875 的引擎入口、关键 ABI、对象布局、必要初始化与比赛推进接口；逐项与 27.0.1 adapter 区分，不能盲目沿用旧 RVA。
2. **输入完整性：** 验证当前 build 中 IP/OOP 阵型、role/duty、PI/TI 和定位球等用户实际选择的输入，确实写入正确的原生对象/阶段。只需覆盖实验中使用的配置，不必先穷尽所有 catalog 项。
3. **最短行为证据：** 当某个实验要回答具体机制问题时，追对应一个指令/角色进入的决策分支和可观测行为；不要为了“完整逆向”而追与假设无关的函数。
4. **运行可信度：** 固定 seed/fixture/阵容/对手/主客场，记录输入快照和每场结果；先做重复性、输入差异和宿主隔离验证。

---

## 三、Run 46333178254 结果及处理

- Workflow success；Artifact ID `15339200952`；Artifact ZIP SHA-256 `b46aef2b300aece198acf8be6d0488c473a9ef2ad9bb0cbc3c9cbc880851b5f0`。
- Ghidra 未能将 `0x181BB5F50`、`0x181BB6220`、`0x181A9E510`、`0x181A9F3B0` 识别为可反编译函数；`0x18328FB20` 发生 decompile timeout。
- Direct-call graph 仍确认两个 source accessor 分别被 `0x181BB5620` 11 次调用，并被 `0x1806709E0` 调用；这没有补上 source group 的语义，也没有形成新的 PI→行为或胜率证据。
- 该 run 可保留为 source-owner 排除/边界证据，但不应继续以相同 accessor/function-not-found 路径重复运行。

---

## 四、修订后的项目执行优先级

### P0：当前 build 的原版详细比赛仿真入口

- 对照 FM Tactics Lab v1112 adapter 与 FM27 `27.1.1+2511875` 当前模块。
- 核验用户独立 ARTIFACT 版、Steam 关闭时，能否加载引擎、完成初始化、准备比赛、推进至自然终场并采集原生结果。
- 如果当前 app 无法适配，先明确阻塞点：build ABI、平台 API、host lifecycle 或 input contract。只逆向这些必要入口。
- 不要把旧 build 27.0.1 的实验结果当成 27.1.1 的战术结论。

### P1：最小输入回读与双阶段验证

- 选择一套最小测试 tactic，验证 11 个 slot、IP/OOP formations、roles/duties、TI、PI 在当前 build 中均正确传入。
- 对照 FMF read-back、host input log/native state readback，确保测试变量真的改变。
- 若某个选项不能正确传入，再定向逆向该选项；不要预先全量映射。

### P2：开始受控战术实验

- 先固定阵容/属性/体能/士气/磨合、对手、fixture、主客场与 seed。
- 一次只改变一个核心因素（如 IP/OOP 角色组合、某 PI、某 TI），A/B 使用相同 seed。
- 小批筛选后使用新 seed、不同对手和主客场独立复测。
- 记录胜平负、进失球、xG/xGA、射门/射正、大机会及可用的球员事件；以项目的 4-back 约束为设计条件。
- 通过实验选出候选，再由 fm-ta 构建 FMF，经过 D3/D4/D5 验收。

### P3：按实验结果补充机制逆向

- 只有当具体行为差异需要解释、输入映射有缺口、或需要发现原 UI 暴露不到的引擎红利时，才追对应行为消费者。
- physics/Transform、完整 action candidate graph、所有 PI/TI 位映射均为条件性研究，不是首轮实验门槛。

## 最终判断

项目真正需要的是“能在当前 27.1.1 独立引擎上可信地运行双阶段战术实验”，而不是“先把整个比赛引擎全部逆向完”。现有生成器和旧版模拟器分别承担了配方构建与实验执行的大部分功能；当前首要技术缺口是模拟器对目标 build/platform 的适配与验证。逆向应围绕这个缺口和实验出现的问题进行最小化、可证伪的研究。
