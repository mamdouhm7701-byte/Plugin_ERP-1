# Excel template review r2

2026-11-04. [Corrected review workbook](../../../outputs/sales-import-20261104-r2/Sales_Invoice_Import_Template_r2.xlsx). State: **SOURCE-MAPPED DESIGN DRAFT / NOT AN IMPLEMENTED IMPORT FORMAT**. Story r2 and UI-D2 remain pending Story approval. This supersedes the withdrawn workbook for review, without claiming current live-form verification.

Three distinct input tables start at row 5, blank inputs at row 6. Short guidance stays on those sheets, without a separate guide tab. Arabic RTL metadata, text identifiers, date/decimal formats, dropdowns and frozen headers are included. No sample transactions, formulas, calculated totals, tax-policy selectors or live master data are embedded. Formatting reserves 20 rows per sheet; this is not a runtime import limit.

| Sheet / fields | Evidence and design boundary |
| --- | --- |
| الفواتير: file invoice number, invoice date, customer, warehouse, agent, payment type, price list, due date, discount kind/amount, notes | Invoice form scenario selects the first business choices; form helper reads transactionDate and edits notes/discounts; fixture payload contains dueDate. Due-date editing/default is OPEN. |
| الأصناف: file invoice number, item, unit, quantity, price, discount kind/amount | Name/quantity/price grid reader and item/unit/discount fixture fields. Explicit price vs selected price-list precedence/permissions remain OPEN; do not silently choose either. |
| المدفوعات: file invoice number, treasury/payment-method source, treasury, payment method, amount | Treasury/other controls, payment-method selection and full-net cash assertions. Exact treasury save binding remains OPEN. Partial payment for credit is user-requested planned behavior, not an executed result. |

The simple file invoice number groups headers/items/payments; it is not an ERP document number or duplicate-protection contract. Names match the visible dropdown concept; names-to-ID resolution and ambiguous names need the application contract. The proposed representation does not authorize auto-creation or selecting an arbitrary first match. Current source establishes business concepts, not this Excel format. No generic source-code column, per-payment date, user-entered retry reference, technical line serial or extra guide tab remains.

Confirmed requirements retained: three branch tax policies; value/percentage discounts at the branch-permitted level; proportional taxable/exempt transaction discount; cash/credit/immediate partial collection; whole-file preflight block; preview then user-confirmed save. Backend financial calculations and current activity-required fields must remain authoritative. Unsupported required activity data must block enabling/saving rather than be fabricated.

Artifact verification: Artifact Tool authored/inspected three input tables, rendered all sheet headers/input ranges and notes, and found no formula errors. Saved-container checks verified blank inputs, four categorical dropdowns, typed entry formats, frozen headings, RTL view/reading order and no formulas/macros/external links. The renderer's Arabic shaping differs from native Excel; native Excel interaction and ERP import execution were not performed. See `outputs/sales-import-20261104-r2/verification.json` for exact artifact status/hash.

## Historical r1 notes (withdrawn)

The sections below describe the prior rejected proposal and its audit; they are not the r2 input contract.

> TEMPLATE WITHDRAWN FROM REVIEW DELIVERY (2026-11-04). The user rejected the r1 workbook. Do not present it as a matching or usable sales-invoice template. Preserve the original as history. Story r2 remains pending.

## Correction after source comparison

- `SalesScenarioTest.prepare` selects warehouse, payment type, customer, agent and optionally a price list. `SalesFormActions.ownedPriceListIsApplied` expects that list to affect prices. The workbook lacks price-list input/default/override mapping.
- `SalesSeedInvoices` includes document `dueDate`; the workbook includes only invoice date. This fixture proves a data field, not whether the current form edits it or derives it from customer terms. That behavior remains unverified.
- `SalesInvoiceRows` reads Name, Quantity and Price. Fixture lines carry item/unit/store identifiers, quantity, price and value/percentage discounts. These sources establish part of the model, not a complete import contract or current visual layout.
- `SalesDocumentForm.slAddOtherPayment` selects a payment method and amount; `SalesPersistenceChecks` expects full-net payment for cash invoices. `DocumentPaymentControls` includes treasury/other controls. Generic source codes and separate per-payment dates in the workbook were design proposals, not verified ordinary-invoice input fields.
- Immediate partial collection in the import is a confirmed request. Existing settlement tests cover later receipts; the seed helper classifies any positive paid amount as Cash. Neither verifies Credit plus immediate partial collection. Do not reuse that classification as the import rule.
- Import reference, invoice key, serials and the four-sheet arrangement were proposed design decisions. Grouping is necessary; this particular representation is not verified. Backend duplicate protection does not itself justify user-entered technical retry identifiers.
- Tax policies/discount levels are verified branch codes. Proportional movement discount across taxable/exempt lines is user-confirmed intended behavior; the calculator explicitly leaves mixed ItemBased movement allocation unsupported.

