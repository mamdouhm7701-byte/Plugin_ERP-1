/* شرح الملف: يراجع بطاقات إحصائيات المستخدمين بعد فاتورة مملوكة، والمتوسط المحسوب مستقلًا، وظهور بطاقة تحصيل المناديب. */
package CoverageTest;

import Invoice.SalesScenarioTest;
import Plugin_ERP.System_Modules.Login.Coverage.UsersAndAgentsDashboardPage;
import Plugin_ERP.Util.AppDatePicker;
import TestSupport.DecimalAmountAssertions;
import io.qameta.allure.Story;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class UsersAndAgentsDashboardContentTest extends SalesScenarioTest {
    private String quantityBefore, valueBefore, expectedQuantity, expectedValue, expectedAverage;
    private boolean prepared;

    private UsersAndAgentsDashboardPage openDashboard() {
        if (!prepared) {
            var profile =
                    Plugin_ERP.BranchProfiles.BranchProfileScope.currentOrSelected().orElseThrow();
            Assert.assertTrue(
                    profile.name().matches("business-[a-f0-9]{16}"),
                    "Users dashboard aggregate checks require a fresh Business run branch");
            var before = new UsersAndAgentsDashboardPage(driver);
            before.open();
            quantityBefore = before.card("totalInvoices");
            valueBefore = before.card("invoicesTotal");
            create("picker", "Credit", false);
            expectedQuantity = number(quantityBefore).add(BigDecimal.ONE).toPlainString();
            expectedValue =
                    number(valueBefore).add(new BigDecimal(salesNet("300"))).toPlainString();
            expectedAverage =
                    number(expectedValue)
                            .divide(number(expectedQuantity), 2, RoundingMode.HALF_UP)
                            .toPlainString();
            prepared = true;
        }
        var dashboard = new UsersAndAgentsDashboardPage(driver);
        dashboard.open();
        dashboard.awaitCard("totalInvoices", expectedQuantity);
        dashboard.awaitCard("invoicesTotal", expectedValue);
        return dashboard;
    }

    @Test
    @Story("إحصائيات المستخدمين تزيد عدد الفواتير وقيمتها بصافي الفاتورة المحسوب مستقلًا")
    public void savedInvoiceIncreasesUserInvoiceQuantityAndValue() {
        var dashboard = openDashboard();
        DecimalAmountAssertions.amount(dashboard.card("totalInvoices"), expectedQuantity);
        DecimalAmountAssertions.amount(dashboard.card("invoicesTotal"), expectedValue);
    }

    @Test
    @Story("متوسط المبيعات يطابق قيمة الفواتير مقسومة على عددها بعد فاتورة التجربة")
    public void savedInvoiceAverageMatchesIndependentQuantityAndValue() {
        var dashboard = openDashboard();
        dashboard.awaitCard("averageSales", expectedAverage);
        DecimalAmountAssertions.amount(dashboard.card("averageSales"), expectedAverage);
    }

    @Test
    @Story("تحويل نوع البحث إلى المناديب يظهر بطاقة تحصيل المناديب دون إخفاء قيمة الفواتير")
    public void agentsTypeShowsReceiptsCardAndKeepsInvoiceValue() {
        var dashboard = openDashboard();
        dashboard.selectType("Agents");
        Assert.assertTrue(dashboard.cardVisible("agentsIncomes"));
        dashboard.awaitCard("invoicesTotal", expectedValue);
        DecimalAmountAssertions.amount(dashboard.card("invoicesTotal"), expectedValue);
    }

    @Test
    @Story("فترة تنتهي أمس تستبعد فاتورة اليوم ثم تعود السنة الحالية لإظهار أثرها")
    public void yesterdayRangeExcludesTodaysInvoiceThenCurrentYearRestoresIt() {
        var dashboard = openDashboard();
        dashboard.selectRange("fromDateToDate");
        LocalDate yesterday = LocalDate.now().minusDays(1);
        new AppDatePicker(driver).selectRange(yesterday.toString(), yesterday.toString());
        dashboard.awaitCard("totalInvoices", quantityBefore);
        DecimalAmountAssertions.amount(dashboard.card("invoicesTotal"), valueBefore);
        dashboard.selectRange("thisYear");
        dashboard.awaitCard("totalInvoices", expectedQuantity);
        DecimalAmountAssertions.amount(dashboard.card("invoicesTotal"), expectedValue);
    }
}
