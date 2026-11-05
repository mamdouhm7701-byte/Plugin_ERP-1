> Earlier r1 developer reference. Current scope is USER_STORY.md r2 and UI-D2; additional r1 proposals are not separate approved requirements.

# Business and technical impact

Feature SALES-IMPORT-001. Revision r1. 2026-11-04. Evidence: focused static repository review plus the user's explicit clarification answers. No live ERP access, project tests, UI implementation or automation implementation performed.

## Confirmed requirements

Download/fill/upload an Excel template for ordinary sales invoices; support all three branch tax policies, both discount levels and value/percentage discount representation, payment methods and credit; preview then explicit user save confirmation; any preview error blocks the entire file; support credit with partial immediate collection; allocate transaction discount proportionally across taxable/exempt items under ItemBased. These are user-confirmed requirements, not inferred from old tests. See the Arabic Story for authoritative IDs and proposed additional design decisions.

## Verified source evidence

| Evidence | Current finding | Limit / impact |
| --- | --- | --- |
| [BranchPolicies](../../../src/main/java/Plugin_ERP/BranchProfiles/BranchPolicies.java), [DiscountType](../../../src/main/java/Plugin_ERP/Models/DiscountType.java) | NetBased/ItemBased/PriceIncluded; Items/Transaction discount level; Value/Percentage representation are separate dimensions. | Template must not let users override branch policy or mix discount levels simply because columns exist. |
| [BranchInvoiceCalculator](../../../src/main/java/Plugin_ERP/Business/Calculator/BranchInvoiceCalculator.java), [PolicyInvoiceLine](../../../src/main/java/Plugin_ERP/Business/Calculator/PolicyInvoiceLine.java) | Independent BigDecimal line/policy oracles exist; 15% reference rate; explicit rounding choices. `calculateMovementDiscount` rejects ItemBased, and rejects mixed line/movement discounts. | New user-approved proportional allocation is not implemented in that oracle. Do not claim existing coverage of mixed ItemBased transaction discounts or use a single-line test to prove it. |
| [SelectedBranchSalesPolicyTest](../../../src/test/java/Invoice/SelectedBranchSalesPolicyTest.java) | Tests selected policy/level; discounted recipe is one line, so no mixed allocation ambiguity. Concrete explicitly requires its own workflow. | This does not cover the new multi-invoice importer or all activity-specific mandatory fields. |
| [SalesDocumentForm](../../../src/main/java/Plugin_ERP/System_Modules/Login/Invoice/SalesDocumentForm.java), [SalesModulePage](../../../src/main/java/Plugin_ERP/System_Modules/Login/Invoice/SalesModulePage.java) | Existing save/validation/date/discount/payment actions and selected-document readback. | No sales-import download/upload/preview/commit contract found in these POMs; not proof that every live app version lacks one. No verified new endpoint or locator. |
| [SalesPersistenceChecks](../../../src/test/java/Invoice/SalesPersistenceChecks.java), [SalesScenarioTest](../../../src/test/java/Invoice/SalesScenarioTest.java) | Owned identity, header/line/payment readback; cash payment total equals net; stock effects and customer signed-balance checks. | Existing cash scenarios use an owned PaymentMethod; this is not proof of every payment-instrument/permission rule. |
| [SalesFixtureDefinitions](../../../src/test/java/Invoice/SalesFixtureDefinitions.java) | PaymentMethod bound to Bank; Safe and account fixtures also exist; customer capabilities and allowanceDays are represented. | Do not invent a universal direct-bank import field, due-date rule or full permission matrix from fixture values. |
| [SalesSettlementEndToEndTest](../../../src/test/java/Invoice/SalesSettlementEndToEndTest.java), [FinancialWorkflow](../../../src/test/java/FinancialMovementsTest/FinancialWorkflow.java) | Credit invoice followed by allocated partial/full collection and debt recalculation exists as a test expectation. | A new importer must coordinate invoice and collection consistency; separate successful UI journeys do not prove a transactional import backend exists. |
| [SalesCostCenterAllocationPage](../../../src/main/java/Plugin_ERP/System_Modules/Login/Invoice/SalesCostCenterAllocationPage.java) | Cost-center distribution is a represented sales UI feature. | Whether mandatory for each account/context is not established. Unsupported mandatory fields must block the context instead of being silently omitted. |
| [InvoiceListExport](../../../src/main/java/Plugin_ERP/System_Modules/Login/Invoice/InvoiceListExport.java), [SalesExportAssertions](../../../src/test/java/Invoice/SalesExportAssertions.java) | Actual Excel/PDF export/capture patterns exist. | Export format is not an import schema; reuse mechanics only after verifying actual requirements. |
| [HrEmployeeImportPage](../../../src/main/java/Plugin_ERP/System_Modules/HumanResources/HrEmployeeImportPage.java), [HrImportWorkbook](../../../src/test/java/HumanResourcesTest/HrImportWorkbook.java) | Separate HR template download/file upload and POI workbook construction patterns exist. | HR routes, schema, data and locators are not sales components and must not be copied as verified sales behavior. |
| [DecimalAmountComparison](../../../src/main/java/Plugin_ERP/Util/DecimalAmountComparison.java) | Fractional expected amounts may use a default 0.3 tolerance. | New golden monetary calculations must compare at approved currency precision exactly, rather than hiding one-cent allocation/rounding errors. |

