# PERF-STORE-001 — Automation implementation report

Date: 2026-11-01. Status: IMPLEMENTED OPT-IN / LOCAL VERIFICATION; LIVE QUALIFICATION PENDING.

## Authorization

The user explicitly authorized routine improvement without a mandatory Story gate: «لا حسن براحتك لكن اما اطلب يوزر استورى فقط لازم موافقتى الاول». See APPROVAL.md. Neither r1 document is recorded as approved. Existing source requirements and data guards remain binding. No external application mutation or new live run was performed; the existing IntelliJ TestNG process remains untouched.

## Implementation

- `WorkerStoreRuntime` limits opt-in `fixture.stores.scope=worker` to six exact classes and run-owned registered branches. Default is `class`. A run, immutable profile and actual worker thread identify each pool. New class browsers rebind guarded access; the pool stores no driver.
- `WorkerStorePool` / `WorkerStoreJournal` durably register slot owners and complete borrower dependencies before writes. Slots 1/2 are lazy. Dependencies include separate BasicDataFixtures document owners and uncertain writes. Unreleased/dirty borrowers block reuse and final branch deletion.
- `Invoice.WorkerStoreProvider` reuses the sales provisioning/ownership/cleanup recipes. `WorkerStoreHealth` requires exact configuration and all four numeric account balance fields. Missing/unknown fields fail closed; these account DTO fields still need live qualification. No financial tolerance or business assertions were relaxed.
- Fixture constructors register exact module/suffix dependencies while a lease is active. `BaseTest` opens/releases the lease around the existing per-class lifecycle. `BusinessRunListener` starts the scope and cleans it before branch cleanup, also covering policy-round preparation.
- `WorkerStoreRecovery` and cleanup catalogue/dispatcher recover exact scope/owner records after child cleanup. Version/profile/path validation and original sequential deletion remain. Movement ownership fallback verifies the exact pool, original owner journal and a borrower-owned item; borrowed stores never enter class delete lists.
- `worker-stores.json` reports scopes, creates/removals, reuse checks, refusals and cleanup. Existing API/phase timing remains. Eligible selection is unchanged in business XML; local contracts added to CI/local fixture XML only.

## Verification and mapping

| Actual local coverage | Manual IDs / limitations |
| --- | --- |
| WorkerStorePoolTest | M02/M04/M06–M08/M11–M18: lazy counts, slots, dependencies, crashes, lost responses, schema/scope refusal, drift and cleanup. Infrastructure simulation, not live business flows. |
| WorkerStoreHealthTest | M15/M17: field presence, numeric normalization, identity, account/config/balance mismatch. |
| WorkerStoreRuntimeTest | M01/M02/M09/M11/M18: default/exclusions/config, new browser class sessions, durable identity reuse and root cleanup. |
| Existing lifecycle regression selection | 205 passed, zero failures/errors/skips before formatting-only cleanup; standalone runtime selection 2 passed. |

Native sale/purchase/product/transfer/stocktaking data checks (M03–M06), multi-worker native runs, real recovery UI and full policy XML parity/benchmark (M19/M20) have NOT been executed for this feature. No live speedup or completion of all manual cases is claimed. Keep the opt-in disabled until that qualification is scheduled after the user's active run.

## Remaining operational verification

Confirm the live Accounts DTO exposes meaningful currentDebit/currentCredit/prevDebit/prevCredit and store branch/account fields; unknown shapes stop reuse. Run a small owned branch pilot and exact recovery check, then comparable class/worker runs including all final cleanup. Check capacity under retained worker scopes. Review complete resource counts, branch absence and pending journals before recommending wider/default enablement. POS/restaurant state changes, accounting/posting, absolute reports and HR remain excluded.

## Completed local CI evidence

The full local CI selection completed with **1,130 passed, zero failures/errors/skips** in the isolated copy. See [saved evidence](evidence/local-verification.json) and [CI log](evidence/local-ci.log). Eight maintainability warnings are in unchanged baseline main-source files; no new warning or Java file over 400 lines was introduced. Google Java Format AOSP was applied to scoped changes. Local CI is not a live benchmark or native business qualification.

