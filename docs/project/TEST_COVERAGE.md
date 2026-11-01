# Test coverage and evidence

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
| [hr-review-testng.xml](../../src/test/resources/hr-review-testng.xml) | Composes 14 targeted HR suite files. |
| [hr-regression-testng.xml](../../src/test/resources/hr-regression-testng.xml) | Composes HR review and HR E2E; separate from ordinary ERP regression. |
| [hr-e2e-testng.xml](../../src/test/resources/hr-e2e-testng.xml) | Two explicit class entries; parameterized/resolved cases are not inferred from this count. |
| [hr-adjustment-calculation-testng.xml](../../src/test/resources/hr-adjustment-calculation-testng.xml) | Pre-existing untracked targeted suite selecting three new adjustment methods, parameterized for earning/deduction; its runner also remains untracked. Reviewed statically; no run/approval inferred. |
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
