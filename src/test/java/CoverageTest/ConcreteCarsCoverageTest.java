/* شرح الملف: يراجع شاشة السيارات بحالات مستقلة للإضافة والملاحظات والتعديل والاسم المطلوب والإغلاق دون حفظ وإلغاء التعديل وإلغاء الحذف وتأكيده مع بقاء سجل المقارنة. السجلات خاصة بالتجربة ولا ترتبط بحركات. */
package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.ConcreteMasterFormPage;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class ConcreteCarsCoverageTest extends MasterCoverageScenario {
    private Map<String, String> expectedCar = Map.of();

    protected String endpoint() {
        return "Cars";
    }

    protected String route() {
        return "cars/";
    }

    protected String title() {
        return "السيارات";
    }

    @Override
    protected void fillAdditionalFields(ScreenPage page) {
        expectedCar = new ConcreteMasterFormPage(driver, page).fillCar();
    }

    @Override
    protected void performRowAction(ScreenPage page, String text, String action) {
        page.search(text);
        page.rowAction(text, action);
    }

    @Override
    protected void abandonForm(ScreenPage page) {
        page.open(route(), title());
    }

    @Override
    protected void verifyAdditionalStoredFields(Map<String, Object> stored) {
        for (String field : List.of("carType", "plateNumber"))
            Assert.assertEquals(
                    Objects.toString(stored.get(field), ""),
                    expectedCar.get(field),
                    "بيانات السيارة المحفوظة: " + field);
        for (String field : List.of("formExpireDate", "insuranceExpireDate"))
            Assert.assertEquals(
                    LocalDate.parse(Objects.toString(stored.get(field), "").substring(0, 10))
                            .toString(),
                    expectedCar.get(field),
                    "تاريخ السيارة المحفوظ: " + field);
    }

    @Test
    public void cancelEditingKeepsOriginalNamesAndStoredDetails() {
        cancelOwnedEditWithoutSaving();
    }
}
