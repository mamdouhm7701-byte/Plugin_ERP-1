/* شرح الملف: يراجع حماية الحركات التي دخلت في احتساب راتب الموظف: منع تعديل وحذف الاستحقاق والاستقطاع، ورسالة منع حذف السلفة. كل محاولة حالة مستقلة، ويُحذف راتب التجربة أولًا عند التنظيف. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrCalculatedMovementProtectionTest extends HrCaseTest {
    @DataProvider
    public Object[][] adjustmentTypes() {
        return new Object[][] {{"earning", "100"}, {"deduction", "50"}};
    }

    private HrMovementScenario.Scenario calculated(String type, String amount) throws Exception {
        var scenario = HrMovementScenario.prepare(data, type, amount);
        data.payrolls().create(scenario.employee(), 2026, 1);
        return scenario;
    }

    @Test(dataProvider = "adjustmentTypes")
    public void calculatedAdjustmentCannotBeEdited(String type, String amount) throws Exception {
        var scenario = calculated(type, amount);
        Assert.assertFalse(
                new HrMovementRecords(driver, scenario.kind())
                        .actionEnabled(scenario.saved().get("code"), "edit"),
                "زر تعديل البند ما زال متاحًا بعد احتساب راتبه");
    }

    @Test(dataProvider = "adjustmentTypes")
    public void calculatedAdjustmentCannotBeDeleted(String type, String amount) throws Exception {
        var scenario = calculated(type, amount);
        Assert.assertFalse(
                new HrMovementRecords(driver, scenario.kind())
                        .actionEnabled(scenario.saved().get("code"), "delete"),
                "زر حذف البند ما زال متاحًا بعد احتساب راتبه");
    }

    @Test
    public void calculatedAdvanceDeletionExplainsRefusal() throws Exception {
        var scenario = calculated("ADVANCE", "600");
        var records = new HrMovementRecords(driver, scenario.kind());
        Assert.assertEquals(
                records.deletionRefusal(scenario.employee().id(), scenario.saved()),
                new HrTablePage(driver).label("cantRemoveAsSalaryCalculated"),
                "لم يظهر سبب منع حذف السلفة المحتسبة في الراتب");
        Assert.assertNotNull(
                records.detail(scenario.employee().id(), scenario.saved().get("id")),
                "حُذفت السلفة رغم احتساب راتبها");
    }
}
