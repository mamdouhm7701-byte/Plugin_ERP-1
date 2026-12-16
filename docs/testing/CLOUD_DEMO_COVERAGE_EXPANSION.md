# Approved coverage expansion — Cloud / Demo

Approved in the current conversation: Cloud / Demo, available permissions, test-owned data creation and guarded cleanup. Completion requires an assessed inventory of every actual screen and its functional coverage. Work remains IN_PROGRESS.

## Local source preparation — 2026-12-16

Working tree on `codex/verified-migration-20261203` at `9cc0ad07239538086520e1f1885582ecf5f8eb39`. Historical baseline unchanged. No live ERP session, recovery, commit or push.

The generated catalogue is 1,673 method families: 1,519 ERP and 154 preserved HR, in 182 entries. These are source counts, not live passes. Kitchen orders now include board isolation, category/hide/completed-invoice filters, owned close isolation, saved notes, delivery label, owned reopen, completed table filter and completed-invoice code search. Concrete dashboard source cases now cover monthly production, owned driver meters/permits, raw-material month filter, customer project position, customer switch, and driver date exclusion/restoration. Concrete block-system source cases cover the default flag, invoice source switch, exchange customer/mix fields, customer-required save rejection and flag restoration. `/analytical-concrete-reports` still has no Concrete-activity screen evidence and no dummy test. Reservation, delivery, concrete-invoice and under-review parent lists stay unverified. The 104-family inventory keeps its previous live statuses: 76 require functional review, 19 partial, 3 functionally open, 2 CarShowroom blocked endpoints. Source mapping now records current classes for the open dashboards, transfer acceptance, sales/purchase dashboards, users, customers and Concrete block-system screens. See [source map](evidence/screen-source-map-2026-12-16.json).

Prepared but not live-executed: sales/purchase return dashboard cards, users/agents dashboard quantity/value/average/date exclusion, branches dashboard owned item/agent amounts and current-branch filter, Concrete dashboard titles and today’s production after an owned delivery, Concrete block-system flag and exchange-source checks, transfer source/destination filters, transfer accept/reject with owned-branch acceptance enabled and restored, permission denials for customers and the users/branches dashboards, and CarShowroom document columns, catalogue/endpoint review and car-color permission denial. New classes stay exclusive. Sanity remains 57.

A 2026-12-16 read-only CarShowroom review reconfirmed CarColors 200 and CarTypes/TaxTypes 404. Screens for types and taxes still mount, stay off the menu, and remain unqualified. Existing CRUD/list tests stay enabled. See [404 evidence](evidence/car-showroom-cartypes-taxtypes-404-2026-12-16.json), [live screen review](evidence/car-showroom-live-screen-review-2026-12-16.json) and [Arabic manual cases](CAR_SHOWROOM_MANUAL_TEST_CASES_AR.md). Interrupted purchase cleanup `d90fab42` remains unrecovered.

## Continuation outcomes — 2026-11-30

Sixteen scoped live invocations now have successful evidence in this increment: subscription5, unconfigured SnaPos3, POS bulk3 and restaurant bulk3 (two exact/inclusive passes in each original run plus one corrected empty-result replay per channel), and restaurant dashboard2. All new data cleanup is confirmed, including a separate exact Home-store recovery. This is composite per-case qualification; original failed/broken attempts are preserved, not rewritten as a single green historical suite. No completed unrelated scope or HR case was rerun.

- Subscription `f789af4f-7092-4c30-ba69-5094e7ee5095`: identity/dates and three native quota-card flips; five passed, cleaned true. Alternate subscription layout remains unqualified.
- SnaPos `8969b6f5-917d-43e5-8bc5-f71e6428d82d`: three unconfigured readbacks passed, cleaned true; no fetch/save or integration setup.
- Bulk: original exact/inclusive passes `b99bbe00-1b19-47f8-9ae7-ffb8b781c0f1` (POS), `80a34a75-04aa-496a-916a-460b0dbcab06` (restaurant); one-case empty/warning/restoration replays `e109750e-343c-49b3-8af0-ad84ecf88746` and `01bfdc24-b552-4c12-9531-816bf1027bf7` passed, all cleaned. Independent net/VAT/payment assertions remain exact. No bulk posting.
- Restaurant dashboard `8e5e6dff-6897-4f99-9c99-5154798ec5d6`: two passed, cleaned true. Native paid External orders are completed through the owned kitchen lifecycle, with independent persisted flags and no duplicate stock deduction. Exact net575 / external2 / internal0 / delivery0, empty period, restoration and invariant source maps passed. Average/other chart, type, policy and permission variants remain open.
- Home `17f98ffd-b834-4513-bc14-f1caad3c4b4b`: two monetary failures remain as HOME-DASHBOARD-SALES-001. Native invoice persisted345 on2026-11-30, but model/card stayed0 before and after native refresh; actual requests correctly cover2026. User confirmed immediate inclusion on save, with no posting prerequisite, and noted intermittent refresh behavior. Preserve the unchanged345 oracle and both observations. Original cleaned:false reflects a store-delete HTTP500; exact guarded recovery `target/cleanup/17e8a99a-8e4c-4bc3-83ed-c36f8db39a05/summary.json` later confirmed data and branch cleanup.

