package Invoice;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.HashSet;
import java.util.Set;

public final class SalesPaginationReuseTest {
    @Test
    public void salesOverrideChangesOnlyBrowsePairAndKeepsPaginationIndependent() {
        String key = Plugin_ERP.Util.FixtureSharingSettings.SALES;
        String previous = System.getProperty(key);
        String general = System.getProperty("fixture.dataset.scope");
        var api = new SalesFixtureApiStub();
        try (var data = new SalesTestData(api.driver())) {
            System.setProperty("fixture.dataset.scope", "case");
            System.setProperty(key, "class");
            data.beginScenario();
            var customer = data.classDatasetFixtures("browse-pair", data::customer);
            data.beginScenario();
            Assert.assertSame(data.classDatasetFixtures("browse-pair", data::customer), customer);
            Assert.assertNotEquals(data.paginationFixtures(data::customer).id(), customer.id());
            System.setProperty("fixture.dataset.scope", "class");
            System.setProperty(key, "case");
            var first = data.classDatasetFixtures("browse-pair", data::customer);
            data.beginScenario();
            Assert.assertNotEquals(
                    data.classDatasetFixtures("browse-pair", data::customer).id(), first.id());
            System.setProperty(key, "invalid");
            Assert.expectThrows(
                    IllegalArgumentException.class,
                    () -> data.classDatasetFixtures("browse-pair", data::customer));
        } finally {
            if (previous == null) System.clearProperty(key);
            else System.setProperty(key, previous);
            if (general == null) System.clearProperty("fixture.dataset.scope");
            else System.setProperty("fixture.dataset.scope", general);
        }
    }

    @Test
    public void browseGuardRejectsChangedInvoiceWhileCaseSwitchKeepsCustomersSeparate() {
        String previous = System.getProperty("fixture.dataset.scope");
        var api = new SalesFixtureApiStub();
        try (var data = new SalesTestData(api.driver())) {
            System.setProperty("fixture.dataset.scope", "class");
            data.beginScenario();
            data.classDatasetFixtures(
                    "browse-pair",
                    () -> {
                        var a = data.seedInvoice(1, "Sales", "2026-01-01", "1", "0");
                        var b = data.seedInvoice(2, "Sales", "2026-01-01", "1", "0");
                        var ids = Set.of(a.id(), b.id());
                        data.verifyDatasetInvoices(data.customer(), ids);
                        Object original = api.records.get(a.id()).put("net", 999);
                        try {
                            Assert.expectThrows(
                                    AssertionError.class,
                                    () -> data.verifyDatasetInvoices(data.customer(), ids));
                        } finally {
                            api.records.get(a.id()).put("net", original);
                        }
                        return null;
                    });
            System.setProperty("fixture.dataset.scope", "case");
            var first = data.classDatasetFixtures("browse-pair", data::customer);
            data.beginScenario();
            Assert.assertNotEquals(
                    data.classDatasetFixtures("browse-pair", data::customer).id(), first.id());
        } finally {
            if (previous == null) System.clearProperty("fixture.dataset.scope");
            else System.setProperty("fixture.dataset.scope", previous);
        }
    }

    @Test
    public void dedicatedPaginationScopeIsIndependentOfBrowsePairs() {
        String pagination = "fixture.pagination.scope";
        String general = "fixture.dataset.scope";
        String previousPagination = System.getProperty(pagination);
        String previousGeneral = System.getProperty(general);
        var api = new SalesFixtureApiStub();
        try (var data = new SalesTestData(api.driver())) {
            System.setProperty(general, "case");
            System.setProperty(pagination, "class");
            data.beginScenario();
            var shared = data.paginationFixtures(data::customer);
            var caseCustomer = data.classDatasetFixtures("browse-pair", data::customer);
            Assert.assertNotEquals(shared.id(), caseCustomer.id());

            data.beginScenario();
            Assert.assertSame(data.paginationFixtures(data::customer), shared);
            Assert.assertNotEquals(
                    data.classDatasetFixtures("browse-pair", data::customer).id(),
                    caseCustomer.id());

            System.setProperty(general, "class");
            System.setProperty(pagination, "case");
            Assert.assertSame(data.paginationFixtures(data::customer), data.customer());
            System.clearProperty(pagination);
            Assert.assertSame(data.paginationFixtures(data::customer), shared);
        } finally {
            if (previousPagination == null) System.clearProperty(pagination);
            else System.setProperty(pagination, previousPagination);
            if (previousGeneral == null) System.clearProperty(general);
            else System.setProperty(general, previousGeneral);
        }
    }

