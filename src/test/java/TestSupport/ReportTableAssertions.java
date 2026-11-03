/* شرح الملف: يطابق صف المستند أو الصنف تحت أعمدة التقرير الصحيحة، ويرفض احتساب اسم موجود في عنوان الفلتر كصف بيانات أو قبول رقم من عمود آخر. */
package TestSupport;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;

import io.qameta.allure.Step;

import org.testng.Assert;

import java.util.*;

public final class ReportTableAssertions {
    private ReportTableAssertions() {}

    private static String normalized(String text) {
        return text.replace("ـ", "").replaceAll("\\s+", " ").strip();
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
        var matches = matchingRows(cells, identity, heading, companionHeading, companionValue);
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

    @Step("التحقق من غياب صف {identity} تحت {heading} ببيانه {companionValue}")
    public static void excludesRow(
            List<Cell> cells,
            String identity,
            String heading,
            String companionHeading,
            String companionValue) {
        Assert.assertTrue(
                cells.stream()
                        .anyMatch(cell -> normalized(cell.text()).equals(normalized(heading))),
                "عمود هوية التقرير المطلوب غير موجود: " + heading);
        Assert.assertTrue(
                cells.stream()
                        .anyMatch(
                                cell ->
                                        normalized(cell.text())
                                                .equals(normalized(companionHeading))),
                "عمود تمييز الصف المطلوب غير موجود: " + companionHeading);
        Assert.assertTrue(
                matchingRows(cells, identity, heading, companionHeading, companionValue).isEmpty(),
                "صف المستند ما زال موجودًا رغم فلتر الاستبعاد: " + identity);
    }

    private static List<Cell> matchingRows(
            List<Cell> cells,
            String identity,
            String heading,
            String companionHeading,
            String companionValue) {
        return candidates(cells, identity, heading).stream()
                .filter(
                        candidate -> {
                            try {
                                return normalized(column(cells, candidate, companionHeading))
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
    }

    private static List<Cell> candidates(List<Cell> cells, String identity, String heading) {
        return cells.stream()
                .filter(c -> normalized(c.text()).equals(normalized(identity)))
                .filter(
                        c ->
                                cells.stream()
                                        .anyMatch(
                                                h ->
                                                        normalized(h.text())
                                                                        .equals(normalized(heading))
                                                                && h.page().equals(c.page())
                                                                && h.y() + h.height() - 1 < c.y()
                                                                && aligned(h, c)))
                .toList();
    }

    @Step("تحديد الصف التالي لصف الصنف تحت عمود {heading}")
    public static Cell nextRow(List<Cell> cells, Cell row, String heading) {
        var header =
                cells.stream()
                        .filter(
                                c ->
                                        normalized(c.text()).equals(normalized(heading))
                                                && c.page().equals(row.page())
                                                && c.y() < row.y())
                        .max(Comparator.comparingDouble(Cell::y))
                        .orElseThrow(
                                () -> new AssertionError("عمود التقرير غير موجود: " + heading));
        return cells.stream()
                .filter(
                        c ->
                                c.page().equals(row.page())
                                        && aligned(c, header)
                                        && c.y() >= row.y() + row.height() - 1)
                .min(Comparator.comparingDouble(Cell::y))
                .orElseThrow(() -> new AssertionError("لم يظهر الصف التالي تحت عمود " + heading));
    }

    public static String column(List<Cell> cells, Cell row, String heading) {
        return value(cells, row, header(cells, row, heading), heading);
    }

    @Step("التحقق أن عمود {heading} فارغ في صف المستند")
    public static void blank(List<Cell> cells, Cell row, String heading) {
        var column = header(cells, row, heading);
        var values =
                cells.stream()
                        .filter(
                                c ->
                                        c.page().equals(row.page())
                                                && samePrintedRow(c, row)
                                                && aligned(c, column))
                        .toList();
        Assert.assertTrue(
                values.stream().allMatch(c -> c.text().isBlank()),
                "عمود التقرير يجب أن يكون فارغًا: " + heading);
    }

    private static Cell header(List<Cell> cells, Cell row, String heading) {
        var headings =
                cells.stream()
                        .filter(
                                h ->
                                        normalized(h.text()).equals(normalized(heading))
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
        return nearest;
    }

    public static String column(List<Cell> cells, Cell row, String heading, String headerAnchor) {
        var anchor =
                cells.stream()
                        .filter(
                                c ->
                                        normalized(c.text()).equals(normalized(headerAnchor))
                                                && c.page().equals(row.page())
                                                && c.y() + c.height() - 1 < row.y())
                        .max(Comparator.comparingDouble(Cell::y))
                        .orElseThrow(
                                () ->
                                        new AssertionError(
                                                "لم يظهر صف عناوين التقرير: " + headerAnchor));
        var headings =
                cells.stream()
                        .filter(
                                c ->
                                        normalized(c.text()).equals(normalized(heading))
                                                && c.page().equals(row.page())
                                                && samePrintedRow(c, anchor))
                        .toList();
        Assert.assertEquals(
                headings.size(), 1, "عنوان العمود غير محدد في صف العناوين المختار: " + heading);
        return value(cells, row, headings.getFirst(), heading);
    }

    @Step("التحقق من {heading} ضمن مجموعة {group}: {expected}")
    public static void groupedAmount(
            List<Cell> cells, Cell row, String group, String heading, String expected) {
        var groups =
                cells.stream()
                        .filter(
                                cell ->
                                        normalized(cell.text()).equals(normalized(group))
                                                && cell.page().equals(row.page())
                                                && cell.y() < row.y())
                        .toList();
        Assert.assertEquals(groups.size(), 1, "مجموعة أعمدة واحدة مطلوبة: " + group);
        var parent = groups.getFirst();
        var columns =
                cells.stream()
                        .filter(
                                cell ->
                                        normalized(cell.text()).equals(normalized(heading))
                                                && cell.page().equals(row.page())
                                                && cell.y() > parent.y() + parent.height() - 1
                                                && cell.y() < row.y()
                                                && cell.x() + cell.width() / 2 >= parent.x()
                                                && cell.x() + cell.width() / 2
                                                        <= parent.x() + parent.width())
                        .toList();
        Assert.assertEquals(
                columns.size(), 1, "يجب تحديد عمود " + heading + " داخل مجموعة " + group);
        DecimalAmountAssertions.amount(value(cells, row, columns.getFirst(), heading), expected);
    }

    private static String value(List<Cell> cells, Cell row, Cell nearest, String heading) {
        var overlapping =
                cells.stream()
                        .filter(
                                c ->
                                        c.page().equals(row.page())
                                                && samePrintedRow(c, row)
                                                && aligned(c, nearest))
                        .toList();
        double closest =
                overlapping.stream()
                        .mapToDouble(c -> Math.abs(c.y() - row.y()))
                        .min()
                        .orElse(Double.POSITIVE_INFINITY);
        var values =
                overlapping.stream().filter(c -> Math.abs(c.y() - row.y()) - closest < 1).toList();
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
        var totals =
                cells.stream()
                        .filter(c -> normalized(c.text()).equals(normalized(totalLabel)))
                        .toList();
        Assert.assertEquals(totals.size(), 1, "يجب تحديد إجمالي واحد واضح: " + totalLabel);
        amount(cells, totals.getFirst(), heading, expected);
    }

    @Step("التحقق أن التقرير لا يحتوي بيانات المقارنة المستبعدة بالفلتر: {identity}")
    public static void excludes(List<Cell> cells, String identity) {
        Assert.assertFalse(
                cells.stream().anyMatch(c -> normalized(c.text()).contains(normalized(identity))),
                "ظهر سجل مقارنة خارج الفلتر في التقرير: " + identity);
    }

    @Step("التحقق من بيان {label} في التقرير: {expected}")
    public static void labeledText(List<Cell> cells, String label, String expected) {
        var labels =
                cells.stream().filter(c -> normalized(c.text()).equals(normalized(label))).toList();
        Assert.assertEquals(labels.size(), 1, "يجب تحديد بيان واحد في التقرير: " + label);
        var anchor = labels.getFirst();
        Assert.assertEquals(
                cells.stream()
                        .filter(
                                c ->
                                        c.page().equals(anchor.page())
                                                && samePrintedRow(c, anchor)
                                                && c.x() < anchor.x()
                                                && normalized(c.text())
                                                        .equals(normalized(expected)))
                        .count(),
                1L,
                "بيان التقرير لا يطابق السجل المطلوب: " + label);
    }

    @Step("التحقق من {heading} المجاور لعمود {rightHeading}: {expected}")
    public static void amountLeftOf(
            List<Cell> cells, Cell row, String heading, String rightHeading, String expected) {
        DecimalAmountAssertions.amount(columnLeftOf(cells, row, heading, rightHeading), expected);
    }

    @Step("التحقق من {heading} المجاور لعمود {rightHeading}: {expected}")
    public static void textLeftOf(
            List<Cell> cells, Cell row, String heading, String rightHeading, String expected) {
        Assert.assertEquals(
                normalized(columnLeftOf(cells, row, heading, rightHeading)),
                normalized(expected),
                "بيان التقرير لا يطابق طرف الحركة: " + rightHeading);
    }

    private static String columnLeftOf(
            List<Cell> cells, Cell row, String heading, String rightHeading) {
        var right =
                cells.stream()
                        .filter(
                                c ->
                                        c.page().equals(row.page())
                                                && normalized(c.text())
                                                        .equals(normalized(rightHeading))
                                                && c.y() + c.height() - 1 < row.y())
                        .max(Comparator.comparingDouble(Cell::y))
                        .orElseThrow(
                                () ->
                                        new AssertionError(
                                                "عمود المقارنة غير موجود: " + rightHeading));
        var target =
                cells.stream()
                        .filter(
                                c ->
                                        c.page().equals(row.page())
                                                && normalized(c.text()).equals(normalized(heading))
                                                && Math.abs(c.y() - right.y()) < 5
                                                && c.x() < right.x())
                        .max(Comparator.comparingDouble(Cell::x))
                        .orElseThrow(
                                () ->
                                        new AssertionError(
                                                "لم يظهر عمود "
                                                        + heading
                                                        + " بجوار "
                                                        + rightHeading));
        return value(cells, row, target, heading);
    }

    private static boolean aligned(Cell a, Cell b) {
        double overlap = Math.min(a.x() + a.width(), b.x() + b.width()) - Math.max(a.x(), b.x());
        return overlap >= Math.min(a.width(), b.width()) / 2;
    }

    private static boolean samePrintedRow(Cell a, Cell b) {
        double overlap = Math.min(a.y() + a.height(), b.y() + b.height()) - Math.max(a.y(), b.y());
        return overlap >= Math.min(a.height(), b.height()) / 2;
    }
}
