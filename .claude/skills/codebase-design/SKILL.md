---
name: codebase-design
description: Design or improve an existing module's interface, seam, responsibilities, and testability when architecture or a meaningful refactor is requested.
license: MIT; see LICENSE.txt
metadata:
  source: "mattpocock/skills"
  revision: "abeeaf95660ba9e8b7c753eb38f441ca707a8823"
  adaptation: "2026-11-22; project-first, minimal-change architecture guidance"
---

# Codebase design

Use this for a module design decision or a requested structural refactor. Inspect the related code, callers, tests, configuration, and project vocabulary first. Follow existing architecture and domain terms, including DDD terms, rather than renaming them to fit this skill.

A useful module puts meaningful behavior behind an interface that callers can understand. The interface includes signatures, invariants, ordering, errors, configuration, and relevant performance expectations. A seam is a place where behavior can vary without editing callers; an adapter implements that seam. Prefer a seam only when variation or a concrete testing need exists.

For the specific change, map the current call path and identify where knowledge or checks are duplicated. Compare at least two viable shapes when the choice is consequential. Ask what each caller must know, where the invariant should live, how errors surface, and what tests can observe through the public behavior. The deletion test helps: if removing a wrapper only removes indirection, it probably adds little value; if it spreads logic back into many callers, it likely earns its place.

Keep the smallest design that solves the current problem. Do not add ports, factories, or dependency injection solely for a hypothetical second implementation. Do not prefer fewer methods or pure functions when they would obscure domain invariants, persistence boundaries, or transaction behavior. Preserve meaningful existing tests; change or remove them only when the implementation change justifies it and equivalent behavior remains verified.

For a deeper design, consult [dependency and test seams](references/deepening.md). State the chosen interface, affected files/callers, tradeoff, and a focused verification plan before implementing. After verified implementation changes, use `commit-convention` to plan a focused commit under the user's authorization rules.
