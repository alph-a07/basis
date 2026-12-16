# Rule 00: Universal 7-Step Atomic Execution Protocol
**Scope:** Always active across all tasks and repositories files.

1. **Step 1 — Context via Graphs:** Run `python3 scripts/agent/query_graphs.py --symbol <Name> --neighbors --limit 10` before reading/searching source directories.
2. **Step 2 — Atomic Plan:** Confirm module DAG direction (`basis-theme` → `basis-components` → `demo-app` / `docs`) and check if existing public APIs/primitives already solve the problem.
3. **Step 3 — Micro-Edit (`<= 3` files):** Edit at most 3 files per step. Immediately run `python3 scripts/agent/agent_gate.py check-edit <edited_files>`.
4. **Step 4 — Fast Module Gate:** Run `./gradlew :<module>:compileKotlinJvm` (or `:basis-components:compileDebugKotlin`) + `ktlintCheck` + `detekt`.
   - **3-Strike Circuit Breaker:** If the same failure repeats 3 times, revert to the last compiling state, re-read upstream source declarations, and stop to ask the user if an architectural trade-off is involved. Never add `@Suppress`.
5. **Step 5 — Domain Sync:** Regenerate `docs-data/*.json` (`:docs:docs-extract:generateDocsJson`) and `.api` (`releaseApiDump`) whenever KDoc, tokens, or public signatures change (canonical detail: Rules 50/40).
6. **Step 6 — Adversarial Self-Review (`W8`):** Execute `.agents/skills/basis-self-review/SKILL.md` across all 8 lenses (`python3 scripts/agent/agent_gate.py audit` + fresh-context diff audit). Fix every `P0`–`P2` finding at the owning layer.
7. **Step 7 — Cryptographic Sign-Off:** Run `python3 scripts/agent/agent_gate.py signoff` and include the emitted `BASIS-SIGNOFF-SHA256:<digest>` receipt in the final task report.
