# MIN-PERF-D1 implementation

Revision D1, 2026-11-17. Source: `TestCodeex`, HEAD `0efb364b6d0927b4d4c6ebee0e613b143a0f5576` plus the preserved working tree. The repository-wide analysis baseline remains `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a`.

## Authority and boundaries

The user approved the chat design MIN-PERF-D1 and explicitly requested implementation and appropriate local tests only. No live ERP/HR session, browser, provisioning, recovery, external cleanup, delivery, CI dispatch, commit or push was authorized or performed. This is a QA-client infrastructure change; it does not modify the ERP application.

The approved design is the preceding MIN-PERF-D1 chat response. This implementation note does not approve historical pending Stories/manual cases or authorize future live qualification. See the dated entry in `docs/features/PERF-STORE-001/APPROVAL.md`.

## Sharing settings

- `fixture.sales.browse.scope=case|class|measured` overrides only the sales `browse-pair` dataset. `measured` is the default in the absence of explicit sales/general settings and resolves to class only for the seven qualified methods listed below. An invalid explicit value is rejected before branch preparation.
- Without that override, existing sales `fixture.dataset.scope` fallback remains. Other datasets retain their previous resolution. `fixture.pagination.scope` remains independent.
- Local Studio passes the sales-specific override and no longer derives `fixture.dataset.scope` from `shareSalesBrowseData`. The existing switch and its clarified help text remain the only UI control.
- `PurchaseTestData` and all purchase provisioning/cleanup code remain unchanged. A general `case` still vetoes purchase sharing; otherwise the explicit purchase scope precedes the general fallback, then the default `case`.
- Studio does not introduce automatic propagation of arbitrary parent JVM sharing properties. Snapshot decisions come from the child process's effective properties.
- GitHub rejects enabled sales-browse sharing and nondefault pagination sharing before dispatch. Its workflow inputs and normal execution behavior remain unchanged.

The intended correction is that the sales switch no longer enables or disables purchases as a side effect. Explicit legacy purchase/general settings retain their existing precedence on paths that already supply them.

## Saved runs

New run requests carry `sharingSettingsVersion=3`; version 2 is historical and cannot be replayed under the changed default policy. Effective settings include each sharing scope and the property/default that resolved it. History reads actual settings from `effective-settings.json`, or `matrix-summary.json` for matrix execution.

Issue replay rejects missing, legacy or incompatible evidence rather than reconstructing it from the old boolean. Existing target/selection checks remain. The parent passes the saved expected snapshot, and `BusinessStabilityChild` compares it against actual child properties before preparation. Reading history never rewrites historical evidence. An ordinary new run is still available when issue replay is incompatible.

## Effective plan evidence

`RunSettingsEvidence` extends the existing `effective-settings.json` after final filtering/ordering and resource/capacity limits. It records requested browsers, selected limit, planned XML ceiling, reduction reasons, code/profile fingerprints, sharing decisions, whether worker sharing is active, and relevant performance/reporting settings. It omits target URLs and credentials from this new settings snapshot.

`XmlSuiteCatalog` records the resulting plan's ceiling instead of reporting one browser for every ordinary XML selection. A ceiling is not observed utilization. The method-selection manifest remains method-level evidence, not a DataProvider invocation/repetition ledger. No deduplication, selected coverage, ordering or dependency changes are introduced.

## Timing boundaries

`performance.json` now carries a timeline alongside existing cumulative rows:

- Native/local run timing begins after accepted settings and before preparation/planning; user dialog time is excluded.
- GitHub timing includes its preflight/planning/preparation but excludes workflow checkout/compilation.
- `executionSchedulingStarted` ends initial preparation/planning. Later class/fixture setup remains within the scheduled execution interval and retains its invocation phase measurements.
- `finalCleanupStarted` and the frozen cleanup-completion time include final pool cleanup and branch confirmation. Completion distinguishes clean, retained audit, deferred cleanup, setup failure and recovery-required outcomes.
- Synchronous report intervals include their operation and overlap with the run. Detached report launch time does not establish detached job completion. Browser/report opening behavior is unchanged.

