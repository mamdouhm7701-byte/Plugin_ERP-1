/* شرح الملف: فحص شاشات النشاط من القائمة الحية دون حفظ أو تعديل إعدادات. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.LinkedHashSet;
import org.json.*;
import org.openqa.selenium.*;

final class UiCarShowroomScan {
    private UiCarShowroomScan() {}

    private static final java.util.Set<String> PUBLIC_ALREADY_SCANNED =
            java.util.Set.of(
                    "invoice/new",
                    "invoice-list",
                    "quotation/new",
                    "sales-order/new",
                    "underReview/new",
                    "return-sales/new",
                    "point-of-sale",
                    "sales-dashboard",
                    "sales-reports",
                    "bulk-invoices",
                    "purch-invoice-list",
                    "purch-invoice/new",
                    "purchase-dashboard",
                    "purchase-reports",
                    "purchOrder/new",
                    "return-purch/new");

    static void scan(WebDriver driver, BranchSnapshot current, Path folder) throws Exception {
        scan(
                driver,
                current,
                folder,
                java.util.List.of("car-colors", "cars-types", "taxs", "cars"),
                java.util.Set.of(),
                "full");
    }

    static void scanPublicRemainder(WebDriver driver, BranchSnapshot current, Path folder)
            throws Exception {
        scan(
                driver,
                current,
                folder,
                java.util.List.of(
                        "items-reports",
                        "customers-and-suppliers",
                        "accounts-reports",
                        "analytical-reports",
                        "analytical-items-reports",
                        "analytical-customers-and-suppliers",
                        "analytical-accounts-reports"),
                PUBLIC_ALREADY_SCANNED,
                "remainder");
    }

    private static void scan(
            WebDriver driver,
            BranchSnapshot current,
            Path folder,
            java.util.List<String> extras,
            java.util.Set<String> skip,
            String scope)
            throws Exception {
        var profile = new BranchProfile("scan", current);
        String base = driver.getCurrentUrl().split("#")[0];
        var menu = UiScanner.navigation(driver);
        Files.writeString(
                folder.resolve("navigation.meta"), menu.toString(), StandardOpenOption.CREATE_NEW);
        var routes = new LinkedHashSet<String>();
        for (Object value : menu) {
            String hash = ((JSONObject) value).optString("route");
            if ("#/".equals(hash)) routes.add("home");
            else if (hash.matches("#/[a-zA-Z0-9_-]+(?:/[a-zA-Z0-9_-]+)*/?"))
                routes.add(hash.substring(2).replaceFirst("/$", ""));
        }
        routes.addAll(extras);
        var skipped = new JSONArray();
        for (String route : skip) {
            if (routes.remove(route)) skipped.put(route);
        }
        var missing = new JSONArray();
        var direct = new JSONArray();
        var opened = new JSONArray();
        for (String route : routes) {
            opened.put(route);
            try {
                captureRoute(driver, profile, current, folder, base, route, direct);
            } catch (Exception failure) {
                Files.writeString(
                        folder.resolve(fileName(route)),
                        new JSONObject()
                                .put("activity", current.activityType().toString())
                                .put("route", route)
                                .put("utc", java.time.Instant.now().toString())
                                .put("error", failure.getClass().getSimpleName())
                                .put("early", new JSONArray())
                                .put("settled", new JSONArray())
                                .put("probes", new JSONArray())
                                .put("headings", new JSONArray())
                                .toString());
                System.out.println(
                        "Unresolved " + route + " " + failure.getClass().getSimpleName());
            }
        }
        Files.writeString(
                folder.resolve("session.meta"),
                new JSONObject()
                        .put("activity", current.activityType().toString())
                        .put("scope", scope)
                        .put("branchId", current.branchId())
                        .put("routes", opened)
                        .put("missing", missing)
                        .put("direct", direct)
                        .put("skipped", skipped)
                        .toString(),
                StandardOpenOption.CREATE_NEW);
    }

    private static void captureRoute(
            WebDriver driver,
            BranchProfile profile,
            BranchSnapshot current,
            Path folder,
            String base,
            String route,
            JSONArray direct)
            throws Exception {
        String path = "home".equals(route) ? "" : route;
        String url = base + "#/" + path;
        var links =
                "home".equals(route)
                        ? driver.findElements(By.cssSelector("a[href$='#/'],a[href$='#']"))
                        : driver.findElements(
                                By.cssSelector(
                                        "a[href$='#/" + route + "'],a[href$='#/" + route + "/']"));
        boolean menuLink = !links.isEmpty();
        if (!menuLink) {
            direct.put(route);
            System.out.println("No menu link " + route);
        } else if (!"home".equals(route) && links.getFirst().getAttribute("href").endsWith("/"))
            url += "/";
        driver.get(url);
        Thread.sleep(900);
        var first = UiScanner.capture(driver);
        Thread.sleep(1700);
        if (!route.endsWith("/new") && !route.equals("invoice-list") && !"home".equals(route)) {
            driver.navigate().refresh();
            Thread.sleep(6500);
            if (route.endsWith("dashboard")) {
                var chart = By.cssSelector("canvas,.apexcharts-canvas,.highcharts-container");
                try {
                    new org.openqa.selenium.support.ui.WebDriverWait(driver, Duration.ofSeconds(20))
                            .until(
                                    d ->
                                            d.findElements(chart).stream()
                                                    .anyMatch(WebElement::isDisplayed));
                } catch (TimeoutException ignored) {
                    System.out.println("Chart wait " + route);
                }
                Thread.sleep(1500);
            }
        }
        profile.verify(BranchProfileReader.capture(driver, Duration.ofSeconds(15)));
        String landed = driver.getCurrentUrl().replaceFirst("/$", "");
        if (!url.replaceFirst("/$", "").equals(landed)
                && !landed.endsWith("#/" + path)
                && !("home".equals(route) && landed.endsWith("#/")))
            throw new IllegalStateException("Redirect " + route);
        var last = UiScanner.settledCapture(driver);
        var report =
                new JSONObject()
                        .put("activity", current.activityType().toString())
                        .put("route", route)
                        .put("menuLink", menuLink)
                        .put("utc", java.time.Instant.now().toString())
                        .put("early", first)
                        .put("settled", last);
        String action =
                switch (route) {
                    case "invoice-list", "purch-invoice-list" -> "عرض التصفية";
                    case "bulk-invoices" -> "اختر الفترة";
                    case "point-of-sale" -> "الفواتير";
                    default -> route.endsWith("/new") || "home".equals(route) ? "" : "جديد";
                };
        if (!action.isEmpty()) UiScanner.probeDialog(driver, report, action);
        var probes = new JSONArray();
        var inputs = driver.findElements(By.cssSelector("[role=combobox] input"));
        for (int i = 0; i < inputs.size(); i++) {
            var probe = new JSONObject().put("index", i);
            probes.put(probe);
            UiScanner.probeChoices(driver, inputs.get(i), probe, false);
        }
        report.put("probes", probes);
        if (route.endsWith("reports")
                || route.equals("customers-and-suppliers")
                || route.equals("sales-reports")) UiScanner.captureReportTabs(driver, report);
        if (route.endsWith("/new")) UiScanner.probeDialog(driver, report, "إضافة أصناف");
        if (route.endsWith("dashboard") || "home".equals(route)) {
            Thread.sleep(3000);
            report.put("dashboardLate", UiScanner.capture(driver));
            report.put(
                    "chartCount",
                    driver.findElements(
                                    By.cssSelector(
                                            "canvas,.apexcharts-canvas,.highcharts-container"))
                            .size());
        }
        report.put(
                "headings",
                ((JavascriptExecutor) driver)
                        .executeScript(
                                "return"
                                        + " Array.from(document.querySelectorAll('h1,h2,h3,h4,.breadcrumb-item'),e=>e.innerText.trim()).filter(Boolean).slice(0,8)"));
        profile.verify(BranchProfileReader.capture(driver, Duration.ofSeconds(15)));
        Files.writeString(folder.resolve(fileName(route)), report.toString());
        System.out.println(route + " " + last.length());
    }

    private static String fileName(String route) {
        return route.replace('/', '-') + ".json";
    }
}
