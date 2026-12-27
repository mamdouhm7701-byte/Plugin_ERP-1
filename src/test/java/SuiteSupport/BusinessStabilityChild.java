/* شرح الملف: تنفيذ جولة ثبات بفرع جديد، مع تنظيف الفرع بالمسار المعتاد وتسجيل المتصفحات دون خلط الجولات. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;
import org.testng.TestNG;
import org.testng.xml.XmlSuite;

public final class BusinessStabilityChild {
    private BusinessStabilityChild() {}

    static void validateSharing(JSONObject values) {
        var expected = values.optJSONObject("expectedSharingSettings");
        if (values.has("rerunContexts")
                && (expected == null
                        || !expected.similar(
                                new JSONObject(Plugin_ERP.Util.FixtureSharingSettings.snapshot()))))
            throw new IllegalArgumentException(
                    "إعدادات المشاركة الفعلية اتغيرت؛ ابدأ تشغيلًا جديدًا بالإعدادات الحالية");
    }

    public static void main(String[] args) throws Exception {
        Path request = Path.of(args[0]), output = Path.of(args[1]);
        if (Boolean.getBoolean("erp.react.studio"))
            System.setProperty(
                    "erp.studio.stop.file", output.resolve(StudioStopControl.FILE).toString());
        var values = new JSONObject(Files.readString(request));
        TestSupport.RunCleanupPolicy.install(values);
        boolean costV2 = RunCodeFingerprint.isCostV2Level(values.optString("level"));
        if (costV2) {
            System.setProperty("costv2.localOnly", "true");
            System.setProperty(
                    "costv2.execution.scope", RunCodeFingerprint.costExecutionScope(output));
        }
        RunCodeFingerprint.verifyLaunch(Path.of("").toAbsolutePath(), output);
        if (costV2 && Boolean.getBoolean("costv2.preflightOnly")) {
            var planned =
                    XmlSuiteCatalog.plan(
                            Path.of(""), values.getString("level").substring(4), 1, output);
            Class.forName("Plugin_ERP.Util.Allur.AllureConstants");
            Plugin_ERP.Util.Allur.AllureBinaryManger.prepareResultsForRun();
            Files.writeString(
                    output.resolve("cost-studio-preflight.json"),
                    new JSONObject()
                            .put("selectedSuite", values.getString("level").substring(4))
                            .put(
                                    "contexts",
                                    planned.stream().mapToInt(s -> s.getTests().size()).sum())
                            .put("projectRoot", Path.of("").toAbsolutePath().toString())
                            .put("sharedOriginalRunner", true)
                            .put("executionScope", System.getProperty("costv2.execution.scope"))
                            .put("erpAccessed", false)
                            .toString(2));
            System.out.println(
                    "Cost Studio preflight passed; no credentials, browser or ERP requests used.");
            return;
        }
        validateSharing(values);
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
                        values.getBoolean("additionalTax"),
                        values.optBoolean("directSales", true),
                        values.optBoolean("directPurchases", true),
                        values.optString("costPolicy", "PricesAverage"));
        var choice =
                new BusinessRunDialog.Selection(
                        business,
                        values.getString("level"),
                        values.getString("execution"),
                        target,
                        values.getInt("workers"),
                        values.optBoolean("resourceProtection", true));
        if (costV2) {
            if (values.has("costV2TestNames") && values.has("costV2PurchaseConfigurations"))
                System.setProperty(
                        "costv2.configuration", values.getString("costV2PurchaseConfigurations"));
            if (values.has("costV2PurchaseScope"))
                System.setProperty(
                        "costv2.purchase.scope", values.getString("costV2PurchaseScope"));
            if (values.has("costV2OpeningPaths") && values.has("costV2OpeningRecipes"))
                System.setProperty(
                        "costv2.opening.selection", values.getString("costV2OpeningRecipes"));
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
        boolean includeHr =
                !costV2 && Boolean.getBoolean("erp.levels.include.hr") && matrixMethods == null;
        var listener = new RoundListener(choice, output, matrixMethods, includeHr);
        if (costV2) listener.costSelection = values;
        int exit;
        try (var progress =
                Boolean.getBoolean("desktop.run.progress") ? new GitHubRunProgress() : null) {
            exit = runRound(output, listener, progress);
        } finally {
            target.clearSecrets();
        }
        System.exit(exit);
    }

    private static int runRound(Path output, RoundListener listener, GitHubRunProgress progress)
            throws Exception {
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
            StudioRunFailure.save(output, failure);
            System.err.println(
                    "Stability round stopped: "
                            + failure.getClass().getSimpleName()
                            + "; preserve logs and recovery journals.");
            exit = 2;
        }
        Files.writeString(
                output.resolve("round-completion.json"),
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
            String folder = System.getProperty("erp.run.evidence.output", "");
            try (var report =
                    folder.isBlank()
                            ? null
                            : Plugin_ERP.Util.RunPerformance.timeline(
                                            Path.of(folder), "Report outside accepted run boundary")
                                    .reporting()) {
                Plugin_ERP.Util.Allur.RunFailureOverview.generate();
            }
            if (!StudioStopControl.stopOnly())
                System.out.println(
                        TestSupport.RunCleanupPolicy.retainOwnedFixtures()
                                ? "[Studio] retain"
                                : "[Studio] cleanup");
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
        private final boolean includeHr;
        private JSONObject costSelection;

        RoundListener(
                BusinessRunDialog.Selection choice,
                Path output,
                Set<String> matrixMethods,
                boolean includeHr) {
            this.choice = choice;
            this.output = output;
            this.matrixMethods = matrixMethods;
            this.includeHr = includeHr;
        }

        @Override
        BusinessRunDialog.Selection selectBusiness() {
            return choice;
        }

        @Override
        List<XmlSuite> plan(Path project, BusinessRunDialog.Selection selection, Path folder)
                throws Exception {
            var suites = StudioHrRun.planRun(project, selection, folder, includeHr);
            if (costSelection != null) {
                boolean byName = costSelection.has("costV2TestNames");
                if (byName && costSelection.has("costV2OpeningPaths"))
                    throw new IllegalArgumentException("Ambiguous cost selection");
                String key = byName ? "costV2TestNames" : "costV2OpeningPaths";
                CostV2OpeningSelection.apply(suites, costSelection.optJSONArray(key), byName);
                if (!SuiteOrganization.hasCases(suites))
                    throw new IllegalArgumentException("Empty selected cost scope");
                Files.writeString(
                        output.resolve("cost-v2-selected-suite.xml"), suites.getFirst().toXml());
            }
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
