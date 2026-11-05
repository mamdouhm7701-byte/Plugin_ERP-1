# Date picker compatibility correction

## Scope and evidence

Reviewed branch `TestCodeex`, HEAD `c8a09a491af9ef95dd7ec6075a5d2a9362484c82`, including relevant existing local date migration changes. Historical baseline `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a` remains an ancestor; manifest fingerprints differ for the impacted pages. Staged changes were empty. The historical broad analysis baseline has not been advanced.

Failure evidence is from local Allure results written on 2026-11-05 after 09:48, including failed-case replays. These are historical observations, not a new run or the final status of the active run. Examples include customer/supplier entry and edit, voucher date readback, debt-aging reports and the reversed invoice date-range case.

Failure screenshots show the dealer's new single date field and the debt-aging report's `... - <end date>` range. Public unauthenticated frontend assets were read without an ERP session or data writes. The published component confirms two-click range selection, automatic ordering of reversed clicks and a temporary draft display with `...`. The dealer's date is explicitly named `date`. Debt aging now renders a range bound to `selectedItem.fromDate` and `selectedItem.toDate`; its initial model has only `toDate`.

## Changes

- Legacy placeholder selectors recognize the named new single date field before ordinary typing. If it is absent or hidden, the original input-entry path remains unchanged.
- Voucher date readback/validity, stock document date readback, and financial date entry/fiscal-year validation support the new field while retaining legacy paths. New field validity includes visible validation messages. Ambiguous or malformed modern fields never fall back to an unrelated old value.
- Partial ranges preserve missing endpoints explicitly. An already-correct end-only value requires no interaction. The helper never invents a missing date. Complete selection waits through transient draft display.
- Debt-aging scenarios explicitly select a period from the earliest invoice created by that scenario through its as-of date on the new UI. This includes every owned invoice used in existing expected totals and age buckets. Both submitted endpoints are asserted. On the old UI, they still select only the end date. Existing amount, group exclusion, payment-allocation and bucket assertions remain.
- The reversed invoice-range case clicks later then earlier on the new component, verifies displayed normalized endpoints and requires the owned invoice in the filtered result. The old component retains its original invalid-input/empty-result-or-validation checks. Ordinary range setters still reject unintended reversed arguments.

## Verification and limits

Offline contracts cover legacy routing, coexistence/hidden markup, ambiguous/invalid values, placeholder selectors, endpoint preservation across months, partial ranges, same-day selection, reverse-click ordering, delayed rendering, visible validity errors and ordinary text fields. A separate report contract verifies the legacy end-only flow. Both classes are included in local CI.

No new live ERP suite, authenticated browser probe, external cleanup, email or GitHub workflow was started. The existing IntelliJ process and its compiled class directories were left untouched. Verification uses isolated `target/date-compatibility-build`; affected live scenarios still need rerunning to certify application behavior after this source change.

Logs: `target/date-compatibility-focused.log`, `target/date-compatibility-verify.log`, `target/date-compatibility-format.log`. Final results are recorded in `docs/project/SYNC_STATE.json` after completion.
