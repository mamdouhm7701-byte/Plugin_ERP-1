/* شرح الملف: يفتح بيئة HR المسجلة محليًا ويغلق متصفحها، دون تغيير النشاط أو تشغيل اختبارات ERP. */
package HumanResourcesTest;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.BranchProfiles.BranchProfiles;
import Plugin_ERP.BranchProfiles.BranchSessionSelector;
import Plugin_ERP.Drivers.WebDriverFactory;
import Plugin_ERP.System_Modules.HumanResources.HrWorkspace;
import Plugin_ERP.System_Modules.Login.Login.LoginPage;
import Plugin_ERP.Util.PropertyReader;

import org.openqa.selenium.*;
import org.testng.annotations.*;

@Listeners({io.qameta.allure.testng.AllureTestNg.class, Plugin_ERP.Listeners.TestNGListeners.class})
public abstract class HrBaseTest implements Plugin_ERP.Util.RunEnvironmentGate.ProtectedScenario {
    protected WebDriver driver;
    protected String hrWindow;
    protected String selectedHrBranch;

    @BeforeClass(alwaysRun = true)
    public void startHr() {
        PropertyReader.loadProperties();
        Plugin_ERP.Util.Allur.AllureContextNoiseFilter.install();
        try {
            openHrSession();
        } catch (RuntimeException | AssertionError failure) {
            stopHr();
            throw failure;
        }
    }

    private void openHrSession() {
        String ownedBranch = System.getProperty("erp.active.owned.branch", "");
        boolean selected = !ownedBranch.isBlank();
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
        driver = createHrDriver();
        driver.manage().timeouts().pageLoadTimeout(java.time.Duration.ofSeconds(60));
        driver.get(url.replaceAll("/+$", "") + "/#/login");
        if (selected) HrWorkspace.requireOrigin(driver.getCurrentUrl(), url);
        var login = new LoginPage(driver);
        login.Login(user, password);
        login.AssertLoginPageTitle();
        var workspace = new HrWorkspace(driver);
        if (selected) {
            var profile = BranchProfiles.selected().orElseThrow();
            if (!ownedBranch.equals(profile.expected().branchId()))
                throw new IllegalStateException("HR prepared branch identity mismatch");
            BranchSessionSelector.select(driver, profile);
            BranchProfileGuard.capture().verify(driver);
            workspace.enterFrom(url);
            var session = new TestSupport.FixtureSession(driver);
            selectedHrBranch = ownedBranch;
            if (!ownedBranch.equals(java.util.Objects.toString(session.branchId))) {
                if (!profile.name().matches("business-[a-f0-9]{16}"))
                    throw new IllegalStateException("HR requires a verified run-owned branch");
                String branchName = "QA-BUS-" + profile.name().substring("business-".length());
                selectedHrBranch = workspace.selectRunBranch(branchName);
            }
            HrWorkspace.requireOrigin(driver);
            new TestSupport.FixtureSession(driver).requireBranch(selectedHrBranch);
        } else workspace.enter();
        hrWindow = driver.getWindowHandle();
    }

    private WebDriver createHrDriver() {
        try {
            return WebDriverFactory.initDriver();
        } catch (SessionNotCreatedException failure) {
            String execution = PropertyReader.getProperty("ExecutionType");
            if (!("Local".equalsIgnoreCase(execution)
                            || "LocalHeadless".equalsIgnoreCase(execution))
                    || !failure.getMessage().contains("unable to connect to renderer"))
                throw failure;
            Plugin_ERP.Bots.LogUtils.warn(
                    "HR browser renderer did not start; retrying initial session creation once.");
            try {
                return WebDriverFactory.initDriver();
            } catch (RuntimeException second) {
                second.addSuppressed(failure);
                throw second;
            }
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
