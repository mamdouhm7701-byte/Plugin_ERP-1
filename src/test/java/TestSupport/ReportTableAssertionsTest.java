/* شرح الملف: يتأكد أن مراجعة التقرير ترفض العنوان بلا بيانات والرقم في عمود خاطئ والإجماليات الخاطئة وتسرب سجل خارج الفلتر. */
package TestSupport;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.*;

public final class ReportTableAssertionsTest {
    @Test
    public void excludedCustomerIgnoresFilterCaptionButRejectsItsActualTableRow() {
        var cells =
                new ArrayList<>(
                        List.of(
                                cell("العميل:", 300, 20), cell("QA-CUSTOMER", 100, 20),
                                cell("الكود", 200, 80), cell("العميل", 100, 80)));
        ReportTableAssertions.excludesRow(cells, "C-1", "الكود", "العميل", "QA-CUSTOMER");
        cells.add(cell("C-1", 200, 120));
        cells.add(cell("QA-CUSTOMER", 100, 120));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        ReportTableAssertions.excludesRow(
                                cells, "C-1", "الكود", "العميل", "QA-CUSTOMER"));
    }

    @Test
    public void excludedDocumentRowIgnoresPageNumberButRejectsMatchingDatedMovement() {
        var cells =
                new ArrayList<>(
                        List.of(
                                cell("الكود", 200, 20),
                                cell("التاريخ", 100, 20),
                                cell("1", 200, 160),
                                cell("صفحة", 100, 160)));
        ReportTableAssertions.excludesRow(cells, "1", "الكود", "التاريخ", "2026-11-03");
        cells.add(cell("1", 200, 60));
        cells.add(cell("2026-11-03", 100, 60));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        ReportTableAssertions.excludesRow(
                                cells, "1", "الكود", "التاريخ", "2026-11-03"));
        ReportTableAssertions.excludesRow(cells, "1", "الكود", "التاريخ", "2026-11-04");
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        ReportTableAssertions.excludesRow(
                                cells, "1", "missing", "التاريخ", "2026-11-03"));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        ReportTableAssertions.excludesRow(
                                cells, "1", "الكود", "missing", "2026-11-03"));
    }

    @Test
    public void wrappedBarcodeHeaderCanAnchorTheSamePrintedHeaderRowOnly() {
        var cells =
                List.of(
                        new Cell("باركود الصنف", 0, 20, 70, 38, "page1"),
                        new Cell("الاجمالي", 100, 27, 70, 20, "page1"),
                        new Cell("الاجمالي", 100, 62, 70, 20, "page1"),
                        cell("own-barcode", 0, 100),
                        cell("240", 100, 100));
        var row = cells.get(3);
        Assert.assertEquals(
                ReportTableAssertions.column(cells, row, "الاجمالي", "باركود الصنف"), "240");
        Assert.expectThrows(
                AssertionError.class,
                () -> ReportTableAssertions.column(cells, row, "missing-heading", "باركود الصنف"));
        var missingHeader = new ArrayList<>(cells);
        missingHeader.remove(1);
        Assert.expectThrows(
                AssertionError.class,
                () -> ReportTableAssertions.column(missingHeader, row, "الاجمالي", "باركود الصنف"));
    }

    @Test
    public void blankReportColumnRequiresHeaderAndRejectsSameRowContent() {
        var cells =
                new ArrayList<>(
                        List.of(
                                cell("المرجع", 0, 20),
                                cell("الكود", 200, 20),
                                cell("1", 200, 60),
                                cell("next-row-reference", 0, 100)));
        var row = cells.get(2);
        ReportTableAssertions.blank(cells, row, "المرجع");
        Assert.expectThrows(
                AssertionError.class,
                () -> ReportTableAssertions.blank(cells, row, "missing-header"));
        cells.add(cell("unexpected-reference", 0, 60));
        Assert.expectThrows(
                AssertionError.class, () -> ReportTableAssertions.blank(cells, row, "المرجع"));
    }

    @Test
    public void repeatedTransferTypeLabelsKeepSourceAndDestinationSeparate() {
        var cells =
                List.of(
                        cell("نوع الحركة", 0, 20),
                        cell("الى", 80, 20),
                        cell("نوع الحركة", 200, 20),
                        cell("من", 280, 20),
                        cell("الكود", 400, 20),
                        cell("بنك", 0, 60),
                        cell("own-bank", 80, 60),
                        cell("خزنة", 200, 60),
                        cell("own-safe", 280, 60),
                        cell("1", 400, 60));
        var row = cells.getLast();
        ReportTableAssertions.textLeftOf(cells, row, "نوع الحركة", "من", "خزنة");
        ReportTableAssertions.textLeftOf(cells, row, "نوع الحركة", "الى", "بنك");
        Assert.expectThrows(
                AssertionError.class,
                () -> ReportTableAssertions.textLeftOf(cells, row, "نوع الحركة", "من", "بنك"));
        Assert.expectThrows(
                AssertionError.class,
                () -> ReportTableAssertions.text(cells, row, "نوع الحركة", "خزنة"));
    }

    @Test
    public void groupedDebitCannotComeFromAnotherBalanceGroup() {
        var cells =
                List.of(
                        new Cell("الرصيد الحالي", 0, 20, 160, 20, "page1"),
                        new Cell("الرصيد السابق", 200, 20, 160, 20, "page1"),
                        cell("دائن", 0, 45),
                        cell("مدين", 80, 45),
                        cell("دائن", 200, 45),
                        cell("مدين", 280, 45),
                        cell("الحساب", 400, 80),
                        cell("0", 0, 80),
                        cell("345", 80, 80),
                        cell("0", 200, 80),
                        cell("115", 280, 80));
        var row = cells.get(6);
        ReportTableAssertions.groupedAmount(cells, row, "الرصيد الحالي", "مدين", "345");
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        ReportTableAssertions.groupedAmount(
                                cells, row, "الرصيد الحالي", "مدين", "115"));
    }

    @Test
    public void narrowRightAlignedTotalBelongsToItsContainingColumnOnly() {
        var cells =
                List.of(
                        new Cell("الرصيد الحالي", 537, 30, 127, 23, "page1"),
                        new Cell("الصافي", 670, 30, 127, 23, "page1"),
                        new Cell("الإجمالي", 1000, 90, 80, 23, "page1"),
                        new Cell("997.00", 604, 90, 39, 23, "page1"),
                        new Cell("-300", 671, 90, 127, 23, "page1"));
        ReportTableAssertions.total(cells, "الإجمالي", "الرصيد الحالي", "997");
        Assert.expectThrows(
                AssertionError.class,
                () -> ReportTableAssertions.total(cells, "الإجمالي", "الصافي", "997"));
    }

    @Test
    public void followingRowUsesTheSameColumnAndPageAndRequiresARealNextValue() {
        var cells =
                List.of(
                        cell("كمية المبيعات", 100, 30),
                        cell("الصنف", 200, 30),
                        cell("صنف التجربة", 200, 60),
                        cell("3", 100, 60),
                        cell("999", 200, 90),
                        cell("3", 100, 100),
                        new Cell("40", 100, 80, 70, 20, "other-page"));
        var row = ReportTableAssertions.row(cells, "صنف التجربة", "الصنف");
        Assert.assertEquals(
                ReportTableAssertions.nextRow(cells, row, "كمية المبيعات"), cells.get(5));
        Assert.expectThrows(
                AssertionError.class,
                () -> ReportTableAssertions.nextRow(cells.subList(0, 4), row, "كمية المبيعات"));
    }

    @Test
    public void wrappedBarcodeFromThePreviousRowCannotReplaceTheCurrentBarcode() {
        var cells =
                List.of(
                        cell("الصنف", 200, 30),
                        cell("الباركود", 100, 30),
                        cell("صنف سابق", 200, 60),
                        new Cell("OLD-BARCODE", 100, 60, 70, 70, "page1"),
                        cell("الصنف المطلوب", 200, 110),
                        new Cell("CURRENT-BARCODE", 100, 110, 70, 70, "page1"));
        var row = ReportTableAssertions.row(cells, "الصنف المطلوب", "الصنف");
        ReportTableAssertions.text(cells, row, "الباركود", "CURRENT-BARCODE");
        Assert.expectThrows(
                AssertionError.class,
                () -> ReportTableAssertions.text(cells, row, "الباركود", "OLD-BARCODE"));
    }

    @Test
    public void repeatedValueHeadersRequireAnExplicitNeighbour() {
        var cells =
                List.of(
                        cell("رصيد اول الفترة", 300, 30),
                        cell("القيمة", 200, 30),
                        cell("رصيد اخر الفترة", 100, 30),
                        cell("القيمة", 0, 30),
                        cell("1000", 300, 60),
                        cell("100000", 200, 60),
                        cell("900", 100, 60),
                        cell("90000", 0, 60));
        var row = cells.get(4);
        ReportTableAssertions.amountLeftOf(cells, row, "القيمة", "رصيد اول الفترة", "100000");
        ReportTableAssertions.amountLeftOf(cells, row, "القيمة", "رصيد اخر الفترة", "90000");
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        ReportTableAssertions.amountLeftOf(
                                cells, row, "القيمة", "رصيد اخر الفترة", "100000"));
    }

    @Test
    public void ArabicHeadingElongationDoesNotHideTheActualColumn() {
        var cells =
                List.of(
                        cell("الصنــــف", 200, 30),
                        cell("الرصيد", 100, 30),
                        cell("صنف التجربة", 200, 60),
                        cell("1000", 100, 60));
        var row = ReportTableAssertions.row(cells, "صنف التجربة", "الصنف");
        ReportTableAssertions.amount(cells, row, "الرصيد", "1000");
    }

    @Test
    public void groupIdentityMustBeBesideItsLabelOnTheSamePage() {
        var cells = List.of(cell("الصنف", 200, 30), cell("صنف التجربة", 100, 30));
        ReportTableAssertions.labeledText(cells, "الصنف", "صنف التجربة");
        Assert.expectThrows(
                AssertionError.class,
                () -> ReportTableAssertions.labeledText(cells, "الصنف", "صنف آخر"));
    }

    @Test
    public void groupLabelCannotReplaceTheActualTableHeading() {
        var cells =
                List.of(
                        cell("الملاحظات", 200, 30),
                        cell("نوع الدفع", 100, 30),
                        cell("نوع الدفع", 300, 50),
                        cell("ملاحظات السند", 200, 80),
                        cell("دفع التجربة", 100, 80),
                        cell("قيمة أخرى", 300, 80));
        var row = ReportTableAssertions.row(cells, "ملاحظات السند", "الملاحظات");
        Assert.assertEquals(
                ReportTableAssertions.column(cells, row, "نوع الدفع", "الملاحظات"), "دفع التجربة");
        Assert.expectThrows(
                AssertionError.class,
                () -> ReportTableAssertions.column(cells, row, "نوع الدفع", "عنوان غير موجود"));
    }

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