    @Test
    public void paginationReusesClassRecordsAndCleansEachOnce() {
        String key = "fixture.dataset.scope";
        String previous = System.getProperty(key);
        var api = new SalesFixtureApiStub();
        try (var data = new SalesTestData(api.driver())) {
            System.setProperty(key, "class");
            data.beginScenario();
            var shared = data.paginationFixtures(data::customer);
            var firstCase = data.customer();
            var invoices =
                    data.paginationFixtures(
                            () -> {
                                var ids = new HashSet<Object>();
                                for (int i = 0; i < 26; i++)
                                    ids.add(
                                            data.seedInvoice(i, "Sales", "2026-01-01", "1", "0")
                                                    .id());
                                return ids;
                            });
            data.beginScenario();
            data.paginationFixtures(
                    () -> {
                        var reused = new HashSet<Object>();
                        for (int i = 0; i < 26; i++)
                            reused.add(data.seedInvoice(i, "Sales", "2026-01-01", "1", "0").id());
                        Assert.assertEquals(reused, invoices);
                        return reused;
                    });
            data.verifyDatasetInvoices(shared, invoices);
            Assert.expectThrows(
                    AssertionError.class,
                    () -> data.verifyDatasetInvoices(shared, java.util.Set.of()));
            var wrongIds = new HashSet<>(invoices);
            wrongIds.remove(invoices.iterator().next());
            wrongIds.add("foreign-id");
            Assert.expectThrows(
                    AssertionError.class, () -> data.verifyDatasetInvoices(shared, wrongIds));
            var extra =
                    data.paginationFixtures(
                            () -> data.seedInvoice(26, "Sales", "2026-01-01", "1", "0"));
            Assert.assertEquals(extra.values().get("dealerId"), shared.id());
            Assert.expectThrows(
                    AssertionError.class, () -> data.verifyDatasetInvoices(shared, invoices));
            Assert.assertSame(data.paginationFixtures(data::customer), shared);
            Assert.assertNotEquals(data.customer().id(), firstCase.id());
            System.setProperty(key, "case");
            Assert.assertSame(data.paginationFixtures(data::customer), data.customer());
            data.beginScenario();
            Assert.assertNotEquals(data.paginationFixtures(data::customer).id(), shared.id());
            data.close();
            Assert.assertEquals(api.deletes.size(), new HashSet<>(api.deletes).size());
            Assert.assertTrue(api.deletes.contains(shared.id()));
            Assert.assertTrue(api.deletes.containsAll(invoices));
            Assert.assertTrue(api.records.isEmpty());
        } finally {
            if (previous == null) System.clearProperty(key);
            else System.setProperty(key, previous);
        }
    }

    @Test
    public void browsePairReusesTwoInvoicesWithItsOwnKeys() {
        String key = "fixture.dataset.scope";
        String previous = System.getProperty(key);
        var api = new SalesFixtureApiStub();
        try (var data = new SalesTestData(api.driver())) {
            System.setProperty(key, "class");
            data.beginScenario();
            java.util.function.Supplier<Set<Object>> pair =
                    () ->
                            Set.of(
                                    data.seedInvoice(1, "Sales", "2026-01-01", "1", "0").id(),
                                    data.seedInvoice(2, "Sales", "2026-01-01", "1", "0").id());
            var first = data.classDatasetFixtures("browse-pair", pair);
            var customer = data.classDatasetFixtures("browse-pair", data::customer);
            data.verifyDatasetInvoices(customer, first);
            data.beginScenario();
            Assert.assertEquals(data.classDatasetFixtures("browse-pair", pair), first);
            Assert.assertNotEquals(data.customer().id(), customer.id());
            Assert.assertNotEquals(data.paginationFixtures(data::customer).id(), customer.id());
            data.close();
            Assert.assertEquals(api.deletes.size(), new HashSet<>(api.deletes).size());
            Assert.assertTrue(api.deletes.containsAll(first));
            Assert.assertTrue(api.records.isEmpty());
        } finally {
            if (previous == null) System.clearProperty(key);
            else System.setProperty(key, previous);
        }
    }
}
