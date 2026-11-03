/* شرح الملف: حالتان مستقلتان لتعديل طبيعة السائق: حفظ التحويل من مضخة إلى خلاطة على نفس السائق، وإلغاء التغيير مع بقاء المضخة. يراجع رقم الهوية والاسم والكود حتى لا تنشأ نسخة أو تتغير بيانات أخرى. */
package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.*;

import TestSupport.*;

import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.*;

public final class ConcreteDriverEditDetailsTest extends BasicDataScenarioTest {
    private void change(boolean save) {
        var record =
                basicData()
                        .fixture(
                                "driver-nature-edit",
                                "Drivers",
                                ConcreteMasterFixtureValues.driver());
        var before = basicData().read(record);
        var page = new ScreenPage(driver);
        page.open("drivers/", "السائقين");
        var form = new ConcreteMasterFormPage(driver, page);
        form.driverRowAction(record.name(), "edit");
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .until(
                        d ->
                                record.name()
                                        .equals(
                                                page.value(
                                                        By.cssSelector(
                                                                "input[name='arabicName']"))));
        Assert.assertTrue(form.driverNatureSelected("PumpDriver"), "الطبيعة الأصلية مضخة");
        form.selectDriverNature("MixerDriver");
        if (save) {
            page.click("حفظ");
            new WebDriverWait(driver, Duration.ofSeconds(25))
                    .until(d -> "MixerDriver".equals(basicData().read(record).get("type")));
            page.dismissSuccess();
        }
        page.open("drivers/", "السائقين");
        var after = basicData().read(record);
        Assert.assertEquals(
                after.get("type"),
                save ? "MixerDriver" : "PumpDriver",
                "الطبيعة بعد الحفظ أو الإلغاء");
        for (String field :
                List.of("id", "code", "arabicName", "englishName", "notes", "identityNumber"))
            Assert.assertEquals(
                    after.get(field), before.get(field), "بقاء بيانات السائق: " + field);
        form.driverRowAction(record.name(), "edit");
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .until(d -> form.driverNatureSelected(save ? "MixerDriver" : "PumpDriver"));
        page.open("drivers/", "السائقين");
    }

    @Test
    public void changingNatureKeepsSameDriverIdentityAndReopenedChoice() {
        change(true);
    }

    @Test
    public void cancellingNatureChangeKeepsOriginalPumpDriver() {
        change(false);
    }
}
