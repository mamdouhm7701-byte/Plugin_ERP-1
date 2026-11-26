# POS-BOUQUET-001 — UI-D1

2026-11-18. PROPOSED / pending design approval. Story r1 approved in chat; r1.1 documents the user's explicit mixed-invoice clarification. No application implementation, manual-case approval or automation preparation.

## Verified screen evidence

LIVE: Cloud Demo `rawdadonia.plugin-erp.com/#/point-of-sale`, main branch, 2026. Read-only inspection after Story approval. First navigation displayed the missing-default-customer warning. The user corrected the setting and asked to continue; reload displayed POS. The assistant did not change branch settings or save data.

Current screenshot: [POS screen](evidence/pos-demo-current.jpg). It shows the light theme, purple actions/totals, cyan separators, barcode/name search, cash/credit selector, invoice-details toggle, main invoice area, left payment section and existing save/print actions. The invoice area was empty. Populated rows, bouquet editor and bouquet print grouping are proposed, not observed application capabilities.

SRC/TEST: `PointOfSalePage` exposes barcode item entry; `CounterDocumentLines` exposes line quantity/removal. `AddProductsTest.AddComponent` asserts saved product components. This does not establish transaction-specific bouquet composition support.

## Proposed interaction

1. Add **إضافة بوكيه** alongside the existing invoice toolbar above item search. Ordinary item entry stays available through the current search.
2. Open one dialog with **اسم البوكيه في الفاتورة**, default **بوكيه** and editable. Show selected flower names, existing prices, editable quantities and remove controls. Add flowers using one picker plus quantity and **إضافة**.
3. Display a read-only calculated bouquet total. **إضافة للفاتورة** inserts the group; **إلغاء** discards the pending composition. On edit, **حفظ التعديل** replaces only that group's contents. No independent price input.
4. In the cashier's invoice, show the group name, a compact component summary, total and **تعديل البوكيه**. Ordinary items remain separate, including when an ordinary item is also a component of a bouquet. All invoice totals include both types. Each group needs a separate identity; matching display names must not merge different compositions.
5. The printed group line has only its chosen name and total. Ordinary items retain the current print behavior. Prototype **معاينة الطباعة** is a review control to demonstrate grouping, not a requested replacement of the production **حفظ و طباعة / TAB** flow. Full production invoice/receipt templates have not been inspected; the short receipt is illustrative.

Interactive review: `C:/Users/pcx/.codex/visualizations/2026/11/01/01a197cd-40c9-7fa1-a438-cf9b6424b402/pos-bouquet-design.html`.

The header image comes from the actual screenshot; the invoice body/editor is a proposed reconstruction using that screen's visual language. Fictional prices: red flower 20, white 10, pink 15; sample bouquet 5 red + 3 white = 130, plus an ordinary greeting card = 25, invoice total = 155. These are not tenant records or verified inventory balances. Zero taxes/discounts are illustrative only; there is no new tax or discount calculation policy.

## Integrity and handoff

Preserve component links and existing item/unit, stock, cost, tax, discount and permission rules. Grouping is a presentation and composition relationship, not an additional stock deduction for a separate bouquet item. Aggregate consumed quantities across grouped and ordinary lines, with no duplicated consumption. Editing before save must use the final component quantities. Existing saved-invoice editing and a new returns workflow are outside this design; retain composition links so later work can trace the original sale.

Use existing quantity precision and validation per item/unit; whole-unit flowers in the prototype are illustrative, not a new universal quantity restriction. Production prices come from the existing pricing rules. Mixed tax/component-discount allocation must retain current application policies and be verified from application source before implementation; the QA repository cannot establish backend support. Do not hide component tax or accounting data solely because the receipt groups the line.

Accessibility: native labeled controls, focus entry/return, local Tab containment and Escape/cancel. Arabic RTL with LTR numeric inputs/amounts. Responsive dialog/layout rules are provided; a mobile browser review and formal accessibility audit were not performed.

## Prototype verification only

- JavaScript syntax checked locally.
- Browser-reviewed initial mixed invoice and edit dialog. Renamed the group to **هدية ورد** and changed red quantity from 5 to 6: group 150, ordinary item 25, invoice 175.
- Browser-reviewed print preview: **هدية ورد 150** and **كارت تهنئة × 1 25**, total 175, with no flower component names in the printed group.
- Browser-added another group with 2 red flowers = 40: previous group 150 + new group 40 + ordinary item 25 = 215.
- Screenshots: [mixed invoice](evidence/ui-d1-mixed-invoice.jpg), [editor](evidence/ui-d1-edit-bouquet.jpg), [print preview](evidence/ui-d1-print-preview.jpg).

These checks validate the local design interaction only. No ERP invoice, stock deduction, production print, financial calculation or functional case has been executed for this feature. Next stage: user approval of UI-D1, then Arabic manual cases for their separate approval.
