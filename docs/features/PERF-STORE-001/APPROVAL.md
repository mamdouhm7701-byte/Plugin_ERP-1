# PERF-STORE-001 — Approval record

Date opened: 2026-11-01. Feature status: AWAITING_APPROVAL.

## Request provenance

The user asked to continue performance work from the previously measured store setup/cleanup bottleneck. This authorizes the current investigation and concrete review package. It is not recorded as revision-specific approval of a worker-store design that did not yet exist.

## User Story approval — only document gate

| Document | Current revision | SHA-256 | Status | Approver / actual response / time |
| --- | --- | --- | --- | --- |
| [User Story](USER_STORY.md) | r2 | `d1ef43fa460b59ed636298d24edc5025631506d3e4f58c130b4e938f1643a5eb` | PENDING | No revision-specific response received. |
| [Manual Test Cases](MANUAL_TEST_CASES.md) | r2 | `50363d04de2df037c7bc47f33d4f51d4cbdbd0bb4019744ff3d4946a08b8c36e` | NOT REQUIRED | Revision/hash retained for traceability, not approval. |

Approval request to present: **Approve PERF-STORE-001 User Story r2 for its stated scope.**

The latest user instruction requires Story approval only. Material changes to Story behavior, eligibility or scope require a revised Story approval; test-design refinements within existing requirements do not. Do not fill approval evidence from task intent, elapsed time or the general workflow change. The pending Story has not been approved by this policy update.

## Performance-refactor scope

The approved document scope, if granted, must explicitly include the fixture ownership/lifetime refactor described in R01–R12 and the initial six-class eligibility list. No expanded class list, HR change, concurrent deletion, browser reuse, production change, commit or push is included.

Current performance implementation approval: PENDING with User Story r2 above.

## Execution scope and readiness

Status: NOT IMPLEMENTED / NOT EXECUTED. No concrete live execution environment/scope has been authorized by this workflow update.

Record environment, selections, worker count, settings and owned-data cleanup/recovery limits in the Story/user authorization. Once authorized, continue that scope without a second routine approval request. If scope is missing, clarify it before dependent live operations. Delivery is not requested. No tests, browser probes, external writes, cleanup/recovery or CI were performed by this documentation update.

## Change/invalidation history

- r1 opened with an opt-in worker-scope design; class scope remains the default. No previous feature-specific approval exists or has been invalidated.
- 2026-11-01: governance updated to Story-only approval. Story/manual r2 updates governance wording only; requirements, acceptance criteria and test scenarios are unchanged. No approval or execution evidence was created.

## Direct improvement authorization — 2026-11-01

Actual response to the r1 document request: «لا حسن براحتك لكن اما اطلب يوزر استورى فقط لازم موافقتى الاول».

The user authorizes continuation of this routine performance improvement and necessary local verification. Story approval applies when explicitly requested, not automatically to this task. Neither r1 document is relabelled approved. Their prior pending rows are historical and NOT REQUIRED for this task. No live suite, external mutation, report delivery or CI has been started for the feature; the existing IntelliJ run is preserved. Local verification uses an isolated temporary project copy.

## Explicit live task authorization and environment steering — 2026-11-01

The user requested actual results and authorized starting work after stopping any conflicting run: «لا مفيش حاجه شغاله ولو فيه وقف واشتغل انت انا عايز اشوف النتايج بتاعتك». No unrelated process was stopped; the previous active process had already exited. The user then selected Demo Cloud instead of Test: «انت ممكن تشتغل بديمو اسرع واحسن وانا مش محتاج التست دلوقتي». Applied to owned three-case off/on comparison, remaining-class checks, two-worker qualification and exact cleanup/recovery of only the task-created resources. Actual results and incomplete scope are in AUTOMATION_REPORT.md. This records task authorization, not approval of a Story revision or report delivery.

## MIN-PERF-D1 approval and local implementation - 2026-11-17

Approved artifact: MIN-PERF-D1 detailed design in the preceding chat response. Actual user response:

> تمام، موافق على MIN-PERF-D1. نفّذ النطاق ده مع الحفاظ على سلوك المشتريات، وشغّل الاختبارات المحلية المناسبة فقط، من غير تشغيل ERP/HR أو CI أو commit أو push.

This authorizes the stated limited implementation and local contracts. It does not approve the historical pending Story/manual revisions, logical leases, wider sharing, HR optimization or live execution/delivery. Implementation is complete with 123 Java contracts and 28 in-memory transport checks passed, plus TypeScript/UI build. Live qualification remains pending separate scope.

Implementation note: `docs/testing/MIN_PERF_D1.md`, SHA-256 `a62c64cd6a7e1201828c8be9d5f0c85802417e0ee276c7a7f93e65a0d998a473`. This hash identifies the implementation note, not a replacement for the approved chat design. Evidence: `target/min-perf-d1/final-verification.log`, `branch-transport-tests.log`, `fixture-transport-with-window.log`, `ui-build.log`.


## MIN-PERF-D1 live scope and stopped comparison - 2026-11-18

