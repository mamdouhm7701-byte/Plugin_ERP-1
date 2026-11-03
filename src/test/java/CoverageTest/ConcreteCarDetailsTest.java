/* شرح الملف: ثلاث حالات مستقلة لتفاصيل سيارة الخرسانة: إعادة فتح الاسم والنوع والرقم، وتغيير الرقم على نفس السيارة، وإلغاء تغيير الرقم مع بقاء القيمة القديمة. تجهز كل حالة سيارة خاصة غير مرتبطة بحركة وتنظفها بعد المراجعة. */
package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;

import TestSupport.BasicDataFixtures;
import TestSupport.BasicDataScenarioTest;
import TestSupport.ConcreteMasterFixtureValues;

import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.*;

public final class ConcreteCarDetailsTest extends BasicDataScenarioTest {
    private record Opened(
            ScreenPage page, BasicDataFixtures.Record record, Map<String, Object> before) {}

    private Opened openCar() {
        var record = basicData().fixture("car-details", "Cars", ConcreteMasterFixtureValues.car());
        var before = basicData().read(record);
        var page = new ScreenPage(driver);
        page.open("cars/", "السيارات");
        page.search(record.name());
        page.rowAction(record.name(), "edit");
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .until(
                        d ->
                                record.name()
                                        .equals(
                                                page.value(
                                                        By.cssSelector(
                                                                "input[name='arabicName']"))));
        return new Opened(page, record, before);
    }

    private void unchanged(
            Map<String, Object> before, Map<String, Object> after, String... fields) {
        for (String field : fields)
            Assert.assertEquals(
                    after.get(field), before.get(field), "بيانات السيارة الأصلية: " + field);
    }

    @Test
    public void reopeningShowsExactCarNamesTypeAndPlate() {
        var car = openCar();
        for (String field : List.of("arabicName", "englishName", "carType", "plateNumber"))
            Assert.assertEquals(
                    car.page().value(By.cssSelector("input[name='" + field + "']")),
                    car.before().get(field).toString(),
                    "الحقل بعد إعادة فتح السيارة: " + field);
        car.page().open("cars/", "السيارات");
    }

    @Test
    public void changingPlateUpdatesSameCarAndKeepsOtherDetails() {
        var car = openCar();
        String plate =
                Long.toString(Long.parseLong(car.before().get("plateNumber").toString()) + 1);
        car.page().field("plateNumber", plate);
        car.page().click("حفظ");
        new WebDriverWait(driver, Duration.ofSeconds(25))
                .until(
                        d ->
                                plate.equals(
                                        Objects.toString(
                                                basicData().read(car.record()).get("plateNumber"),
                                                "")));
        var after = basicData().read(car.record());
        unchanged(
                car.before(),
                after,
                "id",
                "code",
                "arabicName",
                "englishName",
                "notes",
                "carType",
                "formExpireDate",
                "insuranceExpireDate");
        car.page().dismissSuccess();
        car.page().open("cars/", "السيارات");
        car.page().rowAction(car.record().name(), "edit");
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .until(
                        d ->
                                plate.equals(
                                        car.page()
                                                .value(
                                                        By.cssSelector(
                                                                "input[name='plateNumber']"))));
        car.page().open("cars/", "السيارات");
    }

    @Test
    public void abandoningPlateEditKeepsSavedPlateAndAllCarDetails() {
        var car = openCar();
        String plate =
                Long.toString(Long.parseLong(car.before().get("plateNumber").toString()) + 1);
        car.page().field("plateNumber", plate);
        car.page().open("cars/", "السيارات");
        unchanged(
                car.before(),
                basicData().read(car.record()),
                "id",
                "code",
                "arabicName",
                "englishName",
                "notes",
                "carType",
                "plateNumber",
                "formExpireDate",
                "insuranceExpireDate");
    }
}
