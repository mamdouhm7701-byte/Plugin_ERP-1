# Project overview

Current local workspace verified on2026-12-03: `G:\مشاريعى\Plugin_ERP`. The former Desktop checkout is retained as a recovery source. Source backup `ef891df6` is on GitHub; unified migration work uses `codex/verified-migration-20261203`. 125,419 missing local files and60 links were restored, with all64 source links checked. 70 cost contracts,3 desktop contracts and5 report/failure contracts passed locally; fresh isolated preparation passed without ERP login or writes. Historical baseline is unchanged.

Knowledge base version: 1.2.2. Initial source analysis: 2026-11-01 (Africa/Cairo), branch `TestCodeex`, baseline commit `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a` plus the then-analyzed local HR changes. This is the repository-wide analysis baseline. Later focused work and evidence are recorded separately in [SYNC_STATE.json](SYNC_STATE.json).

Latest focused coverage checkpoint: 2026-11-30 on `TestCodeex` at `4b2848231d1565c38acb55af9689f9e0e3268c4d`, with preserved local changes. Approved Cloud / Demo full-screen expansion is active, ERP only. Latest generated catalogue: 1,600 method families (1,446 ERP + 154 preserved HR), 161 entries. These are source counts, not live passes. Current working-tree catalogue on 2026-12-16 at `9cc0ad07`: 1,673 method families (1,519 ERP + 154 HR), 182 entries. New dashboard, transfer, permission, kitchen-board, kitchen identity/search, concrete-dashboard quantity/customer-switch, Concrete block-system and CarShowroom column/catalogue cases are prepared and not live-qualified. Subscription readback passed five invocations and unconfigured SnaPos readback passed three, both with confirmed cleanup. All six scoped POS/restaurant bulk families now have successful evidence across exact/inclusive runs and one-case empty-result replays. Restaurant dashboard passed two independent financial/period cases with cleanup. Home sales remained0 for an unposted saved345 invoice within the correct year, including after native refresh; the user confirmed immediate inclusion on save, so this remains HOME-DASHBOARD-SALES-001. Its later exact store/branch recovery succeeded; original failed-run outcomes are preserved. See [continuation handover](COVERAGE_EXPANSION_HANDOVER.md).

Fresh ERP observation groups 233 route definitions into 104 screen families. Corrected monthly sales replay passed six cases; analytical stock KPI replay passed two. Branch settings, company/loyalty readback, sales/purchase dashboards, normal stock reports, credit/threshold boundaries and purchase list qualification have successful scoped evidence and cleanup. Final HR home navigation replay passed both cases with confirmed cleanup. User subsequently excluded HR from remaining expansion; the active scope is ERP only. CarTypes/TaxTypes are scoped to the user-confirmed CarShowroom activity; their endpoints still return 404 in that verified context, with recovery evidence preserved. Follow [expansion progress](../testing/CLOUD_DEMO_COVERAGE_EXPANSION.md) and [current inventory](../testing/evidence/cloud-demo-screen-inventory-2026-11-27.json). Overall coverage remains incomplete; the historical analysis baseline is unchanged.

User language preference: User Stories and Manual Test Cases are written in professional Arabic, including requirements, acceptance criteria, execution steps and expected results. Other technical documentation, code and identifiers remain in English; discussion is in Egyptian Arabic. See [AGENTS.md](../../AGENTS.md) and the [feature workflow](../features/README.md).

Review presentation: default to a short Arabic Story in chat, familiar words and a simple screen/modal. Keep detailed technical checks as developer references. Long PDFs and large review packages are useful only when the task needs them; the SALES-IMPORT-001 r1 PDF is historical and superseded by the compact r2 Story.

Sales template correction: the rejected r1 workbook is historical only. A three-sheet r2 source-mapped review draft is available through the feature README/EXCEL_SCHEMA; price-list/due-date/payment bindings still need application-contract verification. This is preparation, not live import readiness. Story r2 remains pending.

## What this repository is

For requested review-first work, present a concise Arabic Story, then inspect the current screen after Story approval and present UI/UX for approval, then present Arabic Manual Test Cases for approval before automation preparation. Confirm the necessary live access before screen inspection. Routine authorized fixes proceed autonomously. Reusable entry prompt: [ERP_PARTNER_PROMPT.md](ERP_PARTNER_PROMPT.md).

