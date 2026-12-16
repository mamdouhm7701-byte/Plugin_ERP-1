/* شرح الملف: يثبت أن بطاقة المطبخ المملوكة تُعرَّف بالكود واسم الصنف معًا. */
package Plugin_ERP.System_Modules.Login.Coverage;

import org.testng.Assert;
import org.testng.annotations.Test;

public final class KitchenOrdersBoardContractTest {
    @Test
    public void ownedCardRequiresBothInvoiceCodeAndItemName() {
        String xpath = KitchenOrdersBoardPage.cardXpath("15", "QA-SP-owned");
        Assert.assertTrue(xpath.contains("# 15"));
        Assert.assertTrue(xpath.contains("QA-SP-owned"));
        Assert.assertFalse(xpath.contains("CloseAllCompletedKitchenTransaction"));
    }

    @Test
    public void ownedTableBadgeRequiresTheExactOwnedTableCode() {
        String xpath = KitchenOrdersBoardPage.tableXpath("7");
        Assert.assertTrue(xpath.contains("# 7"));
        Assert.assertFalse(xpath.contains("CloseAllCompletedKitchenTransaction"));
    }

    @Test
    public void ownedNotesRequireTheExactOwnedMarker() {
        String xpath = KitchenOrdersBoardPage.notesXpath("QA-SP-owned");
        Assert.assertTrue(xpath.contains("QA-SP-owned"));
        Assert.assertFalse(xpath.contains("CloseAllCompletedKitchenTransaction"));
    }
}
