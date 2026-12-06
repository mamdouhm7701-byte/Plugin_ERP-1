/* شرح الملف: شاشة إذن إضافة مخزني: بنسجل الأصناف والكميات الواردة إلى المخزن. فائدتها توثيق زيادة
 * المخزون ومراجعة تفاصيل الإضافة.
 */
package Plugin_ERP.System_Modules.Login.StoreModel;

import org.openqa.selenium.WebDriver;

public class AdditionOrderPage extends StoreModulePage {

    public AdditionOrderPage(WebDriver driver) {
        super(driver);
    }

    /** Native opening control observed in the current receiving form and its published template. */
    public void opening(boolean selected) {
        var field =
                org.openqa.selenium.By.xpath(
                        "//form//*[self::fieldset or self::div]"
                                + "[./legend[normalize-space()='إذن إفتتاحي'] or ./label[normalize-space()='إذن إفتتاحي']]"
                                + "//input[@type='checkbox']");
        var inputs = driver.findElements(field);
        if (inputs.size() != 1 || !inputs.getFirst().isEnabled())
            throw new IllegalStateException("Native opening checkbox is unavailable or locked");
        var input = inputs.getFirst();
        if (input.isSelected() != selected)
            new org.openqa.selenium.interactions.Actions(driver)
                    .moveToElement(input)
                    .click()
                    .perform();
        ready.until(d -> input.isSelected() == selected);
    }

    public void costPrice(String item, String value) {
        smType(lineInput(item, "سعر التكلفة"), value);
    }

    public void unit(String item, String name) {
        new Plugin_ERP.Util.FormInteractions(
                        ready,
                        e ->
                                new org.openqa.selenium.interactions.Actions(driver)
                                        .scrollToElement(e)
                                        .perform())
                .choose(
                        lineInput(item, "الوحدة"),
                        name,
                        Plugin_ERP.Util.FormInteractions.OptionMatch.EXACT);
    }

    public boolean lineEditable(String item, String heading) {
        var inputs =
                driver.findElements(lineInput(item, heading)).stream()
                        .filter(org.openqa.selenium.WebElement::isDisplayed)
                        .toList();
        if (inputs.size() != 1)
            throw new IllegalStateException(
                    "Native incoming line control missing or ambiguous: " + heading);
        return inputs.getFirst().isEnabled()
                && inputs.getFirst().getDomAttribute("readonly") == null;
    }

    private org.openqa.selenium.By lineInput(String item, String heading) {
        return org.openqa.selenium.By.xpath(
                "//form//tbody/tr[.//td[contains(normalize-space(),'"
                        + item
                        + "')]]/td[@aria-colindex=ancestor::table/thead/tr/th"
                        + "[normalize-space(.)='"
                        + heading
                        + "']/@aria-colindex]//input[not(@type='hidden')]");
    }
}
