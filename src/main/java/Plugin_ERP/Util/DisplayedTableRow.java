/* شرح الملف: يقرأ القيم التي يراها المستخدم تحت أعمدة صف محدد بالكود، ويرفض خلط الأعمدة أو الصفوف. */
package Plugin_ERP.Util;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.*;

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

    @io.qameta.allure.Step("قراءة الصف الذي يعرض {expected} تحت عمود {heading}")
    public static Map<String, String> findByText(
            WebDriver driver, String heading, String expected) {
        return new WebDriverWait(driver, Duration.ofSeconds(25))
                .ignoring(StaleElementReferenceException.class)
                .withMessage("لم يظهر صف واحد للقيمة " + expected + " تحت عمود " + heading)
                .until(
                        d -> {
                            if (d
                                    .findElements(
                                            By.cssSelector(
                                                    ".b-overlay,.b-table-busy-slot,table[aria-busy='true']"))
                                    .stream()
                                    .anyMatch(WebElement::isDisplayed)) return null;
                            List<Map<String, String>> matches = new ArrayList<>();
                            for (var row : d.findElements(By.cssSelector("table tbody tr"))) {
                                if (!row.isDisplayed()) continue;
                                try {
                                    var fields = values(row);
                                    if (expected.equals(fields.get(heading))) matches.add(fields);
                                } catch (IllegalArgumentException incompleteRow) {
                                    Plugin_ERP.Bots.LogUtils.debug(
                                            "Waiting for complete list row: "
                                                    + incompleteRow.getMessage());
                                }
                            }
                            if (matches.size() > 1)
                                throw new AssertionError(
                                        "ظهر أكثر من صف بنفس القيمة تحت عمود "
                                                + heading
                                                + ": "
                                                + expected);
                            return matches.isEmpty() ? null : matches.getFirst();
                        });
    }

    public static boolean codesMatch(List<Map<String, String>> rows, Collection<String> expected) {
        Set<String> actual = new HashSet<>();
        for (var row : rows) {
            String code = row.get("الكود");
            if (code == null || code.isBlank() || !actual.add(code)) return false;
        }
        return actual.size() == expected.size() && actual.equals(new HashSet<>(expected));
    }

    /** Requires the rendered page to agree with the filter result, including an empty result. */
    public static boolean hasExactCodes(WebDriver driver, Collection<String> expected) {
        var tables =
                driver.findElements(By.cssSelector(".ps-list-page table")).stream()
                        .filter(WebElement::isDisplayed)
                        .toList();
        if (tables.size() != 1) return false;
        var table = tables.getFirst();
        if (table.findElements(By.cssSelector("thead th")).stream()
                .noneMatch(h -> title(h.getText()).equals("الكود"))) return false;
        List<Map<String, String>> rows = new ArrayList<>();
        for (var row : table.findElements(By.cssSelector("tbody tr"))) {
            if (!row.isDisplayed()) continue;
            String classes = row.getDomAttribute("class");
            if (classes != null
                    && Arrays.asList(classes.split("\\s+")).contains("b-table-empty-row")) continue;
            try {
                rows.add(values(row));
            } catch (IllegalArgumentException incompleteRender) {
                Plugin_ERP.Bots.LogUtils.debug(
                        "Waiting for list cells to match their headers: "
                                + incompleteRender.getMessage());
                return false;
            }
        }
        return codesMatch(rows, expected);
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
