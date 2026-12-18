/* شرح الملف: تشغيل فحص واجهات المبيعات في النشاط العام.
 */
package SuiteSupport;

import Plugin_ERP.Drivers.WebDriverFactory;
import Plugin_ERP.System_Modules.Login.Login.LoginPage;
import Plugin_ERP.Util.PropertyReader;
import java.nio.file.*;

public final class UiScanCommand {
    private UiScanCommand() {}

    public static void main(String[] args) throws Exception {

        Path output = Path.of("target/ui/sales", java.util.UUID.randomUUID().toString());
        System.out.println(output);
        if (!"Demo".equals(PropertyReader.getProperty("Tenant"))
                || !"Cloud".equals(PropertyReader.getProperty("Environment"))
                || !"demo-public-reference".equals(System.getProperty("branch.profile")))
            throw new IllegalStateException("Expected Cloud Demo public profile");
        try (var channel =
                        java.nio.channels.FileChannel.open(
                                Path.of("target/erp-live-run.lock"),
                                StandardOpenOption.CREATE,
                                StandardOpenOption.WRITE);
                var lease = channel.tryLock()) {
            if (lease == null) throw new IllegalStateException("ERP busy");
            var driver = WebDriverFactory.initDriver();
            try {
                driver.get(PropertyReader.getApplicationUrl().replaceAll("/+$", "") + "/#/login");
                var login = new LoginPage(driver);
                login.Login(PropertyReader.getValidUsername(), PropertyReader.getValidPassword());
                login.AssertLoginPageTitle();
                var selected = Plugin_ERP.BranchProfiles.BranchProfiles.selected();

                var current =
                        Plugin_ERP.BranchProfiles.BranchProfileReader.capture(
                                driver, java.time.Duration.ofSeconds(30));
                if (!current.origin().equals(selected.orElseThrow().expected().origin()))
                    throw new IllegalStateException("Origin mismatch");
                System.out.println("Activity " + current.activityType());
                if (!"PUBLIC".equals(String.valueOf(current.activityType())))
                    throw new IllegalStateException("Expected Public");
                Files.createDirectories(output);
                UiScanner.sales(driver, current, output);
            } finally {
                WebDriverFactory.quitDriver();
            }
        }
    }
}
