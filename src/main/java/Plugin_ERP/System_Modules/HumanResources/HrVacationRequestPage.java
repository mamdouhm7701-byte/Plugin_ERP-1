/* شرح الملف: يسجل طلب إجازة لموظف التجربة باختيار النوع والمعتمد والتواريخ والملاحظات، ويعرض عدد الأيام والرصيد المتاح، ويعيد فتح نفس الطلب للتعديل. */
package Plugin_ERP.System_Modules.HumanResources;

import org.openqa.selenium.*;

public final class HrVacationRequestPage {
    private final WebDriver driver;
    private final HrFormFields fields;
    private HrMovementWrite write;

    public HrVacationRequestPage(WebDriver driver) {
        this.driver = driver;
        fields = new HrFormFields(driver);
    }

    public void open(Object employeeId, String employee, String vacation, String manager) {
        new HrWorkspace(driver).open("vacationRequest/new");
        fields.choose("employee", employee);
        fields.choose("VacationType", vacation);
        fields.choose("adoptedFrom", manager);
        write = new HrMovementWrite(driver, employeeId, HrMovementRecords.Kind.VACATION);
    }

    public void edit(Object employeeId, Object requestId) {
        new HrMovementRecords(driver, HrMovementRecords.Kind.VACATION)
                .detail(employeeId, requestId);
        var workspace = new HrWorkspace(driver);
        workspace.open("vacationRequest/edit/" + requestId);
        workspace.awaitRecord(requestId);
        write = new HrMovementWrite(driver, employeeId, HrMovementRecords.Kind.VACATION);
    }

    public void dates(String start, String end) {
        fields.type("startVacationForm", start);
        fields.type("endVacationAt", end);
    }

    public String days() {
        return fields.value("vacationNumberOfDays");
    }

    public String available() {
        return fields.value("employeeVacationRemainingValue");
    }

    public void notes(String text) {
        var input = driver.findElement(By.cssSelector("textarea#textarea"));
        input.sendKeys(Keys.chord(Keys.CONTROL, "a"), text, Keys.TAB);
    }

    public void attemptSave() {
        fields.save();
    }

    public void save() {
        fields.save();
        write.awaitSaved();
        new HrMasterPage(driver).dismiss();
    }

    public String alert() {
        return new org.openqa.selenium.support.ui.WebDriverWait(
                        driver, java.time.Duration.ofSeconds(15))
                .until(
                        org.openqa.selenium.support.ui.ExpectedConditions
                                .visibilityOfElementLocated(
                                        By.cssSelector(".swal2-html-container")))
                .getText();
    }
}
