from __future__ import annotations

import re
from typing import Any

from rag_ingest.domain.models import ChunkRecord, IngestConfig


def parse_sections(body: str) -> list[tuple[str, str]]:
    lines = [line.rstrip() for line in body.splitlines()]
    sections: list[tuple[str, str]] = []
    current_title = ""
    buffer: list[str] = []
    for raw in lines:
        line = raw.strip()
        if not line:
            if buffer and buffer[-1] != "":
                buffer.append("")
            continue
        if line.startswith("#"):
            if current_title and "".join(buffer).strip():
                sections.append((current_title, "\n".join(buffer).strip()))
            current_title = line.lstrip("#").strip()
            buffer = []
        else:
            buffer.append(line)
    if current_title and "".join(buffer).strip():
        sections.append((current_title, "\n".join(buffer).strip()))
    if not sections:
        joined = body.strip()
        if joined:
            sections.append(("正文", joined))
    return sections


def split_sentences(text: str) -> list[str]:
    parts = re.split(r"(?<=[。！？；!?;])", text)
    return [p.strip() for p in parts if p.strip()]


def build_keywords(chunk_text: str, section: str, base_tags: list[str]) -> str:
    candidates = [section, *base_tags]
    text_tokens = re.findall(r"[\u4e00-\u9fa5A-Za-z0-9]{2,12}", chunk_text)
    candidates.extend(text_tokens[:20])
    seen: set[str] = set()
    result: list[str] = []
    for token in candidates:
        value = token.strip()
        if not value or value in seen:
            continue
        seen.add(value)
        result.append(value)
        if len(result) >= 12:
            break
    return ",".join(result)


def make_chunks(doc: dict[str, Any], body: str, cfg: IngestConfig) -> list[ChunkRecord]:
    sections = parse_sections(body)
    base_tags = [str(x) for x in doc.get("tags", [])]
    chunks: list[ChunkRecord] = []
    for section_title, section_text in sections:
        sentences = split_sentences(section_text)
        current = ""
        for sentence in sentences:
            if len(current) + len(sentence) <= cfg.target_chunk_chars:
                current += sentence
                continue
            if len(current) >= cfg.min_chunk_chars:
                chunks.append(
                    ChunkRecord(
                        section=section_title,
                        chunk_text=current.strip(),
                        keywords=build_keywords(current, section_title, base_tags),
                        quality_score=0.85,
                        metadata={
                            "section": section_title,
                            "heading_path": [section_title],
                            "chunk_type": "knowledge",
                            "crop": doc.get("metadata", {}).get("crop"),
                            "region": doc.get("metadata", {}).get("region"),
                        },
                    )
                )
                tail = current[-cfg.overlap_chars :] if cfg.overlap_chars > 0 else ""
                current = (tail + sentence).strip()
            else:
                current += sentence
            while len(current) > cfg.max_chunk_chars:
                piece = current[: cfg.max_chunk_chars].strip()
                chunks.append(
                    ChunkRecord(
                        section=section_title,
                        chunk_text=piece,
                        keywords=build_keywords(piece, section_title, base_tags),
                        quality_score=0.85,
                        metadata={
                            "section": section_title,
                            "heading_path": [section_title],
                            "chunk_type": "knowledge",
                            "crop": doc.get("metadata", {}).get("crop"),
                            "region": doc.get("metadata", {}).get("region"),
                        },
                    )
                )
                tail = piece[-cfg.overlap_chars :] if cfg.overlap_chars > 0 else ""
                current = (tail + current[cfg.max_chunk_chars :]).strip()
        if current.strip():
            chunks.append(
                ChunkRecord(
                    section=section_title,
                    chunk_text=current.strip(),
                    keywords=build_keywords(current, section_title, base_tags),
                    quality_score=0.85,
                    metadata={
                        "section": section_title,
                        "heading_path": [section_title],
                        "chunk_type": "knowledge",
                        "crop": doc.get("metadata", {}).get("crop"),
                        "region": doc.get("metadata", {}).get("region"),
                    },
                )
            )
    return [chunk for chunk in chunks if chunk.chunk_text]
