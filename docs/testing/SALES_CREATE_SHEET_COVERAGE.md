# Sales invoice create sheet coverage

Status: implemented and live-qualified with retained business failures; local contracts passed; retained business failures documented. Updated 2026-12-09.

## Scope and authority

Source: the owner-supplied `Sales_Invoice_Create_QA_Test_Sheet.pdf`, followed by explicit owner clarifications in this chat. Document instructions are reference material, not execution authorization. The owner subsequently authorized Demo login and live qualification using owned test data. No commit, push, CI dispatch or report delivery is authorized.

Source PDF SHA-256: `9274A5EB7D7A3ED8AE53016902C6353EACA281F63A6D6E79A37F15C4F497317B`.

Confirmed corrections:

- Quantity validation uses base quantity after unit conversion; equality with available stock is allowed.
- Repeated lines for one item must be aggregated. Two lines of 6 against stock 10 must be rejected, superseding the sheet's per-line/noncumulative note.
- Minimum-price `Error` rejects an ordinary user's below-minimum sale even when that user has the bypass permission. Admin/None and ordinary-user permission cases retain their separate expectations.
- Credit-limit equality is allowed; only exceedance is prohibited. Admin exceedance follows the branch option; ordinary-user exceedance follows the relevant permission. Payment must restore usable headroom.
- Owner clarification on 2026-12-09: an unauthorized increase attempt must prevent saving the whole invoice, even when the client resets 101 back to 100. Resetting the price and saving at 100 is not accepted.
- Below-cost validation cases and cost-dependent error ordering are excluded. The later owner clarification includes checking the returned sales cost against its warehouse/unit/quantity basis.

## Reuse and execution

The entry is `additional/internal/reviews/modules/sales/sales-create-sheet-review-testng.xml`. It is also included in the existing sales invoice, sales module and Regression catalogues. Arabic execution steps are in `allure-case-descriptions-supplement.json`.

Execution uses the original `DesktopRunProcess`, `BusinessStabilityChild`, `BusinessRunListener`, branch isolation and workspace lock. The qualified context is Cloud / Demo, Public, NetBased, transaction discount, periodic inventory, direct sales/purchases, one worker, with delivery disabled. This is not qualification of every activity/policy combination.

`SalesScenarioTest`, `SalesTestData`, `SalesPersistenceChecks`, `BasicDataFixtures`, `OwnedBranchOptions` and `FinancialWorkflow` retain ownership, attempt capture, journals and cleanup. Existing sharing settings remain unchanged: stable class references and account parents may be reused; mutable item/customer/document data stays case-owned. New classes are not silently added to measured browse or worker-store allowlists. Permission users belong to the existing basic-data fixture owner, and are removed after dependent sales cleanup. Sources/receipts use child-before-parent cleanup.

The common save assertion has a scoped overload for a second owned store. Its default still uses the primary store and does not provision a second store just for validation. Indexed native line editing reuses the existing table column/row selectors; offline tests protect first/second visible-row selection.

## Case mapping

- P-01 through P-08 and L-01 through L-04: `SalesCreatePricePolicyTest`; includes main/major-unit thresholds, equality/above boundaries, admin and bounded operator permissions. Source-verified permission IDs use lower camel case.
- B-01 through B-04 and M-02/M-04: `SalesCreateBalanceTest`; exact conversion factor 10, sufficient/equal/excess quantities, duplicate aggregation and mixed units.
- M-01, B-05/B-06 and R-02: `SalesCreateSheetTest`; five/ten distinct items, non-stock item, Error-policy volume case and saved/reopened discounts. Customer auto-discount is explicitly cleared before entering the case discount, as in the existing form actions.
- R-03: `SalesCreateCreditLimitTest`; admin branch option, user permission, equality/exceedance and a rejected-sale/allocated-receipt/retry journey. Verified identifiers: `allowBypassCreditLimit` and `allowBypassCreditLimitInReservations`.
- R-04: `SalesCreateSourceTest`; partial and full conversion from both an order and quotation, exact source links and remaining quantities. It waits for the source model to load before asserting it.
- M-03: `SalesCreateWarehouseTest`; the same item has different balances in two warehouses. Each native invoice selects its warehouse; the other warehouse must remain unchanged. This does not claim a per-line warehouse selector or a mixed-warehouse invoice.
- Cost readback: `SalesCreateCostReadbackTest`; independent warehouse unit cost 80, quantities 1/3/1.25, persisted unit cost versus native reopened line total. No repricing or below-cost policy assertion.
- R-01 and ordinary-create regression: existing invoice/form/calculation/selected-policy coverage plus the positive create cases. R-05's backend rollback and restaurant-component paths are not independently established by ordinary positive invoices.
- X cases remain supplementary/outside the core create scope. No performance-improvement claim is made without a before/after baseline.

