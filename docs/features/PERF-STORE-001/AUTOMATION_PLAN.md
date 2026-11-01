> Current status update, 2026-11-01: routine improvement was directly authorized after this design. The automatic document gate is superseded; r1 documents are not retrospectively approved. Opt-in code is now prepared; see [actual implementation and verification](AUTOMATION_REPORT.md). Historical design statements below describe the original proposal, not its current implementation status.

# PERF-STORE-001 — Automation preparation plan

Revision: r2 (approval-policy alignment only). Date: 2026-11-01. Status: AWAITING_STORY_APPROVAL.

No automation or execution has been performed by this package. Only User Story r2 approval is required; manual design and this plan need no separate approval. After Story approval, prepare/refine implementation autonomously and execute only explicitly authorized verification/environment/data scope. Missing live scope is a clarification dependency, not a second routine approval gate.

## Intended architecture

```mermaid
flowchart TD
    R[Root business run and immutable profile] --> W[Run / profile / worker store owner]
    W --> J[Durable pool and borrower journal]
    W --> S[Lazy owned store slots and backing dependencies]
    A[Eligible class A with its own browser and mutable fixtures] --> L[Guarded borrower acquire / release]
    B[Eligible class B with its own browser and mutable fixtures] --> L
    L --> W
    R --> C[Final scope cleanup after all dependent owners release]
    C --> D[Original sequential membership / store / account cleanup]
    D --> E[Confirmed absence then branch cleanup]
    J --> F[Explicit exact recovery through existing cleanup runner]
```

The owner persists identities and state, not a WebDriver. An active class supplies its own guarded session for operations. Later sessions must revalidate the same immutable scope. Pooling does not reuse a browser or make WebDriver thread-safe.

## Existing components to reuse

- Module store/account recipes and record models reached from `SalesTestData`, `PurchaseTestData`, `StoreTestData`, `ProductsTestData`; `SalesBranchStores` is a verified provisioning/linking reference.
- `FixtureSession`/`FixtureContextGuard`, branch-profile verification, `FixtureOwnership`, `OwnedBranchStoreMembership` and `BranchMutationLock` for identity/context/link safety.
- `FixtureJournals`/`FixtureRecoveryJournal`, pending-write handling, `FixtureRecordSearch` and original sequential `FixtureCleanup`/`FixtureRecordDeletion` for durable dependency-aware cleanup. No `Promise.all` DELETE path.
- `BusinessRunListener`, `NativeInteractiveSuiteListener`, `BusinessSuiteScheduling`, `ParallelSuitePlanner` and profile-specific XML review boundaries for run/worker lifetime.
- `CleanupRunCatalog`, `CleanupRunExecution`, `BusinessBranchCleanup.pendingRecovery` and exact recovery entry points for operational recovery.
- `RunPerformance` and existing per-record cleanup evidence for completed measurements; counts and outcomes stay separate from times.

Some module helpers are package-private and hold their current driver. Approved preparation must choose the smallest explicit provider/facade boundary that reuses their creation/deletion recipes while allowing durable rebinding. Do not claim a generic cross-module pool API already exists, copy a second Vue bridge, or hide ownership transfer in a static map.

## Proposed changed-file boundaries

| Area | Planned preparation |
| --- | --- |
| `src/test/java/TestSupport` | Small explicit pool-scope/lease/journal abstractions and local contracts as needed. Proposed names are not existing components. Keep each class within the current maintainability limit. |
| Sales/purchase/store/products fixture owners and store helpers | Conditional borrowed-store acquisition and release; preserve class-mode paths; do not delete pooled records through borrower journals. Immutable record views must keep existing consumers compatible. |
| Scenario cleanup with multiple owners | Account for document/reference/attempt owners before releasing a lease, especially stocktaking's `BasicDataFixtures` plus `StoreTestData`. |
| `src/test/java/SuiteSupport` | Root/profile scope lifetime, worker identity, exact catalogue/recovery support and cleanup before branch/profile transition. |
| CI/local lifecycle XML | Add proposed local scope/lease/recovery contracts only after approval; do not remove existing safety tests. |
| Business XML/planners | Preserve all selected methods, parameter variants and scheduling permissions. The eligibility list changes fixture preparation only. |
| Runtime configuration/report descriptions/docs | Opt-in setting and truthful acquisition/refusal/cleanup metrics; update approved manual IDs and implementation mapping. |

