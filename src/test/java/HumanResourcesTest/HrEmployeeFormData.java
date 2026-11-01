/* شرح الملف: يجهز تعريفات الموظف عبر خدمة البرنامج ويملأ بياناته الأساسية عند اختبار أول حفظ له مع أحد التبويبات الأخرى. لا يحفظ الموظف أو يختبر تعديله وحذفه داخل الحالة. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.HrEmployeePage;
import org.openqa.selenium.WebDriver;

final class HrEmployeeFormData {
    private HrEmployeeFormData() {}

    static String prepareNew(WebDriver driver, HrTestData data) throws Exception {
        var fields = data.employeeFields();
        String name = data.expectEmployee();
        var page = new HrEmployeePage(driver);
        page.openNew();
        page.fillRequired(name, data.employeeReferenceNames(fields), "");
        io.qameta.allure.Allure.step("بيانات الموظف الجديد: " + name + "؛ الأساسي 3000");
        return name;
    }
}
