/* شرح الملف: يشغل الحزمة المختارة من GitHub بنفس تجهيز الفرع والتنظيف، دون نافذة اختيارات أو حفظ بيانات الدخول. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;

import org.json.JSONObject;

import java.nio.file.*;
import java.util.*;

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

    static BusinessRunDialog.Selection selection(Map<String, String> env) {
        var options = new JSONObject(required(env, "ERP_RUN_OPTIONS"));
        String level = options.getString("suite");
        if (level.equals("Custom XML")) {
            String path = options.getString("xml_path");
            if (!path.startsWith("suites/modules/") && !path.startsWith("suites/business/"))
                throw new IllegalArgumentException(
                        "Custom XML must select organized ERP screen/module paths");
            level = "XML:" + path;
        } else if (!Set.of("Smoke", "Sanity", "E2E", "Regression", "Business checks")
                .contains(level)) throw new IllegalArgumentException("Unsupported suite");
        int workers = requestedWorkers(options.getInt("browsers"));
        var request =
                new BusinessRunRequest(
                        ActivityType.valueOf(options.getString("activity")),
                        DiscountLevel.valueOf(options.getString("discount")),
                        TaxPolicy.valueOf(options.getString("tax")),
                        StocktakingMethod.valueOf(options.getString("stocktaking")),
                        options.getBoolean("additional_tax"));
        var target =
                new BusinessRunTarget(
                        options.getString("environment"),
                        options.getString("tenant"),
                        required(env, "ERP_URL"),
                        required(env, "ERP_USERNAME"),
                        required(env, "ERP_PASSWORD").toCharArray());
        return new BusinessRunDialog.Selection(request, level, "LocalHeadless", target, workers);
    }

    private static String required(Map<String, String> env, String name) {
        String value = env.get(name);
        if (value == null || value.isBlank())
            throw new IllegalArgumentException("Missing GitHub setting: " + name);
        return value;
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
        System.setProperty("video.enabled", Boolean.toString(options.optBoolean("record_video")));
        System.setProperty("video.folder", output.resolve("video").toString());
        System.setProperty("erp.rerun.store", output.resolve("rerun-context").toString());
        System.setProperty("report.mail.enabled", "false");
        System.setProperty("allure.results.directory", output.resolve("allure-results").toString());
        System.setProperty("allure.report.directory", output.resolve("allure-report").toString());
        if (options.optBoolean("send_mail")
                && !StudioReportMail.configuration().optBoolean("ready"))
            throw new IllegalStateException(
                    "GitHub mail requires REPORT_MAIL_USERNAME, REPORT_MAIL_PASSWORD and"
                            + " REPORT_MAIL_TO secrets");
        var choice = selection(System.getenv());
        Files.createDirectories(output);
        var saved =
                DesktopRunProcess.request(choice)
                        .put("sendMail", options.optBoolean("send_mail"))
                        .put("recordVideo", options.optBoolean("record_video"));
        Files.writeString(output.resolve("request.json"), saved.toString(2));
        var created = new java.util.concurrent.atomic.AtomicBoolean();
        var cleaned = new java.util.concurrent.atomic.AtomicBoolean();
        var progress = new GitHubRunProgress();
        var companion = StudioHrRun.companion(choice.level());
        var combinedLock = companion.isPresent() ? new NativeInteractiveSuiteListener() : null;
        var listener =
                new GitHubRunListener() {
                    @Override
                    void acquire(Path project) throws Exception {
                        if (combinedLock == null) super.acquire(project);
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
        try {
            // Validate scope before any external branch provisioning.
            BusinessRunSuites.plan(
                    Path.of(""),
                    choice.business(),
                    choice.level(),
                    choice.workers(),
                    output.resolve("preflight"));
            if (combinedLock != null) {
                progress.plan(StudioHrRun.plan(Path.of(""), companion.orElseThrow()));
                combinedLock.acquire(Path.of("").toAbsolutePath());
            }
            var engine = BusinessStabilityChild.engine();
            engine.addListener(progress);
            engine.addListener(listener);
            engine.addListener(new BranchIsolationListener());
            engine.setOutputDirectory(output.resolve("testng").toString());
            engine.run();
            exit = engine.getStatus() == 0 ? 0 : 1;
        } catch (Exception | AssertionError failure) {
            String reason =
                    failure instanceof Plugin_ERP.Util.ApiLoginFailure
                            ? failure.getMessage()
                            : "توقف تجهيز أو تنفيذ التشغيل: " + failure.getClass().getSimpleName();
            progress.problem(reason);
            System.err.println(reason);
            System.err.println(
                    "GitHub run stopped: "
                            + failure.getClass().getSimpleName()
                            + "; preserve reports and recovery journals.");
        } finally {
            progress.phase("إنهاء التشغيل والتحقق من التنظيف");
            try {
                listener.onExecutionFinish();
            } catch (Exception | AssertionError failure) {
                exit = 2;
                System.err.println("Cleanup incomplete; recovery evidence must be retained.");
            }
            exit =
                    completionExit(
                            exit,
                            created.get(),
                            cleaned.get(),
                            Plugin_ERP.Util.RunEnvironmentGate.current().block().isPresent());
            if (companion.isPresent() && StudioHrRun.canStart(exit)) {
                progress.phase("تشغيل شؤون الموظفين");
                var hrTarget =
                        new BusinessRunTarget(
                                choice.target().description().get("environment"),
                                choice.target().description().get("tenant"),
                                required(System.getenv(), "ERP_URL"),
                                required(System.getenv(), "ERP_USERNAME"),
                                required(System.getenv(), "ERP_PASSWORD").toCharArray());
                var hrChoice =
                        new BusinessRunDialog.Selection(
                                choice.business(),
                                "XML:" + companion.orElseThrow(),
                                choice.execution(),
                                hrTarget,
                                1,
                                false);
                try {
                    exit = Math.max(exit, StudioHrRun.run(hrChoice, output, progress, true));
                    var hrResult =
                            new JSONObject(Files.readString(output.resolve("hr-completion.json")));
                    cleaned.set(cleaned.get() && hrResult.getBoolean("cleaned"));
                    if (!hrResult.optString("problem").isBlank())
                        progress.problem(hrResult.getString("problem"));
                } catch (Exception | AssertionError failure) {
                    exit = 2;
                    cleaned.set(false);
                    progress.problem("تعذر إكمال تشغيل شؤون الموظفين. راجع سجل التشغيل.");
                }
            }
            if (combinedLock != null) combinedLock.onExecutionFinish();
            try {
                progress.phase("تجهيز تقرير HTML يفتح مباشرة بعد تنزيله");
                Plugin_ERP.Util.Allur.AllureBinaryManger.generateSingleFileReport(
                        output.resolve("report-open-directly"));
            } catch (Exception failure) {
                exit = 2;
                System.err.println("Portable report generation failed; preserve raw results.");
            }
            choice.target().clearSecrets();
            exit =
                    completionExit(
                            exit,
                            created.get(),
                            cleaned.get(),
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
