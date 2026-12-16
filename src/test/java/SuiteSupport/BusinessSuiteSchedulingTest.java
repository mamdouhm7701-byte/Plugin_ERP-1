/* شرح الملف: اختبارات توزيع الحالات التي يمكن تشغيلها معًا وإبقاء الحالات المشتركة منفردة.
 */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.*;

public final class BusinessSuiteSchedulingTest {
    @Test
    public void aggregateAndUnsavedSettingsChecksKeepTheirExclusiveStage() {
        var classes =
                List.of(
                        "Invoice.SalesDashboardContentTest",
                        "Purches.PurchaseDashboardContentTest",
                        "Invoice.SalesDashboardReturnContentTest",
                        "Purches.PurchaseDashboardReturnContentTest",
                        "CoverageTest.UsersAndAgentsDashboardContentTest",
                        "Invoice.BranchesDashboardContentTest",
                        "Invoice.ConcreteDashboardContentTest",
                        "Invoice.ConcreteDashboardQuantityTest",
                        "Invoice.ConcreteBlockSystemTest",
                        "SpecialSalesTest.KitchenOrdersBoardTest",
                        "SpecialSalesTest.KitchenOrdersBoardIdentityTest",
                        "StoreTest.TransferAcceptanceDecisionTest",
                        "CoverageTest.BranchSettingsReadbackTest",
                        "CoverageTest.CompanySettingsReadbackTest",
                        "CoverageTest.LoyaltySettingsReadbackTest",
                        "CoverageTest.CarShowroomDocumentColumnsTest",
                        "CoverageTest.CarShowroomCatalogueTest");
        var input = new XmlSuite();
        input.setName("Aggregate and settings isolation");
        new XmlTest(input).setXmlClasses(classes.stream().map(XmlClass::new).toList());
        var planned = BusinessSuiteScheduling.partition(List.of(input), 6);
        Assert.assertEquals(planned.size(), 1);
        Assert.assertEquals(planned.getFirst().getThreadCount(), 1);
        Assert.assertEquals(planned.getFirst().getParallel(), XmlSuite.ParallelMode.NONE);
        Assert.assertEquals(
                planned.getFirst().getTests().getFirst().getXmlClasses().stream()
                        .map(XmlClass::getName)
                        .collect(java.util.stream.Collectors.toSet()),
                Set.copyOf(classes));
    }

    @Test
    public void businessPlanKeepsEveryCaseWhenBrowserLimitChanges() throws Exception {
        for (var activity :
                List.of(
                        Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.RESTAURANT,
                        Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.CONCRETE)) {
            var request =
                    new Plugin_ERP.BranchProfiles.BusinessRunRequest(
                            activity,
                            Plugin_ERP.BranchProfiles.BranchPolicies.DiscountLevel.TRANSACTION,
                            Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy.NET_BASED,
                            Plugin_ERP.BranchProfiles.BranchPolicies.StocktakingMethod.PERIODIC,
                            activity
                                    == Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType
                                            .RESTAURANT);
            for (String level : List.of("Business checks", "Smoke", "Sanity")) {
                var serial =
                        BusinessRunSuites.plan(
                                java.nio.file.Path.of(""),
                                request,
                                level,
                                1,
                                java.nio.file.Files.createTempDirectory("business-serial-plan-"));
                var parallel =
                        BusinessRunSuites.plan(
                                java.nio.file.Path.of(""),
                                request,
                                level,
                                3,
                                java.nio.file.Files.createTempDirectory("business-parallel-plan-"));
                Assert.assertEquals(
                        cases(parallel), cases(serial), "Cases changed with browser count");
                for (var suite : parallel) {
                    Assert.assertTrue(suite.getThreadCount() <= 3);
                    if (suite.getParallel() == XmlSuite.ParallelMode.CLASSES)
                        for (var test : suite.getTests())
                            for (var type : test.getXmlClasses())
                                Assert.assertTrue(
                                        BranchIsolationListener.independent(type.getName()),
                                        "Unreviewed class became parallel");
                }
            }
        }
    }

    private static List<String> cases(List<XmlSuite> suites) {
        return suites.stream()
                .flatMap(s -> s.getTests().stream())
                .flatMap(t -> t.getXmlClasses().stream())
                .flatMap(
                        c ->
                                BusinessLevelContracts.methods(c).stream()
                                        .map(m -> c.getName() + "#" + m))
                .sorted()
                .toList();
    }

    private List<XmlSuite> source() {
        var suite = new XmlSuite();
        suite.setName("Business scheduling");
        var test = new XmlTest(suite);
        var tables = new XmlClass("CoverageTest.TablesCoverageTest");
        tables.setIncludedMethods(
                new ArrayList<>(List.of(new XmlInclude("createsAndReadsBackExactOwnedRecord"))));
        test.setXmlClasses(
                new ArrayList<>(
                        List.of(
                                new XmlClass("SuiteSupport.BusinessProfileVerificationTest"),
                                tables,
                                new XmlClass("Invoice.UnderReviewCoverageTest"),
                                new XmlClass(
                                        "SpecialSalesTest.RestaurantMinimumAdditionalTaxTest"))));
        return List.of(suite);
    }

