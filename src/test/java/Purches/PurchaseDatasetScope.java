package Purches;

import static Purches.PurchaseTestData.fields;

import Purches.PurchaseTestData.Record;
import java.util.*;

/** Keeps dataset sharing and read-only verification within one fixture owner. */
final class PurchaseDatasetScope {
    private final PurchaseTestData data;
    private final List<Record> created;

    PurchaseDatasetScope(PurchaseTestData data, List<Record> created) {
        this.data = data;
        this.created = created;
    }

    boolean browsePairScope;
    String filterDatasetScope;

    void withFilterFixtures(String group, Runnable action) {
        String previous = filterDatasetScope;
        filterDatasetScope = "class-filter-" + group + "-";
        try {
            action.run();
        } finally {
            filterDatasetScope = previous;
        }
    }

    private final TestSupport.ReadOnlyInvoiceSnapshot browseSnapshot =
            new TestSupport.ReadOnlyInvoiceSnapshot();

    static boolean usesClassBrowsePair() {
        String general = System.getProperty("fixture.dataset.scope");
        if ("case".equals(general)) return false;
        return "class"
                .equals(
                        System.getProperty(
                                "fixture.purchase.browse.scope",
                                general == null ? "case" : general));
    }

    void withBrowsePairFixtures(Runnable action) {
        boolean previous = browsePairScope;
        browsePairScope = usesClassBrowsePair();
        try {
            action.run();
        } finally {
            browsePairScope = previous;
        }
    }

    void verifyBrowsePair(Record a, Record b) {
        if (!browsePairScope) return;
        Object supplierId = data.supplier().id();
        String dealerId =
                java.net.URLEncoder.encode(
                        supplierId.toString(), java.nio.charset.StandardCharsets.UTF_8);
        Object entity =
                data.call(
                                "get",
                                "PurchaseLists?pageNumber=1&pageSize=50&transactionType=Purch&dealerId="
                                        + dealerId,
                                fields())
                        .get("entity");
        if (!(entity instanceof Map<?, ?> result)
                || !(result.get("totalRecords") instanceof Number total)
                || total.intValue() != 2
                || !(result.get("pageData") instanceof List<?> rows)
                || rows.size() != 2)
            throw new AssertionError("Purchase browse dataset: expected exactly two invoices");
        var actual = new HashSet<Object>();
        for (Object value : rows) if (value instanceof Map<?, ?> row) actual.add(row.get("id"));
        if (!actual.equals(Set.of(a.id(), b.id())))
            throw new AssertionError("Purchase browse dataset: unexpected invoice IDs");
        for (var invoice : List.of(a, b)) {
            var stored = data.read(invoice);
            browseSnapshot.verify(invoice.id(), stored, supplierId);
            if (stored == null
                    || !Boolean.FALSE.equals(stored.get("isPosted"))
                    || !supplierId.equals(stored.get("dealerId")))
                throw new AssertionError("Purchase browse dataset: invoice state changed");
        }
    }
}
