from __future__ import annotations

from statistics import mean

import psycopg
from psycopg.rows import dict_row

from .bootstrap import ensure_rag_pipeline_on_path
from .models import LoadedDocument, RetrievalCase, RetrievalCaseResult, RetrievalHit, RetrievalReport, RetrievalSummary
from .runtime import load_retrieval_config

ensure_rag_pipeline_on_path()

from rag_ingest.infrastructure.cache_store import load_embedding_cache, save_embedding_cache  # noqa: E402
from rag_ingest.infrastructure.embedding_client import embed_texts  # noqa: E402
from rag_ingest.infrastructure.rag_repository import vector_to_pg  # noqa: E402


def _normalize_query(text: str) -> str:
    return " ".join(text.strip().split())


def build_retrieval_cases(documents: list[LoadedDocument], max_sections_per_doc: int = 2, max_cases: int = 0) -> list[RetrievalCase]:
    cases: list[RetrievalCase] = []
    seen_queries: set[tuple[str, str, str]] = set()

    for record in documents:
        doc = record.document
        doc_code = str(doc.get("doc_code", "")).strip()
        title = _normalize_query(str(doc.get("title", "")))
        tags = [str(tag).strip() for tag in doc.get("tags", []) if str(tag).strip()]
        metadata = doc.get("metadata", {}) if isinstance(doc.get("metadata", {}), dict) else {}
        crop = str(metadata.get("crop", "")).strip()
        category = str(doc.get("category", "")).strip()

        raw_cases = [
            ("title", title, ""),
            ("tag_combo", _normalize_query(" ".join(tags[:3])), ""),
            ("crop_category", _normalize_query(f"{crop} {category}".strip()), ""),
        ]
        for index, (section_title, _) in enumerate(record.sections[:max_sections_per_doc], start=1):
            section_query = _normalize_query(f"{crop} {section_title}".strip()) or _normalize_query(section_title)
            raw_cases.append((f"section_{index}", section_query, section_title))

        for case_type, query, expected_section in raw_cases:
            if not query:
                continue
            key = (doc_code, query, expected_section)
            if key in seen_queries:
                continue
            seen_queries.add(key)
            cases.append(
                RetrievalCase(
                    case_id=f"{doc_code}-{len(cases) + 1}",
                    query=query,
                    expected_doc_code=doc_code,
                    expected_section=expected_section,
                    case_type=case_type,
                )
            )
            if max_cases and len(cases) >= max_cases:
                return cases

    return cases


def _select_sql(mode: str) -> str:
    if mode == "vector":
        return """
        SELECT
            d.doc_code,
            d.title,
            COALESCE(c.metadata->>'section', '') AS section,
            c.chunk_no,
            LEFT(c.chunk_text, 160) AS preview,
            (1 - (c.embedding <=> %(query_vector)s::vector)) AS score,
            (1 - (c.embedding <=> %(query_vector)s::vector)) AS vector_score,
            0.0 AS lexical_score
        FROM rag.kb_chunk c
        JOIN rag.kb_document d ON d.id = c.document_id
        WHERE c.status = 'active'
          AND d.status = 'active'
          AND c.embedding IS NOT NULL
          AND c.embedding_model = %(embedding_model)s
          AND c.embedding_version = %(embedding_version)s
        ORDER BY c.embedding <=> %(query_vector)s::vector
        LIMIT %(top_k)s
        """
    return """
    WITH params AS (
        SELECT plainto_tsquery('jiebacfg', %(query_text)s) AS tsq
    )
    SELECT
        d.doc_code,
        d.title,
        COALESCE(c.metadata->>'section', '') AS section,
        c.chunk_no,
        LEFT(c.chunk_text, 160) AS preview,
        ((1 - (c.embedding <=> %(query_vector)s::vector)) * 0.85 + LEAST(ts_rank_cd(c.fts, params.tsq), 1.0) * 0.15) AS score,
        (1 - (c.embedding <=> %(query_vector)s::vector)) AS vector_score,
        ts_rank_cd(c.fts, params.tsq) AS lexical_score
    FROM rag.kb_chunk c
    JOIN rag.kb_document d ON d.id = c.document_id
    CROSS JOIN params
    WHERE c.status = 'active'
      AND d.status = 'active'
      AND c.embedding IS NOT NULL
      AND c.embedding_model = %(embedding_model)s
      AND c.embedding_version = %(embedding_version)s
    ORDER BY score DESC, vector_score DESC
    LIMIT %(top_k)s
    """


