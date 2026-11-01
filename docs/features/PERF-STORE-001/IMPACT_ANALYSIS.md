> Current status update, 2026-11-01: routine improvement was directly authorized after this design. The automatic document gate is superseded; r1 documents are not retrospectively approved. Opt-in code is now prepared; see [actual implementation and verification](AUTOMATION_REPORT.md). Historical design statements below describe the original proposal, not its current implementation status.

# PERF-STORE-001 — Impact analysis

Revision: r1. Date: 2026-11-01. Status: DESIGNED / NOT IMPLEMENTED / NOT EXECUTED.

## Baseline and evidence

Static review compares branch `TestCodeex`, HEAD `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a` with the same committed onboarding baseline plus its analyzed dirty-tree manifest. Existing local HR calculation work is unrelated and must be preserved. No test, browser, ERP mutation, recovery, commit or push is performed for this feature analysis.

DOC evidence: [completed Smoke](../../testing/evidence/fixture-lifecycle-smoke-2026-11-01.json), [previous lifecycle decision](../../testing/FIXTURE_LIFECYCLE_SPEED_AR.md), and [rejected concurrency](../../testing/evidence/fixture-master-batch-rejection-2026-11-01.json). The 20-case Smoke includes business additions and used one browser; it is not comparable to a differently configured historical 13-case run. The earlier 12.7% pilot included a subsequently discarded concurrent path and is not a final implementation benchmark.

## Existing versus proposed behavior

| Area | Current source | Proposed change / limit |
| --- | --- | --- |
| Store lifetime | `SalesTestData.fixtureKey`, `PurchaseTestData.fixtureKey`, `StoreTestData.fixtureKey`, `ProductsTestData.fixtureKey` reuse stores within their own class. | Eligible classes borrow run-worker-owned store slots; default remains class lifetime. |
| Store prerequisites | `SalesBranchStores.store`, `PurchaseBranchStores.store`, `StoreBranchStores.store`, `ProductsTestData.store` create dedicated accounts/store/membership through module fixture owners. | A separate pool owner retains those prerequisites until the scope ends. Module record shapes must remain compatible. |
| Cleanup ownership | Each owner's `created` list/journal feeds `FixtureCleanup`; store membership/store/accounts are cleaned with that owner. | Borrowed resources must never enter a borrower's ordinary delete list as owned resources. Pool journal, borrower release and cross-owner dependencies must be integrated explicitly. |
| Branch links | `OwnedBranchStoreMembership.change` preserves unrelated links and default, under `BranchMutationLock`. | Reuse this contract and its readback; do not replace the full membership list from a stale snapshot. |
| Session lifetime | `BaseTest` creates/authenticates/quits per class; guarded API access checks current profile/origin/branch. | Unchanged. Pool DTOs survive class sessions; driver references must not be cached in the pool. |
| Scheduling | `ParallelSuitePlanner` and `BusinessSuiteScheduling` use class workers plus exclusive/verification phases. Physical worker identities may change between stages. | Scope by verified run/profile/worker identity, including stage where necessary; no assumption that browser count equals total distinct workers in a multi-stage run. |
| Final cleanup | `BusinessRunListener.onExecutionFinish` cleans the owned branch; `BusinessBranchCleanup.pendingRecovery` scans root journal folders. | Pool cleanup must complete before branch cleanup/profile switching. The journal folder must participate in pending-recovery checks. |
| Recovery UI | `CleanupRunCatalog` has an explicit supported module order; `CleanupRunExecution` dispatches known recovery types. | Add exact pool recovery/catalogue support before enabling pooling; a suffix-matching folder alone is insufficient. |
| Stateful inventory | `InventoryCoverageScenario` uses separate `BasicDataFixtures` for documents and `StoreTestData` for references; stocktaking drafts are cleaned per method. | Release must account for both owners and the one-open-stocktaking restriction. A clean store journal cannot stand in for a failed document journal. |
| Accounting | `StocktakingAccountingTest` reads store backing-account identity and binds posting accounts. | Excluded, as are absolute ledger/store-wide reporting scenarios; no broadening based on an independent-class scheduling label. |
| POS/restaurant | `SpecialSalesBranchStores` and scenario cleanup handle branch defaults and operator state. | Excluded from the initial pool eligibility. Their existing cases still run and clean as before. |
| HR | Independent `HrBaseTest`/`HrCaseTest` and explicit HR suites. | No change. |