The r2 draft above addresses the representational gaps without claiming resolution of the remaining application contracts. This repository contains QA client evidence, not the application save/import implementation. No current form or importer was verified live. `invoice-reference.png` is a printed-layout reference of unverified provenance, not the input form.

# Proposed Excel template schema

Feature SALES-IMPORT-001. Revision EXCEL_SCHEMA r1. 2026-11-04. **Proposed format for Story review, not a verified current ERP import format.** One blank reference `.xlsx` is supplied separately; it cannot be used as proof that an importer exists.

Review artifact: [Sales_Invoice_Import_Template_r1.xlsx](artifacts/Sales_Invoice_Import_Template_r1.xlsx). Four sheets, native RTL sheet-view metadata, blank input data, text-formatted identifier columns, typed date/decimal entry formats and categorical dropdowns. Input formatting extends to 50 rows only for convenience, not as a production capacity limit. No formulas, live master data or implemented import binding are included. Authored with Artifact Tool and visually reviewed; native Excel application interaction was not performed.

## Workbook structure

| Visible sheet | Role |
| --- | --- |
| `دليل التعبئة` | Arabic entry guidance, format/version, field meanings and a few fictional examples outside input tables. No client records or hidden credentials. |
| `الفواتير` | One row per invoice header. Row 1 contains stable Arabic column labels; input starts at row 2. |
| `البنود` | One row per invoice item. Composite invoice key plus unique positive line number. |
| `المدفوعات` | One row per payment/collection. Composite invoice key plus unique positive payment number. Zero rows means no collection for a credit invoice. |

No tax/net/debt formulas in input sheets. The application calculates and previews authoritative totals. The reference workbook has blank input rows; examples appear only in guidance and are not imported. Formatting/validation is helpful only; backend validation is required and must not trust cell protection or a dropdown.

## Header mapping

Canonical keys below are proposed data-contract identifiers, not verified backend DTO field names. Customer/store/item codes are text, including leading zeros and long codes. Dates are actual Excel dates displayed `yyyy-mm-dd`, or strictly parsed ISO dates if explicitly supported by the production parser. Decimal values are numeric, finite and within declared precision/limits. Percentage entry is `10` for ten percent, not the Excel fractional value `0.10` in a percentage-formatted cell.

### `الفواتير`

| Arabic label | Canonical key | Required / meaning |
| --- | --- | --- |
| مرجع الاستيراد | ImportReference | Required stable batch/business reference; one value per workbook. Reuse for correction/retry, not a new random reference after an unknown save. |
| مفتاح الفاتورة | InvoiceKey | Required, unique within reference; not the server invoice number. |
| تاريخ الفاتورة | InvoiceDate | Required accepted document date/period. |
| كود العميل | CustomerCode | Required authorized active customer with correct cash/credit capability. |
| كود المخزن | StoreCode | Required available store linked to current branch. |
| كود المندوب | AgentCode | Required when the applicable manual invoice contract requires it; no assumed global default. |
| نوع السداد | PaymentType | `نقدي` / `آجل`, mapped to the verified application contract at implementation. |
| نوع خصم الإجمالي | InvoiceDiscountType | `بدون` / `قيمة` / `نسبة`. Nonzero invoice discount only for Transaction-level branch context. |
| خصم الإجمالي | InvoiceDiscount | Zero when type is بدون; otherwise valid value/percentage. Blank required value is not zero. |
| ملاحظات | Notes | Optional ordinary notes within current contract limits; not an idempotency store or script. |

### `البنود`

