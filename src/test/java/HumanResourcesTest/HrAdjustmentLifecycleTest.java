/* شرح الملف: كل إضافة أو تعديل أو استعراض أو حذف للاستحقاق والاستقطاع حالة مستقلة. يراجع الحساب من الأساسي، ومنها أمثلة أساسي 5000 للنسبة واليوم والأربع ساعات، ويتأكد من المبلغ في الشاشة وبعد الحفظ. بيانات كل حالة تُجهز وتُنظف عبر خدمة البرنامج. */
package HumanResourcesTest;

import Plugin_ERP.Business.HumanResources.HrSalaryExpectation;
import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.math.BigDecimal;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrAdjustmentLifecycleTest extends HrCaseTest {
    @DataProvider
    public Object[][] items() {
        List<Object[]> rows = new ArrayList<>();
        for (String type : List.of("earning", "deduction"))
            for (var nature :
                    Map.of(
                                    "value",
                                    "قيمة",
                                    "percentage",
                                    "نسبة مئوية",
                                    "days",
                                    "أيام",
                                    "hours",
                                    "ساعات")
                            .entrySet())
                rows.add(new Object[] {type, nature.getKey(), nature.getValue()});
        return rows.toArray(Object[][]::new);
    }

    @DataProvider
    public Object[][] types() {
        return new Object[][] {{"earning"}, {"deduction"}};
    }

    private HrMovementRecords records() {
        return new HrMovementRecords(driver, HrMovementRecords.Kind.ADJUSTMENT);
    }

    private HrTestData.Record item(String type, String nature) throws Exception {
        return data.master(HrMasterScreen.SALARY_ITEMS, Map.of("itemType", type, "nature", nature));
    }

    private String value(String nature) {
        return nature.equals("value") ? "100" : nature.equals("percentage") ? "10" : "2";
    }

    private String expected(String nature, String value) {
        return HrSalaryExpectation.finalAmount(
                        HrSalaryExpectation.itemTotal(
                                new BigDecimal("3000"),
                                HrSalaryExpectation.ItemNature.valueOf(
                                        nature.toUpperCase(Locale.ROOT)),
                                new BigDecimal(value)))
                .toPlainString();
    }

    private void exact(Object actual, String expected) {
        Assert.assertEquals(
                HrSalaryExpectation.finalAmount(new BigDecimal(actual.toString())),
                new BigDecimal(expected).setScale(2),
                "قيمة البند لا تطابق الحساب المستقل");
    }

    @Test(dataProvider = "types")
    @Story("أساسي 5000: نسبة 10% تساوي 500 للاستحقاق والاستقطاع")
    public void tenPercentOfFiveThousandIsFiveHundred(String type) throws Exception {
        confirmedExample(type, "percentage", "10", "500.00", "نسبة 10% من الأساسي 5000");
    }

    @Test(dataProvider = "types")
    @Story("أساسي 5000: يوم واحد يساوي 164.38 بقسمة الراتب على 30.4167")
    public void oneDayOfFiveThousandUsesAverageMonth(String type) throws Exception {
        confirmedExample(type, "days", "1", "164.38", "يوم واحد: 5000 ÷ 30.4167");
    }

    @Test(dataProvider = "types")
    @Story("أساسي 5000: أربع ساعات تساوي 82.19 واليوم 8 ساعات")
    public void fourHoursOfFiveThousandEqualHalfDay(String type) throws Exception {
        confirmedExample(type, "hours", "4", "82.19", "4 ساعات: 5000 ÷ 30.4167 ÷ 8 × 4");
    }

    private void confirmedExample(
            String type, String nature, String value, String expected, String calculation)
            throws Exception {
        var employee = data.employee(Map.of("basicSalary", 5000));
        exact(employee.values().get("basicSalary"), "5000");
        var item = item(type, nature);
        Allure.step(
                "موظف التجربة " + employee.name() + "؛ الأساسي المحفوظ 5000؛ بند " + item.name());
        Allure.step(
                (type.equals("earning") ? "استحقاق " : "استقطاع ")
                        + calculation
                        + "؛ المبلغ المتوقع بعد التقريب "
                        + expected);
        data.movements().expect(HrMovementRecords.Kind.ADJUSTMENT, employee);
        var page = new HrAdjustmentPage(driver);
        page.open(employee.id(), employee.name(), type, item.name());
        page.value(value);
        page.awaitTotal(expected);
        exact(page.total(), expected);
        page.save();
        var saved = records().awaitSaved(employee.id());
        Assert.assertEquals(saved.get("salaryItemId"), item.id(), "البند المحفوظ هو بند التجربة");
        Assert.assertEquals(
                saved.get("itemType"), type, "نوع البند مطابق للاستحقاق أو الاستقطاع المختار");
        Assert.assertEquals(
                saved.get("nature"), nature, "طبيعة البند مطابقة للنسبة أو الأيام أو الساعات");
        exact(saved.get("value"), value);
        exact(saved.get("total"), expected);
    }

    @Test(dataProvider = "items")
    @Story("إضافة استحقاق أو استقطاع بحساب صحيح من الأساسي")
    public void createsAdjustmentUsingBasicSalary(String type, String nature, String natureLabel)
            throws Exception {
        var employee = data.employee();
        var item = item(type, nature);
        data.movements().expect(HrMovementRecords.Kind.ADJUSTMENT, employee);
        var page = new HrAdjustmentPage(driver);
        page.open(employee.id(), employee.name(), type, item.name());
        page.value(value(nature));
        String expected = expected(nature, value(nature));
        Allure.step("مراجعة إجمالي البند " + natureLabel + ": " + expected);
        page.awaitTotal(expected);
        exact(page.total(), expected);
        page.save();
        var actual = records().awaitSaved(employee.id());
        Assert.assertEquals(actual.get("salaryItemId"), item.id());
        exact(actual.get("total"), expected);
        Assert.assertEquals(actual.get("itemType"), type);
        Assert.assertEquals(actual.get("nature"), nature);
    }

    @Test(dataProvider = "items")
    @Story("تعديل قيمة الاستحقاق أو الاستقطاع يعيد الحساب")
    public void updatesAdjustmentValue(String type, String nature, String natureLabel)
            throws Exception {
        var employee = data.employee();
        var item = item(type, nature);
        var saved =
                data.movements()
                        .adjustment(
                                employee,
                                item,
                                type,
                                nature,
                                value(nature),
                                expected(nature, value(nature)));
        var page = new HrAdjustmentPage(driver);
        page.edit(employee.id(), saved.get("id"));
        String changed = nature.equals("value") ? "150" : nature.equals("percentage") ? "5" : "1";
        page.value(changed);
        page.awaitTotal(expected(nature, changed));
        exact(page.total(), expected(nature, changed));
        page.save();
        var actual = records().detail(employee.id(), saved.get("id"));
        exact(actual.get("value"), changed);
        exact(actual.get("total"), expected(nature, changed));
        Assert.assertEquals(actual.get("code"), saved.get("code"));
    }

    @Test(dataProvider = "types")
    @Story("الاستعراض يعرض موظف البند ونوعه وقيمته وفترته")
    public void displaysAdjustmentColumns(String type) throws Exception {
        var employee = data.employee(Map.of("jobNumber", "1234567"));
        var saved =
                data.movements()
                        .adjustment(employee, item(type, "value"), type, "value", "100", "100");
        var row = records().displayed(saved.get("code"));
        var table = new HrTablePage(driver);
        TestSupport.DisplayedRowAssertions.text(
                row, saved.get("code").toString(), table.label("code"));
        TestSupport.DisplayedRowAssertions.text(row, "1234567", table.label("jobNumber"));
        TestSupport.DisplayedRowAssertions.text(row, employee.name(), table.label("employeeName"));
        TestSupport.DisplayedRowAssertions.amount(row, "100", table.label("value"));
        TestSupport.DisplayedRowAssertions.text(
                row,
                table.label(type.equals("earning") ? "benefit" : "Deduction"),
                table.label("type"));
        for (var field :
                Map.of("fromMonth", "1", "toMonth", "1", "fromYear", "2026", "toYear", "2026")
                        .entrySet())
            TestSupport.DisplayedRowAssertions.amount(
                    row, field.getValue(), table.label(field.getKey()));
        HrListAssertions.everyColumn(
                driver,
                row,
                "code",
                "employeeName",
                "jobNumber",
                "type",
                "value",
                "fromYear",
                "fromMonth",
                "toYear",
                "toMonth");
    }

    @Test(dataProvider = "types")
    @Story("حذف استحقاق أو استقطاع غير مرتبط براتب")
    public void deletesAdjustment(String type) throws Exception {
        var employee = data.employee();
        var saved =
                data.movements()
                        .adjustment(employee, item(type, "value"), type, "value", "100", "100");
        records().delete(employee.id(), saved);
        Assert.assertTrue(records().records(employee.id()).isEmpty());
    }

    @Test(dataProvider = "types")
    @Story("إلغاء حذف الاستحقاق أو الاستقطاع يحتفظ بالحركة")
    public void cancellingDeleteKeepsAdjustment(String type) throws Exception {
        var employee = data.employee();
        var saved =
                data.movements()
                        .adjustment(employee, item(type, "value"), type, "value", "100", "100");
        records().requestDelete(employee.id(), saved);
        new HrTablePage(driver).cancelDelete();
        Assert.assertEquals(
                records().detail(employee.id(), saved.get("id")).get("total"), saved.get("total"));
    }
}
