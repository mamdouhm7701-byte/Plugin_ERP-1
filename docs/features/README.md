# Feature workflow and deliverable contract

Revision 4, 2026-11-04. Use the formal package when the user requests a User Story/review-first workflow; routine improvements/fixes proceed within user authorization without forced document approval. Discuss work in Egyptian Arabic. Write USER_STORY.md and MANUAL_TEST_CASES.md in professional Arabic throughout, including headings, requirements, business rules, acceptance criteria, steps and expected results. Keep other technical documentation, code, identifiers and file/class/method names in English. The requested User Story is the only routine approval gate, including its named UI/UX/design scope; this supersedes the original dual-document and separate-execution gates for scope already authorized by the Story or user instructions.

Use Arabic equivalents of As a / I want / So that and Given / When / Then in the User Story. Keep requirement, acceptance and test IDs stable in their existing Latin identifier format for traceability.

## Lifecycle

Proportional default: a straightforward feature is reviewed through a short Arabic Story in chat, a simple annotated screen/modal and concise test cases. Supporting impact, traceability and implementation notes can be compact/combined. The file list below is a content reference, not a requirement to create a large review package for every task. Keep implementation details out of user-facing copy and avoid extra UI stages/controls without a business need. This explicit simplicity preference supersedes earlier exhaustive packaging defaults.

`DRAFT` -> `BUSINESS_REVIEW` -> `USER_STORY_READY` -> `AWAITING_APPROVAL` -> `APPROVED_FOR_AUTOMATION` -> `AUTOMATION_IN_PROGRESS` -> `AUTOMATION_READY` -> `VERIFIED`.

Record manual-design readiness separately, not as an approval dependency. Preserve historical statuses but do not introduce another routine execution approval gate for already authorized scope.

Use `BLOCKED` when a feature cannot progress, with its reason and next dependency. Never auto-advance approval gates. VERIFIED requires actual approved-scope execution evidence and satisfied acceptance criteria; partial execution is not complete verification.

## Files to prepare for review

| File | Required contents |
| --- | --- |
| `USER_STORY.md` | Feature ID/title/module, revision/date/status, business objective/value, target role, priority only if supplied/approved, dependencies; As a / I want / So that; uniquely identified requirements/rules; permissions, states, accounting/data-integrity/audit/calculations; preconditions/main/alternative/exception/error flows/postconditions; identified Given/When/Then criteria; technical impact; developer handoff, exclusions, questions and Definition of Done. Include implementation boundaries, local verification scope and any intended live environment/selections/data creation/cleanup limits so a single Story approval can cover the stated work. Do not insert unrequested production/delivery operations. |
| `IMPACT_ANALYSIS.md` | Existing versus proposed behavior with source references; confirmed requirements, recommended improvements, potential business risks, technical constraints, open questions and assumptions requiring approval; affected components/modules/APIs/data/permissions/tests/compatibility, regression impact and financial/report/audit implications. Recommendations are not approved requirements. |
| `MANUAL_TEST_CASES.md` | Revision and feature ID; each case's ID, requirement and acceptance IDs, title, description, type, priority, preconditions, realistic data, detailed steps with relevant per-step expected results, final expected result, dependencies, automation candidacy and status. Flag any undetermined expected result rather than inventing it. |
| `TRACEABILITY_MATRIX.md` | Business requirement -> acceptance criterion -> manual case -> automation class/method; designed/implemented/executed/outcome states separately; uncovered/duplicate scenarios and regression impact. `Not implemented`, `Not executed` and `Blocked` must remain visible. No invented existing feature IDs. |
| `AUTOMATION_PLAN.md` | Existing components, candidate scenarios, changed-file plan, fixture/isolation/cleanup, waits/locators/assertions, dependencies, parallel safety and execution risks. In the requested Story workflow, implementation follows Story approval only. |
| `APPROVAL.md` | Exact User Story revision/hash and actual response/approver/time/evidence; authorized scope and material Story invalidation history. Default Story approval to PENDING. Manual Test Cases are NOT REQUIRED for approval; retain revisions/hashes only for traceability. Record execution scope/readiness rather than another routine approval request. |
| `AUTOMATION_REPORT.md` | Actual changed files, reuse, manual mapping, pending dependencies, readiness/risks. During authorized execution append actual scope/revision/results/logs/evidence and cleanup outcomes. Never invent results during discovery. |
| `UX_REVIEW.md` (when useful for UI work) | Current screen/journey evidence, roles/tasks, friction, usability/accessibility/RTL/responsive findings, recommendations, risks and explicit unknowns. No invented user research or claim of live observation. |
| `UI_DESIGN.md` (when useful for UI work) | Revisioned flow/wireframe/mockup/prototype or annotated layout/state specification and actual artifact links; existing components/visual language, labels/actions, financial data presentation, accessibility, RTL/viewports and developer handoff. Record whether each design is proposed or implemented. |

