# Cursor handoff — Plugin ERP QA — 2026-12-16

Open this same working tree at `G:\مشاريعى\Plugin_ERP`. Do not switch branches, reset, stash, or replace the checkout. Important edits are uncommitted. The technical handoff is in English. Reply to the owner in Egyptian Arabic.

## Resume here — immediate purchase work

The last implementation request was to resolve purchase failures. The owner then requested immediate handoff. No commit, push, dispatch, GitHub monitoring, production change or additional live run was requested for the handoff. Keep execution local and leave GitHub alone. Do not optimize speed in this pass. This is a Java 21 Maven Selenium TestNG QA repo, not ERP production source.

1. **Check interrupted cleanup before any live action.** The local launcher exited during cleanup of `d90fab42-7723-42f4-aefc-1eedaa50e178`. All three tests had finished. The last log heartbeat was at 330 seconds. There is no `round-completion.json` in that run. Do not assume either branch deletion or retention. Read its lifecycle evidence, locate the matching owned branch registry and recovery journals, and check active locks. Inspect `SuiteSupport/BusinessBranchCleanup.java` and the project's supported recovery path. Preserve all journals. Never delete by prefix, touch unrelated branches, clear a lock manually or rerun a suite just to clean it. Follow AGENTS.md for any missing external recovery authorization. Later unrelated Studio runs exist, so do not use “latest” to locate the purchase run.
2. Read AGENTS.md, docs/project/{PROJECT_OVERVIEW.md,SYNC_STATE.json,SOURCE_BASELINE.json,ARCHITECTURE.md,AUTOMATION_ARCHITECTURE.md,AUTOMATION_STANDARDS.md,BUSINESS_RULES.md}, docs/purchases/COVERAGE.md and relevant nested instructions. Confirm current branch, HEAD and all working changes. Do not advance the stale analysis baseline.
3. Review the current purchase diff and the evidence below. Finish issue classification and regression checks. Preserve genuine failures. Keep all existing assertions for financial totals, stock, supplier balances and ownership.
4. Record the purchase work and the cleanup status in docs/project/CHANGELOG.md, DECISION_LOG.md and SYNC_STATE.json. The planned purchase entries were **not written**. Preserve the newer December 15 entries. Give the owner a brief Arabic summary distinguishing failed rows from distinct behaviors.

## Cross-module status and remaining work

This handoff covers the ten ERP suite areas named in the project, including the owner's separate references to cashier and permissions. A previous run reported by the owner is not proof of pass or a completed review. Paths below are relative to [the module catalogue](src/test/resources/suites/modules/). Confirm the exact suite and run fingerprint before comparing results.

| Area | Verified work or last available evidence | Next work |
|---|---|---|
| Basic Data — basic-data | Discount row isolation implemented. Local b3f78cd8 passed 2/4. Both pending-invoice variants blocked at setup. | Identify the scope and owner of the server's uniqueness conflict before attempting a safe fixture solution. Never change existing discounts to make the test pass. Review any newer expenses run separately. |
| Products — products | Local 626f220c passed all 3 targeted failures after changes to finished-product selection and cancellation of deletion for units and categories. | Keep these regression checks. No outstanding failure in that selection. |
| Customers and suppliers — dealers | Local dealers/all-testng.xml run aa910de7 has 119 passed Allure results and no failed, broken or skipped results observed. | Verify the selection and result files. Separate customer and supplier coverage from Finance debt aging. |
| Financial movements — finance | Local 5015b859 passed 40/41. Both receipt dates, all 32 aging cases and treasury passed. FIN-REPORT-001 reproduced. | Retain the customer filter failure. Recheck after an application fix. The owner explicitly deferred Finance speed optimization. |
| Purchases — purchases | 7 of 15 original failures cleared. Eight failing rows grouped into four observed behaviors. Detailed handoff follows. | Check interrupted cleanup first. Finish classification, offline verification and project records. |
| Sales — sales | Sales fixture reuse, waits, stock checks, price-row identity and Allure row handling were changed. Historical runs are detailed below. | Reconcile remaining failures and the skipped case. Sales is the owner's first performance priority. Confirm data sharing and timing under the same settings. |
| General accounts — accounting | Report expectations updated from the owner's clarification. Live confirmation remains pending. | Verify main ledger totals and income statement leaf accounts. Do not restore superseded expectations. |
| Warehouses — inventory | Owner reported running this area. The purchase-to-transfer-to-sale journey passed. That result covers one cross-module scenario. | Locate the inventory suite report and review its failures separately, including stock and balance evidence. |
| Point of sale and cashier — point-of-sale | Owner reported running both. Neither has a complete failure review in this handoff. | Identify cashier-specific classes and contexts from the actual manifest. Check POS and cashier separately for missing, failed or skipped cases. |
| Settings and permissions — settings | Owner reported running both. The permissions selection is settings/permissions-testng.xml. | Review settings and permissions results separately. Confirm account scope and restoration evidence before any authorized replay. |

