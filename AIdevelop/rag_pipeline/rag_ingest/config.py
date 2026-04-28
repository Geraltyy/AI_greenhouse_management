from __future__ import annotations

import argparse
import glob
import os
from pathlib import Path

import yaml

from rag_ingest.domain.models import IngestConfig


DEFAULT_RUNTIME_CONFIG = Path(__file__).resolve().parents[1] / "runtime.yaml"


def _read_runtime_config(path: Path) -> dict:
    if not path.exists():
        return {}
    content = yaml.safe_load(path.read_text(encoding="utf-8")) or {}
    if not isinstance(content, dict):
        raise ValueError(f"运行配置文件格式错误: {path}")
    return content


def _pick(cli_value: str, file_value: object, env_name: str, default: str) -> str:
    if cli_value:
        return cli_value
    if isinstance(file_value, str) and file_value:
        return file_value
    return os.getenv(env_name, default)


def _pick_int(file_value: object, env_name: str, default: int) -> int:
    if isinstance(file_value, int):
        return file_value
    env_value = os.getenv(env_name)
    if env_value is None or env_value == "":
        return default
    return int(env_value)


def resolve_runtime_config_path(args: argparse.Namespace) -> Path:
    if args.config:
        return Path(args.config).expanduser().resolve()
    env_path = os.getenv("RAG_RUNTIME_CONFIG", "")
    if env_path:
        return Path(env_path).expanduser().resolve()
    return DEFAULT_RUNTIME_CONFIG


def resolve_input_files(args: argparse.Namespace) -> list[Path]:
    config_path = resolve_runtime_config_path(args)
    runtime_cfg = _read_runtime_config(config_path)
    raw = ""
    if args.file:
        raw = str(args.file).strip()
    else:
        file_value = runtime_cfg.get("file", "")
        if isinstance(file_value, str):
            raw = file_value.strip()
    if raw:
        expanded = Path(raw).expanduser()
        pattern = str(expanded if expanded.is_absolute() else (config_path.parent / expanded))
        matched = sorted(Path(p).resolve() for p in glob.glob(pattern))
        if matched:
            return matched
        single = Path(pattern).resolve()
        if single.exists() and single.is_file():
            return [single]
        raise ValueError(f"未找到输入文件: {raw}")
    raise ValueError("缺少输入文件，请在 runtime.yaml 设置 file 或使用 --file")


def load_config(args: argparse.Namespace) -> IngestConfig:
    runtime_path = resolve_runtime_config_path(args)
    runtime_cfg = _read_runtime_config(runtime_path)
    db_url = _pick(args.db_url, runtime_cfg.get("db_url"), "RAG_DATABASE_URL", "")
    embedding_api_key = _pick(args.embedding_api_key, runtime_cfg.get("embedding_api_key"), "EMBEDDING_API_KEY", "")
    embedding_api_url = _pick(
        args.embedding_api_url,
        runtime_cfg.get("embedding_api_url"),
        "EMBEDDING_API_URL",
        "https://api.siliconflow.cn/v1/embeddings",
    )
    embedding_model = _pick(args.embedding_model, runtime_cfg.get("embedding_model"), "EMBEDDING_MODEL", "Qwen/Qwen3-Embedding-8B")
    embedding_version = _pick(args.embedding_version, runtime_cfg.get("embedding_version"), "EMBEDDING_VERSION", "v1")
    min_chunk_chars = _pick_int(runtime_cfg.get("min_chunk_chars"), "MIN_CHUNK_CHARS", 150)
    target_chunk_chars = _pick_int(runtime_cfg.get("target_chunk_chars"), "TARGET_CHUNK_CHARS", 300)
    max_chunk_chars = _pick_int(runtime_cfg.get("max_chunk_chars"), "MAX_CHUNK_CHARS", 450)
    overlap_chars = _pick_int(runtime_cfg.get("overlap_chars"), "OVERLAP_CHARS", 40)
    request_timeout_seconds = _pick_int(runtime_cfg.get("request_timeout_seconds"), "REQUEST_TIMEOUT_SECONDS", 60)
    cache_raw = _pick(args.cache_dir, runtime_cfg.get("cache_dir"), "EMBEDDING_CACHE_DIR", str(Path(__file__).parent / "cache"))
    cache_dir = Path(cache_raw)
    if not cache_dir.is_absolute():
        cache_dir = (runtime_path.parent / cache_dir).resolve()
    if not db_url:
        raise ValueError("缺少数据库连接，请在 runtime.yaml 配置 db_url 或设置 RAG_DATABASE_URL")
    if not embedding_api_key:
        raise ValueError("缺少 embedding API Key，请在 runtime.yaml 配置 embedding_api_key 或设置 EMBEDDING_API_KEY")
    return IngestConfig(
        db_url=db_url,
        embedding_api_key=embedding_api_key,
        embedding_api_url=embedding_api_url,
        embedding_model=embedding_model,
        embedding_version=embedding_version,
        min_chunk_chars=min_chunk_chars,
        target_chunk_chars=target_chunk_chars,
        max_chunk_chars=max_chunk_chars,
        overlap_chars=overlap_chars,
        request_timeout_seconds=request_timeout_seconds,
        cache_dir=cache_dir,
    )
