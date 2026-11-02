/* شرح الملف: ثلاث حالات مستقلة لفاتورة المشتريات وأمر الشراء والمرتجع الآجل، من الحفظ إلى صف الاستعراض. تطابق المورد والتاريخ والصافي والمدفوع والباقي، وتبقي فحوص المخزون ورصيد المورد الموجودة فعالة، ثم تنظف بيانات التجربة. */
package Purches;

import Plugin_ERP.Util.DisplayedTableRow;
import Plugin_ERP.Util.DocumentDates;

import TestSupport.DisplayedRowAssertions;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.time.LocalDate;
import java.util.Set;

public final class PurchaseDocumentListValuesTest extends PurchaseScenarioTest {
    private PurchaseDocumentKind selected = PurchaseDocumentKind.INVOICE;

    protected PurchaseDocumentKind kind() {
        return selected;
    }

    @DataProvider
    public Object[][] documentKinds() {
        return new Object[][] {
            {PurchaseDocumentKind.INVOICE},
            {PurchaseDocumentKind.ORDER},
            {PurchaseDocumentKind.RETURN}
        };
    }

    @Test(dataProvider = "documentKinds")
    public void savedCreditDocumentMatchesItsVisibleRowStockAndSupplierEffect(
            PurchaseDocumentKind kind) {
        selected = kind;
        var record = create("picker", "Credit", false);
        var saved = data.read(record);
        page.puListScope(supplier.name());
        page.puWaitListIds(Set.of(record.id()));
        var row = DisplayedTableRow.findByCode(driver, saved.get("code").toString());
        DisplayedRowAssertions.text(row, saved.get("code").toString(), "الكود");
        DisplayedRowAssertions.text(row, supplier.name(), "المتعامل");
        Assert.assertEquals(
                DocumentDates.parse(DisplayedRowAssertions.column(row, "تاريخ الحركة")),
                LocalDate.now());
        DisplayedRowAssertions.amount(row, "300", "الصافي", "الصافى");
        DisplayedRowAssertions.amount(row, "0", "المدفوع");
        DisplayedRowAssertions.amount(row, "300", "الباقي", "المتبقي");
        DisplayedRowAssertions.text(row, "آجل", "نوع السداد");
        DisplayedRowAssertions.text(row, "حركة جديدة", "الحالة");
        DisplayedRowAssertions.text(
                row,
                switch (kind) {
                    case INVOICE -> "فاتورة مشتريات";
                    case ORDER -> "امر شراء";
                    case RETURN -> "مرتجع مشتريات";
                },
                "نوع الحركة");
        Allure.parameter(
                "نوع المستند",
                switch (kind) {
                    case INVOICE -> "فاتورة مشتريات";
                    case ORDER -> "أمر شراء";
                    case RETURN -> "مرتجع مشتريات";
                });
        Allure.parameter("المورد المطلوب", supplier.name());
        Allure.parameter("الكمية المطلوبة", "3");
        Allure.parameter("السعر المطلوب", "100");
        Allure.parameter("الصافي المطلوب", "300");
        Allure.addAttachment(
                "صف مستند الشراء الظاهر",
                "application/json",
                new org.json.JSONObject(row).toString(),
                ".json");
    }
}
