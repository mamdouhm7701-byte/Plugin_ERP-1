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
            if (args.length == 1 && "--activity-reports".equals(args[0])) {
                scanActivityReports();
            } else if (args.length == 1 && "--public-remainder".equals(args[0])) {
                scanPublicRemainder();
            } else if (args.length == 1 && "--owned-carshowroom".equals(args[0])) {
                scanOwnedCarShowroom();
            } else if (args.length == 1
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

    private static void scanActivityReports() throws Exception {
        Path profiles = Path.of("config", "branch-profiles");
        for (String name :
                java.util.List.of(
                        "demo-public-reference",
                        "demo-restaurant-itembased",
                        "demo-construction-reference",
                        "demo-concrete-reference",
                        "business-883f9020de0b14a8")) {
            var selected = BranchProfiles.load(name, profiles).orElseThrow();
            System.out.println(
                    "Report inventory " + name + " " + selected.expected().activityType());
            scanReportsWithFallback(selected);
        }
    }

    private static void scanReportsWithFallback(BranchProfile selected) throws Exception {
        try {
            for (int i = 0; i < 2; i++) scanReports(selected);
        } catch (Exception failure) {
            var activity = selected.expected().activityType();
            if (activity == ActivityType.PUBLIC || activity == ActivityType.CAR_SHOWROOM)
                throw failure;
            System.out.println(
                    "Reference scan failed for "
                            + activity
                            + " "
                            + failure.getClass().getSimpleName()
                            + "; creating owned branch");
            scanOwnedReports(activity);
        }
    }

    private static void scanOwnedReports(ActivityType activity) throws Exception {
        Path project = Path.of("").toAbsolutePath().normalize();
        Path evidence =
                project.resolve("target/ui/reports-owned")
                        .resolve(java.util.UUID.randomUUID().toString());
        var request =
                new BusinessRunRequest(
                        activity,
                        DiscountLevel.TRANSACTION,
                        TaxPolicy.NET_BASED,
                        StocktakingMethod.PERIODIC,
                        false);
        var owned = new java.util.concurrent.atomic.AtomicReference<BranchProfile>();
        try {
            var profile = BusinessBranchPreparation.prepare(request, project, evidence, owned::set);
            if (profile.expected().activityType() != activity)
                throw new IllegalStateException("Expected " + activity);
            for (int i = 0; i < 2; i++) scanReports(profile);
        } finally {
            if (owned.get() != null) BusinessBranchCleanup.remove(project, owned.get(), evidence);
        }
    }

    private static void scanReports(BranchProfile selected) throws Exception {
        Path output = Path.of("target/ui/reports", java.util.UUID.randomUUID().toString());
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
            if (current.activityType() != selected.expected().activityType()) {
                Plugin_ERP.BranchProfiles.BranchSessionSelector.select(driver, selected);
                current =
                        Plugin_ERP.BranchProfiles.BranchProfileReader.capture(
                                driver, java.time.Duration.ofSeconds(30));
                selected.verify(current);
            }
            if (selected.expected().activityType() != current.activityType())
                throw new IllegalStateException("Expected " + selected.expected().activityType());
            System.out.println("Activity " + current.activityType());
            Files.createDirectories(output);
            UiReportScan.scan(driver, current, output);
        } finally {
            WebDriverFactory.quitDriver();
        }
    }

    private static void scanPublicRemainder() throws Exception {
        var selected = BranchProfiles.selected().orElseThrow();
        for (int i = 0; i < 2; i++) scan(selected, new String[] {"--public-remainder"}, false);
    }

    private static void scanOwnedCarShowroom() throws Exception {
        Path project = Path.of("").toAbsolutePath().normalize();
        Path evidence =
                project.resolve("target/ui/car-showroom")
                        .resolve(java.util.UUID.randomUUID().toString());
        var request =
                new BusinessRunRequest(
                        ActivityType.CAR_SHOWROOM,
                        DiscountLevel.TRANSACTION,
                        TaxPolicy.NET_BASED,
                        StocktakingMethod.PERIODIC,
                        false);
        var owned = new java.util.concurrent.atomic.AtomicReference<BranchProfile>();
        var profile = BusinessBranchPreparation.prepare(request, project, evidence, owned::set);
        if (profile.expected().activityType() != ActivityType.CAR_SHOWROOM)
            throw new IllegalStateException("Expected car showroom branch");
        Files.writeString(
                evidence.resolve("branch.json"),
                new org.json.JSONObject()
                        .put("profile", profile.name())
                        .put("fingerprint", profile.fingerprint())
                        .put("origin", profile.expected().origin())
                        .put("branchId", profile.expected().branchId())
                        .put("activityType", profile.expected().activityType().code())
                        .put("discountLevel", profile.expected().discountLevel().code())
                        .put("taxPolicy", profile.expected().taxPolicy().code())
                        .put("stocktakingMethod", profile.expected().stocktakingMethod().code())
                        .put("cleanup", "preserved")
                        .put("keptForFollowUp", true)
                        .toString(2),
                StandardOpenOption.CREATE_NEW);
        System.out.println("Kept branch " + profile.name() + " " + profile.expected().branchId());
        for (int i = 0; i < 2; i++) scan(profile, new String[0], false);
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

            if (selected.expected().activityType() == ActivityType.CONCRETE
                    || selected.expected().activityType() == ActivityType.CAR_SHOWROOM) {
                Plugin_ERP.BranchProfiles.BranchSessionSelector.select(driver, selected);
                current =
                        Plugin_ERP.BranchProfiles.BranchProfileReader.capture(
                                driver, java.time.Duration.ofSeconds(30));
                selected.verify(current);
                if (selected.expected().activityType() != current.activityType())
                    throw new IllegalStateException(
                            "Expected " + selected.expected().activityType());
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
                if (current.activityType() == ActivityType.CAR_SHOWROOM)
                    UiCarShowroomScan.scan(driver, current, output);
                else UiScanner.sales(driver, current, output, listsOnly);
            } else if (args.length == 1 && "--public-remainder".equals(args[0])) {
                Files.createDirectories(output);
                if (current.activityType() != ActivityType.PUBLIC)
                    throw new IllegalStateException("Expected Public");
                UiCarShowroomScan.scanPublicRemainder(driver, current, output);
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
