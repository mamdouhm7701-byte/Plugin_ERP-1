/* شرح الملف: حالات تصدير منفصلة لكل تعريف من تعريفات HR: إكسيل يطابق بيانات صف التجربة كاملة، زر PDF غير معروض في هذه الشاشات في النسخة الحالية، فلا نسجل له تجربة تصدير وهمية. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.util.*;
import org.testng.annotations.*;

public final class HrMasterExportTest extends HrCaseTest {
    @DataProvider
    public Object[][] screens() {
        return Arrays.stream(HrMasterScreen.values())
                .map(s -> new Object[] {s})
                .toArray(Object[][]::new);
    }

    private HrTestData.Record fixture(HrMasterScreen screen) throws Exception {
        var fields = new LinkedHashMap<String, Object>();
        fields.put("notes", data.name("export-notes"));
        if (screen == HrMasterScreen.SALARY_ITEMS) {
            fields.put("itemType", "earning");
            fields.put("nature", "value");
        }
        return data.master(screen, fields);
    }

    private Map<String, String> values(HrMasterScreen screen, HrTestData.Record record) {
        var labels = new HrTablePage(driver);
        var values = new LinkedHashMap<String, String>();
        values.put(labels.label("code"), record.code());
        values.put(labels.label("name"), record.name());
        values.put(labels.label("notes"), data.name("export-notes"));
        if (screen == HrMasterScreen.SALARY_ITEMS) {
            values.put(labels.label("type"), "إستحقاقات");
            values.put(labels.label("nature"), "قيمة");
        }
        return values;
    }

    @Test(dataProvider = "screens")
    @Story("تصدير تعريفات الموظفين إلى إكسيل يعيد بياناتها الصحيحة")
    public void excelContainsAllOwnedDefinitionValues(HrMasterScreen screen) throws Exception {
        var record = fixture(screen);
        var page = new HrMasterPage(driver);
        page.open(screen);
        page.displayed(record.name());
        Allure.step(
                "تنزيل إكسيل "
                        + screen.title
                        + " ومراجعة كود واسم وملاحظات سجل "
                        + record.name()
                        + " وكل أعمدته");
        HrExportAssertions.workbookRow(
                new HrTableExportPage(driver).download("excel"),
                record.code(),
                values(screen, record));
    }
}
