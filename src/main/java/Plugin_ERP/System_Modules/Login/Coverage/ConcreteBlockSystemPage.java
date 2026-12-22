/* شرح الملف: يفتح فرع الخرسانة وفواتيرها وإذن الصرف، ويقرأ علم نظام البلوك والأزرار والحقول الظاهرة دون حفظ إعداد عام. */
package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.BranchProfiles.BranchProfiles;
import Plugin_ERP.BranchProfiles.BranchSettingsPage;
import Plugin_ERP.System_Modules.Login.Invoice.SalesModulePage;
import Plugin_ERP.Util.DisplayedTableRow;
import Plugin_ERP.Util.VueComponentAccess;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Source: branch form shows enableBlockSystem only for Concrete. Concrete invoices load delivery
 * orders unless the flag is on, then they load exchange orders. Exchange orders hide destination
 * and require a customer when Concrete and the flag are both on.
 */
public final class ConcreteBlockSystemPage {
    public static final String FLAG_LABEL = "تفعيل نظام بلوك";
    public static final String DELIVERY_BUTTON = "اذونات تسليم الخرسانة";
    public static final String EXCHANGE_BUTTON = "اذونات الصرف";
    public static final String CUSTOMER_REQUIRED = "يجب اختيار عميل";

    private final WebDriver driver;
    private final SalesModulePage documents;
    private final BranchProfileGuard guard = BranchProfileGuard.capture();
    private final WebDriverWait ready;

    public ConcreteBlockSystemPage(WebDriver driver) {
        this.driver = driver;
        documents = new SalesModulePage(driver);
        ready = new WebDriverWait(driver, Duration.ofSeconds(35));
        ready.ignoring(org.openqa.selenium.StaleElementReferenceException.class);
    }

    public boolean storedFlag() {
        guard.verify(driver);
        return Boolean.TRUE.equals(
                VueComponentAccess.execute(
                        driver,
                        "return erpVue.root().$store.getters['app/currentBranch'].enableBlockSystem===true;"));
    }

    public Map<String, Object> branchForm() {
        var profile = BranchProfiles.selected().orElseThrow();
        var page = new BranchSettingsPage(driver, profile.expected());
        page.openForm();
        return page.formValues();
    }

    public boolean branchCheckboxVisible() {
        return displayed(flagLocator());
    }

    public boolean branchCheckboxChecked() {
        var boxes =
                driver.findElements(
                        By.xpath(
                                "//*[self::label or self::legend][normalize-space()='"
                                        + FLAG_LABEL
                                        + "']/following::input[@type='checkbox'][1]"));
        if (boxes.stream().filter(WebElement::isDisplayed).anyMatch(WebElement::isSelected))
            return true;
        return Boolean.TRUE.equals(branchForm().get("enableBlockSystem"));
    }

    /** Only read another visible QA branch. Never switch the active fixture session. */
    public String disabledConcretePeer(String requiredId) {
        guard.verify(driver);
        Object result =
                VueComponentAccess.executeAsync(
                        driver,
                        """
                const [required,done]=arguments, store=erpVue.root().$store;
                const active=store.getters['app/currentBranch'].id;
                const peers=Object.values(store.getters['app/branches'] ?? {}).filter(b=>
                  b?.id && b.id!==active && (!required || b.id===required)
                  && /^QA-BUS-[a-f0-9]{16}$/.test(b.arabicName) && b.englishName===b.arabicName);
                (async()=>{
                  for(const peer of peers){
                    const raw=await store.dispatch('app/get',{url:'Branches',id:peer.id});
                    const b=raw?.data||raw;
                    if(b?.id!==peer.id || b.arabicName!==peer.arabicName ||
                       b.englishName!==peer.englishName) throw Error();
                    if(!b.isMaster && b.activityType==='Concrete' && b.enableBlockSystem===false)
                      return done(b.id);
                  }
                  done(null);
                })().catch(()=>done(false));
                """,
                        requiredId);
        guard.verify(driver);
        if (Boolean.FALSE.equals(result)) throw new AssertionError("Cannot verify QA branch");
        return (String) result;
    }

    public void openExchangePicker(boolean underReview) {
        documents.slButton(EXCHANGE_BUTTON);
        String heading = underReview ? "اسم الصنف" : "اسم المشروع";
        ready.until(
                d ->
                        d.findElements(By.cssSelector(".modal.show thead th")).stream()
                                .filter(WebElement::isDisplayed)
                                .map(WebElement::getText)
                                .map(DisplayedTableRow::title)
                                .anyMatch(heading::equals));
    }

    public void waitPickerClosed() {
        ready.until(d -> !displayed(By.cssSelector(".modal.show")));
    }

    public WebElement exchangeRow(String code) {
        return ready.until(
                d -> {
                    var matches =
                            d.findElements(By.cssSelector(".modal.show tbody tr")).stream()
                                    .filter(WebElement::isDisplayed)
                                    .filter(
                                            row ->
                                                    !row.findElements(
                                                                    By.cssSelector(
                                                                            "input[type=checkbox]"))
                                                            .isEmpty())
                                    .filter(
                                            row ->
                                                    code.equals(
                                                            DisplayedTableRow.values(row)
                                                                    .get("الكود")))
                                    .toList();
                    if (matches.size() > 1)
                        throw new AssertionError("Duplicate exchange code " + code);
                    return matches.isEmpty() ? null : matches.getFirst();
                });
    }

    public void openInvoice() {
        openDocument("concrete-sales-invoice/new");
    }

    public void openUnderReview() {
        openDocument("concrete-under-review/new");
    }

    public void openExchange() {
        openDocument("exchange-order/new");
    }

    public SalesModulePage documents() {
        return documents;
    }

    public boolean buttonVisible(String text) {
        return displayed(By.xpath("//button[normalize-space()='" + text + "']"));
    }

    public boolean fieldVisible(String labelText) {
        return displayed(By.cssSelector("[label-text='" + labelText + "']"))
                || displayed(
                        By.xpath(
                                "//*[self::label or self::legend][normalize-space()='"
                                        + labelText
                                        + "']"));
    }

    public void saveExchange() {
        documents.slSave(false);
    }

    public String visibleAlert() {
        ready.until(
                d ->
                        d
                                        .findElements(
                                                By.cssSelector(
                                                        ".swal2-popup, .swal2-html-container, .swal2-title"))
                                        .stream()
                                        .anyMatch(WebElement::isDisplayed)
                                || !documents.slSaves().isEmpty());
        return driver
                .findElements(By.cssSelector(".swal2-popup, .swal2-html-container, .swal2-title"))
                .stream()
                .filter(WebElement::isDisplayed)
                .map(WebElement::getText)
                .reduce("", (left, right) -> left + " " + right)
                .trim();
    }

    private void openDocument(String route) {
        guard.verify(driver);
        documents.slOpen(route);
        driver.navigate().refresh();
        documents.slFormReady();
        BranchProfiles.selected()
                .orElseThrow()
                .verify(BranchProfileReader.capture(driver, Duration.ofSeconds(30)));
    }

    private By flagLocator() {
        return By.xpath("//*[self::label or self::legend][normalize-space()='" + FLAG_LABEL + "']");
    }

    private boolean displayed(By locator) {
        List<WebElement> found = driver.findElements(locator);
        return found.stream().anyMatch(WebElement::isDisplayed);
    }
}
