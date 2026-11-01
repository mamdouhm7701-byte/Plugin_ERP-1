/* شرح الملف: يراجع إجمالي راتب موظف التجربة خلال السنة من راتبين معروفين، ويقارن شهري يناير وفبراير والإجمالي في صف الموظف نفسه. لا يعتمد على اسم الموظف في عنوان التقرير. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.Allure;
import org.testng.annotations.Test;

public final class HrAnnualSalaryReportTest extends HrCaseTest {
    @Test
    public void annualReportSeparatesMonthsAndSumsEmployeeSalary() throws Exception {
        var employee = data.employee();
        data.payrolls().create(employee, 2026, 1);
        data.payrolls().create(employee, 2026, 2);
        try (var report = new HrReportPage(driver)) {
            report.open(HrReportPage.Report.SALARY_TOTALS);
            report.choose("year", "2026");
            Allure.step(
                    "عرض إجمالي رواتب 2026؛ الموظف "
                            + employee.name()
                            + " له يناير 3000 وفبراير 3000، والإجمالي 6000");
            report.show(null, null);
            var cells = report.cells();
            var row = HrReportAssertions.employeeRow(cells, employee.name());
            for (var month : java.util.Map.of("يناير", "3000", "فبراير", "3000").entrySet())
                TestSupport.DecimalAmountAssertions.amount(
                        HrReportAssertions.column(cells, row, month.getKey()), month.getValue());
            TestSupport.DecimalAmountAssertions.amount(
                    HrReportAssertions.column(cells, row, "الإجمالي"), "6000");
        }
    }
}
