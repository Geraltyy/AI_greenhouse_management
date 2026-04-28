from __future__ import annotations

import json

import requests

from rag_ingest.domain.models import IngestConfig
from rag_ingest.infrastructure.cache_store import make_embedding_cache_key


def embed_texts(texts: list[str], cfg: IngestConfig, cache: dict[str, list[float]]) -> tuple[list[list[float]], list[dict]]:
    vectors: list[list[float]] = [None] * len(texts)  # type: ignore
    missing_index: list[int] = []
    missing_texts: list[str] = []
    missing_keys: list[str] = []
    for idx, text in enumerate(texts):
        key = make_embedding_cache_key(text, cfg.embedding_model, cfg.embedding_version)
        cached = cache.get(key)
        if cached is not None:
            vectors[idx] = cached
            continue
        missing_index.append(idx)
        missing_texts.append(text)
        missing_keys.append(key)
    if not missing_texts:
        return vectors, []
    headers = {
        "Authorization": f"Bearer {cfg.embedding_api_key}",
        "Content-Type": "application/json",
    }
    payload = {"model": cfg.embedding_model, "input": missing_texts}
    response = requests.post(
        cfg.embedding_api_url,
        headers=headers,
        data=json.dumps(payload),
        timeout=cfg.request_timeout_seconds,
    )
    response.raise_for_status()
    data = response.json().get("data", [])
    vectors = [item.get("embedding", []) for item in data]
    if len(data) != len(missing_texts):
        raise ValueError(f"embedding 返回数量异常: 输入{len(missing_texts)} 输出{len(data)}")
    remote_vectors = [item.get("embedding", []) for item in data]
    for vec in remote_vectors:
        if len(vec) != 4096:
            raise ValueError(f"embedding 维度异常，期望4096，实际{len(vec)}")
    cache_rows: list[dict] = []
    for pos, idx in enumerate(missing_index):
        vector = remote_vectors[pos]
        vectors[idx] = vector
        cache_rows.append({"cache_key": missing_keys[pos], "embedding": vector})
    return vectors, cache_rows
