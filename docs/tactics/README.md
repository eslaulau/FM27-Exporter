# 战术候选与版本验证

本目录是 Exporter 侧的战术候选索引和验证入口，不复制 fm-ta 中的战术配方、权限目录或 FMF 生成器。

## 权威分工

- 配方、角色/职责、PI/TI 权限与编码、FMF 生成：由 [fm-ta](https://github.com/eslaulau/fm-ta) 管理。
- 引擎机制证据、测试样本、统计结果和适用范围：由本仓库管理。
- 候选版本登记使用 [战术候选模板](../project/TACTIC_CANDIDATE_TEMPLATE.md)。

## 候选状态

idea → generated → imported → tested → provisional → validated / retired。

状态只能由实际构建、游戏导入和比赛测试证据推进。FMF 生成或离线回读通过不代表游戏内有效，更不代表高胜率。

## 发布门槛

1. 配方和 FMF 均有可追溯 hash；
2. 原生角色、职责、PI/TI 权限检查通过；
3. 实际导入状态有记录；
4. 比赛样本、对照、存档分支和实际使用战术均可追溯；
5. 统计结果满足实验标准；
6. 结论标明游戏版本、阵容/对手范围和限制。

历史四后卫研发版本继续保存在 fm-ta 对应项目目录，不在 Exporter 重复存储。