Request scopes bind measurements to one output/phase on their owner thread. Existing instrumented fixture attempts can therefore be recorded during setup/final cleanup without a current TestNG result. Nested wrappers do not duplicate request rows. Independent cleanup owner threads explicitly bind their measurement scope.

Embedded branch commands return one sample per actual Vue dispatch. These use `branch-dispatch.*` operations to distinguish browser dispatch duration from Java fixture-attempt duration. Lost branch responses mark measurement incomplete and record an unknown outcome; they do not invent a request count or repeat a create/delete.

Only instrumented fixture attempts and branch dispatches are covered, not all browser HTTP traffic. Guard/readback/lock/journal timings retain their existing meaning. Nested and parallel durations must not be added to wall time. No request percentiles or live speedup are claimed.

Evidence write failures preserve operation results and original cleanup failures. `measurementIncomplete` prevents publishing a completed performance-history copy for that output. Recovery ownership files and application failure evidence remain authoritative for cleanup.

## Worker diagnostics

`worker-stores.json` retains existing counters and adds in-memory diagnostics: borrowers started/released/unresolved, requested slots, lease intervals, creation attempts, slot reuse between borrowers, repeated requests within one borrower, refusal stages and pool count.

`reuseChecks` retains its historical meaning. A slot served repeatedly within one borrower is not counted as cross-borrower reuse. Diagnostics are not serialized into recovery journals.

Availability snapshots are immutable/volatile metadata published after release/health checks or blocking/cleanup. Runtime observes other pools without acquiring their monitors while holding a pool monitor. A create with another released candidate is only a metadata opportunity, not a health proof or measured saving. No extra ERP request is made for diagnosis.

Physical thread-based allocation, eligibility, two-slot recipes, financial checks, dependency order, store/account/unit locks and final cleanup concurrency remain unchanged. Logical leases, additional run-wide master sharing, expanded purchase/E2E eligibility and HR optimization are deferred.

## Local contract traceability

- D1-C01: `PurchaseSharingCompatibilityTest.salesSwitchCannotAlterPurchases` covers five existing purchase-resolution combinations with both sales-switch values; `PurchaseAccountReuseTest` retains existing fixture expectations.
- D1-C02: `SalesPaginationReuseTest.salesOverrideChangesOnlyBrowsePairAndKeepsPaginationIndependent` checks actual fixture identities, fallback/override and independent pagination.
- D1-C03: `MinPerfEvidenceTest` and `StudioRunOptionsTest` cover subprocess arguments, remote rejection, effective plan evidence, legacy/changed replay and child-side validation.
- D1-C04: `RunPerformanceTest` covers scoped/nested attempts, original failures, unknown branch responses, wall/report boundaries and failed evidence persistence.
- D1-C05: `WorkerStoreDiagnosticsTest` and `WorkerStoreRuntimeTest` cover identity-preserving counters, failed release, cross-thread candidate observation without transfer, and diagnostic-write failure after successful cleanup.
- D1-C06: `scripts/min_perf_branch_transport.test.cjs` executes the actual embedded branch scripts against an in-memory service and verifies unchanged request order/refusals. Existing fixture transport contracts use a temporary `window` shim under `target/min-perf-d1`; no browser is launched.

These are offline infrastructure contracts, not executed business/manual cases. Final results and known pre-existing maintainability findings are recorded in `docs/project/SYNC_STATE.json` and `target/min-perf-d1`.

## Future qualification

Live qualification is pending separate environment/selection/data authorization. Compare identical invocations, business profiles, effective settings and browser limits, with at least three alternating paired measurements for any performance claim. A successful local contract run does not qualify live isolation or promise faster execution. Implement logical leases only if subsequent evidence demonstrates worthwhile avoidable resource creation.


## Authorized Smoke comparison - 2026-11-18

