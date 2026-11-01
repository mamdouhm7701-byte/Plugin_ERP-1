/* شرح الملف: حالات مستقلة لتبويب بنود راتب الموظف: الإضافة والتعديل والحذف والاستعراض ومنع التكرار والصفر. الموظف والبنود السابقة عبر خدمة البرنامج ولا تعتمد الحالات على بعضها. */
package HumanResourcesTest;

import Plugin_ERP.Business.HumanResources.HrSalaryExpectation;
import Plugin_ERP.System_Modules.HumanResources.*;
import io.qameta.allure.*;
import java.math.BigDecimal;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrEmployeeSalaryItemsTest extends HrCaseTest {
    @DataProvider
    public Object[][] items() {
        var rows = new ArrayList<Object[]>();
        for (String type : List.of("earning", "deduction"))
            for (String nature : List.of("value", "percentage", "days", "hours"))
                rows.add(new Object[] {type, nature});
        return rows.toArray(Object[][]::new);
    }

    private HrTestData.Record item(String type, String nature) throws Exception {
        return data.master(HrMasterScreen.SALARY_ITEMS, Map.of("itemType", type, "nature", nature));
    }

    private String amount(String nature) {
        return nature.equals("percentage") ? "10" : nature.equals("value") ? "100" : "2";
    }

    private String total(String nature, String value) {
        return HrSalaryExpectation.finalAmount(
                        HrSalaryExpectation.itemTotal(
                                new BigDecimal("3000"),
                                HrSalaryExpectation.ItemNature.valueOf(
                                        nature.toUpperCase(Locale.ROOT)),
                                new BigDecimal(value),
                                new BigDecimal("8")))
                .toPlainString();
    }

    @Test(dataProvider = "items")
    @Story("إضافة بند في ملف الموظف وحفظ حسابه الصحيح")
    public void addsSalaryItemToEmployee(String type, String nature) throws Exception {
        var item = item(type, nature);
        var employee = data.employee();
        var page = new HrEmployeeSalaryItemsPage(driver);
        page.open(employee.id());
        Allure.step(
                "إضافة البند "
                        + item.name()
                        + " بقيمة "
                        + amount(nature)
                        + "؛ الإجمالي المتوقع "
                        + total(nature, amount(nature)));
        page.item(item.name());
        page.value(amount(nature));
        page.add();
        page.saveEmployee();
        var rows = HrEmployeeTabData.collection(driver, employee.id(), "salaryItems");
        Assert.assertEquals(rows.size(), 1);
        Assert.assertEquals(rows.getFirst().get("salaryItemId"), item.id());
        TestSupport.DecimalAmountAssertions.amount(
                rows.getFirst().get("total"), total(nature, amount(nature)));
    }

    @Test(dataProvider = "items")
    @Story("أول حفظ لموظف جديد يحفظ بند راتبه معه")
    public void createsEmployeeWithInitialSalaryItem(String type, String nature) throws Exception {
        var item = item(type, nature);
        String name = HrEmployeeFormData.prepareNew(driver, data);
        var page = new HrEmployeeSalaryItemsPage(driver);
        page.select();
        page.item(item.name());
        page.value(amount(nature));
        page.add();
        page.saveEmployee();
        Object id = new HrEmployeePage(driver).awaitSaved(name).get("id");
        var rows = HrEmployeeTabData.collection(driver, id, "salaryItems");
        Assert.assertEquals(rows.size(), 1);
        Assert.assertEquals(rows.getFirst().get("salaryItemId"), item.id());
        TestSupport.DecimalAmountAssertions.amount(
                rows.getFirst().get("total"), total(nature, amount(nature)));
    }

    @Test(dataProvider = "items")
    @Story("تعديل قيمة بند الموظف يعيد حسابه ويحفظه")
    public void updatesEmployeeSalaryItemValue(String type, String nature) throws Exception {
        var item = item(type, nature);
        var employee =
                data.employee(
                        Map.of(
                                "salaryItems",
                                List.of(
                                        HrEmployeeTabData.salaryItem(
                                                item,
                                                amount(nature),
                                                total(nature, amount(nature))))));
        var page = new HrEmployeeSalaryItemsPage(driver);
        page.open(employee.id());
        page.changeValue(item.name(), "1");
        page.saveEmployee();
        var rows = HrEmployeeTabData.collection(driver, employee.id(), "salaryItems");
        Assert.assertEquals(rows.size(), 1);
        TestSupport.DecimalAmountAssertions.amount(rows.getFirst().get("value"), "1");
        TestSupport.DecimalAmountAssertions.amount(
                rows.getFirst().get("total"), total(nature, "1"));
    }

    @Test(dataProvider = "items")
    @Story("استعراض بنود الموظف يعرض الاسم والنوع والطبيعة والقيمة والإجمالي")
    public void displaysEmployeeSalaryItemColumns(String type, String nature) throws Exception {
        var item = item(type, nature);
        var employee =
                data.employee(
                        Map.of(
                                "salaryItems",
                                List.of(
                                        HrEmployeeTabData.salaryItem(
                                                item,
                                                amount(nature),
                                                total(nature, amount(nature))))));
        var page = new HrEmployeeSalaryItemsPage(driver);
        page.open(employee.id());
        var row = page.displayed(item.name());
        var labels = new HrTablePage(driver);
        TestSupport.DisplayedRowAssertions.text(row, item.code(), labels.label("code"));
        TestSupport.DisplayedRowAssertions.text(row, item.name(), labels.label("name"));
        TestSupport.DisplayedRowAssertions.text(row, labels.label(type), labels.label("type"));
        TestSupport.DisplayedRowAssertions.text(row, labels.label(nature), labels.label("nature"));
        TestSupport.DisplayedRowAssertions.amount(row, amount(nature), labels.label("value"));
        TestSupport.DisplayedRowAssertions.amount(
                row, total(nature, amount(nature)), labels.label("total"));
        HrListAssertions.everyColumn(
                driver, row, "code", "name", "type", "nature", "value", "total");
    }

    @Test
    @Story("حذف بند من ملف الموظف لا يتركه بعد الحفظ")
    public void removesEmployeeSalaryItem() throws Exception {
        var item = item("earning", "value");
        var employee =
                data.employee(
                        Map.of(
                                "salaryItems",
                                List.of(HrEmployeeTabData.salaryItem(item, "100", "100"))));
        var page = new HrEmployeeSalaryItemsPage(driver);
        page.open(employee.id());
        page.deleteRow(item.name());
        page.saveEmployee();
        Assert.assertTrue(
                HrEmployeeTabData.collection(driver, employee.id(), "salaryItems").isEmpty());
    }

    @Test
    @Story("رفض إضافة نفس بند الراتب مرتين للموظف")
    public void rejectsDuplicateSalaryItem() throws Exception {
        var item = item("earning", "value");
        var employee =
                data.employee(
                        Map.of(
                                "salaryItems",
                                List.of(HrEmployeeTabData.salaryItem(item, "100", "100"))));
        var page = new HrEmployeeSalaryItemsPage(driver);
        page.open(employee.id());
        page.item(item.name());
        page.value("100");
        page.add();
        Assert.assertEquals(
                page.alert(),
                new HrTablePage(driver).label("cannotAddBenefitOrDeductionMoreThanOneToEmployee"));
        Assert.assertEquals(page.rowCount(), 1);
    }

    @Test
    @Story("رفض بند راتب بقيمة صفر")
    public void rejectsZeroSalaryItemValue() throws Exception {
        var item = item("earning", "value");
        var employee = data.employee();
        var page = new HrEmployeeSalaryItemsPage(driver);
        page.open(employee.id());
        page.item(item.name());
        page.value("0");
        Assert.assertEquals(
                page.alert(), new HrTablePage(driver).label("valueMustBeGreaterThanZero"));
        Assert.assertEquals(page.rowCount(), 0);
    }
}
