# Cost & Stock V2 — Focused Execution Plan (revision 2)

Latest user scope — 2026-12-02: prepare cases on ordinary Test port15055. Keep the cost workspace isolated. `target.json` pins preparation mode without a V2 qualification claim. The verification target will be chosen after the developer change is deployed; no integration until explicit user instruction. The manual preparation revision contains248 IDs (81 conditional) in `manual-cases.json` and `MANUAL_TEST_CASES.html`. Historical execution plans and outcomes below retain their original target/revision.

Current layout correction, 2026-12-02: prepare and qualify in the isolated workspace described in `README.md`. General Studio integration is deferred until readiness. Use `Start-CostV2-Studio.cmd`; canonical suite and Java sources are local to this directory. Historical execution entries below remain dated evidence.

Current continuation, 2026-12-02: preserve the interrupted old run's partial evidence without replaying its completed checkpoints. Qualify CV2-032 (destination with existing different cost) and CV2-054 (purchase-transfer-sale) under both policies in the same isolated suite. The suite now has 22 contexts, six distinct test classes and nine method families. Pending accept/reject cases CV2-033/034/036 require a suitable pending-transfer fixture; same-branch automatic acceptance cannot qualify them, so that prepared method is not selected. The failed prerequisite batch and retained owned cleanup remain separate from product-cost defects. General ERP/HR integration remains deferred.

Corrected mission dated 2026-11-30 supersedes the historical sixteen-stage plan and 22-subdivision requirement. Preserve existing source, reports, original attempts and recovery journals. No Git/GitHub, CI, application changes, unrelated regression or shared setting changes.

## 1. Review and Discover — in progress
Reuse the current oracle, purchase/sale smoke, owned fixtures, branch lifecycle, discovery and reporting. Previous evidence: 20 local passing invocations; three unique live IDs across five executions; sale-cost defect, partial branch protection qualification and incomplete cleanup. V2 activation was confirmed by developer attestation explicitly relayed by the user; no UI flag was found. Discover actual configurations and valid cost/stock combinations; preserve unresolved rounding, negative inward and same-date ordering questions.

## 2. Implement and Execute Incrementally — in progress; activation confirmed by developer attestation
Run focused ownership and branch contracts before owned branch creation. Work sequentially in small module batches using existing page/fixture APIs: purchase and receiving; sales and returns; manufacturing; stocktaking; transfers and acceptance; concrete; limited item/branch checks. Check create/update/delete, historical edits/deletes, added/removed/unchanged items, exact independent cost/stock expectations and history. Preserve known failures; separate cleanup outcomes. Retained financial/warehouse records are blockers for their cleanup only, not permission for corrective ledger entries.

## 3. Complete Coverage and Studio Integration — pending
Use parameterized valid combinations of PricesAverage/LastPrice, NetBased/ItemBased/PriceIncluded, direct/indirect modes and relevant activities. Do not multiply irrelevant dimensions or omit impactful combinations. Record exclusions and unconfirmed applicability. Reuse one independent Studio suite named Cost & Stock V2; no 22 runners. Verify linked flows and reconciliation through existing reports. Actual Studio execution must be evidenced independently of compilation.

## 4. Final Verification — pending
Map corrected A–L requirements to actual executions, audit remaining feasible gaps and run the focused suite. Reuse Arabic business reports with numbered manual steps, actual data, before/after values, independent arithmetic and differences. Keep diagnostics separate. Report unique cases versus parameterized executions, Passed/Failed/Blocked/Not Executed, cleanup and risks. NO GO while critical cost/stock defects or coverage gaps remain.

## Coverage gaps at continuation
Purchase lifecycle beyond create; indirect receiving/no duplication; opening/regular receiving; manufacturing and dated component costs; surplus/shortage/mixed stocktaking; transfer pending/acceptance/rejection/cancellation; dated/negative sales; free/linked and finished-goods returns; concrete deletion; item edits; native branch back/reopen; Cost History and cross-report reconciliation; Last Price/tax/mode/activity combinations; Studio discovery/execution. Existing 52 scenario families remain drafts, not completed coverage.

## Scope decisions
Legacy excluded. Full ERP, permissions, UI design and performance excluded. Branches restricted to reported locked-field navigation defect. Additional transactions restricted to actual cost/stock impact. Ambiguous “العكس”, rounding and chronological tie rules remain open; do not invent expected results. Business documentation and source evidence remain distinct.

