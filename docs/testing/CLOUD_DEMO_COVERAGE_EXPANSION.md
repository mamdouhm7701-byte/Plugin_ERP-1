# Approved coverage expansion — Cloud / Demo

Approved in the current conversation: Cloud / Demo, available permissions, test-owned data creation and guarded cleanup. Completion requires an assessed inventory of every actual screen and its functional coverage. Work remains IN_PROGRESS.

## Source and inventory checkpoint — 2026-11-29

Branch `TestCodeex`, HEAD `20688256bbf40d687caa617e54020da33e13865f`, preserved working-tree changes. Historical baseline `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a` is unchanged. No commit, push or CI.

The generated catalogue contains 1,569 method families: 1,415 ERP and 154 HR, in 150 entries. These are source counts. Fresh ERP evidence contains 233 route definitions, consolidated into 104 screen families; 17 still have no documented class mapping. HR evidence identifies 18 business screen families and the technical host-access route. Source mapping, successful navigation and functional execution are separate evidence levels.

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

Review the 17 ERP mapping gaps, activity-specific screens, additional transaction/permission/boundary cases and unresolved endpoint availability. A read-only ERP observation is now scoping controls to each mounted route component. Maintain the existing Page Objects, fixtures, exclusive scheduling and ownership guards. Five pre-existing maintainability findings remain (two HR ignored catches and three oversized fixture files). Overall ERP completion is not claimed.


## ERP-only additions — 2026-11-29

Transfer acceptance read-only run `3cd59715-943d-4bb7-8161-0ac16e9ff9a4`: four passed, zero failures/skips, complete owned cleanup. Exact code filtering, empty-result clearing, reset restoration and owned preview details were checked with invariant stock balances and saved document fields. Both native transfers were automatically Accepted in the same branch; accept/reject transitions are still open.

Mediator system now has 13 source method families (nine form invocations and six inherited list cases), using verified `MediatorSystems` DTO fields and customer/supplier enum values. Existing BasicData fixtures/capture/recovery and owned browse datasets are reused. Thirty-three fixture contracts and eight catalogue/planning contracts passed; live qualification is pending. The endpoint is explicitly added to the reviewed fixture allowlists; no production source was modified.

Fresh scoped control observation produced 82 element-based snapshots from 103 attempted route observations. Remaining component failures/redirects are unverified. Initial router snapshots did not pin an activity profile, so these are discovery evidence only; verified branch-profile assertions are required before activity-specific conclusions. Application entry still serves `app.61488518.js` on 2026-11-29.
