# Test coverage and evidence

2026-12-30 — Kitchen only, Test / RESTAURANT. [Run 52535203497](https://github.com/mamdouhm7701-byte/Plugin_ERP-1/actions/runs/52535203497/job/162538608569) recorded 1 pass, 10 failures and 0 skips. Eight failures waited for a missing hold button (seven external and one delivery). One waited for an item after category selection and one for a card outside the initial viewport. The archived DOM matches a single card by saved item and code. The original request contained an invoice marker and no line note. The owner confirmed the visible note belongs to the item. The corrected case checks the submitted line, board line and visible note under the same item. The original run retained data by request. No live replay or cleanup was performed for this fix.

2026-12-19 working-tree note: After automation fixes, ERP-1699 passed cross-page picker selection and ERP-1709 passed store, agent, category, unit and combined report filters. ERP-1710 purchase filter isolated the invoice; the return filter still showed the purchase invoice, which is now a confirmed application observation. Earlier confirmed defects remain ERP-1695, ERP-1697 barcode isolation, ERP-1706 and the absent cost button. Follow-up runs cleaned and deleted their branches. Old purchase cases were not rerun.

2026-12-19 working-tree note: Rechecked new purchase live evidence. Passed: ERP-1696 on invoice/order/return, ERP-1698, ERP-1701, ERP-1716 and ERP-1717. Confirmed application observations: ERP-1695, ERP-1697 barcode isolation, ERP-1706, and absent cost button for ERP-1702..ERP-1704. ERP-1710 purchase filter isolated the invoice; missing purchase-order type is not a confirmed defect for that case, and the return half was not executed. ERP-1699 and unfinished ERP-1709 filters remain unverified. Old purchase cases were not rerun.

2026-12-19 working-tree note: Newly added purchase cases were live-run on Cloud/Demo Public only. Passed: ERP-1696 on invoice/order/return, ERP-1698, ERP-1701, ERP-1716 and ERP-1717. Failed application observations stay open for ERP-1695, ERP-1697 barcode isolation, ERP-1706, ERP-1702..ERP-1704 and ERP-1710 order type. ERP-1699 and unfinished ERP-1709 filters remain unverified. Old purchase cases were not rerun. Cleanup completed on all four focused runs.

2026-12-19 working-tree note: Purchase manual cases ERP-1692..ERP-1717 now have exclusive review automation where controls and fixture ownership were already verified. ERP-1692 remains unposted-only, ERP-1715 remains manual, and V01–V14 remain observations. The internal suite was compiled and not live-executed. Status stays not-run until an authorized live qualification.

2026-12-17 working-tree note: Studio bug-report history display was simplified to suite name, counts and time. The Studio TypeScript build passed. Studio click-through of that list was not executed.

2026-12-17 working-tree note: HTML bug-report contracts were added to the local CI suite. Historical purchase reports were regenerated from preserved Allure results and matched raw passed/failed/skipped counts. Studio UI click-through, live failed-case replay and hosted GitHub artifact upload were not executed in this change.

2026-12-16 working-tree note: catalogue source counts are 1,519 ERP + 154 HR methods in 182 entries. Inventory live statuses were not rewritten. Added exclusive source-backed cases for open dashboards, transfer filters/decisions, extra permission denials, kitchen board isolation/filters, kitchen notes/delivery/completed-search identity, concrete dashboard quantities/customer switch, Concrete block-system flag/source/customer checks, and CarShowroom document columns, menu/report/endpoint review and car-color permission denial; none of those new cases has a live suite pass. Analytical concrete reports remain unmapped because retained Public observation has no tables. Reservation/delivery/invoice parent lists remain unverified. CarTypes/TaxTypes remain blocked on 404 evidence reconfirmed on 2026-12-16. Historical sections below keep their original dates.

Current review package (2026-11-04): [SALES-IMPORT-001 manual tests r2](../features/SALES-IMPORT-001/MANUAL_TEST_CASES.md) contains 10 practical scenario families supporting the short Story and one-screen design. All remain Designed / Not implemented / Not executed. The earlier 31-family/72-combination r1 matrix is archived developer reference, not a mandatory user-review or execution count. [Traceability r2](../features/SALES-IMPORT-001/TRACEABILITY_MATRIX.md) maps 8 requirements and 8 acceptance criteria.

Revision 1, 2026-11-01. This is a static inventory and coverage map, not a test result. All current scenarios remain **NOT EXECUTED DURING ONBOARDING**. Baseline details and raw-file fingerprints: [SOURCE_BASELINE.json](SOURCE_BASELINE.json).

## Source inventory

296 main Java files and 570 test Java files were inventoried. A lexical count of lines beginning with `@Test` found 1,777 annotation occurrences in test source. This is a source declaration metric, not the number of active/resolved suite methods, data-provider invocations, independent scenarios or passing tests. Helpers may have no tests; inherited tests may be selected repeatedly by different subclasses. Runtime listeners may also change suite selection. No TestNG classes were loaded to obtain these counts.

| Test source area | Java files | `@Test` annotation occurrences | Represented scope |
| --- | ---: | ---: | --- |
| CoverageTest | 14 | 20 | Generic master scenarios, access permissions, reports, activity screens and configuration; inherited coverage is not included in the annotation count. |
| DealerModelTest | 30 | 97 | Customers/suppliers/agents/classification, fields/list/export/lifecycle and fixture contracts. |
| FinancialMovementsTest | 31 | 172 | Receipts/payments/discounts/expenses/revenue/transfers, balances, list/export, ownership/recovery. |
| GenralAccountantTest | 7 | 30 | Voucher form and lifecycle with delegated checks. |
| HumanResourcesTest | 56 | 156 | Employees, definitions, salary items, movements, payroll, reports, files and HR journeys. |
| Invoice | 72 | 220 | Sales document forms, list, returns, tax, rounding, posting, settlements and activity-specific journeys. |
| Plugin_ERP | 90 | 425 | Infrastructure/calculator/page contracts plus login/basic-data tests; mixed local and live scope. |
| ProductsTest | 20 | 106 | Unit/category/item forms, list, export, validation and fixture lifecycle. |
| Purches | 43 | 146 | Purchase invoice/order/return/conversion, calculations, lists and cleanup. |
| SpecialSalesTest | 34 | 63 | POS/restaurant documents, additional-tax/minimum/return/rounding and fixture protection. |
| StoreTest | 40 | 124 | Warehouse/manufacturing/transfer/damage/count adjustments, journeys and fixtures. |
| SuiteSupport | 61 | 123 | Runner/policy/parallel/CI contracts and some live orchestration. |
| TestSupport | 72 | 95 | Shared fixtures, ownership, recovery, assertions and related contracts. |

## Suite entry points (SRC)

XML counts below are structural declarations, not resolved/executed cases. All 89 current test-resource XML files have a suite root, including compatibility aliases under Test-Data. XML presence does not establish selected methods or successful execution.

| Entry | Static structure / purpose |
| --- | --- |
| [ci-testng.xml](../../src/test/resources/ci-testng.xml) | 177 explicit class entries; local contracts selected through Maven `ci` profile. It does not establish live ERP correctness. |
| [smoke-testng.xml](../../src/test/resources/smoke-testng.xml) | 13 class declarations and 13 method include declarations, sequential; dynamic policy may add scope. |
| [sanity-testng.xml](../../src/test/resources/sanity-testng.xml) | 24 class declarations and 49 method include declarations, sequential; this is not a claim of 49 resolved cases. |
| [e2e-testng.xml](../../src/test/resources/e2e-testng.xml) | 15 class declarations and 18 includes, sequential; broad class selections/inheritance/data providers can expand them. |
| [regression-testng.xml](../../src/test/resources/regression-testng.xml) | Composes 11 suite files for modules, report/coverage expansion and internal workflows. Does not include HR suites. |
| Module suites | `basic-data`, `dealer-model`, `products`, `store`, `financial-movements`, `general-accounting`, `sales`, `purchases`, `special-sales`; inspect exact XML before selecting. |
| [hr-review-testng.xml](../../src/test/resources/additional/internal/reviews/hr/hr-review-testng.xml) | Composes 14 targeted HR suite files. |
| [hr-regression-testng.xml](../../src/test/resources/additional/internal/reviews/hr/hr-regression-testng.xml) | Composes HR review and HR E2E; separate from ordinary ERP regression. |
| [hr-e2e-testng.xml](../../src/test/resources/additional/internal/reviews/hr/hr-e2e-testng.xml) | Two explicit class entries; parameterized/resolved cases are not inferred from this count. |
| [hr-adjustment-calculation-testng.xml](../../src/test/resources/additional/internal/reviews/hr/hr-adjustment-calculation-testng.xml) | Pre-existing untracked targeted suite selecting three new adjustment methods, parameterized for earning/deduction; its runner also remains untracked. Reviewed statically; no run/approval inferred. |
| Interactive/business/XML launchers | Entry XML can contain no direct tests and rely on listeners/launchers; an empty static class list is not proof of a broken run. See [resource guide](../../src/test/resources/README.md). |
| `additional/legacy`, `standalone`, `internal` | Compatibility aliases, targeted checks and regression fragments. Do not combine aliases with primary suites without duplicate-selection review. |

## Coverage depth and gaps

- **Existing implemented expectations:** POM actions plus assertions exist for many positive, negative, required-field, cancel/edit/delete, list/export, stock/balance, ownership and recovery scenarios. Exact per-module scope: [MODULE_MAP.md](MODULE_MAP.md), [sales coverage](../sales/COVERAGE.md), [purchase coverage](../purchases/COVERAGE.md), [stock coverage](../../src/test/resources/Test-Data/Store_Coverage.md), [HR catalogue](../hr/CASE_CATALOG_AR.csv).
- **Navigation versus business validation:** [ReportNavigationCoverageTest](../../src/test/java/CoverageTest/ReportNavigationCoverageTest.java) verifies catalogue links, not amounts. Activity screen inventory verifies routes/menu presence, not permissions. Saved readback, rendered values, exports and independently calculated accounting totals are deeper, separate evidence.
- **Financial coverage:** [StocktakingAccountingTest](../../src/test/java/Invoice/StocktakingAccountingTest.java) uses independent posting expectations and owned accounts. DOC historical successful periodic/continuous examples do not certify all modules/tax policies/returns or period/currency behavior.
- **Permissions:** [PermissionsCoverageTest](../../src/test/java/CoverageTest/PermissionsCoverageTest.java) covers selected denied-route/API and unauthenticated flows. A full role/action/branch/tenant matrix and approval segregation are OPEN.
- **Concurrency:** supported class scheduling/ownership contracts exist, with documented pilots. This is not proof against every concurrent update, external process or shared export-file collision. HR suites remain sequential.
- **Traceability:** legacy suites/catalogues have names/stories/case descriptions, but no single verified requirement -> acceptance -> manual -> automation mapping exists for the whole repository. Do not retroactively invent feature IDs, approvals or full requirement coverage. Apply revisioned traceability to future features.
- **Financial false negatives:** shared fractional amount tolerance can conceal differences in callers that use it. Explicit rounding/independent exact tests remain separate.

## Historical execution claims (DOC only)

| Source | What it reports | Limit |
| --- | --- | --- |
| [README](../../README.md), [learning version/evidence](../learning/VERSION_AND_EVIDENCE_AR.md), [suite resource guide](../../src/test/resources/README.md) | Earlier test/source/selection counts and different historical local/live runs. | Dates/counts differ and are not the current resolved suite inventory. Keep provenance rather than treating one number as current coverage. |
| [HR README](../hr/README_AR.md), [final verification JSON](../hr/evidence/final-verification-2026-11-01.json), [final results](../hr/FINAL_RESULTS_AR.md) | HR regression 559 cases: 506 passed, 53 reported application defects; three E2E journeys passed; 1,100 local checks reported. | Historical aggregate/latest-invocation reconciliation, not a newly executed green suite. The local calculation changes now present were not requalified by onboarding. |
| [Focused adjustment evidence](../hr/evidence/confirmed-adjustment-calculations-2026-11-01.json), [HR README update](../hr/README_AR.md) | A document added independently while onboarding reports 6/6 focused live earning/deduction cases, 1,111/1,111 local checks and cleanup success after the formula change. | DOC provenance only: this onboarding did not execute or independently reproduce that run. It is a focused result, not a full HR regression rerun; the new XML/runner/evidence remain uncommitted. |
| [Known business issues](../testing/KNOWN_BUSINESS_ISSUES.md), [HR known issues](../hr/KNOWN_ISSUES_AR.md) | Dated application discrepancies and separate test/environment diagnoses. | Reproduction and defect resolution remain unverified for the current live application. Evidence under ignored `target` may be unavailable on another machine. |

Future reports must distinguish Designed / Implemented / Executed / Passed / Failed / Blocked at scenario level and keep setup/cleanup failures, skips and data-provider invocations visible. No current feature is marked VERIFIED by onboarding.


## Authorized coverage continuation — 2026-11-01

Expanded rendered-row assertions across existing sales and purchase filters, plus warehouse document code/notes. Filter waits now reconcile rendered codes with provider identities, including empty results. `list-data-depth-testng.xml` selects these checks and the existing receipt/payment list checks; it remains outside HR. Existing module suites inherit the changes without duplicate case selections.

Local CI in an isolated copy: 1138 passed, zero failures/errors/skips, with mail disabled. This does not qualify live ERP coverage. The existing IntelliJ run was left active; native verification of these additions and remaining report/screen depth are still pending. Evidence: [coverage resumption](../testing/evidence/coverage-resumption-2026-11-01.json). The successful onboarding source baseline is unchanged.


### Native depth qualification follow-up

Six sales content report cases and four product list data cases passed natively on owned Public/NetBased Demo data; their branch was deleted. Evidence: [sales report and product qualification](../testing/evidence/sales-report-product-native-2026-11-01.json). Sales report content is selected once through the sales module; Smoke remains unchanged. This qualifies those specific recipes, not every filter, tax policy, activity or report.

Purchase content and dealer list checks are under native qualification. Four purchase reports matched the UI-saved untaxable purchase; the item-purchase report displayed an inconsistent VAT/net (PURCH-REPORT-001). Warehouse list notes mismatch remains STORE-LIST-001. Both remain failing assertions. No full coverage completion is claimed. HR is unchanged and remains separate.

### Stock and financial content follow-up

Six stock content cases passed natively on Public/NetBased/Periodic data, validating balances, prices, costs and totals and excluding a second store. Five financial content recipes passed; receipt customer filtering failed with confirmed FIN-REPORT-001. All round branches were deleted. Stock content is selected once through the store module; financial content once through financial movements. HR and quick suites remain separate. Local checks completed: 1160 passed before the final integration edits; final integration checks pending. Remaining report and screen depth is still open.

Eight stock content cases passed natively after the column-alignment correction, including two UI-saved sale movement recipes (3 ×100, stock1000→997). The comparison item has no sale; actual outside-store movement exclusion and other transaction/filter combinations remain open. Branch deleted. Evidence: `docs/testing/evidence/stock-eight-content-native-2026-11-01.json`.

### Basic master and discount filter qualification

Four basic master value recipes passed on Public/ItemBased; four discount activation/pending-effect combinations and three legacy default fixture creates passed on Public/NetBased. Three bank search/unmatched/reset recipes passed after the atomic rendered-row count correction. Completed branches were deleted. These classes are selected once through the basic-data module and list-data-depth review; HR stays separate. Aggregate local checks after integration: 1169 passed, zero failures/errors/skips. Posted-accounting report content investigation is now active; other screen/business/filter qualifications remain open.

### Accounting content and manual handover continuation — 2026-11-02

Ledger detail and total passed with posted345 and unposted115 on the same account. Trial customer row and last-page grouped totals passed on Continuous585 and Periodic345; periodic cleanup remains pending until its registry is deleted. Default posting/unposting now reuses guarded bindings and canceled-voucher cleanup. Nine basic master rendered-row cases and both route document kinds passed; account-group row values passed and existing CRUD qualification is next. These are partial business recipes, not whole-screen completion.

Final handover requested after all coverage is completed: Arabic Excel and HTML manual execution packs, matching structure of the user reference `G:/EduPro_Selenium/outputs/manual-20261102/EduPro_Manual_Test_Cases_AR.html` and `EduPro_Manual_Execution_AR.xlsx`. Include module/screen organization, explicit inputs and numbered UI steps with expected results, cleanup, execution status/actual result/tester/date, known-issue links and truthful scope. Manual status starts unexecuted; automated results remain separate evidence. No workbook has been delivered as final coverage.

### Account group filters and tree details — 2026-11-02

Four account-group filter recipes passed natively. Ten independent Accounts/CostCenters detail and highlight-search recipes passed, plus two strengthened unmatched transitions. Native tree search highlights matches with `searched-text` and retains other roots: prior exclusion-based expectations were corrected as test assumption errors, not registered as ERP defects. Both owned roots are checked for code, Arabic/English names and four zero balances. Nonzero balances and table view remain separate. Completed branches deleted; standalone account-group and account-tree reviews selected without expanding Smoke/E2E. Full local1182 passed before final search semantics changes; focused suite/description follow-up12 passed afterward.

## Financial statements follow-up — 2026-11-02

Four independent cases now review income leaf rows/profit, isolated revenue-parent aggregation and both balance-sheet layouts using a class-owned immutable posted source. Continuous NetBased: three cases passed, one parent aggregation defect confirmed (ACC-REPORT-001); a focused replay missing that parent remains unclassified pending investigation. Periodic first attempt passed parent and both balance cases; zero debit-total visibility correction awaits replay. No all-policy or full screen coverage claim. Full isolated local contracts:1211 passed; native evidence is separate.

Follow-up: zero-visible Periodic leaf/profit and both balance layouts passed; revenue parent remains unstable across branches. PriceIncluded Continuous leaf/profit and both balance layouts passed with independent revenue260.87/VAT39.13/cost240/profit20.87. Evidence records the absent parent separately. Both completed branches deleted; ItemBased qualification pending.

ItemBased Continuous explicitly exempt item also passed leaf/profit and both balance layouts (revenue300, VAT0, cost240, profit60, customer300). Parent absent remains NEEDS_REVIEW. Branch business-4039bab03d693795 deleted. Three tax policies now qualify these three named recipes under Continuous; no all-filter/activity or complete report claim.

Customer/supplier statement detail and total: four independent native cases passed with owned100.25/control40, exact dealer request, code/date/type/notes, debit/credit/signed balance and totals, previous0 in total view. Owned branch deleted. Selected once by exact method in financial-movements/regression and standalone dealer-statement-review. Combined agent/date/region filters and other activities remain open.

Combined master-agent filters:8 independent native cases passed (matched/conflicting × customer/supplier × detail/total). Uses4 saved movements total as immutable class-local read data; callbacks retain last write-kind and cleanup order. Branch deleted. Native v84 success and subsequent empty-cache setup-reset guard local1218 proof distinguished in evidence. Standalone dealer-statement-filter-review and regression selection explicit, no inherited generic case duplication.

Region/main-dealer combinations:16 independent native cases passed for both dealer types/views, including saved relationship checks, exact request IDs, displayed region, known100.25 amounts/totals and excluded control40. Branch deleted. Total40 newly qualified dealer statement cases; remaining variants and debt reports are separate open work. Full local1227 passed.

Current customer/supplier debt aging:2 independent native cases passed on NetBased Continuous. Known unpaid115, excluded other dealer, current/1–30 row/totals115 and all other buckets0. Branch deleted; supplier bucket shape differs and absent dueDate is not invented. Other age boundaries, payments, policies and filters remain open. Standalone dealer-debt-review and exact financial module selection added; quick suites unchanged. Full local1229 passed.

Debt age boundary independent qualification:32 cases PASSED on Public NetBased Continuous using January10 owned unpaid invoices, exact as-of request dates, current balance and one age bucket with zero remaining buckets plus all totals. Native cleanup confirmation pending. This characterizes current-version half-open boundaries, not owner-approved maturity/partial-payment rules. Full local1248 passed.

Full/multiple settlement:2 independent full-settlement cases passed plus2 multiple-invoice cases (115+230−25−50=270), including exact saved allocation identities and values and report buckets/totals. Native single-invoice compatibility passed after allocation extraction; branch5ac109032e76c525 deleted. Partial/full four-case replay also passed separately; original intermittent agent null failures retained. This continuation now80 new qualified dealer-report invocations. Other policies/activities remain unqualified. Full local1251 passed.

Debt agent/region filters:8 independent native invocations passed on Public NetBased Continuous with same-day unpaid invoice base100, known policy net and a different dealer/control source. Matching reports verify current balance, every age bucket and totals; conflicting filters exclude the owned dealer while real headings/total remain. Exact request IDs/date and persisted dealer links are guarded. Group cleanup and2 partial-payment compatibility cases still running; these are not counted in the completed qualified increment until lifecycle finishes.

Debt group lifecycle completed:8 new cases plus2 partial-payment compatibility invocations PASSED and branch99d92b3083f88e45 DELETED; full local1256 passed. Dealer-report qualified increment now88, separate from repository method counts and diagnostic invocations.

Expense/income visible list values:4 independent native invocations PASSED on Public NetBased Continuous, validating code/date/payment/value, typed/direct account separation and unused-column emptiness. Branch0ad2c636e87c376f DELETED. Other status/tax symbols, filters/lifecycle/accounting remain open. Audited routes now53 with partial live evidence and24 needing depth review, out of77 existing in-scope routes. This is partial screen reach68.83%, not overall case completion. Full local1258 passed.

Expense tax icons:2 independent native cases qualified with exact owned-row tax heading, check/x asset meaning, saved isTaxApplied and independent100+15=115. Combined6 list/tax cases PASSED, branch074fc8ee5b55e665 DELETED. Posting-status meaning remains OPEN:2 observed unposted expense records had blank status badges; no invented semantic assertion or app bug. Expense list exposes no visible business filter/search input in the observed version; income filter availability remains separate. Local1264 passed.

Actions search/copy:3 exact native cases PASSED on Public NetBased Continuous. Card code/type/date/payment checked, unmatched search removes previous result, copy retains customer/item/unit/store/quantity3/price100/policy net without saved duplicate or source/stock change. Branchebb3f8148295c66c DELETED. Other transaction types/actions remain open; access to this route is now partially qualified, not complete.

Warehouse list5-kind qualification completed:4PASSED and damage FAILED only on confirmed blank notes (STORE-LIST-001), after code/date/store/time checks. Branchf483e208cf090be8 DELETED. Addition/exchange/manufacturing creation routes and shared orders list, transfer and damage now have current partial live evidence. Existing cases strengthened, not counted as5 newly implemented cases. Filter/reference/type combinations and posted state still open.

Draft stocktaking2 cases qualified:list code/date/store/New and reopened detail item/actual1.25/notes, both with unchanged stock and draft not completed. Initial list-reader code failure fixed with general table reader, passed focused replay; original save case also passed. Both branches DELETED. Existing ZATCA state display check passed without registration/delivery, and qualifies only current read-only state. Partial route reach now62/77=80.52%, with15 routes still needing depth review; no overall case-completion percentage implied. Full local1271 passed.

Other financial list6-case qualification completed across explicit runs:2 discounts plus4 transfer direction recipes PASSED, all owned branches deleted. Fixed test-only missing Notes and duplicate-heading assumptions; backend notes/agent/side identity assertions retained.16 party-pair mapper cases verified locally, not16 live combinations. Purchase3 initial document rows and stock/supplier effects also PASSED; type/payment/status extension pending. Partial route reach68/77=88.31%,9 routes still need depth review. Full local1294 passed; this is not total ERP case completion.


## Planning/purchase follow-up — 2026-11-02

Expanded purchase row checks are qualified for3 document types:code/type/date/dealer/payment/net/paid/remaining/New status. Planning order passed; quotation corrected replay pending. Static Regression selection964methods (not expanded invocations), Smoke13/Sanity57/E2E41 unchanged. Full local profile1296 passed. This does not establish whole-project completion.


## Journal content and remaining screen depth — 2026-11-02

Partial native route reach74/77 (96.10%) is not overall case completion. All6 warehouse code cases and4 journal content cases are qualified with cleanup.5 user identity/filter cases and1 independent journal print-content case currently running.3 unqualified routes involve retained closed audit history. Many remaining cases/filters/activity policies and final Arabic manual Excel/HTML remain open.


## Route depth qualification — 2026-11-02

13 independent new route invocations qualified across two rounds, plus original creation compatibility. Assertions cover parent dates/title, both visit codes/customer/status/agent/dates, matching/missing/cleared title,4 reference filters and3 conflicting customer/reference combinations. Source data remains immutable inside each class and all run-owned records/branches were cleaned. This is partial route depth, not full lifecycle/scheduling/report qualification.9 dedicated retained audit cases currently running under explicit owner authorization.


## Retained audit and report content qualification — 2026-11-02

The explicitly authorized retained Demo audit run finished:9PASSED, branch c00bc376ae560cdf intentionally retained with closed stocktaking/generated adjustments and treasury handover history. See authorized-closed-audit-nine-native-2026-11-02.json. This is retained audit evidence, not failed cleanup; no ordinary deletion policy changed.

Route report2filter invocations passed with2visit rows/date/status/agent and zero movement amounts. Allocation receipt/payment reports2invocations passed with exact invoice/payment code/date/value25 and control40 exclusion; ordinary branch5ad29fe53d9d7604 DELETED. Their original report-tab test defect is preserved separately. Report catalogue now31partial content evidence/71entries,2deferred and38remaining; partial evidence never means all filters/business combinations covered.

Customer monthly sales case is implemented and native assertions passed; cleanup remains in progress at this entry. Exact standalone/module selection plus quick-suite exclusion contracts passed in full local profile:1315passed0fail/error/skip. Final manual Excel/HTML remains pending overall coverage completion.

Monthly customer report1PASSED; branch4cd30722f32716c8 DELETED. Allocated sales/purchase2PASSED; branch23dd2179c2809d18 DELETED. Report catalogue34partial evidence entries/71,35remaining,2deferred. Tax detail case implementation under qualification:independent magnitudes/row-total sign consistency only; accounting sign semantics, tax registration identity and declaration view remain OPEN. Quick suites unchanged.

Transfer balance reports3independent native cases PASSED; branch371a023c5a620347 DELETED;92336ms. Exact source/destination labels, blank reference/agent, dates/notes and financial column totals qualified. Full local1325PASSED. Report catalogue41partial evidence/71,28remaining,2deferred. Main-ledger parent report observation underway using existing guarded posting/restoration; no full coverage claim.

## Sales related, agent and stagnation expansion —2026-11-02

Nine independent report methods qualified across2native rounds:5sales-related cases216554ms and4agent/stagnation/authority cases226643ms; both branchesDELETED. Report catalogue50partial evidence entries/71,19pending,2deferred. Partial scopes are explicit:customerstagnation days/currentbalance,invoiceaging days,itemstagnation and alternateagentcollection preview remain OPEN. Full local1330PASSED. Manual catalogue and Excel/HTML now1187method cases with stable IDs; manual execution remains not executed. Main-ledger2known application failures remain active with guarded classification and deleted branch; not counted as passed.


## Planning report content qualification — 2026-11-03

Two formal cases PASSED: original/remaining3x100=300,sold0,identity/totals/control exclusion. Advance probe is observation only: paid345/net345,customer balance0,empty report. Branch e69814589d7bc80e DELETED. Full local1340PASSED. Catalogue57partial/71,12pending,2deferred; conversions OPEN. Manual1197selected methods,all manual statuses not executed. Proof: `docs/testing/evidence/planning-progress-report-content-qualified-native-2026-11-03.json`.


## Credit limit report qualified —2026-11-03

Two formal cases PASSED with exact customer code/name/balance345/limits100and50,below-limit1000 exclusion and independently verified customer agent filter. Full owned lifecycle clean,branch63a6dbc857c9ad09DELETED. Source read before report window; UI-created invoice required to establish live balance. Planning date2errors preserved as test-locator defects,not app failures; datetime replay underway. Catalogue58partial/71,11pending,2deferred. Local1342PASSED. Proof: `docs/testing/evidence/credit-limit-report-content-qualified-native-2026-11-03.json`.


## Barcode label content qualified —2026-11-03

1formal content PASSED: selected name/unit/price100,other item excluded; branch e56ca59d1654beb6DELETED. Machine decoding OPEN. Inventory layout data1000/1.25/998.75/0 observed only; sale/cost empty due intentionally deleted prior draft,not application failures. Corrected own-draft-per-view observation and formal quantity case running. Catalogue59partial/71,10pending,2deferred. Full local1344PASSED before inventory additions. Proof: `docs/testing/evidence/item-barcode-label-content-qualified-native-2026-11-03.json`.


## Inventory quantity content qualified —2026-11-03

1formal draft quantity PASSED; exactcode/store/open/itemidentity/book1000/actual1.25/shortage998.75/overflow0,stock unchanged. Branch3c040bf5d0d77d6bDELETED.3independent draft layout observations not formalpasses; formal sale/cost79900and99875 assertions queued. Local initially1345pass1descriptionfailure for inherited3methods; reused exact existing stocktaking narratives and full profile1346PASSED. Catalogue60partial/71,9pending,2deferred. Manual1205methods/regression1025methods; quick13/57/41 unchanged. Proof: `docs/testing/evidence/inventory-quantity-report-content-qualified-native-2026-11-03.json`.


## Concrete reservation progress qualified —2026-11-03

3formal initial/partial/full cases PASSED222367ms: original2/value200,delivered0/1/2,remaining2/1/0,exactidentity and row/subtotal/grandtotal. Stock1000 unaffected by reservation; decremented only by own delivery quantity. Branch8605caf23bfffa52DELETED. Existing partial helper preserved,quantity-aware entry uses exact saved quantity and stockBefore-quantity. Selection onlyConcreteNetBased business contracts; excludedSmoke/Sanity/E2E; standaloneXMLprovided. Local1349PASSED. Catalogue61partial/71,8pending,2deferred. Manual1208methodcases; other filter/businessdepth remainsOPEN. Proof: `docs/testing/evidence/reservation-progress-content-qualified-native-2026-11-03.json`.


## POS customer report content qualified —2026-11-03

3formal cases PASSED200611ms: identity/date/phone/notes/blankagent/policyamounts plus matchingmobile and conflictingcode filters. Branch40d5979faaa9fcdaDELETED. Local1351PASSED; priorpostconditiontestdefect actualname/addressnull fromnoninputcontainers correctedexplicitinputs. Catalogue62partial/71,7pending,2deferred. User froze manualExcel/HTML until entire coverage completion; no artifactrefresh performed. Restaurantcloseddiscountreference formalreproduction running. Proof: `docs/testing/evidence/point-customer-report-content-qualified-native-2026-11-03.json`.


## Car chassis sales report qualified —2026-11-03

1formal casePASSED192844ms usingexistingownedchassisreceipt/salesjourney; exactserial/color/newstatus/date/invoiceprice100and2totals100,otheritemexcluded. Branchd4cd1a6d9fa3bfe9DELETED. Previous layout probeguardedcontextfailed readingAPI inreportwindow after savingcells; correctedformalreads sourcebeforeopening,noappbuginferred. Catalogue63partial/71,6pending,2deferred. Local1355PASSED before new2selectiontests; selectionprofile finishing. Manual artifactsfrozenat1208untilfulltaskcompletion. Proof: `docs/testing/evidence/car-chassis-sales-report-content-qualified-native-2026-11-03.json`.

## 2026-11-03 table QR continuation

Formal selected-table number matches, but rendering fails with visible `#Error` (`REST-QR-001`). This is partial content evidence with a known application failure, not a QR pass or machine-decoding qualification. Source notes ownership assertion corrected after first test-side DTO-name defect; original failure retained separately. Scoped standalone XML and Restaurant/NetBased/no-additional business selection prepared; quick suites remain unchanged. Local profile: 1,361 passed, zero failures/errors/skips. Static standard regression selection now 1,028 methods, Smoke13/Sanity57/E2E41; this inventory does not regenerate frozen manual artifacts or imply ERP execution.

## 2026-11-03 resumed cost-center report expansion

Added a focused UI allocation POM and four independent report cases: detail/total grouped by Account/CostCenter. Diagnostic draft row and persisted allocation matched owned center/code/value300/notes. Four formal views each verify exact outgoing accountId/costCenterId/groupBy, then fail because own allocation center is absent. ACC-COST-001..004 share COST_CENTER_SAVED_ALLOCATION_MISSING; this is one cause group, not four established backend causes. Data-column and financial-total qualification cannot be claimed while rows are absent. Standalone XML added and Public/NetBased business-only selection prepared; quick suites excluded. Cleanup/classified replay pending at this checkpoint. Excel/HTML remain frozen.

## Loyalty report continuation and cleanup boundary

Owned POS sale1000 (Public/ItemBased/exempt) observed5earned points and amount1, matching current read-only configuration. Statement displays own movement identity/date/notes/value1000/earned5/used0/balance5 and totals. This remains diagnostic evidence, not four formal passes. Four formal cases prepared (phone content; matching code; conflicting phone/code; earlier enddate), not suite-integrated because cleanup leaves5points after invoice deletion. Exact original branch option restored; owned phone journal and branch retained. Cause remains NEEDS_REVIEW (cleanup path versus loyalty reversal), not an automatically confirmed application defect.


## 2026-11-03 restaurant discount and advance report continuation

Added four independent restaurant discount report cases and four cash-order advance consumption report cases, each with explicit Arabic steps, owned source readback, exact outgoing customer filter and a positive baseline before negative filtering. Restaurant source is closed/paid100 discount10 base90 VAT13.5 net103.5; advance source is cash order paid/net345 with unchanged stock. Both formal groups fail at missing own report rows, not at numerical comparisons. REST-REPORT-001..004 and SALES-ADV-REPORT-001..004 represent two cause groups, not eight independently established backend causes. Raw evidence and both deleted branch registries are linked in REPORT_CONTENT_GAPS.csv. Classified replays are tracked separately; do not infer success from preparation.

Standalone XML files and narrowly applicable business selection added; Smoke/Sanity/E2E remain unchanged. Shared report-row exclusion distinguishes movement number from page footer by matching a dated companion column. Local framework profile:1,404passed0fail/error/skip (coverage-discount-advance-selection-local.log). This count is framework verification, not ERP acceptance cases.

Loyalty follow-up is read-only: owned phone still has5points/amount1 after normal POS deletion. Published API provides no phone-ledger reset route; shipped UI uses the same POS delete endpoint as fixtures. Retained exact owned phone journal/branch, restored original branch option; no invented deletion/reset or further loyalty movements. Four formal loyalty cases remain unexecuted/unintegrated. Two commission reports remain user-deferred. Catalogue has68 partial report evidence rows,1pending loyalty and2deferred; partial does not mean all columns/filters/activity/tax combinations are complete.

Stagnation filter continuation adds a distinct conflicting-customer case and positive baseline to conflicting-agent exclusion. Same-day end-date boundary still requires isolated replay/classification. Manual Excel/HTML remain frozen at the user's request. Source baseline a033c5c843 remains unchanged; current HEAD75fc13b0 on TestCodeex and existing dirty user/task changes preserved.

## Operational screen depth priority —2026-11-03

User explicitly prioritized screens over extensive reports. Units list four independent cases PASSED98452ms on PublicNetBasedContinuous: exact names/codes, positive search, missing search, reset; each case owns unlinked units, branch3825b3f65071ad68DELETED. Proof: `docs/testing/evidence/unit-list-depth-qualified-native-2026-11-03.json`. Local framework1,408passed0fail/error/skip. Seven independent inherited master contracts prepared for each ofCarColors/CastingTypes/CementTypes using existing MasterCoverageScenario; focusedXMLs only until live qualification. CarColor live running, Concrete pending. Existing grouped lifecycle preserved for compatibility; no new quick-suite cases or manual artifact regeneration.

Operational activity lifecycle final:CarColors7PASSED100636ms;CastingTypes7+CementTypes7PASSED212521ms. Three owned branchesDELETED, evidence files linked by screen audit. New operational classes now receive Arabic case descriptions under their actual screen using ScenarioReportCatalog; a local inherited-method application contract verifies title/ordered steps. Local framework1,411passed0fail/error/skip (coverage-screen-depth-catalog-final-local.log). Observed Concrete list columns are exactly code/name plus actions, search placeholder native; eight formal independent list/search cases now executing, not yet recorded as passed. This is deeper coverage of named recipes, not all linked states or every screen.

## Operational coverage continuation —2026-11-03

72distinct screen methods now have passing evidence across separate scoped rounds:7master screens x8lifecycle,3named-master lists x4,and4Unitlist cases. This is not a single72test suite result or exhaustive screen certification. Linked movement states, other activity/policy recipes, sort/pagination and the remaining module backlog remain separately open. ExtendedConcrete4lists16formal methods plus1diagnostic are executing; no pass claimed yet. Current local framework1415passed0fail/error/skip. Known test-side modal/date parsing errors preserved and resolved by exact replay, not registered as application defects. All completed-round owned branches deleted, apart from the previously documented loyalty ledger blocker and approved closed-audit branch retained unchanged.

Requested current count snapshot:1,324unique XML-selected methods,ERP1,171+HR153; standard regression1,035/Smoke13/Sanity57/E2E41overlap. Proof:`docs/testing/evidence/current-case-method-count-2026-11-03.json`. No manual generation occurred. Operational qualification now79distinct methods: earlier72plus4extended-list identity methods and3additionalMaxTemperature search cases;9searchcases forCars/Drivers/Projects remain unqualified. Broader linked-state/field/filter screen backlog remains open; no defensible whole-project percent/time estimate yet.

## Driver nature and search outcome continuation —2026-11-03

Concrete driver nature5expanded UI cases passed177897ms with exact stored identity/type and reopened selection; one unique method. Latest read-only XML count1,325(ERP1,172+HR153), regression1,035/Smoke13/Sanity57/E2E41overlap. NativeCars3searchcases prove exact query reached one idle table but visible rows ignored it; issueIDsCONCRETE-CAR-SEARCH001..003shareonecause. Driver/Project search failures remain under review rather than reusing Cars issue. Three guarded rawfailures and originalNEEDS_REVIEW preserved; metadata correction uses original issue first, then reflection-verified concrete inherited method fallback. Offline derived reclassification confirms3APPLICATION_DEFECT with unchanged rawfullName/history/results. All task branches for these roundsDELETED. Compatible full local verification finishing; earlier full1418green, first inheritedfix profile1419had1historical preference regression corrected without weakening assertions. Nine existing separate catch-diagnostics maintenance findings remain outside new source; no maintainability-green claim. ManualExcel/HTMLstillfrozen.

Final compatible local verification:1,419passed0failures/errors/skips; coverage-inherited-issue-compatible-final-local.log. Prior metadata regression resolved with original-first lookup; old assertions preserved. OfflineCars3classification passed,rawresultsunchanged. No native run active; all newtaskbranchesdeleted. Current count1,325uniqueXMLmethods; manualartifactsnotregenerated. Remaining Drivers/Projects search binding and broader operational screen depth open; baseline not advanced.

## 2026-11-03 expansion stabilization checkpoint

User asked whether to stop expansion now and resume later; recommended stabilization. Closed activeCarColor2sorttransitionsPASSED104181ms,plus1read-only table-control observation; branchDELETED. Page size15/25/50/100/500andnativepaginationobserved,notbehaviorqualified. Car/Driver7fielddetail/inputcasesPASSED168095ms,branchDELETED; local1424passed0fail/error/skip and additional exactConcrete-only businessselection contractpassed. Existing ERPnative search/sort bugs documented with guarded/raw/derived evidence; noERPsourcechange. Broader coverage remainsINCOMPLETE: linkedstates/otherfield/filterdepth,pagesize/paginationbehavior,goodConcrete stronger sorttransitionreplay,loyalty reversal blocker and2commissionreportsdeferred. No newlive run active,taskbranchescleaned; legacyretainedbranchesuntouched. Excel/HTMLfrozen; baselinea033c5c843notadvanced,currentHEADae3b072a,unrelateduserchangespreserved.


## 2026-11-03 manual catalogue refresh

Explicit user request lifted the artifact freeze for Excel/HTML and an Arabic coverage brief. Current catalogue: 1,346 unique suite-selected method families (ERP1,193 + separate HR153), +138 since the previous1,208; no removed cases or renumbered existing IDs, no missing narrative fields. Workbook14sheets including coverage brief,11module tables, execution inputs preserved, no cached formula errors. HTML scoped filtering, newest-case search and local result persistence verified in an isolated browser with no page errors. All manual statuses remain not executed; historic automation evidence is explicitly separate. No live ERP run, cleanup, new expansion, commit or CI triggered. Prior observed HEADae3b072a, current900c1828 onTestCodeex; analysis baselinea033c5c843 remains unchanged. CI-only class absent from current documentation classpath was excluded from manual inventory; no full-CI certification implied.


## 2026-11-03 restaurant isolation from core smoke

User requested restaurant work in its business scope rather than core Smoke. Smoke XML now selects11 shared methods instead of13, excluding restaurant table creation and paid external order. Smoke business additions also exclude restaurant policy and all additional-tax classes even with a Restaurant profile. Restaurant Business checks explicitly retain the moved paid-order case, table lifecycle and tax contracts; other quick/full levels remain covered by existing selections. Updated Arabic XML-picker explanation and local suite expectations. Local verification:137 passing invocations across latest per-class results,0remaining failures/skips, activities5 and browser counts1/3; raw earlier stale-classpath failures preserved and resolved by compiling current CI-only source classes. Proof: docs/testing/evidence/smoke-restaurant-isolation-local-2026-11-03.json. No live ERP/browser suite or data changes. Existing user WebData.properties change preserved. Previous observed HEAD900c1828/current60aa81bb; analysis baselinea033c5c843 unchanged. Manual artifacts remain the prior catalogue snapshot; current Smoke selection is11.


## 2026-11-03 organized suite catalogue and complete ERP regression selection

Implemented authorized per-screen/per-module suites under src/test/resources/suites:187entries (167screen selections including independentHR,16module aggregates,4levels). Existing root paths retained for compatibility. Searchable Arabic/English Swing picker supports module/type/activity filters, multi-screen selection, unique method merge, explicit reset and advanced/blocked scope views. Preserved Cloud/Test, tenant/endpoint/credentials, five activities, three taxes, two discounts, two stocktaking modes, restaurant additional tax, visible/headless and browser ceiling. Shared list data providers are filtered to the selected screen; module/regression retain all rows without class duplication.

Regression now selects1,340unique enabled ERP method families from compiled source, preserving all1,035previous identities and adding305. HR153remains independent. Documented exclusions:40compatibility method names that repeat existing coverage,3maintenance/discovery/session tools,and4loyalty cleanup-blocked cases. Other known application failures remain selected. Activity/tax/additional/method applicability is recorded as notApplicable with countsAsPassed=false; empty scope fails clearly. No full-ERP-coverage claim.

Full local validation1,433passed0failures/errors/skips; XMLparse187valid, all policy combinations/source reachability/dedup/shared-row/UIsearch/reset checks pass; isolated Swing preview inspected; regeneration byte-identical twice; PowerShell update entry parses. No live application run, external mutation/cleanup, commit/push or CI triggered. Proof docs/testing/evidence/suite-organization-local-2026-11-03.json. Manual artifacts remain prior snapshot. HEAD60aa81bb unchanged; baselinea033c5c843notadvanced. Existing WebData.properties user change preserved.


## 2026-11-03 GitHub live-run preparation

Added workflow_dispatch-only ERP live workflow with suite/organizedXML, Cloud/Test,tenant,activity,tax,discount,stocktaking,additionaltax,browsers and hosted/self-hosted selection. GitHubBusinessRun uses environment secrets and existing branch/fixture/profile/capacity/cleanup lifecycle without Swing; local preflight validates scope before branch provisioning. Optional tenant-prefixed Environment secrets supported. Tenant/environment concurrency never cancels active live work. Artifacts retain reports and recovery journals on failure; email disabled. Existing local-checks no longer receive delivery credentials.

Nine existing missing catch-diagnostic policy findings resolved with neutral debug messages and unchanged behavior. Updated dated Python cleanup layout expectations to assert offline fixture contracts in CI and their absence from live module suites; exact preserved method manifest still checked. Existing Spotless rules applied, including pre-existing import/format violations; formatting affects additional Java files without semantic refactoring. Current local Python workflow8commands pass; maintainability0,credentials0; workflow YAML and embedded PowerShell parse. Full1436localtests passed before final entry cleanup guard; focused4entry tests and Maven verify succeeded after guard. Final fullverify running, evidence file to record result. No live ERP/HR session, dispatch, commit,push,remote secrets or runner changes. GitHub environment/runner setup remains external, documented in docs/testing/GITHUB_RUN_AR.md. HEAD60aa81bb unchanged; baselinea033c5c843notadvanced. Existing WebData.properties user settings preserved.


Final GitHub readiness verification: full Maven -Pci verify BUILD SUCCESS,1,437passed0failures/errors/skips; target/github-readiness-release.log. Allure output isolated by GitHub runID/attempt to prevent self-hosted stale result merging; final focused entry verification recorded in evidence. All8Pythonworkflowcommands pass; maintainability0/credentials0. Remote configuration and live dispatch remain NOTEXECUTED.

## Selenium operational coverage expansion (2026-11-09)

The [sales list matrix](../../src/test/resources/sales-list-activity-matrix-testng.xml) is available in Studio for local execution. It runs the [curated review](../../src/test/resources/additional/internal/sales-list-all-activities-testng.xml) once per activity, starting with the selected activity and keeping the selected tax, discount and inventory policies. The existing matrix lifecycle provisions an owned branch per round and checks cleanup before continuing. The curated review selects 69 unique Regression methods before applicability filtering. Row-action cases verify invoice preview, linked return draft, print output, order edit navigation, cancel deletion and confirmed deletion. The captured application bundle identifies additional branch-dependent actions and direct email dispatch. Those actions and attachment downloads remain outside the verified coverage. The common filters, sorting, pagination and exports use existing scenarios. Special document follow-up covers selected workflows. Dedicated filters on the special screens and live qualification across all activities remain open. Resetting the payment-status filter checks restored row identities and amounts.

The original Java project adds 19 TestNG methods with 29 case invocations before business filtering. Regression now selects 1,359 unique methods. Smoke, Sanity and E2E retain their previous case selections. The new methods are reachable from the existing Studio catalog and their screen or module XML entries. All 19 have Arabic steps and expected results in Allure.

- Sales: three profit reports reconcile sale-time cost before and after a change from 80 to 90. An invoice-list journey checks payment status and amounts after allocating and removing an owned receipt. Three restaurant profit report cases require Restaurant and additional tax enabled. The 230 collected includes 100 additional tax and 30 VAT, while the expected profit remains 20.
- Purchases: the payment filter compares invoices paid 0, 40 and 100. The document-type filter distinguishes an invoice, order and return even when codes coincide. Pagination reconciles 16 owned invoices across two pages. The existing code sort test now asserts the order of the rendered rows in both directions.
- Warehouse: six cases validate exact code, no match and reset for issue and manufacturing orders, including displayed values and unchanged balances. Three open inventory draft report cases compare book quantity 1,000 with counted quantity 1,001.25, an exact surplus of 1.25, sale value 125 and cost value 100. They verify unchanged stock and use the existing draft cleanup path.
- Financial movements: four independent receipt/payment cases reopen the saved or edited voucher from its own list row. They check the original code, customer or supplier, agent, payment method, displayed amount and notes. The edited case verifies that the saved ID is unchanged.

Implemented and verified locally. Live ERP qualification is pending for these cases, including partial-payment fixture acceptance and report behavior on the selected business profiles. The local audit enumerated provider rows and exercised report descriptions and the Restaurant applicability rule. Evidence and source revision are in [SYNC_STATE.json](SYNC_STATE.json).

## 2026-11-27 — Credit-limit equality boundary

Extended Invoice.CreditLimitReportContentTest with an owned customer whose verified saved balance equals its saved credit limit. Both existing report scenarios exclude that customer from the exceeded-limit results, including under its matching agent filter. Source coverage only until live qualification. The two previously qualified scenarios retain their historical execution evidence. See CHANGELOG.md and SYNC_STATE.json for current verification.

## 2026-11-27 — Continued report boundary and filter coverage

The implemented increment extends four existing report families through their existing Page Objects, fixtures and cleanup.

- Credit-limit reports include a fourth customer exactly at the independently calculated balance limit. Both global and matching-agent reports exclude that customer.
- Monthly customer sales add a later-start-date exclusion case and a same-day inclusive period case. Each uses the existing independent net calculation, all twelve monthly columns, totals, and comparison-customer exclusion where applicable.
- Stock movement totals and details add a change-of-store case. The primary sale is first proved present, then excluded after selecting the other store. The case verifies that reporting preserves balances 997 and 17.
- Item minimum reports include an item at balance 1500 and minimum 1500. Catalogue and minimum reports verify it, while the shortage report excludes it and retains the below-minimum item's difference 500.

Three new method families add four data-provider invocations. Existing credit-limit and item-threshold methods also gain boundary controls. The new methods are registered in Regression and regenerated Studio screen/module selections, with Arabic Allure descriptions. These additions are implemented coverage pending live qualification.

Remaining expansion is still open. Other transaction types and combinations in stock movement reports, multi-month sales recipes, activity-specific operational screens and unresolved rows in REPORT_CONTENT_GAPS.csv require further implementation or qualification. Deferred agent commission reports retain the user's earlier deferral. The historical PDF and source counts remain dated snapshots.

Purchase list continuation in the same increment extends two existing independent methods. Conflicting code/reference filters must restore exactly one invoice after clearing the reference and both owned supplier invoices after clearing the code. The date-range case now restores the invoice day after an empty period and rechecks the exact ID and displayed financial fields. Existing browse-pair verification runs before and after the filter sequence. No new purchase method family or fixture policy was introduced. These extra transitions await live qualification.


## 2026-11-27 — Product component precondition correction

The retained AddComponent failure was at the hidden components tab with RawMaterial selected. The page now selects PerfectlyMade through its existing native UI action before opening components; the case additionally checks persisted item type. Compilation and six focused local product contracts passed. Live case outcome remains unverified after this correction. Evidence: target/react-studio-runs/276396ff-2094-41b4-bfe2-851888167f92 and target/component-fix-20261127/surefire-reports.


2026-12-19 | Sales SL-GAP-01 through SL-GAP-38 implemented, owner-approved v2. 34 sales, 2 POS and 2 POS bulk previews under accounting. 38 unique methods added to regression, ERP catalogue 1557, HR unchanged at 154. Compiled offline with Java 21 and -DskipTests. Source, XML, catalogue, manual and Allure mapping verified statically. No tests executed. Live selector behavior, date fixtures, report layouts and cleanup remain unverified.

2026-12-19 | Demo Public focused sales retest at 090ac5b9 plus local fixes. 13 unique methods, then 6 and 2 targeted retries. Latest 9 passed, 4 failed, none broken. SL-GAP-14/15/16 cancel disabled without file; 08 saved dealerPhone matched UI but zero rows, filter source unresolved. All three branches cleaned and deleted. See target/ui/gap13-1345/review.html.
