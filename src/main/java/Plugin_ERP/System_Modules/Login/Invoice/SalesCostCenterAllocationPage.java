/* شرح الملف: نافذة توزيع قيمة فاتورة المبيعات على مراكز التكلفة. تختار المركز وتدخل قيمته وملاحظته، وتقرأ صفوف التوزيع الظاهرة، ثم تغلق النافذة بعد اكتمال التوزيع. لا تحفظ الفاتورة بنفسها. */
package Plugin_ERP.System_Modules.Login.Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import io.qameta.allure.Step;
import java.time.Duration;
import java.util.List;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class SalesCostCenterAllocationPage {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final WebDriverWait ready;

    public SalesCostCenterAllocationPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
        ready = new WebDriverWait(driver, Duration.ofSeconds(20));
    }

    private WebElement dialog() {
        return ready.withMessage("لم تظهر نافذة توزيع مراكز التكلفة بصورة واضحة")
                .until(
                        d -> {
                            var matches =
                                    d.findElements(By.cssSelector(".modal-content")).stream()
                                            .filter(WebElement::isDisplayed)
                                            .filter(
                                                    element ->
                                                            element.getText()
                                                                    .contains("توزيع لحساب"))
                                            .toList();
                            if (matches.size() > 1)
                                throw new IllegalStateException("نافذة توزيع مراكز التكلفة ملتبسة");
                            return matches.isEmpty() ? null : matches.getFirst();
                        });
    }

    private By field(String name) {
        return By.xpath(
                "//div[contains(@class,'modal-content')][.//h3[contains(.,'توزيع"
                        + " لحساب')]]//input[@name="
                        + ScreenPage.literal(name)
                        + "]");
    }

    @Step("فتح توزيع مراكز التكلفة للفاتورة")
    public void open() {
        screen.click("توزيع مراكز التكلفة");
        dialog();
    }

    @Step("توزيع مبلغ {amount} على مركز {name} بملاحظة {notes}")
    public void add(String name, String amount, String notes) {
        int previous = rows().size();
        screen.choose("مراكز التكلفة", name);
        screen.type(field("value"), amount);
        screen.type(field("notes"), notes);
        screen.click(
                By.xpath(
                        "//div[contains(@class,'modal-content')][.//h3[contains(.,'توزيع لحساب')]]"
                                + "//button[.//*[contains(@class,'feather-plus-circle')]]"));
        ready.withMessage("لم يظهر بند توزيع مركز التكلفة بالمبلغ والملاحظة المطلوبة")
                .until(
                        d ->
                                rows().size() == previous + 1
                                        && rows().stream()
                                                .anyMatch(
                                                        text ->
                                                                text.contains(name)
                                                                        && text.contains(notes)));
    }

    @Step("قراءة صفوف توزيع مراكز التكلفة الظاهرة")
    public List<String> rows() {
        return dialog().findElements(By.cssSelector("tbody tr")).stream()
                .filter(WebElement::isDisplayed)
                .filter(row -> !row.getText().contains("لا يوجد بيانات"))
                .map(WebElement::getText)
                .toList();
    }

    @Step("إغلاق توزيع مراكز التكلفة بعد اكتمال القيمة")
    public void closeCompleted() {
        dialog();
        screen.click(
                By.xpath(
                        "//div[contains(@class,'modal-content')][.//h3[contains(.,'توزيع لحساب')]]"
                                + "//button[normalize-space(.)='إغلاق']"));
        ready.withMessage("لم تغلق نافذة التوزيع؛ راجع القيمة المتبقية")
                .until(
                        d ->
                                d.findElements(By.cssSelector(".modal-content")).stream()
                                        .noneMatch(
                                                element ->
                                                        element.isDisplayed()
                                                                && element.getText()
                                                                        .contains("توزيع لحساب")));
    }
}
