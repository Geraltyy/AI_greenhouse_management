-- =====================================================================
-- RAG 知识库 PostgreSQL + pgvector 生产级 Schema（农业领域中文知识库）
-- =====================================================================
--
-- 项目背景：
--   - 面向农业种植、病害防治、施肥技术、操作规范等领域的 RAG 知识库
--   - 主要服务中文文档，支持向量检索 + 混合检索（向量 + 全文）
--   - 项目非长期维护型，数据导入可能集中在少数几个月（爆发式增长）
--   - 预计 chunk 规模：短期百万级，暂不考虑亿级
--
-- 设计核心思路与取舍：
--   1. kb_chunk 表采用 HASH 分区（16 个分区，分区键 = document_id）
--      - 原因：数据时间分布极不均匀，按 created_at 范围分区会导致严重热分区
--      - HASH 分区强制均匀分布，避免写入/查询热点，提高并发和维护效率
--      - 分区数 16：起步值，规划开销小（<1ms），后期可扩展到 32/64
--      - document_id 作为分区键：数值分布均匀、查询与关联一致性更好
--      - created_at 字段保留，用于后期按时间过滤、统计、归档（不用于分区键）
--
--   2. 向量索引：HNSW + 部分索引（只索引 status='active' AND embedding IS NOT NULL）
--      - 节省 30-50% 索引空间 + 加速查询
--      - 索引建在主表上，PostgreSQL 自动递归到每个分区创建本地 HNSW
--
--   3. 全文检索（FTS）：
--      - 使用 pg_jieba（jiebacfg）+ GIN + pg_trgm（模糊匹配兜底）
--      - 优先中文分词召回，保留 trigram 处理错别字/简称/弱语义匹配
--
--   4. 删除策略：
--      - 全部采用软删除（status = 'deleted'）
--      - 物理删除由后端业务代码定时/手动执行（不使用 pg_cron 或数据库定时任务）
--      - 理由：避免数据库层自动操作导致误删、审计困难、意外数据丢失
--
--   5. 数据保留原则：
--      - 农业知识具有长期价值，原则上永久保留历史数据
--      - 无自动过期/清理机制
--
--   6. 其他关键设计：
--      - 所有表均有 updated_at + 触发器（自动维护最后修改时间）
--      - kb_ingest_task 表加计数约束（防脏数据）
--      - 触发器、索引、约束全部使用 IF NOT EXISTS / DROP IF EXISTS，支持重复执行
--
-- 使用建议：
--   - 容器镜像：pgvector/pgvector:pg16 或更高
--   - 后续优化方向：
--     - 加 BRIN 索引 on created_at（加速时间范围过滤）
--     - 升级 FTS 到中文分词
--     - 高并发时监控分区均衡性 & 考虑扩展分区数
--     - 混合检索 SQL 示例：向量 + ts_rank + rerank
--
-- =====================================================================

-- 1) 扩展（必须先装）
CREATE EXTENSION IF NOT EXISTS vector;
CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE EXTENSION IF NOT EXISTS pg_jieba;

-- 2) Schema
CREATE SCHEMA IF NOT EXISTS rag;

-- 3) 自动更新 updated_at 函数（全局共用）
CREATE OR REPLACE FUNCTION rag.update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- 4) 文档主表（不分区）
CREATE TABLE IF NOT EXISTS rag.kb_document (
    id BIGSERIAL PRIMARY KEY,
    doc_code VARCHAR(128) NOT NULL UNIQUE,
    title VARCHAR(500) NOT NULL,
    source_type VARCHAR(50) NOT NULL,
    source_uri TEXT,
    category VARCHAR(100),
    tags TEXT[],
    language VARCHAR(20) DEFAULT 'zh-CN',
    version_no INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'active',
    published_at TIMESTAMPTZ,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_kb_document_status CHECK (status IN ('active', 'inactive', 'deleted'))
);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_trigger
        WHERE tgname = 'trigger_kb_document_updated_at'
          AND tgrelid = 'rag.kb_document'::regclass
    ) THEN
        CREATE TRIGGER trigger_kb_document_updated_at
            BEFORE UPDATE ON rag.kb_document
            FOR EACH ROW EXECUTE FUNCTION rag.update_updated_at_column();
    END IF;
END $$;

-- 5) 切片表 → HASH 分区（16 个分区，键：document_id）
CREATE TABLE IF NOT EXISTS rag.kb_chunk (
    id BIGSERIAL,
    document_id BIGINT NOT NULL REFERENCES rag.kb_document(id) ON DELETE CASCADE,
    chunk_no INTEGER NOT NULL,
    chunk_text TEXT NOT NULL,
    chunk_tokens INTEGER,
    keywords TEXT,
    embedding VECTOR(4096),
    embedding_model VARCHAR(100) NOT NULL,
    embedding_version VARCHAR(50) NOT NULL DEFAULT 'v1',
    quality_score NUMERIC(6,4) NOT NULL DEFAULT 0.0000,
    status VARCHAR(20) NOT NULL DEFAULT 'active',
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    -- 分区约束 & 唯一约束（分区表 UNIQUE 需包含分区键）
		CONSTRAINT uq_kb_chunk_doc_chunk UNIQUE (document_id, chunk_no),
    CONSTRAINT ck_kb_chunk_status CHECK (status IN ('active', 'inactive'))
) PARTITION BY HASH (document_id);

