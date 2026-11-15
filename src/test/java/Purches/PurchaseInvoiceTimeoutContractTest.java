package Purches;

import org.testng.Assert;
import org.testng.annotations.Test;

public final class PurchaseInvoiceTimeoutContractTest {
    @Test
    public void committedInvoiceIsAdoptedAndPersistedWithOneCreate() {
        var api = new PurchaseFixtureApiStub();
        try (var data = new PurchaseTestData(api.driver())) {
            data.beginScenario();
            api.timeoutInvoiceAfterCommit = true;
            var invoice = data.seedPurchase(1, "Purchases", "2026-01-01", "1", "0");
            Assert.assertEquals(api.invoiceCreates, 1);
            Assert.assertNotNull(data.read(invoice));
            var again = data.seedPurchase(1, "Purchases", "2026-01-01", "1", "0");
            Assert.assertEquals(again.id(), invoice.id());
            Assert.assertEquals(api.invoiceCreates, 1);
            data.close();
            Assert.assertTrue(api.records.isEmpty());
        }
    }
}