def run_retrieval_evaluation(
    documents: list[LoadedDocument],
    config_path: str = "",
    top_k: int = 5,
    max_cases: int = 0,
    mode: str = "hybrid",
    max_sections_per_doc: int = 2,
) -> RetrievalReport:
    if not documents:
        raise ValueError("no documents available for retrieval evaluation")

    cfg = load_retrieval_config(config_path)
    cases = build_retrieval_cases(documents, max_sections_per_doc=max_sections_per_doc, max_cases=max_cases)
    if not cases:
        raise ValueError("no retrieval cases were generated")

    cache_path = cfg.cache_dir / "ragtest_query.embeddings.jsonl"
    cache = load_embedding_cache(cache_path)
    vectors, new_rows = embed_texts([case.query for case in cases], cfg, cache)
    for row in new_rows:
        save_embedding_cache(cache_path, row)

    sql = _select_sql(mode)
    case_results: list[RetrievalCaseResult] = []

    with psycopg.connect(cfg.db_url, row_factory=dict_row) as conn:
        with conn.cursor() as cur:
            for case, vector in zip(cases, vectors):
                cur.execute(
                    sql,
                    {
                        "query_text": case.query,
                        "query_vector": vector_to_pg(vector),
                        "embedding_model": cfg.embedding_model,
                        "embedding_version": cfg.embedding_version,
                        "top_k": top_k,
                    },
                )
                rows = cur.fetchall()
                hits: list[RetrievalHit] = []
                doc_hit_rank = None
                section_hit_rank = None
                for rank, row in enumerate(rows, start=1):
                    hit = RetrievalHit(
                        rank=rank,
                        doc_code=str(row["doc_code"]),
                        title=str(row["title"]),
                        section=str(row["section"]),
                        score=float(row["score"]),
                        vector_score=float(row["vector_score"]),
                        lexical_score=float(row["lexical_score"]),
                        chunk_no=int(row["chunk_no"]),
                        preview=str(row["preview"]),
                    )
                    hits.append(hit)
                    if doc_hit_rank is None and hit.doc_code == case.expected_doc_code:
                        doc_hit_rank = rank
                    if (
                        case.expected_section
                        and section_hit_rank is None
                        and hit.doc_code == case.expected_doc_code
                        and hit.section == case.expected_section
                    ):
                        section_hit_rank = rank
                case_results.append(
                    RetrievalCaseResult(
                        case=case,
                        doc_hit_rank=doc_hit_rank,
                        section_hit_rank=section_hit_rank,
                        hits=hits,
                    )
                )

    total_cases = len(case_results)
    doc_ranks = [result.doc_hit_rank for result in case_results if result.doc_hit_rank is not None]
    section_cases = [result for result in case_results if result.case.expected_section]
    section_ranks = [result.section_hit_rank for result in section_cases if result.section_hit_rank is not None]

    summary = RetrievalSummary(
        mode=mode,
        total_cases=total_cases,
        top_k=top_k,
        doc_hit_at_1=round(sum(1 for rank in doc_ranks if rank == 1) / total_cases, 4),
        doc_hit_at_3=round(sum(1 for rank in doc_ranks if rank is not None and rank <= 3) / total_cases, 4),
        doc_hit_at_k=round(sum(1 for rank in doc_ranks if rank is not None and rank <= top_k) / total_cases, 4),
        section_hit_at_1=round(sum(1 for rank in section_ranks if rank == 1) / len(section_cases), 4) if section_cases else 0.0,
        section_hit_at_3=round(sum(1 for rank in section_ranks if rank is not None and rank <= 3) / len(section_cases), 4)
        if section_cases
        else 0.0,
        section_hit_at_k=round(sum(1 for rank in section_ranks if rank is not None and rank <= top_k) / len(section_cases), 4)
        if section_cases
        else 0.0,
        mrr=round(mean(1.0 / rank for rank in doc_ranks), 4) if doc_ranks else 0.0,
        missed_cases=sum(1 for result in case_results if result.doc_hit_rank is None),
    )
    return RetrievalReport(summary=summary, cases=case_results)
