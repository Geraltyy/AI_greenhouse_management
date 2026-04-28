from __future__ import annotations

import json
from typing import Any

import psycopg

from rag_ingest.domain.models import ChunkRecord, IngestConfig


def vector_to_pg(value: list[float]) -> str:
    return "[" + ",".join(f"{x:.12g}" for x in value) + "]"


def is_document_already_ingested(cur: psycopg.Cursor[Any], doc_code: str) -> bool:
    cur.execute(
        """
        SELECT EXISTS (
            SELECT 1
            FROM rag.kb_document d
            WHERE d.doc_code = %s
              AND d.status = 'active'
              AND EXISTS (
                  SELECT 1
                  FROM rag.kb_chunk c
                  WHERE c.document_id = d.id
                    AND c.status = 'active'
              )
        )
        """,
        (doc_code,),
    )
    row = cur.fetchone()
    return bool(row[0]) if row else False


def detect_duplicate_document(
    cur: psycopg.Cursor[Any],
    doc_code: str,
    source_uri: str | None = None,
    content_hash: str | None = None,
) -> str | None:
    checks: list[tuple[str, str, tuple[Any, ...]]] = [
        ("doc_code", "d.doc_code = %s", (doc_code,)),
    ]
    if source_uri:
        checks.append(("source_uri", "d.source_uri = %s", (source_uri,)))
    if content_hash:
        checks.append(("content_hash", "d.metadata->>'ingest_content_sha256' = %s", (content_hash,)))

    for reason, where_clause, params in checks:
        cur.execute(
            f"""
            SELECT 1
            FROM rag.kb_document d
            WHERE d.status = 'active'
              AND {where_clause}
              AND EXISTS (
                  SELECT 1
                  FROM rag.kb_chunk c
                  WHERE c.document_id = d.id
                    AND c.status = 'active'
              )
            LIMIT 1
            """,
            params,
        )
        if cur.fetchone():
            return reason
    return None


def create_ingest_task(cur: psycopg.Cursor[Any], source_uri: str | None) -> int:
    cur.execute(
        """
        INSERT INTO rag.kb_ingest_task (
            task_type, source_type, source_uri, status, total_docs, success_docs, failed_docs, started_at
        ) VALUES (
            'yaml_ingest', 'yaml_file', %s, 'running', 1, 0, 0, NOW()
        ) RETURNING id
        """,
        (source_uri,),
    )
    row = cur.fetchone()
    if not row:
        raise RuntimeError("无法创建 ingest_task")
    return int(row[0])


def finish_ingest_task(cur: psycopg.Cursor[Any], task_id: int, success: bool, error_message: str | None = None) -> None:
    cur.execute(
        """
        UPDATE rag.kb_ingest_task
        SET status = %s,
            success_docs = %s,
            failed_docs = %s,
            error_message = %s,
            finished_at = NOW()
        WHERE id = %s
        """,
        ("success" if success else "failed", 1 if success else 0, 0 if success else 1, error_message, task_id),
    )


def upsert_document(cur: psycopg.Cursor[Any], doc: dict[str, Any]) -> int:
    cur.execute(
        """
        INSERT INTO rag.kb_document (
            doc_code, title, source_type, source_uri, category, tags, language, version_no, status, published_at, metadata
        ) VALUES (
            %(doc_code)s, %(title)s, %(source_type)s, %(source_uri)s, %(category)s, %(tags)s, %(language)s, %(version_no)s, 'active', %(published_at)s, %(metadata)s::jsonb
        )
        ON CONFLICT (doc_code) DO UPDATE SET
            title = EXCLUDED.title,
            source_type = EXCLUDED.source_type,
            source_uri = EXCLUDED.source_uri,
            category = EXCLUDED.category,
            tags = EXCLUDED.tags,
            language = EXCLUDED.language,
            version_no = EXCLUDED.version_no,
            published_at = EXCLUDED.published_at,
            metadata = EXCLUDED.metadata,
            status = 'active'
        RETURNING id
        """,
        {
            "doc_code": doc["doc_code"],
            "title": doc["title"],
            "source_type": doc["source_type"],
            "source_uri": doc.get("source_uri"),
            "category": doc.get("category"),
            "tags": doc.get("tags"),
            "language": doc.get("language", "zh-CN"),
            "version_no": doc.get("version_no", 1),
            "published_at": doc.get("published_at"),
            "metadata": json.dumps(doc.get("metadata", {}), ensure_ascii=False),
        },
    )
    row = cur.fetchone()
    if not row:
        raise RuntimeError("无法获取 document_id")
    return int(row[0])


def next_chunk_no(cur: psycopg.Cursor[Any], document_id: int) -> int:
    cur.execute("SELECT COALESCE(MAX(chunk_no), 0) FROM rag.kb_chunk WHERE document_id = %s", (document_id,))
    row = cur.fetchone()
    return int(row[0] or 0)


def upsert_chunk(
    cur: psycopg.Cursor[Any],
    document_id: int,
    chunk_no: int,
    chunk: ChunkRecord,
    vector: list[float],
    cfg: IngestConfig,
) -> None:
    cur.execute(
        """
        INSERT INTO rag.kb_chunk (
            document_id, chunk_no, chunk_text, chunk_tokens, keywords, embedding, embedding_model, embedding_version, quality_score, status, metadata
        ) VALUES (
            %(document_id)s, %(chunk_no)s, %(chunk_text)s, %(chunk_tokens)s, %(keywords)s, %(embedding)s::vector, %(embedding_model)s, %(embedding_version)s, %(quality_score)s, 'active', %(metadata)s::jsonb
        )
        ON CONFLICT (document_id, chunk_no) DO UPDATE SET
            chunk_text = EXCLUDED.chunk_text,
            chunk_tokens = EXCLUDED.chunk_tokens,
            keywords = EXCLUDED.keywords,
            embedding = EXCLUDED.embedding,
            embedding_model = EXCLUDED.embedding_model,
            embedding_version = EXCLUDED.embedding_version,
            quality_score = EXCLUDED.quality_score,
            status = 'active',
            metadata = EXCLUDED.metadata
        """,
        {
            "document_id": document_id,
            "chunk_no": chunk_no,
            "chunk_text": chunk.chunk_text,
            "chunk_tokens": len(chunk.chunk_text),
            "keywords": chunk.keywords,
            "embedding": vector_to_pg(vector),
            "embedding_model": cfg.embedding_model,
            "embedding_version": cfg.embedding_version,
            "quality_score": chunk.quality_score,
            "metadata": json.dumps(chunk.metadata, ensure_ascii=False),
        },
    )
