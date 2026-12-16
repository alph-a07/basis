#!/usr/bin/env python3
"""Parses Compose compiler reports for :basis-components and fails on unstable public classes
or non-skippable restartable public Unit composables."""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path


def repo_root() -> Path:
    return Path(__file__).resolve().parents[2]


def check_reports(report_dir: Path) -> int:
    class_files = sorted(report_dir.glob("*release-classes.txt"))
    composable_files = sorted(report_dir.glob("*release-composables.txt"))

    if not class_files or not composable_files:
        print(f"No release Compose compiler reports found in {report_dir}; run ':basis-components:assembleRelease' first.", file=sys.stderr)
        return 1

    errors: list[str] = []

    for cf in class_files:
        for line in cf.read_text(encoding="utf-8").splitlines():
            # Compose report format: "unstable class BasisFoo {"
            m = re.match(r"^\s*unstable\s+class\s+([A-Za-z0-9_]+)", line)
            if m:
                cls_name = m.group(1)
                if cls_name.startswith("Basis"):
                    errors.append(f"[UNSTABLE-CLASS] {cf.name}: public class '{cls_name}' is inferred unstable.")

    for comp_f in composable_files:
        for line in comp_f.read_text(encoding="utf-8").splitlines():
            # Restartable public Unit composable that is missing 'skippable'
            if "restartable" in line and "skippable" not in line and "fun Basis" in line:
                errors.append(f"[NON-SKIPPABLE] {comp_f.name}: {line.strip()}")

    if errors:
        print(f"Compose stability gate FAILED ({len(errors)} violation(s)):", file=sys.stderr)
        for err in errors:
            print(f"  - {err}", file=sys.stderr)
        return 1

    print(f"Compose stability gate PASS ({len(class_files)} class report(s), {len(composable_files)} composable report(s) clean)")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--report-dir",
        default="basis-components/build/compose_compiler",
        help="Path to Compose compiler report directory relative to repo root.",
    )
    args = parser.parse_args()
    root = repo_root()
    return check_reports((root / args.report_dir).resolve())


if __name__ == "__main__":
    raise SystemExit(main())
