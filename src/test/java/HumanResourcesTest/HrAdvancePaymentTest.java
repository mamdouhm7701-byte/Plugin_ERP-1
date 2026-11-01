/* شرح الملف: كل سلوك للسلفة حالة مستقلة بموظف مجهز عبر خدمة البرنامج: إنشاء وتعديل واستعراض وحذف وإلغاء حذف ورفض الصفر والتحقق من تاريخ الأقساط. التنظيف عبر خدمة البرنامج بعد كل حالة. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.time.LocalDate;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrAdvancePaymentTest extends HrCaseTest {
    private HrMovementRecords records() {
        return new HrMovementRecords(driver, HrMovementRecords.Kind.ADVANCE);
    }

    @Test
    @Story("إضافة سلفة 600 بقسط واحد")
    public void createsAdvanceWithExactInstallment() throws Exception {
        var employee = data.employee();
        data.movements().expect(HrMovementRecords.Kind.ADVANCE, employee);
        var page = new HrAdvancePaymentPage(driver);
        page.open(employee.id(), employee.name());
        page.amount("600");
        page.installments("1");
        Allure.step("حفظ سلفة 600 بقسط واحد قيمته 600 للموظف " + employee.name());
        page.save();
        var saved = records().awaitSaved(employee.id());
        Assert.assertEquals(saved.get("isAdvancePayment"), true);
        TestSupport.DecimalAmountAssertions.amount(saved.get("total"), "600");
        TestSupport.DecimalAmountAssertions.amount(saved.get("value"), "600");
        TestSupport.DecimalAmountAssertions.amount(saved.get("installmentsNumber"), "1");
    }

    @Test
    @Story("تعديل قيمة السلفة")
    public void updatesAdvanceAmount() throws Exception {
        var employee = data.employee();
        var saved = data.movements().advance(employee);
        var page = new HrAdvancePaymentPage(driver);
        page.edit(employee.id(), saved.get("id"));
        page.amount("800");
        page.installments("1");
        page.save();
        var actual = records().detail(employee.id(), saved.get("id"));
        TestSupport.DecimalAmountAssertions.amount(actual.get("total"), "800");
        TestSupport.DecimalAmountAssertions.amount(actual.get("value"), "800");
        Assert.assertEquals(actual.get("code"), saved.get("code"));
    }

    @Test
    @Story("استعراض السلفة يعرض الموظف والمبلغ والقسط والفترة الصحيحة")
    public void displaysAdvanceValues() throws Exception {
        var employee = data.employee();
        var saved = data.movements().advance(employee);
        var row = records().displayed(saved.get("code"));
        var table = new HrTablePage(driver);
        TestSupport.DisplayedRowAssertions.text(
                row, saved.get("code").toString(), table.label("transactionNumber"));
        Assert.assertEquals(
                Plugin_ERP.Util.DocumentDates.parse(
                                TestSupport.DisplayedRowAssertions.column(
                                        row, table.label("transactionDate")))
                        .toString(),
                "2026-01-01");
        TestSupport.DisplayedRowAssertions.text(row, employee.name(), table.label("employeeName"));
        for (var pair :
                Map.of(
                                "advancePaymentValue",
                                "600",
                                "monthlyPaidValue",
                                "600",
                                "installmentsNumber",
                                "1",
                                "fromMonth",
                                "1",
                                "toMonth",
                                "1",
                                "fromYear",
                                "2026",
                                "toYear",
                                "2026")
                        .entrySet())
            TestSupport.DisplayedRowAssertions.amount(
                    row, pair.getValue(), table.label(pair.getKey()));
        HrListAssertions.everyColumn(
                driver,
                row,
                "transactionNumber",
                "transactionDate",
                "employeeName",
                "advancePaymentValue",
                "installmentsNumber",
                "monthlyPaidValue",
                "fromMonth",
                "fromYear",
                "toMonth",
                "toYear");
    }

    @Test
    @Story("حذف سلفة غير محتسبة في راتب")
    public void deletesUncalculatedAdvance() throws Exception {
        var employee = data.employee();
        var saved = data.movements().advance(employee);
        records().delete(employee.id(), saved);
        Assert.assertTrue(records().records(employee.id()).isEmpty());
    }

    @Test
    @Story("إلغاء حذف السلفة يحتفظ بها")
    public void cancellingDeleteKeepsAdvance() throws Exception {
        var employee = data.employee();
        var saved = data.movements().advance(employee);
        records().requestDelete(employee.id(), saved);
        new HrTablePage(driver).cancelDelete();
        Assert.assertEquals(
                records().detail(employee.id(), saved.get("id")).get("code"), saved.get("code"));
    }

    @Test
    @Story("رفض سلفة بقيمة صفر")
    public void rejectsZeroAdvance() throws Exception {
        rejectZero(true);
    }

    @Test
    @Story("رفض سلفة بعدد أقساط صفر")
    public void rejectsZeroInstallments() throws Exception {
        rejectZero(false);
    }

    private void rejectZero(boolean amount) throws Exception {
        var employee = data.employee();
        data.movements().expect(HrMovementRecords.Kind.ADVANCE, employee);
        var page = new HrAdvancePaymentPage(driver);
        page.open(employee.id(), employee.name());
        page.amount(amount ? "0" : "600");
        page.installments(amount ? "1" : "0");
        page.attemptSave();
        Assert.assertTrue(page.noSaveWasSent(), "لا يجب إرسال حفظ سلفة ببيانات صفرية");
        Assert.assertTrue(records().records(employee.id()).isEmpty());
    }

    @Test
    @Story("تاريخ نهاية القسط الثاني يحتفظ بالسنة الصحيحة")
    public void twoInstallmentsKeepTheCorrectEndYear() throws Exception {
        var employee = data.employee();
        var page = new HrAdvancePaymentPage(driver);
        page.open(employee.id(), employee.name());
        page.amount("600");
        page.installments("2");
        LocalDate start = Plugin_ERP.Util.DocumentDates.parse(page.transactionDate());
        String expected = start.plusMonths(1).toString();
        Allure.step("نهاية القسط الثاني لسلفة تبدأ " + start + " يجب أن تكون " + expected);
        Assert.assertTrue(
                page.periodHint().contains(expected),
                "نهاية السلفة المتوقعة " + expected + "؛ المعروض " + page.periodHint());
    }
}
