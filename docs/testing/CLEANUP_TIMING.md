# Cleanup timing and safe reductions

## Scope and evidence

Revision 1, 2026-11-06. This measures core ERP fixture-record cleanup through `FixtureCleanup`; it does not change HR lifecycle, fixture sharing, deletion concurrency or recovery policy. The active IntelliJ run retains its loaded code. No browser probe, extra live suite, external cleanup or competing mutating process was started.

The inspected active run contains legacy total-only rows. The read-only snapshot in `target/cleanup-current-run-review.json` has 258 completed record attempts and 875.641 summed seconds at collection time, including 234.236 seconds for eleven stores. These totals are cumulative operation durations across workers, not elapsed wall time. There is no retrospective evidence separating server, network, WebDriver and journals for these rows.

## Recorded phases

New runs write additive fields in their existing `cleanup-record-times.jsonl` evidence:

| Field | Meaning |
| --- | --- |
| `milliseconds` | Entire record removal and journal persistence duration; historical field retained. |
| `startedAt`, `finishedAt`, `threadId` | Identify overlapping intervals without pooling state across workers. |
| `phaseMilliseconds.guard` | Existing branch/profile and origin verification. |
| `phaseMilliseconds.timeoutConfiguration` | Configuring the existing script timeout through WebDriver. |
| `phaseMilliseconds.read` | Browser commands used to read ownership and confirm removal, including their dispatch time. |
| `phaseMilliseconds.delete` | Browser commands used to delete, including their dispatch time. |
| `phaseMilliseconds.otherApi` | Other API actions, for example restoring owned branch settings. |
| `phaseMilliseconds.dispatch.*` | Browser-measured Vue dispatch duration, including application client, network and server. Subset of the corresponding API phase. |
| `phaseMilliseconds.webdriverOverhead` | Measured command time minus dispatch duration for responses with timing. A subset of API time; it is not extra elapsed time. |
| `phaseMilliseconds.accountLock` | Existing serialization wait for account cleanup where that helper applies. |
| `phaseMilliseconds.journal` | Required per-record durable recovery write. |
| `phaseMilliseconds.other` | Remaining local bookkeeping and uninstrumented work. |
| `calls` | Per-action requests and response timing measured/unknown counts. A lost Selenium response is explicitly unknown. |

The browser timer alone cannot separate server processing from network transit. No server-only attribution is made. Reading a deleted customer may need a paginated-list fallback after the known detail-endpoint error; these extra calls stay visible and retain the existing absence proof. Recovery journals are never skipped to improve a timing result.

## Implemented reductions

- GET and DELETE fixture scripts no longer walk the Vue component tree to calculate a create-only branch field. Existing live guards and inline origin/branch rejection remain intact. Creates still resolve and bind the selected branch.
- Basic-data retries reuse the immediately preceding confirmed readback identity, avoiding a duplicate GET before the next delete attempt. ID, ownership and closed/source-linked voucher protection remain checked. This is local to one deletion and does not cache between cases or workers.
- Dealer fixture transport preserves HTTP status from nested response errors, matching the other ERP transports. A real 400/403 no longer becomes status zero and an unnecessary transient retry. The original failure remains visible.

No new shared mutable fixture, parallel deletion or altered cleanup order was introduced. Normal durable progress and unresolved journals remain unchanged. Savings require a subsequent matching live run; no percentage improvement is claimed from local tests.

## Read-only summary

```powershell
python scripts/summarize_cleanup.py target/validation/<run>/cleanup-record-times.jsonl
```

The summary supports old and new evidence. `summedRecordSeconds` is worker time; `measuredCleanupOccupiedSeconds` is the union of timestamped record intervals, excluding gaps and final branch cleanup. Legacy rows report no invented occupied time or phase breakdown. Dispatch subtotals must not be added twice.

## Verification

Focused local Java contracts initially passed 41 cases. Nineteen JavaScript contracts execute the actual eight embedded ERP transport scripts with in-memory stores, including branch binding/rejection, error status and request identity. Three Python summary tests cover legacy evidence, overlap and empty data. Final full local verification is recorded in the project synchronization state. No post-change live comparison has been executed.

## Revision 2: final worker-store cleanup

On 2026-11-06 the completed restaurant Smoke showed three worker pools with two stores each, all successfully removed. Test finalization/report preparation was recorded at 22:50:13 Cairo; pool evidence was finalized at 22:53:02; branch cleanup completed at 22:53:32 and measured 30.596 seconds. The approximately 199-second tail includes pooled resource cleanup and branch removal. These timestamps are lifecycle evidence, not proof that every intervening second was server processing.

Final pool cleanup previously opened one recovery browser and cleaned all pools sequentially. It now uses up to three independent recovery sessions, bounded by the run's selected browser maximum and the number of independent pools. Each session is created, used and closed entirely on its owner thread. The normal test cases, class isolation and shared-store eligibility list are unchanged. Manual exact-journal recovery remains sequential.

