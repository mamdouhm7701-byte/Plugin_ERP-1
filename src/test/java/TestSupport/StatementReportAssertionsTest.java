/* شرح الملف: يراجع أن قراءة القوائم المالية لا تخلط المبلغ بكود الحساب أو بصف أو صفحة أو جانب آخر من الميزانية، ولا تقبل عنوانًا بدل صف الحساب. */
package TestSupport;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.*;

public final class StatementReportAssertionsTest {
    private Cell c(String text, double x, double y, double width, double height, String page) {
        return new Cell(text, x, y, width, height, page);
    }

    private Cell header() {
        return c("اسم الحساب", 100, 20, 100, 20, "printed-1");
    }

    private Cell name() {
        return c("حساب التجربة", 100, 60, 100, 40, "printed-1");
    }

    private Cell code() {
        return c("1701", 220, 60, 60, 20, "printed-1");
    }

    @Test
    public void amountComesFromSameAccountRowAndCode() {
        var cells = List.of(header(), name(), code(), c("-300.00", 20, 60, 70, 20, "printed-1"));
        StatementReportAssertions.accountAmount(cells, "حساب التجربة", "1701", "-300");
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        StatementReportAssertions.accountAmount(
                                cells, "حساب التجربة", "1702", "-300"));
    }

    @Test
    public void titleAndCodeAboveTableCannotBeAnAccountRow() {
        var cells =
                List.of(
                        c("حساب التجربة", 100, 0, 100, 20, "printed-1"),
                        c("1701", 220, 0, 60, 20, "printed-1"),
                        header(),
                        c("300", 20, 0, 70, 20, "printed-1"));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        StatementReportAssertions.accountAmount(
                                cells, "حساب التجربة", "1701", "300"));
    }

    @Test
    public void neighboringPanelAmountCannotReplaceOwnAmount() {
        var cells =
                List.of(
                        header(),
                        name(),
                        code(),
                        c("-300", 20, 60, 70, 20, "printed-1"),
                        c("-60", -100, 60, 70, 20, "printed-1"));
        StatementReportAssertions.accountAmount(cells, "حساب التجربة", "1701", "-300");
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        StatementReportAssertions.accountAmount(
                                cells, "حساب التجربة", "1701", "-60"));
    }

    @Test
    public void wrappedNameDoesNotConsumeNextRowsAmount() {
        var cells =
                List.of(
                        header(),
                        name(),
                        code(),
                        c("240", 20, 60, 70, 20, "printed-1"),
                        c("60", 20, 90, 70, 20, "printed-1"));
        StatementReportAssertions.accountAmount(cells, "حساب التجربة", "1701", "240");
    }

    @Test
    public void anotherPrintedPageCannotSupplyMissingAmount() {
        var cells = List.of(header(), name(), code(), c("300", 20, 60, 70, 20, "printed-2"));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        StatementReportAssertions.accountAmount(
                                cells, "حساب التجربة", "1701", "300"));
    }

    @Test
    public void continuationPageUsesExplicitPrintedPageScopeAndItsOwnCode() {
        var cells =
                List.of(
                        header(),
                        c("حساب التجربة", 100, 60, 100, 40, "printed-2"),
                        c("1701", 220, 60, 60, 20, "printed-2"),
                        c("-45", 20, 60, 70, 20, "printed-2"));
        StatementReportAssertions.accountAmount(cells, "حساب التجربة", "1701", "-45");
    }

    @Test
    public void ambiguousAmountsFailInsteadOfTakingFirst() {
        var cells =
                List.of(
                        header(),
                        name(),
                        code(),
                        c("300", 20, 60, 70, 20, "printed-1"),
                        c("300", 20, 60, 70, 20, "printed-1"));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        StatementReportAssertions.accountAmount(
                                cells, "حساب التجربة", "1701", "300"));
    }

    @Test
    public void labeledTotalCannotUseSameNumberFromAnotherRow() {
        var cells =
                List.of(
                        c("صافي ربح", 100, 160, 100, 20, "printed-1"),
                        c("-60", 20, 120, 70, 20, "printed-1"),
                        c("-300", 20, 160, 70, 20, "printed-1"));
        StatementReportAssertions.total(cells, "صافي ربح", "-300");
        Assert.expectThrows(
                AssertionError.class,
                () -> StatementReportAssertions.total(cells, "صافي ربح", "-60"));
    }

    @Test
    public void indentedParentReadsItsOwnDisplayedValueNotItsChildOrGrandTotal() {
        var cells =
                List.of(
                        c("اسم الحساب", 883, 315, 304, 23, "printed-1"),
                        c("حساب الإيراد الرئيسي", 858, 347, 190, 47, "printed-1"),
                        c("43283104", 1195, 347, 134, 23, "printed-1"),
                        c("-60.00", 571, 347, 88, 23, "printed-1"),
                        c("الحساب الفرعي", 883, 404, 304, 47, "printed-1"),
                        c("4328310401", 1195, 404, 134, 23, "printed-1"),
                        c("-300.00", 718, 404, 159, 23, "printed-1"));
        Assert.assertEquals(
                StatementReportAssertions.accountValue(cells, "حساب الإيراد الرئيسي", "43283104"),
                "-60.00");
        StatementReportAssertions.accountAmount(cells, "الحساب الفرعي", "4328310401", "-300");
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        StatementReportAssertions.accountAmount(
                                cells, "حساب الإيراد الرئيسي", "43283104", "-300"));
    }

    @Test
    public void generatedIdentifierCanWrapAcrossPrintedLinesWithoutLosingItsCode() {
        var cells =
                List.of(
                        header(),
                        c("QA-SL-report-\nrevenue-123", 100, 60, 100, 40, "printed-1"),
                        code(),
                        c("-300", 20, 60, 70, 20, "printed-1"));
        StatementReportAssertions.accountAmount(cells, "QA-SL-report-revenue-123", "1701", "-300");
    }

    @Test
    public void humanAccountNamesDoNotIgnoreMeaningfulWordSpaces() {
        var cells =
                List.of(
                        header(),
                        c("شركة أب", 100, 60, 100, 40, "printed-1"),
                        code(),
                        c("300", 20, 60, 70, 20, "printed-1"));
        Assert.expectThrows(
                AssertionError.class,
                () -> StatementReportAssertions.accountAmount(cells, "شركة أ ب", "1701", "300"));
    }

    @Test
    public void invisibleDirectionMarksDoNotChangeGeneratedAccountIdentity() {
        var cells =
                List.of(
                        header(),
                        c("QA-SL-report-\u00adrevenue-123", 100, 60, 100, 40, "printed-1"),
                        c("\u200e1701", 220, 60, 60, 20, "printed-1"),
                        c("-300", 20, 60, 70, 20, "printed-1"));
        StatementReportAssertions.accountAmount(cells, "QA-SL-report-revenue-123", "1701", "-300");
    }
}
