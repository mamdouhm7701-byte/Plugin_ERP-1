/* شرح الملف: يطابق صف المستند أو الصنف تحت أعمدة التقرير الصحيحة، ويرفض احتساب اسم موجود في عنوان الفلتر كصف بيانات أو قبول رقم من عمود آخر. */
package TestSupport;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;

import io.qameta.allure.Step;

import org.testng.Assert;

import java.util.*;

public final class ReportTableAssertions {
    private ReportTableAssertions() {}

    private static String normalized(String text) {
        return text.replaceAll("\\s+", " ").strip();
    }

    @Step("التحقق أن التقرير يحتوي صفًا واحدًا للقيمة {identity} تحت عمود {heading}")
    public static Cell row(List<Cell> cells, String identity, String heading) {
        var candidates = candidates(cells, identity, heading);
        Assert.assertEquals(
                candidates.size(),
                1,
                "يجب أن يظهر صف بيانات واحد تحت العمود "
                        + heading
                        + " للقيمة "
                        + identity
                        + "؛ ظهورها في عنوان التقرير أو فلتره لا يكفي");
        return candidates.getFirst();
    }

    @Step("تحديد صف {identity} تحت {heading} مع مطابقة {companionHeading}: {companionValue}")
    public static Cell row(
            List<Cell> cells,
            String identity,
            String heading,
            String companionHeading,
            String companionValue) {
        var matches =
                candidates(cells, identity, heading).stream()
                        .filter(
                                candidate -> {
                                    try {
                                        return normalized(
                                                        column(cells, candidate, companionHeading))
                                                .equals(normalized(companionValue));
                                    } catch (AssertionError notDataRow) {
                                        Plugin_ERP.Bots.LogUtils.debug(
                                                "Report identity candidate has no matching"
                                                        + " companion column: "
                                                        + notDataRow.getMessage());
                                        return false;
                                    }
                                })
                        .toList();
        Assert.assertEquals(
                matches.size(),
                1,
                "لم يظهر صف تقرير واحد بالقيمة "
                        + identity
                        + " وبياناته المميزة "
                        + companionValue
                        + "؛ رقم الصفحة لا يعد مستندًا");
        return matches.getFirst();
    }

    private static List<Cell> candidates(List<Cell> cells, String identity, String heading) {
        return cells.stream()
                .filter(c -> normalized(c.text()).equals(normalized(identity)))
                .filter(
                        c ->
                                cells.stream()
                                        .anyMatch(
                                                h ->
                                                        normalized(h.text()).equals(heading)
                                                                && h.page().equals(c.page())
                                                                && h.y() + h.height() - 1 < c.y()
                                                                && aligned(h, c)))
                .toList();
    }

    public static String column(List<Cell> cells, Cell row, String heading) {
        var headings =
                cells.stream()
                        .filter(
                                h ->
                                        normalized(h.text()).equals(heading)
                                                && h.page().equals(row.page())
                                                && h.y() + h.height() - 1 < row.y())
                        .toList();
        var nearest =
                headings.stream()
                        .max(Comparator.comparingDouble(Cell::y))
                        .orElseThrow(
                                () -> new AssertionError("عمود التقرير غير موجود: " + heading));
        Assert.assertEquals(
                headings.stream().filter(h -> Math.abs(h.y() - nearest.y()) < 1).count(),
                1L,
                "عنوان العمود مكرر في نفس الجزء من التقرير: " + heading);
        var values =
                cells.stream()
                        .filter(
                                c ->
                                        c.page().equals(row.page())
                                                && samePrintedRow(c, row)
                                                && aligned(c, nearest))
                        .toList();
        Assert.assertEquals(
                values.size(), 1, "يجب وجود خلية واحدة واضحة في صف المستند تحت عمود " + heading);
        return values.getFirst().text().strip();
    }

    @Step("التحقق أن عمود {heading} في صف التقرير يعرض {expected}")
    public static void text(List<Cell> cells, Cell row, String heading, String expected) {
        Assert.assertEquals(
                normalized(column(cells, row, heading)),
                normalized(expected),
                "بيانات التقرير لا تطابق القيمة المدخلة تحت عمود " + heading);
    }

    @Step("التحقق أن عمود {heading} في صف التقرير يساوي {expected}")
    public static void amount(List<Cell> cells, Cell row, String heading, String expected) {
        DecimalAmountAssertions.amount(column(cells, row, heading), expected);
    }

    @Step("التحقق من إجمالي التقرير تحت عمود {heading}: {expected}")
    public static void total(List<Cell> cells, String totalLabel, String heading, String expected) {
        var totals = cells.stream().filter(c -> normalized(c.text()).equals(totalLabel)).toList();
        Assert.assertEquals(totals.size(), 1, "يجب تحديد إجمالي واحد واضح: " + totalLabel);
        amount(cells, totals.getFirst(), heading, expected);
    }

    @Step("التحقق أن التقرير لا يحتوي بيانات المقارنة المستبعدة بالفلتر: {identity}")
    public static void excludes(List<Cell> cells, String identity) {
        Assert.assertFalse(
                cells.stream().anyMatch(c -> normalized(c.text()).contains(normalized(identity))),
                "ظهر سجل مقارنة خارج الفلتر في التقرير: " + identity);
    }

    private static boolean aligned(Cell a, Cell b) {
        return Math.abs(a.x() + a.width() / 2 - b.x() - b.width() / 2)
                < Math.min(a.width(), b.width()) / 2 + 2;
    }

    private static boolean samePrintedRow(Cell a, Cell b) {
        double overlap = Math.min(a.y() + a.height(), b.y() + b.height()) - Math.max(a.y(), b.y());
        return overlap >= Math.min(a.height(), b.height()) / 2;
    }
}
