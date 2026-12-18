/* شرح الملف: اختبارات مرتجع المبيعات: حفظ مرتجع حر بسعر مدخل يدوياً ونتأكد من الإجمالي وزيادة
 * المخزون وأثر رصيد العميل.
 */
package Invoice;

public final class SalesReturnTest extends SalesFormTest {
    @org.testng.annotations.Test
    @io.qameta.allure.Story(
            "حفظ مرتجع حر بسعر مدخل يدوياً والتحقق من الإجمالي وزيادة المخزون وأثر رصيد العميل")
    public void freeReturnAcceptsEnteredUnitPrice() {
        prepare("Credit");
        var before = data.read(customer);
        add(item, "picker");
        page.slQuantity(item.name(), "3");
        page.slSetLine(item.name(), "السعر", "125");
        page.slWaitNet(salesNet("375"));
        var saved = save(false);
        TestSupport.DecimalAmountAssertions.amount(firstLine(data.read(saved)).get("price"), "125");
        TestSupport.DecimalAmountAssertions.amount(data.read(saved).get("net"), salesNet("375"));
        assertStock("3");
        assertCustomerDelta(before, "-375");
    }

    @Override
    protected SalesDocumentKind kind() {
        return SalesDocumentKind.RETURN;
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("إغلاق نافذة «إضافة أصناف» مع الاحتفاظ بالسطر غير المحفوظ")
    @io.qameta.allure.Description(
            "SL-GAP-04 | تختفي النافذة في المرتين وتعود إمكانية التعامل مع المستند نفسه. يبقى سطر"
                    + " واحد للصنف بكمية وحدتين وبالسعر والإجمالي السابقين دون تكرار أو فقد.")
    public void closingPickerKeepsUnsavedLine() {
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, null).cancelPicker();
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("مطابقة الاسم العربي والإنجليزي في نافذة الأصناف")
    @io.qameta.allure.Description(
            "SL-GAP-20 | يظهر الصنف الأول وحده في البداية، وتخلو النتائج عند التعارض، ثم يعود الصنف"
                    + " الأول وحده عند التطابق. لا يضاف سطر بمجرد البحث.")
    public void combinedPickerNamesRequireSameItem() {
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, ownItem(2)).bilingual();
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("الاحتفاظ بالصنف المحدد عند تبديل عرض الأصناف المختارة")
    @io.qameta.allure.Description(
            "SL-GAP-25 | يقتصر العرض المفلتر على الصنف المحدد بكمية ٢. يعود الصنف الآخر عند إلغاء"
                    + " التصفية، وتظل الكمية والهوية دون تكرار عند إعادة تفعيلها.")
    public void selectedOnlyPreservesPickerQuantity() {
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, ownItem(2)).selected();
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("تبديل البحث بين الاسم والباركود دون إضافة اقتراح غير مختار")
    @io.qameta.allure.Description(
            "SL-GAP-37 | لا ينتج عن التبديل وحده أي سطر. يظهر ب فقط بكمية واحدة، ولا يضاف أ أو"
                    + " يتكرر ب عند إعادة التبديل.")
    public void barcodeIgnoresPendingNameSuggestion() {
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, ownItem(2)).switchSearch();
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("التبديل من الخزينة إلى طريقة دفع أخرى والعودة")
    @io.qameta.allure.Description(
            "SL-GAP-13 | يظهر اختيار طريقة الدفع ويظل اسم البنك معطّلًا قبل اختيار الطريقة. عند"
                    + " العودة يظهر حقل الخزينة وتختفي حقول الطريقة البديلة. لا تتغير الكمية أو"
                    + " الصافي.")
    public void switchingPaymentRestoresSafe() {
        prepare("Cash");
        new SalesDraftChecks(driver, page, item, null).payment();
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("إلغاء إرفاق مستند دون فقد البيانات")
    @io.qameta.allure.Description(
            "SL-GAP-16 | تغلق النافذة دون إضافة مرفق أو فقد الملاحظة أو تغيير الصافي. لا يظهر ملف"
                    + " مختار عند إعادة الفتح.")
    public void cancelAttachmentKeepsDraft() {
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, null).attachment();
    }
}
