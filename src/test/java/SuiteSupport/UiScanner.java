package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import java.nio.file.*;
import java.time.Duration;
import org.json.*;
import org.openqa.selenium.*;

public final class UiScanner {
    private UiScanner() {}

    public static JSONArray capture(WebDriver driver) {
        return new JSONArray(
                (java.util.Collection<?>)
                        ((JavascriptExecutor) driver)
                                .executeScript(
                                        """
            const nodes = [...document.querySelectorAll('body *:not(script,style,svg *,noscript)')];
            return nodes.map(e=>{
              const tag=e.localName;
              let css='', node=e, strategy='position';
              while(node){
                const id=node.id;
                if(id && !/^(?:apexcharts|__BVID|vs[0-9]|.*[0-9]{4})/.test(id) && /^[a-zA-Z_][a-zA-Z0-9_-]{0,70}$/.test(id) &&
                    document.querySelectorAll('#'+CSS.escape(id)).length===1){
                  css='#'+CSS.escape(id)+css;
                  if(node===e) strategy='id';
                  break;
                }
                let i=1;
                for(let p=node.previousElementSibling;p;p=p.previousElementSibling)
                  if(p.localName===node.localName)i++;
                css=CSS.escape(node.localName)+':nth-of-type('+i+')'+css;
                node=node.parentElement;
                if(node)css='>'+css;
              }
              if(strategy==='position'){
                for(const key of ['data-testid','data-test','name','placeholder','aria-label']){
                  const value=e.getAttribute(key);
                  if(!value || value.length>70 || /[0-9]{4}/.test(value))continue;
                  const candidate=CSS.escape(tag)+'['+key+'='+CSS.escape(value)+']';
                  if(document.querySelectorAll(candidate).length===1){
                    css=candidate; strategy=key; break;
                  }
                }
              }
              const matches=document.querySelectorAll(css);
              const attr=k=>e.getAttribute(k);
              return {tag,css,strategy,unique:matches.length===1&&matches[0]===e,count:matches.length,
                controlLabel:e.labels?.[0]?.innerText?.trim().slice(0,60)||null,
                testId:attr('data-testid')||attr('data-test'),ariaLabel:attr('aria-label'),
                type:attr('type'),name:attr('name'),role:attr('role'),placeholder:attr('placeholder'),
                label:['button','label','th'].includes(tag)?e.innerText.trim().slice(0,70):null,
                visible:!!e.getClientRects().length&&e.checkVisibility({opacityProperty:true,visibilityProperty:true}),
                disabled:e.matches(':disabled,[aria-disabled=true]'),readonly:e.matches('[readonly],[aria-readonly=true]'),
                required:e.matches(':required,[aria-required=true]'),expanded:attr('aria-expanded'),
                checked:e.matches('input[type=checkbox],input[type=radio]')?e.checked:null,
                dynamicHint:!!e.closest('[aria-expanded],[aria-live],tbody,[role=dialog],.v-select,.dropdown')};
            });
            """));
    }

    private static JSONArray interactive(WebDriver driver) {
        var all = capture(driver);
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
        report.put("dialog", capture(driver));
        new org.openqa.selenium.interactions.Actions(driver).sendKeys(Keys.ESCAPE).perform();
        Thread.sleep(500);
        report.put("afterEscape", capture(driver));
    }

    static void sales(WebDriver driver, BranchSnapshot current, Path folder) throws Exception {
        var profile = new BranchProfile("scan", current);
        String base = driver.getCurrentUrl().split("#")[0];
        for (String route :
                "invoice/new invoice-list quotation/new sales-order/new underReview/new return-sales/new point-of-sale sales-dashboard sales-reports bulk-invoices"
                        .split(" ")) {
            String url = base + "#/" + route;
            if (driver.findElements(By.cssSelector("a[href$='#/" + route + "']")).isEmpty())
                throw new IllegalStateException(route);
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
            if (!url.equals(driver.getCurrentUrl()))
                throw new IllegalStateException("Redirect " + route);
            var last = capture(driver);
            var report =
                    new JSONObject()
                            .put("route", route)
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
                try {
                    if (!input.isDisplayed() || !input.isEnabled()) {
                        probe.put("status", "inactive");
                        continue;
                    }
                    input.click();
                    Thread.sleep(450);
                    probe.put("opened", interactive(driver));
                    input.sendKeys(Keys.ESCAPE);
                    Thread.sleep(200);
                    probe.put("escaped", interactive(driver));
                    probe.put("status", "sampled");
                } catch (WebDriverException ex) {
                    probe.put("status", ex.getClass().getSimpleName());
                    new org.openqa.selenium.interactions.Actions(driver)
                            .sendKeys(Keys.ESCAPE)
                            .perform();
                }
            }
            report.put("probes", probes);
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
                                    "return Array.from(document.querySelectorAll('h1,h2,h3,h4,.breadcrumb-item'),e=>e.innerText.trim()).filter(Boolean).slice(0,8)"));
            profile.verify(BranchProfileReader.capture(driver, Duration.ofSeconds(15)));
            if (!url.equals(driver.getCurrentUrl())) throw new IllegalStateException(route);
            Files.writeString(folder.resolve(route.replace('/', '-') + ".json"), report.toString());
            System.out.println(route + " " + last.length());
        }
    }
}
