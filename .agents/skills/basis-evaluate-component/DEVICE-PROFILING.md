# Physical Device Verification & Perfetto/`gfxinfo` Profiling

Standardized `adb` + `gfxinfo` + **Perfetto** + `Modifier.Node` audit protocol for verifying Basis components on physical Android hardware. Performance and elegance are both non-negotiable, and **performance wins when they conflict**. Always measure on real hardware (never rely on emulators or Robolectric for shadows, `RenderEffect` blur, OLED dark depth, or frame timings).

---

## 1. Pre-Flight & Device State Hygiene

1. Confirm connected physical device (`adb devices -l`) and record its original UI mode (`adb shell cmd uimode night`) so you restore it cleanly on exit.
2. Verify `traced` and `traced_probes` are active (`adb shell "pidof traced traced_probes"`).
3. Install current APK: `./gradlew :demo-app:installDebug --console=plain` (or `release` / benchmark variant when measuring production budgets; note `perfetto -a <pkg>` on `release` APKs requires `<profileable android:shell="true"/>` in `AndroidManifest.xml`).
4. Ensure screen is awake and unlocked (`adb shell dumpsys power | rg "mWakefulness|Display Power"`).

---

## 2. Full-Scroll Visual Capture Protocol (Light & Dark)

Capture **100% of scrollable content** from top header through the bottom-most footer in **both** modes (never stop at a fixed small swipe count mid-grid):

1. **Light mode sweep:**
   ```bash
   adb shell "cmd uimode night no && am force-stop io.github.alph_a07.basis.demo && am start -n io.github.alph_a07.basis.demo/.MainActivity"
   ```
   Wait 1s, capture top (`light_1.png`), then swipe in overlapping ~65% steps (`input swipe 540 1650 540 500 350`) until consecutive frames match identically (bottom footer visible).
2. **Dark mode sweep:**
   Repeat identically with `cmd uimode night yes` (`dark_1.png`..`dark_N.png`).
3. **Pull & inspect every distinct section PNG:**
   Verify Light depth `L1..L4` shadows vs. Dark `L1..L4` color-driven tonal lightness steps, `Tonal` / `Flat` / `Neo` (`Outlined - Neo` perimeter + dark offset) / `Glass` (live blur, diagonal specular rim, polarity tint), unclipped `100+` grid labels, and system bar clearances.

---

## 3. Live Frame (`gfxinfo`) & Perfetto Trace Loop

Run `dumpsys gfxinfo` for aggregate percentiles, paired with **Perfetto** frame-timeline + UI/`RenderThread` tracing to diagnose the exact slice behind any frame drop. Run separately in Light and Dark modes.

### 3.1 `dumpsys gfxinfo` Baseline

```bash
adb shell "dumpsys gfxinfo io.github.alph_a07.basis.demo reset" >/dev/null
adb shell "input swipe 540 400 540 1850 200 && input swipe 540 400 540 1850 200 && input swipe 540 1850 540 400 200 && input swipe 540 1850 540 400 200"
sleep 1
adb shell "dumpsys gfxinfo io.github.alph_a07.basis.demo framestats" | head -n 55
```

### 3.2 Record a Perfetto Trace During Active Scroll / Interaction

Start `perfetto` with `--background-wait`, run fast flings across the dense stress grid and rich backdrop sections (plus any animated state transitions), wait for trace completion, and pull locally:

```bash
TRACE_PID=$(adb shell "perfetto --background-wait --txt -c - -o /data/misc/perfetto-traces/basis_eval.perfetto-trace" <<'EOF'
buffers: {
  size_kb: 32768
  fill_policy: DISCARD
}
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
data_sources: {
  config {
    name: "android.surfaceflinger.frametimeline"
  }
}
duration_ms: 8000
EOF
)
adb shell "input swipe 540 400 540 1850 200 && input swipe 540 400 540 1850 200 && input swipe 540 1850 540 400 200 && input swipe 540 1850 540 400 200"
sleep 8
adb pull /data/misc/perfetto-traces/basis_eval.perfetto-trace scratch/<component>-eval/
```

