# SALES-IMPORT-001 - Simple sales Excel upload

Current review: **User Story r2**, pending approval. The user requested shorter wording and a simpler screen. Business scope remains ordinary invoices with the confirmed tax, discount and cash/credit/partial-payment requirements.

**Template correction (2026-11-04):** the user rejected the r1 workbook; preserve it as history only. A [corrected r2 review workbook](../../../outputs/sales-import-20261104-r2/Sales_Invoice_Import_Template_r2.xlsx) now has three input sheets, price-list/due-date fields and explicit treasury/payment-method columns, without user-entered retry references. [EXCEL_SCHEMA.md](EXCEL_SCHEMA.md) maps the inputs to source and records remaining application-contract gaps. This is a draft for review, not a verified live import format.

Start with [the short Arabic Story](USER_STORY.md) and [one-screen design UI-D2](UI_DESIGN.md). [Ten practical manual cases](MANUAL_TEST_CASES.md) are prior drafts. Review the current screen and proposed design after Story approval, and review manual cases after design approval.

Developer references: [traceability](TRACEABILITY_MATRIX.md), [preparation notes](AUTOMATION_PLAN.md), [financial examples](FINANCIAL_EXAMPLES.md), [source evidence](SOURCE_REVIEW.json), and [approval record](APPROVAL.md). Detailed earlier impact/schema notes and the workbook remain reference proposals, not extra approved scope or additional product screens.

Historical material: [r1 snapshot](archive/r1/SOURCE_DOCUMENTS.json) and the r1 workbook/PDF under artifacts. The 33-page PDF describes the superseded r1 review, not the current r2 Story. No new PDF is needed to review r2 in chat. No application or automation implementation has been performed for this feature.
