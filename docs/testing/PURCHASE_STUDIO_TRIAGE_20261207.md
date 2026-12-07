# Purchase Studio failure triage — 2026-12-07

## Scope and source checkpoint

User requested diagnosis and automation repairs for the 21 skipped cases and three business failures observed in general Studio run `915bb4f2-7d12-45c2-b7b9-c07933be9456`. Target recorded by that run: ordinary Test, PUBLIC, `suites/modules/purchases/all-testng.xml`. This task authorizes local repairs and offline verification; no new live execution, session inspection, recovery, report delivery or publication was performed.

Branch: `codex/verified-migration-20261203`; HEAD before repairs: `e9ad036601a6611afcc83ec9737c27b072059dd6`. Historical analysis baseline `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a` exists and is an ancestor. It is unchanged. Relevant source differs from the historical working-tree manifest; this is a focused review, not repository-wide resynchronization. Existing Cost V2, sales recovery, suite and knowledge edits were preserved.

## Findings from retained evidence

- All 21 skipped `PurchaseInvoiceCoverageTest` cases inherit one `BaseTest.setup` failure. The stack stops at the visible branch-option wait in `BranchSessionSelector`, after the old one-shot Enter on the menu toggle. The evidence establishes missing visible options, not a missing branch or permission defect. Original setup produced no screenshot/DOM attachment, so the exact native menu state cannot be reconstructed.
- `PurchaseLinkedCoverageTest.linkedReturnKeepsOriginalQuantity`: the owned source purchase was saved and read back. The ReturnPurchases capture contains one outgoing attempt, `pending:1`, no resolved saves, no captured service errors and no UI errors at timeout. This is an unresolved write, not proof that the return was rejected or absent.
- `PurchaseEndToEndTest.orderThenInvoiceThenReturnRestoresSupplierAndStock`: the PurchaseOrders capture similarly contains one outgoing attempt, `pending:1`, no save or error response. No repeated Save is justified. Server/network completion and underlying cause remain unknown.
- `PurchaseInvoiceTaxReviewTest.reviewPurchaseInvoice`, print invocation: the owned invoice was persisted with total100/tax15/net115. The terminal renderer timeout occurs in the feature-tour watcher injected by `BrowserSessionHealth.afterCall`, immediately after switching to the report tab, before the caller's report-readiness check. The stack identifies the failing command, not the cause of the renderer stall. No accounting defect is established.

Evidence source: the original run's `allure-results/*-result.json`, their referenced JSON/text attachments, `selection-manifest.json` and `code-fingerprint.json`. Original run data and recovery journals remain unchanged. This was an in-progress run; its later results are outside this fixed 21+3 review scope.

## Repairs and impact

`BranchSessionSelector` now observes the exact visible option and current menu state within one bounded wait. It uses native click to open a closed menu, reacquires replaced elements, and does not close an expanded menu while options hydrate. It tolerates temporary missing controls during hydration and refuses ambiguous visible options/toggles. Exact branch-ID resolution, origin checking, final profile verification and post-selection refresh remain. This shared helper affects ERP class setup, including purchase fixtures; no branch-setting mutation or automatic browser refresh/retry was added.

`BrowserSessionHealth` no longer injects ERP tour JavaScript solely because `TargetLocator.window` returned. The report caller can perform its own readiness check first. Navigation and native interactions retain tour protection, terminal failures still block subsequent commands, and no business action is replayed. This shared change affects report/main-tab switching across ERP modules. It removes unnecessary automation work at the observed failure point; it does not claim to repair a crashed renderer.

No save timeout was increased and no assertion weakened. Existing purchase attempt journaling, ownership checks and uncertain-write reconciliation are reused unchanged. The two pending saves require scoped live evidence or server-side diagnosis to resolve; they remain failed historical outcomes.

## Verification

Focused offline contracts: 30 passed, zero failures/errors/skips. Includes five new branch-menu regressions (delayed options, expanded menu, rerender, ambiguity and missing controls), report-switch instrumentation, existing origin/policy guards, browser terminal protection and committed-invoice timeout adoption. Log: `target/purchase-triage-focused.log`.

Full Windows Maven CI profile passed1680 contracts with zero failures/errors/skips; Spotless passed. Report delivery was disabled. Log: `target/purchase-triage-ci.log`. The workflow Python gate passed34 tests with zero credential/maintainability violations; Node passed31 tests (`target/purchase-triage-node.log`). Build output was isolated under `target/purchase-triage-checks`, preserving the active Studio build and recovery state. Final source hashes are recorded in `general_studio_purchase_triage_20261207` in SYNC_STATE.json. No Linux execution or green GitHub result is claimed. No live retest of these repairs has been performed, and the already-running Studio JVM does not load these source changes automatically.

## Completed-run follow-up and Studio policy authority

