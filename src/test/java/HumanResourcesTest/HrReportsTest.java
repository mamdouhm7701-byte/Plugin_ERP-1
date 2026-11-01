/* شرح الملف: يراجع تقارير HR الفعلية بموظف وحركات معروفة، ويطبق فلتر الموظف ويتحقق من ظهوره واستبعاد موظف التجربة الآخر. وجود عنوان التقرير وحده لا يكفي للنجاح. مراجعة أعمدة الأرقام التفصيلية تضاف بعد فحص التخطيط الحي لكل تقرير. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrReportsTest extends HrCaseTest {
    @DataProvider
    public Object[][] employeeReports() {
        return new Object[][] {
            {HrReportPage.Report.EMPLOYEES},
            {HrReportPage.Report.EMPLOYEE_DATA},
            {HrReportPage.Report.RESIDENCE}
        };
    }

    @Test(dataProvider = "employeeReports")
    @Story("تقرير الموظف يعرض بياناته ويستبعد موظفًا آخر")
    public void employeeReportHonoursSelectedEmployee(HrReportPage.Report kind) throws Exception {
        var employee =
                data.employee(
                        Map.of(
                                "residenceNumber",
                                "1234567890",
                                "residenceExpirationDate",
                                "2026-11-30"));
        var other =
                data.employee(
                        Map.of(
                                "residenceNumber",
                                "1234567891",
                                "residenceExpirationDate",
                                "2026-11-30"));
        try (var report = new HrReportPage(driver)) {
            report.open(kind);
            report.choose("employee", employee.name());
            Allure.step(
                    "عرض تقرير "
                            + new HrTablePage(driver).label(kind.key)
                            + " للموظف "
                            + employee.name()
                            + " وحده");
            report.show(employee.id(), null);
            var cells = report.cells();
            var row =
                    HrReportAssertions.employeeRow(
                            cells,
                            employee.name(),
                            kind == HrReportPage.Report.RESIDENCE ? "الاسم" : "إسم الموظف");
            Assert.assertFalse(
                    cells.stream().anyMatch(c -> c.text().contains(other.name())),
                    "تقرير الموظف أعاد بيانات موظف خارج الفلتر");
            if (kind == HrReportPage.Report.RESIDENCE)
                Assert.assertEquals(
                        HrReportAssertions.column(cells, row, "رقم الإقامة"),
                        "1234567890",
                        "رقم الإقامة تحت عموده الصحيح لا يطابق موظف التجربة");
        }
    }
}
