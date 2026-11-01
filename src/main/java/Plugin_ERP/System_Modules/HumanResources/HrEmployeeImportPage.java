/* شرح الملف: يفتح استيراد الموظفين وينزل قالب الإكسيل ويرفع ملف التجربة ويعرض رسائل الرفض. لا ينشئ ملفات تحتوي موظفين حقيقيين ولا يوافق على رسائل حذف. */
package Plugin_ERP.System_Modules.HumanResources;

import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class HrEmployeeImportPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    public HrEmployeeImportPage(WebDriver driver) {
        this.driver = driver;
        wait = new WebDriverWait(driver, Duration.ofSeconds(30));
    }

    public void openList() {
        new HrWorkspace(driver).open("employees");
    }

    private void button(String key) {
        String text = new HrTablePage(driver).label(key);
        wait.ignoring(StaleElementReferenceException.class)
                .ignoring(ElementClickInterceptedException.class)
                .until(
                        d -> {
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
                                    return true;
                                }
                            return false;
                        });
    }

    public Path downloadTemplate() throws Exception {
        var capture = new HrTableExportPage(driver);
        capture.beginCapture();
        button("downloadExcelSheet");
        byte[] contents = capture.readBytes("قالب الموظفين");
        Path directory = Path.of("target", "hr-downloads").toAbsolutePath();
        Files.createDirectories(directory);
        Path output = Files.createTempFile(directory, "Employees-", ".xlsx");
        Files.write(output, contents);
        return output;
    }

    public void openUpload() {
        button("uploadEmployeesFromExcelFile");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".modal.show")));
        wait.until(
                ExpectedConditions.presenceOfElementLocated(
                        By.cssSelector(".modal.show input[type='file']")));
    }

    public void file(Path path) {
        if (!Files.isRegularFile(path))
            throw new IllegalArgumentException("ملف تجربة الاستيراد غير موجود");
        driver.findElement(By.cssSelector(".modal.show input[type='file']"))
                .sendKeys(path.toAbsolutePath().toString());
    }

    public void attemptImport() {
        wait.until(
                        ExpectedConditions.elementToBeClickable(
                                By.cssSelector(".modal.show button[type='submit']")))
                .click();
    }

    public String alert() {
        return wait.withMessage("الاستيراد لم يعرض رسالة واضحة تشرح قبول الملف أو رفضه")
                .until(
                        ExpectedConditions.visibilityOfElementLocated(
                                By.cssSelector(".swal2-html-container")))
                .getText();
    }

    @SuppressWarnings("unchecked")
    public void awaitImportFinished(boolean successExpected) {
        var result =
                (Map<String, Object>)
                        wait.withMessage("رفع ملف موظفي التجربة لم ينته")
                                .until(
                                        d -> {
                                            Object raw =
                                                    Plugin_ERP.Util.VueComponentAccess.execute(
                                                            d,
                                                            "return window.__hrOwnedCapture?.attempts?.filter(a=>a.endpoint==='employees/data-migration').at(-1)||null");
                                            if (!(raw instanceof Map<?, ?> state)
                                                    || "PENDING".equals(state.get("status")))
                                                return null;
                                            return state;
                                        });
        io.qameta.allure.Allure.addAttachment(
                "نتيجة رفع ملف الموظفين",
                "application/json",
                org.json.simple.JSONValue.toJSONString(result),
                ".json");
        if ("FAILED".equals(result.get("status"))
                && (successExpected
                        || !(result.get("httpStatus") instanceof Number status)
                        || status.intValue() >= 500
                        || status.intValue() == 0))
            throw new AssertionError(
                    "تعذر استيراد الملف؛ حالة الخدمة "
                            + result.get("httpStatus")
                            + "؛ السبب: "
                            + result.getOrDefault("reason", "غير موضح"));
    }
}
