/* شرح الملف: تجميع زيارات خطوط السير: يقرأ عنوان الخط وتواريخه، ويفتح زياراته لقراءة العميل والحالة والتواريخ. يطبق بحث العنوان وفلاتر العميل والمندوب والمنطقة والحالة، وينتظر الصفوف المطلوبة قبل المراجعة. */
package Plugin_ERP.System_Modules.Login.DealerModel;

import Plugin_ERP.Enums.Pages;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Util.*;
import io.qameta.allure.Step;
import java.util.*;
import org.openqa.selenium.*;

public final class RouteVisitListPage extends ScreenPage {
    public RouteVisitListPage(WebDriver driver) {
        super(driver);
    }

    @Step("فتح تجميع زيارات خطوط السير")
    public void openList() {
        var page = new RoutLineForDealer(driver);
        page.NavigationHelper(Pages.DEALERROUTELINE);
        page.ClickCalendarTab();
        click("شهر");
        ready.withMessage("لم يظهر نطاق الشهر لزيارات خط السير")
                .until(
                        d ->
                                d.findElements(By.cssSelector("td[data-date]")).stream()
                                                .filter(WebElement::isDisplayed)
                                                .count()
                                        > 20);
        page.ClickGatherVisitsTab();
        ready.until(d -> !d.findElements(By.cssSelector("#mainTable thead th")).isEmpty());
    }

    public String enteredStartDate() {
        String selected = new AppDatePicker(driver).fieldValue("fromDate");
        if (selected != null) return selected;
        return driver.findElement(By.cssSelector("#sidebar-add-new-event input[name='fromDate']"))
                .getDomProperty("value");
    }

    private List<WebElement> parentRows() {
        return driver.findElements(By.cssSelector("#mainTable>tbody>tr[data-pk]")).stream()
                .filter(WebElement::isDisplayed)
                .toList();
    }

    private String title(WebElement row) {
        return row.findElements(By.xpath("./td")).getFirst().getText().trim();
    }

    @Step("مطابقة عناوين خطوط السير الظاهرة مع المطلوب: {titles}")
    public void waitForTitles(Set<String> titles) {
        ready.withMessage("خطوط السير الظاهرة لا تطابق نتيجة التصفية المطلوبة " + titles)
                .until(
                        d -> {
                            if (d
                                    .findElements(
                                            By.cssSelector(
                                                    ".b-overlay,.b-table-busy-slot,table[aria-busy='true']"))
                                    .stream()
                                    .anyMatch(WebElement::isDisplayed)) return false;
                            var actual = parentRows().stream().map(this::title).toList();
                            return actual.size() == titles.size()
                                    && new HashSet<>(actual).equals(titles);
                        });
    }

    private WebElement ownRow(String title) {
        return ready.withMessage("لم يظهر خط السير المطلوب " + title)
                .until(
                        d -> {
                            var found =
                                    parentRows().stream()
                                            .filter(r -> title.equals(title(r)))
                                            .toList();
                            if (found.size() > 1) throw new AssertionError("Duplicate route title");
                            return found.isEmpty() ? null : found.getFirst();
                        });
    }

    private Map<String, String> values(WebElement row) {
        var table = row.findElement(By.xpath("ancestor::table[1]"));
        return DisplayedTableRow.values(
                table.findElements(By.xpath("./thead/tr/th")).stream()
                        .map(WebElement::getText)
                        .toList(),
                row.findElements(By.xpath("./td")).stream().map(WebElement::getText).toList());
    }

    @Step("قراءة عنوان وتواريخ خط السير: {title}")
    public Map<String, String> summary(String title) {
        return values(ownRow(title));
    }

    public Map<String, String> summary(
            String title, java.time.LocalDate start, java.time.LocalDate end) {
        return ready.withMessage("تواريخ خط السير لا تطابق الزيارتين المطلوبتين " + title)
                .until(
                        d -> {
                            var row = summary(title);
                            return start.equals(DocumentDates.parse(row.get("تاريخ البداية")))
                                            && end.equals(
                                                    DocumentDates.parse(row.get("تاريخ الانتهاء")))
                                    ? row
                                    : null;
                        });
    }

    @Step("فتح زيارات خط السير المحدد: {title}")
    public List<Map<String, String>> visits(String title) {
        var row = ownRow(title);
        String id = row.getDomAttribute("data-pk");
        click(By.id("itinerary-row-" + id + "-details-icon"));
        return ready.withMessage("لم تظهر تفاصيل زيارات خط السير " + title)
                .until(
                        d -> {
                            var tables =
                                    d
                                            .findElements(By.cssSelector("#mainTable tbody table"))
                                            .stream()
                                            .filter(WebElement::isDisplayed)
                                            .toList();
                            if (tables.size() != 1) return null;
                            var rows =
                                    tables.getFirst().findElements(By.xpath("./tbody/tr")).stream()
                                            .filter(WebElement::isDisplayed)
                                            .filter(
                                                    r ->
                                                            !Objects.toString(
                                                                            r.getDomAttribute(
                                                                                    "class"),
                                                                            "")
                                                                    .contains("b-table-empty-row"))
                                            .toList();
                            return rows.isEmpty() ? null : rows.stream().map(this::values).toList();
                        });
    }

    @Step("البحث عن خط السير بالعنوان: {title}")
    public void searchTitle(String title) {
        SearchInput.submit(driver, By.cssSelector("input[name='visitTitle']"), title);
    }

    @Step("تصفية خطوط السير باستخدام {label}: {name}")
    public void filter(String label, String name) {
        if (!Set.of("العميل", "مندوب", "المناطق", "الحالة").contains(label))
            throw new IllegalArgumentException("Unsupported route filter");
        choose(label, name);
    }
}
