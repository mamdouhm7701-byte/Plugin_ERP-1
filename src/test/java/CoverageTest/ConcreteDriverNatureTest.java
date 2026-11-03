/* شرح الملف: خمس حالات مستقلة لحفظ طبيعة السائق: مضخة وخلاطة ومساعد وعام ومشغل. تختار الطبيعة من الشاشة، وتطابق حفظ رقم الهوية والطبيعة ثم تعيد فتح السائق وتتأكد من نفس الاختيار. كل حالة بسائق تجريبي يُنظف بعدها. */
package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.ConcreteMasterFormPage;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;

import TestSupport.BasicDataScenarioTest;

import org.testng.Assert;
import org.testng.annotations.*;

public final class ConcreteDriverNatureTest extends BasicDataScenarioTest {
    @DataProvider
    public Object[][] driverNatures() {
        return new Object[][] {
            {"PumpDriver", "سائق مضخة"},
            {"MixerDriver", "سائق خلاطة"},
            {"Assistant", "مساعد"},
            {"PublicDriver", "سائق عام"},
            {"Operator", "مشغل"}
        };
    }

    @Test(dataProvider = "driverNatures")
    public void savingDriverNaturePreservesIdentityAndReopenedSelection(String type, String label) {
        io.qameta.allure.Allure.parameter("طبيعة السائق", label);
        String name = ownedName("Drivers", "nature");
        var page = new ScreenPage(driver);
        page.open("drivers/", "السائقين");
        page.click("جديد");
        page.field("arabicName", name);
        page.field("englishName", name + " EN");
        page.notes(name);
        var form = new ConcreteMasterFormPage(driver, page);
        var entered = form.fillDriver();
        form.selectDriverNature(type);
        page.click("حفظ");
        var saved = basicData().awaitSaved("Drivers", name);
        var stored = basicData().read(saved);
        Assert.assertEquals(stored.get("arabicName"), name, "اسم نفس السائق");
        Assert.assertEquals(stored.get("type"), type, "طبيعة السائق المحفوظة");
        Assert.assertEquals(
                stored.get("identityNumber").toString(),
                entered.get("identityNumber"),
                "رقم هوية السائق المحفوظ");
        page.dismissSuccess();
        page.open("drivers/", "السائقين");
        form.driverRowAction(name, "edit");
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(20))
                .withMessage("طبيعة السائق لا تطابق الاختيار بعد إعادة الفتح")
                .until(d -> form.driverNatureSelected(type));
        Assert.assertEquals(
                page.value(org.openqa.selenium.By.cssSelector("input[name='arabicName']")),
                name,
                "إعادة فتح السائق المقصود");
        page.open("drivers/", "السائقين");
    }

    @Test
    public void identityNumberInputRejectsAlphabeticCharacters() {
        var page = new ScreenPage(driver);
        page.open("drivers/", "السائقين");
        page.click("جديد");
        var form = new ConcreteMasterFormPage(driver, page);
        form.setDriverIdentity("INVALID-ID");
        Assert.assertEquals(form.driverIdentityValue(), "", "حقل رقم الهوية لا يقبل حروفًا");
        page.open("drivers/", "السائقين");
    }

    @Test
    public void cancellingClearedIdentityKeepsOriginalSavedDriverIdentity() {
        var record =
                basicData()
                        .fixture(
                                "cancel-cleared-identity",
                                "Drivers",
                                TestSupport.ConcreteMasterFixtureValues.driver());
        var before = basicData().read(record);
        var page = new ScreenPage(driver);
        page.open("drivers/", "السائقين");
        var form = new ConcreteMasterFormPage(driver, page);
        form.driverRowAction(record.name(), "edit");
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(20))
                .until(
                        d ->
                                before.get("identityNumber")
                                        .toString()
                                        .equals(form.driverIdentityValue()));
        form.setDriverIdentity("");
        Assert.assertEquals(form.driverIdentityValue(), "", "مسح الهوية في نموذج التعديل");
        page.open("drivers/", "السائقين");
        var after = basicData().read(record);
        for (String field : java.util.List.of("id", "code", "arabicName", "identityNumber", "type"))
            Assert.assertEquals(
                    after.get(field),
                    before.get(field),
                    "إلغاء مسح الهوية يحتفظ بالبيانات الأصلية: " + field);
    }
}
