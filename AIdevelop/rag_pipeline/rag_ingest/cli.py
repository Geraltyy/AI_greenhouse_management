from __future__ import annotations

import argparse

from rag_ingest.config import load_config, resolve_input_files


def build_arg_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description="YAML -> Embedding -> PostgreSQL RAG Ingest")
    parser.add_argument("--config", default="", help="Runtime config path, default rag_pipeline/runtime.yaml")
    parser.add_argument("--file", default="", help="Input YAML path (overrides file in runtime config)")
    parser.add_argument("--db-url", default="", help="PostgreSQL connection URL")
    parser.add_argument("--embedding-api-key", default="", help="Embedding API key")
    parser.add_argument("--embedding-api-url", default="", help="Embedding API URL")
    parser.add_argument("--embedding-model", default="", help="Embedding model name")
    parser.add_argument("--embedding-version", default="", help="Embedding version")
    parser.add_argument("--cache-dir", default="", help="Embedding cache directory")
    parser.add_argument("--dry-run", action="store_true", help="Parse/chunk/embed only, skip database writes")
    return parser


def main() -> None:
    parser = build_arg_parser()
    args = parser.parse_args()
    from rag_ingest.application.ingest_service import run_ingest

    config = load_config(args)
    input_files = resolve_input_files(args)

    print(f"Total files to process: {len(input_files)}")
    success = 0
    dry_run = 0
    skipped_duplicate = 0
    failed = 0

    for idx, input_file in enumerate(input_files, start=1):
        print(f"[{idx}/{len(input_files)}] Start: {input_file.name}")
        try:
            result = run_ingest(input_file, config, args.dry_run)
            if result == "success":
                success += 1
            elif result == "dry_run":
                dry_run += 1
            elif result == "skipped_duplicate":
                skipped_duplicate += 1
            else:
                success += 1
        except Exception as exc:
            failed += 1
            print(f"[{idx}/{len(input_files)}] Failed: {input_file.name} -> {exc}")

    print(
        "Done: "
        f"success={success}, "
        f"dry_run={dry_run}, "
        f"skipped_duplicate={skipped_duplicate}, "
        f"failed={failed}"
    )

    if failed > 0:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
