/* شرح الملف: يراجع ربط قيم الصف بعناوين الأعمدة حتى مع نص الفرز، ويرفض الأعمدة المكررة أو الصف الناقص. */
package Plugin_ERP.Util;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.*;

public final class DisplayedTableRowTest {
    @Test
    public void filteredRowsMustMatchTheVisibleCodesExactly() {
        var rows = List.of(Map.of("الكود", "17"), Map.of("الكود", "18"));
        Assert.assertTrue(DisplayedTableRow.codesMatch(rows, List.of("18", "17")));
        Assert.assertFalse(DisplayedTableRow.codesMatch(rows, List.of("17")));
        Assert.assertFalse(DisplayedTableRow.codesMatch(rows, List.of("17", "19")));
    }

    @Test
    public void emptyFilterCannotAcceptStaleVisibleRows() {
        Assert.assertTrue(DisplayedTableRow.codesMatch(List.of(), List.of()));
        Assert.assertFalse(DisplayedTableRow.codesMatch(List.of(Map.of("الكود", "17")), List.of()));
    }

    @Test
    public void duplicateOrMissingCodesCannotPassAsCorrectResults() {
        Assert.assertFalse(
                DisplayedTableRow.codesMatch(
                        List.of(Map.of("الكود", "17"), Map.of("الكود", "17")), List.of("17")));
        Assert.assertFalse(
                DisplayedTableRow.codesMatch(List.of(Map.of("الملاحظات", "17")), List.of("17")));
        Assert.assertFalse(DisplayedTableRow.codesMatch(List.of(Map.of("الكود", "")), List.of("")));
    }

    @Test
    public void sortHintsDoNotChangeColumnNames() {
        Assert.assertEquals(
                DisplayedTableRow.values(
                        List.of(
                                "الكود (CLICK TO SORT ASCENDING)",
                                "المندوب (CLICK TO SORT DESCENDING)",
                                "الملاحظات (CLICK TO CLEAR SORTING)"),
                        List.of("17", "مندوب الاختبار", "ملاحظة الاختبار")),
                Map.of("الكود", "17", "المندوب", "مندوب الاختبار", "الملاحظات", "ملاحظة الاختبار"));
    }

    @Test
    public void missingAndDuplicateColumnsFail() {
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> DisplayedTableRow.values(List.of("الكود", "القيمة"), List.of("17")));
        Assert.expectThrows(
                AssertionError.class,
                () -> DisplayedTableRow.values(List.of("المندوب", "المندوب"), List.of("أ", "ب")));
    }

    private org.openqa.selenium.WebDriver snapshot(Object value) {
        return (org.openqa.selenium.WebDriver)
                java.lang.reflect.Proxy.newProxyInstance(
                        getClass().getClassLoader(),
                        new Class<?>[] {
                            org.openqa.selenium.WebDriver.class,
                            org.openqa.selenium.JavascriptExecutor.class
                        },
                        (proxy, method, args) -> {
                            if (method.getName().equals("executeScript")) return value;
                            throw new UnsupportedOperationException(method.getName());
                        });
    }

    @Test
    public void snapshotSeparatesLoadingFromRenderedEmptyResult() {
        Assert.assertNull(DisplayedTableRow.visibleRows(snapshot(null), "اسم الحساب"));
        Assert.assertEquals(
                DisplayedTableRow.visibleRows(
                        snapshot(
                                Map.of(
                                        "headers",
                                        List.of("الكود", "اسم الحساب"),
                                        "rows",
                                        List.of())),
                        "اسم الحساب"),
                List.of());
    }

    @Test
    public void snapshotRejectsIncompleteRowsAndWrongTableHeading() {
        Assert.assertNull(
                DisplayedTableRow.visibleRows(
                        snapshot(
                                Map.of(
                                        "headers",
                                        List.of("الكود", "اسم الحساب"),
                                        "rows",
                                        List.of(List.of("17")))),
                        "اسم الحساب"));
        Assert.assertNull(
                DisplayedTableRow.visibleRows(
                        snapshot(
                                Map.of(
                                        "headers",
                                        List.of("الكود", "اسم الحساب الرئيسي"),
                                        "rows",
                                        List.of(List.of("17", "آخر")))),
                        "اسم الحساب"));
    }

    @Test
    public void snapshotMapsOnlyCompleteRowsToTheirActualHeadings() {
        Assert.assertEquals(
                DisplayedTableRow.visibleRows(
                        snapshot(
                                Map.of(
                                        "headers",
                                                List.of(
                                                        "الكود\n(CLICK TO SORT ASCENDING)",
                                                        "اسم الحساب"),
                                        "rows", List.of(List.of("17", "حساب التجربة")))),
                        "اسم الحساب"),
                List.of(Map.of("الكود", "17", "اسم الحساب", "حساب التجربة")));
    }
}