## Native Demo qualification and measured comparison — 2026-11-01

Current readiness: **OPT-IN IMPLEMENTED / SIX REPRESENTATIVE SINGLE-WORKER CASES PASSED / MULTI-WORKER QUALIFICATION INCOMPLETE**. Earlier pending statements above are historical; this section records the actual new evidence.

- Same three product/sale/purchase methods, Restaurant / transaction discount / PriceIncluded / Periodic / additional-tax setting on / one headless Chrome, fresh owned branch per mode. Class mode: 3/3 passed, 307.924 seconds through final cleanup; worker mode: 3/3 passed, 226.113 seconds through final cleanup. Saving 81.811 seconds (26.57%) in this single pair. Store lifecycles decreased from five to two. Both branches confirmed deleted, pooled resources cleaned with zero refusals. Do not generalize this percentage to full Regression or call it repeatability evidence.
- The other three eligible classes ran representative native methods: unposted under-review save, 1.25 store transfer, fractional stocktaking. 3/3 passed, one worker, complete pool/branch cleanup. Its folder name contains parallel but the actual XML is sequential; it is not parallel evidence.
- Actual two-worker XML selected four methods: 2 native passes, 2 native skips due to setup Chrome renderer navigation timeouts, and 2 separate setup failures. Two workers held four distinct store identities. Full multi-worker success remains unqualified. Final cleanup initially hit the same browser loading problem; exact journal recovery completed using visible Chrome with temporary NONE page loading, retaining all explicit readiness/ownership/account checks. Both scopes empty and branch deleted. No global navigation setting changed and no business failure weakened.
- First Test environment attempt: UI/API auth did not complete; diagnostic /Users/auth returned HTTP 500; no branch/data created. User explicitly switched qualification to Demo Cloud.
- First temporary harness used an immutable TestNG suite list; fixed the harness and confirmed its created branch deleted. First worker attempt correctly refused a missing Store DTO branchId. Corrected the mapping: store identity/account remain mandatory; optional branch field drift is checked when present; provider's exact branch membership and session/profile guards remain mandatory. Actual Accounts detail fields confirmed currentDebit/currentCredit/prevDebit/prevCredit. Failed worker scope recovered and branch deleted.
- Business branch preparation now honors the existing login.mode API/UI setting, consistent with BaseTest. Both accepted benchmark modes used the same API preparation route. Existing native UI business cases remain native UI cases.
- Latest focused local contracts after these fixes: 22 passed, zero failures/skips. Full local CI rerun is recorded when complete below.

Numeric evidence: [live qualification](evidence/live-qualification-2026-11-01.json). User-readable comparison: ../../../../outputs/run-baselines/2026-11-01_worker_store_reuse_pilot/index.html. Default remains class scope pending broader qualification. Every created Demo branch in this task has confirmed deletion; existing unrelated journals were preserved.

## Delivery incident and corrective guard

Earlier full local CI logs showed SMTP acceptance: the temporary copy retained enabled saved mail configuration, and ReportMail.enabled ignored the supplied -Dreport.mail.enabled=false. No delivery was intended. Corrected ReportMail.enabled to honor an explicit false before reading configured enablement; added ReportMailTest.explicitRunDisablePreventsMailRegardlessOfSavedConfiguration. All subsequent temporary config layers and REPORT_MAIL_ENABLED are explicitly false. The user's original mail configuration is preserved. The native pilot commands used the environment disable throughout. Do not describe the earlier local CI as delivery-free.

All six owned Demo branches created during this task are confirmed DELETED; all associated pool journals are empty. The two-worker attempt remains unqualified despite successful exact recovery. No further native run is active.

## Final local verification after all source changes

Full local CI completed again with **1,134 passed, zero failures/errors/skips**. [Final log](evidence/final-ci-no-delivery.log) contains no SMTP acceptance message; mail is disabled by environment, explicit run flag and temporary verification configuration. Original user settings preserved. Scoped Java formatting, whitespace and 400-line checks pass. Eight unchanged baseline maintainability findings remain outside this change.

## Continued two-worker diagnosis and repeat

