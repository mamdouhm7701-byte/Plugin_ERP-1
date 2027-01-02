/* شرح الملف: يشغل الحزمة المختارة من GitHub بنفس تجهيز الفرع والتنظيف، دون نافذة اختيارات أو حفظ بيانات الدخول. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.Util.HesbaProduct;
import Plugin_ERP.Util.PropertyReader;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;

public final class GitHubBusinessRun {
    private GitHubBusinessRun() {}

    static int requestedWorkers(int requested) {
        if (requested < 3 || requested > 6)
            throw new IllegalArgumentException("Choose 3–6 browsers for GitHub");
        return requested;
    }

    static class GitHubRunListener extends BusinessRunListener {
        @Override
        int resourceWorkerLimit(int requested, double freeGb, int cpus) {
            return requestedWorkers(requested);
        }
    }

    static int completionExit(int result, boolean created, boolean cleaned, boolean blocked) {
        return created && !cleaned || blocked ? 2 : result;
    }

    static String suitePath(String input) {
        // Cost routing selects secrets and a Maven profile before Java starts.
        if (DesktopGitHubRequest.costSuite(input)) return input;
        Path project = Path.of("");
        var paths = new LinkedHashSet<>(SuiteOrganization.entries(project).keySet());
        StudioHrRun.entries(project).forEach(entry -> paths.add(entry.path()));
        SprintMatrixListener.entries(project).forEach(entry -> paths.add(entry.path()));
        var selected = new LinkedHashSet<String>();
        for (String part : input.split("\\|", -1)) {
            String resolved = resolvePath(project, paths, part);
            if (input.contains("|") && !TestSupport.RunCleanupPolicy.combinableScreen(resolved))
                throw new IllegalArgumentException("اجمع ملفات الشاشات والموديولات فقط.");
            selected.add(resolved);
        }
        return String.join("|", selected);
    }

    private static String resolvePath(Path project, Set<String> paths, String input) {
        String path = input.strip().replace('\\', '/');
        if (path.startsWith("./")) path = path.substring(2);
        if (path.startsWith("src/test/resources/"))
            path = path.substring("src/test/resources/".length());
        if (path.isBlank() || path.contains("..") || path.startsWith("/"))
            throw new IllegalArgumentException("اختار ملف XML واحد من دليل التشغيل");
        String selected =
                path.contains("/") ? SuiteOrganization.canonicalPath(project, path) : path;
        var matches =
                paths.stream()
                        .filter(
                                candidate ->
                                        candidate.equals(selected)
                                                || (!selected.contains("/")
                                                        && candidate.endsWith("/" + selected)))
                        .filter(candidate -> !DesktopGitHubRequest.costSuite(candidate))
                        .filter(DesktopGitHubRequest::supported)
                        .filter(
                                candidate ->
                                        Files.isRegularFile(
                                                project.resolve("src/test/resources")
                                                        .resolve(candidate)))
                        .toList();
        if (matches.size() > 1)
            throw new IllegalArgumentException(
                    "الاسم مكرر، اكتب المسار الكامل مثل suites/modules/sales/all-testng.xml");
        if (matches.isEmpty())
            throw new IllegalArgumentException(
                    "الملف مش موجود في دليل GitHub للفرع ده، راجع مسار XML");
        return matches.getFirst();
    }

    static String failureReason(Throwable failure) {
        Throwable cause = failure;
        for (int depth = 0; cause != null && depth < 16; depth++, cause = cause.getCause()) {
            if (cause instanceof Plugin_ERP.Util.ApiLoginFailure login) return login.getMessage();
        }
        return "توقف تجهيز أو تنفيذ التشغيل: " + failure.getClass().getSimpleName();
    }

    static BusinessRunDialog.Selection selection(Map<String, String> env) {
        var options = new JSONObject(required(env, "ERP_RUN_OPTIONS"));
        String level = options.getString("suite");
        if (level.equals("Custom XML")) {
            level = "XML:" + suitePath(options.getString("xml_path"));
        } else if (!Set.of("Smoke", "Sanity", "E2E", "Regression", "Business checks")
                .contains(level)) throw new IllegalArgumentException("Unsupported suite");
        int workers = requestedWorkers(options.getInt("browsers"));
        var request =
                new BusinessRunRequest(
                        ActivityType.valueOf(options.getString("activity")),
                        DiscountLevel.valueOf(options.getString("discount")),
                        TaxPolicy.valueOf(options.getString("tax")),
                        StocktakingMethod.valueOf(options.getString("stocktaking")),
                        options.getBoolean("additional_tax"),
                        options.optBoolean("direct_sales", true),
                        options.optBoolean("direct_purchases", true),
                        options.optString("cost_policy", "PricesAverage"));
        String environment = options.getString("environment");
        String tenant = options.optString("tenant").strip();
        String url = BusinessRunTarget.normalizeUrl(required(env, "ERP_URL"));
        String product = options.optString("product", "Plugin");
        if (product.equals("Hesba")) {
            String expected = DesktopGitHubRequest.hesbaTarget(environment);
            if (!tenant.isEmpty() && !expected.equalsIgnoreCase(tenant))
                throw new IllegalArgumentException(
                        "اترك اسم التننت فارغًا لحسبة أو اختر " + expected);
            if (DesktopGitHubRequest.costSuite(options.optString("xml_path")))
                throw new IllegalArgumentException("حزم Cost V2 تتطلب بلاجن وCloud/Cost.");
            if (SprintMatrixListener.isSprint(level.replaceFirst("^XML:", "")))
                throw new IllegalArgumentException("ملفات الاسبرنت خاصة ببلاجن.");
            if (!HesbaProduct.isHesbaUrl(url)
                    || !url.equals(
                            BusinessRunTarget.normalizeUrl(PropertyReader.getProperty(expected))))
                throw new IllegalArgumentException("راجع ERP_HESBA_URL لبيئة حسبة المختارة.");
            if (!request.directSales() || !request.directPurchases())
                throw new IllegalArgumentException(
                        "فعّل المبيعات والمشتريات المباشرة لتشغيل حسبة.");
            tenant = expected;
        } else if (!product.equals("Plugin")
                || DesktopGitHubRequest.hesbaTenant(tenant)
                || HesbaProduct.isHesbaUrl(url)) {
            throw new IllegalArgumentException("راجع اختيار النظام. لتشغيل حسبة اختر Hesba.");
        }
        var target =
                new BusinessRunTarget(
                        environment,
                        tenant,
                        url,
                        required(env, "ERP_USERNAME"),
                        required(env, "ERP_PASSWORD").toCharArray());
        if (DesktopGitHubRequest.costSuite(options.optString("xml_path"))
                && (!"Custom XML".equals(options.optString("suite"))
                        || !"Cloud".equals(options.optString("environment"))
                        || !"Cost".equals(options.optString("tenant"))
                        || !BusinessRunTarget.normalizeUrl(PropertyReader.getProperty("Cost"))
                                .equals(url))) {
            target.clearSecrets();
            throw new IllegalArgumentException(
                    "Cost suites require Cloud/Cost and the configured Cost URL");
        }
        return new BusinessRunDialog.Selection(request, level, "LocalHeadless", target, workers);
    }

    private static String required(Map<String, String> env, String name) {
        String value = env.get(name);
        if (value == null || value.isBlank())
            throw new IllegalArgumentException("Missing GitHub setting: " + name);
        return value;
    }

    // An HR handoff can end on a different port. Trust only the selected tenant's
    // configured origin and keep it out of the saved request and replay settings.
    static void configureHrOrigin(
            BusinessRunTarget target, Map<String, String> env, Properties runtime) {
        String value = env.get("ERP_HR_WORKSPACE_URL");
        if (value == null || value.isBlank()) return;
        String origin = BusinessRunTarget.normalizeUrl(value);
        if (!java.net.URI.create(origin).getPath().isEmpty() || value.contains("#"))
            throw new IllegalArgumentException("ERP_HR_WORKSPACE_URL must contain only an origin");
        runtime.setProperty(target.description().get("tenant") + ".HrWorkspaceUrl", origin);
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        System.setProperty("allure.report.open", "false");
        System.setProperty("BrowserType", "Chrome");
        String runKey = System.getenv("GITHUB_RUN_ID");
        String attempt = System.getenv("GITHUB_RUN_ATTEMPT");
        runKey =
                runKey != null
                                && runKey.matches("[0-9]+")
                                && attempt != null
                                && attempt.matches("[0-9]+")
                        ? runKey + "-" + attempt
                        : UUID.randomUUID().toString();
        Path output = Path.of("target/github-run").resolve(runKey);
        var options = new JSONObject(required(System.getenv(), "ERP_RUN_OPTIONS"));
        if (DesktopGitHubRequest.costSuite(options.optString("xml_path"))) {
            System.setProperty("costv2.localOnly", "true");
            System.setProperty("project.name", "Mamdouh QA Studio");
            System.setProperty("costv2.execution.scope", output.toString().replace('\\', '/'));
        }
        System.setProperty("video.enabled", Boolean.toString(options.optBoolean("record_video")));
        System.setProperty("video.folder", output.resolve("video").toString());
        System.setProperty("erp.rerun.store", output.resolve("rerun-context").toString());
        System.setProperty("report.mail.enabled", "false");
        System.setProperty("allure.results.directory", output.resolve("allure-results").toString());
        System.setProperty("allure.report.directory", output.resolve("allure-report").toString());
        System.setProperty("allure.run.id", runKey);
        if (options.optBoolean("send_mail")
                && !StudioReportMail.configuration().optBoolean("ready"))
            throw new IllegalStateException(
                    "GitHub mail requires REPORT_MAIL_USERNAME, REPORT_MAIL_PASSWORD and"
                            + " REPORT_MAIL_TO secrets");
        var choice = selection(System.getenv());
        configureHrOrigin(choice.target(), System.getenv(), System.getProperties());
        boolean retain = options.optBoolean("retain_test_data", false);
        Plugin_ERP.Util.FixtureSharingSettings.sharedSalesBrowse();
        System.setProperty("erp.run.evidence.output", output.toAbsolutePath().toString());
        var timing =
                Plugin_ERP.Util.RunPerformance.timeline(
                        output,
                        "Validated GitHub settings before preflight/planning/branch preparation;"
                                + " excludes workflow compilation");
        Files.createDirectories(output);
        var saved =
                DesktopRunProcess.request(choice)
                        .put("cleanUpTestData", !retain)
                        .put("sendMail", options.optBoolean("send_mail"))
                        .put("recordVideo", options.optBoolean("record_video"));
        Files.writeString(output.resolve("request.json"), saved.toString(2));
        TestSupport.RunCleanupPolicy.install(saved);
        if (retain && !TestSupport.RunCleanupPolicy.retainOwnedFixtures())
            throw new IllegalArgumentException("Retention unsupported for this suite");
        var retained = new java.util.concurrent.atomic.AtomicBoolean();
        var created = new java.util.concurrent.atomic.AtomicBoolean();
        var cleaned = new java.util.concurrent.atomic.AtomicBoolean();
        var progress = new GitHubRunProgress();
        var listener =
                new GitHubRunListener() {
                    @Override
                    List<org.testng.xml.XmlSuite> plan(
                            Path project, BusinessRunDialog.Selection selection, Path folder)
                            throws Exception {
                        return StudioHrRun.planRun(project, selection, folder, true);
                    }

                    @Override
                    BranchProfile prepare(BusinessRunRequest request, Path project, Path folder)
                            throws Exception {
                        progress.phase("تجهيز فرع التجربة والتحقق من إعداداته");
                        var profile = super.prepare(request, project, folder);
                        progress.phase("تشغيل حالات الاختبار وتجهيز بياناتها");
                        return profile;
                    }

                    @Override
                    void confirmedBranchCreated(BranchProfile profile) {
                        created.set(true);
                        super.confirmedBranchCreated(profile);
                    }

                    @Override
                    void retainOwnedBranch(BranchProfile profile, Path folder) throws Exception {
                        progress.phase("تسجيل الاحتفاظ بفرع التجربة وبياناته");
                        super.retainOwnedBranch(profile, folder);
                        retained.set(true);
                        progress.phase("تم الاحتفاظ بالفرع والبيانات");
                    }

                    @Override
                    void cleanupOwnedBranch(BranchProfile profile, Path folder) throws Exception {
                        progress.phase("تنظيف بيانات التشغيل وحذف فرع التجربة إن أمكن");
                        super.cleanupOwnedBranch(profile, folder);
                        cleaned.set(true);
                        progress.phase("اكتمل تنظيف فرع التجربة");
                    }

                    @Override
                    BusinessRunDialog.Selection selectBusiness() {
                        return choice;
                    }
                };
        int exit = 2;
        String sprint = choice.level().replaceFirst("^XML:", "");
        try {
            // Validate scope before any external branch provisioning.
            var engine = BusinessStabilityChild.engine();
            engine.addListener(progress);
            engine.setOutputDirectory(output.resolve("testng").toString());
            if (SprintMatrixListener.isSprint(sprint)) {
                SprintMatrixListener.plan(
                        Path.of("").toAbsolutePath(),
                        sprint,
                        choice.business(),
                        output.resolve("preflight"),
                        new IdentityHashMap<>());
                // Each round prepares and settles its own branch.
                engine.addListener(MatrixSelections.listener(choice, output));
                // Set first: an incomplete round leaves cleanup unconfirmed and the run red.
                created.set(true);
                engine.run();
                (retain ? retained : cleaned).set(BusinessStabilityChild.matrixCompleted(output));
            } else {
                StudioHrRun.planRun(Path.of(""), choice, output.resolve("preflight"), true);
                engine.addListener(listener);
                engine.addListener(new BranchIsolationListener());
                engine.run();
            }
            exit = engine.getStatus() == 0 ? 0 : 1;
        } catch (Exception | AssertionError failure) {
            String reason = failureReason(failure);
            progress.problem(reason);
            System.err.println(reason);
            System.err.println(
                    "GitHub run stopped: "
                            + failure.getClass().getSimpleName()
                            + "; preserve reports and recovery journals.");
        } finally {
            progress.phase(
                    retain ? "إنهاء التشغيل وتسجيل الاحتفاظ" : "إنهاء التشغيل والتحقق من التنظيف");
            try {
                listener.onExecutionFinish();
            } catch (Exception | AssertionError failure) {
                exit = 2;
                System.err.println("Cleanup incomplete; recovery evidence must be retained.");
            }
            if (!timing.finished()) timing.finish("SETUP_FAILED_NO_CONFIRMED_BRANCH");
            try (var report = timing.reporting("portable-html")) {
                progress.phase("تجهيز تقرير HTML يفتح مباشرة بعد تنزيله");
                Plugin_ERP.Util.Allur.AllureBinaryManger.generateSingleFileReport(
                        output.resolve("report-open-directly"));
            } catch (Exception failure) {
                exit = 2;
                System.err.println("Portable report generation failed; preserve raw results.");
            }
            Plugin_ERP.Util.Allur.BugReportGenerator.generateSafely();
            Plugin_ERP.Util.RunPerformance.complete(output);
            choice.target().clearSecrets();
            exit =
                    completionExit(
                            exit,
                            created.get(),
                            cleaned.get() || retained.get(),
                            Plugin_ERP.Util.RunEnvironmentGate.current().block().isPresent());
            Files.writeString(
                    output.resolve("completion.json"),
                    new JSONObject(
                                    Map.of(
                                            "exitCode",
                                            exit,
                                            "success",
                                            exit == 0,
                                            "branchCreated",
                                            created.get(),
                                            "retainedByUser",
                                            retained.get(),
                                            "cleaned",
                                            cleaned.get()))
                            .toString(2));
            progress.close();
            if (options.optBoolean("send_mail"))
                try {
                    StudioReportMail.send(
                            output,
                            runKey,
                            output.resolve("report-open-directly/index.html"),
                            Plugin_ERP.Util.Allur.ReportMail::sendPackaged);
                } catch (Exception unavailable) {
                    System.err.println(
                            "Report email delivery is unconfirmed; saved reports are retained.");
                }
        }
        System.exit(exit);
    }
}
