---
name: systematic-debugging
description: Diagnose reproducible bugs, failing tests, and unexpected behavior by tracing evidence to the root cause before changing code.
license: MIT; see LICENSE.txt
metadata:
  source: "obra/superpowers"
  revision: "22f0b463e7a5e579904dd6211a520321035526f7"
  adaptation: "2026-11-16; portable, compact, permission-aware"
---

# Systematic debugging

Adapted from Superpowers. Follow the active user's scope, project instructions,
and host permissions. This workflow grants no extra execution authority.

1. Inspect the exact error, relevant code/configuration, callers, and existing
   changes. Distinguish observed facts from hypotheses.
2. Reproduce with the smallest safe input or affected test. If reproduction
   needs production access, secrets, network, or costly execution, describe the
   required check and obtain any missing authorization first.
3. Trace the invalid value or state backward to its origin. Compare with a
   working implementation already in the project. Change one variable at a time.
4. For a fix request, add a focused failing regression test where useful, then
   make the smallest correction. For diagnosis-only requests, report the cause
   without implementing changes.
5. Run the relevant test and appropriate local checks; inspect the final diff.
   Report the cause, changed paths, actual results, and remaining uncertainty.

After repeated unsuccessful fixes, reconsider the hypothesis or architecture
instead of layering speculative patches. Ask only when a missing decision or
authority blocks progress.

Keep diagnostics narrowly scoped and redact sensitive data. Do not dump entire
environments, inspect keychains, or log credentials. Do not run bulk test loops,
external integration tests, benchmarks, or whole-repo checks expected over two
minutes without the user's approval. Exception: the `./gradlew build` that
`CONTRIBUTING.md` requires before a push needs no approval. Preserve unrelated
user edits.

For a verified code fix, use `commit-convention` to plan focused commits. Diagnosis-only work does not create a commit. Stage and commit only with the authorization required by the current user and project.

