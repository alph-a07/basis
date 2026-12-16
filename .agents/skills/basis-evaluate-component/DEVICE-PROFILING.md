# Physical Device Verification & Perfetto/`gfxinfo` Profiling

Standardized `adb` + `dumpsys gfxinfo` + **Perfetto** + `Modifier.Node` audit protocol for verifying Basis components on physical Android hardware. Always measure on physical ARM64 hardware when attached (never rely on SwiftShader emulators or Robolectric for `RenderEffect` blur, OLED dark depth, or frame-budget sign-off).

---

## 1. Pre-Flight & Device State Hygiene

1. Check `python3 scripts/agent/agent_gate.py preflight` (or `adb devices -l`) and record current night mode:
   ```bash
   ORIG_NIGHT=$(adb shell cmd uimode night | tr -d '\r')
   ```
2. Verify `traced` and `traced_probes` are running (`adb shell "pidof traced traced_probes"`).
3. Install target APK (`./gradlew :demo-app:installDebug --console=plain`, or `release`/benchmark build with `<profileable android:shell="true"/>` for production frame-budget sign-off).
4. Ensure screen is awake and unlocked (`adb shell dumpsys power | rg "mWakefulness|Display Power"`).

---

## 2. Full-Scroll Visual Capture Protocol (`Light` & `Dark`)

Capture 100% of scrollable content from top header to bottom footer in both polarities:

```bash
for MODE in no yes; do
  LABEL=$([ "$MODE" = "no" ] && echo "light" || echo "dark")
  adb shell "cmd uimode night $MODE && am force-stop io.github.alph_a07.basis.demo && am start -n io.github.alph_a07.basis.demo/.MainActivity"
  sleep 1
  mkdir -p scratch/eval/$LABEL
  PREV_HASH=""
  for STEP in $(seq 1 20); do
    adb exec-out screencap -p > "scratch/eval/$LABEL/frame_${STEP}.png"
    CUR_HASH=$(shasum -a 256 "scratch/eval/$LABEL/frame_${STEP}.png" | awk '{print $1}')
    [ "$CUR_HASH" = "$PREV_HASH" ] && break
    PREV_HASH="$CUR_HASH"
    adb shell input swipe 540 1650 540 500 350
    sleep 1
  done
done
```

Inspect every captured frame visually for depth separation, `Tonal`/`Flat`/`Neo`/`Glass` fidelity, ink contrast, unclipped `100+` grid labels, and system bar clearance.

---

## 3. Deterministic `gfxinfo` & Perfetto Frame-Timeline Capture

### 3.1 `dumpsys gfxinfo` Capture + Deterministic Evaluation

```bash
adb shell "dumpsys gfxinfo io.github.alph_a07.basis.demo reset" >/dev/null
adb shell "input swipe 540 400 540 1850 180 && input swipe 540 400 540 1850 180 && input swipe 540 1850 540 400 180 && input swipe 540 1850 540 400 180"
sleep 1
adb shell "dumpsys gfxinfo io.github.alph_a07.basis.demo framestats" > scratch/eval/gfxinfo_raw.txt
python3 scripts/agent/parse_gfxinfo_perfetto.py --input scratch/eval/gfxinfo_raw.txt --build-type debug
# Run once per build type (repeat with --build-type release on a release/profileable build); always label timings with the exact build type.
```

### 3.2 Perfetto FrameTimeline & UI/RenderThread Trace

```bash
adb shell "perfetto --background-wait --txt -c - -o /data/misc/perfetto-traces/basis_eval.perfetto-trace" <<'EOF'
buffers: { size_kb: 32768 fill_policy: DISCARD }
data_sources: {
  config {
    name: "linux.ftrace"
    ftrace_config {
      ftrace_events: "sched/sched_switch"
      ftrace_events: "sched/sched_waking"
      atrace_categories: "gfx"
      atrace_categories: "view"
      atrace_categories: "wm"
      atrace_categories: "am"
      atrace_categories: "dalvik"
      atrace_apps: "io.github.alph_a07.basis.demo"
    }
  }
}
data_sources: { config { name: "android.surfaceflinger.frametimeline" } }
duration_ms: 8000
EOF
adb shell "input swipe 540 400 540 1850 180 && input swipe 540 400 540 1850 180 && input swipe 540 1850 540 400 180 && input swipe 540 1850 540 400 180"
sleep 8
adb pull /data/misc/perfetto-traces/basis_eval.perfetto-trace scratch/eval/
# If android.surfaceflinger.frametimeline is unavailable on older kernels/devices, fall back to: perfetto -o /data/misc/perfetto-traces/basis_eval.perfetto-trace -t 8s -b 32mb -a io.github.alph_a07.basis.demo gfx view sched freq idle
```

| Metric | Release / Profileable Target | Debug Sanity Target |
|---|---|---|
| GPU P95 / P99 | `<= 8.0 ms` / `<= 10.0 ms` | `<= 8.0 ms` / `<= 10.0 ms` |
| UI Thread P50 / P95 / P99 | `<= 6.0 ms` / `<= 12.0 ms` / `<= 16.6 ms` | `<= 10.0 ms` / `<= 24.0 ms` (flag P99 spikes) |
| VSync Jank % | `<= 2.0%` | Monotonic reduction across fixes |
| Perfetto FrameTimeline | `0` app-owned `App Deadline Missed` | Slow `Choreographer#doFrame` / `DrawFrame` mitigated |

### 3.3 Inspect Hotspots & Enforce Performance-First Loop

Analyze the pulled trace before finishing:
- With `trace_processor_shell` (or Python `perfetto.trace_processor`) installed, query `actual_frame_timeline_slice` (`jank_type != 'None'`), `thread_state`/`slice` for longest `Choreographer#doFrame`, `Compose:*` recomposition/measure, `DrawFrame`, `RenderEffect`/blur, and GC slices.
- Without a host trace processor, pair the trace (ready for `https://ui.perfetto.dev`) with `gfxinfo` UI vs `Slow issue draw commands` vs GPU histograms to classify UI-thread vs `RenderThread` vs GPU bottlenecks.

**Close the loop:** fix root causes (caching geometry/brushes/layers, skipping backdrop re-recording, scoping blur/shadows), rebuild, reinstall, and capture a fresh trace + `gfxinfo` confirming improved pacing. If a flourish still breaches budgets after optimization, performance wins: simplify/scope it cleanly and log the trade-off. Never extrapolate release latency without a release/benchmark build.

---

## 4. Draw-Phase Audit & Device Restoration

1. Confirm `audit_zero_defect.py` reports `0` draw-phase allocations and balanced `obtainGraphicsLayer` / `releaseGraphicsLayer` calls.
   - Cache `Outline`/`Path`/`Matrix` against `(width, height, density, radius, depth, language)` and `Stroke`/gradient/glass `Brush`es (frost/sheen/specular) outside `draw()`; never mutate shared top-level `Paint` singletons across nodes (per-node `Paint`).
   - Reuse per-node blur/capture `GraphicsLayer`s; update `RenderEffect` only on blur-radius change (API 31+); release owned layers in `onDetach()`. Read pre-resolved `BasisTheme.components`/`colors`; wrap multi-rule `BasisIntent` helpers in `remember(...)` in stress grids.
2. Run `./gradlew :basis-components:connectedDebugAndroidTest --console=plain`. Inspect XML results under `basis-components/build/outputs/androidTest-results/connected/debug/*.xml` for exact pass/failure/skip counts.
3. Clean up `/data/misc/perfetto-traces/basis_eval.perfetto-trace`, `rm -rf scratch/eval/`, and restore original `adb shell cmd uimode night <yes|no|auto>`.
