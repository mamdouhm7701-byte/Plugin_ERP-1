/* شرح الملف: مراجعة بيانات فواتير التجهيز: الكمية والقيمة والمدفوع وطريقة السداد، ثم التأكد من تنظيف سجلاتها. */
package Invoice;

import java.math.BigDecimal;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class SalesSeedInvoicesTest {
    @Test
    public void listDocumentsUseOnlyPrimaryStoreAndCleanUp() {
        var api = new SalesFixtureApiStub();
        try (SalesTestData data = new SalesTestData(api.driver())) {
            data.beginScenario();
            var factory = new SalesSeedInvoices(data);
            var first = factory.forList(1, "Sales", "2026-01-01", "1", "0");
            var second = factory.forList(2, "SalesOrder", "2026-01-01", "1", "0");
            Assert.assertNotEquals(first.id(), second.id());
            Assert.assertEquals(
                    api.records.keySet().stream().filter(k -> k.startsWith("Stores-")).count(), 1L);
            Assert.assertEquals(
                    ((List<?>) data.itemInPrimaryStore().values().get("stores")).size(), 1);
        }
        Assert.assertTrue(api.records.isEmpty());
    }

    @Test
    public void preparesIndependentCreditAndPaidDocumentsWithExactFixtureValues() {
        SalesFixtureApiStub api = new SalesFixtureApiStub();
        try (SalesTestData data = new SalesTestData(api.driver())) {
            var factory = new SalesSeedInvoices(data);
            var credit = factory.create(1, "Sales", "2026-01-01", "2.5", "0", data.agent());
            var paid = factory.create(2, "Sales", "2026-01-02", "1", "50", data.agent());
            Assert.assertNotEquals(credit.id(), paid.id());
            Assert.assertEquals(credit.values().get("paymentType"), "Credit");
            Assert.assertEquals(credit.values().get("payments"), List.of());
            Assert.assertEquals(
                    new BigDecimal(credit.values().get("net").toString())
                            .compareTo(new BigDecimal("250")),
                    0);
            Assert.assertEquals(paid.values().get("paymentType"), "Cash");
            Assert.assertEquals(paid.values().get("transactionDate"), "2026-01-02");
            var payment = (Map<?, ?>) ((List<?>) paid.values().get("payments")).getFirst();
            Assert.assertEquals(
                    new BigDecimal(payment.get("value").toString()).compareTo(new BigDecimal("50")),
                    0);
            var line = (Map<?, ?>) ((List<?>) credit.values().get("lines")).getFirst();
            Assert.assertEquals(line.get("itemId"), data.item(1).id());
            Assert.assertEquals(line.get("unitId"), data.unit(1).id());
            Assert.assertEquals(
                    new BigDecimal(line.get("quantity").toString())
                            .compareTo(new BigDecimal("2.5")),
                    0);
            Assert.assertEquals(paid.endpoint(), "ItemTransactions-Sales");
        }
        Assert.assertTrue(api.records.isEmpty(), "All owned invoice fixtures must be removed");
    }
}
