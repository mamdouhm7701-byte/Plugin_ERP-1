/* شرح الملف: حصر أدلة التقارير وتبويباتها حسب النشاط دون استعراض أو حفظ. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import java.nio.file.*;
import java.util.LinkedHashSet;
import org.json.*;
import org.openqa.selenium.*;

final class UiReportScan {
    private UiReportScan() {}

    private static final String[] CATALOGUES = {
        "sales-reports",
        "purchase-reports",
        "items-reports",
        "customers-and-suppliers",
        "accounts-reports",
        "concrete-reports",
        "analytical-reports",
        "analytical-items-reports",
        "analytical-customers-and-suppliers",
        "analytical-accounts-reports",
        "analytical-concrete-reports"
    };

    static void scan(WebDriver driver, BranchSnapshot current, Path folder) throws Exception {
        var profile = new BranchProfile("scan", current);
        String base = driver.getCurrentUrl().split("#")[0];
        var menu = UiScanner.navigation(driver);
        Files.writeString(
                folder.resolve("navigation.meta"), menu.toString(), StandardOpenOption.CREATE_NEW);
        var routes = new LinkedHashSet<String>(java.util.List.of(CATALOGUES));
        for (Object value : menu) {
            String hash = ((JSONObject) value).optString("route");
            if (hash.matches("#/[a-zA-Z0-9_-]+(?:/[a-zA-Z0-9_-]+)*/?")
                    && (hash.contains("report") || hash.contains("customers-and-suppliers")))
                routes.add(hash.substring(2).replaceFirst("/$", ""));
        }
        var missing = new JSONArray();
        var opened = new JSONArray();
        for (String route : routes) {
            opened.put(route);
            try {
                captureCatalogue(driver, profile, current, folder, base, route, missing, menu);
            } catch (Exception failure) {
                Files.writeString(
                        folder.resolve(route.replace('/', '-') + ".json"),
                        new JSONObject()
                                .put("activity", current.activityType().toString())
                                .put("route", route)
                                .put("utc", java.time.Instant.now().toString())
                                .put("error", failure.getClass().getSimpleName())
                                .put("reportTabs", new JSONArray())
                                .toString());
                System.out.println(
                        "Unresolved " + route + " " + failure.getClass().getSimpleName());
            }
        }
        Files.writeString(
                folder.resolve("session.meta"),
                new JSONObject()
                        .put("activity", current.activityType().toString())
                        .put("scope", "reports")
                        .put("branchId", current.branchId())
                        .put("discount", current.discountLevel().toString())
                        .put("tax", current.taxPolicy().toString())
                        .put("inventory", current.stocktakingMethod().toString())
                        .put("routes", opened)
                        .put("missing", missing)
                        .toString(),
                StandardOpenOption.CREATE_NEW);
    }

    private static void captureCatalogue(
            WebDriver driver,
            BranchProfile profile,
            BranchSnapshot current,
            Path folder,
            String base,
            String route,
            JSONArray missing,
            JSONArray menu)
            throws Exception {
        String url = base + "#/" + route;
        var links =
                driver.findElements(
                        By.cssSelector("a[href$='#/" + route + "'],a[href$='#/" + route + "/']"));
        boolean menuLink = !links.isEmpty();
        String menuLabel = menuLabel(menu, route);
        if (!menuLink) {
            missing.put(route);
            System.out.println("No menu link " + route);
        } else if (links.getFirst().getAttribute("href").endsWith("/")) url += "/";
        driver.get(url);
        Thread.sleep(900);
        Thread.sleep(1700);
        driver.navigate().refresh();
        Thread.sleep(6500);
        profile.verify(BranchProfileReader.capture(driver, java.time.Duration.ofSeconds(15)));
        String landed = driver.getCurrentUrl();
        boolean redirected =
                !landed.replaceFirst("/$", "").contains("#/" + route)
                        && !landed.replaceFirst("/$", "").endsWith("#/" + route + "/");
        var report =
                new JSONObject()
                        .put("activity", current.activityType().toString())
                        .put("route", route)
                        .put("menuLink", menuLink)
                        .put("menuLabel", menuLabel)
                        .put("landed", landed.replaceFirst("^[^#]*", ""))
                        .put("redirected", redirected)
                        .put("utc", java.time.Instant.now().toString())
                        .put("form", compactForm(driver));
        captureTabs(driver, report);
        profile.verify(BranchProfileReader.capture(driver, java.time.Duration.ofSeconds(15)));
        Files.writeString(folder.resolve(route.replace('/', '-') + ".json"), report.toString());
        System.out.println(
                route
                        + " tabs="
                        + report.getJSONArray("reportTabs").length()
                        + (redirected ? " redirected" : ""));
    }

    private static void captureTabs(WebDriver driver, JSONObject report)
            throws InterruptedException {
        var selector = By.cssSelector("li.nav-item-report");
        var tabs = new JSONArray();
        report.put("reportTabs", tabs);
        int count = driver.findElements(selector).size();
        for (int i = 0; i < count; i++) {
            var options = driver.findElements(selector);
            if (options.size() != count) break;
            var option = options.get(i);
            if (!option.isDisplayed() || !option.isEnabled()) continue;
            var tab = new JSONObject().put("title", option.getText().trim()).put("index", i);
            tabs.put(tab);
            try {
                option.click();
                Thread.sleep(850);
                tab.put("form", compactForm(driver));
            } catch (ElementClickInterceptedException | StaleElementReferenceException ex) {
                tab.put("error", ex.getClass().getSimpleName());
            }
        }
    }

    private static JSONObject compactForm(WebDriver driver) {
        Object raw =
                ((JavascriptExecutor) driver)
                        .executeScript(
                                """
                                const vis = e => !!(e && e.getClientRects().length);
                                const text = e => (e.innerText || e.textContent || '').trim().replace(/\\s+/g, ' ');
                                const root = document.querySelector('.content-body') || document.body;
                                const uniq = values => [...new Set(values.filter(Boolean))];
                                return {
                                  headings: uniq([...document.querySelectorAll('h1,h2,h3,h4,.breadcrumb-item')].map(text)).slice(0, 8),
                                  buttons: uniq([...root.querySelectorAll('button')].filter(vis).map(text)),
                                  labels: uniq([...root.querySelectorAll('label,.col-form-label')].filter(vis).map(text)).slice(0, 40),
                                  comboboxes: [...root.querySelectorAll('[role=combobox]')].filter(vis).length
                                };
                                """);
        return new JSONObject((java.util.Map<?, ?>) raw);
    }

    private static String menuLabel(JSONArray menu, String route) {
        for (Object value : menu) {
            var link = (JSONObject) value;
            String hash = link.optString("route").replaceFirst("/$", "");
            if (hash.equals("#/" + route) || hash.equals("#/" + route + "/"))
                return link.optString("label");
        }
        return "";
    }
}
