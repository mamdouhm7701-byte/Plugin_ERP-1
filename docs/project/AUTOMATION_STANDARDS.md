# Automation standards

Revision 4, 2026-11-04. For a requested User Story workflow, only the Story requires approval, including referenced UI/UX/design scope. Routine authorized fixes/improvements do not require a feature-document gate. This standards update itself does not approve a feature or authorize execution.

## Existing conventions (SRC)

- Java 21 and Maven; TestNG `@Test`, `@DataProvider`, lifecycle annotations and `Assert`, with Allure metadata/steps. Page/fixture code deliberately lives in main/test source roots as currently arranged. Do not migrate to another test framework or split modules during feature work. [POM](../../pom.xml), [SalesScenarioTest](../../src/test/java/Invoice/SalesScenarioTest.java).
- Spotless uses Google Java Format 1.28.0 with AOSP style, unused-import removal, trailing-space trimming and final newline. The maintainability script limits main/test Java files to 400 lines, checks selected legacy identifiers, centralizes Vue traversal, forbids fixed UI sleep in Bots and flags disabled tests. These checks were read, not run. [check_maintainability.py](../../scripts/check_maintainability.py).
- Packages and APIs contain established spelling/case such as `Purches`, `purches`, `GenralAccountant`, `Valditon`, `InvoicListPage`, `TransBetweenStors`, `defultwait`, `AddArabicName` and module prefixes `sl`/`pu`/`sm`. Verify exact identifiers; do not create alternate spellings, bulk rename compatibility APIs or assume every old atlas name is current.
- Existing class comments/report narratives are often Arabic. Preserve them. Per the user's updated preference, write User Stories and Manual Test Cases in professional Arabic, including their acceptance criteria and expected results. Keep other technical documentation, automation code, identifiers and file/class/method names in English. Do not translate the whole repository during feature implementation.

## Preparation checklist within authorized task or approved Story scope

1. Read relevant knowledge and current POMs/scenario/test data/suite policy. Identify existing coverage, helper methods and locators from actual source. Write an impact map before editing shared code.
2. Extend the relevant page/component and module scenario base. Keep native UI behavior in POMs, orchestration/expectations in scenario helpers, and fixture ownership/recovery in existing adapters. Retain existing delegated validation methods where compatibility requires them.
3. Use current stable selectors and observable waits. Prefer native click/text entry/dropdown interactions. Use `VueComponentAccess` for existing readback/instrumentation patterns, not a new copy of root traversal or a shortcut that bypasses the UI behavior under test. Pending UI selectors must be explicitly unverified.
4. Reuse module fixtures, deterministic expected values, unique owned markers, authenticated origin/branch guards and reverse-dependency cleanup. Stable group references may be shared only according to the existing module lifecycle; mutable state remains isolated. Do not seed known customer IDs/barcodes/default stores or reuse arbitrary live data.
5. Retain failed/uncertain creates and deletes in durable recovery state. Evidence collection must not erase the original failure. Tests that intentionally delete their own document are different from routine group cleanup. Do not clear `target` journals via Maven clean or filesystem cleanup.
6. Monetary assertions must state oracle, tax policy, rounding precision and whether tolerance is allowed. Reuse BigDecimal calculations. `DecimalAmountComparison` is not a blanket license to ignore rounding errors; exact financial scenarios must retain their approved comparison contract.
7. Reference each automated scenario's manual test ID and approved requirement/acceptance criterion. Record mapping and gaps; never mark all requirements covered merely because each has a test name.
8. Preserve isolation and runtime performance through existing setup, stable-reference reuse, scheduling and measured evidence. Necessary refinements within authorized scope do not need a second approval; unrelated global changes are outside scope. Do not add arbitrary retries, weaken waits or globally enable unsafe parallelism.

## UI and design verification

For user-facing features, use [UI/UX design standards](UI_UX_DESIGN_STANDARDS.md). Map approved design/interaction criteria and screen states to Arabic manual cases and suitable automation. Keep visual comparison, interaction/data correctness and usability evidence distinct. Use real verified selectors and scoped viewport/state evidence; do not invent a frontend, a pixel-diff framework or a passing visual check from a mockup alone. Design documents/prototypes describe proposals until implementation is observed and verified. Visual refinements within approved scope need no separate approval; retain original business assertions and accessibility/RTL requirements.

## Readiness and execution boundaries

Use one of `READY FOR REVIEW`, `PENDING UI IMPLEMENTATION`, `PENDING LOCATOR VERIFICATION`, `BLOCKED BY DEPENDENCY`, `READY FOR AUTHORIZED EXECUTION` for prepared automation. Record revision/files, reuse, coverage, dependencies and risks. Do not request Manual Test Case/code-readiness approval or another execution approval for already authorized scope. Clarify missing live environment/selections/data scope before dependent operations; include it in requested Stories where possible.

Only execute authorized scope; report actual logs/evidence, configuration failures, skips, failures and cleanup outcomes separately. Statuses `Designed`, `Implemented`, `Executed`, `Passed`, `Failed`, `Blocked` are distinct. Local/static checks do not establish live ERP correctness. Only material changes to approved Story outcomes/rules/scope require renewed Story approval. This document change authorizes no tests, probes, CI, emails or live sessions.
