# Filter and draft corrections

## Review scope

Source HEAD remains `c8a09a491af9ef95dd7ec6075a5d2a9362484c82` on `TestCodeex`, with previously analyzed local date/desktop changes preserved. Historical baseline `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a` is not advanced. This is an incremental review of current failure evidence, impacted filter/report POMs, draft fixtures and their callers. Unrelated feature documents and local changes remain untouched.

Evidence comes from accumulated Allure results written after 09:48 on 2026-11-05, including replays; the inspection snapshot's latest result was written at 12:39. Counts in that directory mix test/configuration outcomes and are not distinct defect counts. Existing screenshots and public, unauthenticated frontend assets were inspected. No new authenticated ERP session or data mutation was performed.

## Confirmed automation corrections

- Report cases using `text(label, dateTime)` still targeted removed text inputs. New range controls now receive the exact calendar day when the requested time is the start/end of that day. Arbitrary intraday times are rejected rather than silently truncated. Visible dates are registered for the existing before-report verification. Old date-time inputs keep their exact original entry/readback path.
- Invoice sorting requested `التاريخ`, while the visible column is `تاريخ الحركة`. The previous substring matcher could select an empty action header because every string contains an empty string. Matching now ignores empty/hidden headers, resolves the known date alias, prefers exact matches and rejects ambiguity. Numeric codes and localized dates are compared numerically/chronologically instead of lexically. Existing row identity assertions remain.
- The observed page-size list includes 15, 25, 50, 100 and 500, matching the published application defaults. The outdated expectation and page-size coverage now include 15.
- Sales/purchase draft calculations previously required two existing items while opening an empty branch form without a selected owned store/counterparty. Both classes now reuse their established scenario bases, owned API fixtures, native item selection, capture and group cleanup. The supplier used for the VAT draft is explicitly taxable. The independent totals and branch-policy requirements remain unchanged; documents are still not saved.
- Invalid-login testing now creates an unknown account name in the valid reference account's company namespace using the existing `LoginUsernames` utility. The old email-shaped value caused a username-format error before unknown-user authentication was tested. The expected rejection message remains strict/configurable, and no real user's password is guessed.

## Findings deliberately not hidden

- Partial code filtering returned no rows for a prefix in the screenshot. The published client sends `Code` directly, without a substring search operator. This does not establish whether substring support is an intended requirement; the existing assertion remains unchanged pending contract clarification or focused live verification.
- The monthly-sales conflicting-agent case verified the outgoing agent ID but still showed an excluded customer's data. Its exclusion assertion remains intact; no automation correction is claimed for the report result.
- Purchase-report setup requested an untaxable item but read it back as taxable. The fixture/persistence mismatch remains visible, with its original assertion preserved.
- Three concrete reservation report cases were included in the existing replay with a Public activity setting. Their activity guards remain intact. This patch does not silently skip them, change a transaction-bearing branch's policy, or claim qualification under the wrong activity.
- Network failures, report-loading failures and previously registered accounting/application failures retain their original evidence. No blanket retries, timeouts, assertion suppression or deletion of recovery state were introduced.

## Verification boundary

Focused local contracts: 29 passed, zero failures/errors/skips, `target/filter-fixes-focused.log`. New tests cover header identity/ambiguity, chronological/numeric ordering, modern date routing, exact legacy date-time behavior and rejection of unsupported time truncation. The grid contracts were added to the existing local CI suite.

Full isolated verification uses `target/filter-fixes-build` and `target/filter-fixes-final-verify.log`; final results are recorded in `docs/project/SYNC_STATE.json`. No live ERP suite, cleanup/recovery, email, commit, push or GitHub workflow was started. The existing IntelliJ run and its compiled class directories were preserved. Changes require a new run; the active process continues using its previously loaded code. Local success does not certify the live draft/report scenarios after this change.
