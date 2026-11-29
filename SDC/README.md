# SDC —《软件设计与规范（2026秋·路线 A）》课程仓库入口

本仓库基于上游 `macrozheng/mall`（固定基线 `baseline-dcaa93b3` / `dcaa93b3`），按正向工程七周主线（**W1 架构 → W2 模块/DI → W3 算法与双规范 → W4 存储/事务/缓存 → W5 界面契约 → W6 部署配置 → W7 验收与 AI 边界**）提供每讲一套独立脚手架与示例分支：

- **唯一业务代码基线**：`baseline-dcaa93b3`（`sdc-teaching` 指向同一提交）。
- **七周实验脚手架**：`exp/E1` ～ `exp/E7`（均从 `baseline-dcaa93b3` 分出；其中 `exp/E1..E6` 零业务改码，`exp/E7` 提供共用 `portal/llm/*` 访问层与 `EvaluationSupport*` 评测支持类）。
- **示例与选题映射**（`00` 为课堂教师示例，`01..0N` 为课后个人候选练习）：
  - **W1 · E1（架构设计）**：[`exp/E1`](https://github.com/meng004/mall/tree/exp/E1) · [Issue 标签 `E1`](https://github.com/meng004/mall/issues?q=is%3Aissue+is%3Aopen+label%3AE1)（课堂 `E1-00`，候选 `E1-01..06`）
  - **W2 · E2（模块与 DI）**：[`exp/E2`](https://github.com/meng004/mall/tree/exp/E2) · [Issue 标签 `E2`](https://github.com/meng004/mall/issues?q=is%3Aissue+is%3Aopen+label%3AE2)（课堂 `E2-00`、`E2-00-DI`，候选 `E2-01..05`）
  - **W3 · E3（算法与双规范）**：[`exp/E3`](https://github.com/meng004/mall/tree/exp/E3) · [Issue 标签 `E3`](https://github.com/meng004/mall/issues?q=is%3Aissue+is%3Aopen+label%3AE3)（课堂 `E3-00`，候选 `E3-01..05`）
  - **W4 · E4（存储、事务与缓存）**：[`exp/E4`](https://github.com/meng004/mall/tree/exp/E4) · [Issue 标签 `E4`](https://github.com/meng004/mall/issues?q=is%3Aissue+is%3Aopen+label%3AE4)（课堂 `E4-00`，候选 `E4-01..05`）
  - **W5 · E5（界面 MVVM 与契约）**：[`exp/E5`](https://github.com/meng004/mall/tree/exp/E5) · [Issue 标签 `E5`](https://github.com/meng004/mall/issues?q=is%3Aissue+is%3Aopen+label%3AE5)（课堂 `E5-00`，候选 `E5-01..05`）
  - **W6 · E6（部署与隔离配置）**：[`exp/E6`](https://github.com/meng004/mall/tree/exp/E6) · [Issue 标签 `E6`](https://github.com/meng004/mall/issues?q=is%3Aissue+is%3Aopen+label%3AE6)（课堂 `E6-00`，候选 `E6-01..03`；打包请使用 `-Ddocker.skip=true`）
  - **W7 · E7（系统验收与 AI 边界）**：[`exp/E7`](https://github.com/meng004/mall/tree/exp/E7) · [Issue 标签 `E7`](https://github.com/meng004/mall/issues?q=is%3Aissue+is%3Aopen+label%3AE7)（课堂 `E7-00`，候选 `E7-01..06`）
- **自动化对照门禁**：`SDC/compare.sh <ID>`（本地无外部库时验证离线断言且不漏报 `Skipped=0`/`Errors=0`；推送至 `exp/e*-*` 时由 `.github/workflows/sdc-compare.yml` 自动拉起 MySQL `13306` 与 Mongo `27018` 执行全量验证）。
- **领域词汇表**：见 [SDC/CONTEXT.md](CONTEXT.md)。
- **历史归档**：2026-11 重构前的全部旧分支快照已封存于 `archive/brownfield-20261129/*` 标签，对应历史 Issue 已标 `archive` 关闭。
