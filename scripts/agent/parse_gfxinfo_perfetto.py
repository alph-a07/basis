#!/usr/bin/env python3
"""Deterministic evaluator for 'adb shell dumpsys gfxinfo <pkg> framestats' output.

Parses both summary percentile lines and raw ---PROFILEDATA--- nanosecond CSV rows, enforcing
Basis W4 / G10 hardware frame-pacing budgets."""

from __future__ import annotations

import argparse
import json
import math
import re
import sys
from pathlib import Path


def percentile(sorted_vals: list[float], pct: float) -> float:
    if not sorted_vals:
        return 0.0
    idx = max(0, min(len(sorted_vals) - 1, math.ceil((pct / 100.0) * len(sorted_vals)) - 1))
    return round(sorted_vals[idx], 2)


def parse_gfxinfo(text: str) -> dict:
    total_frames = 0
    janky_frames = 0
    jank_pct = 0.0
    ui_summary: dict[str, float] = {}
    gpu_summary: dict[str, float] = {}

    m_total = re.search(r"Total frames rendered:\s*(\d+)", text)
    if m_total:
        total_frames = int(m_total.group(1))

    m_jank = re.search(r"Janky frames:\s*(\d+)\s*\(([0-9.]+)%\)", text)
    if m_jank:
        janky_frames = int(m_jank.group(1))
        jank_pct = float(m_jank.group(2))

    for p in ("50", "90", "95", "99"):
        m_ui = re.search(rf"{p}th percentile:\s*([0-9.]+)ms", text)
        if m_ui:
            ui_summary[f"p{p}"] = float(m_ui.group(1))
        m_gpu = re.search(rf"{p}th gpu percentile:\s*([0-9.]+)ms", text)
        if m_gpu:
            gpu_summary[f"p{p}"] = float(m_gpu.group(1))

    cpu_durations_ms: list[float] = []
    gpu_durations_ms: list[float] = []
    in_profile = False
    for raw_line in text.splitlines():
        line = raw_line.strip()
        if line == "---PROFILEDATA---":
            in_profile = not in_profile
            continue
        if not in_profile or not line or line.startswith("Flags"):
            continue
        cols = [c.strip() for c in line.split(",") if c.strip() != ""]
        if len(cols) < 14:
            continue
        try:
            flags = int(cols[0])
            if flags != 0:
                continue
            intended_vsync = int(cols[1])
            frame_completed = int(cols[13])
            if frame_completed > intended_vsync > 0:
                cpu_durations_ms.append((frame_completed - intended_vsync) / 1_000_000.0)
            if len(cols) > 16:
                swap_completed = int(cols[12])
                gpu_completed = int(cols[16])
                if gpu_completed > swap_completed > 0:
                    gpu_durations_ms.append((gpu_completed - swap_completed) / 1_000_000.0)
        except ValueError:
            continue

    cpu_durations_ms.sort()
    gpu_durations_ms.sort()

    ui_metrics = {
        "p50": ui_summary.get("p50", percentile(cpu_durations_ms, 50)),
        "p90": ui_summary.get("p90", percentile(cpu_durations_ms, 90)),
        "p95": ui_summary.get("p95", percentile(cpu_durations_ms, 95)),
        "p99": ui_summary.get("p99", percentile(cpu_durations_ms, 99)),
    }
    gpu_metrics = {
        "p50": gpu_summary.get("p50", percentile(gpu_durations_ms, 50)),
        "p95": gpu_summary.get("p95", percentile(gpu_durations_ms, 95)),
        "p99": gpu_summary.get("p99", percentile(gpu_durations_ms, 99)),
    }

    return {
        "totalFrames": total_frames or len(cpu_durations_ms),
        "jankyFrames": janky_frames,
        "jankPercent": jank_pct,
        "uiMs": ui_metrics,
        "gpuMs": gpu_metrics,
    }


def evaluate(metrics: dict, build_type: str) -> list[str]:
    failures: list[str] = []
    if metrics["totalFrames"] == 0:
        failures.append("Zero rendered frames captured in gfxinfo output.")
        return failures

    gpu = metrics["gpuMs"]
    ui = metrics["uiMs"]

    if gpu["p95"] > 8.0:
        failures.append(f"GPU P95 {gpu['p95']}ms exceeds 8.0ms budget.")
    if gpu["p99"] > 10.0:
        failures.append(f"GPU P99 {gpu['p99']}ms exceeds 10.0ms budget.")

    if build_type == "release":
        if ui["p50"] > 6.0:
            failures.append(f"Release UI P50 {ui['p50']}ms exceeds 6.0ms budget.")
        if ui["p95"] > 12.0:
            failures.append(f"Release UI P95 {ui['p95']}ms exceeds 12.0ms budget.")
        if ui["p99"] > 16.6:
            failures.append(f"Release UI P99 {ui['p99']}ms exceeds 16.6ms VSync budget.")
        if metrics["jankPercent"] > 2.0:
            failures.append(f"Release VSync jank {metrics['jankPercent']}% exceeds 2.0% budget.")
    else:
        if ui["p50"] > 10.0:
            failures.append(f"Debug UI P50 {ui['p50']}ms exceeds 10.0ms sanity threshold.")
        if ui["p95"] > 24.0:
            failures.append(f"Debug UI P95 {ui['p95']}ms exceeds 24.0ms sanity threshold.")

    return failures


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--input", required=True, help="Path to saved dumpsys gfxinfo framestats text.")
    parser.add_argument("--build-type", choices=("debug", "release"), required=True)
    args = parser.parse_args()

    text = Path(args.input).read_text(encoding="utf-8")
    metrics = parse_gfxinfo(text)
    metrics["buildType"] = args.build_type
    failures = evaluate(metrics, args.build_type)
    metrics["verdict"] = "PASS" if not failures else "FAIL"
    metrics["failures"] = failures

    print(json.dumps(metrics, indent=2))
    return 0 if not failures else 1


if __name__ == "__main__":
    raise SystemExit(main())
