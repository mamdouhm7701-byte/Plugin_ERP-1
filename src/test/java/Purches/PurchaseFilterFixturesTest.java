package Purches;

import org.testng.Assert;
import org.testng.annotations.*;

import java.util.*;

public final class PurchaseFilterFixturesTest {
    @Test
    public void readsExplicitNumericPaidOnlyFromTheOwnedRow() {
        for (int amount : List.of(0, 40, 100)) {
            var row = Map.of("id", "invoice", "dealerArabicName", "supplier", "paid", amount);
            var entity = Map.of("pageData", List.of(row));
            Assert.assertEquals(
                    PurchaseListFilterValuesTest.listPaid(entity, "invoice", "supplier"), amount);
            Assert.expectThrows(
                    AssertionError.class,
                    () -> PurchaseListFilterValuesTest.listPaid(entity, "invoice", "other"));
            Assert.expectThrows(
                    AssertionError.class,
                    () ->
                            PurchaseListFilterValuesTest.listPaid(
                                    Map.of("pageData", List.of(row, row)), "invoice", "supplier"));
        }
        for (var row :
                List.of(
                        Map.of("id", "invoice", "dealerArabicName", "supplier"),
                        Map.of("id", "invoice", "dealerArabicName", "supplier", "paid", "0"))) {
            Assert.expectThrows(
                    AssertionError.class,
                    () ->
                            PurchaseListFilterValuesTest.listPaid(
                                    Map.of("pageData", List.of(row)), "invoice", "supplier"));
        }
    }

    private final Map<String, String> previous = new HashMap<>();

    @BeforeMethod
    public void isolateProperties() {
        for (String key : List.of("fixture.dataset.scope", "fixture.purchase.filters.scope")) {
            previous.put(key, System.getProperty(key));
            System.clearProperty(key);
        }
        System.setProperty("fixture.purchase.filters.scope", "class");
    }

    @AfterMethod(alwaysRun = true)
    public void restoreProperties() {
        previous.forEach(
                (key, value) -> {
                    if (value == null) System.clearProperty(key);
                    else System.setProperty(key, value);
                });
    }

    private List<PurchaseTestData.Record> seed(
            PurchaseTestData data, PurchaseFilterFixtures fixtures, String group) {
        var records = new ArrayList<PurchaseTestData.Record>();
        String date = fixtures.date(() -> "2026-11-18");
        String[] types =
                group.equals("payment-status")
                        ? new String[] {"Purchases", "Purchases", "Purchases"}
                        : new String[] {"Purchases", "PurchaseOrders", "ReturnPurchases"};
        for (int i = 0; i < 3; i++) {
            var record =
                    data.seedPurchase(
                            i + 1,
                            types[i],
                            date,
                            "1",
                            group.equals("payment-status")
                                    ? List.of("0", "40", "100").get(i)
                                    : "0");
            fixtures.remember(record);
            records.add(record);
        }
        fixtures.verify();
        return records;
    }

    @Test
    public void eightInvocationsUseSixDraftsWithSeparateSuppliersAndCompleteCleanup() {
        var api = new PurchaseFixtureApiStub();
        api.omitCompletionFromDetails = true;
        var ids = new HashSet<Object>();
        var suppliers = new HashSet<Object>();
        try (var data = new PurchaseTestData(api.driver())) {
            var fixtures = new PurchaseFilterFixtures(data);
            for (String group : List.of("payment-status", "document-type"))
                for (int i = 0; i < 4; i++) {
                    data.beginScenario();
                    fixtures.run(
                            group,
                            () -> {
                                seed(data, fixtures, group).forEach(record -> ids.add(record.id()));
                                suppliers.add(data.supplier().id());
                            });
                    Assert.assertTrue(data.fixtureKey("seed-1").startsWith("case-"));
                }
            Assert.assertEquals(ids.size(), 6);
            Assert.assertEquals(suppliers.size(), 2);
            Assert.assertEquals(
                    api.records.keySet().stream().filter(id -> id.startsWith("Stores-")).count(),
                    1L);
            var mutableSupplier = data.supplier();
            Assert.assertFalse(suppliers.contains(mutableSupplier.id()));
            data.close();
            Assert.assertTrue(api.records.isEmpty());
            for (Object id : ids) Assert.assertEquals(Collections.frequency(api.deletes, id), 1);
        }
    }

