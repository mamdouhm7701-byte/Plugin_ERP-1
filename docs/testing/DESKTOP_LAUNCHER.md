# ERP Studio desktop launcher

Revision 2, 2026-11-05; replaces the first desktop layout of November 4. This is the QA runner interface, not the ERP application.

Open `Start-ERP.cmd` from the repository. Java 21+ and Maven must be on PATH. The first preparation compiles the existing project and resolves dependencies; subsequent launches use Maven's incremental compilation. No suite starts until the user presses the Run button. IntelliJ is not required.

The standalone window uses custom cards and controls built on the existing JDK Swing toolkit. There is no new framework, browser host or dependency. A right-hand navigation rail, four main suite cards, searchable screen/module catalogue, grouped business settings and a persistent pre-run summary replace the initial generic form. Details and local credential overrides are available on demand. Arabic layout is RTL; repository names, URLs and login identifiers are LTR.

Both destinations share five activities, two discounts, three tax policies, two stocktaking policies, additional restaurant tax and environment/tenant selection. Local mode offers 1–6 requested browsers, visible/headless operation and optional resource adjustment. GitHub mode offers 3–6 requested browsers and always uses the existing workflow's headless execution. Requested browser counts do not guarantee that exclusive classes run concurrently.

## GitHub execution

Choose GitHub Actions, enter the repository and branch, then use the connection check. It reads the account, repository, active workflow and workflow file on that branch without dispatching. This does not certify environment secrets or Actions write permission. ERP credentials must already be configured in the selected GitHub environment; they are never copied from the local login fields. The selected tenant must match those secret settings.

The connection check distinguishes a missing published branch, an unavailable workflow or repository, denied access, rejected authentication and rate limits when GitHub CLI supplies that detail. Copy the branch name exactly from GitHub. The app displays fixed guidance and keeps raw command output out of the UI.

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

## React Studio preview

Open `Start-ERP-Studio.cmd` on Windows with Node.js, Java 21 and Maven available. The first launch installs locked frontend dependencies and builds the launcher. Edge opens in app mode. Keep the command window open during the run. Opening the preview does not start a suite.

**شؤون الموظفين** is listed under the module selector in React Studio for local and GitHub use. A local run request with `loginUrl` uses that URL for every suite. If the request omits it, Studio uses the selected tenant's configured URL. HR participates in the same TestNG plan for the four main levels and uses the prepared run branch. HR failures and journals appear through standard reporting, replay and cleanup evidence. See [HR Studio instructions](../hr/README_AR.md#التشغيل-من-erp-studio).

This preview supports local Smoke. Select a configured Cloud or Test tenant, activity, tax policy, discount, inventory method and one to six browsers. Additional tax is selectable for Restaurant. The existing Java runner applies branch policies and cleanup. The preview separates report availability from cleanup and displays the Arabic HTML summary as soon as it is available.

The existing desktop launcher remains available for other suites and GitHub. Packaging with Tauri remains pending. The loopback service exposes only the preview and is scoped to the launcher session.

## Guided React setup

The React preview now leads a first-time user through four steps: environment/account, branch rules, browser preferences, then review/start. Each selection has an inline explanation. The review lists every requested setting, including inventory, requested browser count, resource protection and restaurant additional tax where applicable. Back navigation retains the selected values. Changing away from Restaurant clears additional tax. The final Start action is unavailable when the workspace is occupied or the bridge is disconnected.

The monitoring page explains setup, tests, cleanup and completion in plain Arabic. Losing the bridge visibly marks the displayed state as potentially stale and disables report opening until reconnect. Returning to setup preserves selections. Failed start requests preserve the review for correction. This preview still offers local Smoke. The native launcher provides the existing other suite and GitHub entries.

Verification on 2026-11-07 used the compiled loopback service with browser-intercepted run/report responses. The browser checks cover navigation, retained edits, activity changes, the submitted payload, failed-start recovery, report availability during cleanup, missing accounts, workspace locks, disconnect/reconnect and a 500-pixel viewport. Screenshots are synthetic evidence in target/react-studio-guided-start.png and target/react-studio-guided-review.png. No live ERP suite was executed.

