---
name: test-driven-development
description: Add focused behavior, regression, and backend API tests when implementing a feature or fixing a bug in an existing codebase.
license: MIT; see LICENSE.txt
metadata:
  source: "obra/superpowers"
  revision: "22f0b463e7a5e579904dd6211a520321035526f7"
  adaptation: "2026-11-24; preserves user work and adds backend API contract coverage"
---

# Behavior-first testing

Adapted from Superpowers. Use the project's existing runner and conventions.
Active user instructions, task scope, and permissions take precedence.

1. Name the observable behavior and the realistic bug the test would catch.
2. Write the smallest useful failing test. Run it and confirm failure is caused
   by the missing behavior, not fixture errors or compilation failures.
3. Make the minimum implementation change. Run the test again.
4. Refactor only when it clarifies the requested change; keep the tests passing.
5. Run appropriately scoped regression checks and review the diff.

Preserve existing code and user edits. If implementation predates a test, add a
regression test and verify its sensitivity using an isolated copy or reversible
change to your own code. Never delete or reset user code to recreate a TDD cycle.

Derive expected outputs independently. Assert behavior, contracts, boundaries,
and side effects, not source text, private structure, or mock existence. Use
mocks at external boundaries only when necessary; no real production services.

Trivial formatting, documentation, and low-impact configuration do not need
contrived tests. State when meaningful tests are unavailable.

For backend API changes, inspect the route/controller, DTO or schema, service,
persistence layer, existing tests, and test commands. Choose the smallest public
boundary that proves the contract. Cover relevant success status and response
shape, invalid input, unauthenticated versus unauthorized access, missing or
foreign-owned resources, persistence and transaction effects, and external
dependency failure. Use isolated deterministic fixtures. Mock only external or
slow boundaries; a mocked database call does not prove rollback. For Spring,
follow existing MockMvc or WebTestClient conventions; for NestJS, follow the
existing Jest or Vitest test-module pattern. Do not add a runner for this skill.

Start with the affected test/module. Get approval before whole-repository tests
or builds expected over two minutes, browser E2E, benchmarks, load tests, or
external integration tests. Exception: the `./gradlew build` that
`CONTRIBUTING.md` requires before a push needs no approval. Report checks not
run; do not equate a focused passing test with a passing full suite.

After verified implementation or test changes, use `commit-convention` to plan focused commits. Stage and commit only with the authorization required by the current user and project.

