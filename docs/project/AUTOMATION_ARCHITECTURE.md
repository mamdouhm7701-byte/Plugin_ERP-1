# Automation architecture

Revision 1, 2026-11-01. All architecture below is SRC unless marked otherwise. No code was executed during onboarding.

## Page hierarchy and composition

| Verified hierarchy/component | Source and role |
| --- | --- |
| `Abstract` -> `DocumentPage` -> `AbstractForSales` -> `SalesModulePage` -> `Invoice`, `QuotationPage`, `SalesOrderPage`, `SalesReturnPage`, `InvoicListPage` | [Abstract](../../src/main/java/Plugin_ERP/System_Modules/Login/Abstract.java), [DocumentPage](../../src/main/java/Plugin_ERP/System_Modules/Login/DocumentPage.java), [SalesModulePage](../../src/main/java/Plugin_ERP/System_Modules/Login/Invoice/SalesModulePage.java). |
| `DocumentPage` -> `AbstractForPurchases` -> `PurchaseModulePage` -> purchase typed pages | [PurchaseModulePage](../../src/main/java/Plugin_ERP/System_Modules/Login/purches/PurchaseModulePage.java). |
| `DocumentPage` -> `AbstractForStore` -> `StoreModulePage` -> movement pages | [StoreModulePage](../../src/main/java/Plugin_ERP/System_Modules/Login/StoreModel/StoreModulePage.java). |
| `DocumentPage` -> `AbstractForBills` | [AbstractForBills](../../src/main/java/Plugin_ERP/System_Modules/Login/AbstractForBills.java); inspect the specific specialized page before choosing inheritance. |
| `Abstract` -> `AbstractForDealer` -> basic/dealer pages | [AbstractForDealer](../../src/main/java/Plugin_ERP/System_Modules/Login/AbstractForDealer.java), [Customers](../../src/main/java/Plugin_ERP/System_Modules/Login/DealerModel/Customers.java). |
| `Abstract` -> `FinancialMovementPage` / `ProductsModulePage` / `VouchersPage` | [financial](../../src/main/java/Plugin_ERP/System_Modules/Login/FinancialMovements/FinancialMovementPage.java), [products](../../src/main/java/Plugin_ERP/System_Modules/Login/Products/ProductsModulePage.java), [vouchers](../../src/main/java/Plugin_ERP/System_Modules/Login/GenralAccountant/VouchersPage.java). |
| `PageContext` record and delegated components | [PageContext](../../src/main/java/Plugin_ERP/System_Modules/Login/PageContext.java). `Abstract` delegates to PageFormFields/PageRecordActions/PageNavigation/PageSelections/PageFeedback/PrintedDocumentControls. Document/module pages delegate form, line, save capture, list and print work. |
| HR workspace and focused pages | [HrWorkspace](../../src/main/java/Plugin_ERP/System_Modules/HumanResources/HrWorkspace.java), [HrEmployeeTabPage](../../src/main/java/Plugin_ERP/System_Modules/HumanResources/HrEmployeeTabPage.java); dependent, salary-item and vacation-balance pages extend this tab base. |

Page methods include some validation/assertion behavior as part of the existing framework. Preserve established compatibility names and delegation; do not introduce a new universal page base or move all assertions during feature work.

## Browser and test lifecycle

