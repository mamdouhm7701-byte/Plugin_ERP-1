package SuiteSupport;

import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.file.*;
import java.util.*;

public final class StudioHrLevelsTest {
    @Test
    public void primaryLevelsSelectRelevantHrCasesAndFullRegression() throws Exception {
        var levels = List.of("Smoke", "Sanity", "E2E", "Regression");
        var expectedCounts = List.of(1, 8, 3, 152);
        var selections = new LinkedHashMap<String, Set<String>>();
        for (int index = 0; index < levels.size(); index++) {
            String level = levels.get(index);
            String xmlLevel = "XML:suites/levels/" + level.toLowerCase(Locale.ROOT) + "-testng.xml";
            String file = StudioHrRun.companion(level).orElseThrow();
            Assert.assertEquals(StudioHrRun.companion(xmlLevel).orElseThrow(), file);
            var plan = StudioHrRun.plan(Path.of(""), file);
            var methods = BusinessRegressionMatrix.methods(plan);
            Assert.assertEquals(methods.size(), (int) expectedCounts.get(index), level);
            Assert.assertTrue(
                    methods.stream().allMatch(method -> method.startsWith("HumanResourcesTest.")));
            Assert.assertTrue(
                    plan.stream()
                            .allMatch(
                                    suite ->
                                            suite.getThreadCount() == 1
                                                    && suite.getDataProviderThreadCount() == 1));
            selections.put(level, methods);
        }
        Assert.assertTrue(selections.get("Sanity").containsAll(selections.get("Smoke")));
        Assert.assertTrue(
                selections
                        .get("Sanity")
                        .contains("HumanResourcesTest.HrPayrollCasesTest#deductionReducesSalary"));
        Assert.assertTrue(
                selections
                        .get("E2E")
                        .contains(
                                "HumanResourcesTest.HrEndToEndTest#employeeEarningAdvanceAndPayrollJourney"));
        Assert.assertTrue(
                selections.values().stream().allMatch(selections.get("Regression")::containsAll));
        Assert.assertTrue(StudioHrRun.companion("MATRIX").isEmpty());
        Assert.assertTrue(
                StudioHrRun.companion("XML:suites/modules/sales/invoice-testng.xml").isEmpty());
        String workflow = Files.readString(Path.of(".github/workflows/erp-live.yml"));
        Assert.assertTrue(workflow.contains("target/hr-case-movements/"));
        Assert.assertTrue(workflow.contains("target/hr-case-payrolls/"));
        var catalog = StudioSelections.catalog(Path.of(""));
        for (Object item : catalog) {
            var entry = (JSONObject) item;
            Assert.assertEquals(
                    entry.optBoolean("includesHr"),
                    entry.getString("path").startsWith("suites/levels/"));
        }
    }

    @Test
    public void combinedOutcomePreservesFailuresAndUnconfirmedHrCleanup() throws Exception {
        Path output = Files.createTempDirectory("hr-level-completion-");
        Path hrMarker = output.resolve("hr-completion.json");
        Files.writeString(
                hrMarker,
                new JSONObject()
                        .put("cleaned", true)
                        .put("exitCode", 0)
                        .put("problem", "")
                        .toString());
        Assert.assertEquals(StudioHrRun.completeLevel(output, 1, 0), 1);
        Assert.assertEquals(BusinessStabilityLauncher.roundExit(output, 1), 1);
        Assert.assertEquals(StudioHrRun.completeLevel(output, 0, 1), 1);
        String pending =
                new JSONObject()
                        .put("cleaned", false)
                        .put("exitCode", 2)
                        .put("problem", "pending HR cleanup")
                        .toString();
        Files.writeString(hrMarker, pending);
        Assert.assertEquals(StudioHrRun.completeLevel(output, 0, 0), 2);
        Assert.assertEquals(StudioFailedReplay.preparationProblem(output), "pending HR cleanup");
        Assert.assertEquals(Files.readString(hrMarker), pending);
    }

    @Test
    public void stopAndBlockedCleanupPreventHrFromStarting() throws Exception {
        String previous = System.getProperty("erp.studio.stop.file");
        Path output = Files.createTempDirectory("hr-level-stop-");
        try {
            System.setProperty(
                    "erp.studio.stop.file", output.resolve(StudioStopControl.FILE).toString());
            Assert.assertTrue(StudioHrRun.canStart(0));
            Assert.assertTrue(StudioHrRun.canStart(1));
            Assert.assertFalse(StudioHrRun.canStart(2));
            StudioStopControl.request(output);
            Assert.assertFalse(StudioHrRun.canStart(0));
        } finally {
            if (previous == null) System.clearProperty("erp.studio.stop.file");
            else System.setProperty("erp.studio.stop.file", previous);
        }
        var monitor = new StudioSmokeRun(Files.createTempDirectory("hr-level-state-"));
        monitor.progress("[نجحت] ERP case | 1 ثانية");
        monitor.progress("[Studio] cleanup");
        monitor.progress("[Studio] hr");
        Assert.assertEquals(monitor.snapshot().getString("phase"), "setup");
        Assert.assertEquals(monitor.snapshot().getInt("passed"), 1);
        Assert.assertTrue(monitor.snapshot().getBoolean("hrStage"));
        Assert.expectThrows(IllegalArgumentException.class, () -> monitor.requestStop(true));
    }
}
