package Invoice;

import org.testng.Assert;
import org.testng.annotations.Test;

public final class SalesInvoiceTimeoutContractTest {
    @Test
    public void committedInvoiceIsAdoptedAndPersistedWithOneCreate() {
        var api = new SalesFixtureApiStub();
        try (var data = new SalesTestData(api.driver())) {
            data.beginScenario();
            api.timeoutInvoiceAfterCommit = true;
            var invoice = data.seedInvoice(1, "Sales", "2026-01-01", "1", "0");
            Assert.assertEquals(api.invoiceCreates, 1);
            Assert.assertNotNull(data.read(invoice));
            var again = data.seedInvoice(1, "Sales", "2026-01-01", "1", "0");
            Assert.assertEquals(again.id(), invoice.id());
            Assert.assertEquals(api.invoiceCreates, 1);
            data.close();
            Assert.assertTrue(api.records.isEmpty());
        }
    }
}
