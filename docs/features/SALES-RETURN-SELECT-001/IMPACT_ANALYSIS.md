# Linked sales return line selection impact

## r2 business review reopened

The user requested restarting the feature review. The r1 approvals and prior Demo evidence are historical. The demonstrated two-line ordinary credit invoice populated both lines in the linked draft with row removal; it did not establish default quantities after a prior return or discount apportionment for a partially selected return.

The r2 proposal starts with empty selection. The user chose to retain current quantity entry, block over-returns on save and keep existing return behavior, including the discount calculation. The only product change is selection of source lines. For the global-discount scenario, use the existing delete-unwanted-lines flow as the comparison on equivalent invoices, remaining quantities and policy. Record the resulting discount, tax and net before testing parity. The prior manual revision used a no-discount financial example. The scope remains ordinary linked sales returns.

## r1 design-stage notes (historical)

SALES-RETURN-SELECT-001 r1, 2026-11-15. Scope: new returns linked to ordinary sales invoices.

- User report: the current flow brings in all invoice items and requires removing unwanted rows individually. QA source waits for a source item to populate; it does not establish the complete current screen or that every row is loaded in every context. Inspect the current screen after Story approval in the authorized environment.
- [LinkedSalesReturnTest](../../../src/test/java/Invoice/LinkedSalesReturnTest.java) specifies full, partial and cumulative quantity behavior. [SalesEndToEndTest](../../../src/test/java/Invoice/SalesEndToEndTest.java) covers source identity, stock and credit customer balance in its existing linked-return recipe. These are existing test expectations, not new execution results.
- Preserve source-line identity, including where the same item appears on multiple lines. Verification should follow current eligibility, permission, quantity, tax, discount, stock, customer and audit rules. Selection changes the set of submitted return lines; the server still validates them. Verify integration with existing totals and persistence after the application contract is available.
- Default empty selection is a proposal included in Story r1 for approval. Exact layout and handling of unavailable lines belong to design review. Ordinary full returns remain reachable through Select All. Free returns, invoice edits and other transaction screens are outside this change.
- At initial r1 review, production application source and current live screen details were unavailable. See the subsequent Demo observation recorded above. The application architecture summary serves as discovery context.
