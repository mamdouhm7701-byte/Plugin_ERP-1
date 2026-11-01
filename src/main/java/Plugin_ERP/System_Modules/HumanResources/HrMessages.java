/* شرح الملف: يغلق رسائل HR بين الحالات. إذا كانت الرسالة تطلب تأكيد حذف، يختار إلغاء دائمًا؛ تنظيف بيانات الحالة يتم عبر خدمة البرنامج ولا يعتمد على تأكيد الرسالة. */
package Plugin_ERP.System_Modules.HumanResources;

import java.time.Duration;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class HrMessages {
    private HrMessages() {}

    public static void close(WebDriver driver) {
        new WebDriverWait(driver, Duration.ofSeconds(8))
                .ignoring(StaleElementReferenceException.class)
                .ignoring(ElementClickInterceptedException.class)
                .until(
                        d -> {
                            for (String selector :
                                    new String[] {
                                        ".swal2-cancel",
                                        ".swal2-confirm",
                                        ".modal.show button.close"
                                    })
                                for (var button : d.findElements(By.cssSelector(selector)))
                                    if (button.isDisplayed() && button.isEnabled()) {
                                        button.click();
                                        return false;
                                    }
                            return true;
                        });
    }
}
