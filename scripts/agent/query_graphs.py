#!/usr/bin/env python3
"""Zero-dependency CLI for querying Basis .ua/knowledge-graph.json and graphify-out/graph.json."""

from __future__ import annotations

import argparse
import json
import sys
from collections import Counter
from pathlib import Path


def repo_root() -> Path:
    return Path(__file__).resolve().parents[2]


def load_json(path: Path) -> dict:
    if not path.is_file():
        return {}
    return json.loads(path.read_text(encoding="utf-8"))


def query_symbol(ua: dict, cg: dict, query: str, show_neighbors: bool, limit: int) -> int:
    q = query.lower()
    ua_nodes = ua.get("nodes", [])
    ua_edges = ua.get("edges", [])
    cg_nodes = cg.get("nodes", [])
    cg_links = cg.get("links", [])

    ua_by_id = {n["id"]: n for n in ua_nodes if "id" in n}
    cg_by_id = {n["id"]: n for n in cg_nodes if "id" in n}

    matched_ua = [
        n
        for n in ua_nodes
        if q in n.get("name", "").lower() or q in n.get("filePath", "").lower()
    ][:limit]
    matched_cg = [
        n
        for n in cg_nodes
        if q in n.get("label", "").lower() or q in n.get("source_file", "").lower()
    ][:limit]

    print(f"=== Knowledge Graph (.ua) matches for '{query}' ({len(matched_ua)}) ===")
    for n in matched_ua:
        loc = ""
        if "lineRange" in n:
            loc = f":{n['lineRange'][0]}-{n['lineRange'][1]}"
        summary = (n.get("summary") or "").replace("\n", " ").strip()[:110]
        print(f"  [{n.get('type')}] {n.get('name')} -> {n.get('filePath')}{loc}")
        if summary:
            print(f"      {summary}")
        if show_neighbors:
            nid = n["id"]
            for e in ua_edges:
                if e.get("source") == nid and e.get("type") not in ("contains",):
                    tgt = ua_by_id.get(e.get("target", ""), {})
                    print(f"      --({e.get('type')})--> {tgt.get('name', e.get('target'))} [{tgt.get('filePath', '')}]")
                elif e.get("target") == nid and e.get("type") not in ("contains",):
                    src = ua_by_id.get(e.get("source", ""), {})
                    print(f"      <--({e.get('type')})-- {src.get('name', e.get('source'))} [{src.get('filePath', '')}]")

    print(f"\n=== Context Graph (graphify) AST matches for '{query}' ({len(matched_cg)}) ===")
    for n in matched_cg:
        print(
            f"  [{n.get('file_type', 'node')}] {n.get('label')} -> "
            f"{n.get('source_file', '')}:{n.get('source_location', '')} (community: {n.get('community_name', '')})"
        )
        if show_neighbors:
            nid = n["id"]
            shown = 0
            for link in cg_links:
                if shown >= 12:
                    break
                if link.get("source") == nid:
                    tgt = cg_by_id.get(link.get("target", ""), {})
                    print(f"      --({link.get('relation')})--> {tgt.get('label')} [{tgt.get('source_file', '')}]")
                    shown += 1
                elif link.get("target") == nid:
                    src = cg_by_id.get(link.get("source", ""), {})
                    print(f"      <--({link.get('relation')})-- {src.get('label')} [{src.get('source_file', '')}]")
                    shown += 1
    return 0


def audit_architecture(ua: dict, cg: dict) -> int:
    cg_nodes = {n["id"]: n for n in cg.get("nodes", []) if "id" in n}
    cg_links = cg.get("links", [])
    degree: Counter[str] = Counter()
    violations: list[str] = []

    for link in cg_links:
        s_id = link.get("source", "")
        t_id = link.get("target", "")
        degree[s_id] += 1
        degree[t_id] += 1
        s_file = cg_nodes.get(s_id, {}).get("source_file", "")
        t_file = cg_nodes.get(t_id, {}).get("source_file", "")

        if s_file.startswith("basis-theme/") and (
            t_file.startswith("basis-components/") or t_file.startswith("demo-app/")
        ):
            violations.append(f"DAG VIOLATION: {s_file} -> {t_file}")
        if "/modifiers/" in s_file and "/surface/" in t_file and "/src/main/" in s_file:
            violations.append(f"LAYER VIOLATION (modifier -> component): {s_file} -> {t_file}")

    print("=== Top 12 Coupled Nodes (Context Graph) ===")
    for nid, count in degree.most_common(12):
        node = cg_nodes.get(nid, {})
        print(f"  {count:4d} edges | {node.get('label', nid)} ({node.get('source_file', '')})")

    if violations:
        print("\n=== Architectural Violations Found ===", file=sys.stderr)
        for v in sorted(set(violations)):
            print(f"  {v}", file=sys.stderr)
        return 1

    print("\nArchitecture DAG & internal modifier/component boundary check: PASS (0 violations)")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--symbol", help="Symbol or file substring to inspect.")
    parser.add_argument("--neighbors", action="store_true", help="Include incoming/outgoing callers and edges.")
    parser.add_argument("--limit", type=int, default=15, help="Maximum matching nodes per graph.")
    parser.add_argument("--audit-architecture", action="store_true", help="Check DAG & god-node coupling.")
    args = parser.parse_args()

    root = repo_root()
    ua = load_json(root / ".ua" / "knowledge-graph.json")
    cg = load_json(root / "graphify-out" / "graph.json")

    if not ua and not cg:
        print("Warning: Neither .ua/knowledge-graph.json nor graphify-out/graph.json found.", file=sys.stderr)
        return 1

    if args.audit_architecture:
        return audit_architecture(ua, cg)
    if args.symbol:
        return query_symbol(ua, cg, args.symbol, args.neighbors, args.limit)

    parser.print_help()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
