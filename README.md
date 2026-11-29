# FM27 Tactical Engine Research & Exporter

**项目唯一目标：逆向 FM27 原生比赛引擎，找出阵型、角色/职责、球员指令（PI）和球队指令（TI）影响比赛行为与结果的真实机制，并通过可重复实验研发高胜率战术。**

本仓库不仅是赛季数据导出器，也是完整研发项目的引擎逆向、运行时追踪、实验数据、赛季报告和统计验证主仓库。战术参数目录、原生权限/编码和 FMF 生成由配套仓库 [eslaulau/fm-ta](https://github.com/eslaulau/fm-ta) 维护，避免双仓库重复定义。

## 项目开发入口

**新开发任务必须先读：[项目文档总入口](docs/project/README.md)。**

- [AI_CONTEXT 长期协作记忆（新对话必读）](docs/project/AI_CONTEXT.md)
- [项目章程](docs/project/PROJECT_CHARTER.md)
- [项目架构与仓库边界](docs/project/ARCHITECTURE.md)
- [研发路线图](docs/project/PROJECT_ROADMAP.md)
- [证据标准 E0–E5](docs/project/EVIDENCE_STANDARDS.md)
- [实验与统计标准](docs/project/EXPERIMENT_STANDARDS.md)
- [当前项目状态](docs/project/PROJECT_STATUS.md)
- [研究资产登记](docs/project/ASSET_REGISTER.md)
- [实验记录模板](docs/project/EXPERIMENT_TEMPLATE.md)
- [战术候选模板](docs/project/TACTIC_CANDIDATE_TEMPLATE.md)
- [逆向研究索引](docs/reverse-engineering/README.md)
- [实验记录入口](docs/experiments/README.md)
- [战术候选入口](docs/tactics/README.md)
- [CHAT_HANDOFF 交接入口](docs/project/CHAT_HANDOFF.md)

## 研发闭环

战术参数目录与配方（fm-ta）
→ 原生输入追踪
→ 引擎字段、函数和条件分支
→ 球员行为与比赛事件
→ 可重复对照实验
→ 统计验证
→ 高胜率战术候选
→ 新一轮迭代。

静态逆向发现不等于战术效果；单场结果不等于稳定胜率。所有结论按项目证据标准分级，所有候选战术必须保留配方/FMF hash、样本和对照记录。

---

## Season Exporter v1.5.0

**Official workflow: v1.5.0 manual cloud export through GitHub Actions.** The repository runs the exporter on GitHub-hosted Windows runners; users do not need to run PowerShell or install Python locally.

- Export engine: [Run_FM27_Formal_Season_Export_v1.5.0.ps1](Run_FM27_Formal_Season_Export_v1.5.0.ps1)
- First-team filter: [FM27_FirstTeam_Filter_v1.3.0.py](FM27_FirstTeam_Filter_v1.3.0.py)
- Full export contract: [README_EXPORTER.md](README_EXPORTER.md)
- Cloud workflow: [.github/workflows/fm27-v1.5-cloud-export.yml](.github/workflows/fm27-v1.5-cloud-export.yml)
- Season data reports: [season-reports/](season-reports/)

### How cloud export runs

1. Upload the FM27 .fm save asset to the GitHub Release tagged fm27-saves.
2. Start Actions → FM27 v1.5.0 Cloud Season Export → Run workflow.
3. Enter the exact .fm asset filename. Each run processes exactly one requested save.
4. The GitHub-hosted Windows runner verifies the Release asset SHA-256 and byte length, runs the pinned v1.5.0 exporter, and validates required outputs and managed first-team scope.
5. The complete report folder is committed to season-reports/<save-name>/<workflow-run-id>/. Re-exporting never overwrites an earlier report.
6. The workflow verifies committed report files against Git blobs. Failure diagnostics are retained as a 14-day workflow artifact.

The workflow uses pinned fmsave==0.14.3. The original save is read-only. No fixed club UID or team ID is assumed.

### Export scope and boundary

The exporter resolves the managed club and its owned first team dynamically. It exports first-team fixtures and player data, plus both sides' team-level match statistics for direct first-team fixtures. It does not export or infer tactics, set pieces, tactic slots, roles, or opponent player data. The tactic used in each match must be supplied separately for tactical analysis.

A workflow success confirms source integrity, required output checks, dynamic first-team scope, repository commit, and Git blob readback. It does not prove every decoded statistic is semantically correct for every FM27 build; inspect each report's validation and diagnostics.

## Historical material and data notice

Old exporter scripts and workflows are preserved under archive/ for historical reference. Historical reports and Artifacts remain evidence, not current execution instructions. Source .fm saves published in Releases and report files committed under season-reports/ are publicly downloadable.
