from __future__ import annotations

from datetime import datetime
from pathlib import Path
from typing import Any

import yaml

from rag_ingest.domain.models import ParsedArticle


def parse_yaml_article(path: Path) -> ParsedArticle:
    text = path.read_text(encoding="utf-8")
    marker = "\n---\n"
    if marker not in text:
        raise ValueError(f"{path} 缺少 --- 分隔符")
    front_matter, body = text.split(marker, 1)
    metadata = yaml.safe_load(front_matter) or {}
    if not isinstance(metadata, dict):
        raise ValueError("YAML头部必须为对象")
    return ParsedArticle(metadata=metadata, body=body.strip())


def normalize_document_meta(raw: dict[str, Any]) -> dict[str, Any]:
    required = ["doc_code", "title", "source_type"]
    for key in required:
        if not raw.get(key):
            raise ValueError(f"文档缺少必填字段: {key}")
    if not isinstance(raw.get("tags", []), list):
        raise ValueError("tags 必须是数组")
    if raw.get("published_at"):
        datetime.fromisoformat(str(raw["published_at"]).replace("Z", "+00:00"))
    return raw
