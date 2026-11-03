/* شرح الملف: يدخل بيانات السيارة أو السائق الإضافية في شاشات الخرسانة: نوع السيارة ولوحتها وتواريخها، ورقم هوية سائق تجريبي ونوعه. يستخدم أزرار الشاشة نفسها عند فتح التعديل والحذف. */
package Plugin_ERP.System_Modules.Login.Coverage;

import org.openqa.selenium.*;

import java.time.LocalDate;
import java.util.concurrent.ThreadLocalRandom;

public final class ConcreteMasterFormPage {
    private final WebDriver driver;
    private final ScreenPage page;

    public ConcreteMasterFormPage(WebDriver driver, ScreenPage page) {
        this.driver = driver;
        this.page = page;
    }

    public java.util.Map<String, String> fillCar() {
        String plate = Integer.toString(ThreadLocalRandom.current().nextInt(1000000, 9999999));
        LocalDate date = LocalDate.now();
        page.field("carType", "Mixer");
        page.field("plateNumber", plate);
        today("تاريخ انتهاء الاستمارة", date);
        today("تاريخ انتهاء التامين", date);
        return java.util.Map.of(
                "carType",
                "Mixer",
                "plateNumber",
                plate,
                "formExpireDate",
                date.toString(),
                "insuranceExpireDate",
                date.toString());
    }

    public java.util.Map<String, String> fillDriver() {
        String identity =
                Integer.toString(ThreadLocalRandom.current().nextInt(1000000000, 1999999999));
        page.type(
                By.xpath(
                        "//*[self::label or self::legend][normalize-space()='رقم"
                                + " الهوية']/following::input[1]"),
                identity);
        driver.findElement(By.cssSelector("input[type='radio'][value='PumpDriver']"))
                .sendKeys(Keys.SPACE);
        return java.util.Map.of("identityNumber", identity, "type", "PumpDriver");
    }

    public void driverRowAction(String name, String action) {
        page.search(name);
        page.click(
                By.xpath(
                        "//tr[td[normalize-space(.)="
                                + ScreenPage.literal(name)
                                + "]]//*[local-name()='svg' and @data-action-type="
                                + ScreenPage.literal(action)
                                + "]"));
    }

    private void today(String label, LocalDate date) {
        page.click(
                By.xpath(
                        "//*[self::label or self::legend][normalize-space()="
                                + ScreenPage.literal(label)
                                + "]/following::button[1]"));
        page.click(By.cssSelector(".b-calendar [data-date='" + date + "']"));
    }
}
