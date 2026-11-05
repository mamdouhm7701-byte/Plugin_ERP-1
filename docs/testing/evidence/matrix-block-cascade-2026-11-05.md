# Native matrix blocked-round cascade

Follow-up: the user reconfirmed intentional closed-audit retention. Dedicated retained native matrix phases and new date controls are documented in `date-picker-and-audit-retention-2026-11-05.md`; approved history retention is expected behavior, not a cleanup defect. The original run's mixed-branch evidence below is historical.

Scope: current local IntelliJ matrix investigation, HEAD `c8a09a49` plus working-tree changes. This is not a new source-analysis baseline.

## Observed evidence

- PID 31924 was the IntelliJ TestNG process started on November 4 at 23:35 Cairo time. The matrix summary under `target/validation/native-matrix-8e6e450e-c75b-46c5-beaf-cce1963c403d` recorded 72 planned rounds, a prepared first round with unconfirmed cleanup, and subsequent rounds not prepared.
- The associated `target/validation/business-033d6aea-828a-43ef-80d8-7077e1086a55/branch-cleanup.json` recorded `RECOVERY_REQUIRED` and 15 pending journals, including sales, master data, inventory audit and treasury audit. These are not all necessarily disposable: closed audit records require the established retention/recovery policy.
- A thread dump at approximately 08:16 showed Allure serializing configuration failures. Sampled new results were blocked before/after-method configurations rather than actual ERP assertions. Since the process start, 107,786 result JSON files occupied 641,088,103 bytes at the diagnostic snapshot. These are result files, not 107,786 executed manual cases; the count may include concurrent local contract verification artifacts.
- The blocked process was stopped after confirming it was producing the failure cascade. Original results, journals and branch recovery evidence were retained. No external cleanup or new live run was performed.

## Fix

`BusinessMatrixSuiteListener` now implements `IMethodInterceptor`. After a preparation/cleanup blocker, unstarted methods are removed before TestNG schedules their per-case configurations. The existing invocation guard remains as a fallback. The original cleanup protection is preserved; no blocked case is marked successful. Summary evidence includes a bounded original cause and an explicit unstarted-round count. The matrix still finishes unsuccessfully when blocked.

The local contract probe checks a normal two-round sequence and a cleanup failure across 72 synthetic rounds: only the first case and its setup/teardown execute, no per-case skipped outcomes are emitted for later rounds, and the summary identifies the original blocker and 71 unstarted rounds. External ERP records are not touched by these tests.

## Remaining limitation

The application/recovery cause of every retained journal has not been individually re-executed or resolved. Closed audit data cannot be deleted merely to make the matrix green. A full live rerun and recovery require their appropriate execution scope; this fix addresses the framework's blocked-run cascade, not an assertion that the first-round business failures or pending external data are repaired.
