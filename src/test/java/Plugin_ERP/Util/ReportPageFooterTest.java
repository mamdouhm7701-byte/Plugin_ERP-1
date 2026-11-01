/* شرح الملف: يتحقق أن رقم الصفحة يؤخذ من الرقم المجاور لكلمة صفحة، ولا يختلط بإجمالي الصفحات أو رقم الحساب أو تذييل آخر. */
package Plugin_ERP.Util;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.*;

public final class ReportPageFooterTest {
    private Cell cell(String text, double x, double y) {
        return new Cell(text, x, y, 10, 16, "document");
    }

    @Test
    public void totalCountMustFollowTheSlashAndCannotBeLessThanCurrentPage() {
        Assert.assertEquals(
                ReportPageFooter.totalPages(
                                List.of(
                                        cell("صفحة", 100, 500),
                                        cell("2", 89, 500),
                                        cell("/", 78, 500),
                                        cell("33", 67, 500)))
                        .orElseThrow(),
                33);
        Assert.assertTrue(
                ReportPageFooter.totalPages(
                                List.of(
                                        cell("صفحة", 100, 500),
                                        cell("2", 89, 500),
                                        cell("1", 78, 500)))
                        .isEmpty());
        Assert.assertTrue(
                ReportPageFooter.totalPages(
                                List.of(
                                        cell("صفحة", 100, 500),
                                        cell("2", 89, 500),
                                        cell("/", 78, 500),
                                        cell("1", 67, 500)))
                        .isEmpty());
    }

    @Test
    public void readsCurrentNumberRatherThanTotalPagesOrAccountCode() {
        Assert.assertEquals(
                ReportPageFooter.currentPage(
                                List.of(
                                        cell("صفحة", 100, 500),
                                        cell("2", 89, 500),
                                        cell("/", 78, 500),
                                        cell("33", 67, 500),
                                        cell("999", 89, 450)))
                        .orElseThrow(),
                2);
    }

    @Test
    public void missingAmbiguousOrInvalidFooterDoesNotConfirmNavigation() {
        Assert.assertTrue(ReportPageFooter.currentPage(List.of(cell("2", 89, 500))).isEmpty());
        Assert.assertTrue(
                ReportPageFooter.currentPage(
                                List.of(
                                        cell("صفحة", 100, 500),
                                        cell("صفحة", 100, 800),
                                        cell("2", 89, 500)))
                        .isEmpty());
        Assert.assertTrue(
                ReportPageFooter.currentPage(
                                List.of(
                                        cell("صفحة", 100, 500),
                                        cell("/", 89, 500),
                                        cell("2", 70, 500)))
                        .isEmpty());
        Assert.assertTrue(
                ReportPageFooter.currentPage(List.of(cell("صفحة", 100, 500), cell("0", 89, 500)))
                        .isEmpty());
        Assert.assertTrue(
                ReportPageFooter.currentPage(
                                List.of(
                                        cell("صفحة", 100, 500),
                                        new Cell("2", 89, 500, 10, 16, "other")))
                        .isEmpty());
    }
}
