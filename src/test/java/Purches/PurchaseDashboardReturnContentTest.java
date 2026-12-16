/* شرح الملف: يراجع أن مرتجع المشتريات يزيد بطاقة المرتجعات بصافيه المستقل دون زيادة بطاقة المشتريات. */
package Purches;

import Plugin_ERP.System_Modules.Login.Coverage.TransactionDashboardPage;
import TestSupport.DecimalAmountAssertions;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

public final class PurchaseDashboardReturnContentTest extends PurchaseScenarioTest {
    private String expectedReturn, purchaseBefore;

    @Override
    protected PurchaseDocumentKind kind() {
        return PurchaseDocumentKind.RETURN;
    }

    private TransactionDashboardPage openDashboard() {
        if (expectedReturn == null) {
            var profile =
                    Plugin_ERP.BranchProfiles.BranchProfileScope.currentOrSelected().orElseThrow();
            org.testng.Assert.assertTrue(
                    profile.name().matches("business-[a-f0-9]{16}"),
                    "Dashboard aggregate checks require a fresh Business run branch");
            var before = new TransactionDashboardPage(driver);
            before.open(TransactionDashboardPage.Dashboard.PURCHASES);
            purchaseBefore = before.amount("totalPurchase");
            var previousReturn = number(before.amount("totalReturn"));
            create("picker", "Credit", false);
            expectedReturn = previousReturn.add(new java.math.BigDecimal("300")).toPlainString();
        }
        var dashboard = new TransactionDashboardPage(driver);
        dashboard.open(TransactionDashboardPage.Dashboard.PURCHASES);
        dashboard.awaitAmount("totalReturn", expectedReturn);
        return dashboard;
    }

    @Test
    @Story("مرتجع المشتريات يزيد بطاقة المرتجعات بصافيه المحسوب مستقلًا")
    public void savedReturnContributesItsIndependentNetToReturnCard() {
        DecimalAmountAssertions.amount(openDashboard().amount("totalReturn"), expectedReturn);
    }

    @Test
    @Story("مرتجع المشتريات لا يزيد بطاقة إجمالي المشتريات")
    public void savedReturnDoesNotInflatePurchaseCard() {
        var dashboard = openDashboard();
        dashboard.awaitAmount("totalPurchase", purchaseBefore);
        DecimalAmountAssertions.amount(dashboard.amount("totalPurchase"), purchaseBefore);
    }
}
