/* شرح الملف: يثبت ظهور الحالات الأصلية كحالات TestNG منفصلة وترتيب الجولات ووقف الجولات عند فشل التنظيف. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;

import org.testng.*;
import org.testng.annotations.Test;
import org.testng.xml.*;

import java.nio.file.*;
import java.util.*;

public final class BusinessMatrixSuiteListenerTest {
    private static final List<String> events = new ArrayList<>();
    private static int preparedCases;
    private static int finishedCases;
    private static int providerCalls;

    @Test
    public void nativeCasesAreReportedSeparatelyAndCleanupPrecedesTheNextRound() {
        run(false);
        Assert.assertEquals(
                events, List.of("prepare", "case", "cleanup", "prepare", "case", "cleanup"));
    }

    @Test
    public void failedCleanupPreventsPreparingOrExecutingTheNextRound() {
        run(true);
        Assert.assertEquals(events, List.of("prepare", "case", "cleanup"));
    }

    @Test
    public void failedCleanupDoesNotEmitSkippedCasesAcrossSeventyTwoRounds() {
        run(true, 72);
        Assert.assertEquals(events, List.of("prepare", "case", "cleanup"));
    }

    @Test
    public void stopCleansActiveRoundWithoutPreparingLaterRounds() throws Exception {
        Path output = Files.createTempDirectory("matrix-stop-");
        String previous = System.getProperty("erp.studio.stop.file");
        try {
            System.setProperty(
                    "erp.studio.stop.file", output.resolve(StudioStopControl.FILE).toString());
            run(false, 3, output);
            Assert.assertEquals(events, List.of("prepare", "case", "cleanup"));
        } finally {
            if (previous == null) System.clearProperty("erp.studio.stop.file");
            else System.setProperty("erp.studio.stop.file", previous);
        }
    }

    private void run(boolean failCleanup) {
        run(failCleanup, 2);
    }

    private void run(boolean failCleanup, int roundCount) {
        run(failCleanup, roundCount, null);
    }

    private void run(boolean failCleanup, int roundCount, Path stopOutput) {
        events.clear();
        preparedCases = 0;
        finishedCases = 0;
        providerCalls = 0;
        var request =
                new BusinessRunRequest(
                        ActivityType.PUBLIC,
                        DiscountLevel.TRANSACTION,
                        TaxPolicy.NET_BASED,
                        StocktakingMethod.PERIODIC,
                        false);
        var method = Probe.class.getName() + "#visibleCase";
        var summaryFolder = new Path[1];
        var listener =
                new BusinessMatrixSuiteListener() {
                    @Override
                    BusinessRunDialog.Selection choose() {
                        return new BusinessRunDialog.Selection(
                                request,
                                "Regression",
                                "LocalHeadless",
                                new BusinessRunTarget(
                                        "Cloud",
                                        "qa",
                                        "https://example.invalid",
                                        "test-user",
                                        "test-value".toCharArray()),
                                3);
                    }

                    @Override
                    List<BusinessRegressionMatrix.Round> planRounds(Path folder) {
                        summaryFolder[0] = folder.getParent();
                        return java.util.stream.IntStream.range(0, roundCount)
                                .mapToObj(
                                        index ->
                                                new BusinessRegressionMatrix.Round(
                                                        index == 0
                                                                ? request
                                                                : new BusinessRunRequest(
                                                                        ActivityType.PUBLIC,
                                                                        DiscountLevel.ITEMS,
                                                                        TaxPolicy.NET_BASED,
                                                                        StocktakingMethod.PERIODIC,
                                                                        false),
                                                        Set.of(method)))
                                .toList();
                    }

                    @Override
                    List<XmlSuite> planSuites(
                            BusinessRegressionMatrix.Round scope, int workers, Path folder) {
                        var suite = new XmlSuite();
                        new XmlTest(suite).setXmlClasses(List.of(new XmlClass(Probe.class)));
                        return new ArrayList<>(List.of(suite));
                    }

                    @Override
                    BusinessRunListener lifecycle(
                            BusinessRunDialog.Selection choice, XmlSuite suite) {
                        return new BusinessRunListener() {
                            @Override
                            public void alter(List<XmlSuite> ignored) {
                                events.add("prepare");
                            }

                            @Override
                            public void onExecutionFinish() {
                                events.add("cleanup");
                                if (failCleanup) throw new IllegalStateException("cleanup probe");
                            }
                        };
                    }
                };
        var engine = new TestNG(false);
        engine.setVerbose(0);
        engine.setXmlSuites(new ArrayList<>(List.of(new XmlSuite())));
        engine.addListener(listener);
        var reported = new ArrayList<String>();
        var skipped = new ArrayList<String>();
        engine.addListener(
                new ITestListener() {
                    @Override
                    public void onTestSuccess(ITestResult result) {
                        reported.add(result.getMethod().getMethodName());
                        if (stopOutput != null) {
                            try {
                                StudioStopControl.request(stopOutput);
                            } catch (java.io.IOException failure) {
                                throw new AssertionError(failure);
                            }
                        }
                    }

                    @Override
                    public void onTestSkipped(ITestResult result) {
                        skipped.add(result.getMethod().getMethodName());
                    }
                });
        try {
            engine.run();
        } catch (IllegalStateException failure) {
            if (!failCleanup) throw failure;
        }
        boolean halted = failCleanup || stopOutput != null;
        Assert.assertEquals(reported.size(), halted ? 1 : 2);
        Assert.assertTrue(reported.stream().allMatch("visibleCase"::equals));
        Assert.assertTrue(
                skipped.isEmpty(), "Unstarted rounds must not generate per-case skip results");
        Assert.assertEquals(preparedCases, halted ? 1 : roundCount);
        Assert.assertEquals(finishedCases, halted ? 1 : roundCount);
        Assert.assertEquals(
                providerCalls,
                halted ? 1 : roundCount,
                "Blocked rounds must not evaluate data providers without an active profile");
        try {
            var summary =
                    new org.json.JSONObject(
                            Files.readString(summaryFolder[0].resolve("matrix-summary.json")));
            Assert.assertEquals(summary.getBoolean("blocked"), failCleanup);
            Assert.assertEquals(summary.getInt("unstartedRounds"), halted ? roundCount - 1 : 0);
            Assert.assertEquals(summary.getBoolean("complete"), !halted);
            Assert.assertEquals(summary.getBoolean("cleanupComplete"), !failCleanup);
            if (failCleanup)
                Assert.assertTrue(summary.getString("blockReason").contains("cleanup probe"));
        } catch (java.io.IOException failure) {
            throw new AssertionError("Matrix completion evidence must be readable", failure);
        }
    }

    public static class Probe {
        @org.testng.annotations.DataProvider
        public Object[][] values() {
            providerCalls++;
            return new Object[][] {{"probe"}};
        }

        @org.testng.annotations.BeforeMethod
        public void prepareCase() {
            preparedCases++;
        }

        @org.testng.annotations.AfterMethod(alwaysRun = true)
        public void finishCase() {
            finishedCases++;
        }

        @Test(dataProvider = "values")
        public void visibleCase(String ignored) {
            events.add("case");
        }
    }
}
