/* شرح الملف: حالات مستقلة لإحصائيات الموظفين في إدارة تجربة معزولة. تراجع عدد الجميع والنشطين والموقوفين والذكور والإناث من موظفين معروفين، وتستبعد موظف إدارة أخرى. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.util.*;
import org.testng.annotations.*;

public final class HrDashboardTest extends HrCaseTest {
    @DataProvider
    public Object[][] counts() {
        return new Object[][] {
            {"allEmployess", "2"},
            {"activeEmployees", "1"},
            {"suspendedEmployees", "1"},
            {"male", "1"},
            {"female", "1"}
        };
    }

    @Test(dataProvider = "counts")
    @Story("إحصائية الموظفين تعرض عدد البيانات المعروفة في الإدارة المختارة")
    public void dashboardCountMatchesOwnedEmployees(String card, String expected) throws Exception {
        var department = data.master(HrMasterScreen.DEPARTMENTS);
        var otherDepartment = data.master(HrMasterScreen.DEPARTMENTS);
        data.employee(
                Map.of("departmentId", department.id(), "gender", "male", "isSuspended", false));
        data.employee(
                Map.of("departmentId", department.id(), "gender", "female", "isSuspended", true));
        data.employee(
                Map.of(
                        "departmentId",
                        otherDepartment.id(),
                        "gender",
                        "male",
                        "isSuspended",
                        false));
        var page = new HrDashboardPage(driver);
        page.open();
        page.choose("department", department.name());
        Allure.step(
                "بطاقة "
                        + new HrTablePage(driver).label(card)
                        + " للإدارة "
                        + department.name()
                        + " يجب أن تعرض "
                        + expected);
        page.awaitAmount(card, expected);
        TestSupport.DecimalAmountAssertions.amount(page.amount(card), expected);
    }
}