### Additional local runs to review

Raw Allure counts from local files, shown as passed / failed / broken / skipped. Verify TestNG, completion, configuration and cleanup separately. Do not add these together or treat the rows as distinct bugs.

- Basic Data expenses only, dad7c0d7 recorded 35 / 3 / 2 / 3 and 4b5b4d8d recorded 0 / 0 / 3 / 39.
- Sales returns only, 2e8c5ffc recorded 26 / 1 / 0 / 0 and 67a158f6 recorded 11 / 16 / 1 / 10.
- These four run folders have cleaned=false in round-completion.json. Investigate separately from the purchase interruption. This flag alone does not prove residual data exists.

### Sales evidence and counting

- Local documentation records historical run 49078104849 with 278 passed, 25 failed, 1 skipped and cleanup complete. Twelve were tagged application defects. Thirteen required triage. Direct evidence covered stock overcommit, barcode lookup, stagnation end date and cash order balance. The last repeats SALES-CASH-ORDER-001. Check the remaining preconditions, posting scope, price and authorization rules, partial code matching and debt inclusion against current evidence.
- The December 15 changelog records Cloud run 49234711155 with 279 passed, 24 failed, 1 skipped and cleanup complete. Do not carry forward the old 12/13 split. Compare the exact class, method, provider row and business context across runs. No fresh remote access is needed for the handoff.
- Reconcile TestNG counts, Allure result identities, retries, configuration failures, blocked cases and skips. Report distinct defects separately from failed rows. Keep counting open until verified on matching artifacts.
- Preserve the owner's sharing settings. Check effective settings, fixture owner boundaries, setup, execution and cleanup timings. Do not claim a speedup from a change in pass counts. Keep other module performance tuning deferred while addressing correctness.
- For later Test and XML dispatch work see [SYNC_STATE](docs/project/SYNC_STATE.json) and [CHANGELOG](docs/project/CHANGELOG.md). Preserve those separate changes. Do not start, modify or monitor GitHub runs under the current local-only instruction.

### Accounting decisions to preserve

The owner confirmed that the main general ledger displays totals only, including when the detailed button is pressed. The income statement shows subaccounts only. The parent should not be required there. A detailed account should not be required in the main view. Missing required totals still fail. See [decision log](docs/project/DECISION_LOG.md) for ACC-LEDGER-001/002 and ACC-REPORT-001/002. No historical failure was retroactively marked passed.

### Suggested continuation order

Resolve the purchase handoff below first. Then reconcile Sales failures and counting, investigate Basic Data fixture ownership and verify the corrected accounting expectations. Inventory the remaining module reports before proposing additional live execution. Keep performance work focused on Sales first. This order is a recommendation, not new authorization. HR and Cost V2 are separate workstreams outside the ten-area review.

## Purchase evidence from December 14

All paths below are under [target/react-studio-runs](target/react-studio-runs/). Keep this ignored directory on the same machine. The links are local and do not travel with Git. Treat raw logs, settings, screenshots and attachments as private. Do not publish or mail them. Each run includes `allure-results`, `run.log` and a failure review. Look at Allure result JSON and related container after-method attachments for diagnostics. Do not count attempts as additional independent cases.

| Run | Purpose | Result |
|---|---|---|
| [1b5b024d](target/react-studio-runs/1b5b024d-7e5c-47b8-b503-3c884d264461/failure-review/summary.html) | Original purchases module | 114 passed, 10 failed, 5 broken out of 129 |
| [481e6848](target/react-studio-runs/481e6848-124f-48d9-a75f-448395b96fed/failure-review/summary.html) | Studio replay of 11 failed methods, including all provider rows | 9 passed, 5 failed, 3 broken out of 17. Cleanup confirmed |
| [7fcaba54](target/react-studio-runs/7fcaba54-c5c5-4c10-a0fb-38c3ae5dfd47/failure-review/summary.html) | Three discounted returns with click/submit tracing | 3 timeouts, one click and one submit per case. Cleanup confirmed |
| [d90fab42](target/react-studio-runs/d90fab42-7723-42f4-aefc-1eedaa50e178/failure-review/summary.html) | Same three methods with network and balance checks | 3 explicit assertion failures. Cleanup unverified |