## Unified React execution

The current React Studio offers the existing ERP XML catalog with searchable screen/module entries, the four primary levels, the local six-policy invoice review and local all-business regression matrix. The first setup step chooses the package and local/GitHub execution. Subsequent steps select the environment and tenant, business policies, browser preferences and final review. Brief descriptions are visible by default; full catalog descriptions are expandable.

Local execution reuses DesktopRunProcess. The matrix child reuses BusinessMatrixSuiteListener, including sequential round cleanup and retained audit branches, with a separate output directory and completion marker. Invoice review retains its existing six-round lifecycle. HR setup and suites retain their separate entry.

GitHub uses the existing DesktopGitHubClient and erp-live.yml workflow. Supported packages are the four levels and existing suites/modules or suites/business XML entries. Local-only catalog entries remain clearly labelled. GitHub requests require a matching repository/branch connection check and three to six browsers. The tenant is entered separately to match the secrets configured on GitHub. Headless and runner resource behavior follow the existing workflow. ERP credentials remain in GitHub environment secrets.

After dispatch, the bridge follows the returned run identity. An uncertain dispatch locks further starts until the user attaches the exact existing run using its link or number. Monitoring preserves the last known state during connection failures, exposes update/image timestamps and shows actual counters when the workflow preview supplies them. The report action opens the exact Actions run containing its reports and artifacts. The visual preview depends on a workflow version that uploads snapshots.

The frontend is split into setup, suite discovery, GitHub connection, business/browser options, guidance, shared state labels and monitoring components. Verification records use simulated GitHub responses and intercepted browser POST actions. No GitHub dispatch or live ERP run is part of this implementation verification. Installer packaging with Tauri remains pending.

Final local verification for this integration passed 40 focused Java tests with zero failures/errors/skips. Evidence is target/react-studio-full-final-tests.log. The production frontend build is recorded in target/react-studio-full-build.log. The intercepted browser journey is recorded in target/react-studio-full-ui-final.log. Screenshots use synthetic accounts and results in target/react-studio-full-local.png, target/react-studio-full-github.png and target/react-studio-full-monitor.png.

## Arabic dashboard and launcher startup

Open `Start-ERP-Studio.cmd` from the project folder. The launcher prefers an installed Java 21 JDK and uses the same JDK for Maven and the loopback server.

The overview reads the catalog and run snapshots from that server. Setup still uses the existing guided local and GitHub paths. History reads saved local runs and the latest observed state of confirmed GitHub runs. The success trend appears after two completed runs with available case counts. Reports open the current local summary or the associated GitHub run.

## Browser previews and case counters

The overview and live monitor show the latest available browser frames and the capture time for each. The local child writes frames and TestNG progress under its own run folder. GitHub uses the preview artifact for the selected run and attempt. The monitor shows total reported outcomes and separates passed, failed and skipped cases. A GitHub run without a readable preview artifact shows unavailable counts.

Browser snapshots begin after a capturable page is available. The existing login and password field exclusions apply. Opening Studio again starts a new monitoring session.

## Allure HTML reports

The Reports tab can open a portable Allure HTML report as soon as the current local Studio run has recorded results, including while cleanup is active. Each opening during an active run copies readable result files and attachments into a fresh immutable preview and generates HTML there. Incomplete JSON is left untouched and omitted until the next opening. The UI explains that the preview represents results available at opening time. After completion, the final report is generated independently and cached in `report-open-directly/index.html`, so a preview never becomes a stale final report. On a fresh session, the most recent completed local run with results is available. The simplified summary is generated before Studio-owned cleanup starts, including policy/matrix rounds, and has its own button. Report availability does not signal confirmed cleanup or release new-run guards.

