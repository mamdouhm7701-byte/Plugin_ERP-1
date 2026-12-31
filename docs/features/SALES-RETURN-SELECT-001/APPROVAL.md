# SALES-RETURN-SELECT-001 approval record

## Superseded by Azure 8625 (2026-12-31)

The delivered feature follows card 8625, not this proposal: linked returns open with every line selected, and one header checkbox selects or clears all. See the [8625 cases](../../testing/SALES_RETURN_SELECTION_8625_AR.html). The r2 Story below was never approved.

## Active review

- Story r2: PENDING. SHA-256 (UTF-8, LF): `6a9590545ae62202f657b9fc1893959ae4a1fffd8e055cf9b5612c55376564d9`. User decision on quantity: «كمل تمام وهنسيب ان الحفظ يمنع التجاوز». The user also clarified «الخصم بنفس السلوك الحالى احنا مش هنغير اى سلوك». These decisions cover the quantity rule and existing return behavior. Approval of the complete r2 Story is pending.
- Design, manual cases and automation: await the applicable r2 stages.

## Prior review cycle (historical)

- Story r1: APPROVED (2026-11-15, Africa/Cairo). SHA-256 (UTF-8, LF): `9d6cb6f5c529de26be1943fdbc53e36de857519c2312507c5086b213e2c08f26`. The requesting user replied «موافق» to the review of r1 and its empty initial selection.
- UI/UX: UI-D1 APPROVED (2026-11-15, Africa/Cairo). SHA-256 (UTF-8, LF): `8e00ddf5438fed30c57f7687309efc6a9869544ff94105c012b43057b3ebcefd`. The requesting user replied «تمام مناسب» to the proposed design.
- Manual Test Cases r1: PENDING. SHA-256 (UTF-8, LF): `bc5e1353da01e098d3d2b063ed9eac45e89c50e13d8774dc0a6e3856e24b9d45`. Six cases designed for review. Execution has not started.
- Automation preparation: awaits manual-case approval. Implementation and execution scope follow actual authorization.

The user authorized Cloud Demo and replied «اللى انت محتاجه ضيف» when asked about preparing test items and stock on a dedicated branch. One owned test invoice was saved and its linked return draft inspected without saving the return. Fixture journals were cleared by owned cleanup, and branch deletion was verified by readback.
