# Cost V2 handoff — 2026-11-30

Mission expansion stopped at the user's request. Existing source, implementations, evidence, reports and recovery journals are preserved. This handoff is the only file updated for the stop request.

## Completed work
- Read the mission and relevant project architecture, standards, fixtures, runners and reporting code.
- Created the 16-phase plan, requirement traceability, independent calculation oracle and preliminary case/result records.
- Successfully authenticated to the designated test ERP and inspected company/branch/item/report screens.
- Implemented and executed isolated purchase and purchase/sale checks using existing Selenium components.
- Generated four filterable Excel drafts and a provisional Arabic RTL HTML report.
- Investigated cleanup failures through explicit owned-journal recovery. No production application changes, commits, pushes, CI or external report delivery occurred.
- Two read-only Git commands were mistakenly executed before the attachment's prohibition was read. No later Git/GitHub commands were used.

## Created files
All task outputs are under CostCalculationV2:
- COST_V2_TEST_PLAN.md, COST_V2_REQUIREMENTS.md, COST_V2_PROGRESS.md, COST_V2_HANDOFF.md, EXECUTION_NOTES.md.
- COST_V2_TEST_CASES.xlsx, COST_V2_COVERAGE_MATRIX.xlsx, COST_V2_EXECUTION_REPORT.xlsx, COST_V2_BUG_REPORT.xlsx, COST_V2_FINAL_REPORT.html.
- results.json, requirements-source.json, source-checkpoint.json.
- discover.py, build_reports.mjs, build_html.py, cost-v2-smoke-testng.xml.
- java/CostOracle.java, CostOracleTest.java, CostV2PurchaseSmoke.java, CostV2Session.java, BranchLockProbe.java, CostV2FixturePrefixTest.java, CostV2SalesPrefixTest.java.
- build/ contains locally compiled classes. evidence/ contains execution JSON, screenshots, logs, TestNG results and report previews. Workbook inspection files are retained.
- node_modules is a junction to the bundled artifact runtime, not newly installed project dependencies.

## Modified project files
- src/test/java/Purches/PurchaseTestData.java
- src/test/java/Purches/PurchaseFixtureCreation.java
- src/test/java/Invoice/SalesTestData.java
- src/test/java/Invoice/SalesFixtureCreation.java
- src/test/java/Invoice/SalesWorkflow.java
- src/test/java/SuiteSupport/BusinessBranchPreparation.java
- src/test/java/SuiteSupport/BusinessBranchCleanup.java
- src/test/java/SuiteSupport/CleanupRunCatalog.java
- docs/project/SYNC_STATE.json, CHANGELOG.md, DECISION_LOG.md

Purchase/sales changes add explicit COST_V2_TEST- ownership while retaining existing default prefixes. The last three SuiteSupport changes add authenticated, owned Cost V2 branch preparation/cleanup and recognize its exact registry-derived owner name. These latest branch-helper changes compiled but have NOT been contract-tested or live-executed. No branch was created through them. Unrelated user work was preserved; the analysis baseline was not advanced.

## Implemented cases and actual execution
The current results source has54 entries:52 draft scenario families, one detailed E2E case and one partial branch case. This is incomplete designed coverage.

| Case / parameter | Actual result | Evidence under evidence/ |
|---|---|---|
| COST-V2-PUR-CREATE, initial quantity0/cost80; buy10 at10 | Inventory quantity10 and unit cost10 matched. Cleanup incomplete. | purchase-smoke/original-result.json |
| COST-V2-E2E-SMOKE-001, initial cost80 | Buy10 at10 updated inventory cost10. Sell4 persisted unit cost80 instead of10. Expected COGS40, actual320. | e2e-smoke-001/result.json |
| Same E2E ID, initial cost0 | Inventory cost became10; sale cost remained0. Final quantity6 matched. Expected COGS40, actual0. | e2e-zero-initial-cost/result.json |
| Same E2E ID, initial0 and refresh before sale | Sale still persisted cost0. Waiting for final quantity6 timed out; do not claim its final quantity passed. | e2e-refresh-before-sale/result.json |
| COST-V2-BRN-LOCK-READONLY-001 | Code stayed locked after three direct reopen operations and refresh. Partial pass only; native SPA return, Save/Cancel and other locked fields remain unqualified. | branch-lock-probe/result.json |

Three unique live case IDs, five parameterized executions. Recovery operations are separate and are not additional test coverage.
Local TestNG evidence confirms20 passed invocations: oracle6, purchase prefix/ownership/recovery7, sales prefix/ownership/recovery7; zero failures/skips in those focused checks. They do not qualify the latest branch-helper changes.
Preserve all original failed attempts. Overall test outcomes and cleanup outcomes are separate.

