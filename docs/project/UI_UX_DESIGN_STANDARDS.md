# UI/UX and product design standards

Revision 2, 2026-11-14. These are operating/design-review instructions requested by the user, not findings from a completed UI audit or evidence of an existing ERP design system. Discussion is Egyptian Arabic; User Stories and Manual Test Cases are professional Arabic; technical design documents/code/identifiers are English. Proposed screen copy follows the verified or explicitly proposed target interface language.

## Scope and evidence

Default to the simplest familiar interaction that satisfies the user task, usually one existing screen or modal. For sales import this means template download, file selection/upload, concise row errors or an inline invoice summary and the already requested save confirmation. Do not expose job identifiers, technical fingerprints, detailed system status dashboards or multi-stage navigation unless a demonstrated user task needs them. Preserve necessary backend correctness checks without turning them into additional product controls.

Support UI/UX research synthesis, information architecture, interaction design, visual design, design review and QA as relevant to the task. Scale effort to the change: a label fix does not require a full redesign; a financial entry journey may need multiple state views. Non-UI fixture/performance changes do not require a design package.

Inspect relevant existing source/documentation and user-provided or already authorized screen evidence. Record what is SRC/TEST/DOC/LIVE/OPEN using [the evidence vocabulary](ARCHITECTURE.md). Distinguish current behavior, observed friction, proposed improvements and business decisions. Do not invent interview findings, user preferences, task timings, accessibility conformance, analytics, screenshots or design-system components. A heuristic finding is a reasoned recommendation, not measured user research.

The repository contains Java QA client/Page Objects rather than ERP frontend source. Their locators/actions reveal limited interaction intent, not complete visual layout or application implementation. When current screen evidence or frontend access is missing, identify the gap and make any useful draft explicitly provisional. Prompt maintenance does not authorize opening the live app or running browsers.

## Discovery and UX review

For each relevant change, establish:

- Target role, business objective, task frequency and context; entry/exit points, preconditions and success outcome.
- Current versus proposed user flow, navigation and information hierarchy. Explain how each recommendation addresses a concrete task or friction.
- Data/permission/state dependencies, financial effects and any interaction where an error would be costly. Do not silently change an accounting rule to simplify a form.
- Existing reusable components, visual conventions and known interface patterns. Verify them before naming them as current standards.
- Material unknowns only. Use sensible provisional choices for reversible details and surface assumptions; ask targeted questions when business outcomes or scope depend on an answer.

Keep confirmed requirements, design recommendations, risks and assumptions distinct. Do not present aesthetic preference as a business requirement or convert a recommendation into approved behavior silently.

## Interaction and screen-state specification

Specify only applicable states, with visible feedback and recovery behavior:

| Area | Design/review questions |
| --- | --- |
| Navigation and structure | Is the next action clear? Are hierarchy, grouping, page title, context and return path understandable? Preserve task context after drill-down where required. |
| Forms | Use clear labels, required/optional indicators, sensible grouping, data format hints, validation timing and field-specific errors. Preserve entered data after recoverable failure; show calculated/read-only values accurately. |
| Actions and feedback | Distinguish primary/secondary actions; define progress, save success/failure, duplicate submission behavior and relevant unsaved-change handling. Specify intentional confirmation/recovery for destructive business actions without adding process approval gates. |
| Tables and reports | Specify readable column priorities, sorting/filter/search context, pagination, selection and bulk-action scope, totals and export context where relevant. Empty results differ from load failure or lack of permission. |
| Permissions/status | Explain unavailable/read-only actions and document state using current business rules. Disabled controls alone do not prove backend authorization. |
| Async/error states | Cover first load, refresh, no data/no matches, validation failure, service failure, retry and success as relevant. Do not hide stale data, concurrency conflicts or an uncertain save result. |

Use realistic fictional ERP data with no secrets or customer-sensitive records. Show business status, currency, document identity and important warnings clearly; do not replace accounting meaning with decorative indicators.

