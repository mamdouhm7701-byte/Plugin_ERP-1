/* شرح الملف: استرجاع أصناف المخزن وحفظ أثر الجرد المغلق، مع بقاء الملكية والتنظيف لدى مالك بيانات المخازن. */
package StoreTest;

import java.util.List;
import java.util.Map;

final class StoreFixtureAccess {
    private StoreFixtureAccess() {}

    static void recoverAttemptedItems(StoreTestData data, List<Map<String, Object>> attempts) {
        TestSupport.PartialItemRecovery.recover(
                attempts,
                new TestSupport.PartialItemRecovery.Access<StoreTestData.Record>(
                        data.prefix,
                        data.createdRecords(),
                        (url, query) -> data.call("get", url, query),
                        StoreTestData.Record::new,
                        data::read,
                        record -> {
                            data.createdRecords().add(record);
                            data.journal();
                        }));
    }

    static void preserveInventoryAuditHistory(StoreTestData data) {
        var current = new TestSupport.FixtureSession(data.driver());
        if (!data.origin().equals(current.origin)
                || !java.util.Objects.equals(data.sessionBranchId(), current.branchId))
            throw new AssertionError("Inventory audit belongs to another tenant or branch");
        data.recoverUncertainDocuments();
        var rows =
                data.createdRecords().stream()
                        .map(
                                record ->
                                        StoreTestData.fields(
                                                "origin",
                                                data.origin(),
                                                "branchId",
                                                data.sessionBranchId(),
                                                "endpoint",
                                                record.endpoint(),
                                                "id",
                                                record.id(),
                                                "name",
                                                record.name(),
                                                "values",
                                                record.values()))
                        .toList();
        TestSupport.FixtureJournals.write(
                java.nio.file.Path.of(
                        "target", "inventory-audit-masters", data.journalSuffix() + ".json"),
                rows);
        data.createdRecords().clear();
        data.fixtureIndex().clear();
        data.journal();
    }
}
