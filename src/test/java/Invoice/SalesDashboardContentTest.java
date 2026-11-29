package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.TransactionDashboardPage;

import TestSupport.DecimalAmountAssertions;

import io.qameta.allure.Story;

import org.testng.annotations.Test;

public final class SalesDashboardContentTest extends SalesScenarioTest {
    private SalesTestData.Record invoice;
    private String expectedNet;
    private final java.util.Map<String, String> otherCards = new java.util.LinkedHashMap<>();

    private TransactionDashboardPage openDashboard() {
        if (invoice == null) {
            var profile =
                    Plugin_ERP.BranchProfiles.BranchProfileScope.currentOrSelected().orElseThrow();
            org.testng.Assert.assertTrue(
                    profile.name().matches("business-[a-f0-9]{16}"),
                    "Dashboard aggregate checks require a fresh Business run branch");
            var before = new TransactionDashboardPage(driver);
            before.open(TransactionDashboardPage.Dashboard.SALES);
            var previousNet = number(before.amount("totalSales"));
            for (String card : new String[] {"totalReturn", "totalSalesOrder", "totalQutaions"})
                otherCards.put(card, before.amount(card));
            invoice = create("picker", "Credit", false);
            expectedNet =
                    previousNet.add(new java.math.BigDecimal(salesNet("300"))).toPlainString();
        }
        var dashboard = new TransactionDashboardPage(driver);
        dashboard.open(TransactionDashboardPage.Dashboard.SALES);
        dashboard.awaitAmount("totalSales", expectedNet);
        return dashboard;
    }

    @Test
    @Story("إحصائيات المبيعات تعرض صافي فاتورة محفوظة من الواجهة بالمبلغ المحسوب مستقلًا")
    public void savedInvoiceContributesItsIndependentNetToSalesDashboard() {
        var dashboard = openDashboard();
        DecimalAmountAssertions.amount(dashboard.amount("totalSales"), expectedNet);
    }

    @Test
    @Story("الفاتورة لا تحتسب كمرتجع أو أمر بيع أو عرض سعر في إحصائيات المبيعات")
    public void savedInvoiceDoesNotInflateOtherSalesDocumentCards() {
        var dashboard = openDashboard();
        for (var card : otherCards.entrySet()) {
            dashboard.awaitAmount(card.getKey(), card.getValue());
            DecimalAmountAssertions.amount(dashboard.amount(card.getKey()), card.getValue());
        }
    }
}
