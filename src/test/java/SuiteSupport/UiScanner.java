package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import java.nio.file.*;
import java.time.Duration;
import org.json.*;
import org.openqa.selenium.*;

public final class UiScanner {
    private UiScanner() {}

    public static void checkpoint(WebDriver driver, String screen, String state) {
        String run = System.getenv("ERP_UI_SCAN");
        if (run == null || !run.matches("[a-f0-9-]{36}")) return;
        try {
            var folder = Files.createDirectories(Path.of("target/ui/archive", run));
            var snapshot = BranchProfileReader.capture(driver, Duration.ofSeconds(10));
            var report =
                    new JSONObject()
                            .put("screen", screen)
                            .put("state", state)
                            .put("session", run)
                            .put(
                                    "environment",
                                    Plugin_ERP.Util.PropertyReader.getProperty("Environment"))
                            .put("time", java.time.Instant.now().toString())
                            .put("activity", snapshot.activityType())
                            .put("branch", snapshot.branchId())
                            .put("inventory", snapshot.stocktakingMethod())
                            .put("discount", snapshot.discountLevel())
                            .put("tax", snapshot.taxPolicy())
                            .put(
                                    "permissions",
                                    System.getenv().getOrDefault("ERP_UI_ROLE", "unknown"))
                            .put(
                                    "version",
                                    System.getenv().getOrDefault("ERP_UI_VERSION", "unknown"))
                            .put("elements", settledCapture(driver));
            Files.writeString(
                    folder.resolve(java.util.UUID.randomUUID() + ".json"),
                    report.toString(),
                    StandardOpenOption.CREATE_NEW);
        } catch (Exception failure) {
            System.err.println("UI capture failed at " + state + " " + failure.getClass());
        }
    }

    public static JSONArray capture(WebDriver driver) {
        return UiElementCapture.capture(driver);
    }

    private static JSONArray settledCapture(WebDriver driver) {
        new org.openqa.selenium.support.ui.WebDriverWait(driver, Duration.ofSeconds(15))
                .ignoring(StaleElementReferenceException.class)
                .until(
                        d ->
                                d
                                        .findElements(
                                                By.cssSelector(
                                                        ".b-overlay,.b-table-busy-slot,table[aria-busy=true],#loading-bg,.loading-bg"))
                                        .stream()
                                        .noneMatch(WebElement::isDisplayed));
        return capture(driver);
    }

    private static JSONArray interactive(WebDriver driver) {
        var all = settledCapture(driver);
        var result = new JSONArray();
        for (Object value : all) {
            var e = (JSONObject) value;
            if (e.optBoolean("visible")
                    && (e.has("expanded")
                            || "option".equals(e.optString("role"))
                            || "listbox".equals(e.optString("role")))) result.put(e);
        }
        return result;
    }

    private static void probeChoices(
            WebDriver driver, WebElement input, JSONObject probe, boolean searchByName) {
        try {
            var box = input.findElement(By.xpath("ancestor::*[@role='combobox'][1]"));
            if (!box.isDisplayed()
                    || !box.findElements(
                                    By.xpath(
                                            "ancestor-or-self::*[@inert or @aria-disabled='true' or"
                                                    + " contains(@class,'vs--disabled')]"))
                            .isEmpty()
                    || !input.isEnabled()) {
                probe.put("status", "inactive");
                return;
            }
            var wait =
                    new org.openqa.selenium.support.ui.WebDriverWait(driver, Duration.ofSeconds(3));
            if (searchByName
                    && !input.findElements(By.xpath("ancestor::*[@id='autosuggest']")).isEmpty()
                    && input.isDisplayed()
                    && "".equals(input.getDomProperty("value"))) {
                input.click();
                try {
                    input.sendKeys("QA");
                    try {
                        wait.until(d -> "true".equals(box.getDomAttribute("aria-expanded")));
                    } catch (TimeoutException noSuggestions) {
                        probe.put("queryTimeout", true);
                    }
                    probe.put("opened", interactive(driver));
                    probe.put(
                            "expandedWithQuery",
                            "true".equals(box.getDomAttribute("aria-expanded")));
                } finally {
                    input.sendKeys(Keys.ESCAPE);
                    input.clear();
                    wait.until(d -> "".equals(input.getDomProperty("value")));
                }
                probe.put("escaped", interactive(driver));
                probe.put(
                        "status",
                        probe.optBoolean("queryTimeout") ? "query-no-popup" : "query-sampled");
                return;
            }
            if (!input.isDisplayed() || input.getRect().width < 2) box.click();
            else input.click();
            wait.until(d -> "true".equals(box.getDomAttribute("aria-expanded")));
            var listId = input.getDomAttribute("aria-controls");
            if (listId != null && !listId.isBlank()) {
                wait.until(
                        d ->
                                d.findElements(By.id(listId)).stream()
                                        .anyMatch(
                                                list ->
                                                        list.isDisplayed()
                                                                && !"true"
                                                                        .equals(
                                                                                list
                                                                                        .getDomAttribute(
                                                                                                "aria-busy"))
                                                                && !list.findElements(
                                                                                By.cssSelector(
                                                                                        "[role=option],.vs__no-options"))
                                                                        .isEmpty()));
                probe.put(
                        "optionCount",
                        driver
                                .findElement(By.id(listId))
                                .findElements(By.cssSelector("[role=option]"))
                                .stream()
                                .filter(WebElement::isDisplayed)
                                .count());
            }
            probe.put("opened", interactive(driver));
            new org.openqa.selenium.interactions.Actions(driver).sendKeys(Keys.ESCAPE).perform();
            wait.until(d -> "false".equals(box.getDomAttribute("aria-expanded")));
            probe.put("escaped", interactive(driver));
            probe.put("status", "sampled");
        } catch (WebDriverException ex) {
            probe.put("status", ex.getClass().getSimpleName());
            new org.openqa.selenium.interactions.Actions(driver).sendKeys(Keys.ESCAPE).perform();
        }
    }

