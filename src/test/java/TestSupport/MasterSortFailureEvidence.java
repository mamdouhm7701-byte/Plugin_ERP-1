/* شرح الملف: يحفظ اتجاه ترتيب العمود وأكواد الصفوف، ولا ينسب الاختلاف للتطبيق إلا إذا ظلت كل سجلات التجربة موجودة ووصل العمود للاتجاه المطلوب بينما ترتيب الأكواد مختلف. */
package TestSupport;

import Plugin_ERP.Util.DisplayedTableRow;

import org.openqa.selenium.*;

import java.util.*;

public final class MasterSortFailureEvidence {
    private MasterSortFailureEvidence() {}

    public static Map<String, Object> capture(
            WebDriver driver, String nameHeading, List<String> expected, boolean ascending) {
        var headers =
                driver.findElements(By.cssSelector("table thead th")).stream()
                        .filter(WebElement::isDisplayed)
                        .filter(h -> DisplayedTableRow.title(h.getText()).equals("الكود"))
                        .toList();
        var rows = DisplayedTableRow.visibleRows(driver, nameHeading);
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("headerCount", headers.size());
        state.put(
                "direction",
                headers.size() == 1 ? headers.getFirst().getDomAttribute("aria-sort") : null);
        state.put("expectedDirection", ascending ? "ascending" : "descending");
        state.put("expectedCodes", List.copyOf(expected));
        state.put(
                "actualCodes",
                rows == null ? null : rows.stream().map(row -> row.get("الكود")).toList());
        return state;
    }

    public static boolean indicatesIgnoredOrder(Map<String, Object> state) {
        if (!java.util.Set.of("ascending", "descending")
                .contains(Objects.toString(state.get("expectedDirection"), ""))) return false;
        if (!(state.get("headerCount") instanceof Number count)
                || count.longValue() != 1L
                || !Objects.equals(state.get("direction"), state.get("expectedDirection"))
                || !(state.get("expectedCodes") instanceof List<?> expected)
                || !(state.get("actualCodes") instanceof List<?> actual)) return false;
        return expected.size() > 1
                && expected.size() == actual.size()
                && new HashSet<>(expected).equals(new HashSet<>(actual))
                && !expected.equals(actual);
    }

    /** Keep foreign rows as evidence while evaluating only the complete owned dataset. */
    public static Map<String, Object> withOwnedCodeScope(Map<String, Object> state) {
        if (!(state.get("expectedCodes") instanceof List<?> expected))
            throw new IllegalArgumentException("Expected owned codes are required");
        var scoped = new LinkedHashMap<>(state);
        Object actual = state.get("actualCodes");
        scoped.put("allVisibleCodes", actual);
        if (actual instanceof List<?> values)
            scoped.put("actualCodes", values.stream().filter(expected::contains).toList());
        return scoped;
    }
}
