/* شرح الملف: يراجع فلاتر الإدارة والقسم وموقف العمل في تقارير الموظفين بموظفين داخل الفلتر وخارجه. يشترط وجود صف بيانات فعلي للموظف المطلوب واستبعاد الموظف الآخر. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrEmployeeReportFiltersTest extends HrCaseTest {
    @DataProvider
    public Object[][] referenceFilters() {
        return new Object[][] {
            {HrReportPage.Report.EMPLOYEES, "department", HrMasterScreen.DEPARTMENTS},
            {HrReportPage.Report.EMPLOYEES, "division", HrMasterScreen.DIVISIONS},
            {HrReportPage.Report.EMPLOYEE_DATA, "department", HrMasterScreen.DEPARTMENTS},
            {HrReportPage.Report.EMPLOYEE_DATA, "division", HrMasterScreen.DIVISIONS}
        };
    }

    @Test(dataProvider = "referenceFilters")
    public void referenceFilterIncludesOnlyItsEmployee(
            HrReportPage.Report kind, String key, HrMasterScreen screen) throws Exception {
        var reference = data.master(screen);
        var employee = data.employee(Map.of(key + "Id", reference.id()));
        var other = data.employee();
        try (var report = new HrReportPage(driver)) {
            report.open(kind);
            report.choose(key, reference.name());
            report.show(null, null);
            var cells = report.cells();
            HrReportAssertions.employeeRow(cells, employee.name());
            Assert.assertFalse(
                    cells.stream().anyMatch(c -> c.text().contains(other.name())),
                    "التقرير أعاد موظفًا خارج فلتر " + key);
        }
    }

    @DataProvider
    public Object[][] statusFilters() {
        return new Object[][] {
            {HrReportPage.Report.EMPLOYEES, "active"},
            {HrReportPage.Report.EMPLOYEES, "suspended"},
            {HrReportPage.Report.EMPLOYEES, "all"},
            {HrReportPage.Report.EMPLOYEE_DATA, "active"},
            {HrReportPage.Report.EMPLOYEE_DATA, "suspended"},
            {HrReportPage.Report.EMPLOYEE_DATA, "all"}
        };
    }

    @Test(dataProvider = "statusFilters")
    public void statusFilterMatchesEmployeeWorkStatus(HrReportPage.Report kind, String status)
            throws Exception {
        var department = data.master(HrMasterScreen.DEPARTMENTS);
        var active = data.employee(Map.of("departmentId", department.id(), "isSuspended", false));
        var suspended = data.employee(Map.of("departmentId", department.id(), "isSuspended", true));
        try (var report = new HrReportPage(driver)) {
            report.open(kind);
            report.choose("department", department.name());
            if (status.equals("all")) report.check("includeSuspendedEmployees", true);
            if (status.equals("suspended")) report.check("suspendedEmployeesOnly", true);
            report.show(null, null);
            var cells = report.cells();
            for (var employee : List.of(active, suspended)) {
                boolean included =
                        status.equals("all")
                                || (status.equals("active") && employee == active)
                                || (status.equals("suspended") && employee == suspended);
                if (included) HrReportAssertions.employeeRow(cells, employee.name());
                else
                    Assert.assertFalse(
                            cells.stream().anyMatch(c -> c.text().contains(employee.name())),
                            "التقرير أعاد موظفًا بموقف عمل مستبعد");
            }
        }
    }
}
