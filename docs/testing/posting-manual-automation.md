# Posting screen automation

2026-12-20 source reconciliation covers ERP-1718 through ERP-1754. Test/Public continuous run b1c45a74 confirmed ERP-1754 rejection integrity. ERP-1753 failed for both barcode and picker at saved cost 0 instead of 160. Cleanup confirmed. No automated result counts as manual execution.

Scope: ERP-1718 through ERP-1754. Test / Public. No HR login, salary calculation or stocktaking closure.

## Prepared coverage after the manufacturing scan

- Periodic retains 15 IDs. Continuous selects 22 IDs in 23 invocations. The existing document provider expands ERP-1753 into independent barcode and picker scenarios after retry filtering. No suite method was added.
- ERP-1745..1749 recheck target and comparison stock quantities before submission, while posted and after reversal. ERP-1749 checks the target cost independently before submission. A valuation mismatch blocks this positive scenario and fails the dedicated ERP-1753 checks.
- ERP-1753 reads the saved component, unit, store, raw balance and unit cost before saving. With zero opening product quantity, require 994 remaining at 80, three outputs at 160 and a saved unit cost of 160. Compare extended value with 480. No posting dispatch.
- ERP-1754 is a separate conditional request. Only the observed single HTTP 400 no-movements rejection qualifies. Require unchanged document states, stock quantities, voucher identities, cancellation flags and per-account net movements from active vouchers. This is a journal reconciliation, not an independent trial balance report. Successful posting requires normal validation, reversal and cleanup before reporting skipped. Other errors remain failures.

## Impact map

- Sales isolation remains ERP-0365. The existing independent sales journal check covers ERP-1718 and ERP-1733 with a second owned sale.
- The general accounts suite selects the sales journal case and two data-driven methods. The branch profile selects the appropriate inventory rows. Keep the existing sales-only scanner entry unchanged.
- Reuse the posting guard, accounting bindings, module fixture records and cleanup journals. A control is created before the target. Verify both before posting, while posted and after reversal. Preserve unresolved ownership on failure.
- Inventory-specific transactions only run for continuous stocktaking. Shortage, overflow and payroll only exercise checkbox state and block posting dispatch.
- Expected document amounts and account direction come from the fixture inputs. The captured voucher is the actual value. Do not infer execution status from this mapping.

## Test execution 2026-12-20

Test / Public / NetBased / Transaction, single worker. Latest per manual ID across seven runs, with 44 total invocations including retries. Periodic 15/15 and continuous 19/20. All seven branch registries confirmed DELETED. Two periodic runs required separate guarded recovery. See outputs/posting-test-20261220/results.json and results.html for the attempts, raw Allure paths and recovery status. The manual catalog was not edited.

- The original exempt ReturnSales fixture produced 115 instead of 100. The replacement explicitly uses a taxable item and the existing SalesTaxProfile. Exempt behavior remains unqualified.
- After transfer cancellation remove the owned source before its voucher. Keep the full fixture owner journal until final cleanup. Bulk cleanup consumes the entire owner even if given a partial order. The final periodic transfer replay passed with automatic branch cleanup.
- ExchangeOrder, StorageTransfer and DamageAdjustment lack isPosted on the detail response. Verify the exact source voucher through absent, active and canceled states, then require removal. All three passed on replay.
- ERP-1749 remains unresolved. Last attempt 0e27f76d returned Posting/post HTTP 400 (no movements to post) for a saved unposted manufacturing order with zero stored line cost and total despite valued opening inventory. No voucher or reversal. Moving output to a second store instead failed setup due to insufficient components there. Root cause and posting eligibility need application review.
- For focused document replay only, ERP_POSTING_RETRY_IDS accepts comma-separated manual IDs valid for the selected profile. Leave unset for full coverage. The final helper relocation was compiled and checked for maintainability after live execution.

## Manual ID mapping

| Document | Periodic | Continuous | TestNG method |
|---|---|---|---|
| Sales | ERP-1718 | ERP-1733 | StocktakingAccountingTest.postedSaleMatchesIndependentPeriodicOrContinuousJournal |
| ReturnSales | ERP-1719 | ERP-1734 | AccountPostingTest.postAndReverseOwnedDocument |
| SalesOrder | ERP-1720 | ERP-1735 | AccountPostingTest.postAndReverseOwnedDocument |
| Purch | ERP-1721 | ERP-1736 | AccountPostingTest.postAndReverseOwnedDocument |
| ReturnPurch | ERP-1722 | ERP-1737 | AccountPostingTest.postAndReverseOwnedDocument |
| Collections | ERP-1723 | ERP-1738 | AccountPostingTest.postAndReverseOwnedDocument |
| Payments | ERP-1724 | ERP-1739 | AccountPostingTest.postAndReverseOwnedDocument |
| Expenses | ERP-1725 | ERP-1740 | AccountPostingTest.postAndReverseOwnedDocument |
| Incomes | ERP-1726 | ERP-1741 | AccountPostingTest.postAndReverseOwnedDocument |
| CustomerDiscounts | ERP-1727 | ERP-1742 | AccountPostingTest.postAndReverseOwnedDocument |
| SupplierDiscounts | ERP-1728 | ERP-1743 | AccountPostingTest.postAndReverseOwnedDocument |
| TransfersAndSettlements | ERP-1729 | ERP-1744 | AccountPostingTest.postAndReverseOwnedDocument |
| ExchangeOrder | N/A | ERP-1745 | AccountPostingTest.postAndReverseOwnedDocument |
| AdditionOrder | N/A | ERP-1746 | AccountPostingTest.postAndReverseOwnedDocument |
| StorageTransfer | N/A | ERP-1747 | AccountPostingTest.postAndReverseOwnedDocument |
| DamageAdjustment | N/A | ERP-1748 | AccountPostingTest.postAndReverseOwnedDocument |
| ManufacturingOrder | N/A | ERP-1749 | AccountPostingTest.postAndReverseOwnedDocument |
| ShortageAdjustment | ERP-1730 | ERP-1750 | AccountPostingTest.toggleOnlyWithoutPosting |
| OverflowAdjustment | ERP-1731 | ERP-1751 | AccountPostingTest.toggleOnlyWithoutPosting |
| Salary | ERP-1732 | ERP-1752 | AccountPostingTest.toggleOnlyWithoutPosting |
| ManufacturingCost | N/A | ERP-1753 | AccountPostingTest.postAndReverseOwnedDocument |
| ManufacturingRejection | N/A | ERP-1754 | AccountPostingTest.postAndReverseOwnedDocument |
