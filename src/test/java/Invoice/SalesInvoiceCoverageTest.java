/* شرح الملف: اختبارات فاتورة المبيعات: إضافة صنف جديد بالباركود عبر البحث في الخادم عند غيابه عن
 * الذاكرة المحلية؛ تطبيق قائمة أسعار أنشأها الاختبار على فاتورة البيع؛ حفظ فاتورة الاختبار وفتح
 * طباعتها.
 */
package Invoice;

import io.qameta.allure.Story;
import org.testng.annotations.Test;

public final class SalesInvoiceCoverageTest extends SalesFormTest {
    @Test
    @Story("تطبيق قائمة أسعار أنشأها الاختبار على فاتورة البيع")
    @Override
    public void ownedPriceListIsApplied() {
        super.ownedPriceListIsApplied();
    }

    @Test
    @Story("إضافة صنف جديد بالباركود عبر البحث في الخادم عند غيابه عن الذاكرة المحلية")
    public void barcodeApiFallbackAddsOwnedItemAbsentFromCache() {
        prepare("Credit");
        page.slWaitOwnedItemLookup(item.name());
        var second = ownItem(2);
        org.testng.Assert.assertFalse(
                page.slOwnedItemCached(second.name()),
                "New owned item unexpectedly already cached");
        page.slAddBarcodeImmediately(
                second.values().get("mainUnitBarcode").toString(), second.name());
        page.slWaitNet(salesNet("100"));
        var saved = save(false);
        org.testng.Assert.assertEquals(
                firstLine(data.read(saved)).get("itemId"), second.id(), "مطابقة الصنف");
        assertStock("0");
        sameNumber(data.balance(second, 1), "999");
    }

    @Test
    @Story("حفظ فاتورة الاختبار وفتح طباعتها")
    public void savesAndPrintsOwnedInvoice() {
        prepare("Credit");
        var second = ownItem(2);
        add(item, "picker");
        add(second, "picker");
        page.slQuantity(item.name(), "2");
        page.slQuantity(second.name(), "3");
        page.slSetLine(second.name(), "السعر", "73.25");
        String expectedNet = salesNet("419.75");
        page.slWaitNet(expectedNet);
        printContentAssertions =
                stored -> {
                    TestSupport.DecimalAmountAssertions.amount(stored.get("net"), expectedNet);
                    Plugin_ERP.Util.PrintedInvoiceAssertions.invoice(
                            driver,
                            stored.get("code").toString(),
                            customer.name(),
                            java.util.List.of(
                                    new Plugin_ERP.Util.PrintedInvoiceAssertions.Line(
                                            item.name(),
                                            new java.math.BigDecimal("2"),
                                            new java.math.BigDecimal("100")),
                                    new Plugin_ERP.Util.PrintedInvoiceAssertions.Line(
                                            second.name(),
                                            new java.math.BigDecimal("3"),
                                            new java.math.BigDecimal("73.25"))),
                            new java.math.BigDecimal(expectedNet));
                };
        save(true);
        assertStock("2");
        sameNumber(data.balance(second, 1), "997");
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("إغلاق نافذة «إضافة أصناف» مع الاحتفاظ بالسطر غير المحفوظ")
    @io.qameta.allure.Description(
            "SL-GAP-01 | تختفي النافذة في المرتين وتعود إمكانية التعامل مع المستند نفسه. يبقى سطر"
                    + " واحد للصنف بكمية وحدتين وبالسعر والإجمالي السابقين دون تكرار أو فقد.")
    public void closingPickerKeepsUnsavedLine() {
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, null).cancelPicker();
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("مطابقة الاسم العربي والإنجليزي في نافذة الأصناف")
    @io.qameta.allure.Description(
            "SL-GAP-17 | يظهر الصنف الأول وحده في البداية، وتخلو النتائج عند التعارض، ثم يعود الصنف"
                    + " الأول وحده عند التطابق. لا يضاف سطر بمجرد البحث.")
    public void combinedPickerNamesRequireSameItem() {
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, ownItem(2)).bilingual();
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("الاحتفاظ بالصنف المحدد عند تبديل عرض الأصناف المختارة")
    @io.qameta.allure.Description(
            "SL-GAP-22 | يقتصر العرض المفلتر على الصنف المحدد بكمية ٢. يعود الصنف الآخر عند إلغاء"
                    + " التصفية، وتظل الكمية والهوية دون تكرار عند إعادة تفعيلها.")
    public void selectedOnlyPreservesPickerQuantity() {
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, ownItem(2)).selected();
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("تبديل البحث بين الاسم والباركود دون إضافة اقتراح غير مختار")
    @io.qameta.allure.Description(
            "SL-GAP-34 | لا ينتج عن التبديل وحده أي سطر. يظهر ب فقط بكمية واحدة، ولا يضاف أ أو"
                    + " يتكرر ب عند إعادة التبديل.")
    public void barcodeIgnoresPendingNameSuggestion() {
        var second = ownItem(2);
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, second).switchSearch();
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("التبديل من الخزينة إلى طريقة دفع أخرى والعودة")
    @io.qameta.allure.Description(
            "SL-GAP-11 | يظهر اختيار طريقة الدفع ويظل اسم البنك معطّلًا قبل اختيار الطريقة. عند"
                    + " العودة يظهر حقل الخزينة وتختفي حقول الطريقة البديلة. لا تتغير الكمية أو"
                    + " الصافي.")
    public void switchingPaymentRestoresSafe() {
        prepare("Cash");
        new SalesDraftChecks(driver, page, item, null).payment();
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("إلغاء إرفاق مستند دون فقد البيانات")
    @io.qameta.allure.Description(
            "SL-GAP-14 | تغلق النافذة دون إضافة مرفق أو فقد الملاحظة أو تغيير الصافي. لا يظهر ملف"
                    + " مختار عند إعادة الفتح.")
    public void cancelAttachmentKeepsDraft() {
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, null).attachment();
    }
}