The user explicitly authorized six sequential ERP Smoke runs on Cloud / Demo with the proposed identical settings and a three-browser limit, stopping the comparison on any cleanup failure. No HR, CI, commit or push was authorized or performed. A separate Studio run held the shared workspace gate initially; this task waited until its completion and confirmed branch deletion, without stopping or modifying that run.

A is the byte-verified pre-D1 snapshot including the pre-existing local changes; B is the current D1 snapshot. Detached local worktrees preserve the original checkout. Both compiled without executing additional tests. The same temporary entry adapter and frozen scheduling history selected the same 12 invocations and effective settings. Each run used a fresh JVM, browser sessions and owned branch. The limit was three browsers; exclusive stages and existing serial final cleanup may use fewer. Measurements cover child process start through exit, including preparation and cleanup; compilation is excluded.

Actual order and outcomes:

- 01-A: 607.006 seconds; 12 passed, zero failed/skipped; 6/6 stores removed, branch DELETED, no pending journals.
- 02-B: 621.029 seconds; 12 passed, zero failed/skipped; 6/6 stores removed, branch DELETED, no pending journals.
- 03-B: 658.395 seconds; 12 passed, zero failed/skipped; 6/6 stores removed, branch DELETED, no pending journals.
- 04-A: 592.217 seconds to unsuccessful completion; 12 passed, zero failed/skipped; only 2/6 stores confirmed removed. Branch cleanup reports RECOVERY_REQUIRED; the registry remains VERIFIED. Six exact recovery journals remain. This duration is not a successful full-lifecycle comparison sample.
- 05-A and 06-B: NOT STARTED because the comparison stopped at 04-A cleanup failure.

All four runs retained the requested three-worker limit and had zero configuration failures. Total functional observations: 48 passes. Successful case execution does not establish successful cleanup. Only one complete A/B pair exists; no aggregate speedup or regression conclusion is supported. Smoke does not exercise sales browse-pair sharing. Request coverage differs between A and B, so request-row counts are not comparable.

The 04-A temporary adapter retained IllegalStateException but omitted its detailed message/stack. Recovery journals, pool evidence and branch-cleanup evidence establish the cleanup failure; the precise root cause is unverified. It occurred in the pre-D1 variant and is not evidence that D1 caused or resolved it. No retry, recovery, extra deletion, guard bypass or remaining benchmark run was attempted. Original journals and detached worktrees are preserved.

Machine-local evidence: `target/smoke-ab-d1-20261118-01/comparison-state.json`, `result-summary.json`, `recovery-evidence-manifest.json`, controller log, per-variant run logs/results, native validation folders, source hashes and fingerprint references. An additional copy of the six pending journals and branch registry is retained under `recovery-evidence`; originals remain authoritative. No credentials or private environment values are copied into project knowledge. Original tracked/nonignored workspace hashes were unchanged before recording these documentation results. HEAD and the repository-wide analysis baseline remain unchanged.


## Fourth-run recovery and completion - 2026-11-18

The user explicitly authorized investigation/fix, cleanup of only the fourth run with preserved evidence, and continuation of only the last two runs with the same settings. No HR, CI, commit or push.

The original fourth-run worker lease journal contains the direct failure: Stores DELETE returned HTTP 500, with the generic message "An error occurred while saving the entity changes. See the inner exception for details." The blocked owner retained its store and account records. The subsequent pool was not attempted after that failure. The temporary benchmark observer had printed only IllegalStateException; its failure handlers now print the full causal stack into the existing redacted run log. This correction is confined to ignored benchmark helper code; no fixture recipe, purchase behavior, retries, financial checks or application source was changed. Compilation of both helper entry points passed. No extra business suite was run for diagnosis.

Guarded live diagnosis selected and verified the exact fourth-run profile/branch and performed read-only store, branch and existing inventory/sales list queries. The failing store remained, its branch membership was absent, and no current stocktaking, shortage, overflow or sales rows were found for the owned stores in those queried lists. These observations do not identify the hidden database exception. The service error did not recur during subsequent exact recovery; no permanent backend fix or proven transient database diagnosis is claimed.

