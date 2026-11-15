package SuiteSupport;

import org.json.JSONObject;
import org.testng.IConfigurationListener;
import org.testng.ITestResult;
import org.testng.xml.XmlSuite;
import org.testng.xml.internal.Parser;

import java.nio.file.*;
import java.util.*;

/** Studio integration for the existing independent HR lifecycle. */
final class StudioHrRun {
    static final String REGRESSION = "hr-regression-testng.xml";
    static final String E2E = "hr-e2e-testng.xml";
    static final String MODULE = "شؤون الموظفين";
    private static final Map<String, String> LEVELS =
            Map.of(
                    REGRESSION,
                    "شؤون الموظفين — ريجريشن",
                    "hr-review-testng.xml",
                    "شؤون الموظفين — مراجعة",
                    E2E,
                    "شؤون الموظفين — رحلات كاملة");

    private StudioHrRun() {}

    static boolean isHr(String path) {
        return LEVELS.containsKey(path) || path.startsWith("suites/hr/screens/");
    }

    static Optional<String> companion(String level) {
        return Optional.ofNullable(
                switch (level) {
                    case "Smoke", "XML:suites/levels/smoke-testng.xml" ->
                            "suites/hr/levels/smoke-testng.xml";
                    case "Sanity", "XML:suites/levels/sanity-testng.xml" ->
                            "suites/hr/levels/sanity-testng.xml";
                    case "E2E", "XML:suites/levels/e2e-testng.xml" -> E2E;
                    case "Regression", "XML:suites/levels/regression-testng.xml" -> REGRESSION;
                    default -> null;
                });
    }

    static List<XmlSuiteCatalog.Entry> entries(Path project) {
        var resources = project.resolve("src/test/resources");
        var entries = new ArrayList<XmlSuiteCatalog.Entry>();
        LEVELS.forEach(
                (path, label) -> {
                    if (Files.isRegularFile(resources.resolve(path)))
                        entries.add(new XmlSuiteCatalog.Entry(path, description(), label, MODULE));
                });
        SuiteOrganization.entries(project)
                .forEach(
                        (path, entry) -> {
                            if (isHr(path) && Files.isRegularFile(resources.resolve(path)))
                                entries.add(
                                        new XmlSuiteCatalog.Entry(
                                                path,
                                                description()
                                                        + " عدد الحالات المفهرسة: "
                                                        + entry.getInt("count"),
                                                entry.getString("label"),
                                                MODULE));
                        });
        return entries.stream().sorted(Comparator.comparing(XmlSuiteCatalog.Entry::label)).toList();
    }

    private static String description() {
        return "الحالات بتشتغل بالتتابع على التننت والرابط المختارين. استخدم حساب تجربة فيه صلاحية"
                + " شؤون الموظفين وتنضيف بياناتها.";
    }

    static List<XmlSuite> plan(Path project, String path) throws Exception {
        boolean companion =
                List.of("suites/hr/levels/smoke-testng.xml", "suites/hr/levels/sanity-testng.xml")
                        .contains(path);
        if (!companion && entries(project).stream().noneMatch(entry -> entry.path().equals(path)))
            throw new IllegalArgumentException("اختار حزمة شؤون موظفين من الدليل");
        var suites =
                new Parser(project.resolve("src/test/resources").resolve(path).toString())
                        .parseToList();
        var methods = BusinessRegressionMatrix.methods(suites);
        if (methods.isEmpty()
                || methods.stream().anyMatch(m -> !m.startsWith("HumanResourcesTest.")))
            throw new IllegalStateException("حزمة شؤون الموظفين لازم تضم حالات HR فقط");
        XmlSuiteCatalog.sequential(suites);
        return suites;
    }

    static int run(BusinessRunDialog.Selection choice, Path output) throws Exception {
        Path project = Path.of("").toAbsolutePath();
        var lock = new NativeInteractiveSuiteListener();
        try {
            lock.acquire(project);
            return run(choice, output, new GitHubRunProgress(), false);
        } catch (Exception | AssertionError failure) {
            writeCompletion(output, false, 2, "تعذر بدء تشغيل شؤون الموظفين. راجع سجل التشغيل.");
            System.err.println("HR launch stopped: " + failure.getClass().getSimpleName());
            return 2;
        } finally {
            choice.target().clearSecrets();
            lock.onExecutionFinish();
        }
    }

