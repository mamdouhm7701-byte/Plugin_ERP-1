/* شرح الملف: تشغيل فحص واجهات المبيعات حسب النشاط المحدد.
 */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.Drivers.WebDriverFactory;
import Plugin_ERP.System_Modules.Login.Login.LoginPage;
import Plugin_ERP.Util.PropertyReader;
import java.nio.file.*;

public final class UiScanCommand {
    private UiScanCommand() {}

    public static void main(String[] args) throws Exception {

        if (!"Demo".equals(PropertyReader.getProperty("Tenant"))
                || !"Cloud".equals(PropertyReader.getProperty("Environment"))
                || !"demo-public-reference".equals(System.getProperty("branch.profile")))
            throw new IllegalStateException("Expected Cloud Demo scanner profile");
        try (var channel =
                        java.nio.channels.FileChannel.open(
                                Path.of("target/erp-live-run.lock"),
                                StandardOpenOption.CREATE,
                                StandardOpenOption.WRITE);
                var lease = channel.tryLock()) {
            if (lease == null) throw new IllegalStateException("ERP busy");
            var reference = BranchProfiles.selected().orElseThrow();
            if (args.length == 1
                    && java.util.Set.of(
                                    "--owned-concrete",
                                    "--owned-concrete-lists",
                                    "--owned-concrete-block")
                            .contains(args[0])) {
                scanOwnedConcrete(args[0].endsWith("-lists"), args[0].endsWith("-block"));
            } else {
                scan(reference, args, false);
            }
        }
    }

    private static void scanOwnedConcrete(boolean listsOnly, boolean block) throws Exception {
        Path project = Path.of("").toAbsolutePath().normalize();
        Path evidence =
                project.resolve("target/ui/concrete")
                        .resolve(java.util.UUID.randomUUID().toString());
        var request =
                new BusinessRunRequest(
                        ActivityType.CONCRETE,
                        DiscountLevel.TRANSACTION,
                        TaxPolicy.NET_BASED,
                        StocktakingMethod.PERIODIC,
                        false);
        var owned = new java.util.concurrent.atomic.AtomicReference<BranchProfile>();
        try {
            var profile = BusinessBranchPreparation.prepare(request, project, evidence, owned::set);
            if (profile.expected().activityType() != ActivityType.CONCRETE)
                throw new IllegalStateException("Expected concrete branch");
            String previous = System.getProperty("branch.profile");
            try {
                if (block) System.setProperty("branch.profile", profile.name());
                for (int i = 0; i < 2; i++)
                    scan(profile, block ? new String[] {"--block"} : new String[0], listsOnly);
            } finally {
                System.setProperty("branch.profile", previous);
            }
        } finally {
            if (owned.get() != null) BusinessBranchCleanup.remove(project, owned.get(), evidence);
        }
    }

