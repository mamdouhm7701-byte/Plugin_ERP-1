package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.Util.VueComponentAccess;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Existing mediator form uses input notes and a native customer/supplier type selection. */
public final class MediatorSystemPage extends ScreenPage {
    private final BranchProfileGuard guard = BranchProfileGuard.capture();

    public MediatorSystemPage(WebDriver driver) {
        super(driver);
    }

    public void openList() {
        guard.verify(driver);
        open("mediatorSystem", "نظام الوسيط");
    }

    public void newForm() {
        openList();
        click("جديد");
        visibleElement(By.cssSelector("input[name='arabicName']"));
    }

    public void edit(String name) {
        openList();
        rowAction(name, "edit");
        ready.until(d -> name.equals(value(By.cssSelector("input[name='arabicName']"))));
    }

    public void fill(String marker, String type) {
        field("arabicName", marker);
        field("englishName", "English " + marker);
        field("notes", marker);
        field("mediatorAgreementNature", "Agreement " + marker);
        chooseType(type);
    }

    public void chooseType(String type) {
        if (!java.util.Set.of("Customers", "Suppliers").contains(type))
            throw new IllegalArgumentException("Unsupported mediator type");
        String label =
                String.valueOf(
                        VueComponentAccess.execute(
                                driver, "return erpVue.root().$t('MediatorType');"));
        choose(label, type.equals("Customers") ? "العملاء" : "الموردين");
    }

    public void clearType() {
        String label =
                String.valueOf(
                        VueComponentAccess.execute(
                                driver, "return erpVue.root().$t('MediatorType');"));
        clearChoice(label);
    }

    public boolean typeSelected(String type) {
        String label =
                String.valueOf(
                        VueComponentAccess.execute(
                                driver, "return erpVue.root().$t('MediatorType');"));
        String expected = type.equals("Customers") ? "العملاء" : "الموردين";
        return ready.until(
                d ->
                        d
                                .findElements(
                                        By.xpath(
                                                "//*[self::label or"
                                                        + " self::legend][normalize-space(.)="
                                                        + literal(label)
                                                        + "]/following::*[contains(concat('"
                                                        + " ',normalize-space(@class),' '),'"
                                                        + " v-select ')][1]//*[contains(concat('"
                                                        + " ',normalize-space(@class),' '),'"
                                                        + " vs__selected ')]"))
                                .stream()
                                .anyMatch(
                                        e ->
                                                e.isDisplayed()
                                                        && e.getText().trim().equals(expected)));
    }

    public void saveForm() {
        guard.verify(driver);
        click(By.cssSelector("button[data-action-type='save']"));
        settled();
    }

    public String formValue(String field) {
        return value(By.cssSelector("input[name='" + field + "']"));
    }

    public boolean codeReadOnly() {
        return Boolean.parseBoolean(
                visibleElement(By.cssSelector("input[name='code']")).getDomProperty("readOnly"));
    }
}
