/* شرح الملف: يرفع مرفق موظف التجربة أو صورته من أزرار الشاشة، ويقرأ اسم المرفق ورسائل الرفض ورابط الملف المحفوظ. لا يختار ملفات من جهاز المستخدم أو يغير موظفًا آخر. */
package Plugin_ERP.System_Modules.HumanResources;

import java.nio.file.*;
import java.time.Duration;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class HrEmployeeDocumentsPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    public HrEmployeeDocumentsPage(WebDriver driver) {
        this.driver = driver;
        wait = new WebDriverWait(driver, Duration.ofSeconds(20));
    }

    public void open(Object id) {
        new HrEmployeePage(driver).edit(id);
    }

    public void attachment(Path file) {
        new HrAttachmentDialog(driver).file(file);
    }

    public void acceptAttachment() {
        new HrAttachmentDialog(driver).accept();
    }

    public void cancelAttachment() {
        new HrAttachmentDialog(driver).cancel();
    }

    public String attachmentAddress() {
        String title = new HrTablePage(driver).label("attachedFile");
        return wait.until(
                d ->
                        d.findElements(By.cssSelector("a[href]")).stream()
                                .filter(WebElement::isDisplayed)
                                .filter(e -> e.getText().strip().startsWith(title))
                                .map(e -> e.getDomProperty("href"))
                                .findFirst()
                                .orElse(null));
    }

    public String awaitSavedAttachment(Object employeeId) {
        try {
            return new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(
                            d -> {
                                String value =
                                        java.util.Objects.toString(
                                                new HrEmployeePage(d)
                                                        .readId(employeeId)
                                                        .get("attachmentUrl"),
                                                "");
                                return value.isBlank() ? null : value;
                            });
        } catch (TimeoutException failure) {
            throw new AssertionError("حفظ الموظف نجح لكن رابط مرفقه لم يرجع", failure);
        }
    }

    public void image(Path file) {
        if (!Files.isRegularFile(file))
            throw new IllegalArgumentException("صورة التجربة غير موجودة");
        var input =
                wait.until(
                        ExpectedConditions.presenceOfElementLocated(
                                By.cssSelector("input[type='file'][accept='.jpg, .png, .gif']")));
        input.sendKeys(file.toAbsolutePath().toString());
        try {
            String expected =
                    java.util.Base64.getEncoder().encodeToString(Files.readAllBytes(file));
            wait.withMessage("لم تكتمل قراءة صورة الموظف قبل الحفظ")
                    .until(
                            d ->
                                    Boolean.TRUE.equals(
                                            Plugin_ERP.Util.VueComponentAccess.execute(
                                                    d,
                                                    "const view=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;return view?.selectedItem?.imageBase64Content===arguments[0];",
                                                    expected)));
        } catch (java.io.IOException failure) {
            throw new IllegalStateException("تعذر قراءة ملف صورة التجربة", failure);
        }
    }

    public String alert() {
        return wait.until(
                        ExpectedConditions.visibilityOfElementLocated(
                                By.cssSelector(".swal2-html-container")))
                .getText();
    }

    public void save() {
        new HrEmployeePage(driver).save();
    }
}
