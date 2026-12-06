# Performance optimization handover — 2026-12-06

## User objective and execution boundaries

Continue reducing non-HR ERP test runtime, especially store creation/deletion counts. The user reports that store deletion is slow and problematic in the ERP application itself. Prioritize avoiding unnecessary stores while preserving inventory/financial isolation, assertions, evidence, journals and confirmed cleanup.

Current workspace: G:/مشاريعى/Plugin_ERP. The Desktop path is obsolete.
Do not run HR, Regression, CI, commit or push. Preserve unrelated staged/unstaged changes.
Live qualification was authorized on Cloud / Demo with three browsers, stopping on any test or cleanup failure. Previous resourceProtection=false was retained in qualification configs. No live process should be assumed active without checking.
The user explicitly asked to save this handover and start a new chat. Resume performance work, avoiding further diversion into runner infrastructure.

## Verified performance result

Purchase pair from target/non-hr-perf-quick-20261119/purchase-pair-result.json:
A = 1025.1051225 seconds, B = 658.6515236 seconds.
Saving = 366.4535989 seconds (approximately 35.7479%) in this single pair.
Both purchase rounds passed 13 invocations and confirmed cleanup.
This historical pair does NOT prove savings from the newly added store-sharing eligibility.

## Changes made in this conversation

- scripts/build_run_evidence.py: index results by activity once before per-screen coverage matching. Six existing offline tests passed. Current git status does not show this file modified, so inspect current source/history before claiming it remains an uncommitted change.
- src/test/java/TestSupport/WorkerStoreRuntime.java: add ONLY Invoice.SelectedBranchSalesPolicyTest to ELIGIBLE. Existing BaseTest opens/closes the lease, SalesTestData.store delegates to WorkerStoreRuntime.borrow, and existing health/journal/dependency checks remain in force. Store identity sharing is within the same worker pool. This is not Logical Leases across worker threads.
- src/test/java/TestSupport/WorkerStoreRuntimeTest.java: add the new class to the existing sharingClasses data provider, and assert open returns null for this class under fixture.stores.scope=class.
- Latest focused offline Maven run passed 21 tests, zero failures/errors/skips, BUILD SUCCESS. Log: target/worker-store-policy-offline.log. Last run approximately 11:15 Cairo. Test selection was WorkerStoreRuntimeTest,WorkerStorePoolTest.
- These two Java files currently show staged modifications. Do not unstage, overwrite or commit them. Other changes may predate this chat. Last observed HEAD was 6e5735d676a317127298d01fbf01df4d876b503a, which changed externally during this conversation. Recheck state before editing. No analysis baseline was advanced.

## Historical Smoke recovery

Original interrupted Smoke branch 8c0877e3028243a2 was recovered successfully.
Evidence: target/non-hr-perf-quick-20261119/recovery-smoke-20261206-094344/.
completion.json cleaned=true, branch-cleanup.json DELETED. All ten identified journals were empty after recovery. Original copies remain in interruption-evidence.
Slow initial recovery scan was observed in BusinessBranchCleanup.pendingRecoveryFiles directory enumeration/read operations. Root cause of filesystem slowness was not established.

## Rebuilt qualification on current workspace

target/non-hr-qualification-20261206:
- Offline Java21 Maven test-compile succeeded.
- Fresh helper build, integrity manifest, source-reference and offline selections for Smoke/Sanity/E2E.
- Native Java command arguments used relative project paths to avoid Arabic absolute path encoding problems in ProcessBuilder/javac.
- Smoke completed 14 results: 12 passed, 1 failed, 1 skipped, configurationFailures=1.
- Failure CustomerReceiptTest#AddResetWithSaveTest: expected agent ID but actual null, OUTCOME:NEEDS_REVIEW. Skipped purchase scenario reported base login/setup failure. Root causes not repaired here.
- Cleanup confirmed, zero pending journals, branch c7ae074bbc36c63d DELETED.
- State STOPPED_FUNCTIONAL_FAILURE_CLEANED. Sanity and E2E were never launched.
- Native evidence target/validation/business-a4a59414-c823-46bb-8d1e-1a83b38c7266.
- Native worker-stores.json: 3 pools, storesCreated 1+2+2 = 5, all removed.
- performance-completed.json has cleanup worker-store-finalization 154.1905302s, owned-branch 129.6827194s, eight Stores delete calls totaling 107.1309402s, SelectedBranchSalesPolicyTest.retrySalesCleanup 93.7647437s. Timings overlap, do not sum as wall time or promised savings. Failed run is diagnostic evidence, not a valid equal-scope performance comparison.

## Attempt to measure new eligibility and runner issue

