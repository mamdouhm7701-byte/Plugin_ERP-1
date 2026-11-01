/* شرح الملف: رحلة HR مستقلة لطلب إجازة ثم تعديل مدتها ومراجعة الرصيد وحساب راتب نفس الشهر. الإجازة وحدها لا تخصم الراتب ما لم تسجل حركة استقطاع. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.Allure;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class HrVacationPayrollEndToEndTest extends HrCaseTest {
    @Test
    public void savedVacationUpdatesBalanceWithoutAutomaticSalaryDeduction() throws Exception {
        var vacation = data.master(HrMasterScreen.VACATION_TYPES);
        var manager = data.employee(Map.of("isDepartment", true));
        var employee =
                data.employee(
                        Map.of(
                                "vacationsBalances",
                                List.of(HrEmployeeTabData.balance(vacation, 10))));
        data.movements().expect(HrMovementRecords.Kind.VACATION, employee);
        var request = new HrVacationRequestPage(driver);
        request.open(employee.id(), employee.name(), vacation.name(), manager.name());
        Allure.step(
                "الموظف "
                        + employee.name()
                        + "؛ الأساسي 3000 ورصيد الإجازة 10 أيام؛ طلب يومي 1 و2 نوفمبر 2026");
        request.dates("2026-11-01", "2026-11-02");
        request.notes(data.name("vacation-payroll"));
        request.save();
        var records = new HrMovementRecords(driver, HrMovementRecords.Kind.VACATION);
        var saved = records.awaitSaved(employee.id());
        balance(employee, "8", "2");
        Allure.step("تعديل نهاية طلب الإجازة إلى 3 نوفمبر؛ المتاح 7 والمستهلك 3");
        request.edit(employee.id(), saved.get("id"));
        request.dates("2026-11-01", "2026-11-03");
        request.save();
        balance(employee, "7", "3");
        data.payrolls().expect(employee, 2026, 11);
        var payroll = new HrPayrollPage(driver);
        Allure.step("حساب راتب نوفمبر دون تسجيل أي استقطاع؛ المتوقع 3000 رغم طلب الإجازة المحفوظ");
        payroll.calculate(employee.id(), employee.name(), 2026, "نوفمبر", 11);
        TestSupport.DecimalAmountAssertions.amount(
                payroll.awaitSaved(employee.id(), 2026, 11).get("salary"), "3000");
    }

    private void balance(HrTestData.Record employee, String available, String consumed) {
        var balances = HrEmployeeTabData.collection(driver, employee.id(), "vacationsBalances");
        Assert.assertEquals(balances.size(), 1);
        var balance = balances.getFirst();
        TestSupport.DecimalAmountAssertions.amount(balance.get("actualValue"), "10");
        TestSupport.DecimalAmountAssertions.amount(balance.get("availableValue"), available);
        TestSupport.DecimalAmountAssertions.amount(balance.get("consumedValue"), consumed);
    }
}
