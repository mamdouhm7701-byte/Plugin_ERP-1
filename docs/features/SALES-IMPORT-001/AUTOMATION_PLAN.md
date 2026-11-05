# Scoped preparation notes

SALES-IMPORT-001 r2. Pending Story approval and real application implementation/contracts. No new POM/Test Class or test execution performed.

- Use the simple UI-D2 screen/modal. Verify actual selectors/services before implementing import automation in the existing sales POM composition.
- Reuse existing sales fixtures/readback, policy/calculation expectations and collection/stock assertions. The mixed-tax proportional allocation confirmed by the user remains intended behavior, not existing oracle support.
- Cover M01-M10 with meaningful data for the three tax policies, two discount levels and value/percentage forms; do not impose an exhaustive product matrix as a user-review requirement.
- Keep authorization, precise money/stock effects, duplicate protection and safe failure handling in existing application/service contracts. Do not build a new job dashboard, recovery screen, global framework or policy editor for this task.
- Resolve actual file fields, rounding/zero-net behavior, context-required inputs and invoice/collection consistency with the developer's service contract. Earlier detailed notes are references, not independently approved requirements.
- Execute only task/Story-authorized verification. Live environment/data scope is still unspecified; clarify it before dependent live work. No CI, delivery, production changes, commit or push is included.
