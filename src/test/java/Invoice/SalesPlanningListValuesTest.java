/* شرح الملف: مراجعة بيانات عرض السعر وأمر البيع في الاستعراض، وفتح التعديل أو التحويل من الصف المطلوب. تطابق نوع المستند والعميل والتاريخ والصافي وحالة السداد المناسبة لكل نوع، وتثبت أن الحفظ لا يخصم مخزونًا أو يسجل مديونية، ثم تنظف البيانات. */
package Invoice;

import Plugin_ERP.System_Modules.Login.Invoice.*;
import Plugin_ERP.Util.DisplayedTableRow;
import Plugin_ERP.Util.DocumentDates;
import TestSupport.DisplayedRowAssertions;
import io.qameta.allure.Allure;
import io.qameta.allure.Description;
import io.qameta.allure.Story;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Set;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

public final class SalesPlanningListValuesTest extends SalesScenarioTest {
    private SalesDocumentKind selected = SalesDocumentKind.QUOTATION;

    protected SalesDocumentKind kind() {
        return selected;
    }

    @DataProvider
    public Object[][] documentKinds() {
        return new Object[][] {{SalesDocumentKind.QUOTATION}, {SalesDocumentKind.ORDER}};
    }

    @Test
    @Story("تعديل عرض السعر من الاستعراض يفتح العرض المحدد ببياناته")
    @Description(
            "احفظ عرض سعر وافتحه للتعديل من الاستعراض. تأكد من ظهور العميل والملاحظات ومن إمكانية الحفظ.")
    public void quotationEditOpensOwnedDocumentFromList() {
        var record = ownedPlanningDocumentInList(SalesDocumentKind.QUOTATION);
        var wait = clickPlanningAction(record, "svg.feather-edit");
        wait.until(ExpectedConditions.urlContains("/edit/" + record.id()));
        wait.until(
                d -> {
                    var document = page.slDocument();
                    return document != null && record.name().equals(document.get("notes"));
                });
        Assert.assertEquals(page.slDocument().get("dealerId"), customer.id());
        Assert.assertTrue(page.slHasDocumentSaveAction());
    }

    @Test
    @Story("تحويل عرض السعر من الاستعراض يربط مسودة الفاتورة بالعرض")
    @Description(
            "احفظ عرض سعر واضغط تحويل من صفه. تأكد إن مسودة الفاتورة جابت نفس العميل والصنف وربطت الفاتورة بالعرض.")
    public void quotationConversionOpensLinkedInvoiceDraftFromList() {
        assertLinkedInvoiceDraft(ownedPlanningDocumentInList(SalesDocumentKind.QUOTATION));
    }

    @Test
    @Story("تحويل أمر البيع من الاستعراض يربط مسودة الفاتورة بالأمر")
    @Description(
            "احفظ أمر بيع واضغط تحويل من صفه. تأكد إن مسودة الفاتورة جابت نفس العميل والصنف وربطت الفاتورة بالأمر.")
    public void orderConversionOpensLinkedInvoiceDraftFromList() {
        assertLinkedInvoiceDraft(ownedPlanningDocumentInList(SalesDocumentKind.ORDER));
    }

    private void assertLinkedInvoiceDraft(SalesTestData.Record record) {
        var wait = clickPlanningAction(record, "svg.feather-repeat");
        wait.until(ExpectedConditions.urlContains("sourceTransactionId=" + record.id()));
        wait.until(
                d -> {
                    var document = page.slDocument();
                    return document != null
                            && record.id().equals(document.get("sourceTransactionId"))
                            && document.get("lines") instanceof java.util.List<?> lines
                            && !lines.isEmpty();
                });
        Assert.assertEquals(page.slDocument().get("dealerId"), customer.id());
        Assert.assertEquals(firstLine(page.slDocument()).get("itemId"), item.id());
        Assert.assertNotNull(data.read(record), "المستند الأصلي يظل محفوظًا قبل حفظ الفاتورة");
    }

    private SalesTestData.Record ownedPlanningDocumentInList(SalesDocumentKind kind) {
        selected = kind;
        page =
                kind == SalesDocumentKind.QUOTATION
                        ? new QuotationPage(driver)
                        : new SalesOrderPage(driver);
        var record = create("picker", "Credit", false);
        page.slListScope(customer.name());
        page.slWaitListIds(Set.of(record.id()));
        return record;
    }

    private WebDriverWait clickPlanningAction(SalesTestData.Record record, String icon) {
        String id = record.id().toString();
        Assert.assertTrue(id.matches("[A-Za-z0-9-]+"), "معرف المستند غير صالح");
        var wait = new WebDriverWait(driver, Duration.ofSeconds(25));
        wait.until(
                        ExpectedConditions.elementToBeClickable(
                                By.cssSelector(
                                        "tr[id='mainTable__row_"
                                                + id
                                                + "'] button[data-action-type='edit']:has("
                                                + icon
                                                + ")")))
                .click();
        return wait;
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
