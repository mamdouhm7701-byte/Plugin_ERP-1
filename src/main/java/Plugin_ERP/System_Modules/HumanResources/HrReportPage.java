/* شرح الملف: يختار تقرير HR وفلاتره من الواجهة ويفتح التقرير الحقيقي، ويقرأ خلاياه الظاهرة لمراجعة بياناتها. يحمي تقارير الموظف من الطباعة بلا الموظف المحدد ويغلق نافذة التقرير فقط. */
package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.*;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class HrReportPage implements AutoCloseable {
    public enum Report {
        EMPLOYEES("employees"),
        PAYROLL("employeePayroll"),
        EARNINGS("benefits"),
        DEDUCTIONS("deductions"),
        ADVANCES("advancedPayments"),
        EMPLOYEE_DATA("employeesData"),
        RESIDENCE("employeesResidence"),
        VACATIONS("employeesVacations"),
        SALARY_TOTALS("salariesTotal");
        public final String key;

        Report(String key) {
            this.key = key;
        }
    }

    private final WebDriver driver;
    private final WebDriverWait wait;
    private String main, report;

    public HrReportPage(WebDriver driver) {
        this.driver = driver;
        wait = new WebDriverWait(driver, Duration.ofSeconds(45));
    }

    public void open(Report report) {
        new HrWorkspace(driver).open("employees-reports");
        String label = new HrTablePage(driver).label(report.key);
        By reportLink =
                By.xpath(
                        "//li[contains(@class,'nav-item-report')][normalize-space(.)="
                                + Plugin_ERP.System_Modules.Login.Coverage.ScreenPage.literal(label)
                                + "]");
        wait.ignoring(StaleElementReferenceException.class)
                .ignoring(ElementClickInterceptedException.class)
                .until(
                        d -> {
                            var link = ExpectedConditions.elementToBeClickable(reportLink).apply(d);
                            if (link == null) return false;
                            link.click();
                            return true;
                        });
        VueComponentAccess.executeAsync(
                driver,
                "const done=arguments[arguments.length-1];erpVue.root().$nextTick(()=>done(true));");
        wait.withMessage("نموذج التقرير المختار لم يظهر")
                .until(
                        d ->
                                d.findElements(By.cssSelector(".card-title")).stream()
                                        .filter(WebElement::isDisplayed)
                                        .anyMatch(e -> e.getText().strip().equals(label)));
    }

    private void clickText(String label) {
        By locator =
                By.xpath(
                        "//button[normalize-space(.)="
                                + Plugin_ERP.System_Modules.Login.Coverage.ScreenPage.literal(label)
                                + "]");
        wait.ignoring(StaleElementReferenceException.class)
                .ignoring(ElementClickInterceptedException.class)
                .until(
                        d -> {
                            var button = d.findElement(locator);
                            if (!button.isDisplayed() || !button.isEnabled()) return false;
                            ((JavascriptExecutor) d)
                                    .executeScript(
                                            "arguments[0].scrollIntoView({block:'center',behavior:'instant'})",
                                            button);
                            button.click();
                            return true;
                        });
    }

    public void choose(String key, String value) {
        new HrFormFields(driver).choose(key, value, FormInteractions.OptionMatch.CODE_SEGMENT);
    }

    public void date(String key, String isoDate) {
        new HrFormFields(driver).type(key, isoDate);
    }

    public void check(String key, boolean selected) {
        String title = new HrTablePage(driver).label(key);
        var label =
                wait.until(
                        d ->
                                d
                                        .findElements(
                                                By.xpath(
                                                        "//*[self::label or self::legend][normalize-space(.)="
                                                                + Plugin_ERP.System_Modules.Login
                                                                        .Coverage.ScreenPage
                                                                        .literal(title)
                                                                + "]"))
                                        .stream()
                                        .filter(WebElement::isDisplayed)
                                        .findFirst()
                                        .orElse(null));
        var input = label.findElement(By.xpath("following-sibling::*[1]//input[@type='checkbox']"));
        if (input.isSelected() == selected) return;
        if (!input.isEnabled()) throw new AssertionError("اختيار التقرير غير متاح: " + title);
        ((JavascriptExecutor) driver)
                .executeScript(
                        "arguments[0].scrollIntoView({block:'center',behavior:'instant'});arguments[0].focus();",
                        input);
        if (!input.equals(driver.switchTo().activeElement()))
            throw new AssertionError("تعذر الوصول إلى اختيار التقرير: " + title);
        new org.openqa.selenium.interactions.Actions(driver).sendKeys(Keys.SPACE).perform();
        wait.withMessage("اختيار التقرير لم يحتفظ بقيمته: " + title)
                .until(d -> input.isSelected() == selected);
    }

    public void show(Object employeeId, String mode) {
        openReport(
                employeeId == null ? Map.of() : Map.of("employeeId", employeeId),
                () -> clickText(new HrTablePage(driver).label(mode == null ? "review" : mode)));
    }

    void showTransaction(Map<String, Object> expected, Runnable print) {
        if (expected.isEmpty()
                || !Set.of("id", "vacationRequestId", "employeeId", "Type", "fromMonth", "fromYear")
                        .containsAll(expected.keySet()))
            throw new IllegalArgumentException("محددات طباعة حركة HR غير معروفة");
        openReport(expected, print);
    }

    private void openReport(Map<String, Object> expected, Runnable print) {
        main = driver.getWindowHandle();
        Set<String> before = Set.copyOf(driver.getWindowHandles());
        VueComponentAccess.execute(
                driver,
                """
           window.__hrReportScopeActive=true;window.__hrReportExpected=arguments[0];window.__hrReportRequest=null;
           if(!window.__hrOriginalReportOpen){
             window.__hrOriginalReportOpen=window.open;
             window.open=function(address,...rest){
               const url=new URL(String(address),location.href),q=url.searchParams.get('q');
               if(window.__hrReportScopeActive&&url.searchParams.has('reportName')&&q){
                 const parameters=JSON.parse(new TextDecoder().decode(Uint8Array.from(atob(q),c=>c.charCodeAt(0))));
                 if(Object.entries(window.__hrReportExpected||{}).some(([key,value])=>String(parameters[key])!==String(value)))
                   throw Error('Refusing HR report outside selected test record');
                 window.__hrReportScopeActive=false;window.__hrReportRequest={reportName:url.searchParams.get('reportName'),
                   employeeId:parameters.employeeId??null,year:parameters.year??parameters.fromYear??null,
                   month:parameters.month??parameters.fromMonth??null};
                 window.__hrReportRequest.filters=Object.fromEntries(
                   ['id','vacationRequestId','Type','employeeId','managementId','departmentId','divisionId','jobId','vacationId','isSuspended','fromDate','toDate','fromHireDate','toHireDate','fromResidenceDate','toResidenceDate','fromMonth','toMonth','fromYear','toYear','year']
                   .filter(k=>Object.prototype.hasOwnProperty.call(parameters,k)).map(k=>[k,parameters[k]]));
               }
               return window.__hrOriginalReportOpen.call(this,address,...rest);
             };
           }
           """,
                expected);
        print.run();
        report =
                wait.withMessage("لم تفتح نافذة تقرير HR المطلوب")
                        .until(
                                d -> {
                                    var created =
                                            d.getWindowHandles().stream()
                                                    .filter(h -> !before.contains(h))
                                                    .toList();
                                    if (created.size() > 1)
                                        throw new IllegalStateException(
                                                "فُتحت عدة نوافذ للتقرير؛ لن نختار عشوائيًا");
                                    return created.isEmpty() ? null : created.getFirst();
                                });
        driver.switchTo().window(report);
        io.qameta.allure.Allure.addAttachment(
                "اختيارات التقرير",
                "application/json",
                org.json.simple.JSONValue.toJSONString(requestedFilters()),
                ".json");
        new Plugin_ERP.Bots.WaitActions(driver).waitForReportReady(60);
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> requestedFilters() {
        String current = driver.getWindowHandle();
        try {
            driver.switchTo().window(main);
            return (Map<String, Object>)
                    Plugin_ERP.Util.VueComponentAccess.execute(
                            driver, "return window.__hrReportRequest?.filters||{}");
        } finally {
            driver.switchTo().window(current);
        }
    }

    @SuppressWarnings("unchecked")
    public List<PrintedInvoiceAssertions.Cell> cells() {
        Object raw =
                ((JavascriptExecutor) driver)
                        .executeScript(
                                """
           return [...document.querySelectorAll('.e-reportviewer-paragrap,.e-reportviewer-paragrap *')]
           .filter(e=>e.children.length===0&&e.getClientRects().length&&e.innerText.trim())
           .map(e=>{const r=e.getBoundingClientRect();return {text:e.innerText.trim(),x:r.x,y:r.y,width:r.width,height:r.height,
             page:e.closest('[id*="_pageDiv"],[id*="_pageContainer"]')?.id||'document'};});
           """);
        if (!(raw instanceof List<?> values) || values.isEmpty())
            throw new AssertionError("تقرير HR لم يعرض خلايا بيانات قابلة للمراجعة");
        io.qameta.allure.Allure.addAttachment(
                "بيانات التقرير الظاهرة للمراجعة",
                "application/json",
                org.json.simple.JSONValue.toJSONString(values),
                ".json");
        return values.stream()
                .map(v -> (Map<String, Object>) v)
                .map(
                        v ->
                                new PrintedInvoiceAssertions.Cell(
                                        v.get("text").toString(),
                                        number(v, "x"),
                                        number(v, "y"),
                                        number(v, "width"),
                                        number(v, "height"),
                                        v.get("page").toString()))
                .toList();
    }

    private double number(Map<String, Object> value, String key) {
        return ((Number) value.get(key)).doubleValue();
    }

    @Override
    public void close() {
        if (report != null && driver.getWindowHandles().contains(report)) {
            driver.switchTo().window(report);
            driver.close();
        }
        if (main != null && driver.getWindowHandles().contains(main))
            driver.switchTo().window(main);
        if (main != null && driver.getWindowHandles().contains(main))
            VueComponentAccess.execute(
                    driver, "window.__hrReportScopeActive=false;window.__hrReportExpected=null");
        report = null;
        main = null;
    }
}
