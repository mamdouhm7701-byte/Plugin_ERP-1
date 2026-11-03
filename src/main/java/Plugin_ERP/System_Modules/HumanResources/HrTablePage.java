/* شرح الملف: يبحث في استعراض HR ويقرأ القيم تحت أعمدتها الصحيحة، ويغير ترتيبها وحجم الصفحة. لا ينشئ سجلات ولا يعتبر فتح الاستعراض اختبارًا لبياناته. */
package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.*;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class HrTablePage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    public HrTablePage(WebDriver driver) {
        this.driver = driver;
        wait = new WebDriverWait(driver, Duration.ofSeconds(30));
    }

    public String label(String key) {
        return String.valueOf(
                        VueComponentAccess.execute(
                                driver, "return erpVue.root().$t(arguments[0])", key))
                .strip();
    }

    public void search(String value) {
        By locator =
                By.xpath(
                        "//input[@placeholder="
                                + Plugin_ERP.System_Modules.Login.Coverage.ScreenPage.literal(
                                        label("search"))
                                + "]");
        var input = wait.until(ExpectedConditions.elementToBeClickable(locator));
        input.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.DELETE);
        if (!value.isEmpty()) input.sendKeys(value);
        input.sendKeys(Keys.TAB);
    }

    public List<Map<String, String>> rows() {
        var result = new ArrayList<Map<String, String>>();
        for (var row : driver.findElements(By.cssSelector("tbody tr"))) {
            if (!row.isDisplayed()) continue;
            try {
                result.add(DisplayedTableRow.values(row));
            } catch (IllegalArgumentException loadingOrEmpty) {
                Plugin_ERP.Bots.LogUtils.debug(
                        "HR list row is loading or represents the empty state");
                /* صف التحميل أو رسالة الاستعراض الفارغ ليس سجلًا. */
            }
        }
        return result;
    }

    public List<Map<String, String>> awaitName(String expected) {
        return wait.ignoring(StaleElementReferenceException.class)
                .until(
                        d -> {
                            var values = rows();
                            return !values.isEmpty()
                                            && values.stream()
                                                    .allMatch(r -> r.containsValue(expected))
                                    ? values
                                    : null;
                        });
    }

    public List<Map<String, String>> awaitContainsName(String expected) {
        return wait.ignoring(StaleElementReferenceException.class)
                .until(
                        d -> {
                            var values = rows();
                            return values.stream().anyMatch(r -> r.containsValue(expected))
                                    ? values
                                    : null;
                        });
    }

    public void awaitEmpty() {
        wait.ignoring(StaleElementReferenceException.class)
                .withMessage("الاستعراض لم يخل بعد البحث بقيمة غير موجودة")
                .until(
                        d ->
                                rows().isEmpty()
                                        && d
                                                .findElements(
                                                        By.cssSelector(
                                                                "tbody tr.b-table-empty-row"))
                                                .stream()
                                                .anyMatch(WebElement::isDisplayed));
    }

    public void sort(String column) {
        var heading =
                wait.until(
                        d ->
                                d.findElements(By.cssSelector("thead th")).stream()
                                        .filter(WebElement::isDisplayed)
                                        .filter(
                                                e ->
                                                        DisplayedTableRow.title(e.getText())
                                                                .equals(column))
                                        .filter(WebElement::isEnabled)
                                        .findFirst()
                                        .orElse(null));
        String previous = heading.getDomAttribute("aria-sort");
        if (previous == null) throw new AssertionError("عمود الاستعراض لا يتيح الترتيب: " + column);
        heading.click();
        wait.ignoring(StaleElementReferenceException.class)
                .withMessage("لم يتغير اتجاه ترتيب العمود " + column)
                .until(
                        d ->
                                d.findElements(By.cssSelector("thead th[aria-sort]")).stream()
                                        .filter(WebElement::isDisplayed)
                                        .filter(
                                                e ->
                                                        DisplayedTableRow.title(e.getText())
                                                                .equals(column))
                                        .anyMatch(
                                                e ->
                                                        !java.util.Objects.equals(
                                                                previous,
                                                                e.getDomAttribute("aria-sort"))));
    }

    public void pageSize(String size) {
        new Select(wait.until(ExpectedConditions.elementToBeClickable(By.id("perPageSelect"))))
                .selectByVisibleText(size);
    }

    public void page(int number) {
        wait.ignoring(StaleElementReferenceException.class)
                .until(
                        d -> {
                            for (var button :
                                    d.findElements(By.cssSelector(".pagination .page-link")))
                                if (button.isDisplayed()
                                        && button.isEnabled()
                                        && button.getText()
                                                .strip()
                                                .equals(Integer.toString(number))) {
                                    button.click();
                                    return true;
                                }
                            return false;
                        });
    }

    public List<Map<String, String>> awaitRowCount(int count) {
        return wait.ignoring(StaleElementReferenceException.class)
                .withMessage("عدد صفوف الصفحة لا يطابق " + count)
                .until(
                        d -> {
                            var rows = rows();
                            return rows.size() == count ? rows : null;
                        });
    }

    public void cancelDelete() {
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("button.swal2-cancel")))
                .click();
        wait.until(
                ExpectedConditions.invisibilityOfElementLocated(
                        By.cssSelector(".swal2-container")));
    }
}
