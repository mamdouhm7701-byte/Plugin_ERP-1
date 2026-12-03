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
        boolean costV2 = RunCodeFingerprint.COST_V2_LEVEL.equals(values.optString("level"));
        if (costV2) {
            if(!CostV2Target.origin().equals(values.optString("url")))
                throw new IllegalArgumentException("Cost request differs from the explicit workspace target");
            System.setProperty("costv2.localOnly", "true");
            var actual = RunCodeFingerprint.captureLocalCost(Path.of("").toAbsolutePath());
            var differences = RunCodeFingerprint.differences(values.getJSONObject("codeFingerprint"), actual);
            Files.writeString(output.resolve("code-fingerprint.json"), actual.toString(2));
            if (!differences.isEmpty()) throw new IllegalStateException(String.join("; ", differences));
        } else RunCodeFingerprint.verifyLaunch(Path.of("").toAbsolutePath(), output);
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
                        values.getBoolean("additionalTax"));
        var choice =
                new BusinessRunDialog.Selection(
                        business,
                        values.getString("level"),
                        values.getString("execution"),
                        target,
                        values.getInt("workers"),
                        values.optBoolean("resourceProtection", true));
        if (costV2) {
            target.settings().forEach(System::setProperty);
            System.setProperty("ExecutionType",choice.execution());
            System.setProperty("chrome.noProxyServer","true");
            if(values.has("costV2TestNames") && values.has("costV2PurchaseConfigurations"))
                System.setProperty("costv2.configuration", values.getString("costV2PurchaseConfigurations"));
            if(values.has("costV2PurchaseScope")) {
                String scope=values.getString("costV2PurchaseScope");
                if(!Set.of("full","linked-only").contains(scope)) throw new IllegalArgumentException("Unknown purchase scope");
                System.setProperty("costv2.purchase.scope",scope);
            }
            if(values.has("costV2OpeningPaths") && values.has("costV2OpeningRecipes"))
                System.setProperty("costv2.opening.selection",values.getString("costV2OpeningRecipes"));
            System.clearProperty("erp.studio.preview.dir");
            System.setProperty("video.enabled", "false");
            System.setProperty("report.mail.enabled", "false");
            System.setProperty("erp.run.evidence.output", output.toAbsolutePath().toString());
            var workspace = new NativeInteractiveSuiteListener();
            workspace.acquire(Path.of("").toAbsolutePath());
            int exit;
            try (var progress = new GitHubRunProgress()) {
                var testng = engine();
                testng.addListener(progress);
                var suites=XmlSuiteCatalog.plan(Path.of(""), "suites/features/cost-stock-v2-testng.xml", 1, output);
                boolean byName=values.has("costV2TestNames");
                if(byName && values.has("costV2OpeningPaths")) throw new IllegalArgumentException("Ambiguous Cost V2 test selection");
                String selectionKey=byName?"costV2TestNames":"costV2OpeningPaths";
                var selected=CostV2OpeningSelection.apply(suites,values.optJSONArray(selectionKey),byName);
                if(!selected.isEmpty()) {
                    Files.writeString(output.resolve(byName?"cost-v2-context-scope.json":"cost-v2-opening-scope.json"),new JSONObject()
                            .put(byName?"testNames":"paths",values.getJSONArray(selectionKey)).put("contexts",selected).toString(2));
                    Files.writeString(output.resolve("cost-v2-selected-suite.xml"),suites.getFirst().toXml());
                }
                testng.setXmlSuites(suites);
                testng.setOutputDirectory(output.resolve("testng").toString());
                testng.run();
                boolean cleaned = !Boolean.getBoolean("costv2.cleanup.incomplete");
                exit = !cleaned ? 2 : testng.getStatus() == 0 ? 0 : 1;
                Files.writeString(output.resolve("round-completion.json"), completion(cleaned, exit).toString(2));
            } finally { workspace.onExecutionFinish(); target.clearSecrets(); }
            System.exit(exit);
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
        boolean includeHr = Boolean.getBoolean("erp.levels.include.hr") && matrixMethods == null;
        var listener = new RoundListener(choice, output, matrixMethods, includeHr);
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
        private final boolean includeHr;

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
