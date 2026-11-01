/* شرح الملف: يضيف نوع الإجازة ورصيده في ملف الموظف، ويعدل الرصيد ويقرأ الفعلي والمتاح والمستهلك من صف الإجازة. لا يعتبر الغياب أو الإجازة خصمًا تلقائيًا من الراتب. */
package Plugin_ERP.System_Modules.HumanResources;

import org.openqa.selenium.WebDriver;

public final class HrEmployeeVacationBalancePage extends HrEmployeeTabPage {
    public HrEmployeeVacationBalancePage(WebDriver driver) {
        super(driver, "vacationsBalances");
    }

    public void vacation(String name) {
        fields.choose("VacationType", name);
    }

    public void actual(String value) {
        fields.type("actualBalance", value);
    }

    public void add() {
        click("addVacationBalance");
    }

    public void update() {
        click("editVacationBalance");
    }

    public void newEntry() {
        click("addNew");
    }
}
