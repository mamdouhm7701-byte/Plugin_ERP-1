/* شرح الملف: يمسح حقلًا مطلوبًا من نموذج حركة الموظف ثم يطلب الحفظ ويقرأ تنبيه الحقل نفسه. يتيح التأكد من أن النموذج رفض الإرسال قبل إنشاء حركة ناقصة. */
package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.VueComponentAccess;
import org.openqa.selenium.WebDriver;

public final class HrMovementValidationPage {
    private final WebDriver driver;
    private final HrFormFields fields;

    public HrMovementValidationPage(WebDriver driver) {
        this.driver = driver;
        fields = new HrFormFields(driver);
    }

    public void omitChoice(String label) {
        fields.clearChoice(label);
    }

    public void omitText(String label) {
        fields.type(label, "");
    }

    public void attemptSave() {
        fields.save();
    }

    public boolean rejectionAt(String label) {
        return fields.validationAt(label);
    }

    public boolean noSaveWasSent() {
        return Boolean.TRUE.equals(
                VueComponentAccess.execute(
                        driver, "return window.__hrMovementWrite?.status==='NO_REQUEST'"));
    }
}
