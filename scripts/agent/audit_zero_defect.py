#!/usr/bin/env python3
"""Comprehensive 8-check zero-defect auditor for Basis.

Enforces invariants that standard ktlint/compile miss so post-change reviews flag minimal-to-zero issues:
  1. Dead/unwired public BasisIntent & BasisEnvironment properties
  2. Public ABI hygiene (.api): no public data class in basis-components, no public <init> on Locals/Ambient,
     no leaked Basis*Doc annotations, no unstabilized raw List/Set/Map on @Composable APIs
  3. Zero-allocation ContentDrawScope.draw() bodies & balanced obtainGraphicsLayer/releaseGraphicsLayer
  4. Zero stacked duplicate interaction modifiers in source, KDoc, @Basis*Doc samples, demo-app, and MDX
  5. Zero brand/inverse contrast traps (colors.content.inverse over colors.brand.primary)
  6. BasisTheme cache hygiene & FontFamilyRegistry LocalInspectionMode safety
  7. docs/STYLE_GUIDE.md §4 banned phrases & banned *Utils/*Helper/*ExtensionFunctions filenames
  8. Zero @Suppress in library/demo sources, 'leaf' terminology ban, and test-conventions rule test wiring
"""

from __future__ import annotations

import argparse
import os
import re
import subprocess
import sys
from pathlib import Path

IGNORE_DIRS = {".git", ".gradle", ".kotlin", ".idea", "build", "node_modules", ".next", "out", "scratch"}

BANNED_STYLE_PHRASES = (
    "seamlessly",
    "surgical",
    "non-negotiable",
    "guaranteed",
    "zero drift",
    "cohesive",
    "calibrated",
    "luminous",
    "natural physical depth",
    "gently",
    "perceptual lightness parity",
    "under five minutes",
)

DUPLICATE_MODIFIER_RE = re.compile(
    r"(?:basisClickable|basisSelectable|basisToggleable)\s*(?:\(|\{)[\s\S]{0,280}?\.\s*(?:basisFocusRing|basisMinTouchTarget|basisIndication)\s*\("
    r"|"
    r"(?:basisFocusRing|basisMinTouchTarget|basisIndication)\s*\([\s\S]{0,280}?\.\s*(?:basisClickable|basisSelectable|basisToggleable)\s*(?:\(|\{)"
)

DRAW_ALLOC_PATTERNS = (
    (re.compile(r"\.createOutline\s*\("), "Cache Outline outside ContentDrawScope.draw()"),
    (re.compile(r"\bStroke\s*\("), "Cache Stroke outside ContentDrawScope.draw()"),
    (re.compile(r"\bPath\s*\(\s*\)"), "Allocate Path once on node/state, never inside draw()"),
    (re.compile(r"\bPaint\s*\(\s*\)"), "Allocate Paint per node, never inside draw()"),
    (re.compile(r"\bRoundedCornerShape\s*\("), "Do not allocate RoundedCornerShape inside draw()"),
    (re.compile(r"\bBrush\.(?:linearGradient|verticalGradient|radialGradient|sweepGradient)\s*\("), "Cache Brush outside draw()"),
)

BANNED_FILE_SUFFIX_RE = re.compile(r"(Utils|Helper|ExtensionFunctions)\.kt$")


def repo_root() -> Path:
    return Path(__file__).resolve().parents[2]


def iter_repo_files(root: Path, filter_set: set[Path] | None = None) -> list[Path]:
    out: list[Path] = []
    for dirpath, dirnames, filenames in os.walk(root):
        dirnames[:] = sorted(d for d in dirnames if d not in IGNORE_DIRS)
        base = Path(dirpath)
        for name in sorted(filenames):
            p = (base / name).resolve()
            if filter_set is not None and p not in filter_set:
                continue
            out.append(p)
    return out


