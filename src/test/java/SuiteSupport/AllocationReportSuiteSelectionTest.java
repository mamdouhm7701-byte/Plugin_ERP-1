/* شرح الملف: يراجع أن تقرير التخصيص يختار حالة المحتوى فقط للعميل والمورد في الملف المستقل والحركات المالية، ويبقى خارج التشغيل السريع والتوازي غير المثبت. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.internal.Parser;

public final class AllocationReportSuiteSelectionTest {
    @Test
    public void allocationReportsDoNotExpandQuickSuites() throws Exception {
        for (String file : List.of("smoke-testng.xml", "sanity-testng.xml", "e2e-testng.xml")) {
            for (var suite : new Parser("src/test/resources/" + file).parseToList())
                for (var test : suite.getTests())
                    Assert.assertFalse(
                            test.getXmlClasses().stream()
                                    .anyMatch(
                                            c ->
                                                    c.getName()
                                                            .equals(
                                                                    "FinancialMovementsTest.AllocationReportContentTest")),
                            "Allocation report review must not expand quick suite: " + file);
        }
    }

    @Test
    public void exactContentSelectionAndTwoDealerKinds() throws Exception {
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/finance/allocation-report-content-review-testng.xml",
                        "additional/internal/reviews/modules/finance/financial-movements-testng.xml",
                        "additional/internal/reviews/modules/finance/allocated-invoice-report-review-testng.xml")) {
            var entries = new ArrayList<org.testng.xml.XmlClass>();
            for (var suite : new Parser("src/test/resources/" + file).parseToList())
                for (var test : suite.getTests()) entries.addAll(test.getXmlClasses());
            var selected =
                    entries.stream()
                            .filter(
                                    c ->
                                            c.getName()
                                                    .equals(
                                                            "FinancialMovementsTest.AllocationReportContentTest"))
                            .toList();
            Assert.assertEquals(selected.size(), 1);
            Assert.assertEquals(
                    selected.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList(),
                    file.equals(
                                    "additional/internal/reviews/modules/finance/financial-movements-testng.xml")
                            ? List.of(
                                    "allocatedReportMatchesExactPaymentInvoiceAmountAndExcludesOtherDealer",
                                    "allocatedInvoiceReportMatchesIndependentNetAllocatedAndRemaining")
                            : List.of(
                                    file.equals(
                                                    "additional/internal/reviews/modules/finance/allocated-invoice-report-review-testng.xml")
                                            ? "allocatedInvoiceReportMatchesIndependentNetAllocatedAndRemaining"
                                            : "allocatedReportMatchesExactPaymentInvoiceAmountAndExcludesOtherDealer"));
        }
        Assert.assertEquals(
                new FinancialMovementsTest.AllocationReportContentTest().dealers().length, 2);
        Assert.assertFalse(
                BranchIsolationListener.independent(
                        "FinancialMovementsTest.AllocationReportContentTest"));
    }
}
