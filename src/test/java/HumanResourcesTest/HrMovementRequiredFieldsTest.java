/* شرح الملف: يراجع رفض كل حقل مطلوب في السلف والاستحقاقات والاستقطاعات والإجازات بحالة مستقلة. يبدأ بنموذج صحيح ثم يترك بيانًا واحدًا فارغًا، ويتأكد من ظهور السبب وعدم إنشاء الحركة. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.Allure;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrMovementRequiredFieldsTest extends HrCaseTest {
    @DataProvider
    public Object[][] requiredChoices() {
        var rows = new ArrayList<Object[]>();
        rows.add(new Object[] {"ADVANCE", "employee"});
        for (String type : List.of("earning", "deduction"))
            for (String field :
                    List.of(
                            "employee",
                            "benefitsAndDeductionsTypes",
                            type.equals("earning") ? "benfits" : "deductions",
                            "fromMonth",
                            "toMonth")) rows.add(new Object[] {type, field});
        for (String field : List.of("employee", "VacationType", "adoptedFrom"))
            rows.add(new Object[] {"VACATION", field});
        return rows.toArray(Object[][]::new);
    }

    private HrTestData.Record prepare(String type) throws Exception {
        if (type.equals("VACATION")) {
            var vacation = data.master(HrMasterScreen.VACATION_TYPES);
            var manager = data.employee(Map.of("isDepartment", true));
            var employee =
                    data.employee(
                            Map.of(
                                    "vacationsBalances",
                                    List.of(HrEmployeeTabData.balance(vacation, 10))));
            data.movements().expect(HrMovementRecords.Kind.VACATION, employee);
            var page = new HrVacationRequestPage(driver);
            page.open(employee.id(), employee.name(), vacation.name(), manager.name());
            page.dates("2026-11-01", "2026-11-02");
            return employee;
        }
        var employee = data.employee();
        if (type.equals("ADVANCE")) {
            data.movements().expect(HrMovementRecords.Kind.ADVANCE, employee);
            var page = new HrAdvancePaymentPage(driver);
            page.open(employee.id(), employee.name());
            page.amount("600");
            page.installments("2");
        } else {
            var item =
                    data.master(
                            HrMasterScreen.SALARY_ITEMS,
                            Map.of("itemType", type, "nature", "value"));
            data.movements().expect(HrMovementRecords.Kind.ADJUSTMENT, employee);
            var page = new HrAdjustmentPage(driver);
            page.open(employee.id(), employee.name(), type, item.name());
            page.value("100");
        }
        return employee;
    }

    @Test(dataProvider = "requiredChoices")
    public void rejectsMissingRequiredChoice(String type, String field) throws Exception {
        var employee = prepare(type);
        var page = new HrMovementValidationPage(driver);
        Allure.step(
                "ترك "
                        + new HrTablePage(driver).label(field)
                        + " فارغًا في حركة الموظف "
                        + employee.name()
                        + " ثم طلب الحفظ");
        page.omitChoice(field);
        page.attemptSave();
        Assert.assertTrue(page.rejectionAt(field), "يجب توضيح الحقل الناقص");
        Assert.assertTrue(page.noSaveWasSent(), "أرسلت حركة رغم غياب الحقل المطلوب");
        var kind =
                type.equals("ADVANCE")
                        ? HrMovementRecords.Kind.ADVANCE
                        : type.equals("VACATION")
                                ? HrMovementRecords.Kind.VACATION
                                : HrMovementRecords.Kind.ADJUSTMENT;
        Assert.assertTrue(
                new HrMovementRecords(driver, kind).records(employee.id()).isEmpty(),
                "حفظت حركة ناقصة لموظف التجربة");
    }

    @DataProvider
    public Object[][] requiredValues() {
        return new Object[][] {
            {"ADVANCE", "advancePaymentValue"},
            {"ADVANCE", "installmentsNumber"},
            {"earning", "value"},
            {"deduction", "value"}
        };
    }

    @Test(dataProvider = "requiredValues")
    public void rejectsMissingRequiredAmount(String type, String field) throws Exception {
        var employee = prepare(type);
        var page = new HrMovementValidationPage(driver);
        Allure.step(
                "مسح "
                        + new HrTablePage(driver).label(field)
                        + " ثم محاولة حفظ حركة الموظف "
                        + employee.name());
        page.omitText(field);
        page.attemptSave();
        Assert.assertTrue(page.rejectionAt(field), "لم يظهر سبب رفض القيمة الناقصة");
        Assert.assertTrue(page.noSaveWasSent(), "أرسلت حركة رغم ترك القيمة المطلوبة فارغة");
        var kind =
                type.equals("ADVANCE")
                        ? HrMovementRecords.Kind.ADVANCE
                        : HrMovementRecords.Kind.ADJUSTMENT;
        Assert.assertTrue(
                new HrMovementRecords(driver, kind).records(employee.id()).isEmpty(),
                "حفظت الحركة بقيمة ناقصة");
    }
}
