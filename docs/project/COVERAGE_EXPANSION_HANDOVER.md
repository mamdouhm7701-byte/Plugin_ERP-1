> Shared reporting update (2026-12-05): current Cost/shared-report continuation is in [Cost handover](../../CostCalculationV2/COST_V2_HANDOFF.md), opening section. Arabic numbered descriptions, direct failure reasons, failed-request evidence and source/review classifications apply through shared reporting.78/78 latest offline report contracts passed; existing busy Studio was preserved and must be reopened after its work finishes to load the newest classification classes. This update does not qualify live coverage or authorize merging/running the full suite.

# ERP Coverage Expansion Handover

Updated: 2026-11-30, Africa/Cairo. Start here in the next chat.

## Current continuation checkpoint — 2026-11-30 (final)

This checkpoint supersedes pending statuses/next steps in the earlier snapshot below. No active live batch or browser remains. Do not repeat completed work. Handover/current branch and HEAD are unchanged: `TestCodeex` / `4b2848231d1565c38acb55af9689f9e0e3268c4d`. Broad baseline stays `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a`; repository-wide review is not complete. HR excluded; no commit, push, CI or application-source edit.

### Qualified in this increment — 16 live invocations, scoped only

- Subscription `f789af4f-7092-4c30-ba69-5094e7ee5095`: five passed, zero failures/skips, cleaned true. Legacy identity/dates and three quota flips only; alternate layout remains open.
- SnaPos `8969b6f5-917d-43e5-8bc5-f71e6428d82d`: three passed, zero failures/skips, cleaned true. Unconfigured readback only; no fetch/save/provisioning or secrets readback.
- POS `b99bbe00-1b19-47f8-9ae7-ffb8b781c0f1` and restaurant `80a34a75-04aa-496a-916a-460b0dbcab06`: two exact/inclusive cases passed in each, one empty-result NPE in each, both cleaned true. Keep those original outcomes.
- Only the failed empty cases were replayed: POS `e109750e-343c-49b3-8af0-ad84ecf88746` and restaurant `01bfdc24-b552-4c12-9531-816bf1027bf7`, one passed each, zero failures/skips, cleaned true. All six scoped bulk families now have successful evidence across these runs; no full historical run is rewritten as green. Exact independent net/VAT/payment checks, zero/warning acknowledgement, range restoration and source-document invariants are retained. No bulk posting.
- Restaurant dashboard `8e5e6dff-6897-4f99-9c99-5154798ec5d6`: two passed, zero failures/skips, cleaned true. Independent net575 / external2 / internal0 / delivery0, native empty-period clearing/restoration and invariant source maps. The two paid External orders were completed through their owned kitchen lifecycle, with independent persisted flag reads and unchanged stock through completion. Average sales, other charts/types, timing/policy/permission variants remain open.

### Home discrepancy — preserve the failure, no further blind replay

User confirmed on 2026-11-30 that Home sales includes a credit invoice immediately on save, with no posting prerequisite (BR-DASH-001), and noted a known intermittent refresh workaround. Run `17f98ffd-b834-4513-bc14-f1caad3c4b4b` persisted net345 on2026-11-30, isPosted:false, but native Home model/card remained0. Actual MainDashboard/data requests and selected period were2026-01-01..2026-12-31. A native full-document refresh fetched that valid period and still displayed0. Both monetary selections remain broken on the unchanged345 oracle. Issue: HOME-DASHBOARD-SALES-001, documented in KNOWN_BUSINESS_ISSUES and canonical qualification JSON. Do not post the invoice just to make the card agree or suppress the original failure after a diagnostic refresh.

The same run's cleanup hit HTTP500 deleting one owned store, retained three records and the branch, and recorded cleaned:false. Exact guarded recovery `target/cleanup/17e8a99a-8e4c-4bc3-83ed-c36f8db39a05/summary.json` subsequently confirmed dataCleaned:true, branchDeleted:true, zero remaining errors. Original run status and journals remain preserved. Earlier Home locator failure `987032ba-27c4-4d5e-a1c1-406d2a8f5f49` and pre-diagnostic monetary run `de340b82-7fbc-4313-bf39-4f1950971b81` both cleaned true; leading translation spaces were corrected separately from this financial discrepancy.

### Source/verification changes

