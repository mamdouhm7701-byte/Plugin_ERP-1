/* شرح الملف: يغيّر اتجاه ترتيب عمود الاستعراض من رأس الجدول نفسه، ويتأكد من الوصول للاتجاه المطلوب دون تغيير بيانات السجلات. */
package Plugin_ERP.System_Modules.Login.Coverage;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.util.Objects;

final class ScreenTableSorting {
    private final WebDriver driver;
    private final WebDriverWait ready;

    ScreenTableSorting(WebDriver driver, WebDriverWait ready) {
        this.driver = driver;
        this.ready = ready;
    }

    @io.qameta.allure.Step("ترتيب العمود {heading} حسب الاتجاه المطلوب")
    void sortColumn(String heading, boolean ascending) {
        String expected = ascending ? "ascending" : "descending";
        for (int attempt = 0; attempt < 3; attempt++) {
            var header = sortHeader(heading);
            String previous = header.getDomAttribute("aria-sort");
            if (expected.equals(previous)) return;
            if (previous == null) throw new AssertionError("العمود لا يتيح الترتيب: " + heading);
            header.click();
            ready.ignoring(StaleElementReferenceException.class)
                    .withMessage("لم يتغير اتجاه ترتيب العمود " + heading)
                    .until(
                            d ->
                                    !Objects.equals(
                                            previous,
                                            sortHeader(heading).getDomAttribute("aria-sort")));
        }
        if (!expected.equals(sortHeader(heading).getDomAttribute("aria-sort")))
            throw new AssertionError("لم يصل العمود لاتجاه الترتيب المطلوب: " + heading);
    }

    private WebElement sortHeader(String heading) {
        var matches =
                driver.findElements(By.cssSelector("table thead th")).stream()
                        .filter(WebElement::isDisplayed)
                        .filter(
                                header ->
                                        Plugin_ERP.Util.DisplayedTableRow.title(header.getText())
                                                .equals(heading))
                        .toList();
        if (matches.size() != 1)
            throw new AssertionError("تعذر تحديد عمود واحد للترتيب: " + heading);
        return matches.getFirst();
    }
}