After the user requested continuation, a read-only login probe passed four fresh class browser cycles on two workers using unchanged EAGER navigation. The same four native methods were then repeated on two workers: 4 passed / 0 failed / 0 skipped, root status 0. Both independent scopes created/removed two stores each with zero refusals, and branch deletion was confirmed. All seven task-created branches are now DELETED. See evidence/parallel-repeat-2026-11-01.json. Previous renderer failure remains retained; it did not reproduce, so no permanent browser fix or repeated stability guarantee is claimed. Default class mode remains unchanged pending broader suite verification.

## Three-worker completion — 2026-11-01

User authorized qualification at their normal three-browser setting, followed by complete Smoke. First six-class round: 5 passes and one transfer failure while barcode input was disabled; screenshot showed the source store cleared after destination selection. Retained failure. Added exact rendered source/destination selection validation after destination hydration, with source-only reselection on the unsaved form before any item/save mutation; original stock assertions unchanged. 64 focused selection/lifecycle/cleanup local checks passed. Repeated six-class round: 6/6 passed, zero failures/skips, three scopes cleaned, branch deleted; 324.495 seconds through cleanup.

Complete native Restaurant Smoke with PriceIncluded/transaction discount/periodic inventory/additional tax enabled and three maximum browsers: **20 passed, zero failures/skips, process status 0**, **963.932 seconds (16:04)** through branch deletion. The original planner keeps exclusive classes sequential; it does not force three concurrent browsers for stateful cases. Three pooled scopes each created/deleted two stores; no refusals; journals empty; branch confirmed DELETED. All ten branches created across this task are now deleted. No mail sent by these live runs.

Evidence: [three-worker qualification](evidence/three-worker-qualification-2026-11-01.json). Full Smoke is native pass/cleanup evidence, not proof of a speed gain against an unmatched historical suite. Default class mode remains unchanged; worker mode is qualified for the stated six-class scope and this complete Smoke, while broader Regression, policy-round combinations and repeated stability remain unverified. Persistent unrelated Allure step-update messages and TestNG per-suite path warnings remain in raw logs; standalone comparison HTML and all 20 Allure raw result files are available. No permanent fix is claimed for the earlier renderer navigation failure which did not recur in the latest native runs.

## Default enablement requested by user — 2026-11-01

The user asked why the qualified improvement was still not enabled automatically. Set the checked-in performance.properties default to fixture.stores.scope=worker. The native Business run / XML policy runner now enables sharing automatically for the same six exact eligible classes in a run-created, registry-verified business branch. Arbitrary/reference profiles and direct class runs without an owned run retain class lifecycle; no branch is borrowed without ownership. Added an early non-business-profile exclusion before pool startup, preserving the intended unsupported-context legacy route. An explicit class override remains available for comparisons; no IntelliJ option is needed for normal Business run. This does not expand eligibility, change browser count or claim full Regression/policy qualification. Earlier opt-in-only/default-class statements are historical.

Default-enabled full local CI: **1,134 passed, zero failures/errors/skips**. Evidence: evidence/default-enablement-2026-11-01.json and evidence/default-worker-ci.log. No new live data created for the configuration-default change.

## 2026-11-06 cleanup follow-up

Routine user-authorized performance follow-up now bounds final run-owned pool cleanup by the selected browser count, with at most three independent owner-thread browser sessions after disjoint journal/context validation. Store eligibility, class isolation, health checks and accounting assertions are unchanged. Shared or unresolved ownership keeps the sequential route; explicit journal recovery stays sequential. Early report opening remains. Local verification and remote limits are recorded in [Cleanup timing revision 2](../../testing/CLEANUP_TIMING.md) and project synchronization state. No new live trial or improved duration is claimed.

## 2026-11-07 live qualification correction

The explicitly authorized same-settings Smoke passed all 12 cases but retained two stores/accounts and their branch after HTTP 500 delete failures. Parallel store deletion is not qualified. Shared-helper Stores operations now serialize with each other and branch membership changes using the existing monitor; independent cleanup/session isolation remains. New local scheduling contracts verify this gate and failure release. This correction has not had another live run, and no recovery or cleanup was started during the review. See cleanup timing revision 3 and synchronization state for verification.