*(If `android.surfaceflinger.frametimeline` is unavailable on older kernels/devices, fall back to `perfetto -o /data/misc/perfetto-traces/basis_eval.perfetto-trace -t 8s -b 32mb -a io.github.alph_a07.basis.demo gfx view sched freq idle`.)*

### 3.3 Inspect Hotspots & Enforce Performance-First Loop

Analyze the pulled `.perfetto-trace`:
- If `trace_processor_shell` (or Python `perfetto.trace_processor`) is installed on host, run SQL queries over `actual_frame_timeline_slice` (filter `jank_type != 'None'`), `thread_state` / `slice` for longest `Choreographer#doFrame`, `Compose:*` recomposition/measure, `DrawFrame`, `RenderEffect`/blur, and GC slices.
- When host trace processor is absent, pair the pulled trace (ready for `https://ui.perfetto.dev`) with `dumpsys gfxinfo framestats` UI vs `Slow issue draw commands` vs GPU histograms to classify whether bottlenecks live on UI thread, `RenderThread`, or GPU.

**Close the loop before finishing:** Fix root causes (caching geometry/brushes/layers, skipping unnecessary backdrop re-recording, scoping blur/shadows), rebuild, reinstall, and capture a fresh Perfetto trace + `gfxinfo` confirming improved frame pacing. If a visual flourish still breaches budgets after optimization, **prioritize performance over elegance**, simplify or scope the flourish cleanly, and log the trade-off.

| Metric | Release / Benchmark Target | Debug Dev Sanity Threshold |
|---|---|---|
| GPU P95 / P99 | `<= 8ms` / `<= 10ms` | `<= 8ms` / `<= 10ms` |
| UI Thread P50 / P95 / P99 | `<= 6ms` / `<= 12ms` / `<= 16.6ms` (60 Hz) | `<= 10ms` / `<= 24ms` (flag P99 spikes) |
| VSync Jank % | `<= 2.0%` | Track baseline reduction across re-traces |
| Perfetto FrameTimeline | `0` unresolved app-owned deadline misses | All slow UI/`RenderThread` spikes diagnosed & mitigated |

Always label timings with exact build type (`debug` vs `release`). Never extrapolate release latency without running a release/benchmark build.

---

## 4. Draw-Phase & Layer Lifecycle Audit

Inspect every `Modifier.Node`, `DrawModifierNode`, and composable under test:
- **Geometry caching:** Cache `Outline`, `Path`, transformed/offset shadow `android.graphics.Path`, and `Matrix` against `(width, height, density, radius, depth, language)` outside `draw()`.
- **Brush, Stroke & Paint ownership:** Cache `Stroke`, gradient `Brush`, and optical glass brushes (`frostBrush`, `sheenBrush`, `specularBrush`). Never mutate shared top-level `Paint` singletons across nodes.
- **`GraphicsLayer` hygiene:** Reuse per-node blur/capture `GraphicsLayer` instances, update `RenderEffect` only on blur-radius change (`API 31+`), and always release owned layers in `onDetach()`.
- **Zero-alloc composition:** Read pre-resolved `BasisTheme.components` / `BasisTheme.colors` directly; wrap multi-rule `BasisIntent` helpers in `remember(...)` inside stress grids and demos.

---

## 5. Instrumented Tests & Cleanup

1. Run device instrumentation tests: `./gradlew :basis-components:connectedDebugAndroidTest --console=plain` (or `./gradlew tests`).
2. Inspect XML results under `basis-components/build/outputs/androidTest-results/connected/debug/*.xml` for exact pass/failure/skip counts.
3. Remove temporary screenshots and traces on device (`/sdcard/*.png`, `/data/misc/perfetto-traces/*.perfetto-trace`), and verify `cmd uimode night` is restored to its pre-run state.
