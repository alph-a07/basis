---
name: basis-ci-release
description: Maintain Basis Gradle build-logic conventions, Detekt/Lint test wiring, GitHub Actions CI/CD workflows, Compose Macrobenchmark & Baseline Profile generation, and Maven Central release governance.
---

# Basis CI/CD, Benchmarking & Release Governance (Workflow W7)

Ensures every local check, Git hook, Gradle convention plugin, benchmark target, and GitHub Actions job runs deterministically with JDK 21 and Node 22+.

---

## 1. Build-Logic & Test Aggregate Invariants

- **Toolchain Parity:** JDK 21 (`jvmToolchain(21)`) and Node 22 across `build-logic`, root modules, `.github/workflows/ci.yml`, and `.github/workflows/docs.yml`.
- **Complete `unitTests` Wiring (`test-conventions.gradle.kts`):** Must include JVM + JS (`basis-theme`, `docs-runtime`) + Android unit tests + `build-logic` (`:basis-theme-ksp:test` AND `:basis-detekt-rules:test` — G-19 pending, Phase 0) + `:basis-lint:test`.
- **Complete `verifyAll` Wiring (`verify-all-conventions.gradle.kts`):** Must execute `assemble`, `test`, `lint`, `detekt`, `ktlintCheck`, `releaseApiCheck` (`basis-components` AND `basis-theme` BCV — G-15 pending), `verifyDocsJson`, `verifyIdentifierParity`, `verifyComposeStability` (§8.3/Phase 1 pending), and `verifyZeroDefect` (`audit_zero_defect.py`, Phase 1 pending).
- **Docs Workflow Triggers (`docs.yml`):** Must trigger on `docs/**`, `basis-theme/**`, `basis-components/**`, and `package*.json` so public API/KDoc drifts never merge without running `docsTests`.

---

## 2. Benchmark & Baseline Profile Architecture

- `:basis-benchmark` and `:basis-baseline-profile` use `com.android.test` targeting `:demo-app` (`benchmark` buildType with `isDebuggable = false`, `signingConfig = debug`, and `<profileable android:shell="true" />` in `demo-app` manifest).
- Never assert frame-duration budgets on software-rendered CI emulators; run timing assertions on physical ARM64 hardware and sync ART rules via `./gradlew syncBaselineProfile`.

---

## 3. Static Rule Development Requirement

Every new rule in `build-logic/basis-detekt-rules` or `:basis-lint` MUST ship with:
1. Positive test cases (compliant code produces `0` findings).
2. Negative test cases (non-compliant code triggers exact issue ID and message).
3. Registration in `BasisRuleSetProvider` (`config/detekt/detekt.yml`) or `BasisIssueRegistry`.

---

## 4. Verification Sequence

1. `./gradlew -p build-logic check test`
2. `./gradlew fixAll && ./gradlew verifyAll && ./gradlew unitTests && ./gradlew docsTests`
3. Execute `.agents/skills/basis-self-review/SKILL.md` (`W8`) and `python3 scripts/agent/agent_gate.py signoff`.