The owner requested further repairs and explicitly confirmed that Studio-supplied branch policies must remain authoritative. The original run subsequently completed with63 passed,8 failed and58 skipped invocations; the plan's112 method families are a different counting unit. `round-completion.json` records `cleaned:false`, `exitCode:2`. This is the original, unrepaired live revision; these results do not qualify the new source.

### Purchase write and cleanup repair

Static review found that discount/rejection paths called `puWaitSaveOutcome` and `puSettled` before `capture()`. A pending-response timeout could therefore prevent durable attempt recording. `finishPurchaseCase` also waited for settlement before capturing, and class cleanup proceeded to dependency deletion even if that step failed. A still-running server write can commit after an empty lookup; that lookup does not establish safe dependency deletion.

The existing purchase save wait now accepts an observation callback. Discount/rejection scenarios use the existing guarded `rememberAttempts` path during polling. Teardown captures before window switching/settlement. If the current owned capture is active, or its state is unreadable, failed capture/settlement retains fixtures/journals. An explicitly inactive/unrelated capture keeps the existing durable recovery/cleanup path after a UI-only failure, while still propagating that failure. Existing owned recovery, dependency ordering, financial assertions and save counts are unchanged. Regression cases simulate a late commit after a wait failure, adoption by existing recovery, correct reverse cleanup, and zero dependency deletes while a current write remains unresolved. These are local simulated cases, not external recovery execution.

Case startup also captures and awaits settlement of the preceding case before replacing its marker/page, resetting its document kind or calling fixture recovery/preparation. A failed barrier preserves the previous capture and creates/deletes no further fixture. This closes the same pending-write race at the transition between cases, not just group cleanup.

### Studio policy repair

`BusinessLevelSuitePolicy.selectedBusiness` previously reconstructed a five-argument request, silently defaulting direct-sales/direct-purchases to true and cost policy to PricesAverage. It now retains all three selected values and prefers the active branch-profile scope. The review covers96 combinations of tax, discount, stocktaking, direct modes and cost policy. `PurchaseInvoiceTaxReviewTest` also reads the scoped/selected profile for its provider and expected tax policy. Existing class-setup and per-case guards still verify actual branch policies; a mismatch is not permission to rewrite a used branch. Policy-specific catalogue applicability remains explicit; unsupported recipes are not made passing by changing the selected policy or weakening assertions.

### Remaining evidence and decisions

- Additional setup failures report login transport failure without an HTTP response; the affected cases were not executed.
- Discount cases timed out waiting for a save outcome. The new capture ordering fixes evidence/recovery loss; it does not establish the original request's server result.
- The application persisted an empty return, and a purchase order containing a zero-quantity line. Those are genuine saved-document observations. The owner-confirmed zero-quantity rule in Cost V2 was previously scoped to CV2-205/220; applicability to purchase orders was requested separately. Until answered, the existing rejection expectation remains unchanged.
- The supply-chain supplier-balance assertion timed out after a persisted payment; no complete after-balance evidence proves a numerical or automation cause.
- Store-delete HTTP500 and network/unknown-delete failures retain their original journals. No external cleanup/recovery was attempted here.

The two repair scopes are locally testable. Renderer/server/network root causes and live qualification remain open; no commit, push, remote CI, delivery or new ERP session is implied.

### Follow-up validation checkpoints

Initial focused group:29 passed. The first full follow-up gate ran1684 contracts and found one failure in the unchanged `PurchaseLifecycleCleanupTest`: the first retention implementation unnecessarily prevented known-fixture cleanup when no current capture existed. Production QA logic was narrowed to active/unreadable captures; the original test and assertions were preserved. The final lifecycle/pending-write/policy group passed6 contracts, including all three new journal regressions and the existing two lifecycle contracts. Logs: `target/purchase-triage-followup-ci.log` (retained failed attempt) and `target/purchase-triage-followup-lifecycle-focused.log` (passed correction). Final full-gate evidence is recorded in the focused synchronization entry after completion.

The corrected full gate then passed1684 contracts with zero failures/errors/skips and Spotless passed (`target/purchase-triage-followup-ci-final.log`). One additional transition regression was subsequently added for the startup settlement barrier; the latest complete validation is recorded separately in `target/purchase-triage-transition-ci.log` and SYNC_STATE.json. Original failures and checkpoint logs are preserved.

Final latest-source Windows gate:1685 passed, zero failures/errors/skips; Spotless passed. Python34 passed with zero credential/maintainability violations, Node31 passed. Logs: target/purchase-triage-transition-ci.log, target/purchase-triage-transition-python.log, target/purchase-triage-followup-node.log. No live retest, Linux execution or GitHub CI claim. Reopen the general Studio through its existing launcher before replay so its separate runtime build includes the repairs; no restart or new run was performed here.
