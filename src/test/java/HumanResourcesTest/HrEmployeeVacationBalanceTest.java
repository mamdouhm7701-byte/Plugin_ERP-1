/* شرح الملف: يختبر تبويب أرصدة إجازات الموظف بإضافة وتعديل وحذف واستعراض مستقل، ومنع التكرار والرصيد غير الموجب والنوع الناقص. تجهيز الموظف والرصيد السابق وتنظيفهما عبر خدمة البرنامج. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrEmployeeVacationBalanceTest extends HrCaseTest {
    @Test
    @Story("منع حذف رصيد إجازة استُخدم في طلب محفوظ")
    public void rejectsDeletingUsedVacationBalance() throws Exception {
        var vacation = data.master(HrMasterScreen.VACATION_TYPES);
        var manager = data.employee(Map.of("isDepartment", true));
        var employee =
                data.employee(
                        Map.of(
                                "vacationsBalances",
                                List.of(HrEmployeeTabData.balance(vacation, 10))));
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
                                data.name("used-balance")));
        var page = new HrEmployeeVacationBalancePage(driver);
        page.open(employee.id());
        var row = page.displayed(vacation.name());
        TestSupport.DisplayedRowAssertions.amount(
                row, "2", new HrTablePage(driver).label("consumedBalance"));
        page.deleteRow(vacation.name());
        Assert.assertEquals(
                page.alert(), new HrTablePage(driver).label("vacationCantBeDeletedAsItUsed"));
        Assert.assertEquals(page.rowCount(), 1, "حذف رصيد إجازة مستهلك");
        Assert.assertEquals(
                HrEmployeeTabData.collection(driver, employee.id(), "vacationsBalances").size(),
                1,
                "رصيد الإجازة المستخدم اختفى من الموظف");
    }

    @Test
    @Story("إضافة رصيد إجازة 10 أيام للموظف")
    public void addsVacationBalance() throws Exception {
        var vacation = data.master(HrMasterScreen.VACATION_TYPES);
        var employee = data.employee();
        var page = new HrEmployeeVacationBalancePage(driver);
        page.open(employee.id());
        Allure.step("إضافة إجازة " + vacation.name() + " برصيد فعلي 10 أيام");
        page.vacation(vacation.name());
        page.actual("10");
        page.add();
        page.saveEmployee();
        var rows = HrEmployeeTabData.collection(driver, employee.id(), "vacationsBalances");
        Assert.assertEquals(rows.size(), 1);
        Assert.assertEquals(rows.getFirst().get("vacationId"), vacation.id());
        TestSupport.DecimalAmountAssertions.amount(rows.getFirst().get("actualValue"), "10");
        TestSupport.DecimalAmountAssertions.amount(rows.getFirst().get("availableValue"), "10");
        TestSupport.DecimalAmountAssertions.amount(rows.getFirst().get("consumedValue"), "0");
    }

    @Test
    @Story("تعديل رصيد الإجازة من 10 إلى 20 يومًا")
    public void updatesVacationBalance() throws Exception {
        var vacation = data.master(HrMasterScreen.VACATION_TYPES);
        var employee =
                data.employee(
                        Map.of(
                                "vacationsBalances",
                                List.of(HrEmployeeTabData.balance(vacation, 10))));
        var page = new HrEmployeeVacationBalancePage(driver);
        page.open(employee.id());
        page.editRow(vacation.name());
        page.actual("20");
        page.update();
        page.saveEmployee();
        var rows = HrEmployeeTabData.collection(driver, employee.id(), "vacationsBalances");
        Assert.assertEquals(rows.size(), 1);
        TestSupport.DecimalAmountAssertions.amount(rows.getFirst().get("actualValue"), "20");
        TestSupport.DecimalAmountAssertions.amount(rows.getFirst().get("availableValue"), "20");
    }

    @Test
    @Story("أول حفظ لموظف جديد يحفظ رصيد إجازته معه")
    public void createsEmployeeWithInitialVacationBalance() throws Exception {
        var vacation = data.master(HrMasterScreen.VACATION_TYPES);
        String name = HrEmployeeFormData.prepareNew(driver, data);
        var page = new HrEmployeeVacationBalancePage(driver);
        page.select();
        page.vacation(vacation.name());
        page.actual("10");
        page.add();
        page.saveEmployee();
        Object id = new HrEmployeePage(driver).awaitSaved(name).get("id");
        var rows = HrEmployeeTabData.collection(driver, id, "vacationsBalances");
        Assert.assertEquals(rows.size(), 1);
        Assert.assertEquals(rows.getFirst().get("vacationId"), vacation.id());
        TestSupport.DecimalAmountAssertions.amount(rows.getFirst().get("availableValue"), "10");
    }

    @Test
    @Story("حذف رصيد إجازة لم يستخدم")
    public void removesUnusedVacationBalance() throws Exception {
        var vacation = data.master(HrMasterScreen.VACATION_TYPES);
        var employee =
                data.employee(
                        Map.of(
                                "vacationsBalances",
                                List.of(HrEmployeeTabData.balance(vacation, 10))));
        var page = new HrEmployeeVacationBalancePage(driver);
        page.open(employee.id());
        page.deleteRow(vacation.name());
        page.saveEmployee();
        Assert.assertTrue(
                HrEmployeeTabData.collection(driver, employee.id(), "vacationsBalances").isEmpty());
    }

    @Test
    @Story("استعراض رصيد الإجازة يعرض الفعلي والمتاح والمستهلك")
    public void displaysVacationBalanceColumns() throws Exception {
        var vacation = data.master(HrMasterScreen.VACATION_TYPES);
        var employee =
                data.employee(
                        Map.of(
                                "vacationsBalances",
                                List.of(HrEmployeeTabData.balance(vacation, 10))));
        var page = new HrEmployeeVacationBalancePage(driver);
        page.open(employee.id());
        var row = page.displayed(vacation.name());
        var labels = new HrTablePage(driver);
        TestSupport.DisplayedRowAssertions.text(row, vacation.name(), labels.label("VacationType"));
        TestSupport.DisplayedRowAssertions.amount(row, "10", labels.label("actualBalance"));
        TestSupport.DisplayedRowAssertions.amount(row, "10", labels.label("availableBalance"));
        TestSupport.DisplayedRowAssertions.amount(row, "0", labels.label("consumedBalance"));
        HrListAssertions.everyColumn(
                driver,
                row,
                "VacationType",
                "actualBalance",
                "availableBalance",
                "consumedBalance");
    }

    @Test
    @Story("رفض تكرار نفس نوع الإجازة للموظف")
    public void rejectsDuplicateVacationBalance() throws Exception {
        var vacation = data.master(HrMasterScreen.VACATION_TYPES);
        var employee =
                data.employee(
                        Map.of(
                                "vacationsBalances",
                                List.of(HrEmployeeTabData.balance(vacation, 10))));
        var page = new HrEmployeeVacationBalancePage(driver);
        page.open(employee.id());
        page.vacation(vacation.name());
        page.actual("20");
        page.add();
        Assert.assertEquals(page.alert(), new HrTablePage(driver).label("vacationAlreadyExists"));
        Assert.assertEquals(page.rowCount(), 1);
    }

    @Test
    @Story("رفض رصيد إجازة بلا نوع")
    public void rejectsMissingVacationType() throws Exception {
        var employee = data.employee();
        var page = new HrEmployeeVacationBalancePage(driver);
        page.open(employee.id());
        page.actual("10");
        page.add();
        Assert.assertEquals(page.alert(), new HrTablePage(driver).label("vacationTypeRequired"));
        Assert.assertEquals(page.rowCount(), 0);
    }

    @DataProvider
    public Object[][] nonPositiveBalances() {
        return new Object[][] {{"0"}, {"-1"}};
    }

    @Test(dataProvider = "nonPositiveBalances")
    @Story("منع حفظ رصيد إجازة جديد بصفر أو بالسالب")
    public void rejectsNonPositiveBalance(String amount) throws Exception {
        var vacation = data.master(HrMasterScreen.VACATION_TYPES);
        var employee = data.employee();
        var page = new HrEmployeeVacationBalancePage(driver);
        page.open(employee.id());
        page.vacation(vacation.name());
        page.actual(amount);
        page.add();
        Plugin_ERP.System_Modules.HumanResources.HrMessages.close(driver);
        page.saveEmployee();
        var rows = HrEmployeeTabData.collection(driver, employee.id(), "vacationsBalances");
        for (var row : rows) {
            Assert.assertTrue(
                    new java.math.BigDecimal(row.get("actualValue").toString()).signum() > 0,
                    "لا يجب حفظ رصيد فعلي صفر أو سالب؛ إدخال الحالة " + amount);
            Assert.assertTrue(
                    new java.math.BigDecimal(row.get("availableValue").toString()).signum() > 0,
                    "لا يجب حفظ رصيد متاح صفر أو سالب عند إنشاء رصيد جديد");
        }
    }
}
