/* شرح الملف: حالة مستقلة لاحتساب أول راتب لموظف تعين 15 يناير؛ المتوقع 17 يومًا على أساس 365. الموظف عبر خدمة البرنامج والتنظيف عبر خدمة البرنامج، ولا تتضمن الحالة اختبار تعديل الموظف أو حذفه. */
package HumanResourcesTest;

import Plugin_ERP.Business.HumanResources.HrSalaryExpectation;
import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.math.BigDecimal;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class HrPayrollHireDateTest extends HrCaseTest {
    @Test
    @Story("أول راتب جزئي يحسب بسعر اليوم السنوي على 365")
    public void partialFirstMonthMatchesIndependentAnnualDailyRate() throws Exception {
        var employee = data.employee(Map.of("hireDate", "2026-01-15"));
        data.payrolls().expect(employee, 2026, 1);
        var page = new HrPayrollPage(driver);
        Allure.step("احتساب يناير لموظف تعين 15 يناير وأساسيه 3000؛ المتوقع 1676.71");
        page.calculate(employee.id(), employee.name(), 2026, "يناير", 1);
        var saved = page.awaitSaved(employee.id(), 2026, 1);
        var expected =
                HrSalaryExpectation.finalAmount(
                        HrSalaryExpectation.forDays(new BigDecimal("3000"), 17));
        Allure.addAttachment(
                "HR first salary comparison",
                "application/json",
                org.json.simple.JSONValue.toJSONString(
                        Map.of(
                                "employeeId",
                                employee.id(),
                                "hireDate",
                                "2026-01-15",
                                "basicSalary",
                                3000,
                                "days",
                                17,
                                "expected",
                                expected.toPlainString(),
                                "actual",
                                saved.get("salary"))),
                ".json");
        Assert.assertEquals(
                HrSalaryExpectation.finalAmount(new BigDecimal(saved.get("salary").toString())),
                expected,
                "المتوقع 1676.71، الفعلي " + saved.get("salary"));
    }
}