-- 创建 16 个子分区（均匀分布，MODULUS 16）
DO $$
BEGIN
    FOR i IN 0..15 LOOP
        EXECUTE format('
            CREATE TABLE IF NOT EXISTS rag.kb_chunk_p%s 
            PARTITION OF rag.kb_chunk 
            FOR VALUES WITH (MODULUS 16, REMAINDER %s);
        ', i, i);
    END LOOP;
END $$;

-- 分区表触发器（在主表上定义，自动应用到所有分区）
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_trigger
        WHERE tgname = 'trigger_kb_chunk_updated_at'
          AND tgrelid = 'rag.kb_chunk'::regclass
    ) THEN
        CREATE TRIGGER trigger_kb_chunk_updated_at
            BEFORE UPDATE ON rag.kb_chunk
            FOR EACH ROW EXECUTE FUNCTION rag.update_updated_at_column();
    END IF;
END $$;

-- 6) FTS（中文分词：pg_jieba/jiebacfg）
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_ts_config
        WHERE cfgname = 'jiebacfg'
    ) THEN
        RAISE EXCEPTION '缺少文本检索配置 jiebacfg，请确认 pg_jieba 扩展安装成功';
    END IF;
END $$;

ALTER TABLE rag.kb_chunk
ADD COLUMN IF NOT EXISTS fts tsvector
GENERATED ALWAYS AS (
    to_tsvector('jiebacfg', coalesce(keywords, '') || ' ' || coalesce(chunk_text, ''))
) STORED;

-- 7) 入库任务表（不分区）
CREATE TABLE IF NOT EXISTS rag.kb_ingest_task (
    id BIGSERIAL PRIMARY KEY,
    task_type VARCHAR(30) NOT NULL,
    source_type VARCHAR(50) NOT NULL,
    source_uri TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'pending',
    total_docs INTEGER NOT NULL DEFAULT 0,
    success_docs INTEGER NOT NULL DEFAULT 0,
    failed_docs INTEGER NOT NULL DEFAULT 0,
    error_message TEXT,
    started_at TIMESTAMPTZ,
    finished_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_kb_ingest_task_status CHECK (status IN ('pending', 'running', 'success', 'failed'))
);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_trigger
        WHERE tgname = 'trigger_kb_ingest_task_updated_at'
          AND tgrelid = 'rag.kb_ingest_task'::regclass
    ) THEN
        CREATE TRIGGER trigger_kb_ingest_task_updated_at
            BEFORE UPDATE ON rag.kb_ingest_task
            FOR EACH ROW EXECUTE FUNCTION rag.update_updated_at_column();
    END IF;
END $$;

-- =========================
-- 索引（生产推荐配置）
-- =========================
-- 文档表索引
CREATE INDEX IF NOT EXISTS idx_kb_document_status ON rag.kb_document(status);
CREATE INDEX IF NOT EXISTS idx_kb_document_category ON rag.kb_document(category);
CREATE INDEX IF NOT EXISTS idx_kb_document_updated_at ON rag.kb_document(updated_at DESC);
CREATE INDEX IF NOT EXISTS idx_kb_document_status_category_updated
    ON rag.kb_document(status, category, updated_at DESC);

-- 切片表常规索引（在主表上创建，PostgreSQL 会递归到分区）
CREATE INDEX IF NOT EXISTS idx_kb_chunk_document_id ON rag.kb_chunk(document_id);
CREATE INDEX IF NOT EXISTS idx_kb_chunk_status ON rag.kb_chunk(status);
CREATE INDEX IF NOT EXISTS idx_kb_chunk_model_ver ON rag.kb_chunk(embedding_model, embedding_version);

-- 全文检索 + 模糊匹配
DROP INDEX IF EXISTS rag.idx_kb_chunk_fts_gin;
CREATE INDEX idx_kb_chunk_fts_gin
    ON rag.kb_chunk USING GIN (fts)
    WHERE status = 'active';
CREATE INDEX IF NOT EXISTS idx_kb_chunk_text_trgm ON rag.kb_chunk USING GIN (chunk_text gin_trgm_ops);

-- 向量 HNSW 部分索引（在主表上创建，自动递归到每个分区创建本地 HNSW 索引）
-- 只索引活跃 + 有向量的 chunk，省空间 + 更快
DROP INDEX IF EXISTS rag.idx_kb_chunk_embedding_hnsw;
CREATE INDEX idx_kb_chunk_embedding_hnsw
ON rag.kb_chunk
USING hnsw (embedding vector_cosine_ops)
WITH (m = 16, ef_construction = 200)
WHERE status = 'active' AND embedding IS NOT NULL;

-- 任务表索引
CREATE INDEX IF NOT EXISTS idx_kb_ingest_task_status_created
    ON rag.kb_ingest_task(status, created_at DESC);

-- =========================
-- 生产优化补丁（数据完整性）
-- =========================
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'ck_kb_ingest_task_counts_nonnegative'
          AND conrelid = 'rag.kb_ingest_task'::regclass
    ) THEN
        ALTER TABLE rag.kb_ingest_task
            ADD CONSTRAINT ck_kb_ingest_task_counts_nonnegative
            CHECK (total_docs >= 0 AND success_docs >= 0 AND failed_docs >= 0);
    END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'ck_kb_ingest_task_counts_consistent'
          AND conrelid = 'rag.kb_ingest_task'::regclass
    ) THEN
        ALTER TABLE rag.kb_ingest_task
            ADD CONSTRAINT ck_kb_ingest_task_counts_consistent
            CHECK (success_docs + failed_docs <= total_docs);
    END IF;
END $$;
