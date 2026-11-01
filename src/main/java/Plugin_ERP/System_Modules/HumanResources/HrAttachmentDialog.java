/* شرح الملف: يختار ملف تجربة من نافذة المرفقات ويؤكد اختياره أو يلغيه، ويقرأ رسالة رفض الصيغة أو الحجم. يستخدمه الموظف وحركاته لأن نافذة الاختيار واحدة. */
package Plugin_ERP.System_Modules.HumanResources;

import java.nio.file.*;
import java.time.Duration;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class HrAttachmentDialog {
    private final WebDriver driver;
    private final WebDriverWait wait;

    public HrAttachmentDialog(WebDriver driver) {
        this.driver = driver;
        wait = new WebDriverWait(driver, Duration.ofSeconds(20));
    }

    private void click(String key, String root) {
        String text = new HrTablePage(driver).label(key);
        By locator =
                By.xpath(
                        root
                                + "//*[self::button or self::a][starts-with(normalize-space(.),"
                                + Plugin_ERP.System_Modules.Login.Coverage.ScreenPage.literal(text)
                                + ")]");
        wait.ignoring(ElementClickInterceptedException.class)
                .ignoring(StaleElementReferenceException.class)
                .until(
                        d -> {
                            for (var button : d.findElements(locator))
                                if (button.isDisplayed() && button.isEnabled()) {
                                    ((JavascriptExecutor) d)
                                            .executeScript(
                                                    "arguments[0].scrollIntoView({block:'center',behavior:'instant'})",
                                                    button);
                                    button.click();
                                    return true;
                                }
                            return false;
                        });
    }

    public void file(Path file) {
        if (!Files.isRegularFile(file)) throw new IllegalArgumentException("ملف التجربة غير موجود");
        click("attachFile", "");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".modal.show")));
        driver.findElement(By.cssSelector(".modal.show input[type='file']"))
                .sendKeys(file.toAbsolutePath().toString());
    }

    public void accept() {
        click("save", "//div[contains(@class,'modal') and contains(@class,'show')]");
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.cssSelector(".modal.show")));
    }

    public void cancel() {
        click("cancel", "//div[contains(@class,'modal') and contains(@class,'show')]");
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.cssSelector(".modal.show")));
    }

    public String alert() {
        return wait.until(
                        ExpectedConditions.visibilityOfElementLocated(
                                By.cssSelector(".swal2-html-container")))
                .getText();
    }
}