Existing WorkerStoreRecovery recovered only the two remaining exact scopes for the fourth run. Origin/profile/branch ownership, dependency journals and unchanged account/configuration checks remained in force. Store deletion readbacks and account cleanup succeeded. Pending journals were empty before BusinessBranchCleanup deleted and confirmed the exact branch. The original journal files remain present as empty completed journals; the seven original failure snapshot files retain their verified hashes. The historical fourth-run completion and pool metrics were not rewritten as an initially successful cleanup. Recovery results are stored separately.

The memory gate initially declined continuation below the unchanged 2.75 GiB threshold for three workers. No fifth run started then. After the user closed unused applications, free memory was sufficient and normal protection remained enabled. Actual free-memory snapshots are in resumed run evidence; host load was not experimentally controlled.

- 05-A: 625.069 seconds (10m25s), 12 passed, zero failed/skipped/configuration failures; 6/6 stores removed, branch DELETED, pending journals empty.
- 06-B: 641.778 seconds (10m42s), 12 passed, zero failed/skipped/configuration failures; 6/6 stores removed, branch DELETED, pending journals empty.

Final outcome: all six authorized runs executed with 72 functional passes and zero failures/skips/configuration failures. All six branches are confirmed DELETED, with no task-owned pending fixture/attempt journals. Only fourth-run resources were recovered; the last two runs used new normal owned resources and cleanup. The originally failed fourth lifecycle duration remains invalid for timing comparison. Two complete paired lifecycle samples remain, so the planned three-pair performance comparison is incomplete and no aggregate speedup claim is supported. No replacement run was started.

Authoritative machine-local final evidence: `target/smoke-ab-d1-20261118-01/final-verification.json`, `recovery-investigation.json`, `A2-recovery-attempt-01/completion.json`, `A2-recovery-attempt-01/branch-cleanup.json`, `recovery-evidence-manifest.json`, and `comparison-resumed-state.json`. Original `comparison-state.json`, fourth-run logs/metrics and original failure snapshots are retained unchanged. A/B sources and launch fingerprints remain the same; the helper change affects failure logging only. Original source HEAD remains `0efb364b6d0927b4d4c6ebee0e613b143a0f5576`; repository-wide baseline remains `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a`.


## SALES-BROWSE-AB-B1 executed comparison - 2026-11-18

The user explicitly approved six sequential case/class runs on the same pinned B snapshot in Cloud / Demo, three browsers with resource protection, unchanged purchases and confirmed cleanup before each next run; stop and preserve evidence on cleanup failure. HR, CI, commit and push were excluded. The later "continue" instruction resumed the same scope, not a replacement run.

The pinned B worktree is `C:/Users/pcx/Desktop/ERP_AB_D1_20261118/B`. HEAD remained `0efb364b6d0927b4d4c6ebee0e613b143a0f5576`; all 1,593 entries in the previous B source manifest initially matched, and 3,479 source/build file hashes matched before every child and at final verification. The original workspace had no changed manifest inputs during execution before this knowledge update. Global baseline `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a` is not advanced. No fixture, application, purchase resolver or production source was edited. Temporary compiled measurement/controller adapters live only under ignored target evidence.

Each run selected seven existing read-only browse-pair methods from Invoice.SalesListCoverageTest: ownCustomerFilterReturnsOnlyOwnDocuments, exactCodeFilterFindsOwnedDocument, notesFilterFindsOwnedDocument, sortingCodeKeepsOwnedRecords, clearingCodeRestoresOwnCustomerScope, clearingNotesRestoresBothOwnedInvoices, conflictingCodeAndNotesRecoverWhenBothMatch. Methods remained sequential within one class instance. Fixed parallel controls were Invoice.SalesInvoiceCoverageTest#savesOwnedItemFromPicker and Purches.PurchaseInvoiceCoverageTest#savesOwnedItemFromPicker, followed by the normal branch-policy verification. Ten invocations per run; no DataProvider expansion, extra cases, warm-up or replacement run. The three parallel classes obeyed the existing isolation allowlist; final verification/cleanup remained under existing concurrency rules.

