/* شرح الملف: اختبارات عرض السعر: تطبيق قائمة أسعار أنشأها الاختبار على عرض السعر.
 */
package Invoice;

public final class QuotationTest extends SalesFormTest {
    @org.testng.annotations.Test
    @io.qameta.allure.Story("تطبيق قائمة أسعار أنشأها الاختبار على عرض السعر")
    @Override
    public void ownedPriceListIsApplied() {
        super.ownedPriceListIsApplied();
    }

    @Override
    protected SalesDocumentKind kind() {
        return SalesDocumentKind.QUOTATION;
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("إغلاق نافذة «إضافة أصناف» مع الاحتفاظ بالسطر غير المحفوظ")
    @io.qameta.allure.Description(
            "SL-GAP-02 | تختفي النافذة في المرتين وتعود إمكانية التعامل مع المستند نفسه. يبقى سطر"
                    + " واحد للصنف بكمية وحدتين وبالسعر والإجمالي السابقين دون تكرار أو فقد.")
    public void closingPickerKeepsUnsavedLine() {
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, null).cancelPicker();
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("مطابقة الاسم العربي والإنجليزي في نافذة الأصناف")
    @io.qameta.allure.Description(
            "SL-GAP-18 | يظهر الصنف الأول وحده في البداية، وتخلو النتائج عند التعارض، ثم يعود الصنف"
                    + " الأول وحده عند التطابق. لا يضاف سطر بمجرد البحث.")
    public void combinedPickerNamesRequireSameItem() {
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, ownItem(2)).bilingual();
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("الاحتفاظ بالصنف المحدد عند تبديل عرض الأصناف المختارة")
    @io.qameta.allure.Description(
            "SL-GAP-23 | يقتصر العرض المفلتر على الصنف المحدد بكمية ٢. يعود الصنف الآخر عند إلغاء"
                    + " التصفية، وتظل الكمية والهوية دون تكرار عند إعادة تفعيلها.")
    public void selectedOnlyPreservesPickerQuantity() {
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, ownItem(2)).selected();
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("تبديل البحث بين الاسم والباركود دون إضافة اقتراح غير مختار")
    @io.qameta.allure.Description(
            "SL-GAP-35 | لا ينتج عن التبديل وحده أي سطر. يظهر ب فقط بكمية واحدة، ولا يضاف أ أو"
                    + " يتكرر ب عند إعادة التبديل.")
    public void barcodeIgnoresPendingNameSuggestion() {
        var second = ownItem(2);
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, second).switchSearch();
    }
}
