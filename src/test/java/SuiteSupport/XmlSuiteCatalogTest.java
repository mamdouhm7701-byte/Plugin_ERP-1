/* شرح الملف: يتأكد دون فتح البرنامج أن اختيار XML يحافظ على الفلاتر والإعدادات ويمنع الملفات الداخلية والخروج من مسار المشروع. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy;
import java.nio.file.*;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class XmlSuiteCatalogTest {
    @Test
    public void accountGroupListIsIncludedOnceWithoutRepeatingItsCrudClass() throws Exception {
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/settings/coverage-expansion-testng.xml",
                        "additional/internal/reviews/modules/inventory/list-data-depth-testng.xml")) {
            var suites =
                    XmlSuiteCatalog.plan(
                            Path.of(""), file, 3, Files.createTempDirectory("group-list-plan-"));
            Assert.assertEquals(
                    suites.stream()
                            .flatMap(suite -> suite.getTests().stream())
                            .flatMap(test -> test.getXmlClasses().stream())
                            .filter(
                                    type ->
                                            type.getName()
                                                    .equals(
                                                            "CoverageTest.AccountGroupListValuesTest"))
                            .count(),
                    1L,
                    file);
        }
    }

    @Test
    public void accountingReportSelectionKeepsOnlyItsOwnContentMethod() throws Exception {
        var suites =
                XmlSuiteCatalog.plan(
                        Path.of(""),
                        "additional/internal/reviews/modules/sales/accounting-report-content-testng.xml",
                        3,
                        Files.createTempDirectory("accounting-content-plan-"));
        var classes =
                suites.stream()
                        .flatMap(suite -> suite.getTests().stream())
                        .flatMap(test -> test.getXmlClasses().stream())
                        .toList();
        Assert.assertEquals(classes.size(), 1);
        Assert.assertEquals(classes.getFirst().getName(), "Invoice.AccountingReportContentTest");
        Assert.assertEquals(
                BusinessLevelContracts.methods(classes.getFirst()),
                java.util.Set.of(
                        "ledgerIncludesPostedInvoiceAndExcludesUnpostedInvoiceOnSameAccount"));
        var sales =
                XmlSuiteCatalog.plan(
                        Path.of(""),
                        "additional/internal/reviews/modules/sales/sales-testng.xml",
                        3,
                        Files.createTempDirectory("accounting-sales-plan-"));
        Assert.assertEquals(
                sales.stream()
                        .flatMap(suite -> suite.getTests().stream())
                        .flatMap(test -> test.getXmlClasses().stream())
                        .filter(
                                type ->
                                        type.getName()
                                                .equals("Invoice.AccountingReportContentTest"))
                        .count(),
                1L);
    }

    @Test
    public void masterListContentAppearsOnceInBasicModuleAndDepthReview() throws Exception {
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/basic-data/basic-data-testng.xml",
                        "additional/internal/reviews/modules/inventory/list-data-depth-testng.xml")) {
            var suites =
                    XmlSuiteCatalog.plan(
                            Path.of(""), file, 3, Files.createTempDirectory("master-list-plan-"));
            var classes =
                    suites.stream()
                            .flatMap(suite -> suite.getTests().stream())
                            .flatMap(test -> test.getXmlClasses().stream())
                            .toList();
            for (String name :
                    List.of(
                            "Plugin_ERP.Tests.LoginTest.BasicDataTest.BasicMasterListValuesTest",
                            "Plugin_ERP.Tests.LoginTest.BasicDataTest.DiscountTypeListValuesTest",
                            "Plugin_ERP.Tests.LoginTest.BasicDataTest.BankListFilterValuesTest",
                            "Plugin_ERP.Tests.LoginTest.BasicDataTest.RouteStatusListValuesTest")) {
                Assert.assertEquals(
                        classes.stream().filter(type -> type.getName().equals(name)).count(),
                        1L,
                        file + ": " + name);
            }
            Assert.assertTrue(
                    classes.stream()
                            .noneMatch(type -> type.getName().startsWith("HumanResourcesTest.")));
        }
    }

    @Test
    public void stockContentSuiteSelectsOnlyBalanceMovementAndItemContentClasses()
            throws Exception {
        var suites =
                XmlSuiteCatalog.plan(
                        Path.of(""),
                        "additional/internal/reviews/modules/sales/stock-report-content-testng.xml",
                        3,
                        Files.createTempDirectory("stock-content-plan-"));
        var names =
                suites.stream()
                        .flatMap(suite -> suite.getTests().stream())
                        .flatMap(test -> test.getXmlClasses().stream())
                        .map(org.testng.xml.XmlClass::getName)
                        .toList();
        Assert.assertEquals(
                new java.util.HashSet<>(names),
                java.util.Set.of(
                        "Invoice.StockReportContentTest",
                        "Invoice.StockMovementReportContentTest",
                        "Invoice.ItemThresholdReportContentTest"));
        Assert.assertEquals(names.size(), 3);
        var module =
                XmlSuiteCatalog.plan(
                        Path.of(""),
                        "additional/internal/reviews/modules/inventory/store-testng.xml",
                        3,
                        Files.createTempDirectory("stock-module-plan-"));
        Assert.assertEquals(
                module.stream()
                        .flatMap(suite -> suite.getTests().stream())
                        .flatMap(test -> test.getXmlClasses().stream())
                        .filter(
                                type ->
                                        type.getName()
                                                .equals("Invoice.StockMovementReportContentTest"))
                        .count(),
                1L);
    }

    @Test
    public void moduleSuitesSelectEachNewContentClassOnce() throws Exception {
        for (var entry :
                java.util.Map.of(
                                "additional/internal/reviews/modules/inventory/store-testng.xml",
                                        "Invoice.StockReportContentTest",
                                "additional/internal/reviews/modules/finance/financial-movements-testng.xml",
                                        "FinancialMovementsTest.FinancialReportContentTest")
                        .entrySet()) {
            var suites =
                    XmlSuiteCatalog.plan(
                            Path.of(""),
                            entry.getKey(),
                            3,
                            Files.createTempDirectory("module-content-plan-"));
            var selected =
                    suites.stream()
                            .flatMap(suite -> suite.getTests().stream())
                            .flatMap(test -> test.getXmlClasses().stream())
                            .filter(type -> type.getName().equals(entry.getValue()))
                            .toList();
            Assert.assertEquals(selected.size(), 1, entry.getKey());
            if (entry.getKey()
                    .equals(
                            "additional/internal/reviews/modules/finance/financial-movements-testng.xml")) {
                Assert.assertEquals(
                        selected.getFirst().getIncludedMethods().stream()
                                .map(org.testng.xml.XmlInclude::getName)
                                .toList(),
                        List.of("filteredFinancialReportMatchesSavedMovementAndExcludesControl"));
            }
        }
    }

    @Test
    public void financialReportSuiteDoesNotRepeatInheritedMovementTests() throws Exception {
        var suite =
                XmlSuiteCatalog.plan(
                                Path.of(""),
                                "additional/internal/reviews/modules/finance/financial-report-content-testng.xml",
                                3,
                                Files.createTempDirectory("financial-content-plan-"))
                        .getFirst();
        var classes = suite.getTests().getFirst().getXmlClasses();
        Assert.assertEquals(classes.size(), 1);
        Assert.assertEquals(
                classes.getFirst().getName(), "FinancialMovementsTest.FinancialReportContentTest");
        Assert.assertEquals(
                classes.getFirst().getIncludedMethods().stream()
                        .map(org.testng.xml.XmlInclude::getName)
                        .toList(),
                List.of("filteredFinancialReportMatchesSavedMovementAndExcludesControl"));
        Assert.assertEquals(
                BusinessLevelContracts.methods(classes.getFirst()),
                java.util.Set.of("filteredFinancialReportMatchesSavedMovementAndExcludesControl"));
    }

    @Test
    public void contentSuitesSelectIndependentReportCasesWithoutHrOrNavigationOnlyTests()
            throws Exception {
        for (var entry :
                java.util.Map.of(
                                "additional/internal/reviews/modules/sales/sales-report-content-testng.xml",
                                        "Invoice.SalesReportContentTest",
                                "additional/internal/reviews/modules/purchases/purchase-report-content-testng.xml",
                                        "Purches.PurchaseReportContentTest")
                        .entrySet()) {
            var suites =
                    XmlSuiteCatalog.plan(
                            Path.of(""),
                            entry.getKey(),
                            3,
                            Files.createTempDirectory("content-suite-"));
            Assert.assertEquals(suites.size(), 1);
            var suite = suites.getFirst();
            Assert.assertEquals(suite.getParallel(), org.testng.xml.XmlSuite.ParallelMode.NONE);
            Assert.assertTrue(suite.getChildSuites().isEmpty());
            var classes =
                    suite.getTests().stream()
                            .flatMap(t -> t.getXmlClasses().stream())
                            .map(org.testng.xml.XmlClass::getName)
                            .toList();
            Assert.assertEquals(classes, List.of(entry.getValue()));
        }
    }

    @Test
    public void listDepthReviewKeepsWarehouseSelectionNarrowAndHrSeparate() throws Exception {
        var suite =
                XmlSuiteCatalog.plan(
                                Path.of(""),
                                "additional/internal/reviews/modules/inventory/list-data-depth-testng.xml",
                                3,
                                Files.createTempDirectory("list-depth-plan-"))
                        .getFirst();
        Assert.assertEquals(suite.getParallel(), org.testng.xml.XmlSuite.ParallelMode.NONE);
        var warehouses = suite.getTests().get(1).getXmlClasses();
        Assert.assertEquals(warehouses.size(), 5);
        for (var type : warehouses) {
            Assert.assertTrue(type.getName().startsWith("StoreTest."));
            Assert.assertEquals(
                    type.getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList(),
                    List.of("SM_ListStructure"));
            Assert.assertTrue(BusinessLevelContracts.methods(type).contains("SM_ListStructure"));
        }
        Assert.assertTrue(
                suite.getTests().stream()
                        .flatMap(t -> t.getXmlClasses().stream())
                        .noneMatch(c -> c.getName().startsWith("HumanResourcesTest.")));
        Assert.assertEquals(suite.getChildSuites().size(), 1);
        Assert.assertTrue(
                suite.getChildSuites().getFirst().getTests().stream()
                        .flatMap(t -> t.getXmlClasses().stream())
                        .allMatch(c -> c.getName().startsWith("FinancialMovementsTest.")));
    }

    @Test
    public void parallelInvoiceReviewKeepsPoliciesAndExclusiveCashierStagesSeparated()
            throws Exception {
        String previous = System.getProperty("xml.review.parallel");
        try {
            System.setProperty("xml.review.parallel", "true");
            var suites =
                    XmlSuiteCatalog.plan(
                            Path.of(""),
                            XmlSuiteCatalog.INVOICE_REVIEW,
                            6,
                            Files.createTempDirectory("parallel-invoice-review-"));
            Assert.assertEquals(suites.size(), 3);
            Assert.assertEquals(suites.get(1).getThreadCount(), 2);
            var names =
                    suites.get(1).getTests().getFirst().getXmlClasses().stream()
                            .map(org.testng.xml.XmlClass::getName)
                            .collect(java.util.stream.Collectors.toSet());
            Assert.assertEquals(
                    names,
                    java.util.Set.of(
                            "Invoice.SalesInvoiceTaxReviewTest",
                            "Purches.PurchaseInvoiceTaxReviewTest"));
            Assert.assertEquals(
                    suites.get(2).getParallel(), org.testng.xml.XmlSuite.ParallelMode.NONE);
            XmlReviewSuiteListener.limitWorkers(suites.get(1), 1);
            Assert.assertEquals(
                    suites.get(1).getParallel(), org.testng.xml.XmlSuite.ParallelMode.NONE);
        } finally {
            if (previous == null) System.clearProperty("xml.review.parallel");
            else System.setProperty("xml.review.parallel", previous);
        }
    }

    @Test
    public void catalogContainsInvoiceReviewAndExplainsSalesRestrictions() {
        var entries = XmlSuiteCatalog.load(Path.of(""));
        Assert.assertTrue(
                entries.stream().noneMatch(e -> e.path().equals(XmlSuiteCatalog.INVOICE_REVIEW)));
        Assert.assertTrue(
                entries.stream()
                        .anyMatch(
                                e ->
                                        e.path()
                                                .equals(
                                                        "suites/modules/sales/sales-invoice-testng.xml")));
        Assert.assertFalse(
                entries.stream()
                        .anyMatch(
                                e ->
                                        e.path().contains("interactive")
                                                || e.path().equals("ci-testng.xml")
                                                || e.path().contains("/internal/")
                                                || e.path().contains("/legacy/")));
    }

    @Test
    public void chosenXmlPreservesMethodsParametersAndListeners() throws Exception {
        Path root = Files.createTempDirectory("xml-selection");
        Path resources = Files.createDirectories(root.resolve("src/test/resources"));
        Files.writeString(
                resources.resolve("sample-testng.xml"),
                """
                <suite name="Selected" parallel="classes"><parameter name="recipe" value="tax"/>
                <listeners><listener class-name="SuiteSupport.BranchIsolationListener"/></listeners>
                <test name="Only selected"><classes><class name="Invoice.SalesInvoiceTaxReviewTest"><methods><include name="reviewSalesInvoice"/></methods></class></classes></test></suite>
                """);
        var suites = XmlSuiteCatalog.plan(root, "sample-testng.xml", 4, root.resolve("output"));
        Assert.assertEquals(suites.getFirst().getParameter("recipe"), "tax");
        Assert.assertEquals(
                suites.getFirst().getListeners(), List.of("SuiteSupport.BranchIsolationListener"));
        Assert.assertEquals(
                suites.getFirst()
                        .getTests()
                        .getFirst()
                        .getXmlClasses()
                        .getFirst()
                        .getIncludedMethods()
                        .getFirst()
                        .getName(),
                "reviewSalesInvoice");
        Assert.assertEquals(suites.getFirst().getThreadCount(), 1);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> XmlSuiteCatalog.plan(root, "../ci-testng.xml", 1, root.resolve("bad")));
    }

    @Test
    public void matrixRunsEveryPolicyOnceAndOrdinaryXmlUsesSelectedPolicyOnly() {
        Assert.assertEquals(
                XmlReviewPolicies.policies(true, TaxPolicy.ITEM_BASED),
                List.of(TaxPolicy.NET_BASED, TaxPolicy.ITEM_BASED, TaxPolicy.PRICE_INCLUDED));
        Assert.assertEquals(
                XmlReviewPolicies.policies(false, TaxPolicy.ITEM_BASED),
                List.of(TaxPolicy.ITEM_BASED));
    }

    @Test
    public void invoiceSuiteHasFourIndependentWorkflowClasses() throws Exception {
        var suites =
                XmlSuiteCatalog.plan(
                        Path.of(""),
                        XmlSuiteCatalog.INVOICE_REVIEW,
                        1,
                        Files.createTempDirectory("invoice-plan"));
        var types = suites.getFirst().getTests().getFirst().getXmlClasses();
        Assert.assertEquals(
                types.stream().map(org.testng.xml.XmlClass::getName).toList(),
                List.of(
                        "SuiteSupport.BusinessProfileVerificationTest",
                        "Invoice.SalesInvoiceTaxReviewTest",
                        "SpecialSalesTest.PosInvoiceTaxReviewTest",
                        "SpecialSalesTest.RestaurantInvoiceTaxReviewTest",
                        "Purches.PurchaseInvoiceTaxReviewTest"));
        for (var type : types) Assert.assertFalse(BusinessLevelContracts.methods(type).isEmpty());
    }

    @Test
    public void blockedStartupExplainsActiveRunInsteadOfSuggestingMissingTests() {
        var message =
                XmlReviewSuiteListener.startupMessage(
                        new IllegalStateException(
                                "Another ERP run is active. Wait for it to finish."));
        Assert.assertTrue(message.contains("تشغيل ERP آخر"));
        Assert.assertTrue(message.contains("انتظر"));
        Assert.assertTrue(
                XmlReviewSuiteListener.startupMessage(new IllegalArgumentException("Missing XML"))
                        .contains("Missing XML"));
    }
}