- Catalogue: ERP1446 + preserved HR154 =1600 method families,161 entries; source counts only. Inventory:104 families /101 functional candidates /100 element-scoped observations. Seven unmapped routes include four functional candidates: branches dashboard, users/agents dashboard, concrete dashboard and analytical concrete reports. Mapping never means complete functional coverage.
- Shared bulk oracle uses independently calculated net for salesTotal (retained345 sales /45 VAT /345 payment); empty totals are explicit zeros. Native null payments and no-invoices warning are handled, old rows must disappear, restoration must recalculate. `CounterDocumentLines.quantity` reuses existing bounded native text entry; initial source-preparation interception `a48a444b-3032-4732-9618-4dc82379d502` (three broken, cleaned true) remains retained.
- `RestaurantBulkInvoicePreviewContentTest` inherits shared cases. New `RestaurantDashboardPage`, `KitchenOrderCompletionPage`, `RestaurantDashboardContentTest`, `HomeDashboardPage` and `Invoice.HomeDashboardContentTest` reuse existing fixtures/components and reverse cleanup. Kitchen writes require fresh `FixtureOwnership` detail proof before every action, matching list ID/code and exactly one owned native card. Summary DTO omissions do not bypass independent ownership. No close-all operation exists.
- Restaurant source proof: External/Delivery `getDirectCloseState` follows preventKitchenOrders; payment may legitimately leave an order open. Preserve the existing pay/save helper behavior. `73598418-4682-4344-99a2-8f7d2a484fbe` (type DTO assumption), `27dd0f98-51e0-4f0f-9208-49481b79c21a` (completion precondition) and `20d58fe5-8e62-4dea-a567-2431ff474094` (guarded kitchen projection stop) were failed/broken preparation attempts, all cleaned. No financial dashboard assertion was weakened. Newly fetched source evidence: `target/demo-screen-coverage-20261127/application-source-20261130/2748.5282fbeb.js` and `3081.363731da.js`.
- Replay preflight `64d55f38-5ba2-49b5-8fce-43fe196e18cb`: zero tests/browser/branch/data; original cleaned:false retained. Fixed only immutable single-worker list construction in `FailedRunMatrixListener`, preserving identity/activity/sharing checks. Fourteen Java21 replay/applicability/planning contracts passed; two additional kitchen ownership contracts passed (16 local total). Logs: `target/replay-fix-20261130-contracts.log`, `target/kitchen-owned-readback-20261130-contracts.log`. Five pre-existing maintainability findings only; final log `target/demo-continuation-final-maintainability-20261130.log`.
- Latest valid compiled build: `target/kitchen-owned-readback-20261130-build`; latest qualified frozen build: `target/demo-restaurant-dashboard-owned-replay-live-20261130`. Old suite-catalog-build/earlier frozen helpers predate final fixes. Build fresh/match catalogue before new classes or scopes; never regenerate while an older batch still has later scopes. Last progress `target/demo-restaurant-dashboard-owned-replay-20261130/progress.json` is FINISHED/cleaned true. A later narrative-only source step explains kitchen preparation; no financial expectation changed.

### Next work — ERP only

1. Continue branches dashboard, then users/agents dashboard, then Concrete activity dashboard using owned native controls and independent values. Dated source assessments/endpoints and specific missing checks are in canonical qualification JSON. Inspect only relevant source/evidence; no onboarding/full rescan.
2. Analytical concrete reports still has no report tiles/category in retained source; native Concrete activity qualification remains open. Preserve the gap; do not add a placeholder passing test. Keep alias/redirect/removed-route classifications and deferred agent-commission scope.
3. Track HOME-DASHBOARD-SALES-001 against the confirmed immediate-save rule. No application code is available/authorized here. Do not rerun the same failure without a change or a specific new diagnostic reason; refresh was already observed.
4. Other mapped-screen depth, permission/policy/boundary gaps and retained Car endpoint/mediator recovery remain. Preserve all old journals/branches below. Overall expansion is IN_PROGRESS, not complete.

## Objective and authorization

Continue the approved expansion until every actual ERP screen has assessed functional coverage and an evidence-backed inventory. Reuse existing Page Objects, scenario bases, fixtures, calculation oracles and guarded cleanup. Mapping a route to a test class does not establish full coverage.

- Authorized environment: Cloud / Demo, available permissions, owned test data and guarded cleanup. One live run at a time; worker 1, resource protection on, headless, mail/video off.
- **HR is excluded from all remaining expansion, review and live runs.** Preserve completed HR changes.
- No commit, push, merge, CI, production-code changes or external messages are authorized by this handover.
- Egyptian Arabic chat; professional Arabic case narratives; English technical documentation/code.
- User confirmed: **Bulk invoices aggregate POS and restaurant invoices only, not ordinary sales invoices.** CarTypes/TaxTypes require CarShowroom.

## Token and repetition discipline — mandatory continuation instructions