Actual user response: «موافق على النطاق ده على Cloud / Demo بنفس الإعدادات. ابدأ الست تشغيلات ERP Smoke بثلاثة متصفحات، وأكد التنضيف بعد كل تشغيل، ولو التنضيف فشل وقف المقارنة واحفظ الأدلة. من غير HR أو CI أو commit أو push.»

This explicitly supersedes the previous local-only execution boundary for these six sequential ERP Smoke runs. Four runs started in A/B/B/A order. All 48 invocations passed; first three cleanups confirmed. Fourth cleanup required recovery, so the comparison stopped and the last two runs did not start. Recovery was not attempted. See `docs/testing/MIN_PERF_D1.md` and machine-local `target/smoke-ab-d1-20261118-01/result-summary.json`. Historical Story/manual approvals are unchanged.


## Exact recovery and remaining-run authorization - 2026-11-18

Actual user response: «شوف سبب فشل التنضيف وصلحه، ونضف بيانات التشغيل الرابع بس مع الحفاظ على الأدلة، وبعد ما تتأكد كمل التشغيلين الباقيين بنفس الإعدادات، من غير HR أو CI أو commit أو push.»

Exact fourth-run recovery succeeded and branch deletion was confirmed before 05-A/06-B. The user then confirmed closing unused applications after the unchanged memory gate initially declined three workers. Both remaining runs passed all 12 invocations and confirmed normal cleanup. All six branches are deleted; original failure evidence retained. Direct cause was a generic HTTP 500 on store deletion; backend inner cause remains unavailable. The temporary observer now retains full exception chains. No fixture or production code change, broader recovery, replacement run, HR, CI, commit or push. See `docs/testing/MIN_PERF_D1.md` and `target/smoke-ab-d1-20261118-01/final-verification.json`.


## SALES-BROWSE-AB-B1 authorization and execution - 2026-11-18

Actual user response: «تمام، موافق على SALES-BROWSE-AB-B1. ابدأ الست تشغيلات case مقابل class على نفس نسخة B في Cloud / Demo بـ٣ متصفحات، مع ثبات المشتريات وتأكيد التنضيف بعد كل تشغيل. لو التنضيف فشل وقف واحفظ الأدلة. من غير HR أو CI أو commit أو push.» The user subsequently confirmed freeing memory twice and instructed continuation of the same scope.

Executed only C/S/S/C/C/S with the approved seven browse methods, two fixed controls and final profile verification. Sixty passed, all six normal cleanups and branch deletions confirmed; no recovery needed. Three paired total-time savings were 31.71%, 25.47%, 30.51%, with 14 versus two browse invoices and unchanged purchase case resolution. Long resource pause before the final run limits causal/generalized performance conclusions. Approval does not authorize a permanent default change or Logical Leases. Detailed evidence: `docs/testing/MIN_PERF_D1.md`, machine-local `target/sales-browse-ab-b1-20261118-01/final-verification.json`. Historical Story/manual approvals are unchanged.


## Measured-only sales default authorization - 2026-11-18

Actual user response: «تمام، خلّي مشاركة المبيعات class هي الافتراضي للحالات اللي اتقاست بس، مع الحفاظ على سلوك المشتريات، وشغّل الاختبارات المحلية المناسبة فقط. من غير تشغيل حي أو HR أو CI أو commit أو push.»

Implemented qualified default for the exact seven measured methods on Invoice.SalesListCoverageTest, with case fallback elsewhere and explicit case opt-out. Studio's existing local switch defaults on for this policy. Saved sharing semantics use version 3 with qualification metadata; v2 replay is refused. Purchase resolver, fixture recipes, allocation and recovery protections remain unchanged. Final local result: 95 Java tests passed, TypeScript/UI build and scoped format passed. No new live execution, HR, CI, commit or push. Historical Story/manual approvals and pinned B benchmark evidence are unchanged. See `docs/testing/MIN_PERF_D1.md` and `target/measured-sales-default/result-summary.json`.


## Measured-default live qualification authorization - 2026-11-18

Actual user response: «تمام، شغّل جولة تحقق حي على Cloud / Demo بالافتراضي الجديد، بنفس نطاق المقارنة و٣ متصفحات، مع تأكيد ثبات المشتريات والتنضيف. لو التنضيف فشل وقف واحفظ الأدلة. من غير HR أو CI أو commit أو push.» Subsequent resource override: «وقف منع الموارد ده اشتغل عادي».

Executed one round with ResourceProtection false only for that run, retaining all ownership, workspace locking, capacity and cleanup safeguards. Ten invocations passed, actual default measured policy reused two invoice IDs across seven qualified methods, unqualified sales control remained unshared and purchase case resolver/save control passed. Four shared worker stores and the owned branch were confirmed deleted, no pending journals or recovery. This supersedes the previous live-not-executed status only for this exact scope. No global resource-policy change, HR, CI, commit or push. Evidence: `target/measured-sales-default-live-20261118-01/final-verification.json`.