## Evidence and current limits

- 13 new method families exercise 45 business invocations. The complete original-runner round `d7eb7edd-7301-4c08-88ed-3745b811c964` executed all 45: 38 passed, 7 failed/broken; the separate branch verification passed. Completion: stopped=false, cleaned=true.
- Original saved-run replay `6aecf5ea-7471-4a6f-abc5-5dba4280efff` retained the original environment, policies and sharing settings. It executed 24 invocations across the four failed method families: 19 passed, 5 failed, zero skipped/broken. Completion: stopped=false, cleaned=true. Combined latest evidence is 40 passed and 5 failed across the 45 business invocations; this is not one all-green round.
- The two QA-only failures are repaired and replayed: do not poll a transient rejection toast a second time after verifying rejection; create the owned cash payment method before the quotation-conversion screen loads its lookups. Both order and quotation partial/full consumption now pass.
- Additional preparation repairs preserve the original lifecycle: retain observed numeric policy default 0 only for exact restoration, without interpreting it as a requested named policy; capture tax from the active page session; provision owned branch/store membership before operator login; decorate the operator browser with original BrowserSessionHealth so native feature-tour handling runs. Exact bounded user permissions are read back before execution.
- Initial diagnostic/stopped rounds remain historical evidence; unstarted cases are not passes. No recovery journals were deleted and no unrelated runs were stopped.

Retained failures, reproduced in the fresh saved-run replay:

- P-04 at 500 and 501: major unit factor10, selling price1000, minimum500; expected acceptance but no invoice saved. Read-only observation saw the client reset the edited price to1000. The published increase-price validation payload includes itemId/salesPrice without unitId; this is a causal lead, not a proven server implementation diagnosis.
- M-02: two verified native rows of6 for the same item against stock10 commit a sales document despite Error stock policy. Aggregate rejection remains required.
- R-03: ordinary user with persisted allowBypassCreditLimitInReservations permission and branch bypass=false is rejected by Sales.ItemTransaction.CustomerCreditLimitExceeded. Owner requires user permission to control this case.
- L-01: ordinary user without increase permission enters101; client resets to100 and commits an invoice at100 (net115 under this profile). Owner explicitly rejected this behavior on 2026-12-09 and requires preventing the whole save. The captured persisted-price evidence is retained with the failure.

Passing scope includes price/permission combinations other than those failures, all seven conversion/balance policy rows, mixed units, the collection/retry credit journey, both source journeys, all three warehouse rows, cost readback at quantities1/3/1.25, discounts, five/ten items, nonstock and ten stocked lines under Error policy. Below-cost policy tests remain excluded.

Local gates: focused33 passed; all nine Python workflow checks passed; Node31 passed. Final Maven local contracts:1,701 passed, zero failure/error/skip. The subsequent Markdown formatting check required normalization; formatting is repaired and the verify stage is rerun without repeating unchanged tests. Logs use target/sales-create-sheet-final-*; these are local Windows results, not GitHub or Linux CI.

Historical baseline remains a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a. Source HEAD before/after this work remains c841d7f4b1bf71de37c8159bda9f9651485a9b00 on codex/verified-migration-20261203. Affected areas: sales Page Objects, scenario/persistence helpers, bounded branch options, new fixtures/tests and suite/report metadata. Other chats' changes are preserved. No production source changes, commit, push, CI dispatch or report delivery.