1. Do not restart onboarding, repeat the full conversation, rescan the repository or reread all historical reports. Read this file once, then the required project overview/sync sections and only source/evidence needed for the immediate change.
2. Use targeted `rg` and bounded reads. Inspect filenames/schema before reading large JSON. Never print full Allure results, parameters, runtime properties, journals, minified bundles or classpaths. Project only safe needed fields.
3. Do not repeat completed tests or probes without a new change, unresolved failure or explicit reason. Reuse the run IDs and evidence below. A static source count is not a pass count.
4. Keep chat updates short: finding, next step, blocker if any. Do not repeat the plan or ask for authorization already granted. Ask only for genuinely missing business/environment scope.
5. Update the canonical qualification/inventory and this handover incrementally. Keep historical evidence and avoid creating duplicate reports. Use narrow diffs; preserve unrelated work.
6. Do not spawn agents unless the user or applicable instructions explicitly requests delegation. Do not create an ongoing goal unless explicitly requested.

## Previous repository snapshot and standing execution rules

Workspace: `C:/Users/pcx/Desktop/Plugin_ERP`; PowerShell with `login:false`.
Java: `C:/Users/pcx/.jdks/jdk-21.0.12.1+1`.

Branch `TestCodeex`. Verified HEAD at handover: `4b2848231d1565c38acb55af9689f9e0e3268c4d`; working tree clean before creating this file. External commits advanced HEAD from `20688256...` through `ccd15b93...`; this agent did not commit. Review relevant new committed changes, not an assumed dirty tree. Historical analysis baseline remains `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a`; do not advance while broad review is incomplete.

Read applicable AGENTS.md and relevant `AUTOMATION_ARCHITECTURE.md`, `AUTOMATION_STANDARDS.md`, `ARCHITECTURE.md`. Preserve journals and ownership/origin/profile guards. Never Maven clean or force broad cleanup. No browser/CUA activity is open.

Use immutable compiled directories for live runs. `scripts/Update-Test-Suites.ps1` rebuilds `target/suite-catalog-build`; copying it before a run freezes the build. **Regenerating a catalogue with new classes while an older frozen build is still launching later scopes can cause setup IllegalStateException.** Finish the active batch or keep catalogue/build compatibility. Do not weaken the guard or label setup failure as an application bug.

Previous handover source generation: `target/demo-snapos-catalog-20261129.log`: ERP 1439 method families + preserved HR 154 = 1593, 158 catalogue entries. Regression 1439, CI 1238, Smoke 11, Sanity 57, E2E 41. Source counts only. Five pre-existing maintainability findings: two HR ignored catches and three oversized fixture files; no new findings in the previous check.

## Previous handover next steps — superseded by the current checkpoint

1. Fix/review the **bulk preview assertion contract** using retained run evidence, without creating new invoices first. The correct POS run returned count 1 / sales 345 and count 2 / sales 575; tests expected pre-tax 300/500. Likely the summary is net-inclusive; verify the intended meaning and actual response/tax/payment fields before changing the oracle. Preserve exact financial checks. Also fix `expected("0")`: `PolicyInvoiceLine` requires strictly positive quantity, so the empty-result case currently constructs an invalid oracle. Use explicit zero totals for the empty case. No application defect has been established by these failures.
2. Replay the corrected POS cases; then add restaurant coverage using existing RestaurantInvoicePage lifecycle and an owned Restaurant branch. User scope includes both channels. Do not POST BulkTransactions/press posting as part of read-only preview cases.
3. Run subscription readback with a fresh build matching the current catalogue. Its previous run executed zero cases, setup stopped and cleanup succeeded. Then run prepared SnaPos readback cases (not yet live executed).
4. Continue remaining home/activity dashboards and depth review. Update canonical docs to actual latest status; they currently lag behind this file.

## Previous handover live runs — historical outcomes

Progress: `target/demo-pos-bulk-subscription-batch-20261129/progress.json`.

- POS bulk: `94723c1b-a309-4337-bd50-1931c2497a1f`: 0 passed, 3 broken, 0 skipped; **cleaned true**. Messages: exact code count=1/sales=345; inclusive and restoration first stage count=2/sales=575. These expose an expected-value contract mismatch, not yet an application bug. See `allure-results/*-result.json` status/message and screenshots/attachments only; never dump parameters.
- Subscription: `637a0ae1-c5ca-4bdd-903c-07e59847c6e4`: setup IllegalStateException, **zero tests executed, cleaned true**. Catalogue was regenerated with SnaPos while this older frozen batch ran; investigate compatibility first.
- Earlier ordinary-sales bulk attempt `5b450556-9255-402e-a6de-8d6b53a7e75e`: 3 failed expected-value checks, cleanup true. **Invalid source-type assumption** corrected by user's POS/restaurant-only confirmation. Not an application defect. Ordinary invoices were 345/230 net under NetBased, not the assumed untaxed 300/200.
- No known active authorized live batch remains. Check workspace lock/process status before any next run.

