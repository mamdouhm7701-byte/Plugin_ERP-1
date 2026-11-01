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
}
