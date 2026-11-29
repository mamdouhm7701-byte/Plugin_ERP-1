package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.LoyaltySettingsPage;
import Plugin_ERP.Tests.LoginTest.BaseTest;

import io.qameta.allure.Story;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public final class LoyaltySettingsReadbackTest extends BaseTest {
    @DataProvider
    public Object[][] conversionFields() {
        return new Object[][] {
            {"collectAmount"}, {"collectPoints"}, {"replacePoints"}, {"replaceAmount"}
        };
    }

    @Test(dataProvider = "conversionFields")
    @Story("عرض قيم تجميع نقاط الولاء واستبدالها في الحقول الصحيحة")
    public void conversionFieldMatchesItsSavedValue(String key) {
        var page = new LoyaltySettingsPage(driver);
        page.open();
        var saved = page.saved();
        Assert.assertTrue(
                saved.isEmpty() || saved.containsKey(key), "Saved loyalty response omitted " + key);
        page.awaitValue(key, saved.get(key));
    }

    @Test(dataProvider = "conversionFields")
    @Story("تحديث الصفحة يعيد قيم نقاط الولاء عند تعديلها دون حفظ")
    public void reloadDiscardsUnsavedConversionChange(String key) {
        var page = new LoyaltySettingsPage(driver);
        page.open();
        var before = page.saved();
        if (!before.isEmpty())
            Assert.assertNotNull(before.get("id"), "Saved loyalty identity is unavailable");
        Assert.assertTrue(
                before.isEmpty() || before.containsKey(key),
                "Saved loyalty response omitted " + key);
        page.awaitValue(key, before.get(key));
        String alternate = "987654".equals(String.valueOf(before.get(key))) ? "987653" : "987654";
        page.changeWithoutSaving(key, alternate);
        page.awaitValue(key, alternate);
        page.reloadWithoutSaving();
        var after = page.saved();
        Assert.assertEquals(
                after.isEmpty(), before.isEmpty(), "Loyalty configuration state changed");
        Assert.assertEquals(after.get("id"), before.get("id"));
        for (String field :
                new String[] {"collectAmount", "collectPoints", "replacePoints", "replaceAmount"})
            Assert.assertEquals(
                    after.get(field), before.get(field), "Stored conversion changed: " + field);
        page.awaitValue(key, before.get(key));
    }
}