- [WebDriverFactory](../../src/main/java/Plugin_ERP/Drivers/WebDriverFactory.java) owns a `ThreadLocal<WebDriver>`, rejects a second active owned session on a thread, decorates session health/video and uses Selenium `ThreadGuard`. `quitDriver(ownedDriver)` releases only the caller's ownership. Chrome/Firefox/Edge extend [AbstractDriver](../../src/main/java/Plugin_ERP/Drivers/AbstractDriver.java).
- [Chrome](../../src/main/java/Plugin_ERP/Drivers/Chrome.java) creates local/local-headless or remote drivers directly. No separate WebDriverManager dependency is declared. Chrome defaults to EAGER page loading, configures downloads under shared `target/cash-export-downloads`, and accepts insecure certificates. Other browser capabilities must be checked in their own implementation; Chrome parity is not assumed.
- Core [BaseTest](../../src/test/java/Plugin_ERP/Tests/LoginTest/BaseTest.java) starts/logs in once per class, optionally binds/verifies a branch profile, checks session/profile around methods, and quits at `@AfterClass(alwaysRun=true)`. Login can use UI or an API/session path selected by configuration. Setup failures capture evidence and clean up.
- Module bases such as [SalesScenarioTest](../../src/test/java/Invoice/SalesScenarioTest.java), [PurchaseScenarioTest](../../src/test/java/Purches/PurchaseScenarioTest.java), [StoreScenarioTest](../../src/test/java/StoreTest/StoreScenarioTest.java) and [FinancialScenarioTest](../../src/test/java/FinancialMovementsTest/FinancialScenarioTest.java) orchestrate case-specific data/capture/assertions and page-group cleanup. Local contract classes need not inherit a live base.
- HR [HrBaseTest](../../src/test/java/HumanResourcesTest/HrBaseTest.java) uses the shared run environment gate while preserving its HR-specific login handoff and fixtures. It verifies the prepared ERP branch before opening HR. If HR opens with a different branch ID, it selects the exact generated branch name in the HR menu and pins the ID returned by the HR session before fixture access. Raw standalone HR XML can still use its configured HR environment.
- [StudioHrRun](../../src/test/java/SuiteSupport/StudioHrRun.java) selects HR suites as part of the normal desktop, Studio and GitHub run plan. One BusinessRunListener manages branch setup and cleanup for standalone HR selections and combined levels. HR cases share TestNG, Allure, monitoring and saved-failure context. The HR suites remain serial under the case isolation rules. Pending employee, movement or payroll journals hold the run branch and appear in the cleanup review.
- Studio lists HR in the module selector. Local Studio selection honors an explicit `loginUrl` in the run request across all modules. A request without a URL resolves the saved environment and tenant. History preserves the effective URL and records whether it was explicitly supplied. Replay validates the original target.
- HR setup verifies the mounted, authenticated dashboard before creating fixtures. If the HR tab times out, the workspace closes the single newly opened tab, clears the browser HTTP cache when Chromium supports that command, refreshes the original ERP page, waits for its authenticated session, then clicks the HR link again. The original failure is retained if recovery fails.
- HR handoff permits the standard HTTP-to-HTTPS upgrade on the link's host. A different final origin requires the trusted `<tenant>.HrWorkspaceUrl` in the local runtime configuration. The authenticated final origin is pinned for fixture checks. Mismatch diagnostics record origins without paths, query strings or tokens.
- HR journals retain the actual HR origin and branch ID for fixture access and recovery, plus the owning ERP run branch ID so pending HR data blocks cleanup of the ERP run branch.
- HR branch activation is idempotent and checks the exact generated Arabic and English names against one workspace branch. A timeout allows one refresh and reselection in the same HR session before fixture access.
- Initial local HR browser creation retries once for Chrome's specific "unable to connect to renderer" session-creation error. A second failure retains the first exception. This happens before ERP login and fixture access.
- Detailed payroll printouts use a labeled employee block and a labeled salary total. Their assertions verify that layout explicitly. Tabular report assertions still require employee data rows below column headings.
- [LoginTest](../../src/test/java/Plugin_ERP/Tests/LoginTest/LoginTest.java) has its own login scenario lifecycle; do not apply the already-authenticated BaseTest to negative login tests.

## Fixture and isolation contract

Per-module `*TestData`, `*FixtureApi`, `*FixtureDefinitions`, `*FixtureDeletion` and recovery classes separate prerequisites from UI behavior. Browser-side service calls use authenticated Vue/store access through [VueComponentAccess](../../src/main/java/Plugin_ERP/Util/VueComponentAccess.java); the presence of REST Assured does not mean every fixture uses it.

[FixtureContextGuard.verify](../../src/test/java/TestSupport/FixtureContextGuard.java) checks origin and active branch. [FixtureOwnership.owns](../../src/test/java/TestSupport/FixtureOwnership.java) proves marker/record/owned line identity; [FixtureRecoveryJournal](../../src/test/java/TestSupport/FixtureRecoveryJournal.java), [FixtureJournals](../../src/test/java/TestSupport/FixtureJournals.java) and pending-write/recovery helpers retain uncertain creates/deletes. Cleanup follows reverse dependencies and keeps unresolved records/journals. Stable reference reuse is group-scoped; mutable balances/items/counterparties stay isolated where needed. Exact policies differ by module and HR.

Important locations: `target/sales-fixtures`, `target/sales-attempts`, `target/purchase-fixtures`, `target/purchase-attempts`, `target/hr-case-fixtures`, `target/hr-case-movements`, `target/hr-case-payrolls`; other module locations are defined by their TestData/recovery classes. Branch creation state under `config/business-branch-state` is deliberately durable. These paths are recovery state, not disposable test success evidence. See [page fixture lifecycle](../testing/PAGE_FIXTURE_LIFECYCLE.md), [HR setup](../hr/README_AR.md).

