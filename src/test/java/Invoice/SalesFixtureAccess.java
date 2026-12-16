/* شرح الملف: قراءة سجلات البيع واسترجاع محاولاتها غير المحسومة، مع بقاء الملكية والتنظيف لدى مالك بيانات المبيعات. */
package Invoice;

import java.util.Map;
import java.util.Set;

final class SalesFixtureAccess {
    private final SalesTestData data;

    SalesFixtureAccess(SalesTestData data) {
        this.data = data;
    }

    Set<String> documentIdentities() {
        return data.createdRecords().stream()
                .filter(record -> SalesFixtureEndpoints.MOVEMENTS.contains(record.endpoint()))
                .map(record -> record.endpoint() + "/" + record.id())
                .collect(java.util.stream.Collectors.toSet());
    }

    void verifyNoNewDocuments(Set<String> before) {
        data.recoverUncertainDocuments();
        var added = new java.util.HashSet<>(documentIdentities());
        added.removeAll(before);
        if (!added.isEmpty())
            throw new AssertionError("Invalid sales document committed: " + added);
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> lookup(String endpoint) {
        return (Map<String, Object>)
                data.call("get", endpoint, SalesTestData.fields()).get("entity");
    }

    Map<String, Object> read(SalesTestData.Record record) {
        if (record.endpoint().equals(data.branchStoreLink()))
            return data.branchStores().readMembership(record);
        return new TestSupport.FixtureRecordReader(
                        (url, query) -> data.call("get", url, query), java.util.Set.of("Customers"))
                .read(record);
    }
}
