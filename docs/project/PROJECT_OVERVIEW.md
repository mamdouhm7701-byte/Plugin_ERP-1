# Project overview

Knowledge base version: 1.2.2. Initial source analysis: 2026-11-01 (Africa/Cairo), branch `TestCodeex`, baseline commit `a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a` plus the then-analyzed local HR changes. That historical baseline is not the current HEAD; subsequent source changes need their own completed incremental review before advancing it. Latest feature/design update: 2026-11-04. Exact recorded state: [SYNC_STATE.json](SYNC_STATE.json).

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
