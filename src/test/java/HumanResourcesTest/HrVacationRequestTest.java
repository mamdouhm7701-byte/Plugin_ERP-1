/* شرح الملف: حالات طلب الإجازة منفصلة: الإضافة والتعديل والحذف والاستعراض وتأثيره على رصيد الإجازة ورفض الفترة المعكوسة أو تجاوز الرصيد. البيانات والرصيد والمعتمد تجهز عبر خدمة البرنامج وتنظف بعد الحالة. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class HrVacationRequestTest extends HrCaseTest {
    private record Scenario(
            HrTestData.Record employee, HrTestData.Record manager, HrTestData.Record vacation) {}

    private Scenario prepare() throws Exception {
        var vacation = data.master(HrMasterScreen.VACATION_TYPES);
        var manager = data.employee(Map.of("isDepartment", true));
        var employee =
                data.employee(
                        Map.of(
                                "vacationsBalances",
                                List.of(HrEmployeeTabData.balance(vacation, 10))));
        return new Scenario(employee, manager, vacation);
    }

    private HrMovementRecords records() {
        return new HrMovementRecords(driver, HrMovementRecords.Kind.VACATION);
    }

    private Map<String, Object> fixture(Scenario s) {
        return data.movements()
                .create(
                        HrMovementRecords.Kind.VACATION,
                        s.employee(),
                        Map.of(
                                "typeVacationId",
                                s.vacation().id(),
                                "adoptedFromId",
                                s.manager().id(),
                                "transactionDate",
                                "2026-11-01",
                                "startDate",
                                "2026-11-01",
                                "endDate",
                                "2026-11-02",
                                "notes",
                                data.name("vacation-notes")));
    }

    private HrVacationRequestPage open(Scenario s) {
        data.movements().expect(HrMovementRecords.Kind.VACATION, s.employee());
        var page = new HrVacationRequestPage(driver);
        page.open(s.employee().id(), s.employee().name(), s.vacation().name(), s.manager().name());
        return page;
    }

    @Test
    @Story("إضافة طلب إجازة يومين للموظف الصحيح")
    public void createsTwoDayVacationRequest() throws Exception {
        var s = prepare();
        var page = open(s);
        page.dates("2026-11-01", "2026-11-02");
        page.notes(data.name("vacation-notes"));
        TestSupport.DecimalAmountAssertions.amount(page.days(), "2");
        page.save();
        var actual = records().awaitSaved(s.employee().id());
        Assert.assertEquals(actual.get("typeVacationId"), s.vacation().id());
        Assert.assertEquals(actual.get("adoptedFromId"), s.manager().id());
        Assert.assertEquals(actual.get("startDate").toString().substring(0, 10), "2026-11-01");
        Assert.assertEquals(actual.get("endDate").toString().substring(0, 10), "2026-11-02");
        Assert.assertEquals(actual.get("notes"), data.name("vacation-notes"));
    }

    @Test
    @Story("تعديل نهاية الإجازة يحفظ ثلاثة أيام بدل يومين")
    public void updatesVacationEndDate() throws Exception {
        var s = prepare();
        var saved = fixture(s);
        var page = new HrVacationRequestPage(driver);
        page.edit(s.employee().id(), saved.get("id"));
        page.dates("2026-11-01", "2026-11-03");
        TestSupport.DecimalAmountAssertions.amount(page.days(), "3");
        page.save();
        Assert.assertEquals(
                records()
                        .detail(s.employee().id(), saved.get("id"))
                        .get("endDate")
                        .toString()
                        .substring(0, 10),
                "2026-11-03");
    }

    @Test
    @Story("حذف طلب الإجازة يزيل الطلب المحدد")
    public void deletesVacationRequest() throws Exception {
        var s = prepare();
        var saved = fixture(s);
        records().delete(s.employee().id(), saved);
        Assert.assertTrue(records().records(s.employee().id()).isEmpty());
    }

    @Test
    @Story("إلغاء حذف طلب الإجازة يحتفظ بالطلب")
    public void cancellingDeleteKeepsVacation() throws Exception {
        var s = prepare();
        var saved = fixture(s);
        records().requestDelete(s.employee().id(), saved);
        new HrTablePage(driver).cancelDelete();
        Assert.assertEquals(
                records().detail(s.employee().id(), saved.get("id")).get("code"),
                saved.get("code"));
    }

    @Test
    @Story("استعراض طلب الإجازة يعرض الموظف والنوع والمعتمد والتواريخ")
    public void displaysVacationRequestColumns() throws Exception {
        var s = prepare();
        var saved = fixture(s);
        var row = records().displayed(saved.get("code"));
        var labels = new HrTablePage(driver);
        TestSupport.DisplayedRowAssertions.text(
                row, saved.get("code").toString(), labels.label("code"));
        TestSupport.DisplayedRowAssertions.text(row, s.employee().name(), labels.label("employee"));
        TestSupport.DisplayedRowAssertions.text(
                row, s.vacation().name(), labels.label("VacationType"));
        TestSupport.DisplayedRowAssertions.text(
                row, s.manager().name(), labels.label("adoptedFrom"));
        Assert.assertEquals(
                Plugin_ERP.Util.DocumentDates.parse(
                                TestSupport.DisplayedRowAssertions.column(
                                        row, labels.label("startVacationForm")))
                        .toString(),
                "2026-11-01");
        Assert.assertEquals(
                Plugin_ERP.Util.DocumentDates.parse(
                                TestSupport.DisplayedRowAssertions.column(
                                        row, labels.label("endVacationAt")))
                        .toString(),
                "2026-11-02");
        HrListAssertions.everyColumn(
                driver,
                row,
                "code",
                "employee",
                "VacationType",
                "adoptedFrom",
                "startVacationForm",
                "endVacationAt");
    }

    @Test
    @Story("طلب يومين يقلل رصيد الإجازة من 10 إلى 8")
    public void vacationConsumesOnlyItsDays() throws Exception {
        var s = prepare();
        fixture(s);
        var employee = new HrEmployeePage(driver).readId(s.employee().id());
        var rows = HrEmployeeTabData.collection(driver, s.employee().id(), "vacationsBalances");
        var balance =
                rows.stream()
                        .filter(r -> s.vacation().id().equals(r.get("vacationId")))
                        .findFirst()
                        .orElseThrow();
        TestSupport.DecimalAmountAssertions.amount(balance.get("consumedValue"), "2");
        TestSupport.DecimalAmountAssertions.amount(balance.get("availableValue"), "8");
        TestSupport.DecimalAmountAssertions.amount(employee.get("basicSalary"), "3000");
    }

    @Test
    @Story("رفض نهاية إجازة قبل بدايتها")
    public void rejectsReversedVacationDates() throws Exception {
        var s = prepare();
        var page = open(s);
        page.dates("2026-11-03", "2026-11-01");
        page.attemptSave();
        Assert.assertEquals(
                page.alert(), new HrTablePage(driver).label("startDateCantbeGreaterThanEndDate"));
        Assert.assertTrue(records().records(s.employee().id()).isEmpty());
    }

    @Test
    @Story("رفض إجازة 11 يومًا عندما المتاح 10")
    public void rejectsVacationBeyondAvailableBalance() throws Exception {
        var s = prepare();
        var page = open(s);
        page.dates("2026-11-01", "2026-11-11");
        TestSupport.DecimalAmountAssertions.amount(page.days(), "11");
        page.attemptSave();
        Assert.assertEquals(page.alert(), new HrTablePage(driver).label("vacationNumberNotEnough"));
        Assert.assertTrue(records().records(s.employee().id()).isEmpty());
    }
}
