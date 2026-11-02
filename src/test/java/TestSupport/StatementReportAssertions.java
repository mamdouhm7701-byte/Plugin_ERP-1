/* شرح الملف: يطابق اسم الحساب وكوده ومبلغه في نفس صف القوائم المالية، ويميز جانبي الميزانية وصفحاتها. لا يقبل قيمة من صف آخر أو عمود كود الحساب بدل المبلغ، ويراجع الإجماليات عند تسمياتها الفعلية. */
package TestSupport;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;

import org.testng.Assert;

import java.util.*;

public final class StatementReportAssertions {
    private StatementReportAssertions() {}

    private static String normalized(String value) {
        return value.replace("ـ", "").replaceAll("\\s+", " ").strip();
    }

    private static boolean sameRow(Cell a, Cell b) {
        double overlap = Math.min(a.y() + a.height(), b.y() + b.height()) - Math.max(a.y(), b.y());
        return a.page().equals(b.page()) && overlap >= Math.min(a.height(), b.height()) / 2;
    }

    private static String identifier(String text) {
        return text.replaceAll("[\\s\\p{Cf}]+", "");
    }

    private static boolean sameText(String actual, String expected) {
        if (expected.matches("QA-[A-Za-z0-9-]+")) return identifier(actual).equals(expected);
        return normalized(actual).equals(normalized(expected));
    }

    private static int printedPage(Cell cell) {
        return cell.page().startsWith("printed-") ? Integer.parseInt(cell.page().substring(8)) : 0;
    }

    private static boolean tableBody(List<Cell> cells, Cell row) {
        boolean current =
                cells.stream()
                        .anyMatch(
                                h ->
                                        normalized(h.text()).equals("اسم الحساب")
                                                && h.page().equals(row.page())
                                                && h.y() + h.height() - 1 < row.y()
                                                && Math.min(
                                                                        h.x() + h.width(),
                                                                        row.x() + row.width())
                                                                - Math.max(h.x(), row.x())
                                                        >= Math.min(h.width(), row.width()) / 2);
        if (current) return true;
        return printedPage(row) > 1
                && cells.stream()
                        .anyMatch(
                                h ->
                                        normalized(h.text()).equals("اسم الحساب")
                                                && printedPage(h) > 0
                                                && printedPage(h) < printedPage(row));
    }

    private static Cell unique(List<Cell> cells, String text) {
        var matches = cells.stream().filter(c -> sameText(c.text(), text)).toList();
        Assert.assertEquals(matches.size(), 1, "يجب أن تظهر خلية واحدة للقيمة " + text);
        return matches.getFirst();
    }

    private static String amountToLeft(List<Cell> cells, Cell row) {
        var candidates =
                cells.stream()
                        .filter(c -> sameRow(c, row) && c.x() + c.width() <= row.x() + 2)
                        .filter(
                                c ->
                                        c.text()
                                                .replace(",", "")
                                                .replace(" ", "")
                                                .matches("[+-]?[0-9]+(?:\\.[0-9]+)?"))
                        .toList();
        double vertical =
                candidates.stream()
                        .mapToDouble(c -> Math.abs(c.y() - row.y()))
                        .min()
                        .orElseThrow(
                                () ->
                                        new AssertionError(
                                                "لم يظهر مبلغ واضح بجوار صف " + row.text()));
        var aligned =
                candidates.stream().filter(c -> Math.abs(c.y() - row.y()) - vertical < 1).toList();
        double nearest =
                aligned.stream().mapToDouble(c -> row.x() - c.x() - c.width()).min().orElseThrow();
        var result =
                aligned.stream()
                        .filter(c -> Math.abs(row.x() - c.x() - c.width() - nearest) < 1)
                        .toList();
        Assert.assertEquals(result.size(), 1, "المبلغ بجوار صف الحساب غير محدد بوضوح");
        return result.getFirst().text();
    }

    @io.qameta.allure.Step("مراجعة صف الحساب {name} كوده {code} ومبلغه {expected}")
    public static void accountAmount(List<Cell> cells, String name, String code, String expected) {
        DecimalAmountAssertions.amount(accountValue(cells, name, code), expected);
    }

    public static String accountValue(List<Cell> cells, String name, String code) {
        Cell row = unique(cells, name);
        Assert.assertTrue(tableBody(cells, row), "اسم الحساب ليس صفًا تحت عناوين الجدول");
        long codes =
                cells.stream()
                        .filter(c -> sameRow(c, row) && c.x() >= row.x() + row.width() - 2)
                        .filter(c -> identifier(c.text()).equals(code))
                        .count();
        Assert.assertEquals(codes, 1L, "كود الحساب لا يظهر في نفس صف الاسم وتحت جانبه الصحيح");
        return amountToLeft(cells, row);
    }

    @io.qameta.allure.Step("مراجعة إجمالي {label}: المتوقع {expected}")
    public static void total(List<Cell> cells, String label, String expected) {
        DecimalAmountAssertions.amount(amountToLeft(cells, unique(cells, label)), expected);
    }

    public static boolean containsAccount(List<Cell> cells, String name) {
        return cells.stream().anyMatch(c -> sameText(c.text(), name));
    }
}
