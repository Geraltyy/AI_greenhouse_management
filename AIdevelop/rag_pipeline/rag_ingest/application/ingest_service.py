from __future__ import annotations

import hashlib
from pathlib import Path

import psycopg

from rag_ingest.domain.models import IngestConfig
from rag_ingest.infrastructure.cache_store import (
    build_cache_file_path,
    build_legacy_cache_file_paths,
    load_embedding_cache,
    make_embedding_cache_key,
    save_embedding_cache,
)
from rag_ingest.infrastructure.embedding_client import embed_texts
from rag_ingest.infrastructure.rag_repository import (
    create_ingest_task,
    detect_duplicate_document,
    finish_ingest_task,
    next_chunk_no,
    upsert_chunk,
    upsert_document,
)
from rag_ingest.infrastructure.yaml_source import normalize_document_meta, parse_yaml_article
from rag_ingest.processing.chunking import make_chunks


def run_ingest(file_path: Path, cfg: IngestConfig, dry_run: bool) -> str:
    article = parse_yaml_article(file_path)
    document = normalize_document_meta(article.metadata)

    body_hash = hashlib.sha256(article.body.encode("utf-8")).hexdigest()
    source_uri = str(file_path.resolve())
    document.setdefault("source_uri", source_uri)

    metadata = document.get("metadata")
    if not isinstance(metadata, dict):
        metadata = {}
    metadata["ingest_content_sha256"] = body_hash
    metadata["ingest_source_file"] = source_uri
    document["metadata"] = metadata

    if not dry_run:
        with psycopg.connect(cfg.db_url) as conn:
            with conn.cursor() as cur:
                duplicate_reason = detect_duplicate_document(
                    cur,
                    document["doc_code"],
                    source_uri=document.get("source_uri"),
                    content_hash=body_hash,
                )
                if duplicate_reason:
                    print(f"Skip duplicate document: {document['doc_code']} (reason: {duplicate_reason})")
                    return "skipped_duplicate"

    chunks = make_chunks(document, article.body, cfg)
    cache_path = build_cache_file_path(cfg.cache_dir, file_path)
    cache = load_embedding_cache(cache_path)

    if not cache:
        for legacy_path in build_legacy_cache_file_paths(cfg.cache_dir, file_path):
            if legacy_path.exists():
                cache = load_embedding_cache(legacy_path)
                if cache:
                    print(f"Load legacy cache file: {legacy_path.name}")
                    break

    texts = [chunk.chunk_text for chunk in chunks]
    expected_keys = {make_embedding_cache_key(text, cfg.embedding_model, cfg.embedding_version) for text in texts}
    cache_hit_count = sum(1 for key in expected_keys if key in cache)
    vectors, new_cache_rows = embed_texts(texts, cfg, cache)

    for row in new_cache_rows:
        save_embedding_cache(cache_path, row)

    print(f"Embedding cache hit: {cache_hit_count}/{len(texts)}, new requests: {len(new_cache_rows)}")

    if dry_run:
        print(f"[DRY RUN] document={document['doc_code']} chunks={len(chunks)} (database write skipped)")
        return "dry_run"

    with psycopg.connect(cfg.db_url) as conn:
        with conn.cursor() as cur:
            task_id = create_ingest_task(cur, str(file_path))
            try:
                document_id = upsert_document(cur, document)
                start_no = next_chunk_no(cur, document_id)
                for i, chunk in enumerate(chunks, start=1):
                    upsert_chunk(cur, document_id, start_no + i, chunk, vectors[i - 1], cfg)
                finish_ingest_task(cur, task_id, True, None)
                conn.commit()
                print(f"Ingest success: doc_code={document['doc_code']} document_id={document_id} chunks={len(chunks)}")
                return "success"
            except Exception as exc:
                finish_ingest_task(cur, task_id, False, str(exc))
                conn.commit()
                raise