    private static void probeDialog(WebDriver driver, JSONObject report, String action)
            throws InterruptedException {
        var buttons =
                driver.findElements(By.xpath("//button[normalize-space(.)='" + action + "']"));
        report.put("action", action).put("actionMatches", buttons.size());
        if (buttons.size() != 1
                || !buttons.getFirst().isDisplayed()
                || !buttons.getFirst().isEnabled()) return;
        buttons.getFirst().click();
        Thread.sleep(950);
        report.put("dialog", settledCapture(driver));
        new org.openqa.selenium.interactions.Actions(driver).sendKeys(Keys.ESCAPE).perform();
        Thread.sleep(500);
        report.put("afterEscape", settledCapture(driver));
    }

    private static void captureReportTabs(WebDriver driver, JSONObject report)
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
                tab.put("elements", settledCapture(driver));
            } catch (ElementClickInterceptedException | StaleElementReferenceException ex) {
                tab.put("error", ex.getClass().getSimpleName());
            }
        }
    }

    static JSONArray navigation(WebDriver driver) {
        Object evidence = ActivityScreenInventory.capture(driver).get("evidence");
        return new JSONObject((java.util.Map<?, ?>) evidence).getJSONArray("navigationLinks");
    }

    static void sales(WebDriver driver, BranchSnapshot current, Path folder, boolean listsOnly)
            throws Exception {
        sales(driver, current, folder, listsOnly, false);
    }

    static void sales(
            WebDriver driver, BranchSnapshot current, Path folder, boolean listsOnly, boolean block)
            throws Exception {
        var profile = new BranchProfile("scan", current);
        String base = driver.getCurrentUrl().split("#")[0];
        boolean concrete = current.activityType() == BranchPolicies.ActivityType.CONCRETE;
        String routes =
                "invoice/new invoice-list quotation/new sales-order/new underReview/new"
                        + " return-sales/new point-of-sale sales-dashboard sales-reports bulk-invoices";
        if (concrete) {
            String lists =
                    "cars drivers orders storage-transfer damage-adjustment inventory"
                            + " shortage-adjustment overflow-adjustment";
            routes =
                    listsOnly
                            ? lists
                            : routes
                                    + " concrete-sales-invoice/new concrete-under-review/new"
                                    + " reservations/new concrete-exchange-order/new"
                                    + " concrete-dashboard projects cementTypes castingTypes"
                                    + " maxTemperature exchange-order/new addition-order/new"
                                    + " manufacturing-order/new concrete-reports"
                                    + " analytical-concrete-reports "
                                    + lists;
            var menu = navigation(driver);
            Files.writeString(
                    folder.resolve("navigation.meta"),
                    menu.toString(),
                    StandardOpenOption.CREATE_NEW);
            if (block) {
                var before =
                        new JSONArray(Files.readString(folder.resolve("before-navigation.meta")));
                var previous = new java.util.HashSet<String>();
                for (Object value : before) previous.add(((JSONObject) value).getString("route"));
                var paths = new java.util.LinkedHashSet<>(java.util.List.of(routes.split(" ")));
                paths.addAll(
                        java.util.List.of(
                                "Items",
                                "items-category",
                                "price-list",
                                "exchange-destinations",
                                "warehouses",
                                "items-reports",
                                "analytical-items-reports",
                                "post-vouchers",
                                "customers-and-suppliers"));
                for (Object value : menu) {
                    var link = (JSONObject) value;
                    String route = link.getString("route");
                    if ((!previous.contains(route)
                                    || route.toLowerCase(java.util.Locale.ROOT).contains("block")
                                    || link.optString("label").contains("بلوك"))
                            && route.matches("#/[a-zA-Z0-9_-]+(?:/[a-zA-Z0-9_-]+)*/?"))
                        paths.add(route.substring(2).replaceFirst("/$", ""));
                }
                routes = String.join(" ", paths);
            }
        }
        var missing = new JSONArray();
        for (String route : routes.split(" ")) {
            String url = base + "#/" + route;
            var links =
                    driver.findElements(
                            By.cssSelector(
                                    "a[href$='#/" + route + "'],a[href$='#/" + route + "/']"));
            if (links.isEmpty()) {
                if (!concrete) throw new IllegalStateException(route);
                profile.verify(BranchProfileReader.capture(driver, Duration.ofSeconds(15)));
                missing.put(route);
                System.out.println("No menu link " + route);
                continue;
            }
            if (links.getFirst().getAttribute("href").endsWith("/")) url += "/";
            driver.get(url);
            Thread.sleep(900);
            var first = capture(driver);
            Thread.sleep(1700);
            if (!route.endsWith("/new") && !route.equals("invoice-list")) {
                driver.navigate().refresh();
                Thread.sleep(6500);
                if (route.equals("sales-dashboard")) {
                    var chart = By.cssSelector("canvas,.apexcharts-canvas,.highcharts-container");
                    new org.openqa.selenium.support.ui.WebDriverWait(driver, Duration.ofSeconds(45))
                            .until(
                                    d ->
                                            d.findElements(chart).stream()
                                                    .anyMatch(WebElement::isDisplayed));
                    Thread.sleep(1500);
                }
            }
            profile.verify(BranchProfileReader.capture(driver, Duration.ofSeconds(15)));
            if (!url.replaceFirst("/$", "").equals(driver.getCurrentUrl().replaceFirst("/$", "")))
                throw new IllegalStateException("Redirect " + route);
            if (block
                    && !new Plugin_ERP.System_Modules.Login.Coverage.ConcreteBlockSystemPage(driver)
                            .storedFlag())
                throw new IllegalStateException("Block lost at " + route);
            var last = settledCapture(driver);
            var report =
                    new JSONObject()
                            .put("activity", current.activityType().toString())
                            .put("route", route)
                            .put("blockEnabled", block ? Boolean.TRUE : null)
                            .put("utc", java.time.Instant.now().toString())
                            .put("early", first)
                            .put("settled", last);

            String action =
                    switch (route) {
                        case "invoice-list" -> "عرض التصفية";
                        case "bulk-invoices" -> "اختر الفترة";
                        case "point-of-sale" -> "الفواتير";
                        default -> "";
                    };
            if (!action.isEmpty()) probeDialog(driver, report, action);
            var probes = new JSONArray();
            var boxes = By.cssSelector("[role=combobox] input");
            var inputs = driver.findElements(boxes);
            for (int i = 0; i < inputs.size(); i++) {
                var input = inputs.get(i);
                var probe = new JSONObject().put("index", i);
                probes.put(probe);
                probeChoices(driver, input, probe, block && route.equals("point-of-sale"));
            }
            report.put("probes", probes);
            if (route.endsWith("concrete-reports")
                    || block
                            && (route.endsWith("-reports")
                                    || route.equals("customers-and-suppliers")))
                captureReportTabs(driver, report);
            if (block
                    && (route.equals("concrete-sales-invoice/new")
                            || route.equals("concrete-under-review/new"))) {
                var source = new JSONObject();
                probeDialog(
                        driver,
                        source,
                        Plugin_ERP.System_Modules.Login.Coverage.ConcreteBlockSystemPage
                                .EXCHANGE_BUTTON);
                report.put("sourceMatches", source.getInt("actionMatches"));
                if (source.has("dialog")) {
                    report.put("exchangeSource", source.getJSONArray("dialog"));
                    report.put("afterExchangeSource", source.getJSONArray("afterEscape"));
                }
            }
            if (route.endsWith("/new")) probeDialog(driver, report, "إضافة أصناف");
            if (route.equals("sales-dashboard")) {
                Thread.sleep(3000);
                report.put("dashboardLate", capture(driver));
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
            if (!url.replaceFirst("/$", "").equals(driver.getCurrentUrl().replaceFirst("/$", "")))
                throw new IllegalStateException(route);
            Files.writeString(folder.resolve(route.replace('/', '-') + ".json"), report.toString());
            System.out.println(route + " " + last.length());
        }
        if (concrete) {
            Files.writeString(
                    folder.resolve("session.meta"),
                    new JSONObject()
                            .put("activity", current.activityType().toString())
                            .put("scope", block ? "block" : listsOnly ? "lists" : "full")
                            .put("routes", new JSONArray(routes.split(" ")))
                            .put("missing", missing)
                            .toString(),
                    StandardOpenOption.CREATE_NEW);
        }
    }
}
