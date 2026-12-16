#!/usr/bin/env python3
"""Materializes all verbatim workflow files embedded in AGENTIC_WORKFLOW.md to disk."""

from __future__ import annotations

import argparse
import re
import stat
from pathlib import Path

FENCE = "`" * 4
FILE_BLOCK_RE = re.compile(
    r"<!-- BEGIN FILE: (?P<path>[^\s>]+) -->\s*\n"
    + FENCE
    + r"[a-zA-Z0-9_-]*\n"
    + r"(?P<content>[\s\S]*?)\n"
    + FENCE
    + r"\s*\n"
    + r"<!-- END FILE: (?P=path) -->",
    re.MULTILINE,
)

EXECUTABLE_PREFIXES = (".githooks/", "scripts/agent/")


def materialize(
    markdown_path: Path,
    repo_root: Path,
    dry_run: bool = False,
    force: bool = False,
    only: list[str] | None = None,
) -> int:
    if not markdown_path.is_file():
        raise SystemExit(f"Workflow doc not found: {markdown_path} (pass --doc explicitly)")
    text = markdown_path.read_text(encoding="utf-8")
    matches = list(FILE_BLOCK_RE.finditer(text))
    if not matches:
        raise SystemExit(f"No embedded file blocks found in {markdown_path}")
    if only:
        wanted = set(only)
        found = {m.group("path").strip() for m in matches}
        missing = wanted.difference(found)
        if missing:
            raise SystemExit(f"--only path(s) not present in doc: {sorted(missing)}")
        matches = [m for m in matches if m.group("path").strip() in wanted]

    entries = []
    for match in matches:
        rel_path = match.group("path").strip()
        content = match.group("content")
        if not content.endswith("\n"):
            content += "\n"
        dest = (repo_root / rel_path).resolve()
        if not str(dest).startswith(str(repo_root.resolve())):
            raise SystemExit(f"Refusing path traversal outside repo root: {rel_path}")
        if not dest.exists():
            status = "new"
        elif dest.read_text(encoding="utf-8") == content:
            status = "identical"
        else:
            status = "differing"
        entries.append((rel_path, content, dest, status))

    conflicts = [rel for rel, _c, _d, s in entries if s == "differing"]
    if dry_run:
        for rel_path, content, _dest, status in entries:
            lines = len(content.splitlines())
            if status == "identical":
                print(f"[DRY-RUN] Unchanged {rel_path} ({lines} lines)")
            elif status == "differing" and not force:
                print(f"[DRY-RUN] WOULD BLOCK (differs, needs --force) {rel_path} ({lines} lines)")
            elif status == "differing":
                print(f"[DRY-RUN] Would overwrite {rel_path} ({lines} lines)")
            else:
                print(f"[DRY-RUN] Would write {rel_path} ({lines} lines)")
        if conflicts and not force:
            print(f"\nDry-run: {len(conflicts)} differing file(s) would be refused without --force.")
            return 2
        print("\nDry-run: no files written.")
        return 0

    if conflicts and not force:
        lines = ["Refusing to overwrite differing file(s) (nothing written):"]
        lines += [f"  {rel}" for rel in conflicts]
        lines.append("Re-run with --force to overwrite, or --only PATH to materialize one file.")
        raise SystemExit("\n".join(lines))

    written = 0
    for rel_path, content, dest, status in entries:
        if status == "identical":
            print(f"Unchanged {rel_path} ({len(content.splitlines())} lines)")
            continue
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(content, encoding="utf-8")
        if rel_path.startswith(EXECUTABLE_PREFIXES):
            mode = dest.stat().st_mode
            dest.chmod(mode | stat.S_IXUSR | stat.S_IXGRP | stat.S_IXOTH)
        verb = "Overwrote" if status == "differing" else "Wrote"
        print(f"{verb} {rel_path} ({len(content.splitlines())} lines)")
        written += 1

    print(f"\nMaterialized {written} agentic workflow file(s) successfully.")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--doc",
        default=None,
        help="Path to AGENTIC_WORKFLOW.md relative to repo root (default: root copy if present, else scratch/ copy).",
    )
    parser.add_argument("--dry-run", action="store_true", help="List files without writing.")
    parser.add_argument("--force", action="store_true", help="Overwrite files whose on-disk content differs from the doc.")
    parser.add_argument("--only", action="append", metavar="PATH", help="Materialize only this repo-relative path (repeatable).")
    args = parser.parse_args()
    repo_root = Path(__file__).resolve().parents[2] if Path(__file__).exists() else Path.cwd()
    if args.doc:
        doc_path = (repo_root / args.doc).resolve()
    else:
        root_doc = repo_root / "AGENTIC_WORKFLOW.md"
        doc_path = root_doc if root_doc.is_file() else repo_root / "scratch" / "AGENTIC_WORKFLOW.md"
    return materialize(doc_path, repo_root, dry_run=args.dry_run, force=args.force, only=args.only)


if __name__ == "__main__":
    raise SystemExit(main())
