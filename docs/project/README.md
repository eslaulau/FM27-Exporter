# 项目文档入口

本项目目标是逆向 FM27 原生比赛引擎，识别战术设置对比赛行为和结果的真实影响，并以可重复实验研发高胜率战术。

## 首先阅读

0. [AI_CONTEXT 长期协作记忆](AI_CONTEXT.md)：新对话/模型切换时必须首先读取，包含项目目标、历史决策、已知技术成果、当前未知项和会话记忆协议。
1. [项目章程](PROJECT_CHARTER.md)：目标、范围和成功定义。
2. [架构与仓库边界](ARCHITECTURE.md)：Exporter、fm-ta、FM Tactics Lab 三者职责分工。
3. [研发路线图](PROJECT_ROADMAP.md)：阶段目标和当前优先级。
4. [证据标准](EVIDENCE_STANDARDS.md)：E0–E5 结论等级。
5. [实验标准](EXPERIMENT_STANDARDS.md)：对照、样本去重和统计要求。
6. [当前状态](PROJECT_STATUS.md)：已有成果、未知项和风险。
7. [研究资产登记](ASSET_REGISTER.md)：已有报告、Artifacts、工作流和参数资产的复用索引。
8. [实验记录模板](EXPERIMENT_TEMPLATE.md)：每次参数/行为实验的统一记录格式。
9. [战术候选模板](TACTIC_CANDIDATE_TEMPLATE.md)：每个候选战术的版本、证据和测试登记。
10. [交接入口](CHAT_HANDOFF.md)：下一位开发者应从哪里继续。

## 研究资料入口

- [项目架构与逆向必要性审计](PROJECT_ARCHITECTURE_AND_RESEARCH_PRIORITY_AUDIT_20261130.md)：确认现有生成器/模拟器能力、build 不匹配和修订后的研发优先级。
- [FM Tactics Lab 仿真仓库](https://github.com/eslaulau/fm-tactics-lab-)：双阶段战术编辑、原版比赛引擎批量模拟与 A/B（当前 adapter build 限制见审计）。

- [原生引擎逆向报告索引](../reverse-engineering/README.md)
- [实验与统计验证入口](../experiments/README.md)
- [战术候选与版本验证入口](../tactics/README.md)
- [持续进度历史日志](../reverse-engineering/PROJECT_PROGRESS_LOG.md)
- [fm-ta 参数目录和生成器](https://github.com/eslaulau/fm-ta)
- [fm-ta 总索引](https://github.com/eslaulau/fm-ta/blob/main/00_%E8%B5%84%E6%96%99%E6%80%BB%E7%B4%A2%E5%BC%95%E4%B8%8E%E6%A3%80%E7%B4%A2%E8%A7%84%E8%8C%83.md)

历史报告和 Artifacts 是证据档案，不是每次从头执行的扫描清单。先读状态和交接入口，再检查已有产物。