Frozen builds/helpers are ignored evidence, not canonical source:
`target/demo-pos-bulk-subscription-live-20261129`, corresponding `...-classpath-20261129.txt`, launcher `DemoPosBulkSubscriptionBatch.java`, parent formerly PID 24032. Last SnaPos compile is newer than that frozen build. Do not reuse it against the newer catalogue unchanged.

## Earlier prepared source — historical readiness notes

- `src/main/java/Plugin_ERP/System_Modules/Login/Coverage/BulkInvoicePreviewPage.java`: native dates/codes, translated **bulk** button distinct from **post**, GET response timing, readonly summary, payment rows. No posting method.
- `src/test/java/SpecialSalesTest/BulkInvoicePreviewContentTest.java`: existing SpecialSalesScenario, two native POS cash invoices quantities 3/2 at 100, independent BranchInvoiceCalculator, exact/inclusive/empty+restore. Needs corrections above. Former Invoice-package class was removed; no duplicate class should be reintroduced.
- `SubscriptionDataPage.java` in the same Coverage package and `CoverageTest.SubscriptionDataReadbackTest`: identity/dates; three quota-card provider invocations. Source-verified **legacy** subscription screen, native flip of Branches/Stores/Users, plan/used/remaining and restore chart. Compiled; live qualification pending. Avoid pretending this covers the alternate new subscription layout.
- `SnaPosConfigurationPage.java` / `CoverageTest.SnaPosConfigurationReadbackTest`: loaded mapping and button enablement/empty rows/reopen. Compiled/catalogued; never live qualified. Exposes no sync/save operation and projects only id/name/mapping fields, never integration secrets.
- Root Regression, generated module suites/catalogue, supplement descriptions, `scripts/organize_test_suites.py`, `scripts/build_current_screen_inventory.py` include additions. New classes use existing components; no framework introduced.

## Verified successful increments — do not rerun without reason

All following final scopes have zero failures/skips and confirmed owned cleanup, but cover only the stated functions:

- Transfer acceptance `3cd59715-943d-4bb7-8161-0ac16e9ff9a4`: 4 cases, code search/empty/reset/preview. Same-branch transfers auto-Accepted; accept/reject transitions remain unqualified.
- Mediator `6f87d270-7734-4536-9b9f-b0a12eaaeba1`: 15 invocations (13 families), native forms/list/search/sorting. Owned sort projection preserves missing/duplicate/wrong-order failures.
- Closing preview `931cb845-2d3b-40e0-89c2-54df57c72fee`: 3, IncomeList reversal of known journal, fiscal year end, unsaved discard. No closing save/post.
- Analytical customer `9c7dc415-e9ca-4229-afd0-eb7b3c6498fa`: 2, ten independent KPIs, selected customer/branch request, all-page identities, switch, source receipts unchanged.
- Analytical account `ff078ac3-01c0-4bd8-a9a6-693a50d95e8e`: 2, twelve KPIs, selected account/branch request, all-page identities/switch, source journals unchanged.
- ZATCA draft `4e2f8169-78e4-489c-bbe6-4ca4522a78f1`: 5 invocations/4 families, defaults/date/code/flags/discard. **No authority send**.
- Support draft `cc15a9cb-1af7-404c-adcb-f643cc7fdbe9`: 4, fields/types/cancel/new. **No ticket sent or attachments uploaded**. Actual messaging needs explicit permission.
- Earlier successful scopes: company 17, loyalty 8, branch settings 7, credit limit 2, thresholds 3, stock movement 4, purchase list 18, sales/purchase dashboard 2 each. Detailed run IDs remain in canonical qualification JSON.
- Monthly customer sales `a47d6030-ea59-462e-bbdb-b8ba9351c945`: 6. Analytical stock `75960f7b-2053-4a4f-9230-1b2763c4b039`: 2, twelve KPI metrics.

Corrected automation failures, not application bugs: monthly selected-customer caption above table mistaken for a row; analytical report identity only searched on page one; report footer Arabic `من` separator unsupported. Row/all-page assertions and footer parser now qualified. Footer contracts 4 passed; ReportRequestInspection safe JS contracts 7 passed. Never weaken financial assertions to conceal a real failure.

## Previous inventory snapshot and retained evidence

