package Plugin_ERP.System_Modules.Login.StoreModel;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Native acceptance list filters and owned-document preview; no status changes. */
public final class TransferAcceptancePage {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final BranchProfileGuard guard = BranchProfileGuard.capture();

    public TransferAcceptancePage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
    }

    public WarehouseCodeSearchPage openList() {
        guard.verify(driver);
        screen.open("storage-transfer-acceptance", "نظام الموافقات");
        if (!screen.visible(By.cssSelector("input[name='filtrationCode']")))
            screen.click("عرض التصفية");
        return new WarehouseCodeSearchPage(
                driver, "ItemTransactions-StorageTransfer/storage-transfer-acceptance");
    }

    public void openOwnedPreview(Object id, String code) {
        guard.verify(driver);
        screen.open("storage-transfer-acceptance/edit/" + id, "نظام الموافقات");
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(30))
                .withMessage("Acceptance preview has not loaded the owned document code")
                .until(d -> code.equals(screen.value(By.cssSelector("input[name='code']"))));
    }

    public String notes() {
        guard.verify(driver);
        return screen.value(By.cssSelector("textarea"));
    }

    public boolean codeIsReadOnly() {
        return Boolean.parseBoolean(
                screen.visibleElement(By.cssSelector("input[name='code']"))
                        .getDomProperty("readOnly"));
    }

    public boolean storeSelected(String label, String name) {
        return new StoreModulePage(driver).smChoiceSelected(label, name);
    }
}
