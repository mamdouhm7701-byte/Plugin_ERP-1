# Kitchen board fixes for the ERP frontend

Proposed changes for the application repository. The Java QA project does not contain the current Vue components. These snippets use the retained restaurant board, menu and table implementations as references. Confirm the current property names and list response before integrating.

[Test run 52750514745](https://github.com/mamdouhm7701-byte/Plugin_ERP-1/actions/runs/52750514745/job/163266020099) saved delivery order 15. Its card had an empty type header. In the completed invoices dialog the search input was inside a hidden toolbar. Both comparison rows were already visible.

## Order type

In the dedicated Test branch verification on 2026-12-30, the board's live order list contained the strings `Delivery` for card 3, `External` for cards 4 and 6, and `Internal` for card 5. Card 5 displayed table 3. The other three cards displayed no type. The retained renderer compares only lowercase strings and numbers. Confirm the current renderer and normalize the list value in both layouts and the completed invoice type formatter. Preserve the original row and payload.

```js
function kitchenType(value) {
  switch (String(value ?? '').trim().toLowerCase()) {
    case '1': case 'internal': return 'internal'
    case '2': case 'external': return 'external'
    case '3': case 'delivery': return 'delivery'
    default: return null
  }
}
```

Expose the helper through the component's existing methods. Use `kitchenType(order.restaurantInvoiceType) === 'delivery'` and the equivalent external check on the existing translated spans. Keep the table badge logic. Use the same keys in the completed formatter and leave unknown types unlabelled. If the list omits the type entirely, correct its projection at the source. Do not infer type from a missing table.

## Completed invoice search

The retained classic table hides the options row when Excel and PDF are both disabled. Keep export permissions unchanged. Keep the existing `hideOptions` restriction and include search when deciding toolbar visibility. The archived property spelling is `visiable`.

```js
function hideClassicToolbar({ hideOptions, excelButton, pdfButton, searchInput }) {
  return !!hideOptions || (excelButton.visiable === false &&
    pdfButton.visiable === false && searchInput.visiable !== true)
}

function completedInvoiceFilter(currentFilter, context) {
  const query = { ...currentFilter, isComplete: true }
  const code = String(context.filter ?? '').trim()
  if (code) query.Code = code
  else delete query.Code
  return query
}
```

Bind the classic toolbar's existing `d-none` condition to `hideClassicToolbar(this)` via a computed property. The modern toolbar already checks the search option. In the kitchen `refreshItems(context, callback)` provider, pass `completedInvoiceFilter(this.filter, context)` to `getFilterObj` after setting the sort order. The restaurant menu uses `Code` against the same endpoint. Preserve date and table constraints, reset pagination on search changes, and use the provider's total count. Check that clearing search removes the code from the next request.

## Verification

Check the displayed type on a delivery card and an external card in both layouts. Verify that an internal order still displays its table. With exports disabled, search for the first of two completed invoice codes, check that only the matching invoice remains, then clear search and confirm that both return. Verify this from a later page as well. The pure functions can be exercised offline. Browser rendering and server filtering require the current application.
