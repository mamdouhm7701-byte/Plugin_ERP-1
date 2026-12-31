# Decisions, risks and open questions

### 2026-12-31 — Sprint 30 cards on Cloud

Owner decision: include every Sprint 30 card in the Cloud selections because the sprint is approved for release. This supersedes the earlier choice to keep 8503 and 8653 on Test and outside regression. The approval covers test selection only. A live Cloud run still needs its own request, and results stay unverified there until then. 8653 stays limited to Public.

### 2026-12-31 — Regression de-duplication and business matrix suite removal

Owner decision: the 15 inherited `SM_` store cases now run only on the movement screen classes. They moved from `StoreScenarioTest` to `StoreMovementScreenTest`, so the report-content, code-filter and end-to-end classes no longer repeat them (75 cases; ERP catalog 1599 → 1524). Removed `regression-business-matrix-testng.xml`, its IntelliJ entry, Studio description and guide. The shared matrix engine stays because other runners use it. Offline checks only; no live ERP run.

### 2026-12-30 — Closed period (Azure 8653)

Visit 4 showed that the UI can dispatch an attempted save before reporting validation. The revised check requires fresh period-specific feedback and zero successful writes. If a request is submitted it must be a single completed rejection. Permission denials, other errors, duplicate requests and unresolved saves cannot pass. Live qualification is pending.

The owner confirmed that administrators may save during closure. Test ordinary users without `skipClosedPeriod` against both inclusive bounds and the interior. Require the actual period rejection and no captured create, then verify successful saves on either side and for the administrator inside. Verify role and effective permission independently of the save outcome. The Test web client's date guard includes both calendar days. One representative create flow per listed module is in scope. No accounting-year close, posting, edits, deletions or changes to existing users.

Use the standard isolated Test branch with retention selected. Vary the three-day interval around the native document date so a different fiscal year or backdating rule cannot supply the rejection. Send ISO calendar days to branch settings. Read back the saved period and wait for the session's branch options before checking each draft. Restore original options through the owned-branch journal, retaining the branch and fixtures. Keep this Test-only review separate from general regression.

### 2026-12-30 — Concrete reservations (Azure 8630)

The user initially paused live execution after conversion, then authorized running only the four added cases on Test if the workspace was free. The initial check found the workspace busy. The user requested a new check and the free lock permitted visit-05. Preserve the existing manual IDs. Keep one exclusive selection for all 11 methods and a focused XML for 08 through 11. For CR-8630-10 the captured Test client supports selecting ranges and shortcuts but exposes no independent clear action. Reopen the report for a delivery-only request. Preserve the manual requirement to check in-place clearing separately. Do not change branch settings to force date entry.

