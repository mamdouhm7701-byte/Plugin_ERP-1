/* شرح الملف: مساعدة لاختيار طرف الحركة المالية وطريقة السداد ونوع التحويل. فائدتها توجيه المبلغ إلى
 * الطرف والحساب المناسبين.
 */
package Plugin_ERP.System_Modules.Login.FinancialMovements;

import Plugin_ERP.Util.FormInteractions;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

final class FinancialChoiceControls {
    private final FinancialMovementPage owner;
    private final WebDriver driver;
    private final WebDriverWait ready;
    private final FormInteractions choices;

    FinancialChoiceControls(
            FinancialMovementPage owner,
            WebDriver driver,
            WebDriverWait ready,
            FormInteractions choices) {
        this.owner = owner;
        this.driver = driver;
        this.ready = ready;
        this.choices = choices;
    }

    void choose(String label, String name) {
        chooseInput(input(label, 1), name);
    }

    void expectSelection(String label, int index, String name) {
        expectSelection(input(label, index), name);
    }

    private void expectSelection(By locator, String name) {
        ready.withMessage("الحقل لم يحتفظ بالاختيار المطلوب: " + name)
                .until(d -> retainedSelection(locator, name));
    }

    private static By input(String label, int index) {
        return By.xpath(
                "//*[self::label or self::legend][normalize-space()='"
                        + label
                        + "']/following::input[contains(@class,'vs__search')]["
                        + index
                        + "]");
    }

    void chooseInput(By locator, String name) {
        try {
            choices.choose(
                    locator,
                    name,
                    FormInteractions.OptionMatch.EXACT_THEN_CONTAINS,
                    "Ambiguous owned dropdown option: ");
            expectSelection(locator, name);
        } catch (TimeoutException failure) {
            try {
                Object snapshot =
                        Plugin_ERP.Util.VueComponentAccess.execute(
                                driver,
                                """
                                const queue=[erpVue.root()], result=[];
                                while(queue.length){const vm=queue.shift();if(!vm)continue;
                                  if(Array.isArray(vm.defaultCustomers))result.push({
                                    branchId:vm.currentBranch?.id, customerCount:vm.defaultCustomers.length,
                                    matches:vm.defaultCustomers.filter(c=>[c.arabicName,c.englishName].includes(arguments[0])),
                                    paymentCount:vm.paymentMethods?.length, agentCount:vm.Agents?.length});
                                  queue.push(...(erpVue.children(vm)||[]));}
                                return JSON.stringify(result);
                                """,
                                name);
                io.qameta.allure.Allure.addAttachment(
                        "Financial dropdown lookup evidence", String.valueOf(snapshot));
            } catch (RuntimeException evidenceFailure) {
                failure.addSuppressed(evidenceFailure);
            }
            throw failure;
        }
    }

    private boolean retainedSelection(By locator, String name) {
        var selected =
                driver.findElements(locator).stream()
                        .filter(WebElement::isDisplayed)
                        .flatMap(
                                input ->
                                        input
                                                .findElement(
                                                        By.xpath(
                                                                "ancestor::div[contains(concat('"
                                                                        + " ',normalize-space(@class),'"
                                                                        + " '),' v-select ')][1]"))
                                                .findElements(By.cssSelector(".vs__selected"))
                                                .stream())
                        .filter(WebElement::isDisplayed)
                        .map(WebElement::getText)
                        .filter(text -> text.contains(name))
                        .toList();
        if (selected.size() > 1)
            throw new AssertionError("الحقل يعرض أكثر من اختيار مطابق: " + name);
        return selected.size() == 1;
    }

    void payment(String methodName) {
        choose("طريقة الدفع", "اخري");
        // The dependent payment-method picker follows the payment-way picker.
        chooseInput(input("طريقة الدفع", 2), methodName);
    }

    void transferParty(int side, String type, String name) {
        selectTransferType(side, type);
        By input =
                By.xpath(
                        "(//div[@role='radiogroup'])["
                                + side
                                + "]/following::input[contains(@class,'vs__search')][1]");
        chooseInput(input, name);
    }

    void selectTransferType(int side, String type) {
        String label =
                switch (type) {
                    case "Safe" -> "خزينة";
                    case "Bank" -> "البنك";
                    case "Customer" -> "العميل";
                    case "Supplier" -> "المورد";
                    default -> throw new IllegalArgumentException(type);
                };
        By radio =
                By.xpath(
                        "(//div[@role='radiogroup'])["
                                + side
                                + "]//span[normalize-space()='"
                                + label
                                + "']");
        click(radio);
    }

    void movementType(String value) {
        By locator = By.cssSelector("input[type='radio'][value='" + value + "']");
        WebElement input = driver.findElement(locator);
        if (!input.isSelected())
            click(By.xpath("//input[@type='radio' and @value='" + value + "']/ancestor::label[1]"));
        ready.until(d -> d.findElement(locator).isSelected());
    }

    void clearField(String label, int index) {
        By input =
                By.xpath(
                        "//*[self::label or self::legend][normalize-space()='"
                                + label
                                + "']/following::input[contains(@class,'vs__search')]["
                                + index
                                + "]");
        WebElement e = ready.until(ExpectedConditions.elementToBeClickable(input));
        WebElement picker =
                e.findElement(
                        By.xpath(
                                "ancestor::div[contains(concat(' ',normalize-space(@class),' '),'"
                                        + " v-select ')][1]"));
        List<WebElement> clear = picker.findElements(By.cssSelector("button.vs__clear"));
        if (clear.stream().anyMatch(WebElement::isDisplayed))
            clear.stream().filter(WebElement::isDisplayed).findFirst().orElseThrow().click();
        else {
            e.click();
            e.sendKeys(Keys.BACK_SPACE);
            e.sendKeys(Keys.ESCAPE);
        }
    }

    void clearTransferDestination() {
        WebElement input =
                driver.findElement(
                        By.xpath(
                                "(//div[@role='radiogroup'])[2]/following::input[contains(@class,'vs__search')][1]"));
        input.click();
        input.sendKeys(Keys.BACK_SPACE);
        input.sendKeys(Keys.ESCAPE);
    }

    private void click(By locator) {
        owner.clickControl(locator);
    }
}
