/* شرح الملف: يختبر تبويب التابعين بحالات مستقلة للإضافة والتعديل والحذف والاستعراض ورفض الاسم الناقص والأرقام غير الصحيحة، ببيانات موظف تجريبية مجهزة عبر خدمة البرنامج. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrEmployeeDependentsTest extends HrCaseTest {
    @DataProvider
    public Object[][] relations() {
        return new Object[][] {
            {"son", "ابن", "male", "ذكر"},
            {"daughter", "ابنة", "female", "انثى"},
            {"husband", "زوج", "male", "ذكر"},
            {"wife", "زوجة", "female", "انثى"},
            {"other", "اخري", "male", "ذكر"}
        };
    }

    @Test(dataProvider = "relations")
    @Story("إضافة تابع وحفظ بياناته وصلة قرابته")
    public void addsDependent(
            String relation, String relationLabel, String gender, String genderLabel)
            throws Exception {
        var employee = data.employee();
        String name = data.name("dependent");
        var page = new HrEmployeeDependentsPage(driver);
        page.open(employee.id());
        Allure.step(
                "إضافة التابع "
                        + name
                        + "؛ الإقامة 1234567890 والتواصل 0500000000 وصلة القرابة "
                        + relationLabel);
        page.fill(name, "1234567890", "0500000000", genderLabel, relationLabel);
        page.add();
        page.saveEmployee();
        var rows = HrEmployeeTabData.collection(driver, employee.id(), "affiliateInformations");
        Assert.assertEquals(rows.size(), 1);
        var actual = rows.getFirst();
        Assert.assertEquals(actual.get("affiliateName"), name);
        Assert.assertEquals(actual.get("residencyNumber"), "1234567890");
        Assert.assertEquals(actual.get("contactNumber"), "0500000000");
        Assert.assertEquals(actual.get("gender"), gender);
        Assert.assertEquals(actual.get("relativeRelation"), relation);
    }

    @Test
    @Story("تعديل اسم تابع يحفظ نفس التابع")
    public void updatesDependentName() throws Exception {
        String name = data.name("dependent");
        var employee =
                data.employee(
                        Map.of(
                                "affiliateInformations",
                                List.of(HrEmployeeTabData.dependent(name))));
        var page = new HrEmployeeDependentsPage(driver);
        page.open(employee.id());
        page.editRow(name);
        page.name(name + "-edited");
        page.update();
        page.saveEmployee();
        var rows = HrEmployeeTabData.collection(driver, employee.id(), "affiliateInformations");
        Assert.assertEquals(rows.size(), 1);
        Assert.assertEquals(rows.getFirst().get("affiliateName"), name + "-edited");
    }

    @Test
    @Story("أول حفظ لموظف جديد يحفظ بيانات تابعه معه")
    public void createsEmployeeWithInitialDependent() throws Exception {
        String employeeName = HrEmployeeFormData.prepareNew(driver, data),
                name = data.name("initial-dependent");
        var page = new HrEmployeeDependentsPage(driver);
        page.select();
        page.fill(name, "1234567890", "0500000000", "انثى", "ابنة");
        page.add();
        page.saveEmployee();
        Object id = new HrEmployeePage(driver).awaitSaved(employeeName).get("id");
        var rows = HrEmployeeTabData.collection(driver, id, "affiliateInformations");
        Assert.assertEquals(rows.size(), 1);
        Assert.assertEquals(rows.getFirst().get("affiliateName"), name);
        Assert.assertEquals(rows.getFirst().get("relativeRelation"), "daughter");
    }

    @Test
    @Story("تعديل تواصل التابع يحفظ الرقم الجديد")
    public void updatesDependentPhone() throws Exception {
        String name = data.name("dependent");
        var employee =
                data.employee(
                        Map.of(
                                "affiliateInformations",
                                List.of(HrEmployeeTabData.dependent(name))));
        var page = new HrEmployeeDependentsPage(driver);
        page.open(employee.id());
        page.editRow(name);
        page.fill(name, "1234567890", "0500000001", "انثى", "ابنة");
        page.update();
        page.saveEmployee();
        Assert.assertEquals(
                HrEmployeeTabData.collection(driver, employee.id(), "affiliateInformations")
                        .getFirst()
                        .get("contactNumber"),
                "0500000001");
    }

    @DataProvider
    public Object[][] editableDependentFields() {
        return new Object[][] {
            {"residencyNumber", "2234567890", "0500000000", "انثى", "ابنة", "2234567890"},
            {"gender", "1234567890", "0500000000", "ذكر", "ابنة", "male"},
            {"relativeRelation", "1234567890", "0500000000", "انثى", "زوجة", "wife"}
        };
    }

    @Test(dataProvider = "editableDependentFields")
    @Story("تعديل كل بيان للتابع يحفظ اختياره دون تغيير باقي بياناته")
    public void updatesDependentField(
            String field,
            String residence,
            String phone,
            String gender,
            String relation,
            String expected)
            throws Exception {
        String name = data.name("dependent");
        var original = HrEmployeeTabData.dependent(name);
        var employee = data.employee(Map.of("affiliateInformations", List.of(original)));
        var page = new HrEmployeeDependentsPage(driver);
        page.open(employee.id());
        page.editRow(name);
        Allure.step(
                "تعديل "
                        + new HrTablePage(driver).label(field)
                        + " للتابع "
                        + name
                        + " وحفظ ملف الموظف");
        page.fill(name, residence, phone, gender, relation);
        page.update();
        page.saveEmployee();
        var rows = HrEmployeeTabData.collection(driver, employee.id(), "affiliateInformations");
        Assert.assertEquals(rows.size(), 1, "التعديل يجب أن يحتفظ بتابع واحد");
        var actual = rows.getFirst();
        for (String key :
                List.of(
                        "affiliateName",
                        "residencyNumber",
                        "contactNumber",
                        "gender",
                        "relativeRelation"))
            Assert.assertEquals(
                    actual.get(key),
                    key.equals(field) ? expected : original.get(key),
                    "بيانات التابع بعد التعديل غير صحيحة: " + new HrTablePage(driver).label(key));
        page.open(employee.id());
        TestSupport.DisplayedRowAssertions.text(
                page.displayed(name),
                field.equals("gender")
                        ? gender
                        : field.equals("relativeRelation") ? relation : expected,
                new HrTablePage(driver).label(field));
    }

    @Test
    @Story("حذف تابع من ملف الموظف")
    public void removesDependent() throws Exception {
        String name = data.name("dependent");
        var employee =
                data.employee(
                        Map.of(
                                "affiliateInformations",
                                List.of(HrEmployeeTabData.dependent(name))));
        var page = new HrEmployeeDependentsPage(driver);
        page.open(employee.id());
        page.deleteRow(name);
        page.saveEmployee();
        Assert.assertTrue(
                HrEmployeeTabData.collection(driver, employee.id(), "affiliateInformations")
                        .isEmpty());
    }

    @Test
    @Story("استعراض التابع يعرض كل بياناته تحت الأعمدة الصحيحة")
    public void displaysDependentColumns() throws Exception {
        String name = data.name("dependent");
        var employee =
                data.employee(
                        Map.of(
                                "affiliateInformations",
                                List.of(HrEmployeeTabData.dependent(name))));
        var page = new HrEmployeeDependentsPage(driver);
        page.open(employee.id());
        var row = page.displayed(name);
        var labels = new HrTablePage(driver);
        for (var field :
                Map.of(
                                "affiliateName",
                                name,
                                "residencyNumber",
                                "1234567890",
                                "contactNumber",
                                "0500000000",
                                "gender",
                                labels.label("female"),
                                "relativeRelation",
                                labels.label("daughter"))
                        .entrySet())
            TestSupport.DisplayedRowAssertions.text(
                    row, field.getValue(), labels.label(field.getKey()));
        HrListAssertions.everyColumn(
                driver,
                row,
                "affiliateName",
                "residencyNumber",
                "contactNumber",
                "gender",
                "relativeRelation");
    }

    @Test
    @Story("رفض تابع بدون اسم")
    public void rejectsMissingDependentName() throws Exception {
        var employee = data.employee();
        var page = new HrEmployeeDependentsPage(driver);
        page.open(employee.id());
        page.fill("", "1234567890", "0500000000", "انثى", "ابنة");
        page.add();
        Assert.assertEquals(page.alert(), new HrTablePage(driver).label("affiliateNameIsRequired"));
        Assert.assertEquals(page.rowCount(), 0);
    }

    @DataProvider
    public Object[][] invalidNumbers() {
        return new Object[][] {
            {"abc", "0500000000"}, {"1234567890", "abcdefghij"}, {"1234567890", "0500"}
        };
    }

    @Test(dataProvider = "invalidNumbers")
    @Story("رفض رقم إقامة أو تواصل تابع غير صحيح")
    public void rejectsInvalidDependentNumber(String residence, String phone) throws Exception {
        var employee = data.employee();
        var page = new HrEmployeeDependentsPage(driver);
        page.open(employee.id());
        page.fill(data.name("invalid-dependent"), residence, phone, "انثى", "ابنة");
        page.add();
        Assert.assertEquals(page.rowCount(), 0, "لا يجب إضافة تابع برقم غير صحيح");
        Assert.assertTrue(
                HrEmployeeTabData.collection(driver, employee.id(), "affiliateInformations")
                        .isEmpty());
    }
}
