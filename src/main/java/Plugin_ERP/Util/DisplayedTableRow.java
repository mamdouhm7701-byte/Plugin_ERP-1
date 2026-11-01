/* شرح الملف: يقرأ القيم التي يراها المستخدم تحت أعمدة صف محدد بالكود، ويرفض خلط الأعمدة أو الصفوف. */
package Plugin_ERP.Util;

import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class DisplayedTableRow {
    private DisplayedTableRow() {}

    public static Map<String, String> values(WebElement row) {
        var headers =
                row.findElement(By.xpath("ancestor::table[1]"))
                        .findElements(By.cssSelector("thead th"));
        var cells = row.findElements(By.cssSelector("td"));
        return values(
                headers.stream().map(WebElement::getText).toList(),
                cells.stream().map(WebElement::getText).toList());
    }

    public static Map<String, String> values(List<String> headers, List<String> cells) {
        if (headers.size() != cells.size())
            throw new IllegalArgumentException("عدد خلايا الصف لا يطابق أعمدة الجدول");
        Map<String, String> result = new LinkedHashMap<>();
        for (int i = 0; i < headers.size(); i++) {
            String title = title(headers.get(i));
            if (!title.isBlank() && result.put(title, cells.get(i).trim()) != null)
                throw new AssertionError("عمود مكرر في الاستعراض: " + title);
        }
        return result;
    }

    public static String title(String text) {
        return text.replaceAll(
                        "\\s*\\(CLICK TO (?:SORT (?:ASCENDING|DESCENDING)|CLEAR SORTING)\\)", "")
                .replaceAll("\\s+", " ")
                .trim();
    }

    @io.qameta.allure.Step("قراءة صف المستند صاحب الكود {code} من الخلايا الظاهرة")
    public static Map<String, String> findByCode(WebDriver driver, String code) {
        return new WebDriverWait(driver, Duration.ofSeconds(30))
                .ignoring(StaleElementReferenceException.class)
                .withMessage("لم يظهر صف المستند المطلوب بالكود " + code)
                .until(
                        d -> {
                            if (d
                                    .findElements(
                                            By.cssSelector(
                                                    ".b-overlay,.b-table-busy-slot,table[aria-busy='true']"))
                                    .stream()
                                    .anyMatch(WebElement::isDisplayed)) return null;
                            for (var row :
                                    d.findElements(
                                            By.cssSelector(".ps-list-page table tbody tr"))) {
                                if (!row.isDisplayed()) continue;
                                Map<String, String> fields;
                                try {
                                    fields = values(row);
                                } catch (IllegalArgumentException loadingRow) {
                                    continue;
                                }
                                if (code.equals(fields.get("الكود"))) return fields;
                            }
                            return null;
                        });
    }
}
