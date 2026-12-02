package CostCalculationV2;

import Plugin_ERP.Drivers.WebDriverFactory;
import Plugin_ERP.BranchProfiles.BranchProfileReader;
import java.net.URI;
import java.time.Duration;
import java.util.Objects;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class CostV2Session {
    public static final String ORIGIN = SuiteSupport.CostV2Target.origin();
    private CostV2Session() {}
    public static void requireVersion() throws java.io.IOException {
            if(SuiteSupport.CostV2Target.preparation())return;
            java.nio.file.Path proof = java.nio.file.Path.of(System.getProperty("costv2.version.evidence",
                    "CostCalculationV2/evidence/version-confirmation.json"));
            if (!java.nio.file.Files.isRegularFile(proof))
                throw new org.testng.SkipException("BLOCKED: active V2 version evidence is required before cost transactions");
            var version = new org.json.JSONObject(java.nio.file.Files.readString(proof));
            if (!version.optBoolean("confirmedActive")
                    || !CostCalculationV2.CostV2Session.ORIGIN.equals(version.optString("origin"))
                    || !"New Cost Calculation V2".equals(version.optString("engine"))
                    || version.optString("basis").isBlank())
                throw new org.testng.SkipException("BLOCKED: V2 activation is not confirmed for the authorized target");
        }
    public static WebDriver open() {
        Plugin_ERP.Util.RunEnvironmentGate.current().beforeScenario();
        String configured = Plugin_ERP.Util.PropertyReader.getApplicationUrl().replaceAll("/+$", "");
        if (!ORIGIN.equals(configured))
            throw new IllegalStateException("Cost V2 requires its authorized target in the existing runtime configuration");
        System.setProperty("video.enabled", "false");
        WebDriver driver=WebDriverFactory.initDriver();
        try {
            driver.manage().window().setSize(new Dimension(1920,1080));
            var wait=new WebDriverWait(driver,Duration.ofSeconds(90));
            // Cold loading the ERP login bundle can exceed the normal movement-navigation timeout.
            var timeouts = driver.manage().timeouts();
            Duration movementTimeout = timeouts.getPageLoadTimeout();
            try {
                timeouts.pageLoadTimeout(Duration.ofSeconds(180));
                driver.get(ORIGIN+"/#/login");
            } catch (TimeoutException slowLogin) {
                if (driver.findElements(By.id("login-email")).stream().noneMatch(WebElement::isDisplayed))
                    throw slowLogin;
            } finally {
                timeouts.pageLoadTimeout(movementTimeout);
            }
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("login-email")));
            URI uri=URI.create(driver.getCurrentUrl());
            if (!ORIGIN.equals(uri.getScheme()+"://"+uri.getRawAuthority()))
                throw new IllegalStateException("Unexpected login origin");
            driver.findElement(By.id("login-email")).sendKeys(
                    Objects.requireNonNull(System.getenv("ERP_TEST_USER") != null ? System.getenv("ERP_TEST_USER")
                            : Plugin_ERP.Util.PropertyReader.getValidUsername()));
            driver.findElement(By.cssSelector("input[type=password]")).sendKeys(
                    Objects.requireNonNull(System.getenv("ERP_TEST_PASS") != null ? System.getenv("ERP_TEST_PASS")
                            : Plugin_ERP.Util.PropertyReader.getValidPassword()));
            driver.findElement(By.xpath("//button[contains(normalize-space(),'تسجيل الدخول')]")).click();
            BranchProfileReader.capture(driver,Duration.ofSeconds(90));
            return driver;
        } catch(RuntimeException|Error failure) {
            try { WebDriverFactory.quitDriver(driver); }
            catch(RuntimeException closeFailure) { failure.addSuppressed(closeFailure); }
            throw failure;
        }
    }

    public static void requireAutomaticPostingDisabled(WebDriver driver) {
        Object enabled = Plugin_ERP.Util.VueComponentAccess.execute(driver,
                "return erpVue.root()?.$store?.getters['app/currentBranch']?.enableAutomaticPosting;");
        if (!Boolean.FALSE.equals(enabled))
            throw new org.testng.SkipException("BLOCKED: isolated cost branch must explicitly disable automatic accounting posting");
    }
}
