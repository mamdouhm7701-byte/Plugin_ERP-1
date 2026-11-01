/* شرح الملف: يراجع ملف إكسيل الرواتب وطباعة راتب واحد من صفه الحقيقي. لكل مراجعة موظف وراتب مستقلان، وتزال بيانات التجربة بعد انتهاء الحالة. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class HrPayrollOutputTest extends HrCaseTest {
    @Test
    public void payrollExcelMatchesEveryDisplayedColumn() throws Exception {
        var employee = data.employee();
        var salary = data.payrolls().create(employee, 2026, 1);
        var row = new HrPayrollPage(driver).displayed(salary.get("code"));
        var labels = new HrTablePage(driver);
        TestSupport.DisplayedRowAssertions.text(row, employee.name(), labels.label("employeeName"));
        TestSupport.DisplayedRowAssertions.amount(row, "3000", labels.label("netSalary"));
        TestSupport.DisplayedRowAssertions.amount(row, "1", labels.label("month"));
        TestSupport.DisplayedRowAssertions.amount(row, "2026", labels.label("year"));
        TestSupport.DisplayedRowAssertions.text(
                row, labels.label("unPosted"), labels.label("isPosted"));
        var expected = new LinkedHashMap<>(row);
        for (String action : List.of("actions", "الإجراءات", "العمليات", ""))
            expected.remove(action);
        HrExportAssertions.workbookRow(
                new HrTableExportPage(driver).download("excel"),
                salary.get("code").toString(),
                expected);
    }

    @Test
    public void printsExactEmployeePayrollFromItsRow() throws Exception {
        var employee = data.employee();
        var salary = data.payrolls().create(employee, 2026, 1);
        try (var report = new HrPayrollPage(driver).print(employee.id(), salary)) {
            var cells = report.cells();
            Assert.assertTrue(
                    cells.stream()
                            .anyMatch(
                                    c ->
                                            c.text()
                                                    .replaceAll("\\s+", "")
                                                    .contains(
                                                            employee.name()
                                                                    .replaceAll("\\s+", ""))),
                    "طباعة صف الراتب لا تعرض بيانات موظف التجربة");
            HrReportAssertions.rowAmount(
                    cells, HrReportAssertions.employeeRow(cells, employee.name()), "3000");
        }
    }
}
