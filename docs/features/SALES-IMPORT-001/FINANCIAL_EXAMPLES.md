# Exact reference financial examples

Feature SALES-IMPORT-001. Revision r1. 2026-11-04. Designed values, not executed results. Reference VAT is 15% as used by the current project oracle; production rate/context remains server-owned. The user's proportional ItemBased transaction-discount rule is explicit new intended behavior; current `calculateMovementDiscount` does not implement it.

## Base recipes and expected totals

Two lines, quantity 1 each. T is taxable and E is exempt under ItemBased only. NetBased/PriceIncluded follow the existing project's no-item-exemption contract. Noninclusive unit prices are 100 each; inclusive unit prices are 115 each. For Items-level discount only T has 10% or its equivalent fixed value (10 noninclusive, 11.50 inclusive). For Transaction-level discount use 10% or its equivalent fixed value (20 noninclusive, 23 inclusive), allocated proportionally across both lines. No combined item+transaction discounts.

| Data ID | Tax policy | Discount level | Representation / input | Gross | Discount | Before VAT | VAT | Net |
| --- | --- | --- | --- | ---: | ---: | ---: | ---: | ---: |
| F01 | NetBased | Items | Value 10 on T | 200.00 | 10.00 | 190.00 | 28.50 | 218.50 |
| F02 | NetBased | Items | Percentage 10 on T | 200.00 | 10.00 | 190.00 | 28.50 | 218.50 |
| F03 | NetBased | Transaction | Value 20 | 200.00 | 20.00 | 180.00 | 27.00 | 207.00 |
| F04 | NetBased | Transaction | Percentage 10 | 200.00 | 20.00 | 180.00 | 27.00 | 207.00 |
| F05 | ItemBased | Items | Value 10 on T | 200.00 | 10.00 | 190.00 | 13.50 | 203.50 |
| F06 | ItemBased | Items | Percentage 10 on T | 200.00 | 10.00 | 190.00 | 13.50 | 203.50 |
| F07 | ItemBased | Transaction | Value 20 | 200.00 | 20.00 | 180.00 | 13.50 | 193.50 |
| F08 | ItemBased | Transaction | Percentage 10 | 200.00 | 20.00 | 180.00 | 13.50 | 193.50 |
| F09 | PriceIncluded | Items | Value 11.50 on T | 230.00 | 11.50 | 190.00 | 28.50 | 218.50 |
| F10 | PriceIncluded | Items | Percentage 10 on T | 230.00 | 11.50 | 190.00 | 28.50 | 218.50 |
| F11 | PriceIncluded | Transaction | Value 23 | 230.00 | 23.00 | 180.00 | 27.00 | 207.00 |
| F12 | PriceIncluded | Transaction | Percentage 10 | 230.00 | 23.00 | 180.00 | 27.00 | 207.00 |

For F07/F08 each line receives 10 discount, so taxable base is 90, VAT = 90×0.15 = 13.50, exempt net =90 and invoice net =193.50. All examples independently derive from input recipes, not from the application's returned totals.

## Payment variants

For each F01..F12 use six independent payment variants. N is that row's expected net, all in the same configured currency/precision. Use independent owned records for every invocation, with sources already verified in the fixture context.

| Variant | Input | Expected paid / remaining / debt change |
| --- | --- | --- |
| P01 | Cash, one Safe payment N | Paid N; remaining 0; customer net debt change 0; safe effect verified against its correct signed contract. |
| P02 | Cash, one authorized bank-linked PaymentMethod N | Paid N; remaining 0; customer debt 0; correct method/account binding. |
| P03 | Cash, Safe 50 and PaymentMethod N−50 | Paid N once; remaining 0; each source changes only its own amount. |
| P04 | Credit, no payment rows | Paid 0; remaining N; customer net debt change N. |
| P05 | Credit, PaymentMethod collection 50 allocated to this invoice | Paid 50; remaining/debt N−50; one linked collection, no repeated stock effect. |
| P06 | Credit, allocated collection(s) totaling N | Paid N; remaining/debt 0; original credit transaction type retained, no implicit reclassification. |

This is **72 designed financial/payment invocations** (12×6), not 72 executed or passing cases. Payment source signs must be asserted through the correct existing financial contract rather than assuming every source/account has the same debit/credit presentation.

Stock expectation for these stock-item fixtures: T and E each decrease by one base unit once; unrelated owned store unchanged; collection does not move stock. No automatic posting is requested.

## Rounding/allocation boundaries

- Proposed largest-remainder example: three lines of 100 each, transaction discount 1.00 at two-decimal allocation precision. Raw shares are 1/3 each; LineNo 1 receives 0.34 and LineNo 2/3 receive 0.33. Sum =1.00. If only LineNo 1 is taxable under ItemBased at reference 15%, taxable base 99.66, VAT 14.95, total before VAT 299.00 and net 313.95. This is a proposed r1 approval decision, not verified application parity.
- Add independent half-cent, fractional quantity, unequal line-value and different supported-unit examples before boundary automation. Obtain the canonical rounding contract; do not let tolerance decide acceptance.
- A 100% discount is within the percentage input boundary, but whether a zero-net invoice may persist depends on the existing sale contract, currently OPEN. Do not fabricate either acceptance or rejection of its save.