## Discovered rules and configuration
- Target UI is the mission-designated test ERP and its normal related API host. Credentials were supplied through process environment, not source/report files.
- Current reference branch is Public, PricesAverage, NetBased, Periodic; direct stock updates are enabled for purchases and sales. No shared policy was changed.
- Actual UI cost choices are PricesAverage / LastPrice. Tax choices are NetBased / ItemBased / PriceIncluded.
- Same-date purchase and sale evidence uses2026-11-30 and the same owned warehouse.
- Current-date sales should use today's item cost according to the mission; actual sale behavior contradicts this.
- The optional introjs feature tour intercepted branch-tab clicks. Native Close/Next controls resolved it.
- No explicit V2 activation flag was found. Version provenance remains the mission-designated target and repeated user direction to continue, not a discovered UI flag.
- Rounding, negative-stock inward recalculation, same-day historical ordering and several tax/cost rules remain unconfirmed.

## Reusable components
WebDriverFactory and its owned-driver cleanup; BranchProfileReader, BranchSettingsPage and BranchSessionSelector; PurchaseModulePage/PurchaseTestData and ownership journals; SalesWorkflow/SalesTestData; VueComponentAccess; existing fixture guards, recovery and dependency-order cleanup; ReportCataloguePage.
The isolated CostV2Session performs native login without the existing credential-reporting hook. The oracle covers exact weighted average/last price replay, issues/current chronological returns, manufacturing components and transfer conservation examples; it deliberately rejects unresolved rounding/negative-inward cases.

## Studio status
No verified Studio integration. Zero of the required22 subdivisions have verified appearance/execution.
The local early-smoke TestNG XML selects one real method once. Java sources currently reside under CostCalculationV2/java and were compiled manually into its build directory; clean Maven/Studio source discovery has not been integrated. Do not describe the smoke XML as complete Studio support.

## Bugs and blockers
- COST-V2-BUG-001 — Owned supplier subaccount retains credit100/balance−100 after purchase/supplier deletion; deletion returns400 because it is used. Financial linkage investigation remains open.
- COST-V2-BUG-002 — Sales keep initial cost80 or0 after inventory cost becomes10 from purchase. Reproduced with both initial costs and observed after reload. COGS/profit impact is critical; cross-report/accounting qualification remains open.
- One owned warehouse still returns500 on deletion. Other transient cleanup failures were resolved through fresh-session recovery.
- Refresh diagnostic encountered script/stock-wait timeouts. A separate recovery preparation race was corrected by waiting for branch policy fields.
- Major requirements, configuration combinations, modules, reports and Studio coverage remain unexecuted. Release recommendation remains NO GO.

## Retained test data
Only task-owned records may be recovered. Never delete unrelated pre-existing QA records or journals.

| Purchase journal under target/purchase-fixtures | Remaining records after latest completed recovery |
|---|---|
| 729cf193-d44 |2 supplier Accounts |
| a43f719e-45d |2 supplier Accounts |
| 5dd35695-ed5 |5 records: supplier account pair, warehouse and warehouse account pair |
| 6966159c-2ef |2 supplier Accounts |

Total11 owned records retained. Normal deletion guards rejected them; no balancing/correction journals were created. Latest recovery evidence is in recovery-a43f719e-45d, recovery-5dd35695-ed5 and recovery-6966159c-2ef-attempt2. Sales cleanup completed in all three E2E attempts.
No mutating run is intentionally left active. Last read-only discovery process status is no longer available through its old session ID; inspect discovery.json before reuse.

## Unfinished work and next actionable task
The comprehensive case design, valid combination denominator, Last Price/indirect/other activity coverage, receiving/manufacturing/stocktaking/transfers/returns/concrete/item/branch depth, cost history, cross-report reconciliation,22 Studio subdivisions and final audit remain unfinished.
Some generated reports, progress metadata and source hashes precede the latest findings/branch-helper changes. They were intentionally NOT rebuilt for this stop request. Use this handoff plus raw evidence as the latest checkpoint.

Next, when work is explicitly resumed: review the unqualified branch-helper changes and run existing focused ownership/branch contracts before any branch creation. Then investigate the retained financial/warehouse links and continue one scoped batch at a time. Preserve the known sale-cost failure and original evidence; never weaken the oracle or assertions.


## Corrected continuation checkpoint — 2026-11-30
The stop state above is historical. User supplied the corrected Focused Cost & Stock V2 mission and explicitly confirmed developer attestation that V2 is active on the designated tenant. Plan now has four stages and ONE independent Cost & Stock V2 Studio suite; the 22-subdivision requirement is superseded. No Git/GitHub commands used in this continuation.

Useful Java implementation moved to canonical src/test/java package paths, not copied/rebuilt. See source-checkpoint.json.correctedScopeSourceMoves. Existing raw evidence and eleven previously retained records are preserved. New failed setup journal 2706a0ae-bd6 was fully recovered in the correct target, with no invoice created; recovery result says Completed and journal is empty. Original failure is preserved as automation/configuration error.

Current prepared additions: Purches.CostV2PurchaseLifecycle (historical purchase quantity/price edits, item replacement, date change and deletion); StoreTest.CostV2InventoryLifecycle (uses existing warehouse scenario base, selected focused method only); SuiteSupport.CostV2SuiteContractTest; canonical suite src/test/resources/suites/features/cost-stock-v2-testng.xml. Prepared implementation is not execution proof. Current detailed continuation state is in COST_V2_PROGRESS.md. No analysis baseline advanced.
