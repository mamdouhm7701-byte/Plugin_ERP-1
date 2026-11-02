/* شرح الملف: ست مراجعات مستقلة لاستعراض إشعار خصم العميل والمورد، والتحويل من خزنة إلى بنك وبين بنكين. يطابق الكود والتاريخ والقيمة واسم المتعامل أو كل طرف في عموده الصحيح، ويبقي مطابقة المندوب والملاحظات وروابط الحفظ فعالة رغم عدم ظهور أعمدتها، ثم ينظف البيانات. */
package FinancialMovementsTest;

import Plugin_ERP.System_Modules.Login.FinancialMovements.*;
import Plugin_ERP.Util.DocumentDates;

import TestSupport.DisplayedRowAssertions;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.time.LocalDate;

public final class OtherFinancialListValuesTest extends FinancialScenarioTest {
    private FinancialMovementKind selected = FinancialMovementKind.CUSTOMER_DISCOUNT;

    protected FinancialMovementKind kind() {
        return selected;
    }

    protected FinancialMovementPage movementPage() {
        return new FinancialMovementPage(driver);
    }

    @DataProvider
    public Object[][] dealerKinds() {
        return new Object[][] {{false}, {true}};
    }

    @Test(dataProvider = "dealerKinds")
    public void discountListShowsItsOwnDealerDateAndValue(boolean supplier) {
        selected =
                supplier
                        ? FinancialMovementKind.SUPPLIER_DISCOUNT
                        : FinancialMovementKind.CUSTOMER_DISCOUNT;
        prepare(false);
        fill("100", false, false);
        assertTaxIdentity();
        var record = persist(false, "100");
        var row = page.displayedMovement(marker);
        verifyIdentity(row, record);
        DisplayedRowAssertions.text(row, party.name(), selected.partyLabel);
        Allure.parameter("المتعامل المطلوب", party.name());
        Allure.addAttachment(
                "صف إشعار الخصم الظاهر",
                "application/json",
                new org.json.JSONObject(row).toString(),
                ".json");
    }

    @Test
    public void safeToBankTransferDisplaysBothPartiesInTheirOwnColumns() {
        reviewTransfer("Safe");
    }

    @Test
    public void bankToBankTransferKeepsDifferentBanksInTheirOwnColumns() {
        reviewTransfer("Bank");
    }

    @Test
    public void customerToSupplierTransferDisplaysBothDealersInTheirOwnColumns() {
        reviewTransfer("Customer", "Supplier");
    }

    @Test
    public void supplierToCustomerTransferDisplaysBothDealersInTheirOwnColumns() {
        reviewTransfer("Supplier", "Customer");
    }

    private void reviewTransfer(String from) {
        reviewTransfer(from, "Bank");
    }

    private void reviewTransfer(String from, String to) {
        selected = FinancialMovementKind.TRANSFER;
        fromType = from;
        toType = to;
        prepare(false);
        fill("100", false, false);
        var record = persist(false, "100");
        var source = data.party(fromType, 1);
        var destination = data.party(toType, 2);
        Assert.assertNotEquals(source.id(), destination.id(), "طرفان مستقلان للتحويل");
        var row = page.displayedTransfer(marker);
        verifyIdentity(row, record);
        FinancialListAssertions.transferParties(
                row, fromType, source.name(), toType, destination.name());
        Allure.parameter("المصدر المطلوب", source.name());
        Allure.parameter("الوجهة المطلوبة", destination.name());
        Allure.addAttachment(
                "أعمدة طرفي التحويل الظاهرة",
                "application/json",
                new org.json.JSONObject(row).toString(),
                ".json");
    }

    private void verifyIdentity(
            java.util.Map<String, String> row, FinancialTestData.Record record) {
        var saved = data.read(record);
        DisplayedRowAssertions.text(row, saved.get("code").toString(), "الكود");
        Assert.assertEquals(
                DocumentDates.parse(DisplayedRowAssertions.column(row, "التاريخ")),
                LocalDate.now());
        DisplayedRowAssertions.amount(row, "100", "القيمة");
        Assert.assertEquals(saved.get("notes"), expectedNotes, "الملاحظات محفوظة رغم غياب عمودها");
    }
}