target/non-hr-store-check-20261206:
- Fresh Smoke-only config/selection/build fingerprint, three browsers, Cloud/Demo.
- A temporary Observer threw SkipException in beforeInvocation after first failure. This caused TestNG scheduling to stall. This was an agent-introduced runner problem.
- Saved stalled-thread-dump.txt, then stopped ONLY the recorded child process.
- Exact recovery completed successfully using existing WorkerStoreRecovery and BusinessBranchCleanup.
- Branch 4049102f3234ccce, profile business-44fa519835e91af7: DELETED.
- Recovery evidence and original copies of three lease journals: target/non-hr-store-check-20261206/recovery/. Recovery exited 0 and branch-cleanup.json DELETED.
- Do not use this aborted run for speed comparison.

Temporary runner repair:
- target/non-hr-store-check-20261206/harness/SuiteSupport/QualificationChild.java now sets ITestResult.SKIP and throwable instead of throwing from beforeInvocation.
- Local synthetic verification target/qualification-stop-check/StopCheck.java and parallel-result.log: 3 parallel classes, 3 deliberate failures, 3 later tests skipped, all 3 AfterClass cleanups executed, normal process exit and STOP_CONTRACT_PASS.
- Helper compiled successfully into target/qualification-stop-check, NOT the original live helper-classes directory.
- No live rerun after this repair.
- This is a temporary harness change, not a production repo-wide stop-control fix. Configuration-failure and full real lifecycle behavior still need scrutiny before relying on it.
- Any old integrity manifest must be regenerated for altered helpers. Never overwrite old evidence or silently reuse stale class files/fingerprints.

## Next performance action

Prepare an equal-scope before/after measurement focused on SelectedBranchSalesPolicyTest and eligible store borrowers, same current source except eligibility flag/controlled variant, same three-browser scheduling and Cloud/Demo settings. Measure total time, setup, store creation count, pool/thread identities, reuse candidates, store deletion and cleanup tail. Preserve purchase behavior. A failed or partial run cannot establish savings.
Current new optimization is locally verified only. No new live savings in seconds have been established.
Use existing components; avoid broad concurrency changes to compensate for application-side store deletion latency.

## Continuation completed — 2026-12-06

Resumed from handover HEAD `6e5735d676a317127298d01fbf01df4d876b503a`; current branch `codex/verified-migration-20261203`, HEAD `917a433d2aef848d1f9266b1c3b344bc58dd26a1`. Relevant intervening fixture extractions and lifecycle callers were reviewed; pre-existing synchronization edits were preserved. Historical baseline/source manifest were not advanced.

### Implemented store reduction

`SelectedBranchSalesPolicyTest` uses the existing `SalesTestData.itemInPrimaryStore()` recipe for its auxiliary item and captures its initial balance in store 1 only. Inherited preparation previously created unused control store 2. Policy tests use their taxable/exempt items in store 1; their tax, discount, persistence and stock assertions are unchanged. New `SalesScenarioTest.initialBalanceStores()` defaults to `[1, 2]`, preserving other sales tests. Purchasing, scheduling, ownership, health, journals and cleanup guards are unchanged.

New `Invoice.SelectedPolicyStorePreparationTest`, included in `ci-testng.xml`, compares actual fixture counts, primary quantity/cost and complete owned-fixture removal against ordinary two-store sales preparation.

### Successful focused live pair

Evidence: `target/non-hr-store-pair-20261206/comparison.json`, with configs, helper/baseline sources and classes, integrity/source fingerprints, complete selections and logs retained in that directory. Both rounds used Cloud / Demo, Public, transaction discount, net-based tax, periodic stocktaking and maximum three browsers with identical native parallel/exclusive scheduling and eight invocations. This is a focused selection, not full Smoke qualification; historical failed Smoke evidence remains unchanged.

A loads the HEAD policy class from separately compiled baseline classes; B loads the optimized policy class. All other classes/settings are identical. Both retain the earlier worker-store eligibility addition, so this pair does not measure that addition alone.

- A: 617.3105229 seconds, 8/8 passed, zero skips/configuration failures. Eight stores created/removed, including two in the isolated policy pool. Native evidence `target/validation/business-177bf7a9-e527-4384-a5af-2b515db08169`; branch `641fac2290226faa` DELETED, pending-journal list empty.
- B: 552.5625411 seconds, 8/8 passed, zero skips/configuration failures. Seven stores created/removed, including one in the isolated policy pool. Native evidence `target/validation/business-de4cc99f-1ad4-4805-98dc-904aedf3f546`; branch `c2f9b2da149c5bfe` DELETED, pending-journal list empty.
- Confirmed reduction: one store creation/deletion lifecycle avoided; 12.5% of selected stores, 50% of policy-class stores.
- Observed wall reduction: 64.7479818 seconds / 10.4887% in this pair. **No attributable runtime speedup established:** branch setup/removal alone improved by 75.2500563 seconds. Wall excluding these measured branch intervals was 496.60089 seconds in A versus 507.1029645 in B.
- Aggregate Stores delete time: 98.3161166 seconds / 8 calls versus 92.7712834 seconds / 7 calls. Worker-store finalization: 155.2892679 versus 158.4776701 seconds. Nested timings overlap; do not sum them as wall time. Fewer deletions are proven; a faster cleanup tail is not.

