from __future__ import annotations

import hashlib
import json
import re
from pathlib import Path
from typing import Any


def make_embedding_cache_key(text: str, embedding_model: str, embedding_version: str) -> str:
    digest = hashlib.sha256(text.encode("utf-8")).hexdigest()
    return f"{embedding_model}:{embedding_version}:{digest}"


def build_cache_file_path(cache_dir: Path, source_file: Path) -> Path:
    parent_name = source_file.parent.name
    upper_name = source_file.parent.parent.name if source_file.parent.parent != source_file.parent else ""
    raw_namespace = f"{upper_name}{parent_name}" if upper_name else parent_name
    namespace = re.sub(r"[^\w.\-]+", "_", raw_namespace).strip("_")
    if not namespace:
        namespace = "default"
    return cache_dir / namespace


def build_legacy_cache_file_paths(cache_dir: Path, source_file: Path) -> list[Path]:
    parent_name = source_file.parent.name
    upper_name = source_file.parent.parent.name if source_file.parent.parent != source_file.parent else ""
    raw_namespace = f"{upper_name}{parent_name}" if upper_name else parent_name
    namespace = re.sub(r"[^\w.\-]+", "_", raw_namespace).strip("_")
    if not namespace:
        namespace = "default"
    return [
        cache_dir / f"{namespace}.embeddings.jsonl",
        cache_dir / "embeddings.jsonl",
    ]


def load_embedding_cache(path: Path) -> dict[str, list[float]]:
    if not path.exists():
        return {}
    result: dict[str, list[float]] = {}
    with path.open("r", encoding="utf-8") as file:
        for raw in file:
            line = raw.strip()
            if not line:
                continue
            try:
                row = json.loads(line)
            except json.JSONDecodeError:
                continue
            key = row.get("cache_key")
            embedding = row.get("embedding")
            if not isinstance(key, str) or not isinstance(embedding, list):
                continue
            if len(embedding) != 4096:
                continue
            result[key] = embedding
    return result


def save_embedding_cache(path: Path, payload: dict[str, Any]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("a", encoding="utf-8") as file:
        file.write(json.dumps(payload, ensure_ascii=False) + "\n")
