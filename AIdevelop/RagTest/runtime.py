from __future__ import annotations

import glob
from pathlib import Path
from types import SimpleNamespace
from typing import Any

import yaml

from .bootstrap import ensure_rag_pipeline_on_path

ensure_rag_pipeline_on_path()

from rag_ingest.config import load_config as load_ingest_config  # noqa: E402
from rag_ingest.domain.models import IngestConfig  # noqa: E402


DEFAULT_RUNTIME_CONFIG = Path(__file__).resolve().parents[1] / "rag_pipeline" / "runtime.yaml"


def load_runtime_yaml(config_path: str = "") -> tuple[Path, dict[str, Any]]:
    runtime_path = Path(config_path).expanduser().resolve() if config_path else DEFAULT_RUNTIME_CONFIG.resolve()
    if not runtime_path.exists():
        raise FileNotFoundError(f"runtime config not found: {runtime_path}")
    payload = yaml.safe_load(runtime_path.read_text(encoding="utf-8")) or {}
    if not isinstance(payload, dict):
        raise ValueError(f"runtime config must be a mapping: {runtime_path}")
    return runtime_path, payload


def resolve_source_files(config_path: str = "", file_pattern: str = "") -> tuple[Path, dict[str, Any], list[Path]]:
    runtime_path, runtime_cfg = load_runtime_yaml(config_path)
    raw_pattern = file_pattern.strip() if file_pattern else str(runtime_cfg.get("file", "")).strip()
    if not raw_pattern:
        raise ValueError("no input file pattern configured; set file in runtime.yaml or pass --file")
    expanded = Path(raw_pattern).expanduser()
    pattern = str(expanded if expanded.is_absolute() else (runtime_path.parent / expanded))
    matched = sorted(Path(path).resolve() for path in glob.glob(pattern))
    if matched:
        return runtime_path, runtime_cfg, matched
    single = Path(pattern).resolve()
    if single.exists() and single.is_file():
        return runtime_path, runtime_cfg, [single]
    raise FileNotFoundError(f"no input files matched: {raw_pattern}")


def build_chunking_config(runtime_cfg: dict[str, Any], runtime_path: Path | None = None) -> IngestConfig:
    base_dir = runtime_path.parent if runtime_path else DEFAULT_RUNTIME_CONFIG.parent
    cache_dir_raw = Path(runtime_cfg.get("cache_dir", "./cache")).expanduser()
    cache_dir = cache_dir_raw if cache_dir_raw.is_absolute() else (base_dir / cache_dir_raw).resolve()
    return IngestConfig(
        db_url=str(runtime_cfg.get("db_url", "")),
        embedding_api_key=str(runtime_cfg.get("embedding_api_key", "audit-only")),
        embedding_api_url=str(runtime_cfg.get("embedding_api_url", "https://api.siliconflow.cn/v1/embeddings")),
        embedding_model=str(runtime_cfg.get("embedding_model", "Qwen/Qwen3-Embedding-8B")),
        embedding_version=str(runtime_cfg.get("embedding_version", "v1")),
        min_chunk_chars=int(runtime_cfg.get("min_chunk_chars", 150)),
        target_chunk_chars=int(runtime_cfg.get("target_chunk_chars", 300)),
        max_chunk_chars=int(runtime_cfg.get("max_chunk_chars", 450)),
        overlap_chars=int(runtime_cfg.get("overlap_chars", 40)),
        request_timeout_seconds=int(runtime_cfg.get("request_timeout_seconds", 60)),
        cache_dir=cache_dir,
    )


def load_retrieval_config(config_path: str = "") -> IngestConfig:
    args = SimpleNamespace(
        config=config_path,
        file="",
        db_url="",
        embedding_api_key="",
        embedding_api_url="",
        embedding_model="",
        embedding_version="",
        cache_dir="",
    )
    return load_ingest_config(args)
