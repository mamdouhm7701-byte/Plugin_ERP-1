/* شرح الملف: يثبت اختيار مراجعات التقارير الخمس فقط في المبيعات وملفها المستقل، مع ثبات الحزم السريعة والعزل. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.XmlClass;
import org.testng.xml.internal.Parser;

public final class SalesRelatedReportSuiteSelectionTest {
    private static final String TYPE = "Invoice.SalesRelatedReportContentTest";

    @Test
    public void selectsFiveIndependentReportMethodsOnce() throws Exception {
        var base =
                List.of(
                        "customerItemStatementMatchesInvoiceLineAndFinancialTotals",
                        "itemSalesReportMatchesInvoiceIdentityQuantityTaxAndNet",
                        "creditPaymentDetailMatchesInvoiceAndUnpaidBalance",
                        "creditPaymentTotalMatchesCreditGroupWithoutCashCollections",
                        "invoiceDebtReportMatchesCustomerAgentDatesAndUnpaidAmounts");
        var next =
                List.of(
                        "agentReportKeepsBothAgentsIndependentCreditSalesAndZeroReturns",
                        "agentCollectionSummaryMatchesQuantityBaseSalesAndZeroCollection",
                        "customerStagnationMatchesLatestInvoiceIdentityDateAndBaseValue",
                        "authorityStatusReportReadsUnsentInvoiceValueWithoutSubmittingIt");
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/sales/sales-related-report-review-testng.xml",
                        "additional/internal/reviews/modules/sales/sales-testng.xml",
                        "additional/internal/reviews/modules/sales/agent-stagnation-report-review-testng.xml")) {
            var matches = entries(file).stream().filter(c -> c.getName().equals(TYPE)).toList();
            Assert.assertEquals(matches.size(), 1);
            Assert.assertEquals(
                    matches.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList(),
                    file.equals("additional/internal/reviews/modules/sales/sales-testng.xml")
                            ? java.util.stream.Stream.concat(base.stream(), next.stream()).toList()
                            : file.equals(
                                            "additional/internal/reviews/modules/sales/agent-stagnation-report-review-testng.xml")
                                    ? next
                                    : base);
        }
    }

    @Test
    public void staysExclusiveAndKeepsQuickSuiteSelectionsUnchanged() throws Exception {
        Assert.assertFalse(BranchIsolationListener.independent(TYPE));
        for (String file : List.of("smoke-testng.xml", "sanity-testng.xml", "e2e-testng.xml"))
            Assert.assertFalse(entries(file).stream().anyMatch(c -> c.getName().equals(TYPE)));
    }

    private List<XmlClass> entries(String file) throws Exception {
        var out = new ArrayList<XmlClass>();
        for (var suite : new Parser("src/test/resources/" + file).parseToList())
            for (var test : suite.getTests()) out.addAll(test.getXmlClasses());
        return out;
    }
}
