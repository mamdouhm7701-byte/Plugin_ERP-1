/* شرح الملف: تبويب «الربط مع تطبيق العملاء» في كرت العميل: السماح بالدخول واسم المستخدم والكلمة
 * المؤقتة وإيقاف الدخول ومتابعة حالة الحساب (البلاغ 8503).
 */
package Plugin_ERP.System_Modules.Login.DealerModel;

import io.qameta.allure.Step;
import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class CustomerAppLinkTab {
    public static final By TAB =
            By.xpath("//a[@role='tab' and contains(normalize-space(),'الربط مع تطبيق العملاء')]");
    private static final By STATUS = By.id("customerPluginTradeStatus");
    private static final By CODE = By.id("customerPluginTradeCode");
    private static final By USER_NAME = By.id("customerPluginTradeUserName");
    private static final By PASSWORD = By.id("customerPluginTradePassword");
    private static final By GENERATE =
            By.cssSelector("button.customer-plugin-trade-password__generate");
    private static final By SAVE =
            By.xpath(
                    "//div[contains(@class,'customer-plugin-trade-actions')]"
                            + "//button[normalize-space()='حفظ']");
    private static final By RESET =
            By.xpath(
                    "//div[contains(@class,'customer-plugin-trade-actions')]"
                            + "//button[contains(normalize-space(),'إعادة تعيين كلمة المرور')]");
    private static final By WHATSAPP =
            By.xpath(
                    "//div[contains(@class,'customer-plugin-trade-actions')]"
                            + "//button[contains(normalize-space(),'إرسال البيانات واتساب')]");
    private static final By DISABLE = By.cssSelector("button.customer-plugin-trade-disable");
    private static final By POPUP = By.cssSelector(".swal2-popup");
    private static final By CONFIRM = By.cssSelector(".swal2-popup button.swal2-confirm");

    private final WebDriver driver;
    private final WebDriverWait wait;

    public CustomerAppLinkTab(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(20));
    }

    @Step("فتح تبويب الربط مع تطبيق العملاء")
    public void open() {
        click(TAB);
        wait.until(ExpectedConditions.visibilityOfElementLocated(USER_NAME));
        try {
            wait.until(d -> !value(CODE).isBlank());
        } catch (TimeoutException empty) {
            throw new AssertionError(
                    "كود الشركة لم يظهر؛ طلبات بيانات الربط (الحالة ثم الرابط): " + linkRequests(),
                    empty);
        }
    }

    public boolean isTabPresent() {
        return driver.findElements(TAB).stream().anyMatch(WebElement::isDisplayed);
    }

    public String companyCode() {
        return value(CODE);
    }

    public boolean isCompanyCodeReadOnly() {
        return driver.findElement(CODE).getDomProperty("readOnly").equals("true");
    }

    public String userName() {
        return value(USER_NAME);
    }

    public String temporaryPassword() {
        return value(PASSWORD);
    }

    public boolean isLoginAllowed() {
        return driver.findElement(STATUS).isSelected();
    }

    @Step("ضبط السماح بالدخول: {allowed}")
    public void allowLogin(boolean allowed) {
        // المفتاح مرسوم بعناصر زخرفية فوق خانة مخفية، فالضغط يكون على الخانة نفسها.
        if (isLoginAllowed() != allowed)
            ((JavascriptExecutor) driver)
                    .executeScript("arguments[0].click()", driver.findElement(STATUS));
        wait.until(d -> isLoginAllowed() == allowed);
    }

    @Step("كتابة اسم مستخدم تطبيق العملاء: {userName}")
    public void userName(String userName) {
        WebElement input = wait.until(ExpectedConditions.elementToBeClickable(USER_NAME));
        input.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.DELETE);
        input.sendKeys(userName);
        wait.until(d -> userName.equals(value(USER_NAME)));
    }

    /** ينتظر رد السيرفر على الحفظ، فالحفظ الناجح قد لا يعرض رسالة يمكن الاعتماد عليها. */
    @Step("حفظ تبويب الربط")
    public void save() {
        dismissPopups();
        long before = saveResponses();
        click(SAVE);
        wait.until(d -> saveResponses() > before);
    }

    private long saveResponses() {
        Object count =
                ((JavascriptExecutor) driver)
                        .executeScript(
                                "return performance.getEntriesByType('resource').filter(e =>"
                                        + " /\\/plugin-trade$/i.test(e.name) && e.responseEnd > 0).length");
        return ((Number) count).longValue();
    }

    @Step("توليد كلمة مرور مؤقتة")
    public String generatePassword() {
        return newPassword(GENERATE);
    }

    @Step("إعادة تعيين كلمة المرور")
    public String resetPassword() {
        return newPassword(RESET);
    }

    @Step("توليد كلمة مؤقتة دون اسم مستخدم")
    public void clickGenerate() {
        click(GENERATE);
    }

    @Step("إيقاف الدخول وتسجيل الخروج من كل الأجهزة")
    public void disableEverywhere() {
        dismissPopups();
        click(DISABLE);
        click(CONFIRM);
        wait.until(d -> !isLoginAllowed());
        dismissPopups();
    }

    /** ينتظر رسالة التطبيق (نافذة أو تنبيه) ثم يغلقها. */
    @Step("انتظار الرسالة: {message}")
    public void expectMessage(String message) {
        wait.until(d -> pageText().contains(message));
        dismissPopups();
    }

    public void dismissPopups() {
        for (WebElement button : driver.findElements(CONFIRM)) {
            if (button.isDisplayed()) button.click();
        }
        wait.until(d -> d.findElements(POPUP).stream().noneMatch(WebElement::isDisplayed));
    }

    public String statusValue(String label) {
        By value =
                By.xpath(
                        "//div[contains(@class,'customer-plugin-trade-stats__item')][span[1]"
                                + "[normalize-space()='"
                                + label
                                + "']]/span[2]");
        return wait.until(ExpectedConditions.visibilityOfElementLocated(value)).getText().trim();
    }

    public void waitForStatus(String label, String expected) {
        wait.until(d -> expected.equals(statusValue(label)));
    }

    /** يلتقط رابط واتساب بدل فتحه، فلا تخرج أي رسالة من بيئة الاختبار. */
    @Step("الضغط على إرسال البيانات واتساب")
    public String sendByWhatsApp() {
        dismissPopups();
        ((JavascriptExecutor) driver)
                .executeScript(
                        "window.__qaLinks=[];window.open=u=>{window.__qaLinks.push(String(u));"
                                + "return null}");
        click(WHATSAPP);
        return wait.until(
                d ->
                        (String)
                                ((JavascriptExecutor) d)
                                        .executeScript("return window.__qaLinks[0]||null"));
    }

    private Object linkRequests() {
        return ((JavascriptExecutor) driver)
                .executeScript(
                        "return performance.getEntriesByType('resource').filter(e =>"
                                + " /Customers\\//i.test(e.name)).map(e => e.responseStatus + ' ' +"
                                + " e.name)");
    }

    private String newPassword(By button) {
        String before = value(PASSWORD);
        dismissPopups();
        click(button);
        wait.until(
                d -> {
                    String now = value(PASSWORD);
                    return !now.isBlank() && !now.equals(before);
                });
        dismissPopups();
        return value(PASSWORD);
    }

    private String value(By locator) {
        String value = driver.findElement(locator).getDomProperty("value");
        return value == null ? "" : value;
    }

    private String pageText() {
        return String.valueOf(
                ((JavascriptExecutor) driver).executeScript("return document.body.innerText"));
    }

    private void click(By locator) {
        WebElement element = wait.until(ExpectedConditions.elementToBeClickable(locator));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].scrollIntoView({block:'center'})", element);
        element.click();
    }
}
