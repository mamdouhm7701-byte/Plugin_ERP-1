/* شرح الملف: يختار التقرير وفلاتره من الشاشة، ويفتح نسخته المعروضة لقراءة بياناتها، ثم يغلق نافذة التقرير ويرجع لنفس الشاشة. */
package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.Bots.WaitActions;
import Plugin_ERP.Util.PrintedInvoiceAssertions;
import Plugin_ERP.Util.VueComponentAccess;

import io.qameta.allure.Step;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.*;

public final class ReportCataloguePage implements AutoCloseable {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final WebDriverWait ready;
    private String main;
    private final Set<String> opened = new HashSet<>();
    private final Map<String, String> choices = new LinkedHashMap<>();

    public ReportCataloguePage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
        ready = new WebDriverWait(driver, Duration.ofSeconds(30));
    }

    @Step("فتح تقرير {reportLabel} من شاشة {catalogueTitle}")
    public void open(String route, String catalogueTitle, String reportLabel, String reportKey) {
        choices.clear();
        screen.open(route, catalogueTitle);
        screen.click(
                By.xpath(
                        "//li[contains(@class,'nav-item-report')][normalize-space(.)="
                                + ScreenPage.literal(reportLabel)
                                + "]"));
        ready.withMessage("لم يظهر نموذج التقرير المختار: " + reportLabel)
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        VueComponentAccess.execute(
                                                d,
                                                "const"
                                                    + " vm=erpVue.root().$router.currentRoute.matched.at(-1).instances.default;return"
                                                    + " vm.selectedReport===arguments[0]",
                                                reportKey)));
    }

    @Step("اختيار {label} في التقرير: {value}")
    public void choose(String label, String value) {
        screen.choose(label, value);
        VueComponentAccess.executeAsync(
                driver,
                "const done=arguments[arguments.length-1];erpVue.root().$nextTick(()=>done(true))");
        awaitChoice(label, value);
        choices.put(label, value);
    }

    private String awaitChoice(String label, String value) {
        return ready.ignoring(StaleElementReferenceException.class)
                .withMessage("فلتر التقرير لم يحتفظ بالقيمة المختارة: " + label + " = " + value)
                .until(
                        d -> {
                            var texts =
                                    d
                                            .findElements(
                                                    By.xpath(
                                                            "//*[self::label or"
                                                                + " self::legend][normalize-space(.)="
                                                                    + ScreenPage.literal(label)
                                                                    + "]/following::input[contains(@class,'vs__search')][1]"))
                                            .stream()
                                            .filter(WebElement::isDisplayed)
                                            .flatMap(
                                                    input ->
                                                            input
                                                                    .findElement(
                                                                            By.xpath(
                                                                                    "ancestor::div[contains(concat('"
                                                                                        + " ',normalize-space(@class),'"
                                                                                        + " '),'"
                                                                                        + " v-select"
                                                                                        + " ')][1]"))
                                                                    .findElements(
                                                                            By.cssSelector(
                                                                                    ".vs__selected"))
                                                                    .stream())
                                            .filter(WebElement::isDisplayed)
                                            .map(WebElement::getText)
                                            .filter(text -> text.contains(value))
                                            .toList();
                            if (texts.size() > 1)
                                throw new AssertionError("فلتر التقرير ملتبس: " + label);
                            return texts.isEmpty() ? null : texts.getFirst();
                        });
    }

    @Step("تحديد كود المستند المطلوب في التقرير: {code}")
    public void code(String code) {
        screen.field("code", code);
    }

    @Step("عرض التقرير باستخدام زر {button}")
    public void show(String button) {
        if (main != null) throw new IllegalStateException("أغلق التقرير الحالي قبل فتح تقرير آخر");
        Map<String, String> displayed = new LinkedHashMap<>();
        choices.forEach((label, value) -> displayed.put(label, awaitChoice(label, value)));
        io.qameta.allure.Allure.addAttachment(
                "الفلاتر الظاهرة لحظة عرض التقرير",
                "application/json",
                org.json.simple.JSONValue.toJSONString(displayed),
                ".json");
        main = driver.getWindowHandle();
        Set<String> before = new HashSet<>(driver.getWindowHandles());
        screen.click(button);
        String window =
                ready.withMessage("لم تفتح نافذة التقرير بعد الضغط على " + button)
                        .until(
                                d -> {
                                    var created = new HashSet<>(d.getWindowHandles());
                                    created.removeAll(before);
                                    opened.addAll(created);
                                    if (created.size() > 1)
                                        throw new IllegalStateException(
                                                "فتح التقرير أكثر من نافذة؛ لا يمكن اختيار واحدة"
                                                        + " عشوائيًا");
                                    return created.isEmpty() ? null : created.iterator().next();
                                });
        driver.switchTo().window(window);
        io.qameta.allure.Allure.addAttachment(
                "اختيارات التقرير المرسلة دون بيانات الدخول",
                "application/json",
                org.json.simple.JSONValue.toJSONString(requestedFilters()),
                ".json");
        new WaitActions(driver).waitForReportReady(60);
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> requestedFilters() {
        if (main == null || !opened.contains(driver.getWindowHandle()))
            throw new IllegalStateException("افتح نافذة التقرير قبل قراءة اختياراته");
        return (Map<String, Object>)
                VueComponentAccess.execute(
                        driver,
                        """
                        const u=new URL(location.href),q=u.searchParams.get('q');
                        if(!q)return {reportName:u.searchParams.get('reportName'),parameterKeys:[]};
                        const p=JSON.parse(new TextDecoder().decode(Uint8Array.from(atob(q),c=>c.charCodeAt(0))));
                        const allowed=['branchId','branchIds','dealerId','dealerIds','customerId','customerIds',
                          'supplierId','supplierIds','agentId','expenseId','incomeId','paymentMethodId','storeId',
                          'itemId','accountId','code','fromCode','toCode','fromDate','toDate','dateFrom','dateTo',
                          'groupBy','isDetailed','isTotal'];
                        const shape=v=>({kind:v===null?'null':Array.isArray(v)?'array':typeof v,
                          keys:v&&typeof v==='object'&&!Array.isArray(v)?Object.keys(v):[],
                          identity:v&&typeof v==='object'&&!Array.isArray(v)?Object.fromEntries(
                            ['id','value','key','dealerId','customerId','supplierId'].filter(k=>Object.hasOwn(v,k))
                              .filter(k=>v[k]==null||['string','number','boolean'].includes(typeof v[k]))
                              .map(k=>[k,v[k]])):null});
                        return {reportName:u.searchParams.get('reportName'),parameterKeys:Object.keys(p),
                          filterShapes:Object.fromEntries(allowed.filter(k=>Object.hasOwn(p,k)).map(k=>[k,shape(p[k])])),
                          filters:Object.fromEntries(allowed.filter(k=>Object.hasOwn(p,k)).map(k=>[k,p[k]])
                            .filter(([k,v])=>v==null||['string','number','boolean'].includes(typeof v)||
                              Array.isArray(v)&&v.every(x=>['string','number','boolean'].includes(typeof x))))};
                        """);
    }

    @Step("قراءة صفوف التقرير وأعمدته وأرقامه الظاهرة للمراجعة")
    public List<PrintedInvoiceAssertions.Cell> cells() {
        if (main == null || !opened.contains(driver.getWindowHandle()))
            throw new IllegalStateException("افتح نافذة التقرير قبل قراءة بياناته");
        var result = PrintedInvoiceAssertions.readCells(driver);
        if (result.isEmpty())
            throw new AssertionError("التقرير لم يعرض خلايا بيانات قابلة للمراجعة");
        return result;
    }

    @Step("الانتقال إلى صفحة التقرير رقم {number} والتحقق من رقمها في التذييل")
    public void goToPage(int number) {
        if (number < 1) throw new IllegalArgumentException("رقم الصفحة يبدأ من 1");
        cells();
        var input =
                ready.until(
                        org.openqa.selenium.support.ui.ExpectedConditions.elementToBeClickable(
                                By.cssSelector(
                                        "input#container_toolbar_gotopage[aria-label='Page"
                                                + " Number']")));
        input.sendKeys(Keys.chord(Keys.CONTROL, "a"), Integer.toString(number), Keys.ENTER);
        ready.withMessage("لم يعرض التقرير الصفحة المطلوبة: " + number)
                .until(
                        d ->
                                Plugin_ERP.Util.ReportPageFooter.currentPage(
                                                        PrintedInvoiceAssertions.readCells(d))
                                                .orElse(-1)
                                        == number);
    }

    @Step("البحث عن البيان {expected} خلال صفحات التقرير المعروضة")
    public List<PrintedInvoiceAssertions.Cell> pageContaining(String expected) {
        goToPage(1);
        var first = cells();
        int total =
                Plugin_ERP.Util.ReportPageFooter.totalPages(first)
                        .orElseThrow(
                                () -> new AssertionError("عدد صفحات التقرير غير محدد من التذييل"));
        if (total > 200)
            throw new AssertionError("التقرير يتجاوز 200 صفحة؛ ضيق فلاتره قبل فحص صف محدد");
        for (int page = 1; page <= total; page++) {
            if (page > 1) goToPage(page);
            var visible = page == 1 ? first : cells();
            if (visible.stream().anyMatch(cell -> cell.text().equals(expected))) return visible;
        }
        throw new AssertionError("لم يظهر البيان خلال صفحات التقرير " + total + ": " + expected);
    }

    @Override
    public void close() {
        for (var window : opened) {
            if (driver.getWindowHandles().contains(window)) {
                driver.switchTo().window(window);
                driver.close();
            }
        }
        opened.clear();
        if (main != null && driver.getWindowHandles().contains(main))
            driver.switchTo().window(main);
        main = null;
    }
}