## Synchronization and assertions

[WaitManagement.fluentWait](../../src/main/java/Plugin_ERP/Bots/WaitManagement.java) uses `defultwait`, 500 ms polls and selected transient interaction exceptions. [UiPolling.configure](../../src/main/java/Plugin_ERP/Util/UiPolling.java) defaults to 200 ms where explicitly applied; many pages also instantiate direct waits. [ReportReadiness](../../src/main/java/Plugin_ERP/Bots/ReportReadiness.java) waits for document readiness, absent loaders and rendered report text. No `implicitlyWait` call was found in Java source; there is no universal single timeout/poll setting. Existing `Thread.sleep` calls found are report-upload/journal backoff, not Bots UI sleeps.

Assertions use TestNG, domain persistence/stock/balance checks, calculation oracles and `Util/Allur` scenario reporting. [DecimalAmountComparison](../../src/main/java/Plugin_ERP/Util/DecimalAmountComparison.java) permits configured fractional monetary tolerance (default 0.3), while integer expectations remain exact. Do not assume all comparisons are exact or all callers use tolerance. New financial expectations need explicit criteria for rounding/tolerance.

## Execution, parallelism and reporting

### Fixture sharing and original execution path — owner clarification, 2026-12-09

New scenarios must keep the original `DesktopRunProcess` -> `BusinessStabilityChild` -> `BusinessRunListener` lifecycle, including the workspace lock, owned branch preparation, effective settings, evidence and final cleanup. Studio defaults to cleanup. Turn off `Clean up test data` or select `retain_test_data` in the ERP live GitHub workflow to preserve a new owned branch and fixtures. Cost V2 is excluded. Tests that exercise business deletion still run. Retention writes `RETAINED_BY_USER` after worker release and ownership checks. HR keeps employee, payroll and movement journals. A subsequent class receives a fresh worker store when retention is enabled. Recovery scans remain unfiltered. An unattended invocation may call this existing entry point; it must not replace branch preparation or finalization with a separate runner. Pass the existing sharing selections through unchanged, and never echo or persist login secrets in requests or documentation.

`SalesScenarioTest` / `SalesTestData` remain the owners of sales fixtures. Their existing keys share stores, units, main categories, qualified categories and designated parent/store accounts within the owner. Each method keeps its own mutable items, customer/subaccount, document marker, quantities, debt and movement records. The new sales-create cases use this lifecycle; they do not share mutable transaction datasets or extend the measured browse allowlist. A receipt/source journey shares only its explicitly linked entities within that journey and cleans children before parents.

`WorkerStoreRuntime` remains controlled by the existing setting, exact-class allowlist and verified run/origin/branch/thread guards. New, unqualified classes fall back to the existing class-owned stores; their presence does not authorize adding them to the allowlist or changing sharing defaults globally. Operator sessions used to test permissions provision owned store membership before login and use the original `BrowserSessionHealth` decorator, including native feature-tour handling. They keep their fixtures under the original admin owner, close their browser after capture, and delete their owned users only after dependent sales cleanup. Never share a WebDriver across workers or delete unresolved journals to make cleanup appear successful.

