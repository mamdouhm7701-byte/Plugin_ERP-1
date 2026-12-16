/* شرح الملف: يفعّل موافقة التحويل على فرع التجربة المملوك فقط، ثم يقبل سندًا ويرفض آخر ويتحقق من الحالة والأرصدة. */
package StoreTest;

import Plugin_ERP.System_Modules.Login.StoreModel.TransferAcceptancePage;
import Plugin_ERP.Tests.LoginTest.BaseTest;
import TestSupport.OwnedBranchOptions;
import TestSupport.WorkflowEntity;
import io.qameta.allure.Story;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.Test;

public final class TransferAcceptanceDecisionTest extends BaseTest {
    private StoreTestData data;
    private TransferWorkflow workflow;
    private OwnedBranchOptions options;
    private StoreTestData.Record item, accepted, rejected;
    private BigDecimal sourceBefore, destinationBefore;

    private TransferAcceptancePage prepared() throws Exception {
        if (accepted == null) {
            var profile =
                    Plugin_ERP.BranchProfiles.BranchProfileScope.currentOrSelected().orElseThrow();
            Assert.assertTrue(
                    profile.name().matches("business-[a-f0-9]{16}"),
                    "Transfer decisions require a fresh Business run branch");
            boolean enabled =
                    Boolean.TRUE.equals(
                            Plugin_ERP.Util.VueComponentAccess.execute(
                                    driver,
                                    "return erpVue.root().$store.getters['app/currentBranch'].enableStorageTransferAcceptance===true;"));
            if (!enabled)
                options =
                        new OwnedBranchOptions(
                                driver, Map.of("enableStorageTransferAcceptance", true));
            data = new StoreTestData(driver);
            data.beginScenario();
            item = data.item(1);
            var from = data.store(1);
            var to = data.store(2);
            sourceBefore = new BigDecimal(data.balance(item, 1).toString());
            destinationBefore = new BigDecimal(data.balance(item, 2).toString());
            workflow = new TransferWorkflow(driver, new WorkflowEntity(item.id(), item.name()));
            workflow.transfer(
                    new WorkflowEntity(from.id(), from.name()),
                    new WorkflowEntity(to.id(), to.name()),
                    "3");
            accepted = workflow.savedTransfer();
            Assert.assertEquals(data.read(accepted).get("storageTransferStatus"), "Pending");
            workflow.transfer(
                    new WorkflowEntity(from.id(), from.name()),
                    new WorkflowEntity(to.id(), to.name()),
                    "1");
            rejected = workflow.savedTransfer();
            Assert.assertEquals(data.read(rejected).get("storageTransferStatus"), "Pending");
        }
        return new TransferAcceptancePage(driver);
    }

    @Test
    @Story("قبول سند التحويل المملوك يغيّر حالته إلى مقبول وينقل الكمية إلى مخزن الوجهة")
    public void acceptingOwnedPendingTransferMovesStockToDestination() throws Exception {
        var page = prepared();
        page.openOwnedPreview(accepted.id(), data.read(accepted).get("code").toString());
        Assert.assertTrue(
                page.decide(accepted.name(), true), "Native accept control was unavailable");
        page.awaitDecisionCompletion();
        Assert.assertEquals(data.read(accepted).get("storageTransferStatus"), "Accepted");
        Assert.assertEquals(
                new BigDecimal(data.balance(item, 1).toString())
                        .compareTo(sourceBefore.subtract(new BigDecimal("3"))),
                0);
        Assert.assertEquals(
                new BigDecimal(data.balance(item, 2).toString())
                        .compareTo(destinationBefore.add(new BigDecimal("3"))),
                0);
    }

    @Test
    @Story("تصفية الحالة قيد الانتظار تعرض سند التحويل المملوك قبل اتخاذ القرار")
    public void pendingStatusFilterShowsOwnedTransferBeforeDecision() throws Exception {
        var page = prepared();
        var search = page.openList();
        page.filterByStatus("pending");
        search.search(data.read(rejected).get("code").toString());
        search.waitForCodes(Set.of(data.read(rejected).get("code").toString()));
        Assert.assertEquals(data.read(rejected).get("storageTransferStatus"), "Pending");
    }

    @Test
    @Story("رفض سند التحويل المملوك يغيّر حالته إلى مرفوض ويبقي أرصدة المخزنين دون نقل الكمية")
    public void rejectingOwnedPendingTransferKeepsOriginalStoreBalances() throws Exception {
        var page = prepared();
        var source = new BigDecimal(data.balance(item, 1).toString());
        var destination = new BigDecimal(data.balance(item, 2).toString());
        page.openOwnedPreview(rejected.id(), data.read(rejected).get("code").toString());
        Assert.assertTrue(
                page.decide(rejected.name(), false), "Native reject control was unavailable");
        page.awaitDecisionCompletion();
        Assert.assertEquals(data.read(rejected).get("storageTransferStatus"), "Rejected");
        Assert.assertEquals(new BigDecimal(data.balance(item, 1).toString()).compareTo(source), 0);
        Assert.assertEquals(
                new BigDecimal(data.balance(item, 2).toString()).compareTo(destination), 0);
        if (accepted != null
                && "Accepted".equals(data.read(accepted).get("storageTransferStatus"))) {
            Assert.assertEquals(
                    new BigDecimal(data.balance(item, 2).toString())
                            .compareTo(destinationBefore.add(new BigDecimal("3"))),
                    0);
        }
    }

    @AfterClass(alwaysRun = true)
    public void restoreOwnedAcceptanceFlagAndCleanupTransfers() throws Exception {
        try {
            if (workflow != null) workflow.close();
            if (data != null) data.close();
        } finally {
            if (options != null) options.close();
        }
    }
}