Before scheduling, every borrower must be released with empty exact dependency journals. Pools must match one run, workspace, origin, branch and immutable profile. Durable owner records are checked for shared resource identities and references. Uncertain attempts, incomplete owner data, shared resources/references or unexpected owner resource types keep the sequential path. Foreign context, malformed identities and duplicate owners are refused before any cleanup starts. Existing membership changes retain `BranchMutationLock`; account deletion retains its existing serialization. Dependencies inside each pool and store remain sequential.

All started groups finish before success, failure or interruption returns to branch cleanup. Original failures and additional close failures are retained; interruption is restored only after workers settle. Branch deletion remains blocked when cleanup fails. Empty pools do not open recovery browsers. New performance evidence includes `worker-store-finalization` as one wall-duration stage, including recovery sessions. The console states the actual number of cleanup sessions. Report opening timing is unchanged.

Successful record cleanup still persists each removal immediately. It no longer repeats the identical final persist callback; empty recovery and failure paths still persist their final state. No journal or absence check is removed.

This is implemented and locally verified, without a new live run. Actual time savings require repeating the same Smoke settings. A reduction is expected from overlapping independent store-delete waits, but browser startup, account serialization, shared branch updates and server/network contention remain. No fixed improvement percentage is promised.

## Revision 3: post-run conflict correction

The explicitly authorized post-change Smoke on the same target/settings passed all 12 test cases, but final pooled cleanup failed for two stores. Both received HTTP 500 with an entity-save error after approximately 92 seconds per record across retries. Two pools and their branch remain retained. The report opened before those cleanup failures, so its green case results do not prove successful finalization. No recovery was started during this review.

The measured case-planning-to-completion interval changed from 391 to 321 seconds. The final tail changed from 199 to 141 seconds, but the latter failed and did not delete the branch; it is not a successful cleanup speed comparison. IntelliJ elapsed time also included a longer settings-dialog interval in the new launch. Parallel backend store deletion is therefore not qualified by this trial. Concurrent requests are a suspected contributor, not a verified ERP server root cause.

`FixtureRecordDeletion` now holds the existing `BranchMutationLock` monitor throughout Stores ownership verification, deletion/retries and absence readback. This serializes those store deletes with each other and with existing `OwnedBranchStoreMembership.change` operations. Independent reads/item cleanup and separate recovery sessions can continue; account serialization remains unchanged. The new `storeLock` phase records waiting separately. Owner/context checks, retry limits, readback, dependency order and recovery retention remain intact. Direct cleanup paths outside the shared record-deletion helper are not claimed to be covered by this gate.

Two new local scheduling contracts prove that the second store deletion and a branch-link change wait while an item can finish, and that a permission failure preserves its original exception and releases the monitor. The correction has no new live qualification. Early report opening is unchanged; unresolved journals and external data were not modified.

## Revision 4: unit cleanup contention and bounded SQL cooldown

The subsequent same-settings authorized Smoke again passed 12 business cases. One owned Units record exhausted its existing three DELETE attempts with HTTP 500 reporting SQL transient failure/EnableRetryOnFailure. Its 13.064-second interval overlapped two other workers' item cleanup and another unit cleanup. The pending sales journal prevented borrower release, so final pool cleanup never removed any of its six stores. This run does not qualify or reject the store-lock correction; it did not reach those deletes.

All core module Units cleanup paths now use the existing `FixtureRecordDeletion` recipe. A fair JVM-local unit-deletion lock covers the ownership read, DELETE attempts and result verification. Exact ID, generated QA marker and original name/notes are checked; origin/branch guards remain in each module API. Units are not shared between tests or workers. Other entities retain their existing cleanup rules, and independent item cleanup can proceed. This coordinates concurrent Units cleanup; it is not a claim about SQL Server internals or every possible cross-entity contention source.

Within the existing three-attempt limit, recognized HTTP 500 SQL transient/deadlock-victim responses receive at most 250ms and 500ms cooldowns before the already-required result readback. No fourth attempt is added. If the first delete committed, absence ends cleanup without repeating DELETE. Unknown readback still stops deletion and retains evidence. Permissions, validation errors, generic unknown 500 responses and timeouts do not receive this cooldown. Interruption restores its flag, performs no queued unit mutation and preserves recovery state.

New metrics are `unitLock` and `retryBackoff`. Local contracts cover cross-module unit coordination, ownership changes while waiting, independent item progress, interruption, exactly three failed attempts, committed-but-failed responses and targeted cooldown selection. The five custom core cleanup implementations delegate only their Units path to the verified shared recipe; HR is untouched. Source changes do not repair server-side SQL resiliency. Live qualification remains required, and no recovery or external cleanup was started while preparing this correction.
