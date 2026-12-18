/* شرح الملف: أربع حالات مستقلة لاستعراض نوع الخصم: مفعل أو غير مفعل، ومع تطبيقه أو عدم تطبيقه على الفواتير المعلقة. يراجع الاسم والكود والحالتين تحت أعمدتهما الفعلية. */
package Plugin_ERP.Tests.LoginTest.BasicDataTest;

import Plugin_ERP.Enums.Pages;
import Plugin_ERP.System_Modules.Login.BasicData.TypesofdiscountsPage;
import TestSupport.BasicDataScenarioTest;
import TestSupport.DecimalAmountAssertions;
import TestSupport.DiscountTypeFixtureValues;
import io.qameta.allure.Allure;
import org.testng.Assert;
import org.testng.annotations.*;

public final class DiscountTypeListValuesTest extends BasicDataScenarioTest {
    @DataProvider
    public Object[][] discountStates() {
        return new Object[][] {{false, false}, {true, false}, {false, true}, {true, true}};
    }

    @Test(dataProvider = "discountStates")
    public void listShowsOwnedDiscountActivationAndPendingInvoiceEffect(
            boolean active, boolean pending) {
        String state = active ? "مفعل" : "غير مفعل";
        String effect = pending ? "يطبق" : "لا يطبق";
        Allure.parameter("حالة نوع الخصم", state);
        Allure.parameter("التأثير في الفواتير المعلقة", effect);
        try (var data = basicData()) {
            var record = DiscountTypeFixtureValues.createForList(data, active, pending);
            verifyRow(record, active, pending, state, effect);
        }
    }

    private void verifyRow(
            TestSupport.BasicDataFixtures.Record record,
            boolean active,
            boolean pending,
            String state,
            String effect) {
        var stored = basicData().read(record);
        Assert.assertEquals(stored.get("arabicName"), record.name(), "اسم نوع الخصم محفوظ");
        Assert.assertEquals(stored.get("isActive"), active, "حالة التفعيل محفوظة");
        Assert.assertEquals(
                stored.get("hangingTimeApplied"),
                pending,
                "اختيار التأثير في الفواتير المعلقة محفوظ");
        DecimalAmountAssertions.amount(stored.get("percentage").toString(), "10");
        var page = new TypesofdiscountsPage(driver);
        page.NavigationHelper(Pages.DISCONTTAYPES);
        Allure.step(
                "مطابقة نوع الخصم "
                        + record.name()
                        + " والكود "
                        + stored.get("code")
                        + "؛ الحالة "
                        + state
                        + "؛ تأثير الفواتير المعلقة "
                        + effect);
        var row = page.displayedDealerRow("نوع الخصم", record.name());
        Assert.assertEquals(row.get("نوع الخصم"), record.name(), "اسم نوع الخصم في الاستعراض");
        Assert.assertNotNull(stored.get("code"), "كود نوع الخصم المحفوظ");
        Assert.assertEquals(
                row.get("الكود"), stored.get("code").toString(), "كود نوع الخصم في الاستعراض");
        Assert.assertEquals(row.get("الحالة"), state, "حالة التفعيل في الاستعراض");
        Assert.assertEquals(
                row.get("التأثير في الفواتير المعلقة"),
                effect,
                "تأثير الفواتير المعلقة في الاستعراض");
    }
}
