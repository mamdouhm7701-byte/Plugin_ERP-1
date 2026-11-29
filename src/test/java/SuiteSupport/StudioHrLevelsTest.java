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
        var expectedCounts = List.of(2, 10, 3, 154);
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
                        .get("Smoke")
                        .contains(
                                "HumanResourcesTest.HrHomeNavigationTest#employeesMenuKeepsAuthenticatedHrSession"));
        Assert.assertTrue(
                selections
                        .get("Sanity")
                        .contains(
                                "HumanResourcesTest.HrHomeNavigationTest#homeMenuReturnsFromEmployeesWithoutLeavingHr"));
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
    }

    @Test
    public void ordinaryPlannerProducesOneRunPlanWithErpAndHr() throws Exception {
        Path project = Path.of("").toAbsolutePath();
        Path output = Files.createTempDirectory("hr-shared-plan-");
        var input = StudioSelectionsTest.input();
        var draft = StudioSelections.draft(input);
        var target = new BusinessRunTarget("Cloud", "Example", "https://example.invalid", "", null);
        for (String level :
                List.of(
                        "XML:suites/levels/smoke-testng.xml",
                        "XML:additional/internal/reviews/hr/hr-regression-testng.xml")) {
            var choice =
                    new BusinessRunDialog.Selection(
                            draft.business(), level, "LocalHeadless", target, 3);
            var plan = StudioHrRun.planRun(project, choice, output, true);
            var methods = BusinessRegressionMatrix.methods(plan);
            Assert.assertTrue(
                    methods.contains(
                            "HumanResourcesTest.HrEmployeeLifecycleTest#createsEmployeeWithSelectedReferences"));
            Assert.assertEquals(
                    methods.stream().anyMatch(method -> !method.startsWith("HumanResourcesTest.")),
                    level.contains("smoke"));
            StabilitySelectionEvidence.write(output, plan, "TEST");
            var evidence =
                    new JSONObject(Files.readString(output.resolve("selection-manifest.json")));
            Assert.assertTrue(
                    evidence.getJSONArray("expectedMethods")
                            .toList()
                            .contains(
                                    "HumanResourcesTest.HrEmployeeLifecycleTest.createsEmployeeWithSelectedReferences"));
            Assert.assertEquals(evidence.getJSONArray("expectedMethods").length(), methods.size());
        }
    }
}
