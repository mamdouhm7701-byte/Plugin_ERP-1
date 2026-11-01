/* شرح الملف: يراجع بحث استعراض السلف والاستحقاقات والإجازات والرواتب بالموظف ورقم الحركة، والنتيجة الفارغة ومسح البحث. كل سلوك حالة مستقلة ببيانات معروفة وتنظيف بعد انتهائه. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrMovementSearchTest extends HrCaseTest {
    private record Scenario(String route, HrTestData.Record employee, String code) {}

    @DataProvider
    public Object[][] screens() {
        return new Object[][] {{"ADVANCE"}, {"ADJUSTMENT"}, {"VACATION"}, {"PAYROLL"}};
    }

    private Scenario prepare(String screen) throws Exception {
        if (screen.equals("VACATION")) {
            var vacation = data.master(HrMasterScreen.VACATION_TYPES);
            var manager = data.employee(Map.of("isDepartment", true));
            var employee =
                    data.employee(
                            Map.of(
                                    "vacationsBalances",
                                    List.of(HrEmployeeTabData.balance(vacation, 10))));
            var saved =
                    data.movements()
                            .create(
                                    HrMovementRecords.Kind.VACATION,
                                    employee,
                                    Map.of(
                                            "typeVacationId",
                                            vacation.id(),
                                            "adoptedFromId",
                                            manager.id(),
                                            "transactionDate",
                                            "2026-11-01",
                                            "startDate",
                                            "2026-11-01",
                                            "endDate",
                                            "2026-11-02",
                                            "notes",
                                            data.name("notes")));
            return new Scenario("vacationRequest", employee, Objects.toString(saved.get("code")));
        }
        var employee = data.employee();
        Map<String, Object> saved;
        String route;
        if (screen.equals("PAYROLL")) {
            saved = data.payrolls().create(employee, 2026, 1);
            route = "salary";
        } else if (screen.equals("ADVANCE")) {
            saved = data.movements().advance(employee);
            route = "employeeAdvancePayment";
        } else {
            var item =
                    data.master(
                            HrMasterScreen.SALARY_ITEMS,
                            Map.of("itemType", "earning", "nature", "value"));
            saved = data.movements().adjustment(employee, item, "earning", "value", "100", "100");
            route = "benefitsAndDeductions";
        }
        return new Scenario(route, employee, Objects.toString(saved.get("code")));
    }

    private HrTablePage open(Scenario scenario) {
        new HrWorkspace(driver).open(scenario.route());
        var table = new HrTablePage(driver);
        table.awaitContainsName(scenario.employee().name());
        return table;
    }

    @Test(dataProvider = "screens")
    @Story("البحث في الحركات باسم الموظف يعرض حركته فقط")
    public void searchesMovementByEmployee(String screen) throws Exception {
        var scenario = prepare(screen);
        prepare(screen);
        var table = open(scenario);
        Allure.step("البحث في " + title(screen) + " باسم الموظف " + scenario.employee().name());
        table.search(scenario.employee().name());
        java.util.List<java.util.Map<String, String>> rows;
        try {
            rows = table.awaitName(scenario.employee().name());
        } catch (org.openqa.selenium.TimeoutException failure) {
            Allure.addAttachment(
                    "صفوف الاستعراض بعد البحث بالموظف",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(table.rows()),
                    ".json");
            throw new AssertionError(
                    "البحث في " + title(screen) + " باسم الموظف لم يعرض حركته وحدها", failure);
        }
        Assert.assertEquals(rows.size(), 1, "بحث الموظف لم يرجع حركته وحدها");
        Assert.assertTrue(
                rows.getFirst().containsValue(scenario.code()), "رقم الحركة في البحث غير صحيح");
    }

    @Test(dataProvider = "screens")
    @Story("البحث في الحركات برقم الحركة يعيد السجل الصحيح")
    public void searchesMovementByCode(String screen) throws Exception {
        var scenario = prepare(screen);
        var table = open(scenario);
        Allure.step(
                "البحث برقم الحركة "
                        + scenario.code()
                        + " والتحقق من الموظف "
                        + scenario.employee().name());
        table.search(scenario.code());
        Assert.assertTrue(
                table.awaitContainsName(scenario.employee().name()).stream()
                        .anyMatch(r -> r.containsValue(scenario.code())),
                "نتيجة البحث لا تحتوي رقم الحركة المطلوب");
    }

    @Test(dataProvider = "screens")
    @Story("البحث بقيمة غير موجودة يعرض قائمة فارغة")
    public void unmatchedMovementSearchIsEmpty(String screen) throws Exception {
        var scenario = prepare(screen);
        var table = open(scenario);
        table.search(data.name("not-found"));
        awaitEmpty(table, screen);
    }

    @Test(dataProvider = "screens")
    @Story("مسح البحث يعيد حركة الموظف إلى الاستعراض")
    public void clearingMovementSearchRestoresRow(String screen) throws Exception {
        var scenario = prepare(screen);
        var table = open(scenario);
        table.search(data.name("not-found"));
        awaitEmpty(table, screen);
        table.search("");
        Assert.assertTrue(
                table.awaitContainsName(scenario.employee().name()).stream()
                        .anyMatch(r -> r.containsValue(scenario.code())),
                "الحركة لم تعد بعد مسح البحث");
    }

    private String title(String screen) {
        return switch (screen) {
            case "ADVANCE" -> "السلف";
            case "ADJUSTMENT" -> "الاستحقاقات والاستقطاعات";
            case "VACATION" -> "طلبات الإجازة";
            default -> "الرواتب";
        };
    }

    private void awaitEmpty(HrTablePage table, String screen) {
        try {
            table.awaitEmpty();
        } catch (org.openqa.selenium.TimeoutException failure) {
            io.qameta.allure.Allure.addAttachment(
                    "صفوف الاستعراض بعد البحث غير المطابق",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(table.rows()),
                    ".json");
            throw new AssertionError(
                    "البحث في " + title(screen) + " بقيمة غير موجودة أبقى سجلات ظاهرة", failure);
        }
    }
}
