# RagTest

纯 Python 的 RAG 测试模块，目标是先验证知识库数据质量，再做检索效果评测，不依赖 Java。

## 用法

在 `AIdevelop` 目录下执行：

```bash
python -m RagTest --only audit
```

```bash
python -m RagTest --only all --top-k 5 --max-cases 30 --output-json ./ragtest-report.json
```

## 能测什么

- YAML 文档结构与字段完整性
- 正文和章节质量
- 基于当前 chunk 规则的分块长度分布
- 重复 `doc_code`、重复标题、重复 chunk
- 纯 Python 直连 PostgreSQL + embedding 接口的检索命中率
- 自动生成标题、标签、作物+章节等测试问题，统计 Hit@K 和 MRR
