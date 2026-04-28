from __future__ import annotations

import argparse
import json
from dataclasses import asdict
from datetime import datetime
from pathlib import Path

from .audit import load_valid_documents, run_data_quality_audit
from .runtime import resolve_source_files


def _build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description="Pure Python RAG test suite")
    parser.add_argument("--config", default="", help="runtime config path, default AIdevelop/rag_pipeline/runtime.yaml")
    parser.add_argument("--file", default="", help="override the file pattern from runtime.yaml")
    parser.add_argument("--only", choices=["all", "audit", "retrieval"], default="all", help="select which checks to run")
    parser.add_argument("--top-k", type=int, default=5, help="top-k for retrieval evaluation")
    parser.add_argument("--max-cases", type=int, default=0, help="max synthetic retrieval cases, 0 means all")
    parser.add_argument("--max-sections-per-doc", type=int, default=2, help="max section-derived queries per document")
    parser.add_argument("--mode", choices=["hybrid", "vector"], default="hybrid", help="retrieval mode")
    parser.add_argument("--output-json", default="", help="write full report to a JSON file")
    parser.add_argument("--max-issues", type=int, default=20, help="max issues shown in console output")
    return parser


def _print_audit(report, max_issues: int) -> None:
    summary = report.summary
    print("=== Data Quality Audit ===")
    print(
        "files={files} loaded={loaded} parse_failed={parse_failed} errors={errors} warnings={warnings}".format(
            files=summary.source_files,
            loaded=summary.loaded_documents,
            parse_failed=summary.parse_failed,
            errors=summary.error_count,
            warnings=summary.warning_count,
        )
    )
    print(
        "sections={sections} chunks={chunks} avg_body_chars={avg_body} avg_chunk_chars={avg_chunk} short_chunks={short_chunks} duplicate_doc_codes={dup_docs} duplicate_chunks={dup_chunks}".format(
            sections=summary.total_sections,
            chunks=summary.total_chunks,
            avg_body=summary.avg_body_chars,
            avg_chunk=summary.avg_chunk_chars,
            short_chunks=summary.short_chunk_count,
            dup_docs=summary.duplicate_doc_code_count,
            dup_chunks=summary.duplicate_chunk_count,
        )
    )
    if report.issues:
        print("top_issues:")
        for issue in report.issues[:max_issues]:
            location = issue.doc_code or issue.file_path or "global"
            print(f"- [{issue.severity.upper()}] {issue.code} @ {location}: {issue.message}")


def _print_retrieval(report, max_issues: int) -> None:
    summary = report.summary
    print("=== Retrieval Evaluation ===")
    print(
        "mode={mode} cases={cases} top_k={top_k} doc_hit@1={hit1} doc_hit@3={hit3} doc_hit@k={hitk} section_hit@1={shit1} section_hit@3={shit3} section_hit@k={shitk} mrr={mrr} missed={missed}".format(
            mode=summary.mode,
            cases=summary.total_cases,
            top_k=summary.top_k,
            hit1=summary.doc_hit_at_1,
            hit3=summary.doc_hit_at_3,
            hitk=summary.doc_hit_at_k,
            shit1=summary.section_hit_at_1,
            shit3=summary.section_hit_at_3,
            shitk=summary.section_hit_at_k,
            mrr=summary.mrr,
            missed=summary.missed_cases,
        )
    )
    missed_cases = [case for case in report.cases if case.doc_hit_rank is None][:max_issues]
    if missed_cases:
        print("missed_cases:")
        for case in missed_cases:
            print(f"- {case.case.case_id} [{case.case.case_type}] query={case.case.query} expected={case.case.expected_doc_code}")


def main() -> None:
    args = _build_parser().parse_args()
    runtime_path, runtime_cfg, source_files = resolve_source_files(config_path=args.config, file_pattern=args.file)

    audit_report = run_data_quality_audit(source_files, runtime_cfg, runtime_path=runtime_path)
    if args.only in {"all", "audit"}:
        _print_audit(audit_report, max_issues=args.max_issues)

    retrieval_report = None
    if args.only in {"all", "retrieval"}:
        try:
            from .retrieval import run_retrieval_evaluation
        except ModuleNotFoundError as exc:
            raise ModuleNotFoundError(
                "retrieval mode requires optional dependencies such as psycopg; install AIdevelop/requirements.txt first"
            ) from exc

        loaded_documents, _, _ = load_valid_documents(source_files, runtime_cfg, runtime_path=runtime_path)
        retrieval_report = run_retrieval_evaluation(
            documents=loaded_documents,
            config_path=str(runtime_path),
            top_k=args.top_k,
            max_cases=args.max_cases,
            mode=args.mode,
            max_sections_per_doc=args.max_sections_per_doc,
        )
        _print_retrieval(retrieval_report, max_issues=args.max_issues)

    if args.output_json:
        payload = {
            "generated_at": datetime.now().isoformat(),
            "runtime_config": str(runtime_path),
            "audit": asdict(audit_report),
            "retrieval": asdict(retrieval_report) if retrieval_report else None,
        }
        output_path = Path(args.output_json).expanduser().resolve()
        output_path.write_text(json.dumps(payload, ensure_ascii=False, indent=2), encoding="utf-8")
        print(f"json_report={output_path}")


if __name__ == "__main__":
    main()
