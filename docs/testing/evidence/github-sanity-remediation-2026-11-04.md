# GitHub Sanity remediation — 2026-11-04

Scope: framework fixes for run 41792390709; no live ERP execution or forced cleanup in this change.

Evidence: 81 invocations, 77 passed, four failed, no skips; requested and selected worker limit 5. Three failures remain known application defects: POS-CREDIT-001 and REST-RETURN-001/002. Overflow adjustment failure reached its immediate visible-item assertion; its captured screenshot already shows the expected owned item and 1.25 quantity. Added a bounded wait for the owned item before keeping the existing line/quantity/stock assertions. Live confirmation remains pending.

Cleanup: completion.json says cleaned=false. The branch was not proven deleted. Existing closed inventory history is deliberately preserved; the downloaded artifact omitted audit directories, so the exact original exception cannot be conclusively recovered. Do not classify this as a proven branch-delete application failure, erase journals, or force-delete linked history.

Changes:
- Add all retained inventory/treasury/dealer audit directories to the GitHub artifact.
- Include inventory-audit-masters in pending-recovery checks; report matching journal paths before attempting deletion. Preserve identity/origin guards and cleanup refusal.
- GitHub-only progress listener: case start/outcome/duration, selected method count per group, preparation/cleanup phases, 30-second heartbeat with active cases and configuration tasks. No failure payloads or credentials printed by the progress listener. Data-provider invocation totals may exceed method counts.
- Existing expected application-defect assertions remain unchanged. Five selected workers is not proof of five simultaneously active sessions or a cause of the failures.

Verification: full local CI tests passed (target/github-sanity-remediation-full.log); final formatting check recorded separately in target/github-sanity-remediation-format.log. No performance or live success claim is made.
