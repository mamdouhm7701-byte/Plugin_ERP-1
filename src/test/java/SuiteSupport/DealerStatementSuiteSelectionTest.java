/* شرح الملف: يتأكد أن ملف كشف العميل والمورد يشغل أربع مراجعات فقط، دون تكرار الحالات العامة للحركات المالية أو إضافتها للتشغيل السريع. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.internal.Parser;

public final class DealerStatementSuiteSelectionTest {
    @Test
    public void dealerReportSuitesSelectOnlyTheirOwnFourCases() throws Exception {
        String type = "FinancialMovementsTest.DealerStatementReportContentTest";
        String method = "savedMovementMatchesDealerStatementAndExcludesOtherDealer";
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/finance/dealer-statement-review-testng.xml",
                        "additional/internal/reviews/modules/finance/financial-movements-testng.xml")) {
            var matches = new ArrayList<org.testng.xml.XmlClass>();
            for (var suite : new Parser("src/test/resources/" + file).parseToList())
                for (var test : suite.getTests())
                    for (var entry : test.getXmlClasses())
                        if (type.equals(entry.getName())) matches.add(entry);
            Assert.assertEquals(matches.size(), 1);
            Assert.assertEquals(
                    matches.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList(),
                    List.of(method));
        }
        Assert.assertEquals(
                new FinancialMovementsTest.DealerStatementReportContentTest()
                        .statementReports()
                        .length,
                4);
        Assert.assertFalse(BranchIsolationListener.independent(type));
    }

    @Test
    public void combinedAgentFiltersSelectEightCasesWithoutInheritedFinancialScenarios()
            throws Exception {
        String type = "FinancialMovementsTest.DealerStatementAgentFilterTest";
        var methods =
                Set.of(
                        "matchingMasterAgentIncludesOnlyTheOwnedMovement",
                        "conflictingMasterAgentExcludesTheOwnedMovement");
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/finance/dealer-statement-filter-review-testng.xml",
                        "additional/internal/reviews/modules/finance/financial-movements-testng.xml")) {
            var matches = new ArrayList<org.testng.xml.XmlClass>();
            for (var suite : new Parser("src/test/resources/" + file).parseToList())
                for (var test : suite.getTests())
                    for (var entry : test.getXmlClasses())
                        if (type.equals(entry.getName())) matches.add(entry);
            Assert.assertEquals(matches.size(), 1);
            var selected =
                    matches.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList();
            Assert.assertEquals(selected.size(), 2);
            Assert.assertEquals(Set.copyOf(selected), methods);
        }
        Assert.assertEquals(
                new FinancialMovementsTest.DealerStatementAgentFilterTest().reportViews().length,
                4);
        Assert.assertFalse(BranchIsolationListener.independent(type));
    }

    @Test
    public void dateFiltersSelectTwelveCasesAndKeepAnExclusiveClass() throws Exception {
        String type = "FinancialMovementsTest.DealerStatementDateFilterTest";
        var expected =
                Set.of(
                        "sameDayPeriodIncludesMovementOnBothDateBoundaries",
                        "earlierPeriodDoesNotIncludeFutureMovement",
                        "laterPeriodCarriesPreviousBalanceWithoutRepeatingMovement");
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/finance/dealer-statement-date-review-testng.xml",
                        "additional/internal/reviews/modules/finance/financial-movements-testng.xml")) {
            var selected = new ArrayList<org.testng.xml.XmlClass>();
            for (var suite : new Parser("src/test/resources/" + file).parseToList())
                for (var test : suite.getTests())
                    for (var entry : test.getXmlClasses())
                        if (type.equals(entry.getName())) selected.add(entry);
            Assert.assertEquals(selected.size(), 1);
            var names =
                    selected.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList();
            Assert.assertEquals(names.size(), 3);
            Assert.assertEquals(Set.copyOf(names), expected);
        }
        Assert.assertEquals(
                new FinancialMovementsTest.DealerStatementDateFilterTest().reportViews().length, 4);
        Assert.assertFalse(BranchIsolationListener.independent(type));
    }

    @Test
    public void groupingFiltersSelectSixteenCasesWithoutGenericFinancialMethods() throws Exception {
        String type = "FinancialMovementsTest.DealerStatementGroupingFilterTest";
        var expected =
                Set.of(
                        "matchingGroupReturnsOwnedDealerRegionAndCorrectAmounts",
                        "conflictingGroupExcludesOwnedDealerMovement");
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/finance/dealer-statement-grouping-review-testng.xml",
                        "additional/internal/reviews/modules/finance/financial-movements-testng.xml")) {
            var matches = new ArrayList<org.testng.xml.XmlClass>();
            for (var suite : new Parser("src/test/resources/" + file).parseToList())
                for (var test : suite.getTests())
                    for (var entry : test.getXmlClasses())
                        if (type.equals(entry.getName())) matches.add(entry);
            Assert.assertEquals(matches.size(), 1);
            var methods =
                    matches.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList();
            Assert.assertEquals(methods.size(), 2);
            Assert.assertEquals(Set.copyOf(methods), expected);
        }
        Assert.assertEquals(
                new FinancialMovementsTest.DealerStatementGroupingFilterTest()
                        .reportGroups()
                        .length,
                8);
        Assert.assertFalse(BranchIsolationListener.independent(type));
    }

    @Test
    public void debtReviewSelectsOnlyTwoContentCases() throws Exception {
        String type = "FinancialMovementsTest.DealerDebtReportContentTest";
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/finance/dealer-debt-review-testng.xml",
                        "additional/internal/reviews/modules/finance/financial-movements-testng.xml")) {
            var matches = new ArrayList<org.testng.xml.XmlClass>();
            for (var suite : new Parser("src/test/resources/" + file).parseToList())
                for (var test : suite.getTests())
                    for (var entry : test.getXmlClasses())
                        if (type.equals(entry.getName())) matches.add(entry);
            Assert.assertEquals(matches.size(), 1);
            Assert.assertEquals(
                    matches.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList(),
                    List.of("currentUnpaidInvoiceMatchesDebtBucketsAndExcludesOtherDealer"));
        }
        Assert.assertEquals(
                new FinancialMovementsTest.DealerDebtReportContentTest().dealerKinds().length, 2);
        Assert.assertFalse(BranchIsolationListener.independent(type));
    }

    @Test
    public void ageBoundaryReviewSelectsThirtyTwoCasesAndStaysExclusive() throws Exception {
        String type = "FinancialMovementsTest.DealerDebtAgeBoundaryTest";
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/finance/dealer-debt-age-boundary-review-testng.xml",
                        "additional/internal/reviews/modules/finance/financial-movements-testng.xml")) {
            var matches = new ArrayList<org.testng.xml.XmlClass>();
            for (var suite : new Parser("src/test/resources/" + file).parseToList())
                for (var test : suite.getTests())
                    for (var entry : test.getXmlClasses())
                        if (type.equals(entry.getName())) matches.add(entry);
            Assert.assertEquals(matches.size(), 1);
            Assert.assertEquals(
                    matches.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList(),
                    List.of("asOfDatePlacesUnpaidInvoiceInOneBucketAndPreservesTotals"));
        }
        Assert.assertEquals(
                new FinancialMovementsTest.DealerDebtAgeBoundaryTest().ageEdges().length, 32);
        Assert.assertFalse(BranchIsolationListener.independent(type));
    }

    @Test
    public void partialPaymentReviewSelectsOnlyItsTwoCases() throws Exception {
        String type = "FinancialMovementsTest.DealerDebtPartialPaymentTest";
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/finance/dealer-debt-partial-payment-review-testng.xml",
                        "additional/internal/reviews/modules/finance/dealer-debt-full-payment-review-testng.xml",
                        "additional/internal/reviews/modules/finance/financial-movements-testng.xml")) {
            var matches = new ArrayList<org.testng.xml.XmlClass>();
            for (var suite : new Parser("src/test/resources/" + file).parseToList())
                for (var test : suite.getTests())
                    for (var entry : test.getXmlClasses())
                        if (type.equals(entry.getName())) matches.add(entry);
            Assert.assertEquals(matches.size(), 1);
            Assert.assertEquals(
                    matches.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList(),
                    file.equals(
                                    "additional/internal/reviews/modules/finance/financial-movements-testng.xml")
                            ? List.of(
                                    "allocatedPartialPaymentMatchesRemainingDebtAndReportTotals",
                                    "allocatedFullPaymentLeavesNoOutstandingDealerDebt")
                            : List.of(
                                    file.equals(
                                                    "additional/internal/reviews/modules/finance/dealer-debt-full-payment-review-testng.xml")
                                            ? "allocatedFullPaymentLeavesNoOutstandingDealerDebt"
                                            : "allocatedPartialPaymentMatchesRemainingDebtAndReportTotals"));
        }
        Assert.assertEquals(
                new FinancialMovementsTest.DealerDebtPartialPaymentTest().dealerKinds().length, 2);
        Assert.assertFalse(BranchIsolationListener.independent(type));
    }

    @Test
    public void multipleInvoiceReviewSelectsOnlyTwoCases() throws Exception {
        String type = "FinancialMovementsTest.DealerDebtMultipleInvoicePaymentTest";
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/finance/dealer-debt-multiple-invoice-review-testng.xml",
                        "additional/internal/reviews/modules/finance/financial-movements-testng.xml")) {
            var matches = new ArrayList<org.testng.xml.XmlClass>();
            for (var suite : new Parser("src/test/resources/" + file).parseToList())
                for (var test : suite.getTests())
                    for (var entry : test.getXmlClasses())
                        if (type.equals(entry.getName())) matches.add(entry);
            Assert.assertEquals(matches.size(), 1);
            Assert.assertEquals(
                    matches.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList(),
                    List.of("paymentSplitAcrossTwoInvoicesMatchesAllocationsAndRemainingDebt"));
        }
        Assert.assertEquals(
                new FinancialMovementsTest.DealerDebtMultipleInvoicePaymentTest()
                        .dealerKinds()
                        .length,
                2);
        Assert.assertFalse(BranchIsolationListener.independent(type));
    }

    @Test
    public void debtGroupFiltersSelectEightCasesAndStayExclusive() throws Exception {
        String type = "FinancialMovementsTest.DealerDebtGroupFilterTest";
        var expected =
                Set.of(
                        "matchingGroupKeepsOnlyOwnedDebtAndCorrectBucketTotals",
                        "conflictingGroupExcludesOwnedDealerDebt");
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/finance/dealer-debt-group-filter-review-testng.xml",
                        "additional/internal/reviews/modules/finance/financial-movements-testng.xml")) {
            var matches = new ArrayList<org.testng.xml.XmlClass>();
            for (var suite : new Parser("src/test/resources/" + file).parseToList())
                for (var test : suite.getTests())
                    for (var entry : test.getXmlClasses())
                        if (type.equals(entry.getName())) matches.add(entry);
            Assert.assertEquals(matches.size(), 1);
            var names =
                    matches.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList();
            Assert.assertEquals(names.size(), 2);
            Assert.assertEquals(Set.copyOf(names), expected);
        }
        Assert.assertEquals(
                new FinancialMovementsTest.DealerDebtGroupFilterTest().debtGroups().length, 4);
        Assert.assertFalse(BranchIsolationListener.independent(type));
    }

    @Test
    public void dealerStatementsDoNotExpandQuickSuites() throws Exception {
        var types =
                Set.of(
                        "FinancialMovementsTest.DealerStatementReportContentTest",
                        "FinancialMovementsTest.DealerStatementAgentFilterTest",
                        "FinancialMovementsTest.DealerStatementDateFilterTest",
                        "FinancialMovementsTest.DealerStatementGroupingFilterTest",
                        "FinancialMovementsTest.DealerDebtReportContentTest",
                        "FinancialMovementsTest.DealerDebtAgeBoundaryTest",
                        "FinancialMovementsTest.DealerDebtPartialPaymentTest",
                        "FinancialMovementsTest.DealerDebtMultipleInvoicePaymentTest",
                        "FinancialMovementsTest.DealerDebtGroupFilterTest");
        for (String file : List.of("smoke-testng.xml", "sanity-testng.xml", "e2e-testng.xml"))
            for (var suite : new Parser("src/test/resources/" + file).parseToList())
                for (var test : suite.getTests())
                    for (var entry : test.getXmlClasses())
                        Assert.assertFalse(types.contains(entry.getName()));
    }
}
