# Project knowledge changelog

### 2027-01-01 — Sprint run files

Added `suites/sprints/sprint-30-testng.xml` and `SprintMatrixListener`. One selection in Studio or GitHub (Custom XML, `sprint-30-testng.xml`) runs three rounds on separate owned branches: Public (8503, 8625, 8637, 8653), Concrete (8630, 8633) and Concrete block mode (8637). Each round reuses the card suite files, runs with one browser and honours the keep-data option. The sprint folder stays out of the ordinary suite catalogue, level suites and regression.

For a new sprint, copy the file, rename the suite and edit the rounds. Each `<test>` sets `activity`, `discount`, `tax`, `stocktaking` and a comma-separated `suites` list.

Verification: offline CI verify passed (1818 tests, Windows only). A local Windows Chrome run on Test with data kept and mail off completed all three rounds: 87 passed, 3 failed, 0 skipped. Failures: `CAL_09` customer with app settings was not deleted, `CAL_12` store lookup returned HTTP 400, and the known 8625 net after clearing all lines (`clearAllWithDiscountLeavesZeroNet`). The first two are not yet classified. An earlier attempt was stopped because Test had no 2027 fiscal year; the owner opened it. GitHub and Cloud runs are not verified.

### 2026-12-31 — Sprint 30 cards join the Cloud selections

Owner decision: the Sprint 30 cards are approved for the Cloud release. The customer app link (8503, 13 cases) and financial period closure (8653, 6 methods with 7 rows each) are now ordinary screens in Studio, their module suites and regression (ERP catalog 1524 → 1543). Cards 8630, 8633 and 8637 (including 8666) were already there. Card 8625 was merged from `feature/8625-sales-return-selection`, which brings the combined ERP catalog to 1550.

`ClosedPeriod` no longer requires the Test environment. The owned-branch, origin and restore checks stay. The 8653 suite moved out of `reviews/`; its old path resolves through `path-aliases.json`. It is limited to Public, the only activity it was qualified on. `AdditionClosedPeriodTest` extends `StoreScenarioTest` directly, so regression does not repeat the 15 `SM_` cases. Offline checks only; neither card has been run on Cloud yet.
### 2026-12-31 — Azure 8625 sales return line selection

Added seven automated cases and twelve Arabic manual cases for choosing lines on a linked sales return. Owner decision: the suite joins Studio, the sales module suite and regression because the feature is approved for the cloud release (ERP catalog 1524 → 1531). RS-06 stays a known failure until the negative net after clearing all lines is fixed. Run on Test only.

### 2026-12-31 — Regression de-duplication and business matrix suite removal

Owner decision: the 15 inherited `SM_` store cases now run only on the movement screen classes. They moved from `StoreScenarioTest` to `StoreMovementScreenTest`, so the report-content, code-filter and end-to-end classes no longer repeat them (75 cases; ERP catalog 1599 → 1524). Removed `regression-business-matrix-testng.xml`, its IntelliJ entry, Studio description and guide. The shared matrix engine stays because other runners use it. Offline checks only; no live ERP run.

### 2026-12-30 — Azure 8637 block completion

Test results: Public 6/6, Concrete 6/6, block 5/6 (18 executions, 17 passed). The block default-destination case (ERP-1467, task 8666) fails: the destination type stayed empty on a loaded form in 2 of 4 observations. Mix fields (ERP-1792) and missing-customer rejection (ERP-1466) pass. The rejection check now selects customers explicitly and expects the field message «العملاء مطلوب»; the earlier «يجب اختيار عميل» expectation did not match the screen. The default case creates its warehouse before opening the form. Evidence: docs/testing/evidence/block-default-8666-20261230.png. Nothing was written to Azure.

### 2026-12-30 — Azure 8653

Visit 4 completed on Test with 18 passes and 24 failures. Updated the receipt permission and rejection checks locally. All 29 focused offline tests passed. Paused before further live work at the owner's request.

Added six manual cases, Arabic report descriptions, a scoped TestNG review and closed-period handling in the owned branch settings journal. Verified the sales roles and inclusive dates across two runs following an initial setup failure. Test connectivity interrupted qualification of the remaining five modules. See [test coverage](TEST_COVERAGE.md). The historical baseline is unchanged.

### 2026-12-30 — Azure 8633 failed-case replay

The free-lock check and the original failed-method selection limited Test/TestURL to ERP-1980, ERP-1983 and ERP-1984. All three passed on one fresh retained Concrete branch. The branch ownership record and branch-cleanup.json agree on retention. Updated the Arabic result badges while preserving the original outcomes. No test changes or baseline movement.

### 2026-12-30 — Azure 8633

Added six Arabic car maintenance cases and a Concrete-only Selenium suite, with date/time selection, checked-state persistence, month boundaries, editing, incomplete input, isolation and limited car access. Preserved the first live result (3 passed, 3 test failures, 0 skipped) and retained the branch and data. No successful second launch. Focused contracts passed 16/16. Python and Node workflow checks passed. Full local CI was interrupted on stop. See TEST_COVERAGE.md. No baseline movement.