Use the [story description](https://dev.azure.com/maelmahdy86/PluginPlatform/_workitems/edit/8630) and its numbered acceptance criteria 1, 2, 3 and 5. The separate acceptance field was empty. The title mentions a statistic without a calculation or placement. The description does not specify an override for cement already assigned to an item, a rejection for undated delivery links, or new accounting or permission rules. Keep these open. The Test client defaults a missing delivery date on save. Exercise a deliberately different planned date and check the persisted reservation before linking its permit. The first two runs evaluated the original replacement requirement. The owner then confirmed that delivery and expiry should coexist. The updated description adds delivery, while its embedded criterion 2 still says to replace expiry. Use the owner clarification for CR-8630-01. Select different dates on the booking form, verify expiry remains unchanged after selecting delivery and compare both fields with the saved booking. Preserve the original two run results under their original scope.

### 2026-12-30 — Warehouse vehicle destinations (Azure 8637)

The five acceptance criteria apply across ERP activities. Use a shared inventory selection, independent of the concrete-only maintenance checks and the showroom chassis workflow. Task 8666 supersedes the former hidden destination expectation in ERP-1467. Block exchange orders show the destination type with customers selected by default. The account requirement on a continuous-inventory branch and the open invoice scope of 8685 remain questions. No customer-only rule was extended to all orders. The owner requested Test Public, Concrete and a separate Concrete branch with block mode, retaining all three datasets. Use the normal owned settings restoration for the block flag.

### 2026-12-30 — Concrete car maintenance (Azure 8633)

The owner requested manual and automated coverage with execution from this workstation on Test / TestURL, retaining new branches and fixtures. Scope is the six car cases. Use the native branch owner and retain mode for this request only. Keep the existing cleanup defaults. Test AC8 with a non-admin, branch-bound user holding exactly viewCars and editCars. The actual readback must match the selected car, schedule and completion state after saving and reopening. Treat incomplete input and editing checks as additional regressions. No Azure edits, deployment or production changes.

2026-12-30 — For E2E 52806645532 use the transfer picker for freshly purchased items after the name cache omitted five owned items. Verify stock, IDs and ledgers as before. Only reopen a blank POS or restaurant draft once when both defaults are missing, the capture is untouched and the owned branch still has the expected defaults. Four rejected requests had missing line stores and HTTP 500 responses. No rejected transaction is retried. Keep the HR origin check strict. The final GitHub origin matched the trusted local Test setting, but the corresponding environment secret is absent.

2026-12-30 — The dedicated Test restaurant check confirmed both non-table order types reached the board as capitalized strings. Investigate rendering before changing the order creation contract. Search visibility failed before a filter could be submitted, so provider behavior remains unverified.

2026-12-30 — An empty restaurant draft can lose both initial defaults even after selecting the owned table. Only restart preparation before adding items, with the matching capture, current branch and independently verified defaults. Never reset a populated, held or attempted invoice. Keep both UI failures visible pending the application changes.

2026-12-30 — The nine captured kitchen drafts in run 52746434117 invalidate the assumption that a new line must expose a store before hold. Require the owned header store, table and item, reject any conflicting explicit line store and verify the store on the submitted line. Never replay a rejected hold.

2026-12-30 — Keep visible order type and usable completed-invoice search as user-facing checks. A projected type alone cannot prove a visible label. Do not reveal hidden controls through automation or enable exports for search. Preserve the retained orders from run 52738355434 and avoid repeating successful live cases. Current application source is needed for the authorized frontend fixes.

2026-12-30 — The owner confirmed that the kitchen note below an item is the order line's note. Use the invoice marker for ownership and recovery only. Its absence from the card does not establish a product defect.

2026-12-30 — Kitchen payment and kitchen completion are separate operations. Require an open owned order, verify payment for non-table orders and preserve the existing stock, identity and completion checks. The historical retained branch and its journals are outside this fix.

2026-12-29 — Validate each member of a combined XML selection before honoring explicit retention. Preserve default cleanup, the catalog checks and the existing owned-branch lifecycle. Authorization covers this fix on main and automatic checks only. No live replay or recovery.

2026-12-28 — The user authorized ordinary ERP Test only, creating dedicated branches and leaving them in place. Cloud is excluded. Existing branches are read-only. Each review uses the original managed launch, one worker, retained fixtures and no delivery. Temporary policy changes on a run-owned branch use the existing options owner and restore the prior value. This authorization does not extend to general recovery, deleting retained data, external reporting or CI.

The policy review suites are opt-in because their Test-only origin, ownership and retention checks are incompatible with generic regression selection. Separate the 576 valid launcher combinations, observed policy settings, report selection, preview rows and manual reconciliation. A successful selection does not establish report amounts or accounting correctness.

2026-12-28 HR startup may request one fresh handoff after a delivered link click even if no new tab survives. Require the original ERP window, a trusted return path and an authenticated ERP session. Stop on ambiguous windows, a terminal browser failure or a failed second attempt. A timeout alone does not establish a cache fault or prove subscription status.

2026-12-27 Cost V2 keeps serial execution and the existing GitHub suite allowlist. Explicit retention skips technical deletion on both owned branches without skipping context restoration or business assertions.

2026-12-27 Keep cleanup enabled by default. Explicit retention preserves owned records and branch journals. Only the summary for a newly created branch filters older files. Recovery and deletion guards still inspect all journals.

2026-12-27 Use the same local cleanup choice across levels, modules, activities and HR. Keep existing concurrency limits, sharing boundaries, independent HR setup, ownership checks and remote cleanup. No live Regression run was requested or started.

2026-12-26 HR run-branch selection uses native WebElement.click on the unique visible, enabled menu match. Chrome 159 failed during pointer movement in run 84d8a059-8752-4c10-ad14-6fff968de580. Keep origin checks and exact active branch verification before fixture access.

2026-12-25 When Smoke cleanup is off, treat leftover worker-store fixture journals as intentional retention, release the class borrower, and give the next class a new store scope. Do not reuse a store that still holds retained documents, do not delete those leftovers, and do not change cleanup-on sharing. The earlier live cleanup-off Smoke remains unre-run.

2026-12-25 Keep Smoke cleanup on by default and allow a local Studio opt-out that retains only that run's owned fixtures and branch. Do not disable business deletion, teardown capture, browser close, HR cleanup, or cleanup for Sanity, E2E, Regression or GitHub. Do not treat intentional retention as cleanup failure or as interrupted `CLEANUP_DEFERRED`. Do not auto-delete retained data from a later run or reset a tenant. Inventory stocktaking currently closes each owned draft after the method because a store may have only one open stocktaking; Smoke currently selects one stocktaking method, so later Sanity/E2E extension needs a separate isolation decision. No live run in this update.

2026-12-25 Restore reserved Public catalogue rows that existing automation already covers, add IDs only for the two unreserved sales-dashboard methods, and map existing automation onto the named manual-only rows. Do not full-rebuild the catalogue, do not restore old purchase ERP-1558..ERP-1572 without a later decision, do not add commission-report cases, and do not run live suites in this update. ERP-1715 stays manual while the discount-table source is unresolved. Manual execution remains unchanged.

2026-12-24 Reuse the existing automation for the 26 restored Public manual rows. Do not add duplicate methods, do not add those classes to the worker-store or independent allowlists, and do not run the methods in this update. Manual execution remains unchanged.

2026-12-24 Keep existing Public manual cases and restore only reserved rows for scanned screens that the 1,519 catalogue omitted. Do not full-rebuild the catalogue from the current suite inventory, do not add unreserved sales-dashboard sort/refresh methods in this match, and do not mark scanner observations executed. Commission reports remain deferred. Closing-voucher preview cases stay unsaved-draft checks.

2026-12-24 Complete the Public UI scan only for screens not already captured. Keep the earlier ten Public sales screens and six purchase screens, do not create a replacement Public branch, and do not clean data. Do not treat `#/analytical-reports` redirect, missing analytical customer tabs, or scanner locators as qualified business or report-content behavior. Scanner observations do not update manual execution.

2026-12-24 Run the eight recording methods only where an existing branch can be used without cleanup. Do not create a replacement Restaurant or Concrete branch, and do not recover or delete held branches, while the owner asked for a live check without data deletion. Public recordings passed and do not qualify report content. ERP-1806 and ERP-1807 stay unrun until a selectable Restaurant or Concrete branch is available. The six analytical content methods stay unrun in this no-deletion scope because they create owned documents. Manual execution remains unchanged.

2026-12-24 Automate ERP-1801..ERP-1808 as catalogue recording on the current branch. Do not treat tab presence, menu absence, or analytical-reports redirect as content success. Do not add the new class to the worker-store or independent allowlists. Keep loyalty and tobacco-tax content tests unqualified. Do not run the new methods in this update.

2026-12-24 Keep existing report manual cases and add only scan gaps. Do not duplicate 78 shared titles across five activities, do not mark scanner observations executed, and do not add commission-report cases while that work remains deferred by owner request. Restore reserved analytical report rows that the 1,505 catalogue omitted. Do not full-rebuild the manual catalogue from the current suite inventory in this update, because that would reintroduce 279 selected methods outside this report-match scope. Loyalty content remains unqualified until leftover-point cleanup is resolved; the new loyalty case records tab presence only.

2026-12-24 Treat the activity report scan as catalogue inventory only. Do not infer report-content correctness, permission isolation or menu applicability from a shared tab title. Direct opening of concrete-reports without a menu link is an observation, not proof that the catalogue is available in that activity menu. Keep analytical-concrete-reports unresolved while the page shows no tabs or preview buttons. Restaurant, Construction and Concrete inventory used owned NetBased branches after reference-branch selection failed; do not treat those owned policies as the stored reference profiles.

2026-12-24 Run only the six new CarShowroom methods on the preserved branch 6699cb08b58e1a2d and keep that branch. Do not treat the CS-CARS-002 failure as a confirmed application defect: the assertion looks for input[name=code] without waiting, and the failure screenshot shows the cars form and code field. Do not qualify cars-menu presence or purchase/balance report content from this run; the link and both tabs were recorded absent. Manual execution remains unchanged.

2026-12-24 Automate the six missing CarShowroom manual cases on the existing exclusive catalogue and document-column classes. Record cars-menu and purchase/balance report-tab presence without treating absence as content success. Leave the cars form by reopening the list because no independent close control was observed. Do not add these classes to the worker-store allowlist or change sharing defaults. Do not run the new methods in this update.

2026-12-24 Keep existing CarShowroom manual cases unchanged and add only scan gaps plus catalogue rows that were reserved but missing. Warehouse receipt and issue vouchers without chassis columns are a showroom gap and were added as CS-DOC-004. Scanner observations do not mark any manual case executed. Shared non-showroom screens stay in the general catalogue.

2026-12-24 Keep the CarShowroom scanner branch 6699cb08b58e1a2d and its settings for the next authorized stage. Do not treat missing cars-types/taxs/cars menu links, combobox timeouts, or cars «جديد» heading after Escape as qualified business behavior. Scanner observations do not update manual execution.

2026-12-23 Unpost, convert, and repost can rebuild continuous journals when opening inventory is booked, and the controlled converted branch matched a native continuous branch. Do not offer customer conversion yet: exchange posting failed on both new branches, periodic warehouse posting still fails, purchase returns post document price instead of issue cost, and later cost changes altered historical sale cost on the earlier comparison branches. Customer operational steps do not replace those fixes.

2026-12-23 Do not treat a Cloud Demo stocktaking-method change as a completed accounting conversion. Live evidence on INVCONV-1223 branches showed opening stock outside GL, historical periodic journals unchanged after conversion, and a zero trial balance on a new branch that received quantities and dealer previous balances only. Recommendation remains: no customer conversion until opening inventory is booked, posted history is rebuilt or replaced by balanced opening entries, and warehouse posting failures are resolved. Experiment branches were preserved.

2026-12-22 Concrete review runs only the 26 methods explicitly selected in concrete-manual-review-testng.xml across seven review classes. Their 23 inherited methods remain covered by the original Regression classes. No live suite selection changes.

2026-12-22 Preserve detached A/B benchmark workspaces and local recovery evidence separately. Keep the newer integrated Cost sources and do not publish private test artifacts.

2026-12-20 Keep activity and scanner section separate from the original workbook groups. Unverified activity remains unspecified. UI observations do not count as manual execution.

2026-12-20 Compare scanner sessions within the same activity and scope. Keep the latest paired evidence per route. Treat missing menu links as observations only. Untagged legacy sales captures came from the PUBLIC-only command.

2026-12-20 Keep ERP-1753 failed at zero vs 160. ERP-1754 confirms rejection integrity only, not the reason for rejection. Diagnostics updated after live run.

2026-12-20 The subsequent automation request supersedes the manual-only scope for ERP-1753/1754. Keep zero cost visible as a valuation failure. The separate rejection case is conditional on the observed business response and checks journal movements. No product rule inferred from the response.

2026-12-20 Keep ERP-1753 and ERP-1754 manual. Rejection is conditional, not an approved zero-cost rejection rule. Scan evidence does not update manual execution status.

2026-12-20 ERP-1749 remains open. Picker and zero opening output did not restore valuation. Restored original barcode and opening fixture. Last scan verified component, unit, store and requirement 2. Zero persisted cost precedes posting. Causality for the earlier HTTP 400 remains unproven.

2026-12-20 Keep ERP-1749 open. Test/Public scan a307e2f2 reproduced HTTP 400 (no transactions to post). The sales wrapper pass does not qualify manufacturing. Root cause unconfirmed.

2026-12-19 · Use ERP-0365 for the sales isolation control and separate ledger reviews by inventory method. ERP-1718..ERP-1752 are manual-only. Payroll, shortage and overflow are control inspection only. Preserve manual-only records from cases.json when rebuilding from automation inventory.

2026-12-19 · User switched posting to Test and requested stop after current work. No HR or closed inventory. Do not resume live runs without a new request.

2026-12-19 · Use Actions job metadata for progress and check artifact availability separately. Archive availability alone cannot establish run existence or outcome.

2026-12-19 · Reuse archived snapshots by default. Only explicit refresh launches
the existing owned posting suite or a supplied linked-route plan. Separate
positional CSS from anchored identity matches. Role/version labels are optional
operator metadata. No permission or release equivalence inferred.

**2026-12-19** Keep ERP-1710 return-filter mixing visible: choosing `مرتجع مشتريات` still showed purchase invoice code 3. Do not weaken that isolation assertion. ERP-1699 and the ERP-1709 store/agent/category/unit filters passed after the automation fixes. The purchase report still has no independent item filter.

**2026-12-19** Recheck: keep ERP-1695, ERP-1697 barcode isolation, ERP-1706 and the missing cost button visible. Do not treat ERP-1710 as a confirmed application defect merely because purchase orders are absent from نوع الحركة; the manual case asks for two types the list already shows. ERP-1699, unfinished ERP-1709 filters and the unexecuted ERP-1710 return half stay unverified. Do not weaken assertions to force a pass.

**2026-12-19** Keep the newly observed purchase application failures visible. Do not weaken treasury, barcode, attachment, cost-button or report movement-type assertions to make the new cases pass. ERP-1699 and unfinished ERP-1709 filters stay unverified until a later authorized rerun. Do not treat a short document code substring as report isolation evidence.

**2026-12-19** Purchase manual automation may cover only recorded controls and owned fixtures. Do not invent a purchase posting path for ERP-1692, a discount source for ERP-1715, or an item filter that the purchase report scan did not record. Keep new review classes exclusive and unqualified.

**2026-12-19** Do not infer readiness from a visible table header alone. The Purchases list button count changed after readiness in one session. The report filter screen did not match the generic condition during sampling. No test changes.

**2026-12-19** Purchases scanning covers the current Public profile only. Alternate settings, saved document states and inactive options remain unverified. Keep positional matches separate from verified controls. Invoice attachments and item picker were retried independently after the cost popup intercepted clicks.

**2026-12-17** Studio report history shows the existing suite label and result counts. Do not surface raw run ids, suite XML paths, millisecond durations, missing-metadata placeholders or local CI report rows in that list. Keep those details in the generated report files.

**2026-12-17** Keep HTML bug reports derived from preserved Allure results. Do not confirm an application bug from timeout, missing element or assertion mismatch alone. Manual Studio classification keeps the original automated class and history. HTML deletion removes only derived report files and keeps Allure results, TestNG evidence and recovery journals. Targeted rerun stays method-level through the existing Studio replay path; DataProvider rows of the same method may all run. A passing retest does not close an application bug. Do not treat missing planned/remaining preview counts as zero completion.

**2026-12-16** Use only the approved tenant-scoped Test API IPv4 secret and the derived API hostname for GitHub-hosted Chrome. No host OS edits, wildcard routing, Cloud fallback or login retry.

**2026-12-16** Preserve failed authentication and cleanup behavior. No automatic retries, extra login requests, raw network logs, URLs or credentials in the new diagnostics.

**2026-12-15** Resolve GitHub XML names only against published catalogue entries and approved HR suites. Require paths for ambiguous names, preserve combined ERP screens, keep exact isolated Cost routing and do not expose arbitrary exception messages. No change to business assertions or cleanup.

**2026-12-16** Keep new CarShowroom column, catalogue and car-color permission cases exclusive and out of Sanity. Do not mark CarTypes/TaxTypes passed while the verified endpoints return 404. Keep existing types/tax CRUD and list tests enabled so the 404 stays a failure. Do not treat `/cars` as chassis sales. Do not recover leftover CarShowroom branch `7285a9ea022db877`. Live execution of the new cases still needs a named environment, selections and cleanup limits.

**2026-12-16** Keep Concrete block-system cases exclusive and out of Sanity, Smoke and E2E. Restore the owned branch flag after the class; do not leave `enableBlockSystem` on, because existing Concrete journeys assume delivery orders. Treat published Vue behavior as source evidence, not a live pass: locators, menu hiding, backend validation, billed-exchange stock and SweetAlert timing remain OPEN until an authorized Concrete session. Do not change shared/reference branch settings.

**2026-12-16** Keep kitchen board, kitchen identity and concrete dashboard quantity cases exclusive. Do not add them to Sanity, E2E or coverage-expansion. Do not use the kitchen close-all control. Do not write analytical-concrete tests from Public-profile observations with no tables. Do not invent reservation/delivery/invoice list locators from empty Public parent observations or missing operational chunks. Project-position quantity 2 / consumed 1, driver/item dashboard quantities, kitchen delivery labels, saved notes and completed-invoice code search are source-field expectations pending live qualification. Live Restaurant/Concrete execution still needs a named environment, selections and cleanup limits.

**2026-12-16** Keep new dashboard, transfer-decision and permission cases exclusive and out of worker-store/browse-sharing allowlists until live qualification. Keep Sanity at the original focused permission pair so quick checks do not grow with every denial case. Do not mark open dashboards or transfer decisions as live-qualified from source mapping alone. Do not requalify CarTypes/TaxTypes without a new authorized CarShowroom session. Do not recover branch 9fbb97d1d1c8fb71 or weaken open purchase/finance/sales assertions. Live execution of the new cases still needs a named environment, selections and cleanup limits.

**2026-12-16** Leave branch 9fbb97d1d1c8fb71 from interrupted run d90fab42 untouched. Its two purchase journal suffixes are empty and none of 52,004 recovery-journal files name the branch, but registry business-8efa3ffea6ad3e59 is still VERIFIED and retained. Studio cleanup stopped at the 330-second heartbeat without branch-cleanup.json. Empty journals do not prove the remote branch was deleted. No external recovery was authorized.

The three silent discounted purchase-return rows are one observed behavior, PURCHASE_RETURN_DISCOUNT_SILENT_SUBMIT, matched only by the exact assertion prefix. A generic timeout, an invoice discount method, and any captured network status including 0 stay unclassified. Discount observers now disconnect when the save click fails. Unrelated fetch or XHR traffic still blocks silent classification. The discount permission assertion is unchanged, and a save is not retried.

**2026-12-14** Local live replay supersedes pending verification below. Pending discount uniqueness failed from the first pending row on a newly prepared branch. Existing ownership and scope are unknown. Do not change pre-existing discounts or classify the untested list as defective. FIN-REPORT-001 again showed one selected customer, null dealerId and two customers in output.

**2026-12-14** Studio 74a8776b: two receipt date checks expected Gregorian output, the treasury operator was obstructed by onboarding, and customer day 59 timed out during lookup before any bucket assertion. Keep the exact dealer ID and aging totals checks. FIN-REPORT-001 remains an application defect: selected customer visible, dealerId null in the request and control customer present in output. Live retest pending.

**2026-12-14** Studio 374ff rejected both pending discount fixtures before list assertions, including the first pending row. Per-row cleanup prevents a new collision within the matrix but cannot resolve a pre-existing server conflict. Preserve unrelated discounts and all four cases. Studio 3296 and 8d38 product timeouts predate the current controls. Keep saved component and cancel-retention assertions. No application defect established by these five failures.

**2026-12-14** Retire ACC-LEDGER-001/002 and ACC-REPORT-002 from active classification. Historical ACC-REPORT-001 also assumes a visible income parent and is superseded. Missing totals remain failures.

## 2026-12-13 — Sales verification and fixture performance

Use the existing primary-store fixture only for list and read-only report data that never use a control store. Preserve ordinary two-store sales, exact worker eligibility, ownership and recovery. Read both store balances from a single fresh item response at each checkpoint. Keep the sales-card assertion in its dedicated case so unrelated cards can be evaluated independently. Check item exemption specifically under ITEM_BASED, retaining independent tax and total expectations. Do not classify a saved price of 100 as an unauthorized sale at 101. Do not grant broader permissions, change report semantics or infer that missing baseline rows prove filter defects.

## 2026-12-10 — Cost GitHub automation-only repair

Owner explicitly scoped repair to QA automation and retained application bugs. Preserve CV2-051/CV2-075 and unresolved CV2-137 expectations; do not bypass native unavailable actions, retry uncertain writes or recover hosted-run journals. CostV2OwnedCase finalization now retains primary failures when evidence writing also fails. Prior cleanup/authentication/outward provenance repairs already exist at HEAD 8bfe9a8b. Offline verification only; no application code, live execution, commit, push or CI dispatch. See COST_SALES_RETURNS_GITHUB_TRIAGE_20261207.md and SYNC_STATE.json for final verification.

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


## 2026-12-06 — Instrument measurement boundaries before attributing latency

Preserved cleanup journals and guards: retained timings show only0.144s journal writes and negligible locks in the slower round. Dispatch across unrelated endpoints dominates cleanup. Raw process wall includes substantial unmeasured work beyond the lifecycle boundary; do not label the entire delta application runtime or optimization regression. The temporary post-engine full journal scan is a plausible unmeasured contributor, not a verified cause. Add explicit monotonic harness boundaries before subsequent live attribution; do not skip/cache recovery evidence on inference.

## 2026-12-06 — Reduce exact unused-store fixtures without treating count as latency

Restrict primary-store preparation to verified rounding, draft-total and barcode cases. Keep all indirect stock-control assertions, stock filters and default two-store recipes intact. Indexed primary items retain case ownership. Successful comparison proves50% fewer stores (6 to3), but optimized runtime and deletion total were worse; retain the result and diagnose latency before any speed claim. Do not expand concurrency or relax checks. Both task branches deleted, journals empty. Historical baseline unchanged.

## 2026-12-06 — Remove unused policy control store; distinguish count from runtime benefit

Use existing primary-store fixtures only for SelectedBranchSalesPolicyTest's auxiliary preparation and initial snapshot. Preserve default two-store sales coverage, actual policy assertions, purchase fixtures, thread allocation and all cleanup guards. The successful equal-scope Cloud/Demo pair proves one fewer store lifecycle (8 to 7), not a causal 10.49% runtime improvement: branch setup/removal improved more than overall wall time and worker-store finalization was slightly slower. Retain both rounds and negative timing evidence. Do not expand eligibility/concurrency or rerun broad suites to manufacture a positive speed claim. Baseline remains unchanged.

## 2026-12-04 — Optional cost guard must not break ordinary Studio

Keep the cleanup guard in its cost source root and resolve it only during cost launch. Reflection does not bypass missing guards or their failures. Preserve all concurrent user edits and runtime journals.

## 2026-12-04 — Cost Studio must not use project-root fixture journals

User run failed on malformed retained legacy fixture JSON. Preserve the guard and bytes; repair the launch working directory instead. Freeze classes and selected XML/config, maintain shared locks and evidence, keep secrets on stdin, and verify snapshot identity before login. Offer9 focused cost suites, retaining the full file only as hidden canonical compatibility source. Empty selections must be explicit and never reported as successful.

## 2026-12-03 — Preserve launcher argument arrays

Use @(if(...){...}) for optional native-command argument collections so Windows PowerShell5.1 keeps a one-element profile as one argument. Retain separate cost workspace/profile, local-only JVM flags and existing shared Studio behavior.

## 2026-12-03 — Deferrals preserve original requirements

User declined implementing the nine manufacturing/count/tax/inactive cases after missing-contract request; record exact IDs in automation-deferrals.json. Do not extend that deferral silently to223/224/225 or promote offline oracle tests to native coverage. Native response-loss test222 is explicitly a client application-response fault. Unknown request completion retains owned data before cleanup. Active concurrency and unresolved financial rules remain incomplete.

## 2026-12-03 — Offline cost preparation supersedes live continuation

Keep stop-after-cleanup.flag enabled. Prepare detailed cases and independently check trace invariants locally, while preserving exact native-contract gaps. Do not inflate225 native mappings with offline-oracle tests or mark conditional UI/permission/fault paths complete. Reopening and deletion are distinct; ambiguous commit/order evidence cannot become a pass.

## 2026-12-03 — User-authorized continuation overrides cleanup stopping policy

Latest explicit instruction permits further fresh, serial cost selections despite retained cleanup errors. Current-origin continuation-policy.json is frozen per runtime and checked independently of target.json, preserving completed-selection exclusions. It changes whether prior cleanup prevents a new independent run; it does not authorize recovery/deletion, change old outcomes or weaken financial/ownership checks. Unreadable evidence still fails closed. Six subsequent LastPrice scenarios matched numerical checkpoints;083/042 full scoped passes,111/094/128/103 retain cleanup failures. Original failed run evidence and protected damaged bytes remain preserved; overall task is not marked complete.

## 2026-12-03 — Resumed cost execution: decision boundary and server cleanup hold

From verifiedG:\مشاريعى\Plugin_ERP, fresh2346 PricesAverage Pending acceptance produced an initial stock mismatch then a later matched150@13.333333; original terminalMismatch is preserved and not replayed. Normal Stores deletion also returned500 outside manufacturing, retaining six store/account masters and branch74bce5cb80e337ea. New fixture runs now preflight all same-origin isolated runtime cleanup outcomes before login; fresh directories cannot bypass unresolved cleanup. Offline/read-only work continues. NativechangeStatus source confirms success-list navigation occurs after the update resolves; the cost adapter now awaits that observable boundary rather than an arbitrary SweetAlert/status change. Financial assertions remain exact and unchanged. No live qualification of this correction, forced recovery, application edit or integration. Four new offline cleanup-boundary contracts bring local total to74; full task remains incomplete with14 applicable unmapped IDs and additional partial execution gaps.

## 2026-12-03 — Cost deployment target and strict manufacturing ownership

Explicit user instruction moved isolated cost execution to test.plugin-erp.com:2346 after expected deployment. Original15055 evidence/target revision remains separate; engine/version qualification and integration remain false. Manufacturing's blank notes require durable proof of borrowed purchase-owned masters, checked against original profile/context/journal and live identity; parents never enter child cleanup and FixtureOwnership is unchanged.70 local contracts passed. On2346, output4@20/value80 and raw92@10 matched, while native consumed-view identity was unqualified. Exact owned store deletion returned HTTP500; three fixtures/branch retained, full case not passed. Native orders source confirms consumed view uses a separate ManufacturingExchangeOrder row ID. Corrected source/store-linked navigation is prepared and compiled, not live replayed over completed financial phases. Further mutating selections requiring store cleanup await server diagnosis/qualified cleanup; no forced deletion. See CostCalculationV2/CONTINUATION_R6.md and evidence/manufacturing-2346-matched-cost-retained-store-r6.json.

## 2026-11-30 — Bulk, dashboard and replay contracts

- Retained source binding (`salesTotal`) and POS screenshot evidence show that bulk total sales includes VAT: independently calculated pre-tax 300 / VAT 45 appears as sales 345 and payment 345. Compare this field to the independent invoice net; continue checking VAT, zero discount, payments and unchanged source documents exactly. This establishes only the prepared no-discount recipes, not every discount/tax policy.
- An empty aggregate uses explicit zero totals, never a zero-quantity `PolicyInvoiceLine`. The native response may supply null payment totals and displays the translated no-invoices warning. Verify zero financial/count fields and absent prior payment rows, acknowledge only that warning, and verify range restoration. Do not add any bulk-post operation.
- Saved-case replay with one worker must return a mutable suite list because final applicability restriction removes empty suites. Fix only the replay planner's list construction, preserving identity/activity/sharing/ownership checks. The failed preflight created no browser, branch or test data; its `cleaned:false` completion is retained rather than rewritten as success.
- Owner confirmed Home sales includes credit invoices immediately on save, with no posting prerequisite (BR-DASH-001). Native refresh is a known intermittent workaround; preserve before/after evidence and financial expectations. HOME-DASHBOARD-SALES-001 persisted after a native refresh with the correct request period.
- Restaurant source inspection shows External/Delivery payment closes immediately only when preventKitchenOrders is enabled. Otherwise complete the owned order through native kitchen preparation/delivery/close before asserting isComplete. Keep the existing pay/save helper policy behavior unchanged. The new scoped helper requires independent FixtureOwnership detail proof before every write and matches the list ID/code plus owned card; it exposes no close-all operation.
- New dashboard assertions use independently calculated owned invoice amounts and explicit exclusions. Do not infer the business meaning of restaurant average sales, completeness of chart/permission coverage, or qualification of configured SnaPos integration from these cases. ERP expansion remains incomplete; HR remains excluded.

## 2026-11-27 — Qualify current screens without inflating coverage

Treat current router registration, mounted pages, implemented methods and executed functional outcomes as separate evidence. Preserve the confirmed CarTypes/TaxTypes endpoint 404 failures and owned recovery journal; do not turn these into passes or remove recovery state to force branch deletion. Reuse master fixtures and scenario contracts; keep company/loyalty singleton observations free of saved changes while qualification is incomplete. Build and catalogue must contain the same source classes before launch; a new catalogue with an older execution classpath can stop unrelated suites during planning. Continue approved Cloud Demo work, including HR, with one live owner at a time.


## 2026-11-27 — Component tab requires finished-product selection

Treat the latest AddComponent timeout as an automation precondition defect, based on failure screenshot, call stack and the existing ProductComponents finished-product control. Set product type through the existing UI method; do not force a hidden tab, lengthen the timeout or bypass the UI. The live case awaits an authorized rerun.

## 2026-11-26 — Studio names describe user scope

Keep stable XML paths and method selections while improving visible labels. Screen labels use familiar Arabic names; multi-report or policy selections explicitly describe their scope. Module selections use one consistent "جميع الاختبارات" suffix; main levels retain their English identifiers alongside Arabic purpose. Persist names in the generator so regeneration preserves the improvements.

## 2026-11-26 — Coverage inventory is distinct from execution evidence

For the requested complete PDF, count distinct Class#method identities from current module selections. Parameterized invocations and repeated screen membership do not create additional unique families. Present retained execution results separately and mark pending features explicitly; the catalogue is implementation coverage evidence, not a claim that every case passed.

## 2026-11-26 — Public selection is one file per screen and module

The user explicitly requested one file per screen, one per module and Smoke, Sanity, E2E and Regression. Supporting scenario families join their screen selection. Journeys spanning multiple screens join the module aggregate and applicable main levels. Compatibility XML that existing launchers or focused planning contracts still consume is retained under internal maintenance, outside the public catalogue. A module with one screen retains both requested entries even when their method selections match. Historical selections remain readable; selecting a retired public review requires choosing the current screen or module.

## 2026-11-26 — Retain distinct review selections under their modules

A subset of an existing screen suite is still useful when it carries independent method filters, parameters or lifecycle listeners. Move such selections into reviews beneath their owning module, business activity or HR area. Keep operational launchers at the root and preserve their dependencies. Reject generic ERP review combinations and remote dispatch that were unsupported before the move. Preserve old saved selection names through an explicit path alias map.

## 2026-11-19 — Feature-tour timing verification on Test

Use the read-only sales-list filter toggle as the functional continuation check. Treat deliberate invocation of the real tour in a disposable tab as controlled timing evidence. A landing-page appearance must be observed before it can be reported as spontaneous. The probe operated within Test and used no business fixture or preference changes.

## 2026-11-19 — GitHub connection diagnostics

Use the failing read endpoint and GitHub CLI's HTTP status to distinguish connection issues. A confirmed missing ref gets exact-branch guidance. Ambiguous 404 responses retain both absence and access as possibilities. UI messages use fixed text instead of exposing raw CLI output. Dispatch behavior remains subject to the existing ambiguous-send guard.

## 2026-11-18 - Custom bouquet composition in mixed POS invoices

The user approved the simple bouquet Story, confirming fixed existing flower prices times chosen quantities, an editable printed group name, group name/total only in print, and inventory consumption from the flowers. The user then explicitly required ordinary items alongside grouped items in the same invoice; r1.1 records this instruction without changing the earlier approved pricing rules.

Read-only inspection was on Cloud Demo. The user corrected the missing-default-customer setup; the assistant did not alter tenant data. UI-D1 proposes one composition dialog and per-group editing. It awaits design approval before manual cases. Component stock/cost/tax links must survive visual grouping; current backend transaction-specific composition support and full print templates remain unverified. See [Story](../features/POS-BOUQUET-001/USER_STORY.md), [approval](../features/POS-BOUQUET-001/APPROVAL.md), and [design](../features/POS-BOUQUET-001/UI_DESIGN.md).

## 2026-11-17 - Approve and implement MIN-PERF-D1 locally

The user approved chat design MIN-PERF-D1 and authorized its implementation plus appropriate local tests only. Preserve purchase/general-property precedence and existing worker allocation/cleanup protections. The sales switch now controls sales only; historical issue replay requires compatible effective sharing evidence rather than silently adopting new semantics.

Add observability to existing components before deciding on logical leases. Candidate resources are metadata observations, not safety proof or measured savings. No new live qualification or performance gain is established. HR optimization, broader sharing and live/CI/commit/push remain outside this authorization. See [implementation and verification](../testing/MIN_PERF_D1.md).

## 2026-11-15 - Keep current linked return behavior

The user confirmed that the existing discount and other return rules stay in scope for regression, without a new calculation rule. Compare equivalent partial returns using the current removal flow and the proposed selection flow. Full Story r2 approval is pending.

## 2026-11-15 - Preserve return quantity entry

The user chose to keep current quantity entry and prevent over-returns at save. Apply the existing remaining-quantity rule to each selected source line. The decision is recorded separately from approval of the complete Story r2.

## 2026-11-15 - Add plugins when the task needs them

The user authorized proactive selection and installation of useful plugins through supported tooling. Prefer available capabilities and use platform consent or sign-in when required. Feature-stage approvals and environment scope still apply.

## 2026-11-15 - Restart linked return feature review

The user reopened review at the Story stage. Draft r2 discusses initial selection and quantity prefill before approval and calls for verifying existing partial-return discount handling. Prior approvals remain historical for their exact revisions.

## 2026-11-15 - Approve linked return selection design

The user approved UI-D1 in context. Prepared manual-case revision r1 for review. Repeated source lines apply where supported by ordinary invoice entry. Existing return rules govern quantities, stock and financial effects.

## 2026-11-15 - Approve linked return Story and review design

The user approved Story r1 and the empty initial selection. Cloud Demo inspection of an owned invoice confirmed automatic line population and per-row removal. UI-D1 proposes selection on the same grid and awaits approval before manual test design.

## 2026-11-15 - Linked sales return selection proposal

The user requested selecting lines individually or in bulk. Story r1 proposes an empty initial selection for approval. Preserve source links and existing return limits. Confirm screen details during authorized inspection after Story approval.

## 2026-11-15 - Review Story, UI/UX and manual cases in sequence

The new review sequence supersedes the approval portions of DEC-011 and DEC-012. Present a concise Arabic Story, inspect the authorized application screen after Story approval, and present UI/UX for approval before preparing Arabic manual cases. Obtain manual-case approval before automation preparation. Design approval applies where there is UI impact. Treat the supplied application architecture summary as documented context and verify specific behavior when needed.

## 2026-11-12 - Keep an unstarted issue replay retryable

The latest two issue replay attempts selected the saved cases but stopped during initial login navigation with renderer timeouts and zero executed cases. Reuse the saved input contexts only when completed matrix evidence confirms all planned rounds were unstarted and no new context session exists. Show the preparation cause and keep the existing selection checks. Increase only the initial branch-preparation page-load allowance to 120 seconds.

## 2026-11-11 - Apply Gmail report attachment restrictions before sending

Inspect generated ZIP entry names for blocked JavaScript files and use the existing recipient-restricted Drive flow for affected reports. If TestNG cannot be delivered through Drive, attach its standalone email report within budget and keep the full archive available for retry. The previous Studio attempt retained both archives but lacked an SMTP acceptance receipt or reply code. Gmail SMTP authentication worked during diagnosis. The configured Drive OAuth refresh returned HTTP 400.

## 2026-11-11 - Use the shared large-report delivery policy on GitHub

Pass Drive credentials from the selected GitHub environment to the live runner when mail is enabled. The existing sender attaches small archives and gives recipients a private Drive link for larger archives. Missing credentials or failed sharing produce an explicit partial delivery.

## 2026-11-11 - Let users defer final cleanup when stopping

Use the existing cooperative stop for both local Studio actions. Record the mode with the run request, let current work and teardown finish, and apply the selected mode at the final branch cleanup boundary. Preserve recovery records for any deferred branch and worker stores.

## 2026-11-09 - Pause local runs at safe boundaries

Use a run-specific pause marker and wait before new test work. Keep teardown available and let a stop request release any paused workers into the existing cleanup path. Resumption uses the same child process and test branch.

## 2026-11-09 - Decouple issue replay from previous cleanup

Issue replay uses a new owned branch, the saved failure scope, and the existing account, origin and workspace checks. The user requested optional cleanup of the previous run. Keep the original recovery evidence and expose cleanup separately. Count planned methods once per group or round and distinguish them from per-row outcomes.

## 2026-11-09 - Keep failed-case replay visible after a cleanup failure

Use the saved run's failure evidence to display the action. Require confirmed cleanup at review and at start. A single-round run may use verified deletion of the exact owned branch recorded in its log and an empty recovery inventory as later confirmation. Keep the original completion evidence intact.

## 2026-11-09 - Use explicit delivery and recording preferences

Default Studio mail/video off, persist only the choices, and send to existing configured recipients after execution. Keep child auto-mail disabled so the bridge owns one delivery request. Reuse retained report templates/packaging and represent SMTP ambiguity, partial delivery and incomplete cleanup truthfully. Do not test these controls by sending real messages.

Reuse the native failed-method replay planner and require review of the original selection before provisioning another branch. Keep mail/video editable while locking target/policy scope. Associate failures with their exact run's contexts; use exact log evidence for legacy mapping. GitHub evidence may be downloaded for a reviewed local replay; importing it must never dispatch a workflow or perform fixture recovery.

## 2026-11-09 - Separate report readiness from cleanup completion

Expose current local results independently of the active-run lock. Use immutable Allure previews while the run is active so later results do not leave a cached partial final report. Prepare the simplified summary before each Studio-owned cleanup. Viewing reports must not mark cleanup complete or unlock another run. GitHub artifact availability continues to follow its workflow upload timing.

## 2026-11-09 - Delete history entries while retaining recovery evidence

Treat history deletion as durable removal from the list. Store per-run deletion markers, preserving run artifacts and ownership/recovery evidence. Bulk deletion must cover all eligible saved records, including older pages, and must not hide active runs or release pending remote execution guards. New runs are not affected. Require a normal UI confirmation and reuse the existing authenticated loopback bridge.

## 2026-11-09 - Cooperatively stop local Studio runs

Use a run-scoped file signal rather than killing a worker during a financial write. Skip future test setup and preserve teardown and existing ownership-guarded cleanup. Cancel later matrix/policy preparation. Show stopped separately from complete; retain blocked status if cleanup cannot be confirmed. Recovery remains the existing review dialog. Old running binaries require their original process to end before the new behavior can apply. GitHub cancellation remains on GitHub's exact run page.

Sales migration, 2026-11-07: the user requested a separate Playwright/TypeScript project starting with sales and authorized its publication in a separate GitHub repository. Migration evidence and recovery state are owned by the new project. Live qualification is scoped to the explicitly approved Cloud/Demo restaurant profile with three headless workers and owned cleanup.

Template correction, 2026-11-04: user rejected SALES-IMPORT-001 r1 Excel. Do not deliver it as matching the invoice. Derive input/default mapping from evidence before replacement. Price-list/due-date/payment behavior and current visual form still need verification. Workbook grouping/retry fields are proposals, not existing business rules. Story r2 remains pending.

Template continuation, 2026-11-04: user explicitly requested continuing preparation. A source-mapped r2 review draft is authorized without another document gate; it does not imply Story approval, a verified live template or implementation. Keep unsupported application defaults/bindings OPEN. Use three business input tables and a simple grouping number; do not impose technical retry references on users.

Revision 4, 2026-11-04. Decisions are chronological; later explicit user preferences supersede earlier approval rules. Recommendations are not approved implementation scope.

## Decisions

| ID | Decision | Basis |
| --- | --- | --- |
| DEC-001 | Perform initial onboarding through static inspection and documentation only. No feature, code change, test run, browser, live data operation, commit, push or report delivery. | User's onboarding-only instruction and separate execution/implementation approval rules. |
| DEC-002 | Add a concise English project index and permanent AGENTS.md; preserve existing detailed Arabic/module documentation and evidence. | Existing `docs/learning`, `docs/testing`, `docs/hr`, `docs/sales`, `docs/purchases` cover details but do not provide this persistent approval/sync contract. No prior AGENTS.md found. |
| DEC-003 | Baseline both Git HEAD and analyzed dirty content, without committing. | HR calculation changes already existed; additional HR catalogue/description/runner changes appeared while reviewing. A clean-HEAD-only baseline would misrepresent current source. |
| DEC-004 | Separate source/test/document/live/unknown evidence; do not relabel historical successes or known application failures. | Existing README/catalogues contain multiple dates/counts and limited live qualification. |
| DEC-005 | Retain architecture, fixtures, component delegation, separate HR setup and conditional parallel scheduling. No refactor implemented. | Current source reviewed in [AUTOMATION_ARCHITECTURE.md](AUTOMATION_ARCHITECTURE.md). |
| DEC-006 | Record current local HR item formula independently from first-salary formula; preserve existing modifications. | Current `HrSalaryExpectation` and dirty HR rules/tests use `/30.4167/8` for items while first-salary proration retains annual `/365`. |
| DEC-007 | Create only the feature workflow README; do not fabricate a feature, user story, approval or result. | User requested onboarding only and asked to wait for first feature request. |
| DEC-008 | Treat the focused HR result document added during onboarding as DOC evidence from an independent activity, not execution performed or authorized by this task. | `docs/hr/evidence/confirmed-adjustment-calculations-2026-11-01.json` reports 6 live passes and 1,111 local passes. Read and cross-referenced; underlying run was not reproduced. |
| DEC-009 | Write User Stories and Manual Test Cases in professional Arabic throughout, including requirements, business rules, acceptance criteria, steps and expected results. Keep other technical documentation, code, identifiers and file/class/method names in English. | Explicit user correction on 2026-11-01; supersedes the initial English-only rule for these two deliverables. Approval and execution gates remain unchanged. |
| DEC-010 | Open PERF-STORE-001 as a reviewable, opt-in worker-store proposal for six explicitly listed ERP classes. Keep class mode as default; require complete mutable-data cleanup, store/account baseline checks, sequential final cleanup and exact recovery. This is a design decision, not implementation approval. | User requested continuation of performance improvement. Dated Smoke cleanup/store timings justify investigation; actual cross-class safety and speed remain unverified. [Feature package](../features/PERF-STORE-001/README.md); both r1 document approvals and later separate execution approval are pending. |

DEC-014 (2026-11-04): The user found the sales-import package too large and its terminology/screen too complex. Default to a short Arabic Story in chat, one familiar screen/modal and practical tests. Keep necessary financial/technical checks in developer notes rather than additional product controls. SALES-IMPORT-001 r2 supersedes r1 without approving implementation; retain confirmed tax/discount/partial-payment and preview/save behavior. Archive the earlier unapproved proposal and mark its PDF historical.

## Risks and documentation gaps

DEC-013 (2026-11-04): Prepare SALES-IMPORT-001 as the requested review-first business feature, with Arabic Story/manual cases, UI-D1, EXCEL_SCHEMA r1 and a blank reference workbook. User explicitly confirmed both discount dimensions, ordinary-invoice scope, preview/save, all-file preflight blocking, partial credit collection and proportional ItemBased mixed-line discount allocation. These answers approve individual requirements, not the complete Story. Per-invoice commit consistency/runtime-stop/idempotency and largest-remainder cent handling are proposed for Story review. No new import UI/API, oracle, POM or Test Class is implemented; actual contracts/frontend source, rounding/zero-net/activity/limits remain dependencies. Preserve the initial global source baseline; record focused evidence separately.

DEC-012 (2026-11-04): Add UI/UX, product/visual design and design review to the project-partner workflow for user-facing tasks. Use evidence-led journey/state/design specifications, existing visual conventions, accessibility, responsive behavior and Arabic RTL. Include relevant design revision/criteria in the requested Story and its single approval; no separate design gate. Use optional UX_REVIEW.md/UI_DESIGN.md only where useful. This is a prompt/workflow change, not an actual UI audit, frontend implementation, live inspection or pending-feature approval. Source baseline remains historical because current HEAD has broader changes outside this documentation task's analysis scope.

DEC-011 (2026-11-01): User Story approval is the only routine approval gate in a requested Story workflow. Manual tests, plans, code readiness and ordinary refinements need no separate approval; routine authorized improvements/fixes need no forced Story. Continue verification within task/Story-authorized environment/data scope without redundant execution approval; clarify missing live scope. Only material business/rule/scope changes need renewed Story approval. This supersedes earlier dual-document and routine execution-gate statements, including DEC-010's historical pending-gate wording. It does not approve PERF-STORE-001 or authorize execution. The reusable [master prompt](ERP_PARTNER_PROMPT.md) consolidates these rules.

| ID / scope | Finding and evidence | Recommendation / status |
| --- | --- | --- |
| R-001 / financial assertions | SRC: [DecimalAmountComparison](../../src/main/java/Plugin_ERP/Util/DecimalAmountComparison.java) defaults to 0.3 for fractional monetary expectations. A caller can accept a small real discrepancy; integer expectations remain exact. | Review call-site suitability and approved financial tolerance before changing it. OPEN; no policy change authorized. |
| R-002 / knowledge drift | DOC: README and 2026-10-24 learning snapshot report older source/test counts. Current structural inventory has 866 Java files. | Use current manifest/source and incremental sync; retain dated evidence. Current resolved TestNG invocation count remains unmeasured. |
| R-003 / local work | Git: analyzed HEAD does not include current HR oracle/test/document/catalogue changes and new runner/XML. | Manifest and explicit dirty paths recorded. No commit/formatting of those files. Their compile/runtime correctness is unverified. |
| R-004 / parallel isolation | SRC: thread-local drivers plus allowlist/JVM locks and some checkout file locks coexist. Chrome export directory and some reports/journals are shared paths; settings/global system properties can be process-wide. | Keep supported scheduling only. Inspect callers before expanding workers/allowlist; separate-process/shared-branch concurrency is not generally qualified. No concurrency refactor authorized. |
| R-005 / backend coupling | SRC: fixtures/capture depend on authenticated Vue/store state and specific API shapes through VueComponentAccess. | Recheck bridge and adapters after app UI/API changes. Do not duplicate traversal or count fixture readback as a native UI save. |
| R-006 / incomplete permission/approval/audit knowledge | TEST covers selected denied routes/API and document states; DOC says former audit/history screen was removed. | Full role matrices, approval transitions and backend audit retention are OPEN. Do not invent them or reintroduce removed screen coverage. |
| R-007 / reporting fidelity | DOC-known HR empty reports and export/output defects; catalogue navigation is shallower than financial reconciliation. | Preserve failures and scope. Empty data cannot prove totals, and historical reports cannot certify current deployment. |
| R-008 / delivery side effects | SRC: listeners can generate/open reports and optionally email/upload them; CI accepts optional delivery credentials. | Execution approval must account for flags and any requested delivery. No delivery authorized in onboarding. |
| R-009 / recovery durability | SRC/DOC: journals often live under ignored `target`; branch state is intentionally durable under config; interrupted writes may leave owned external records. | Preserve recovery state. Do not run clean/delete/recovery as part of documentation or synchronization. |
| R-010 / misleading utility names | SRC: CSVReader/ExcelReader empty; InvoiceValidation comment-only; Varification entirely commented. | Do not reuse by name without code inspection. No replacement framework/helper authorized. |
| R-011 / financial contract limits | SRC: branch oracle hardcodes 15% VAT and restaurant minimum 25; rounding APIs differ and some mixed allocations are unsupported. | Validate intended business examples per feature, including jurisdiction/policy applicability. No general tax/legal conclusion. |
| R-012 / HR gate differences | SRC: HrBaseTest is separate from core BaseTest and ProtectedScenario marker. | Do not assume profile/capacity behavior is identical. Any alignment requires separate impact review and approval. |

## Performance observations

**Source observations:** class-level browser lifecycle, group-stable fixtures, API login, conditional refresh, faster optional polling, cleanup journaling and longest-first scheduling already exist. Direct waits are spread across pages. The three Thread.sleep calls found in Java source are upload/journal retry backoff; blanket removal as UI sleeps would be incorrect.

**Historical measurements (DOC):** [framework speed report](../testing/FRAMEWORK_SPEED_IMPROVEMENTS_AR.md), [run performance](../testing/RUN_PERFORMANCE_AR.md), [fixture lifecycle speed](../testing/FIXTURE_LIFECYCLE_SPEED_AR.md) and archived JSON contain dated comparisons/proofs. They are not measurements taken during this onboarding.

**Suspected bottlenecks, not measured here:** repeated live branch/profile/API readback, report rendering, mutable fixture creation/cleanup, exclusive groups, and server latency. Reuse existing RunPerformance/cleanup timing evidence during a separately authorized representative run before recommending a specific optimization or promising savings. No runtime reduction estimate or implementation is approved.

**Next proposal, not current source:** [PERF-STORE-001](../features/PERF-STORE-001/README.md) targets repeated prerequisite-store lifecycles. Its Arabic User Story r1 and Manual Test Cases r1 are ready for review. Initial scope excludes posting/accounting, store CRUD, absolute store reports, POS/restaurant settings changes, HR and unlisted classes. Recovery, worker identity, composite owners and backing-account readback are explicit dependencies. The previously rejected concurrent-delete path stays excluded. No tests or live operations were performed for this proposal.

## Questions deferred until materially relevant

No answer is required to complete static onboarding. For the first affected feature establish the intended role/approval matrix, accounting/tax/rounding examples, definitive hire-date inclusion if relevant, and authorized environment/data/execution scope. Existing DOC statements of owner approval are historical provenance, not new revision-specific automation approvals in this workflow.

## Native coverage interpretation — 2026-11-02

- LIVE observation: account/cost-center tree search marks matching labels with searched-text and retains other roots. Tests now verify positive highlighting, exclusion from highlighting, unmatched transition and reset. This records observed navigation behavior, not a new owner-approved product filtering requirement.
- LIVE observation: Stores and ExchangeDestinations lists currently expose no search input. Do not invent six filter cases or classify missing locators as application defects; cover both owned rows and keep absence explicit. Six other basic lists have 18 independently executed search cases.
- TEST/SRC: classified IncomeList/Credit account fixtures are opt-in for financial-statement data. Existing Debit/Budget defaults, role ownership and reverse cleanup remain; incompatible role reuse is rejected before another write. Default posting replay passed; statement layout/content qualification remains separate.
- The manual Excel/HTML handover remains after full requested coverage, with actual UI data/steps and blank manual execution status. Native/local evidence never fabricates manual passes.

## Statement report evidence boundaries — 2026-11-02

- Financial-statement account type/nature/parent/code is verified after persistence, before posting. Company VAT15 is checked; item exemption is asserted only for ItemBased because NetBased application readback may force taxable status.
- A missing parent row is not automatically ACC-REPORT-001. That issue requires the exact isolated revenue-parent monetary signature after identity/code validation. One replay missing the parent remains NEEDS_REVIEW; no retries or weakened assertion conceal it.
- Periodic inventory has no immediate cost posting. With zero balances hidden, the empty debit section and its zero total are omitted. Leaf/profit review now explicitly shows zero balances and requires the actual zero total, preserving the independent oracle.

- Follow-up LIVE rendering diagnostic confirmed the missing revenue-parent name/code is absent from actual report text boxes and screenshot, while the owned child is present. This supports separate ACC-REPORT-002 after leaf/identity/setup checks; prior raw NEEDS_REVIEW results remain unchanged. Local34 classification/reader/description/suite checks passed. No generic missing-row signature is adopted.

- Agent report filter observation without master dealer agentId returned empty even for the saved movement agent. Do not adopt transaction-agent semantics or file a bug yet. Prior native dealer-form binding evidence includes selectedItem.agentId; linked-master replay prepared. FinancialDealerFixtures keeps default customer/supplier payloads unchanged and only explicitly requested agent links incur persisted identity/nature/link checks. Local21 passed, including cleanup and incompatible/cached-link rejection.

- Report date controls format the same date differently after blur. Compare calendar meaning using existing DocumentDates, not literal ISO display text; request dates are still checked exactly against observed ISO serialization. Initial date failures were test implementation issues, no application defect registered.
- LIVE period observation separates saved customer/supplier movement from prior balance: source before chosen period contributes only to opening/closing, within inclusive endpoints contributes turnover, after chosen period contributes neither. Implemented oracle uses known input100.25 and dates, never report amounts. Named native12-case qualification pending; other report business/filters remain open.

- Debt report scope qualification uses known current unpaid invoice only. Supplier purchase readback omits dueDate/paid in this environment; no due-date/partial-payment oracle invented. Saved Credit, no requested payments and report balance/bucket totals checked independently. Future age-boundary probe is observed behavior until explicit boundaries are documented; labels alone are ambiguous about day30 inclusion.

- Full-settlement business cases reuse the existing partial-payment creation/allocation/persistence flow, with a distinct method per case type. Zero-debt report assertion requires real current-balance header and total row, no dealer identity and no monetary cells between table headers and total; a blank page cannot pass.
- Persisted agentId null recurred once in four-case qualification after full-settlement cases passed. Existing agent assertions retained. Added safe request-vs-stored relationship evidence on assertion failure,22 focused local checks passed. Do not label this application/test defect until evidence supports it, or erase previous failures after successful replay.

- A financial dropdown click is not completion evidence:require the chosen value to appear in its existing visible selected element before continuing. Scope is FinancialChoiceControls, preserving legacy matching and callers. A timeout keeps its original cause even if diagnostic collection fails. This is a synchronization improvement, not proof that earlier intermittent persisted-agent-null failures are fixed.
- Debt agent/region filters use persisted master-dealer links as explicit prerequisites, reuse immutable input pairs only inside their class, and assert requested IDs plus report amounts and exclusions. They remain exclusive classes; no shared mutable financial balances or new INDEPENDENT allowlisting.

- Native expense/income list readback confirms distinct type/account columns:direct mode must leave type empty, typed mode must leave account empty. Code is matched to persisted owned movement identity; date/value/type/account expectations come from chosen inputs. Lists expose no Notes column. Posting and tax icons are not validated by empty text and remain explicit follow-up work.

- Empty tax-cell text is not a boolean:read its single visible observed check/x image in the exact owned row under the unique tax heading; ignore asset hash/query, fail on unknown/missing/duplicate evidence. No empty-cell-as-false fallback. Blank status badges for unposted samples do not establish their intended meaning; posting/status coverage stays open.

- Actions search completion is the observed GET request settling plus Vue next render; stale prior cards cannot satisfy new search checks. This instrumentation observes requests and never bypasses UI search. Deeper same-screen search cases remain in regression while existing copy case represents Actions in sanity; no automatic quick-suite expansion.

- Store list contracts follow actual columns:order rows show type/quantity/category/party; manufacturing has no party/category; transfer displays source/destination/new status; damage displays store/time/notes. Transfer detail omits isPosted, so no false field requirement is added. Known missing damage notes remains an application failure. Closed stocktaking/adjustments preserve audit history by existing lifecycle and cannot be blindly deleted during exploratory coverage; draft inventory review can proceed without closing it.

- Inventory uses its own table layout, so a sales/purchase .ps-list-page reader is invalid. Reuse general header-scoped findByText with exact owned code. Preserve the initial test failure and distinguish focused corrected replay from repeatability proof.
- Stocktaking draft checks must not close or post the inventory record. Existing closed-stocktaking/adjustment audit preservation remains unchanged. Read-only ZATCA state assertions authorize no registration or delivery.

- Financial list shape is movement-specific. Do not require hidden/nonexistent Notes or agent columns for discounts/transfers; verify those saved values through existing strict persistence checks while asserting actual visible dealer/party/value fields. Transfer duplicate headers are intentional source/destination groups:qualify each side only after verifying exact4-type group layout, and require empty unused type cells. Do not weaken global duplicate-column guards.


## Planning/purchase follow-up — 2026-11-02

Quotation display has blank paid/remaining cells in the observed build and no payment selection. Require explicit blanks for this display case; credit sales order must still display0 paid and independently calculated remaining. Do not convert every blank financial value to0 or alter shared decimal parsing. Historical broken evidence is retained as TEST_DEFECT.


## Journal content and remaining screen depth — 2026-11-02

Voucher description is an endpoint-specific ownership signal only. Closed or source-linked voucher history is rejected by independent basic fixture deletion. No generic description ownership, audit deletion, broad external cleanup, report delivery or global navigation change authorized/introduced. Current user filter bindings exclude fullName/userName; formal cases keep their expectations and classify only exact guarded evidence.


## Dedicated audit branch authorization — 2026-11-02

Actual user response: «فرع Demo مخصص مع الاحتفاظ بسجلاته». Treasury handover and closed stocktaking/generated adjustments may be qualified on a dedicated Demo Cloud audit branch whose records, prerequisites and branch are intentionally retained. Ordinary branches still require complete owned cleanup. No authorization to delete historical audit records, journals or foreign data; no source baseline advancement.


## Credit limit lifecycle and planning date corrections —2026-11-03

Direct API invoice seed did not establish customer balance in this report scope; replaced new report prerequisites with existing UI creation and independent balance assertion. Customer agent link explicitly persisted/verified rather than assuming document agent is customer agent. New class removes own invoices then linked customers before legacy reference cleanup. First round2content passes,2date-parser errors,2agent cleanup errors retained; targeted existing recovery deleted both exact agents and branch cb1acd591816a2c9 (remaining0). Date prefix parsing matches existing ISO DTO usage. Corrected formal replay running; no application defect inferred. Quick suites unchanged13/57/41; regression1021selected methods; manual1201methods (not executed manually). Baseline a033c5c843 remains unchanged.


## Concrete reservation progress qualified —2026-11-03

3formal initial/partial/full cases PASSED222367ms: original2/value200,delivered0/1/2,remaining2/1/0,exactidentity and row/subtotal/grandtotal. Stock1000 unaffected by reservation; decremented only by own delivery quantity. Branch8605caf23bfffa52DELETED. Existing partial helper preserved,quantity-aware entry uses exact saved quantity and stockBefore-quantity. Selection onlyConcreteNetBased business contracts; excludedSmoke/Sanity/E2E; standaloneXMLprovided. Local1349PASSED. Catalogue61partial/71,8pending,2deferred. Manual1208methodcases; other filter/businessdepth remainsOPEN. Proof: `docs/testing/evidence/reservation-progress-content-qualified-native-2026-11-03.json`.

- 2026-11-03: Table QR qualification is split explicitly: printed table identity and absence of rendering errors are a formal case; machine decode/link correctness remains OPEN. A visible report-engine error after exact owned table selection is retained as REST-QR-001 and never treated as a successful QR validation. Tables DTO ownership follows the existing notes-based fixture contract, not absent dealer-name fields. User freeze of Excel/HTML regeneration remains in effect.

- 2026-11-03: Do not bypass zero branch headroom or silently reuse a business branch to make startup green. Username correction is confirmed by reaching capacity preflight. Keep account/origin cache isolation and separate authentication failures from subscription constraints; only login/readiness diagnostics are in the current resumed scope.

- 2026-11-03: Report negatives must establish a visible owned positive baseline before filtering it out. Guarded missing source rows receive exact per-method issue signatures; generic report failures are not reclassified. Never reset a tenant loyalty ledger through an undocumented endpoint merely to make fixture cleanup green. Keep the owned recovery journal and block additional loyalty mutations until reversal is safe.

- 2026-11-03 user priority correction: deepen operational screens before further report expansion. Reports remain in scope with proportionate content checks, not the dominant workstream. Complete active report verification/cleanup, then prioritize screen field validation, independent create/edit/delete/cancel cases, list data, filters and financial/stock effects.

- 2026-11-03: Preserve original exact known-issue matching before an inherited-method fallback. Resolve concrete testClass only when Java reflection proves that original fullName is its actual declaring class/method; keep fullName/history and archived raw failures unchanged. Metadata fixes are verified locally/offline rather than creating new ERP records solely to change classification.

- 2026-11-03 driver identity boundary: observation with no selected nature showed numeric validation, but later complete PumpDriver form saved after clearing identity; mandatory identity was never owner-confirmed. Do not label blank acceptance an ERP bug or retain an invented mandatory rule. Preserve original attempted negative-case evidence. Native numeric input rejects alphabetic text by clearing it; replace unsupported “letters persist then save rejected” expectation with explicit input rejection case, plus cancellation of cleared identity keeps original persisted identity. Blank save requirement remains OPEN pending independently evidenced intended behavior.

- 2026-11-03: User explicitly requested refreshing Excel/HTML and a project coverage brief. Refresh those artifacts now while keeping expansion paused. Retain stable manual IDs and recorded execution inputs, and label method families, historic partial evidence and unresolved scope separately.

- 2026-11-03: Core Smoke is shared availability coverage. Restaurant tables/orders and automatic restaurant tax/policy contracts belong to Restaurant Business checks, including when a Restaurant profile is selected for Smoke. Preserve other level coverage; no live run authorized by this change.

- 2026-11-03: User requires regression to contain every functional ERP case. Build it from enabled source methods, fail local reachability checks for omissions, retain known product failures, and document compatibility/maintenance exclusions and existing loyalty cleanup blockers explicitly. Keep HR lifecycle independent. Organized screens reuse existing POM/fixtures; daily selection preserves every business option and keeps legacy entries behind advanced mode.

- 2026-11-03: GitHub live suites require explicit manual dispatch with environment secrets and request options. Reuse owned branch lifecycle rather than Swing or a separate fixture stack; do not trigger mutating suites on PR/push. Preserve failed-run recovery journals and report cleanup/capacity blockers as unsuccessful. Self-hosted erp-labelled runners support regression durations beyond hosted6hourjoblimit. External settings and dispatch are not implied by local code preparation.

- 2026-11-04: User-approved execution policy: GitHub requests 3..6 workers without RAM/CPU reduction, local retains 1..6 with existing resource limits. Implement via GitHub-specific listener override, preserving fixture ownership, branch locks, capacity protection and class independence. More selected workers does not make exclusive classes parallel. No multi-runner distribution introduced.
- 2026-11-04: Start the requested desktop runner with the existing JDK Swing/Nimbus toolkit and existing ERP selection/child lifecycle. No new framework/browser/server dependency. Preserve old entry points; first desktop scope is one ERP catalog suite, with HR and all-combinations orchestration remaining separate. No live ERP execution during UI preparation.
- 2026-11-05: A matrix cleanup blocker must prevent scheduling unstarted cases, not emit one configuration failure/skip chain per invocation. Preserve the unsuccessful run and original recovery journals; do not bypass ownership/closed-audit retention to continue combinations.
- 2026-11-05: Reconfirmed user policy: closed inventory/treasury audit history belongs on dedicated retained branches. Native matrix planning separates these exact classes; intentional retention is successful lifecycle completion, while unexpected recovery still blocks. Reuse requires exact origin/policies and hashed tenant/user identity. New date controls use visible UI selection and preserve legacy fallbacks; no forced application state mutation.
- 2026-11-05: Desktop redesign stays on the existing JDK/Swing toolkit with no UI framework dependency. Local and GitHub share business choices; GitHub uses pushed branch code and existing environment secrets, 3..6 requested headless workers, exact run identity and no guessed latest-run correlation. UI development authorizes mock/local verification and read-only connection checks, not CI dispatch. Existing launchers and live-run ownership/cleanup rules remain in place.

### 2026-11-05 — Retain runtime date compatibility

Choose the visible named new date component when present and retain original input/calendar behavior when absent. Do not catch modern validation/ambiguity errors to retry legacy controls. New range UI requires both endpoints; debt-aging tests explicitly include their earliest created invoice through the as-of date, while legacy reports keep the end-only flow. Exercise reverse-click normalization through actual controls, preserving legacy negative checks. No invented missing date, direct model mutation or assertion suppression.

### 2026-11-05 — Correct filter automation without relaxing data checks

New report calendars may replace whole-day start/end time boundaries, with strict rejection of arbitrary intraday truncation. Preserve exact legacy date-time behavior. Invoice sorting must identify a unique nonempty header and compare numeric codes/dates by value. Draft calculations must create owned prerequisites through existing scenario fixtures rather than depend on ambient branch data. Retain conflicting-agent exclusions, persisted fixture tax assertions and unresolved partial-code expectations until evidence establishes the appropriate outcome.

### 2026-11-05 — Failed-run applicability and code-filter evidence

Apply the current activity and policy rules to each original replay selection before preparing branches. Record the requested, scheduled and inapplicable methods with reasons in the replay plan. Keep the original saved context. Partial-code behavior remains open pending an application run that compares the visible input, bound value, sent query and owned result rows.

## 2026-11-05 - GitHub visual monitoring transport

Use private GitHub artifacts for periodically refreshed browser images and actual run state. Reuse the existing pinned uploader with a checked installed path; preview failure must not stop the ERP suite. Do not introduce a public tunnel, Java dependency or alternative cleanup lifecycle. Remote publication remains pending a new workflow containing the implementation.

## 2026-11-06 - Attribute cleanup latency before broad concurrency changes

The user authorized cleanup timing review and safe code improvements while explicitly retaining the active run and test isolation. Keep dependency ordering, live context guards, durable progress and unresolved journals. Browser dispatch duration includes application, server and network; do not label it server-only. Legacy aggregate rows cannot provide missing phases retrospectively. No new deletion parallelism or mutable fixture sharing introduced. Compare a subsequent matching live run before claiming time savings.

## 2026-11-06 - Parallelize only proven-independent final store scopes

The user explicitly authorized final-cleanup optimization after confirming early report opening is useful. Keep that timing. Use separate owner-thread browser sessions only for disjoint pools in one exact run/workspace/profile; cap concurrency at three and never above the run-selected browser maximum. Keep each pool sequential, branch membership locked, accounts serialized and all original health/absence/journal checks. Uncertain owners, pending creates, shared resources or references retain sequential cleanup; foreign identity/context is refused. Await all started work before propagating failure/interruption or deleting the branch. This prepares code and local tests; no live execution is claimed.

## 2026-11-07 - Treat final store deletion as a conflicting operation

The live parallel finalizer passed the test cases but failed two store deletions with HTTP 500. Do not present this as a speed or cleanup success. Serialize shared-helper Stores read/delete/readback with each other and with existing branch membership writes. Preserve parallel independent work and the user-requested early report opening. Server-side causality remains unverified, and another live qualification is required. Do not recover or remove retained journals merely to obtain a clean comparison.

## 2026-11-07 - Avoid immediate overlapping unit cleanup retries

The user authorized fixing cleanup without weakening isolation. Coordinate core unit cleanup through a fair JVM-local gate, with ownership checked after acquisition and no sharing of data or browsers. Add only a finite cooldown for recognized SQL transient HTTP 500 responses within existing retry limits; keep readback before any further DELETE and retain all failures/journals when uncertain. Cross-entity/server contention remains a live qualification question. This preparation authorizes no new ERP run or recovery; previously retained data stays intact.

## 2026-11-07 - Compose the requested invoice review from verified coverage

The user requested one XML for sales, POS and restaurant invoices across three tax policies and both branch discount levels. Provide a dedicated native entry and six sequential isolated rounds using the existing XML review lifecycle. Keep the purchase-inclusive older review separate, and retain legal sales edit/delete prevention. XML tax/discount parameters must distinguish repeated cases in Allure. Do not claim nonzero cashier discount coverage from zero-discount cases or invent missing UI selectors; record that limit explicitly. Additional tax and stocktaking remain the user-selected settings, with restaurant-only additional-tax application in existing cases.

## 2026-11-07 — Separate React Studio preview

Use the existing Java execution pipeline behind a session-scoped loopback server. Limit the first React preview to local Smoke and keep the existing launcher available for other workflows. Use an Edge app window on the current machine. Tauri packaging depends on Windows native build prerequisites.

## 2026-11-07 — First-time launcher guidance

Use a four-step setup with inline explanations and a complete review immediately before starting. Maintain selected values across Back navigation. Explain the requested browser count as subject to resource protection and suite scheduling. Show stale monitoring state during disconnection and explain report availability independently of cleanup completion.

## 2026-11-07 — Reuse existing studio execution contracts

The React launcher consumes the existing suite catalog and GitHub request/client contracts. GitHub support follows the existing workflow's accepted suite paths. Local-only entries are explained in the same picker. Reuse the matrix listener through an output-directory hook, preserving its original native entry default. Uncertain GitHub dispatch remains locked until exact-run attachment. Show concise package explanations with expandable original catalog descriptions.

## 2026-11-08 - Use observed results in the Arabic Studio dashboard

Reuse the loopback server and both existing execution paths. Use the local output ID or confirmed GitHub run ID to identify history entries. Display case metrics only when the runner supplies them. Keep the displayed history scoped to the current window and use the existing report action.

## 2026-11-08 - Read Studio case totals from TestNG snapshots

Reuse the existing browser capture exclusions and report the capture time per frame. Keep local previews under the owned run directory. Prefer structured counters when available and preserve the console event path. Report actual outcomes without deriving a denominator from the catalog. GitHub counts still depend on the exact run and attempt preview artifact.

## 2026-11-08 - Open portable Allure from completed Studio runs

Use the existing single-file Allure generator with the selected local run's results directory. Keep generated HTML beside the run and expose the latest completed local run with results on restart. For GitHub, use the existing workflow bundle for the exact confirmed run attempt and preserve its access checks. Generation is independent of the recorded test outcome.

## 2026-11-08 - Review retries and cleanup separately

Restore original local run settings only after a recorded clean completion and a matching configured origin. Require the normal guided review before starting another run. Open the existing recovery dialog for local cleanup. Keep branch selection and consent in that dialog. Keep GitHub re-runs on the exact confirmed Actions run page.

## 2026-11-08 - Refresh before a new start after Studio restart

Treat a saved active GitHub snapshot as pending verification. Require exact-run reattachment to observe completion before new starts or local cleanup. Show the cleanup window's process state in Studio and refresh history after it closes. Keep failure and cleanup results in their existing evidence files.

## 2026-11-09 - Place operational cases with their existing screens

Keep the sales list activity review as a curated entry. Use existing business applicability rules for each selected branch and distinguish list filter assertions from follow-up checks on specialized documents.

Add the new Selenium coverage to organized screen and module suites and select each method once in regression. Keep the routine E2E selection at the previous three sales settlement journeys. Restrict additional-tax profit reports to the Restaurant profile with additional tax enabled. Use open stocktaking drafts for quantity and value reports and retain the existing closed-audit branch policy. Treat compiled suite selection and Arabic Allure rendering as local evidence, separate from ERP execution.


## 2026-11-12 — استبعاد مراجعة التنقل بين الصفحات

بقرار صاحب المشروع تُستبعد مراجعة Pagination بسبب التكلفة. فحص زر السابق المتبقي
يُسجل NOT_EXECUTED بواسطة SkipException قبل تجهيز فواتيره. يمكن إعادته بالسطر
-Dtests.pagination.enabled=true. حالات التنقل الكبيرة غير مختارة في XML الحالي.
القالب الاختياري موجود، ونطاق CASE هو الافتراضي. لا تعديل لمسارات Studio حاليًا.

قياس حذف 14 فاتورة مبيعات أكد طلب حذف واحد وقراءتين لكل فاتورة. الوسيط الكلي
9593 مللي ثانية، ووسيط القراءات مجتمعة 1721 مللي ثانية. readConfirmed لا ينتظر
في المسار الناجح. إعادة القراءة محدودة بثلاث محاولات عند أخطاء مؤقتة فقط.
مهلة SQL المنفصلة 250 ثم 500 مللي ثانية عند خطأ SQL 500 معروف.
لا تغيير في منطق الحذف أو تأكيد الملكية أو تأكيد الاختفاء.

تقدير 12 method بفاتورتين لكل منها هو 24 فاتورة مقابل فاتورتين مشتركتين،
أي 220 ثانية حذف تقريبًا بافتراض 10 ثوانٍ للفاتورة. هذا تقدير مشروط بالنطاق
الفعلي للحالات، ولا يشمل زمن الإنشاء أو اختلاف التوازي.


## 2026-11-12 — مراجعة زوج فواتير الاستعراض

المشاركة اختيارية للحالات التي تستعرض فاتورتين في اليوم نفسه. CASE هو الافتراضي.
في المبيعات توجد 15 method موزعة على كلاسين؛ تقدير عدد الفواتير عند تشغيلها
هو 30 في CASE مقابل 4 في CLASS (زوج لكل كلاس)، أي توفير تقديري 260 ثانية
حذف عند افتراض 10 ثوانٍ لكل فاتورة. في المشتريات 6 methods مناسبة؛ التقدير
12 فاتورة في CASE مقابل 2 في CLASS، أي توفير تقديري 100 ثانية حذف.
هذه أرقام تقديرية لا تشمل إنشاء البيانات أو تكلفة guard ولا تمثل قياس رن حي.

يُفعّل الزوج بـ -Dfixture.dataset.scope=class. مفتاح
-Dfixture.dataset.scope=case يوقف مشاركة المشتريات حتى لو كان
fixture.purchase.browse.scope=class. تظل معاملات المورد/العميل والفواتير المالية
للحالات المعدّلة خارج نطاق الزوج، وكذلك PartialCodeFilter والفاتورة الواحدة
وحالات التاريخين. كل كلاس يحتفظ بزوج مستقل ويستخدم guard داخل جسم الحالة.

يفحص guard العدد والمعرفات والملكية وحالة الترحيل، ويحفظ نسخة مستقلة من
مبالغ الفاتورة وتاريخها وبنودها ودفعاتها للتحقق من ثباتها قبل الخطوات وبعدها.
قراءات guard تخص الاستعراض المشترك. منطق حذف البيانات وقراءتا تأكيد الحذف
لم يتغيرا. التحقق الحالي محلي باستخدام API بديل دون ERP أو cleanup خارجي.


## 2026-11-12 — اعتماد عينة المبيعات وتأجيل المشتريات

اعتمد صاحب المشروع عينة واحدة للمبيعات: 15 method في كلاسين بمتصفح هيدلس واحد،
Cloud/Demo، نشاط عام، ضريبة على الصافي، خصم حركة وجرد دوري. عدد الفواتير
المقاس 30 في CASE مقابل 4 في CLASS. الزمن المقاس شامل التنضيف
1168.694694301 ثانية مقابل 752.3936191 ثانية، أي انخفاض 35.6%.
كل الحالات نجحت والتنضيف اكتمل في الجولتين. هذه عينة واحدة ولا تعمم على
الريجريشن أو الأنشطة أو أعداد المتصفحات الأخرى.

المشتريات مؤجلة بقرار صاحب المشروع. لا توجد مقارنة مشتريات معتمدة ولا موافقة
على إضافة مشاركة جديدة لها. يبقى CASE الافتراضي. تظل الشفرة المحلية السابقة
معروضة للمراجعة، ولا يعني وجود خيار CLASS اعتماد تشغيله.
مراجعة الإنشاء عند timeout مسموحة للتشخيص وعرض إصلاح فقط، والتنفيذ ينتظر
موافقة منفصلة. العمل التشغيلي وrecovery متوقفان حسب البند 8 حتى الرد على
تشخيص الإنشاء وحالة السجلات وتقسيم الشجرة المحلية.

## 2026-11-14 — HR in the normal Studio picker

The Studio entry point is shared with ERP. HR package membership, session setup, and serial execution remain independent of ERP branch creation and ERP policy matrices. The runner uses the active branch after login, so the selected account must be a test account with suitable HR permissions. On Studio launches, the HR origin must match the authenticated ERP workspace link; a redirect to another origin is rejected. Keep run-created recovery journals and report an unconfirmed cleanup on pending journals or failed teardown. Live HR qualification on additional tenant environments and automated remote execution were not part of this change.

The user subsequently requested HR as a primary card and coverage inside all four normal levels. Desktop/Studio and GitHub normal level runs now append the appropriate HR stage after ERP cleanup, under the same workspace lock. The selected account is reused for HR. Stopped or cleanup-blocked ERP runs do not start the next stage. HR failure results are retained in Allure and the HR TestNG output. The existing saved ERP issue replay remains scoped to its captured ERP cases.

## 2026-11-15 — HR follows the normal run lifecycle

The user requested the same treatment as the other integrated modules. Desktop, Studio and GitHub now prepare one branch and include HR in the normal success, failure, stop, reporting and cleanup lifecycle. HR verifies the prepared branch before and after entering its workspace. Shared HR fixtures retain serial scheduling. Cross-origin HR journals are displayed by the owned branch ID for review, while the standard cleanup action preserves them for HR recovery.

The user removed the manual Studio login URL field and chose standard module placement for HR. The saved tenant determines the local target. Historical replays retain the original URL comparison to prevent a change of target.

The user clarified that removing the field must preserve URL handling in the run request. An explicit local request URL takes precedence over tenant configuration for every module. The original target remains locked for saved failure replay.

HR startup recovery is limited to one fresh browser attempt after a timeout and runs before any scenario fixtures are created. Dashboard readiness requires the mounted view and authenticated session.

The user specified that recovery must keep the ERP session and click the HR link again. Reopen only when the original ERP window and exactly one newly opened HR window can be identified.

The recorded HR E2E run reopened the tab in both failing class setups and then timed out at workspace entry again. Keep the origin and authentication checks. Capture a sanitized entry classification before changing recovery behavior further.

The recovery click now runs after reloading the original ERP page and checking that its session is authenticated. Clear Chromium HTTP cache when available. Preserve cookies and browser storage.

The next saved run reported an unexpected HR origin before and after recovery. Permit standard same-host HTTPS upgrades and explicitly configured tenant HR origins. Pin the final verified origin and retain ERP branch verification before fixtures. The saved run does not identify the actual destination.

Authorized live verification showed that HR has a separate branch menu and may open its default branch after ERP selects a test branch. Selecting the prepared branch in that menu and reloading did not confirm activation. Keep the existing fixture guard until the test branch can be verified in the HR session.

The follow-up confirmed that a native pointer click activated the exact generated branch name while HR returned a different ID. Use the unique generated branch name to verify activation, pin the HR identity for fixture operations, and retain the ERP identity for branch cleanup.

The subsequent full-run review found 117 dependent skips from one branch activation timeout. Permit one navigation recovery before fixtures, keep exact branch identity guards, and retain the first error if recovery fails. Payroll detail print evidence must be interpreted as an employee block with a labeled total. The table-row assumption generated two false failures.

The authorized complete HR replay encountered a transient Chrome renderer session-creation failure before 16 attachment invocations. Permit one retry for that specific initial local session error. Do not classify it as an application defect. Preserve the full run and match each skipped invocation to its successful recovery replay when reporting consolidated results.

The latest Test Smoke destination differs from its anchor origin by port. Use the observed destination as an explicit local trust setting. After correcting that setting, the HR service still rejects ERP host authentication with HTTP 400. Preserve that rejection and branch guards while obtaining a matching HR deployment or application authentication configuration.


## 2026-11-18 — Stop MIN-PERF-D1 comparison on baseline cleanup failure

Follow the explicit six-run authorization and fail-closed cleanup condition. Fourth run (pre-D1 A2) passed all 12 cases but left four of six stores without confirmed removal and six recovery journals; branch cleanup is RECOVERY_REQUIRED. Preserve exact ownership evidence and original journals, stop the remaining two runs, and make no speedup claim from one complete pair. Do not infer a D1 regression or run recovery from this failure. Detailed exception message was not captured by the temporary adapter; root cause remains unverified. The global source baseline is not advanced.


## 2026-11-18 — Preserve failed timing and recover only exact fourth-run ownership

Apply the new explicit recovery/continuation authorization only to the fourth run and remaining two runs. Existing guarded recovery succeeded; preserve the original failed lifecycle as failed and record recovery separately. Service HTTP 500 is proven from the original journal, but its hidden database inner cause is not. Correct the temporary observer logging without speculative retries, fixture changes or application edits. Continue only after deletion and memory gate confirmation. Final state: six runs executed, all owned branches deleted, two valid paired lifecycle samples; no three-pair speedup conclusion.


## 2026-11-18 — Keep the measured browse-pair sharing scope isolated

SALES-BROWSE-AB-B1 produced three positive paired observations (25.47–31.71% total wall savings) with unchanged pinned B code, 14 versus two browse invoices, successful dataset integrity checks and all six normal cleanups. Prefer the existing opt-in sales browse switch for this measured scope; do not infer full Regression/purchase certification, change defaults or broaden eligibility from this experiment. Resource pauses/host load limit causal claims. Keep Logical Leases deferred; the experiment measures sales fixture sharing and does not establish an additional pool-allocation saving. Preserve prior Smoke recovery evidence and the global analysis baseline.


## 2026-11-18 — Bind the approved sales default to concrete cases

User authorized default class sharing only for the seven measured cases. Use exact concrete class plus method qualification, bound to each fixture instance; do not globally set class scope or expand InvoiceListTestCases/other methods by default. Existing explicit case opt-out and legacy class opt-ins remain. Record policy metadata as sharing version 3 and refuse incompatible v2 replay. Keep purchasing, pagination, worker allocation, locks, ownership and recovery protections unchanged. Verify locally only; benchmark history stays pinned to its old B snapshot and no new live result is inferred.


## 2026-11-18 — Apply explicit resource override to one qualification only

The user instructed disabling the resource blocker for the authorized new-default live round. Pass ResourceProtection false to that run choice, without changing global resource policy or bypassing workspace/data/capacity/cleanup protections. Verify the actual default with no sales/general overrides; preserve exact ten-case scope. Observed ten passes and complete normal cleanup. All seven qualified browse methods resolved to shared class data; the unqualified sales control did not. Purchase resolver stayed case. Record the changed resource setting as a limit on performance comparisons; no broader qualification inferred.


## 2026-11-18 — حدود NON-HR-PERF-D1

تنفيذ التحسينات المثبتة بالعقود فقط: `fixture.master.browse.scope=class` للاستدعاءات الصريحة في سبعة كلاسات قراءة؛ `fixture.purchase.filters.scope=case` افتراضيًا مع `class` اختياري؛ `suite.activityMasters.parallel=false` افتراضيًا مع قائمة سبعة كلاسات فقط عند التفعيل. مفتاح العزل العام `case` يلغي مشاركتي البيانات الجديدتين. لا مشاركة لحساب فرعي أو رصيد صنف أو مستند قابل للتعديل. المخزن الثاني يظل شاهدًا في الاختبارات التي تتحقق من عدم التأثير عليه.

المراجع في E2E مجهزة عبر API بالفعل؛ خطوات المستندات في رحلة UI نفسها لا تُحذف، ولا يُخمن payload للقيد أو الجرد. لا توسيع عام للأقفال ولا حذف لقراءة تأكيد أو سجل استرجاع. إصدار عقد المشاركة 4 يمنع replay مختلف الإعدادات. التأهيل الحي ذو المراحل الثلاث و37 تشغيلًا اقتراح غير منفذ؛ لا يُستنتج تحسن زمني من انخفاض عدد سجلات stub. انظر [تفاصيل التنفيذ](../testing/NON_HR_PERFORMANCE_20261118.md).

## 2026-11-18 — Dismiss the optional feature tour through its own controls

User requested closing the new-feature tour whenever present and proceeding normally when absent. Use the verified ERP-specific Intro.js tooltip and native Next/Close sequence in the existing browser decorator, covering late appearance without changing each Page Object. Do not click generic confirmation buttons, remove DOM overlays, invoke private tour APIs or persist dismissal preferences. Absent-tour handling has no added wait; a stuck visible tour fails after five seconds. Local synthetic contracts passed; current assets were inspected read-only, and no live suite was rerun. Keep original failure evidence and the repository-wide historical analysis baseline.

Follow-up: retained failures demonstrate that checking only before native actions does not cover readiness waits, and native clicks can fail when scroll lock leaves the tour offscreen. Supersede that mechanism with a document-local observer invoking only the verified tooltip's own Next/Close handlers. This narrow scripted interaction is limited to optional test-interfering application chrome; business interactions remain native, generic confirmations remain untouched, and the application's exit handler performs cleanup. No private API, DOM removal or stored opt-out is used. Reinstall after document/context changes; never use a competing WebDriver thread. Permit one retry only for a native click explicitly intercepted by a tour receiver, retaining the original failure if the retry fails. Synthetic real-browser proof covers the previously missed wait-only timing path; existing ERP failures and incomplete cleanup remain historical, unresolved evidence.


## 2026-11-19 — توقف NON-HR-PERF-Q1 عند خط الأساس

المستخدم وافق على خطة 37 تشغيلًا، ثم استثنى حماية الموارد صراحةً لهذه الخطة. طُبق `resourceProtection=false` على اختيار التشغيل فقط، دون تغيير الافتراضي العام أو حواجز السعة والملكية والتنظيف.

أول A فشل في متطلبات فلاتر المشتريات: `saved.get("paid")` أعطى null قبل تحقق UI في الحالات الثمانية. نجحت حالات ضبط الحفظ والعزل والمبيعات والسياسات، واكتمل تنظيف الفرع والمخازن دون معلقات. توقف التأهيل طبقًا لشرط نجاح المرحلة؛ لا بدء B أو الـ36 الباقية. لا تعويض null بصفر أو إضعاف assertion، ولا استنتاج سبب ERP الخلفي أو سرعة من هذه العينة. يلزم توثيق عقد قراءة المدفوع قبل إعادة المقارنة بنسخة ثابتة. [الأدلة والحدود](../testing/NON_HR_PERF_Q1_20261119.md).


## MCP connector — 2026-11-26

Use the repository ApiLoginSession in isolated Java workers, with a Node MCP/OAuth gateway. Keep ERP credentials out of MCP tool arguments. Local Codex and hosted ChatGPT share the HTTP contract. Account/browser state is memory-only, while public OAuth client registrations persist. Use general screen tools initially. Dedicated business-operation tools remain future work.


MCP native-form origin fix (2026-11-26): changed Referrer-Policy from no-referrer to same-origin. Browser form navigation now retains its source origin. Existing Origin and cookie checks are preserved. Local protocol regression checks and an actual in-app browser form submission against a mock ERP worker passed. Real account relinking remains pending.


MCP worker transport repair (2026-11-26): Selenium JSON output was pretty-printed across multiple lines, but the gateway reads line-delimited JSON. Worker replies now use compact JSON and explicit UTF-8. A real Java transport regression test covers success, Arabic/newline content and errors. Safe stage/class diagnostics replace ambiguous login failures. Real Binfares login and authenticated home inspection passed using existing local account configuration. Codex OAuth linking completed successfully. Public ChatGPT hosting remains pending.


Official MCP discovery (2026-11-26): user supplied the vendor connector https://mcp.plugin-soft.com/mcp. Verified OAuth metadata and plugin:read scope. Replaced the local Codex endpoint with the vendor endpoint and stopped the task-created local gateway. Official user account linking is pending. This supersedes the custom gateway approach for reporting. The vendor connector currently advertises read access.


Official MCP OAuth persistence repair (2026-11-26): CLI login success alone did not establish persistence. A fresh app-server reported notLoggedIn and Auth required. Switched the supported global mcp_oauth_credentials_store from default auto to file, completed official OAuth again, and restricted the credential file ACL to the current Windows user and SYSTEM. Fresh independent app-server processes then discovered 29 vendor tools with oAuth status and no discovery error. Direct authenticated company_info and find_customer calls succeeded. OAuth tokens are now stored in a local file, rather than relying on the prior default store. No credential values are recorded in project documentation.

Coverage continuation on 2026-11-27 uses existing independently calculated amounts and known owned controls for date boundaries, store exclusion and exact-limit boundaries. Catalogue and module registrations must include every newly declared method. Source implementation and local contract results remain distinct from live qualification. Do not infer complete program coverage from the new report cases or historical catalogue counts.


## Cloud / Demo coverage checkpoint — 2026-11-29

Current HEAD remains `20688256bbf40d687caa617e54020da33e13865f`; historical baseline unchanged. Catalogue: 1,552 method families / 148 entries. ERP104 and HR18 screen inventories distinguish access, mappings and qualification. Monthly six-case and analytical two-case corrected replays passed with cleanup. Prior monthly filter-caption application-defect classification is withdrawn. Company cleanup is resolved by complete owned-identity absence proof. CarTypes/TaxTypes require user-confirmed CarShowroom; HTTP404 persists in the verified activity and journals remain. Native HR home sidebar expansion is corrected and requalification is pending. See `docs/testing/CLOUD_DEMO_COVERAGE_EXPANSION.md`. Overall expansion remains in progress.


### ERP-only continuation — 2026-11-29

User excluded HR from further work; completed changes/evidence are retained. Transfer acceptance four-case read-only replay passed with complete cleanup. Mediator native form cases passed nine invocations; six browse preparations failed on an accepted DTO whose detail endpoint returns HTTP500. The browse DTO now supplies agreement nature; replay is in progress. Exact list ownership was proven before bounded update/delete recovery, both refused by the same backend null-data failure; journal `1e6798f2-098` and its branch remain retained. No forced cleanup. Three closing-draft cases reuse voucher controls and an isolated IncomeList fixture classification; 19 fixture contracts passed. No closing voucher save is prepared in this increment. Sixteen registered parent routes are empty RouterView containers whose actual form is `/new`; inventory now records this distinction. Baseline unchanged; overall coverage remains incomplete.

## Cost V2 mission checkpoint — 2026-11-30

Local isolated CostCalculationV2 workspace created. Existing purchase/sales fixtures gained explicit COST_V2_TEST- prefix support with unchanged defaults and preserved ownership/recovery guards. Six oracle, seven purchase ownership/recovery and seven sales ownership/recovery contracts passed locally. First actual purchase verified cost10/balance10. Two supplier Accounts remain after cleanup due to used-record rejection and retained credit100; candidate COST-V2-BUG-001 under investigation. A purchase/sale E2E batch is running. Full scope remains incomplete; no baseline advancement or release qualification. Version basis and source hashes are recorded in task checkpoint files.

## 2026-11-30 — Focused V2 scope and evidence
- The corrected mission supersedes the earlier 22 subdivisions and separate-project framing. Preserve work; use one Cost & Stock V2 suite and existing reporting/scenario components.
- User explicitly relayed developer attestation that V2 is active on the designated tenant. No UI activation flag was found. Preserve historical provenance separately.
- User confirmed inventory unit cost for entered100/tax15%: NetBased100, ItemBased100, PriceIncluded86.96 with normal rounding. Do not infer weighted-average intermediate rounding or negative-inward recalculation from this tax example.
- Native disabled purchase Save and unqualified edit-date controls are recorded as restrictions/automation gaps, not confirmed product bugs. Continue independent eligible deletions and other modules without bypassing controls.
- Keep current business failures and cleanup outcomes separate. Machine TestNG success on limited assertions is not full requirement qualification. Persist audit/recovery journals; no balancing/correction ledger writes.
- This continuation uses no Git/GitHub. Source/binary hashes provide scoped traceability; repository-wide baseline and current Git identity are not advanced or assumed equivalent. Local Studio execution is still in progress.


### 2026-12-01 — Cost V2 opening scope extension
Preserved existing cost implementation, raw evidence, journals and original reports. Added the user-requested independent opening paths and 15 traceable scenario families to results.json, existing matrix/report builders and the one focused suite/catalogue group. Native read-only discovery observed Item Master opening quantity/cost and Receiving Voucher opening checkbox. Local opening reference rounds final aggregate totals only; existing exact replay remains unchanged. Historical cascading, internal precision and Cost History remain unresolved and cannot qualify a pass. First native execution failed before login with no business data; target-only retry uses an opt-in Chrome direct-connection argument, default browser configuration unchanged. Analysis baseline not advanced.


### 2026-12-01 — User-approved Cost History functional verification
User states history is database-only and confirms correct returned numbers as sufficient verification. Use stock/cost/historical transaction reconciliation as functional evidence. Do not require DB access or claim direct row/source/duplicate/orphan inspection. This supersedes the earlier direct-history gate; financial recalculation and unaffected-control requirements remain.


### 2026-12-01 — Explicit branch automatic-posting authorization
User permits disabling automatic accounting posting at branch level, re-enabling it or manually posting when a case needs it. Current owned cost branches already require automatic posting=false; no redundant shared-branch change is necessary. Preserve/restore the original flag on any reused branch that is changed. No manual posting/unposting action has been executed in this continuation.


### 2026-12-01 — Valuation includes saved stock
User explicitly confirms cost valuation includes saved inventory without accounting posting. Correctly filtered empty valuation after saved master opening/sale is therefore BUG006, independent of incoming opening-voucher cost BUG005. No manual posting is needed to qualify the requirement and none was performed.


### 2026-12-01 — User confirms Item Master cost lock after transactions
User states Item Master cost modification after subsequent transactions is unsupported. Case04 now expects native prevention/atomic unchanged functional state, not cascading opening-price recalculation. Accepted edits or cost/stock/historical-sale mutation violate this confirmed rule. Scope is Item Master only; Opening Receiving Voucher edit/delete tests remain independently authorized. Canonical manual case updated without deleting original evidence.


### 2026-12-01 — Linked Item Master opening restrictions
User confirms Item Master opening cost modification is unsupported after subsequent movements. Existing case04 now requires native rejection with unchanged stock/unit cost/historical COGS; this does not restrict receiving voucher edits. Cases03/04/05 share one purchase-sale setup per cost policy in the existing suite, no new suite/runner. Nine XML class contexts, six method families,43 planned invocations; runtime coverage remains incomplete. Historical receiving cases08/09/10 executed under both policies: LastPrice inventory20 correct but saved historical COGS0 vs600; Average inventory cost stale6.666667. Native guard implementation local build and18 focused contracts passed; live qualification tracked in Cost V2 handoff. Analysis baseline unchanged; no Git operation.


### 2026-12-01 — Item Master opening temporal semantics confirmed
User states master opening represents the tenant-level beginning of item operation and is unaffected by date. Do not assign fiscal-start or creation-date semantics. Case14 explicit backdated insertion applies to the dated receiving voucher; master has no equivalent date mutation. Case15 compares equivalent initialized quantities/costs with equal subsequent transaction dates; missing master opening calendar date is not a blocking unknown.


### 2026-12-01 — Opening boundary rules confirmed
User confirms negative opening quantities are forbidden; zero quantity with entered cost10 must retain unitcost10; manually entered opening cost rounds to the configured branch decimal places. Discover and record the actual branch setting, apply HALF_UP ordinary rounding, do not assume a fixed precision or change existing calculated-average precision expectations.


## 2026-12-02 — Cost qualification before integration

User direction: prepare cost cases in their own place and domain until ready, following HR. Retain the already pinned Cost V2 target. Move cost-specific Java/suite/catalogue into `CostCalculationV2`, retain Java packages for verified shared fixture access, and provide an opt-in build and standalone Studio launcher. Remove premature general catalogue integration and guard both directions of suite selection. Preserve shared ownership/recovery infrastructure and historical evidence. Default Maven remains independent of cost sources; no new dependency/framework, application change, live operation, CI, commit or push. Coverage and defects remain unresolved according to historical reports; future integration requires readiness.


## 2026-12-02 — Continue isolated cost qualification without replay

User authorized continuation on the separate target. Compare saved evidence/checkpoint hashes first; preserve interrupted run results and distinguish prerequisite/setup failures from numerical defects. Add exact linked-only mode rather than replaying purchase CRUD; validate native request binding even when detail projection omits source ID. Add different-cost warehouse and purchase-transfer-sale coverage, then multi-component manufacturing. Pending decisions need an appropriate fixture; same-branch automatic acceptance does not qualify accept/reject. Keep all guards, financial assertions and recovery records. Block generic scoped-cost History retry until it preserves every selection filter. No general integration, Git/GitHub/CI, production changes or external report delivery.


## 2026-12-02 — Explicit integration hold and live connectivity boundary

User says integration occurs only when they explicitly instruct it; readiness does not authorize integration. Continue only missing exact case/configuration scopes. The completed-lifecycle execution index excludes terminal numerical evidence even if it shows a product defect, while retaining independent cleanup status. Treat unavailable native invoice edits as blocked pending intended-rule clarification. Confirmed frontend/API CORS failure is an environment blocker; never bypass browser security or change the target to make live qualification proceed. Preserve all journals and distinguish pre-fixture login timeouts from product tests.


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

## 2026-12-06 — Preserve passing merge checks
The user requested fixing PR78 checks and making their preservation a project rule. Read-only GitHub evidence showed MERGEABLE/UNSTABLE, not merge conflicts. Preserve the current rules and real coverage instead of raising limits or skipping checks. Historical suite contracts must follow the relocated files; expensive pagination cases excluded by the recorded owner decision stay excluded. New active methods need source-backed Arabic explanations. Use the complete existing offline pipeline before reporting commit/push readiness, with delivery disabled. Distinguish Windows local verification from fresh GitHub/Linux evidence. Formatting-only changes and LF normalization grant no Story approval and change no approved business requirements. Keep baseline a033c5c8; this is a focused infrastructure repair at 6e5735d6 plus local changes. Publication and live execution remain unauthorized.

## 2026-12-06 — Cost GitHub execution and display identity

The user explicitly requested the complete first purchases/units file on GitHub, the existing Cost Studio target/tenant, an English personal display name and Allure. Prepare only that exact Cost path; preserve serial module execution, financial assertions, all three lifecycle tax policies, partial exclusions, malformed-evidence refusal and ownership/cleanup. Use `Mamdouh QA Studio` as presentation identity without changing login, GitHub or OS identity. Scope completion checks to the explicit fresh GitHub run, retaining all historical evidence. Do not dispatch against generic Cloud/Demo secrets. Existing repository instructions still require explicit commit/push authorization; execution approval alone does not publish pending source or unrelated local sales/performance changes.

## 2026-12-06 — Interpret Cost GitHub failures and skips from evidence

Do not classify all90 skipped invocations as application failures: their common cause is the original branch-profile taxPolicy guard after failed per-case restoration. Preserve the guard. Distinguish a native control observed disabled from a verified permanent restriction, and distinguish the actual row-delete click timeout from the stale list-filter wait text. Keep the inclusive receipt23-versus20 financial discrepancy visible even though a later UI action supplied the primary exception. Final run-owned branch deletion and per-scenario restoration are separate outcomes. Follow-up recommendations do not authorize implementation or another live execution.


## 2026-12-06 — Keep the selected Studio tax policy during Cost runs

The user approved separating tax-policy runs instead of changing all3 policies within one purchase lifecycle. Use the selected original branch profile:4 lifecycle rows for the chosen tax, with average/last-price and direct/indirect modes retained. Generic Cost scenarios inherit the selected business fields. Keep the original profile guard; do not bypass native disabled controls or alter cost expectations. A focused replay verified the purchase Delete selector matches exactly1 visible native button, but that button is disabled while the row retains its linked-document badge after confirmed receipt deletion. Preserve this as an application-side UI prohibition pending business/root-cause review. The original inclusive receipt23-versus20 difference remains visible.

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


## 2026-12-07 — Pending purchase saves are unresolved writes

For general Studio run915bb4f2-7d12-45c2-b7b9-c07933be9456, captured pending1/no-response PurchaseOrders and ReturnPurchases writes must remain failed/uncertain. Do not extend waits blindly, resubmit Save, or infer rejection/absence. Branch-menu readiness is repaired with native state-driven interaction; report switching yields to caller readiness before ERP tour instrumentation. Renderer root cause and live repair qualification remain open. This decision changes no business rule or execution authorization. See [focused report](../testing/PURCHASE_STUDIO_TRIAGE_20261207.md).


## 2026-12-07 — Studio choices remain authoritative

Owner explicitly confirmed Studio-supplied branch policies as the run authority. Preserve direct-sales/direct-purchases/cost choices during request reconstruction; retain scope-aware tax expectations and existing policy mismatch guards. Do not adapt a used branch to a recipe. Unknown pending saves block dependency cleanup until settlement/capture is established. Purchase-order zero-quantity applicability remains an owner question; existing assertions and saved evidence remain. See [focused report](../testing/PURCHASE_STUDIO_TRIAGE_20261207.md).


## Cost sales/returns GitHub preparation — 2026-12-07

Owner selected `CostCalculationV2/suites/02-sales-returns-testng.xml`, then authorized local preparation only and explicitly reserved commit/push for themselves. GitHub support now admits exactly the first purchases suite and this second suite. Both require Cloud/Cost with the configured Cost URL; their workflow uses named Cost secrets without generic fallback, compiles the isolated Cost Maven profile and retains run-scoped Cost evidence/reporting. Cost Studio uses the same two-suite allowlist. Other Cost suites remain local-only. User-selected business policies continue through the existing request; module scenarios and their conditional applicability are unchanged. No dispatch, live session, recovery, commit or push was performed. Local validation and hashes are recorded in SYNC_STATE.json; Linux/GitHub execution remains unverified. Historical baseline is unchanged.


## 2026-12-07 — preserve Cost sales/returns failure evidence

Owner requested diagnosis and repairs after GitHub run47832315656, reserving commit/push. Preserve the CV2-137 cost discrepancy (saved3 versus expected10), blocked native document deletion, HTTP500 store deletion and network outage as unresolved original evidence. Repair proven QA defects only: dropped cleanup cause chains and missing authentication-environment classification. Capture native outward edit provenance without changing expected cost or replaying writes. No new live execution, external recovery, application source modification or publication. See [focused triage](../testing/COST_SALES_RETURNS_GITHUB_TRIAGE_20261207.md).


## 2026-12-08 — Restore current Studio classes

Repair generated Studio build and restart before replaying the exact selected sales invoice suite. Do not alter assertions, business settings, concurrency allowlists or infer a Chrome/CDP root cause. Owner authorized replay with owned lifecycle cleanup; no report delivery. Generic unknown launch errors remain a diagnostic limitation.


## 2026-12-08 — Owner stop completed and cleanup timing reviewed

Run d8d040aa-91c1-4d9d-9b8b-2b2456b4fcc3 completed stopped=true/cleaned=true/exitCode1;25 passed,1 failed,2 skipped. All156 recorded fixture removals succeeded. Cumulative recorded guard cost6.301s versus delete dispatch794.194s, reads89.418s and journals0.736s; these overlap nested/parallel measurements and are not wall-time sums. Coverage class final cleanup lasted660.655s. The guard is not the dominant measured bottleneck. Keep ownership/dependency protection; no production changes, new execution or broad recovery. No source fix applied: this review establishes slow per-record deletion and deferred class cleanup, not an independently proven safe performance patch.


## 2026-12-08 — E2E retained evidence triage

Reviewed owner-run6c67e5ef-adc3-44f9-8f0d-aaf23b9177bc with Restaurant/Periodic/NetBased/immediate stock flags verified. First10 invocations fail before downstream journeys: unchanged sales stock, zero customer debt, and supplier-delta timeouts after purchase stock check. Documents persisted as unposted. This does not prove posting is the cause, nor establish10 independent application defects. Preserve assertions and evidence; application rule/affected readback qualification remains needed. No source edit, live replay, stop/recovery command or baseline advance.


## 2026-12-09 — Sales create sheet and original fixture execution

Added13 sales-create method families/45 business invocations, registered in the existing sales invoice/module/Regression suites, with Arabic case descriptions. Reused SalesScenarioTest/SalesTestData, bounded admin-owned operator fixtures, scoped/journaled policy restoration, FinancialWorkflow and native source routes. Original DesktopRunProcess and saved-run replay retain sharing selections; no worker/measured-data allowlist expansion. Documented these obligations in AGENTS.md and AUTOMATION_ARCHITECTURE.md.

Full Demo round38/45 passed; saved-run replay19/24 passed,5 failed,0 broken/skipped. Latest combined40/45 passed; both completions cleaned=true. Retain failures for major-unit min-price500/501, duplicate aggregate stock, operator credit bypass, and unauthorized price-increase attempt saving after reset. Owner explicitly requires the last case to block the whole invoice. Cost-policy cases excluded; unit/native cost readback passed1/3/1.25. See docs/testing/SALES_CREATE_SHEET_COVERAGE.md for authority, evidence, repairs and limitations. Baseline not advanced; HEAD unchanged c841d7f4b1bf71de37c8159bda9f9651485a9b00. No commit/push/CI/report delivery.

Verification: Maven1,701 local contracts passed with0 failure/error/skip; Python9 workflow checks and Node31 passed. Markdown formatting normalized after the test gate; verify rerun skips unchanged tests. Local Windows evidence only; no GitHub/Linux CI claim.


## 2026-12-18 Sales UI scan

Locator uniqueness is per DOM snapshot. Keep manual expectations separate from observed UI states and unexecuted financial scenarios.

## 2026-12-18 Sales verification

Only visible non-positional controls with matching unique signatures in both sessions qualify for the candidate list. Preserve ambiguous matches and failed tests separately.

## 2026-12-18 Sales module review

Retain interrupted runs separately from completed TestNG results. Require owned recovery evidence before resuming. A skipped invocation cannot supersede an earlier execution.


Sales gap v1 counts one scenario per screen, not TestNG methods or invocations. Owner approval required before automation. No recovery or live inspection authorized.


2026-12-19 | Sales v2 remains proposed. Count screen scenarios, not Java methods. No saved-data-only screens inferred. No approval for test execution or implementation.


2026-12-19 | Sales v2 approved for implementation only. No tests may be run until the owner instructs otherwise. Preserve the manual revision hash and keep the new bulk preview methods outside restaurant inheritance.

## 2026-12-19 - Posting automation preparation

Keep ERP-0365 separate. Reuse the independent sales journal test for two cases and existing fixture owners for 27 other cycles. Six inspection cases block submission. No HR or inventory close. Preserve recovery evidence on failed reversal.

## 2026-12-20 - Account posting verification

For three warehouse detail responses without isPosted require source-linked voucher status. After transfer reversal remove its owned source before its canceled voucher, retaining the full cleanup journal. Do not infer a manufacturing pass from HTTP 400.


### 2026-12-20 Concrete review

Measure first execution separately from targeted retries and configuration failures. ERP-1756 verifies status and filtering by code. ERP-1780 resolves the displayed vehicle name and checks the linked plate by ID. Preserve posted inventory history and outstanding journals.


### 2026-12-20 Shared scanner review

Owner classified ERP-1763, ERP-1766 and ERP-1779 as confirmed application defects. Keep assertions intact. Scanner review covers ERP-1756, 1757, 1760, 1764, 1765, 1780, 1782 and 1783. Fixture order, tax calculations and linked vehicle identity remain outside DOM scanning.


### 2026-12-21 Concrete block UI scan

Keep the raw CONCRETE activity and confirmed block flag together. Group block captures separately by route set, then merge the latest compared pairs into the CONCRETE_BLOCK report filter. Exclude interrupted captures.


### 2026-12-22 Block manual coverage

Added ten block cases under a separate activity filter. Reused five reserved IDs and allocated ERP-1788 through ERP-1792. Previous 1448 entries unchanged. HTML and Excel verified. No manual execution.
