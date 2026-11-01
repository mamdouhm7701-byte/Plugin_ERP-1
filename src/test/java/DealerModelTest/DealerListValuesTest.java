/* شرح الملف: يجهز سجلًا مستقلًا لكل استعراض للعملاء والموردين والمناديب والتصنيفات والمتعامل الرئيسي، ويطابق الاسم والكود في صفه الصحيح بدل الاكتفاء بظهور جدول. */
package DealerModelTest;

import static DealerModelTest.DealerTestData.fields;

import static TestSupport.DisplayedRowAssertions.*;

import Plugin_ERP.Enums.Pages;
import Plugin_ERP.System_Modules.Login.DealerModel.Customers;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

public final class DealerListValuesTest extends DealerScenarioTest {
    @DataProvider
    public Object[][] lists() {
        return new Object[][] {
            {Pages.CUSTOMERS, "اسم العميل"},
            {Pages.SUPPLIERS, "اسم المورد"},
            {Pages.AGENTS, "مندوب"},
            {Pages.CUSTOMERCLASS, "اسم التصنيف"},
            {Pages.MAINDEALERS, "اسم المتعامل الرئيسي"}
        };
    }

    @Test(dataProvider = "lists")
    public void ownedDealerNameAndCodeAppearUnderTheirColumns(Pages route, String nameColumn) {
        String phone = uniquePhone();
        String taxNumber = uniqueTaxNumber();
        var record =
                switch (route) {
                    case CUSTOMERS ->
                            data().fixture(
                                            "list-customer",
                                            "Customers",
                                            fields(
                                                    "dealerType",
                                                    "Customer",
                                                    "isActive",
                                                    true,
                                                    "isTaxable",
                                                    false,
                                                    "isClosed",
                                                    false,
                                                    "cashSales",
                                                    true,
                                                    "creditSales",
                                                    true,
                                                    "creditLimit",
                                                    2500,
                                                    "phone",
                                                    phone,
                                                    "taxNumber",
                                                    taxNumber,
                                                    "accountId",
                                                    data().account().id()));
                    case SUPPLIERS ->
                            data().fixture(
                                            "list-supplier",
                                            "Suppliers",
                                            fields(
                                                    "dealerType",
                                                    "Supplier",
                                                    "isActive",
                                                    true,
                                                    "isTaxable",
                                                    false,
                                                    "isClosed",
                                                    false,
                                                    "cashPurchase",
                                                    true,
                                                    "creditPurchase",
                                                    true,
                                                    "phone",
                                                    phone,
                                                    "accountId",
                                                    data().account().id()));
                    case AGENTS -> data().agent("Sales");
                    case CUSTOMERCLASS -> data().classification("Customers");
                    case MAINDEALERS -> data().mainDealer("Customers");
                    default ->
                            throw new IllegalArgumentException("Unsupported dealer list: " + route);
                };
        var stored = data().read(record);
        Assert.assertEquals(stored.get("arabicName"), record.name(), "تجهيز اسم سجل التجربة");
        Assert.assertNotNull(stored.get("code"), "تجهيز كود سجل التجربة");
        Allure.step(
                "فتح الاستعراض ومطابقة الاسم " + record.name() + " والكود " + stored.get("code"));
        var page = new Customers(driver);
        page.NavigationHelper(route);
        var row = page.displayedDealerRow(nameColumn, record.name());
        text(row, record.name(), nameColumn);
        text(row, stored.get("code").toString(), "الكود");
        if (route == Pages.CUSTOMERS) {
            Assert.assertEquals(stored.get("phone"), phone, "رقم جوال عميل التجربة محفوظ");
            Assert.assertEquals(stored.get("taxNumber"), taxNumber, "رقم ضريبة عميل التجربة محفوظ");
            text(row, phone, "جوال العميل");
            text(row, taxNumber, "الرقم الضريبي");
            amount(row, "2500", "الحد الائتماني");
        }
        if (route == Pages.SUPPLIERS) {
            Assert.assertEquals(stored.get("phone"), phone, "رقم جوال مورد التجربة محفوظ");
            text(row, phone, "جوال المورد");
        }
        if (route == Pages.MAINDEALERS) text(row, "العملاء", "النوع");
    }
}
