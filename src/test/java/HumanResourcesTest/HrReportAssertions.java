/* شرح الملف: يحدد صف موظف التجربة أسفل أعمدة التقرير ويطابق كل خلية بعمودها، حتى لا ينجح التقرير لمجرد ظهور اسم الموظف في عنوان الفلتر مع جدول فارغ. */
package HumanResourcesTest;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;
import java.util.*;

final class HrReportAssertions {
    private HrReportAssertions() {}

    private static String normalized(String text) {
        return text.replaceAll("\\s+", "");
    }

    static void payrollDetail(List<Cell> cells, String name, String expected) {
        var headings =
                cells.stream()
                        .filter(c -> Set.of("اسم الموظف", "إسم الموظف").contains(c.text().strip()))
                        .toList();
        var employees =
                cells.stream()
                        .filter(c -> normalized(c.text()).equals(normalized(name)))
                        .filter(
                                c ->
                                        headings.stream()
                                                .anyMatch(
                                                        h ->
                                                                h.page().equals(c.page())
                                                                        && Math.abs(h.y() - c.y())
                                                                                < 4))
                        .toList();
        if (employees.size() != 1)
            throw new AssertionError("تفاصيل الراتب لا تعرض هوية موظف واحدة بجانب عنوان الاسم");
        Cell employee = employees.getFirst();
        var totals =
                cells.stream()
                        .filter(c -> c.page().equals(employee.page()) && c.y() > employee.y())
                        .filter(c -> normalized(c.text()).equals("إجماليالراتب"))
                        .toList();
        if (totals.size() != 1)
            throw new AssertionError("تفاصيل راتب الموظف لا تعرض إجماليًا واحدًا");
        rowAmount(cells, totals.getFirst(), expected);
    }

    static Cell employeeRow(List<Cell> cells, String name, String heading) {
        var titles = cells.stream().filter(c -> c.text().strip().equals(heading)).toList();
        var matches =
                cells.stream()
                        .filter(c -> normalized(c.text()).equals(normalized(name)))
                        .filter(
                                c ->
                                        titles.stream()
                                                .anyMatch(
                                                        h ->
                                                                h.page().equals(c.page())
                                                                        && c.y()
                                                                                > h.y()
                                                                                        + h.height()
                                                                                        - 1))
                        .toList();
        if (matches.size() != 1)
            throw new AssertionError(
                    "جدول التقرير لم يعرض صفًا واحدًا فعليًا للموظف "
                            + name
                            + "؛ ظهوره في عنوان الفلتر لا يكفي");
        return matches.getFirst();
    }

    static Cell employeeRow(List<Cell> cells, String name) {
        var headings =
                cells.stream()
                        .filter(
                                c ->
                                        Set.of("إسم الموظف", "اسم الموظف", "الموظف", "الاسم")
                                                .contains(c.text().strip()))
                        .toList();
        var rows =
                cells.stream()
                        .filter(c -> normalized(c.text()).equals(normalized(name)))
                        .filter(
                                c ->
                                        headings.stream()
                                                .anyMatch(
                                                        h ->
                                                                h.page().equals(c.page())
                                                                        && c.y()
                                                                                > h.y()
                                                                                        + h.height()
                                                                                        - 1))
                        .toList();
        if (rows.size() != 1)
            throw new AssertionError(
                    "جدول التقرير خالٍ من صف بيانات واحد للموظف "
                            + name
                            + "؛ عنوان الفلتر ليس صف بيانات");
        return rows.getFirst();
    }

    static void rowAmount(List<Cell> cells, Cell row, String expected) {
        boolean matches =
                cells.stream()
                        .filter(c -> c.page().equals(row.page()) && Math.abs(c.y() - row.y()) < 4)
                        .anyMatch(
                                c -> {
                                    try {
                                        return new java.math.BigDecimal(
                                                                c.text().replace(",", "").strip())
                                                        .compareTo(
                                                                new java.math.BigDecimal(expected))
                                                == 0;
                                    } catch (NumberFormatException ignored) {
                                        return false;
                                    }
                                });
        if (!matches)
            throw new AssertionError("صف الموظف في التقرير لا يعرض القيمة المتوقعة " + expected);
    }

    static String column(List<Cell> cells, Cell row, String title) {
        var headings =
                cells.stream()
                        .filter(
                                c ->
                                        c.page().equals(row.page())
                                                && c.y() < row.y()
                                                && c.text().strip().equals(title))
                        .toList();
        var heading =
                headings.stream()
                        .max(Comparator.comparingDouble(Cell::y))
                        .orElseThrow(() -> new AssertionError("عمود التقرير غير موجود: " + title));
        double center = heading.x() + heading.width() / 2;
        var values =
                cells.stream()
                        .filter(c -> c.page().equals(row.page()) && Math.abs(c.y() - row.y()) < 4)
                        .filter(
                                c ->
                                        Math.abs(c.x() + c.width() / 2 - center)
                                                < Math.max(c.width(), heading.width()) / 2 + 3)
                        .toList();
        if (values.size() != 1)
            throw new AssertionError("قيمة عمود التقرير غير واضحة أو غير موجودة: " + title);
        return values.getFirst().text().strip();
    }
}