Verification on 2026-11-09: Maven compilation and 24 focused contracts passed, including actual Allure preview generation, refresh, final-report caching, incomplete-result handling, cleanup state, policy/matrix lifecycle, stop behavior and the previously permission-blocked history/deletion contracts. Frontend type-check, production build and rendered enabled report actions during cleanup passed. These were synthetic local tests; no ERP run or live cleanup was started. Restart Studio after the current run ends to load the updated bridge and frontend.

For a completed GitHub run, Studio resolves the non-expired `erp-<run-id>-<attempt>` artifact. Download and extract the archive, then open `report-open-directly/index.html` inside the run folder if the workflow generated it. GitHub authentication is required for private repository downloads.

## Saved history and recovery

### Gmail, failure video and issue replay

History displays **إعادة الفاشل** whenever a saved local run has failed results or replay methods. The action uses the saved methods and provisions a fresh owned branch. Cleanup of the previous branch is optional for issue replay. **راجع التنضيف** remains available for blocked runs, with their original outcome and recovery records preserved.

Monitoring and history display the total planned cases and the number still without a result. Each test method counts once per planned group or round. Data-provider rows continue to contribute separate outcomes to the passed, failed and skipped counters. Older snapshots without the plan counters show no total estimate.

The execution step now has explicit Gmail and failure-video switches; both default off. The final review shows their values and the configured local recipients when mailing is selected. Options are saved in the run request and restored for a reviewed retry. Use the existing `scripts/Set-ReportMail.ps1` to configure local Gmail; secrets are never entered into Studio or recorded in request/history metadata. Failure video uses the existing browser recorder, retains failed cases only, and attaches clips to Allure. Browser preview images remain independent of video recording.

Local automatic mail is queued by the bridge after the child ends. The child always has automatic mail disabled, avoiding a second send through native listeners. History has an explicit send action for retained local and completed GitHub results, with recipient confirmation. GitHub history sending uses local Gmail configuration and downloads only the named artifact for the selected run's latest completed attempt. Report/ownership data is not executed during download. The packaged message uses the selected run's saved metadata and results, includes portable Allure and retained TestNG output (or an explicitly labelled summary when TestNG output is unavailable), and preserves original files. The existing large-attachment delivery policy still applies.

Mail status distinguishes waiting, queued, sending, SMTP acceptance, partial attachment delivery and unconfirmed delivery. Interrupted delivery is not automatically retried on restart. SMTP acceptance is not an inbox receipt. Incomplete/stopped runs and unconfirmed cleanup are labelled in the email and never represented as an overall full-suite success. A stopped historical run with retained results can be emailed when it is no longer active. Issue replay validates the original origin and account.

Issue replay restores the selected local run for review, allows changes only to mail/video, creates a new owned execution and preserves the original evidence. It reuses `FailedRunMatrixListener`, including original business policies, user identity checks, retained audit scope, applicability checks and cleanup. Scope is the recorded failed/skipped test methods; a data-provider method can run all its rows, as explained in the review. New runs keep dedicated replay contexts. Older local runs are mapped only by exact native evidence identities recorded in their own log, never by an unrelated global latest pointer.

If a local issue replay fails during preparation before any round starts, its history entry retains the saved issue selection and the **إعادة الفاشل** action. The monitor and history show a preparation failure message, including a specific explanation for a browser renderer timeout. Newly captured replay results take precedence over the inherited selection.

Initial login navigation during branch preparation allows up to 120 seconds for uncached application assets. Successful navigation restores the browser's previous page-load timeout. A navigation failure remains a failed preparation and the owning lifecycle closes its browser.

For a completed GitHub history entry, **تجهيز إعادة المشاكل على جهازي** downloads the selected run's evidence and prepares a local reviewed replay. Local account identity and configured origin must match before execution. Artifacts need sufficient original settings and saved replay evidence. The existing GitHub re-run link remains available for repeating the workflow on GitHub.

The workflow adds optional `send_mail` and `record_video` inputs. Automatic Gmail there requires `REPORT_MAIL_USERNAME`, `REPORT_MAIL_PASSWORD` and `REPORT_MAIL_TO` in the selected GitHub environment. These flags require publishing the updated workflow to the selected branch; Studio detects an old workflow before dispatch when new options are selected. Default requests omit the new fields for compatibility with older workflows. No workflow was dispatched or published during this work.