C means `fixture.sales.browse.scope=case`; S means `class`. General dataset, purchase browse and pagination scopes remained explicitly case; store scope remained worker. Restaurant/NetBased/transaction discount/Periodic/additional tax enabled at 100, Chrome LocalHeadless, API login, conditional refresh, EAGER, frozen longest-first timing history, no video/mail/automatic HTML. Effective settings and XML selection matched in both modes apart from sales scope. Existing sharing guards and financial/configuration checks were preserved.

Per-run seconds below use external monotonic child start-to-exit wall time, including cleanup. Initial preparation/execution/final cleanup are native B timeline intervals and exclude the small external launch/exit boundary remainder. Browse class duration covers Base setup through Base teardown and includes its fixture creation and cleanup. These intervals overlap; do not add class duration to wall time.

- 01-C: total 694.066s; initial preparation 16.330s; scheduled execution 529.564s; final cleanup 140.473s; browse class 519.277s. Ten passed; 14 browse invoices; 54 owned browse fixture records; 4/4 shared worker stores removed; branch DELETED and pending journals empty.
- 02-S: total 474.002s; initial preparation 14.379s; scheduled execution 322.355s; final cleanup 136.076s; browse class 314.027s. Ten passed; 2 browse invoices; 18 owned browse fixture records; 4/4 shared worker stores removed; branch DELETED and pending journals empty.
- 03-S: total 498.442s; initial preparation 15.884s; scheduled execution 348.102s; final cleanup 133.340s; browse class 339.215s. Ten passed; 2 browse invoices; 18 owned browse fixture records; 4/4 shared worker stores removed; branch DELETED and pending journals empty.
- 04-C: total 668.796s; initial preparation 14.596s; scheduled execution 504.325s; final cleanup 146.914s; browse class 496.201s. Ten passed; 14 browse invoices; 54 owned browse fixture records; 4/4 shared worker stores removed; branch DELETED and pending journals empty.
- 05-C: total 694.911s; initial preparation 16.258s; scheduled execution 519.002s; final cleanup 157.131s; browse class 510.850s. Ten passed; 14 browse invoices; 54 owned browse fixture records; 4/4 shared worker stores removed; branch DELETED and pending journals empty.
- 06-S: total 482.860s; initial preparation 19.134s; scheduled execution 316.921s; final cleanup 142.905s; browse class 308.070s. Ten passed; 2 browse invoices; 18 owned browse fixture records; 4/4 shared worker stores removed; branch DELETED and pending journals empty.

Paired savings, calculated as (C-S) and (C-S)/C:

- 01-C / 02-S: 220.064s saved (31.71%); browse-class saving 205.251s (39.53%).
- 04-C / 03-S: 170.353s saved (25.47%); browse-class saving 156.987s (31.64%).
- 05-C / 06-S: 212.051s saved (30.51%); browse-class saving 202.780s (39.69%).

External wall-time median: case 694.066s (range 668.796–694.911, sample SD 14.840); class 482.860s (range 474.002–498.442, sample SD 12.373). Median paired saving is 212.051s and median paired percentage saving is 30.51%; observed percentage range 25.47–31.71%. Paired saving sample SD is 26.690s; percentage sample SD 3.310 percentage points. Browse-class median is 510.850s in case and 314.027s in class. These are descriptive results from three pairs, not a confidence interval or universal causal estimate.

Fixture identities confirmed 14 distinct browse invoices in each case run and two in each class run: 85.71% fewer invoice creations. Each class run used the same two invoice IDs in all seven methods; each case run used seven distinct two-invoice sets. All observed owned browse fixture records matched successful cleanup readbacks. Owned browse fixture-record counts were 54 in case and 18 in class (including membership records, not solely external entities). Customers/items/agents each fell from seven to one; accounts from 12 to six; stores remained two for the browse class. Worker-store eligibility did not expand; four shared worker stores were created/removed per run for the two fixed controls. Purchasing remained effective case and its same save/stock/readback control passed in all six runs; this is focused compatibility evidence, not full purchase Regression certification.