- Suite declarations in `src/test/resources` default to `parallel="none"`; regression composes module suites. Runner entry points assemble ordinary levels with the selected HR suites. The underlying ERP planners and policy matrices retain their own scope. IntelliJ `.run` entries, PowerShell wrappers and `SuiteSupport` launchers can select/transform suites and configure business activity policies.
- [ParallelSuitePlanner](../../src/test/java/SuiteSupport/ParallelSuitePlanner.java) and [BusinessSuiteScheduling](../../src/test/java/SuiteSupport/BusinessSuiteScheduling.java) partition selected classes into parallel/exclusive groups, constrain workers to 1–6 and set data-provider workers to 1. [BranchIsolationListener](../../src/test/java/SuiteSupport/BranchIsolationListener.java) uses an explicit independent-class allowlist and a fair JVM-local read/write lock; unlisted classes are exclusive. [BranchMutationLock](../../src/test/java/TestSupport/BranchMutationLock.java) is also JVM-local. These locks do not coordinate separate Maven processes or machines.
- Branch policies cover activity, tax, discount level and inventory method; [BranchProfileGuard](../../src/main/java/Plugin_ERP/BranchProfiles/BranchProfileGuard.java) and core setup verify selected profiles. Configuration/provisioning launchers can mutate external branch state and require authorization.
- [TestNGListeners](../../src/main/java/Plugin_ERP/Listeners/TestNGListeners.java) records performance, screenshots/video and Allure evidence, builds failure summaries, and can generate/open reports or send optional email/Drive delivery. Core [RunEnvironmentGate](../../src/main/java/Plugin_ERP/Util/RunEnvironmentGate.java) prevents repeated new scenarios/creates after license capacity failure while retaining cleanup/read access.
- `pom.xml` uses Surefire and AspectJ. CI profile selects `ci-testng.xml`, writes under `target/ci` and disables automatic HTML/opening by default. [.github/workflows/local-checks.yml](../../.github/workflows/local-checks.yml) runs Python checks and Maven verification on Windows/Ubuntu. These are executable tests and were not invoked during onboarding. Optional delivery credentials can be provided in CI; inspect delivery flags before any authorized run.

Shared reporting compacts consecutive successful recorded checks at the same step level when Allure writes the result. Failure rows and business actions remain in order. The independent HTML summary translates captured TestNG expected and actual values and retains multiple recorded differences. Fail-fast tests still report only the work they performed.

## MIN-PERF-D1 evidence and sharing follow-up - 2026-11-17

`FixtureSharingSettings` resolves the sales-only browse override and produces sanitized sharing evidence. It does not control purchase fixtures; `PurchaseTestData` retains its existing precedence. Studio passes `fixture.sales.browse.scope`, while direct legacy general-property fallback remains. Issue replay validates versioned effective sharing on both the parent and child paths before preparation.

`RunSettingsEvidence` captures the final plan after resource/capacity limits and final ordering. `RunPerformanceTimeline` augments the existing `performance.json` with wall/report boundaries; explicit owner-thread request scopes cover preparation/finalization outside TestNG callbacks. Branch dispatch samples are labeled separately from Java fixture attempts. `WorkerStoreDiagnostics` is memory-only and does not alter journal schema or thread-based allocation. Details and evidence limits: [MIN-PERF-D1](../testing/MIN_PERF_D1.md).


Measured sales default (2026-11-18): FixtureSharingSettings resolves measured/case/class; measured is the no-override default and qualifies only the exact seven approved Invoice.SalesListCoverageTest methods. SalesListActions binds TestNG Method and concrete-class context to its SalesTestData instance after normal scenario setup; the wrapper and fixture-key scope resolve that same context. Unqualified classes/methods remain case-scoped. No per-method JVM property mutation or worker allocation change. Local Studio on/off sends measured/case. Sharing evidence version 3 includes qualification metadata; incompatible v2 replay is refused while historical records remain readable. Purchases keep their own unchanged resolver.


## مشاركة محروسة خارج HR — 2026-11-18

`BasicDataFixtures.readOnlyMasters()` يضيف إعادة استخدام محلية للمالك وthread في endpoints السبعة المحددة فقط، مع snapshots للهوية والكود وحقول التجهيز. `ActivityNamedMasterListScenario` يتحقق بعدها في `AfterMethod(alwaysRun=true)`. الجورنال والحذف يظلان لدى `BasicDataFixtures`. لا تُستخدم الواجهة لحالات CRUD.

`PurchaseFilterFixtures` يقتصر على مجموعتي فلترة داخل `PurchaseListFilterValuesTest`، مع supplier مستقل لكل مجموعة، وثلاثة drafts وعضوية دقيقة وثبات القيم قبل وبعد UI. `PurchaseTestData.seededItem()` يستخدم مخزنًا واحدًا داخل هذا النطاق فقط؛ `item()` والمسارات السابقة تظل بمخزنين. حالات الفشل تعيد النطاق وتحافظ على الخطأ الأساسي.

`BranchIsolationListener` يضيف توازي قوائم النشاط عند التفعيل الصريح فقط، ويستخدمه نفس مخطط المستويات وXML. مفاتيح الرجوع والإعدادات وإصدار 4 موثقة في [التقرير](../testing/NON_HR_PERFORMANCE_20261118.md). لا تأهيل حي ضمن هذا التحديث.

## Optional feature-tour handling — 2026-11-18