    @Test
    public void parallelStageContainsOnlyReviewedClassesAndRetainsMethodSelection() {
        var result = BusinessSuiteScheduling.partition(source(), 3);
        Assert.assertEquals(result.size(), 3);
        Assert.assertEquals(
                result.getFirst().getTests().getFirst().getXmlClasses().getFirst().getName(),
                "SuiteSupport.BusinessProfileVerificationTest");
        var parallel = result.get(1);
        Assert.assertEquals(parallel.getParallel(), XmlSuite.ParallelMode.CLASSES);
        Assert.assertEquals(parallel.getThreadCount(), 3);
        Assert.assertEquals(parallel.getDataProviderThreadCount(), 1);
        Assert.assertEquals(parallel.getTests().getFirst().getXmlClasses().size(), 2);
        Assert.assertEquals(
                parallel.getTests().getFirst().getXmlClasses().stream()
                        .filter(c -> c.getName().equals("CoverageTest.TablesCoverageTest"))
                        .findFirst()
                        .orElseThrow()
                        .getIncludedMethods()
                        .getFirst()
                        .getName(),
                "createsAndReadsBackExactOwnedRecord");
        var exclusive = result.getLast();
        Assert.assertEquals(exclusive.getThreadCount(), 1);
        Assert.assertEquals(exclusive.getParallel(), XmlSuite.ParallelMode.NONE);
        Assert.assertEquals(
                exclusive.getTests().getFirst().getXmlClasses().getFirst().getName(),
                "SpecialSalesTest.RestaurantMinimumAdditionalTaxTest");
        Assert.assertEquals(
                result.stream()
                        .flatMap(s -> s.getTests().stream())
                        .flatMap(t -> t.getXmlClasses().stream())
                        .count(),
                4L);
    }

    @Test
    public void finalOrderingOnlyReordersReviewedParallelClasses() throws Exception {
        var suites = BusinessSuiteScheduling.partition(source(), 3);
        var parallel = suites.get(1).getTests().getFirst();
        var first = parallel.getXmlClasses().getFirst();
        var second = parallel.getXmlClasses().getLast();
        var verification = List.copyOf(suites.getFirst().getTests().getFirst().getXmlClasses());
        var exclusive = List.copyOf(suites.getLast().getTests().getFirst().getXmlClasses());
        var file = java.nio.file.Files.createTempFile("final-scheduling-", ".json");
        String previous = System.getProperty("suite.timings.file");
        String previousOrder = System.getProperty("suite.longestFirst");
        try {
            java.nio.file.Files.writeString(
                    file,
                    new org.json.JSONObject(
                                    java.util.Map.of(
                                            "measurements",
                                            List.of(
                                                    java.util.Map.of(
                                                            "operation",
                                                            "invocation",
                                                            "target",
                                                            second.getName() + ".setup",
                                                            "totalMilliseconds",
                                                            500,
                                                            "failedCalls",
                                                            0))))
                            .toString());
            System.setProperty("suite.timings.file", file.toString());
            System.setProperty("suite.longestFirst", "true");
            parallel.setThreadCount(1);
            BusinessSuiteScheduling.orderFinalSelection(suites);
            Assert.assertEquals(parallel.getXmlClasses(), List.of(first, second));

            parallel.setThreadCount(3);
            BusinessSuiteScheduling.orderFinalSelection(suites);
            Assert.assertSame(parallel.getXmlClasses().getFirst(), second);
            Assert.assertSame(parallel.getXmlClasses().getLast(), first);
            Assert.assertEquals(
                    suites.getFirst().getTests().getFirst().getXmlClasses(), verification);
            Assert.assertEquals(suites.getLast().getTests().getFirst().getXmlClasses(), exclusive);
        } finally {
            if (previous == null) System.clearProperty("suite.timings.file");
            else System.setProperty("suite.timings.file", previous);
            if (previousOrder == null) System.clearProperty("suite.longestFirst");
            else System.setProperty("suite.longestFirst", previousOrder);
            java.nio.file.Files.delete(file);
        }
    }

    @Test
    public void oneWorkerKeepsOriginalOrderAndUnsupportedCountsStop() {
        var source = source();
        Assert.assertSame(BusinessSuiteScheduling.partition(source, 1), source);
        Assert.expectThrows(
                IllegalArgumentException.class, () -> BusinessSuiteScheduling.partition(source, 0));
        Assert.expectThrows(
                IllegalArgumentException.class, () -> BusinessSuiteScheduling.partition(source, 7));
    }
}
