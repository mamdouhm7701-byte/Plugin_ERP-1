/* شرح الملف: يفتح دليل الحسابات أو مراكز التكلفة، ويبحث في الشجرة بتمييز السجل المطابق دون إخفاء باقي السجلات، ثم يختار السجل المطلوب. يقرأ الكود والاسم والأرصدة من الحقول الظاهرة للتأكد أن تفاصيل السجل المختار صحيحة. */
package Plugin_ERP.System_Modules.Login.GenralAccountant;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;

import io.qameta.allure.Step;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.*;

public final class AccountTreePage {
    public enum Kind {
        ACCOUNT("chart-of-account", "دليل الحسابات", "Accounts"),
        COST_CENTER("cost-center", "مراكز التكلفة", "CostCenters");
        public final String route, title, endpoint;

        Kind(String route, String title, String endpoint) {
            this.route = route;
            this.title = title;
            this.endpoint = endpoint;
        }

        public String toString() {
            return title;
        }
    }

    private final WebDriver driver;
    private final ScreenPage page;
    private final Kind kind;

    public AccountTreePage(WebDriver driver, Kind kind) {
        this.driver = driver;
        this.kind = kind;
        page = new ScreenPage(driver);
    }

    @Step("فتح دليل الحسابات أو مراكز التكلفة حسب الحالة")
    public void open() {
        page.open(kind.route, kind.title);
    }

    @Step("البحث في الشجرة عن {text}")
    public void search(String text) {
        By search = By.cssSelector("input[label-text='search']");
        page.type(search, text);
    }

    @Step("اختيار السجل {name} وفتح تفاصيله")
    public void select(Object id, String name) {
        page.treeNode(id, name);
        page.settled();
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .withMessage("لم تظهر تفاصيل السجل المختار " + name)
                .until(d -> name.equals(field("arabicName")));
    }

    public String field(String label) {
        var inputs =
                driver.findElements(By.cssSelector("input[label-text='" + label + "']")).stream()
                        .filter(WebElement::isDisplayed)
                        .toList();
        if (inputs.size() != 1) throw new IllegalStateException("حقل غير محدد في الشاشة: " + label);
        return inputs.getFirst().getDomProperty("value");
    }

    private boolean shown(Object id) {
        return driver.findElements(page.treeLabel(id)).stream().anyMatch(WebElement::isDisplayed);
    }

    @Step("التحقق من ظهور السجلات المطلوبة فقط من سجلات التجربة")
    public void awaitOwnedVisibility(List<Object> included, List<Object> excluded) {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(25))
                    .ignoring(StaleElementReferenceException.class)
                    .withMessage("نتيجة بحث الشجرة لا تطابق السجل المطلوب وسجل المقارنة")
                    .until(
                            d ->
                                    included.stream().allMatch(this::shown)
                                            && excluded.stream().noneMatch(this::shown));
        } catch (TimeoutException failure) {
            var actual = new LinkedHashMap<String, Object>();
            actual.put("screen", kind.title);
            actual.put("query", field("search"));
            for (Object id : included) actual.put("required:" + id, shown(id));
            for (Object id : excluded) actual.put("excluded:" + id, shown(id));
            io.qameta.allure.Allure.addAttachment("حالة بحث السجلين وقت التوقف", actual.toString());
            throw failure;
        }
    }

    private boolean highlighted(Object id) {
        return driver.findElements(page.treeLabel(id)).stream()
                .anyMatch(
                        label ->
                                label.isDisplayed()
                                        && Arrays.asList(
                                                        Objects.toString(
                                                                        label.getDomAttribute(
                                                                                "class"),
                                                                        "")
                                                                .split("\\s+"))
                                                .contains("searched-text"));
    }

    @Step("التحقق من تمييز سجلات البحث المطابقة فقط")
    public void awaitOwnedHighlights(List<Object> matched, List<Object> others) {
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .ignoring(StaleElementReferenceException.class)
                .withMessage("تمييز نتائج بحث الشجرة لا يطابق السجل المطلوب وسجل المقارنة")
                .until(
                        d ->
                                matched.stream().allMatch(this::highlighted)
                                        && others.stream().noneMatch(this::highlighted));
    }

    @Step("فتح عرض الجدول بدل الشجرة")
    public void showTable() {
        page.click(By.xpath("//*[normalize-space(.)='عرض الجدول'][not(*)]"));
        page.settled();
    }

    @Step("البحث في جدول الحسابات أو مراكز التكلفة عن {text}")
    public void searchTable(String text) {
        page.type(By.cssSelector("input[placeholder*='بحث']"), text);
    }

    public List<Map<String, String>> tableRows() {
        return Plugin_ERP.Util.DisplayedTableRow.visibleRows(driver, "اسم الحساب");
    }

    public List<Map<String, String>> awaitTable(
            java.util.function.Predicate<List<Map<String, String>>> expected) {
        return new WebDriverWait(driver, Duration.ofSeconds(25))
                .withMessage("صفوف جدول الحسابات أو مراكز التكلفة لم تطابق نتيجة البحث المطلوبة")
                .until(
                        d -> {
                            var rows = tableRows();
                            return rows != null && expected.test(rows) ? rows : null;
                        });
    }
}
