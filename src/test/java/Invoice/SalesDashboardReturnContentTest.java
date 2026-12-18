/* شرح الملف: يراجع أن مرتجع المبيعات يزيد بطاقة المرتجعات بصافيه المستقل دون زيادة بطاقة المبيعات. */
package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.TransactionDashboardPage;
import TestSupport.DecimalAmountAssertions;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

public final class SalesDashboardReturnContentTest extends SalesScenarioTest {
    private String expectedReturn, salesBefore;

    @Override
    protected SalesDocumentKind kind() {
        return SalesDocumentKind.RETURN;
    }

    private TransactionDashboardPage openDashboard() {
        if (expectedReturn == null) {
            var profile =
                    Plugin_ERP.BranchProfiles.BranchProfileScope.currentOrSelected().orElseThrow();
            org.testng.Assert.assertTrue(
                    profile.name().matches("business-[a-f0-9]{16}"),
                    "Dashboard aggregate checks require a fresh Business run branch");
            var before = new TransactionDashboardPage(driver);
            before.open(TransactionDashboardPage.Dashboard.SALES);
            salesBefore = before.amount("totalSales");
            var previousReturn = number(before.amount("totalReturn"));
            create("picker", "Credit", false);
            expectedReturn =
                    previousReturn.add(new java.math.BigDecimal(salesNet("300"))).toPlainString();
        }
        var dashboard = new TransactionDashboardPage(driver);
        dashboard.open(TransactionDashboardPage.Dashboard.SALES);
        dashboard.awaitAmount("totalReturn", expectedReturn);
        return dashboard;
    }

    @Test
    @Story("مرتجع المبيعات يزيد بطاقة المرتجعات بصافيه المحسوب مستقلًا")
    public void savedReturnContributesItsIndependentNetToReturnCard() {
        DecimalAmountAssertions.amount(openDashboard().amount("totalReturn"), expectedReturn);
    }

    @Test
    @Story("مرتجع المبيعات لا يزيد بطاقة إجمالي المبيعات")
    public void savedReturnDoesNotInflateSalesCard() {
        var dashboard = openDashboard();
        dashboard.awaitAmount("totalSales", salesBefore);
        DecimalAmountAssertions.amount(dashboard.amount("totalSales"), salesBefore);
    }
}
