---
name: verification-before-completion
description: Check execution evidence and the final diff before claiming that a code change is fixed, complete, tested, or ready.
license: MIT; see LICENSE.txt
metadata:
  source: "obra/superpowers"
  revision: "22f0b463e7a5e579904dd6211a520321035526f7"
  adaptation: "2026-11-16; compact and cost-aware"
---

# Verify before claiming completion

Adapted from Superpowers. Evidence supports only the scope it actually checks.

- Identify the smallest check that demonstrates the requested outcome.
- Run it when authorized; inspect the exit status and complete relevant output.
- For a regression, verify that the test catches the original failure when
  practical, without reverting or deleting unrelated work.
- Inspect the final diff for unintended edits, stale contracts, and omissions.
- Separate tested facts from assumptions. Mention unrun checks and blockers.

Follow project commands and the user's validation budget. Full-repo checks
expected over two minutes, browser E2E, benchmarks, load tests, and external
integration checks require approval. Exception: the `./gradlew build` that
`CONTRIBUTING.md` requires before a push needs no approval. A relevant prior
result from the same unchanged artifact is evidence; do not repeatedly rerun
tests without a reason.

A build does not prove runtime behavior. A unit test does not prove integration,
browser behavior, deployment, or production correctness. Model-generated code
and another agent's success report still require inspection.

Report what changed, why, what was run, its result, and material limitations.
This skill does not authorize commits, pushes, deployments, or new scope.
After verifying an actual code change, use `commit-convention` to plan focused commits under the user's authorization rules.

