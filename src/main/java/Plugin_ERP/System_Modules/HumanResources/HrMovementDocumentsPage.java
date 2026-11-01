/* شرح الملف: يفتح حركة الموظف المحددة لتجربة المرفقات ويحفظ نفس الحركة من نموذجها. يقرأ رابط مرفقها بعد الحفظ دون تغيير حركة أخرى. */
package Plugin_ERP.System_Modules.HumanResources;

import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class HrMovementDocumentsPage {
    private final WebDriver driver;
    private final HrMovementRecords.Kind kind;
    private Object employeeId, movementId;
    private HrMovementWrite write;

    public HrMovementDocumentsPage(WebDriver driver, HrMovementRecords.Kind kind) {
        this.driver = driver;
        this.kind = kind;
    }

    public void open(Object employeeId, Object movementId) {
        this.employeeId = employeeId;
        this.movementId = movementId;
        switch (kind) {
            case ADVANCE -> new HrAdvancePaymentPage(driver).edit(employeeId, movementId);
            case ADJUSTMENT -> new HrAdjustmentPage(driver).edit(employeeId, movementId);
            case VACATION -> new HrVacationRequestPage(driver).edit(employeeId, movementId);
        }
        write = new HrMovementWrite(driver, employeeId, kind);
    }

    public HrAttachmentDialog attachment() {
        return new HrAttachmentDialog(driver);
    }

    public void save() {
        new HrFormFields(driver).save();
        write.awaitSaved();
        new HrMasterPage(driver).dismiss();
    }

    public String savedAddress() {
        return Objects.toString(
                new HrMovementRecords(driver, kind)
                        .detail(employeeId, movementId)
                        .get("attachmentUrl"),
                "");
    }

    public String awaitAddress() {
        try {
            return new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(
                            d -> {
                                String address = savedAddress();
                                return address.isBlank() ? null : address;
                            });
        } catch (TimeoutException failure) {
            throw new AssertionError("حفظ الحركة لم يُرجع رابط المرفق", failure);
        }
    }
}