Local Java21 contracts:14 replay/applicability/planning plus2 kitchen ownership contracts passed. The single-worker replay list now permits final restriction; all identity/activity/sharing guards remain. Kitchen writes require independent FixtureOwnership detail proof, matching list ID/code and the owned native card. Five pre-existing maintainability findings remain. Historical dated sections below retain their original outcomes. General baseline is unchanged; overall expansion remains incomplete.

## Source and inventory checkpoint — 2026-11-30

Branch `TestCodeex`, unchanged handover/current HEAD `4b2848231d1565c38acb55af9689f9e0e3268c4d`, preserved working-tree changes. Historical baseline `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a` is unchanged. No commit, push or CI.

The generated catalogue contains 1,600 method families: 1,446 ERP and 154 preserved HR, in 161 entries. These are source counts. Fresh ERP evidence contains 233 route definitions, consolidated into 104 route families and 101 functional screen candidates. Seven route families lack a documented class mapping: four functional candidates and three alias/redirect/removed routes. HR is excluded from remaining work. Source mapping, successful navigation and functional execution are separate evidence levels.

Canonical technical inventories:

- [ERP inventory](evidence/cloud-demo-screen-inventory-2026-11-27.json)
- [HR inventory](evidence/cloud-demo-hr-screen-inventory-2026-11-27.json)
- [Scoped execution results](evidence/cloud-demo-qualification-2026-11-27.json)

Original DOM control observations include global layout controls. Fresh per-screen functional assessment must scope controls to the mounted route component. Collapsed or lazy menu absence does not establish that a screen is obsolete.

## Qualified increments

All counts below are actual case invocations, with zero failures/skips and confirmed owned cleanup in the final cited replay. They do not qualify every function of their screens.

- Company settings: 17 saved-field readback/discard cases. No global company save. Interrupted original branch cleanup was resolved by complete-pagination proof that the exact owned ID/name were already absent; no repeated DELETE.
- Loyalty settings: eight readback/discard cases, including unconfigured backend state. No redemption/save qualification.
- Branch settings: seven owned-name/policy readback/discard cases.
- Credit-limit report: two cases, including exact-equality controls.
- Stock thresholds: three cases, including minimum equality.
- Purchase list: 18 invocations, including filter restoration, sorting and exports.
- Ordinary stock movement: four total/detail and store-switch cases.
- Sales and purchase dashboards: two cases each, comparing pre-transaction baseline with independently calculated owned invoice net and unaffected cards.
- Customer monthly sales: final six-case replay `a47d6030-ea59-462e-bbdb-b8ba9351c945` passed. Native joint same-day range selection and row-scoped exclusions corrected automation failures.
- Analytical stock movement: final two-case replay `75960f7b-2053-4a4f-9230-1b2763c4b039` passed. Twelve KPI values and store-switch emptiness are asserted as KPI output, not an ordinary report table.

Earlier monthly agent-filter failure classification is WITHDRAWN: the customer text was a selected filter caption above the table, not a report data row. Earlier analytical failures used the wrong output model. Original evidence remains retained; neither is reported as a current application defect.

## CarShowroom qualification

User confirmed that CarTypes and TaxTypes require CarShowroom. Both selectable suites now carry this scope and contain 14 method families each. In the verified CarShowroom branch, native CarTypes request and read-only CarTypes/TaxTypes endpoint requests returned HTTP 404 with and without pagination; CarColors returned HTTP 200 in the same session.

