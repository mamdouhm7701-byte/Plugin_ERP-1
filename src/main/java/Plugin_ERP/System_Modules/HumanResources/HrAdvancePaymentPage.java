/* شرح الملف: يسجل سلفة لموظف التجربة فقط ويقرأ قسطها وعدد أقساطها من الحركة المحفوظة، ويحذف الحركة المحددة بعد التحقق من هوية الموظف. */
package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.*;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class HrAdvancePaymentPage {
    private static final String ENDPOINT = "EmployeeBenefitsDeductions";
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final FormInteractions fields;
    private HrMovementWrite write;

    public HrAdvancePaymentPage(WebDriver driver) {
        this.driver = driver;
        wait = new WebDriverWait(driver, Duration.ofSeconds(30));
        fields =
                new FormInteractions(
                        wait,
                        e ->
                                ((JavascriptExecutor) driver)
                                        .executeScript(
                                                "arguments[0].scrollIntoView({block:'center'})",
                                                e));
    }

    private By field(String label, String element) {
        return By.xpath(
                "//*[self::label or self::legend][normalize-space(.)="
                        + Plugin_ERP.System_Modules.Login.Coverage.ScreenPage.literal(label)
                        + "]/following::"
                        + element
                        + "[1]");
    }

    public void open(Object employeeId, String employeeName) {
        if (!records(employeeId).isEmpty())
            throw new IllegalStateException(
                    "موظف التجربة لديه سلفة سابقة؛ لن ننشئ حركة إضافية غير محسوبة");
        new HrWorkspace(driver).open("employeeAdvancePayment/new");
        fields.choose(
                field("الموظف", "input[contains(@class,'vs__search')]"),
                employeeName,
                FormInteractions.OptionMatch.EXACT_THEN_CONTAINS);
        write = new HrMovementWrite(driver, employeeId, HrMovementRecords.Kind.ADVANCE);
    }

    public void amount(String value) {
        type("قيمة السلفة", value);
    }

    public void edit(Object employeeId, Object movementId) {
        movements().detail(employeeId, movementId);
        new HrWorkspace(driver).open("employeeAdvancePayment/edit/" + movementId);
        wait.until(
                d ->
                        Boolean.TRUE.equals(
                                VueComponentAccess.execute(
                                        d,
                                        """
           const queue=[erpVue.root()];while(queue.length){const v=queue.shift();
             if(String(v.selectedItem?.id)===String(arguments[0]))return true;queue.push(...erpVue.children(v));}return false;
           """,
                                        movementId)));
        write = new HrMovementWrite(driver, employeeId, HrMovementRecords.Kind.ADVANCE);
    }

    public void attemptSave() {
        fields.click(By.cssSelector("button[data-action-type='save']"));
    }

    public boolean noSaveWasSent() {
        return Boolean.TRUE.equals(
                VueComponentAccess.execute(
                        driver, "return window.__hrMovementWrite?.status==='NO_REQUEST'"));
    }

    public void installments(String value) {
        type("عدد الأقساط", value);
    }

    private void type(String label, String value) {
        var input = wait.until(ExpectedConditions.elementToBeClickable(field(label, "input")));
        input.sendKeys(Keys.chord(Keys.CONTROL, "a"), value, Keys.TAB);
    }

    public String monthlyInstallment() {
        return wait.until(
                        ExpectedConditions.visibilityOfElementLocated(
                                field("قيمة القسط شهرياً", "input")))
                .getDomProperty("value");
    }

    public String transactionDate() {
        return wait.until(
                        ExpectedConditions.visibilityOfElementLocated(
                                new HrFormFields(driver).field("transactionDate", "input")))
                .getDomProperty("value");
    }

    public String periodHint() {
        return wait.ignoring(StaleElementReferenceException.class)
                .until(
                        d ->
                                d.findElements(By.cssSelector("label.main-space")).stream()
                                        .filter(WebElement::isDisplayed)
                                        .map(WebElement::getText)
                                        .filter(t -> t.contains("**") && t.length() < 150)
                                        .findFirst()
                                        .orElse(null));
    }

    public void save() {
        fields.click(By.cssSelector("button[data-action-type='save']"));
        write.awaitSaved();
        new HrMasterPage(driver).dismiss();
    }

    public List<Map<String, Object>> records(Object employeeId) {
        return movements().records(employeeId);
    }

    private HrMovementRecords movements() {
        return new HrMovementRecords(driver, HrMovementRecords.Kind.ADVANCE);
    }

    public Map<String, Object> awaitSaved(Object employeeId) {
        return movements().awaitSaved(employeeId);
    }

    public Map<String, String> displayed(Object code) {
        return movements().displayed(code);
    }

    public void deleteOwned(Object employeeId, Map<String, Object> movement) {
        movements().delete(employeeId, movement);
    }
}