2026-12-30 — [Reservation filters 8630](TEST_COVERAGE.md#concrete-reservation-delivery-8630) adds automation for 08 through 11, including explicit request and report checks. The screen, Concrete All and Regression selections include all 11. The focused selection passed all four cases on Test in visit-05. The branch was retained. All eleven IDs now have passing evidence across visits 04 and 05.

2026-12-30 — [Concrete delivery tracking 8630](TEST_COVERAGE.md#concrete-reservation-delivery-8630) adds 11 Arabic manual cases and 7 exclusive automated cases to the screen, Concrete and regression selections. After the owner confirmed that both dates belong on the form, CR-8630-01 now verifies independent expiry and delivery persistence. The manual ID survives the method rename. All seven cases passed on Test in visit-04 with the branch retained.

2026-12-30 — Repaired E2E supply-chain item selection, POS and restaurant draft preparation, exact stock readback and treasury save-and-print matching. Added tenant-specific GitHub HR origin configuration and offline checks. All 20 selected invocations passed in the [local replay](TEST_COVERAGE.md#restaurant-e2e-replay-of-github-run-52806645532). No remote changes.

2026-12-30 — Recorded the isolated Test restaurant verification on dbfd7bfe. Captured the exact type strings from the board, empty type headers, and the hidden completed search control. The [frontend handoff](../testing/KITCHEN_BOARD_FRONTEND.md) now distinguishes live evidence from the retained renderer.

2026-12-30 — Reviewed Test kitchen run 52750514745 on ef21f808. Added one guarded reopen for a new empty table draft missing both defaults after confirming the branch store and customer. No retry is permitted after a save attempt. Two focused offline contracts passed. See the [frontend handoff](../testing/KITCHEN_BOARD_FRONTEND.md) for the hidden search and blank type header.

2026-12-30 — Corrected the kitchen draft regression in 39018257 identified by [run 52746434117](TEST_COVERAGE.md#kitchen-draft-regression-on-2026-12-30). Internal orders can inherit the line store at hold time. Verify the actual submitted store after recording the save. Two focused offline checks passed.

2026-12-30 — Reviewed the five kitchen failures from run 52738355434 on main@406ce08b. Scoped completion to the active checkbox on the identified card, checked draft and line stores before hold, and surfaced rejected holds without resubmission. Type assertions check the header. A hidden completed-search toolbar now produces a specific failure. Five new offline contracts passed. See [kitchen evidence](TEST_COVERAGE.md#kitchen-board-follow-up-on-2026-12-30) for application gaps.

2026-12-30 — Corrected the kitchen notes case after the owner identified the item note in the screenshot. Enter a distinct line note, check the submitted line and kitchen data, and match the displayed note below that item in both layouts. Retained the test method ID and updated its Allure steps.

2026-12-30 — Kitchen board automation after GitHub run 52535203497. Internal orders use table hold. External and delivery orders use the owned payment method with open-order readback. Restaurant catalog selection handles a lost category before adding the item. Board checks and completion reveal horizontally clipped cards. Completed invoice lookup and reopening match the exact code column. Updated the four affected Allure instructions and added offline regression checks.

2026-12-29 — Fixed combined ERP screen retention after GitHub run 52526129538 rejected three kitchen XML paths before dispatching tests. Studio accepts the same pipe-separated paths for local and GitHub runs. Added offline regression coverage for planning, cleanup defaults, retention, duplicate paths and invalid combinations.

2026-12-29 — Ordinary Test branch review. Extended the Arabic manual catalogue, added retained-only TestNG selections for the five ERP activities and a standalone Arabic review page. Matched the cost policy to the selected label and stored form code even when the field has no visible search input. Added case descriptions for the eight review methods. All 1,777 Maven CI tests and Spotless passed in a separate local Windows build. Nine Python checks and 31 Node tests passed. No hosted CI was triggered.

2026-12-31 The ERP live GitHub workflow accepts a `product` input (Plugin or Hesba). Hesba reads `ERP_HESBA_URL`, `ERP_HESBA_USERNAME`, `ERP_HESBA_PASSWORD` and the optional `ERP_HESBA_HR_WORKSPACE_URL` from the selected `Test` or `Cloud` environment, derives the `HesbaTestURL`/`Hesba` target itself, and requires direct sales and purchases. Studio dispatches Hesba only to a branch whose workflow has this input. Offline contracts only; no Hesba run was triggered on GitHub.

2026-12-29 Three independent Plugin Test / Public HR home navigation runs passed both cases each. The three owned branches were retained as requested. No live run reproduced the entry stall or exercised the recovery click. See hrLiveNavigation_20261229 in SYNC_STATE.json.

2026-12-28 Extended HR startup recovery to cover a click that opens no window, a disappearing popup and a stalled same-tab handoff. Added offline browser simulations in HrWorkspaceEntryTest. Existing origin, branch and fixture checks remain in force.

2026-12-28 Added Hesba product scope. A run whose URL is on hesbaksa.com omits the cases listed in `src/test/resources/suites/hesba-hidden.json` and records them as not applicable. Studio has a Plugin/Hesba choice and a `HesbaTestURL` test target. A live Smoke on the Hesba test host with cleanup disabled then exposed two Hesba UI differences, now handled: the home dashboard greets the user instead of carrying the home page title, and screens render no `content-header-title` (`ScreenPage.open` relies on route readiness there). The first full round stopped at the licensed store limit; after the limit was raised, and after the Hesba POS "invoice details" switch (no icon, different input markup) was handled, the Smoke finished with all 11 ERP cases passed. The 2 HR companion cases did not run because the Hesba test tenant is not subscribed to HR. Branches and data were retained.

2026-12-27 Enabled optional retention for the isolated Cost V2 catalog and supported GitHub suites, including secondary branch isolation.

2026-12-27 Added optional owned fixture retention in Studio and GitHub Actions. Improved HR branch selection, worker-store isolation and retention reporting. The exchange-order read-only comparison matched the two original journals in about five seconds.

2026-12-27 Extended optional cleanup to all visible local Studio suites. Preserved HR records and journals when disabled. The catalog contract checks default, disabled and explicitly enabled cleanup without running any selected suite.

2026-12-26 Removed the separate wheel and pointer actions from HR branch selection. Added offline coverage for hidden, unique and ambiguous branch options. The previous Demo run and its recovery records remain unchanged.

2026-12-25 Fixed Smoke cleanup-off so retained worker-store journals no longer fail class release or block the next class. The next class opens a fresh store scope, leftover stores stay on the run branch, and end-of-run retention can finish as `RETAINED_BY_USER`. Cleanup-on reuse is unchanged. Focused offline tests passed 34/0; local Maven CI `-Pci verify` passed 1759 tests with 0 failures. The earlier Cloud/Demo live Smoke with cleanup off was not rerun. Baseline was not advanced.

2026-12-25 Added optional Smoke-only cleanup. Studio local Smoke defaults `Clean up test data` on. Turning it off keeps owned fixtures, worker stores and the run branch, records `RETAINED_BY_USER`, and still closes browsers, releases locks and writes reports. Other levels ignore the setting. Offline contracts cover default cleanup, Smoke on/off, Sanity isolation, stop-only interruption and retained-branch hold rules. Local Maven CI `-Pci verify` passed 1757 tests with 0 failures; Spotless and maintainability checks passed. No live Smoke run. Baseline was not advanced.

2026-12-25 Restored 72 reserved Public catalogue rows omitted from the 1,545 snapshot and added ERP-1809 and ERP-1810 for sales-dashboard sort and refresh. Mapped existing automation onto ERP-1760, ERP-1762, ERP-1713, ERP-1714, ERP-1716 and ERP-1717. ERP-1715 stays manual-only. Catalogue is 1,619 cases, all still not manually executed. A full suite rebuild was not used. No live suite was run. Baseline was not advanced.

2026-12-24 Compared the 26 restored Public manual rows with existing automation. All 26 already have source methods, module suites, regression includes and catalog.json entries. No duplicate class or method was added, no suite sharing was changed, and no live suite was run. Manual cases remain unexecuted. Baseline was not advanced.

2026-12-24 Compared the Public remainder UI scan with the Arabic manual catalogue. Existing cases were kept. Restored 26 reserved rows omitted from the 1,519 snapshot for home, branch/user/sales dashboards, company settings, subscription data, branch settings and closing-voucher preview. No new ID was added after ERP-1808. Catalogue is 1,545 cases, all still not manually executed. A full suite rebuild was not used. Scanner observations were not treated as execution. Baseline was not advanced.

2026-12-24 Cloud Demo Public remainder UI scan on post-login branch 1566ec4cb8a6c488. Two read-only sessions opened 57 previously unscanned screens from home and basic data through warehouse, finance, accounts, settings and remaining report catalogues. The ten earlier Public sales screens and six purchase screens were skipped. `#/analytical-reports` had no menu link and redirected. Settled locators were unique; the Public report now has 67 screens. Existing data was not cleaned. Reports: outputs/ui-sales/sales.html. Baseline was not advanced.

2026-12-24 Live Cloud Demo run of the eight activity-report recording methods, without creating or deleting branches or business data. On the post-login Public branch, ERP-1801, ERP-1802, ERP-1803, ERP-1804, ERP-1805 and ERP-1808 passed as recordings; ERP-1806 and ERP-1807 skipped because that branch is not Restaurant or Concrete. Public showed no concrete-report menu links. Direct `#/concrete-reports` stayed on that route and listed car, driver, customer-project and reservation tabs. `#/analytical-reports` redirected to `#` with an empty heading. Loyalty, restaurant-discount and table-QR tabs were present and were not previewed. Restaurant and Concrete reference branches, and the one clear retained Restaurant branch, could not be selected, so ERP-1806 and ERP-1807 were not run. The two retained Cloud Concrete branches remain held by pending recovery and were not reused. The preserved CarShowroom branch could still be selected and was left in place. The six analytical content methods were not run because they create owned documents. Manual cases remain unexecuted. Baseline was not advanced. Evidence: target/activity-report-cases-20261224.

2026-12-24 Added offline automation for activity-report cases ERP-1801..ERP-1808 in exclusive `CoverageTest.ActivityReportCatalogueTest`. The six restored analytical rows keep their existing methods. Recording does not preview report content, and a single run does not compare five activities. No live suite was run and no manual case was marked executed. Baseline was not advanced.

2026-12-24 Compared the activity report scan with the Arabic manual catalogue. Existing report cases were kept. Deferred commission reports were not added. Restored missing analytical catalogue rows ERP-1442, ERP-1443, ERP-1448, ERP-1449, ERP-1455 and ERP-1456, and added ERP-1801..ERP-1808 for scan gaps. Catalogue is 1,519 cases, all still not manually executed. A full suite rebuild was not used, so 279 currently selected methods that are absent from the 1,505 snapshot were left unchanged. Baseline was not advanced.

2026-12-24 Cloud Demo activity report catalogue scan covered Public, Restaurant, Construction, Concrete and CarShowroom with two read-only sessions each. All five activities showed the same 78 report tabs. Concrete alone exposed concrete-report menu links. Direct opening still listed concrete operational tabs on the other activities. Analytical concrete reports opened with no tabs or preview buttons. Owned Restaurant, Construction and Concrete branches were deleted; the preserved CarShowroom branch was kept. Inventory: outputs/ui-reports/reports.html. Baseline was not advanced.

2026-12-24 Live Cloud Demo run of only the six new CarShowroom methods on preserved branch 6699cb08b58e1a2d, without cleanup. Eight invocations passed. CS-CARS-002 failed because the code field was not detected immediately after جديد, while the failure screenshot shows that form and field. The cars menu link and the purchase/balance report tabs were recorded absent. Manual cases remain unexecuted. Baseline was not advanced. Evidence: target/carshowroom-new-cases-20261224.

2026-12-24 Added offline CarShowroom automation for the six previously manual cases CS-DOC-003, CS-CARS-002, CS-MENU-002, CS-RPT-002, CS-POS-001 and CS-DOC-004. Existing showroom classes and exclusive scheduling were reused. No live suite was run and no case was marked executed. Baseline was not advanced.

2026-12-24 Compared the CarShowroom UI scan with the Arabic manual package and catalogue. Existing CS cases were kept. Added CS-DOC-003, CS-CARS-002, CS-MENU-002, CS-RPT-002, CS-POS-001 and CS-DOC-004, restored reserved catalogue rows ERP-1366..ERP-1463, and added ERP-1793..ERP-1800. Catalogue is 1,505 cases, all still not manually executed. Baseline was not advanced.

2026-12-24 Cloud Demo CarShowroom UI scan on isolated branch 6699cb08b58e1a2d. Two Selenium sessions covered 76 screens, including direct cars-types, taxs and cars. Settled locators were unique; 586 verified control candidates. Branch, data and settings were preserved. Reports: outputs/ui-sales/sales.html and sales.json. Baseline was not advanced.

2026-12-23 Follow-up Cloud Demo conversion experiment booked matching inventory openings on INVCONV-1223-Y, unposted, converted, and reposted. Continuous journals and balances matched native continuous branch INVCONV-1223-YC for the compared documents. Exchange posting currently returned no transactions on both new branches. S4 stock difference was rechecked. Report: INVCONV_Conversion_Followup_Report_AR.html. Main branch stayed Periodic/Public. Baseline was not advanced.

2026-12-23 Cloud Demo live experiment converted Public periodic branches to continuous inventory on new branches INVCONV-1223-S1 through S5 only. Main branch stayed Periodic/Public. Evidence and the Arabic client report are in INVCONV_Inventory_Conversion_Report_AR.html. Opening quantity did not create inventory GL. Conversion after posting did not rewrite historical journals. Unpost, convert, and repost rebuilt continuous journals on S4. Fiscal-year close was not executed. Analysis baseline was not advanced.

2026-12-22 Documented 52 Allure scenarios. Preserved all 1,562 Regression selections and isolated 26 concrete review methods from 23 inherited methods already covered by their source suites. Extracted DOM capture and reused the manufacturing ingredient builder.

2026-12-22 Consolidation from b8159189 and upstream main da682bfb covers concrete and block manuals, posting automation, scanner updates, manufacturing cost checks and reporting. Offline verification only.

2026-12-20 Updated the 1,415-case manual catalog with 33 concrete cases across 30 screens. Verified HTML filters and preserved Excel execution fields by ID.

2026-12-20 b8159189 Cloud Demo concrete UI scan. Six completed sessions covered 30 distinct screens and four operational report tabs. All four temporary branches including the interrupted attempt were deleted. Chrome verified activity, section and report selection.

2026-12-20 b8159189 Test/Public b1c45a74: ERP-1754 passed. ERP-1753 failed on saved unit cost zero for both barcode and picker. Cleanup and branch deletion confirmed. Added Arabic reporting details, separated source preparation and improved cost failure diagnostics.

2026-12-20 b8159189 Prepared two ERP-1753 input modes and conditional ERP-1754 through the existing document provider. Added inventory readbacks and ERP-1749 valuation prerequisite. Static review only. No compilation, execution or manual status changes.

2026-12-20 b8159189 Reconciled 35 posting rows against automation and expanded ERP-1745..1749 with warehouse values. Added ERP-1753 manufacturing valuation and ERP-1754 rejection integrity. XLSX and HTML verified, 1415 IDs, 1413 existing execution rows preserved.

2026-12-20 b8159189 Isolated Test/Public manufacturing scanner bypasses sales documents and checks the saved line cost before submission. Three runs blocked at zero unit cost. Raw stock 1000 to 994 at 80, output 0 to 3 at zero in the final experiment. All three branches deleted. See outputs/manufacturing-scan-20261220/readbacks.json.

2026-12-20 b8159189 Test/Public continuous posting scan a307e2f2 verified ERP-1745 through ERP-1748. ERP-1749 rejected before posting. Cleanup confirmed, branch DELETED.

2026-12-19 · b8159189 · Updated the Arabic manual Excel/HTML catalogue with 35 posting cases in General Accounts. Verified all 1,378 prior rows unchanged, 71 accounting rows and 1,413 total. The previous Test recovery completed with branch deletion confirmed. No new live execution.

2026-12-19 · Posting screen stop point: Demo recovery confirmed, Test continuous 12 reversals and 60 snapshots. Transfer required separate cleanup. No new run or final offline gate after stop.

2026-12-19 · df0ff407 · Added GitHub Actions result lookup guidance to AGENTS.md. Active run 50518747328 returned log HTTP 404 with zero artifacts. Completed run 50171171966 had accessible logs and an artifact.

2026-12-19 · df0ff407 · Added optional Selenium checkpoints and offline comparisons.
Four isolated Demo sales posting/reversal runs passed with cleanup. See docs/sales/README.md.
No manual or test case changes. Repository-wide baseline remains a033c5c8.

**2026-12-19** After automation fixes, ERP-1699 passed by selecting item-1 on page 1 and item-16 on page 2, and ERP-1709 passed store, agent, category, unit and combined filters with invoice code 1 and net 120. ERP-1710 purchase filter isolated the invoice; choosing purchase returns still showed the purchase invoice, so that return-half observation is now a confirmed application defect. Confirmed earlier defects remain ERP-1695, ERP-1697 barcode isolation, ERP-1706 and the absent cost button. All follow-up runs cleaned and deleted their branches. Baseline unchanged. No commit, push or GitHub action.

**2026-12-19** Rechecked the new purchase live evidence. Confirmed application observations remain ERP-1695, ERP-1697 barcode isolation, ERP-1706 and the absent cost button for ERP-1702..ERP-1704. ERP-1710 is no longer classed as an application defect: the movement list offers purchases and returns, choosing purchases showed the invoice alone, and the test failed because it required a purchase-order type. ERP-1699, the remaining ERP-1709 filters and the ERP-1710 return half stay unverified. Baseline unchanged. No commit, push or GitHub action.

**2026-12-19** Live-qualified only the newly added purchase review cases on Cloud/Demo Public. Passed ERP-1696, ERP-1698, ERP-1701, ERP-1716 and ERP-1717. Confirmed application observations remain failing: treasury return still saves the excluded other payment, picker barcode search does not isolate the matching item, saved attachments are not retained on reopen, the purchase cost button recorded by the same-day scan is absent on the current invoice, and the purchase report movement list offers purchases and returns without purchase orders. ERP-1699 and the remaining ERP-1709 filters stay unverified. All four focused runs cleaned their branches. Baseline unchanged. No commit, push or GitHub action.

**2026-12-19** Added exclusive purchase manual-coverage methods for remaining automatable ERP-1695..1717 gaps, including picker pagination, treasury/method isolation, attachment ownership, split cost entries, report line filters and dashboard region/page-size checks. New classes stay outside worker-store sharing, the independent allowlist and regression suites. Purchase masters now include Areas for owned region cleanup. Cases were compiled only; none were live-executed.

**2026-12-19** Purchases follow-up retained 89 states and added paired selector checks (168/274 stable, 14 unmapped separately), payment dependencies and timing samples. No saved fixtures or settings changes.

**2026-12-19** Reused UiScanner locally for six Purchases routes and 89 paired states. All 39,723 observations per side were unique within their snapshots. 33 distinct visible non-positional route/CSS candidates. Evidence in outputs/ui-purchases. No saved data or settings changes.

**2026-12-17** Studio bug-report history now shows the suite name, result counts and time. Raw run ids, suite XML paths, millisecond durations, repeated `غير مسجل` placeholders, zero classification counts and local CI rows are no longer listed in that Studio view. The reports themselves are unchanged. Studio click-through of the cleaned list was not executed in this note.

**2026-12-17** HTML bug reporting at 9cc0ad07. Added automatic offline bug reports from existing Allure/failure-review evidence, Studio history open/delete/regenerate/classify/compare/rerun, and GitHub artifact path for `qa-reports`. Confirmed application bugs still require a confirmed issue-register match. Historical purchase runs d90fab42, 1b5b024d and 481e6848 regenerated: counters matched raw Allure results. Isolated local CI profile passed 1,741 tests with report delivery disabled. Python 34 and Node 31 passed. Studio click-through, live targeted rerun and hosted GitHub Actions were not executed. Baseline unchanged. No commit, push, recovery or GitHub action.

**2026-12-16** Hosted 49762033198 reached the login page but Chrome reported NAME_NOT_RESOLVED for the authentication service. Verified the service name against a successful local request. Added an optional exact Chrome mapping for the hosted Test target.

**2026-12-16** Hosted Test run 49630190232 attempts 1–3 stopped before branch creation. The same environment accepted a local login. Added fixed browser error categories and request timing status for hosted authentication failures. Omit the login screenshot on GitHub.

**2026-12-15** Reviewed five December 14 runs. Test 49306820490 and 49307284394 rejected XML inputs, 49309093432 failed Java type inference and 49310322724 stopped at authentication without a recorded HTTP status. Cloud 49234711155 completed cleanup with 279 passed, 24 failed and one skipped. Updated GitHub selection, HR map typing and safe nested login reporting. No live rerun.

**2026-12-16** CarShowroom screen expansion at 9cc0ad07. Reviewed Cloud/Demo CarShowroom screens read-only: colors, types, taxes, plate-number cars master, chassis document columns, sales-order without chassis, menu links and the car-sales report. Added exclusive document-column, menu/report/endpoint and car-color permission cases. Color lifecycle now uses the screen-assigned readonly code. CarTypes/TaxTypes remain 404 and are not marked passed. Sanity stays 57. Catalogue on this working tree is 1,519 ERP + 154 HR methods in 182 entries; these are source counts. Isolated local CI profile passed 1,730 tests with report delivery disabled. Python 34 and Node 31 passed. New cases were not live-executed as a suite. Baseline unchanged. No commit, push, recovery or GitHub action.

**2026-12-16** Concrete block-system source coverage at 9cc0ad07. Read published Cloud/Test Vue for Concrete branch flag `enableBlockSystem` («تفعيل نظام بلوك»). Added six exclusive `Invoice.ConcreteBlockSystemTest` cases for the default unchecked flag, delivery-order invoice source while off, exchange-order source and customer/mix fields while on, customer-required exchange save rejection, and restoration of the owned flag. Sales fixture ownership now tracks `ItemTransactions-ExchangeOrder`. Sanity stays 57. Current working-tree catalogue is 1,519 ERP + 154 HR methods in 182 entries, including other already-uncommitted coverage on this tree. New block-system cases were not live-executed. Isolated local CI profile passed 1,730 tests with report delivery disabled. Python 34 and Node 31 passed. Baseline unchanged. No commit, push, recovery or GitHub action.

**2026-12-16** Kitchen and concrete source coverage at 9cc0ad07. Audited restaurant-orders and the concrete screens/models from retained application source. Added exclusive kitchen board cases for separate owned cards, table/type labels, saved notes, delivery label, close isolation, hide-completed restoration, category filter, completed-invoice date/table filters, owned reopen and completed-invoice code search. Added concrete dashboard quantity cases for current-month production, owned driver meters/permits, raw-material month filter, customer project position, customer switch and driver date exclusion/restoration. Analytical concrete reports stay unwritten. Reservation/delivery/invoice parent lists stay unverified because retained Public observations have empty parents and operational form chunks were not retained. Sanity remains 57. Catalogue is now 1,519 ERP + 154 HR methods in 182 entries; these are source counts. Isolated local CI passed 1,730 tests with report delivery disabled. New cases were not live-executed. Baseline unchanged. No commit, push, recovery or GitHub action.

**2026-12-16** Local ERP expansion preparation at 9cc0ad07. Refreshed the 104-family screen inventory from current source and catalogue without rewriting live qualification. Split fixture owners so no `src` Java file exceeds 400 lines. Added source-backed exclusive cases for sales/purchase return dashboards, users/branches/concrete dashboards, transfer store filters and accept/reject, plus four permission denials. Sanity stays 57 by keeping the original two permission methods. Catalogue is now 1,481 ERP + 154 HR methods in 174 entries; these are source counts. CarTypes/TaxTypes remain 404 from retained CarShowroom evidence. Interrupted purchase cleanup d90fab42 and open application failures were left classified, not recovered or reclassified. Local CI profile passed 1,715 tests with report delivery disabled. Python 34 and Node 31 passed. New live cases were not executed. Baseline unchanged. No commit, push, recovery or GitHub action.

**2026-12-16** Purchase classification at 9cc0ad07. Run d90fab42 finished its three discounted-return failures and stopped during branch cleanup: registry business-8efa3ffea6ad3e59 stays VERIFIED and retained, with no branch-cleanup.json, no round-completion.json, a free workspace lock, and no recovery journal naming branch 9fbb97d1d1c8fb71. Its two owned purchase journals are empty. Remote branch deletion is unconfirmed and was not retried. Eight remaining purchase rows stay in four observed behaviors. Silent discounted returns are one group, PURCH-SAVE-005/006/007. PURCH-SAVE-001 through 004 and PURCH-REPORT-001 remain open. Local CI profile passed 1715 tests with report delivery disabled, then a format-only wrap was rechecked. Python 34 and Node 31 passed. No live rerun, recovery, or GitHub action.

**2026-12-14** Local Studio failed-method replay on working tree 9cc0ad07: b3f78cd8 Basic Data 2 passed and 2 blocked at creation, 626f220c Products 3 passed, 5015b859 Finance 40 passed and FIN-REPORT-001 reproduced. All cleanup completed. Of ten targeted failures, seven passed. No remote workflow action.

**2026-12-14** Financial Movements QA at 9cc0ad07. Match receipt print dates against the saved day in Gregorian or Umm al-Qura format. Apply the existing tour watcher to the secondary treasury operator and retry debt-aging dealer selection once before display. No changes to accounting, report filters, performance settings or live execution.

**2026-12-14** Basic Data and Products QA at 9cc0ad07. Discount list rows now release owned fixtures per invocation. The exact pending-discount HTTP 400 remains a setup failure with its original cause. Product selection checks a displayed label or input and rechecks selection after rendering. Delete actions wait for an unobstructed button and dismissal of the clicked dialog. Offline checks passed for 35 focused cases, 1,707 local CI tests, simulated interaction paths, Python workflow checks and 31 Node cases. Live verification pending.

**2026-12-14** Updated three accounting report expectations, suite selectors and descriptions following owner clarification. No historical run was reclassified as passing.

## 2026-12-13 — Sales verification and fixture performance

Reviewed GitHub run 49078104849 on c6c33f91 (previous local checkpoint aad49d8c). TestNG recorded 278 passes, 25 failures and one skip with clean completion. Twelve failures were already tagged as application defects. Of thirteen others, stock overcommit, barcode lookup, stagnation end date and cash order balance have direct evidence. The last repeats SALES-CASH-ORDER-001. The other nine include two test preconditions, dashboard posting scope, price and authorization questions, partial code matching and debt report inclusion. No changes to historical results. Local edits cover sales reporting, store setup, stock reads, save observations and price-row identity. Hosted timing has not been remeasured.

## 2026-12-10 — Cost GitHub automation failure preservation

Reviewed existing GitHub Cost repairs and added failure-safe CostV2OwnedCase evidence/finalization handling. Result-file failures no longer replace original scenario/cleanup causes; subsequent failures remain suppressed and finalization continues. Added three offline regression contracts to the existing Cost local suite. Application discrepancies and retained journals are unchanged. Current HEAD 8bfe9a8b, historical baseline unchanged; verification results are in SYNC_STATE.json. No live execution or publication.

## 2026-12-07 — Cost triage results and remaining native blockers

Preserved confirmed CV2-051 saved-sale zero-cost defect and excluded it from replay. Also confirmed CV2-075 free purchase valuation defect against the owner's rule: opening100@10 + purchase10@0 saves net0 and produces stock110@10/value1100 instead of average9.090909/value1000. Reproduced in two fresh owned branches; independent native item-card stock row and model both show quantity110/cost10. Evidence and screenshot are in outputs/cost-triage-20261207; the failing assertion is retained. No application source was edited.

Live-qualified repairs: CV2-100 uncertain return discovery respects the other workflow's persisted marker; blank/null notes retain full candidate verification (new negative contract). CV2-221 uses purch-invoice-list and now passes. Quotation omits payment type like the original SalesScenarioTest and now passes together with sales-order nonstock checks. CV2-212 replaces the original-unit-only saved line through native remove/re-add inside the same draft; same invoice ID, base quantity100/cost10/net1000 pass. CV2-062/192 saved-sale reads first returned20/25 respectively and passed; no transient-zero cause is claimed. CV2-140 average return valuation passed with16@20. CV2-205/220 pass the newly confirmed zero-quantity rule; negative/nonnumeric rejection remains. CV2-151 numeric checks now pass after bounded native component-field hydration; original manufacturing financial fields/cost stay fixed and new BOM has its own effect. Report final cleanup separately.

Remaining blockers must not become green: saved-sale edit/delete and item replacement lack a native action; saved purchase warehouse selection is locked; existing used-unit factor is disabled by the published client. The exact unit Edit click is now targeted at its element rather than a stale pointer position; native editor identity is read-only verified before determining its disabled state. No forced assignment, deletion/re-add of a used master or service bypass was introduced. These blocked actions remain Skip. Direct-run incompatible indirect recipes are recorded as not applicable, not passed.

Two non-cost failures reproduced and remain visible: CV2-101 permits editing a saved sales return above the original quantity; CV2-226 repeated delete returns an unqualified server failure. The original numeric/server assertions remain. The two earlier runs retained branches on cleanup failures; explicit owner/context/journal recovery completed and both branches were deleted. Third replay cleaned successfully. No competing live runs, commit/push, remote CI or report email.

Validation: Windows local CI1673 passed before the final null-note recovery regression; its focused group15 passed. Optional Cost110 passed including fresh Studio child scope and canonical/split applicability. Full CI after the last regression is in target/cost-triage-final-ci-verified.log; Python and Node gates are in target/cost-triage-python-complete-20261207.log and target/cost-triage-node-complete-20261207.log. Baseline a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a remains unchanged; branch HEAD e9ad036601a6611afcc83ec9737c27b072059dd6. This local replay is not the historical GitHub report.


## 2026-12-07 — Saved manufacturing and zero-line rules confirmed during replay

Owner confirmed CV2-151: saved manufacturing cost/history stays fixed; BOM changes apply only to new manufacturing. Added independent old financial-field comparisons, unchanged raw/product checks after the definition edit, old cost20/new cost30 and final raw89/product5@22 under average. Owner confirmed CV2-205/220: zero quantity is permitted without effect, including a valid companion line; assert one saved invoice, exact saved lines/net, zero-line stock unchanged and companion12@11.666667. Rejection of negative/nonnumeric inputs remains. Manual source, RTL copy and Allure descriptions updated. Latest Cost offline contracts110/110 passed. New assertions await dedicated live replay after the active run completes; historical outcomes are preserved.

Additional QA fixes now prepared: separate the native unit editor non-submit Edit from the master submit Edit; capture before either action. Saved purchase lines expose only their original unit in the published client, so CV2-212 replaces the line through native remove/re-add inside the same draft, then saves once and checks the same invoice ID/value/stock. Native draft-only changes must not affect persisted stock. Manufacturing readback/cleanup now proves borrowed purchase references through the durable original journal, exact context, live parent names, movement ID/store/item/unit; generic prefix rules remain unchanged. Explicit --cost-v2 recovery selects the existing Cost journal prefix rather than auto-detecting it. New negative ownership contracts passed and the retained first replay journals/branch were recovered/deleted successfully with original copies preserved.

The first replay finished13 business invocations:5 pass,6 fail,2 skip;109 configuration pass,2 fail,1 skip. Its branch was retained on original cleanup failure and subsequently deleted by guarded recovery. A second replay is running the prepared corrections and previously history-filtered affected cases. It excludes the already-qualified smoke/CV2-100/CV2-140, locked warehouse/saved-sale replacement and confirmed CV2-051; CV2-101 is selected by its exact provider invocation. No commit/push/remote CI.


## 2026-12-07 — Authorized local replay: confirmed QA causes

The user authorized affected first-purchase-file replay on Cost, NET_BASED / PricesAverage / TRANSACTION, direct sales/purchases, an owned temporary branch and owner-journal cleanup; CV2-051 and GitHub execution are excluded. Live replay evidence is currently in the attached resolve-cost-pr81 checkout under target/cost-triage-live-20261207-01. This entry records diagnosis, not completion or a green run.

Verified QA causes and prepared corrections:
- CV2-075 free purchase was explicitly rejected by the application because allowZeroItemPrice=false in the newly owned branch. Enable this existing setting only around the free purchase and restore its original persisted value in finally; retain numerical expectations.
- CV2-221 unsaved edit navigated to bare purch-invoice, which is not the purchase list route. Use the verified existing PurchaseDocumentList route purch-invoice-list; no change to expected persistence/stock.
- Non-stock quotation workflow wrongly required payment type, which the observed quotation form does not contain. Reuse SalesScenarioTest's existing QUOTATION exception while preserving invoice/order payment requirements.
- Fresh Studio child runs now scope completion evidence to their own output, as GitHub already does. The existing offline child preflight checks the actual process scope. Historical failed/complete recipes must not silently disappear from a new authorized run; recovery exclusions are not bypassed.
- Saved unit replacement still has an empty native option list for the requested base unit. Preserve failure and record owned item unit identities plus native input/options on any next timeout; no forced assignment or new selector assumption.

The three original purchase/sale/return smoke invocations and CV2-100 excess-return rejection passed on replay. The source-confirmed saved-sales bug remains excluded. Native saved warehouse/sales edit locks remain unqualified. A transient branch-selection configuration timeout is separate from business-case status. Further cases and correction verification remain pending. No commit/push/remote CI was triggered.


## 2026-12-07 — Cost purchase failure and applicability repairs (local only)

Reviewed run 47698612957 (24 business passes, 14 failures, 9 skips) against HEAD e9ad0366. The historical analysis baseline a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a is unchanged. Only QA infrastructure and Cost expectations are edited; no application change, publication or new live execution is implied.

- Preserve CV2-051 as the owner-confirmed product defect: saved sale unit cost must stay10 (COGS200), never be repriced to15 or reset to0 after source purchase edits.
- Repair uncertain-return discovery: a persisted list row with a different explicit notes marker belongs to another attempt and is excluded. Full ownership guards and unknown/missing-marker handling remain strict; the regression retains the foreign record untouched.
- Direct purchase selection omits three method families before progress planning, plus the incompatible CV2-144 provider row. This accounts for five old skipped invocations. Record them as not applicable, never passed; retain indirect execution with the corresponding branch selection.
- Re-read the same owned sale for at most15 seconds for CV2-051/062/192, retaining first/final values and persistent-zero failures. No retrying saves or replacing expected values. The previously authorized CV2-062 recheck returned20; this does not establish the cause of its old zero reading.
- Read-only sale checks retain quantity96/cost10 after selling4. Fixture cleanup is no longer treated as native invoice deletion; unsupported edit/delete remains explicitly blocked.
- Purchase navigation dismisses existing modal messages before checking route controls; route-specific timeout context is retained. Live qualification remains pending.
- Owner confirmed CV2-140: purchase returns use current average cost at return time. For10@10 +10@30, return4 removes80 and leaves16@20/value320. Commercial source price stays10. Numerical assertions replace the unresolved-rule blocker. This does not resolve CV2-144's separate unreceived-indirect stock-effect question.

Unresolved from the old run: stock6 versus8 after a sales return; accepted zero/mixed-zero purchase quantities; zero-price purchase save without a captured save; sales/quotation warehouse selection; excess sales-return edit accepted; repeat-delete500; saved unit replacement selection; master unit-factor readback10 versus12; manufacturing ingredient choice. These remain failures or unqualified actions pending focused authorized observation, not confirmed additional cost bugs and not converted to passes. Native warehouse/sales edit locks also remain explicitly blocked.

Validation: Windows local CI1673/1673 and optional Cost109/109 passed with report delivery disabled. New behavior has not been rerun against ERP or GitHub. Python/Node offline gates recorded separately when complete. Existing failure evidence and recovery journals are preserved.


## 2026-12-06 — Diagnose retained sales timing without rerunning ERP

Separated231.205s raw process increase into116.661s measured lifecycle increase and114.545s outside that boundary. Serial cleanup records rose35.611s, mainly browser-side service dispatch across unchanged-count endpoints; journal/lock time is negligible. Store record cleanup wall stayed nearly constant. Post-engine journal scan is a candidate, not confirmed cause of the unmeasured interval. Analysis with input hashes retained in target/non-hr-sales-store-audit-20261206/latency-diagnosis.json. No source change, tests, live run or baseline advancement.

## 2026-12-06 — Three sales groups avoid unused secondary stores

Rounding, net-based drafts and barcode report now use existing primary-store fixtures; all assertions and default two-store controls remain. Local contracts 1661/1661, focused35, Python checks and31 Node checks passed. Equal-scope Cloud/Demo comparison passed8/8 per round with cleanup; stores6 to3. Optimized wall time733.112s versus501.907s; deletion aggregate did not improve. Negative timing evidence preserved; no speedup claimed. See PERFORMANCE_HANDOVER_20261206.md and target/non-hr-sales-store-audit-20261206/comparison.json. No baseline advancement or publication.

## 2026-12-06 — Primary-store policy preparation measured

Removed the unused policy-test control store using existing fixtures; other sales/purchase behavior and assertions remain. Local contracts 1660/1660 and 31 Node checks passed. Cloud/Demo focused A/B: 8 passes per round, cleanup confirmed, stores 8 to 7. Observed wall 617.311 to 552.563 seconds is confounded by branch setup/removal variability; no causal runtime speedup established. See PERFORMANCE_HANDOVER_20261206.md and target/non-hr-store-pair-20261206/comparison.json. Historical baseline unchanged; no publication/remote CI.

## 2026-12-04 — Ordinary Studio startup compilation repaired

Removed the ordinary build dependency on the optional CostV2CleanupHold class through cost-path-only reflective resolution. The guard remains mandatory for cost launches. Ordinary Studio build passed. No ERP tests, recovery, commit or push. Historical baseline unchanged.

## 2026-12-04 — Partitioned Cost Studio and fixed legacy-journal startup failure

Split122 canonical contexts into9 selectable cost files with exact parameter/filter preservation. Manual Studio runs now use fresh snapshots and independent journals, matching the existing isolated preparation principle; old corrupt journals are preserved. Selected child file is honored across request/launch/history, not expanded to the full suite.87 offline cost contracts and33 shared contracts passed, including actual child preflight without ERP access. New Studio opened; no business tests or integration.

## 2026-12-03 — Fixed isolated Cost Studio launcher

Windows PowerShell5.1 unrolled the one-element Maven profile expression to a String; splatting it passed individual characters and Maven failed with Unknown lifecycle phase "-". Preserve explicit arrays for Maven and Java workspace arguments. Verified the actual launcher with -CostV2 -NoOpen: React build and full Java test-compile/dependency preparation succeeded, localhost page returned200 and options exposed exactly one cost suite. Opened Cost Studio app window. No business tests, ERP requests or merge; stop flag remains enabled.

## 2026-12-03 — Native restricted/response-loss tests and partial assertion fixes

Prepared native217 and222 without running ERP. Completed independent financial assertions for102, fixed stale sale readback comparisons in059/086/183, and added uncertain-write retention.82 Java local contracts and9 offline hook contracts pass. Nine missing native-contract cases deferred by explicit user reply;227 mapped IDs,3 active concurrency gaps and19 partial cases remain. No live evidence relabeled, source-case removal, integration or merge.

## 2026-12-03 — Cost preparation only; detailed remaining cases

User deferred live runs. Added14 case-specific preparation designs, corrected cancellation/reopen distinction, five independent trace-oracle tests and a complete offline reference audit.81 local contracts pass. All248 manual actuals stay null;225 of239 applicable IDs remain native-bound and14 require qualified adapters. No new ERP execution or integration.

## 2026-12-03 — Additional cost source-limit and history qualification

Fresh serial2346 LastPrice143 cumulative purchase-return limit,228 purchase-return-sale chain and062 same-day creation-order all passed with confirmed cleanup.077 invoice discount was explicitly rejected by the current principal's allowance; no invoice saved, cleanup confirmed and inventory-discount rule remains unqualified. Evidence-backed exclusion prevents unchanged-context repetition. Original outcomes remain intact; no permissions, application source, broad recovery or general-suite integration changed. See CostCalculationV2/CONTINUATION_R6.md.

## 2026-12-03 — Explicit continuation past cleanup errors

User explicitly instructed continued isolated cost execution despite cleanup errors. Added a frozen current-origin continuation policy independent of no-repeat target identity; failed results/journals and all ownership guards remain unchanged.75 offline contracts passed. Six new2346 LastPrice selections reached matched numerical checkpoints: receiving083, insufficient manufacturing111, prevented sale094, same-store transfer128, negative-day sale042 and no-history free return103.083/042 finished with confirmed cleanup; four retain cleanup failures/branch uncertainty and are not full passes. No repeat of completed current-deployment selections, recovery, forced deletion, application edit or integration. Exact outcomes and retained journal hashes: CostCalculationV2/evidence/authorized-cleanup-error-continuation-20261203.json.

## 2026-12-03 — Cost continuation after verified relocation

Executed one previously unrun current-deployment Pending acceptance policy. Preserved first-read mismatch, later correct average and recurring Stores-delete500 with exact ownership journals. Added a cross-runtime same-origin cleanup preflight plus four offline contracts. Qualified native decision success route from read-only compiled source; prepared additive completion wait for isolated cost decisions without expected-value polling or replay. Updated focused evidence/mappings/checkpoint; original7 damaged files unchanged, historical analysis baseline not advanced, no merge or application recovery. SeeCostCalculationV2/CONTINUATION_R6.md.

## 2026-12-03 — Verified workspace relocation and GitHub backup

Explicit user authorization backed up the Desktop checkout at ef891df6 before transport repair. Reconciled latest cost work with destination Studio/Allure/failure-diagnostic changes while preserving both histories. Restored and individually checked125,419 missing local files (849,393,800 bytes), preserved12,978 destination extras, and verified64 source links;60 were recreated, including5 obsolete runtime aliases retargeted to the already installed dependency cache. The cost launcher now passes relative jar/classpath arguments so native Java tools work under the Arabic project path. 70 cost,3 desktop and5 report/failure local contracts passed; latest sources compile and frozen preparation succeeds without ERP access. All7 original damaged files and the retained manufacturing journal preserve their hashes. No application recovery, historical result rewrite, source deletion, integration, email or CI. Current workspace: G:\مشاريعى\Plugin_ERP; historical analysis baseline is unchanged.

## 2026-12-03 — Offline cleanup failure diagnosis

Reviewed the two recent Smoke rounds without application access. The latest round's retained worker-store journal proves `Stores` deletion returned HTTP 500 with an entity-save failure; dependent account records correctly remained pending. The database-level cause is unavailable in this QA evidence, so this is not classified as a verified QA deletion-order bug or a successful cleanup. User explicitly selected local diagnosis/fixes only and declined live recovery. Added categorized child-failure evidence (endpoint/status only, no raw exception content) and a specific Studio message for future store-service failures. Eight focused TestNG contracts passed. Existing completion markers, journals, application records and historical outcomes remain unchanged. Historical analysis baseline unchanged; no live replay, cleanup, email or CI.

## 2026-12-03 — Allure CLI launch from copied Windows path

At unchanged HEAD `72f1fdeae9f31c62c2ab1d1ad58aa7778ba4360c`, reproduced local report-generation failure in the existing Studio Allure integration test. Windows `allure.bat` expanded the copied project's non-ASCII path into a native Java classpath that could not load the CLI. Windows report generation and detached opening now invoke the installed `io.qameta.allure.CommandLine` directly with project-relative paths. Non-Windows launch behavior remains unchanged. Three focused Allure integration tests passed; the saved `bcbd2be1-560b-42d1-acf6-475ec9b9263e` results generated a nonempty single-file HTML report. No live test replay, external cleanup, report email, commit, push or CI. Existing results, cleanup journals and the failed generation evidence were retained. Running Studio processes require a restart to load this code; active rounds were not interrupted.

## 2026-12-03 — Isolated cost deployment continuation

Added durable manufacturing borrowed-reference ownership with five offline boundary contracts; unchanged ownership guard and separate deletion lists. Recorded explicit2346 target authorization, archived15055 target and preserved its zero-cost failure. First2346 manufacturing matched cost20/total80 but retained exact store/account fixtures after native server500 deletion. Prepared correct consumed-row native preview binding from current orders source.70 local contracts passed;225 mapped IDs/120 contexts/106 families/14 applicable unmapped remain source counts. No integration, Git/CI, application edits, broad recovery or baseline advance; original seven damaged files remain preserved.

## 2026-12-03 — Copied-workspace Studio launch paths

At unchanged HEAD `72f1fdeae9f31c62c2ab1d1ad58aa7778ba4360c`, fixed local Studio startup and child-run launch on a non-ASCII Windows workspace path. The failed Smoke round stopped while parsing its damaged request path, before application access. Preserve that original round and its unconfirmed outcome. The launcher now uses relative project classpath entries; `DesktopRunProcess` normalizes child path arguments and JVM path properties against the inherited project directory. Five focused TestNG contracts passed, including launching a real child JVM with request/output paths and preview/replay properties. No ERP access, external data writes, cleanup, email, commit, push or CI execution. Historical analysis baseline unchanged; unrelated existing changes retained.

## 2026-11-30 — ERP coverage handover continuation

Resumed at unchanged HEAD `4b2848231d1565c38acb55af9689f9e0e3268c4d`; historical baseline `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a` retained. No HR work, commit, push, CI or application-source change. Legacy subscription readback passed five invocations and unconfigured SnaPos readback passed three, each with confirmed cleanup. Bulk POS/restaurant exact and inclusive ranges passed independent net/VAT/payment checks; initial empty-result NPEs are automation defects, not application failures. Native empty-warning acknowledgement and zero/null-payment handling now support focused failed-case replays. Quantity entry reuses the existing bounded native text helper instead of an unguarded click.

Added restaurant bulk inheritance and owned-invoice home/restaurant dashboard cases through existing scenario fixtures and guarded cleanup. Catalogue: 1,446 ERP + 154 preserved HR = 1,600 families, 161 entries. These are source counts. A single-worker immutable-list defect stopped saved-case replay before any browser/branch; the narrowly corrected replay planner passed 14 Java 21 local contracts, including exact method restriction with one/two workers. Original failed/setup outcomes remain retained. Sixteen scoped live invocations are qualified across the listed runs, including both restaurant dashboard cases with confirmed cleanup. Home net345 still displayed0 with the correct period before/after native refresh; owner-confirmed immediate-save behavior makes this HOME-DASHBOARD-SALES-001. Its store-delete HTTP500 was recovered separately with confirmed data/branch cleanup. Two additional kitchen ownership contracts passed (16 local contracts total). Latest live outcomes and pending scope are recorded in canonical qualification JSON and the continuation handover. Five existing maintainability findings remain; no new findings.

## 2026-11-27 — Approved Cloud Demo coverage expansion in progress

Approved full screen coverage expansion in the current chat. Fresh read-only router inventory records 233 definitions / 104 ERP screen families; 100 exact routes mounted, three redirected. Added source-backed CarTypes/TaxTypes CRUD and list cases through existing fixture/scenario components, plus company and loyalty readback/discard cases. Current catalogue: 1,539 ERP+HR method families / 143 entries. Company live qualification: 17 passed, zero failed/skipped; data clean but owned branch deletion refused by identity guard. CarTypes live run exposed an automation allowlist omission (corrected, 32 fixture contracts passed) and current application endpoints CarTypes/TaxTypes returning 404. Its attempt journal is retained. Credit-limit report rerun is in progress after correcting an outdated execution classpath. No global baseline advancement or overall completion. See docs/testing/CLOUD_DEMO_COVERAGE_EXPANSION.md and its linked evidence.


## 2026-11-27 — Item component scenario precondition

Reviewed latest retained run 276396ff-2094-41b4-bfe2-851888167f92: AddComponent timed out at the components tab while the failure screenshot still showed Raw Material selected. Reused the existing finished-product selection in prComponent before opening its tab. Added persisted PerfectlyMade assertion while preserving component identity/quantity assertions. Maven compiled the changes and six focused local product contracts passed; no live rerun or application change. General baseline remains unchanged.
## 2026-11-27 — Studio startup and resumed coverage expansion

Rebuilt Studio through its existing launcher. The local page returned HTTP 200 and its authenticated state endpoint responded. No ERP suite was started for this startup verification.

Resumed test coverage expansion at an explicitly recorded gap in the credit-limit report. The existing global and agent-filter scenarios now create a fourth owned customer whose credit limit exactly equals the independently calculated invoice balance. Both assertions exclude that customer, while preserving the above-limit and below-limit controls. Existing invoice-first and customer-before-agent cleanup is reused. The new boundary is implemented and awaits live qualification.

## 2026-11-26 — Clearer Studio suite names

Updated 36 displayed labels: 16 screen names, 16 module aggregates and four main levels. Replaced five exposed Java class names with source-backed Arabic scope descriptions, clarified sales document labels and corrected spelling. Unified module names as "module — جميع الاختبارات" and levels as Smoke/Sanity/E2E/Regression with concise Arabic descriptions. Updated generator and quick controls, regenerated XML and catalogue, and built Studio successfully. Verified unchanged paths, selections, applicability and all 1,506 unique method families; generated XML changes are names only. No live execution.

## 2026-11-26 — Arabic project coverage PDF

Created a 174-page Arabic RTL PDF inventory of 119 screens, 16 module/activity aggregates, four levels and all 1,506 unique catalogued method families. Includes technical coverage, retained run evidence, registered issues and pending/unimplemented scope. Verified all method identifiers in the rendered PDF and visually sampled layout. No tests or live execution were started. Source fingerprints and document hash are retained in the adjacent manifest; the general analysis baseline is unchanged.

## 2026-11-26 — Screens, modules and four public levels

Simplified the public catalogue from 189 to 139 entries: 119 screens, 16 module/activity aggregates and four levels. Consolidated tax, rounding, list, export, print and payroll families into their screen files, removing superseded generated XML. Multi-screen journeys remain in module aggregates and levels. Moved 109 compatibility/review inputs under internal maintenance and removed special matrices and legacy review choices from Studio. Verified preservation of all 1,506 included method families and XML dependencies. Updated the generator so regeneration retains this layout.

## 2026-11-26 — Module suite layout and Studio catalogue

Moved 109 former root suite files into module, activity and HR review folders and removed their old root copies. Retained 11 operational root launchers. Updated executable references, relative suite dependencies and IDE selections. Regenerated the catalogue from compiled methods (189 entries, 1,354 ERP and 152 HR methods). Review plans retain their sequential or explicitly limited scheduling and advanced-picker classification. Saved root paths resolve through suites/path-aliases.json. Studio frontend rebuilt and local runner verification recorded under target/xml-layout-20261126.

## 2026-11-19 — Feature-tour check on Test

The authorized Selenium check signed in on Test and opened and closed sales-list filters. It verified the absent-tour path and closed the actual ERP tour when deliberately triggered before the first filter click and during a delayed browser wait. The tour did not appear spontaneously after login in the observed sessions. [Verification details](../testing/DESKTOP_LAUNCHER.md#optional-erp-feature-tour--2026-11-18).

## 2026-11-19 — Clarify GitHub connection failures

The Studio connection check now distinguishes missing published refs, workflow or repository visibility, authentication, access and rate limiting when the GitHub CLI response identifies the cause. Read-only checks verified the published `main` and `TestCodeex` refs and reproduced the previous generic message with an intentionally invalid ref. The fix affects the shared Studio and desktop GitHub client. [Connection guide](../testing/DESKTOP_LAUNCHER.md).

## 2026-11-18 - Review custom bouquet POS design

- Recorded approved Story `POS-BOUQUET-001` and the user's explicit mixed-invoice clarification: fixed component-price totals, editable group name, grouped printing and stock consumption from flowers; ordinary items remain separate in the same invoice.
- Read-only Cloud Demo POS inspection after the user corrected its missing default customer. Saved current-screen evidence and proposed UI-D1 with an interactive composition/edit/print demonstration. Local prototype browser checks confirmed 130+25=155, edit to 150+25=175, and adding a second group gives 215.
- UI-D1 awaits approval. No application implementation, manual cases, automation preparation, tenant data writes, CI, commit or push. Review limited to this feature; global baseline remains `a033c5c843`, current HEAD `0efb364b` on `TestCodeex`. See [design and evidence](../features/POS-BOUQUET-001/UI_DESIGN.md).

## 2026-11-17 - Implement approved MIN-PERF-D1

- Separated Studio sales-browse sharing from the general property; purchase resolver and fixtures are unchanged. Added explicit unsupported-remote rejection and versioned effective-sharing checks for issue replay, including child-side validation before preparation.
- Extended existing effective settings and performance evidence with actual plan ceilings/reduction reasons, wall/report boundaries, scoped fixture/branch request measurements and non-mutating worker reuse diagnostics. Allocation, recovery schema, financial checks, locks and cleanup scheduling are unchanged.
- Final focused local verification: 123 Java contracts passed, 0 failures/skips; 9 branch-script and 19 fixture-transport contracts passed; TypeScript and production UI build passed. Five pre-existing maintainability findings remain. No live ERP/HR/browser, external mutation, delivery, CI dispatch, commit or push.
- Design/implementation: [MIN_PERF_D1](../testing/MIN_PERF_D1.md). Logs: `target/min-perf-d1`. HEAD remains `0efb364b`; repository-wide baseline remains `a033c5c843`.

## 2026-11-16 - Review current project documentation

- Cross-checked recent Studio, GitHub and HR working-tree changes against the launcher guide, HR README and automation architecture. Those guides cover the shared run plan, explicit local request URL, HR tab recovery and optional build verification before a measured run.
- Updated the project overview's stale date and linked the current module guides. Documented local POS and restaurant test-data setup changes in the special-sales coverage guide. This was a focused source and documentation review at `0efb364b` on `TestCodeex`. The repository-wide baseline remains `a033c5c843`.

## 2026-11-15 - Preserve linked return calculations

- Clarified Story r2: only line selection changes. Validate financial parity against the existing workflow for equivalent selected lines and quantities.

## 2026-11-15 - Finalize linked return Story r2 for review

- Captured the user decision to preserve quantity entry and reject over-returns on save. Existing partial-return discount behavior requires evidence before assigning numeric manual expectations.

## 2026-11-15 - Use task-relevant plugins proactively

- Recorded the user's preference to discover and add plugins when current tools lack a capability needed for ERP work.

## 2026-11-15 - Reopen linked return Story discussion

- Started Story r2 discussion at the user’s request. Identified initial selection, quantity prefill, source-line identity and partial-return discount risks. Preserved the approved r1 snapshot and the prior design, manual and Demo records as review history.

## 2026-11-15 - Prepare linked return manual cases

- Recorded UI-D1 approval and prepared six Arabic manual cases traced to Story r1 and UI-D1. Cases await approval before automation preparation.

## 2026-11-15 - Review linked return selection on Cloud Demo

- Recorded Story r1 approval and inspected a linked return draft from a two-line owned Demo invoice. Both lines were populated with per-line removal. Prepared UI-D1 for review with individual and bulk selection.

## 2026-11-15 - Draft linked sales return selection Story

- Prepared SALES-RETURN-SELECT-001 r1 for Story approval, with individual and bulk selection and existing return constraints. Based on user-reported workflow and focused QA source review. Screen inspection and downstream deliverables await the applicable approvals.

## 2026-11-15 - Update ERP feature review stages

- Use the supplied application architecture summary alongside the QA source and business knowledge.
- Record separate Story, applicable UI/UX and manual-case approvals. Screen inspection follows Story approval and automation preparation follows manual-case approval.

## 2026-11-12 - Recover Studio issue replay after preparation failure

- Preserve the inherited failed-method selection when saved matrix evidence confirms no round started. Keep current-run replay evidence authoritative and validate the original execution settings.
- Display preparation failures in the monitor and history. Allow 120 seconds for initial branch-preparation login navigation and restore the previous timeout after success.

## 2026-11-11 - Route TestNG archives with JavaScript through Drive

- Send the full TestNG ZIP as a private Drive link when it contains JavaScript blocked by Gmail. Attach eligible Allure archives directly within the existing budget.
- Attach the existing standalone TestNG email report within budget if Drive delivery fails, and keep the full report available for retry.
- Record the mail transport error type and available SMTP reply code in the retained delivery bundle.

## 2026-11-11 - Pass Drive configuration to GitHub report delivery

- Supply the existing Drive secrets to the live runner when Gmail delivery is selected. Desktop and history delivery use the same shared attachment budget and Drive fallback with the local configuration.

## 2026-11-11 - Offer two local Studio stop modes

- Add **إيقاف فقط** alongside **إيقاف وتنضيف**. Stop-only preserves normal teardown and defers final branch and worker-store cleanup for later review.
- Show a separate stopped-only status in the monitor and history. Preserve saved reports and recovery records.

## 2026-11-09 - Pause and resume local Studio runs

- Add run-specific pause and resume controls at safe test and round boundaries. Preserve current results, teardown, and the separate stop action.

## 2026-11-09 - Allow issue replay before previous cleanup and show planned progress

- Permit saved issue replay in a fresh owned branch while previous-run cleanup is pending. Keep recovery available separately and preserve the saved outcome and journals.
- Display planned test methods and those still without a result in monitoring and saved history. Multiple data rows still contribute separate outcome results.

## 2026-11-09 - Show failed-case replay when cleanup needs review

- Separate saved failure visibility from replay eligibility. Link blocked entries to the existing cleanup review and enable replay after the exact single-round branch has verified deletion and no pending recovery.
- Verified the saved run with one failure, rendered disabled and enabled actions, frontend build, and 19 focused contracts.

## 2026-11-09 - Add Gmail controls, failed-case replay and video preferences

- Add explicit saved mail/video preferences, post-run local delivery, confirmed history sending for local/GitHub reports, and visible delivery status. Preserve source evidence and identify incomplete cleanup/stopped scope in messages.
- Reuse the native failed-method replay planner with run-specific contexts, original-selection review and identity/origin/cleanup guards. Support exact legacy log mapping and a reviewed local import of completed GitHub evidence.
- Prepare optional workflow mail/video inputs and detect unsupported branches before dispatch. No publication or workflow execution was performed.
- Maven compilation and 57 focused contracts passed, along with frontend build/type-check/render checks, workflow parsing, maintainability and credential checks. Mail and network tests used fakes; no real delivery or ERP mutation. Source HEAD remains `7fea1e4107ea668bd44a2b7dab8df86b3fd5f98f`; the earlier baseline was not advanced.

## 2026-11-09 - Open local reports before cleanup completes

- Enable local Allure from recorded results during active execution/cleanup, generating a fresh immutable preview per opening. Keep final report caching separate; skip partially written JSON without changing source results.
- Generate the simplified summary before Studio policy/matrix cleanup and retain active/cleanup guards while viewing either report. Explain snapshot timing in Arabic.
- Maven compilation and 24 focused contracts passed, including actual portable Allure generation and the previously permission-blocked history/deletion checks. Frontend type-check, production bundle and rendered cleanup controls passed. No live ERP run or cleanup execution. HEAD remains `7fea1e4107ea668bd44a2b7dab8df86b3fd5f98f`; the older analysis baseline remains unchanged.

## 2026-11-09 - Add individual and bulk Studio history deletion

- Add confirmed deletion per history row and a clear-all action spanning older saved entries beyond the visible page. Preserve reports, results and recovery journals; persist deletion markers across restarts and snapshot refreshes.
- Keep active-run and pending remote completion guards. Keep new runs visible and prevent stale history responses replacing deletion results.
- Frontend build/type-check and rendered-control checks passed. Six focused history tests remain unverified after environmental canonical-path access failures. No real run history was deleted. HEAD remains `7fea1e4107ea668bd44a2b7dab8df86b3fd5f98f`; the older source baseline was not advanced.

## 2026-11-09 - Add local Studio stop and cleanup controls

- Add an exact-run cooperative stop request, visible global controls, dedicated stopped outcome and saved outcome handling. Keep in-flight work and teardown intact; prevent later policy/matrix preparation.
- Preserve recovery evidence and keep unconfirmed cleanup blocked. Expose the existing recovery dialog from the top bar.
- Frontend build and 16 focused local contracts passed. History verification and clean Maven compilation remain limited by Windows canonical-path access restrictions in this session; no live cleanup was verified. Source HEAD remains `7fea1e4107ea668bd44a2b7dab8df86b3fd5f98f`; analysis baseline is not advanced.

## 2026-11-08 - Complete recovery status and restart checks

- Surface the native cleanup window's state and refresh saved history after closure.
- Restore the pending GitHub run guard on startup and release it after exact-run completion is observed.
- Verified the restart guard through loopback sessions using isolated fixtures, rendered history actions, the production frontend build and 16 focused tests.

## 2026-11-08 - Restore Studio history and review recovery actions

- Read existing local results after restart and save confirmed GitHub summaries in the background. Reuse the guided run form for retry and the native recovery dialog for local cleanup.
- Verified two local runs across two launcher sessions, guarded retry and cleanup requests, the frontend build and 15 focused tests.

## 2026-11-08 - Expose Allure reports in ERP Studio

- Added a portable HTML report action for completed local runs and a download action for the exact GitHub run attempt.
- Generated the previous local run's report from 11 existing Allure results. Verified startup discovery and request guards, UI states and 16 focused contract tests.

## 2026-11-08 - Restore Studio case counting and browser previews

- Fixed the Windows Studio child encoding and reused structured TestNG counters and browser frames in the overview and monitor.
- The prior local log showed Arabic progress markers replaced by question marks, while TestNG recorded ten passed cases and one failed case. Verified a controlled encoding reproduction, a production frontend build, rendered components with fixtures and 15 focused tests.

## 2026-11-08 - Arabic Studio integration and startup

- Completed the dashboard run-state contract and connected overview, catalog, monitoring, history and reports to the existing Studio bridge.
- Prefer the installed Java 21 JDK during Windows launcher startup. Verified scope is limited to Studio and its local/GitHub adapters at source HEAD `7fea1e4` with local changes. The project-wide baseline `a033c5c` is retained.

## 2026-11-08 - Allure and continued sales migration

- The separate Playwright project now generates and opens an isolated Allure report after live runs. It also has a launcher for the last generated report.
- Ported 35 additional cases from the Java sales reference at `7fea1e4`, bringing the implemented Playwright selection to 134. Verified 50 local checks and three targeted live cases with complete owned cleanup. The full migration and qualification remain in progress.

## 2026-11-07 - Studio startup and separate sales migration

- Resolved Node for the React Studio launcher when Explorer starts with the Windows user and machine PATH. Verified the bridge and built frontend through the Explorer-equivalent launcher path.
- Prepared the first TypeScript/Playwright sales migration in the separate private `Plugin_ERP_Playwright` repository. The Java project remains its own runner. See the new repository's sales coverage and qualification notes for implementation and execution evidence.
- Confirmed 50 local Playwright contracts and six live sales Smoke cases on the selected Demo restaurant profile. The final run verified cleanup of all owned records. The remaining migration and live suite coverage are tracked in the independent repository.
- Scoped comparison: analyzed baseline `a033c5c`, current Java HEAD `7fea1e4`. The full Java source baseline was not advanced.

## 2026-11-04 - Sales import template correction

- Continued the user's requested correction autonomously: issued a three-sheet r2 review draft from actual invoice/source concepts, added price-list/due-date representation and explicit treasury/payment-method columns, removed technical retry/line references and separate guide tab. Grouping uses one simple file invoice number.
- Verified the artifact's table content, blank input ranges, validation lists, text/date/decimal formats and RTL/freeze metadata. Application contracts remain OPEN; no native Excel or ERP execution claimed. Story r2 remains pending, and global source baseline is retained. Source comparison moved from feature review HEAD 7a0a677 to current 0fd461a with no changes in the scoped invoice source.

- Withdrew the rejected r1 workbook from matching-template delivery. Compared workbook headers with invoice Page Objects, tests, fixtures and payment assertions. Recorded missing price-list/due-date mapping and unverified payment/input assumptions in EXCEL_SCHEMA.md.
- Current form appearance and immediate partial collection remain unverified. No replacement workbook, Story approval, implementation, tests or live ERP activity claimed. Global source baseline unchanged; unrelated working changes preserved.

## 1.2.2 - 2026-11-04

- Applied explicit user feedback that r1 overcomplicated a simple task. SALES-IMPORT-001 r2 now presents a short Arabic Story, one-screen upload/inline review/save design and 10 practical manual scenarios; 8 requirements/8 criteria retain the confirmed business rules.
- Kept detailed financial/technical safeguards in developer references, removed unrequested user-facing workflow/technical vocabulary and preserved r1 snapshots/PDF as historical only. No new PDF produced.
- Updated prompt/instructions to scale documentation/design to the task and default to a concise chat review. Story r2 approval remains pending; no implementation or execution performed. Initial source baseline retained.

## 1.2.1 — 2026-11-04

- Addressed review readability with a 33-page Arabic RTL PDF: plain-language overview, full Story r1, full manual cases and financial example cards, searchable text, clickable contents and page numbers. Converted wide Markdown requirement tables into readable cards without changing source requirements.
- Verified all pages visually through rendered contact sheets and representative detailed pages; PDF text includes all 16 requirement IDs, 15 acceptance IDs and 31 manual-case IDs. Canonical Story/manual hashes and pending Story approval are unchanged.
- Saved source/presentation metadata and indexed the readable copy. Updated delivery guidance to pair substantial review packages with a readable presentation and Arabic chat summary. Document rendering used a local HTML-only headless session with network blocked; no ERP session or project tests occurred. Initial source baseline retained.

## 1.2.0 — 2026-11-04

- Prepared SALES-IMPORT-001 review package for ordinary sales invoices via Excel, including the user's confirmed tax/discount/payment/credit and all-file-preflight decisions. Mixed taxable/exempt transaction discount allocation is explicit new intended behavior, not existing oracle support.
- Added Arabic Story r1 and 31 manual scenario families, exact financial recipes covering 72 policy/discount/payment combinations, impact/schema/UX/design/traceability/automation plan, approval record and focused source evidence. Supplied a blank Arabic reference workbook with four sheets; it is not an implemented importer.
- Retained Story-only approval. Recorded unresolved application interfaces, cent/rounding parity, zero-net saves, configured limits and activity-specific mandatory fields; no invented routes/selectors/results. No automation/ERP code or project tests/browser/live operations, commits or pushes performed by this task.
- Updated module/rule/coverage/project knowledge and synchronization metadata without advancing the incomplete global source baseline or modifying unrelated local changes.

## 1.1.0 — 2026-11-04

- Added UI/UX, product/visual design and design-review responsibilities to the reusable prompt and AGENTS.md. Added UI_UX_DESIGN_STANDARDS.md for evidence-led discovery, journeys, visual language, screen states, accessibility, Arabic RTL, responsive layout, developer handoff and separate visual/functional/usability evidence.
- Extended the feature contract with optional UX_REVIEW.md/UI_DESIGN.md for user-facing work and exact design references/UX criteria inside the Arabic Story. Retained Story-only approval; no extra design/manual-test approval gate, and no UI package required for non-UI changes.
- Linked the design guidance from project overview and automation standards; corrected the obsolete instruction to wait for the first feature after historical onboarding. Recorded DEC-012 and scoped synchronization metadata.
- Work was prompt/documentation only. Existing implementation, pending feature decisions and execution history were preserved. No application change, actual design artifact, browser, test, commit/push or source-baseline advancement was performed. Current HEAD differs substantially from the initial source baseline; this change does not claim a completed source synchronization.

## Automatic enablement — 2026-11-01

- User requested ordinary runs to use the qualified improvement automatically. Set worker store scope as the checked-in default for the six exact classes in registered run-owned business branches. Reference/non-business profiles keep legacy lifetime; no eligibility expansion. Full local regression verification follows the default change. Earlier default-class descriptions are historical.

## Three-worker native verification — 2026-11-01

- Corrected transfer unsaved-form source selection validation after destination hydration; preserved quantities, business assertions and negative omitted-field cases. 64 focused local checks passed.
- Repeated six eligible classes with three workers: 6/6 native cases passed; then complete Restaurant Smoke: 20/20 passed in 963.932s including final cleanup. Three pools clean, branch deletion confirmed; ten total task-created branches deleted.
- Retained first transfer failure and historical browser failures. No global speed claim or wider Regression qualification. Default class mode preserved. See PERF-STORE-001 evidence and report; baseline not advanced over unrelated local configuration changes.

## Native performance qualification follow-up — 2026-11-01

- Verified six representative classes on Demo; complete comparison 307.924s → 226.113s, 26.57% in one pair, five store lifecycles → two. Kept default class mode and business assertions.
- Corrected Store DTO branch mapping while retaining exact membership/session guards; required account fields verified. All six created branches deleted, including exact recovery of failed trial scopes.
- Two-worker round exposed subsequent Chrome renderer setup navigation timeouts: 2 passed / 2 skipped / 2 separate configuration failures. Retained evidence; no full parallel success claim or global browser flag change.
- Honored configured API/UI login during branch preparation. Fixed ignored explicit mail-disable after unintended local-CI mail; original mail settings preserved. Final delivery-disabled local CI: 1,134 passed.
- Source baseline not advanced: independent report-mail configuration change remains deliberately preserved and unresolved by this task. See PERF-STORE-001 implementation/evidence and SYNC_STATE for the unchanged commit and exact boundaries.

## Performance implementation — 2026-11-01

- User corrected the automatic Story gate: routine improvements proceed; Story approval applies when requested. No r1 approval fabricated.
- Implemented opt-in PERF-STORE-001 owner/borrower lifecycle, guarded reuse, exact recovery integration and local contracts. Defaults and business assertions retained.
- Isolated temporary checkout verification preserves the active IntelliJ run. See feature AUTOMATION_REPORT.md for exact evidence and unexecuted live qualification. Source baseline retained until complete synchronization; unrelated HR and report-mail edits preserved.

## 1.0.3 — 2026-11-01

- Consolidated a reusable master prompt and aligned permanent instructions with the user's single-Story-approval preference. Routine authorized fixes/improvements do not require a forced Story workflow; manual tests, plans and normal refinements need no separate approval.
- Scoped verification may proceed under Story/task authorization without another routine approval; missing live environment/data scope remains a clarification dependency. No feature approval, implementation or execution was granted/performed by this documentation task.
- Reconciled the pending PERF-STORE-001 package's governance text as Story/manual r2 with unchanged requirement, acceptance and test content; recalculated traceability hashes. Story approval remains pending. Recorded DEC-011 and synchronization metadata; source baseline retained.

## 1.0.2 — 2026-11-01

- Completed focused static performance analysis for PERF-STORE-001 on the unchanged `TestCodeex` HEAD `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a`. All 1,369 analyzed manifest files still match; pre-existing local HR changes are preserved. No source baseline advanced.
- Prepared Arabic User Story r1 and 20 Arabic manual verification cases, impact/traceability/preparation documents, an index and exact document approval hashes. All feature approvals remain pending; no implementation or execution is implied.
- Recorded DEC-010 and the proposed six-class, opt-in worker store scope. Ownership, complete dependent cleanup, backing-account health, exact recovery, sequential final deletion and full wall-time comparison are acceptance requirements proposed for review.
- Updated project synchronization and the overview to distinguish the new planned feature from the completed static onboarding. No Java/XML/config implementation changes, test/browser execution, live data mutation, recovery, delivery, commit, push or CI performed for this feature.

## 1.0.1 — 2026-11-01

- Recorded the user's explicit preference for Arabic User Stories and Manual Test Cases, including headings, requirements, business rules, acceptance criteria, steps and expected results. Other technical documentation, code, identifiers and file names remain in English.
- Reconciled AGENTS.md, the feature workflow, automation standards and project overview; logged DEC-009 and the documentation update in synchronization metadata.
- Incremental comparison found the same branch/HEAD and no changed source-manifest inputs. Retained the analyzed source baseline. No implementation, test execution or approval-gate changes.

## 1.0.0 — 2026-11-01

- Completed initial repository architecture/coverage onboarding by static inspection, with structural inventory of main/test Java, suite/config/tooling and existing documentation; reviewed shared layers and representative domain workflows. This is not a line-by-line proof of all behaviors or a test execution.
- Added root AGENTS.md and the project overview, architecture, module map, rule register, automation architecture/standards, reusable catalogue, coverage, dependency/configuration reference and decision/risk log.
- Added feature workflow and approval-record requirements without creating a feature or retroactive approval.
- Recorded branch `TestCodeex`, HEAD `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a`, pre-existing/local changes and content/inheritance/import fingerprints in SYNC_STATE.json and SOURCE_BASELINE.json. Initial previous analyzed commit: none.
- Preserved existing documentation, implementation, local user edits and generated/recovery artifacts. No tests, browsers, live system interactions, external messages, commits or pushes performed.
- Validation limited to static generated-document integrity (local link targets, JSON parse/manifest consistency and file scope). Future tasks must use incremental review, rechecking any new local changes rather than repeating full onboarding.


## 2026-11-01 — Authorized coverage continuation (in progress)

- Kept current checkout; user commit advanced from a033c5c8 to 279f1da6 independently. No agent commit/push performed. Original onboarding baseline remains unchanged.
- Extended rendered list data checks and exact rendered-code filter reconciliation; native corrections follow actual warehouse columns rather than a universal notes-column assumption.
- Added six independently parameterized sales report content checks with control customer isolation, all native-passed under Public NetBased; selected once through the sales module. Product/unit/category/price-list data checks native-passed.
- Added five purchase content checks and five dealer list checks; native qualification is ongoing. Preserved specific application discrepancies STORE-LIST-001 and PURCH-REPORT-001 with scoped evidence; no assertion removed to make the run green.
- Report catalogue controls observed for 69 nondeferred report links; two commission reports remain deferred by user. Control observation is not content coverage. HR suites remain separate.
- Local CI latest completed aggregate: 1,148 passed, no failures/skips. Later changes have an additional local check running; counts are dated evidence, not final live certification.

- Coverage continuation: six stock content cases passed natively; registered FIN-REPORT-001 only for diagnosed null customer filter plus excluded customer. Added stock and financial content once through their existing modules, with a passing duplicate-selection guard (10 focused checks). Local aggregate: 1161 passed; native financial repeat and stock movement investigation ongoing. HR remains separate.

- Native qualification: eight stock content recipes passed; UI sale movement recipes also passed on PriceIncluded and ItemBased. Four basic master list recipes and four discount activation/pending-effect states passed. Completed branches deleted. DiscountTypes fixtures in sales/purchase/financial now satisfy required secretCode/users and percentage schema, keep zero baseline discount and avoid unrelated accounts. Bank filter qualification exposed stale WebElement row counting; replaced only that count with an atomic DOM snapshot through existing GridProviderWait, with a contract check. Bank filter replay pending.

- 2026-11-02: identified missing branch account bindings as the posting prerequisite; observed five accounting report previews using guarded owned bindings. Canceled owned voucher cleanup followed existing accounting test pattern before fixture recovery and branch deletion. Added opt-in native report page navigation, verifying the rendered footer page; native1→2→1 passed and branch deleted. Accounting content qualification remains incomplete, especially same-account unposted control and full trialbalance pages.

- Accounting content continuation impact: new AccountingReportContentTest uses the existing SalesScenarioTest and owned bindings. OwnedReportPosting restricts requests to one source code, waits response/state, identifies only the source voucher, removes it only after cancellation, restores branch links and preserves recovery on failure. Shared report changes add opt-in footer-bounded page search and grouped-column amounts; existing invoice report reads stay single-page unless explicitly requested. Independent GL and trialbalance recipes are under native qualification, not yet verified.

- 2026-11-02 continuation: all nine basic master list recipes native-passed, and route document kinds Invoice/Collection native-passed after capturing after navigation. General ledger detail/total with same-account unposted control native-passed; trialbalance customer row and all grouped totals native-passed on Continuous (585 each side). Periodic totals replay ongoing after success auto-dismiss race correction, covered by two local contracts. Local aggregate1176 passed; all earlier branches cleaned. Full coverage still incomplete.

- User requested final Arabic manual Excel/HTML pack after completion of full coverage, using the supplied EduPro reference. Read-only inspected reference workbook headers, module tabs and interactive HTML controls; deliverable requirement persisted in SYNC_STATE. Continue coverage first; no final manual artifact or manual pass claims generated.

- Master lifecycle qualification: split cancel/confirm deletion into independently seeded tests and preserved restaurant table method selections. AccountGroups7cases passed; CostCenters6passed with confirmed missing-notes ACC-MASTER-001. Chart accounts6passed with repeated missing-notes ACC-MASTER-002; pre-diagnostic DOM capture ruled out form loading (settings spinner is unrelated). Native report classification confirmed. Group name/unmatched/reset filters passed; code filter replay uses explicit unique codes absent from generated names to avoid case-1 search contamination. Final manual Excel/HTML deliverable remains pending full coverage completion.

## Account group filter qualification and selection — 2026-11-02

- Four independent native name/code/unmatched/reset filter cases passed after correcting fixture code type and eliminating code/name overlap. Owned branch business-e3daa8b5d0193cdc deleted. Prior failed attempts retained as test-data evidence.
- Added the filter class once to general accounting and rendered-list depth; new standalone account-group-review suite combines lifecycle, displayed values and filters. Smoke/E2E selection unchanged. Full isolated local verification: 1179 passed, no failures/errors/skips; new dedicated selection checks verified separately.
- Manual Excel/HTML delivery requested after full coverage completion, using the supplied reference organization; no final manual artifact or complete coverage claimed.

## Account table and basic master filter qualification — 2026-11-02

- Ten account/cost-center tree detail and highlight recipes passed, with two strengthened unmatched transitions. Actual tree search highlights matches instead of hiding other roots; prior exclusion expectations were test assumptions, not ERP defects.
- Ten account/cost-center table value/filter recipes passed. Extracted the common atomic DOM snapshot into DisplayedTableRow; ten tree and four group-filter replays passed. Native table displays Debit for debit nature. Independent tree/table XML reviews and regression/list-depth selection preserve Smoke/E2E scope.
- Eighteen searches on six basic lists and two Stores/ExchangeDestinations row checks passed. Those two screens have no search field in current UI. Nine previous basic list recipes replayed successfully after group-local fixture extraction. New basic-master-filter review selected once per relevant suite, with bank searches kept separate.
- Added explicit account nature/statement-type fixture preparation and a separate financial-statement posting factory; default posting path replayed successfully. Three fixture contracts guard defaults, typed parents and incompatible reuse. Full local CI: 1191 passed, no failures/errors/skips. Statement layout probe is still being qualified; no income/balance content success claim.
- Completed owned native branches deleted; failure attempts retained. Baseline not advanced; external HEAD f7e8326d preserved, no agent commit/push. Final manual Excel/HTML remains contingent on requested coverage completion.

## Financial-statement content qualification — 2026-11-02

- Added four independent financial-statement cases: owned revenue/cost/profit, revenue-parent aggregation, and both balance-sheet layouts. One class-owned immutable posted invoice is reused only for reads, then guarded unposting, binding restoration and owned cleanup run once. Typed account nature/classification is reloaded before posting; legacy account defaults remain unchanged.
- Added whole-text-box reading for formatted/multiline statements while preserving the legacy invoice leaf reader. Account name, code, page and same-row amount are checked together; synthetic local browser contract passed. Full isolated local verification: 1211 passed, zero failures/errors/skips.
- Continuous native round: three content/balance cases passed; confirmed parent amount -60 instead of -300 registered as ACC-REPORT-001. Focused replay instead showed no matching parent row, retained NEEDS_REVIEW rather than misclassified. Both completed branches deleted. Periodic first round: balance layouts and parent passed; hidden zero debit total exposed a test visibility assumption, corrected to explicitly show zero balances. Replay and cleanup confirmation pending.
- New financial-statement-review XML is also selected once in sales/regression; quick ERP suites and separate HR suites unchanged. Full coverage and final manual Excel/HTML remain open.

- Follow-up native results: corrected zero-visible Periodic leaf/profit and both balance layouts passed; parent absent remains NEEDS_REVIEW. PriceIncluded/Continuous leaf and both balance layouts passed (customer300, revenue260.87, VAT39.13, cost240, profit20.87); parent absent remains NEEDS_REVIEW. Both branches confirmed deleted. Focused local22 passed after zero-visibility correction. ItemBased qualification now running.

- ItemBased Continuous exempt-item leaf/profit and both balance layouts passed; branch deleted. Separate rendered-parent diagnostic proved the parent missing from actual report DOM/screenshot, with only the child code visible. ACC-REPORT-002 added with a specific after-setup/leaf signature; prior raw NEEDS_REVIEW evidence retained. Local34 classification/description/reader/suite checks passed. Native classification replay and customer/supplier statement observations started sequentially in one fresh branch.

## Customer/supplier statement preparation — 2026-11-02

- Observed all four customer/supplier detail/total layouts with owned UI-saved100.25 and independent control40. Added four independent content cases for actual code/date/type/notes, debit/credit/balance, totals, previous zero and excluded control. Implemented status only; native assertion qualification pending.
- Added standalone dealer-statement-review XML and one explicit named-method entry in financial-movements/regression; quick suites and HR unchanged. Explicit method selection avoids generic inherited financial cases discovered in the initial temporary observation probe; eight incidental generic cases passed, but are not counted as new report-content qualification.
- Isolated local focused verification78 passed, zero failures/errors/skips. Full local check running.

- Full isolated local verification now1214 passed, zero failures/errors/skips. Native focused parent replay emitted KNOWN_BUG:ACC-REPORT-002 and OUTCOME:APPLICATION_DEFECT while retaining failure. Current cleanup and dealer four-case native qualification remain pending.

- Native dealer statement qualification completed: all four explicit customer/supplier detail/total cases passed in289909ms including preparation and cleanup. Branch business-85265926f062fad5 DELETED. Both report inventory rows linked to exact partial proof; no full-filter/activity claim. Next native observation covers combined dealer/agent filters.

## Combined dealer/agent filters — 2026-11-02

- Initial unlinked-master agent probe returned empty even for the movement agent. Dealer form binding evidence includes agentId; explicit saved master-agent link replay produced the expected matched/nonmatched matrix in all8 observed combinations. No application bug registered from the fixture omission; both observation branches deleted.
- Extracted FinancialDealerFixtures to preserve existing payloads and add opt-in verified owned agent links, keeping files under400lines. Local21 fixture/cleanup checks and full1217 checks passed. Initial new stub-order test reused IDs; corrected independent contexts and retained failed log.
- Added8 independent matched/conflicting agent cases with class-local immutable data per dealer type and reverse owned cleanup. New dealer-statement-filter-review XML and exact method selection in financial module; quick suites unchanged. Local31 focused checks passed; native assertions running.

- Final combined-agent native qualification:8 passed,0 failures/skips,298429ms including preparation and cleanup; branch business-7f594ba481adba97 DELETED. Last full isolated local1218 passed.12 new native dealer statement cases now qualified across base content and combined master-agent filters. Date/region/main-dealer/activity variants remain open; final manual delivery still pending full scope.

## Dealer statement period boundaries — 2026-11-02

- Native report dates are editable VCalendar inputs in fieldset[label-text=fromDate/toDate]. ISO input is reformatted on blur to an unpadded slash date. Initial strict text checks failed before report requests; both owned branches deleted. Reused existing DocumentDates parser, stable observed fieldset selectors and nonnested retention waits. Synthetic formatted/hidden/ambiguous/changed-date browser contract passed.
- Native two-case boundary observation captured12 combinations: before/on/after movement date × customer/supplier × detail/total. Independent period oracle and table helper verified all captured layouts locally and rejected an intentionally wrong amount. Observation branch business-cbde1661b2385836 DELETED; capture replay is not a new ERP run.
- Added12 independent date cases with one immutable UI-saved100.25 source per dealer type, explicit zero visibility, exact sent dates and independent opening/period/closing balances. New standalone date-review XML and exact financial-module selection; quick suites unchanged. Local80 passed; native12-case qualification and full local check running.

- Final native date qualification:12 passed,0 failures/skips,233441ms including cleanup; branch business-90245927113332c1 DELETED. Full local1224 passed.24 new statement business cases qualified across content, agent and period checks; no whole-report/activity completion claim.
- Next grouping filter scope: opt-in owned region/main-dealer links added with stored identity/type/link checks, preserving defaults.23 focused local checks passed;2-case native observation running across both filters/match states/views/dealer types. No grouping content pass claim yet.

- Grouping native qualification completed:16 passed,0 failures/skips,379672ms including cleanup; branch business-4d432349e98ce1fc DELETED. Full local1227 passed.40 newly qualified statement cases now cover base content, master agent, date periods and region/main-dealer combinations. Next scope observes debt aging with owned unpaid invoice100; not qualified yet.

## Debt-aging follow-up — 2026-11-02

- First observation stopped in setup: NetBased invoice saved115 not expected100, and financial invoice fixture reused barcode across cases. Added case-scoped barcode while preserving same-case cache;25 focused fixture/recovery/cleanup tests passed. First branch deleted; original failures retained.
- Replay observed both debt reports with known unpaid115; bucket1–30 and current115, other buckets0. Supplier detail returns dueDate null despite fixture request; do not fabricate a supplier due-date oracle. Customer/supplier bucket layouts differ (supplier splits30–45/45–60). Formal content cases remain to implement/qualify after cleanup.

- Current debt content qualification completed:2 passed,0 failures/skips,242846ms including cleanup; branch business-f66e1cc00d647230 DELETED. Full isolated local1229 passed. Purchase paid DTO absence handled with saved Credit/no-payments checks; amount/bucket assertions retained.42 new native cases across dealer statement/debt recipes. Age-boundary observation started separately; no complete debt-aging claim.

## Debt age boundary qualification in progress — 2026-11-02

- First boundary observation crossed selected fiscal year at day60 and did not open preview. Both sources observed through59days, remaining ages unqualified; branch deleted. Added explicit optional invoice date with validation before writes; default current date preserved,21 focused history/recovery tests passed.
- In-year observation with January10 owned invoices captured all32 report dates: customer0–29,30–59,60–89,90–119,120+; supplier adds30–44/45–59. These are current-version observed boundaries, not invented owner-approved requirements or maturity semantics. Observation cleanup pending.
- Prepared32 independent case results with one immutable source per dealer type and independent age-to-column calculation. New standalone age-boundary XML and exact financial module selection; quick suites unchanged.91 focused local checks passed; full local and native independent qualification pending/in progress.

- In-year age observation finished2 native cases with32 captured layouts, cleanup branch business-a9ccec5acb8602b0 DELETED. Full local1248 passed;32 independently reported boundary cases now running. Prepared next observation for allocated partial payment115−25=90 using existing UI allocation/persistence checks; not executed yet.

- Age boundary qualification completed:32 passed,0 failures/skips,404453ms including cleanup; branch business-c77ac49477973000 DELETED. Evidence linked to both debt inventory entries.74 newly qualified dealer statement/debt cases overall in this continuation. Full local1248 passed. Allocated partial-payment observation now running separately.

## Allocated partial-payment follow-up — 2026-11-02

- Native observation showed current/1–30 bucket and totals90 after invoice115−allocated25 for customer/supplier. Saved allocation ID/value verified by existing UI persistence component. Branch cleanup returned SQL transient500 after data cleanup; lifecycle failed, original log retained without fabricated outcome. Existing exact-entry CleanupRunExecution confirmed no pending journals, backed up/revalidated/locked and deleted only owned branch6fc26d2baec675eb; recovery remaining0.
- Added2 independent partial-payment content cases, explicit financial-module/standalone XML selection and simple Arabic descriptions.75 focused local checks passed; final native2 and full local check running.

- Current method inventory:regression945,smoke13,sanity57,e2e41 selected methods. These overlap and are not expanded data-provider invocation counts or native pass counts.76 newly qualified statement/debt invocations remain the explicit executed increment.
- Full-payment diagnostic:customer missing saved agent assertion failed first observation, passed focused fresh replay without weakening relationship checks; supplier preview passed earlier. Retain instability, do not register an unproven product issue or count planned full-payment cases. Current diagnostic cleanup pending.

## Full and multiple-invoice settlements — 2026-11-02

- Added two full-settlement cases using shared existing partial-payment flow. First4-case round:full2passed,partial supplier passed,partial customer missing saved agent failed. Subsequent exact single-class replay4passed; branchc4c1bc18504fd0d1 DELETED. Original failures retained, no agent-loss resolution or stability claim. Added safe request/saved relationship evidence without relaxing assertions;22 focused checks passed.
- Extracted bounded FinancialAllocationControls from near400line page; single-invoice method delegates unchanged, multiple exact code/value rows save once, ambiguous codes/nonpositive values refused. Local Chrome synthetic contract passed. Optional named invoice role supports two same-case sources while defaults stay unchanged;20 fixture/recovery checks passed.
- Added two multiple-invoice cases:net115+230−allocation25/50=remaining270 on NetBased. Both native cases passed; new component single-invoice compatibility and branch cleanup in progress. Full isolated local1251 passed. Standalone full/multiple XML and explicit financial-module selections added; quick suites unchanged.

- Final multiple/full component qualification:4 passed,0 failures/skips,420426ms including cleanup; branch5ac109032e76c525 DELETED. Two new full-settlement and two new multiple-invoice cases raise this continuation dealer-report qualified increment80. Full local1251 passed; no Java over400lines. Previous intermittent agent-null failures remain open; no stability fix claimed. No commit/push/CI or mail delivery performed.

## Debt report group filters and retained selections — 2026-11-02

- Added8 independent customer/supplier debt filter invocations:agent/region matching/conflicting, independent invoice net, exact request IDs/date, displayed bucket amounts/totals and excluded comparison dealer. Class-local immutable API fixtures; standalone XML and exact financial suite selection; quick suites unchanged. Native8 passed, cleanup/2 compatibility cases pending.
- Agent timeline diagnostic4 passed, before selection-wait change; branch9173c986fae0fa36 DELETED. Earlier saved-agent-null failures remain unresolved. Added retained visible selection postcondition to financial dropdown component only; no repeated choice or relaxed persisted-agent assertion. Synthetic Chrome3 checks passed; permanent contract tests/full local verification pending.
- Focused Maven list accidentally contained live FinancialFixtureTest:login failed before test-body writes; failed log retained. Corrected51 non-live contract tests passed.

- Debt filters final qualification:8 new cases plus2 partial-payment compatibility invocations PASSED; branch99d92b3083f88e45 DELETED, elapsed465600ms. This continuation dealer-report increment88, excluding repeated compatibility/diagnostic invocations. Full local1256 PASSED after updating selected-element contract stubs; old compile/stub failures retained in logs. Maintainability scan still has8 previously known violations, no new violation attributed to these changes.

## Expense and income list data — 2026-11-02

- Added4 independent cases:expense/income × typed/direct-account. Displayed code/date/payment/value and type/account columns checked, including unused column empty. Uses existing FinancialScenarioTest/POM/API fixtures and reverse cleanup. Standalone typed-financial-list-review and exact financial selection added; quick suites unchanged. Native4 PASSED, branch0ad2c636e87c376f DELETED,161557ms.
- Observed no Notes column in either list; no invented Notes assertion. Taxable/posting symbols need separate semantic assertions, now under investigation. Preliminary probe12 passed (4 requested plus8 inherited), profile28089198ac673a50 DELETED; harness now uses exact method includes.
- Final local1258 PASSED; static regression selection951 methods, smoke13/sanity57/e2e41 unchanged. No Java over400lines; diff whitespace checks passed. Successful baseline not advanced while broad coverage/source review is incomplete.

## Expense list tax symbols — 2026-11-02

- Added exact owned-row tax-symbol reader using observed check/x assets without hash dependency; missing/duplicate/unknown symbols fail explicitly. Two independent business cases validate taxable100+15=115/check and untaxable115/cross with persisted isTaxApplied. Six native list/tax invocations PASSED and branch074fc8ee5b55e665 DELETED,235404ms. New qualified continuation scope88 dealer-report+6 typed-list invocations; repeated probes/compatibility excluded.
- Entire local profile1264 passed.6 meaningful flag-reader contract invocations added. Existing8 maintainability warnings unchanged. Static regression now953 selected methods, quick-suite counts unchanged.
- External checkpoint advanced f7e8326d to0ad69d03 during work; it preserves prepared executable changes. Baseline a033c5c8 remains unchanged because broad source/coverage review is incomplete. User changes retained. Native Actions copy follow-up running.

## Sales invoice Actions search and copy — 2026-11-02

- Added SalesActionsPage POM to reuse the existing verified UI locators and bound search readiness to the observed Actions/transactions request. Read actual invoice-card fields by label; missing/repeated labels fail. Test-side locators removed from existing ActionsCoverageTest.
- Added2 independent search cases with one class-local immutable source:exact code validates one card/type/date/payment; unmatched code clears prior card after request completion. Strengthened existing copy with unit/price/store/independent net. Native3 PASSED, branchebb3f8148295c66c DELETED,356906ms.
- Standalone sales-actions-review includes3 exact cases;2 new methods integrated into coverage-expansion/regression, existing sanity copy representative retained. Contract expectations updated to distinguish deeper same-screen search from screen introduction. Initial2 local contract failures retained; corrected full local verification running.

- Actions final local1268 passed after explicit suite-contract update;3 native cases and branch cleanup already qualified.
- Warehouse5-kind layout observation passed and branch60593a084de5940a DELETED. Strengthened existing SM_ListStructure assertions for date/type/quantity/category/store/time where actually rendered; original damage-notes failure preserved. Dedicated warehouse-list-values-review selects those5 exact existing cases; current store/regression selection already includes them, no duplicate class added. Full local1269 passed; formal native qualification in progress.

- Warehouse list final native:4PASSED,1FAILED/APPLICATION_DEFECT STORE-LIST-001; branchf483e208cf090be8 DELETED,693127ms. All5 checks retain exact owned identity, create/stock and added column assertions. Do not count strengthened existing methods as new cases. Full local1269 passed. Draft stocktaking list observation is next, without closing/posting inventory or retaining new audit history.

## Stocktaking draft and read-only configuration qualification — 2026-11-02

- Added StocktakingDraftPage and2 independent cases:list code/date/store/New status, detail actual quantity1.25/notes, unchanged inventory and incomplete/unposted draft flags. Reuses InventoryCoverageScenario and existing API fixture lifecycle; each draft removed before next case, no closed audit history created. Standalone stocktaking-draft-review and exact regression expansion selection; quick-suite representatives unchanged.
- Initial row case had test-only table-scope timeout (.ps-list-page). Corrected to existing general findByText helper; focused replay PASSED. Detail and original save compatibility had already passed. Both owned branches9990962c376d79c8/5c39f44e796d0cb2 DELETED; prior failure retained.
- Existing ZATCA current-state check PASSED read-only in focused round; no registration or sending invoices. Full local1271 passed after completing inherited descriptions and missing import; failed attempts retained.

## Discount and transfer list corrections — 2026-11-02

- Initial3 layout probes exposed test defects:discounts assumed a Notes column absent from current UI, transfers used a generic duplicate-heading map. Added exact transfer2-group reader, preserved generic ambiguity rejection and all saved relationship/notes checks. Discount lists now match actual dealer/value columns. Receipt/payment displayed notes checks unchanged.
-6 independent corrected cases PASSED:customer/supplier discounts and Safe→Bank,Bank→Bank,Customer→Supplier,Supplier→Customer. All3 trial branches DELETED. Added16 local party-pair contracts, malformed-layout/duplicate guards and swapped-bank check. Full local1294 passed. Standalone other-financial-list-review and exact financial module selection; quick suites unchanged.
-3 credit purchase document cases also PASSED with existing inventory/supplier effect checks and visible dealer/date/code/net300/paid0/remaining300. Owned branch deleted. Exact movement/payment/new-status checks added from observed columns; expanded native verification running alongside2 new quotation/credit-sales-order cases.


## Planning/purchase follow-up — 2026-11-02

Validated all9 visible purchase list columns in3 native cases;4passed/1broken combined planning round. Quotation failure was decimal parsing of blank non-payment cells (TEST_DEFECT), corrected for replay while independent net/stock/debt checks remain. All1296 local contracts passed. Static Regression selection964methods; quick suites unchanged. Branch302132636901ed8d DELETED. Broader baseline remains a033c5c; currentHEAD0ad69d0.


## Journal content and remaining screen depth — 2026-11-02

Four journal content cases PASSED natively after correcting exact breadcrumb/route; description-specific capture/identity/recovery, path readback and exact own row edit/delete qualified with cleanup. All6 independent warehouse code cases qualified across initial/focused replay; initial failures retained.1307 full local and37 focused safety contracts passed. Static selection975 methods before latest2 additions, quick suites unchanged. Current0ad69d0; successful analyzed source baselinea033c5c remains unchanged.


## Route visit depth — 2026-11-02

Added dedicated POM/scenario and10 independent route data/filter invocations, exact XML/module integration and2 local suite contracts. Original route-create assertions retained through shared scenario. First native9newpassed/1test-selectorbroken plus oldcreatepassed; branch deleted. Two-visit/month-view refinement and full focused replay running; no final replay claim. Local1311 passed before refinement. Broad source baseline remains unchanged.


## Route filter combinations and report inventory — 2026-11-02

Qualified10 route value/filter cases plus original create (11passed) and3 independent conflicting customer/reference cases (3passed); both branches deleted. Full local1311passed after conflict addition. Exact XML selection now8 methods/13invocations; quick suites unchanged. Reconciled10 report inventory rows that incorrectly said no content qualification while already linking partial native evidence; scope restrictions retained. Owner explicitly authorized retaining a dedicated Demo audit branch for closed stocktaking/adjustment and treasury history.9 exact existing audit cases running sequentially after prior cleanup. Route report exploration failed before report due wrong catalogue title; corrected probe prepared, no application bug claimed.


## Authorized closed audit qualification — 2026-11-02

All9 selected existing treasury/shortage/overflow cases PASSED on dedicated Demo audit branch; intentionally retained under exact owner response. Cash/total/actual/deficit print assertions and1.25 adjustment stock/no-double-effect passed. Full partial screen reach now77/77 does not mean complete case/business coverage. Route report layout corrected and observed;2 independent content cases implemented and native/local qualification running. Updated report inventory statuses retain their partial-evidence limits.


## Allocated report content preparation — 2026-11-02

Observed receipt/payment allocation report layouts using saved allocated25 documents; both observations passed and branch cleanup completed. Added2 independent report cases with25 source/40 separate dealer control, exact party/code/date/invoice allocation columns and total. Dedicated XML and exact module selection prepared; live verification running. Local description contract rejected copied non-test helper descriptions; removed incorrect references and full local replay running. Original failure log retained.

### 2026-11-02 allocation reports and monthly sales follow-up

- Corrected allocation reports:2 native cases passed; owned branch5ad29fe53d9d7604 confirmed DELETED. First report-tab fixture-context test failure remains preserved separately. Local profile1313passed.
- Added independent customer monthly sales assertions and exact standalone/module XML selection; live/local verification in progress, not qualified yet. Quick suites and HR unchanged.
- Observed user checkpoint0ad69d03 -> dec1f1fc; analysis baseline remains a033c5c.

- Tax detail native1PASSED within explicit magnitude-only sign limits; branch022dd92430cc9421 DELETED; local1318PASSED. Added3independent item catalogue/minimum/shortage assertions with immutable class references and exact XML integration; assertions PASSED, cleanup pending. Corrected sales report oracle taxability to owned fixture recipe (false), rather than hardcoded true; ITEM_BASED native follow-up pending. No fixture/API/application data rule changed.

- Correction to the preceding taxability note:PolicyInvoiceLine takes taxExempt, not isTaxable. Original SalesReportContentTest true was correct and restored unchanged. A temporary caller mistake was exposed by ITEM_BASED live qualification (expected345 vsactual300); retain as TEST_DEFECT, not ERP bug. New report callers explicitly invert fixture isTaxable into itemTaxExempt; allocated invoice fixture is likewise exempt. Corrected replay pending original cleanup.

### 2026-11-02 extensible manual catalogue delivered before further expansion

User requested current Excel/HTML now rather than waiting for all coverage. Delivered1176unique selected business/HR method cases,11groups,13worksheets; no infrastructure-unit cases and no implied expanded invocation count. Reused current Arabic descriptions and existing manual IDs, added stable ID registry and refresh generator with ID-bound execution fields/backups. Browser HTML persistence smoke passed; workbook ZIP/count/status validation and13sheet previews passed. All manual statuses not executed. Coverage expansion remains in progress; current report catalogue41/71partial entries,28pending,2deferred. Baseline a033c5c not advanced; observed HEADdec1f1fc plus working tree.

### 2026-11-02 main-ledger content expansion after manual delivery

Added2independent main-ledger detail/total cases, exact XML/module selection and local contracts. Each first proves same child345debit/0credit/345balance in standard ledger and exact parent-code request. Both main views omit child:ACC-LEDGER-001/002 share one observed cause; original2failed raw results retained, branch0bae927e63df138a DELETED. Guarded classification replay in progress. Local1328passed. Manual source and both deliverables refreshed1178cases with stable IDs and no manual executions; disposable input-preservation/backup test passed.

- Qualified9new independent report methods in2rounds, all owned data/branches deleted. Reused SalesScenarioTest/ReportCataloguePage/ReportTableAssertions with immutable class fixtures. Exact focused XMLs and module selections preserve quick suites. Full local1330passed. Current manual snapshot1187cases refreshed from one catalogue/stable ID registry.19report entries still await initial content qualification; partial entries retain filters/business gaps. Warehouse layout observations started sequentially.


## Planning report content qualification — 2026-11-03

Two formal cases PASSED: original/remaining3x100=300,sold0,identity/totals/control exclusion. Advance probe is observation only: paid345/net345,customer balance0,empty report. Branch e69814589d7bc80e DELETED. Full local1340PASSED. Catalogue57partial/71,12pending,2deferred; conversions OPEN. Manual1197selected methods,all manual statuses not executed. Proof: `docs/testing/evidence/planning-progress-report-content-qualified-native-2026-11-03.json`.


## Credit limit lifecycle and planning date corrections —2026-11-03

Direct API invoice seed did not establish customer balance in this report scope; replaced new report prerequisites with existing UI creation and independent balance assertion. Customer agent link explicitly persisted/verified rather than assuming document agent is customer agent. New class removes own invoices then linked customers before legacy reference cleanup. First round2content passes,2date-parser errors,2agent cleanup errors retained; targeted existing recovery deleted both exact agents and branch cb1acd591816a2c9 (remaining0). Date prefix parsing matches existing ISO DTO usage. Corrected formal replay running; no application defect inferred. Quick suites unchanged13/57/41; regression1021selected methods; manual1201methods (not executed manually). Baseline a033c5c843 remains unchanged.


## Credit limit report qualified —2026-11-03

Two formal cases PASSED with exact customer code/name/balance345/limits100and50,below-limit1000 exclusion and independently verified customer agent filter. Full owned lifecycle clean,branch63a6dbc857c9ad09DELETED. Source read before report window; UI-created invoice required to establish live balance. Planning date2errors preserved as test-locator defects,not app failures; datetime replay underway. Catalogue58partial/71,11pending,2deferred. Local1342PASSED. Proof: `docs/testing/evidence/credit-limit-report-content-qualified-native-2026-11-03.json`.


## Planning datetime filters qualified —2026-11-03

2formal date filter cases PASSED; own source first visible then excluded by nextday00:00/from or previousday23:59/to. Branch0b9b209e8cb7f8edDELETED. Global date-only locator unchanged; reused existing text entry with exact postcondition. Full local1344PASSED after barcode label selection additions. Barcode source-case implemented,live qualification pending; machine decoding OPEN. Proof: `docs/testing/evidence/planning-date-filters-qualified-native-2026-11-03.json`.


## Barcode label content qualified —2026-11-03

1formal content PASSED: selected name/unit/price100,other item excluded; branch e56ca59d1654beb6DELETED. Machine decoding OPEN. Inventory layout data1000/1.25/998.75/0 observed only; sale/cost empty due intentionally deleted prior draft,not application failures. Corrected own-draft-per-view observation and formal quantity case running. Catalogue59partial/71,10pending,2deferred. Full local1344PASSED before inventory additions. Proof: `docs/testing/evidence/item-barcode-label-content-qualified-native-2026-11-03.json`.


## Inventory quantity content qualified —2026-11-03

1formal draft quantity PASSED; exactcode/store/open/itemidentity/book1000/actual1.25/shortage998.75/overflow0,stock unchanged. Branch3c040bf5d0d77d6bDELETED.3independent draft layout observations not formalpasses; formal sale/cost79900and99875 assertions queued. Local initially1345pass1descriptionfailure for inherited3methods; reused exact existing stocktaking narratives and full profile1346PASSED. Catalogue60partial/71,9pending,2deferred. Manual1205methods/regression1025methods; quick13/57/41 unchanged. Proof: `docs/testing/evidence/inventory-quantity-report-content-qualified-native-2026-11-03.json`.


## Inventory valuations qualified —2026-11-03

2formal sale/cost cases PASSED154226ms. Independentshortage998.75x100=99875and998.75x80=79900; row/subtotal/grandtotal andzerooverflow qualified. Separateownopen drafts deleted eachcase,stock1000unchanged; branch01528b313f092e72DELETED. Quantitycasepreviouslypassed; all3inventoryviews partialqualified. Boundaries,positiveoverflow,conflictingrecord/datefilters,closedcases remainOPEN. Proof: `docs/testing/evidence/inventory-valuations-report-content-qualified-native-2026-11-03.json`.


## Concrete reservation progress qualified —2026-11-03

3formal initial/partial/full cases PASSED222367ms: original2/value200,delivered0/1/2,remaining2/1/0,exactidentity and row/subtotal/grandtotal. Stock1000 unaffected by reservation; decremented only by own delivery quantity. Branch8605caf23bfffa52DELETED. Existing partial helper preserved,quantity-aware entry uses exact saved quantity and stockBefore-quantity. Selection onlyConcreteNetBased business contracts; excludedSmoke/Sanity/E2E; standaloneXMLprovided. Local1349PASSED. Catalogue61partial/71,8pending,2deferred. Manual1208methodcases; other filter/businessdepth remainsOPEN. Proof: `docs/testing/evidence/reservation-progress-content-qualified-native-2026-11-03.json`.


## POS customer report qualification in progress —2026-11-03

Added3independent code/mobile/contactvalue cases with calculator policy amounts and no quicksuite changes; manual artifacts frozen by user until final completion. Local1351PASSED before latest input-only selector fix. First3case and diagnostic1case failures are testpostcondition defects:By.name matched noninput containers,actualname/addressnull while screenshot and explicit input entry correct; phone matched. Corrected to explicitinput[name],all exact expectations preserved. Both branches4c2c0926b2703833/ad6574771132083eDELETED;3case replay running. Restaurant discount reference loss after closed heldorder observed; formal sourceidentity reproduction pending,not yet classified report bug.


## POS customer report content qualified —2026-11-03

3formal cases PASSED200611ms: identity/date/phone/notes/blankagent/policyamounts plus matchingmobile and conflictingcode filters. Branch40d5979faaa9fcdaDELETED. Local1351PASSED; priorpostconditiontestdefect actualname/addressnull fromnoninputcontainers correctedexplicitinputs. Catalogue62partial/71,7pending,2deferred. User froze manualExcel/HTML until entire coverage completion; no artifactrefresh performed. Restaurantcloseddiscountreference formalreproduction running. Proof: `docs/testing/evidence/point-customer-report-content-qualified-native-2026-11-03.json`.


## Restaurant discount reference classification —2026-11-03

Formal closedorderreference assertion failed after all pre-saveidentity/state/financialchecks; knownissueREST-DISCOUNT-001 confirmed exactmethod/signature. Classifiedreplay repeatedKNOWN_BUG/APPLICATION_DEFECT; branches028cda444bd8ecf3and4f5377a8a1c47e45DELETED. AddedguardedRestaurantNetBased/noadditional businesscontract,excludedquicklevels. Stabilityselection contract now9andexplicitnewmethod; full local1355PASSED. One local1355round had expected8vsactual9and was corrected; a priorwrong-working-directory local invocation canceled and not usedasvalidation. ManualExcel/HTML remainfrozen untilfulltaskdone. Carsreportlayout underreview,notformalcoverage.


## Car chassis sales report qualified —2026-11-03

1formal casePASSED192844ms usingexistingownedchassisreceipt/salesjourney; exactserial/color/newstatus/date/invoiceprice100and2totals100,otheritemexcluded. Branchd4cd1a6d9fa3bfe9DELETED. Previous layout probeguardedcontextfailed readingAPI inreportwindow after savingcells; correctedformalreads sourcebeforeopening,noappbuginferred. Catalogue63partial/71,6pending,2deferred. Local1355PASSED before new2selectiontests; selectionprofile finishing. Manual artifactsfrozenat1208untilfulltaskcompletion. Proof: `docs/testing/evidence/car-chassis-sales-report-content-qualified-native-2026-11-03.json`.

- 2026-11-03: QR table report continuation: recovered diagnostic branch 507de7e23f69883d after cleanup login renderer timeout using existing exact-owned cleanup (zero pending records). First formal case stopped at incorrect DTO name expectation; existing table ownership contract requires notes. Fixed new assertion and replaying; no application/report pass claimed. Local profile 1,357 passed, zero failures/errors/skips before this one-line correction. Manual workbook/HTML remain frozen.

- 2026-11-03: Formal corrected QR rendering assertion fails on visible #Error after printed table identity matches; classified replay confirms REST-QR-001/APPLICATION_DEFECT. Both formal branches deleted. Added exact-signature metadata guard and standalone/business-only XML selection contracts; quick levels unchanged. Selected-item stagnation layout empty; future end-date observation pending, no false content success.

- 2026-11-03: Corrected three stale report-status cells (supplier payments, income, expense) to match their already-linked 1Nov five passed native recipes; source assertions and archived proof checked. This is metadata synchronization, not new execution. Latest report matrix:64partial evidence including known failures,5pending,2user-deferred; no full coverage claim.

- 2026-11-03: Pending-report inspection confirmed owned branch enableCostCenters=false and enableLoyaltyPointsSystem=false, explaining unavailable controls; no application bug inferred. Added narrow owned-branch options fixture with exact registry/origin/branch/server-name guards, explicit two-flag allowlist, write-ahead recovery journal, readback, conditional restoration and exact-journal recovery method. Local contracts running; feature-enabled live probes not started yet. All prior diagnostic branches deleted.

- 2026-11-03 authentication repair impact (in progress): last user run stopped during API authentication before branch provisioning/test selection. Reviewed ApiLoginSession, BaseTest, BusinessBranchPreparation and actual selected-environment Vuex auth/login/app/create actions. auth/login starts an unreturned inner promise, losing HTTP rejection details. Scope: observe the existing request result without replacing ERP auth behavior, safe error categories, invalid cached-session recovery, focused contracts and login-only verification. No coverage suite, branch creation, cleanup, email or CI execution authorized by this diagnosis/fix scope.

- 2026-11-03: User corrected configured username; two subsequent preparations authenticated and then stopped at advertised branch capacity (no free branch slot). Supersedes earlier HTTP500 as the current blocker. Startup code now observes original nested auth request, emits sanitized typed failures, renews rejected cache once, preserves original evidence failures, and explains exact resource exhaustion without bypassing quotas. Local1,389 passed plus8 actual-script contracts; final local capacity checks running. Coverage/manual artifacts remain paused/frozen; source baseline not advanced.

- 2026-11-03 startup repair final local verification:1,391 passed,0failures/errors/skips;8 actual browser-request observer script contracts passed. Exact branch/store exhaustion explanation contracts passed. Latest user-selected target authenticated but has no branch capacity for a fresh isolated Business run. No subscription change, external deletion or live suite triggered; Excel/HTML unchanged.

- 2026-11-03 coverage resumed by explicit user instruction. Exact interrupted Demo profile business-df9a060a2afd2ff7 recovered6owned records, remaining0 and branch d8034375db109bfb DELETED. Added focused SalesCostCenterAllocationPage using previously observed modal labels/input names and shipped PlusCircleIcon action; UI draft allocation qualification running. Local framework profile running separately. No manual catalog regeneration or baseline advance.

- 2026-11-03: Corrected cost-center diagnostic to existing master tree fields/seven-digit code. UI allocation draft row now matches child code/name/value300/notes and draft identity. Persisted report qualification not yet run; cleanup underway. Local1,391passed0fail/error/skip for allocation POM compilation/impacted framework. Original HTTP500seed failure preserved separately.

- 2026-11-03 cost-center formal expansion:4independent views failed own saved allocation300 presence after exact source/filter guards. ACC-COST-001..004 share1causegroup and classified replay confirms APPLICATION_DEFECT. Both formal branches deleted, original flags/account links restored. Standalone cost-center-report-review XML and PublicNetBasedbusiness-only integration; quick levels unchanged. Local1,395passed0fail/error/skip. Data column/totals remain blocked by missing rows, not claimed qualified. Next:own-phone loyalty observation with durable zero-balance cleanup guard; manual artifacts untouched.

- 2026-11-03 loyalty expansion:ownedPublicItemBasedPOS1000 yields5points/amount1; statement code/date/notes/type/value/earned/used/balance/totals observed. Probe cleanup failed after normalinvoice/master cleanup because ownphone retained5points. Durable journal retained and branch839a60dc55e2d968 deletion refused. Exact options recovery restored original enableLoyaltyPointsSystem=false. No point balances erased. Four independent formal loyalty cases implemented with rate oracle and full row/totals/filter assertions, not executed or integrated while reverse cleanup is unqualified. Localprofile running. All manual artifacts remain frozen.

- Resumed coverage final local verification:1,395passed0fail/error/skip including both new content classes, descriptions, suite selection and exact known-failure classification. No live run remains active. Loyalty reverse cleanup is an explicit unresolved blocker; branch and owned-phone journal retained, original option restored. Baseline remainsa033c5c8; HEAD75fc13b0 with preserved local user/task changes; manual Excel/HTML unchanged.


## 2026-11-03 restaurant discount and advance report continuation

Added four independent restaurant discount report cases and four cash-order advance consumption report cases, each with explicit Arabic steps, owned source readback, exact outgoing customer filter and a positive baseline before negative filtering. Restaurant source is closed/paid100 discount10 base90 VAT13.5 net103.5; advance source is cash order paid/net345 with unchanged stock. Both formal groups fail at missing own report rows, not at numerical comparisons. REST-REPORT-001..004 and SALES-ADV-REPORT-001..004 represent two cause groups, not eight independently established backend causes. Raw evidence and both deleted branch registries are linked in REPORT_CONTENT_GAPS.csv. Classified replays are tracked separately; do not infer success from preparation.

Standalone XML files and narrowly applicable business selection added; Smoke/Sanity/E2E remain unchanged. Shared report-row exclusion distinguishes movement number from page footer by matching a dated companion column. Local framework profile:1,404passed0fail/error/skip (coverage-discount-advance-selection-local.log). This count is framework verification, not ERP acceptance cases.

Loyalty follow-up is read-only: owned phone still has5points/amount1 after normal POS deletion. Published API provides no phone-ledger reset route; shipped UI uses the same POS delete endpoint as fixtures. Retained exact owned phone journal/branch, restored original branch option; no invented deletion/reset or further loyalty movements. Four formal loyalty cases remain unexecuted/unintegrated. Two commission reports remain user-deferred. Catalogue has68 partial report evidence rows,1pending loyalty and2deferred; partial does not mean all columns/filters/activity/tax combinations are complete.

Stagnation filter continuation adds a distinct conflicting-customer case and positive baseline to conflicting-agent exclusion. Same-day end-date boundary still requires isolated replay/classification. Manual Excel/HTML remain frozen at the user's request. Source baseline a033c5c843 remains unchanged; current HEAD75fc13b0 on TestCodeex and existing dirty user/task changes preserved.

- 2026-11-03 operational-screen priority: added four independent UnitListFilterValuesTest cases reusing ProductScenarioTest/ProductsTestData/UnitePage/DisplayedTableRow; exact names/codes, selective search, missing search and reset. Own unlinked units cleaned per case by existing lifecycle. Standalone unit-list-filter-review XML plus products suite; quick suites unchanged. Prepared/compiles; local contracts and live execution pending. Active report batch closes before screen qualification; no competing mutations.

- 2026-11-03 screen depth:Unit4passed98452ms,CarColor7passed100636ms,ConcreteCasting7+Cement7passed212521ms. All3task branchesDELETED. Existing POM/scenario/fixture cleanup reused, each operation remains a separate acceptance case. Added focusedXMLs and exact activity business selection for3masters, excludedquicklevels. Added screen catalog entries and contract proving inherited methods receive their own Arabic narrative. Final local check running; latest completed profile passed before catalog additions. Actual count will be taken from the final log. No full screen completion claim: list/filter/linked-state coverage continues. ManualExcel/HTMLfrozen.

- 2026-11-03 Concrete list depth: observed actual code/name columns and native search controls on CastingTypes/CementTypes, then added4independent cases per screen using existing ScreenPage/DisplayedTableRow and BasicDataScenarioTest. All8formal cases passed; cleanup/branch confirmation pending at this checkpoint. Existing master lifecycle21+Unit4alreadyqualified with deleted branches; total new successful operational invocations33sofar, not all-screen completion. Focused list XML and exact Concrete business selection prepared; quick levels unchanged. Last local1412passed; updated selection replay running.

- 2026-11-03 extended Concrete screen preparation:4separate master classes/28independent inherited cases reuse existing master scenario with no-op extension hooks for extra fields/row action/abandon navigation. Focused ConcreteMasterFormPage uses original verified Cars/Drivers selectors, dates and SVG action. First live interrupted without outcome after2finalized cases; Cars abandon had test-side modal-close error (actual full page screenshot verified). Correction navigates back to exact list for Cars/Drivers/Projects. Exact CleanupRunExecution recovered3owned Cars records,remaining0,branchc36ca7ce2b6f0c39DELETED,journalempty. Original failure/interruption preserved;28not claimed executed. Observed free RAM under1GB; local and live checks now sequential with per-command JVM heap cap only, no repository performance/configuration change. Final local verification running; no manual artifacts regenerated.

- 2026-11-03 operational72qualification across focused rounds:7named master screens now have8independent lifecycle cases each (create/read,notes reopen,edit,required Arabic name,abandon,cancel delete,confirm delete with control,cancel edit), plus12list/search cases forCarColors/Casting/Cement and4Unitlistcases. Extended28round23passed/5test-side ISOdate readback errors; exact12case correction replay passed and resolves5errors, verifies stored driver identity/type and6cancel edits. CarColorcancel1passed63767ms. All involved branchesDELETED; original failures retained. Extended4lists16cases prepared using observed headers including car plate and driver nature, now running; local1415passed0fail/error/skip. Existing separate maintenance audit still reports9catch diagnostic findings outside new coverage files; not a maintenance-green claim. ManualExcel/HTMLremain frozen.

- 2026-11-03 requested current case count:1324unique XML-selected methods (ERP1171,HR153); standard regression1035,Smoke13,Sanity57,E2E41overlap. Count obtained by parsing current XML selections/reflection, excludes local framework/internal/legacy/refactor suites; not expanded DataProvider rows or pass count. Read-only snapshot only; frozen1208manual artifacts not regenerated. ExtendedConcrete list first round7formalpasses9searchtimeouts plus1diagnostic,allownedbranchDELETED. SearchInput native no-blur exact-value replay underway before application classification.

- 2026-11-03 continuation after user request:current observedHEADae3b072a differs from previous75fc13b0; committed accumulation reviewed for impacted scope and local changes preserved, baseline remainsa033c5c843. Nine search failures repeat with existing SearchInput.submit (verified inputvalue+ENTER without prior blur); no application classification before binding diagnostic. Added separate ConcreteDriverNatureTest with5observed types, exact saved identity/type and reopened radio check; source compiles and focusedXML/provider/Arabic narrative contracts pass in target/driver-nature-local-contracts-2026-11-03.log. Live pending current exclusive run/cleanup; standaloneXMLonly, no quick suite addition.

- 2026-11-03 Concrete driver natures:5native invocationsPASSED177897ms (PumpDriver,MixerDriver,Assistant,PublicDriver,Operator), exact ownname/identity/type readback and native selected radio after reopen. BranchDELETED; proofconcrete-driver-natures-qualified-native-2026-11-03.json. One unique method,not5methods. Concrete-only business integration and quicklevel exclusions verified by focused contract. Full local1418passed0fail/error/skip includes search guard and exact issue matching; Cars3guarded liveclassification replay running. Search capture failure preserves original timeout as cause; no assertions weakened. Excel/HTMLstillfrozen.

- 2026-11-03 Cars3guarded failures reproduced181477ms; each exact query reached one idle table and input. BranchDELETED. RawAllureNEEDS_REVIEW traced to inherited declaring fullName instead of concrete testClass. Metadata issue lookup now resolves concrete method only when Java reflection proves original declaring method; originalfullName/history neverchanged. Regression contracts reject Drivers/otherdeclaringclass redirection. Offline reclassification of3archived failures produces correctAPPLICATION_DEFECT/CONCRETE-CAR-SEARCH001..003 and preserves rawfiles. Full localprofile running; no unnecessary ERP rerun for metadata fix.

Final compatible local verification:1,419passed0failures/errors/skips; coverage-inherited-issue-compatible-final-local.log. Prior metadata regression resolved with original-first lookup; old assertions preserved. OfflineCars3classification passed,rawresultsunchanged. No native run active; all newtaskbranchesdeleted. Current count1,325uniqueXMLmethods; manualartifactsnotregenerated. Remaining Drivers/Projects search binding and broader operational screen depth open; baseline not advanced.

- 2026-11-03 deeper screen continuation:Drivers/Projects6guarded search failures confirmed371388ms,allownedbranchDELETED; one exact issuegroup per screen, no sharedbackendassumption. Offline6archived failure classifications passed,rawunchanged. Prepared14native code sort methods across7activitymasterlists with independent ascending/descending cases and exact row-column checks; Concrete12focusedXML. ScreenPage delegates small ScreenTableSorting component and remains400lines; no globalrefresh/performancechange. Full local suite running before live sorting; quicksuites/manualartifacts unchanged.

- 2026-11-03 sort first round intentionally stopped after confirming test-side expected-record mismatch (actual descending4,3,2,1correct; expected only latestpair while earlierpair retained until classcleanup). Exact stoppedtask JVM and childdriver only terminated; CleanupRunExecution recovered4ownedrecords,remaining0,branch1004f3cfcf055906DELETED. Fixed oracle independently sorts codes of all records created by this class and rechecks every rowcolumn, without ignoring extras. Original finalized results/screenshots retained. Two driver identity negative cases prepared from observed validation. Full local verification running before corrected combined14case live; manualartifactsfrozen.

- 2026-11-03 guarded sort continuation confirms Cars/Drivers complete owncode sets remain descending despite nativeheaderascending. Descending transition now establishes opposite baseline first; it fails there, not independently proving descending sortbug. Original successful default-descending results are not treated as transition qualification. Blank identity mandatory behavior isOPEN; numeric control rejects letters by clearing input. Revised supported tests explicitly verify rejection without save and cancellation-preserved identity. Added5standalone carplate/driver-nature field edit/cancel/reopen cases using API-ownedfixtures and existingPOM; not executed yet. Current8case guarded native round/cleanup underway; no competinglive.

- 2026-11-03 field detail qualification:7PASSED168095ms,ownedbranchDELETED. Car3UIreopen/plateedit/cancel exactnames/type/plate,stableID/code/otherfields; Driver2naturechange/cancel exactidentity,reopenedchoice;2supported numericinput rejection/cancel-clearedidentity. BlankmandatoryruleOPEN,unsupported original negatives preserved separately rather than reported as appbugs. Concrete-only business detailclass integration prepared; quicklevels excluded,localcontractnext. CarColor2sort+1read-onlytablecontrols live underway; no extra probe fixture to contaminate expectedsortcode set. ManualExcel/HTMLfrozen.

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

## 2026-11-04 — First authorized GitHub Smoke dispatch

- Corrected the earlier stale remote-tracking diagnosis after fetching origin: main at 873f6d404ef57b2f3af24b9d4eb432d0a9636740 already contains erp-live.yml. Local HEAD remains 43e9ce15915161827b75dc2ed7e715daeb38cda6.
- An older restaurant-smoke-demo.yml is intentionally disabled; it is not the supported live entry.
- Installed GitHub CLI, configured the missing GitHub execution environment and encrypted tenant-specific secrets from existing local configuration without recording values here.
- User-authorized Smoke dispatched with Restaurant, NET_BASED, TRANSACTION, PERIODIC, additional tax disabled, hosted runner and requested browser limit 6. Hardware safety caps remain active; six actual concurrent browsers is not guaranteed.
- Run 41727863490 on main: job started; checkout passed and Java setup in progress at observation. No test outcome or cleanup completion is claimed.
- No source changes, commit, push or merge performed. Existing analysis baseline remains unchanged.

### GitHub Smoke startup failure and prepared correction

Run 41727863490 completed in approximately 44 seconds with failure before the live-test step. Secret validation and Java compilation passed. PowerShell split an unquoted dotted Maven property, producing Unknown lifecycle phase .includeScope=test. No ERP test or fixture provisioning was reached. Quoted every Maven/Java -D argument in erp-live.yml. Local dependency classpath generation now passes (target/github-classpath-fix.log), Java accepts quoted system properties, and git diff --check passes. Publication/re-dispatch is pending explicit commit/push authorization; no application assertion or fixture policy changed.

### Authorized retry completed

- User explicitly authorized commit/push and retry. Workflow correction committed/pushed on TestCodeex as 98bb4b3f9cb420d1972c886f7b37e9c71b005dce; main was not modified or merged.
- Run 41728779065 completed successfully: job 666 seconds; 11 Smoke cases plus one branch-policy verification passed, zero failures/skips. Requested maximum 6 was safely reduced to 1 on the hosted runner. TestNG ignored method entries are unselected methods, not failed or skipped executions.
- completion.json confirms created=true, cleaned=true; owned branch state confirms DELETED. Results and recovery artifacts downloaded to outputs/github-41728779065.
- The Linux Allure launcher lacked its executable bit after ZIP extraction, so GitHub success did not imply HTML generation success. Generated HTML locally from the unchanged downloaded results. Prepared a focused source correction restoring owner execute permission on non-Windows launchers, including cached launchers; compile passed. Linux execution of that correction is not claimed.
- Full historical analysis baseline remains unchanged; this is scoped execution and launcher evidence only.

## 2026-11-04 — GitHub browser selection policy

User explicitly requests GitHub browser selections 3..6 without automatic hardware reduction, while local selections remain 1..6 with resource protection. Added an overridable resourceWorkerLimit on the existing business listener; only the GitHub entry overrides it. No environment flag changes local behavior, no global resource policy change, and no ownership, capacity, branch concurrency or exclusive-class scheduling guard is removed. GitHub choices and validation reject counts outside 3..6. Regression contracts exercise both listeners on identical constrained hardware.

The user's run 41737934375 used main at 873f6d40 and failed on the old unquoted Maven property. The successful prior run used TestCodeex at 98bb4b3f. GitHub web dispatch requires no local shell; documentation now distinguishes the selected branch from PowerShell executing internally on the runner. Main integration remains a separate merge authorization boundary.

GitHub worker policy verification: full offline Maven CI verify passed; workflow YAML choice validation and git diff checks passed. Live concurrency 3..6 is implemented, not claimed performance-qualified. Local hardware ceiling remains unchanged. The initial focused verify passed tests but caught an EOF formatting change introduced while that command was running; final formatter/full verify resolves it.

### 2026-11-04 — PR62 platform check recovery

At 52a9913d, Ubuntu CI failed because ScenarioCaseDescriptionTest converted Windows path separators only before Class.forName. Fixed both separator forms with an actual class-resolution regression check; no description/coverage assertion removed. Scoped commit 7a0a6771 pushed, preserving concurrent user documentation changes. Focused local verify passed 10 tests. Remote run 41791605277 succeeded on Ubuntu (90s) and Windows (176s). PR62 marked ready for user review/merge; agent did not merge or start live ERP tests. Historical analysis baseline unchanged.

### 2026-11-04 — Sanity framework remediation

Scoped fixes for run 41792390709: condition-wait for loaded adjustment item (failure screenshot already contains it), GitHub-only Arabic case/configuration progress and heartbeat, retained audit artifact paths, pending recovery path evidence and inventory-audit-masters protection. Existing POS-CREDIT-001 and REST-RETURN-001/002 expectations preserved. 1,441 offline tests passed; the final formatting-only gate passed after documentation normalization; maintainability zero. No live rerun or forced cleanup. Original branch deletion remains unverified with cleaned=false. See docs/testing/evidence/github-sanity-remediation-2026-11-04.md. Concurrent user documentation changes preserved; broad analysis baseline unchanged.

### 2026-11-04 — Focused report date filter XML

Added src/test/resources/report-date-range-testng.xml selecting seven existing enabled methods: two advance-consumption date exclusions, quotation start-date exclusion, order end-date exclusion, two item-stagnation end-date boundaries, and restaurant discount end-date exclusion. Existing business-profile applicability listener reused without adding a business.level or expanding other suites. No new business assertions or live execution. Public/NET_BASED item stagnation and restaurant discount groups require their respective activities; without a selected profile run the appropriate XML test group only. Loyalty date filtering remains excluded due to the existing cleanup blocker; HR stays separate. Reflection/XML verification confirmed seven unique enabled methods. Source baseline unchanged; unrelated local documentation edits preserved.

### 2026-11-04 — Regression business matrix preparation

Added an independent regression-business-matrix-testng.xml/IntelliJ entry. Planner enumerates 72 unique valid combinations, beginning with the user's choice; first-round method scope exactly equals the existing applicable Regression plan. Shared general methods run once; operational financial/stock and activity-contract methods are conservatively keyed by full combination. No same method/combination duplication; original data providers remain intact. Existing BusinessStabilityChild gains optional exact matrix-method restriction and validates final scope before executing; ordinary stability requests retain unchanged behavior. Each child reuses owned branch provisioning and cleanup and isolates report folders; uncertain cleanup stops subsequent rounds. No global unsafe scheduling and no live run.

Documentation: docs/testing/BUSINESS_REGRESSION_MATRIX_AR.md. Tests cover all 72 combinations, original first-round scope, one-time general method selection, all-round profile checks and filtering without empty-class re-enablement. Focused Maven verify passed (target/business-matrix-plan-verify.log). Broad analysis baseline unchanged. Known audit-history cleanup blockers may prevent finishing the live matrix; do not force-delete them or claim full product coverage. This entry is local only and excluded from nested XML selection to prevent nested branch locks.

Matrix dialog clarity correction: dedicated chooseRegressionMatrix entry now displays the matrix run title and fixes/disables the Regression package selector. Ordinary Business/XML dialogs retain their existing behavior. Scoped local tests and formatter evidence: target/business-matrix-dialog-verify.log and target/business-matrix-dialog-format.log. No live execution initiated.

### Native IntelliJ matrix and authorized restart

Replaced the matrix XML subprocess bootstrap with native TestNG suite planning/listeners, preserving branch setup/cleanup and stopping future execution after uncertain cleanup. Full offline CI passed 1,448 tests. User-authorized old run recovery confirmed owned branch deletion. Started the replacement through IntelliJ and visually verified individual case tree/results (3 passed / 1,176 first-suite methods). Requested three Headless browsers was locally resource-capped to one; left running for user handoff. See docs/testing/evidence/native-intellij-matrix-handoff-2026-11-04.md. No all-round pass claim; no baseline advancement.

### 2026-11-04 — Optional local hardware protection verified

Local Business/XML/matrix/stability selections now carry resourceProtection, default true for backward compatibility. Unchecking automatic RAM/CPU reduction preserves the chosen 1..6 count. Native local selector and script entry support the same opt-out; script uses -DisableResourceProtection. GitHub remains independently 3..6 without hardware reduction. Capacity, ownership, branch locks, cleanup and exclusive scheduling remain unchanged.

The earlier full-check log has no conclusive completion marker and is not claimed successful. Final isolated-build verification passed 29 focused tests with zero failures/errors/skips and Maven BUILD SUCCESS: target/optional-resource-final-check.log. This verification used target/optional-resource-final-check to avoid changing a user-started IntelliJ run's loaded class directories. PowerShell AST and maintainability checks passed. No live run stopped or started by this task; existing execution does not inherit changed choices. Historical baseline unchanged.
- 2026-11-04: Added Start-ERP.cmd, Start-ERPDesktop.ps1 and a standalone RTL desktop launcher with searchable suite descriptions, business/environment/browser settings and streamed logs. Reused BusinessStabilityChild, BusinessRunListener and progress listener behind an opt-in desktop flag. Credentials travel over stdin; per-run artifacts and isolated build directory are preserved. See docs/testing/DESKTOP_LAUNCHER.md. Historical analysis baseline unchanged; no live suite started.
- 2026-11-05: Diagnosed native matrix blocked-round configuration failure cascade after first-round recovery remained pending. Stopped the confirmed non-executing process, preserved all evidence, and added method interception plus blocker/unstarted-round summary fields. Added 72-round synthetic coverage; no external cleanup or new live run. See matrix-block-cascade-2026-11-05 evidence.
- 2026-11-05: Added native matrix audit-phase isolation/retention and shared AppDatePicker migration for observed new range/single-date controls. Full isolated local CI: 1458 passed, no failures/skips. Read-only sales/purchase/form/report date probes passed with no documents saved. Generated separate first-round report preserving original results and genuine failures; historical baseline unchanged. See date-picker-and-audit-retention-2026-11-05 evidence.
- 2026-11-05: ERP Studio revision 2 replaces the generic desktop form with RTL suite cards, grouped settings, a persistent summary, local progress and GitHub run monitoring. GitHub integration reuses erp-live.yml and stored CLI/Git authentication, excludes ERP secrets, follows the exact dispatch run identity and never automatically resends uncertain requests. Read-only live GitHub checks passed; active IntelliJ run preserved. See DESKTOP_LAUNCHER.md and DESKTOP_UI_DESIGN.md. Historical analysis baseline unchanged.

- 2026-11-05: Corrected shared old/new date routing for legacy placeholder selectors, voucher/stock readback, financial entry, partial debt-report ranges and native reversed-range checks. Retained legacy paths and financial assertions. Added offline compatibility contracts; see docs/testing/evidence/date-picker-compatibility-2026-11-05.md. No new live execution or baseline advancement.

- 2026-11-05: Corrected report text-date routing, invoice header identity/date aliases and numeric/date ordering; added page-size 15 coverage; moved empty-branch draft calculations onto existing owned API fixture/scenario cleanup; qualified unknown-login names through LoginUsernames. Kept unresolved partial-code, persisted-tax, wrong-activity replay and report/network failures visible. See docs/testing/evidence/filter-and-draft-corrections-2026-11-05.md. No live run started or baseline advanced.

- 2026-11-05: Scoped reservation progress to Concrete with NetBased tax, applied existing business applicability rules before failed-run branch planning, and recorded omitted methods separately. Declared the two draft suites' existing discount/tax requirements. Added request evidence to partial-code filtering while preserving its row checks. Focused verification passed 23 tests.

- 2026-11-05: Fixed IntelliJ single-test launches being intercepted as saved failed-run replays. Temporary suites require an explicit failed-suite identity. Focused local tests and formatting passed.

## 2026-11-05 - Private GitHub visual monitoring

- Added authenticated periodic browser snapshots, actual test counters and attach-by-run-link monitoring to ERP Studio. Login screens are excluded; the existing Java run/cleanup entry remains in use.
- Read-only GitHub inspection confirmed the latest Cloud smoke succeeded. Previous Test authentication failed without an HTTP response before any test or branch creation.
- Local suite: 1511 tests passed; two Node contracts passed. Remote publication remains unverified until a new workflow runs with these changes. No commit, push, CI dispatch or live ERP mutation. Historical baseline retained; unrelated working changes preserved.

## 2026-11-06 - Cleanup phase attribution and safe reductions

- Inspected active-run evidence read-only; legacy record totals do not establish server-only or wall-clock time. Added per-record guarded reads/deletes, browser dispatch, transport overhead, lock and journal timing, with thread/interval identity and unknown-response counters.
- Removed create-only component traversal on ERP reads/deletes, reused immediate verified basic-data readback before retries, and preserved nested dealer response status to avoid false transient retries. Existing ownership, branch guards, reverse dependencies and journals remain intact.
- Added Java/embedded-JavaScript/Python local contracts and a read-only summary command; see docs/testing/CLEANUP_TIMING.md. Active run untouched; isolated build only, no external operations. Historical baseline remains unchanged.

## 2026-11-06 - Bound final worker-store cleanup concurrency

- Preserved early report opening. Reviewed the completed restaurant Smoke tail: three independent two-store scopes were finalized sequentially through one recovery browser.
- Propagated the selected browser bound to final cleanup, with at most three owner-thread sessions. Added exact-context/disjoint-journal preflight, sequential fallback for shared/uncertain resources, and wait-all failure/interruption handling. Existing branch mutation and account locks remain; manual recovery is unchanged.
- Empty scopes no longer open a cleanup browser, successful record cleanup avoids an identical final journal callback, and finalization wall time is recorded separately. Added local safety/concurrency contracts; live savings remain unverified. Source HEAD 4af091ec; prior task HEAD 2ea7eebe; historical baseline retained and previous local changes preserved.

## 2026-11-07 - Correct final store cleanup overlap after the live trial

- Compared both authorized Smoke runs: all 12 cases passed, but the new finalizer retained two stores/accounts and their branch after HTTP 500 responses. A shorter failed tail does not qualify parallel deletion; settings-dialog time also affected the IDE comparison.
- Serialized shared-helper Stores deletion/readback with other Stores operations and branch membership updates under the existing branch monitor. Kept independent cleanup, account locking, early report opening and recovery evidence. Added store-lock timing and two scheduling contracts.
- Focused local validation passed 24 contracts; full verification is tracked in synchronization state. No additional live activity or recovery. HEAD remains 4af091ec and the historical analysis baseline is unchanged.

## 2026-11-07 - Coordinate unit cleanup after SQL transient failures

- Reviewed last Smoke: 12 business cases passed, but one Units DELETE exhausted three attempts and kept its borrower pending; final stores were not attempted. Recorded overlapping cleanup as evidence without asserting a server root cause.
- Routed core Units cleanup through one fair, ownership-verified deletion gate across modules. Added recognized-SQL-only 250/500ms cooldown before required readback, retaining the original three-attempt ceiling, context/ownership protection, failure visibility and recovery. Other entity rules and HR remain unchanged.
- Added local scheduling/backoff contracts; 55 focused checks passed. Full verification is in synchronization state. No additional live activity or recovery; source HEAD and historical baseline unchanged, previous local changes preserved.

## 2026-11-07 - Dedicated three-invoice tax/discount matrix

- Added sales-invoice-policy-matrix-testng.xml and native IntelliJ configuration ERP - Sales invoice policies. Its case XML includes only sales/POS/restaurant invoice reviews and the existing sales selected-discount check; purchases are excluded.
- Reused the XML review lifecycle for six sequential tax/discount combinations, with existing per-round branch ownership and cleanup gates. Fixed standalone selection to its intended file and restaurant activity. Added distinct nested suite names and tax/discount XML parameters; actual Allure adapter contracts prove six separate history IDs rather than hidden retries. Existing four-invoice/three-tax behavior remains unchanged.
- Preserved coverage limits explicitly: POS/restaurant numeric lifecycle cases currently apply zero discount even when branch discount type changes. Nonzero discount assertions are supplied only for sales; no unverified cashier locator or ERP behavior was invented.
- Focused local contracts passed 24 checks; full verification tracked in synchronization state. No live ERP execution, recovery, commit, push or CI dispatch. Historical baseline retained.

## 2026-11-07 - Desktop invoice review entry

- Added a visible local ERP Studio shortcut and searchable label for the six-combination invoice review. The desktop form applies restaurant activity and indicates both discount levels and all tax policies.
- Routed the selection through the existing XML review listener and verified cleanup of every round before marking desktop completion. Historical baseline retained.

## 2026-11-07 - Readable invoice review results

- Grouped invoice monetary assertions by stage. Passing groups use one step. Failing groups identify each differing field with expected and returned amounts. The invoice wait and amount tolerance retain their existing contracts.
- Surfaced the direct failure reason and invoice policy combination in the HTML summary, with tracking and evidence available in expandable details. No live ERP run was started for this reporting change.

## 2026-11-07 - Compact shared test reporting

- Condensed consecutive recorded successful checks at the same report level into one summary. Business actions, failure positions and attachments remain visible. Applied the same reporting to Coverage and HR checks that use the shared listener.
- Shared decimal comparisons now produce a single recorded check. HTML failure summaries retain available hard and soft assertion differences in Arabic. Fail-fast behavior and original evidence remain intact.

## 2026-11-07 — React Studio preview

Added a separate Windows launcher for local Smoke with an Arabic React interface, existing business settings and live progress. The report becomes available independently of the cleanup stage. Java continues to own execution, reporting and cleanup. Source HEAD is `7fea1e41` and the historical baseline remains in place.

## 2026-11-07 — Guided React launcher

Replaced the React preview's dense form with a four-step Arabic journey, per-field explanations, full settings review, progress guidance and explicit disconnection feedback. Kept the preview on the existing local Smoke entry. Production frontend build and simulated browser journey passed. The branch remains TestCodeex at 7fea1e41 with prior local implementation changes preserved.

## 2026-11-07 — Unified React local and GitHub execution

Connected the React Studio to the existing ERP XML catalog, including local invoice-policy review and all-business regression. Added matching GitHub preflight, dispatch, exact-run attachment and visual monitoring through the existing client/workflow. Retained separate HR setup, audit-branch retention and dependency-ordered cleanup. Local synthetic verification is recorded separately from pending live qualification.

## 2026-11-09 - Expand coverage in the original Selenium project

Added the sales list and activity review XML to the Studio picker. The selection combines 60 existing regression methods without duplicating the regression inventory. The payment-filter reset now rechecks all restored amounts.

Added 19 enabled TestNG methods across sales, restaurant profit, purchase lists, warehouses and financial vouchers. The methods expand to 29 cases. Updated the organized screen and module suites, regression, Studio catalog and structured Arabic Allure descriptions. The generator retains the published Concrete reservation report path. The source head for this work is `366a89ef` on `TestCodeex`. The repository-wide analysis baseline remains `a033c5c843`.

## 2026-11-14 — HR selection in React Studio

Added local HR regression, review, journeys and individual screens to the normal Studio picker. HR uses the selected Cloud/Test account and its configured or explicitly entered ERP login URL. The independent HR runner preserves serial execution, workspace locking, and the existing fixture cleanup. Corrected stale HR catalogue counts after the earlier removal of one table method. ERP suite membership and default standalone HR settings are unchanged. Source HEAD: `cfabae3a`; the repository-wide analysis baseline stays `a033c5c843`.

Added the centered HR primary card and HR coverage to normal desktop/Studio and GitHub levels. The runner executes one employee-creation method for Smoke, eight focused methods for Sanity, three journeys for E2E, and the full 152-method package for Regression. It retains combined counters and failure status while verifying each stage's cleanup.

## 2026-11-15 — Align HR with ordinary run settings and lifecycle

HR selections use the normal Studio settings and the desktop and GitHub run lifecycle. Combined levels include HR in one TestNG plan on the prepared branch. HR cases share reporting, failure capture and replay. Cleanup review includes HR fixture, movement and payroll journals.

Moved the dedicated HR quick card into the standard module selector. Local Studio resolves login URLs from saved tenant configuration.

Restored explicit local request URLs across all Studio modules. History restores the explicit URL for replay, and the run uses the saved tenant URL only when the request omits the URL.

## 2026-11-16 — HR dashboard readiness

Verify the mounted HR dashboard before case setup and allow one fresh browser attempt on a startup timeout.

Replaced fresh-browser retries with one HR tab reopen from the same ERP session.

Recorded the latest HR E2E startup failures and added sanitized entry diagnostics for blank tabs, browser errors, unexpected origins and incomplete workspace initialization.

Refresh the authenticated ERP page and clear supported Chromium HTTP cache before reopening HR in the same session.

Added guarded HTTPS upgrade and explicit tenant HR origin support after the next saved E2E run identified an origin mismatch.

The authorized live run identified the final workspace origin and the default-branch handoff. Configured the tenant-specific origin locally and confirmed dashboard readiness. Branch selection experiments did not activate the prepared branch and were removed. The fixture guard still blocks cases on a mismatched branch.

Integrated the verified native HR branch selection into prepared Studio runs. The fixture guard pins the HR workspace ID, and recovery journals retain the owning ERP branch ID.

Reviewed run 28c5564a-a896-47ee-a062-9128a9e71eca. All 117 skipped invocations shared a branch activation setup timeout. Added guarded same-session branch reselection and corrected two payroll print assertions that assumed a table for the detail layout. Saved the grouped evidence inventory in docs/hr/evidence/run-review-2026-11-16.json.

Full HR regression d977389d-fc8e-457e-972c-bdc247a5fff9 completed with 512 passes, 31 application failure invocations and 16 attachment skips caused by a Chrome renderer startup failure. Added one narrowly scoped initial HR session retry. Replay a7740317-53c6-4ec0-b598-337f7d251813 executed all 16 matching invocations successfully. Both branches were deleted. Consolidated results are 528 passes and 31 application failure invocations with no unresolved skips. Evidence is in docs/hr/evidence/full-confirmation-2026-11-16.json.

On 2026-11-17, investigated HR startup in Smoke run dbcdef19-1612-434a-98d5-f5dd1c5044a8. Configured the observed Test HR destination locally using the existing origin override. The focused replay then exposed a host-authentication request rejected with HTTP 400 and User.NotAuthenticatedErrorMessage. The case remains blocked. Added route and authentication rejection fields to readiness diagnostics. Evidence is in docs/hr/evidence/smoke-entry-review-2026-11-17.json.


## 2026-11-18 — MIN-PERF-D1 authorized Smoke comparison stopped

Four of six authorized sequential Cloud / Demo ERP Smoke runs executed with the same 12 invocations and three-browser limit. All 48 invocations passed. A1/B1/B2 confirmed all six stores and branch removed; A2 confirmed only two of six stores removed and retained six recovery journals. Stopped immediately without A3/B3 or recovery. Evidence and source snapshots are retained under `target/smoke-ab-d1-20261118-01` and the detached A/B worktrees. No performance conclusion, HR, CI, commit or push. See `docs/testing/MIN_PERF_D1.md`.


## 2026-11-18 — Exact fourth-run recovery and final Smoke runs

Recovered only the fourth benchmark run with existing ownership, dependency and balance guards, retained original failure snapshots, and confirmed branch deletion. The direct failure was Stores DELETE HTTP 500 with a hidden inner exception; normal exact recovery succeeded. Fixed the ignored benchmark observer to retain full causal stacks. No fixture or application code changed. Resumed 05-A (625.069s) and 06-B (641.778s), both 12/12 passed and 6/6 stores/branch removed. All six branches deleted; 72 passes, zero failures/skips/configuration failures. Fourth original lifecycle remains invalid; no aggregate speedup claim. No HR/CI/commit/push.


## 2026-11-18 — SALES-BROWSE-AB-B1 six-run comparison

Executed the user-approved pinned-B Cloud / Demo case/class comparison with unchanged purchases, three-browser limit and existing cleanup safeguards. All 60 invocations passed; all six branches deleted, pending journals empty. Browse invoice counts were 14/case run versus two/class run, with observed median paired total saving 212.051s (30.51%). No fixture/application source or default changed. Resource pauses, including a 2h32m gap before the final run, are documented as confounds. Scoped helper compilation, exact selection/settings/source/build integrity and fixture-identity cleanup verification passed. No HR, CI, commit or push.


## 2026-11-18 — Default sharing for seven measured sales cases

Added measured sales policy: class sharing only for the exact seven qualified Invoice.SalesListCoverageTest methods, case elsewhere, explicit case opt-out and existing explicit legacy overrides preserved. Local Studio switch defaults on for this limited policy. Sharing evidence/replay version 3 records exact qualification and rejects old meaning. Purchasing and fixture/worker recovery source behavior preserved. Updated the local API stub's existing dealer filter for mixed fixture tests. All 95 focused local Java tests, TypeScript/UI build and scoped formatting passed. No live run, HR, CI, commit or push.


## 2026-11-18 — Measured-default live qualification

Executed one explicitly authorized Cloud / Demo ten-invocation round using the new measured default without sales/general overrides. Ten passed; two browse invoices reused across all seven qualified methods, fixed purchase case/save control passed. All four shared worker stores and branch deleted, pending journals empty. User explicitly disabled resource protection for this round only; data/capacity/locking/cleanup safeguards unchanged. Elapsed 605.296s; no comparative speed claim. No source change, recovery, HR, CI, commit or push.


## 2026-11-18 — NON-HR-PERF-D1

- HEAD الحالي `0efb364b6d0927b4d4c6ebee0e613b143a0f5576`، والمرجع التاريخي `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a` محفوظ.
- تنفيذ مشاركة محروسة لقوائم النشاط، وفلاتر مشتريات اختيارية، وتقليل المخزن الثاني داخل نطاق الفلاتر فقط، وتوازٍ اختياري للكلاسات السبعة. لا تغيير لافتراضي المبيعات المقاس أو المشتريات العادية أو رحلة E2E.
- تمرير الإعدادات المحلية وحفظها في Studio وإعادة المحاولة، ورفع `FixtureSharingSettings.VERSION` إلى 4؛ الأدلة القديمة محفوظة ورفض إعادة تفسيرها.
- التحقق المحلي: 251 Java + 28 JavaScript، وTypeScript وبناء Studio؛ لا تشغيل HR أو Regression أو ERP حي أو CI، ولا commit/push.
- [التقرير والاقتراح الحي](../testing/NON_HR_PERFORMANCE_20261118.md). التوثيق والإضافات المحلية الأخرى محفوظة، والخط العام لم يتقدم.

## 2026-11-18 — Optional feature tour no longer blocks native actions

Added `FeatureTourDismissal` through the existing browser decorator: scoped native Next/Close handling, immediate absence path, late/repeated-tour checks and bounded failure without dismissing business dialogs. Test client assets and the retained failed-preparation screenshot establish the control contract. Added ten regression contracts to the local suite; 36 focused contracts passed. Studio child build refreshed locally; no live ERP/HR suite, recovery, mail, CI, commit or push. Historical baseline `a033c5c8` and current `TestCodeex` HEAD `0efb364b` remain unchanged; unrelated working-tree changes preserved. [Evidence and limits](../testing/DESKTOP_LAUNCHER.md#optional-erp-feature-tour--2026-11-18).

## 2026-11-18 — Delayed feature tours during readiness waits

The next run retained seven screenshots with the tour, a purchase-edit timeout in its native handler and an independent POS balance failure. Replaced action-only handling with a scoped per-document watcher that uses the tour's own handlers and remains active while Selenium waits; added one safe retry only for an explicitly tour-intercepted click. Preserved application assertions and unresolved run cleanup evidence. Verification: 41 focused Java contracts, 29 JavaScript contracts including ten watcher cases, and six synthetic real-Chrome checks passed. Updated the local Studio child build and local-checks test selection; no CI triggered or ERP/HR live rerun/recovery. Baseline `a033c5c8`, HEAD `0efb364b`, unrelated changes and historical evidence preserved. [Details](../testing/DESKTOP_LAUNCHER.md#optional-erp-feature-tour--2026-11-18).


## 2026-11-19 — NON-HR-PERF-Q1: توقف وظيفي مع تنظيف مؤكد

- موافقة المستخدم على مراحل التأهيل الـ37 على Cloud / Demo، ثم توجيهه الصريح بتعطيل حماية الموارد لهذه الخطة وحدها. بقيت حواجز الملكية والسعة والفرع والتنظيف.
- إعادة تجميع النسخة الحالية و49 اختبارًا مركزًا ناجحًا؛ تدقيق 37 خطة اختيار محلية و3165 بصمة مصدر وbytecode.
- التشغيل الوحيد `01-PURCHASE-A`: ‏13 invocation؛ خمسة نجاح، ثمانية فشل مبكر عند قراءة `paid` في تجهيز الفلاتر، صفر skipped/configuration/observer failures. حالتا حفظ المشتريات الضابطتان وحالتا المبيعات والتحقق من السياسات نجحت.
- تنظيف طبيعي كامل: المخزنان المشتركان والفرع محذوفون، ولا جورنالات معلقة. `STOPPED_FUNCTIONAL_FAILURE_CLEANED`؛ بقية الـ36 لم تبدأ. لا عينة مقارنة أو نسبة سرعة.
- حفظ الأدلة وبصمات 264 ملفًا؛ لا تغيير assertions، ولا استرداد أو تنظيف واسع، ولا HR/Regression/CI/commit/push. [التقرير](../testing/NON_HR_PERF_Q1_20261119.md).


## MCP connector — 2026-11-26

Added mcp/ with an Arabic domain/username/password connection page, OAuth PKCE and isolated Selenium sessions. Local protocol checks passed. Real account linking and public ChatGPT hosting remain pending.


MCP native-form origin fix (2026-11-26): changed Referrer-Policy from no-referrer to same-origin. Browser form navigation now retains its source origin. Existing Origin and cookie checks are preserved. Local protocol regression checks and an actual in-app browser form submission against a mock ERP worker passed. Real account relinking remains pending.


MCP worker transport repair (2026-11-26): Selenium JSON output was pretty-printed across multiple lines, but the gateway reads line-delimited JSON. Worker replies now use compact JSON and explicit UTF-8. A real Java transport regression test covers success, Arabic/newline content and errors. Safe stage/class diagnostics replace ambiguous login failures. Real Binfares login and authenticated home inspection passed using existing local account configuration. Codex OAuth linking completed successfully. Public ChatGPT hosting remains pending.


Official MCP discovery (2026-11-26): user supplied the vendor connector https://mcp.plugin-soft.com/mcp. Verified OAuth metadata and plugin:read scope. Replaced the local Codex endpoint with the vendor endpoint and stopped the task-created local gateway. Official user account linking is pending. This supersedes the custom gateway approach for reporting. The vendor connector currently advertises read access.


Official MCP OAuth persistence repair (2026-11-26): CLI login success alone did not establish persistence. A fresh app-server reported notLoggedIn and Auth required. Switched the supported global mcp_oauth_credentials_store from default auto to file, completed official OAuth again, and restricted the credential file ACL to the current Windows user and SYSTEM. Fresh independent app-server processes then discovered 29 vendor tools with oAuth status and no discovery error. Direct authenticated company_info and find_customer calls succeeded. OAuth tokens are now stored in a local file, rather than relying on the prior default store. No credential values are recorded in project documentation.

## 2026-11-27 — Continued test coverage expansion

Expanded monthly customer report date boundaries, stock movement store switching, and minimum-stock equality controls alongside the credit-limit equality increment. Added three independent method families (four invocations), Arabic Allure narratives, Regression selections and regenerated Studio catalogue membership. Reused verified Page Objects and ownership-aware fixtures. Repaired PowerShell quoting of Maven includeScope in Update-Test-Suites.ps1 so catalogue regeneration can complete. Live qualification remains pending.

Extended two purchase list scenarios with recovery of filtered results: clear conflicting reference and code in stages, and restore the invoice date after an empty date range. Each transition checks exact owned invoice IDs and displayed data, using the existing browse-pair fixture verification. Updated their existing Arabic Allure steps and expectations.


## Cloud / Demo coverage checkpoint — 2026-11-29

Current HEAD remains `20688256bbf40d687caa617e54020da33e13865f`; historical baseline unchanged. Catalogue: 1,552 method families / 148 entries. ERP104 and HR18 screen inventories distinguish access, mappings and qualification. Monthly six-case and analytical two-case corrected replays passed with cleanup. Prior monthly filter-caption application-defect classification is withdrawn. Company cleanup is resolved by complete owned-identity absence proof. CarTypes/TaxTypes require user-confirmed CarShowroom; HTTP404 persists in the verified activity and journals remain. Native HR home sidebar expansion is corrected and requalification is pending. See `docs/testing/CLOUD_DEMO_COVERAGE_EXPANSION.md`. Overall expansion remains in progress.


### ERP-only continuation — 2026-11-29

User excluded HR from further work; completed changes/evidence are retained. Transfer acceptance four-case read-only replay passed with complete cleanup. Mediator native form cases passed nine invocations; six browse preparations failed on an accepted DTO whose detail endpoint returns HTTP500. The browse DTO now supplies agreement nature; replay is in progress. Exact list ownership was proven before bounded update/delete recovery, both refused by the same backend null-data failure; journal `1e6798f2-098` and its branch remain retained. No forced cleanup. Three closing-draft cases reuse voucher controls and an isolated IncomeList fixture classification; 19 fixture contracts passed. No closing voucher save is prepared in this increment. Sixteen registered parent routes are empty RouterView containers whose actual form is `/new`; inventory now records this distinction. Baseline unchanged; overall coverage remains incomplete.

## Cost V2 mission checkpoint — 2026-11-30

Local isolated CostCalculationV2 workspace created. Existing purchase/sales fixtures gained explicit COST_V2_TEST- prefix support with unchanged defaults and preserved ownership/recovery guards. Six oracle, seven purchase ownership/recovery and seven sales ownership/recovery contracts passed locally. First actual purchase verified cost10/balance10. Two supplier Accounts remain after cleanup due to used-record rejection and retained credit100; candidate COST-V2-BUG-001 under investigation. A purchase/sale E2E batch is running. Full scope remains incomplete; no baseline advancement or release qualification. Version basis and source hashes are recorded in task checkpoint files.

## 2026-11-30 — Corrected focused Cost & Stock V2 continuation
- Replaced the obsolete sixteen-stage/22-subdivision scope with four stages and one independent local Studio suite; retained existing oracle, fixtures, diagnostics and raw attempts.
- Moved seven isolated Java implementations to their existing package paths under src/test/java for Maven discovery. Added focused purchase/warehouse lifecycle cases and reused SalesWorkflow for linked/free returns.
- Added target/version guards, local source/binary provenance without Git for this suite, sequential selection, and credential-safe native session handling. No application source, Git/GitHub, commits, CI or external report delivery.
- Executed partial business batches; manufacturing retained unit cost80 versus independent160 after quantities3 and5. Stock quantities and deletion reversal matched. Actual Studio run is ongoing, not a completed qualification. Baseline unchanged; see CostCalculationV2/COST_V2_PROGRESS.md.


### 2026-12-01 — Cost V2 opening scope extension
Preserved existing cost implementation, raw evidence, journals and original reports. Added the user-requested independent opening paths and 15 traceable scenario families to results.json, existing matrix/report builders and the one focused suite/catalogue group. Native read-only discovery observed Item Master opening quantity/cost and Receiving Voucher opening checkbox. Local opening reference rounds final aggregate totals only; existing exact replay remains unchanged. Historical cascading, internal precision and Cost History remain unresolved and cannot qualify a pass. First native execution failed before login with no business data; target-only retry uses an opt-in Chrome direct-connection argument, default browser configuration unchanged. Analysis baseline not advanced.


## 2026-12-02 — Isolated Cost V2 workspace

Moved 28 cost-specific Java sources and the canonical suite/catalogue into `CostCalculationV2`, preserving packages, expected results and evidence. Added opt-in Maven profile, standalone Studio launcher, isolated history and general-catalogue generation exclusion. Updated source fingerprint lookup and report reconciliation for new paths. Default/profile builds passed; 37 cost and 40 general offline contracts passed. Compared historical baseline `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a` with current `TestCodeex` HEAD `6b70fe100c416bf90499616958cef8e3afb51045`; no repository-wide baseline advancement. No live run or recovery.

Studio now selects the first available suite when the old default is absent (isolated catalogue). TypeScript/production build passed. Final cost guard replay: 37 passed, zero failed/skipped.


## 2026-12-02 — Isolated cost coverage continuation

Prepared and ran missing destination-cost transfer, purchase-transfer-sale and linked-only receiving configurations. Added BUG-010 and BUG-011, extended BUG-002, preserved independent cleanup outcomes. Exact purchase recovery confirmed; one initial prerequisite-attempt store journal remains. Added CV2-018 multi-component manufacturing; both policies numerically reproduce BUG-003, class cleanup tracked separately.39 local contracts passed;7 general history contracts passed. Pending acceptance cases are not selected with an unsuitable same-branch fixture. Scoped-cost History replay now rejects loss of exact filters. The canonical isolated suite has24 contexts/10 method families. Baseline remains unchanged; full coverage and readiness are not claimed.

Final manufacturing completion: run e89b58ba finished0pass/2fail, cleaned:true; both branches deleted. No active live run remains. Eight business invocations completed in this continuation (one matched, seven numerical differences), with all business-run cleanup confirmed directly or by exact recovery. The separate initial prerequisite-attempt store journal441c7c63-8cc remains.


## 2026-12-02 — Remaining cost cases and confirmed environment blocker

Prepared six scoped remaining lifecycles in the isolated workspace (30 suite contexts/16 method families). Added a tested execution index to exclude completed exact-policy terminal phases, including product failures.40 local contracts passed. Native invoice editing prerequisite remains a pending intended-rule question. Further live selection failed during authenticated readiness before fixtures; stopped cooperatively with no business outcomes. Browser evidence confirms frontend-to-API CORS denial, preventing login; environment owner notified. No readiness/completion/integration claim.


## 2026-12-02 — Ordinary Test manual preparation completed

Latest user direction supersedes the historical port2346 execution blocker for current preparation. Target is http://test.plugin-erp.com:15055 in preparation mode; the verification target remains undecided until the developer change is deployed. General integration still requires explicit user instruction.

Prepared all248 original checklist IDs in manual-cases.json and the searchable RTL MANUAL_TEST_CASES.html.81 cases retain explicit conditional rules/support questions; these are not silently adopted requirements. Current manual execution fields remain unexecuted. Historical results, defects and recovery journals are preserved. This completes manual preparation, not all automation implementation or V2 qualification.

42 isolated local contracts passed. A native read-only login readiness probe passed on ordinary Test; no business transactions were created during this preparation stage. Evidence: ordinary-preparation-login-9b60270c-a30a-4960-b6ec-d3fc22422b1e/result.json. Source checkpoint and manual SHA are recorded in source-layout-20261202.json and SYNC_STATE.json; the repository baseline was not advanced.


## 2026-12-02 — Ordinary Test missing-case automation continuation

User authorized continuing missing cost automation on ordinary Test, preserving isolation and deferring integration until explicitly instructed. Added15 method families covering26 previously unmapped IDs, plus source-based reuse for CV2-126/155 without duplicate methods. Canonical suite45 contexts/31 families. This is partial automation preparation, not complete248-case implementation. Existing manual/historical execution statuses remain unchanged; new records separate preparation from qualification.

New native recipes cover middle-purchase edit/deletion, independent purchase lines, unsaved edits, recreated purchase identity, duplicate Save, two-purchase sale, entire-balance sale, linked return limits, non-stock quotations/orders, metadata edits, independent exchange/damage and historical cost, entered-price100 tax examples/rounding, and historical/compound/prior-balance manufacturing. Existing module Page Objects, owned fixtures, reverse-dependency cleanup and recovery journals are reused. Each ID/policy has a terminal evidence checkpoint; blocked native actions do not count as successful business mutations.

48 offline contracts passed (target/cost-gap-final-local-20261202.log). Live round cb090d57-e0e9-4185-aaec-7db93b0b78f7: CV2-088 passed under both policies with confirmed cleanup. CV2-092 Average stock0/COGS200 matched; branch cleanup was blocked by historical2346 journal1deb7000-491 with the same branch ID as the new15055 branch. LastPrice was skipped before opening. Historical journal remains untouched. A conservative Cost-only foreign-origin journal filter is under verification, retaining unknown/nested/profile/HR records as blockers; exact branch recovery must first prove the historical record identities absent on ordinary Test. Task remains active; no V2 qualification or integration claim.

CV2-052 arithmetic corrected from700/30 to800/30 (100+400+300). Manual revisionr2 records the correction; no approval is inferred. Global repository baseline remainsa033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a; last observed HEAD6b70fe100c416bf90499616958cef8e3afb51045.


## Ordinary Test automation checkpoint — 2026-12-02,14:02 Cairo

The current canonical isolated suite has50 contexts/36 method families. Added20 families for34 previously unmapped IDs; reused existing methods for CV2-126/155.127 of248 IDs now have a method mapping, which is not a claim of full coverage or execution.48 isolated contracts and8 general launcher/cleanup contracts passed. New report checks use existing rendered-cell/table/filter components. No ERP/HR suite integration, Git operation or global analysis-baseline advance.

Round cb090d57: CV2-088 passed under Average and LastPrice; CV2-092 Average numerical checks matched. Its branch cleanup was blocked by a historical2346 journal with reused branch ID. Exact readback proved all three old identities absent on15055; new branch deletion confirmed while historical journal remained byte-for-byte unchanged. Evidence ordinary-branch-cleanup-bcbb4ccb-f41f-494c-ac00-3111aba79c5a. The narrow Cost-origin journal filter retains unknown, mixed, nested/profile and noncanonical records as blockers; no journal is deleted by that filter.

Round37e8f65a: CV2-052 Average retained20 after saving middle purchase10×40; expected800/30=26.666667. Linked to existing COST-V2-BUG-009, no duplicate bug. LastPrice30 matched. Original assertion26.67 was corrected to six-decimal precision; both expectations differ from actual20, so no case replay was needed. CV2-092 LastPrice stock0/COGS200 matched; its owned store delete returned500, retaining store/accounts/branch. Exact standard recovery39d90aa4-45c subsequently completed from3 records to0 and confirmed branch deletion; evidence ordinary-owned-fixture-recovery-1cdfcf07-7a69-44d7-9513-3e1d26263f2d. Original failed-run evidence remains unchanged.

Round2f35fadd-6191-4401-ba85-2ee0e4dc313b is active only for unexecuted middle deletion, recreated purchase and included-price fractional cost; no completed policy replay. Task remains incomplete and active. Manual revisionr3 separates manual execution fields, current automation evidence and historical evidence.82 cases are conditional after explicitly flagging CV2-174 ItemBased versus NetBased tax-scope conflict. Historical manualr1/r2 source copies were recovered and byte-matched to their recorded SHA256 before archiving in revisions/.


## Ordinary Test automation checkpoint — 2026-12-02,15:05 Cairo

The isolated suite now contains57 contexts/43 method families. Added27 method families for46 previously unmapped checklist IDs; reused existing implementations for CV2-125/126/155.140 of248 IDs have method mappings;108 still have no mapping. These numbers describe source traceability, not full manual-case implementation or live passes. Manual revisionr4 preserves248 unique IDs and93 explicit rule/support questions; all manual actual-result fields remain null. The searchable RTL review copy was rendered and checked at desktop/mobile widths.

Latest local checks:49 isolated contracts passed (target/cost-gap-current-57-local-20261202.log),9 focused general launcher/cleanup contracts passed (target/cost-gap-general-final-20261202.log). Cost-specific sources stay outside default Maven/Studio selection. The shared SalesWorkflow adds quotation/order reuse and dated creation while preserving default invoice behavior. Raw invalid numeric entry uses the observed native input; no valid normalized quantity is saved as an invalid test.

Completed round2f35fadd-6191-4401-ba85-2ee0e4dc313b:6 passed,0 failed/skipped, cleanup confirmed; CV2-053/195/176 both policies. Roundb8ec7a50-4635-4b48-a08f-de3545af18e6:1 passed,3 failed,4 skipped. CV2-196 shows saved purchase prices20/30 but item costs10/0 on both policies; linked to existing COST-V2-BUG-009 without claiming a proven root cause or cross-item contamination. CV2-047 excess return was explicitly rejected under both policies; LastPrice numerical checks matched but branch cleanup was initially retained.

Exact recovery ordinary-branch-cleanup-7d2fcc21-f200-4f0b-96fe-53b983622482 confirmed deletion of only the new ordinary-Test owned branch after three historical2346 Stocktaking identities read back as empty identity/store/lines on15055. All three historical audit journals remained byte-for-byte unchanged. Narrow origin handling accepts only canonical direct Cost rows, or specifically named Cost Stocktaking audit records in inventory-audit-documents; current-origin, mixed, unknown-field, nested/profile and unrelated journals still block. No audit records/journals were removed.

Round19b655d4-3280-46c9-96ba-eb53af69ae6e is selected only for previously unexecuted CV2-100/101 policies; completed CV2-047 policies are excluded by saved terminal evidence. Current activity/outcomes remain in results.json and the exact run folder. Newly prepared CV2-051 and CV2-163/168/173 remain unexecuted at this checkpoint. Unknown native editing stays conditional; no forced saved-document writes.

Global analysis baseline remainsa033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a. Last observed HEAD6b70fe100c416bf90499616958cef8e3afb51045 was not reverified through Git in this scope. Focused source hashes are in source-layout-20261202.json; this is not a repository-wide baseline advance. User-authorized ordinary-Test preparation continues. Integration remains prohibited pending explicit user instruction; no V2 activation or fix qualification is claimed.


## Ordinary Test continuation — 2026-12-02,15:15 Cairo

Source catalogue now60 contexts/46 method families;30 added families cover49 previously unmapped IDs, plus3 reused IDs.143/248 checklist IDs have method mappings,105 remain unmapped. Latest new prepared cases include CV2-051/163/168/173/179/190/191.49 isolated contracts passed after historical sequence/date additions;16 focused general launcher/cleanup/tax contracts passed. These checks are local and do not establish application behavior.

A stopped preparation-error round19b655d4 cleaned successfully: separate SalesWorkflow linked return had no captured sales tax profile. Fixed by capturing the native profile before calculating linked-return net. Original NPE evidence remains; no return numerical checkpoint was reached in that trial. Current run db3d2200 targets only pending cases. CV2-100 both policies explicitly rejected excess remaining quantity and retained94@10; original checker also reported a document identity mismatch without preserving its recovery assertion. This is unresolved automation evidence, not a confirmed committed excess return/product defect. Interpretation sidecars preserve the distinction and original results; no numerical replay is scheduled to erase it. The checker now records attempted writes and recovery details, and distinguishes tracked commits from unresolved verification.

Source hashes/checks are focused checkpoints only; global baseline and integration prohibition remain unchanged. Live worker uses the immutable compiled code fingerprint captured at launch; subsequent source preparation is compiled into a separate review directory until that worker finishes.


## 2026-12-02 — latest preparation and ordinary-Test connectivity blocker

Current isolated catalogue:61 contexts/47 method families.31 new method families cover50 previously unmapped IDs;3 IDs reuse existing selected methods.144/248 IDs have selected method mappings;104 remain outside selected automation, including3 existing transfer-decision implementations blocked by a qualified pending-transfer fixture. These3 are documented for reuse, not rewritten or counted as newly implemented. The remaining backlog is recorded in remaining-execution-queue.json. Local checks:49 isolated contracts and16 focused general launcher/cleanup/tax contracts passed. RTL review copy passed248-case, exact-ID search and desktop/mobile overflow checks; manual actuals remain null.

Current ordinary-Test target15055 is unreachable: native login failed with net::ERR_CONNECTION_TIMED_OUT, followed by a failed10-second TCP availability check. See evidence/ordinary-test-connectivity-20261202-1520.json. Exact owned return-branch recovery failed before login; no new business cases ran during those recovery attempts. Branch e6d270eb7dfb8666 remains unconfirmed after the original DELETE/readback uncertainty; preserve registry/evidence. No switch to another target or general-suite integration is authorized or performed. A targeted environment-location/maintenance clarification was requested while local preparation continued.

Latest financial round db3d2200:0 passed,3 failed,11 skipped, branch cleanup unconfirmed. CV2-100 both policies explicitly rejected excess remaining quantity and retained94@10; the legacy checker also flagged an unresolved identity assertion, so this is not established evidence of a committed excess return. CV2-101 Average accepted the update request11 against sale10 and subsequent readback changed; the persisted quantity and stock were not recorded before an equality assertion stopped that trial. Interpretation sidecars retain this evidence limit. The remaining LastPrice policy will record before/after saved documents and stock; completed Average financial phases are excluded from automatic replay. Do not promote these observations to a fully qualified defect without the missing readback.

CV2-051/163/168/173/179/190/191/226 and native CV2-227 preparations are compiled; blocked/skipped policies are not passed or executed. Repeated deletion uses a native first deletion and an exact owned service second attempt; stale UI deletion is not claimed. A successful idempotent service response with unchanged stock remains partial if required rejection feedback is absent. Global baseline remainsa033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a; last observed HEAD6b70fe100c416bf90499616958cef8e3afb51045 was not reverified through Git. Focused hashes in source-layout-20261202.json do not advance that baseline. Task remains incomplete; integration awaits explicit user instruction.


## Ordinary Test continuation — restored target, 2026-12-02

Ordinary-Test connection recovered. Exact branch e6d270eb7dfb8666 is confirmed already absent by complete26/26 branch pagination, with no pending recovery journals. Evidence: ordinary-return-branch-cleanup-14404327-86dc-4bc1-b3d6-f0218eed1548. No completed financial case was replayed for recovery.

Added native fractional secondary-unit purchase CV2-211 (1.25 cartons×10=12.5 base units, unit cost10, net125), and conditional native purchase-warehouse replacement CV2-078 (source0/destination10@20 after replacement). Saved unit identity/conversion, quantity/price/net and stock are checked independently. Native selectors derive from existing purchase row/header/choice and receiving-unit contracts; no runtime availability is claimed before observation. Current source catalogue63 contexts/49 method families;146/248 mapped IDs,102 still unmapped.49 isolated contracts passed after these additions (target/cost-gap-warehouse-local-20261202.log). Sources remain isolated; no integration.

Run c44f364c-a175-472f-a647-3cf9e793c6fd selects pending LastPrice CV2-101 plus CV2-211/163/168/173/227/051. CV2-100 completed numerical policies and CV2-101 Average accepted-update phase are excluded. LastPrice CV2-101 now has actual before/after persisted documents: same return identity/source, quantity4 changed to11 against original sale10. Registered COST-V2-BUG-012; final stock/cleanup remain subject to current run evidence. The earlier Average observation stays limited to its recorded evidence. No V2 activation/fix-verification claim.


## User-confirmed purchase discount rule — 2026-12-02

Explicit response: "الخصم لا يغيّر تكلفة المخزون". Purchase discount does not reduce inventory unit cost. CV2-067/076/077/175 manual expectations were revised accordingly in MANUAL-r5-20261202; exact priorr4 archived with SHA2569236254410073423421859b6c5d0a98b14d71b05221de56cc0ecc08f913ba580. For A10×10+B5×20 and discount20, invoice before tax180 and inventory value200, with costs10/20. For included115 and15% VAT, inventory unit cost remains100 after10% discount; invoice net1035/tax135/before-tax900 checked separately. Old open proportional inventory allocation is superseded, historical actuals unchanged.

Prepared CV2-077 and175 through existing purchase/tax native workflows, owned capture and permission checks; user discount permissions are not overridden. Current isolated catalogue65 contexts/51 families,148/248 mapped IDs. Local included-discount build passed49 contracts; current main build log target/cost-gap-current-65-local-20261202.log. No live discount execution is claimed yet.

Desktop update interrupted runc44f364c during CV2-227 Average cleanup. Its native cost20 before/after refresh and stock10@20 checkpoints matched. Remaining exact journaldfdaf5df-ff6 contained6 masters; standard context-pinned recovery reduced6 to0 and confirmed branch deletion, evidence ordinary-owned-fixture-recovery-ef0a4038-198f-45f2-9687-276f636f9001. No business replay, journal removal or global cleanup. Original interrupted run has no fabricated completion. Pending policies can resume after current local build. COST-V2-BUG-012 LastPrice return11/source10/stock101 is confirmed with original data/branch cleanup.


## Cost continuation checkpoint and damaged recovery evidence — 2026-12-02

User-confirmed discount rule is reflected in manualr5 and prepared CV2-067/076/077/175. Current catalogue67 contexts/53 families;37 added families cover56 formerly unmapped IDs, plus3 selected-method reuses.150/248 IDs are mapped,98 remain unmapped.50 isolated contracts passed (target/cost-gap-discount-rule-final-local-20261202.log); prior16 focused general contracts remain scoped to their recorded revision. No discount live pass is claimed.

Run273f1db9 has no completion and its worker is absent. Its last native-item result and two native-row JSON files consist entirely of null bytes. Recovery journals target/purchase-fixtures/8fe69e41-2cc.json and target/purchase-attempts/8fe69e41-2cc.json are also all-null; their branch association cannot be inferred from timestamps. Independent branch create/readback identifies owned profilebusiness-4578a3699b6c1f49, branch5987bca58150b1e7, but that does not reconstruct unknown journal writes. Affected live replay/cleanup is blocked pending backup or independent ownership evidence. No damaged journal was removed/overwritten and no broad cleanup was attempted. Cause is not established.

Read-only scoped inventory found additional null-byte content in original remaining-execution-queue.json, source-layout-20261202.json and README.md. All originals' hashes and preserved byte copies are in evidence/ordinary-interrupted-null-evidence-20261202/. README was rebuilt after preservation. The original damaged queue/layout remain unchanged; a clearly labeled derived remaining-execution-queue-rebuilt-20261202.json was generated from surviving canonical cases/results, with unrecoverable prior queue-only metadata explicitly unknown. New focused source hashes use source-checkpoint-continuation-20261202.json; no historical baseline/hash reconstruction or global baseline advance is claimed. CostV2ExecutionIndex now gives a clear fail-closed message for unreadable evidence; its regression test proves original bytes unchanged and independent scenario selection remains distinct.

Asked whether pre-interruption backups of journal8fe69e41-2cc exist. This is missing recovery evidence, not an approval request. Manual catalogue retains248 unique IDs, null actuals and89 explicit dependencies after discount clarification. Integration remains prohibited. Task incomplete; no live worker remains active.


## Independent cost automation continuation — 2026-12-02

Latest user scope: continue preparing/automating cases independent of damaged journals, do not duplicate completed cases, hold affected live execution until recovery is resolved, and do not integrate. Added9 actual scenario methods for CV2-023/109/110/178/181/182/186/212/228, all previously unmapped. Catalogue now76 contexts/62 method families,159/248 mapped IDs;89 remain unmapped. These counts are traceability, not full manual-case completion or application passes.

Reuse: CostV2OwnedCase, native purchase history edits, CostV2WarehouseFlow, TransferWorkflow, SalesWorkflow, linked purchase-return capture and secondary-unit selectors. Added a date-only edit to the isolated warehouse adapter and extracted existing unit choice/save logic for explicit equivalent-unit replacement. No shared application/page infrastructure, general ERP/HR suite, framework or dependency was added. Multi-level manufacturing uses explicit intermediate/final documents; dated chains separate stages where possible to avoid inferring same-date ordering. Saved edits/nested BOM/native linked-return support remain conditional and cannot pass by an unavailable action. New financial oracles cover 22.5 average after moving a purchase after sale, 26.25 average product cost after later manufacturing, exact cross-warehouse quantities6/3, two-level value120, and explicit100-pieces/10-cartons equivalence.

Validation:50 isolated local contracts passed after final source edits (target/cost-unaffected-current-local-20261202.log). No ERP browser/session, business writes, affected replay, recovery, Git/CI or merge occurred in this continuation. Generated manual mappings retain manual revisionr5 and null actual-result fields; expected business text was not revised. New focused hashes/changed paths are in source-checkpoint-continuation-20261202.json with an archived prior snapshot; global baseline remainsa033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a. Last observed HEAD6b70fe100c416bf90499616958cef8e3afb51045 remains unverified through Git. Damaged original journals/evidence/layout/queue remain preserved. Rebuilt queue marks89 remaining IDs and the affected live blocker; no overall task-complete claim.


## Remaining89 independent preparation review completed — 2026-12-02

User requested completion of all preparable cases among89 without affected-journal access/replay or integration. Reviewed all89:11 previously unmapped IDs now have9 real scenario methods (CV2-016/029/030/095/120/128/131/180/189/213/229);78 remain not implemented with a specific preparation dependency, required next input and verified source references. No placeholder test or artificial mapping was added for those78. Three existing pending-transfer decision implementations remain for reuse, excluded until a genuinely Pending owned fixture is qualified. The current verified-source preparation review is complete; full automation/qualification is not.

Catalogue85 contexts/71 method families;170 of248 checklist IDs have selected-method mappings. Added indirect-purchase receipt/sale/exchange and receipt-cost edit chains; carton/piece/transfer normalization; duplicate item aggregate proof; repeat stocktaking close; historical transfer; same-store rejection; opening-delete guard after receipt; conditional native closed-count deletion; conditional saved-sale item replacement. Existing POMs, scenario owners, capture and reverse cleanup are reused. Shared TransferWorkflow adds optional native unit/date selection and owned readback while3-argument defaults remain unchanged; no new framework or general-suite integration. Closed stocktaking audit and reference journals remain preserved, with expected owner-branch retention separate from numerical outcome; native deletion only targets the newly owned test document when enabled, never broad audit cleanup. Unavailable/denied operations remain conditional.

Strengthened isolated adjustment reconciliation to require complete stable pagination before claiming absence/no duplicate. Four focused offline tests cover multi-page completion, changing/incomplete totals, duplicate/missing identities and explicitly complete empty results. Child stocktaking outcomes require all adjustment checks completed before emitting terminal numerical evidence. Validation:54 isolated contracts passed (target/cost-remaining89-current-local-20261202.log),30 focused offline fixture/cleanup/navigation contracts passed (target/cost-remaining89-shared-contracts-20261202.log); counts overlap and are not84 unique tests. No ERP session, external business write, live suite, recovery, CI/Git/merge occurred during this continuation.

Remaining dependencies are visible per case in manual-cases.json/MANUAL_TEST_CASES.html and remaining-execution-queue-rebuilt-20261202.json: negative-stock policy/cost rules, pending/cross-branch fixtures, concrete component contracts, source-return/date/delete rules, historical master/branch/tax policy changes, report-card columns, inactive/closed-period/restricted-account scope and controlled fault/concurrency harnesses. Original manual expectations/statuses/actual fields remain unchanged; only source mappings/preparation dependencies were added to revisionr5.

The damaged native-row/result journals and original damaged layout/queue remain unchanged; affected run273f1db9 stays held. New focused hashes and an archived previous snapshot are recorded in source-checkpoint-continuation-20261202.json. Global baseline remainsa033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a; last observed HEAD6b70fe100c416bf90499616958cef8e3afb51045 remains unverified through Git. No baseline advance or overall task-complete claim.


## Cost rules r6 and independent runtime — 2026-12-02

User clarification is recorded in CostCalculationV2/confirmed-rules-20261202.json. Negative-stock policy strings were verified by read-only ordinary-Test native metadata; concrete is temporarily excluded and cross-branch transfers unsupported. New conditional source mappings, preserved manual r5 archive and fresh-runtime boundaries are documented in CostCalculationV2/CONTINUATION_R6.md. Runtime journals/branches are independent of the damaged historical records; no affected recovery/replay or integration. CV2-042 LastPrice scoped checks and exact owned cleanup passed. Current counts/results are in results.json; source mappings are not completed manual-case coverage or V2 qualification. Historical global baseline and last-observed HEAD are unchanged/unverified through Git.


## Cost r6 source/native-contract checkpoint — 2026-12-02

Isolated cost catalogue now113 contexts/99 method families and218 mapped IDs;21 applicable IDs remain unmapped and9 excluded. New mappings include full manufacturing/source-price integration with an exact count (retained audit) and native direct-purchase setting history observation. Several mappings are explicit partial studies; none are silently promoted to full financial coverage. Current native contracts and runtime outcomes are recorded in CostCalculationV2/CONTINUATION_R6.md and results.json. Latest local contracts63 passed; focused native branch workflow contracts8 passed. CV2-081 LastPrice blocked before Save at button lookup and all owned data/branch cleaned. Closed-count Reopen and consumed-raw document editor remain unqualified; no guessed controls or aliases were introduced. Preserved damaged incident files, historical baseline/HEAD, ERP/HR general selection and no-integration boundary remain unchanged.


Cost r6 creation-order impact correction: user explicitly specified document creation time. Replaced contradictory document-date numerical expectations in022/038/039/090/109/131/135/178/190/247, preserving the exact previous r6 manual JSON and hash. CostOracle now rejects ambiguous creation sequence and never sorts financial history by document date. New contrasting-price sale/date-edit lifecycle covers the previously incomplete date-control mapping. Catalogue114 contexts/100 families,218 mapped IDs,21 applicable unmapped;64 local contracts passed at target/cost-r6-creation-order-current-local-20261202.log. Old runtime evidence and no-repeat history are preserved; these corrections do not constitute reruns or V2 qualification.


Cost r6 isolated continuation checkpoint:222 manual IDs mapped,117 contexts/103 families,17 applicable unmapped plus9 exclusions. Prepared same-ID two-branch/four-store isolation158/197 with dependency-order cleanup; source-linked indirect sale096 using published Sales source query; receipt/Pending/accept/delete230 remains partial after sole-source removal. Local65 passed. Genuine Pending123 LastPrice passed with unchanged source100@10/destination50@20 and confirmed cleanup. Approval-user requirement was qualified from native validation; only authenticated test principal can be selected, no alternate recipients or recipient details in knowledge. Receiving083 LastPrice blocked excess7 after receiving4 of10 but stock cost0 differed from source20; failure and complete cleanup preserved, no replay of completed policy. See CONTINUATION_R6.md and exact runtime evidence. No general-suite integration, damaged-journal repair, CI/Git or baseline advance.


Cost continuation: historical tax-policy177 source study prepared through existing verified branch-configuration transition, preserving original owner registry and read-only shared15% rates.223 mapped IDs/118 contexts/104 families,16 applicable unmapped. Purchase-expense081 financial allocation matched11/22 with unchanged control, but native purchase deletion returned400 record in use; original journals/branch retained, full outcome not passed. Further expense fixture creation is held until its source-linked financial cleanup contract is qualified. No forced cleanup or replay of completed financial checks.65 offline contracts passed at target/cost-r6-expense-hold-local-20261202.log. Pending acceptance and rejection LastPrice each passed with confirmed independent cleanup; details remain in CONTINUATION_R6.md/runtime evidence.


Cost224-ID checkpoint:119 contexts/105 families,15 applicable unmapped,9 exclusions;65 local contracts pass at target/cost-r6-owned-period-default-local-20261202.log.216 now prepares an exact owned closed-day branch and explicitly verifies current permission; LastPrice bypass invocation passed with confirmed cleanup, restricted-principal denial remains unexecuted. Pending acceptance PricesAverage completed quantities/repeat protection but failed destination average:actual10/value1500 versus2000/150/value2000, original failure and exact cleanup preserved, no-repeat exclusion added. Future parent records completed child numerical mismatches even when assertion/cleanup throws. Original damaged incident bytes unchanged and source baseline not advanced. Expenses081 allocation matched but its source-linked cleanup stays held; no forced financial-history cleanup.


### 2026-12-04 counts, Arabic descriptions and redundant request removal
Cost progress now writes state independently of browser screenshots through a guarded metadata output path. Planned method/context totals and remaining counts are published while screenshots remain disabled; data-provider result rows can exceed planned families. The Studio hint explains that distinction. Runtime metadata output is accepted only under the verified source workspace run root; ownership and cleanup guards are unchanged.
Generated Arabic title, purpose, preconditions, data, steps and expected outcomes for all108 canonical cost methods from the manual catalogue. The cost profile alone packages the resource. Standalone cost Allure results now receive those descriptions without changing fullName/status/history identity or pretending the steps ran. manual_cases.py regenerates the resource.
CostV2PurchaseSmoke reads owned stock once per completed-save checkpoint and fails immediately on wrong quantity/cost or missing/duplicate/foreign store rows. This removes at least5 redundant GETs without returns and7 with returns; native save waits, expected numbers, fixture isolation and cleanup remain. This is a request-count improvement, not a measured live duration claim. Added cost-only API request timings and repaired isolated cleanup timing output to diagnose the next user run.
Verification:96 offline cost contracts passed (target/cost-counts-arabic-speed-local-20261204.log), including all108 descriptions, standalone Allure enrichment, progress without screenshots, output boundaries and fail-first stock checks.48 focused shared contracts passed (target/cost-progress-focused-shared-20261204.log). A broader global description audit also ran and has2 failures: missing Invoice descriptions plus inherited/unselected cost methods when loaded outside cost mode, and stale Invoice.InvoiceListTestCases#PageSizeWorksWithFilterAndSortAndSmallResultSet reference to a method no longer annotated Test. These failures remain recorded in target/cost-progress-arabic-shared-20261204; they are not marked passed or weakened.
Fresh local Studio built successfully and GET state/options returned successfully; state idle, no workspace/cleanup activity. Opened updated local app. No ERP test was run by the assistant, no elapsed-time benchmark, no integration and no journal recovery or deletion.


### 2026-12-04 authentication parity and observed cleanup bottleneck
Compared CostV2Session with BaseTest: cost previously bypassed the existing ApiLoginSession mechanism and always performed UI login. Cost now defaults to the same existing API authentication/cache implementation, with optional costv2.login.mode=ui fallback. Cache is memory-only, keyed by origin/account/password, expires after5 minutes, and does not reuse branches, records, browsers or expected values. Existing origin/profile and owned-branch checks remain. Added ApiLoginSession and ApiLoginRequest to the cost code fingerprint.
Read-only inspection of the user's active run a6905836-01ea-49a0-93f3-ddec548e2cee found3 completed store cleanups totaling139.0s, including137.7s measured in dispatch.delete. Other cleanup endpoints add substantial time; this is fresh evidence that login optimization alone does not resolve the whole delay. Cost creates/deletes an independent branch and fixture tree per case; the original PurchaseScenarioTest keeps a browser/data container at class scope. No unsafe parallel deletes, guard bypass, fixture cross-contamination or deferred-cleanup trick was introduced. No claim that the several-minute wall time is solved. User's active snapshot child was not stopped or restarted; updated code requires a subsequent fresh Studio launch after that run ends.
Build succeeded (target/cost-login-speed-build-20261204.log);20 offline authentication contracts passed (target/cost-login-speed-contracts-20261204.log). First full local rerun encountered2 launcher-environment failures because jar was absent from PATH; reran with the project's JDK21 bin explicitly set. No assistant ERP execution, no merge, no changes to historical outcomes or recovery journals.

JDK21 rerun completed:96/96 local cost contracts passed; target/cost-login-speed-local-20261204.log.


### 2026-12-04 reduce repeated cost prerequisite setup/deletion
Added opt-in class-scoped CostV2ClassFixtures and sequential CostV2ClassLifetime for26 reviewed cost classes, including PurchaseSmoke. Same-settings invocations reuse the browser, owned branch, store, units, categories, agents and main account parents. Items, movements, supplier/customer records and their subaccounts remain scenario-scoped and are removed through existing ownership/dependency guards after each case. Shared prerequisites are deleted once at AfterClass(alwaysRun=true), including cooperative stop; a settings-key change cleans the previous owner before creating another. CLI calls without a class owner retain immediate cleanup. Distinct XML test contexts still have separate lifetimes. Branch/policy mutation, uncertain-write/restricted-user retention, audit and other non-opted classes remain standalone. No cross-policy, cross-worker, cross-class or cross-run reuse.
Every reuse verifies durable owner registry, current branch identity/settings, fresh native branch owner/settings/posting and fresh owned prerequisite identities. Drift, unknown cleanup or dependency failure retains journals and prevents further writes. Result JSON explicitly records shared cleanup pending until actual class cleanup, then finalizes CLEANED/RETAINED evidence; no early clean claim. No forced recovery, parallel deletion, removal of guards or server test execution.
Offline regression: four cases create independent items/suppliers while deleting their shared store/unit/agent once; foreign item/store owners and branch drift reject cleanup/reuse; settings changes clean before creating; failed cleanup blocks next owner; worker sharing rejected; mutation classes excluded. Initial108 contracts and49 shared cleanup/login/progress contracts passed. Final verification adds a shared-store ownership regression; log target/cost-class-fixtures-verified-local-20261204.log. Live elapsed-time improvement is not yet measured. This removes redundant expensive operations; one slow server DELETE may still take time. Arabic case explanations remain packaged. No merge/integration or source coverage promotion.


### 2026-12-04 align original class/run lifetime and measure four-case samples
User authorized live performance experiments and limited each sample to four cases; no full-suite business execution. Previous statement that class prerequisite sharing alone solved speed was incomplete. PurchaseScenarioTest retains independent case records until class cleanup; cost still deleted them between methods. Cost now uses that same class lifetime. For27 reviewed classes, compatible branch/store/unit/category/agent/main-account prerequisites additionally survive class/XML-context boundaries within the same serial run. Each class has its own browser; reopening rebinds the original owned data only after exact origin/branch verification. Exact business/settings keys remain separate; no branch policy rewriting to share incompatible contexts. Mutation/audit/uncertain-write/restricted-user classes remain standalone. AfterClass cleans independent movements/masters before closing its browser; AfterSuite(alwaysRun) cleans run prerequisites once, finalizing pending cleanup evidence only after actual confirmation. Explicit standalone calls retain their prior immediate lifecycle. No cross-run or cross-worker reuse.
Added guarded cost-specific cleanup handling: on the exact generic entity-save500, read back outcome and ownership, then retain an existing record without repeating the same DELETE. Confirmed absence still succeeds; transient/deadlock/timeouts retain their normal outcome checks. If a cost cleanup request/readback times out with unknown outcome, stop subsequent DELETEs and preserve every remaining recovery entry instead of continuing a queue of potentially overlapping unknown server operations. Normal QA fixture behavior is unchanged. No shortened transaction/save waits, false clean/pass labels, or ownership bypass.
Live sample e940807b-5a0f-41ce-bf70-33a07dedba27 selected only COST-V2-E2E-SMOKE-001 (four invocations):4 passes,0 business failures,0 skips; final cleanup retained/exit2. Invocation times78,52,87,68 seconds; these include original class-lifetime preparation but exclude final group cleanup. Prior user run2fbd05fa-1d74-42fa-9160-4f2cf8d6c0aa had3 passes/1 stopped skip and retained cleanup;3 failed Stores DELETEs consumed90.643s. Sample e940 final cleanup included60s unknown DELETE and30s unknown reads, and remained slow. Do not claim the four-case total was fast or fully cleaned, or promote these to full engine qualification. Per-phase timings are in each fresh attempt result.json. Last source changes (run-wide reuse, rejected-delete cutoff, unknown-outcome abort) were NOT in e940's immutable runtime snapshot.
Verification after final source changes:113 offline cost contracts passed (target/cost-run-sharing-final-local-20261204.log);38 shared cleanup/ownership/account-sharing contracts passed (target/cost-run-sharing-final-shared-20261204.log). Tests cover across-class exact-settings reuse, final single cleanup, failed cleanup visitation, same-origin/branch browser rebind and foreign rejection, independent records held until class end, and fail-fast preservation after unknown outcomes. Current final live sample7283b25e-901d-4d84-9d08-5661ffa2a535 is limited to the same four invocations; record its actual completion before claiming performance success. No server source requested further after user rejected that route; task stays inside the QA project. No merge/integration, original recovery journals preserved.


Final verification2026-12-04:113/113 local cost contracts and58/58 focused shared authentication/cleanup/ownership contracts passed (target/cost-speed-final-local-20261204.log; target/cost-speed-final-shared-20261204.log). CostV2Session now uses the original BaseTest navigation timeout60s and existing ApiLoginSession form/authentication behavior, removing its separate180s navigation and redundant90s email wait. Branch readiness uses the original30s bound; financial/save waits are unchanged. This bounds unavailable-login failure; it is not evidence of faster successful ERP processing.
Final four-invocation sample7283b25e-901d-4d84-9d08-5661ffa2a535 ended0 passes/4 automation failures, exit1, cleaned=true because it never created an owned branch/master/document: first invocation timed out in CostV2Session.open at login navigation; subsequent invocations refused the failed class owner. No financial failure or numerical qualification inferred. This immutable sample predates the final original-login-limit adjustment. Independent unauthenticated GET of the same target favicon timed out after10s, and curl later received0bytes/HTTP000 after6s. Do not keep creating cost runs while target navigation is unavailable or claim overall speed is solved. Earlier successful4-case sample e940 took671.198s through retained cleanup;78/52/87/68s are invocation-only timings and must not be presented as total-speed success. User rejected server-source requests; no further source questions, server changes or historical recovery were made.
Opened a fresh normal Cost Studio build with NO hidden four-case context filter (target/cost-studio-speed-final-start-20261204.log). The restricted benchmark Studio was closed only after no child/workspace/cleanup activity remained. No ongoing business execution left by the assistant. Latest source contains same-run prerequisites across27 reviewed stable classes, original per-class independent-record cleanup, final run prerequisite cleanup, and preservation/fail-fast after known rejection or unknown outcomes. Live qualification of the last changes remains incomplete; no full-suite run, merge or automatic retry of all remaining cases.


Last live verification7b39aba6-0c34-4cb7-b37c-e8d82dea297b used the final original-login-limit source and exactly four selected smoke invocations. Ended0 passes/4 automation failures, exit1, cleaned=true/no owned financial writes: navigation could not complete, then the failed class owner refused further work. This confirms failure is bounded by the original navigation limit; it does NOT qualify successful execution speed. A read-only root GET briefly returnedHTTP200 in0.297s; later simultaneous default/direct curl root probes both timed out after6s with0bytes. No proxy or server-source changes inferred from those observations, no further business sample while navigation is unavailable. Latest unrestricted idle Studio is target/cost-studio-normal-lifetime-final-start-20261204.log; benchmark-only selection filters are absent. Final live performance qualification remains incomplete, no 'all fast' or full-cleanup success claim. The successful four-case earlier sample and every retained cleanup/failed attempt remain preserved.


### 2026-12-05 use the original ERP framework, separate Cost Studio UI only
User explicitly clarified the intended design: cost coverage in the existing Maven project, using its existing runtime principles; separate Studio UI is allowed, a parallel browser/protection/sharing framework is not. This supersedes earlier custom cost lifecycle experiments, without authorizing Git merge/push, unrelated server changes or erased evidence.
All43 native catalogue classes (108 method families) now inherit the existing Plugin_ERP.Tests.LoginTest.BaseTest, directly or through CostV2ClassFixtures/StoreScenarioTest. BaseTest, WebDriverFactory, ApiLoginSession, FixtureRecordDeletion and Allure's original output/real-path cleanup guards remain the original implementations. CostV2InventoryLifecycle calls super.setup(). Original TestNG/Allure listeners, environment protection, browser ownership and class teardown apply. CostV2Session is only a compatibility bridge: it borrows the original prepared class driver, or delegates standalone CLI setup/teardown to a BaseTest owner. It has no separate login implementation, timeout strategy, proxy setting, version-proof gate or ownership guard. Closing a borrowed browser is left to its owning BaseTest. Existing numerical steps and native page helpers were preserved.
CostV2ClassLifetime/CostV2RunLifetime and the redundant cost branch-reuse protocol were removed. Cost module data follows the original PurchaseTestData class lifetime and its original shared-reference/account-parent rules: independent items, dealers, subaccounts and documents per case; ordinary reverse-dependency cleanup at class/configuration end. Stable contexts bind the existing BranchProfileScope before fixture construction, so existing BranchProfileGuard/FixtureContextGuard apply. Business branch creation and deletion delegate to the existing helpers, including CapacityPreflight. Bespoke cost-only DELETE rejection/unknown-outcome policies and cross-runtime cleanup preflight/secondary lock were removed from Studio execution; the original shared cleanup rules and shared NativeInteractiveSuiteListener/BranchIsolationListener remain. The original worker/resource limiter and XML planner are reused; unreviewed/parameterized cost contexts retain the original conservative XML/exclusive scheduling behavior. No parallel live pilot was run.
Studio environment/tenant selection now uses the normal BusinessRunTarget/BaseTest settings rather than an extra fixed-domain rejection. Cost evidence/replay identity follows that actual runtime selection; unchanged configured-target contexts retain the original identity/schema, and other environments cannot inherit historical unscoped results. The stored target.json and all original evidence remain unchanged. Arabic explanations for108 methods, split XML filters/parameters and source/manual IDs remain intact; no coverage promotion.
The sole Maven project/POM and existing source implementations are used. target execution folders are artifact/journal snapshots, not another source project or a new login framework. Private login files and legacy malformed journals are not copied. Reporting initially exposed the original Allure guards: runs6de8be68-39d8-4d31-9b18-cb2e38cb40d6 and7ac62892-9015-497a-ae03-22420a19a86e failed before any browser/business case. Neither is a passed or financial-failure run. Fixed only the Studio artifact binding: original Allure works in real target/allure-results and target/allure-report under the execution directory; normal report files are published to the Studio run folder during result/heartbeat updates and at completion. No symlink bypass or relaxation of Allure cleanup guards. Counters/preview use a dedicated run-output alias; normal preview checks are unchanged. Offline child preflight now actually runs original Allure preparation/cleanup, without credentials/browser/ERP, and checks published categories.
Local verification:104 cost contracts passed (target/cost-core-ready-local-20261205.log, plus earlier equivalent output-path verification target/cost-native-reports-local-20261205.log);130 shared authentication, cleanup, preview, reporting, capacity, environment gate and scheduling contracts passed (target/cost-standard-framework-shared-20261205.log);28 focused scheduling/launcher contracts passed (target/cost-original-scheduling-local-20261205.log). Ordinary project compilation without the cost profile succeeded at target/normal-core-parity-20261205 (target/cost-original-normal-project-build-20261205.log). Source-only reversible backup is target/cost-original-code-migration-backup-20261205; user WebData.properties changes were preserved. Native final sample a43f1a58-a942-4a52-8946-45f4531ef38b selects only four smoke invocations in Cloud/Cost at2346; completion/cleanup must be read before claiming live success. No full-suite run, forced recovery or historical result/journal modification.


### 2026-12-05 — Original framework migration verification
The separate Cost Studio now launches the existing original BaseTest/login/listener/sharing/cleanup framework for all 43 native cost classes (108 method families). Original ownership and report path guards remain enforced. Ordinary project compilation passes without the optional cost profile. No merge or push performed.

Verification: 111/111 offline Cost contracts passed (`target/cost-original-settlement-local-20261205.log`), alongside previously recorded 130/130 shared contracts. Native sample `a43f1a58-a942-4a52-8946-45f4531ef38b` executed exactly four invocations: three passed; linked partial return failed on first stock read (expected 8, observed 6). Its original failure remains unchanged. Cleanup completed (`cleaned=true`). Restored the original framework's bounded 30-second stock settlement expectation; tests verify immediate success, eventual success, persistent quantity/cost failures and immediate foreign-store rejection. This changed assertion path has offline verification; the failed live row still needs recheck. No full-suite pass or speed guarantee is claimed. Native TestNG exact data-row selection is verified offline to avoid replaying passed cases.


### 2026-12-05 — Completed original-runner unification (supersedes the partial migration above)
Cost Studio now calls the original `DesktopRunProcess.launchCommand` from the project root and the original `BusinessStabilityChild.runRound` / `BusinessRunListener` lifecycle. Removed the isolated Studio runtime builder, snapshot JAR launcher, report-copy bridge, custom preparation runtime and cleanup hold. The old preparation script is now an alias for the original Studio launcher in Cost catalogue mode. There is one Maven project; the separate Cost UI/catalogue and optional source profile remain, with no integration into ordinary suite selection.

The original listener creates one owned run branch, applies original target/resource/sharing settings and handles final cleanup/reporting. Cost fixtures borrow that branch; required scenario settings are scoped and restored instead of creating/deleting branches per class. The second branch in the explicit branch-isolation business case remains necessary test data, using the original branch creator and cleanup. BaseTest, WebDriverFactory, ApiLoginSession and FixtureRecordDeletion behavior remain unchanged. Exclusive XML contexts pass through the original scheduler without losing parameters, repeated class selections or native invocation filters; the original exclusive/parallel eligibility rules still apply.

The shared original recovery-journal reader now uses four bounded read-only workers, preserving every directory, JSON parse, origin/ownership decision, sorted blocker and malformed-file failure. No journal is skipped or treated as recovered by this optimization. Two previously user-excluded damaged journals were preserved byte-for-byte as sibling `.damaged-preserved-20261205` files and in `target/recovery-preserved-corrupt-20261205/manifest.json`; no external recovery/deletion of their records occurred. Historical source incident bytes and runtime evidence remain preserved.

Validation: normal project and Cost-profile Maven compilation both passed (`target/cost-unified-delivery-normal-20261205.log`, `target/cost-unified-delivery-build-20261205.log`). 104/104 Cost local contracts and 41/41 focused shared contracts passed (`target/cost-unified-delivery-local-20261205.log`, `target/cost-unified-delivery-shared-20261205.log`). Tests include late unrelated malformed journals, all matching blockers, exact data-row/context preservation, original launcher/root/report guards and original ownership refusal. The ordinary stability manifest test's stale expected count33 was independently reproduced with HEAD's original scheduler (actual38); its expected count now reflects the unchanged38 original method families. No business cases were added to that selection.

Live verification on Cloud / Cost / port2346: only the four invocations in `COST-V2-E2E-SMOKE-001` ran, one headless browser. Run `c41e36ac-c6c5-49b9-925b-fe710ccd67b2` passed4/4, with `cleaned=true`, `exitCode=0`, no stop. The previously failed linked-return quantity2 passed in this new run; the old failure remains unchanged. Original run evidence includes effective settings, a single selected context, ordinary reports and final cleanup confirmation. No new isolated runtime or per-class branches were created.

Observed comparison against `a43f1a58-a942-4a52-8946-45f4531ef38b`: invocation sum193.253s ->148.829s (23.0% lower); full measured preparation-through-cleanup502.376s ->453.816s (9.7% lower). The old run had3 passes/1 failure; the new run4 passes. These are two observations, not a controlled server benchmark. The final shared read-only scanning optimization was validated offline after this live sample and is not credited with the measured reduction. Exact row times/boundaries and limitations: `target/cost-unified-four-case-comparison-20261205.json`.

No full suite ran, no financial expectations were weakened, and no merge/commit/push/CI or ERP application source changes occurred. Remaining coverage/deferred business contracts are unchanged by this runtime task.


### 2026-12-05 — Direct original module lifecycle (supersedes earlier partial unification)
Removed CostV2ClassFixtures and its Lease/ThreadLocal data manager, CostV2Session and its standalone browser owner, isolated diagnostic entry points, RunEvidencePaths runtime bridge and Cost-specific report-write override. Native Purches Cost classes directly extend PurchaseScenarioTest: its actual BeforeMethod initializes PurchaseTestData with normal QA-PU ownership, reference sharing and recovery; its actual AfterMethod captures writes and its AfterClass cleans data. Warehouse inventory classes keep StoreScenarioTest and its original StoreTestData lifecycle. Sales/transfer workflows use their default original constructors. Existing historical-prefix recovery constructors remain for preserved evidence; they are not a new runtime or fixture manager.

Restored BusinessRunListener, BusinessSuiteScheduling, FixtureCleanup, PurchaseTestData, PurchaseFixtureApi, BasicDataFixturesApi, FixtureCleanupTiming, GitHubRunProgress and ReportResultMetadata to their original HEAD implementations. Removed Cost-specific shared branch preparation/settings entry points and payload overrides; required financial input settings are ordinary scenario steps through original module fixture requests and BranchConfigurationWorkflow. Cost descriptions register ordinary ScenarioReportCatalog entries. Cost Studio remains a separate catalogue/selection UI; no ordinary-suite merge.

Also removed the committed Cost-specific foreign-origin journal exception from BusinessBranchCleanup, restoring its conservative pre-cost implementation at3fef2e42: historical journals still block cleanup, malformed files still fail. No global parallel journal reader or new guard remains. Existing durable borrowed-reference evidence for manufacturing was retained to avoid weakening ownership checks; it now accepts the original QA-PU record owner as well as historical COST_V2_TEST records. This is a scenario dependency proof, not a replacement for FixtureOwnership or FixtureRecordDeletion. Closed-audit and uncertain-write scenarios remain explicitly retained/failed under recovery rules, not claimed fully qualified by this smoke sample.

Evidence: target/cost-direct-original-parity-20261205.json compares23 core components with their explicit originals. Normal Maven build passed; Cost build passed;96 local Cost contracts passed before the final conservative historical-guard restoration;48 original shared contracts passed. Focused final guard/borrowed-reference checks11/11 passed. Final rebuilt local totals are recorded in the delivery log. No class/method business coverage was removed:108 families /43 classes remain.

Authorized live sample13cb846e-e077-4bb9-9f5f-74073da06be2 on Cloud/Cost/2346 ran exactly4 invocations, all passed, cleaned=true, exitCode=0. Performance evidence observed original beginPurchaseScenario4 times, finishPurchaseCase4 times, cleanPurchasePage once. Total preparation through cleanup497.885s. This run verifies original execution behavior, not a speed guarantee or all policy variants. The final historical-guard restoration/borrowed-reference compatibility adjustment was checked offline after this live sample; no full suite rerun.

The pre-existing user-started broader run098b3b44-cab9-441f-b125-a5a34bc39739 was cooperatively stopped before rebuild:5 passed/1 failed/10 skipped, stopped=true, cleaned=true, exitCode=1. Its failure is preserved; no forced process kill or fake pass. No commit, push, merge, CI, server source changes or credential edits. Historical damaged bytes remain archived.

Delivery verification note: final local suite95 contracts (one redundant cost-origin guard contract removed).94 initially passed; original fingerprint test correctly detected source changes while documentation was updated. Exact fingerprint recheck passed1/1 after source settled (`target/cost-direct-original-fingerprint-recheck-20261205.log`). No live case repeated or reclassified.


### 2026-12-05 — Plain Arabic Cost explanations
Regenerated108 method descriptions from the existing248 manual cases without changing case IDs, method mappings, assertions or financial numbers. Visible titles, objectives, prerequisites, data, actions and expected results contain no Latin letters. Internal Java references/JSON keys retain their exact identifiers. Technical policy tokens translate to familiar Arabic; case references display as Arabic labels plus their numeric IDs. Each case has its own heading and numbered list; every action and expected result is on a separate block with spacing. Prerequisites/data/results render as individual bullets. Canonical manual requirements and historical results remain unchanged.
Validation: full Cost compilation succeeded;32/32 focused Arabic/report catalogue/metadata checks passed (`target/cost-clear-arabic-final-20261205`). Coverage checks visit all108 descriptions, require numbered lists, separated action/expectation blocks and no visible Latin letters. No live ERP run was started for this presentation change. Existing running Studio work was left intact. Previously generated reports are historical; new descriptions apply to newly loaded reports after Studio restart. Raw developer diagnostics/source paths are evidence and have not been falsified or translated in place.


### 2026-12-05 — Per-invocation tax/discount explanation and settings transition repair
User explicitly retained all three tax policies. Purchase lifecycle still expands two cost policies x three tax policies x direct/receipt purchasing (12 invocations by default). Its discount, activity and stocktaking choices now follow the selected original run profile rather than forcing transaction discount/public/periodic. Each invocation states Arabic tax policy at round start versus current invocation, item tax15% (or exempt), selected discount level, actual zero discount for this recipe, cost policy, purchasing stock effect and stocktaking method. This is presentation/evidence code; original fixture/sharing/ownership/cleanup components are unchanged.

Replaced the misleading generic20-case invocation description with scoped planned manual cases for the chosen tax and purchasing mode. Planned explanations do not claim executed/passed coverage. Actual checkpoint count and interruption/completion are attached separately. Original manual requirements, mappings, historical results and failed run4f766adc-1117-4e32-a6a3-80aece4cac90 remain unchanged. No manual pass is inferred from a grouped journey.

Fixed the null policy read after refresh by bounded exact-value header hydration. Wrapped the entire native business-policy transition in recovery/restoration handling, including failures before the settings scope is returned. Original settings are captured before attempting writes. If the original native Save notification times out, there is no second Save: reload session, verify exact target profile, reopen persisted form and verify unrelated fields. Unknown outcomes still fail and retain evidence. Original BranchConfigurationWorkflow/guards are reused; no new runner/fixture manager was introduced.

Validation: Cost profile compiles;98/98 offline contracts passed (`target/cost-settings-fix-local-20261205`). Focused tests verify all3 policies/12 selections remain, both discount modes display accurately, indirect receipt explanations exclude direct/other-tax cases, no visible Latin letters, and lost notifications never trigger a second Save or accept an unpersisted target. These are local checks, not a live pass of the previously failed configurations. No live ERP run or external recovery started for this correction. Previous failed-run branch/journals remain retained; external network disconnection is not claimed fixed. No merge/push/commit/CI.


### 2026-12-05 — Shared Arabic report layout and recorded failure requests
Generalized spaced numbered descriptions to every registered shared scenario while retaining all source case content, IDs and assertions. Added an early Arabic direct-reason section to failed/broken/skipped results and Studio launch failures; unknown root causes remain explicitly unknown. Original statuses, identities and raw failure traces are preserved.
Bounded same-origin failed XHR/fetch observation records endpoint path, operation, HTTP status and a limited message/title only. Query strings, request bodies, headers, authentication endpoints and credential-shaped messages are excluded. Original request returns/promises are retained; no retries or guard changes. Recorded fixture error text is distinctly labelled as message evidence, not browser capture or a complete API address. Several observed errors are evidence, not automatically proven root causes. HTTP500 does not claim an internal server diagnosis. Historical reports are unchanged; this applies to future runs.
Verification: 67/67 focused report/catalogue/metadata/Vue/Studio contracts and 98/98 offline Cost contracts passed. Node observer checks preserve returns/promises and verify bounded failures, path sanitization and credential exclusion. Cost-profile compilation passed. No live ERP test or external recovery was performed; no merge/commit/push/CI.

Final verification: ordinary project compilation also passed (`target/report-clarity-normal-build-20261205.log`); `git diff --check` passed. Idle Cost Studio was restarted with verified report-clarity classes and opened in Edge; local page HTTP200, no active run or cleanup (`target/cost-report-clarity-studio-20261205.log`). Browser observation is bounded to requests on the current page origin after installation; an absent capture is labelled unrecorded rather than guessed.


### 2026-12-05 — Explicit failure source and required review
Extended the existing OutcomeClassification with a separate source explanation; original verdict kinds, TestNG status and confirmed-issue rules remain intact. New Arabic source/evidence/required-review fields appear in failure descriptions and result labels, failed-request explanations, run overview and Studio launch diagnostics. Categories distinguish browser session failure, network, server/database, login/permissions, ownership/setup protection, test-code failure, confirmed application defect, unexplained result discrepancy, screen-step failure and unknown source. Missing elements/timeouts and numeric mismatches do not prove application or browser defects. HTTP5xx identifies a failed server response, not its internal cause. An observed request failure alone is not promoted to the cause of the whole test. Confirmed application labels require the existing confirmed issue match.
Verification: Cost-profile compilation and78/78 focused local classification/report/catalogue/Studio contracts passed (`target/failure-source-local-20261205`). Tests cover nested causes, HTTP status recognition, no false classification for arbitrary500 values, review actions, preserved outcomes and metadata. No live ERP cases, external cleanup, merge, commit, push or CI. Existing Studio was busy and was preserved; new source classifications require reopening Studio after the current work finishes. Historical reports are unchanged.


### 2026-12-05 — Continuation handover refreshed
Updated the leading current section of CostCalculationV2/COST_V2_HANDOFF.md and added pointers in Cost continuation and the shared coverage handover. Records latest reporting implementation/local evidence, old-vs-current Studio classes, busy-state observation, preserved live failures and safe next-chat entry. Documentation/read-only state inspection only; no tests, live transactions, recovery or Git mutations.

### 2026-12-06 — PR78 offline merge-check repair
The PR is mergeable; failed checks came from maintainability regressions and stale contracts after suite/report changes. Split sales/purchase dataset verification and uncertain-write reconciliation into owner-bound helpers; preserve existing public recovery launchers, journals, ordering and guards. Separate cost/ERP report registries. Add sanitized observer/origin diagnostics. Keep the 400-line limit unchanged. Repair historical suite resolution, nested temporary suite setup and explicit internal-catalog inspection. Align description-layout assertions with current reporting; add twelve source-backed sales-list/planning explanations and remove fourteen stale references to pagination cases excluded by the recorded 2026-11-12 owner decision. Historical reports and delegation manifests remain evidence, not new execution.
Applied the existing formatter to its failing inputs and pinned LF through Spotless/.gitattributes for reproducible Windows/Linux checkouts. The formatting scope is wider than the behavioral repair; no unrelated functional changes are intended. Preserve pre-existing WorkerStoreRuntime eligibility/test edits. Python CI checks now use Bash so both runners stop at the first failure. AGENTS.md requires the full offline gate before publication readiness and forbids weakening checks. Final local verification is recorded in SYNC_STATE.json. No live ERP/HR session, external write, commit, push, merge or CI run. Repository-wide baseline remains unchanged.

Verification: 1659/1659 local TestNG contracts passed with zero failures/errors/skips (`target/merge-repair-verified-ci.log`); 34 Python unit tests plus credentials/maintainability policies passed; 31 Node transport tests passed. All 159 report registry mappings are preserved without duplicates. Final docs-only line-ending correction follows the successful Java run; no Java behavior changed afterward. GitHub/Ubuntu checks were not rerun.

## 2026-12-06 — Prepare complete Cost purchases/units GitHub run

Prepared the exact first Cost file for GitHub using Cloud/Cost, its configured URL and the original module runner/cleanup. Cost-profile compilation retains the workflow classpath; named Cost secrets never fall back to another tenant. Fresh GitHub completion suppression is scoped to the current run while historical results, malformed-evidence failures and partial exclusions remain. Studio and Allure use the requested personal display name `Mamdouh QA Studio`. Offline validation passed:100 Cost contracts,1662 ordinary CI contracts with packaging/Spotless in the isolated checkout,34 Python contracts/policy checks,31 Node contracts and the Studio build. First root CI was interrupted during historical-journal scanning; logs and journals are preserved. These are Windows offline results only. The user subsequently explicitly authorized task-only commit/push on a separate branch, named Cost secret configuration and complete first-file dispatch/monitoring through Allure delivery; these actions are being prepared. HEAD remains917a433d; historical baseline and unrelated sales/performance work are preserved. See CostCalculationV2/COST_V2_HANDOFF.md.

## 2026-12-06 — Diagnose GitHub Cost purchases outcome

Retained run47653564050 at published source eabf39af completed5 passed /5 failed /90 skipped, exit1, with exact owned-branch cleanup confirmed. All five failures belong to the purchase lifecycle: two row-delete click timeouts with inherited misleading filter text and three native-disabled tax-policy setup failures. The final inclusive/indirect case also recorded cost23 versus20, then failed restoration to NetBased. This tax drift blocked6 remaining lifecycle invocations and84 later invocations in35 contexts. Original outcomes, screenshots and journals are preserved; no rerun, source fix, external recovery or new publication. Allure is available locally; see the latest Cost handover and synchronization entry.


## 2026-12-06 — Implement selected-policy Cost execution and precise Delete diagnostics

Purchase lifecycle data now follows Studio's selected tax policy rather than expanding all3 inside one run; generic owned Cost defaults retain the selected activity, discount and stocktaking. Scoped filters reject foreign-tax rows. Updated Arabic report scope and offline contracts. Purchase deletion reuses existing verified row identities, records native control evidence, and replaces inherited filter timeout text with operation-specific diagnostics. Added a bounded existing-date-field readiness wait without forcing missing/locked controls. Two exact failed-case replays each failed with cleanup confirmed; the second proved1 matching disabled Delete button and no tax-policy drift. No application code, financial assertion relaxation, forced recovery or successful-case replay was introduced. Final offline publication gate is pending.

## Independent sales/purchase stock effects — 2026-12-06

Owner selected two independent run choices. The new owned branch is created and verified with both flags; local/GitHub requests, saved history and replay preserve them. Cost lifecycle selects one purchase mode, never changes it mid-run, and marks incompatible fixed-mode recipes Not Applicable without weakening financial assertions. Existing active runs and historical evidence remain unchanged. See Cost handoff for limits and final offline verification.

## Selected branch cost policy — 2026-12-06

Owner requested Average/Last purchase price alongside the independent direct sales/purchase choices. Apply and verify all choices at branch creation, persist them for replay and report them in Arabic. Cost providers honor the chosen policy; conflicting recipes remain Not Applicable and no financial assertion is relaxed. Local-only changes: no staging, commit, push or new live execution. See Cost handoff for validation and preserved failed GitHub run47686220418.

## PR81 conflict resolution — 2026-12-06

Merge origin/main0388b583 into the existing cost/settings branch atcd6e4c2d. Preserve the newer selected-tax, independent direct/indirect sales and purchases, chosen cost policy, original guards and Arabic explanations. Combine historical authorization/publication records with newer run outcomes without changing evidence or claiming recovery. The user explicitly requested resolution and merge; publication is within that current request. Offline gates must pass before publication; no live ERP/HR run is requested. Historical analysis baseline is unchanged.

## PR81 hosted Windows fixture roots — 2026-12-06

Linux CI passed; hosted Windows exposed18 failures across6 Studio contracts because their already-created temporary roots were lexical absolute aliases rather than canonical filesystem paths. Resolve those test fixture roots with toRealPath, matching the strict production report/history path contract. Production symlink/traversal guards and all assertions remain unchanged. Revalidate all contracts and both hosted platforms before PR merge.

## PR81 merged — 2026-12-06

Resolved10 conflict files preserving the latest Cost/Studio settings, guards and historical evidence. Corrected hosted-Windows temporary fixture roots without changing production path guards. All1672 ordinary and105 Cost local contracts passed; both GitHub Windows/Linux checks passed on e9ad0366 (run47697854968). PR81 merged as59649f83, and the original checkout fast-forwarded fromcd6e4c2d toe9ad0366. Post-merge main CI47698375459 was running at confirmation; no green claim for that separate run. Historical analysis baseline unchanged; no live ERP execution/recovery.

## NetBased/Average Cost purchases completed — 2026-12-07

GitHub47698612957 on merged59649f83 completed24 business passes /14 failures /9 skips, with0 configuration failures, owned branch created and cleaned=true, exit1. Five skips require another purchase mode; four retain partial numerical observations with blocked native actions. Keep these separate from application failures and do not promote partial coverage. Standalone Allure copied from this run to outputs/Mamdouh-QA-Allure-47698612957.html; exact evidence under target/cost-github-results/47698612957/target/github-run/47698612957-1. Original failures/journals preserved; no rerun or historical recovery. Monitor removed after report delivery. Historical analysis baseline unchanged.

## Saved sales cost remains fixed — owner correction 2026-12-07

The owner confirmed that a sales invoice saved at unitcost10 remains at10 after a prior purchase is edited. CV2-051 (sale20) expects COGS200, superseding15/300. Correct its automation and Arabic manual/report descriptions and generation inputs; preserve the original actual0 and the old run evidence. Inventory/return/posting rules are not redefined. Existing historical opening/manufacturing sale-repricing assumptions require downstream review before being treated as current intended behavior. No new live execution or publication. Historical baseline unchanged.

## Cost sale readback confirmation — 2026-12-07

User could not reproduce the reported zero-cost sale. Fresh original owned Cost lifecycle3ef54630 replayed CV2-062: saved API unitcost20 before/after opening invoice; native invoice line totalcost80 for4 units; remaining16@20. Defect did not reproduce. Invoice-profit report contained no document rows, so its cost/profit remains unverified. Do not label absent rows as zero cost. Native selectedItem costPrice is line-total80 versus stored DTO per-unit20; do not interchange them. Original cleanup confirmedtrue/exit0; branch removed. Historical zero evidence retained, root cause unknown; no blanket failure reclassification, commit, push or application changes. CV2-052 middle-receipt edit is a separate manual recipe, not a confirmed current bug.


## 2026-12-07 — General Studio purchase failure repair

Reviewed the fixed 21-skipped/three-business-failure snapshot of run915bb4f2-7d12-45c2-b7b9-c07933be9456. Prepared state-driven native branch-menu selection and removed eager feature-tour injection on report window switch. Two save requests were captured pending without a response; original failures/journals remain, with no retry or success claim. Added offline regressions and retained existing unrelated work. See [focused report](../testing/PURCHASE_STUDIO_TRIAGE_20261207.md). No live run, recovery, publication or baseline advance.

Verification: full Windows offline CI1680 passed, focused30 passed, Python34 passed, Node31 passed, zero credential/maintainability violations, Spotless passed. Report delivery disabled; no live qualification or Linux/GitHub result claimed. Source hashes are recorded in SYNC_STATE.json.


## 2026-12-07 — Purchase write journals and selected Studio policies

Reviewed the completed original run (63 pass,8 fail,58 skip; cleanup unconfirmed). Fixed capture ordering for discount/rejection/teardown, retained dependencies when settlement is unknown, and preserved selected direct modes/cost policy in reconstructed requests. Tax review uses the scoped profile. New offline regressions cover late commits, cleanup retention and96 policy combinations. No new live run/recovery or baseline advance. See [focused report](../testing/PURCHASE_STUDIO_TRIAGE_20261207.md).

Final verification after the previous-case settlement barrier: Windows offline CI1685 passed; Python34/Node31 passed; Spotless and policy gates passed. Intermediate failed lifecycle evidence remains preserved. No live qualification or publication. Source hashes and logs are in the focused synchronization entry.


## Cost sales/returns GitHub preparation — 2026-12-07

Owner selected `CostCalculationV2/suites/02-sales-returns-testng.xml`, then authorized local preparation only and explicitly reserved commit/push for themselves. GitHub support now admits exactly the first purchases suite and this second suite. Both require Cloud/Cost with the configured Cost URL; their workflow uses named Cost secrets without generic fallback, compiles the isolated Cost Maven profile and retains run-scoped Cost evidence/reporting. Cost Studio uses the same two-suite allowlist. Other Cost suites remain local-only. User-selected business policies continue through the existing request; module scenarios and their conditional applicability are unchanged. No dispatch, live session, recovery, commit or push was performed. Local validation and hashes are recorded in SYNC_STATE.json; Linux/GitHub execution remains unverified. Historical baseline is unchanged.


## 2026-12-07 — Cost sales/returns GitHub triage

Reviewed exact run47832315656 at c17093374b4ff6d66cd2eea543ea822df003baae:5 business passes,3 failures,16 skips;10 setup and2 cleanup failures separately. Completion cleaned:false/exitCode2. Fixed loss of nested cleanup causes and persisted authentication-environment classification; added Cost-only outward edit provenance. Original financial assertions, journals and results remain unchanged. [Focused report](../testing/COST_SALES_RETURNS_GITHUB_TRIAGE_20261207.md) and SYNC_STATE.json record local verification and outstanding application/environment/live limits. Historical analysis baseline is unchanged.


## 2026-12-08 — Studio stale build repaired

Offline planning reproduced missing Invoice.SalesCreateSourceTest in the old Studio classpath. Rebuilt existing target/react-studio-build successfully; same selection now plans two suites. Restarted general Studio and started owner-authorized run d8d040aa-91c1-4d9d-9b8b-2b2456b4fcc3 with report email disabled. Current source/user changes and historical journals preserved. No code edit, commit, push or CI; baseline unchanged. Run outcome pending.

Observed at13:20 Cairo:42 cases planned; first two sales scenarios actually started. Startup/classpath blocker cleared; no full-run pass claimed.


## 2026-12-08 — Owner stop completed and cleanup timing reviewed

Run d8d040aa-91c1-4d9d-9b8b-2b2456b4fcc3 completed stopped=true/cleaned=true/exitCode1;25 passed,1 failed,2 skipped. All156 recorded fixture removals succeeded. Cumulative recorded guard cost6.301s versus delete dispatch794.194s, reads89.418s and journals0.736s; these overlap nested/parallel measurements and are not wall-time sums. Coverage class final cleanup lasted660.655s. The guard is not the dominant measured bottleneck. Keep ownership/dependency protection; no production changes, new execution or broad recovery. No source fix applied: this review establishes slow per-record deletion and deferred class cleanup, not an independently proven safe performance patch.


## 2026-12-08 — E2E retained evidence triage

Reviewed owner-run6c67e5ef-adc3-44f9-8f0d-aaf23b9177bc with Restaurant/Periodic/NetBased/immediate stock flags verified. First10 invocations fail before downstream journeys: unchanged sales stock, zero customer debt, and supplier-delta timeouts after purchase stock check. Documents persisted as unposted. This does not prove posting is the cause, nor establish10 independent application defects. Preserve assertions and evidence; application rule/affected readback qualification remains needed. No source edit, live replay, stop/recovery command or baseline advance.


## 2026-12-09 — Sales create sheet and original fixture execution

Added13 sales-create method families/45 business invocations, registered in the existing sales invoice/module/Regression suites, with Arabic case descriptions. Reused SalesScenarioTest/SalesTestData, bounded admin-owned operator fixtures, scoped/journaled policy restoration, FinancialWorkflow and native source routes. Original DesktopRunProcess and saved-run replay retain sharing selections; no worker/measured-data allowlist expansion. Documented these obligations in AGENTS.md and AUTOMATION_ARCHITECTURE.md.

Full Demo round38/45 passed; saved-run replay19/24 passed,5 failed,0 broken/skipped. Latest combined40/45 passed; both completions cleaned=true. Retain failures for major-unit min-price500/501, duplicate aggregate stock, operator credit bypass, and unauthorized price-increase attempt saving after reset. Owner explicitly requires the last case to block the whole invoice. Cost-policy cases excluded; unit/native cost readback passed1/3/1.25. See docs/testing/SALES_CREATE_SHEET_COVERAGE.md for authority, evidence, repairs and limitations. Baseline not advanced; HEAD unchanged c841d7f4b1bf71de37c8159bda9f9651485a9b00. No commit/push/CI/report delivery.

Verification: Maven1,701 local contracts passed with0 failure/error/skip; Python9 workflow checks and Node31 passed. Markdown formatting normalized after the test gate; verify rerun skips unchanged tests. Local Windows evidence only; no GitHub/Linux CI claim.


## 2026-12-10 — Non-cost ERP defect evidence report

Created a filtered RTL presentation from the existing application report and the 2026-12-09 sales replay evidence: 44 issue groups (4 recent, 40 historical). Excluded cost/cost-center findings, cost-dependent comparisons, HR and unresolved purchase/transport outcomes. No live session, tests, source change or baseline advancement. Current application status remains unverified beyond retained evidence.


## 2026-12-18 Sales UI scan

Added isolated Selenium UI snapshots, local JSON/HTML renderer and invoice guide observations.

## 2026-12-18 Sales verification

Compared independent Selenium sessions across ten routes and ran the original sales invoice XML on isolated Demo Public. 35 passed, 1 failed (ERP-0816), 0 skipped. Cleanup confirmed. Review workbook is a separate copy.

## 2026-12-18 Sales module review

Added a three-session scanner audit, 72 Arabic manual mappings and evidence reconciliation for sales, POS and bulk invoice preview. Fixed report data references after per-method reset and added a bounded wait for branch chart series.


Sales manual gap review v1 at 9cc0ad07. Six comparable captures across ten routes, 61 route/CSS pairs and eight unique action matches. 267 existing methods matched, ten proposed manual cases. Dashboard and conditional/post-save evidence incomplete.


2026-12-19 | Owner authorized recovery only for module-220609 and non-saving Demo Public sales inspection. Five pending records cleaned, branch deletion confirmed by target/cleanup/eb662548-2267-4d2a-95ac-7bcac9b9c5f0/summary.json and DELETED state. No tests executed. At 9cc0ad07, docs/sales/sales-gaps-v2.json and .html cover ten sampled routes, 569 descriptive selectors (558 repeated across sessions), 981 context-sensitive expressions and 38 proposals including the initial ten. Incomplete POS sample excluded. Baseline unchanged.


2026-12-19 | Sales SL-GAP-01 through SL-GAP-38 implemented, owner-approved v2. 34 sales, 2 POS and 2 POS bulk previews under accounting. 38 unique methods added to regression, ERP catalogue 1557, HR unchanged at 154. Compiled offline with Java 21 and -DskipTests. Source, XML, catalogue, manual and Allure mapping verified statically. No tests executed. Live selector behavior, date fixtures, report layouts and cleanup remain unverified.


2026-12-19 | Owner authorized Demo Public SL-GAP-01 through 38 only, including cleanup. At 090ac5b9, update interrupted after 14 completed results, recovered 32 records and deleted branch. Remaining 24 completed on fresh branch, cleaned and deleted. 25 passed, 5 failed, 8 broken. See target/ui/sales38-1219-1256/results.html. No additional runs authorized.

2026-12-19 | Demo Public focused sales retest at 090ac5b9 plus local fixes. 13 unique methods, then 6 and 2 targeted retries. Latest 9 passed, 4 failed, none broken. SL-GAP-14/15/16 cancel disabled without file; 08 saved dealerPhone matched UI but zero rows, filter source unresolved. All three branches cleaned and deleted. See target/ui/gap13-1345/review.html.

## 2026-12-19 - Posting automation preparation

Mapped ERP-1718 through ERP-1752 in docs/testing/posting-manual-automation.md. Extended the sales check and added profile-driven document and control checks to accounting and regression. No build or execution requested.

## 2026-12-20 - Account posting verification

Test/Public account posting executed across both inventory profiles. 34 of 35 unique cases passed after repairs and retries. All seven branches deleted, including two guarded recoveries. ERP-1749 still rejected. See docs/testing/posting-manual-automation.md.


### 2026-12-20 Concrete review

Cloud Demo concrete review at b8159189. First run 15/26 new methods passed. Targeted retries reached 23/26 and both extended adjustment methods passed. ERP-1763 and ERP-1766 blocked by blank disabled cement selection. ERP-1779 component codes absent despite correct stock effects. Evidence target/concrete-eval/live1..live5. First two branches retained with journals, last three deleted.


### 2026-12-20 Shared scanner review

Shared UiScanner captures field, column, dialog, visible proxy, table and date context. Wait for busy indicators and combobox transitions. Reports distinguish repeated identity from enabled controls. JDK 21 isolated compilation and local replay passed for reservations, quotation, invoice list, sales dashboard, under-review, orders (two states) and transfer. Simulated transitions only. No live execution or changes to existing cases.


### 2026-12-21 Concrete block UI scan

Cloud Demo owned Concrete block scan at b8159189. Rechecked stored flag and branch checkbox after interruption. Two full sessions plus two focused sessions covered 39 screens, 59 report tabs and the exchange order picker. Restored setting and verified deletion. POS search had no popup for the sample query.


### 2026-12-22 Block manual coverage

Added ten block cases under a separate activity filter. Reused five reserved IDs and allocated ERP-1788 through ERP-1792. Previous 1448 entries unchanged. HTML and Excel verified. No manual execution.
