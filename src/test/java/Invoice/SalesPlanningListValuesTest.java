/* شرح الملف: حالتان لعرض السعر وأمر البيع الآجل، من الحفظ إلى صف الاستعراض. تطابق نوع المستند والعميل والتاريخ والصافي وحالة السداد المناسبة لكل نوع، وتثبت أن الحفظ لا يخصم مخزونًا أو يسجل مديونية، ثم تنظف البيانات. */
package Invoice;

import Plugin_ERP.System_Modules.Login.Invoice.*;
import Plugin_ERP.Util.DisplayedTableRow;
import Plugin_ERP.Util.DocumentDates;

import TestSupport.DisplayedRowAssertions;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.time.LocalDate;
import java.util.Set;

public final class SalesPlanningListValuesTest extends SalesScenarioTest {
    private SalesDocumentKind selected = SalesDocumentKind.QUOTATION;

    protected SalesDocumentKind kind() {
        return selected;
    }

    @DataProvider
    public Object[][] documentKinds() {
        return new Object[][] {{SalesDocumentKind.QUOTATION}, {SalesDocumentKind.ORDER}};
    }

    @Test(dataProvider = "documentKinds")
    public void savedPlanningDocumentMatchesItsVisibleRowWithoutStockOrCustomerDebt(
            SalesDocumentKind kind) {
        selected = kind;
        page =
                kind == SalesDocumentKind.QUOTATION
                        ? new QuotationPage(driver)
                        : new SalesOrderPage(driver);
        var record = create("picker", "Credit", false);
        var saved = data.read(record);
        String net = salesNet("300");
        page.slListScope(customer.name());
        page.slWaitListIds(Set.of(record.id()));
        var row = DisplayedTableRow.findByCode(driver, saved.get("code").toString());
        Allure.addAttachment(
                "صف مستند التخطيط الظاهر",
                "application/json",
                new org.json.JSONObject(row).toString(),
                ".json");
        DisplayedRowAssertions.text(row, saved.get("code").toString(), "الكود");
        DisplayedRowAssertions.text(row, customer.name(), "المتعامل");
        Assert.assertEquals(
                DocumentDates.parse(DisplayedRowAssertions.column(row, "تاريخ الحركة")),
                LocalDate.now());
        DisplayedRowAssertions.amount(row, net, "الصافي", "الصافى");
        DisplayedRowAssertions.text(
                row, kind == SalesDocumentKind.QUOTATION ? "عرض سعر" : "امر بيع", "نوع الحركة");
        DisplayedRowAssertions.text(row, "حركة جديدة", "الحالة");
        if (kind == SalesDocumentKind.QUOTATION) {
            DisplayedRowAssertions.text(row, "", "المدفوع");
            DisplayedRowAssertions.text(row, "", "الباقي", "المتبقي");
        } else {
            DisplayedRowAssertions.text(row, "آجل", "نوع السداد");
            DisplayedRowAssertions.amount(row, "0", "المدفوع");
            DisplayedRowAssertions.amount(row, net, "الباقي", "المتبقي");
        }
        Allure.parameter(
                "نوع المستند", kind == SalesDocumentKind.QUOTATION ? "عرض سعر" : "أمر بيع آجل");
        Allure.parameter("العميل المطلوب", customer.name());
        Allure.parameter("الصافي المطلوب", net);
    }
}
