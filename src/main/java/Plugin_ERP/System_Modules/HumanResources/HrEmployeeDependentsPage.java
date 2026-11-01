/* شرح الملف: يملأ بيانات تابع الموظف ويضيفه أو يعدله من تبويب معلومات التابعين، ويتيح مراجعة اسمه ورقم إقامته وتواصله والجنس وصلة القرابة في صفه. */
package Plugin_ERP.System_Modules.HumanResources;

import org.openqa.selenium.WebDriver;

public final class HrEmployeeDependentsPage extends HrEmployeeTabPage {
    public HrEmployeeDependentsPage(WebDriver driver) {
        super(driver, "information");
    }

    public void fill(String name, String residence, String phone, String gender, String relation) {
        fields.type("affiliateName", name);
        fields.type("residencyNumber", residence);
        fields.type("contactNumber", phone);
        fields.choose("gender", gender);
        fields.choose("relativeRelation", relation);
    }

    public void name(String value) {
        fields.type("affiliateName", value);
    }

    public void add() {
        click("addAffiliate");
    }

    public void update() {
        click("editAffiliate");
    }
}
