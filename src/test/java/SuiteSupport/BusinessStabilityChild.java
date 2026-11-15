/* شرح الملف: تنفيذ جولة واحدة من فحص الثبات بفرع جديد يحمل نفس اختيارات النشاط والتننت.
 * فائدته: ينظف الفرع بالمسار المعتاد ويسجل عدد المتصفحات الفعلي دون خلط الجولات.
 */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;

import org.json.JSONObject;
import org.testng.TestNG;
import org.testng.xml.XmlSuite;

import java.nio.file.*;
import java.util.*;

public final class BusinessStabilityChild {
    private BusinessStabilityChild() {}

    public static void main(String[] args) throws Exception {
        Path request = Path.of(args[0]), output = Path.of(args[1]);
        if (Boolean.getBoolean("erp.react.studio"))
            System.setProperty(
                    "erp.studio.stop.file", output.resolve(StudioStopControl.FILE).toString());
        RunCodeFingerprint.write(Path.of("").toAbsolutePath(), output);
        var values = new JSONObject(Files.readString(request));
        var secrets =
                new JSONObject(
                        new String(
                                System.in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
        String fallback =
                values.getString("environment").equals("Test")
                        ? "Test"
                        : values.getString("tenant");
        var target =
                new BusinessRunTarget(
                        values.getString("environment"),
                        values.getString("tenant"),
                        values.getString("url"),
                        secrets.getString(fallback + ".Username"),
                        secrets.getString(fallback + ".Password").toCharArray());
        var business =
                new BusinessRunRequest(
                        ActivityType.valueOf(values.getString("activity")),
                        DiscountLevel.valueOf(values.getString("discount")),
                        TaxPolicy.valueOf(values.getString("tax")),
                        StocktakingMethod.valueOf(values.getString("stocktaking")),
                        values.getBoolean("additionalTax"));
        var choice =
                new BusinessRunDialog.Selection(
                        business,
                        values.getString("level"),
                        values.getString("execution"),
                        target,
                        values.getInt("workers"),
                        values.optBoolean("resourceProtection", true));
        if (choice.level().startsWith("XML:") && StudioHrRun.isHr(choice.level().substring(4))) {
            if (values.has("rerunContexts") || values.has("matrixMethods"))
                throw new IllegalArgumentException(
                        "HR does not run in ERP replay or policy matrices");
            System.exit(StudioHrRun.run(choice, output));
            return;
        }
        if (values.has("rerunContexts")) {
            var contexts = new ArrayList<JSONObject>();
            for (Object item : values.getJSONArray("rerunContexts"))
                contexts.add((JSONObject) item);
            if (contexts.isEmpty()) throw new IllegalArgumentException("No saved failed cases");
            var replay =
                    new FailedRunMatrixListener(contexts, Set.of()) {
                        @Override
                        Path outputDirectory() {
                            return output;
                        }
                    };
            System.exit(executeMatrix(replay, choice, output));
            return;
        }
        if (choice.level().equals("XML:" + XmlSuiteCatalog.SALES_POLICY_REVIEW)) {
            System.exit(runInvoiceReview(choice, output));
            return;
        }
        if (choice.level().equals("XML:" + SalesListActivityMatrixListener.FILE)) {
            System.exit(
                    executeMatrix(
                            new SalesListActivityMatrixListener() {
                                @Override
                                BusinessRunDialog.Selection choose() {
                                    return choice;
                                }

                                @Override
                                Path outputDirectory() {
                                    return output;
                                }
                            },
                            choice,
                            output));
            return;
        }
        if (choice.level().equals("MATRIX")) {
            System.exit(runMatrix(choice, output));
            return;
        }
        Set<String> matrixMethods = null;
        if (values.has("matrixMethods")) {
            matrixMethods = new TreeSet<>();
            for (Object method : values.getJSONArray("matrixMethods"))
                matrixMethods.add(method.toString());
            if (matrixMethods.isEmpty()) throw new IllegalArgumentException("Empty matrix round");
        }
        System.setProperty("erp.run.evidence.output", output.toAbsolutePath().toString());
        var companion =
                Boolean.getBoolean("erp.levels.include.hr") && matrixMethods == null
                        ? StudioHrRun.companion(choice.level())
                        : Optional.<String>empty();
        var combinedLock = companion.isPresent() ? new NativeInteractiveSuiteListener() : null;
        var progress = Boolean.getBoolean("desktop.run.progress") ? new GitHubRunProgress() : null;
        int exit;
        try {
            if (combinedLock != null) {
                var project = Path.of("").toAbsolutePath();
                var hrPlan = StudioHrRun.plan(project, companion.orElseThrow());
                combinedLock.acquire(project);
                if (progress != null) progress.plan(hrPlan);
            }
            exit = runErp(choice, output, matrixMethods, combinedLock != null, progress);
            if (companion.isPresent())
                exit =
                        StudioHrRun.runAfterErp(
                                choice,
                                output,
                                companion.orElseThrow(),
                                secrets,
                                fallback,
                                exit,
                                progress);
            BranchLifecycleView.report(Path.of("").toAbsolutePath(), output);
        } finally {
            if (progress != null) progress.close();
            if (combinedLock != null) combinedLock.onExecutionFinish();
            target.clearSecrets();
        }
        System.exit(exit);
    }

    private static int runErp(
            BusinessRunDialog.Selection choice,
            Path output,
            Set<String> matrixMethods,
            boolean combined,
            GitHubRunProgress progress)
            throws Exception {
        var listener = new RoundListener(choice, output, matrixMethods, combined);
        int exit;
        try {
            var testng = engine();
            if (progress != null) testng.addListener(progress);
            testng.addListener(listener);
            testng.addListener(new BranchIsolationListener());
            testng.setOutputDirectory(output.resolve("testng").toString());
            testng.run();
            exit =
                    !listener.cleaned
                                    || Plugin_ERP.Util.RunEnvironmentGate.current()
                                            .block()
                                            .isPresent()
                            ? 2
                            : testng.getStatus() == 0 ? 0 : 1;
        } catch (Exception | AssertionError failure) {
            System.err.println(
                    "Stability round stopped: "
                            + failure.getClass().getSimpleName()
                            + "; preserve logs and recovery journals.");
            exit = 2;
        }
        Files.writeString(
                output.resolve(combined ? "erp-completion.json" : "round-completion.json"),
                completion(listener.cleaned, exit).toString(2));
        BranchLifecycleView.report(Path.of("").toAbsolutePath(), output);
        TestSupport.InvoiceCreationGuard.report(output);
        return exit;
    }

    static boolean matrixCompleted(Path output) throws Exception {
        var summary = new JSONObject(Files.readString(output.resolve("matrix-summary.json")));
        return summary.getInt("plannedRounds") > 0
                && summary.getBoolean("complete")
                && !summary.getBoolean("blocked");
    }

    static int runMatrix(BusinessRunDialog.Selection choice, Path output) throws Exception {
        var listener =
                new BusinessMatrixSuiteListener() {
                    @Override
                    BusinessRunDialog.Selection choose() {
                        return choice;
                    }

                    @Override
                    Path outputDirectory() {
                        return output;
                    }
                };
        return executeMatrix(listener, choice, output);
    }

    private static int executeMatrix(
            BusinessMatrixSuiteListener listener, BusinessRunDialog.Selection choice, Path output)
            throws Exception {
        int exit = 2;
        boolean cleaned = false;
        try {
            var testng = engine();
            testng.addListener(new GitHubRunProgress());
            testng.addListener(listener);
            testng.setOutputDirectory(output.resolve("testng").toString());
            testng.run();
            cleaned =
                    StudioStopControl.requested()
                            ? new JSONObject(
                                            Files.readString(output.resolve("matrix-summary.json")))
                                    .optBoolean("cleanupComplete")
                            : matrixCompleted(output);
            if (cleaned) exit = testng.getStatus() == 0 ? 0 : 1;
        } catch (Exception | AssertionError failure) {
            System.err.println("Matrix stopped: " + failure.getClass().getSimpleName());
        } finally {
            choice.target().clearSecrets();
            Plugin_ERP.Util.Allur.RunFailureOverview.generate();
        }
        Files.writeString(
                output.resolve("round-completion.json"), completion(cleaned, exit).toString(2));
        return exit;
    }

    static int runInvoiceReview(BusinessRunDialog.Selection choice, Path output) throws Exception {
        var listener =
                new XmlReviewSuiteListener() {
                    @Override
                    BusinessRunDialog.Selection selection() {
                        return choice;
                    }

                    @Override
                    Path output(Path project) {
                        return output;
                    }
                };
        int exit = 2;
        boolean cleaned = false;
        try {
            var testng = engine();
            if (Boolean.getBoolean("desktop.run.progress"))
                testng.addListener(new GitHubRunProgress());
            testng.addListener(listener);
            testng.setOutputDirectory(output.resolve("testng").toString());
            testng.run();
            cleaned = listener.allRoundsCleaned();
            if (cleaned) exit = testng.getStatus() == 0 ? 0 : 1;
        } catch (Exception | AssertionError failure) {
            System.err.println("Invoice review stopped: " + failure.getMessage());
        } finally {
            choice.target().clearSecrets();
        }
        Files.writeString(
                output.resolve("round-completion.json"), completion(cleaned, exit).toString(2));
        return exit;
    }

    static TestNG engine() {
        var testng =
                new TestNG() {
                    @Override
                    protected List<org.testng.ISuite> runSuites() {
                        for (var listener : getTestListeners())
                            if (listener instanceof GitHubRunProgress progress)
                                progress.plan(m_suites);
                        return super.runSuites();
                    }
                };
        if (Boolean.getBoolean("erp.react.studio")) testng.addListener(new StudioStopControl());
        var suite = new XmlSuite();
        suite.setName("Business stability round");
        testng.setXmlSuites(new ArrayList<>(List.of(suite)));
        return testng;
    }

    static void reportBeforeCleanup() {
        if (Boolean.getBoolean("erp.react.studio")) {
            Plugin_ERP.Util.Allur.RunFailureOverview.generate();
            if (!StudioStopControl.stopOnly()) System.out.println("[Studio] cleanup");
        }
    }

    private static JSONObject completion(boolean cleaned, int exit) {
        return new JSONObject()
                .put("cleaned", cleaned)
                .put("exitCode", exit)
                .put("stopped", StudioStopControl.requested())
                .put("stopOnly", StudioStopControl.stopOnly());
    }

    private static final class RoundListener extends BusinessRunListener {
        private final BusinessRunDialog.Selection choice;
        private final Path output;
        private boolean cleaned;
        private final Set<String> matrixMethods;
        private final boolean combined;

        RoundListener(
                BusinessRunDialog.Selection choice,
                Path output,
                Set<String> matrixMethods,
                boolean combined) {
            this.choice = choice;
            this.output = output;
            this.matrixMethods = matrixMethods;
            this.combined = combined;
        }

        @Override
        void acquire(Path project) throws Exception {
            if (!combined) super.acquire(project);
        }

        @Override
        BusinessRunDialog.Selection selectBusiness() {
            return choice;
        }

        @Override
        List<XmlSuite> plan(Path project, BusinessRunDialog.Selection selection, Path folder)
                throws Exception {
            var suites = super.plan(project, selection, folder);
            BranchLifecycleView.sources(
                    project.toAbsolutePath(),
                    output,
                    folder,
                    System.getProperty("branch.profile", ""));
            if (matrixMethods != null) {
                BusinessRegressionMatrix.restrict(suites, matrixMethods);
                if (!BusinessRegressionMatrix.methods(suites).equals(matrixMethods))
                    throw new IllegalStateException(
                            "Matrix method scope changed; refusing execution");
            }
            if (Boolean.getBoolean("fixture.stores.addition-validation-pilot"))
                TestSupport.WorkerStoreRuntime.enableAdditionValidationPilot(
                        BusinessRegressionMatrix.methods(suites), selection.workers());
            StabilitySelectionEvidence.write(output, suites, "CAPTURED_BEFORE_RUN");
            var fields = new LinkedHashMap<String, Object>(selection.business().fields());
            fields.putAll(selection.target().description());
            fields.put("workers", selection.workers());
            fields.put("level", selection.level());
            fields.put("execution", selection.execution());
            Files.writeString(
                    output.resolve("effective-settings.json"), new JSONObject(fields).toString(2));
            return suites;
        }

        @Override
        public void onExecutionFinish() {
            if (Boolean.getBoolean("erp.react.studio")
                    && Files.isRegularFile(output.resolve("effective-settings.json"))) {
                reportBeforeCleanup();
            }
            super.onExecutionFinish();
            cleaned = !cleanupDeferred();
        }
    }
}
