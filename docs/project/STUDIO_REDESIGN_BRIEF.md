# Studio redesign brief — R1

Status: proposed, not approved or implemented. Prepared 2026-12-04 for Lovable and Figma. Neither provider has received this brief yet; their connections are pending.

## Product and evidence

Design Plugin ERP Test Studio, an Arabic RTL workspace for selecting, configuring, monitoring and reviewing automated ERP tests. It is not the ERP application's sales/accounting interface. Primary assumed users are QA engineers and the project owner; no user research is claimed.

Static source reviewed: studio/src/main.tsx, StudioOverview.tsx, SuitePicker.tsx, GuidedSetup.tsx, RunMonitor.tsx, studioModel.ts, RunOptions.tsx and studio.css. Existing frontend: React 19, TypeScript, Vite, CSS and motion. Existing navigation covers overview, test explorer, setup, monitor, history, reports and GitHub Actions. Existing capabilities include local/remote runs, suite selection, environment/account/activity configuration, run lifecycle, reports, browser previews and capability-dependent retry/control actions.

Reference HEAD: dcb9929b2eaf20c79761813bb3e667659def0afe, branch codex/verified-migration-20261203. Historical repository baseline a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a is an ancestor. Studio was added after that baseline; it is not covered by the original manifest. A pre-existing local RunMonitor.tsx wording correction distinguishes case totals from execution-result counts; preserve that meaning. This is a focused design discovery, not a complete repository synchronization. Baseline remains unchanged. No running UI was observed or tests executed.

## Recommended direction: a focused test workspace

Organize around three tasks: prepare a run, follow its execution, understand its outcome. Use a compact right navigation rail and a persistent context header. The header must identify workspace, execution target and relevant environment/account without revealing credentials. ERP, HR and the isolated Cost V2 workspace must remain separate; do not propose a merged suite catalogue or imply switching an active run's context is safe. Verify workspace-switching support before implementation.

1. Home: current run and next useful action first, recent runs second. A blocked cleanup state takes priority over decorative metrics. Avoid invented quality scores and unsupported coverage percentages.
2. Prepare: searchable test catalogue with module/screen and existing Smoke/Sanity/E2E/Regression levels. Show selection details alongside configuration and a persistent run summary. Keep essential environment, account and execution target visible. Reveal advanced resource/sharing settings progressively. Respect local-only suites and current remote eligibility.
3. Monitor: prominent lifecycle stage, current activity and elapsed time; separate case totals/remaining counts from passed/failed/skipped execution-result counts. Provide browser previews only when available. Put failure details and existing report links within reach. Keep local and GitHub capabilities visibly distinct.
4. Results/history: dense, readable run list with status, time, suite and available counts. Open a run detail view with evidence/report actions. Retry only when supported. Preserve the original failed attempt; a retry must never overwrite its evidence. Report sending must remain an explicit action.

## Interaction and state requirements

- Show preparation, execution, cleanup and completion separately. Tests finishing does not mean cleanup succeeded.
- Explain blocked recovery, stopped-without-cleanup and uncertain remote dispatch states. Never automatically launch, retry, recover, delete data or send reports from a prototype.
- Distinguish pause, resume, stop with cleanup and stop-only according to existing runtime capabilities. Unsupported actions need explanatory copy, not fake working controls.
- Treat missing counts as unavailable, never zero. Label a saved remote snapshot and connection loss; do not present stale data as live.
- Include empty catalogue/search, unavailable report, loading, validation failure and service failure states. Preserve selections after recoverable errors.
- Use fictional fixtures only. Mark all prototype runs and results as demo data. No API keys, credentials, tenant details, repository access or real ERP integration.
- Arabic RTL; isolate paths, IDs, timestamps and codes in LTR spans. Use visible keyboard focus, labels, text plus icons for statuses and reduced motion. Target readable contrast and keyboard operation; do not claim validated accessibility compliance.
- Desktop-first at 1440 and 1280 pixels. At 1024 collapse navigation; smaller layouts prioritize status and primary task, with intentional table overflow. These sizes are proposed, not verified support commitments.

## Visual direction

Calm light working surface, dark navy navigation, restrained blue primary actions, semantic warning/error/success colors and readable Arabic typography. Use compact tables and moderate spacing rather than oversized dashboard cards. Typography, density and hierarchy serve investigation and repeated operation. A dark variant is optional after the main journey works; it is not the central deliverable.

## Lovable assignment

Create an isolated interactive concept using mock data only. Deliver the prepare → monitor → result journey, plus a failed run with blocked cleanup and an unavailable-count remote snapshot. Reuse React/TypeScript concepts that can be mapped back to the existing components. Do not modify this repository, publish publicly, connect a backend, add authentication/database services or introduce a framework dependency into the real Studio. Provide the preview, key interaction rationale and a mapping from proposed views to current source components. Distinguish demo interactions from existing runtime capabilities.

## Figma assignment

Create an editable Arabic RTL design proposal for the same journeys and states, with a clickable prototype where supported. Include desktop home, prepare, monitor, results/history and failure detail views; compact navigation variant; components for context header, suite selector, run summary, lifecycle, counts, evidence links and state banners. Annotate unavailable counts, stale snapshots, cleanup blocks and local/remote action differences. Explain how the hierarchy improves actual test work. Do not fabricate screen observations, research findings or integration features.

## Review criteria

A reviewer can identify the selected test scope and target before starting; distinguish active tests from cleanup; tell unavailable counts from zero; find a failed run's evidence; understand which actions are supported; and keep ERP/HR/Cost V2 context separate. Evaluate these task outcomes before aesthetic preference. This brief proposes UX, not new business rules or authorization for live execution.