UI/UX and product design are part of the partner's responsibilities for user-facing work. Present a revisioned design after Story approval and inspection of the current screen. Review the design before preparing manual cases. [UI_UX_DESIGN_STANDARDS.md](UI_UX_DESIGN_STANDARDS.md)

Plugin ERP is an automated QA client for an external ERP application, with an additional HR workspace. Java source under `src/main` contains test infrastructure, browser Page Objects, calculation oracles and reporting; it is not evidence of the ERP server's implementation. Maven identifies the artifact as `org.example:POM:1.0-SNAPSHOT`, targets Java 21, and integrates Selenium, TestNG, REST Assured and Allure. Sources: [pom.xml](../../pom.xml), [BaseTest](../../src/test/java/Plugin_ERP/Tests/LoginTest/BaseTest.java), [HrBaseTest](../../src/test/java/HumanResourcesTest/HrBaseTest.java).

## Application architecture reference

The user-supplied `Plugin_ERP_Prompt (2).md` (reviewed 2026-11-14) describes a .NET 9 modular backend, Vue 2.7/Vuex frontend and SQL Server/SSDT data layer. It describes shared sales transaction logic across backend handlers and frontend mixins, branch activity settings and module boundaries. Use the summary as a discovery map alongside the Java QA repository and business knowledge. Confirm exact screen behavior, fields, permissions and calculations from the relevant application source or authorized observation.

## Knowledge navigation

| Question | Read |
| --- | --- |
| Structure, evidence labels and future synchronization | [ARCHITECTURE.md](ARCHITECTURE.md) |
| Modules, entities, permissions and dependencies | [MODULE_MAP.md](MODULE_MAP.md) |
| Existing expectations and uncertain business rules | [BUSINESS_RULES.md](BUSINESS_RULES.md) |
| Browser, POM, fixture, runner and reporting flow | [AUTOMATION_ARCHITECTURE.md](AUTOMATION_ARCHITECTURE.md) |
| Coding and automation constraints | [AUTOMATION_STANDARDS.md](AUTOMATION_STANDARDS.md) |
| UI/UX review, product/visual design, RTL and design handoff | [UI_UX_DESIGN_STANDARDS.md](UI_UX_DESIGN_STANDARDS.md) |
| Verified reusable components and locations | [REUSABLE_COMPONENTS.md](REUSABLE_COMPONENTS.md) |
| Coverage and evidence limitations | [TEST_COVERAGE.md](TEST_COVERAGE.md) |
| Declared dependencies, configuration and tooling | [DEPENDENCIES.md](DEPENDENCIES.md) |
| Decisions, risks and unresolved questions | [DECISION_LOG.md](DECISION_LOG.md) |
| Documentation changes and baseline | [CHANGELOG.md](CHANGELOG.md), [SYNC_STATE.json](SYNC_STATE.json) |
| Feature deliverables and mandatory gates | [Feature workflow](../features/README.md), [AGENTS.md](../../AGENTS.md) |

## Initial findings

- Static inventory found 296 main Java files and 570 test Java files. Many test-side files are fixture, orchestration or assertion helpers, not test classes. The companion [source manifest](SOURCE_BASELINE.json) records hashes, Java type relationships, imports and annotation counts for incremental review.
- Core domains include master data, products, dealers, warehouse movements, purchasing, sales, financial movements, journals/accounting, permissions and reporting. Specialized activity policies cover Public, Restaurant, Construction, Concrete and CarShowroom. HR uses its own entry/setup and suites.
- Page Objects combine inheritance with small delegated components. Fixture ownership, context guards, durable journals and cleanup order are established architecture, not optional conveniences.
- Default suites are sequential. Selected launchers/planners support class-level parallelism with a reviewed allowlist and exclusive classes. A thread-local driver does not make all suites safe in parallel.
- Existing documentation is extensive but contains historical counts and dated results. This index reuses those documents rather than replacing their case catalogues or evidence.
- Current readiness is **STATICALLY REVIEWED / NOT EXECUTED DURING ONBOARDING**. No new feature or approval record was created. Live behavior and current pass/fail status were not reverified.

## Current feature after onboarding

