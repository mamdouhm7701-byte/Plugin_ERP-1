/* شرح الملف: يتعامل مع تفاصيل الموظف الشخصية الاختيارية وتواريخ الوثائق وموقف العمل وخيارات الإدارة والعام، مع حفظ نفس الموظف من صفحته. */
package Plugin_ERP.System_Modules.HumanResources;

import java.time.Duration;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class HrEmployeePersonalPage {
    private final WebDriver driver;

    public HrEmployeePersonalPage(WebDriver driver) {
        this.driver = driver;
    }

    public void open(Object employeeId) {
        new HrEmployeePage(driver).edit(employeeId);
    }

    public void text(String key, String value) {
        new HrFormFields(driver).type(key, value);
    }

    public String value(String key) {
        return new HrFormFields(driver).value(key);
    }

    public void choose(String key, String value) {
        new HrFormFields(driver).choose(key, value);
    }

    public String genderLabel(String code) {
        if (!java.util.Set.of("male", "female").contains(code))
            throw new IllegalArgumentException("جنس الموظف غير معروف");
        return new WebDriverWait(driver, Duration.ofSeconds(15))
                .until(
                        d -> {
                            Object label =
                                    Plugin_ERP.Util.VueComponentAccess.execute(
                                            d,
                                            "const view=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;const option=view?.genders?.find(g=>g.id===arguments[0]);return option?(view.isRight?option.arabicName:option.englishName):null;",
                                            code);
                            return label instanceof String text && !text.isBlank()
                                    ? text.strip()
                                    : null;
                        });
    }

    public void clearChoice(String key) {
        new HrFormFields(driver).clearChoice(key);
    }

    public String selectedChoice(String key) {
        return new WebDriverWait(driver, Duration.ofSeconds(15))
                .until(
                        d -> {
                            var locator =
                                    new HrFormFields(d)
                                            .field(key, "input[contains(@class,'vs__search')]");
                            for (var input : d.findElements(locator)) {
                                if (!input.isDisplayed()) continue;
                                var select =
                                        input.findElement(
                                                By.xpath(
                                                        "ancestor::*[contains(concat(' ',normalize-space(@class),' '),' v-select ')][1]"));
                                for (var selected :
                                        select.findElements(By.cssSelector(".vs__selected")))
                                    if (selected.isDisplayed() && !selected.getText().isBlank())
                                        return selected.getText().strip();
                            }
                            return null;
                        });
    }

    public void save() {
        new HrEmployeePage(driver).save();
    }

    public void date(String key, String value) {
        if (new Plugin_ERP.Util.AppDatePicker(driver).selectField(key, value)) return;
        if (key.equals("hireDate")) new HrFormFields(driver).type(key, value);
        else
            new HrCalendar(driver)
                    .select(
                            key.equals("passportExpirationDate")
                                    ? "example-datepicker2"
                                    : "example-datepicker3",
                            value);
    }

    public void flag(String key, boolean checked) {
        String title = new HrTablePage(driver).label(key.equals("isShared") ? "general" : key);
        var wait = new WebDriverWait(driver, Duration.ofSeconds(15));
        wait.ignoring(StaleElementReferenceException.class)
                .until(
                        d -> {
                            var candidates =
                                    d.findElements(
                                            By.xpath(
                                                    "//label[normalize-space(.)="
                                                            + Plugin_ERP.System_Modules.Login
                                                                    .Coverage.ScreenPage.literal(
                                                                    title)
                                                            + "]/following-sibling::*[1]//input[@type='checkbox']"));
                            for (var input : candidates) {
                                if (input.isSelected() == checked) return true;
                                Plugin_ERP.Util.NativeCheckbox.set(driver, input, checked);
                                return input.isSelected() == checked;
                            }
                            return false;
                        });
    }

    public void suspended(boolean suspended) {
        String text = new HrTablePage(driver).label(suspended ? "suspendedFromWork" : "startWork");
        new WebDriverWait(driver, Duration.ofSeconds(15))
                .until(
                        ExpectedConditions.elementToBeClickable(
                                By.xpath(
                                        "//label[normalize-space(.)="
                                                + Plugin_ERP.System_Modules.Login.Coverage
                                                        .ScreenPage.literal(text)
                                                + "]")))
                .click();
    }
}
