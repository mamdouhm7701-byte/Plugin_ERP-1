/* شرح الملف: يعرض حالات كل جولة في شجرة IntelliJ نفسها، ويجهز فرع الجولة وينظفه قبل الانتقال للتركيبة التالية. */
package SuiteSupport;

import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.testng.*;
import org.testng.xml.*;

public class BusinessMatrixSuiteListener
        implements IAlterSuiteListener,
                ISuiteListener,
                IInvokedMethodListener,
                IExecutionListener,
                IMethodInterceptor {
    private record Round(BusinessRegressionMatrix.Round scope, XmlSuite suite, Path folder) {}

    private final Map<String, Round> rounds = new LinkedHashMap<>();
    private final List<Map<String, Object>> completed = new ArrayList<>();
    private BusinessRunDialog.Selection selection;
    private Map<String, String> credentials;
    private Path output;
    private BusinessRunListener active;
    private Throwable blocked;

    BusinessRunDialog.Selection choose() throws Exception {
        return BusinessRunDialog.chooseRegressionMatrix();
    }

    final Plugin_ERP.BranchProfiles.BusinessRunRequest selectedBusiness() {
        return selection.business();
    }

    List<BusinessRegressionMatrix.Round> planRounds(Path folder) throws Exception {
        return BusinessRegressionMatrix.plan(
                Path.of("").toAbsolutePath(), selection.business(), folder);
    }

    List<XmlSuite> planSuites(BusinessRegressionMatrix.Round round, int workers, Path folder)
            throws Exception {
        return BusinessRunSuites.plan(
                Path.of("").toAbsolutePath(), round.business(), "Regression", workers, folder);
    }

    @Override
    public void alter(List<XmlSuite> suites) {
        try {
            selection = choose();
            suites.clear();
            if (selection == null) return;
            credentials = selection.target().settings();
            selection.target().clearSecrets();
            output = outputDirectory();
            Files.createDirectories(output);
            var plans = planRounds(output.resolve("plan"));
            double free =
                    ((com.sun.management.OperatingSystemMXBean)
                                            java.lang.management.ManagementFactory
                                                    .getOperatingSystemMXBean())
                                    .getFreeMemorySize()
                            / (1024d * 1024 * 1024);
            int workers =
                    WorkerResourcePolicy.select(
                            selection.workers(),
                            free,
                            Runtime.getRuntime().availableProcessors(),
                            selection.resourceProtection());
            int index = 0;
            for (var plan : plans) {
                Path folder = output.resolve("round-" + ++index);
                var source = planSuites(plan, workers, folder.resolve("scope"));
                BusinessRegressionMatrix.restrict(source, plan.methods());
                var suite =
                        nativeSuite(
                                index,
                                (plan.retainedAudit() ? "محاضر الجرد والخزينة — فرع محفوظ / " : "")
                                        + plan.business().fields(),
                                source);
                rounds.put(suite.getName(), new Round(plan, suite, folder));
                suites.add(suite);
            }
            saveSummary();
            System.out.println(
                    "مصفوفة TestNG الأصلية: "
                            + rounds.size()
                            + " جولة؛ الحالات ستظهر في شجرة IntelliJ. النتائج: "
                            + output);
        } catch (Exception failure) {
            clearSecrets();
            throw new IllegalStateException("تعذر تجهيز مصفوفة TestNG قبل التنفيذ", failure);
        }
    }

    Path outputDirectory() {
        return Path.of("target/validation/native-matrix-" + UUID.randomUUID()).toAbsolutePath();
    }

    static XmlSuite nativeSuite(int number, String description, List<XmlSuite> source) {
        var round = new XmlSuite();
        round.setName("Business " + number + " / " + description);
        round.setParallel(XmlSuite.ParallelMode.NONE);
        round.setThreadCount(1);
        round.setDataProviderThreadCount(1);
        round.setPreserveOrder(true);
        round.setConfigFailurePolicy(XmlSuite.FailurePolicy.CONTINUE);
        round.setListeners(List.of(BranchIsolationListener.class.getName()));
        for (var part : source) {
            for (var original : part.getTests()) {
                var test = new XmlTest(round);
                test.setName("Round " + number + " / " + original.getName());
                test.setPreserveOrder(true);
                test.setParallel(original.getParallel());
                test.setThreadCount(original.getThreadCount());
                test.setParameters(new HashMap<>(original.getAllParameters()));
                test.getLocalParameters().remove("business.level");
                test.setXmlClasses(original.getXmlClasses());
            }
            if (!part.getChildSuites().isEmpty())
                throw new IllegalArgumentException("Nested matrix scopes are not supported");
        }
        return round;
    }

    BusinessRunListener lifecycle(BusinessRunDialog.Selection choice, XmlSuite suite) {
        return lifecycle(choice, suite, false);
    }

    BusinessRunListener lifecycle(
            BusinessRunDialog.Selection choice, XmlSuite suite, boolean audit) {
        return new BusinessRunListener() {
            @Override
            Plugin_ERP.BranchProfiles.BranchProfile prepare(
                    Plugin_ERP.BranchProfiles.BusinessRunRequest request, Path project, Path folder)
                    throws Exception {
                return audit
                        ? BusinessBranchPreparation.prepareAudit(
                                request, project, folder, this::confirmedBranchCreated)
                        : super.prepare(request, project, folder);
            }

            @Override
            void cleanupOwnedBranch(Plugin_ERP.BranchProfiles.BranchProfile profile, Path folder)
                    throws Exception {
                if (audit)
                    AuditBranchRetention.complete(Path.of("").toAbsolutePath(), profile, folder);
                else super.cleanupOwnedBranch(profile, folder);
            }

            @Override
            String cleanedStatus() {
                return audit ? "RETAINED_AUDIT" : super.cleanedStatus();
            }

            @Override
            BusinessRunDialog.Selection selectBusiness() {
                return choice;
            }

            @Override
            List<XmlSuite> plan(Path project, BusinessRunDialog.Selection effective, Path folder) {
                for (var test : suite.getTests())
                    if (test.getParallel() == XmlSuite.ParallelMode.CLASSES)
                        test.setThreadCount(effective.workers());
                return List.of(suite);
            }
        };
    }

    private BusinessRunDialog.Selection roundChoice(BusinessRegressionMatrix.Round round) {
        var target = selection.target().description();
        String fallback = target.get("environment").equals("Test") ? "Test" : target.get("tenant");
        return new BusinessRunDialog.Selection(
                round.business(),
                selection.level(),
                selection.execution(),
                new BusinessRunTarget(
                        target.get("environment"),
                        target.get("tenant"),
                        target.get("url"),
                        credentials.get(fallback + ".Username"),
                        credentials.get(fallback + ".Password").toCharArray()),
                selection.workers(),
                selection.resourceProtection());
    }

    @Override
    public synchronized void onStart(ISuite suite) {
        Round round = rounds.get(suite.getName());
        if (round == null || blocked != null || !StudioStopControl.awaitResumeOrStop()) return;
        if (active != null) {
            blocked = new IllegalStateException("Matrix suites must execute sequentially");
            return;
        }
        try {
            Files.createDirectories(round.folder());
            var choice = roundChoice(round.scope());
            active =
                    round.scope().retainedAudit()
                            ? lifecycle(choice, suite.getXmlSuite(), true)
                            : lifecycle(choice, suite.getXmlSuite());
            active.alter(new ArrayList<>(List.of(suite.getXmlSuite())));
            Files.writeString(
                    round.folder().resolve("business.json"),
                    new JSONObject(round.scope().business().fields()).toString(2));
            System.out.println("[بدأت جولة البيزنس] " + suite.getName());
        } catch (Exception | AssertionError failure) {
            blocked = failure;
            finishActive();
        }
    }

    @Override
    public List<IMethodInstance> intercept(List<IMethodInstance> methods, ITestContext context) {
        // Remove unstarted cases before TestNG schedules their per-case configurations.
        // Throwing SkipException for every invocation creates a misleading failure cascade.
        return blocked == null && !StudioStopControl.requested() ? methods : List.of();
    }

    @Override
    public void beforeInvocation(IInvokedMethod method, ITestResult result) {
        if (StudioStopControl.requested() && method.isConfigurationMethod()) return;
        if (blocked != null)
            throw new SkipException(
                    "لم تبدأ الحالة لأن تجهيز أو تنظيف جولة البيزنس السابقة لم يكتمل", blocked);
    }

    private void finishActive() {
        var running = active;
        active = null;
        if (running != null) {
            try {
                running.onExecutionFinish();
            } catch (Exception | AssertionError failure) {
                if (blocked == null) blocked = failure;
                else blocked.addSuppressed(failure);
            }
        }
    }

    @Override
    public synchronized void onFinish(ISuite suite) {
        Round round = rounds.get(suite.getName());
        if (round == null) return;
        boolean executed = active != null;
        var roundRun = active;
        BusinessStabilityChild.reportBeforeCleanup();
        finishActive();
        boolean deferred = roundRun != null && roundRun.cleanupDeferred();
        boolean cleaned = executed && blocked == null && !deferred;
        boolean retained = cleaned && TestSupport.RunCleanupPolicy.retainOwnedFixtures();
        completed.add(
                Map.of(
                        "suite",
                        suite.getName(),
                        "prepared",
                        executed,
                        "cleaned",
                        cleaned,
                        "retainedAudit",
                        round.scope().retainedAudit(),
                        "completion",
                        !executed
                                ? "NOT_STARTED"
                                : blocked != null
                                        ? "RECOVERY_REQUIRED"
                                        : deferred
                                                ? "CLEANUP_DEFERRED"
                                                : round.scope().retainedAudit()
                                                        ? "RETAINED_AUDIT"
                                                        : retained
                                                                ? "RETAINED_BY_USER"
                                                                : "CLEANED"));
        try {
            saveSummary();
        } catch (Exception failure) {
            blocked = failure;
        }
        System.out.println("[انتهت جولة البيزنس] " + suite.getName() + " | تنظيف مؤكد: " + cleaned);
    }

    private void saveSummary() throws Exception {
        Files.writeString(
                output.resolve("matrix-summary.json"),
                new JSONObject()
                        .put(
                                "sharingSettingsVersion",
                                Plugin_ERP.Util.FixtureSharingSettings.VERSION)
                        .put("sharingSettings", Plugin_ERP.Util.FixtureSharingSettings.snapshot())
                        .put("plannedRounds", rounds.size())
                        .put("finishedRounds", completed)
                        .put("blocked", blocked != null)
                        .put(
                                "cleanupComplete",
                                blocked == null
                                        && completed.stream()
                                                .filter(
                                                        round ->
                                                                Boolean.TRUE.equals(
                                                                        round.get("prepared")))
                                                .allMatch(
                                                        round ->
                                                                Boolean.TRUE.equals(
                                                                        round.get("cleaned"))))
                        .put("blockReason", blockReason())
                        .put(
                                "unstartedRounds",
                                rounds.size()
                                        - completed.stream()
                                                .filter(
                                                        round ->
                                                                Boolean.TRUE.equals(
                                                                        round.get("prepared")))
                                                .count())
                        .put(
                                "complete",
                                completed.size() == rounds.size()
                                        && blocked == null
                                        && completed.stream()
                                                .allMatch(
                                                        round ->
                                                                Boolean.TRUE.equals(
                                                                        round.get("prepared"))))
                        .toString(2));
    }

    private String blockReason() {
        if (blocked == null) return "";
        // Record a bounded, actionable cause without copying exception chains into every case.
        Throwable cause = blocked;
        var seen = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
        while (cause.getCause() != null && seen.add(cause.getCause())) cause = cause.getCause();
        String message =
                cause.getClass().getSimpleName() + ": " + Objects.toString(cause.getMessage(), "");
        return message.substring(0, Math.min(1200, message.length()));
    }

    private void clearSecrets() {
        if (credentials != null) credentials.clear();
        if (selection != null) selection.target().clearSecrets();
    }

    @Override
    public synchronized void onExecutionFinish() {
        finishActive();
        clearSecrets();
        if (blocked != null)
            throw new IllegalStateException(
                    "مصفوفة البيزنس توقفت؛ راجع سبب التجهيز أو التنظيف الأصلي", blocked);
    }
}
