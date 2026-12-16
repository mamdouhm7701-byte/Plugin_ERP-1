package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.HomeDashboardPage;
import io.qameta.allure.Story;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.Test;

/** One native owned credit invoice provides a positive net-sales control and three exclusions. */
public final class HomeDashboardContentTest extends SalesScenarioTest {
    private SalesTestData.Record invoice;
    private Map<String, Object> stored;
    private String expectedNet;
    private Map<String, Object> baseline;
    private boolean diagnosticCollected;
    private final Map<String, String> unchanged = new LinkedHashMap<>();

    private HomeDashboardPage openHome() {
        var home = new HomeDashboardPage(driver);
        if (invoice == null) {
            var profile =
                    Plugin_ERP.BranchProfiles.BranchProfileScope.currentOrSelected().orElseThrow();
            Assert.assertTrue(
                    profile.name().matches("business-[a-f0-9]{16}"),
                    "Fresh owned Business run branch required");
            home.open();
            baseline = home.snapshot();
            var before = new BigDecimal(home.amount("sales"));
            for (String key : new String[] {"purchase", "collections", "payments"})
                unchanged.put(key, home.amount(key));
            invoice = create("picker", "Credit", false);
            stored = data.read(invoice);
            expectedNet = before.add(new BigDecimal(salesNet("300"))).toPlainString();
        }
        home.open();
        return home;
    }

    private void verifySalesCard(HomeDashboardPage home) {
        try {
            home.await("sales", expectedNet);
        } catch (org.openqa.selenium.TimeoutException failure) {
            // Observe a native reload once, but keep the original financial failure unchanged.
            if (!diagnosticCollected) {
                diagnosticCollected = true;
                try {
                    io.qameta.allure.Allure.addAttachment(
                            "Home baseline period and requests",
                            "application/json",
                            new org.json.JSONObject(baseline).toString(2),
                            ".json");
                    var before = new LinkedHashMap<>(home.snapshot());
                    before.put("expectedNet", expectedNet);
                    before.put("visibleNet", home.amount("sales"));
                    before.put("invoiceDate", stored.get("transactionDate"));
                    before.put("sourceNet", stored.get("net"));
                    before.put("sourcePosted", stored.get("isPosted"));
                    io.qameta.allure.Allure.addAttachment(
                            "Home before diagnostic reload",
                            "application/json",
                            new org.json.JSONObject(before).toString(2),
                            ".json");
                    home.reload();
                    var after = new LinkedHashMap<>(home.snapshot());
                    after.put("visibleNet", home.amount("sales"));
                    io.qameta.allure.Allure.addAttachment(
                            "Home after diagnostic reload",
                            "application/json",
                            new org.json.JSONObject(after).toString(2),
                            ".json");
                } catch (RuntimeException | AssertionError diagnostic) {
                    failure.addSuppressed(diagnostic);
                }
            }
            throw failure;
        }
    }

    @Test
    @Story("الصفحة الرئيسية تزيد صافي المبيعات بقيمة فاتورة آجلة محفوظة ومحسوبة مستقلًا")
    public void nativeCreditInvoiceContributesIndependentNetToHomeSalesCard() {
        var home = openHome();
        verifySalesCard(home);
        Assert.assertEquals(
                new BigDecimal(home.amount("sales")).compareTo(new BigDecimal(expectedNet)), 0);
        Assert.assertEquals(data.read(invoice), stored, "Home must not modify source invoice");
    }

    @Test
    @Story("الفاتورة الآجلة لا تزيد مشتريات أو مقبوضات أو مدفوعات الصفحة الرئيسية")
    public void creditInvoiceDoesNotInflateUnrelatedHomeFinancialCards() {
        var home = openHome();
        for (var card : unchanged.entrySet()) {
            home.await(card.getKey(), card.getValue());
            Assert.assertEquals(
                    new BigDecimal(home.amount(card.getKey()))
                            .compareTo(new BigDecimal(card.getValue())),
                    0);
        }
        Assert.assertEquals(data.read(invoice), stored, "Home must not modify source invoice");
    }
}
