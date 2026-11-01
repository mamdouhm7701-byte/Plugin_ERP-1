/* شرح الملف: يتأكد أن مراجعة التقرير ترفض العنوان بلا بيانات والرقم في عمود خاطئ والإجماليات الخاطئة وتسرب سجل خارج الفلتر. */
package TestSupport;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.*;

public final class ReportTableAssertionsTest {
    @Test
    public void verticallyCentredShortCellsMatchTheirWrappedNeighbourWithoutTakingTheNextRow() {
        var cells =
                List.of(
                        cell("المتعامل", 200, 30),
                        cell("الصافي", 100, 30),
                        new Cell("عميل طويل", 200, 60, 70, 47, "page1"),
                        new Cell("115", 100, 66, 70, 23, "page1"),
                        new Cell("230", 100, 110, 70, 23, "page1"));
        var row = ReportTableAssertions.row(cells, "عميل طويل", "المتعامل");
        ReportTableAssertions.amount(cells, row, "الصافي", "115");
        Assert.expectThrows(
                AssertionError.class,
                () -> ReportTableAssertions.amount(cells, row, "الصافي", "230"));
    }

    @Test
    public void pageNumberCannotBeMistakenForInvoiceCode() {
        var cells =
                List.of(
                        cell("الكود", 200, 30),
                        cell("تاريخ الحركة", 100, 30),
                        cell("1", 200, 60),
                        cell("2026/11/01", 100, 60),
                        cell("1", 200, 120),
                        cell("تاريخ الطباعة", 100, 120));
        var row = ReportTableAssertions.row(cells, "1", "الكود", "تاريخ الحركة", "2026/11/01");
        Assert.assertEquals(row.y(), 60.0);
        Assert.expectThrows(
                AssertionError.class,
                () -> ReportTableAssertions.row(cells, "1", "الكود", "تاريخ الحركة", "2025/11/01"));
    }

    @Test
    public void wrappedItemNameStillMatchesAmountsOnTheSamePrintedRow() {
        var cells =
                List.of(
                        cell("اسم الصنف", 200, 30),
                        cell("الصافي", 100, 30),
                        new Cell("صنف التجربة الطويل", 200, 60, 70, 47, "page1"),
                        cell("115", 100, 63));
        var row = ReportTableAssertions.row(cells, "صنف التجربة الطويل", "اسم الصنف");
        ReportTableAssertions.amount(cells, row, "الصافي", "115");
    }

    private Cell cell(String text, double x, double y) {
        return new Cell(text, x, y, 70, 14, "page1");
    }

    private List<Cell> report() {
        return List.of(
                cell("المتعامل", 200, 30),
                cell("الصافي", 100, 30),
                cell("المدفوع", 0, 30),
                cell("عميل التجربة", 200, 60),
                cell("115", 100, 60),
                cell("40", 0, 60),
                cell("الإجمالي العام", 200, 90),
                cell("115", 100, 90),
                cell("40", 0, 90));
    }

    @Test
    public void readsOwnedRowAndAmountsUnderTheirHeaders() {
        var cells = report();
        var row = ReportTableAssertions.row(cells, "عميل التجربة", "المتعامل");
        ReportTableAssertions.amount(cells, row, "الصافي", "115");
        ReportTableAssertions.amount(cells, row, "المدفوع", "40");
        ReportTableAssertions.total(cells, "الإجمالي العام", "الصافي", "115");
    }

    @Test
    public void filterHeadingWithoutDataCannotPass() {
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        ReportTableAssertions.row(
                                List.of(cell("عميل التجربة", 200, 0), cell("المتعامل", 200, 30)),
                                "عميل التجربة",
                                "المتعامل"));
    }

    @Test
    public void amountInAnotherColumnCannotPass() {
        var cells = report();
        var row = ReportTableAssertions.row(cells, "عميل التجربة", "المتعامل");
        Assert.expectThrows(
                AssertionError.class,
                () -> ReportTableAssertions.amount(cells, row, "المدفوع", "115"));
        Assert.expectThrows(
                AssertionError.class,
                () -> ReportTableAssertions.amount(cells, row, "الباقي", "75"));
    }

    @Test
    public void duplicatedIdentityOrHeaderCannotPass() {
        var cells = new ArrayList<>(report());
        cells.add(cell("عميل التجربة", 200, 120));
        Assert.expectThrows(
                AssertionError.class,
                () -> ReportTableAssertions.row(cells, "عميل التجربة", "المتعامل"));
        cells.removeLast();
        var row = ReportTableAssertions.row(cells, "عميل التجربة", "المتعامل");
        cells.add(cell("الصافي", 100, 30));
        Assert.expectThrows(
                AssertionError.class, () -> ReportTableAssertions.column(cells, row, "الصافي"));
    }

    @Test
    public void wrongTotalAndLeakedControlRecordCannotPass() {
        Assert.expectThrows(
                AssertionError.class,
                () -> ReportTableAssertions.total(report(), "الإجمالي العام", "الصافي", "230"));
        Assert.expectThrows(
                AssertionError.class,
                () -> ReportTableAssertions.excludes(report(), "عميل التجربة"));
        ReportTableAssertions.excludes(report(), "عميل المقارنة");
    }
}