The existing `BrowserSessionHealth` decorator checks `FeatureTourDismissal` on the owning raw driver before native element click/sendKeys/clear and `Interactive.perform`. The follow-up installs a per-document `MutationObserver` after navigation, refresh, tab/frame switching and native actions so delayed tours close even inside readiness waits or one blocked asynchronous WebDriver command. Only ERP's verified `.introjs-tooltip.plugin-tour-tooltip` is eligible. The watcher fires its Next/Close event handlers, allowing normal application cleanup even offscreen; it neither removes overlays directly nor changes preferences/storage. Idle absence has no timer; a visible stuck tour has a five-second bound. Drivers without JavaScript retain the native fallback. Only an explicitly tour-intercepted, undelivered native click can be retried once, preserving repeated/business errors. Raw-driver operations avoid decorator recursion; terminal-failure protection runs first. Preparation, test and cleanup browsers created by `WebDriverFactory` share this path. See [evidence and limits](../testing/DESKTOP_LAUNCHER.md#optional-erp-feature-tour--2026-11-18).


## General Studio purchase triage — 2026-12-07

BranchSessionSelector uses one bounded native-menu wait, reacquiring replaced controls and opening only a closed menu; branch identity/origin/profile guards remain. BrowserSessionHealth no longer eagerly installs the ERP tour watcher on TargetLocator.window; the next native action still checks it, and callers own report readiness. Pending purchase-save capture/journaling is unchanged. Offline-only repair evidence and unresolved renderer/server causes: [focused report](../testing/PURCHASE_STUDIO_TRIAGE_20261207.md).


## Purchase pending-write and Studio selection follow-up — 2026-12-07

Purchase outcome polling accepts an observer used by scenario-level durable attempt capture. Teardown captures before settlement/window changes; failed capture/settlement retains class fixtures instead of starting dependency deletion. BusinessLevelSuitePolicy reconstructs all selected modes and cost policy, preferring the active profile scope. Purchase tax review also uses the scoped/selected profile. This supersedes the earlier statement that save-capture ordering was unchanged. Existing ownership/recovery and branch policy guards remain. See [focused report](../testing/PURCHASE_STUDIO_TRIAGE_20261207.md).

Retention applies to a current active or unreadable capture after capture/settlement failure. Explicitly inactive/unrelated captures preserve the existing known-fixture recovery/cleanup path even after a UI-only failure; original failure propagation remains. The unchanged lifecycle contracts verify this distinction.

Before starting another purchase case, capture and settle the preceding case before replacing its marker/page or performing fixture recovery/preparation. A failed barrier preserves the previous capture and prevents new fixtures. Latest offline gate1685 passed; see the focused report for evidence and live limits.


## Cost sales/returns GitHub preparation — 2026-12-07

Owner selected `CostCalculationV2/suites/02-sales-returns-testng.xml`, then authorized local preparation only and explicitly reserved commit/push for themselves. GitHub support now admits exactly the first purchases suite and this second suite. Both require Cloud/Cost with the configured Cost URL; their workflow uses named Cost secrets without generic fallback, compiles the isolated Cost Maven profile and retains run-scoped Cost evidence/reporting. Cost Studio uses the same two-suite allowlist. Other Cost suites remain local-only. User-selected business policies continue through the existing request; module scenarios and their conditional applicability are unchanged. No dispatch, live session, recovery, commit or push was performed. Local validation and hashes are recorded in SYNC_STATE.json; Linux/GitHub execution remains unverified. Historical baseline is unchanged.


## Cost GitHub sales/returns failure evidence — 2026-12-07

FixtureCleanup retains the first original cause and subsequent independent causes in the thrown aggregate while preserving dependent records, ownership, journal persistence and deletion order. Safe authentication-environment markers now survive Allure metadata classification without changing status, credentials or retries. Cost-only outward edits retain before/sent/after evidence. See [focused triage](../testing/COST_SALES_RETURNS_GITHUB_TRIAGE_20261207.md); original run47832315656 failed and final cleanup remains unconfirmed. These changes are local repairs, not live qualification.

### Sales verification boundaries (2026-12-13)

SalesSeedInvoices.forList uses the existing owner and primary-store item in the two invoice list classes and selected read-only sales reports. Ordinary seedInvoice retains its control store. SalesPersistenceChecks waits for a fresh matching primary balance and checks the control store in that same response. A settled, coded rejection with no new save can end a positive save wait early. Uncertain responses still wait and retain recovery state. The P-01 permission variant has a distinct TestNG parameter representation to prevent Allure history collisions.
