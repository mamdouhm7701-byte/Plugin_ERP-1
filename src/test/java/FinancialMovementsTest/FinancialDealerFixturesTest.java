/* شرح الملف: يراجع أن تجهيز المتعامل المعتاد لم يتغير، وأن ربط مندوب للتقارير اختياري ومحفوظ ولا يعيد استخدام متعامل مربوط بمندوب مختلف. */
package FinancialMovementsTest;

import org.testng.Assert;
import org.testng.annotations.Test;

public final class FinancialDealerFixturesTest {
    @Test
    public void defaultDealerPayloadKeepsExistingFlagsAndDoesNotInventAnAgent() {
        var api = new FinancialFixtureApiStub();
        try (var data = new FinancialTestData(api.driver())) {
            data.beginScenario();
            var customer = data.customer(1);
            var supplier = data.supplier(1);
            Assert.assertFalse(customer.values().containsKey("agentId"));
            Assert.assertFalse(supplier.values().containsKey("agentId"));
            for (String flag : java.util.List.of("isActive", "isTaxable", "isSameBranch")) {
                Assert.assertEquals(customer.values().get(flag), true);
                Assert.assertEquals(supplier.values().get(flag), true);
            }
            Assert.assertEquals(customer.values().get("dealerType"), "Customer");
            Assert.assertEquals(supplier.values().get("dealerType"), "Supplier");
            Assert.assertEquals(
                    customer.values().get("accountId"), data.account("customer-1").id());
            Assert.assertEquals(
                    supplier.values().get("accountId"), data.account("supplier-1").id());
        }
    }

    @Test
    public void explicitlyLinkedDealersKeepTheirOwnAgentAndCleanupOrder() {
        for (boolean supplier : new boolean[] {false, true}) {
            var api = new FinancialFixtureApiStub();
            try (var data = new FinancialTestData(api.driver())) {
                data.beginScenario();
                var agent = data.agent(supplier);
                var dealer = new FinancialDealerFixtures(data).create(supplier, 1, agent);
                Assert.assertEquals(data.read(dealer).get("agentId"), agent.id());
                Assert.assertEquals(
                        (supplier ? data.supplier(1) : data.customer(1)).id(), dealer.id());
                data.close();
                Assert.assertTrue(
                        api.deletes.indexOf(dealer.id()) < api.deletes.indexOf(agent.id()));
            }
        }
    }

    @Test
    public void groupedDealerKeepsOwnedAreaAndMainDealerUntilItIsDeleted() {
        for (boolean supplier : new boolean[] {false, true}) {
            var api = new FinancialFixtureApiStub();
            try (var data = new FinancialTestData(api.driver())) {
                data.beginScenario();
                var area = data.fixture("report-area", "Areas", FinancialTestData.fields());
                var main =
                        data.fixture(
                                "report-main",
                                "MainDealers",
                                FinancialTestData.fields(
                                        "type", supplier ? "Suppliers" : "Customers"));
                var dealer =
                        new FinancialDealerFixtures(data)
                                .createWithLinks(
                                        supplier,
                                        1,
                                        new FinancialDealerFixtures.Links(null, area, main));
                Assert.assertEquals(data.read(dealer).get("areaId"), area.id());
                Assert.assertEquals(data.read(dealer).get("mainDealerId"), main.id());
                data.close();
                Assert.assertTrue(
                        api.deletes.indexOf(dealer.id()) < api.deletes.indexOf(area.id()));
                Assert.assertTrue(
                        api.deletes.indexOf(dealer.id()) < api.deletes.indexOf(main.id()));
            }
        }
    }

    @Test
    public void wrongMainDealerTypeIsRejectedBeforeCreatingTheCustomer() {
        var api = new FinancialFixtureApiStub();
        try (var data = new FinancialTestData(api.driver())) {
            data.beginScenario();
            var main =
                    data.fixture(
                            "wrong-main",
                            "MainDealers",
                            FinancialTestData.fields("type", "Suppliers"));
            int before = api.records.size();
            Assert.expectThrows(
                    AssertionError.class,
                    () ->
                            new FinancialDealerFixtures(data)
                                    .createWithLinks(
                                            false,
                                            1,
                                            new FinancialDealerFixtures.Links(null, null, main)));
            Assert.assertEquals(api.records.size(), before);
        }
    }

    @Test
    public void incompatibleAgentAndCachedUnlinkedDealerAreRejected() {
        var api = new FinancialFixtureApiStub();
        try (var data = new FinancialTestData(api.driver())) {
            data.beginScenario();
            var purchaseAgent = data.agent(true);
            int before = api.records.size();
            Assert.expectThrows(
                    AssertionError.class,
                    () -> new FinancialDealerFixtures(data).create(false, 1, purchaseAgent));
            Assert.assertEquals(api.records.size(), before);
            data.customer(1);
            var salesAgent = data.agent(false);
            before = api.records.size();
            Assert.expectThrows(
                    AssertionError.class,
                    () -> new FinancialDealerFixtures(data).create(false, 1, salesAgent));
            Assert.assertEquals(api.records.size(), before);
        }
    }
}
