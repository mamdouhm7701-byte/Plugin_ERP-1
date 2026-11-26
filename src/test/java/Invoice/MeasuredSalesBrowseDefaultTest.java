package Invoice;

import Plugin_ERP.Util.FixtureSharingSettings;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

/** Exercises the existing read-only wrapper and real fixture keys using the in-memory API. */
public final class MeasuredSalesBrowseDefaultTest {
    private static final List<String> KEYS =
            List.of(
                    FixtureSharingSettings.SALES,
                    "fixture.dataset.scope",
                    "fixture.pagination.scope",
                    "fixture.purchase.browse.scope");

    private static void isolated(Runnable action) {
        var before = new HashMap<String, String>();
        KEYS.forEach(
                key -> {
                    before.put(key, System.getProperty(key));
                    System.clearProperty(key);
                });
        try {
            action.run();
        } finally {
            before.forEach(
                    (key, value) -> {
                        if (value == null) System.clearProperty(key);
                        else System.setProperty(key, value);
                    });
        }
    }

    private static Set<Object> pair(SalesTestData data) {
        return Set.of(
                data.seedInvoice(1, "Sales", "2026-01-01", "1", "0").id(),
                data.seedInvoice(2, "Sales", "2026-01-01", "1", "0").id());
    }

    private static void context(SalesListActions owner, String method) {
        owner.data.beginScenario();
        try {
            owner.selectBrowsePairScope(owner.getClass().getMethod(method));
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError(failure);
        }
    }

    @Test
    public void allSevenMeasuredCasesReuseExactlyTwoInvoicesAndCleanEachOnce() {
        isolated(
                () -> {
                    Assert.assertFalse(
                            FixtureSharingSettings.sharedSalesBrowse(
                                    "Invoice.InvoiceListTestCases",
                                    FixtureSharingSettings.MEASURED_METHODS.getFirst()));
                    var api = new SalesFixtureApiStub();
                    var owner = new SalesListCoverageTest();
                    owner.seedDate = "2026-01-01";
                    var first = new AtomicReference<Set<Object>>();
                    try (var data = new SalesTestData(api.driver())) {
                        owner.data = data;
                        for (String method : FixtureSharingSettings.MEASURED_METHODS) {
                            context(owner, method);
                            Assert.assertTrue(data.sharesBrowsePair());
                            owner.withReadOnlyInvoicePair(
                                    () -> {
                                        var ids = pair(data);
                                        if (first.get() == null) first.set(ids);
                                        else Assert.assertEquals(ids, first.get());
                                    });
                        }
                        Assert.assertEquals(api.invoiceCreates, 2);
                    }
                    Assert.assertTrue(api.records.isEmpty());
                    Assert.assertEquals(api.deletes.size(), new HashSet<>(api.deletes).size());
                    Assert.assertTrue(api.deletes.containsAll(first.get()));
                });
    }

    @Test
    public void anotherMethodAndAnotherClassKeepCaseDataBetweenMeasuredCalls() {
        isolated(
                () -> {
                    var api = new SalesFixtureApiStub();
                    var owner = new SalesListCoverageTest();
                    owner.seedDate = "2026-01-01";
                    var first = new AtomicReference<Set<Object>>();
                    try (var data = new SalesTestData(api.driver())) {
                        owner.data = data;
                        context(owner, FixtureSharingSettings.MEASURED_METHODS.getFirst());
                        owner.withReadOnlyInvoicePair(() -> first.set(pair(data)));
                        context(owner, "exportsOwnFilteredListToExcel");
                        Assert.assertFalse(data.sharesBrowsePair());
                        owner.withReadOnlyInvoicePair(
                                () ->
                                        Assert.assertTrue(
                                                Collections.disjoint(first.get(), pair(data))));
                        var other = new InvoiceListTestCases();
                        other.data = data;
                        other.seedDate = owner.seedDate;
                        context(other, "BrowseInvoiceListShowsDefaultRows");
                        Assert.assertFalse(data.sharesBrowsePair());
                        other.withReadOnlyInvoicePair(
                                () ->
                                        Assert.assertTrue(
                                                Collections.disjoint(first.get(), pair(data))));
                        context(owner, FixtureSharingSettings.MEASURED_METHODS.getFirst());
                        owner.withReadOnlyInvoicePair(
                                () -> Assert.assertEquals(pair(data), first.get()));
                        Assert.assertEquals(api.invoiceCreates, 6);
                    }
                    Assert.assertTrue(api.records.isEmpty());
                });
    }

    @Test
    public void explicitCaseAndLegacyCaseDisableMeasuredSharingWhileExplicitClassStillWorks() {
        isolated(
                () -> {
                    for (String key :
                            List.of(FixtureSharingSettings.SALES, "fixture.dataset.scope")) {
                        System.setProperty(key, "case");
                        var api = new SalesFixtureApiStub();
                        var owner = new SalesListCoverageTest();
                        owner.seedDate = "2026-01-01";
                        try (var data = new SalesTestData(api.driver())) {
                            owner.data = data;
                            for (String method : FixtureSharingSettings.MEASURED_METHODS) {
                                context(owner, method);
                                Assert.assertFalse(data.sharesBrowsePair());
                                owner.withReadOnlyInvoicePair(() -> pair(data));
                            }
                            Assert.assertEquals(api.invoiceCreates, 14);
                        }
                        Assert.assertTrue(api.records.isEmpty());
                        System.clearProperty(key);
                    }
                    System.setProperty(FixtureSharingSettings.SALES, "class");
                    Assert.assertTrue(
                            FixtureSharingSettings.sharedSalesBrowse(
                                    "Invoice.InvoiceListTestCases",
                                    "BrowseInvoiceListShowsDefaultRows"));
                });
    }

    @Test
    public void measuredScopeKeepsPaginationSeparateAndRejectsDatasetMutation() {
        isolated(
                () -> {
                    System.setProperty(
                            FixtureSharingSettings.SALES, FixtureSharingSettings.MEASURED);
                    System.setProperty("fixture.dataset.scope", "case");
                    var api = new SalesFixtureApiStub();
                    var owner = new SalesListCoverageTest();
                    owner.seedDate = "2026-01-01";
                    try (var data = new SalesTestData(api.driver())) {
                        owner.data = data;
                        context(owner, FixtureSharingSettings.MEASURED_METHODS.getFirst());
                        var sharedCustomer = new AtomicReference<Object>();
                        owner.withReadOnlyInvoicePair(
                                () -> sharedCustomer.set(data.customer().id()));
                        Assert.assertNotEquals(
                                data.paginationFixtures(data::customer).id(), sharedCustomer.get());
                        owner.withReadOnlyInvoicePair(
                                () -> {
                                    var invoice =
                                            data.seedInvoice(1, "Sales", "2026-01-01", "1", "0");
                                    Object previous = api.records.get(invoice.id()).put("net", 999);
                                    try {
                                        Assert.expectThrows(
                                                AssertionError.class,
                                                () ->
                                                        data.verifyDatasetInvoices(
                                                                data.customer(), pair(data)));
                                    } finally {
                                        api.records.get(invoice.id()).put("net", previous);
                                    }
                                });
                    }
                    Assert.assertTrue(api.records.isEmpty());
                });
    }
}
