# Repository architecture and synchronization

Revision 1, 2026-11-01. Evidence is from the working tree recorded in [SYNC_STATE.json](SYNC_STATE.json).

## Evidence vocabulary

| Label | Meaning |
| --- | --- |
| SRC | Verified from current repository source/configuration; describes the QA client, not ERP backend implementation. |
| TEST | Verified as an existing assertion/test expectation by static inspection; no execution implied. |
| DOC | Reported in existing documentation or archived evidence; retain date, scope and provenance. |
| LIVE | Observed directly in an explicitly authorized running application during the current task. No LIVE observations in onboarding. |
| OPEN | Unverified, inferred, missing or requiring a business/environment decision. |

A statement may have multiple labels. A historic screenshot or JSON is DOC evidence of a previous observation, not a new LIVE observation. Do not equate implementation, intended behavior and tested expectations.

## Directory map (SRC)

| Location | Responsibility |
| --- | --- |
| `pom.xml` | Java toolchain, declared dependencies, formatting, compilation, Surefire, Allure and CI profile. |
| `src/main/java/Plugin_ERP/Drivers` | Browser implementations and driver ownership. |
| `src/main/java/Plugin_ERP/Bots` | Element/action facade, native interactions, dropdown/grid utilities and waits. |
| `src/main/java/Plugin_ERP/System_Modules/Login` | Core page hierarchy and components; BasicData, DealerModel, FinancialMovements, GenralAccountant, Invoice, Products, purches, SpecialSales, StoreModel, Coverage and Login subpackages. |
| `src/main/java/Plugin_ERP/System_Modules/HumanResources` | HR workspace, forms, tables, movements, payroll, documents and reports. |
| `src/main/java/Plugin_ERP/Business`, `Models` | Independent calculation expectations and value models. |
| `src/main/java/Plugin_ERP/BranchProfiles` | Activity/tax/discount/stocktaking policy models, capture, configuration and verification. |
| `src/main/java/Plugin_ERP/Util`, `Listeners`, `Valditon` | Configuration, DOM/session/amount helpers, reporting and assertions; some legacy files are empty/commented out. |
| `src/test/java/<module>` | Scenario tests, per-module test data/API adapters, capture, assertions, cleanup and recovery. |
| `src/test/java/TestSupport`, `SuiteSupport` | Shared owned fixtures, recovery and scheduling/launch policies; local framework contracts also live here. |
| `src/test/java/Plugin_ERP` | Local contracts for infrastructure, calculations and POM behaviors, plus login/basic-data test packages. Not one uniform test level. |
| `src/main/resources` | Runtime properties, logging, Allure descriptions/categories and issue register. |
| `src/test/resources` | TestNG entry points and `Test-Data` legacy suite aliases, JSON data and coverage references. All 89 current XML files have a suite root; names under Test-Data do not imply raw data. |
| `config/branch-profiles` | Reference and generated branch policies. Local credentials are ignored separately. |
| `scripts`, `.github/workflows`, `.githooks`, `.run` | PowerShell/Python/Java tools, CI, secret hook and IntelliJ runners. |
| `docs` | Existing learning, module, testing, planning and archived evidence documentation. |
| `target`, reports, screenshots, videos, `test-output`, `test-outputs`, `temp` | Build/runtime/generated artifacts; never assume current or tracked. Journals inside `target` can be required for recovery. |
| `outputs`, `.report-format`, root Python/RDL/XML/image files | Artifact/report creation and styling material, outside the Maven Java execution path. |
| `recovery-backups` | Existing recovery archives; do not delete as routine cleanup. |
| `.idea`, `.mvn`, `allure-cli`, `.agents` | Local/auxiliary directories observed; presence alone does not establish an executable project component. No existing AGENTS.md or populated `.agents` instruction file was found initially. |

Sources: [POM](../../pom.xml), [driver factory](../../src/main/java/Plugin_ERP/Drivers/WebDriverFactory.java), [page base](../../src/main/java/Plugin_ERP/System_Modules/Login/Abstract.java), [fixture lifecycle](../testing/PAGE_FIXTURE_LIFECYCLE.md), [.gitignore](../../.gitignore). Inventory counts and inheritance/import metadata: [SOURCE_BASELINE.json](SOURCE_BASELINE.json).

## Dependency direction (SRC)

TestNG entry/launcher -> scenario class -> module Page Object -> delegated UI components / Bots -> Selenium driver. Scenario classes also own fixture/API helpers -> shared ownership/context/journals -> authenticated application services. Calculation oracles -> value models/policies; assertions compare their expectations with UI/readback. Listeners observe configuration/test execution and produce reports, screenshots, videos and optional delivery.

`Abstract` creates `PageContext` and delegates form, record, navigation, selection, feedback and printing work. `DocumentPage extends Abstract`; sales/purchase/store/bills bases extend `DocumentPage`. Dealer/financial/product modules use distinct branches. HR does not inherit the core `BaseTest`. See [automation architecture](AUTOMATION_ARCHITECTURE.md) for verified inheritance and lifecycle.

## Incremental synchronization procedure

1. Read root instructions, this index, `SYNC_STATE.json` and task-specific knowledge. Capture `git status --porcelain=v1 -uall`, branch and `git rev-parse HEAD`; avoid credential values and remote URLs in reports.
2. Verify the recorded commit exists with `git cat-file -e <baseline>^{commit}`. Check ancestry using `git merge-base --is-ancestor <baseline> HEAD`. An error/non-ancestor is a review condition, not permission to reset or discard work.
3. If the baseline is an ancestor, inspect `git diff --name-status -M <baseline> HEAD` and targeted diffs. This compares complete endpoint trees, including merge results; consult relevant history when intent is unclear. On branch switches verify actual changes even if HEAD happens to match.
4. If history was rebased/diverged, compare endpoint trees and the merge base, if available. Analyze branch-specific changes before declaring equivalence. A missing baseline or substantial rewrite may require a fresh broader baseline. Never rewrite user history.
5. Inspect staged and unstaged diffs separately (`git diff --cached`, `git diff`) plus untracked files. Compare relevant current hashes to `SOURCE_BASELINE.json`, which includes the already-analyzed dirty working tree. Hashes use raw file bytes; line-ending-only changes can require normalization review. A HEAD-only comparison misses edits to previously dirty files.
6. Include deleted/renamed files, imports/callers, subclasses, suite references, fixture/API adapters, profile policy and assertions. Shared driver/Bots/config/listener/fixture changes can affect every module; dependency changes can require broad review. Use the manifest's import/type metadata as a navigation aid, not a Java compiler or a full call graph.
7. Review changed behavior; update affected knowledge and unresolved issues. Keep approved future behavior separate from existing implementation. Do not launch tests or an application as part of synchronization without authorization.
8. Re-read Git state and relevant hashes before finalizing. If files changed during analysis, inspect those changes first. Only then replace the successfully analyzed baseline and its manifest. If incomplete, keep the previous successful baseline and record pending scope; do not claim synchronization complete.
9. Report previous/current SHA, branches, changed modules, impacted shared components, updated documents, unresolved issues and whether a broader review remains necessary. Successful static synchronization does not mean tests passed or that the tree was committed.

The manifest excludes newly generated project/feature knowledge and AGENTS.md to avoid circular/self-changing hashes. Review those files through Git diffs, revisions and the changelog. Ignored secrets/build artifacts are not baseline inputs. Existing tracked historical reports are not automatically current execution evidence.
