/* شرح الملف: يفتح قائمة موافقات التحويل ومعاينة السند المملوك، ويطبّق فلاتر المصدر والوجهة والحالة ويضغط قرار القبول أو الرفض الظاهر. */
package Plugin_ERP.System_Modules.Login.StoreModel;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Native acceptance list, owned preview, and its visible decision controls. */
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

    public void filterBySourceStore(String storeName) {
        chooseFilter("storeFrom", storeName);
    }

    public void filterByDestinationStore(String storeName) {
        chooseFilter("storeTo", storeName);
    }

    public void filterByStatus(String statusKey) {
        chooseFilter("storageTransferStatus", translated(statusKey));
    }

    private void chooseFilter(String labelKey, String value) {
        guard.verify(driver);
        if (!screen.visible(By.cssSelector("input[name='filtrationCode']")))
            screen.click("عرض التصفية");
        screen.choose(translated(labelKey), value);
        screen.settled();
    }

    private String translated(String key) {
        Object value =
                Plugin_ERP.Util.VueComponentAccess.execute(
                        driver, "return erpVue.root().$t(arguments[0]);", key);
        if (!(value instanceof String label) || label.isBlank())
            throw new IllegalStateException("Missing native filter label: " + key);
        return label;
    }

    public boolean tryDisplayedQuantity(String item, String value) {
        guard.verify(driver);
        var cell =
                By.xpath(
                        "//tbody/tr[.//td[contains(normalize-space(),"
                                + ScreenPage.literal(item)
                                + ")]]/td[@aria-colindex=ancestor::table/thead/tr/th[normalize-space()='الكمية']/@aria-colindex]");
        var shown =
                driver.findElements(cell).stream()
                        .filter(org.openqa.selenium.WebElement::isDisplayed)
                        .toList();
        if (shown.size() != 1)
            throw new IllegalStateException("Owned quantity column unavailable or ambiguous");
        var inputs =
                shown.getFirst().findElements(By.cssSelector("input")).stream()
                        .filter(org.openqa.selenium.WebElement::isDisplayed)
                        .toList();
        if (inputs.isEmpty()) return false;
        if (inputs.size() != 1)
            throw new IllegalStateException("Ambiguous transfer quantity editor");
        var input = inputs.getFirst();
        if (!input.isEnabled() || input.getDomAttribute("readonly") != null) return false;
        screen.tableLine(item, "الكمية", value);
        return true;
    }

    public boolean decide(String ownedMarker, boolean accept) {
        guard.verify(driver);
        if (!ownedMarker.equals(notes()))
            throw new IllegalStateException("Transfer marker changed before decision");
        Object translated =
                Plugin_ERP.Util.VueComponentAccess.execute(
                        driver,
                        "return erpVue.root().$t(arguments[0]);",
                        accept ? "accept" : "reject");
        if (!(translated instanceof String label) || label.isBlank())
            throw new IllegalStateException("Missing native decision label");
        var controls =
                driver
                        .findElements(
                                By.xpath(
                                        "//button[normalize-space()="
                                                + ScreenPage.literal(label)
                                                + "]"))
                        .stream()
                        .filter(org.openqa.selenium.WebElement::isDisplayed)
                        .toList();
        if (controls.isEmpty()) return false;
        if (controls.size() != 1)
            throw new IllegalStateException("Ambiguous transfer decision control");
        if (!controls.getFirst().isEnabled()) return false;
        controls.getFirst().click();
        return true;
    }

    /** Native changeStatus returns here only after its update promise resolves successfully. */
    public void awaitDecisionCompletion() {
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(35))
                .withMessage(
                        "Native transfer decision has not completed its successful return to the acceptance list")
                .until(
                        d -> {
                            guard.verify(d);
                            return Boolean.TRUE.equals(
                                    Plugin_ERP.Util.VueComponentAccess.execute(
                                            d,
                                            "return erpVue.root().$router.currentRoute.name==='storage-transfer-acceptance';"));
                        });
    }
}
