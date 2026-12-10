# Cost sales/returns GitHub failure triage — 2026-12-07

## Automation-only follow-up — 2026-12-10

Owner clarified that this task repairs QA automation only. Application defects CV2-051, CV2-075 and the unresolved CV2-137 discrepancy retain their original expectations and historical evidence. No new live run or recovery is authorized by this clarification.

Compared the original sales/returns run source c1709337 with current HEAD 8bfe9a8b on codex/verified-migration-20261203. The prior cleanup-cause, authentication classification and outward-edit provenance repairs are already present. Existing unrelated local documentation/report changes are preserved; the repository-wide historical manifest/baseline is unchanged.

Additional source defect: CostV2OwnedCase directly persisted evidence inside its catch/finally blocks. A failed result-file write could replace the original numerical/setup failure or the cleanup exception. The Cost-local completion helper now preserves the first failure and attaches subsequent evidence/cleanup failures as suppressed exceptions while continuing finalization. Journal ownership, cleanup order, native actions, financial assertions and launcher paths are unchanged. Three new offline contracts cover combined failures, cleanup-first failure, evidence-only failure, native blockers and self-suppression safety. The existing Cost local suite includes them.

Current verification logs: target/cost-automation-repair-20261210.log, target/cost-automation-ci-20261210.log, target/cost-automation-python-20261210.log and target/cost-automation-node-20261210.log. Final results are recorded in SYNC_STATE.json after completion. No remote CI/Linux/live pass is implied. Network availability, native action absence and server DELETE failures remain external blockers, not repaired application behavior.

Verification: 113 Cost contracts, 1701 complete Windows CI tests, 34 Python tests and 31 Node tests passed with zero test failures/errors/skips. Initial Maven verify stopped on formatting: normalized CRLF in AUTOMATION_ARCHITECTURE.md, CHANGELOG.md, DECISION_LOG.md and SALES_CREATE_SHEET_COVERAGE.md. The existing formatter also repaired six pre-existing Java formatting violations in SalesCreateCreditLimitTest, SalesCreatePricePolicyTest, SalesCreateSourceTest, SalesCreateUserSession, OwnedBranchOptions and OwnedBranchOptionsTest. Reviewed these as formatting-only changes. Final Maven verify BUILD SUCCESS, including Spotless, reuses the completed tests with skipTests; log target/cost-automation-final-gate-20261210.log. Mail disabled throughout. No test was weakened or removed.

## Scope and provenance

Run [47832315656](https://github.com/mamdouhm7701-byte/Plugin_ERP-1/actions/runs/47832315656), attempt1, completed with failure at committed source `c17093374b4ff6d66cd2eea543ea822df003baae` on `codex/verified-migration-20261203`. Selected suite: `CostCalculationV2/suites/02-sales-returns-testng.xml`, Cloud/Cost, PUBLIC, NET_BASED, TRANSACTION, PERIODIC, PricesAverage, direct sales/purchases. Mail/video disabled. The exact source was clean at launch. Final business invocations:5 passed,3 failed,16 skipped. There were also10 failed setup configurations and2 failed class-cleanup configurations; these are separate from business invocation counts. Completion records `cleaned:false`, `exitCode:2`, `branchCreated:true`.

Downloaded original artifact: `erp-47832315656-1` (id16065014593), retained under `target/github-cost-sales-47832315656`. Only `target/github-run/47832315656-1` and Cost scenario results whose `runEvidence` identifies this run were used; the artifact also contains historical Cost evidence which is not this run's outcome. Original results and journals were not edited.

## Findings

- CV2-137: after native damage quantity edit to6, item stock is94 at unit cost10, but the saved damage line reports cost3, giving18 instead of60. Other independent outward cases CV2-133/134/135/136 and date-history case CV2-190 passed. The recorded numerical discrepancy is real. Original evidence does not retain the pre-edit DTO and sent edit payload, so frontend/backend origin is not established; no expected value was changed.
- CV2-091 and CV2-105 found no document-level native Delete action. They explicitly record blocked native deletion, not successful business deletion. CV2-105 then failed during owned return cleanup because delete outcome could not be confirmed; the cleanup aggregator discarded its nested cause, preventing exact diagnosis of that readback failure. Do not infer a failed or successful external deletion from this incomplete evidence.
- CV2-188 failed before scenario steps while reading branch settings with `Network Error`. Ten later class setups failed authentication without an HTTP response;15 business invocations inherited those setup failures. The16th skip is CV2-091's blocked native action. Server/network availability is an environment problem; exact outage origin is not proven and no credentials failure is inferred.
- Class cleanup also retained an owned store after DELETE returned HTTP500 with a database-save message. The backend inner exception is unavailable. No broad cleanup, repeated uncertain mutation or application-code repair is justified by that message alone.

The uploaded journals contain2 remaining sales movement records and24 purchase fixture records; store fixture journals have no remaining records. This is retained hosted-run evidence, not current external readback and not permission to delete those records.

## Local repairs and affected paths

`FixtureCleanup` now preserves the original first throwable as cause and other independent failures as suppressed exceptions. Summary messages, dependent-parent retention, ownership rules, order, persistence and deletion behavior are unchanged. Regression coverage checks nested network evidence, multiple independent failures, retained records and no parent deletion.

`ApiLoginFailure` emits a safe `AUTHENTICATION_ENVIRONMENT:` category only for transport/no-response, timeout,429 and5xx results. `OutcomeClassification` recognizes it in persisted Allure results. Authentication rules, credential sanitization, statuses and single-attempt behavior are unchanged.401/403, invalid response and unobserved requests remain distinct. Nine regression invocations check safe startup evidence and persisted Allure classification without turning failures into passes/skips.

The Cost-only warehouse edit adapter records the owned document before editing, captured attempts/saves and saved after-state. CV2-134/137 persist that evidence even when editing fails. This improves diagnosis; it neither fixes nor suppresses CV2-137's accounting discrepancy. Existing financial assertions remain.

## Verification and boundaries

Focused offline group:51 passed, zero failures/errors/skips (`target/cost-sales-triage-focused.log`). Python workflow gate:34 passed, zero credential/maintainability violations; Node:31 passed. Complete Windows Maven CI:1696 passed, zero failures/errors/skips; Spotless passed. Final isolated Cost profile:110 passed, zero failures/errors/skips. Full details and source hashes are recorded in `docs/project/SYNC_STATE.json`. Mail/report delivery disabled and build output isolated under `target/cost-sales-triage-checks`.

No new live run, external recovery, application source change, commit, push or remote CI dispatch was performed during repair. Owner retains commit/push. Numerical discrepancy, unavailable native deletion, network outage and retained external cleanup remain open pending separately scoped evidence. Historical analysis baseline `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a` remains unchanged; this is a focused review at the unchanged current HEAD, not repository-wide synchronization. No Linux or repaired-source live qualification is claimed.
