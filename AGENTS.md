# ERP project operating instructions

## Start and synchronize

- Communicate explanations, questions and summaries in Egyptian Arabic. Write User Stories and Manual Test Cases in professional Arabic, including their headings, requirements, business rules, acceptance criteria, steps and expected results. Keep technical documentation, automation code, identifiers, class/method names and file names in English. This user-confirmed language preference supersedes the initial English-only deliverable rule.
- Read `docs/project/PROJECT_OVERVIEW.md`, `docs/project/SYNC_STATE.json`, and the knowledge files relevant to the task before editing. Read applicable nested instructions, if introduced later.
- Treat current source as implementation evidence, tests as expectations, approved requirements as intended behavior, and historical reports as dated evidence. Generated documentation never overrides source. Label unverified behavior explicitly.
- Compare branch and HEAD with the last successfully analyzed baseline. Check committed changes, staged/unstaged changes and untracked files. Use the working-tree manifest in `docs/project/SOURCE_BASELINE.json` to distinguish previously analyzed local changes from new changes. Never assume branch equivalence.
- Analyze changed and impacted areas first, including callers, fixtures, suite definitions and shared infrastructure. A missing/unverifiable baseline, rewritten history, major architecture/dependency change or genuinely broad task can justify a broader review. Follow the procedure in `ARCHITECTURE.md`.
- Preserve unrelated user changes. Do not advance the analysis baseline while required analysis is incomplete. Update affected knowledge, the decision/change logs and synchronization state after completed analysis; report old/current commit, impacted modules, updated files and unresolved issues.

## Architecture and authorization

- This is a Java 21 / Maven / Selenium / TestNG automation repository, not the ERP application source. Respect its existing Page Objects, components, scenario bases, fixtures and reporting. Reuse verified components; verify names, methods and selectors in source before using them.
- Read `AUTOMATION_ARCHITECTURE.md`, `AUTOMATION_STANDARDS.md` and relevant source before automation work. Keep ERP and HR setup and suites separate. Do not add frameworks, duplicate helpers, unrelated refactors or global performance changes without approval.
- Never modify production/application code without explicit authorization. Never commit, push, merge or trigger CI without authorization.
- Routine improvement/fix requests authorize the necessary code preparation and non-mutating local verification, including focused local tests. Documentation-only work does not authorize tests. Live suites, browser probes, external writes/recovery and CI still require authorization for their environment and scope; do not start competing live runs.
- Repository access does not authorize a live ERP/HR session, external data mutation or cleanup/recovery. Include intended environment, test selections and data/cleanup limits in a requested User Story or obtain the missing scope as a targeted clarification. If that execution scope is included in the approved Story or explicit user instructions, do not ask for a second execution approval.
- Never delete recovery journals or broad external data. Preserve ownership, origin/branch guards, dependency-order cleanup and failure evidence. Do not run independent mutating processes in the same checkout or against a shared branch merely because drivers are thread-local.
- Never record credentials, tokens, private environment values or recipient details in knowledge files. Do not send reports, email or other messages without explicit authorization.

## Feature lifecycle and approvals

- Follow `docs/features/README.md`. Critically review business, financial, permission, audit and regression impact before coding. The formal User Story approval workflow applies only when the user explicitly requests a User Story/review-first workflow; it is not an automatic gate on routine improvements or fixes.
- When a User Story is requested, produce business analysis, a revisioned Arabic User Story with uniquely identified requirements and acceptance criteria using the Arabic equivalent of Given/When/Then, impact analysis, executable Arabic Manual Test Cases, traceability, risks/questions and an automation plan.
- Separate confirmed requirements, recommendations, business risks, technical constraints, questions and assumptions requiring approval. Do not invent rules or adopt recommendations as requirements. Explain conflicts among source, tests and intended behavior and request a decision when material.
- In a user-requested User Story workflow, STOP before implementation until the User Story alone is approved for its feature ID/current revision; record the actual response in `APPROVAL.md`. Manual Test Cases, plans, code readiness and ordinary test refinements do not require separate approval. Outside that workflow, continue authorized improvements and necessary local verification without requesting document approval. This preserves the user correction: «لا حسن براحتك لكن اما اطلب يوزر استورى فقط لازم موافقتى الاول».
- Only material changes to approved business behavior, accounting/security rules or scope require renewed Story approval. Improve manual tests, automation, helpers, documentation and necessary fixes autonomously within authorized scope; preserve assertions/coverage and justify changes. Do not fabricate approval of a pending Story from this general workflow preference.
- Automation must reference manual case IDs when a feature package exists. Do not invent locators or report placeholders as verified. Report changed files, reused components, coverage, dependencies, risks and readiness; continue already-authorized verification without a redundant approval request. Clarify genuinely missing environment/data scope before dependent live operations.
- Execute only an explicitly approved scope in the authorized environment. Record actual evidence; never label designed/implemented cases as executed or passed. Preserve known application failures instead of weakening assertions.
- Keep approved but unimplemented behavior marked as planned. Maintain traceability and affected project knowledge as work progresses.

## Onboarding boundary

Initial onboarding was documentation and static analysis only on 2026-11-01. No feature, automation implementation, execution, live interaction, commit or push was authorized by that onboarding request. Its baseline includes pre-existing local HR changes; see synchronization metadata. Wait for the user's first feature request after onboarding.
