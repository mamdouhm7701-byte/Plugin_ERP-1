/* شرح الملف: حالات رواتب مستقلة للشهر الكامل وتأثير الاستحقاق والاستقطاع والسلفة، واستعراض الراتب وحذفه. الموظف والحركات السابقة تجهز عبر خدمة البرنامج، وتزال الرواتب قبل الحركات والموظف. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrPayrollCasesTest extends HrCaseTest {
    @Test
    @Story("تفاصيل الراتب تعرض الأساسي والصافي والإجمالي لنفس الشهر")
    public void opensExactEmployeePayrollDetails() throws Exception {
        var employee = data.employee();
        data.payrolls().create(employee, 2026, 1);
        var details = new HrPayrollDetailsPage(driver);
        details.open(employee.id(), 2026, 1);
        for (String amount : List.of("basicSalary", "netSalary", "totalSalary"))
            TestSupport.DecimalAmountAssertions.amount(details.amount(amount), "3000");
        TestSupport.DecimalAmountAssertions.amount(details.amount("month"), "1");
        TestSupport.DecimalAmountAssertions.amount(details.amount("year"), "2026");
    }

    @DataProvider
    public Object[][] months() {
        return new Object[][] {{1, "يناير"}, {2, "فبراير"}};
    }

    @Test(dataProvider = "months")
    @Story("راتب الشهر الكامل يساوي الأساسي دون حركات")
    public void fullMonthKeepsMonthlyBasic(int month, String label) throws Exception {
        var employee = data.employee(Map.of("hireDate", "2025-01-01"));
        data.payrolls().expect(employee, 2026, month);
        var page = new HrPayrollPage(driver);
        Allure.step("احتساب " + label + " لموظف أساسيه 3000 دون استحقاقات أو استقطاعات");
        page.calculate(employee.id(), employee.name(), 2026, label, month);
        TestSupport.DecimalAmountAssertions.amount(
                page.awaitSaved(employee.id(), 2026, month).get("salary"), "3000");
    }

    @Test
    @Story("الاستحقاق يضاف إلى الراتب")
    public void earningIncreasesSalary() throws Exception {
        adjustment("earning", "3100");
    }

    @Test
    @Story("الاستقطاع يخصم من الراتب")
    public void deductionReducesSalary() throws Exception {
        adjustment("deduction", "2900");
    }

    private void adjustment(String type, String expected) throws Exception {
        var employee = data.employee();
        var item =
                data.master(
                        HrMasterScreen.SALARY_ITEMS, Map.of("itemType", type, "nature", "value"));
        data.movements().adjustment(employee, item, type, "value", "100", "100");
        data.payrolls().expect(employee, 2026, 1);
        var page = new HrPayrollPage(driver);
        Allure.step(
                "احتساب يناير: أساسي 3000، وبند "
                        + (type.equals("earning") ? "استحقاق" : "استقطاع")
                        + " 100؛ المتوقع "
                        + expected);
        page.calculate(employee.id(), employee.name(), 2026, "يناير", 1);
        TestSupport.DecimalAmountAssertions.amount(
                page.awaitSaved(employee.id(), 2026, 1).get("salary"), expected);
    }

    @Test
    @Story("قسط السلفة يخصم من راتب شهره")
    public void advanceInstallmentReducesSalary() throws Exception {
        var employee = data.employee();
        data.movements().advance(employee);
        data.payrolls().expect(employee, 2026, 1);
        var page = new HrPayrollPage(driver);
        Allure.step("احتساب يناير: أساسي 3000 وقسط سلفة 600؛ المتوقع 2400");
        page.calculate(employee.id(), employee.name(), 2026, "يناير", 1);
        TestSupport.DecimalAmountAssertions.amount(
                page.awaitSaved(employee.id(), 2026, 1).get("salary"), "2400");
    }

    @Test
    @Story("استعراض الراتب يعرض الموظف والشهر والسنة والصافي الصحيح")
    public void displaysPayrollColumns() throws Exception {
        var employee = data.employee();
        var salary = data.payrolls().create(employee, 2026, 1);
        var row = new HrPayrollPage(driver).displayed(salary.get("code"));
        var labels = new HrTablePage(driver);
        TestSupport.DisplayedRowAssertions.text(
                row, salary.get("code").toString(), labels.label("code"));
        TestSupport.DisplayedRowAssertions.text(row, employee.name(), labels.label("employeeName"));
        TestSupport.DisplayedRowAssertions.amount(row, "3000", labels.label("netSalary"));
        TestSupport.DisplayedRowAssertions.amount(row, "1", labels.label("month"));
        TestSupport.DisplayedRowAssertions.amount(row, "2026", labels.label("year"));
        TestSupport.DisplayedRowAssertions.text(
                row, labels.label("unPosted"), labels.label("isPosted"));
        HrListAssertions.everyColumn(
                driver, row, "code", "employeeName", "month", "year", "netSalary", "isPosted");
    }

    @Test
    @Story("حذف راتب غير مرحل يزيل راتب الموظف والشهر المحددين")
    public void deletesUnpostedPayroll() throws Exception {
        var employee = data.employee();
        var salary = data.payrolls().create(employee, 2026, 1);
        var page = new HrPayrollPage(driver);
        page.deleteOwned(employee.id(), salary);
        Assert.assertTrue(page.records(employee.id()).isEmpty());
    }
}
