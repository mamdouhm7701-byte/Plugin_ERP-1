/* شرح الملف: يقرأ أسماء حقول شاشة الموظفين بلغتها الظاهرة، ويكتب القيم ويختار من القوائم مثل المستخدم. لا يحفظ أو يحذف أي بيانات. */
package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.*;
import java.time.Duration;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

final class HrFormFields {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final FormInteractions interactions;

    HrFormFields(WebDriver driver) {
        this.driver = driver;
        wait = new WebDriverWait(driver, Duration.ofSeconds(30));
        interactions =
                new FormInteractions(
                        wait,
                        e ->
                                ((JavascriptExecutor) driver)
                                        .executeScript(
                                                "arguments[0].scrollIntoView({block:'center',behavior:'instant'})",
                                                e));
    }

    By field(String translationKey, String element) {
        String label =
                String.valueOf(
                                VueComponentAccess.execute(
                                        driver,
                                        "return erpVue.root().$t(arguments[0])",
                                        translationKey))
                        .strip();
        return By.xpath(
                "//*[self::label or self::legend][normalize-space(.)="
                        + Plugin_ERP.System_Modules.Login.Coverage.ScreenPage.literal(label)
                        + "]/following::"
                        + element
                        + "[1]");
    }

    void choose(String key, String value) {
        choose(
                key,
                value,
                key.toLowerCase(java.util.Locale.ROOT).contains("month")
                        ? FormInteractions.OptionMatch.CODE_SEGMENT
                        : FormInteractions.OptionMatch.EXACT);
    }

    void choose(String key, String value, FormInteractions.OptionMatch match) {
        interactions.choose(field(key, "input[contains(@class,'vs__search')]"), value, match);
    }

    private WebElement choice(String key) {
        return wait.ignoring(StaleElementReferenceException.class)
                .until(
                        d -> {
                            for (var input :
                                    d.findElements(
                                            field(key, "input[contains(@class,'vs__search')]")))
                                if (input.isDisplayed())
                                    return input.findElement(
                                            By.xpath(
                                                    "ancestor::*[contains(concat(' ',normalize-space(@class),' '),' v-select ')][1]"));
                            return null;
                        });
    }

    void clearChoice(String key) {
        var select = choice(key);
        if (select.findElements(By.cssSelector(".vs__selected")).stream()
                .noneMatch(WebElement::isDisplayed)) return;
        wait.ignoring(StaleElementReferenceException.class)
                .ignoring(ElementClickInterceptedException.class)
                .until(
                        d -> {
                            for (var clear : choice(key).findElements(By.cssSelector(".vs__clear")))
                                if (clear.isDisplayed() && clear.isEnabled()) {
                                    ((JavascriptExecutor) d)
                                            .executeScript(
                                                    "arguments[0].scrollIntoView({block:'center',behavior:'instant'})",
                                                    clear);
                                    clear.click();
                                    return true;
                                }
                            return false;
                        });
        try {
            wait.withMessage("لم يُمسح الاختيار من الحقل: " + key)
                    .ignoring(StaleElementReferenceException.class)
                    .until(
                            d ->
                                    choice(key)
                                            .findElements(By.cssSelector(".vs__selected"))
                                            .stream()
                                            .noneMatch(WebElement::isDisplayed));
        } catch (TimeoutException failure) {
            var selected =
                    choice(key).findElements(By.cssSelector(".vs__selected")).stream()
                            .filter(WebElement::isDisplayed)
                            .map(WebElement::getText)
                            .toList();
            io.qameta.allure.Allure.addAttachment(
                    "الاختيار المتبقي بعد طلب المسح",
                    "text/plain",
                    new HrTablePage(driver).label(key) + ": " + selected,
                    ".txt");
            throw new AssertionError(
                    "زر مسح الاختيار لم يفرغ الحقل: " + new HrTablePage(driver).label(key),
                    failure);
        }
    }

    void type(String key, String value) {
        if (key.toLowerCase(java.util.Locale.ROOT).contains("date")
                && new AppDatePicker(driver).selectField(key, value)) return;
        interactions.type(
                field(key, "input"), value, true, FormInteractions.InputMode.CLICK_REPLACE);
    }

    String value(String key) {
        if (key.toLowerCase(java.util.Locale.ROOT).contains("date")) {
            String selected = new AppDatePicker(driver).fieldValue(key);
            if (selected != null) return selected;
        }
        return wait.ignoring(StaleElementReferenceException.class)
                .until(
                        d ->
                                d.findElements(field(key, "input")).stream()
                                        .filter(WebElement::isDisplayed)
                                        .map(e -> e.getDomProperty("value"))
                                        .findFirst()
                                        .orElse(null));
    }

    void save() {
        interactions.click(By.cssSelector("button[data-action-type='save']"));
    }

    boolean validationAt(String key) {
        try {
            return wait.ignoring(StaleElementReferenceException.class)
                    .until(
                            d -> {
                                var input =
                                        d.findElements(field(key, "input")).stream()
                                                .filter(WebElement::isDisplayed)
                                                .findFirst()
                                                .orElse(null);
                                if (input != null) {
                                    var group =
                                            input.findElement(
                                                    By.xpath(
                                                            "ancestor::*[contains(@class,'form-group')][1]"));
                                    if (group
                                            .findElements(
                                                    By.cssSelector(
                                                            ".invalid-feedback,.text-danger"))
                                            .stream()
                                            .anyMatch(
                                                    e -> e.isDisplayed() && !e.getText().isBlank()))
                                        return true;
                                }
                                return d
                                        .findElements(
                                                By.cssSelector(
                                                        ".swal2-icon-error .swal2-html-container,.swal2-icon-warning .swal2-html-container"))
                                        .stream()
                                        .anyMatch(e -> e.isDisplayed() && !e.getText().isBlank());
                            });
        } catch (TimeoutException failure) {
            Object feedback =
                    VueComponentAccess.execute(
                            driver,
                            """
               return {field:arguments[0],route:erpVue.root().$router.currentRoute.path,
                movementWrite:{status:window.__hrMovementWrite?.status||'NOT_OBSERVED',httpStatus:window.__hrMovementWrite?.httpStatus||null},
                attempts:window.__hrOwnedCapture?.attempts||[],
                messages:[...document.querySelectorAll('.invalid-feedback,.text-danger,.swal2-html-container')]
                 .filter(e=>e.getClientRects().length).map(e=>e.textContent.trim())};
               """,
                            key);
            io.qameta.allure.Allure.addAttachment(
                    "مراجعة رفض الحقل المطلوب",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(feedback),
                    ".json");
            throw new AssertionError(
                    "لم يظهر رفض واضح لترك الحقل المطلوب فارغًا: "
                            + new HrTablePage(driver).label(key),
                    failure);
        }
    }
}
