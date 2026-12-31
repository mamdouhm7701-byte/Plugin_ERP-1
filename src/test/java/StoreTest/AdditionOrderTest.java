/* شرح الملف: اختبارات إذن الإضافة: تعديل إذن استلام موجود؛ الحذف المعتمد يعكس أثر المستند مرة
 * واحدة؛ إضافة إذن الاستلام عن طريق البحث بالباركود؛ التحقق - خطأ عند حفظ إذن استلام بتاريخ قديم؛
 * اختيار صنف من قائمة الأصناف ثم حفظ كمية 3.
 */
package StoreTest;

import Plugin_ERP.System_Modules.Login.StoreModel.*;
import io.qameta.allure.*;
import org.testng.annotations.Test;

@Epic("Web Cloud")
@Feature("المخازن - ADDITION")
public class AdditionOrderTest extends StoreMovementScreenTest {
    @Override
    protected StoreMovementKind kind() {
        return StoreMovementKind.ADDITION;
    }

    @Override
    protected StoreModulePage movementPage() {
        return new AdditionOrderPage(driver);
    }

    @Test(groups = "stores", description = "ERP-1987")
    @Story("حفظ إذن استلام للسيارة المختارة وإعادة فتحه والتحقق من الرصيد")
    @org.testng.annotations.Parameters("vehicleBlockSystem")
    public void vehicleReceiptRetainsCarAndIncreasesStock(
            @org.testng.annotations.Optional("false") boolean block) throws Exception {
        VehicleOrderChecks.verify(this, block, false);
    }

    @Test(groups = "stores", description = "ERP-1989")
    @Story("تقرير جهات الصرف يعرض السيارة وبند إذن الاستلام")
    @org.testng.annotations.Parameters("vehicleBlockSystem")
    public void receiptReportMatchesSelectedVehicle(
            @org.testng.annotations.Optional("false") boolean block) throws Exception {
        VehicleOrderChecks.verify(this, block, true);
    }

    @Test(groups = "stores")
    @Story("إضافة إذن استلام باختيار الأصناف من القائمة")
    public void AdditionOrderTest() {
        create("picker", true, "Suppliers");
    }

    @Test(groups = "stores")
    @Story("إضافة إذن استلام عن طريق البحث بالاسم")
    @Description(
            "البحث بالاسم عن صنف متاح في مخزن الاختبار غير الافتراضي، وليس صنفًا موجودًا بكاش المخزن الافتراضي.")
    public void AddAdditionOrderTestByName() {
        create("name", true, "Agents");
    }

    @Test(groups = "stores")
    @Story("إضافة إذن الاستلام عن طريق البحث بالباركود")
    public void AddAdditionByBarcode() {
        create("barcode", true, "Agents");
    }

    @Test(groups = "stores")
    @Story("تعديل إذن استلام موجود")
    public void EditAddition() {
        editOwn();
    }

    @Test(groups = "stores")
    @Story("حذف السند فقط مع التحقق من عكس الرصيد")
    public void DeleteAddition() {
        deleteOwn();
    }

    @Test(groups = "stores")
    @Story("التحقق - نوع البند إلزامي في إذن الاستلام")
    public void AssertItemTypeRequired() {
        required("type", "Agents", "نوع البند");
    }

    @Test(groups = "stores")
    @Story("التحقق - المورد إلزامي عند اختيار نوع البند (موردين)")
    public void AssertCustomerRequired() {
        required("party", "Suppliers", "الموردين");
    }

    @Test(groups = "stores")
    @Story("التحقق - المندوب إلزامي عند اختيار نوع البند (مندوبين)")
    public void AssertAgentRequired() {
        required("party", "Agents", "المندوبين");
    }

    @Test(groups = "stores")
    @Story("التحقق - جهة الصرف إلزامية عند اختيار نوع البند (جهات الصرف)")
    public void AssertDistributionEntityRequired() {
        required("party", "ExchangeDestinations", "جهات الصرف");
    }

    @Test(groups = "stores")
    @Story("التحقق - خطأ عند حفظ إذن استلام بدون أصناف")
    public void AssertErrorWhenSavingWithoutProducts() {
        noItems();
    }

    @Test(groups = "stores")
    @Story("التحقق - خطأ عند حفظ إذن استلام بتاريخ قديم")
    public void AddOldDate() {
        oldDate();
    }

    @Test(groups = "stores")
    @Story("حفظ الملاحظات العربية والإنجليزية كما هي")
    public void SM_NotesRoundTrip() {
        notesRoundTrip();
    }

    @Test(groups = "stores")
    @Story("هوية المتعامل المختار دون عميل افتراضي")
    public void SM_PrimaryPartyIdentity() {
        partyIdentity("Suppliers");
    }

    @Test(groups = "stores")
    @Story("سند المندوب لا يرتبط بعميل افتراضي")
    public void SM_AgentIdentity() {
        partyIdentity("Agents");
    }

    @Test(groups = "stores")
    @Story("سند جهة الصرف لا يرتبط بمتعامل افتراضي")
    public void SM_DestinationIdentity() {
        partyIdentity("ExchangeDestinations");
    }
}
