/* شرح الملف: يراجع شاشة السائقين بحالات مستقلة للإضافة والملاحظات والتعديل والاسم المطلوب والإغلاق دون حفظ وإلغاء التعديل وإلغاء الحذف وتأكيده مع بقاء سجل المقارنة. السجلات خاصة بالتجربة ولا ترتبط بحركات. */
package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.ConcreteMasterFormPage;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class ConcreteDriversCoverageTest extends MasterCoverageScenario {
    private Map<String, String> expectedDriver = Map.of();

    protected String endpoint() {
        return "Drivers";
    }

    protected String route() {
        return "drivers/";
    }

    protected String title() {
        return "السائقين";
    }

    @Override
    protected void fillAdditionalFields(ScreenPage page) {
        expectedDriver = new ConcreteMasterFormPage(driver, page).fillDriver();
    }

    @Override
    protected void performRowAction(ScreenPage page, String text, String action) {
        new ConcreteMasterFormPage(driver, page).driverRowAction(text, action);
    }

    @Override
    protected void abandonForm(ScreenPage page) {
        page.open(route(), title());
    }

    @Test
    public void cancelEditingKeepsOriginalNamesAndStoredDetails() {
        cancelOwnedEditWithoutSaving();
    }

    @Override
    protected void verifyAdditionalStoredFields(Map<String, Object> stored) {
        for (String field : List.of("identityNumber", "type"))
            Assert.assertEquals(
                    Objects.toString(stored.get(field), ""),
                    expectedDriver.get(field),
                    "بيانات السائق المحفوظة: " + field);
    }
}