def extract_draw_bodies(kotlin_src: str) -> list[tuple[int, str]]:
    bodies: list[tuple[int, str]] = []
    for m in re.finditer(r"override\s+fun\s+ContentDrawScope\.draw\s*\(\s*\)\s*\{", kotlin_src):
        start = m.end()
        line_no = kotlin_src.count("\n", 0, m.start()) + 1
        depth = 1
        idx = start
        while idx < len(kotlin_src) and depth > 0:
            ch = kotlin_src[idx]
            if ch == "{":
                depth += 1
            elif ch == "}":
                depth -= 1
            idx += 1
        bodies.append((line_no, kotlin_src[start : idx - 1]))
    return bodies


def check_dead_intent_knobs(root: Path, findings: list[str]) -> None:
    intent_dir = root / "basis-theme" / "src" / "commonMain" / "kotlin" / "io" / "github" / "alph_a07" / "basis" / "theme" / "intent"
    if not intent_dir.is_dir():
        return

    consumer_texts: list[str] = []
    for sub in (
        root / "basis-theme" / "src" / "commonMain" / "kotlin" / "io" / "github" / "alph_a07" / "basis" / "theme" / "resolution",
        root / "basis-theme" / "src" / "commonMain" / "kotlin" / "io" / "github" / "alph_a07" / "basis" / "theme" / "core",
        root / "basis-theme" / "src" / "commonMain" / "kotlin" / "io" / "github" / "alph_a07" / "basis" / "theme" / "tokens",
        root / "basis-components" / "src" / "main" / "kotlin",
        root / "docs" / "docs-runtime" / "src" / "commonMain" / "kotlin",
    ):
        if not sub.is_dir():
            continue
        for kt in sub.rglob("*.kt"):
            posix = kt.as_posix()
            if "Normalization.kt" in posix or "/generated/" in posix:
                continue
            consumer_texts.append(kt.read_text(encoding="utf-8"))
    joined_consumers = "\n".join(consumer_texts)

    prop_re = re.compile(r"public\s+val\s+([a-z][A-Za-z0-9_]*)\s*:")
    exempt_structural = {
        "schemaVersion",
        "engineVersion",
        "foundVersion",
        "supportedVersion",
        "identity",
        "design",
        "control",
        "rules",
        "entries",
        "overrides",
        "gap",  # ComponentStylePatch token reserved for multi-slot components (Wave 2+)
    }

    reported_props: set[str] = set()
    for kt in sorted(intent_dir.rglob("*.kt")):
        if kt.name == "IntentMigrator.kt":
            continue
        text = kt.read_text(encoding="utf-8")
        rel = kt.relative_to(root).as_posix()
        for m in prop_re.finditer(text):
            prop = m.group(1)
            if prop in exempt_structural:
                continue
            if not re.search(rf"\.\s*{re.escape(prop)}\b", joined_consumers):
                if prop in reported_props:
                    continue
                reported_props.add(prop)
                line = text.count("\n", 0, m.start()) + 1
                findings.append(
                    f"[DEAD-KNOB] {rel}:{line} public intent property '{prop}' is never read in resolution stages, "
                    "basis-components, or docs-runtime."
                )


def check_api_files(root: Path, findings: list[str]) -> None:
    comp_api = root / "basis-components" / "api" / "basis-components.api"
    if not comp_api.is_file():
        return
    lines = comp_api.read_text(encoding="utf-8").splitlines()
    current_class = ""
    for idx, line in enumerate(lines, start=1):
        stripped = line.strip()
        if stripped.startswith("public ") and (" class " in stripped or " interface " in stripped):
            current_class = stripped
            if "io/github/alph_a07/basis/components/annotation/Basis" in stripped and "Doc" in stripped:
                findings.append(
                    f"[ABI-LEAK] basis-components.api:{idx} doc-extraction annotation must be internal: {stripped}"
                )
            if any(s in stripped for s in ("UtilsKt", "HelperKt", "ExtensionFunctionsKt")):
                findings.append(f"[ABI-NAMING] basis-components.api:{idx} banned file class suffix: {stripped}")
        if "copy$default" in stripped:
            findings.append(
                f"[ABI-DATA-CLASS] basis-components.api:{idx} public data class breaks binary evolution in {current_class}"
            )
        if "public fun <init>" in stripped and any(
            k in current_class
            for k in ("BasisThemeAmbient", "Locals ", "BasisDiagnostics ", "BasisStructureType", "BasisContentType", "BasisMetadataType")
        ):
            findings.append(
                f"[ABI-PUBLIC-CTOR] basis-components.api:{idx} ambient/locals holder exposes public constructor in {current_class}"
            )
        if "public final fun basisModifier (" in stripped:
            findings.append(
                f"[ABI-CLUTTER] basis-components.api:{idx} no-op basisModifier() should be internal."
            )


