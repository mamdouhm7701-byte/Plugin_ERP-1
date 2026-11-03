/* شرح الملف: يوزع مبلغ السند على أكواد فواتير محددة من نافذة التخصيص، ويراجع كل قيمة قبل الحفظ مرة واحدة. لا يختار أول صف عند تكرار الكود ولا يخصص مبلغًا لفاتورة غير محددة في الحالة. */
package Plugin_ERP.System_Modules.Login.FinancialMovements;

import java.math.BigDecimal;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

final class FinancialAllocationControls {
    private final FinancialMovementPage owner;
    private final WebDriver driver;
    private final WebDriverWait ready;

    FinancialAllocationControls(
            FinancialMovementPage owner, WebDriver driver, WebDriverWait ready) {
        this.owner = owner;
        this.driver = driver;
        this.ready = ready;
    }

    void allocate(Map<String, String> invoices) {
        var amounts = new LinkedHashMap<>(invoices);
        if (amounts.isEmpty())
            throw new IllegalArgumentException("اختر فاتورة واحدة على الأقل للتخصيص");
        amounts.forEach(
                (code, amount) -> {
                    if (code == null
                            || code.isBlank()
                            || amount == null
                            || new BigDecimal(amount).signum() <= 0)
                        throw new IllegalArgumentException("كود فاتورة ومبلغ موجب مطلوبان للتخصيص");
                });
        owner.clickControl(By.xpath("//button[translate(normalize-space(.),' ','')='حفظوتخصيص']"));
        amounts.forEach(
                (code, amount) -> {
                    ready.withMessage("لم يظهر صف واحد لفاتورة التخصيص: " + code)
                            .until(
                                    d -> {
                                        var matches =
                                                driver
                                                        .findElements(
                                                                By.cssSelector(
                                                                        ".modal.show tbody tr"))
                                                        .stream()
                                                        .filter(WebElement::isDisplayed)
                                                        .filter(
                                                                row ->
                                                                        row
                                                                                .findElements(
                                                                                        By
                                                                                                .cssSelector(
                                                                                                        "td"))
                                                                                .stream()
                                                                                .anyMatch(
                                                                                        c ->
                                                                                                c.getText()
                                                                                                        .trim()
                                                                                                        .equals(
                                                                                                                code)))
                                                        .toList();
                                        if (matches.size() > 1)
                                            throw new IllegalStateException(
                                                    "كود فاتورة التخصيص ملتبس: " + code);
                                        if (matches.isEmpty()) return false;
                                        var value =
                                                matches.getFirst()
                                                        .findElement(
                                                                By.cssSelector(
                                                                        "input[type='number']"));
                                        value.click();
                                        value.sendKeys(
                                                Keys.chord(Keys.CONTROL, "a"),
                                                amount,
                                                Keys.END,
                                                Keys.TAB);
                                        try {
                                            return new BigDecimal(value.getDomProperty("value"))
                                                            .compareTo(new BigDecimal(amount))
                                                    == 0;
                                        } catch (NumberFormatException invalid) {
                                            Plugin_ERP.Bots.LogUtils.debug(
                                                    "Allocation input not numeric yet: "
                                                            + invalid.getClass().getSimpleName());
                                            return false;
                                        }
                                    });
                });
        owner.clickControl(
                By.xpath(
                        "//div[contains(@class,'modal') and"
                                + " contains(@class,'show')]//button[normalize-space()='حفظ']"));
    }
}
