# SALES-IMPORT-001 - Approval record

2026-11-04. Current Story: r2. State: **PENDING**. The Story remains the next approval. The 2026-11-15 review workflow applies to subsequent stages.

The user subsequently requested continuing template correction. The r2 Excel review draft is preparation, not application implementation or an approval response. Story/UI/manual source revisions and their approval status below are unchanged; EXCEL_SCHEMA.md records draft field mapping and unresolved contracts.

Hash convention: the existing table hashes use UTF-8 text normalized to LF. Current Windows CRLF copies normalize to the same hashes; line endings do not constitute a Story revision or approval.

| Document | Revision | SHA-256 | Approval |
| --- | --- | --- | --- |
| [User Story](USER_STORY.md) | r2 | `ee864bc0b8d3795380c148f424029899da686f8a6cefe0c306011c231bf92202` | PENDING |
| [UI design](UI_DESIGN.md) | UI-D2 / r2 | `93d39054a8c5c8806509376029b2e366d979d48242828a3350203fb7687e2a65` | Prior draft. Review after Story approval and screen inspection |
| [Manual cases](MANUAL_TEST_CASES.md) | r2 | `501687c0fe09e7cf30b2e15d4b0ad0fff7a20a2851a3b118a10b53ac7f84c47c` | Prior draft. Review after design approval |

The user requested simplification of wording, documentation and screen. That is not approval to implement the feature. No actual Story approval response/approver/time has been recorded. r1 was pending and is now superseded, not retroactively approved.

r2 keeps user-confirmed tax/discount/cash/credit/partial-collection rules and preview/save confirmation in one screen. Earlier r1 technical proposals, 72-invocation matrix and 33-page PDF are developer/history references only. No additional product workflow or a specific new rounding/recovery architecture is part of Story approval.

Application UI/backend contracts are not available here; no automation or ERP execution has occurred. Pure local preparation may follow approved scope. Clarify any missing live environment/data scope before dependent operations; do not request a redundant approval for an already authorized scope. Production, CI, report delivery, commit/push remain outside this task.

History: r1 snapshot preserved in archive/r1/SOURCE_DOCUMENTS.json. r2 supersedes it following explicit user feedback. Existing unresolved service behavior must be verified during preparation; do not invent expectations or change financial rules to simplify the UI.
