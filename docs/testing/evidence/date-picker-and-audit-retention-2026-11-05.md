# Date picker migration and intentional audit retention

Source: HEAD `c8a09a49` plus current working tree. Historical source baseline remains unchanged. This update supersedes treating approved inventory/treasury history retention as a cleanup defect.

## Intentional audit retention

The user reconfirmed that closed inventory audit and treasury handover records must remain in a dedicated branch. Native all-combinations planning now separates the exact treasury handover/ledger and closed shortage/overflow adjustment classes from temporary-branch cases. The union of selected methods is preserved, and no method repeats on the same business configuration.

`AuditBranchRetention` records `RETAINED_AUDIT` without deleting the branch or its journals. It requires a registry-verified owned branch explicitly marked with purpose `AUDIT`; ordinary branch deletion remains unchanged. Unexpected sales/product/other recovery journals still block completion. Draft stocktaking cases remain on the existing cleanup lifecycle.

Audit branch identity is stable across repeated runs of the same origin, business policies and hashed tenant/user scope. Actual branch/profile settings are read back and verified before reuse; a branch with transactions is never forcibly changed to another policy. Different immutable policy combinations may therefore need separate retained branches. Existing subscription capacity guards remain active. The matrix still has 72 business configurations, potentially split into additional temporary/audit execution phases. This is not a promise that a tenant with fewer available branch slots can complete all retained policy combinations.

Integration scope in this update: native `BusinessMatrixSuiteListener` / all-combinations entry. Other existing entry points retain their current lifecycle; do not infer that they now isolate audit cases merely from sharing the date helper. The old mixed branch and its recovery evidence remain untouched. No retained branch was newly created or externally cleaned during verification.

## Observed date component

Read-only browser probes used the target of the stopped local run with the existing configured login; no private target or credentials are recorded here. Invoice/purchase lists now show a single range component labelled `الفترة`, with `.app-date-picker--range`, a visible value, navigation buttons and current-month day buttons. Invoice creation uses single `.app-date-picker` fields within named/labelled `fieldset.app-date-picker-group` controls. Legacy Bootstrap input/date-picker selectors are absent on these observed screens.

`AppDatePicker` selects days through visible controls, scopes navigation to the intended calendar, preserves the other range endpoint, verifies the displayed dates and waits for loading overlays before clicking. It does not set Vue data or write hidden inputs. `DocumentDates` now parses displayed Arabic month names and Arabic digits strictly. Existing legacy date behavior remains available when the new component is absent.

Shared integration covers form typing, ordinary page date entry, sales/purchase list fixture dates and filters, report range/single-date controls, route visit date reading, and conditional HR calendar/form compatibility. HR compatibility is source/local-test evidence only; no live HR session was opened.

## Verification

- `target/matrix-and-date-full-verify.log`: BUILD SUCCESS, 1,458 local CI tests, zero failures/errors/skips, including matrix interception/retention and date contracts. Formatting checks pass.
- Synthetic 72-round cleanup-block probe verifies no later case configurations or data providers execute, no artificial per-case skips are produced, and the original blocker remains in summary evidence.
- `target/date-component-ui-_invoice-list.json` and `target/date-component-ui-_purch-invoice-list.json`: UI selection spanning months, preserving the other endpoint, same-day range and restoration of the prior range passed.
- `target/date-component-ui-_invoice_new.json`: selecting a single invoice date passed; the invoice was not saved.
- `target/date-component-report-ui.json`: the existing report page's from/to methods selected the new range and matched both displayed endpoints. This verifies controls, not report data correctness.
- Existing recovery guards, method coverage and the 400-line maintainability policy were preserved. No full live suite was rerun after these changes.

## Review report

`target/matrix-review-20261105-final/allure-report` is a separate generated/opened report of the actual first-round evidence. Original `allure-results` and all recovery journals remain intact. Thread identity and first-round cleanup timestamp bound the selection; 106,332 blocked-invocation cascade results and 75 post-block data-provider failures are omitted from this review copy, with counts recorded in `review-summary.json`. No genuine first-round failure is changed to a pass.

Review-copy Allure statistics: 1,105 passed, 53 failed, 215 broken, 6 skipped. These are Allure entries, including configuration-related outcomes; they are not a certified count of distinct manual cases or distinct application bugs. The title explicitly marks the matrix incomplete. Historical failures remain historical until their actual cases are rerun.
