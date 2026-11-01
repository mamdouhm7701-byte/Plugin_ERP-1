# Dependencies, configuration and tools

Revision 1, 2026-11-01. All versions are **declared in the local POM**, not a resolved dependency tree, upgrade recommendation, vulnerability assessment or installation verification. No dependency resolution/build was run.

## Declared runtime and test libraries (SRC)

| Dependency | Declared version / scope | Repository use |
| --- | --- | --- |
| Java | release 21; Toolchains selects `[21,22)` | Compile/test target; machine installation not checked. |
| Selenium Java | 4.38.0 / compile | Local/headless/remote browser automation. |
| TestNG | 7.11.0 / compile | Tests and listeners under main source. |
| Allure TestNG + Java commons | 2.31.0 / compile | Test results, metadata, steps and attachments. Actual XML dependency scope is authoritative even where comments say test-only. |
| AspectJ weaver | 1.9.24 / compile | Surefire Java agent for Allure steps. |
| REST Assured | 5.5.6 / compile | HTTP support; not the implementation of every fixture API. |
| Apache POI OOXML | 6.0.0 / test | Workbook/import/export assertions and test data. |
| Commons IO | 2.21.0 / compile | File utilities. |
| Log4j API/core | 2.25.2 / compile | Logging. |
| json-simple | 1.1.1 / compile | JSON utilities/journals. |
| JCodec JavaSE | 0.2.5 / compile | Video/media support. |
| Angus Jakarta Mail | 2.0.3 / compile | Optional report email. |
| video-recorder-testng | 2.0 / test | Recording-related dependency; active custom video logic must be inspected separately. |
| Jansi | 2.4.2 / compile | Console support. |
| jsoup | 1.21.2 / compile | HTML parsing/support. |

`jsonpath.version=2.10.0` is declared as a property but there is no direct JsonPath dependency declaration in this POM. Do not confuse an unused property with a resolved dependency. Source: [pom.xml](../../pom.xml).

Build plugins: Spotless 2.44.3 (Google Java Format 1.28.0, AOSP), Maven Toolchains 3.2.0, Compiler 3.13.0, Surefire 3.5.2 and Allure Maven 3.0.2. Python and PowerShell tools support local checks, qualification, reports and stability; this is not a Python/Node application. CI actions are pinned to commit SHAs in [.github/workflows/local-checks.yml](../../.github/workflows/local-checks.yml).

## Configuration precedence (SRC)

[ConfigurationProperties](../../src/main/java/Plugin_ERP/Util/ConfigurationProperties.java) walks `src/main/resources` recursively, reads all `.properties` files in sorted relative-path order, then overlays `config/Login.local.properties` if present. Later duplicate file keys overwrite earlier keys. `get` gives priority to JVM `-D` properties, then supported credential environment overrides, then the loaded file values.

Credential environment overrides apply only to keys ending `.Username`/`.Password` plus invalid-login keys; the variable name is `ERP_` + key with non-alphanumerics replaced by `_`, uppercased. There is no general environment override for every property. `PropertyReader.getApplicationUrl/getValidUsername/getValidPassword` chooses Test versus the configured tenant. Do not store selected tenant IDs, URLs, account names or credentials here. [PropertyReader](../../src/main/java/Plugin_ERP/Util/PropertyReader.java).

| File/location | Purpose / non-sensitive implementation detail |
| --- | --- |
| `src/main/resources/WebData.properties`, `SeleniumGrid.properties` | Environment/tenant, browser/execution and remote endpoint selection; actual endpoint values omitted. |
| `src/main/resources/performance.properties` | Current source defaults: API login, conditional navigation refresh, Chrome EAGER page loading and longest-first suite ordering. These can be overridden at runtime. |
| `src/main/resources/Wait.properties` | `defultwait=30`; Bot fluent polling is 500 ms. Direct waits vary. |
| `src/main/resources/amount-checks.properties` | `assertion.amount.decimal.tolerance=0.3`; monetary assertion policy, not business rounding approval. |
| `src/main/resources/hr.properties` | HR tenant/login/application configuration; separate workspace routing. |
| `src/main/resources/Login.properties`, ignored `config/Login.local.properties` | Shared key/template structure plus local credentials; do not duplicate values in documentation. |
| `src/main/resources/video.properties` | Optional failure recording configuration. |
| `config/branch-profiles/*.properties` | Expected branch policies; selected profile/fingerprint verified by profile helpers. Generated business profiles may reference deleted historical branches; inspect before use. |
| `config/business-branch-state` | Ignored durable ownership/recovery state, deliberately outside disposable build output. |
| `src/main/resources/allure*`, `issue-register.json`, `log4j2.properties` | Case descriptions/categories, reporting and logging configuration. |
| `config/report-mail.properties`, ignored `ReportMail.local.properties`/`Drive.local.properties` | Optional report delivery configuration. Separate loader in [ReportMail.configuration](../../src/main/java/Plugin_ERP/Util/Allur/ReportMail.java), with supported REPORT_MAIL/Drive environment overrides; not the general PropertyReader chain. No addresses or tokens copied. |

## Execution/tooling boundaries

[scripts/Test-Project.ps1](../../scripts/Test-Project.ps1) defaults to Local checks, and also offers Acceptance/Regression/ParallelPilot/ParallelScreens/Smoke/Sanity/E2E/Qualification. Requested workers default to 6 and are capped using memory/CPU estimates; defaults do not make every class parallel. Live modes take checkout-local mutex/file locks and process checks. Some native launchers share a file lease. These guards supplement, rather than replace, JVM class isolation and external branch ownership. No universal cross-checkout/machine branch lock was established.

Git hook path was observed as `.githooks`; [pre-commit](../../.githooks/pre-commit) calls the staged secret checker. CI runs secret/maintainability/stability/report/cleanup/delegation checks plus Maven CI verification. [check_secrets.py](../../scripts/check_secrets.py) and [.gitignore](../../.gitignore) define important privacy boundaries. Hooks and pipelines were inspected only, not invoked or triggered.

Remote browser/grid connectivity, Maven transitive resolution, installed JDK/browser/driver binaries, report delivery and live environment availability are OPEN. None is required to complete static onboarding, and none was tested without authorization.