Final outcome: 60 passed, zero failed/skipped/configuration failures, zero observer failures, six owned branches DELETED and no task-owned pending fixture/attempt journals. All six launches matched the same source fingerprint. No cleanup failure, recovery or guard bypass occurred in this comparison. Prior SMOKE-AB-D1 failure/recovery evidence remains unchanged.

Resource gates paused before 04-C and 06-S without starting those children or creating external data. User closed unused applications; the same settings resumed. The recorded gap before 04-C was 80.549s and before 06-S was 9,123.691s (2h32m3.691s). Gaps are excluded from individual elapsed times. Host free memory and server/host load were not controlled, especially across the third pair. Fresh JVM/browser/branch sessions and identical flags do not eliminate that confound. Passive observer overhead is included.

Conclusion: the measured read-only browse-pair scope supports class sharing as a useful opt-in: all three pairs saved time, invoice count fell from 14 to two, and cleanup and purchase controls passed. Keep existing eligibility/ownership safeguards. No global default change, broader eligibility change or Logical Leases implementation is justified or performed by this experiment alone.

Machine-local evidence: `target/sales-browse-ab-b1-20261118-01/final-verification.json`, `comparison-plan.json`, `comparison-state.json`, `expected-selection.json`, `common-settings.json`, `B-integrity.json`, source fingerprint reference, frozen timing history and three controller logs. Per-run effective settings, full redacted exception logs, class timings, fixture identities, per-method fixture keys and cleanup readbacks are under the pinned B target run folders. Resource-stop snapshots are preserved separately. Technical sources are unchanged; knowledge updates only follow verification.


## Measured sales default - 2026-11-18

Explicit user instruction: make class sharing the default only for the measured sales cases, preserve purchasing and run appropriate local tests only. The new `measured` policy defaults to class sharing for exactly these seven methods on the exact Invoice.SalesListCoverageTest class:

- `ownCustomerFilterReturnsOnlyOwnDocuments`.
- `exactCodeFilterFindsOwnedDocument`.
- `notesFilterFindsOwnedDocument`.
- `sortingCodeKeepsOwnedRecords`.
- `clearingCodeRestoresOwnCustomerScope`.
- `clearingNotesRestoresBothOwnedInvoices`.
- `conflictingCodeAndNotesRecoverWhenBothMatch`.

Every other class/method defaults to case. In particular InvoiceListTestCases and the other SalesListCoverageTest methods are not added to the default qualification. SalesListActions binds the actual TestNG Method and concrete class to its own SalesTestData after the existing scenario setup. Both the read-only wrapper and dataset keys resolve the same instance-owned context. No global system property is changed per method, no fixture recipe/stock rule changes and no method parallelism is introduced. Existing pre/post invoice ownership and immutable snapshot verification remain.

Explicit `fixture.sales.browse.scope=case` disables sharing; `measured` restores the qualified policy. Existing explicit `class` sales/general opt-ins retain their prior behavior. Legacy general case remains effective when no sales-specific override is provided. Pagination, purchases, worker-store allocation/eligibility, financial checks, ownership, locks, recovery schemas and cleanup order remain unchanged. PurchaseTestData raw source hash matched the task-start snapshot.

Local Studio enables its existing switch by default and sends measured; disabling it sends case. Help text explains the seven-case limit. The local-only enabled flag is suppressed from remote UI requests so the existing unsupported-remote-option guard is preserved. No workflow input, workflow file or remote dispatch was changed by this task. Saved sharing settings version is 3 and includes the exact qualified class/method list, class scope for qualified cases and case for others. Historical v2 evidence remains readable and immutable; replay rejects it instead of silently changing the saved meaning. The separately pinned benchmark B snapshot and its recorded 60 passes are unchanged; they are not relabelled as live verification of this new integration.