## Incremental opening coverage — 2026-12-01
Reuse one existing suite and the dedicated group Opening Balance & Cost Initialization. Traceability: COST-V2-OPEN-01 through 15 to COST-V2-OPEN-REQ-01 through 15 in results.json. Qualify each path independently, then comparisons, combination, warehouse/UOM/backdating and boundary/duplicate-save risks. Before/after every movement record stock, cost, historical source/cost, COGS, valuation and unaffected controls. Historical edits/deletes require an approved support rule; atomic rejection must have unchanged snapshots. Current live opening coverage: zero; local oracle baseline validated separately. No Legacy tests.


### 2026-12-01 — Linked Item Master opening restrictions
User confirms Item Master opening cost modification is unsupported after subsequent movements. Existing case04 now requires native rejection with unchanged stock/unit cost/historical COGS; this does not restrict receiving voucher edits. Cases03/04/05 share one purchase-sale setup per cost policy in the existing suite, no new suite/runner. Nine XML class contexts, six method families,43 planned invocations; runtime coverage remains incomplete. Historical receiving cases08/09/10 executed under both policies: LastPrice inventory20 correct but saved historical COGS0 vs600; Average inventory cost stale6.666667. Native guard implementation local build and18 focused contracts passed; live qualification tracked in Cost V2 handoff. Analysis baseline unchanged; no Git operation.

## Opening and stocktaking execution update
The focused XML currently contains 17 class contexts and 59 planned parameterized invocations. The separate 59-pass local verification measures contracts only. Finish both cost policies for master/voucher multiwarehouse, normalized purchase/sale in alternative units, and zero/negative/precision/duplicate saves. Include evidence for every saved warehouse balance and historical sale cost. A navigation failure before fixture creation is an environment/setup attempt. Retry only the missed context.
For stocktaking, use the verified native close dialog from the existing adjustment workflow. Compare 1000 units at cost 80 before draft, after draft edit, and after closing each count. Test 1005/1000, 997/1000, 1000/1000, and 1005/997 in owned warehouses, reconciling generated surplus and shortage per item. Preserve closed audit documents and their dependencies.

## 2026-12-02 - 248-case baseline and business execution
Use CV2-001 through CV2-248 from the supplied PDF. Opening cases CV2-234 through CV2-248 consume 15 of those 248 slots. Prioritize missing purchase/receiving combinations, manufacturing, count closure, transfers with acceptance, compound journeys and historical CRUD. Count each base ID once regardless of configurations/retries. Keep automatic-posting changes confined to owned branches. Update existing reports at batch completion. The canonical Studio suite now includes four count patterns per cost policy. Reserve screenshots for exceptions and use one incremental result per live lifecycle.


## 2026-12-02 — Ordinary Test missing-case automation continuation

User authorized continuing missing cost automation on ordinary Test, preserving isolation and deferring integration until explicitly instructed. Added15 method families covering26 previously unmapped IDs, plus source-based reuse for CV2-126/155 without duplicate methods. Canonical suite45 contexts/31 families. This is partial automation preparation, not complete248-case implementation. Existing manual/historical execution statuses remain unchanged; new records separate preparation from qualification.

New native recipes cover middle-purchase edit/deletion, independent purchase lines, unsaved edits, recreated purchase identity, duplicate Save, two-purchase sale, entire-balance sale, linked return limits, non-stock quotations/orders, metadata edits, independent exchange/damage and historical cost, entered-price100 tax examples/rounding, and historical/compound/prior-balance manufacturing. Existing module Page Objects, owned fixtures, reverse-dependency cleanup and recovery journals are reused. Each ID/policy has a terminal evidence checkpoint; blocked native actions do not count as successful business mutations.

48 offline contracts passed (target/cost-gap-final-local-20261202.log). Live round cb090d57-e0e9-4185-aaec-7db93b0b78f7: CV2-088 passed under both policies with confirmed cleanup. CV2-092 Average stock0/COGS200 matched; branch cleanup was blocked by historical2346 journal1deb7000-491 with the same branch ID as the new15055 branch. LastPrice was skipped before opening. Historical journal remains untouched. A conservative Cost-only foreign-origin journal filter is under verification, retaining unknown/nested/profile/HR records as blockers; exact branch recovery must first prove the historical record identities absent on ordinary Test. Task remains active; no V2 qualification or integration claim.

CV2-052 arithmetic corrected from700/30 to800/30 (100+400+300). Manual revisionr2 records the correction; no approval is inferred. Global repository baseline remainsa033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a; last observed HEAD6b70fe100c416bf90499616958cef8e3afb51045.
