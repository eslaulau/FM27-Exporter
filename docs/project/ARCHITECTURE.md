# 项目架构与仓库边界

## 三仓库职责

| 仓库 | 单一职责 | 权威内容 |
|---|---|---|
| [FM27-Exporter](https://github.com/eslaulau/FM27-Exporter) | 27.1.1 原生引擎逆向、赛季数据导出、实验设计与统计 | 引擎证据、赛季数据、实验记录、研究报告 |
| [fm-ta](https://github.com/eslaulau/fm-ta) | 战术参数定义、角色职责目录、权限、编码、原生 FMF 生成 | 游戏可见参数、合法组合、原生序列化和配方 |
| [fm-tactics-lab-](https://github.com/eslaulau/fm-tactics-lab-) | 原版比赛引擎桌面宿主、双阶段战术编辑、批量模拟与 A/B | 模拟器适配器、比赛运行、输入回读、逐场统计 |

Exporter 不复制维护完整 PI/TI/角色目录，而是引用 fm-ta。fm-ta 不负责比赛模拟和胜率验证。FM Tactics Lab 是实验执行端，不替代 Exporter 的赛季数据/统计职责；其适配 build 必须与目标 FM27 build 一致。

## 数据流

fm-ta 参数目录/权限/编码/配方
→ FM Tactics Lab 导入并将战术提交给目标 build 原版比赛引擎
→ 同 seed 批量对照实验与原生比赛统计
→ Exporter 赛季数据/统计复核与必要的引擎逆向
→ 可验证的行为机制与效果结论
→ 新战术配方与 FMF
→ 已验证机制
→ 新战术配方与 FMF
→ 下一轮实验。

## Exporter 内部逻辑分层

- docs/project：章程、架构、路线图、研究规范、状态和交接入口。
- docs/reverse-engineering：函数级逆向报告、结构/字段追踪、Ghidra 结果和历史记录。
- docs/experiments：实验设计、运行清单、对照条件、原始结果索引和结论。
- docs/tactics：候选战术输入快照、版本关系、验证状态和发布记录。
- scripts 与 .github/workflows：分析、数据提取、实验验证和导出自动化。
- season-reports：按存档和 workflow run 隔离的导出结果；每次运行不得覆盖历史结果。

新目录按实际资产逐步建立，不为追求空目录而迁移历史文件。

## 来源与版本标识

每份逆向报告必须写明 FM27 build、模块名与 SHA-256、ImageBase、地址表示方式（RVA/VA）、workflow run ID、触发 commit、Artifact 名称/ID/hash、目标函数、调用关系、证据等级和未知项。

每份战术实验必须引用配方/FMF 的 Git commit 或 SHA-256、存档标识、比赛样本范围、实际使用战术来源和统计脚本版本。

游戏 build、原生 DLL 或数据结构变化时，创建新兼容基线；不得静默覆盖旧版本结论。


## 2026-11-30 仿真端兼容性边界

FM Tactics Lab 当前仓库 README / adapter manifest 对应 v1112、FM27 `27.0.1+2494687`，不是 Exporter 当前 `27.1.1+2511875` 基线。不得将旧 adapter 的兼容性视为新 build 已通过。目标 build 的 host/平台兼容和战术输入回读是动态战术实验的前置门槛；不要求先完整逆向所有 PI/TI/physics 内部细节。详见 [架构与逆向必要性审计](PROJECT_ARCHITECTURE_AND_RESEARCH_PRIORITY_AUDIT_20261130.md)。
