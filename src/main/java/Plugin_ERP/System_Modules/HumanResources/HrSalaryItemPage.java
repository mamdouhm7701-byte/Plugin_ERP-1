/* شرح الملف: يختار نوع بند الراتب استحقاقًا أو استقطاعًا وطبيعته نسبة أو قيمة أو أيامًا أو ساعات من الواجهة. لا يحتسب أو يصرف راتبًا. */
package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.FormInteractions;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class HrSalaryItemPage {
    private final WebDriver driver;
    private final FormInteractions fields;

    public HrSalaryItemPage(WebDriver driver) {
        this.driver = driver;
        fields =
                new FormInteractions(
                        new WebDriverWait(driver, java.time.Duration.ofSeconds(30)),
                        e ->
                                ((JavascriptExecutor) driver)
                                        .executeScript(
                                                "arguments[0].scrollIntoView({block:'center'})",
                                                e));
    }

    private void choose(String label, String value) {
        fields.choose(
                By.xpath(
                        "//*[self::label or self::legend][normalize-space(.)='"
                                + label
                                + "']/following::input[contains(@class,'vs__search')][1]"),
                value,
                FormInteractions.OptionMatch.EXACT);
    }

    public void configure(String type, String nature) {
        choose("النوع", type);
        choose("طبيعة العنصر", nature);
    }

    public void type(String value) {
        choose("النوع", value);
    }

    public void nature(String value) {
        choose("طبيعة العنصر", value);
    }

    public boolean validationAt(String key) {
        return new HrFormFields(driver).validationAt(key);
    }
}