Both runtime measurements report `measurementIncomplete=false`. Allure step-update warnings remain in both logs; no report-system repair was attempted. Additional offline temporary-observer checks covered before-class/before-method failures: no test bodies ran, all three always-run class cleanups executed. This is not a repository-wide runner change.

### Verification and remaining limits

Focused contracts: 22 passed. Full Windows Java 21 Maven local CI-profile contracts: 1660 passed, zero failures/errors/skips (`target/performance-local-gate-20261206.log`). That gate stopped at one CRLF line in this handover; LF-only correction followed by `-Pci -DskipTests verify` passed packaging/Spotless (`target/performance-local-gate-package-20261206.log`). Python policy/unit checks and 31 Node transport contracts passed; delivery disabled. This is local evidence, not fresh GitHub/Linux CI.

No live HR, full Smoke, Sanity, E2E, Regression, external recovery, email, commit, push, merge or remote CI. Both processes exited normally and task-owned cleanup is confirmed. Repeated balanced measurement is needed for causal runtime attribution; do not advertise 10.49% as a proven optimization saving. Keep the prior eligibility-only benefit unproven.

## Sales fixture audit continuation — 2026-12-06

User authorized reviewing remaining sales tests, removing verified unused second stores and measuring creation/deletion/cleanup separately from branch lifecycle. HEAD remained `917a433d2aef848d1f9266b1c3b344bc58dd26a1`; branch unchanged. Prior staged/unstaged work was preserved. This continuation did not stage, commit, push or change the historical analysis baseline.

### Verified scope and implementation

Reviewed SalesScenarioTest callers, indirect assertStock/create/rejectSave paths, report store filters, fixture creation and cleanup. Retained the control store wherever it is asserted or filtered, including ordinary sales form/invoice/return/order flows, stock reports/movements and tax invoice review. Existing under-review preparation already uses one store.

- `SalesFinalRoundingTest`: auxiliary preparation uses existing primary-store recipe and initial snapshot only in store 1. Precision items, monetary and stock assertions unchanged.
- `SalesNetBasedDraftTest`: both independently owned items use indexed primary-store preparation; initial snapshot only in store 1. All four document routes, discount/tax totals and profile readback remain unchanged.
- `ItemBarcodeReportContentTest`: selected and excluded control items remain distinct and both use store 1; item/name/unit/price and exclusion assertions remain unchanged.
- `SalesTestData.itemInPrimaryStore(int)` delegates to existing `SalesFixtureDefinitions.stockedItem(index, false)`. The no-argument method preserves index 1. Removed the unused private changeBranchStore forwarding method to retain the existing 400-line budget; actual membership/cleanup still uses SalesBranchStores. Default `item(index)` still provisions both stores. No purchase change, framework, allocation/concurrency expansion or weakened assertion.
- Extended existing offline `SelectedPolicyStorePreparationTest` to cover exact preparers, indexed item identity, per-case item/customer isolation, retained default control recipe and complete owned cleanup.

### Successful equal-scope comparison with negative timing evidence

Evidence root `target/non-hr-sales-store-audit-20261206/`, analysis `comparison.json`, reproduction/analysis scripts under target. Baseline snapshots of all three classes match hashes from the previous successful measurement integrity manifest. A uses those separately compiled baseline classes; B uses optimized classes; all other current classes and settings are identical. Fresh helper/integrity/source references retained. Parameterized invocation multisets and complete selection/scheduling manifests match. Maximum browser setting is 3; these exact classes retain native serial/exclusive scheduling.

Cloud/Demo Public, net-based tax, transaction discount, periodic inventory. Each round ran policy verification, two rounding item counts, four draft routes and one barcode case: 8/8 passed, zero skips/configuration failures, measurementIncomplete=false. Both task-owned branches DELETED and pending journal lists empty.

