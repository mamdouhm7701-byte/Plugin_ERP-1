# Sales automation

## Concrete reservations and delivery tracking (Azure 8630)

Use the [eleven-case screen suite](../../src/test/resources/suites/business/concrete/concrete-reservation-delivery-testng.xml) or [only the four new filter cases](../../src/test/resources/suites/business/concrete/reviews/reservation-filters-8630-testng.xml) through the Business runner on Concrete / NetBased. The screen suite is exclusive and belongs to Concrete All and Regression. The [Arabic guide](../testing/CONCRETE_RESERVATIONS_8630_AR.html) maps the eleven IDs to automation. Cases 01 through 07 passed on Test in visit-04 and cases 08 through 11 passed separately in visit-05. Keep the requested Test setup to one worker, retained data and no mail. Other runs inherit their normal cleanup choice.

Case 10 requires editable transaction dates and two open days. The captured date-range widget provides no clear action. After verifying the booking-only and combined requests, the automation reopens the form and sets the same delivery day alone. Direct in-place removal of the booking range remains a manual check.

The Test client exposes `concreteReservationsReport` under `concrete-reports`. This is separate from `reservationReport` and the historical progress report. The checks use the native reservation and delivery forms, owned project and cement records, saved line and source identities, stock deltas and the displayed report row. See [coverage and limitations](../project/TEST_COVERAGE.md#concrete-reservation-delivery-8630).

Run `mvn -DExecutionType=LocalHeadless -Dsurefire.suiteXmlFiles=src/test/resources/sales-testng.xml test`.

The new suite covers invoice, quotation, sales order, free return, linked return, sales list, arithmetic and fixture cleanup. The original SalesInvoiceTestCases, InvoiceTest and InvoiceListTestCases entry points are also migrated to owned fixtures. Their names and data-provider signatures are retained. Equivalent compatibility cases stay outside the main suite to avoid duplicate runs; use additional/legacy/sales-compatibility-testng.xml to run them separately.

## Business contracts

- Sales orders neither reserve nor deduct inventory. Credit orders do not change the customer balance. Cash orders record the customer advance.
- Linked returns cannot exceed the original sold quantity. Free returns are allowed without a source invoice.
- Saved sales invoices are immutable: no quantity/price edit and no invoice delete action. This rule applies to the normal sales invoice only; quotation, sales order and return allow edits/deletion. POS and restaurant invoices have separate behavior and are outside this core suite.
- Invoices reduce stock; returns restore it. Other owned stores remain unchanged.
- Customer signed balance is debit minus credit, including previous balances.

## Data and cleanup

Each page group reuses its owned QA-SL stores, store accounts, units and main category. Each scenario creates independent items, item categories, customers/accounts, agents, banks/safes/payment methods and their accounts, price lists and documents, so balances and list filters cannot leak between cases. API fixtures are arranged before opening the screen; document entry and save use native UI interactions through SalesModulePage and its typed POMs. Read-only Vue state and API readback verify the actual persisted result. No existing customer's name, barcode, store ID, tenant ID or default payment method is assumed. Group boundaries and regression checks are documented in [Page fixture lifecycle](../testing/PAGE_FIXTURE_LIFECYCLE.md).

Cleanup runs after the page group (`@AfterClass(alwaysRun=true)`), including failed cases. After each case, the harness captures requests/evidence and closes auxiliary report windows without deleting data. Interrupted requests are recovered before the next case starts. Only recorded owned IDs are deleted, in reverse dependency order. Owned stores are temporarily linked to the active branch; cleanup removes only those membership IDs while preserving existing links. Never run concurrent mutating suites against the same branch. The harness checks the current origin and branch before each fixture request. Explicit deletion cases still exercise their own document's delete behavior during the case.

Durable journals are in `target/sales-fixtures` and `target/sales-attempts`. Interrupted create responses are resolved before deleting parents. If cleanup cannot establish ownership or a dependent delete fails, it retains the related records and reports the journal rather than deleting broadly. Recovery entry point: `Invoice.SalesFixtureRecovery <journal-suffix>` using the compiled test classpath and the same application/branch configuration.

Tax arithmetic has explicit independent examples for inclusive/exclusive VAT, rounding and discounts. These are calculator tests; they do not claim that taxable invoice UI configurations have been exercised. Baseline UI scenarios use their own non-taxable item and customer. Customer fixtures enable the actual quotation/salesReturn/cashSales/creditSales/salesOrder capabilities and read them back before entering the screen.

## Scope limits

The core sales menu has four document types and the sales list. POS, e-invoice submission, messaging and sales dashboards are outside this suite. Export checks observe actual generated files and verify signatures. For quotation/order/return, delete lifecycle checks use the API because the current sales list does not expose a delete action. Normal invoice cases verify that edit/delete actions are unavailable. Privileged fixture cleanup removes only generated records; it is not treated as a normal invoice business action.

Execution evidence and remaining failures are recorded separately in `target/sales-validation-summary.md`. A written case is not a passing execution.

Latest verified execution snapshot: [VALIDATION.md](VALIDATION.md). The snapshot aggregates the latest result for each declared invocation; historical attempts remain separate.

## Read-only sales inventory

Run SuiteSupport.UiScanCommand twice with the Maven test classpath, Cloud Demo,
-DExecutionType=LocalHeadless and -Dbranch.profile=demo-public-reference.
The reference checks the origin. Each session pins the current PUBLIC branch
and uses the existing ERP lock. Use the same branch and permissions for both runs.
The scanner opens ten sales routes, available search lists, item pickers, list
filters, POS invoices and the bulk date picker. It sends Escape without selecting
records. No suite registration or save operation is involved.

Run python scripts/render_ui_scan.py with optional older and newer session
folder names under target/ui/sales. The default selects the last two complete
directories. Keep outputs/ui-sales local. sales.json and sales.html cover the
comparison. verified-controls.json narrows candidates to visible controls with
a non-positional CSS selector and an independently unique matching signature.
Do not equate matching positions with stable identity. Dynamic option snapshots
only include visible expansion controls, listboxes and options. Recheck after
permission, data, layout or release changes.

UiScanner.capture(driver) reads the current document. SVG descendants, frame
contents and shadow trees are excluded. CSS visibility is not hit testing.
Samples are timed. The dashboard heading does not establish chart accuracy.
Financial and cleanup evidence comes from the separate invoice suite.


Current review: [Sales manual and locator review v2](sales-gaps-v2.html) and [canonical data](sales-gaps-v2.json). The 38 proposals are not implemented or executed.


[Implemented cases and method mapping](automation-v2.html) · [Approval](APPROVAL.md). 2026-12-19 | Sales SL-GAP-01 through SL-GAP-38 implemented, owner-approved v2. 34 sales, 2 POS and 2 POS bulk previews under accounting. 38 unique methods added to regression, ERP catalogue 1557, HR unchanged at 154. Compiled offline with Java 21 and -DskipTests. Source, XML, catalogue, manual and Allure mapping verified statically. No tests executed. Live selector behavior, date fixtures, report layouts and cleanup remain unverified.

### Reusable Selenium checkpoints

From repository root with JDK 21, the existing local Maven cache, PowerShell and
Python 3.10+, run `./scripts/scan_posting.ps1` for offline reuse. Add `-Refresh`
only for authorized Test / TestURL Public posting execution. Defaults are two independent
sessions per inventory method using the existing sales posting XML, transaction
discount, net tax, no additional tax, default sales/purchase balance updates,
one headless worker, mail disabled. Use `-Inventory CONTINUOUS -Sessions 1`
to fill a single missing run. An unsuccessful run requires cleanup review before
retry. The fixture restores accounting bindings and verifies voucher cancellation
before deleting its owned voucher. No new test or manual case is registered.

The posting launcher keeps the owned sales control pair, then processes other
observed choices inside the same isolated accounting scope. Shortage, overflow
and payroll are inspection-only. No HR login or closed stocktaking is required.
Use `-Kinds SalesOrder` to restrict additional documents. This still runs the
sales control. A paid sales order uses a 100 advance. Review the per-document
JSON and HTML generated by `python scripts/posting_results.py` separately from
TestNG, which only reports the existing case. A failed run remains failed even
when subsequent scoped recovery deletes its branch. Never infer a successful
posting from a visible option or a generic success dialog.

For other authorized screens, `./scripts/scan_posting.ps1 -Refresh -Plan routes.json`
uses the existing locked UiScanCommand instead of the posting suite. Supply a
JSON array with one object per screen: route (existing linked hash path without
#/) and ready (verified, unique visible CSS selector). Only navigation occurs.
This path is limited to the Cloud Demo Public profile. For interactive flows call
`UiScanner.checkpoint(driver, screen, state)` inside the existing fixture owner
with ERP_UI_SCAN set to a fresh UUID per session. Set ERP_UI_ROLE and ERP_UI_VERSION
to non-sensitive verified labels or leave unknown. Never supply credentials.
Use the authorized activity's normal launcher and policies. Avoid overlapping runs.

Raw checkpoints are staged under target/ui/archive and copied to ignored
.ui-archive on rendering. Keep these local as DOM labels may contain business
data. Run `python scripts/ui_archive.py UUID1 UUID2` for a specific comparison.
Reports are keyed by source and evidence content. Reuse is historical, not a
claim of current UI freshness. Check exit and cleanup separately for each run.
Branch and inventory can vary together, so differences do not establish causality.
Unique CSS is checked against the actual DOM node. Stable anchored matches require
the same selector and captured identity in both snapshots. Positional matches are
weaker. Dynamic means observed presence, identity or control-state change at the
sampled checkpoints, not every DOM mutation. Frames, shadow roots and SVG children
are not traversed.

## Concrete UI scan (2026-12-20)

Cloud Demo, periodic inventory, transaction discount, net-based tax. No sales or inventory documents saved. Six completed sessions plus one interrupted attempt. All four owned branches were confirmed deleted. Local evidence lives under `target/ui/sales` and `target/ui/concrete`. Session IDs are recorded in `docs/project/SYNC_STATE.json`.

Use `python scripts/render_ui_scan.py` to rebuild `outputs/ui-sales/sales.html`, `sales.json` and `verified-controls.json` from local paired captures. The activity and section filters separate 10 earlier PUBLIC screens from 30 CONCRETE screens (11 sales, 10 warehouse, 7 concrete, 2 reports). The four operational report tabs cover cars, drivers, customer projects and reservations. Analytical reports were captured at page level. Candidate selectors are evidence of matching fingerprints, not verified business behavior.

Concrete delivery exposes reservations. The concrete invoice and concrete under-review forms expose delivery selection. Sales order and generic under-review links were absent from the observed menu. The reservation date button showed a prompt in one settled capture and the scan date in the other. Verify initialization timing before relying on that label.

For separately authorized live work only, `SuiteSupport.UiScanCommand --owned-concrete` uses the Cloud Demo public login reference, creates a temporary concrete branch, verifies it, runs two browser sessions under the existing lock and invokes owned cleanup. The optional `--owned-concrete-lists` mode covers list routes only. Do not run both for a normal full refresh.


### 2026-12-21 Concrete block UI scan

UiScanCommand --owned-concrete-block uses the existing Cloud Demo scanner lock and a temporary Concrete branch with OwnedBranchOptions. It requires explicit live authorization. The report separates Concrete with block enabled from ordinary Concrete. The exchange source picker appeared in both concrete billing forms. The exchange order showed customer and mix fields. The 83 navigation links were unchanged. No business documents were saved. A scan does not prove document behavior.

For separately authorized CarShowroom work, `SuiteSupport.UiScanCommand --owned-carshowroom` creates an isolated Cloud Demo showroom branch, verifies it, runs two browser sessions under the existing lock and keeps the branch, data and settings. It opens the live menu routes plus car-colors, cars-types, taxs and cars, probes available filters, new-form dialogs, comboboxes and report tabs, then sends Escape without saving. Direct routes without a menu link are recorded. Branch identity without credentials is written under `target/ui/car-showroom`. Cleanup is not part of this command.

### 2026-12-24 Public remainder UI scan

`SuiteSupport.UiScanCommand --public-remainder` completes the Cloud Demo Public activity scan on the post-login Public branch. It reuses the live-menu capture used for CarShowroom, skips the ten earlier Public sales routes and the six purchase routes already scanned, and keeps existing data. Two read-only sessions cover home, basic data, warehouse, finance, accounts, settings and the remaining report catalogues. Direct `#/analytical-reports` is recorded when the menu link is absent. Rebuild `outputs/ui-sales/sales.html` with `python scripts/render_ui_scan.py`. A scan does not prove document or report-content behavior.

Manual match 2026-12-24 kept existing cases and restored 26 reserved catalogue rows for Public screens that had no visible row in the 1,519 catalogue: home, branch/user/sales dashboards, company settings, subscription data, branch settings and closing-voucher preview. No new ID was added after ERP-1808. Catalogue is 1,545 cases, all still not manually executed. See [Public activity manual cases](../testing/PUBLIC_ACTIVITY_MANUAL_TEST_CASES_AR.md).

Automation comparison 2026-12-24 found existing methods for all 26 restored rows in the current module suites, regression and catalog.json. No duplicate automation was added and the methods were not run.

Catalogue follow-up 2026-12-25 restored 72 reserved rows omitted from the 1,545 snapshot for sales list, sales create, receipts/payments reopen, selected reports, bulk preview, transfer acceptance and customer permissions. ERP-1809 and ERP-1810 were added for sales-dashboard sort and refresh. Existing automation was mapped onto ERP-1760, ERP-1762, ERP-1713, ERP-1714, ERP-1716 and ERP-1717. ERP-1715 remains manual-only. Catalogue is 1,619 cases, all still not manually executed. No live suite was run.

### 2026-12-24 Activity report catalogue scan

`SuiteSupport.UiScanCommand --activity-reports` inventories report catalogues on Cloud Demo for Public, Restaurant, Construction, Concrete and CarShowroom. Public uses the post-login Public branch. CarShowroom reuses preserved branch `6699cb08b58e1a2d`. Restaurant, Construction and Concrete fall back to owned NetBased branches when the stored reference branch cannot be selected, then delete those owned branches. Each activity runs two read-only sessions. The scanner opens catalogue routes and report tabs, records filters and preview buttons, and does not click preview or save. Direct route access is recorded separately from menu presence. Rebuild `outputs/ui-reports/reports.json` and `reports.html` with `python scripts/render_activity_reports.py`. Catalogue presence does not qualify report content.

Manual match 2026-12-24 kept existing report cases and added only scan gaps. Deferred commission reports were not added. Reserved analytical rows ERP-1442, ERP-1443, ERP-1448, ERP-1449, ERP-1455 and ERP-1456 were restored, and ERP-1801..ERP-1808 were added. Catalogue is 1,519 cases, all still not manually executed. See [activity report manual cases](../testing/ACTIVITY_REPORTS_MANUAL_TEST_CASES_AR.md).

Offline automation 2026-12-24 maps ERP-1801..ERP-1808 to exclusive `CoverageTest.ActivityReportCatalogueTest`. The restored analytical rows keep their existing methods. The new class records the current branch only and does not preview report content. Live Cloud Demo recording on the post-login Public branch passed ERP-1801, ERP-1802, ERP-1803, ERP-1804, ERP-1805 and ERP-1808. ERP-1806 and ERP-1807 were not run because no selectable Restaurant or Concrete branch was available without creating or recovering data. Manual cases remain unexecuted.
