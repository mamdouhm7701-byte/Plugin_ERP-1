/* شرح الملف: يراجع مبالغ الرواتب والاستحقاقات والاستقطاعات والسلف في إحصائيات إدارة التجربة، واستبعاد الحركات خارج فترة التاريخ، وعزل القسم واختيار جميع الفروع. كل بطاقة وفلتر حالة مستقلة. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.Allure;
import java.util.*;
import org.testng.annotations.*;

public final class HrDashboardFinancialTest extends HrCaseTest {
    @DataProvider
    public Object[][] moneyCards() {
        return new Object[][] {
            {"employeesSalaries", "3000"},
            {"benefits", "100"},
            {"Deductions", "50"},
            {"advancedPayments", "600"}
        };
    }

    private HrTestData.Record movementEmployee() throws Exception {
        var department = data.master(HrMasterScreen.DEPARTMENTS);
        var employee = data.employee(Map.of("departmentId", department.id()));
        var earning =
                data.master(
                        HrMasterScreen.SALARY_ITEMS,
                        Map.of("itemType", "earning", "nature", "value"));
        var deduction =
                data.master(
                        HrMasterScreen.SALARY_ITEMS,
                        Map.of("itemType", "deduction", "nature", "value"));
        data.movements().adjustment(employee, earning, "earning", "value", "100", "100");
        data.movements().adjustment(employee, deduction, "deduction", "value", "50", "50");
        data.movements().advance(employee);
        return department;
    }

    @Test(dataProvider = "moneyCards")
    public void moneyCardMatchesOwnedData(String card, String amount) throws Exception {
        HrTestData.Record department;
        if (card.equals("employeesSalaries")) {
            department = data.master(HrMasterScreen.DEPARTMENTS);
            var employee = data.employee(Map.of("departmentId", department.id()));
            data.payrolls().create(employee, 2026, 1);
        } else department = movementEmployee();
        var page = new HrDashboardPage(driver);
        page.open();
        page.choose("department", department.name());
        Allure.step(
                "بطاقة "
                        + new HrTablePage(driver).label(card)
                        + " للإدارة "
                        + department.name()
                        + "؛ المتوقع "
                        + amount);
        page.awaitAmount(card, amount);
        TestSupport.DecimalAmountAssertions.amount(page.amount(card), amount);
    }

    @DataProvider
    public Object[][] movementCards() {
        return new Object[][] {{"benefits"}, {"Deductions"}, {"advancedPayments"}};
    }

    @Test(dataProvider = "movementCards")
    public void dateRangeExcludesOutsideMovements(String card) throws Exception {
        var department = movementEmployee();
        var page = new HrDashboardPage(driver);
        page.open();
        page.choose("department", department.name());
        page.date("fromDate", "2026-02-01");
        page.date("toDate", "2026-02-28");
        Allure.step(
                "حركات الإدارة في يناير فقط؛ بطاقة "
                        + new HrTablePage(driver).label(card)
                        + " لفبراير يجب أن تكون صفرًا");
        page.awaitAmount(card, "0");
    }

    @Test
    public void divisionFilterExcludesOtherDivision() throws Exception {
        var division = data.master(HrMasterScreen.DIVISIONS);
        data.employee(Map.of("divisionId", division.id()));
        data.employee();
        var page = new HrDashboardPage(driver);
        page.open();
        page.choose("division", division.name());
        page.awaitAmount("allEmployess", "1");
    }

    @Test
    public void allBranchesStillRespectsDepartmentFilter() throws Exception {
        var department = data.master(HrMasterScreen.DEPARTMENTS);
        data.employee(Map.of("departmentId", department.id()));
        data.employee();
        var page = new HrDashboardPage(driver);
        page.open();
        page.choose("department", department.name());
        page.allBranches(true);
        page.awaitAmount("allEmployess", "1");
    }
}
