/* شرح الملف: يحدد رقم الصفحة من تذييل التقرير المطبوع، ويرفض اعتبار رقم حساب أو رقم مكتوب في خانة الانتقال دليلًا على عرض الصفحة المطلوبة. */
package Plugin_ERP.Util;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;

import java.util.*;

public final class ReportPageFooter {
    private ReportPageFooter() {}

    public static OptionalInt currentPage(List<Cell> cells) {
        var labels = cells.stream().filter(cell -> cell.text().strip().equals("صفحة")).toList();
        if (labels.size() != 1) return OptionalInt.empty();
        var label = labels.getFirst();
        var adjacent =
                cells.stream()
                        .filter(
                                cell ->
                                        cell.page().equals(label.page())
                                                && cell.x() + cell.width() <= label.x() + 1
                                                && Math.abs(cell.y() - label.y()) < 5)
                        .max(Comparator.comparingDouble(Cell::x));
        if (adjacent.isEmpty() || !adjacent.get().text().strip().matches("[0-9]+"))
            return OptionalInt.empty();
        try {
            int number = Integer.parseInt(adjacent.get().text().strip());
            return number > 0 ? OptionalInt.of(number) : OptionalInt.empty();
        } catch (NumberFormatException invalid) {
            Plugin_ERP.Bots.LogUtils.debug(
                    "Report footer has an invalid page number: "
                            + invalid.getClass().getSimpleName());
            return OptionalInt.empty();
        }
    }

    public static OptionalInt totalPages(List<Cell> cells) {
        var current = currentPage(cells);
        if (current.isEmpty()) return OptionalInt.empty();
        var label =
                cells.stream()
                        .filter(c -> c.text().strip().equals("صفحة"))
                        .findFirst()
                        .orElseThrow();
        var footer =
                cells.stream()
                        .filter(
                                c ->
                                        c.page().equals(label.page())
                                                && c.x() < label.x()
                                                && Math.abs(c.y() - label.y()) < 5)
                        .sorted(Comparator.comparingDouble(Cell::x).reversed())
                        .toList();
        if (footer.size() < 3 || !Set.of("/", "من").contains(footer.get(1).text().strip()))
            return OptionalInt.empty();
        try {
            int total = Integer.parseInt(footer.get(2).text().strip());
            return total >= current.getAsInt() ? OptionalInt.of(total) : OptionalInt.empty();
        } catch (NumberFormatException invalid) {
            Plugin_ERP.Bots.LogUtils.debug(
                    "Report footer has an invalid page number: "
                            + invalid.getClass().getSimpleName());
            return OptionalInt.empty();
        }
    }
}
