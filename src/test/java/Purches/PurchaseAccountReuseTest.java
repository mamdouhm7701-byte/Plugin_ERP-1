/* شرح الملف: يتأكد أن مشاركة الحساب الرئيسي تقلل التجهيز، مع بقاء العميل وحسابه الفرعي مستقلين وتنظيف الحساب الرئيسي بعد أبنائه فقط. */
package Purches;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Map;

public final class PurchaseAccountReuseTest {
    @Test
    public void generalCaseSwitchOverridesPurchaseSharingAndDefaultsStayCase() {
        String general = System.getProperty("fixture.dataset.scope");
        String purchase = System.getProperty("fixture.purchase.browse.scope");
        try {
            System.clearProperty("fixture.dataset.scope");
            System.clearProperty("fixture.purchase.browse.scope");
            Assert.assertFalse(PurchaseTestData.usesClassBrowsePair());
            System.setProperty("fixture.dataset.scope", "class");
            Assert.assertTrue(PurchaseTestData.usesClassBrowsePair());
            System.setProperty("fixture.purchase.browse.scope", "class");
            System.setProperty("fixture.dataset.scope", "case");
            Assert.assertFalse(PurchaseTestData.usesClassBrowsePair());
        } finally {
            if (general == null) System.clearProperty("fixture.dataset.scope");
            else System.setProperty("fixture.dataset.scope", general);
            if (purchase == null) System.clearProperty("fixture.purchase.browse.scope");
            else System.setProperty("fixture.purchase.browse.scope", purchase);
        }
    }

    @Test
    public void browsePairSharesOnlyItsOwnedDraftInvoices() {
        String key = "fixture.purchase.browse.scope";
        String previous = System.getProperty(key);
        var api = new PurchaseFixtureApiStub();
        try (var data = new PurchaseTestData(api.driver())) {
            System.setProperty(key, "class");
            data.beginScenario();
            var ids = new java.util.HashSet<Object>();
            for (int i = 0; i < 6; i++) {
                data.withBrowsePairFixtures(
                        () -> {
                            var a = data.seedPurchase(1, "Purchases", "2026-01-01", "1", "0");
                            var b = data.seedPurchase(2, "Purchases", "2026-01-01", "1", "0");
                            data.verifyBrowsePair(a, b);
                            ids.add(a.id());
                            ids.add(b.id());
                        });
                Assert.assertTrue(data.fixtureKey("seed-1").startsWith("case-"));
                data.beginScenario();
            }
            Assert.assertEquals(ids.size(), 2);
            data.withBrowsePairFixtures(
                    () -> {
                        var a = data.seedPurchase(1, "Purchases", "2026-01-01", "1", "0");
                        var b = data.seedPurchase(2, "Purchases", "2026-01-01", "1", "0");
                        api.records.get(a.id()).put("isPosted", true);
                        try {
                            Assert.expectThrows(
                                    AssertionError.class, () -> data.verifyBrowsePair(a, b));
                        } finally {
                            api.records.get(a.id()).put("isPosted", false);
                        }
                    });
            System.setProperty(key, "case");
            data.withBrowsePairFixtures(
                    () -> Assert.assertTrue(data.fixtureKey("seed-1").startsWith("case-")));
            data.close();
            for (Object id : ids)
                Assert.assertEquals(java.util.Collections.frequency(api.deletes, id), 1);
            Assert.assertTrue(api.records.isEmpty());
        } finally {
            if (previous == null) System.clearProperty(key);
            else System.setProperty(key, previous);
        }
    }

    @Test
    public void customerLedgersStayIndependentAndTheSharedParentIsDeletedLast() {
        String previous = System.getProperty("fixture.accounts.sharedParents");
        System.setProperty("fixture.accounts.sharedParents", "true");
        var api = new PurchaseFixtureApiStub();
        try (var data = new PurchaseTestData(api.driver())) {
            data.beginScenario();
            var first = data.customer();
            var firstAccount = data.account("customer");
            data.beginScenario();
            // Tax review also constructs definitions directly; it must keep the same allocator.
            var secondAccount = new PurchaseFixtureDefinitions(data).account("customer");
            var second = data.customer();
            Assert.assertNotEquals(first.id(), second.id());
            Assert.assertNotEquals(firstAccount.id(), secondAccount.id());
            Assert.assertNotEquals(
                    firstAccount.values().get("code"), secondAccount.values().get("code"));
            Assert.assertEquals(
                    firstAccount.values().get("parentId"), secondAccount.values().get("parentId"));
            Assert.assertEquals(
                    api.records.values().stream()
                            .filter(row -> "Main".equals(row.get("type")))
                            .count(),
                    1L);
            Object parent = firstAccount.values().get("parentId");
            api.records.put("foreign", Map.of("id", "foreign", "arabicName", "Existing customer"));
            data.close();
            Assert.assertTrue(api.deletes.indexOf(parent) > api.deletes.indexOf(firstAccount.id()));
            Assert.assertTrue(
                    api.deletes.indexOf(parent) > api.deletes.indexOf(secondAccount.id()));
            Assert.assertEquals(api.records.keySet(), java.util.Set.of("foreign"));
        } finally {
            if (previous == null) System.clearProperty("fixture.accounts.sharedParents");
            else System.setProperty("fixture.accounts.sharedParents", previous);
        }
    }
}