    static int run(
            BusinessRunDialog.Selection choice,
            Path output,
            GitHubRunProgress progress,
            boolean combined)
            throws Exception {
        Path project = Path.of("").toAbsolutePath();
        boolean clean = false;
        int exit = 2;
        String problem = "";
        try {
            var suites = plan(project, choice.level().substring(4));
            var previousJournals = journals(project);
            Files.writeString(
                    output.resolve("hr-workspace.json"),
                    new JSONObject(choice.target().description())
                            .put("branchMode", "active-after-login")
                            .put("workers", 1)
                            .put("suite", choice.level().substring(4))
                            .toString(2));
            choice.target().settings().forEach(System::setProperty);
            System.clearProperty("erp.rerun.context");
            System.setProperty("ExecutionType", choice.execution());
            System.setProperty("erp.studio.hr", "true");
            System.setProperty("erp.run.evidence.output", output.toAbsolutePath().toString());
            var testng = BusinessStabilityChild.engine();
            testng.setXmlSuites(suites);
            testng.setSuiteThreadPoolSize(1);
            testng.addListener(progress);
            var configuration = new HrConfiguration();
            testng.addListener(configuration);
            testng.setOutputDirectory(output.resolve(combined ? "testng/hr" : "testng").toString());
            testng.run();
            var pending = journals(project);
            pending.removeAll(previousJournals);
            clean = pending.isEmpty() && !configuration.cleanupFailed;
            if (!pending.isEmpty()) {
                Files.writeString(
                        output.resolve("hr-pending-journals.json"),
                        new org.json.JSONArray(
                                        pending.stream()
                                                .map(project::relativize)
                                                .map(Path::toString)
                                                .sorted()
                                                .toList())
                                .toString(2));
                problem = "فيه سجلات تنظيف HR محتاجة مراجعة؛ سجلات الاسترجاع محفوظة.";
            } else if (configuration.cleanupFailed) {
                problem = "خطوة من خطوات تنظيف HR ما كملتش. راجع تفاصيل الاختبارات.";
            } else if (configuration.setupFailed
                    || testng.hasFailure()
                    || testng.hasFailureWithinSuccessPercentage()
                    || (testng.hasSkip() && !StudioStopControl.requested())) {
                exit = 1;
                if (configuration.setupFailed)
                    problem =
                            "فيه حالات شؤون الموظفين ما بدأتش بسبب مشكلة في التجهيز. راجع تفاصيل"
                                    + " الاختبارات.";
            } else {
                exit = 0;
            }
        } catch (Exception | AssertionError failure) {
            clean = false;
            problem =
                    "تعذر تجهيز أو إكمال تشغيل شؤون الموظفين ("
                            + failure.getClass().getSimpleName()
                            + "). راجع سجل التشغيل.";
            System.err.println(problem);
        } finally {
            if (!combined) progress.close();
            choice.target().clearSecrets();
        }
        writeCompletion(
                output,
                combined ? "hr-completion.json" : "round-completion.json",
                clean,
                exit,
                problem);
        return exit;
    }

    static boolean canStart(int erpExit) {
        return erpExit >= 0 && erpExit < 2 && !StudioStopControl.requested();
    }

    static int runAfterErp(
            BusinessRunDialog.Selection choice,
            Path output,
            String hrSuite,
            JSONObject secrets,
            String fallback,
            int erpExit,
            GitHubRunProgress progress)
            throws Exception {
        if (!canStart(erpExit)) {
            Files.copy(
                    output.resolve("erp-completion.json"), output.resolve("round-completion.json"));
            return erpExit;
        }
        var target = choice.target().description();
        var hrTarget =
                new BusinessRunTarget(
                        target.get("environment"),
                        target.get("tenant"),
                        target.get("url"),
                        secrets.getString(fallback + ".Username"),
                        secrets.getString(fallback + ".Password").toCharArray());
        var hrChoice =
                new BusinessRunDialog.Selection(
                        choice.business(),
                        "XML:" + hrSuite,
                        choice.execution(),
                        hrTarget,
                        1,
                        false);
        System.out.println("[Studio] hr");
        int hrExit;
        if (progress != null) {
            hrExit = run(hrChoice, output, progress, true);
        } else {
            try (var hrProgress = new GitHubRunProgress()) {
                hrExit = run(hrChoice, output, hrProgress, true);
            }
        }
        return completeLevel(output, erpExit, hrExit);
    }

    static int completeLevel(Path output, int erpExit, int hrExit) throws Exception {
        var result = new JSONObject(Files.readString(output.resolve("hr-completion.json")));
        int exit = result.getBoolean("cleaned") ? Math.max(erpExit, hrExit) : 2;
        result.put("exitCode", exit);
        Path marker = Files.createTempFile(output, "level-completion-", ".json");
        Files.writeString(marker, result.toString(2));
        Files.move(
                marker,
                output.resolve("round-completion.json"),
                StandardCopyOption.REPLACE_EXISTING);
        return exit;
    }

    private static void writeCompletion(Path output, boolean clean, int exit, String problem)
            throws Exception {
        writeCompletion(output, "round-completion.json", clean, exit, problem);
    }

    private static void writeCompletion(
            Path output, String file, boolean clean, int exit, String problem) throws Exception {
        Path marker = Files.createTempFile(output, "hr-completion-", ".json");
        Files.writeString(
                marker,
                new JSONObject()
                        .put("cleaned", clean)
                        .put("exitCode", exit)
                        .put("stopped", StudioStopControl.requested())
                        .put("stopOnly", false)
                        .put("problem", problem)
                        .toString(2));
        Files.move(marker, output.resolve(file), StandardCopyOption.REPLACE_EXISTING);
    }

    private static final class HrConfiguration implements IConfigurationListener {
        private volatile boolean setupFailed, cleanupFailed;

        @Override
        public void onConfigurationFailure(ITestResult result) {
            var method = result.getMethod();
            if (method.isAfterMethodConfiguration() || method.isAfterClassConfiguration())
                cleanupFailed = true;
            else setupFailed = true;
        }
    }

    private static Set<Path> journals(Path project) throws Exception {
        var result = new HashSet<Path>();
        for (var name : List.of("hr-case-fixtures", "hr-case-movements", "hr-case-payrolls")) {
            Path folder = project.resolve("target").resolve(name);
            if (Files.notExists(folder)) continue;
            try (var files = Files.list(folder)) {
                files.filter(file -> file.getFileName().toString().endsWith(".json"))
                        .forEach(result::add);
            }
        }
        return result;
    }
}