[SALES-IMPORT-001](../features/SALES-IMPORT-001/USER_STORY.md) is now a compact r2 Story following the user's simplicity feedback: one screen for template download/file upload, row errors or inline invoice summary and save confirmation. Confirmed three tax policies, both discount dimensions and cash/credit/partial collection remain. Ten practical manual cases and UI-D2 support it; r1 PDF/extended proposals are historical references. **Awaiting Story r2 approval / Not implemented / Not executed**. The prior performance feature below retains its separate historical evidence.

[PERF-STORE-001](../features/PERF-STORE-001/AUTOMATION_REPORT.md) implements opt-in owned store reuse for six ERP classes. One native representative method from each class passed on Demo Cloud. One complete three-case comparison measured 307.924s in class mode versus 226.113s in worker mode (26.57% in that pair). Actual two-worker round: 2 cases passed, 2 skipped due to Chrome renderer setup navigation timeouts; full parallel qualification remains incomplete. All six task-created branches are confirmed deleted and task pool journals empty. Final local CI: 1,134 passed, zero failures/skips. The user subsequently requested automatic enablement: worker scope is now the configured default for the same six exact classes in registry-verified run-owned branches; reference/manual branches retain legacy behavior. An unintended local-CI mail delivery exposed an ignored disable flag; guard corrected and final CI delivery disabled. See the report/evidence for limits and preserved historical trials.

## Existing documentation to retain

[Learning guide](../learning/README_AR.md) and its [source atlas](../learning/atlas/README_AR.md) describe the earlier architecture in depth; their snapshot is dated 2026-10-24 and must be checked against current source. [Testing documentation](../testing/TEST_LEVELS_AR.md), [sales](../sales/README.md), [purchasing](../purchases/README.md), [HR](../hr/README_AR.md), and per-module `src/test/resources/Test-Data` coverage documents remain the detailed references. Historical evidence is retained under `docs/testing/evidence` and `docs/hr/evidence`; ignored generated reports and `target` files may be machine-local or from a different revision.

## MIN-PERF-D1 follow-up - 2026-11-17

The approved limited infrastructure design is implemented and locally verified at unchanged HEAD `0efb364b` plus working-tree changes. Sales-browse settings are isolated from purchasing; existing effective settings, timing and worker diagnostics are extended. Purchase fixture behavior and recovery schema are unchanged. Final verification: 123 local Java contracts and 28 in-memory transport checks passed; TypeScript/UI build passed. No live performance or full Regression qualification is claimed. See [MIN-PERF-D1](../testing/MIN_PERF_D1.md) and the focused synchronization record. The repository-wide baseline is not advanced.


