/* شرح الملف: ثلاث حالات مستقلة لبحث البنوك: إظهار البنك المطلوب وحده ببياناته الصحيحة، وعدم إظهار سجلات لبحث غير موجود، واسترجاع البنكين بعد مسح البحث. */
package Plugin_ERP.Tests.LoginTest.BasicDataTest;

import Plugin_ERP.Enums.Pages;
import Plugin_ERP.System_Modules.Login.BasicData.BankPage;

import TestSupport.BasicDataFixtures;
import TestSupport.BasicDataScenarioTest;

import io.qameta.allure.Allure;

import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.UUID;
import java.util.function.BooleanSupplier;

public final class BankListFilterValuesTest extends BasicDataScenarioTest {
    private BasicDataFixtures.Record target, control;
    private String targetCode, targetAccountCode, controlCode;

    private void await(BooleanSupplier condition, String reason) {
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .withMessage(reason)
                .until(d -> condition.getAsBoolean());
    }

    private BankPage openOwnedBanks() {
        if (target == null) {
            var first = basicData().bank(1);
            var second = basicData().bank(2);
            targetCode = basicData().read(first).get("code").toString();
            targetAccountCode = basicData().account("bank-1").values().get("code").toString();
            controlCode = basicData().read(second).get("code").toString();
            control = second;
            target = first;
        }
        var page = new BankPage(driver);
        page.NavigationHelper(Pages.BANK);
        page.SearchBank("");
        await(
                () ->
                        page.GetExactBankMatchCount(target.name()) == 1
                                && page.GetExactBankMatchCount(control.name()) == 1,
                "لا يمكن بدء فحص البحث قبل ظهور بنكي التجربة في الاستعراض");
        return page;
    }

    private void findOnlyTarget(BankPage page) {
        Allure.step(
                "البحث باسم البنك " + target.name() + " واستبعاد البنك الآخر " + control.name());
        page.SearchBank(target.name());
        await(
                () ->
                        page.GetEditableBankCount() == 1
                                && page.GetExactBankMatchCount(target.name()) == 1
                                && page.GetExactBankMatchCount(control.name()) == 0,
                "بحث البنك لم يعرض البنك المطلوب وحده بعد اكتمال البحث");
    }

    @Test
    public void nameFilterReturnsOnlyOwnedBankWithItsCorrectCodeAndAccount() {
        var page = openOwnedBanks();
        findOnlyTarget(page);
        Allure.step(
                "مطابقة اسم البنك والكود "
                        + targetCode
                        + " ورقم الحساب "
                        + targetAccountCode
                        + " في نتيجة البحث");
        var row = page.displayedDealerRow("اسم البنك", target.name());
        Assert.assertEquals(row.get("اسم البنك"), target.name());
        Assert.assertEquals(row.get("الكود"), targetCode);
        Assert.assertEquals(row.get("رقم الحساب"), targetAccountCode);
    }

    @Test
    public void unmatchedNameFilterShowsNoBankRows() {
        var page = openOwnedBanks();
        String absent = "QA-NO-BANK-" + UUID.randomUUID();
        Allure.step("البحث باسم غير موجود " + absent + "؛ النتيجة المطلوبة صفر سجلات");
        page.SearchBank(absent);
        await(
                () ->
                        page.GetEditableBankCount() == 0
                                && page.GetExactBankMatchCount(target.name()) == 0
                                && page.GetExactBankMatchCount(control.name()) == 0,
                "البحث باسم بنك غير موجود يجب أن يعرض قائمة خالية");
    }

    @Test
    public void clearingNameFilterRestoresBothOwnedBanks() {
        var page = openOwnedBanks();
        findOnlyTarget(page);
        Allure.step("مسح البحث والتأكد من رجوع بنكي التجربة بأسمائهما");
        page.SearchBank("");
        await(
                () ->
                        page.GetExactBankMatchCount(target.name()) == 1
                                && page.GetExactBankMatchCount(control.name()) == 1,
                "لم يرجع بنكا التجربة بعد مسح البحث");
        Assert.assertEquals(
                page.displayedDealerRow("اسم البنك", target.name()).get("الكود"), targetCode);
        Assert.assertEquals(
                page.displayedDealerRow("اسم البنك", control.name()).get("الكود"), controlCode);
    }
}
