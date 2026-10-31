/* شرح الملف: يتأكد من تجديد نفس النموذج وتجنب تحميل البرنامج مرتين عند فتح شاشة مختلفة. */
package Plugin_ERP.Util;

import org.testng.Assert;
import org.testng.annotations.Test;

public final class NavigationRefreshTest {
    @Test
    public void differentScreenNeedsNoSecondLoad() {
        Assert.assertFalse(
                NavigationRefresh.required("https://erp/#/sales", "https://erp/#/purchase", null));
    }

    @Test
    public void sameScreenAndQueryChangesAreReloaded() {
        Assert.assertTrue(
                NavigationRefresh.required(
                        "https://erp/#/sales?id=1", "https://erp/#/sales?id=2", null));
        Assert.assertTrue(
                NavigationRefresh.required("https://erp/#/sales", "https://erp/#/sales", null));
    }

    @Test
    public void oldBehaviorIsAvailable() {
        Assert.assertTrue(
                NavigationRefresh.required(
                        "https://erp/#/sales", "https://erp/#/purchase", "always"));
    }
}
