package Invoice;

import static Invoice.SalesTestData.fields;

import Invoice.SalesTestData.Record;
import java.util.*;

/** Keeps dataset sharing and read-only verification within one fixture owner. */
final class SalesDatasetScope {
    private final SalesTestData data;
    private final List<Record> created;

    SalesDatasetScope(SalesTestData data, List<Record> created) {
        this.data = data;
        this.created = created;
    }

    String classDatasetScope;
    private String browseTestClass = "", browseTestMethod = "";

    void browsePairContext(String testClass, String method) {
        browseTestClass = testClass;
        browseTestMethod = method;
    }

    boolean sharesBrowsePair() {
        return Plugin_ERP.Util.FixtureSharingSettings.sharedSalesBrowse(
                browseTestClass, browseTestMethod);
    }

    private final TestSupport.ReadOnlyInvoiceSnapshot browseSnapshot =
            new TestSupport.ReadOnlyInvoiceSnapshot();

    static boolean usesClassPaginationDataset() {
        return "class"
                .equals(
                        System.getProperty(
                                "fixture.pagination.scope",
                                System.getProperty("fixture.dataset.scope", "case")));
    }

    <T> T paginationFixtures(java.util.function.Supplier<T> fixtures) {
        return withDatasetScope(
                usesClassPaginationDataset() ? "class-pagination-" : null, fixtures);
    }

    <T> T classDatasetFixtures(String dataset, java.util.function.Supplier<T> fixtures) {
        return withDatasetScope(
                (dataset.equals("browse-pair")
                                ? sharesBrowsePair()
                                : "class"
                                        .equals(
                                                System.getProperty(
                                                        "fixture.dataset.scope", "case")))
                        ? "class-" + dataset + "-"
                        : null,
                fixtures);
    }

    private <T> T withDatasetScope(String scope, java.util.function.Supplier<T> fixtures) {
        String previous = classDatasetScope;
        classDatasetScope = scope;
        try {
            return fixtures.get();
        } finally {
            classDatasetScope = previous;
        }
    }

    void verifyDatasetInvoices(Record customer, Set<Object> expected) {
        String dealerId =
                java.net.URLEncoder.encode(
                        customer.id().toString(), java.nio.charset.StandardCharsets.UTF_8);
        Object entity =
                data.call(
                                "get",
                                "SalesTransactions?pageNumber=1&pageSize=50&dealerId=" + dealerId,
                                fields())
                        .get("entity");
        if (!(entity instanceof Map<?, ?> result)
                || !(result.get("totalRecords") instanceof Number total)
                || !(result.get("pageData") instanceof List<?> rows)
                || total.intValue() != expected.size()
                || rows.size() != expected.size())
            throw new AssertionError("Unexpected dataset invoice count");
        var actual = new HashSet<Object>();
        for (Object value : rows) {
            if (!(value instanceof Map<?, ?> row) || !actual.add(row.get("id")))
                throw new AssertionError("Duplicate or invalid dataset invoice");
        }
        if (!actual.equals(expected)) throw new AssertionError("Unexpected dataset invoice IDs");
        if ("class-browse-pair-".equals(classDatasetScope)) {
            for (Object id : expected) {
                var record =
                        created.stream()
                                .filter(
                                        value ->
                                                value.id().equals(id)
                                                        && value.endpoint()
                                                                .equals("ItemTransactions-Sales"))
                                .findFirst()
                                .orElseThrow(
                                        () ->
                                                new AssertionError(
                                                        "dataset تلوّث: فاتورة غير مملوكة"));
                browseSnapshot.verify(id, data.read(record), customer.id());
            }
        }
    }
}
