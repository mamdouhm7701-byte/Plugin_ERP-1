/* شرح الملف: يراجع بيانات تقارير الاستحقاقات والاستقطاعات والسلف والرواتب والإجازات بحركات معروفة. كل تقرير وحالة طباعة مستقلة، ولا ينجح بظهور اسم الموظف في عنوان الفلتر فقط. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.util.*;
import org.testng.annotations.*;

public final class HrMovementReportsTest extends HrCaseTest {
    @DataProvider
    public Object[][] movementReports() {
        return new Object[][] {
            {HrReportPage.Report.EARNINGS, "100"},
            {HrReportPage.Report.DEDUCTIONS, "50"},
            {HrReportPage.Report.ADVANCES, "600"}
        };
    }

    @Test(dataProvider = "movementReports")
    @Story("تقرير حركة الموظف يعرض قيمة الحركة المعروفة")
    public void movementReportContainsOwnedAmount(HrReportPage.Report kind, String amount)
            throws Exception {
        var employee = data.employee();
        if (kind == HrReportPage.Report.ADVANCES) data.movements().advance(employee);
        else {
            String type = kind == HrReportPage.Report.EARNINGS ? "earning" : "deduction";
            var item =
                    data.master(
                            HrMasterScreen.SALARY_ITEMS,
                            Map.of("itemType", type, "nature", "value"));
            data.movements().adjustment(employee, item, type, "value", amount, amount);
        }
        try (var report = new HrReportPage(driver)) {
            report.open(kind);
            report.choose("employee", employee.name());
            for (String key : List.of("fromMonth", "toMonth")) report.choose(key, "يناير");
            for (String key : List.of("fromYear", "toYear")) report.choose(key, "2026");
            Allure.step("عرض حركة الموظف " + employee.name() + " في يناير 2026 بقيمة " + amount);
            report.show(employee.id(), null);
            var cells = report.cells();
            var row = HrReportAssertions.employeeRow(cells, employee.name());
            HrReportAssertions.rowAmount(cells, row, amount);
        }
    }

    @DataProvider
    public Object[][] payrollModes() {
        return new Object[][] {{"printTotal"}, {"printDetails"}};
    }

    @Test(dataProvider = "payrollModes")
    @Story("طباعة راتب الموظف للشهر المختار تعرض الأساسي الصحيح")
    public void payrollReportContainsCalculatedSalary(String mode) throws Exception {
        var employee = data.employee();
        data.payrolls().create(employee, 2026, 1);
        try (var report = new HrReportPage(driver)) {
            report.open(HrReportPage.Report.PAYROLL);
            report.choose("employee", employee.name());
            report.choose("month", "يناير");
            report.choose("year", "2026");
            Allure.step(
                    "طباعة راتب يناير 2026 للموظف " + employee.name() + "؛ الأساسي والصافي 3000");
            report.show(employee.id(), mode);
            var cells = report.cells();
            if (mode.equals("printDetails")) {
                HrReportAssertions.payrollDetail(cells, employee.name(), "3000");
            } else {
                var row = HrReportAssertions.employeeRow(cells, employee.name());
                HrReportAssertions.rowAmount(cells, row, "3000");
            }
        }
    }

    @Test
    @Story("تقرير الإجازات يعرض رصيد الموظف الفعلي والمتاح والمستهلك")
    public void vacationReportContainsEmployeeBalance() throws Exception {
        var vacation = data.master(HrMasterScreen.VACATION_TYPES);
        var employee =
                data.employee(
                        Map.of(
                                "vacationsBalances",
                                List.of(HrEmployeeTabData.balance(vacation, 10))));
        try (var report = new HrReportPage(driver)) {
            report.open(HrReportPage.Report.VACATIONS);
            report.choose("employee", employee.name());
            report.show(employee.id(), null);
            var cells = report.cells();
            var row = HrReportAssertions.employeeRow(cells, employee.name());
            org.testng.Assert.assertEquals(
                    HrReportAssertions.column(cells, row, "نوع الأجازة"), vacation.name());
            for (String key : List.of("الرصيد القيدي", "الرصيد المتاح"))
                TestSupport.DecimalAmountAssertions.amount(
                        HrReportAssertions.column(cells, row, key), "10");
            TestSupport.DecimalAmountAssertions.amount(
                    HrReportAssertions.column(cells, row, "الرصيد المستهلك"), "0");
        }
    }
}