def check_single_file(root: Path, path: Path, findings: list[str]) -> None:
    rel = path.relative_to(root).as_posix()
    if rel == "AGENTIC_WORKFLOW.md" or rel.startswith(".agents/"):
        return

    if BANNED_FILE_SUFFIX_RE.search(path.name):
        findings.append(f"[NAMING] {rel}: banned filename suffix (*Utils, *Helper, *ExtensionFunctions).")

    try:
        text = path.read_text(encoding="utf-8")
    except (UnicodeDecodeError, OSError):
        return

    if path.suffix in (".kt", ".mdx") or rel in ("README.md", "CONTRIBUTING.md"):
        if "/test/" not in rel and "/androidTest/" not in rel:
            seen_lines: set[int] = set()
            if path.suffix == ".kt":
                spans = [(text, 1)]
            else:
                # Prose files: only fenced code blocks can contain real chains/pairings;
                # tables, bullet lists, and ban-describing prose must not self-flag.
                spans = [
                    (m.group(1), text.count("\n", 0, m.start(1)) + 1)
                    for m in re.finditer(r"```[a-zA-Z0-9_-]*\n([\s\S]*?)```", text)
                ]
            contrast_found = False
            for span_text, base_line in spans:
                for m_dup in DUPLICATE_MODIFIER_RE.finditer(span_text):
                    line = base_line + span_text.count("\n", 0, m_dup.start())
                    if line in seen_lines:
                        continue
                    seen_lines.add(line)
                    findings.append(
                        f"[DUPLICATE-MODIFIER] {rel}:{line} stacks basisFocusRing/basisMinTouchTarget/basisIndication "
                        "with basisClickable/basisSelectable/basisToggleable."
                    )
                if "colors.content.inverse" in span_text and "colors.brand.primary" in span_text:
                    contrast_found = True
            if contrast_found:
                findings.append(
                    f"[CONTRAST-TRAP] {rel} pairs colors.content.inverse with colors.brand.primary (breaks Light-mode yellow/bright brands)."
                )

    if path.suffix == ".kt":
        is_prod_or_demo = (
            rel.startswith(("basis-components/src/main/", "basis-theme/src/commonMain/", "docs/docs-runtime/src/commonMain/", "demo-app/src/main/"))
            and "/generated/" not in rel
        )
        if is_prod_or_demo:
            banned_suppress_re = re.compile(
                r"@Suppress\s*\([^)]*(?:LongMethod|LargeClass|ComplexMethod|CyclomaticComplexMethod|"
                r"TooManyFunctions|LongParameterList|UndocumentedPublic|MaxLineLength|WildcardImport|ForbiddenImport)"
            )
            for m in banned_suppress_re.finditer(text):
                line = text.count("\n", 0, m.start()) + 1
                findings.append(
                    f"[NO-COMPLEXITY-SUPPRESS] {rel}:{line} architectural/KDoc @Suppress is forbidden; decompose file/function or configure detekt.yml."
                )

            if "androidx.compose.material3" in text or "import androidx.compose.material." in text:
                findings.append(f"[NO-MATERIAL] {rel} imports Material/Material3 inside Basis.")

            if re.search(r"\bcomposed\s*\{", text) and rel.startswith("basis-components/"):
                findings.append(f"[NO-COMPOSED-MODIFIER] {rel} uses Modifier.composed; use ModifierNodeElement + Modifier.Node.")

            if re.search(r"\b[A-Za-z0-9_]*Leaf[A-Za-z0-9_]*\b", text):
                findings.append(f"[TERMINOLOGY] {rel} uses 'Leaf' identifier; AGENTS.md requires 'Token'.")

            for draw_line, body in extract_draw_bodies(text):
                for alloc_re, msg in DRAW_ALLOC_PATTERNS:
                    if alloc_re.search(body):
                        findings.append(f"[DRAW-ALLOC] {rel}:{draw_line} {msg}.")

            if "obtainGraphicsLayer(" in text and "releaseGraphicsLayer(" not in text:
                findings.append(f"[LAYER-LEAK] {rel} calls obtainGraphicsLayer() without releaseGraphicsLayer() in onDetach().")

    if (rel.startswith("docs/docs-fumadocs/content/") or rel.startswith("docs/docs-model/sidecars/")) and path.suffix in (".md", ".mdx"):
        lower = text.lower()
        for phrase in BANNED_STYLE_PHRASES:
            if phrase in lower:
                findings.append(f"[STYLE-GUIDE] {rel} contains banned phrase '{phrase}' (see docs/STYLE_GUIDE.md §4).")