- A: 501.9066912 seconds; six Stores create/delete calls (two per class). Store creation aggregate 1.266 seconds; deletion 65.132 seconds. Native evidence `target/validation/business-386912b0-bfa7-470d-9c3c-d249a27eb124`; branch `faa6557238fc4c38`.
- B: 733.1121237 seconds; three Stores create/delete calls (one per class). Store creation aggregate 4.256 seconds; deletion 65.844 seconds. Native evidence `target/validation/business-7cb4968a-d75f-4c1c-991d-b5ae99de015e`; branch `ce457c80ca0b682f`.
- Confirmed resource reduction: three stores avoided / 50%, with unchanged functional results. No causal runtime saving: B was 231.2054325 seconds / 46.0654% slower. Excluding measured branch setup/removal, A was 403.9193813 seconds and B 654.5319398 seconds, so the increase persists.
- Per-class cleanup seconds A/B: rounding 81.315/77.673, drafts 88.135/125.913, barcode 47.109/48.638. API/invocation timings overlap; do not sum them as wall time. Fewer store deletes did not lower aggregate deletion time in this pair. Root cause of latency variation is unverified. Preserve this negative result; do not claim faster execution or rerun until a positive number appears.

Focused local tests: 35 passed. Complete Windows Java 21 local CI-profile contracts: 1661 passed, zero failures/errors/skips (`local-gate.log`). The first gate then found one long test line formatting violation; formatting-only correction followed by `-Pci -DskipTests verify` passed complete formatting/packaging (`local-package-recheck.log`). Python policy/unit checks and 31 Node contracts passed; report delivery disabled. Existing Allure step warnings preserved. No fresh GitHub/Linux CI, live HR/full Smoke/Regression, external recovery, mail or publication.

Next useful performance work is to diagnose the increased setup/invocation/cleanup latency from retained timings before claiming seconds saved. Store-count reduction is complete for these three verified classes; broad default store removal is excluded.

## Retained-evidence latency diagnosis — 2026-12-06

Static follow-up at unchanged HEAD `917a433d2aef848d1f9266b1c3b344bc58dd26a1`. No test, browser, ERP access or code change. Reproducible analysis and input hashes: `target/non-hr-sales-store-audit-20261206/latency-diagnosis.json`, generated by `target/diagnose_sales_store_latency.py`. Previous raw comparison remains unchanged.

### Separate measurement boundaries

Raw process wall A/B is501.9066912/733.1121237 seconds (increase231.2054325). The accepted-settings-through-confirmed-cleanup timeline is496.3465119/613.0070243 seconds (increase116.6605124). The remaining outside-timeline duration is5.5601793/120.1050994 seconds (increase114.5449201). That last interval combines startup and work after the recorded lifecycle; exact split was not instrumented. Do not classify all231 seconds as ERP scenario slowdown.

Disjoint timeline phases explain the116.661 seconds: before scheduling improved12.536s; scheduling through final-cleanup start worsened136.937s; final cleanup tail improved7.740s. Class fixture cleanup occurs before the final-cleanup milestone and is included in the middle interval. API, invocation and record timings are nested evidence, not additional wall phases.

### Cleanup evidence

All record cleanups were serial on thread1, removed=true. A70 records took216.448s; B58 took252.059s, increase35.611s. Store record wall totals are68.664/68.622s despite6 versus3 store records. Unchanged-count Agents increased20.063 to39.652s; Items36.396 to45.245s; Customers14.856 to23.422s. These records include read/guard/delete/journal work, so differ from API-delete-only totals.

Browser-side dispatch delete/read totals A166.103/45.098s versus B197.757/50.450s account for almost all record cleanup time. Journal writes total0.109/0.144s; WebDriver overhead1.104/1.080s; measured locks are below0.001s. Dispatch times are nested in the corresponding operation totals. This evidence does not support journal/lock removal, concurrency expansion or weakening cleanup guards as a remedy.

Execution invocation increases: draft routes+49.201s, rounding+28.215s, barcode+8.562s. Items creation increased24.463s with15 creates in each round. Variation affects unrelated unchanged-count endpoints and both UI/test and cleanup paths; source of latency remains unverified. Browser-side dispatch includes browser/network/service waiting and cannot isolate backend SQL or host contention.

### Unmeasured interval candidate and next bounded action

Temporary QualificationChild calls `BusinessBranchCleanup.pendingRecoveryFiles` after engine return, before writing completion. Current implementation scans/parses all matching target fixture/attempt journal directories; earlier handover retained a historically slow scan. That makes the post-engine scan a candidate for the outside-timeline gap, not proof of114.545s spent there. Other post-finish evidence/shutdown and pre-timeline startup remain possible.

Before any further live performance attribution, a fresh temporary measurement harness should record monotonic boundaries for engine return, exact pending-journal scan, completion writes and exit. Keep the full guarded scan and original evidence; do not cache/skip journals without separate verified correctness work. Balanced repeated measurement can then distinguish repeatable fixture impact from service latency and harness overhead. No new live run was needed for this diagnosis; no speedup or backend defect is claimed.
