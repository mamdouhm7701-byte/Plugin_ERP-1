/* شرح الملف: يختبر كل فلتر موظفين في حالة مستقلة مع موظف مطابق وآخر مخالف، ثم يراجع الصفوف الفعلية. يتضمن الحالات الموقوفة ومسح الفلاتر ولا يكتفي بفتح الشاشة. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.time.LocalDate;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrEmployeeFiltersTest extends HrCaseTest {
    @DataProvider
    public Object[][] filters() {
        return new Object[][] {
            {"code"},
            {"employeeName"},
            {"department"},
            {"division"},
            {"job"},
            {"mobile"},
            {"nationality"},
            {"hireDate"},
            {"residenceExpirationDate"}
        };
    }

    @Test(dataProvider = "filters")
    @Story("فلتر الموظف يعرض المطابق ويستبعد المختلف")
    public void filterReturnsMatchingEmployee(String key) throws Exception {
        String today = LocalDate.now().toString();
        var own = new LinkedHashMap<String, Object>();
        var other = new LinkedHashMap<String, Object>();
        own.put("mobileNumber", "0500000001");
        other.put("mobileNumber", "0500000002");
        own.put("hireDate", today);
        other.put("hireDate", LocalDate.now().minusDays(1).toString());
        own.put("residenceExpirationDate", today);
        other.put("residenceExpirationDate", LocalDate.now().plusDays(1).toString());
        HrMasterScreen reference =
                switch (key) {
                    case "department" -> HrMasterScreen.DEPARTMENTS;
                    case "division" -> HrMasterScreen.DIVISIONS;
                    case "job" -> HrMasterScreen.JOBS;
                    case "nationality" -> HrMasterScreen.NATIONALITIES;
                    default -> null;
                };
        if (reference != null) other.put(key + "Id", data.master(reference).id());
        var expected = data.employee(own);
        data.employee(other);
        var page = new HrEmployeeListPage(driver);
        page.open();
        page.text("employeeName", data.name("EMP"));
        String label = new HrTablePage(driver).label(key);
        Allure.step("تطبيق فلتر " + label + " لعرض الموظف " + expected.name() + " وحده");
        switch (key) {
            case "code" -> page.text("code", expected.code());
            case "employeeName" -> page.text("employeeName", expected.name());
            case "mobile" -> page.text("mobile", "0500000001");
            case "hireDate", "residenceExpirationDate" -> page.date(key, today);
            default ->
                    page.choose(
                            key,
                            data.referenceName(
                                    reference.endpoint,
                                    new HrEmployeePage(driver)
                                            .readId(expected.id())
                                            .get(key + "Id")));
        }
        java.util.List<java.util.Map<String, String>> rows;
        try {
            rows = new HrTablePage(driver).awaitName(expected.name());
        } catch (org.openqa.selenium.TimeoutException failure) {
            page.attachFilterEvidence();
            io.qameta.allure.Allure.addAttachment(
                    "صفوف الموظفين بعد الفلتر",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(new HrTablePage(driver).rows()),
                    ".json");
            String parameter =
                    switch (key) {
                        case "code" -> "employeeCode";
                        case "mobile" -> "mobileNumber";
                        case "department", "division", "job", "nationality" -> key + "Id";
                        default -> key;
                    };
            if (page.returnedMatchingEmployee(parameter, expected.id()))
                throw new AssertionError(
                        "استعراض الموظفين لا يطابق نتيجة الفلتر المكتملة رغم رجوع الموظف الصحيح: "
                                + label,
                        failure);
            throw new AssertionError(
                    "فلتر الموظفين لم يعرض الموظف المطابق وحده: " + label, failure);
        }
        Assert.assertEquals(rows.size(), 1);
        TestSupport.DisplayedRowAssertions.text(rows.getFirst(), expected.code(), "الكود");
    }

    @DataProvider
    public Object[][] statuses() {
        return new Object[][] {{"unSuspended", 1}, {"suspended", 1}, {"all", 2}};
    }

    @Test(dataProvider = "statuses")
    @Story("تصفية الموظفين حسب موقف العمل")
    public void statusFilterSeparatesActiveAndSuspended(String status, int count) throws Exception {
        var active = data.employee(Map.of("isSuspended", false));
        var suspended = data.employee(Map.of("isSuspended", true));
        var page = new HrEmployeeListPage(driver);
        page.open();
        page.text("employeeName", data.name("EMP"));
        page.status(status);
        var table = new HrTablePage(driver);
        String expected = status.equals("suspended") ? suspended.name() : active.name();
        if (count == 1) Assert.assertEquals(table.awaitName(expected).size(), 1);
        else {
            Assert.assertNotNull(new HrEmployeePage(driver).displayed(active.code()));
            Assert.assertNotNull(new HrEmployeePage(driver).displayed(suspended.code()));
            Assert.assertEquals(table.rows().size(), 2);
        }
    }

    @Test
    @Story("إخفاء تصفية الموظفين يمسح شروطها ويعيد النتائج")
    public void hidingFiltersResetsTheirValues() throws Exception {
        var employee = data.employee();
        var page = new HrEmployeeListPage(driver);
        page.open();
        page.text("employeeName", data.name("not-found"));
        new HrTablePage(driver).awaitEmpty();
        page.hideFilters();
        try {
            Assert.assertNotNull(new HrEmployeePage(driver).displayed(employee.code()));
        } catch (org.openqa.selenium.TimeoutException failure) {
            page.attachFilterEvidence();
            if (page.returnedMatchingEmployee(null, employee.id()))
                throw new AssertionError(
                        "استعراض الموظفين لم يواكب مسح الفلاتر رغم رجوع بيانات الموظف", failure);
            throw new AssertionError(
                    "إخفاء فلاتر الموظفين لم يعد موظف التجربة إلى الاستعراض", failure);
        }
        page.showFilters();
        Assert.assertEquals(page.value("employeeName"), "");
    }
}