Local verification: 95 Java tests passed, zero failures/errors/skips and zero HR cases; TypeScript and UI build passed. New fixture contracts simulate all seven cases using the existing API stub: two invoices reused and deleted once, unmeasured methods/classes isolated between qualified calls, explicit case producing 14 invoices, independent pagination and rejected dataset mutation. Purchase compatibility exercises the actual unchanged resolver with absent/case/class/measured sales modes. Existing cleanup/recovery/account, settings/history/replay contracts were included. The first local run exposed a stub that ignored dealerId filtering with multiple fixture groups and one replay test still using version 2. Corrected the stub to honor the existing application query and updated the test fixture, retaining contamination assertions. No application behavior was weakened.

Scoped Google Java Format 1.28.0 AOSP verification passed; zero new scoped maintainability findings. The existing oversized SalesTestData remains a pre-existing finding. Scoped credential checks found zero issues. Logs and original working-tree backups are retained under `target/measured-sales-default`. No live ERP/HR/browser session, recovery, external data mutation, CI, commit or push. No live test of the new default was requested. Source HEAD remains `0efb364b6d0927b4d4c6ebee0e613b143a0f5576`; global analysis baseline remains `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a`.


## Measured default live qualification - 2026-11-18

The user authorized one Cloud / Demo live round using the same SALES-BROWSE-AB-B1 ten-invocation scope and three browsers, confirming purchases and cleanup, stopping and preserving evidence if cleanup failed. The user subsequently instructed: "وقف منع الموارد ده اشتغل عادي". ResourceProtection was therefore false for this run choice only; no global resource-policy, Studio setting or source file was changed. Native workspace execution locking, application capacity checks, branch/profile/origin ownership, financial checks, dependency-order cleanup and failure preservation remained enabled.

Ran the current locally verified measured-default implementation in the original workspace, not the older pinned benchmark B worktree. No sales-specific or general dataset JVM override was supplied. The actual effective sales policy was measured with source default and sharing version 3. Purchase browse and pagination were case, stores worker. Other settings retained Restaurant/NetBased/transaction discount/Periodic/additional tax enabled at 100, Chrome LocalHeadless, API login, conditional refresh, EAGER, same frozen scheduling history, no video/mail/automatic HTML. Exact selected classes, methods and XML order matched the approved comparison. One fresh JVM, browser group and owned branch; no retry or replacement round.

Observed outcome: ten passed, zero failed/skipped/configuration failures and zero observer failures, selected browser limit three. All seven qualified methods reported actual shared-browse resolution true and used the same two invoice IDs. The unqualified SalesInvoiceCoverageTest control reported false. PurchaseTestData's actual resolver and effective evidence remained case; its unchanged savesOwnedItemFromPicker persistence/stock control passed. The final branch-policy check passed. This confirms the new Method/concrete-class context integration in the approved live scope without forcing class/measured through a sales override.

Cleanup: all 36 passively observed owned fixture records matched successful cleanup records; all four shared worker stores removed, all pools cleaned, branch cleanup and durable registry both DELETED, no pending task-owned fixture/attempt journals. No cleanup failure or recovery occurred. External child start-through-exit elapsed was 605.296 seconds (10m5.296s), including normal final cleanup. This is qualification evidence, not a new matched performance comparison: resource protection differs from the earlier benchmark and host/server load was not controlled.

Before and after the run, 3,479 source/build integrity hashes matched; the launch code fingerprint matched. No original workspace source/settings/documentation hash changed during execution before this knowledge update. Original source HEAD remains 0efb364b6d0927b4d4c6ebee0e613b143a0f5576 on TestCodeex; global analysis baseline a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a is not advanced. Prior benchmark/default-local-test evidence and recovery journals are preserved. No HR, CI, commit or push. No Studio UI navigation, broader case/profile qualification or global disabling of resource protection is implied.

Machine-local evidence: `target/measured-sales-default-live-20261118-01/final-verification.json`, `live-state.json`, `execution-plan.json`, `source-reference.json`, `integrity.json`, offline selection and settings evidence; run effective settings, per-method sharing resolution and fixture identities, class timings, cleanup readbacks, full redacted run log and native branch/pool cleanup evidence.