Source references: [sales store owner](../../../src/test/java/Invoice/SalesBranchStores.java), [sales data](../../../src/test/java/Invoice/SalesTestData.java), [purchase data](../../../src/test/java/Purches/PurchaseTestData.java), [store data](../../../src/test/java/StoreTest/StoreTestData.java), [products data](../../../src/test/java/ProductsTest/ProductsTestData.java), [membership](../../../src/test/java/TestSupport/OwnedBranchStoreMembership.java), [inventory composite](../../../src/test/java/StoreTest/InventoryCoverageScenario.java), [journal writer](../../../src/test/java/TestSupport/FixtureJournals.java), [branch cleanup](../../../src/test/java/SuiteSupport/BusinessBranchCleanup.java), [cleanup catalogue](../../../src/test/java/SuiteSupport/CleanupRunCatalog.java).

## Confirmed requirements versus recommendations

Confirmed task goals: continue framework speed work, preserve old behavior/coverage, keep independent data and ownership-safe cleanup, and keep HR separate. The measured cleanup concentration is dated evidence.

Recommendations requiring this revision's approval: worker-level store sharing, the explicit six-class initial eligibility list, proposed `fixture.stores.scope` switch, pool/borrower journaling and recovery integration, and a controlled off/on benchmark. These are not current implemented capabilities or new ERP business rules.

## Risks and mitigations

| Risk | Consequence | Required mitigation |
| --- | --- | --- |
| Store ledger state persists after a borrower | Later financial results become order-dependent. | Review each class; exclude posting/store-wide assertions; confirm a verified backing-account baseline before reuse. Unknown fields/refused reads disable reuse. |
| Class cleanup deletes shared prerequisites | Next class fails or another worker's data is lost. | Dedicated owner; immutable borrower views; explicit borrower records; local failure/recovery contracts. |
| Uncertain documents owned by a second fixture manager | Pool store is deleted before its remaining children. | Track complete fixture-group dependencies and scan verified pending journals, including `BasicDataFixtures` and attempted writes. |
| Worker/run identity collapses | Cross-thread/branch/tenant contamination. | Composite immutable identity and per-operation guards; no cached WebDriver; stage boundary coverage. |
| Deferred cleanup exhausts licensed store capacity | Setup blocks later scenarios. | Lazy slots, active/retained scope capacity accounting, existing preflight/runtime gate; no capacity bypass. |
| Process dies before pool registration/release | Untracked external store or premature recovery. | Persist intent before write, atomic journal updates, recover explicit IDs/owned attempts, versioned schema. |
| Recovery dispatcher does not understand new records | Branch remains indefinitely or broad cleanup is attempted. | Catalogue, dispatcher, dependency order and mismatch/refusal cases are part of this feature. |
| Cleanup time is merely moved to the end | Misleading speed report. | Include pool and branch cleanup in wall time; reconcile all created/deleted records. |
| Unreviewed settings/operator classes borrow | Branch defaults, policies or reports change unexpectedly. | Explicit class eligibility; all other classes retain legacy behavior; HR and POS/restaurant excluded initially. |

## Financial, report, permission and audit effects

No invoice formula, VAT/additional-tax rule, discount, inventory method, posting or monetary tolerance is changed. Existing item/party balance assertions remain. Store/account association creates a real accounting dependency despite the optimization being test infrastructure; store-ledger reconciliation failure must block reuse.

No new permission is assumed. Pool provisioning and cleanup use only the explicitly authorized test account/environment. Permission failure remains visible; it cannot trigger a privileged fallback. Current report cases and their filters remain selected; store-wide report cases are not pool candidates. Request/journal audit evidence must retain individual entity identities and original failures.

## Static conclusions and open dependencies

The committed baseline is unchanged. The primary impact is fixture ownership and suite cleanup, not page selectors or ERP code. Source/architecture supports further preparation after approval, but cross-class pool safety is not established by the old per-class tests.

Before implementation readiness, verify: stable worker identity across actual TestNG phases, full borrower journal set, store/account baseline response fields, profile-switch hooks in XML review, and recovery schema compatibility. These are technical dependencies to resolve from source and separately authorized evidence; no missing ERP financial rule is guessed here. If an eligibility dependency cannot be proven, keep that scenario on the legacy path and report the limitation.

No absolute duration or percentage reduction is promised. The pilot must show fewer complete store lifecycles and lower representative end-to-end cost before wider activation.
