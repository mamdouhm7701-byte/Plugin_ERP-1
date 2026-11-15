/* شرح الملف: يفتح بيئة HR المسجلة محليًا ويغلق متصفحها، دون تغيير النشاط أو تشغيل اختبارات ERP. */
package HumanResourcesTest;

import Plugin_ERP.Drivers.WebDriverFactory;
import Plugin_ERP.System_Modules.HumanResources.HrWorkspace;
import Plugin_ERP.System_Modules.Login.Login.LoginPage;
import Plugin_ERP.Util.PropertyReader;

import org.openqa.selenium.*;
import org.testng.annotations.*;

@Listeners({io.qameta.allure.testng.AllureTestNg.class, Plugin_ERP.Listeners.TestNGListeners.class})
public abstract class HrBaseTest {
    protected WebDriver driver;
    protected String hrWindow;

    @BeforeClass(alwaysRun = true)
    public void startHr() {
        PropertyReader.loadProperties();
        Plugin_ERP.Util.Allur.AllureContextNoiseFilter.install();
        try {
            boolean selected = Boolean.getBoolean("erp.studio.hr");
            String tenant = PropertyReader.getProperty("hr.tenant");
            String user =
                    selected
                            ? PropertyReader.getValidUsername()
                            : PropertyReader.getProperty(tenant + ".Username");
            String password =
                    selected
                            ? PropertyReader.getValidPassword()
                            : PropertyReader.getProperty(tenant + ".Password");
            String url =
                    selected
                            ? PropertyReader.getApplicationUrl()
                            : PropertyReader.getProperty("hr.login.url");
            if (user == null || user.isBlank() || password == null || password.isBlank())
                throw new IllegalStateException("بيانات دخول HR غير مكتملة في الإعدادات المحلية");
            driver = WebDriverFactory.initDriver();
            driver.manage().timeouts().pageLoadTimeout(java.time.Duration.ofSeconds(60));
            driver.get(url.replaceAll("/+$", "") + "/#/login");
            if (selected) HrWorkspace.requireOrigin(driver.getCurrentUrl(), url);
            var login = new LoginPage(driver);
            login.Login(user, password);
            login.AssertLoginPageTitle();
            var workspace = new HrWorkspace(driver);
            if (selected) workspace.enterFrom(url);
            else workspace.enter();
            hrWindow = driver.getWindowHandle();
        } catch (RuntimeException | AssertionError failure) {
            stopHr();
            throw failure;
        }
    }

    @AfterClass(alwaysRun = true)
    public void stopHr() {
        if (driver != null) {
            HrWorkspace.release(driver);
            WebDriverFactory.quitDriver(driver);
            driver = null;
        }
    }
}