| Arabic label | Canonical key | Required / meaning |
| --- | --- | --- |
| مرجع الاستيراد | ImportReference | Matches a header reference exactly. |
| مفتاح الفاتورة | InvoiceKey | Matches exactly one header. |
| رقم البند | LineNo | Required positive integer, unique within invoice; stable tie-break key for allocation. |
| كود الصنف | ItemCode | Required existing sale-enabled item; resolve one unambiguous code. Barcode alternative is not implicitly supported. |
| كود الوحدة | UnitCode | Required unit valid for that item; conversion and stock effect follow current item contract. |
| الكمية | Quantity | Positive decimal within approved precision/scale; reject text masquerading as quantity. |
| سعر الوحدة | UnitPrice | Nonnegative numeric price, subject to current price/discount permissions. Under PriceIncluded this is inclusive; otherwise it follows that policy's sale price semantics. |
| نوع خصم البند | LineDiscountType | `بدون` / `قيمة` / `نسبة`. Nonzero line discount only for Items-level branch context. |
| خصم البند | LineDiscount | Zero when بدون; otherwise valid value/percentage. Value applies to the whole line amount, not once per unit. |

### `المدفوعات`

| Arabic label | Canonical key | Required / meaning |
| --- | --- | --- |
| مرجع الاستيراد | ImportReference | Matches header. |
| مفتاح الفاتورة | InvoiceKey | Matches one header; a payment row cannot be reused for another invoice implicitly. |
| رقم الدفعة | PaymentLineNo | Required positive integer unique within invoice. |
| نوع المصدر | PaymentSourceType | `خزينة` / `طريقة دفع`. A bank-linked method uses طريقة دفع and its authorized code; do not invent direct account assignment. |
| كود المصدر | PaymentSourceCode | Existing active permitted safe or payment method. Account/bank binding is derived server-side. |
| المبلغ | Amount | Positive numeric amount. Invoice sum rules apply to the rounded authoritative net. |
| تاريخ الدفع | PaymentDate | Required date valid under current cash/receipt contract; do not silently assume today or permit a closed period. |

## Context and extensions

The actual download service must record template/schema version, authenticated company/branch and relevant policy fingerprint. The reference draft cannot invent live context values. The server binds upload/preview/commit to the authenticated context and its own immutable preview state; user-editable metadata is not authority.

No input columns for tax policy, VAT rate, exemption, calculated net/tax, remaining debt, account IDs, posting state or permanent ERP invoice ID. Requests attempting to introduce/override protected fields must fail explicit validation, not be used as trusted values. Visible guide text is not a policy selector.

Activity-required or mandatory cost-center extensions need a defined versioned schema before enablement. Do not add unexplained optional columns with unverifiable identifiers or declare universal activity coverage. Multi-currency import and multiple branch contexts are outside r1.

## Grouping, duplicates and precision

Resolve `(ImportReference, InvoiceKey)` headers first, then attach each line/payment. Reject missing header, duplicate header/line/payment keys, inconsistent reference values and header with no items. Do not merge repeated same-item rows silently; distinct line numbers are distinct lines, subject to the current sales contract.

Normalize codes only using the verified canonical code rules; do not remove leading zeros, stringify a damaged floating-point Excel code, or guess a nearest match. Reject ambiguous/damaged identifiers. Ignore truly blank trailing rows, while a partially populated row is an error. Do not treat hidden/filtered input rows as intentionally excluded; preview all input rows and show the actual count.

Formula cells in import data are rejected rather than trusting cached formula results; external links/macros/encrypted/malformed/over-limit containers are not executed. Formula-looking literal notes/codes remain literal data and must be safely represented in exported error reports. Any numeric threshold must be declared/configured before production enablement and tested at limit−1/limit/limit+1.

## Error/result contract

Preview error record: stage, sheet, original row, column label/key, import reference, invoice key, concise Arabic reason and correction guidance. Sanitize displayed values and do not expose another user's lookup data. Offer a downloadable error report without changing the uploaded input content.

Result record: immutable import job identity/context, invoice key/content fingerprint, `NotStarted / Saving / Saved / Failed / Unknown`, server invoice identity/code if saved, collection identities/status, reason and permitted next action. A lost response is Unknown until status resolves. A later file retry must reconcile recorded Saved units before attempting remaining ones.
