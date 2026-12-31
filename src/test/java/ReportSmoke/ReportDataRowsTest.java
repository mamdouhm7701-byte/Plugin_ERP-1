/* شرح الملف: يتأكد دون فتح البرنامج أن التقرير الفاضي لا يُحسب له صفوف بيانات، وأن صف البيانات يُحسب. */
package ReportSmoke;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class ReportDataRowsTest {
    private static void row(List<Cell> cells, double y, String... texts) {
        for (int i = 0; i < texts.length; i++)
            cells.add(new Cell(texts[i], 500 - i * 100, y, 90, 14, "page"));
    }

    private static List<Cell> report(String[]... dataRows) {
        var cells = new ArrayList<Cell>();
        row(cells, 10, "الرقم الضريبي", "310195068700003");
        row(cells, 30, "تقرير تقييم المخزون بسعر التكلفة");
        row(cells, 50, "المخزن", "store-1-349");
        row(cells, 70, "من تاريخ", "2026-01-01", "الي تاريخ", "2026-12-28");
        row(cells, 90, "الباركود", "الصنف", "رصيد", "تكلفة");
        double y = 110;
        for (var data : dataRows) {
            row(cells, y, data);
            y += 20;
        }
        row(cells, y, "إجمالى عام", "125.00");
        row(cells, y + 20, "12/1/2026 1:57:42 PM");
        row(cells, y + 40, "صفحة", "1", "/");
        row(cells, y + 60, "البحرين", "0556754715", "0549980503");
        return cells;
    }

    @Test
    public void headingsAndTotalsAloneAreNotData() {
        Assert.assertEquals(ReportDataRows.count(report()), 0);
    }

    @Test
    public void zeroAndOpeningBalanceRowsAreNotData() {
        Assert.assertEquals(
                ReportDataRows.count(
                        report(
                                new String[] {"رصيد أول المدة", "150.00"},
                                new String[] {"0.00", "0.00"})),
                0);
    }

    @Test
    public void anAccountCodeWithZeroAmountsIsNotData() {
        Assert.assertEquals(
                ReportDataRows.count(report(new String[] {"511", "المبيعات", "0.00"})), 0);
    }

    @Test
    public void rowsUnderTheHeadingsAreCounted() {
        Assert.assertEquals(
                ReportDataRows.count(
                        report(
                                new String[] {"1001", "صنف", "5", "25.00"},
                                new String[] {"1002", "صنف آخر", "2", "10.00"})),
                2);
    }

    @Test
    public void ageBandHeadingsStillCountAsHeadings() {
        var cells = new ArrayList<Cell>();
        row(cells, 0, "العميل", "الرصيد الحالي", "من1_30", "من120+السابق");
        row(cells, 20, "عميل", "345.00", "0.00", "0.00");
        row(cells, 40, "صفحة", "1");
        Assert.assertEquals(ReportDataRows.count(cells), 1);
    }
}
