# ERP Studio desktop launcher

Revision 2, 2026-11-05; replaces the first desktop layout of November 4. This is the QA runner interface, not the ERP application.

Open `Start-ERP.cmd` from the repository. Java 21+ and Maven must be on PATH. The first preparation compiles the existing project and resolves dependencies; subsequent launches use Maven's incremental compilation. No suite starts until the user presses the Run button. IntelliJ is not required.

The standalone window uses custom cards and controls built on the existing JDK Swing toolkit. There is no new framework, browser host or dependency. A right-hand navigation rail, four main suite cards, searchable screen/module catalogue, grouped business settings and a persistent pre-run summary replace the initial generic form. Details and local credential overrides are available on demand. Arabic layout is RTL; repository names, URLs and login identifiers are LTR.

Both destinations share five activities, two discounts, three tax policies, two stocktaking policies, additional restaurant tax and environment/tenant selection. Local mode offers 1–6 requested browsers, visible/headless operation and optional resource adjustment. GitHub mode offers 3–6 requested browsers and always uses the existing workflow's headless execution. Requested browser counts do not guarantee that exclusive classes run concurrently.

## GitHub execution

Choose GitHub Actions, enter the repository and branch, then use the connection check. It reads the account, repository, active workflow and workflow file on that branch without dispatching. This does not certify environment secrets or Actions write permission. ERP credentials must already be configured in the selected GitHub environment; they are never copied from the local login fields. The selected tenant must match those secret settings.

GitHub CLI is required for this destination. The app uses its existing authentication, or obtains the existing github.com Git credential in memory and passes it only in child-process environment variables. It never persists or displays tokens, and pins API requests to github.com. If no account is available, the UI explains the one-time `gh auth login` setup. Repository/ref validation and structured process arguments avoid shell command interpolation.

Only pressing the GitHub start button posts to the existing `erp-live.yml` workflow. Main suite paths map to Smoke/Sanity/E2E/Regression; eligible organized screen/business XML maps to Custom XML. Local-only tools are excluded from the GitHub selector. The server executes the pushed code on the chosen branch, not uncommitted workstation changes. No commit, push or workflow modification is performed by the desktop UI.

The REST dispatch response supplies the exact run identity and canonical GitHub link. The app polls only that identity and shows status/current job step. It does not invent live TestNG case counts for remote execution. Empty/uncertain dispatch responses are not matched to an arbitrary latest run or automatically resent. Network polling failures do not imply completion. Completed outcomes retain failure/cancellation/timeout meaning. The link opens the run page containing its logs, report artifacts and recovery files.

The API contract follows [GitHub's workflow dispatch documentation](https://docs.github.com/en/rest/actions/workflows#create-a-workflow-dispatch-event), using API version 2026-03-10. GitHub-hosted execution was not triggered during development.

## Execution and isolation

- `DesktopRunForm` creates the same `BusinessRunDialog.Selection` used by existing entry points.
- `DesktopRunProcess` delegates one selected run to the existing `BusinessStabilityChild` and `BusinessRunListener`; branch setup, applicability, capacity limits, workspace lock, ownership guards and dependency-ordered cleanup remain in those existing components.
- Credentials are passed through the child process's stdin, never request JSON or command arguments. The local desktop does not save entered passwords. Username/password echoes are redacted from its copied log. Email delivery is explicitly disabled for this entry point.
- `target/desktop-build` isolates preparation from a running IntelliJ build. Per-run request, logs, Allure result data and completion evidence live in `target/desktop-runs/<id>`. Existing recovery journals retain their established locations and must not be removed.
- Progress reuses the existing `GitHubRunProgress` listener only when the desktop child flag is set. The old launchers and their default behavior remain available.
- A workspace lock probe disables starting a competing local run while preserving access to the configuration screen. The existing runtime lock remains authoritative.
- The window refuses normal closure during a local run; it does not force-kill the test or skip cleanup. Closing remote monitoring stops polling without cancelling GitHub. Unexpected local process termination still requires the existing recovery procedure.
- The completion label uses the existing verified round marker, so process exit alone cannot claim successful cleanup. The files button opens that run's output folder; it is not a generated HTML report button.

## Visual GitHub monitoring

The monitoring page includes `المتصفحات مباشرة`. Private-repository workflows publish a replacement `erp-live-preview-<run>-<attempt>` artifact about every 15 seconds. The desktop polls the exact run and attempt, reads the matching artifact, and displays browser images, per-image capture time, current cases and actual TestNG counters. Transfer delays can extend refresh time. `تابع رن موجود` accepts a GitHub run link or a run number for the entered repository. Older workflows provide their normal job status until a workflow containing visual publication runs.

The local JavaScript action reuses the existing SHA-pinned `upload-artifact` executable downloaded by the GitHub runner. Its installed path is checked. A missing uploader or a failed preview transfer produces a warning while the existing `GitHubBusinessRun` entry continues. Java dependencies and cleanup orchestration use their existing paths. The transport sends the state and at most eight recent browser images. Preview files have one-day retention and use GitHub artifact access controls.

Screenshots are sampled on the owning Selenium thread after normal browser commands, resized to 1000 pixels wide, and skip login URLs and visible password fields. This is a periodically refreshed visual preview. The current implementation does not provide an interactive remote browser or continuous video. Frame capture times remain visible when a browser has finished its work. Actual GitHub publication needs verification after pushing these changes. Local verification covers image selection, timestamps, login/password exclusion, attempt identity, input validation and the snapshot transport.

## Initial scope and limits

Revision 2 local verification completed on 2026-11-05: `mvn -Derp.build.directory=target/desktop-studio-build -Pci verify` passed all 1474 tests with zero failures, errors or skips. The isolated output log is `target/desktop-studio-final-verify.log`. A final button-label-only adjustment removes a font-dependent arrow glyph.

This version selects one existing ERP suite through `XmlSuiteCatalog`, including the ordinary regression. HR remains separate. All-business-combination regression remains on its existing dedicated IntelliJ entry; the desktop does not yet offer that separate orchestration. No installer/bundled JRE is produced. Another user needs the repository, Java/Maven and the appropriate local ERP credentials or GitHub account/environment secrets.

Local contract tests and a synthetic-data launcher rendering verify request transfer, secret exclusion, search and layout. They do not prove a live ERP run, actual browser parallelism or successful external cleanup. No live ERP run is authorized or started as part of preparing this UI.

Revision 1 evidence is retained in `target/desktop-final-verify.log` and `target/desktop-preview.png`. Revision 2 adds request mapping across all 72 policy combinations, secret exclusion, read-only preflight, exact run correlation, uncertain dispatch/no-resend handling, failure outcomes and workspace lock tests. `target/desktop-studio-github-check.json` records an actual read-only connection check with no dispatch. Current visual renders use synthetic data in `target/desktop-studio-local.png` and `target/desktop-studio-github.png`; no Run action was pressed. See the revision 2 design note for visual checks. Historical source baseline remains unchanged.

## Sales invoice policy review

In local mode, select **مراجعة الفواتير · ٦ تركيبات ضريبة وخصم** under the main suite cards. The selection is also searchable by name. The form sets Restaurant and applies all six tax and discount combinations. The environment, tenant, inventory method, restaurant additional tax and browser preferences remain selectable. The desktop child uses the existing XML review lifecycle and verifies all six rounds completed cleanup before recording a clean exit. This entry is available in local mode. The invoice coverage limits are documented in [XML review](XML_REVIEW_RUNNER_AR.md).
