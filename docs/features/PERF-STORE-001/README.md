> Current status update, 2026-11-01: routine improvement was directly authorized after this design. The automatic document gate is superseded; r1 documents are not retrospectively approved. Opt-in code is now prepared; see [actual implementation and verification](AUTOMATION_REPORT.md). Historical design statements below describe the original proposal, not its current implementation status.

# PERF-STORE-001 — Store lifecycle performance review

Revision: r2 (approval-policy alignment only). Date: 2026-11-01. Status: AWAITING_APPROVAL.

This package is the concrete proposal for the next performance change. It contains no implementation or new execution evidence.

## Review documents

| Document | Purpose / status |
| --- | --- |
| [User Story r2 — Arabic](USER_STORY.md) | Objective, initial six-class scope, 12 requirements and 10 acceptance criteria. Approval pending. |
| [Manual Test Cases r2 — Arabic](MANUAL_TEST_CASES.md) | 20 verification cases, including independent local failure variants. Designed; not implemented or executed. No separate approval required. |
| [Impact analysis r1](IMPACT_ANALYSIS.md) | Current source, historical measurements, risks and dependencies. |
| [Traceability r1](TRACEABILITY_MATRIX.md) | Requirements to acceptance/manual cases and proposed automation; unimplemented gaps remain explicit. |
| [Automation plan r2](AUTOMATION_PLAN.md) | Reuse existing architecture, ownership/recovery integration, preparation and qualification boundaries. |
| [Approval record](APPROVAL.md) | User Story approval gate and traceability hashes; execution scope/readiness tracked without a redundant approval gate. No Story approval recorded. |

## Proposed behavior in brief

Keep class-scoped stores as the default. Add an opt-in worker scope for the six listed ERP scenario classes in run-owned branches. Each worker owns its stores; mutable case data and browsers remain independent. Reuse requires complete borrower cleanup and a verified store/account baseline. Pool cleanup is sequential and must precede profile changes or branch deletion. Exact recovery support is required before enablement.

Accounting/posting, direct store CRUD, store-wide reports, POS/restaurant settings changes, HR and every unlisted class retain their current lifecycle. No guaranteed saving is claimed for a suite without eligible classes. Concurrent deletion is excluded because the previous experiment was rejected by retained evidence.

Only User Story r2 approval is required for this explicitly limited performance refactor; this workflow update does not grant that approval. Subsequent tests/design/code refinements within scope need no separate approval. Execute only environment/selections/data operations explicitly covered by the approved Story or user instructions, and clarify any missing live scope before dependent work.
