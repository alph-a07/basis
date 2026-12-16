#!/usr/bin/env python3
"""Vendor-neutral gate controller for Basis autonomous and human workflows.

Subcommands:
  preflight                  Verify JDK 21, Node 22+, node_modules, adb, git, and graph freshness.
  check-edit <file...>       <30ms fast guardrail check on edited files (blocks generated edits & anti-patterns).
  audit                      Run full 8-check zero-defect static audit + root markdown SSoT + Compose stability.
  signoff [--skip-gradle]    Run audit + verifyAll + unitTests (+ docsTests when docs/API touched) and emit SHA-256 receipt.
  verify-receipt             Verify .agents/.gate-receipt.json matches current workspace SHA-256 digest.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import time
from pathlib import Path

IGNORE_DIRS = {
    ".git",
    ".gradle",
    ".kotlin",
    ".idea",
    "build",
    "node_modules",
    ".next",
    "out",
    "scratch",
    ".agents",
}

TRACKED_EXTENSIONS = {
    ".kt",
    ".kts",
    ".java",
    ".xml",
    ".json",
    ".yml",
    ".yaml",
    ".toml",
    ".properties",
    ".api",
    ".md",
    ".mdx",
    ".ts",
    ".tsx",
    ".mjs",
    ".js",
    ".css",
    ".py",
    ".sh",
}

DIRECT_EDIT_DENY_PATTERNS = (
    (re.compile(r"(^|/)generated/"), "Run the owning KSP/code generator task instead of editing generated/ files."),
    (re.compile(r"^docs/docs-data/.*\.json$"), "Run './gradlew :docs:docs-extract:generateDocsJson' instead."),
    (re.compile(r"^docs/docs-model/schemas/.*\.schema\.json$"), "Schemas are owned by docs-model generators/contracts."),
    (re.compile(r"\.api$"), "Run './gradlew releaseApiDump' instead of hand-editing .api files."),
    (re.compile(r"baseline-prof\.txt$"), "Run './gradlew syncBaselineProfile' instead."),
    (
        re.compile(r"(basis-theme/src/commonTest/resources/golden/.*\.json$|ParityGoldens\.kt$)"),
        "Golden snapshots cannot be edited directly unless BASIS_ALLOW_GOLDEN_EDIT=1 is explicitly set.",
    ),
)


def repo_root() -> Path:
    here = Path(__file__).resolve()
    return here.parents[2]


def compute_workspace_digest(root: Path) -> str:
    hasher = hashlib.sha256()
    files: list[Path] = []
    for dirpath, dirnames, filenames in os.walk(root):
        dirnames[:] = sorted(d for d in dirnames if d not in IGNORE_DIRS)
        base = Path(dirpath)
        for name in sorted(filenames):
            path = base / name
            if path.suffix in TRACKED_EXTENSIONS or path.parent.name == ".githooks":
                files.append(path)

    for path in sorted(files):
        rel = path.relative_to(root).as_posix()
        hasher.update(rel.encode("utf-8"))
        hasher.update(b"\0")
        try:
            hasher.update(path.read_bytes())
        except OSError:
            continue
        hasher.update(b"\0")
    return hasher.hexdigest()


def run_cmd(cmd: list[str], cwd: Path, capture: bool = False) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        cmd,
        cwd=str(cwd),
        text=True,
        capture_output=capture,
        check=False,
    )


def cmd_preflight(root: Path) -> int:
    state_dir = root / ".agents"
    state_dir.mkdir(parents=True, exist_ok=True)

    java_ok = False
    java_ver = "missing"
    if shutil.which("java"):
        res = run_cmd(["java", "-version"], root, capture=True)
        raw = (res.stderr or res.stdout or "").splitlines()
        java_ver = raw[0] if raw else "unknown"
        java_ok = '"21.' in java_ver or " 21." in java_ver or '"21"' in java_ver

    node_ok = False
    node_ver = "missing"
    if shutil.which("node"):
        res = run_cmd(["node", "--version"], root, capture=True)
        node_ver = (res.stdout or "").strip()
        m = re.match(r"v(\d+)", node_ver)
        node_ok = bool(m and int(m.group(1)) >= 20)

    node_modules_ready = (root / "node_modules").is_dir() or (root / "docs" / "docs-model" / "node_modules").is_dir()

    device_attached = False
    devices: list[str] = []
    if shutil.which("adb"):
        res = run_cmd(["adb", "devices"], root, capture=True)
        for line in (res.stdout or "").splitlines()[1:]:
            parts = line.split()
            if len(parts) >= 2 and parts[1] == "device":
                devices.append(parts[0])
        device_attached = len(devices) > 0

    git_available = (root / ".git").exists()
    graph_stale = False
    ua_path = root / ".ua" / "knowledge-graph.json"
    if git_available and ua_path.is_file() and shutil.which("git"):
        head = run_cmd(["git", "rev-parse", "HEAD"], root, capture=True).stdout.strip()
        try:
            ua_meta = json.loads(ua_path.read_text(encoding="utf-8")).get("project", {})
            graph_commit = ua_meta.get("gitCommitHash", "")
            graph_stale = bool(head and graph_commit and head != graph_commit)
        except (ValueError, OSError):
            graph_stale = True

    digest = compute_workspace_digest(root)
    payload = {
        "timestamp": int(time.time()),
        "javaVersion": java_ver,
        "java21Ready": java_ok,
        "nodeVersion": node_ver,
        "nodeReady": node_ok,
        "nodeModulesReady": node_modules_ready,
        "deviceAttached": device_attached,
        "devices": devices,
        "gitAvailable": git_available,
        "knowledgeGraphPresent": ua_path.is_file(),
        "contextGraphPresent": (root / "graphify-out" / "graph.json").is_file(),
        "graphStale": graph_stale,
        "baselineDigest": digest,
    }
    (state_dir / ".env-state.json").write_text(json.dumps(payload, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(payload, indent=2))
    if not java_ok:
        print("WARNING: JDK 21 is required by Gradle jvmToolchain(21).", file=sys.stderr)
    if not node_modules_ready:
        print("NOTE: node_modules not installed yet; run 'npm ci' before docsTests.", file=sys.stderr)
    return 0


def cmd_check_edit(root: Path, paths: list[str]) -> int:
    allow_golden = os.environ.get("BASIS_ALLOW_GOLDEN_EDIT") == "1"
    errors: list[str] = []
    for raw_p in paths:
        abs_p = (root / raw_p).resolve() if not Path(raw_p).is_absolute() else Path(raw_p).resolve()
        if not abs_p.exists():
            continue
        rel = abs_p.relative_to(root).as_posix()
        for pattern, advice in DIRECT_EDIT_DENY_PATTERNS:
            if pattern.search(rel):
                if "Golden" in advice and allow_golden:
                    continue
                errors.append(f"[BLOCKED FILE] {rel}: {advice}")

    audit_script = root / "scripts" / "agent" / "audit_zero_defect.py"
    if audit_script.is_file() and paths:
        res = run_cmd([sys.executable, str(audit_script), "--files", *paths], root, capture=True)
        if res.returncode != 0:
            errors.append((res.stdout or "") + (res.stderr or ""))

    if errors:
        print("\n".join(e.strip() for e in errors if e.strip()), file=sys.stderr)
        return 1
    print(f"check-edit PASS ({len(paths)} file(s) clean)")
    return 0


def cmd_audit(root: Path) -> int:
    audit_script = root / "scripts" / "agent" / "audit_zero_defect.py"
    res = run_cmd([sys.executable, str(audit_script)], root)
    if res.returncode != 0:
        return res.returncode

    ssot_script = root / "scripts" / "agent" / "check_root_markdown_ssot.mjs"
    if ssot_script.is_file() and shutil.which("node"):
        res_ssot = run_cmd(["node", str(ssot_script)], root)
        if res_ssot.returncode != 0:
            return res_ssot.returncode

    stability_dir = root / "basis-components" / "build" / "compose_compiler"
    stability_script = root / "scripts" / "agent" / "check_compose_stability.py"
    if stability_dir.is_dir() and stability_script.is_file():
        res_stab = run_cmd([sys.executable, str(stability_script)], root)
        if res_stab.returncode != 0:
            return res_stab.returncode

    return 0


def cmd_signoff(root: Path, skip_gradle: bool = False, include_docs_tests: bool = False) -> int:
    print("==> [1/4] Running zero-defect static & SSoT audit...")
    if cmd_audit(root) != 0:
        return 1

    if not skip_gradle:
        gradlew = str(root / "gradlew")
        print("==> [2/4] Running './gradlew verifyAll --console=plain'...")
        if run_cmd([gradlew, "verifyAll", "--console=plain"], root).returncode != 0:
            return 1

        print("==> [3/4] Running './gradlew unitTests -p . --console=plain'...")
        if run_cmd([gradlew, "unitTests", "--console=plain"], root).returncode != 0:
            return 1

        if include_docs_tests:
            print("==> [3b/4] Running './gradlew docsTests --console=plain'...")
            if run_cmd([gradlew, "docsTests", "--console=plain"], root).returncode != 0:
                return 1

    print("==> [4/4] Computing SHA-256 workspace sign-off receipt...")
    digest = compute_workspace_digest(root)
    state_dir = root / ".agents"
    state_dir.mkdir(parents=True, exist_ok=True)
    receipt = {
        "timestamp": int(time.time()),
        "workspaceSha256": digest,
        "gradleVerified": not skip_gradle,
        "docsTestsVerified": include_docs_tests,
    }
    (state_dir / ".gate-receipt.json").write_text(json.dumps(receipt, indent=2) + "\n", encoding="utf-8")
    print(f"BASIS-SIGNOFF-SHA256:{digest}")
    return 0


def cmd_verify_receipt(root: Path, fallback_audit: bool = False) -> int:
    receipt_path = root / ".agents" / ".gate-receipt.json"
    current_digest = compute_workspace_digest(root)
    if receipt_path.is_file():
        try:
            data = json.loads(receipt_path.read_text(encoding="utf-8"))
            if data.get("workspaceSha256") == current_digest and data.get("gradleVerified") is True:
                print(f"Receipt verified: BASIS-SIGNOFF-SHA256:{current_digest}")
                return 0
        except (ValueError, OSError):
            pass

    if fallback_audit:
        print("No matching .gate-receipt.json for current tree; running zero-defect audit...")
        return cmd_audit(root)

    print("Missing or stale .agents/.gate-receipt.json for current workspace state.", file=sys.stderr)
    return 1


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="subcommand", required=True)

    sub.add_parser("preflight")

    p_edit = sub.add_parser("check-edit")
    p_edit.add_argument("files", nargs="+")

    sub.add_parser("audit")

    p_sign = sub.add_parser("signoff")
    p_sign.add_argument("--skip-gradle", action="store_true")
    p_sign.add_argument("--docs", action="store_true", help="Also run ./gradlew docsTests.")

    p_ver = sub.add_parser("verify-receipt")
    p_ver.add_argument("--fallback-audit", action="store_true")

    args = parser.parse_args()
    root = repo_root()

    if args.subcommand == "preflight":
        return cmd_preflight(root)
    if args.subcommand == "check-edit":
        return cmd_check_edit(root, args.files)
    if args.subcommand == "audit":
        return cmd_audit(root)
    if args.subcommand == "signoff":
        return cmd_signoff(root, skip_gradle=args.skip_gradle, include_docs_tests=args.docs)
    if args.subcommand == "verify-receipt":
        return cmd_verify_receipt(root, fallback_audit=args.fallback_audit)
    return 1


if __name__ == "__main__":
    raise SystemExit(main())
