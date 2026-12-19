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

    @org.testng.annotations.Test
    @io.qameta.allure.Story("فرز الصافي مع الحفاظ على ارتباط الصفوف بالقيم")
    @io.qameta.allure.Description(
            "SL-GAP-31 | يتغير الترتيب عدديًا في الاتجاهين مع ثبات عدد الصفوف وارتباط كل قيمة"
                    + " بصفها.")
    public void sortNetKeepsDashboardRowsIntact() {

        openDashboard();
        invoice = null;
        otherCards.clear();
        for (int n = 1; n <= 3; n++) {
            data.beginScenario();
            new SalesSeedInvoices(data)
                    .forList(
                            n,
                            "Sales",
                            java.time.LocalDate.now().toString(),
                            String.valueOf(n),
                            "0");
        }
        new TransactionDashboardPage(driver).open(TransactionDashboardPage.Dashboard.SALES);
        var details = new Plugin_ERP.System_Modules.Login.Coverage.SalesDashboardDetails(driver);
        var before = details.rows();
        for (boolean ascending : new boolean[] {true, false}) {
            var actual = details.sorted(ascending);
            var remaining = new java.util.ArrayList<>(before);
            for (var row : actual)
                org.testng.Assert.assertTrue(
                        remaining.remove(row), "Unexpected dashboard row " + row);
            org.testng.Assert.assertTrue(
                    remaining.isEmpty(), "Missing dashboard rows " + remaining);
            var expected = before.stream().map(r -> r.net()).sorted().toList();
            org.testng.Assert.assertEquals(
                    actual.stream().map(r -> r.net()).toList(),
                    ascending ? expected : expected.reversed());
        }
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("إعادة تحميل الرسم البياني دون تكرار")
    @io.qameta.allure.Description(
            "SL-GAP-32 | يظهر رسم واحد بمحتوى مرئي في الموضع نفسه، ولا تختفي السلاسل أو تتكرر أو"
                    + " تتغير القيم عند ثبات البيانات.")
    public void refreshKeepsSingleSalesChartAndValues() {

        openDashboard();
        var details = new Plugin_ERP.System_Modules.Login.Coverage.SalesDashboardDetails(driver);
        var initial = details.chart();
        driver.navigate().refresh();
        page.slAwaitSession();
        org.testng.Assert.assertEquals(details.chart(), initial);
    }
}