The shared sender attaches eligible ZIP files within its combined 17 MiB attachment budget. It uploads archives that exceed the remaining budget or contain Gmail-blocked JavaScript files to Google Drive, shares them with the configured recipients, and adds the download links to the email. TestNG report assets can require Drive even for a small archive. Studio uses the local Drive configuration when sending from the desktop or history. For automatic mail from GitHub Actions, configure `REPORT_DRIVE_CLIENT_ID`, `REPORT_DRIVE_CLIENT_SECRET`, and `REPORT_DRIVE_REFRESH_TOKEN` in the selected GitHub environment. If Drive delivery fails for TestNG, the sender attaches the standalone TestNG email report when available and within budget. Studio marks delivery as partial and retains the complete archive. The delivery bundle records mail transport failures in `delivery-error.txt` with the error type and the SMTP reply code when available.

Verification: Maven compilation and 57 focused local contracts passed, including retained-report packaging with a fake sender, SMTP-ambiguity handling, interrupted/stopped status, MP4 retention, exact GitHub artifact selection/import, replay guards and existing report/history checks. Frontend type-check, production build and rendered option/history/replay controls passed, as did workflow-input, maintainability and credential checks. Tests used synthetic data and fake network/mail transports. No real email, live ERP replay, GitHub dispatch, commit or push was performed. Restart Studio after any active run ends to load the new code.

### Pause, resume and cleanup controls

**إيقاف مؤقت** holds new test invocations and later policy or matrix rounds at their next safe boundary. Work already in progress and teardown can finish. **استئناف** releases the same child process and preserves the branch, results and run ID. Keep the Studio launcher running during the pause. If the launcher exits and the child reaches a paused boundary, the child requests a cooperative stop and follows its normal cleanup path.

The top bar offers **إيقاف فقط** and **إيقاف وتنضيف** for an active local Studio run. Both finish in-flight work, preserve normal case teardown and browser shutdown, and prevent later tests and rounds from starting. **إيقاف فقط** defers final cleanup of the owned branch and worker stores. **إيقاف وتنضيف** runs the existing final cleanup. Once the final cleanup has started, it can finish and later rounds can still be stopped. Results and retained recovery records are available from history and **تنضيف بقايا التشغيل**. The stop request belongs to the current run ID, and the first request sets its mode.

A stopped run has its own outcome rather than a full-suite success. Cleanup failure remains blocked, with recovery journals and reports preserved. The recovery button opens the existing native review dialog and remains locked while a run is active. These controls cover local Studio execution. GitHub cancellation remains on its exact Actions run page and does not imply remote cleanup.

Already-running children from an older build cannot receive the new stop signal. Restart Studio from `Start-ERP-Studio.cmd` after those children have ended. Do not replace their running classes or assume closing the Studio window cleaned their data.

Verification (2026-11-09): frontend type-check/production bundle passed; 16 focused stop, progress and policy/matrix lifecycle contracts passed with synthetic data and no ERP connection. Three saved-history contracts were blocked by this session's Windows `Path.toRealPath` access restriction. The same restriction prevents a clean Maven build here; changed Java sources were compiled using an isolated archive of existing framework classes, with a compiler resource-close error after class generation. This is limited verification, not a successful full Maven build or a live cleanup result.

### Stored run recovery

History provides **حذف من السجل** per row and **حذف كل السجلات** in its toolbar. Both ask for confirmation. These actions remove entries from the Studio list, including the overview and trend, while preserving result files, reports, branch registries and recovery journals. No ERP data or GitHub run is deleted. Deletion is recorded beside each saved run so a later restart or GitHub snapshot refresh does not restore the removed entry.

Bulk deletion scans the full saved history, including entries beyond the 40-row display limit. Active local and remote runs are protected; the bridge also blocks deletion while a current run or a saved remote run still needs completion confirmation. New runs remain visible. The update requires restarting Studio so the new authenticated history endpoint is loaded.

