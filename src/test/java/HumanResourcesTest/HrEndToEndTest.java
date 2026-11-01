/* شرح الملف: اختبارات رحلة HR كاملة ومقصودة، منفصلة عن حالات العمليات المفردة: موظف جديد ببند راتب ثم سلفة واحتساب ومراجعة الراتب، أو طلب إجازة مرفوض دون أثر راتب. تعريفات البداية والتنظيف عبر خدمة البرنامج، وخطوات الرحلة الفعلية من الواجهة. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.time.LocalDate;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class HrEndToEndTest extends HrCaseTest {
    @Test
    @Story("رحلة موظف جديد واستحقاق وسلفة حتى الراتب والتفاصيل")
    public void employeeEarningAdvanceAndPayrollJourney() throws Exception {
        var item =
                data.master(
                        HrMasterScreen.SALARY_ITEMS,
                        Map.of("itemType", "earning", "nature", "value"));
        String name = HrEmployeeFormData.prepareNew(driver, data);
        var employeePage = new HrEmployeePage(driver);
        employeePage.text("تاريخ التسجبل", "2026-01-01");
        var items = new HrEmployeeSalaryItemsPage(driver);
        items.select();
        items.item(item.name());
        items.value("100");
        items.add();
        items.saveEmployee();
        var employee = data.createdEmployee(name);
        Allure.step("الموظف محفوظ بأساسي 3000 واستحقاق ثابت 100؛ مراجعة الاستحقاق المحفوظ");
        var savedItems = HrEmployeeTabData.collection(driver, employee.id(), "salaryItems");
        Assert.assertEquals(savedItems.size(), 1);
        TestSupport.DecimalAmountAssertions.amount(savedItems.getFirst().get("total"), "100");
        data.movements().expect(HrMovementRecords.Kind.ADVANCE, employee);
        var advance = new HrAdvancePaymentPage(driver);
        advance.open(employee.id(), employee.name());
        advance.amount("600");
        advance.installments("1");
        advance.save();
        var savedAdvance =
                new HrMovementRecords(driver, HrMovementRecords.Kind.ADVANCE)
                        .awaitSaved(employee.id());
        TestSupport.DecimalAmountAssertions.amount(savedAdvance.get("value"), "600");
        int month = LocalDate.now().getMonthValue(), year = LocalDate.now().getYear();
        String monthName =
                List.of(
                                "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو",
                                "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")
                        .get(month - 1);
        data.payrolls().expect(employee, year, month);
        var payroll = new HrPayrollPage(driver);
        Allure.step("احتساب شهر السلفة: أساسي 3000 + استحقاق 100 - قسط سلفة 600 = صافي 2500");
        payroll.calculate(employee.id(), employee.name(), year, monthName, month);
        var salary = payroll.awaitSaved(employee.id(), year, month);
        TestSupport.DecimalAmountAssertions.amount(salary.get("salary"), "2500");
        var row = payroll.displayed(salary.get("code"));
        var labels = new HrTablePage(driver);
        TestSupport.DisplayedRowAssertions.text(row, employee.name(), labels.label("employeeName"));
        TestSupport.DisplayedRowAssertions.amount(row, "2500", labels.label("netSalary"));
        var details = new HrPayrollDetailsPage(driver);
        details.open(employee.id(), year, month);
        // تفسير مؤقت وافق صاحب المشروع على السير به لحين مراجعته: الصافي هنا قبل الحركات والإجمالي
        // بعدها.
        TestSupport.DecimalAmountAssertions.amount(details.amount("netSalary"), "3000");
        TestSupport.DecimalAmountAssertions.amount(details.amount("totalSalary"), "2500");
    }

    @Test
    @Story("رفض إجازة تتجاوز الرصيد لا يسجل طلبًا ولا يخصم راتبًا")
    public void rejectedVacationCannotReduceSalary() throws Exception {
        var vacation = data.master(HrMasterScreen.VACATION_TYPES);
        var manager = data.employee(Map.of("isDepartment", true));
        var employee =
                data.employee(
                        Map.of(
                                "vacationsBalances",
                                List.of(HrEmployeeTabData.balance(vacation, 2))));
        data.movements().expect(HrMovementRecords.Kind.VACATION, employee);
        var request = new HrVacationRequestPage(driver);
        request.open(employee.id(), employee.name(), vacation.name(), manager.name());
        request.dates("2026-11-01", "2026-11-03");
        request.attemptSave();
        Assert.assertEquals(
                request.alert(), new HrTablePage(driver).label("vacationNumberNotEnough"));
        Assert.assertTrue(
                new HrMovementRecords(driver, HrMovementRecords.Kind.VACATION)
                        .records(employee.id())
                        .isEmpty());
        HrMessages.close(driver);
        data.payrolls().expect(employee, 2026, 11);
        var payroll = new HrPayrollPage(driver);
        payroll.calculate(employee.id(), employee.name(), 2026, "نوفمبر", 11);
        TestSupport.DecimalAmountAssertions.amount(
                payroll.awaitSaved(employee.id(), 2026, 11).get("salary"), "3000");
    }
}
