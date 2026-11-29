package Purches;

import Plugin_ERP.System_Modules.Login.Coverage.TransactionDashboardPage;

import TestSupport.DecimalAmountAssertions;

import io.qameta.allure.Story;

import org.testng.annotations.Test;

public final class PurchaseDashboardContentTest extends PurchaseScenarioTest {
    private PurchaseTestData.Record invoice;
    private String expectedNet;
    private final java.util.Map<String, String> otherCards = new java.util.LinkedHashMap<>();

    @Override
    protected PurchaseDocumentKind kind() {
        return PurchaseDocumentKind.INVOICE;
    }

    private TransactionDashboardPage openDashboard() {
        if (invoice == null) {
            var profile =
                    Plugin_ERP.BranchProfiles.BranchProfileScope.currentOrSelected().orElseThrow();
            org.testng.Assert.assertTrue(
                    profile.name().matches("business-[a-f0-9]{16}"),
                    "Dashboard aggregate checks require a fresh Business run branch");
            var before = new TransactionDashboardPage(driver);
            before.open(TransactionDashboardPage.Dashboard.PURCHASES);
            var previousNet = number(before.amount("totalPurchase"));
            for (String card : new String[] {"totalReturn", "totalPurchaseOrder"})
                otherCards.put(card, before.amount(card));
            invoice = create("picker", "Credit", false);
            expectedNet = previousNet.add(new java.math.BigDecimal("300")).toPlainString();
        }
        var dashboard = new TransactionDashboardPage(driver);
        dashboard.open(TransactionDashboardPage.Dashboard.PURCHASES);
        dashboard.awaitAmount("totalPurchase", expectedNet);
        return dashboard;
    }

    @Test
    @Story("إحصائيات المشتريات تعرض صافي فاتورة محفوظة من الواجهة من ثلاث وحدات بسعر مائة")
    public void savedInvoiceContributesItsIndependentNetToPurchaseDashboard() {
        var dashboard = openDashboard();
        DecimalAmountAssertions.amount(dashboard.amount("totalPurchase"), expectedNet);
    }

    @Test
    @Story("فاتورة المشتريات لا تحتسب كمرتجع أو أمر شراء في الإحصائيات")
    public void savedInvoiceDoesNotInflateOtherPurchaseDocumentCards() {
        var dashboard = openDashboard();
        for (var card : otherCards.entrySet()) {
            dashboard.awaitAmount(card.getKey(), card.getValue());
            DecimalAmountAssertions.amount(dashboard.amount(card.getKey()), card.getValue());
        }
    }
}