Canonical files:
- `docs/testing/evidence/cloud-demo-screen-inventory-2026-11-27.json`
- `docs/testing/evidence/cloud-demo-qualification-2026-11-27.json`
- `docs/testing/CLOUD_DEMO_COVERAGE_EXPANSION.md`
- `docs/project/SYNC_STATE.json`, PROJECT_OVERVIEW, CHANGELOG, DECISION_LOG.

**Previous warning, now reconciled by the current checkpoint:** these docs then had stale counts/statuses (1433 or older, bulk running, missing subscription/SnaPos results). Use current canonical qualification and the checkpoint above. Do not run ignored `target/update_expansion_checkpoint.py` again: it writes older counts/statuses and would regress documentation.

233 router definitions consolidate into 104 route families / 101 functional candidates. Sixteen empty RouterView parents have real `/new` forms; do not call empty parent an app bug. About 100 element-scoped observations, not 100 functional passes. `/point-of-sale-v2` is a redirect alias, `/analytical-reports` redirects to an unregistered named route requiring review, `/logs` historically user-confirmed removed.

Latest verified read-only probe: `target/demo-screen-coverage-20261127/remaining-rendered-screens.json` and `remaining-live-inventory.json`, eight routes observed under a verified Public profile. Existing builder consumes these; per-screen observed activity now preferred. Rebuild inventory after qualification updates; don't rescan UI just to repeat these observations.

- Home `/`, branches-dashboard, usersAndAgents-dashboard: rendered, financial/chart depth still open.
- restaurant-dashboard / concrete-dashboard: source downloaded; activity-qualified functional coverage still open.
- subscription-data: actual legacy identity/date/quota cards observed; prepared above.
- snaPos-payment-methods: no configured integrations/mappings in observed Demo; fetch/save disabled. Read-only cases prepared. Sync/save need suitable owned integration setup; do not invent credentials or change global config.
- analytical-concrete-reports: native route renders title with no report tiles; source factory lacks concrete report category. Preserve as a gap, no placeholder passing test.
- Mapping counts will change after latest source inventory regeneration. Unmapped is not synonymous with untested, and mapped is not complete.

Downloaded application chunks: `target/demo-screen-coverage-20261127/application-source/`.
Entry `app.61488518.js`; bulk `2836.1249719c.js`, subscription `1336.4ae4dd21.js`, SnaPos `4303.d26ba0b0.js`, restaurant dashboard `552.8714532a.js`, branches `9113.aa6dd53e.js`, users/agents `1296.b1862d4b.js`, concrete `6927.76764461.js`. Read targeted slices with explicit UTF-8; never dump entire minified bundles. These are dated application evidence, not editable production source.

## Retained recovery and application dependencies

- CarTypes/TaxTypes: user-confirmed CarShowroom. Verified native/direct endpoints 404, CarColors200 in same profile. Correct-activity run `297cba14-38c3-4e93-aadf-cc868b4b65f1`: 1 pass, 1 setup-dependent failure, 12 not executed, cleanup blocked. Full TaxTypes suite never started. Keep journals/branches, investigate service availability; do not classify obsolete.
- Mediator malformed old record: `target/basic-data-fixtures/1e6798f2-098.json`, exact owned profile `business-a7350a8edd5eb219`. List-readable but detail/update/delete return HTTP500 Data is Null. Post-refused-delete read confirms still present. Evidence `mediator-*-readback.json`, `mediator-exact-owned-repair-with-branch.json`, `mediator-exact-owned-cleanup.json` in probe directory. Missing agreement suspected, native untouched optional field not reproduced. **Do not repeat force cleanup, delete journal or relax ownership/read guards.** Final valid-fixture run cleaned separately.
- Interrupted analytical customer `dc330612-14d2-48a3-991d-8feac6c49c7d` cleanup recovered by `target/cleanup/2ed4bffc-2bb8-4e78-82a4-0f52fedecc87/summary.json`, dataCleaned/branchDeleted true. Keep original interrupted outcome.
- Company earlier cleanup resolved by exact complete-list absence proof; no repeated DELETE.

## Verification and continuation checklist

Use meaningful focused local contracts after actual shared changes. Full Java21 compilation passed for all current additions in latest catalogue log. Do not repeat broad tests for documentation-only work. Format only touched Java with existing Google Java Format AOSP. Maximum 400 lines per Java file.

Before live execution: inspect existing batch progress and workspace lock; freeze matching current build/catalogue; disable mail/video. After execution: read safe result projections, distinguish setup/automation/application failures, confirm cleanup, update evidence. Preserve pending recovery. Never claim overall coverage complete until every actual screen/function is assessed and the final inventory states remaining exclusions/blocks honestly.