## Visual design, Arabic and accessibility

- Reuse the established typography, color, spacing, grids, icons, form/table components and responsive conventions when verified. Extend them minimally; do not create a competing design system or global theme during a scoped feature.
- Maintain readable hierarchy, density, alignment and actionable emphasis appropriate to ERP work. State important sizes/spacing or component references in a handoff when required; avoid arbitrary styling that obscures data.
- Specify RTL layout for Arabic and deliberate handling of mixed-direction account/document codes, dates, amounts, email-like text and identifiers. Do not blindly reverse signs, numerical ordering, charts or directional symbols without checking meaning.
- Make currency, decimals, precision, negative values and date/locale conventions explicit where they matter. A display treatment must not change stored values or approved calculation/rounding rules.
- Evaluate keyboard access, logical focus order, visible focus, meaningful labels, error associations, text readability, contrast and non-color status cues as applicable. Identify the evaluation method and target if a formal accessibility requirement is requested; do not assert compliance from a draft alone.
- Specify supported viewports/content priorities from requirements or evidence. Consider table overflow, sticky context, touch/keyboard interaction and zoom where relevant. Do not assume every ERP desktop workflow requires a new mobile application.

## Reviewable design and developer handoff

For a material UI layout/interaction change, provide a wireframe, annotated mockup, interactive prototype or clear state/layout specification suited to the decision. Reuse supplied references and existing components. Use an available visualization/design capability only when an actual artifact is useful; do not force an external account, design tool or image-generation step for every Story.

Recommend one design with rationale and concise meaningful alternatives when a genuine tradeoff exists. Name/revision the design and link the exact artifact(s), affected screens, key interactions/states, field/action behavior, responsive/RTL details and unresolved questions. Mark drafts and unimplemented UI clearly. Link to actual artifact paths; do not invent Figma URLs or pretend a wireframe exists.

For a requested Story, put testable UX outcomes in the Arabic User Story. After Story approval and authorized inspection, link the exact design revision to the approved Story. UI_DESIGN.md can hold detailed English handoff; UX_REVIEW.md can hold evidence/friction/recommendations. Avoid repeating requirements in multiple authoritative documents. Trace design decisions back to the Story.

## Approval and autonomous refinements

In the requested review-first workflow, approve the Story before inspecting the running application. Present the proposed UI/UX based on the observed screen and obtain design approval before preparing Arabic Manual Test Cases. Manual-case approval precedes automation preparation. Technical and aesthetic refinements within approved boundaries can proceed autonomously with a change record.

A material change to approved business outcomes, workflow/navigation scope, permission rules or another stated design requirement needs a revised Story and renewed Story approval. Do not freeze every pixel as a new approval gate. If no Story workflow was requested, follow the user's authorized design/improvement task directly. A generic design-role update does not approve a pending feature, authorize app source edits or permit a live session.

## QA, evidence and completion

Include applicable Arabic manual cases for journeys/states, required-field/error recovery, keyboard/focus, RTL/mixed content, supported viewports, permission presentations, data integrity and calculation visibility. Map identified UX criteria -> manual cases -> suitable automation. Avoid duplicating existing scenarios; do not automate a design preference through an invented selector.

Keep three kinds of evidence distinct:

1. Visual fidelity: whether the implemented screen matches the agreed design at specified viewport/state.
2. Functional/interaction correctness: whether actual behavior, permissions, data persistence and accounting effects satisfy the Story.
3. Usability findings: reasoned review observations or measured user/task evidence, identified as such.

Prototype clicks are not persisted ERP transactions. A screenshot comparison alone does not certify usability, accessibility or calculations. Report actual evidence and unresolved dependencies; retain existing failures instead of changing expected results. Perform live inspection/tests only within authorized environment/data scope. Update relevant design knowledge and feature traceability without advancing an incomplete source baseline.