    @Test
    public void defaultExplicitCaseAndGlobalCaseCreateFreshDrafts() {
        for (String property :
                List.of("default", "fixture.purchase.filters.scope", "fixture.dataset.scope")) {
            System.clearProperty("fixture.purchase.filters.scope");
            System.clearProperty("fixture.dataset.scope");
            if (!property.equals("default")) System.setProperty(property, "case");
            if (property.equals("fixture.dataset.scope"))
                System.setProperty("fixture.purchase.filters.scope", "class");
            var api = new PurchaseFixtureApiStub();
            try (var data = new PurchaseTestData(api.driver())) {
                var fixtures = new PurchaseFilterFixtures(data);
                var ids = new HashSet<Object>();
                for (int i = 0; i < 2; i++) {
                    data.beginScenario();
                    fixtures.run(
                            "payment-status",
                            () ->
                                    seed(data, fixtures, "payment-status")
                                            .forEach(r -> ids.add(r.id())));
                }
                Assert.assertEquals(ids.size(), 6);
                Assert.assertEquals(
                        api.records.keySet().stream()
                                .filter(id -> id.startsWith("Stores-"))
                                .count(),
                        2L);
                data.close();
                Assert.assertTrue(api.records.isEmpty());
            }
        }
    }

    @Test
    public void mutatedDraftAndContaminatedMembershipStopReuseAndRestoreCaseScope() {
        for (String change :
                List.of(
                        "paid",
                        "lines",
                        "isPosted",
                        "isComplete",
                        "missingCompletion",
                        "dealerId",
                        "extra")) {
            var api = new PurchaseFixtureApiStub();
            try (var data = new PurchaseTestData(api.driver())) {
                var fixtures = new PurchaseFilterFixtures(data);
                var owned = new ArrayList<PurchaseTestData.Record>();
                fixtures.run(
                        "payment-status",
                        () -> owned.addAll(seed(data, fixtures, "payment-status")));
                var first = owned.getFirst();
                var original = new LinkedHashMap<>(api.records.get(first.id()));
                if (change.equals("extra")) {
                    var extra = new LinkedHashMap<>(original);
                    extra.put("id", "extra");
                    api.records.put("extra", extra);
                } else if (change.equals("missingCompletion")) {
                    api.records.get(first.id()).remove("isComplete");
                } else
                    api.records
                            .get(first.id())
                            .put(change, change.equals("isPosted") ? true : "changed");
                Assert.expectThrows(
                        AssertionError.class,
                        () ->
                                fixtures.run(
                                        "payment-status",
                                        () -> Assert.fail("Tainted fixture reached UI")));
                Assert.assertFalse(data.fixtureKey("seed-1").startsWith("class-"));
                api.records.remove("extra");
                api.records.put(first.id().toString(), original);
            }
        }
    }

    @Test
    public void uiFailureRemainsPrimaryWhilePostValidationDetectsMutation() {
        var api = new PurchaseFixtureApiStub();
        try (var data = new PurchaseTestData(api.driver())) {
            var fixtures = new PurchaseFilterFixtures(data);
            var failure = new AssertionError("UI assertion failed");
            var thrown =
                    Assert.expectThrows(
                            AssertionError.class,
                            () ->
                                    fixtures.run(
                                            "payment-status",
                                            () -> {
                                                var records =
                                                        seed(data, fixtures, "payment-status");
                                                api.records
                                                        .get(records.getFirst().id())
                                                        .put("paid", 17);
                                                throw failure;
                                            }));
            Assert.assertSame(thrown, failure);
            Assert.assertEquals(thrown.getSuppressed().length, 1);
            Assert.assertFalse(data.fixtureKey("seed-1").startsWith("class-"));
        }
    }
}