def check_cache_hygiene(root: Path, findings: list[str]) -> None:
    bt = root / "basis-components/src/main/kotlin/io/github/alph_a07/basis/components/theme/BasisTheme.kt"
    if bt.is_file():
        text = bt.read_text(encoding="utf-8")
        if re.search(r"remember\(\s*intent\s*,\s*resolvedEnvironment\s*\)", text):
            findings.append(
                "[CACHE-HYGIENE] BasisTheme.kt remember keys include resolvedEnvironment "
                "(embeds darkTheme) — full resolve() re-runs on polarity flip; "
                "key on environment without the dark flag (G-10)."
            )
    reg = root / "basis-components/src/main/kotlin/io/github/alph_a07/basis/components/theme/font/FontFamilyRegistry.kt"
    if reg.is_file() and "LocalInspectionMode" not in reg.read_text(encoding="utf-8"):
        findings.append(
            "[PREVIEW-SAFETY] FontFamilyRegistry.kt does not handle LocalInspectionMode (@Preview safety, check 6)."
        )


def check_build_wiring(root: Path, findings: list[str]) -> None:
    tc = root / "build-logic" / "src" / "main" / "kotlin" / "test-conventions.gradle.kts"
    if tc.is_file():
        tc_text = tc.read_text(encoding="utf-8")
        if ":basis-detekt-rules:test" not in tc_text:
            findings.append(
                "[TEST-WIRING] build-logic/src/main/kotlin/test-conventions.gradle.kts omits ':basis-detekt-rules:test' from unitTests."
            )


def staged_files(root: Path) -> set[Path]:
    res = subprocess.run(
        ["git", "diff", "--cached", "--name-only", "--diff-filter=ACMR"],
        cwd=str(root),
        text=True,
        capture_output=True,
        check=False,
    )
    return {(root / line.strip()).resolve() for line in res.stdout.splitlines() if line.strip()}


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--staged", action="store_true", help="Check staged files (+ repo-level ABI/knob invariants).")
    parser.add_argument("--files", nargs="*", help="Check only specific file paths (fast post-edit mode).")
    args = parser.parse_args()

    root = repo_root()
    findings: list[str] = []

    if args.files:
        target_set = {(root / p).resolve() if not Path(p).is_absolute() else Path(p).resolve() for p in args.files}
        for path in sorted(target_set):
            if path.is_file():
                check_single_file(root, path, findings)
    else:
        filter_set = staged_files(root) if args.staged else None
        for path in iter_repo_files(root, filter_set):
            check_single_file(root, path, findings)
        check_dead_intent_knobs(root, findings)
        check_api_files(root, findings)
        check_build_wiring(root, findings)
        check_cache_hygiene(root, findings)

    if findings:
        print(f"audit_zero_defect FAILED with {len(findings)} issue(s):", file=sys.stderr)
        for item in findings:
            print(f"  - {item}", file=sys.stderr)
        return 1

    scope = f"{len(args.files)} file(s)" if args.files else ("staged diff + global contracts" if args.staged else "full repository")
    print(f"audit_zero_defect PASS ({scope}: 0 issues)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