**Of 15 originally failing rows, 7 passed on local replay and 8 remained failing.** The 17-row replay included two previously passing draft variants. No full post-change purchase suite was run. Group the remaining eight rows into four observed behaviors, without asserting four independent root causes.

| Affected rows | Verified behavior | Evidence / next action |
|---|---|---|
| 2 | Purchase invoice and order accepted quantity zero | Both sent and stored lines showed zero. See unexpected saved purchase JSON. PURCH-SAVE-001 and 002 |
| 2 | Empty purchase return accepted by two tests | Sent lines empty, stored return ID and net zero. Readback omitted lines. PURCH-SAVE-003 and 004 describe the same behavior |
| 1 | Item purchase report added VAT | Invoice 7 saved tax 0 and net 300. Report showed 45 and 345. Supplier non-taxable, item taxable, NET_BASED. PURCH-REPORT-001 |
| 3 | Discounted credit return submission gave no feedback | Fixed discount 15 on 300, or 10 percent on 300. Expected draft nets 285 and 270. One click, one form submit, no observed fetch/XHR, invalid field, captured write or rejection, no stock or supplier change. The backend cause is unknown |

### Code actually present

- Under `src/main/java/Plugin_ERP/System_Modules/Login/purches`, PurchaseDocumentLines supports label and span totals. PurchaseDocumentTransitions clicks the icon in the identified source row and waits to leave the list. PurchaseModulePage and PurchaseSaveCapture expose short-lived, read-only discount diagnostics.
- Under `src/test/java/Purches`, PurchaseReportContentTest checks item exemption only for ITEM_BASED and still checks supplier, net and tax. Four reports passed. PurchaseNetBasedDraftTest waits for the expected net. All three draft variants passed. SupplyChainEndToEndTest calls StoreTest/TransferWorkflow.transferByName for purchase transfers. Other callers retain the picker. Both end-to-end journeys passed.
- PurchaseScenarioTest.invalidPersistence checks stored evidence. PurchaseFormActions.silentSubmission requires observed submit and no captured outcome before verifying the draft, stock and supplier. PurchaseCalculationTest contains offline guards. The first replay predates the precise invalid-save messages. The latest replay exercised only discount methods.
- `src/main/resources/issue-register.json` already contains PURCH-SAVE-001 through 004 and the updated PURCH-REPORT-001 signature. **Discount registry entries were planned, not applied.** Add confirmed, narrowly scoped matching for the exact silent-submission assertion only. The methods are `Purches.PurchaseReturnCoverageTest.fixedDiscountRecalculates`, `Purches.PurchaseReturnCoverageTest.percentageDiscountRecalculates` and `Purches.ReturnOrderTest.AddReturnOrderTestWithDiscount`. Match the Arabic failure prefix in PurchaseFormActions. Never match a generic timeout. Use the existing concrete method resolution for inherited tests. Add positive and negative mapping tests in ReportResultMetadataTest, retaining old report signatures. Check id uniqueness and do not count duplicate test paths as separate bugs.
- Review observer shutdown on click failure and whether unrelated network traffic could leave a case unclassified. Preserve conservative classification. Do not weaken the discount permission assertion or automatically retry a save.

### Verification and limits

Last focused check [pufocus3.log](target/pufocus3.log) passed 78 tests before the final live discount run. Full offline gate after purchase changes is outstanding. Earlier green gates predate the purchase diff. Run the Python and Node checks from .github/workflows/local-checks.yml locally, then the local Maven CI profile, with report delivery disabled. Do not trigger CI. Verify git diff --check and review any unrelated failures separately.

```powershell
$env:JAVA_HOME = "$HOME/.jdks/jdk-21.0.12.1+1"
$env:REPORT_MAIL_ENABLED = "false"
$env:PYTHONIOENCODING = "utf8"
mvn -B -ntp -Pci "-Dallure.run.id=local-purchase-handoff" verify
git diff --check
```

