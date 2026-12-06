/* شرح الملف: يتأكد أن مراجعة التقرير ترفض عنوان الفلتر وحده والصف المكرر وقراءة مبلغ من عمود مختلف. يعمل محليًا دون برنامج الموظفين أو بياناته. */
package HumanResourcesTest;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class HrReportAssertionsTest {
    @Test
    public void payrollDetailRequiresEmployeeIdentityAndItsLabeledTotal() {
        var cells =
                List.of(
                        cell("اسم الموظف", 300, 100),
                        cell("QA-HR-employee", 200, 101),
                        cell("إجمالي الراتب", 300, 145),
                        cell("3,000.00", 200, 146));
        HrReportAssertions.payrollDetail(cells, "QA-HR-employee", "3000");
        Assert.expectThrows(
                AssertionError.class,
                () -> HrReportAssertions.payrollDetail(cells, "another-employee", "3000"));
        Assert.expectThrows(
                AssertionError.class,
                () -> HrReportAssertions.payrollDetail(cells, "QA-HR-employee", "999"));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        HrReportAssertions.payrollDetail(
                                List.of(
                                        cell("QA-HR-employee", 200, 50),
                                                cell("اسم الموظف", 300, 100),
                                        cell("إجمالي الراتب", 300, 145), cell("3000", 200, 146)),
                                "QA-HR-employee",
                                "3000"));
    }

    private Cell cell(String text, double x, double y) {
        return new Cell(text, x, y, 80, 15, "page");
    }

    @Test
    public void filterNameAboveTableCannotPassForAnEmployeeRow() {
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        HrReportAssertions.employeeRow(
                                List.of(
                                        cell("QA-HR-employee", 200, 50),
                                        cell("إسم الموظف", 200, 100)),
                                "QA-HR-employee",
                                "إسم الموظف"));
    }

    @Test
    public void columnReadsOnlyTheOwnedRowUnderItsHeading() {
        var cells =
                List.of(
                        cell("QA-HR-employee", 300, 30),
                        cell("إسم الموظف", 300, 100),
                        cell("القيمة", 100, 100),
                        cell("QA-HR-employee", 300, 130),
                        cell("100.00", 100, 130),
                        cell("999.00", 100, 160));
        var row = HrReportAssertions.employeeRow(cells, "QA-HR-employee", "إسم الموظف");
        Assert.assertEquals(HrReportAssertions.column(cells, row, "القيمة"), "100.00");
    }

    @Test
    public void repeatedOrMissingEmployeeRowsFailClearly() {
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        HrReportAssertions.employeeRow(
                                List.of(
                                        cell("الاسم", 200, 100),
                                        cell("QA-HR-employee", 200, 130),
                                        cell("QA-HR-employee", 200, 160)),
                                "QA-HR-employee",
                                "الاسم"));
        var cells = List.of(cell("الاسم", 200, 100), cell("QA-HR-employee", 200, 130));
        Assert.expectThrows(
                AssertionError.class,
                () -> HrReportAssertions.column(cells, cells.get(1), "القيمة"));
    }
}