The authorized 2026-11-18 ERP Smoke A/B comparison stopped after the fourth of six planned runs: 48 functional passes, first three cleanups confirmed, fourth baseline A cleanup RECOVERY_REQUIRED with six journals preserved. Last two runs did not start; no speedup conclusion or recovery. See [execution evidence and limits](../testing/MIN_PERF_D1.md#authorized-smoke-comparison---2026-11-18).


Follow-up authorization recovered only the fourth run and completed 05-A/06-B. Final result: 72 passes, all six branches confirmed deleted, no task-owned pending journals, original failure evidence preserved. The direct store-delete HTTP 500 did not recur during guarded recovery; its backend inner cause remains unverified. The ignored observer now preserves full exception chains. The original failed fourth timing is excluded; only two valid paired lifecycle samples remain. See the [recovery and completion record](../testing/MIN_PERF_D1.md#fourth-run-recovery-and-completion---2026-11-18).


SALES-BROWSE-AB-B1 completed six pinned-B Cloud / Demo case/class runs: 60 passes, six confirmed branch deletions, no pending task journals or recovery. Browse invoices fell from 14 to two per run; observed median paired wall saving was 30.51% (212.051s), with long resource-pause/host-load limitations. Purchase case resolution and fixed controls were unchanged. No source/default change, Logical Leases, HR, CI, commit or push. See [the executed comparison](../testing/MIN_PERF_D1.md#sales-browse-ab-b1-executed-comparison---2026-11-18).


The user subsequently authorized the measured-only default: the exact seven Invoice.SalesListCoverageTest methods now share the class browse pair by default; other methods/classes remain case-scoped. Local Studio's existing switch defaults on for that qualification and can disable it. Explicit legacy overrides remain, purchases/worker recovery are unchanged, and saved sharing policy version is 3. All 95 focused local Java tests plus TypeScript/UI build passed. This new integration was not run live. See [the default policy](../testing/MIN_PERF_D1.md#measured-sales-default---2026-11-18).


A subsequent authorized live round verified the new default on Cloud / Demo: ten passes, the same two invoice IDs across all seven qualified browse methods, unqualified sales control unshared, purchasing case/save control passed, four shared worker stores and the branch deleted, no pending journals. Resource protection was disabled for this single round at the user's explicit instruction; global settings and other guards were preserved. See [live qualification](../testing/MIN_PERF_D1.md#measured-default-live-qualification---2026-11-18).


## تحسين الأداء خارج HR — 2026-11-18

اكتملت موجات محلية لمشاركة قوائم النشاط السبعة، وتجهيز فلاتر المشتريات الاختياري بمخزن واحد، وقائمة توازٍ اختيارية محدودة، مع عقد أدلة وإعادة محاولة بإصدار 4. لا تغيير في تسلسل E2E أو العزل المالي أو قواعد التنظيف. نجح 251 اختبار Java و28 اختبار JavaScript وTypeScript وبناء Studio. لا تشغيل حي لهذه المبادرة؛ خطة 37 تشغيلًا على Cloud / Demo تنتظر الموافقة. التفاصيل والحدود والملفات في [تقرير المبادرة](../testing/NON_HR_PERFORMANCE_20261118.md). لا تقدم لخط التحليل التاريخي العام.


## نتيجة بدء التأهيل الحي — 2026-11-19

بعد الموافقة على 37 تشغيلًا، بدأ `NON-HR-PERF-Q1` بالجولة `01-PURCHASE-A` على Cloud / Demo بسقف 3 متصفحات. طلب المستخدم تعطيل حماية الموارد لهذه الخطة فقط. انتهت الجولة بخمس حالات ناجحة وثماني حالات فاشلة في تجهيز فلاتر المشتريات لأن قراءة `paid` أعطت null. تأكد حذف المخزنين المشتركين والفرع، دون جورنالات معلقة. توقفت الخطة عند خط الأساس حسب شرط نجاح المرحلة؛ لم يبدأ B أو أي من التشغيلات الـ36 التالية، ولا توجد مقارنة أداء صالحة. [النتيجة والأدلة](../testing/NON_HR_PERF_Q1_20261119.md). لم تتغير assertions أو مصادر المشروع أو افتراضيات الموارد العامة، ولا تقدم للخط العام.


## Isolated cost preparation — 2026-12-02

Cost V2 qualification is isolated before general project integration, following the user-requested HR principle. All 28 cost-specific Java files and the canonical suite/catalogue live under `CostCalculationV2`; existing package names preserve shared fixture reuse. The opt-in `cost-v2-workspace` profile and `CostCalculationV2/Start-CostV2-Studio.cmd` provide separate compilation, Studio selection and history. General Studio/builds exclude this workspace. Existing reports, failed attempts and recovery journals remain unchanged. See [workspace boundaries](../../CostCalculationV2/README.md). This layout correction is local-only and does not complete cost coverage.


## 2026-12-02 — Ordinary Test manual preparation completed

Latest user direction supersedes the historical port2346 execution blocker for current preparation. Target is http://test.plugin-erp.com:15055 in preparation mode; the verification target remains undecided until the developer change is deployed. General integration still requires explicit user instruction.

Prepared all248 original checklist IDs in manual-cases.json and the searchable RTL MANUAL_TEST_CASES.html.81 cases retain explicit conditional rules/support questions; these are not silently adopted requirements. Current manual execution fields remain unexecuted. Historical results, defects and recovery journals are preserved. This completes manual preparation, not all automation implementation or V2 qualification.

42 isolated local contracts passed. A native read-only login readiness probe passed on ordinary Test; no business transactions were created during this preparation stage. Evidence: ordinary-preparation-login-9b60270c-a30a-4960-b6ec-d3fc22422b1e/result.json. Source checkpoint and manual SHA are recorded in source-layout-20261202.json and SYNC_STATE.json; the repository baseline was not advanced.


Cost automation continuation (2026-12-02): ordinary Test remains preparation-only and isolated.50 cost contexts/36 families now map127/248 IDs; completeness and V2 qualification remain unproven.48 isolated and8 general local contracts passed. New ordinary-Test reproduction extends BUG-009. Both task-owned cleanup holds were resolved through exact scoped recovery; original journals/evidence preserved. Remaining native verification is active. See CostCalculationV2/COST_V2_HANDOFF.md and results.json for the changing current scope. No baseline advance or integration.


Cost continuation checkpoint2026-12-02,15:05 Cairo: isolated57 contexts/43 method families;140/248 mapped IDs, not full coverage.49 isolated and9 general contracts passed. Ordinary-Test evidence/retained failures remain separate from V2 qualification; integration still requires explicit user instruction. Current status: CostCalculationV2/results.json and COST_V2_HANDOFF.md. Repository-wide baseline unchanged.


Latest Cost checkpoint2026-12-02: isolated61 contexts/47 families,144/248 mapped IDs;49 isolated and16 general contracts passed. Ordinary target15055 now times out before login and fails TCP availability; exact owned branch e6d270eb7dfb8666 cleanup remains unconfirmed. Manual/automation/qualification remain distinct; integrationfalse, task incomplete. See CostCalculationV2/COST_V2_HANDOFF.md and remaining-execution-queue.json for preserved failures, limitations and104 unmapped IDs.


Restored Cost target checkpoint2026-12-02: prior retained branch e6d270eb7dfb8666 confirmed already absent through complete26/26 pagination. Source catalogue63 contexts/49 families,146 mapped IDs;49 isolated contracts passed. Current narrow run c44f364c records CV2-101 LastPrice persisted return11 against source sale10, stock101 versus expected94 (COST-V2-BUG-012); cleanup tracked separately. Ordinary-Test preparation only; integrationfalse.


Latest focused Cost checkpoint2026-12-02:67 isolated contexts/53 families,150/248 mapped IDs;50 local contracts passed. User-confirmed purchase discounts do not change inventory cost; manualr5 and CV2-067/076/077/175 updated. Live continuation is blocked by null-byte result/recovery files after interruption; original damaged files preserved, no inferred cleanup/replay. Read CostCalculationV2/COST_V2_HANDOFF.md, remaining-execution-queue-rebuilt-20261202.json and source-checkpoint-continuation-20261202.json. Integrationfalse; task incomplete; global baseline unchanged.


Independent Cost continuation2026-12-02:9 formerly unmapped cases prepared,76 isolated contexts/62 families,159/248 method-mapped IDs,50 local contracts passed. No live execution/recovery or integration. Damaged records unchanged; affected run remains held. Current details and89 unmapped IDs: CostCalculationV2/COST_V2_HANDOFF.md and remaining-execution-queue-rebuilt-20261202.json. Baseline unchanged.


Remaining89 independent Cost review completed2026-12-02:11 new case mappings via9 scenarios;78 explicit preparation dependencies, no placeholder tests. Current85 isolated contexts/71 families,170/248 mapped IDs;54 isolated and30 focused shared offline contracts passed (overlapping counts). No live run/recovery/integration; damaged originals untouched. Full automation remains incomplete. Per-case dependencies:CostCalculationV2/MANUAL_TEST_CASES.html and rebuilt queue. Global baseline unchanged.


## Cost user-rule continuation r6 — 2026-12-02

Current isolated cost preparation is tracked in CostCalculationV2/CONTINUATION_R6.md and source-checkpoint-r6-20261202.json. User-confirmed rules revise negative stock, manufacturing rejection, pending transfers, source dependency guards and expense allocation. Concrete is temporarily excluded and cross-branch transfers unsupported; branch isolation remains in scope. Canonical catalogue has120 contexts/106 families,225 mapped IDs,14 applicable unmapped IDs and explicit partial financial studies. These are source mappings, not full-case passes. Fresh runtimes preserve independent journals and existing no-repeat evidence; CV2-042 both policies passed and cleaned, CV2-104 LastPrice has matched sale/return costs but an unresolved source-map assertion, also cleaned. Later current outcomes remain in results.json and exact runtime evidence. No integration or global baseline advance.
