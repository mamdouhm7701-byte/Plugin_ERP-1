/* شرح الملف: يراجع حقول الموظف الشخصية الاختيارية والوثائق والروابط وموقف العمل والخيارات بحالات مستقلة، بما يشمل الحفظ وإعادة الفتح ورفض البريد غير الصحيح. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrEmployeePersonalFieldsTest extends HrCaseTest {
    @DataProvider
    public Object[][] genders() {
        return new Object[][] {{"male", "female"}, {"female", "male"}};
    }

    @Test(dataProvider = "genders")
    public void updatesEmployeeGender(String initial, String expected) throws Exception {
        var employee = data.employee(Map.of("gender", initial));
        var page = new HrEmployeePersonalPage(driver);
        page.open(employee.id());
        String label = new HrTablePage(driver).label(expected);
        Allure.step(
                "تغيير جنس الموظف " + employee.name() + " إلى " + label + " ثم حفظه وإعادة فتحه");
        page.choose("gender", label);
        page.save();
        Assert.assertEquals(
                new HrEmployeePage(driver).readId(employee.id()).get("gender"), expected);
        page.open(employee.id());
        Assert.assertEquals(
                page.selectedChoice("gender"), label, "الجنس المختار لم يظهر بعد إعادة فتح الموظف");
    }

    @Test
    public void updatesEmployeeEnglishName() throws Exception {
        var employee = data.employee();
        String expected = data.name("english-updated");
        var page = new HrEmployeePersonalPage(driver);
        page.open(employee.id());
        page.text("englishName", expected);
        page.save();
        Assert.assertEquals(
                new HrEmployeePage(driver).readId(employee.id()).get("englishName"), expected);
        page.open(employee.id());
        Assert.assertEquals(
                page.value("englishName"),
                expected,
                "الاسم الإنجليزي المعدل لم يظهر عند فتح الموظف");
    }

    @DataProvider
    public Object[][] textFields() {
        return new Object[][] {
            {"phone", "mobileNumber", "0500000017"},
            {"email", "email", "qa.hr@example.invalid"},
            {"passportNumber", "passportNumber", "1234567890"},
            {"residenceNumber", "residenceNumber", "1234567890"},
            {"jobNumber", "jobNumber", "1234567"}
        };
    }

    @Test(dataProvider = "textFields")
    @Story("تعديل حقل شخصي للموظف يحفظ نفس القيمة")
    public void updatesPersonalField(String labelKey, String property, String value)
            throws Exception {
        var employee = data.employee();
        var page = new HrEmployeePersonalPage(driver);
        page.open(employee.id());
        Allure.step("تعديل " + new HrTablePage(driver).label(labelKey) + " إلى " + value);
        page.text(labelKey, value);
        page.save();
        Assert.assertEquals(
                Objects.toString(
                        new HrEmployeePage(driver).readId(employee.id()).get(property), ""),
                value,
                "الحقل المحفوظ لا يطابق ما أدخل");
    }

    @Test(dataProvider = "textFields")
    @Story("فتح بيانات الموظف يعيد قيمة الحقل الشخصي المحفوظة")
    public void reopensPersonalField(String labelKey, String property, String value)
            throws Exception {
        var employee = data.employee(Map.of(property, value));
        var page = new HrEmployeePersonalPage(driver);
        page.open(employee.id());
        Assert.assertEquals(
                page.value(labelKey),
                value,
                new HrTablePage(driver).label(labelKey) + " لم يظهر بقيمته المحفوظة");
    }

    @DataProvider
    public Object[][] referenceFields() {
        return HrTestData.EMPLOYEE_REFERENCES.entrySet().stream()
                .map(e -> new Object[] {e.getKey(), e.getValue()})
                .toArray(Object[][]::new);
    }

    @Test(dataProvider = "referenceFields")
    @Story("تغيير تعريف الموظف يحفظ الاختيار الجديد")
    public void updatesEmployeeReference(String key, HrMasterScreen screen) throws Exception {
        var employee = data.employee();
        var reference = data.master(screen);
        var page = new HrEmployeePersonalPage(driver);
        page.open(employee.id());
        Allure.step("تغيير " + new HrTablePage(driver).label(key) + " إلى " + reference.name());
        page.choose(key, reference.name());
        page.save();
        Assert.assertEquals(
                Objects.toString(new HrEmployeePage(driver).readId(employee.id()).get(key + "Id")),
                reference.id().toString());
    }

    @DataProvider
    public Object[][] dates() {
        return new Object[][] {
            {"hireDate", "2026-01-15"},
            {"passportExpirationDate", "2027-01-31"},
            {"residenceExpirationDate", "2026-11-30"}
        };
    }

    @Test(dataProvider = "dates")
    @Story("تعديل تاريخ الموظف أو وثيقته يحفظ التاريخ المحدد")
    public void updatesEmployeeDate(String key, String date) throws Exception {
        var employee = data.employee();
        var page = new HrEmployeePersonalPage(driver);
        page.open(employee.id());
        page.date(key, date);
        page.save();
        Assert.assertEquals(
                Objects.toString(new HrEmployeePage(driver).readId(employee.id()).get(key))
                        .substring(0, 10),
                date);
    }

    @DataProvider
    public Object[][] options() {
        return new Object[][] {
            {"isDepartment", true}, {"isDepartment", false}, {"isShared", true}, {"isShared", false}
        };
    }

    @Test(dataProvider = "options")
    @Story("خيار الإدارة أو الموظف العام يحتفظ بقيمته بعد الحفظ")
    public void updatesEmployeeOption(String key, boolean value) throws Exception {
        var employee = data.employee(Map.of(key, !value));
        var page = new HrEmployeePersonalPage(driver);
        page.open(employee.id());
        page.flag(key, value);
        page.save();
        Assert.assertEquals(new HrEmployeePage(driver).readId(employee.id()).get(key), value);
    }

    @DataProvider
    public Object[][] states() {
        return new Object[][] {{true}, {false}};
    }

    @Test(dataProvider = "states")
    @Story("تغيير موقف الموظف بين الإيقاف ومباشرة العمل يحفظ الحالة")
    public void updatesEmployeeWorkStatus(boolean suspended) throws Exception {
        var employee = data.employee(Map.of("isSuspended", !suspended));
        var page = new HrEmployeePersonalPage(driver);
        page.open(employee.id());
        page.suspended(suspended);
        page.save();
        Assert.assertEquals(
                new HrEmployeePage(driver).readId(employee.id()).get("isSuspended"), suspended);
    }

    @Test
    @Story("رفض بريد موظف غير صحيح")
    public void rejectsInvalidEmail() throws Exception {
        var employee = data.employee();
        var page = new HrEmployeePersonalPage(driver);
        page.open(employee.id());
        page.text("email", "invalid-address");
        var employeePage = new HrEmployeePage(driver);
        employeePage.submitIncomplete();
        Assert.assertTrue(employeePage.validationAt("email"));
        Assert.assertNotEquals(
                Objects.toString(employeePage.readId(employee.id()).get("email"), ""),
                "invalid-address");
    }
}
