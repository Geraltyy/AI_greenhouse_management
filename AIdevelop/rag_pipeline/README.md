# RAG Ingest 软件包

## 分层结构
- `rag_ingest/domain`：领域模型与配置对象
- `rag_ingest/processing`：分段/切片/关键词生成
- `rag_ingest/infrastructure`：YAML 输入、Embedding 调用、缓存读写、PostgreSQL 持久化
- `rag_ingest/application`：入库编排
- `rag_ingest/cli.py`：命令行入口

## 运行

```bash
python -m rag_ingest.cli --dry-run
```

```bash
python -m rag_ingest.cli
```

## 运行参数配置
- 默认读取 `rag_pipeline/runtime.yaml`
- `file` 支持通配符，例如 `../GreenhouseLibrary/2026.3.20/chunk_data/*.yaml`
- 可选覆盖参数：
  - `--config your_runtime.yaml`
  - `--file ...`

## Embedding 缓存
- 新缓存命名规则：按输入文件所在目录自动生成命名空间
  - 例如文件位于 `.../2026.3.20/chunk_data/*.yaml`，缓存文件名为 `2026.3.20chunk_data`
- 缓存键：`embedding_model + embedding_version + chunk_text_sha256`
- 自动兼容旧缓存：若新命名缓存不存在，会尝试读取旧文件：
  - `{namespace}.embeddings.jsonl`
  - `embeddings.jsonl`

## 重复入库检测
入库前会检查是否已存在有效文档（且已有 active chunk），命中任一条件即跳过：
- `doc_code` 相同
- `source_uri`（源文件路径）相同
- `metadata.ingest_content_sha256`（正文内容哈希）相同

## 批处理统计
CLI 结束后输出：
- `success`：成功入库
- `dry_run`：仅演练未写库
- `skipped_duplicate`：重复文档跳过
- `failed`：处理失败