CarTypes run `297cba14-38c3-4e93-aadf-cc868b4b65f1` stopped with one pass, one setup-dependent failure and 12 unexecuted cases; cleanup is blocked by retained journals. The complete TaxTypes suite has not started. Endpoint availability and expanded-menu access require investigation. Do not classify the screens as obsolete or erase recovery journals to force cleanup.

## Scope update and remaining work

User explicitly excluded HR from the remaining task on 2026-11-29. Continue ERP expansion only; preserve completed HR changes and evidence. Final HR home replay `74c25ff6-0da8-448e-bb38-45be30a37ed8` passed both cases with zero failures/skips and confirmed cleanup. Its native menu and branch-loading fixes are retained. Relevant selections were added to existing HR companion levels; local planning contracts passed. No further HR execution is planned for this task.

Review the remaining ERP mapping gaps, activity-specific screens, additional transaction/permission/boundary cases and unresolved endpoint availability. Read-only observations scope controls to each mounted route component. Maintain the existing Page Objects, fixtures, exclusive scheduling and ownership guards. Five pre-existing maintainability findings remain (two HR ignored catches and three oversized fixture files). Overall ERP completion is not claimed.


## ERP-only additions — 2026-11-29

Transfer acceptance read-only run `3cd59715-943d-4bb7-8161-0ac16e9ff9a4`: four passed, zero failures/skips, complete owned cleanup. Exact code filtering, empty-result clearing, reset restoration and owned preview details were checked with invariant stock balances and saved document fields. Both native transfers were automatically Accepted in the same branch; accept/reject transitions are still open.

Mediator system now has 13 source method families (nine form invocations and six inherited list cases), using verified `MediatorSystems` DTO fields and customer/supplier enum values. Existing BasicData fixtures/capture/recovery and owned browse datasets are reused. Thirty-three fixture contracts and eight catalogue/planning contracts passed; live qualification is pending. The endpoint is explicitly added to the reviewed fixture allowlists; no production source was modified.

Fresh scoped control observation produced 82 element-based snapshots from 103 attempted route observations. Remaining component failures/redirects are unverified. Initial router snapshots did not pin an activity profile, so these are discovery evidence only; verified branch-profile assertions are required before activity-specific conclusions. Application entry still serves `app.61488518.js` on 2026-11-29.

## Requalification checkpoint — 2026-11-29

On continuation, HEAD was externally advanced to `ccd15b934c8e685e87550104b6b0fe91ef6586ad` from `20688256bbf40d687caa617e54020da33e13865f`. No commit was created by this task. The historical analysis baseline remains unchanged.

- Mediator final replay `6f87d270-7734-4536-9b9f-b0a12eaaeba1`: 15 passed, no failures/skips, cleanup complete. Sorting now evaluates the complete owned-code projection while retaining duplicate/missing/order failures. One malformed record from the earlier run remains retained: exact owned repair/delete return HTTP500; the post-delete read still finds it. This is separate from successful final-run cleanup.
- Closing preview `931cb845-2d3b-40e0-89c2-54df57c72fee`: three passed, no failures/skips, cleanup complete. Known income reversal, fiscal-year end and discarded draft edit were verified; no closing voucher was saved.
- Analytical customer `9c7dc415-e9ca-4229-afd0-eb7b3c6498fa` and account `ff078ac3-01c0-4bd8-a9a6-693a50d95e8e`: two passed each, no failures/skips, cleanup complete. Ten/twelve independent KPI values, actual request filters, all-page identity exclusion and selection replacement are checked. Prior page-one-only assumptions and Arabic footer separator parsing were automation failures, now corrected. The interrupted earlier customer cleanup was recovered separately with confirmed data/branch deletion; the interrupted run is not rewritten as successful.
- ZATCA draft `4e2f8169-78e4-489c-bbe6-4ca4522a78f1`: five passed, no failures/skips, cleanup complete. Four method families include two document-kind invocations. No authority send occurred. The initial attempt stopped before tests during setup and cleaned; it is not an application failure.

Inventory now incorporates 16 profile-verified `/new` forms whose parent routes render an empty router view, plus scoped observations/retries: 100 element-scoped observations. `/point-of-sale-v2` is a source-confirmed redirect alias; `/analytical-reports` is a redirect container requiring review; `/logs` is historically user-confirmed removed. Discovery snapshots with an unpinned activity remain discovery evidence, not activity qualification.