## Recommendations presented for Story approval

- Separate invoice headers, items and payments in one workbook; one payment is not repeated per item. Use exact text codes and stable external keys, not arbitrary display names.
- Use a server-side preview and revalidation on commit, same business services as manual sale/collection, authenticated branch context and server-generated invoice IDs.
- Treat a complete invoice plus immediate collection as one logical commit unit. Complete preflight across the file before any business write. Stop new units on runtime failure, retain exact per-invoice results and support idempotent status lookup/retry.
- Retain completed invoices on a later failure; do not promise file-wide rollback or delete immutable normal invoices via cleanup privileges. Keep the user's all-or-nothing **validation** rule distinct from runtime transaction boundaries.
- Version templates and preview/context fingerprints. A cosmetic file rename or double click must not create new invoices. Proposed `(tenant, branch, import reference, invoice key)` identity plus normalized content fingerprint must have durable uniqueness, not an in-memory-only check.
- Keep tax settings, exemption flags, totals, posting state and payment account binding authoritative on the server. Workbook validations help entry; they are not security enforcement.

## Potential business risks

Wrong grouping duplicates invoices or charges; repeated payment rows multiply collection; mismatched unit/code alters stock; zero/rounded quantities lose precision; spreadsheet float/text coercion loses code digits; incorrect transaction discount allocation changes VAT; cash/credit mapping changes customer debt; preview-only permissions become stale; lost responses create duplicates; final-save failures can leave an invoice without its linked collection. Normal saved invoice immutability means recovery cannot assume ordinary delete/edit is available.

The design addresses these risks through explicit keys, authoritative calculation, contextual validation, per-invoice consistency, immutable result tracking and recovery/status behavior. It does not assert that these mechanisms already exist.

## Technical constraints and open integration questions

1. Obtain the actual ERP frontend/backend repository and import service contracts. This QA repository cannot implement the application feature itself. No route, API name, permission flag or DB transaction implementation has been verified.
2. Confirm canonical rounding precision/timing and parity examples, including HALF_UP-like boundaries, largest-remainder allocation reconciliation and any conflict with current service behavior. The largest-remainder rule is proposed, not an existing-code claim. A generic tolerance is not an answer.
3. Confirm supported ordinary-invoice activity/context fields (including required cost-center distributions), supported unit/price-list behavior, document dates/period restrictions and payment/receipt date rules. Scope remains ordinary invoices; specialized screens are excluded.
4. Confirm whether zero-net invoice saves are allowed by the applicable existing sale contract; the parser's valid 100% percentage boundary does not prove zero-net persistence is valid. That manual expected-save result remains blocked until resolved; do not fabricate it.
5. Agree and expose upload/row/batch limits, timeout/status retention, result access and file retention. These are required configuration/capacity deliverables, with no invented numeric defaults in r1.
6. Confirm invoice-plus-collection atomicity and lost-response recovery support. If unavailable, implementation readiness is blocked rather than silently weakening consistency or auto-deleting saved invoices.

These are implementation/contract dependencies, not permission to change business requirements. Approval of the Story approves its proposed outcome/scope; material conflicts found later return as a revised Story decision.

## Regression and integration impact

| Area | Required preservation/verification |
| --- | --- |
| Manual sales | Existing forms, discounts, prices, normal invoice immutability and save flow remain correct; importer must use the same approved business contract. |
| Finance/treasury | Allocation identity, payment-source access, partial/final debt, no repeated stock effect, no orphan/double collection. |
| Inventory | Correct item/unit/store movements once; no change during preview; authoritative commit-time stock checks. |
| Accounts/tax | Correct policy/exemption/discount base; no new automatic posting; existing posting/reporting can consume resulting invoices normally. |
| Framework | Reuse existing POM composition, ownership/context/journals, explicit waits and report attachments. No new Selenium framework or HR coupling. |
| UX | Proposed flow/state spec UI-D1 and meaningful Arabic errors; visual fidelity separate from successful financial behavior. |

## Synchronization boundary

The initial global analyzed baseline is recorded in project memory; current HEAD and relevant file hashes are captured in SOURCE_REVIEW.json. This feature review targets sales forms/policy/calculation/persistence/payment/collection, related changed fixtures/list behavior and HR import patterns. New reporting and unrelated framework changes since the old baseline are not all reanalyzed here. No global baseline advancement or whole-repository correctness claim is made.
