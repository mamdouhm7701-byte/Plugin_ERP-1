/* شرح الملف: يقارن عدد سجلات تجهيز ثلاث حالات بيع قبل إعادة استخدام الفئة وبعدها، ويثبت بقاء الأصناف والعملاء وحساباتهم مستقلين واكتمال تنظيفهم. لا يفتح البرنامج الحقيقي. */
package Invoice;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class FixtureReferenceReuseTest {
    private record Counts(
            int created, int deleted, long categories, long items, long customers, long accounts) {}

    private Counts prepareThreeCases(boolean reuse) {
        String previous = System.getProperty("fixture.references.reuse");
        System.setProperty("fixture.references.reuse", Boolean.toString(reuse));
        var api = new SalesFixtureApiStub();
        try (var data = new SalesTestData(api.driver())) {
            Set<Object> items = new HashSet<>(),
                    customers = new HashSet<>(),
                    ledgers = new HashSet<>();
            for (int i = 0; i < 3; i++) {
                data.beginScenario();
                items.add(data.item(1).id());
                var customer = data.customer();
                customers.add(customer.id());
                ledgers.add(customer.values().get("accountId"));
            }
            Assert.assertEquals(items.size(), 3);
            Assert.assertEquals(customers.size(), 3);
            Assert.assertEquals(ledgers.size(), 3);
            var ids = List.copyOf(api.records.keySet());
            int creates = api.createAttempts;
            data.close();
            Assert.assertTrue(api.records.isEmpty());
            return new Counts(
                    creates,
                    api.deletes.size(),
                    count(ids, "ItemCategories-"),
                    count(ids, "Items-"),
                    count(ids, "Customers-"),
                    count(ids, "Accounts-"));
        } finally {
            if (previous == null) System.clearProperty("fixture.references.reuse");
            else System.setProperty("fixture.references.reuse", previous);
        }
    }

    private long count(List<String> ids, String prefix) {
        return ids.stream().filter(id -> id.startsWith(prefix)).count();
    }

    @Test
    public void singleStoreFixtureKeepsOpeningBalanceAndOnlyCleansItsOwnStore() {
        var api = new SalesFixtureApiStub();
        try (var data = new SalesTestData(api.driver())) {
            data.beginScenario();
            var item = data.itemInPrimaryStore();
            Assert.assertEquals(count(List.copyOf(api.records.keySet()), "Stores-"), 1);
            Assert.assertEquals(data.balance(item, 1).toString(), "1000");
            data.close();
            Assert.assertTrue(api.records.isEmpty());
        }
    }

    @Test
    public void threeCasesAvoidTwoCreatesAndTwoDeletesWithoutSharingBalances() {
        var baseline = prepareThreeCases(false);
        var optimized = prepareThreeCases(true);
        Assert.assertEquals(baseline.categories(), 4);
        Assert.assertEquals(optimized.categories(), 2);
        Assert.assertEquals(baseline.created() - optimized.created(), 2);
        Assert.assertEquals(baseline.deleted() - optimized.deleted(), 2);
        Assert.assertEquals(baseline.items(), optimized.items());
        Assert.assertEquals(baseline.customers(), optimized.customers());
        Assert.assertEquals(baseline.accounts(), optimized.accounts());
    }
}
