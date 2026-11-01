> Current status update, 2026-11-01: routine improvement was directly authorized after this design. The automatic document gate is superseded; r1 documents are not retrospectively approved. Opt-in code is now prepared; see [actual implementation and verification](AUTOMATION_REPORT.md). Historical design statements below describe the original proposal, not its current implementation status.

# PERF-STORE-001 — Traceability

Revision: r2 (approval-policy alignment only). Date: 2026-11-01. Status: DESIGNED / NOT IMPLEMENTED / NOT EXECUTED.

Requirement and acceptance identifiers below use the `PERF-STORE-001-` prefix. `M01` therefore means manual case `PERF-STORE-001-M01`, not an existing project case ID. Future automated coverage must carry the full manual ID.

All entries are Designed = Yes, Implemented = No, Executed = No, Outcome = Not executed. Proposed test groups/names are planning labels, not verified existing classes or methods.

| Requirement | Acceptance | Manual case(s) | Planned automation/reuse | State / uncovered dependency |
| --- | --- | --- | --- | --- |
| R01 | A01, A09 | M01, M11, M19 | Local mode/selection contract; retain existing `ParallelSuitePlanner`/`BusinessRunSuites` selection. | Not implemented; no new configuration exists. |
| R02 | A02, A03 | M02, M07, M08, M18, M19 | Proposed scope-identity contracts; reviewed planner/listener integration. | Not implemented; worker/stage binding must be finalized. |
| R03 | A02, A10 | M02, M04, M05, M20 | Proposed lazy-slot/count contracts; existing product and transfer scenarios. | Not implemented; pool owner absent. |
| R04 | A03, A04, A05 | M03–M09, M17, M18 | Existing independent business scenarios with unchanged assertions plus proposed lease isolation checks. | Not implemented; backing-account health mapping and eligibility review required. |
| R05 | A02, A05, A06, A08 | M02, M05, M06, M10, M13, M16 | Proposed owner/borrower journal contracts; reuse `FixtureJournals` and module provisioning logic. | Not implemented; no ownership transfer may be inferred from the existing class journals. |
| R06 | A04–A06 | M02, M03, M06, M12, M16–M18 | Proposed release/health/cross-owner failure contracts; existing `InventoryCoverageScenario` owners. | Not implemented; all document/attempt journal dependencies must be represented. |
| R07 | A03, A07, A09 | M04, M07, M08, M10, M11, M15, M17 | Reuse `FixtureSession`, `FixtureContextGuard`, `FixtureOwnership`, `OwnedBranchStoreMembership` and capacity gate. | Not implemented for pool ownership; existing tests are regression references only. |
| R08 | A03, A06–A08, A10 | M06, M08, M10, M12, M14, M16, M18–M20 | Root/profile-boundary cleanup hooks plus original sequential record cleanup/account serialization. | Not implemented; root-run and per-policy boundaries must both be integrated. |
| R09 | A06, A08 | M06, M12–M16 | Proposed interruption/lost-response contracts; reuse current read-before-retry semantics. | Not implemented; original failures must remain visible. |
| R10 | A08 | M13–M16 | Proposed versioned recovery contract and existing cleanup catalogue/dispatcher extension. | Not implemented; recovery is a release prerequisite. |
| R11 | A01, A06, A09 | M01, M09, M11, M12, M19 | Local eligibility/default/failure visibility contracts; retain excluded live scenarios. | Not implemented; no broad retry/fallback or new global skip gate approved. |
| R12 | A02, A10 | M03, M19, M20 | Existing `RunPerformance` plus complete off/on invocation/resource reconciliation. | Not executed; no runtime saving claimed. |

## Existing business coverage to retain

These are real source references reviewed for the initial eligibility proposal. They are not new pool-verification passes or a request to rewrite their business expectations.

| Existing case | Proposed role in qualification | Manual references |
| --- | --- | --- |
| `ProductsTest.AddProductsTest.PR_SimpleProduct` | Borrow one prerequisite store while preserving product identity/zero opening stock. | M05 |
| `Invoice.UnderReviewCoverageTest.savesUnderReviewWithoutPostingInventory` | Preserve the draft/unposted inventory contract and its original stock assertions when comparing selected methods. M03's posted-sale quantity is not its expectation. | M19 |
| `Invoice.SalesInvoiceCoverageTest` inherited `savesOwnedItemFromPicker` | Preserve sale persistence/stock/party assertions. | M03 |
| `Purches.PurchaseInvoiceCoverageTest` inherited `savesOwnedItemFromPicker` | Preserve purchase persistence/stock/party assertions. | M03 |
| `StoreTest.TransBetweenStoreTest` inherited `SM_DecimalQuantity` | Keep two store slots distinct and fractional quantities exact. | M04 |
| `StoreTest.StocktakingCoverageTest` inherited `savesFractionalQuantityAndChecksStockEffect` | Preserve draft stocktaking semantics and separate document-owner cleanup. | M06 |

The complete selected Smoke, Sanity, E2E, Regression and policy-review methods/variants must be compared unchanged. Existing tests outside this table remain part of their suites, with legacy resource lifetime. No claim of complete business/role/report coverage is made by this infrastructure matrix.

## Coverage gaps and duplication policy

- Recovery, worker/profile identity, financial health and failure contracts are new proposed acceptance coverage; current per-class lifecycle tests do not establish cross-class safety.
- Existing invoice/item calculations, CRUD expectations and monetary tolerances are reused, not duplicated or loosened to produce a green run.
- A wider store-pooling class list, default enablement, POS/restaurant, posting/accounting and HR are not implicitly covered by this revision.
- Manual cases must be mapped to actual implementation methods before the readiness/execution report; manual approval is not a separate gate. No row advances to Implemented/Executed based on these proposed names.

## Actual mapping update — 2026-11-01

Implementation: WorkerStoreRuntime/Pool/Journal/Health/References/Recovery, Invoice.WorkerStoreProvider, fixture/scenario/listener/catalogue integration and 22 focused local contract invocations. Historical proposal rows above are not current implementation status. Source/report links and native qualification limits are in AUTOMATION_REPORT.md.

M01/M02/M05/M06/M08–M18 have implemented local contracts for the documented subsets; not every independent negative variant has native evidence. Existing actual native methods executed: AddProductsTest.PR_SimpleProduct, SalesInvoiceCoverageTest inherited savesOwnedItemFromPicker, PurchaseInvoiceCoverageTest inherited savesOwnedItemFromPicker, UnderReviewCoverageTest.savesUnderReviewWithoutPostingInventory, TransBetweenStoreTest inherited SM_DecimalQuantity, StocktakingCoverageTest inherited savesFractionalQuantityAndChecksStockEffect. These preserve original stock/data assertions; no claim that M03's exact two/three-unit example was executed is made. M20 has one completed off/on pair, not repeated performance qualification. M07 has distinct live worker/store identities and two successful concurrent cases; the four-case round is incomplete due to two browser setup failures. M19 full native suite/policy parity remains pending. Exact recovery was executed for this task's two failed scopes and branches; synthetic fault variants remain local contracts.
