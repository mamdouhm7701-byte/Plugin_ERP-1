/* شرح الملف: الحالات العامة SM_ لشاشات حركات المخازن؛ يرثها كلاس كل شاشة فقط حتى لا تتكرر في التقارير والرحلات. */
package StoreTest;

import io.qameta.allure.Story;
import org.testng.annotations.Test;

public abstract class StoreMovementScreenTest extends StoreScenarioTest {
    @Test(groups = "stores")
    @Story("إلغاء إنشاء سند دون تغيير الرصيد")
    public void SM_CancelCreation() {
        new StoreEditingChecks(this).SM_CancelCreation();
    }

    @Test(groups = "stores")
    @Story("إلغاء تعديل السند يحافظ على بياناته ورصيده")
    public void SM_CancelEdit() {
        new StoreEditingChecks(this).SM_CancelEdit();
    }

    @Test(groups = "stores")
    @Story("إلغاء حذف السند")
    public void SM_CancelDelete() {
        new StoreEditingChecks(this).SM_CancelDelete();
    }

    @Test(groups = "stores")
    @Story("المخزن مطلوب")
    public void SM_RequiredStore() {
        new StoreInputValidation(this).SM_RequiredStore();
    }

    @Test(groups = "stores")
    @Story("رفض الكمية الصفرية")
    public void SM_ZeroQuantity() {
        new StoreInputValidation(this).SM_ZeroQuantity();
    }

    @Test(groups = "stores")
    @Story("رفض الكمية السالبة")
    public void SM_NegativeQuantity() {
        new StoreInputValidation(this).SM_NegativeQuantity();
    }

    @Test(groups = "stores")
    @Story("قبول كمية كسرية والتحقق من أثرها على الرصيد")
    public void SM_DecimalQuantity() {
        new StoreInputValidation(this).SM_DecimalQuantity();
    }

    @Test(groups = "stores")
    @Story("كمية كبيرة صحيحة والوصول لحد الرصيد في حركات الخصم")
    public void SM_StockBalanceBoundary() {
        new StoreInputValidation(this).SM_StockBalanceBoundary();
    }

    @Test(groups = "stores")
    @Story("حساب إجمالي التكلفة وسعر البيع حسب أعمدة الشاشة")
    public void SM_LineCalculations() {
        new StoreInputValidation(this).SM_LineCalculations();
    }

    @Test(groups = "stores")
    @Story("حذف سطر صنف مملوك للاختبار قبل الحفظ")
    public void SM_RemoveItem() {
        new StoreInputValidation(this).SM_RemoveItem();
    }

    @Test(groups = "stores")
    @Story("إضافة نفس الصنف لا تنشئ سطرين متطابقين")
    public void SM_DuplicateItem() {
        new StoreInputValidation(this).SM_DuplicateItem();
    }

    @Test(groups = "stores")
    @Story("مطابقة كود سند المخزن وبيانات صفه في الاستعراض")
    public void SM_ListStructure() {
        new StoreListChecks(this).SM_ListStructure();
    }

    @Test(groups = "stores")
    @Story("تصدير PDF فعلي لقائمة السندات")
    public void SM_ExportPdf() {
        new StoreListChecks(this).SM_ExportPdf();
    }

    @Test(groups = "stores")
    @Story("تصدير Excel فعلي لقائمة السندات")
    public void SM_ExportExcel() {
        new StoreListChecks(this).SM_ExportExcel();
    }

    @Test(groups = "stores")
    @Story("البحث وإعادة التصفية في الأذونات، أو إعادة فتح قائمة التوالف التي لا تدعم البحث")
    public void SM_SearchAndReset() {
        new StoreListChecks(this).SM_SearchAndReset();
    }
}
