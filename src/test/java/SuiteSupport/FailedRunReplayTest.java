/* شرح الملف: يثبت رجوع نفس إعدادات التشغيل للفاشل، ومنع تسجيل خطوات التجهيز كحالات، وعدم حفظ كلمات السر. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;

import org.json.*;
import org.testng.Assert;
import org.testng.annotations.*;
import org.testng.xml.*;

import java.nio.file.*;
import java.util.*;

public class FailedRunReplayTest {
    @Test
    public void plannedReplayAllowsFinalRestrictionWithOneOrMultipleWorkers() throws Exception {
        String method = Probe.class.getName() + "#actualCase";
        var business =
                new BusinessRunRequest(
                        ActivityType.PUBLIC,
                        DiscountLevel.ITEMS,
                        TaxPolicy.NET_BASED,
                        StocktakingMethod.CONTINUOUS,
                        false);
        var round = new BusinessRegressionMatrix.Round(business, Set.of(method), false);
        var listener = new FailedRunMatrixListener(List.of(), Set.of());
        for (int workers : List.of(1, 2)) {
            var suites = listener.planSuites(round, workers, Path.of("target/replay-contract"));
            BusinessRegressionMatrix.restrict(suites, Set.of(method));
            Assert.assertEquals(BusinessRegressionMatrix.methods(suites), Set.of(method));
            BusinessRegressionMatrix.restrict(suites, Set.of());
            Assert.assertTrue(suites.isEmpty(), "No unselected replay suite may survive");
        }
    }

    @Test
    public void automaticReplayRequiresAnExplicitFailedSuiteIdentity() {
        var suite = new XmlSuite();
        suite.setFileName("C:\\workspace\\temp-testng-customsuite.xml");
        suite.setName("Default Suite");
        Assert.assertFalse(FailedRunReplayListener.retrySuite(suite));
        suite.setName("Failed suite [Default Suite]");
        Assert.assertTrue(FailedRunReplayListener.retrySuite(suite));
        Assert.assertTrue(
                FailedRunReplayListener.retryFile("target/test-output/testng-failed.xml"));
        Assert.assertFalse(
                FailedRunReplayListener.retryFile("src/test/resources/regression-testng.xml"));
        Assert.assertFalse(FailedRunReplayListener.retryFile(null));
    }

    @Test
    public void generatedIdeSelectionExcludesConfigurationMethods() {
        var suite = new XmlSuite();
        var test = new XmlTest(suite);
        var type = new XmlClass(Probe.class);
        type.setIncludedMethods(
                List.of(new XmlInclude("actualCase"), new XmlInclude("prepareCase")));
        test.setXmlClasses(List.of(type));
        Assert.assertEquals(
                FailedRunReplayListener.selectedMethods(List.of(suite)),
                Set.of(Probe.class.getName() + "#actualCase"));
    }

    @Test
    public void storesOnlyActualFailuresAndRebuildsTheirExactOriginalExecutionChoices()
            throws Exception {
        var keys =
                List.of(
                        "erp.rerun.store",
                        "erp.rerun.session",
                        "erp.rerun.context",
                        "ReplayTenant.Username",
                        "ReplayTenant.Password");
        var previous = new HashMap<String, String>();
        keys.forEach(key -> previous.put(key, System.getProperty(key)));
        try {
            System.setProperty(
                    "erp.rerun.store", Files.createTempDirectory("rerun-contract-").toString());
            System.clearProperty("erp.rerun.session");
            System.clearProperty("erp.rerun.context");
            System.setProperty("ReplayTenant.Username", "replay-user");
            System.setProperty("ReplayTenant.Password", "private-test-password");
            var choice =
                    new BusinessRunDialog.Selection(
                            new BusinessRunRequest(
                                    ActivityType.RESTAURANT,
                                    DiscountLevel.ITEMS,
                                    TaxPolicy.PRICE_INCLUDED,
                                    StocktakingMethod.CONTINUOUS,
                                    true),
                            "Smoke",
                            "LocalHeadless",
                            new BusinessRunTarget(
                                    "Cloud", "ReplayTenant", "https://example.invalid", "", null),
                            3,
                            false);
            FailedRunStore.save(choice, "context-one");
            FailedRunStore.failed(Probe.class.getName(), "prepareCase");
            Assert.assertTrue(FailedRunStore.latest().isEmpty());
            FailedRunStore.failed(Probe.class.getName(), "actualCase");
            FailedRunStore.failed(Probe.class.getName(), "actualCase");
            var contexts = FailedRunStore.latest();
            Assert.assertEquals(contexts.size(), 1);
            Assert.assertEquals(contexts.getFirst().getJSONArray("failedMethods").length(), 1);
            Assert.assertFalse(contexts.toString().contains("private-test-password"));
            Assert.assertFalse(contexts.toString().contains("replay-user"));
            var listener = new FailedRunMatrixListener(contexts, Set.of());
            var restored = listener.choose();
            Assert.assertEquals(restored.business(), choice.business());
            Assert.assertEquals(restored.level(), "Smoke");
            Assert.assertEquals(restored.execution(), "LocalHeadless");
            Assert.assertEquals(restored.workers(), 3);
            Assert.assertFalse(restored.resourceProtection());
            var rounds = listener.planRounds(Files.createTempDirectory("rerun-plan-"));
            Assert.assertEquals(rounds.size(), 1);
            var suites = listener.planSuites(rounds.getFirst(), 3, Path.of("unused"));
            Assert.assertEquals(
                    BusinessRegressionMatrix.methods(suites),
                    Set.of(Probe.class.getName() + "#actualCase"));
            Assert.assertEquals(
                    FailedRunMatrixListener.selection(
                                    contexts.getFirst().getJSONObject("selection"))
                            .business(),
                    choice.business());
            System.setProperty("ReplayTenant.Username", "different-user");
            Assert.expectThrows(IllegalStateException.class, listener::choose);
        } finally {
            previous.forEach(
                    (key, value) -> {
                        if (value == null) System.clearProperty(key);
                        else System.setProperty(key, value);
                    });
        }
    }

    @Test
    public void rejectsContextPathsOutsideDedicatedStore() {
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> FailedRunStore.checked(Path.of("src/main/resources/WebData.properties")));
    }

    @Test
    public void explicitRerunExecutesOnlyTheSavedCaseWithPreparationAndCleanup() throws Exception {
        var keys =
                List.of(
                        "erp.rerun.store",
                        "erp.rerun.session",
                        "erp.rerun.context",
                        "ReplayTenant.Username",
                        "ReplayTenant.Password",
                        "allure.results.directory",
                        "allure.report.directory");
        var previous = new HashMap<String, String>();
        keys.forEach(key -> previous.put(key, System.getProperty(key)));
        try {
            System.setProperty(
                    "erp.rerun.store", Files.createTempDirectory("rerun-engine-").toString());
            System.clearProperty("erp.rerun.session");
            System.clearProperty("erp.rerun.context");
            System.setProperty("ReplayTenant.Username", "replay-user");
            System.setProperty("ReplayTenant.Password", "private-test-password");
            var choice =
                    new BusinessRunDialog.Selection(
                            new BusinessRunRequest(
                                    ActivityType.PUBLIC,
                                    DiscountLevel.TRANSACTION,
                                    TaxPolicy.NET_BASED,
                                    StocktakingMethod.PERIODIC,
                                    false),
                            "Smoke",
                            "LocalHeadless",
                            new BusinessRunTarget(
                                    "Cloud", "ReplayTenant", "https://example.invalid", "", null),
                            3,
                            false);
            FailedRunStore.save(choice, "engine-case");
            FailedRunStore.failed(Probe.class.getName(), "actualCase");
            var events = new ArrayList<String>();
            var listener =
                    new FailedRunReplayListener() {
                        @Override
                        FailedRunMatrixListener replay(
                                List<JSONObject> contexts, Set<String> wanted) {
                            return new FailedRunMatrixListener(contexts, wanted) {
                                @Override
                                BusinessRunListener lifecycle(
                                        BusinessRunDialog.Selection selected, XmlSuite suite) {
                                    Assert.assertEquals(selected.business(), choice.business());
                                    Assert.assertEquals(selected.level(), "Smoke");
                                    Assert.assertEquals(selected.workers(), 3);
                                    Assert.assertFalse(selected.resourceProtection());
                                    return new BusinessRunListener() {
                                        @Override
                                        public void alter(List<XmlSuite> ignored) {
                                            events.add("prepare");
                                        }

                                        @Override
                                        public void onExecutionFinish() {
                                            events.add("cleanup");
                                        }
                                    };
                                }
                            };
                        }
                    };
            var suite = new XmlSuite();
            suite.setParameters(new HashMap<>(Map.of("erp.rerun.failed", "true")));
            var suites = new ArrayList<>(List.of(suite));
            listener.alter(suites);
            var engine = new org.testng.TestNG(false);
            engine.setVerbose(0);
            engine.setXmlSuites(suites);
            engine.addListener(listener);
            engine.addListener(
                    new org.testng.ITestListener() {
                        @Override
                        public void onTestSuccess(org.testng.ITestResult result) {
                            events.add("case");
                        }
                    });
            engine.run();
            Assert.assertEquals(events, List.of("prepare", "case", "cleanup"));
        } finally {
            previous.forEach(
                    (key, value) -> {
                        if (value == null) System.clearProperty(key);
                        else System.setProperty(key, value);
                    });
        }
    }

    public static class Probe {
        @BeforeMethod
        public void prepareCase() {}

        @Test
        public void actualCase() {}
    }
}
