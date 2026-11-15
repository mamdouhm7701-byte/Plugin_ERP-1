# Linked sales return selection

UI-D1, 2026-11-15. Based on approved Story r1. Pending design approval.

Observed on Cloud Demo in a task-owned Public branch. One ordinary credit invoice was saved with two test lines. Opening its linked return draft populated both lines, showed the remove icon per row and included both lines in the existing summary. No return was saved. The local QA capture is at `target/linked-return-ui-review/linked-return-draft.png`.

Proposal for the existing line grid:

- Use a checkbox per eligible source line. Start with all boxes clear. Keep unselected lines visible and use selection to include or exclude them. Retain source identity when names or barcodes repeat.
- Put «اختيار الكل» and «إلغاء الكل» above the grid with a selected-line count. Select All applies to all eligible lines. Fully returned lines, if displayed, are unavailable for selection.
- Use the existing quantity controls for selected lines and the existing side summary for current totals calculated from them. Keep the existing Save and Save and Print actions unavailable when selection is empty and display «اختر بندًا واحدًا على الأقل للحفظ.».
- Prefer checkboxes in place of row removal for this linked creation flow, so a cleared line stays available for reselection. Keep keyboard access, visible focus and labels tied to each source row.

The interactive review shows the selection controls and a sample subtotal using fictional data. Detailed financial calculation, eligibility and persistence use the existing return rules. Final integration with the application remains pending.
