package StoreTest;

import Plugin_ERP.System_Modules.Login.StoreModel.TransferAcceptancePage;
import Plugin_ERP.Tests.LoginTest.BaseTest;
import Plugin_ERP.Util.DisplayedTableRow;
import TestSupport.DisplayedRowAssertions;
import TestSupport.WorkflowEntity;
import io.qameta.allure.Story;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.Test;

/** Read-only acceptance coverage using transfers saved by the existing native workflow. */
public final class TransferAcceptanceCoverageTest extends BaseTest {
    private StoreTestData data;
    private TransferWorkflow workflow;
    private StoreTestData.Record item, target, control;
    private List<BigDecimal> balances;
    private final Map<Object, Map<String, Object>> savedValues = new java.util.LinkedHashMap<>();

    private TransferAcceptancePage prepared() {
        if (target == null) {
            data = new StoreTestData(driver);
            data.beginScenario();
            item = data.item(1);
            var from = data.store(1);
            var to = data.store(2);
            workflow = new TransferWorkflow(driver, new WorkflowEntity(item.id(), item.name()));
            workflow.transfer(
                    new WorkflowEntity(from.id(), from.name()),
                    new WorkflowEntity(to.id(), to.name()),
                    "3");
            target = workflow.savedTransfer();
            workflow.transfer(
                    new WorkflowEntity(from.id(), from.name()),
                    new WorkflowEntity(to.id(), to.name()),
                    "1");
            control = workflow.savedTransfer();
            Assert.assertNotEquals(code(target), code(control));
            for (var record : List.of(target, control))
                savedValues.put(record.id(), data.read(record));
            balances = currentBalances();
        }
        Assert.assertNotNull(control, "Owned acceptance controls were not prepared completely");
        return new TransferAcceptancePage(driver);
    }

    private String code(StoreTestData.Record record) {
        return data.read(record).get("code").toString();
    }

    private List<BigDecimal> currentBalances() {
        return List.of(
                new BigDecimal(data.balance(item, 1).toString()),
                new BigDecimal(data.balance(item, 2).toString()));
    }

    private void unchanged() {
        Assert.assertEquals(
                currentBalances(), balances, "Read-only acceptance must preserve stock");
        for (var record : List.of(target, control)) {
            var saved = data.read(record);
            Assert.assertEquals(saved.get("notes"), record.name());
            Assert.assertEquals(saved.get("storeId"), data.store(1).id());
            Assert.assertEquals(saved.get("destinationStoreId"), data.store(2).id());
            for (String field : List.of("storageTransferStatus", "lines", "total", "net"))
                Assert.assertEquals(
                        saved.get(field),
                        savedValues.get(record.id()).get(field),
                        "Read-only acceptance changed saved field: " + field);
        }
    }

    private void visibleTarget() {
        Map<String, String> row = DisplayedTableRow.findByText(driver, "الكود", code(target));
        DisplayedRowAssertions.text(row, data.store(1).name(), "من مخزن");
        DisplayedRowAssertions.text(row, data.store(2).name(), "الي مخزن");
    }

    @Test
    @Story("البحث بكود التحويل في نظام الموافقات يعرض سند التجربة وحده ومخزنيه الصحيحين")
    public void codeFilterShowsOnlyOwnedTransferWithCorrectStores() {
        var search = prepared().openList();
        search.search(code(target));
        search.waitForCodes(Set.of(code(target)));
        visibleTarget();
        unchanged();
    }

    @Test
    @Story("كود غير موجود يمسح نتيجة التحويل السابقة من نظام الموافقات")
    public void missingCodeRemovesPreviouslyVisibleTransfer() {
        var search = prepared().openList();
        search.search(code(target));
        search.waitForCodes(Set.of(code(target)));
        search.search("999999999999");
        search.waitForCodes(Set.of());
        unchanged();
    }

    @Test
    @Story("مسح كود البحث يعيد سندي التحويل المملوكين دون تغيير رصيد المخازن")
    public void clearingCodeRestoresBothOwnedTransfers() {
        var search = prepared().openList();
        search.search("999999999999");
        search.waitForCodes(Set.of());
        search.search("");
        search.waitForOwnedCodes(Set.of(code(target), code(control)));
        visibleTarget();
        unchanged();
    }

    @Test
    @Story("تصفية مخزن المصدر تعرض سندي التجربة دون تغيير الأرصدة")
    public void sourceStoreFilterShowsOwnedTransfersFromThatStore() {
        var page = prepared();
        page.openList();
        page.filterBySourceStore(data.store(1).name());
        new Plugin_ERP.System_Modules.Login.StoreModel.WarehouseCodeSearchPage(
                        driver, "ItemTransactions-StorageTransfer/storage-transfer-acceptance")
                .waitForOwnedCodes(Set.of(code(target), code(control)));
        visibleTarget();
        unchanged();
    }

    @Test
    @Story("تصفية مخزن آخر غير وجهة التحويل تخفي سندي التجربة دون تغيير الأرصدة")
    public void unrelatedDestinationStoreFilterHidesOwnedTransfers() {
        var page = prepared();
        page.openList();
        page.filterByDestinationStore(data.store(1).name());
        new Plugin_ERP.System_Modules.Login.StoreModel.WarehouseCodeSearchPage(
                        driver, "ItemTransactions-StorageTransfer/storage-transfer-acceptance")
                .waitForCodes(Set.of());
        unchanged();
    }

    @Test
    @Story("معاينة سند التحويل تعرض كوده للقراءة وملاحظاته ومخزنيه دون تغيير بياناته")
    public void ownedPreviewMatchesSavedIdentityNotesAndStores() {
        var page = prepared();
        page.openOwnedPreview(target.id(), code(target));
        Assert.assertTrue(page.codeIsReadOnly());
        Assert.assertEquals(page.notes(), target.name());
        Assert.assertTrue(page.storeSelected("من مخزن", data.store(1).name()));
        Assert.assertTrue(page.storeSelected("الي مخزن", data.store(2).name()));
        unchanged();
    }

    @AfterClass(alwaysRun = true)
    public void cleanupOwnedTransfersBeforeTheirItemsAndStores() {
        if (workflow != null) workflow.close();
        if (data != null) data.close();
    }
}
