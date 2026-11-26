package Purches;

import java.util.*;
import java.util.function.Supplier;

/**
 * Only the two read-only filter groups may reuse drafts; mutable purchase scenarios never enter
 * here.
 */
final class PurchaseFilterFixtures {
    private final PurchaseTestData data;
    private final Map<String, String> dates = new HashMap<>();
    private final Map<String, Map<Object, PurchaseTestData.Record>> records = new HashMap<>();
    private final TestSupport.ReadOnlyInvoiceSnapshot snapshots =
            new TestSupport.ReadOnlyInvoiceSnapshot();
    private String group;

    PurchaseFilterFixtures(PurchaseTestData data) {
        this.data = data;
    }

    void run(String selected, Runnable action) {
        if (!Set.of("payment-status", "document-type").contains(selected))
            throw new IllegalArgumentException("Unreviewed purchase filter group");
        if (!Plugin_ERP.Util.FixtureSharingSettings.sharedPurchaseFilters()) {
            action.run();
            return;
        }
        if (group != null) throw new IllegalStateException("Nested purchase filter scope");
        group = selected;
        try {
            data.withFilterFixtures(
                    selected,
                    () -> {
                        if (hasFullDataset()) verify();
                        try {
                            action.run();
                        } catch (RuntimeException | Error failure) {
                            try {
                                if (hasFullDataset()) verify();
                            } catch (RuntimeException | Error verificationFailure) {
                                failure.addSuppressed(verificationFailure);
                            }
                            throw failure;
                        }
                        verify();
                    });
        } finally {
            group = null;
        }
    }

    String date(Supplier<String> resolve) {
        return group == null
                ? resolve.get()
                : dates.computeIfAbsent(group, ignored -> resolve.get());
    }

    void remember(PurchaseTestData.Record record) {
        if (group == null) return;
        verifyRecord(record);
        records.computeIfAbsent(group, ignored -> new LinkedHashMap<>()).put(record.id(), record);
    }

    private boolean hasFullDataset() {
        return records.getOrDefault(group, Map.of()).size() == 3;
    }

    void verify() {
        if (group == null) return;
        var owned = records.getOrDefault(group, Map.of());
        if (owned.size() != 3)
            throw new AssertionError("Purchase filters require exactly three drafts");
        String supplier =
                java.net.URLEncoder.encode(
                        data.supplier().id().toString(), java.nio.charset.StandardCharsets.UTF_8);
        var entity =
                data.call(
                                "get",
                                "PurchaseLists?pageNumber=1&pageSize=50&dealerId=" + supplier,
                                Map.of())
                        .get("entity");
        if (!(entity instanceof Map<?, ?> result)
                || !(result.get("totalRecords") instanceof Number total)
                || total.intValue() != 3
                || !(result.get("pageData") instanceof List<?> rows)
                || rows.size() != 3)
            throw new AssertionError("Purchase filter dataset membership changed");
        var actual = new HashSet<Object>();
        for (Object row : rows) {
            if (!(row instanceof Map<?, ?> value)
                    || !Boolean.FALSE.equals(value.get("isComplete"))
                    || !Boolean.FALSE.equals(value.get("isPosted")))
                throw new AssertionError(
                        "Purchase list row does not explicitly confirm an incomplete, unposted"
                                + " draft");
            actual.add(value.get("id"));
        }
        if (!actual.equals(owned.keySet()))
            throw new AssertionError("Unexpected purchase filter IDs");
        for (var record : owned.values()) verifyRecord(record);
    }

    private void verifyRecord(PurchaseTestData.Record record) {
        var stored = data.read(record);
        if (stored != null
                && stored.containsKey("isComplete")
                && !Boolean.FALSE.equals(stored.get("isComplete")))
            throw new AssertionError("Purchase detail contradicts the draft state");
        snapshots.verify(record.id(), stored, data.supplier().id());
    }
}
