/* شرح الملف: يتعامل مع بنود الاستحقاق والاستقطاع داخل ملف الموظف: اختيار البند وإضافته وتعديل قيمته داخل الصف وقراءة إجماليه. الحفظ النهائي يتم من ملف الموظف. */
package Plugin_ERP.System_Modules.HumanResources;

import org.openqa.selenium.*;

public final class HrEmployeeSalaryItemsPage extends HrEmployeeTabPage {
    public HrEmployeeSalaryItemsPage(WebDriver driver) {
        super(driver, "BenefitsAndDeductions");
    }

    public void item(String name) {
        fields.choose("salaryItems", name);
    }

    public void value(String value) {
        fields.type("value", value);
    }

    public String total() {
        return fields.value("total");
    }

    public void add() {
        click("addService");
    }

    public void changeValue(String name, String value) {
        var input = row(name).findElement(By.cssSelector("input[type='number']"));
        input.sendKeys(Keys.chord(Keys.CONTROL, "a"), value, Keys.TAB);
    }
}
