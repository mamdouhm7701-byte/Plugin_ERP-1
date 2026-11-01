/* شرح الملف: حالات مستقلة لإضافة الموظف وقراءته وتعديله وحذفه وإلغاء الحذف ورفض الحقول الناقصة. كل حالة لها بيانات تجربة مستقلة، ولا تختبر دورة الموظف كاملة داخل حالات الحركات. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrEmployeeLifecycleTest extends HrCaseTest {
    private static final Map<String, HrMasterScreen> REFERENCES = HrTestData.EMPLOYEE_REFERENCES;

    @Test
    @Story("إضافة موظف بالبيانات المطلوبة")
    public void createsEmployeeWithSelectedReferences() throws Exception {
        var fields = data.employeeFields();
        String name = data.expectEmployee();
        var page = new HrEmployeePage(driver);
        Allure.step("إضافة موظف اسمه " + name + " براتب أساسي 3000 واختيار تعريفاته المستقلة");
        page.openNew();
        page.fillRequired(name, data.employeeReferenceNames(fields), "");
        page.save();
        var actual = page.awaitSaved(name);
        var saved = page.readId(actual.get("id"));
        Assert.assertEquals(saved.get("arabicName"), name);
        TestSupport.DecimalAmountAssertions.amount(saved.get("basicSalary"), "3000");
        for (var key : REFERENCES.keySet())
            Assert.assertEquals(
                    Objects.toString(saved.get(key + "Id")),
                    Objects.toString(fields.get(key + "Id")),
                    "رابط " + key);
    }

    @Test
    @Story("استعراض الموظف يعرض الكود والاسم والإدارة والقسم والوظيفة ورقم الجوال")
    public void displaysEmployeeReferencesInTheirColumns() throws Exception {
        var saved = data.employee(Map.of("mobileNumber", "0500000017"));
        var page = new HrEmployeePage(driver);
        page.openList();
        var row = page.displayed(saved.code());
        TestSupport.DisplayedRowAssertions.text(row, saved.name(), "الاسم", "الاسم الكامل");
        TestSupport.DisplayedRowAssertions.text(row, saved.code(), "الكود");
        TestSupport.DisplayedRowAssertions.text(
                row, "0500000017", new HrTablePage(driver).label("mobile"));
        for (String key : List.of("department", "division", "job")) {
            String expected =
                    data.referenceName(
                            REFERENCES.get(key).endpoint, saved.values().get(key + "Id"));
            TestSupport.DisplayedRowAssertions.text(
                    row, expected, new HrTablePage(driver).label(key));
        }
        HrListAssertions.everyColumn(
                driver, row, "code", "name", "department", "division", "job", "mobile");
    }

    @Test
    @Story("فتح الموظف يعرض اسمه وراتبه المحفوظين")
    public void reopensEmployeeValues() throws Exception {
        var saved = data.employee();
        var page = new HrEmployeePage(driver);
        page.edit(saved.id());
        Assert.assertEquals(page.textValue("الاسم العربي"), saved.name());
        Assert.assertEquals(page.textValue("الاسم الإنجليـزي"), saved.name() + "-en");
        TestSupport.DecimalAmountAssertions.amount(page.textValue("الراتب الأساسى"), "3000");
    }

    @Test
    @Story("تعديل اسم الموظف يحفظ الاسم الجديد")
    public void updatesEmployeeName() throws Exception {
        var saved = data.employee();
        String updated = saved.name() + "-edited";
        data.renamed(saved, updated);
        var page = new HrEmployeePage(driver);
        page.edit(saved.id());
        page.text("الاسم العربي", updated);
        page.save();
        var actual = page.awaitSaved(updated);
        Assert.assertEquals(actual.get("id"), saved.id());
        Assert.assertEquals(actual.get("code"), saved.values().get("code"));
    }

    @Test
    @Story("تعديل الأساسي يحفظ راتب الموظف الجديد")
    public void updatesEmployeeBasicSalary() throws Exception {
        var saved = data.employee();
        var page = new HrEmployeePage(driver);
        page.edit(saved.id());
        Allure.step("تعديل الأساسي من 3000 إلى 3200 وحفظ نفس الموظف");
        page.text("الراتب الأساسى", "3200");
        page.save();
        TestSupport.DecimalAmountAssertions.amount(
                page.readId(saved.id()).get("basicSalary"), "3200");
    }

    @Test
    @Story("حذف موظف غير مرتبط بحركة")
    public void deletesUnusedEmployee() throws Exception {
        var saved = data.employee();
        var page = new HrEmployeePage(driver);
        page.delete(saved.name(), saved.id());
        Assert.assertNull(page.find(saved.name()));
    }

    @Test
    @Story("إلغاء حذف الموظف يحتفظ ببياناته")
    public void cancellingDeleteKeepsEmployee() throws Exception {
        var saved = data.employee();
        var page = new HrEmployeePage(driver);
        page.requestDelete(saved.name(), saved.id());
        new HrTablePage(driver).cancelDelete();
        Assert.assertEquals(page.find(saved.name()).get("id"), saved.id());
    }

    @DataProvider
    public Object[][] requiredFields() {
        return new Object[][] {
            {"arabicName"},
            {"basicSalary"},
            {"department"},
            {"division"},
            {"qualification"},
            {"job"},
            {"religion"},
            {"maritalStatus"},
            {"nationality"}
        };
    }

    @Test
    @Story("إضافة موظف دون تحديد الجنس مسموحة")
    public void createsEmployeeWithoutOptionalGender() throws Exception {
        var fields = data.employeeFields();
        String name = data.expectEmployee();
        var page = new HrEmployeePage(driver);
        page.openNew();
        Allure.step("ملء بيانات الموظف " + name + " مع ترك الجنس فارغًا لأنه اختياري");
        page.fillRequired(name, data.employeeReferenceNames(fields), "gender");
        page.save();
        var saved = page.awaitSaved(name);
        var actual = page.readId(saved.get("id"));
        Assert.assertEquals(actual.get("arabicName"), name);
    }

    @Test(dataProvider = "requiredFields")
    @Story("رفض موظف ينقصه حقل مطلوب")
    public void rejectsMissingRequiredField(String omitted) throws Exception {
        var fields = data.employeeFields();
        String name = data.expectEmployee();
        var page = new HrEmployeePage(driver);
        Allure.step(
                "ملء البيانات وترك الحقل المطلوب "
                        + new HrTablePage(driver).label(omitted)
                        + " فارغًا");
        page.openNew();
        page.fillRequired(name, data.employeeReferenceNames(fields), omitted);
        page.submitIncomplete();
        Assert.assertTrue(page.validationAt(omitted), "يجب إظهار سبب رفض الحقل الناقص");
        Assert.assertNull(data.find("employees", name), "يجب ألا ينشأ الموظف ببيانات ناقصة");
    }
}
