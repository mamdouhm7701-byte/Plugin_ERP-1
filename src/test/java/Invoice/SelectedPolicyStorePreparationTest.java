package Invoice;

import java.util.List;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Offline fixture comparison; does not start the inherited live scenario lifecycle. */
public final class SelectedPolicyStorePreparationTest {
    @Test
    public void policyPreparationNeedsOneStoreWhileOrdinarySalesKeepTheirControlStore() {
        verify(new SelectedBranchSalesPolicyTest(), 1);
        verify(new SalesFinalRoundingTest(), 1);
        verify(new SalesNetBasedDraftTest(), 1);
        verify(new SalesScenarioTest() {}, 2);
    }

    @Test
    public void indexedPrimaryItemsKeepCaseIdentitiesAndTheDefaultControlRecipe() {
        var api = new SalesFixtureApiStub();
        try (var data = new SalesTestData(api.driver())) {
            var scenario = new SalesNetBasedDraftTest();
            scenario.data = data;
            data.beginScenario();
            var first = scenario.ownItem(1);
            var second = scenario.ownItem(2);
            Assert.assertNotEquals(first.id(), second.id());
            Assert.assertTrue(scenario.allowedItems.containsAll(List.of(first.id(), second.id())));
            Assert.assertEquals(
                    api.records.keySet().stream().filter(id -> id.startsWith("Stores-")).count(),
                    1L);
            Assert.assertEquals(((List<?>) second.values().get("stores")).size(), 1);
            var customer = data.customer();
            data.beginScenario();
            Assert.assertNotEquals(scenario.ownItem(1).id(), first.id());
            Assert.assertNotEquals(data.customer().id(), customer.id());
            Assert.assertEquals(((List<?>) data.item(3).values().get("stores")).size(), 2);
        }
        Assert.assertTrue(api.records.isEmpty(), "Every owned fixture must be removed");
    }

    private void verify(SalesScenarioTest scenario, int expectedStores) {
        var api = new SalesFixtureApiStub();
        try (var data = new SalesTestData(api.driver())) {
            scenario.data = data;
            data.beginScenario();
            var item = scenario.preparedScenarioItem();
            var stores = (List<?>) item.values().get("stores");
            Assert.assertEquals(stores.size(), expectedStores);
            Assert.assertEquals(scenario.initialBalanceStores().size(), expectedStores);
            Assert.assertEquals(
                    api.records.keySet().stream().filter(id -> id.startsWith("Stores-")).count(),
                    (long) expectedStores);
            var primary = (Map<?, ?>) stores.getFirst();
            Assert.assertEquals(primary.get("openingBalance"), 1000);
            Assert.assertEquals(primary.get("currentBalance"), 1000);
            Assert.assertEquals(primary.get("costPrice"), 80);
            Assert.assertEquals(primary.get("storeId"), data.store(1).id());
        }
        Assert.assertTrue(api.records.isEmpty(), "Every owned fixture must be removed");
    }
}
