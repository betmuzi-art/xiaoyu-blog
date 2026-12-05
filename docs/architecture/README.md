# 架构文档索引

本目录记录 `xiaoyu-blog-plus` 的 **当前状态** 架构模型，不包含目标架构、迁移计划或风险评估。

- 生成方式：`architecture-visualization:system-modeler` + `architecture-visualization:c4model` + `architecture-visualization:graphviz`
- 生成日期：2026-10-20
- 证据范围：代码、Maven 配置、Spring 配置、SQL Schema、前端路由与 API 客户端、README

## 文件说明

| 文件 | 用途 |
| --- | --- |
| `system-context.dsl` | L1 系统上下文：参与者、系统边界、外部系统 |
| `system-model.dsl` | L2 容器视图：两个 SPA、后端服务、MySQL、Redis、本地文件存储 |
| `system-modules.dot` | 后端 Maven 模块编译期依赖图 |
| `article-publish-audit.dot` | 文章发布与审核链路，含待确认点 |
| `system-model.evidence.md` | 节点、关系、行为、假设与未知项的详细证据 |
| `system-model.summary.md` | 面向开发者的架构摘要与阅读顺序 |
| `architecture-understanding.md` | 面向业务理解的业务能力、数据所有权、权限与端到端路径 |

## 查看方式

- Structurizr DSL：使用 Qoder 的 Structurizr DSL 格式查看器打开 `system-context.dsl` 或 `system-model.dsl`。
- Graphviz DOT：使用 Qoder 的 DOT 格式查看器打开 `.dot` 文件；需要静态图片时，在已安装 Graphviz 的环境中执行：

```bash
dot -Tsvg system-modules.dot -o system-modules.svg
dot -Tsvg article-publish-audit.dot -o article-publish-audit.svg
```

## 阅读顺序

1. `system-context.dsl`：先建立系统边界。
2. `system-model.dsl`：再看容器与技术选型。
3. `system-modules.dot`：理解后端模块依赖与修改影响面。
4. `article-publish-audit.dot`：用一条真实业务链路理解内容、审核与成长机制。
5. `system-model.evidence.md`：核对证据与未知项。
6. `architecture-understanding.md`：从业务能力与数据所有权角度复盘。

## 维护规则

- 源文件（`.dsl`、`.dot`）是模型源；预览图片是派生产物。
- 修改架构事实时，先更新 `system-model.evidence.md`，再同步 DSL/DOT 与摘要。
- 推断、假设、未知项必须保留标签，不应为了图形整洁而被省略。
- 部署拓扑、运行时性能、技术债与迁移建议不在本目录范围内。
