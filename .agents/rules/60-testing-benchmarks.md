# Rule 60: Unit Tests, Instrumented UI Tests, Showcases & Benchmarks
**Scope:** `**/src/*Test/**/*.kt`, `basis-benchmark/**/*.kt`, `basis-baseline-profile/**/*.kt`, `demo-app/**/*.kt`

- **1:1 Package Mirroring:** Mirror `src/main` / `src/commonMain` packages 1:1 in `src/test`, `src/androidTest`, `src/commonTest`, `src/jvmTest`, and `src/jsTest`.
- **Differential & Mutation-Proof Assertions:** Every theme knob or component parameter must have a test asserting observable output change (`A != B`). Never write tautological tests that only assert constructor round-trips.
- **Deterministic Compose UI Tests:** Prefer semantic matchers (`hasClickAction()`, `Role`) over test tags; use `mainClock` / Compose idling—never `Thread.sleep`. Assert `>= 48.dp` touch bounds, keyboard (`performKeyInput`), mouse hover (`performMouseInput`), `StateRestorationTester`, and `0` idle recompositions.
- **Two-Way Showcases (`demo-app`):** Split showcase screens into `<Name>ShowcaseScreen.kt` + `<Name>ShowcaseSections.kt` covering Way 1 (full matrix + `100+` grid) and Way 2 (design-language emulation) using public APIs only and zero `@Suppress`.
- **Preserve Existing Baselines:** Never modify or delete pre-existing tests or golden snapshots to turn a failing build green without explicit user approval.
