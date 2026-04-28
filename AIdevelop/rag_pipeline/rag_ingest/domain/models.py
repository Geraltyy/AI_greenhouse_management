from __future__ import annotations

from dataclasses import dataclass
from pathlib import Path
from typing import Any


@dataclass
class IngestConfig:
    db_url: str
    embedding_api_key: str
    embedding_api_url: str
    embedding_model: str
    embedding_version: str
    min_chunk_chars: int
    target_chunk_chars: int
    max_chunk_chars: int
    overlap_chars: int
    request_timeout_seconds: int
    cache_dir: Path


@dataclass
class ParsedArticle:
    metadata: dict[str, Any]
    body: str


@dataclass
class ChunkRecord:
    section: str
    chunk_text: str
    keywords: str
    quality_score: float
    metadata: dict[str, Any]
