/* شرح الملف: اختبارات أمر بيع نقدي يسجل دفعة مقدمة دون خصم المخزون: أمر بيع نقدي يسجل دفعة مقدمة
 * دون خصم المخزون؛ تطبيق قائمة أسعار أنشأها الاختبار على أمر البيع؛ أمر بيع آجل لا يسجل مديونية قبل
 * الفاتورة.
 */
package Invoice;

import io.qameta.allure.Story;
import org.testng.annotations.Test;

public final class SalesOrderTest extends SalesFormTest {
    @Test
    @Story("تطبيق قائمة أسعار أنشأها الاختبار على أمر البيع")
    @Override
    public void ownedPriceListIsApplied() {
        super.ownedPriceListIsApplied();
    }

    @Override
    protected SalesDocumentKind kind() {
        return SalesDocumentKind.ORDER;
    }

    @Test
    @Story("أمر البيع الآجل لا يغير المخزون ولا رصيد العميل")
    public void creditOrderDoesNotChangeCustomerBalance() {
        prepare("Credit");
        var before = data.read(customer);
        fill("picker");
        save(false);
        assertStock("0");
        assertCustomerDelta(before, "0");
    }

    @Test
    @Story("أمر البيع النقدي يسجل دفعة مقدمة للعميل دون تغيير المخزون")
    public void cashOrderRecordsCustomerAdvanceWithoutStockMovement() {
        prepare("Cash");
        var before = data.read(customer);
        fill("picker");
        save(false);
        assertStock("0");
        assertCustomerDelta(before, "-300");
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("إغلاق نافذة «إضافة أصناف» مع الاحتفاظ بالسطر غير المحفوظ")
    @io.qameta.allure.Description(
            "SL-GAP-03 | تختفي النافذة في المرتين وتعود إمكانية التعامل مع المستند نفسه. يبقى سطر"
                    + " واحد للصنف بكمية وحدتين وبالسعر والإجمالي السابقين دون تكرار أو فقد.")
    public void closingPickerKeepsUnsavedLine() {
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, null).cancelPicker();
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("مطابقة الاسم العربي والإنجليزي في نافذة الأصناف")
    @io.qameta.allure.Description(
            "SL-GAP-19 | يظهر الصنف الأول وحده في البداية، وتخلو النتائج عند التعارض، ثم يعود الصنف"
                    + " الأول وحده عند التطابق. لا يضاف سطر بمجرد البحث.")
    public void combinedPickerNamesRequireSameItem() {
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, ownItem(2)).bilingual();
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("الاحتفاظ بالصنف المحدد عند تبديل عرض الأصناف المختارة")
    @io.qameta.allure.Description(
            "SL-GAP-24 | يقتصر العرض المفلتر على الصنف المحدد بكمية ٢. يعود الصنف الآخر عند إلغاء"
                    + " التصفية، وتظل الكمية والهوية دون تكرار عند إعادة تفعيلها.")
    public void selectedOnlyPreservesPickerQuantity() {
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, ownItem(2)).selected();
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("تبديل البحث بين الاسم والباركود دون إضافة اقتراح غير مختار")
    @io.qameta.allure.Description(
            "SL-GAP-36 | لا ينتج عن التبديل وحده أي سطر. يظهر ب فقط بكمية واحدة، ولا يضاف أ أو"
                    + " يتكرر ب عند إعادة التبديل.")
    public void barcodeIgnoresPendingNameSuggestion() {
        prepare("Credit");
        new SalesDraftChecks(driver, page, item, ownItem(2)).switchSearch();
    }
}