Verification (2026-11-09): frontend type-check, production bundle and rendered row controls passed. Three new focused deletion contracts cover restart persistence, preserved evidence, more than 40 entries, remote refresh, active-run protection and rejected IDs. All six new/existing history contracts could not complete in this session because Windows denies Java canonical-path resolution; their TestNG result is six failures. Isolated compilation generated the changed classes, followed by the same compiler resource-close access error. No real history entry was deleted during verification.

History lists up to 40 recent entries. Local records come from the Studio run folders, including runs created before this feature. Confirmed GitHub snapshots are saved as summaries under `target/studio-github-history`. Reattach to the exact run to refresh its state after the launcher was closed. Saved local Allure reports remain accessible by run.

Local retry restores the original selections in the guided form for review. It requires a verified completion marker with cleanup confirmed and a matching configured origin. Starting from the review step creates a new run and keeps the original evidence. For GitHub, open the exact run and use its native re-run action.

The local cleanup action opens the existing recovery dialog in a separate process. Review the registered branch, tenant and remaining journals before confirming. The existing lock, ownership revalidation, recovery backup and deletion checks apply. This action targets local recovery journals. It does not import remote artifacts or schedule cleanup.

The History tab has a refresh action and refreshes after the cleanup window closes. While that window is open, Studio shows its status and holds new starts. If a saved GitHub run was active when Studio closed, reattach from its history entry to confirm completion before starting another run or opening cleanup. Stored remote entries explicitly display their state as the last saved snapshot.

### Optional build verification before a measured Studio run

For a controlled benchmark, compile the current checkout into a new Maven build directory
(`-Derp.build.directory=<new-directory>`). Keep source files stable throughout the build.
From the repository root, using that build's test and main output directories first on the
classpath, invoke `SuiteSupport.RunCodeFingerprint <reference-json>` to save the reference.
Start the Desktop or React Studio JVM with
`-Derp.run.codeFingerprintReference=<absolute-reference-json>`. It forwards the reference to
the business runner. The child records the comparison in `code-fingerprint.json` and exits
before branch preparation if the Git snapshot or any of the eight recorded classes differs.
Use the fresh classpath for the Studio JVM as well. The reference verifies only the listed
classes and the Git snapshot, with ignored files excluded from the snapshot. It contains no
source text or configuration values. Ordinary launches do not require this reference.

## Sales sharing and replay compatibility - MIN-PERF-D1, 2026-11-17

Local Studio's sales-browse switch passes `fixture.sales.browse.scope=case|class`. It no longer derives the general `fixture.dataset.scope` property. Purchase fixtures keep their previous explicit/general precedence; the sales switch no longer changes purchases as a side effect. Pagination remains independent.

GitHub rejects enabled local-only sharing options before dispatch. New request/effective-sharing evidence is version 2. Issue replay requires compatible saved effective settings and validates actual child settings before preparation; legacy or insufficient evidence requires an ordinary new run. History remains readable and is not rewritten. Existing cleanup and code/target guards still apply. See [MIN-PERF-D1](MIN_PERF_D1.md).


## Measured sales sharing default - 2026-11-18

The local sales-browse sharing switch starts enabled for only the seven measured methods on Invoice.SalesListCoverageTest. It passes `fixture.sales.browse.scope=measured`, which resolves to class for those exact cases and case elsewhere. Turning the switch off passes case. Purchasing and pagination settings stay independent. Explicit legacy JVM case/class settings remain supported on native paths. New saved sharing evidence uses version 3; old v2 issue replay is rejected rather than reinterpreted. No new control or workflow dispatch is introduced.

## Optional ERP feature tour — 2026-11-18

The failed Test preparation at `target/react-studio-runs/c756c9cf-38a4-45fe-924e-32faa9539cf5` retained a screenshot of ERP's feature tour covering the new-branch screen; no test invocation started. Current Test client assets confirm `.introjs-tooltip.plugin-tour-tooltip`, a Close control hidden until the last step, and a Next control on earlier steps.

