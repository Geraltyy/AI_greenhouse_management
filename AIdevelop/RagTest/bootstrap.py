from __future__ import annotations

import sys
from pathlib import Path


def ensure_rag_pipeline_on_path() -> Path:
    """Allow RagTest to reuse the sibling rag_pipeline package."""
    ai_develop_root = Path(__file__).resolve().parents[1]
    rag_pipeline_root = ai_develop_root / "rag_pipeline"
    if str(rag_pipeline_root) not in sys.path:
        sys.path.insert(0, str(rag_pipeline_root))
    return rag_pipeline_root
