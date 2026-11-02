/* شرح الملف: قراءة رقم القيد وتاريخه وقيمته ومرجعه وملاحظاته من صف الاستعراض نفسه، للوصول إلى قيد التجربة ومطابقة بياناته تحت العناوين الصحيحة. */
package Plugin_ERP.System_Modules.Login.GenralAccountant;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Util.DisplayedTableRow;

import io.qameta.allure.Step;

import org.openqa.selenium.WebDriver;

import java.util.Map;

public final class VoucherListValuesPage extends ScreenPage {
    public VoucherListValuesPage(WebDriver driver) {
        super(driver);
    }

    @Step("فتح استعراض القيود اليومية")
    public void openList() {
        open("vouchers/", "قيود اليومية");
        ready.withMessage("لم يظهر جدول القيود اليومية")
                .until(d -> DisplayedTableRow.visibleRows(d, "رقم القيد") != null);
    }

    @Step("قراءة بيانات القيد رقم {code} من صفه الظاهر")
    public Map<String, String> values(String code) {
        return DisplayedTableRow.findByText(driver, "رقم القيد", code);
    }
}
