/* شرح الملف: يقرأ شاشة العقود وحقول خصم المقاولات من المصدر المنشور دون اختراع محددات غير ظاهرة. */
package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.System_Modules.Login.Invoice.SalesModulePage;
import Plugin_ERP.Util.VueComponentAccess;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Current Cloud contracts form exposes contractTypes عقود/بنود إضافية and has no payment type.
 * Construction sales invoices show خصم ضمان الأعمال; advance-payment discount appears only when
 * enableAdvancePayments is on and tax is NetBased. Native list conversion routes to pos-invoice,
 * which is /invoice/new.
 */
public final class ConstructionContractPage {
    private final WebDriver driver;
    private final SalesModulePage sales;
    private final WebDriverWait ready;

    public ConstructionContractPage(WebDriver driver) {
        this.driver = driver;
        this.sales = new SalesModulePage(driver);
        this.ready = new WebDriverWait(driver, Duration.ofSeconds(30));
    }

    public void openNewContract() {
        sales.slOpen("contracts/new");
        sales.slFormReady();
    }

    public List<String> headings() {
        return driver.findElements(By.cssSelector("h4.content-header-title")).stream()
                .filter(WebElement::isDisplayed)
                .map(WebElement::getText)
                .filter(text -> !text.isBlank())
                .toList();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> contractForm() {
        return (Map<String, Object>)
                VueComponentAccess.execute(
                        driver,
                        """
                        const q=[erpVue.root()];
                        while(q.length){
                          const vm=q.shift();
                          q.push(...(erpVue.children(vm)||[]));
                          if(vm.transactionType==='Contract'&&Array.isArray(vm.contractTypes)&&vm.selectedItem)
                            return JSON.parse(JSON.stringify({
                              transactionType:vm.selectedItem.transactionType,
                              contractType:vm.selectedItem.contractType??null,
                              paymentType:vm.selectedItem.paymentType??null,
                              types:vm.contractTypes.map(type=>({
                                id:type.id,arabicName:type.arabicName,englishName:type.englishName
                              }))
                            }));
                        }
                        return null;
                        """);
    }

    public boolean paymentChoiceVisible() {
        return sales.slHasChoice("نوع السداد");
    }

    public boolean contractTypeChoiceVisible() {
        return sales.slHasChoice("نوع العقد");
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> constructionInvoiceFlags() {
        return (Map<String, Object>)
                VueComponentAccess.execute(
                        driver,
                        """
                        const branch=erpVue.root()?.$store?.getters['app/currentBranch']||{};
                        const doc=(()=>{const q=[erpVue.root()];while(q.length){const vm=q.shift();
                          q.push(...(erpVue.children(vm)||[]));
                          if(vm.$data?.selectedItem?.lines&&vm.$options.methods?.save)
                            return vm.$data.selectedItem;}return null;})();
                        return {
                          activityType:branch.activityType||null,
                          taxPolicy:branch.taxPolicy||null,
                          enableAdvancePayments:!!branch.enableAdvancePayments,
                          untaxableDiscountValue:doc?.untaxableDiscountValue??null,
                          ensureGoodWorksExecutionDiscountValue:doc?.ensureGoodWorksExecutionDiscountValue??null,
                          net:doc?.net??null,
                          totalTaxes:doc?.totalTaxes??null,
                          netBeforeTaxes:doc?.netBeforeTaxes??null
                        };
                        """);
    }

    public boolean guaranteeDiscountVisible() {
        return labeledNumberVisible("خصم ضمان الأعمال");
    }

    public boolean advancePaymentDiscountVisible() {
        return labeledNumberVisible("خصم الدفعات المقدمة");
    }

    public void enterGuaranteeDiscount(String value) {
        sales.slType(guaranteeDiscountInput(), value);
    }

    public void convertOwnedContract(Object contractId) {
        String id = ownedId(contractId);
        ready.until(
                        d ->
                                d.findElements(convertButton(id)).stream()
                                        .filter(WebElement::isDisplayed)
                                        .filter(WebElement::isEnabled)
                                        .findFirst()
                                        .orElse(null))
                .click();
        ready.until(d -> d.getCurrentUrl().contains("invoice/new"));
    }

    public boolean ownedContractDeleteEnabled(Object contractId) {
        String id = ownedId(contractId);
        return driver.findElements(deleteButton(id)).stream()
                .anyMatch(button -> button.isDisplayed() && button.isEnabled());
    }

    public void deleteOwnedContract(Object contractId) {
        String id = ownedId(contractId);
        ready.until(
                        d ->
                                d.findElements(deleteButton(id)).stream()
                                        .filter(WebElement::isDisplayed)
                                        .filter(WebElement::isEnabled)
                                        .findFirst()
                                        .orElse(null))
                .click();
        ready.until(
                        d ->
                                d.findElements(By.cssSelector("button.swal2-confirm")).stream()
                                        .filter(WebElement::isDisplayed)
                                        .filter(WebElement::isEnabled)
                                        .findFirst()
                                        .orElse(null))
                .click();
    }

    private boolean labeledNumberVisible(String label) {
        return driver.findElements(labelInput(label)).stream().anyMatch(WebElement::isDisplayed);
    }

    private By guaranteeDiscountInput() {
        return labelInput("خصم ضمان الأعمال");
    }

    private static String ownedId(Object contractId) {
        String id = String.valueOf(contractId);
        if (!id.matches("[A-Za-z0-9-]+"))
            throw new IllegalArgumentException("Invalid owned contract id");
        return id;
    }

    private static By convertButton(String id) {
        return By.cssSelector(
                "tr[id='mainTable__row_"
                        + id
                        + "'] button[data-action-type='edit']:has(svg.feather-repeat)");
    }

    private static By deleteButton(String id) {
        return By.cssSelector(
                "tr[id='mainTable__row_" + id + "'] button[data-action-type='delete']");
    }

    private static By labelInput(String label) {
        return By.xpath(
                "//span[normalize-space()='" + label + "']/following::input[@type='number'][1]");
    }
}