No new Selenium selector or Page Object is currently required by the design. If preparation discovers a required UI behavior change, record its actual source/selector and revise affected review documents before expanding scope.

## Ownership and journal protocol to implement

1. Freeze run/profile/worker identity and eligibility before the first store request. Fail invalid settings before writes; use the legacy path for contexts outside the agreed eligibility.
2. Persist a pool create intent before its backing account/store/link mutations. A proposed root namespace is `target/worker-store-fixtures/<owned-scope>.json`, with a versioned schema and profile metadata. The final namespace/schema must be documented in the implementation report and supported by the cleanup catalogue.
3. Acquire only a verified healthy slot; persist the borrower/dependent-owner references before handing it to case code. Do not transfer a committed record between independent journals without a crash-safe ownership protocol.
4. Keep mutable entities in their original case/class owners. Restore/check original behavior and clean every dependent owner before releasing the borrower.
5. A release verifies no unsettled writes or remaining children and checks store/configuration/backing-account baseline. Any missing mapping or ambiguous readback refuses reuse.
6. Complete all relevant borrowers before final cleanup/profile change. Use the original sequential child-before-parent routines; preserve journals on failure. Only confirmed-clean state permits branch deletion.
7. Recovery reconstructs ownership from the exact chosen versioned journal and its dependent journals; it does not trust a process-local cache or a global prefix scan as authority.

## Technical dependencies and stop conditions

Open implementation dependencies: exact worker/stage binding, backing-account balance DTO fields, crash-safe provider rebinding/ownership registration, the complete set of composite fixture journals, and per-policy listener boundaries. These are to be resolved during authorized preparation using source and existing adapters; unresolved live mapping requires separate authorized inspection and remains a readiness dependency.

If source review shows an initially proposed class mutates a prerequisite store/default/backing account in an incompatible way, remove it from the proposed eligibility only through a documented approval revision; do not silently broaden or change the approved acceptance scope.

## Preparation and qualification order

1. Resolve the ownership/worker/dependency design and implement guarded local contracts for M01/M02/M07/M08/M10–M18.
2. Integrate exact recovery/catalogue support before any live pooling enablement.
3. Prepare the six listed existing business classes and selection parity coverage for M03–M06/M09/M19. Retain original POMs/assertions and class mode.
4. Create `AUTOMATION_REPORT.md` with actual files/methods, manual ID mapping, unresolved dependencies and readiness. Confirm the run scope is covered by Story/user authorization; clarify missing environment/data facts before dependent operations.
5. Within authorized scope, run required local contracts, then a small ownership/cleanup pilot, then identical class/worker comparison selections. Do not request another approval for already authorized operations. Record settings and invocation counts.
6. Run only the authorized wider Smoke/Sanity/E2E/Regression/policy selections. Complete all cleanup and compare counts/wall/phase data before any default-enablement recommendation.

This order does not authorize any run, reduce coverage or promise that the same optimization benefits every XML. It avoids repeating the rejected concurrent-delete experiment.

## Delivery and readiness rules

Preserve the existing file lease/guards, independent-class scheduling and capacity limits; do not launch competing mutations or add arbitrary retries. Never relax amount/quantity checks or mark cleanup failures as passing to reach a target duration. Collect no credentials/tokens/private environment values in the feature knowledge. No email/upload is requested.

Before execution, report actual implementation revision, manual mappings, classes/settings, authorized local/live scope, environment supplied through existing private configuration, owned data/recovery paths and delivery disabled. Readiness reporting is not a second approval request. Current readiness is NOT IMPLEMENTED; no live scope is granted by this policy update.
