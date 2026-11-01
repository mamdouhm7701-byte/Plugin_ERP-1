/* شرح الملف: يخصص سجل بيانات جديدًا لكل حالة HR وينظف بياناتها بعدها. خطوات اختبار الشاشة تظل داخل حالتها، والتجهيز والتنظيف لا يحسبان حالات اختبار. */
package HumanResourcesTest;

import org.testng.annotations.*;

public abstract class HrCaseTest extends HrBaseTest {
    protected HrTestData data;
    private java.util.Set<String> windows;

    @BeforeMethod(alwaysRun = true)
    public void prepareCaseData() throws Exception {
        if (driver == null)
            throw new org.testng.SkipException(
                    "لم يبدأ متصفح HR؛ راجع سبب تعذر الدخول قبل تنفيذ الحالة");
        Plugin_ERP.Util.BrowserSessionHealth.require(driver);
        driver.switchTo().window(hrWindow);
        Plugin_ERP.System_Modules.HumanResources.HrMessages.close(driver);
        if (!driver.getCurrentUrl().contains("#/employees-dashboard"))
            new Plugin_ERP.System_Modules.HumanResources.HrWorkspace(driver)
                    .open("employees-dashboard");
        windows = java.util.Set.copyOf(driver.getWindowHandles());
        if (data == null) data = new HrTestData(driver);
        data.beginScenario();
    }

    @AfterMethod(alwaysRun = true)
    public void cleanupCaseData() throws Exception {
        if (driver != null && Plugin_ERP.Util.BrowserSessionHealth.available(driver)) {
            if (windows != null)
                for (String handle : new java.util.ArrayList<>(driver.getWindowHandles()))
                    if (!windows.contains(handle)) {
                        driver.switchTo().window(handle);
                        driver.close();
                    }
            driver.switchTo().window(hrWindow);
            Plugin_ERP.System_Modules.HumanResources.HrMessages.close(driver);
        }
        if (data != null) {
            data.attachCaseEvidence();
            data.closeScenario();
        }
    }

    @AfterClass(alwaysRun = true)
    public void cleanupStableReferences() throws Exception {
        if (data != null) {
            var owned = data;
            data = null;
            owned.close();
        }
    }
}