Business analysis, risks and open questions belong in IMPACT_ANALYSIS and USER_STORY; separate duplicate documents are unnecessary unless the feature needs them. All files must identify the feature/revision and source or approved requirement provenance.

## UI/UX and design in a requested Story

For user-facing changes, follow [UI/UX design standards](../project/UI_UX_DESIGN_STANDARDS.md). Include relevant journey/state coverage and measurable UX acceptance criteria in USER_STORY.md. If the change materially affects layout or interaction, present a useful revisioned design/reference before Story approval. Record the exact design revision in the Story/approval scope; Story approval is the only approval gate. Optional supporting design documents remain English; proposed on-screen Arabic copy and the Arabic Story/manual cases remain readable for the user.

Cover relevant loading/empty/error/success/permission/unsaved/concurrency states, form/table usability, accessibility, RTL/mixed numerical content and supported viewports. Map UX criteria to manual/automation coverage and assess visual fidelity separately from business correctness. Routine within-scope design refinements are autonomous; material changes to approved business behavior, workflow/navigation scope or permissions require revised Story approval. Do not add UI documents to non-UI tasks or implement imaginary frontend code in this QA repository.

## Manual test design

Evaluate positive, negative, boundary, required-field, input-data, business-rule, permission/role, workflow/state, integration, regression, duplicate prevention, error handling, data integrity, accounting consistency, audit, concurrency, date/currency and security-related functional scenarios. Include applicable meaningful cases only; state why significant categories do not apply. Use independent, reproducible and maintainable scenarios, with realistic ERP data and deterministic assertions. Newly found missing requirements return to review.

## Single Story approval and autonomous follow-through

Prepare a concrete developer-ready Story with business/impact review and enough supporting design to assess scope. Present the Story and available supporting links, then request approval of that feature's User Story revision only. Do not delay an otherwise reviewable Story to finish exhaustive tests. For example: `Approve ERP-001 User Story r2 for its stated scope.` This is a format example, not approval of a real feature.

After approval, autonomously finish/improve Arabic manual tests, automation, scoped helpers/fixes, traceability, reports and knowledge. These deliverables and ordinary refinements do not need separate approval. An unambiguous response to a single identified Story request suffices; record its context rather than demanding ceremonial wording.

Only material changes to approved business outcomes, accounting/security rules or scope require revised Story approval. Adding coverage for an existing requirement or fixing test/implementation defects is not a new gate. Never weaken assertions or alter approved behavior to obtain passing results. A general workflow preference does not approve a pending feature.

## Automation and execution

Read architecture and relevant current POM/scenario/fixture/suite source. Follow existing conventions and reuse verified components. Map feature automation to manual IDs. Necessary existing-test changes and performance refinements are permitted within authorized task/Story scope; explain rationale and preserve coverage. Unrelated global refactors remain outside scope.

Readiness: `READY FOR REVIEW`, `PENDING UI IMPLEMENTATION`, `PENDING LOCATOR VERIFICATION`, `BLOCKED BY DEPENDENCY`, `READY FOR AUTHORIZED EXECUTION`. Readiness reporting is informative, not another approval gate. Continue verification already covered by the approved Story or user task, including local checks and explicitly scoped live runs/owned cleanup. Missing live environment/data scope requires targeted clarification before dependent operations; repository access alone does not supply it.

Production changes, broad external deletion/recovery, commits, pushes, CI and report delivery are not implied by routine feature approval; they need explicit user authorization. Documentation/prompt maintenance does not authorize a feature implementation or test run.

After authorized execution, distinguish failures, setup/cleanup failures, skips and blocked cases; retain evidence and reconcile Story scope before VERIFIED. Update affected knowledge and synchronization metadata. Approved future behavior remains planned until implemented and verified to the stated extent.
