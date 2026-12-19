# Sales work paused by owner, 2026-12-18 23:37 local

HEAD 9cc0ad07239538086520e1f1885582ecf5f8eb39. No commit, push, baseline advance or application change. No new Studio TestNG methods or catalog entries. The internal review XML selects existing tests only. Do not resume automatically.

## Live state

- Demo Public invoice-133452 previously completed 35 passed, 1 failed and cleaned.
- module-143017 had 58 passed, 10 failed, 173 skipped. Network failures interrupted coverage. Owned settings restored and recovery confirmed data cleanup and branch deletion in target/cleanup/f0f23eaa-ba81-41dd-9377-92d3f8f185d4/summary.json.
- module-160420 interrupted. Partial Allure counts 102 passed, 11 failed, 8 broken, 1 skipped. Five remaining records recovered and branch deletion confirmed in target/cleanup/1e02b80b-652d-49b4-84a2-63bd8afc6315/summary.json (locate by prefix 1e02b80b).
- module-220609 stopped at owner request. The non-Studio child had no active cooperative stop property. Its process tree was terminated during cleanup. No Java or ChromeDriver remained. Last runner progress 99 passed, 10 failed, 31 skipped. Allure includes configuration errors. No final completion. 630 successful removal events do not establish branch cleanup. Preserve target/ui/module-220609, its branch-lifecycle-source.json and all fixture journals. If authorized later, use the existing locked recovery flow for this exact owned branch before any more live work. No other branches.

## Deliverables and limits

- UiScanner and UiScanCommand, render_ui_scan.py and audit_sales_locators.py. Ten routes sampled. 61 controls matched in three sessions. Conditional and post-save coverage incomplete.
- docs/sales/manual-sales-ar.json contains 72 draft mappings to existing methods. scripts/sales_run_review.py built outputs/ui-sales/Sales-Manual.xlsx and coverage.json BEFORE the last run and recovery. These are interim snapshots, not final evidence. No manual execution claimed.
- BranchesDashboardContentTest and BranchesDashboardPage changed to preserve owned names and await series. Compile succeeded. The dashboard still failed to display expected records. No new tests registered in Studio. No final offline gate after latest edits.
- M-02 accepted 6+6 against stock 10 under Error policy. Also observed quotation lookup, credit, price, advance and report discrepancies. See raw evidence. No root cause assumed.


Offline review resumed only. See sales-gaps-v1.html and sales-gaps-v1.json. Recovery remains pending. No live access or automation changes.


2026-12-19 | Owner authorized recovery only for module-220609 and non-saving Demo Public sales inspection. Five pending records cleaned, branch deletion confirmed by target/cleanup/eb662548-2267-4d2a-95ac-7bcac9b9c5f0/summary.json and DELETED state. No tests executed. Supersedes the earlier recovery-pending note. Sales review v2 supersedes v1. Automation awaits explicit approval.


2026-12-19 | Sales SL-GAP-01 through SL-GAP-38 implemented, owner-approved v2. 34 sales, 2 POS and 2 POS bulk previews under accounting. 38 unique methods added to regression, ERP catalogue 1557, HR unchanged at 154. Compiled offline with Java 21 and -DskipTests. Source, XML, catalogue, manual and Allure mapping verified statically. No tests executed. Live selector behavior, date fixtures, report layouts and cleanup remain unverified. Supersedes the pending implementation approval only.


2026-12-19 | Owner authorized Demo Public SL-GAP-01 through 38 only, including cleanup. At 090ac5b9, update interrupted after 14 completed results, recovered 32 records and deleted branch. Remaining 24 completed on fresh branch, cleaned and deleted. 25 passed, 5 failed, 8 broken. See target/ui/sales38-1219-1256/results.html. No additional runs authorized.

Evidence review at 090ac5b9, no rerun. SL-GAP-10/28 printed item tax zero vs movement tax 15/30, net includes tax. Compare persisted line and header before assigning cause. SL-GAP-03..06 do not record the close iteration. See target/ui/sales38-1219-1256/review.html.

2026-12-19 | Demo Public focused sales retest at 090ac5b9 plus local fixes. 13 unique methods, then 6 and 2 targeted retries. Latest 9 passed, 4 failed, none broken. SL-GAP-14/15/16 cancel disabled without file; 08 saved dealerPhone matched UI but zero rows, filter source unresolved. All three branches cleaned and deleted. See target/ui/gap13-1345/review.html.