The initial native-only check before click/typing was insufficient: the subsequent run `78f8f893-5dfc-4b1f-9770-5b899d6278ed` recorded nine failed test invocations. Seven retained failure screenshots show the feature tour (three customer cases, three chart-of-accounts cases and the treasury-ledger case); their readiness paths can wait without reaching another native action. Purchase edit failed inside the five-second tour handler while the viewport was scrolled down. POS credit failed independently because the customer balance remained zero instead of 115; that assertion is preserved. The run also has configuration failures and `cleaned=false`; its journals and evidence remain intact, and this fix does not perform recovery.

`FeatureTourDismissal` now installs `browser/feature-tour-watch.js` once per document through the existing browser decorator after navigation, refresh, tab/frame switching and native actions. Its narrow `MutationObserver` closes the verified ERP tour even while Selenium is waiting or executing one asynchronous command. It fires only that tooltip's Next/Close handlers, including offscreen controls, allowing Intro.js to release its own scroll lock. Idle absence starts no timer. A visible tour is bounded to five seconds; an unresponsive tour remains failure evidence. There is no DOM removal, preference/storage change, background WebDriver thread or generic modal dismissal. The native path remains for drivers without JavaScript support.

If the tour appears between the pre-action check and a native click, only an `ElementClickInterceptedException` explicitly naming a tour receiver permits one retry of that undelivered click. Business errors and repeated failures still propagate, preserving the first interception as suppressed evidence.

Verification of the follow-up: 41 focused Java contracts, ten watcher JavaScript contracts (29 including the existing fixture transport set), and six checks in a real headless Chrome session against a synthetic local page passed. The browser proof covers delayed appearance during readiness waiting and a single blocked async command, offscreen controls, exactly one business click, normal scroll-lock cleanup, unrelated confirmation preservation, full refresh and a new tab. Evidence: `target/feature-tour-late-appearance-fix/`. No ERP/HR live rerun or recovery was performed; original failed-run evidence remains intact. The earlier 36-contract result remains historical evidence for the superseded initial approach.

On 2026-11-19, the user authorized a read-only Test check using the built browser decorator, native login and the sales-list filter toggle. A fresh session showed no automatic tour after login, and the filter opened normally. On the sales list, the probe invoked the application's real tour in the disposable tab before the first filter click and again one second into an in-flight browser wait. Both runs of the tour recorded Next, Close and tooltip removal. The expected filter action then succeeded with the overlay and scroll lock gone. A separate attempt to induce the tour on the landing page produced no tooltip during its observation window. This verifies the observed sales-list cases and the absence path; a spontaneous landing-page appearance remains unobserved. Evidence is retained under `target/feature-tour-live-test-20261119/`. No branch, fixture or application preference was changed.


## إعدادات الأداء المحلية بإصدار 4 — 2026-11-18

الإعدادات المحلية المحفوظة الجديدة: `masterBrowseScope=class`، `purchaseFilterScope=case`، `parallelActivityMasters=false`. تمر إلى العملية كخصائص `fixture.master.browse.scope` و`fixture.purchase.filters.scope` و`suite.activityMasters.parallel`. تدعم قيمتا النطاق `case|class` الرجوع، وتبقى سياسة المبيعات `measured` وPagination مستقلتين. لا توجد عناصر واجهة جديدة؛ يحفظ السجل الإعدادات ويعيدها، والطلب المحلي المنظم يستطيع اختيارها.

لا تُرسل هذه الخيارات المحلية في طلب GitHub، ويرفض الخادم إرسالها صراحةً إلى dispatch. عقد الأدلة الحالي `FixtureSharingSettings.VERSION=4`؛ قراءة السجلات القديمة متاحة، لكن إعادة المشاكل باختلاف الإصدار أو الإعدادات مرفوضة. لا يعاد كتابة دليل قديم. [نطاق التأهيل المقترح](NON_HR_PERFORMANCE_20261118.md) ينتظر موافقة حية منفصلة.
