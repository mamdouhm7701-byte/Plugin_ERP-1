package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.HrHomePage;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

public final class HrHomeNavigationTest extends HrBaseTest {
    @Test
    @Story(
            "رابط الموظفين من صفحة شؤون الموظفين الرئيسية يحافظ على الجلسة ويفتح أعمدة القائمة"
                    + " الصحيحة")
    public void employeesMenuKeepsAuthenticatedHrSession() {
        var page = new HrHomePage(driver);
        page.open();
        page.employeesThroughMenu();
    }

    @Test
    @Story("رابط الصفحة الرئيسية يعيد المستخدم من الموظفين داخل جلسة شؤون الموظفين نفسها")
    public void homeMenuReturnsFromEmployeesWithoutLeavingHr() {
        var page = new HrHomePage(driver);
        page.open();
        page.employeesThroughMenu();
        page.homeThroughMenu();
    }
}
