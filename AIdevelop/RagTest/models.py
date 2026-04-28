from __future__ import annotations

from dataclasses import dataclass, field
from typing import Any


@dataclass
class Issue:
    severity: str
    code: str
    message: str
    file_path: str = ""
    doc_code: str = ""


@dataclass
class DocumentProfile:
    file_path: str
    doc_code: str
    title: str
    category: str
    tags: list[str]
    sections: list[str]
    chunk_count: int
    chunk_char_lengths: list[int]
    body_chars: int
    metadata: dict[str, Any]


@dataclass
class LoadedDocument:
    file_path: str
    document: dict[str, Any]
    body: str
    sections: list[tuple[str, str]]
    chunks: list[Any]


@dataclass
class AuditSummary:
    source_files: int
    loaded_documents: int
    parse_failed: int
    error_count: int
    warning_count: int
    total_sections: int
    total_chunks: int
    avg_body_chars: float
    avg_chunk_chars: float
    short_chunk_count: int
    long_chunk_count: int
    duplicate_doc_code_count: int
    duplicate_chunk_count: int


@dataclass
class AuditReport:
    summary: AuditSummary
    issues: list[Issue]
    documents: list[DocumentProfile] = field(default_factory=list)


@dataclass
class RetrievalCase:
    case_id: str
    query: str
    expected_doc_code: str
    expected_section: str = ""
    case_type: str = "generic"


@dataclass
class RetrievalHit:
    rank: int
    doc_code: str
    title: str
    section: str
    score: float
    vector_score: float
    lexical_score: float
    chunk_no: int
    preview: str


@dataclass
class RetrievalCaseResult:
    case: RetrievalCase
    doc_hit_rank: int | None
    section_hit_rank: int | None
    hits: list[RetrievalHit]


@dataclass
class RetrievalSummary:
    mode: str
    total_cases: int
    top_k: int
    doc_hit_at_1: float
    doc_hit_at_3: float
    doc_hit_at_k: float
    section_hit_at_1: float
    section_hit_at_3: float
    section_hit_at_k: float
    mrr: float
    missed_cases: int


@dataclass
class RetrievalReport:
    summary: RetrievalSummary
    cases: list[RetrievalCaseResult] = field(default_factory=list)
