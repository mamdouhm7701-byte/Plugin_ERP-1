/* شرح الملف: يراجع كل حقل فلترة ظاهر في تقارير HR على حدة، ويؤكد وصول الاختيار نفسه إلى التقرير المفتوح. مراجعة الصفوف والأرقام داخل التقرير حالات منفصلة؛ هذا الملف لا يعتبر صحة الفلتر دليلًا على صحة البيانات. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.Allure;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrReportParameterFiltersTest extends HrCaseTest {
    @DataProvider
    public Object[][] filters() {
        var rows = new ArrayList<Object[]>();
        for (var report : HrReportPage.Report.values()) {
            if (report != HrReportPage.Report.SALARY_TOTALS)
                rows.add(new Object[] {report, "employee"});
            if (report != HrReportPage.Report.RESIDENCE
                    && report != HrReportPage.Report.SALARY_TOTALS)
                for (String field : List.of("department", "division"))
                    rows.add(new Object[] {report, field});
            if (List.of(
                            HrReportPage.Report.EARNINGS,
                            HrReportPage.Report.DEDUCTIONS,
                            HrReportPage.Report.ADVANCES)
                    .contains(report))
                for (String field : List.of("job", "fromMonth", "toMonth", "fromYear", "toYear"))
                    rows.add(new Object[] {report, field});
            if (report == HrReportPage.Report.EMPLOYEES)
                for (String field : List.of("fromDate", "toDate"))
                    rows.add(new Object[] {report, field});
            if (report == HrReportPage.Report.RESIDENCE)
                for (String field :
                        List.of(
                                "fromHireDate",
                                "toHireDate",
                                "fromResidenceDate",
                                "toResidenceDate")) rows.add(new Object[] {report, field});
            if (report == HrReportPage.Report.PAYROLL)
                for (String field : List.of("month", "year"))
                    rows.add(new Object[] {report, field});
            if (report == HrReportPage.Report.SALARY_TOTALS)
                rows.add(new Object[] {report, "year"});
            if (report == HrReportPage.Report.VACATIONS)
                rows.add(new Object[] {report, "VacationType"});
            rows.add(new Object[] {report, "includeSuspendedEmployees"});
            rows.add(new Object[] {report, "suspendedEmployeesOnly"});
        }
        return rows.toArray(Object[][]::new);
    }

    @Test(dataProvider = "filters")
    public void selectedFilterReachesOpenedReport(HrReportPage.Report kind, String field)
            throws Exception {
        String parameter = field;
        Object expected;
        String choice = null;
        HrTestData.Record employee = null;
        if (field.equals("employee")) {
            employee = data.employee();
            expected = employee.id();
            choice = employee.name();
            parameter = "employeeId";
        } else if (List.of("department", "division", "job", "VacationType").contains(field)) {
            var screen =
                    switch (field) {
                        case "department" -> HrMasterScreen.DEPARTMENTS;
                        case "division" -> HrMasterScreen.DIVISIONS;
                        case "job" -> HrMasterScreen.JOBS;
                        default -> HrMasterScreen.VACATION_TYPES;
                    };
            var record = data.master(screen);
            expected = record.id();
            choice = record.name();
            parameter = field.equals("VacationType") ? "vacationId" : field + "Id";
        } else if (field.equals("includeSuspendedEmployees")
                || field.equals("suspendedEmployeesOnly")) {
            parameter = "isSuspended";
            expected = field.equals("suspendedEmployeesOnly") ? true : null;
        } else if (field.toLowerCase(Locale.ROOT).contains("date")) {
            expected = field.startsWith("to") ? "2026-11-30" : "2026-02-01";
        } else if (field.toLowerCase(Locale.ROOT).contains("month")) {
            expected = field.startsWith("to") ? 2 : 1;
            choice = field.startsWith("to") ? "فبراير" : "يناير";
            if (field.equals("month")) parameter = "fromMonth";
        } else {
            expected = field.startsWith("to") ? 2026 : 2025;
            choice = expected.toString();
            if (field.equals("year") && kind == HrReportPage.Report.PAYROLL) parameter = "fromYear";
        }
        if (kind == HrReportPage.Report.EMPLOYEES
                && (field.equals("fromDate") || field.equals("toDate")))
            parameter = field.equals("fromDate") ? "fromHireDate" : "toHireDate";
        if (List.of(
                        HrReportPage.Report.EARNINGS,
                        HrReportPage.Report.DEDUCTIONS,
                        HrReportPage.Report.ADVANCES)
                .contains(kind)) {
            if (field.equals("department")) parameter = "managementId";
            if (field.equals("division")) parameter = "departmentId";
        }
        try (var report = new HrReportPage(driver)) {
            report.open(kind);
            Allure.step(
                    "اختيار فلتر "
                            + new HrTablePage(driver).label(field)
                            + " بالقيمة "
                            + Objects.toString(
                                    choice, Objects.toString(expected, "جميع الموظفين")));
            if (field.equals("includeSuspendedEmployees") || field.equals("suspendedEmployeesOnly"))
                report.check(field, true);
            else if (field.toLowerCase(Locale.ROOT).contains("date"))
                report.date(field, expected.toString());
            else report.choose(field, choice);
            report.show(
                    employee == null ? null : employee.id(),
                    kind == HrReportPage.Report.PAYROLL ? "printTotal" : null);
            var filters = report.requestedFilters();
            Allure.addAttachment(
                    "الفلاتر المرسلة للتقرير",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(filters),
                    ".json");
            Assert.assertTrue(
                    filters.containsKey(parameter), "لم يصل اختيار الفلتر إلى التقرير: " + field);
            Object actual = filters.get(parameter);
            if (expected == null) Assert.assertNull(actual, "اختيار جميع الموظفين لم يصل للتقرير");
            else if (field.toLowerCase(Locale.ROOT).contains("date"))
                Assert.assertTrue(
                        Objects.toString(actual, "").startsWith(expected.toString()),
                        "تاريخ الفلتر في التقرير لا يطابق المختار");
            else
                Assert.assertEquals(
                        Objects.toString(actual),
                        expected.toString(),
                        "قيمة فلتر التقرير لا تطابق الاختيار: " + field);
        }
    }
}
