/* شرح الملف: يتحقق من تقليل إنشاء مخازن التجهيز ومنع استخدامها أو حذفها عند وجود بيانات معلقة أو رصيد مختلف. */
package TestSupport;

import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class WorkerStorePoolTest {
    @Test(
            description =
                    "PERF-STORE-001-M14: نجاح أداة التنظيف دون غياب المخزن لا يمسح سجل الاسترجاع")
    public void apparentlySuccessfulCleanupCannotDiscardAStillPresentStore() throws Exception {
        var data = new WorkerStoreTestData();
        var access =
                new WorkerStorePool.Access() {
                    public WorkerStoreJournal.Store create(String owner) {
                        return data.access.create(owner);
                    }

                    public void verify(WorkerStoreJournal.Store store) {
                        data.access.verify(store);
                    }

                    public void remove(String owner) {}

                    public void confirmRemoved(WorkerStoreJournal.Store store) {
                        if (data.access.stores.containsValue(store))
                            throw new IllegalStateException("Store still present");
                    }
                };
        String token = data.pool.begin("sale");
        data.pool.borrow(token, 1, access);
        data.pool.release(token, access);
        Assert.expectThrows(IllegalStateException.class, () -> data.pool.clean(access));
        Assert.assertFalse(new JSONArray(Files.readString(data.pool.journal.path())).isEmpty());
        Assert.assertEquals(data.access.stores.size(), 1);
    }

    @Test(description = "PERF-STORE-001-M16: رفض مسار مجلد سجل خارج المشروع حتى قبل إنشائه")
    public void invalidJournalFolderIsRefusedBeforeDirectoryCreation() throws Exception {
        var data = new WorkerStoreTestData();
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        WorkerStoreJournal.path(
                                data.project, "../../outside-fixtures", "12345678-abc"));
    }

    @Test(description = "PERF-STORE-001-M02: مجموعتان تستخدمان مخزنًا واحدًا دون إنشاء مخزن ثانٍ")
    public void twoClassesReuseOneLazyStoreAndCleanItsCompleteLifetime() throws Exception {
        var data = new WorkerStoreTestData();
        String a = data.pool.begin("class-a");
        var first = data.pool.borrow(a, 1, data.access);
        Assert.assertEquals(data.pool.borrow(a, 1, data.access).id(), first.id());
        data.pool.release(a, data.access);
        Assert.assertEquals(data.access.creates, 1);
        Assert.assertTrue(data.access.deletes.isEmpty());
        String b = data.pool.begin("class-b");
        data.pool.validateForClass(b, data.access);
        Assert.assertEquals(data.pool.borrow(b, 1, data.access).id(), first.id());
        data.pool.release(b, data.access);
        data.pool.clean(data.access);
        Assert.assertEquals(data.access.creates, 1);
        Assert.assertEquals(data.access.deletes.size(), 1);
        Assert.assertTrue(new JSONArray(Files.readString(data.pool.journal.path())).isEmpty());
    }

    @Test(description = "PERF-STORE-001-M04: المصدر والوجهة مخزنان مختلفان وينظفان بالتتابع")
    public void sourceAndDestinationRemainDistinctAndCleanInOrder() throws Exception {
        var data = new WorkerStoreTestData();
        String token = data.pool.begin("transfer");
        var source = data.pool.borrow(token, 1, data.access);
        var destination = data.pool.borrow(token, 2, data.access);
        Assert.assertNotEquals(source.id(), destination.id());
        var owners = List.copyOf(data.access.stores.keySet());
        data.pool.release(token, data.access);
        data.pool.clean(data.access);
        data.pool.clean(data.access);
        Assert.assertEquals(data.access.deletes, owners);
    }

    @Test(description = "PERF-STORE-001-M06/M12: مستند يملكه مساعد آخر يمنع إرجاع المخزن وحذفه")
    public void separateDocumentOwnerBlocksReuseAndParentDeletionUntilRecovered() throws Exception {
        var data = new WorkerStoreTestData();
        String token = data.pool.begin("stocktaking");
        data.pool.register(token, "store", "12345678-abc");
        data.pool.register(token, "basic-data", "87654321-cba");
        data.pool.borrow(token, 1, data.access);
        var file = data.pending("basic-data", "87654321-cba");
        var failure =
                Assert.expectThrows(
                        IllegalStateException.class, () -> data.pool.release(token, data.access));
        Assert.assertTrue(failure.getMessage().contains("basic-data"));
        Assert.expectThrows(IllegalStateException.class, () -> data.pool.begin("next-class"));
        Assert.expectThrows(IllegalStateException.class, () -> data.pool.clean(data.access));
        Assert.assertTrue(data.access.deletes.isEmpty());
        FixtureJournals.write(file, List.of());
        var resumed =
                new WorkerStorePool(
                        WorkerStoreJournal.load(
                                data.project, data.pool.suffix(), data.pool.scope()));
        resumed.recover(data.access);
        Assert.assertTrue(data.access.stores.isEmpty());
        Assert.assertEquals(data.access.deletes.size(), 1);
    }

    @Test
    public void smokeRetentionReleasesTheBorrowerWithoutDeletingPendingFixtures() throws Exception {
        String previousLevel = System.getProperty(RunCleanupPolicy.LEVEL);
        String previousEnabled = System.getProperty(RunCleanupPolicy.ENABLED);
        try {
            RunCleanupPolicy.install(
                    new org.json.JSONObject().put("level", "Smoke").put("cleanUpTestData", false));
            var data = new WorkerStoreTestData();
            String token = data.pool.begin("stocktaking");
            data.pool.register(token, "store", "12345678-abc");
            data.pool.borrow(token, 1, data.access);
            data.pending("store", "12345678-abc");
            data.pool.release(token, data.access);
            String next = data.pool.begin("next-class");
            data.pool.release(next, data.access);
            Assert.assertTrue(data.access.deletes.isEmpty());
            Assert.assertEquals(data.access.stores.size(), 1);
        } finally {
            restore(RunCleanupPolicy.LEVEL, previousLevel);
            restore(RunCleanupPolicy.ENABLED, previousEnabled);
        }
    }

    private static void restore(String key, String value) {
        if (value == null) System.clearProperty(key);
        else System.setProperty(key, value);
    }

    @Test(description = "PERF-STORE-001-M12: محاولة حفظ غير محسومة تمنع تنظيف مخزنها")
    public void pendingWriteBlocksEvenWhenTheCommittedRecordJournalIsEmpty() throws Exception {
        var data = new WorkerStoreTestData();
        String token = data.pool.begin("sale");
        data.pool.register(token, "sales", "12345678-abc");
        data.pool.borrow(token, 1, data.access);
        FixtureJournals.write(
                WorkerStoreJournal.path(data.project, "sales-attempts", "12345678-abc"),
                List.of(Map.of("name", "uncertain")));
        Assert.expectThrows(
                IllegalStateException.class, () -> data.pool.release(token, data.access));
        Assert.expectThrows(IllegalStateException.class, () -> data.pool.recover(data.access));
        Assert.assertTrue(data.access.deletes.isEmpty());
    }

    @Test(description = "PERF-STORE-001-M13: استرجاع فقد استجابة الإنشاء لا ينشئ مخزنًا مكررًا")
    public void lostCreateResponseKeepsExactOwnerAndNeverRepeatsTheCreate() throws Exception {
        var data = new WorkerStoreTestData();
        data.access.loseCreate = true;
        String token = data.pool.begin("sale");
        Assert.expectThrows(
                IllegalStateException.class, () -> data.pool.borrow(token, 1, data.access));
        Assert.expectThrows(
                IllegalStateException.class, () -> data.pool.borrow(token, 1, data.access));
        Assert.assertEquals(data.access.creates, 1);
        var resumed =
                new WorkerStorePool(
                        WorkerStoreJournal.load(
                                data.project, data.pool.suffix(), data.pool.scope()));
        resumed.recover(data.access);
        Assert.assertEquals(data.access.deletes.size(), 1);
        Assert.assertTrue(data.access.stores.isEmpty());
    }

    @Test(description = "PERF-STORE-001-M14: فقد استجابة الحذف لا يكرر الحذف الذي تم بالفعل")
    public void lostDeleteResponseCanResumeWithoutDeletingTheCommittedRecordTwice()
            throws Exception {
        var data = new WorkerStoreTestData();
        String token = data.pool.begin("sale");
        data.pool.borrow(token, 1, data.access);
        data.pool.release(token, data.access);
        data.access.loseDelete = true;
        Assert.expectThrows(IllegalStateException.class, () -> data.pool.clean(data.access));
        Assert.assertFalse(new JSONArray(Files.readString(data.pool.journal.path())).isEmpty());
        new WorkerStorePool(
                        WorkerStoreJournal.load(
                                data.project, data.pool.suffix(), data.pool.scope()))
                .recover(data.access);
        Assert.assertEquals(data.access.deletes.size(), 1);
    }

    @Test(description = "PERF-STORE-001-M17: اختلاف رصيد الحساب يمنع المشاركة وحذف الحساب")
    public void ledgerDriftRetainsStoreAndItsEvidence() throws Exception {
        var data = new WorkerStoreTestData();
        String token = data.pool.begin("sale");
        data.pool.borrow(token, 1, data.access);
        data.access.drift = true;
        Assert.expectThrows(
                IllegalStateException.class, () -> data.pool.release(token, data.access));
        Assert.expectThrows(IllegalStateException.class, () -> data.pool.recover(data.access));
        Assert.assertTrue(data.access.deletes.isEmpty());
        Assert.assertTrue(
                Files.readString(data.pool.journal.path()).contains("Account balance changed"));
    }

    @Test(description = "PERF-STORE-001-M07/M08: مساران أو تشغيلان لا يستخدمان المخزن نفسه")
    public void differentRunsAndWorkersKeepIndependentStoreOwners() throws Exception {
        var first = new WorkerStoreTestData();
        var second = new WorkerStorePool(first.project, WorkerStoreTestData.scope("run-a", 2));
        var third = new WorkerStorePool(first.project, WorkerStoreTestData.scope("run-b", 1));
        Set<Object> stores = new HashSet<>();
        for (var pool : List.of(first.pool, second, third)) {
            String token = pool.begin("same-class");
            stores.add(pool.borrow(token, 1, first.access).id());
            pool.release(token, first.access);
        }
        Assert.assertEquals(stores.size(), 3);
        first.pool.clean(first.access);
        Assert.assertEquals(first.access.stores.size(), 2);
        second.clean(first.access);
        third.clean(first.access);
        Assert.assertTrue(first.access.stores.isEmpty());
    }

    @Test(
            description =
                    "PERF-STORE-001-M16/M18: لا يحذف المورد قبل انتهاء مستخدمه حتى لو كانت سجلاته"
                            + " فارغة")
    public void activeBorrowerRequiresExplicitCrashRecovery() throws Exception {
        var data = new WorkerStoreTestData();
        String token = data.pool.begin("crashed-class");
        data.pool.borrow(token, 1, data.access);
        Assert.expectThrows(IllegalStateException.class, () -> data.pool.clean(data.access));
        Assert.assertTrue(data.access.deletes.isEmpty());
        new WorkerStorePool(
                        WorkerStoreJournal.load(
                                data.project, data.pool.suffix(), data.pool.scope()))
                .recover(data.access);
        Assert.assertEquals(data.access.deletes.size(), 1);
    }

    @Test(
            description =
                    "PERF-STORE-001-M11: أرقام المخازن ومسارات السجلات غير الصحيحة ترفض قبل"
                            + " الإنشاء")
    public void invalidSlotAndDependencyCannotTriggerExternalWrites() throws Exception {
        var data = new WorkerStoreTestData();
        String token = data.pool.begin("sale");
        Assert.expectThrows(
                IllegalArgumentException.class, () -> data.pool.borrow(token, 0, data.access));
        Assert.expectThrows(
                IllegalArgumentException.class, () -> data.pool.borrow(token, 3, data.access));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> data.pool.register(token, "../foreign", "12345678-abc"));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> data.pool.register(token, "sales", "../../other"));
        Assert.assertEquals(data.access.creates, 0);
    }

    @Test(description = "PERF-STORE-001-M15/M16: رفض نطاق تشغيل آخر أو إصدار استرجاع غير مدعوم")
    public void mismatchedScopeAndFutureSchemaAreRefusedWithoutLosingEvidence() throws Exception {
        var data = new WorkerStoreTestData();
        data.pool.begin("sale");
        var before = Files.readString(data.pool.journal.path());
        Assert.expectThrows(
                IllegalStateException.class,
                () ->
                        WorkerStoreJournal.load(
                                data.project,
                                data.pool.suffix(),
                                WorkerStoreTestData.scope("foreign-run", 1)));
        Assert.assertEquals(Files.readString(data.pool.journal.path()), before);
        var rows = new JSONArray(before);
        rows.getJSONObject(0).getJSONObject("values").put("version", 999);
        Files.writeString(data.pool.journal.path(), rows.toString());
        Assert.expectThrows(
                IllegalStateException.class,
                () -> WorkerStoreJournal.load(data.project, data.pool.suffix(), data.pool.scope()));
        Assert.assertTrue(Files.readString(data.pool.journal.path()).contains("999"));
    }
}