    private static void scan(BranchProfile selected, String[] args, boolean listsOnly)
            throws Exception {
        Path output = Path.of("target/ui/sales", java.util.UUID.randomUUID().toString());
        System.out.println(output);
        var driver = WebDriverFactory.initDriver();
        try {
            driver.get(PropertyReader.getApplicationUrl().replaceAll("/+$", "") + "/#/login");
            var login = new LoginPage(driver);
            login.Login(PropertyReader.getValidUsername(), PropertyReader.getValidPassword());
            login.AssertLoginPageTitle();

            var current =
                    Plugin_ERP.BranchProfiles.BranchProfileReader.capture(
                            driver, java.time.Duration.ofSeconds(30));
            if (!current.origin().equals(selected.expected().origin()))
                throw new IllegalStateException("Origin mismatch");

            if (selected.expected().activityType() == ActivityType.CONCRETE) {
                Plugin_ERP.BranchProfiles.BranchSessionSelector.select(driver, selected);
                current =
                        Plugin_ERP.BranchProfiles.BranchProfileReader.capture(
                                driver, java.time.Duration.ofSeconds(30));
                selected.verify(current);
                if (!"CONCRETE".equals(String.valueOf(current.activityType())))
                    throw new IllegalStateException("Expected Concrete");
            } else if (!"PUBLIC".equals(String.valueOf(current.activityType())))
                throw new IllegalStateException("Expected Public");
            System.out.println("Activity " + current.activityType());
            if (args.length == 1
                    && "--block".equals(args[0])
                    && selected.name().startsWith("business-")) {
                Files.createDirectories(output);
                try (var scope = BranchProfileScope.bind(selected)) {
                    var page =
                            new Plugin_ERP.System_Modules.Login.Coverage.ConcreteBlockSystemPage(
                                    driver);
                    if (page.storedFlag())
                        throw new IllegalStateException("Expected initial block flag off");
                    Files.writeString(
                            output.resolve("before-navigation.meta"),
                            UiScanner.navigation(driver).toString());
                    try (var settings =
                            new TestSupport.OwnedBranchOptions(
                                    driver, java.util.Map.of("enableBlockSystem", true))) {
                        if (!page.storedFlag()
                                || !Boolean.TRUE.equals(page.branchForm().get("enableBlockSystem"))
                                || !page.branchCheckboxVisible()
                                || !page.branchCheckboxChecked())
                            throw new IllegalStateException(
                                    "Block flag not confirmed on the owned branch");
                        System.out.println("Block enabled and checkbox verified");
                        driver.get(
                                PropertyReader.getApplicationUrl().replaceAll("/+$", "") + "/#/");
                        new org.openqa.selenium.support.ui.WebDriverWait(
                                        driver, java.time.Duration.ofSeconds(30))
                                .until(
                                        d ->
                                                !d.findElements(
                                                                org.openqa.selenium.By.cssSelector(
                                                                        "a[href*='#/invoice-list']"))
                                                        .isEmpty());
                        UiScanner.sales(driver, current, output, false, true);
                    }
                    if (page.storedFlag()) throw new IllegalStateException("Block not restored");
                    System.out.println("Block restored");
                }
            } else if (args.length == 0) {
                Files.createDirectories(output);
                UiScanner.sales(driver, current, output, listsOnly);
            } else {
                scanRoutes(driver, current, Path.of(args[0]));
            }
        } finally {
            WebDriverFactory.quitDriver();
        }
    }

    private static void scanRoutes(
            org.openqa.selenium.WebDriver driver,
            Plugin_ERP.BranchProfiles.BranchSnapshot current,
            Path plan)
            throws Exception {
        var routes = new org.json.JSONArray(Files.readString(plan));
        var pinned = new Plugin_ERP.BranchProfiles.BranchProfile("scan", current);
        var wait =
                new org.openqa.selenium.support.ui.WebDriverWait(
                        driver, java.time.Duration.ofSeconds(30));
        String base = driver.getCurrentUrl().split("#", 2)[0];
        for (int i = 0; i < routes.length(); i++) {
            var item = routes.getJSONObject(i);
            String route = item.getString("route");
            if (!route.matches("[a-zA-Z0-9_-]+(/[a-zA-Z0-9_-]+)*"))
                throw new IllegalArgumentException("Invalid module route");
            var link = org.openqa.selenium.By.cssSelector("a[href$='#/" + route + "']");
            wait.until(d -> !d.findElements(link).isEmpty());
            String url = base + "#/" + route;
            driver.get(url);
            var ready = org.openqa.selenium.By.cssSelector(item.getString("ready"));
            wait.until(
                    d ->
                            url.equals(d.getCurrentUrl())
                                    && d.findElements(ready).size() == 1
                                    && d.findElement(ready).isDisplayed());
            pinned.verify(
                    Plugin_ERP.BranchProfiles.BranchProfileReader.capture(
                            driver, java.time.Duration.ofSeconds(15)));
            UiScanner.checkpoint(driver, route, "ready");
        }
    }
}