Local replay used the original module's saved settings, LocalHeadless, three workers and existing sharing selections. For any authorized further run, retain DesktopRunProcess, BusinessStabilityChild, BusinessRunListener, normal ownership, branch checks and cleanup. Temporary invocation sources target/LocalReplay14.java and target/LocalPurchase14.java exist for traceability. Do not launch them blindly. The former accepts prefixes and the latter restricts the original Studio selection to three purchase discount methods. Never copy credentials into a request, command, handoff or log.

## Other work to preserve

- Local replay of the earlier ten Basic Data, Products and Finance failures resolved seven. Basic Data `b3f78cd8` passed two ordinary discount states. Both pending invoice states were blocked by server uniqueness on the first pending fixture even in a new branch. Do not mutate an existing discount. Products `626f220c` passed 3/3. Finance `5015b859` passed 40/41 including treasury, receipt dates and all 32 aging cases. FIN-REPORT-001 reproduced a visible customer filter with null dealerId and two customers printed. All three cleanups confirmed.
- StudioRunHistory.java contains separate startup work. Four untracked CostCalculationV2 evidence directories predate this task. Preserve them.
- December 15 work on ERP workflow, GitHubBusinessRun and its tests, GITHUB_RUN_AR.md and HrMovementTestData.java is separate. See the latest project sync notes. Do not revert or include in a purchase-only change. No remote action was taken during this handoff.

## Working tree snapshot at handoff

Branch `codex/verified-migration-20261203` at `9cc0ad07239538086520e1f1885582ecf5f8eb39`. Snapshot taken before creating this file. No staged changes at inspection.

```text
 M .github/workflows/erp-live.yml
 M docs/project/CHANGELOG.md
 M docs/project/DECISION_LOG.md
 M docs/project/SYNC_STATE.json
 M docs/testing/GITHUB_RUN_AR.md
 M src/main/java/Plugin_ERP/System_Modules/Login/Products/ProductComponents.java
 M src/main/java/Plugin_ERP/System_Modules/Login/Products/ProductRecordList.java
 M src/main/java/Plugin_ERP/System_Modules/Login/purches/PurchaseDocumentLines.java
 M src/main/java/Plugin_ERP/System_Modules/Login/purches/PurchaseDocumentTransitions.java
 M src/main/java/Plugin_ERP/System_Modules/Login/purches/PurchaseModulePage.java
 M src/main/java/Plugin_ERP/System_Modules/Login/purches/PurchaseSaveCapture.java
 M src/main/resources/issue-register.json
 M src/test/java/FinancialMovementsTest/DealerDebtAgeBoundaryTest.java
 M src/test/java/FinancialMovementsTest/FinancialListAssertionsTest.java
 M src/test/java/FinancialMovementsTest/FinancialPersistenceChecks.java
 M src/test/java/FinancialMovementsTest/TreasuryLedgerCoverageTest.java
 M src/test/java/HumanResourcesTest/HrMovementTestData.java
 M src/test/java/Plugin_ERP/Tests/LoginTest/BasicDataTest/DiscountTypeListValuesTest.java
 M src/test/java/Purches/PurchaseCalculationTest.java
 M src/test/java/Purches/PurchaseFormActions.java
 M src/test/java/Purches/PurchaseNetBasedDraftTest.java
 M src/test/java/Purches/PurchaseReportContentTest.java
 M src/test/java/Purches/PurchaseScenarioTest.java
 M src/test/java/Purches/SupplyChainEndToEndTest.java
 M src/test/java/StoreTest/TransferWorkflow.java
 M src/test/java/SuiteSupport/GitHubBusinessRun.java
 M src/test/java/SuiteSupport/GitHubBusinessRunTest.java
 M src/test/java/SuiteSupport/StudioRunHistory.java
 M src/test/java/TestSupport/BasicDataFixturesApiStub.java
 M src/test/java/TestSupport/DiscountTypeFixtureValues.java
 M src/test/java/TestSupport/DiscountTypeFixtureValuesTest.java
?? CostCalculationV2/evidence/attempt-150aa9cc-79e6-42e4-9685-976143cc4a8a/
?? CostCalculationV2/evidence/attempt-4108948d-4c0f-4539-9d77-6bb67d78569c/
?? CostCalculationV2/evidence/attempt-bfbe73ea-7ec8-499f-b2dd-44413c291a4a/
?? CostCalculationV2/evidence/attempt-e12c87cc-1313-42cc-a349-877fd6e63382/
```
