# Dependency and test seams

Adapted from the upstream `DEEPENING.md` at revision `abeeaf95660ba9e8b7c753eb38f441ca707a8823`.

| Dependency | Design question | Typical verification |
| --- | --- | --- |
| In-process logic | Can one existing module own the invariant? | Call the public behavior with representative inputs. |
| Local dependency such as a database | Does the project already have an integration test or local substitute? | Prefer the existing repository/test pattern over a new abstraction. |
| Owned remote service | Does transport variability justify a port? | Test the contract and a local adapter when both are real. |
| External service | Where is the smallest stable interaction seam? | Use existing mocks/fixtures and verify mapping of errors and results. |

Keep internal test helpers private when callers do not need them. A second implementation created only for a test does not by itself justify a public port. Test observable behavior across the chosen seam and retain lower-level tests that protect distinct invariants or error cases.
