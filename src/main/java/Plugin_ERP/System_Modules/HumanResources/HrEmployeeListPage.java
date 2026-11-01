/* شرح الملف: يفتح تصفية الموظفين ويطبق الكود والاسم والإدارة والقسم والوظيفة والجوال والحالة والجنسية والتواريخ من أدوات الشاشة، ويخفي التصفية لمسحها. */
package Plugin_ERP.System_Modules.HumanResources;

import java.time.Duration;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class HrEmployeeListPage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final HrFormFields fields;

    public HrEmployeeListPage(WebDriver driver) {
        this.driver = driver;
        wait = new WebDriverWait(driver, Duration.ofSeconds(20));
        fields = new HrFormFields(driver);
    }

    public void open() {
        new HrWorkspace(driver).open("employees");
        showFilters();
    }

    private void button(String key) {
        String text = new HrTablePage(driver).label(key);
        wait.until(
                        ExpectedConditions.elementToBeClickable(
                                By.xpath(
                                        "//button[normalize-space(.)="
                                                + Plugin_ERP.System_Modules.Login.Coverage
                                                        .ScreenPage.literal(text)
                                                + "]")))
                .click();
    }

    public void showFilters() {
        String text = new HrTablePage(driver).label("showFilter");
        wait.ignoring(StaleElementReferenceException.class)
                .until(
                        d -> {
                            if (d.findElements(By.cssSelector(".filter-section")).stream()
                                    .anyMatch(WebElement::isDisplayed)) return true;
                            if (d.findElements(By.cssSelector(".b-overlay,.loading-bg")).stream()
                                    .anyMatch(WebElement::isDisplayed)) return false;
                            for (var button :
                                    d.findElements(
                                            By.xpath(
                                                    "//button[normalize-space(.)="
                                                            + Plugin_ERP.System_Modules.Login
                                                                    .Coverage.ScreenPage.literal(
                                                                    text)
                                                            + "]")))
                                if (button.isDisplayed() && button.isEnabled()) {
                                    button.click();
                                    break;
                                }
                            return false;
                        });
    }

    public void hideFilters() {
        button("hideFilter");
    }

    public void text(String key, String value) {
        fields.type(key, value);
    }

    public String value(String key) {
        return fields.value(key);
    }

    public void choose(String key, String value) {
        fields.choose(key, value);
    }

    public void status(String key) {
        button(key);
    }

    public void date(String key, String isoDate) {
        java.time.LocalDate.parse(isoDate);
        String id = key + "-datepicker";
        wait.until(ExpectedConditions.elementToBeClickable(By.id(id))).click();
        By day =
                By.cssSelector(
                        ".b-calendar [data-date='"
                                + isoDate
                                + "']:not([aria-disabled='true']):not([aria-hidden='true']) .btn");
        wait.ignoring(StaleElementReferenceException.class)
                .until(
                        d -> {
                            for (var cell : d.findElements(day))
                                if (cell.isDisplayed() && cell.isEnabled()) {
                                    cell.click();
                                    return true;
                                }
                            return false;
                        });
        wait.until(
                d ->
                        isoDate.equals(
                                d.findElement(By.cssSelector("input[name='" + key + "']"))
                                        .getDomProperty("value")));
    }
}
