/* شرح الملف: خصم ضمان الأعمال على فاتورة مقاولات بضريبة على الصافي يبقي الضريبة ويخفض الصافي بالقيمة المدخلة، مع خصم المخزون مرة واحدة وزيادة رصيد العميل بالصافي بعد الخصم. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy;
import Plugin_ERP.BranchProfiles.BranchProfiles;
import Plugin_ERP.Models.InvoiceTotals;
import Plugin_ERP.System_Modules.Login.Coverage.ConstructionContractPage;
import TestSupport.DecimalAmountAssertions;
import io.qameta.allure.Story;
import java.math.BigDecimal;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class ConstructionContractGuaranteeDiscountTest extends ConstructionContractScenario {
    private static final String GUARANTEE = "10";

    @Test
    @Story("خصم ضمان الأعمال على الصافي يبقي الضريبة ويخفض الصافي بالقيمة المدخلة")
    public void netBasedGuaranteeDiscountKeepsVatAndReducesIndependentNet() {
        var profile = BranchProfiles.selected().orElseThrow();
        Assert.assertEquals(profile.expected().activityType(), ActivityType.CONSTRUCTION);
        Assert.assertEquals(
                profile.expected().taxPolicy(),
                TaxPolicy.NET_BASED,
                "حفظ خصم ضمان الأعمال مؤهل حاليًا على الضريبة على الصافي فقط");
        item =
                data.fixture(
                        "construction-guarantee-save-item",
                        "Items",
                        TestSupport.PolicyItemRecipe.create(data.itemValues(), "100", false));
        allowedItems.add(item.id());
        customer = data.customer();
        agent = data.agent();
        var customerBefore = data.read(customer);
        endpoint = SALES;
        page.slOpen("invoice/new");
        page.slFormReady();
        page.slCapture(marker, data.store(1).id(), item.id(), endpoint);
        page.slChoose("المخزن", data.store(1).name());
        page.slChoose("نوع السداد", "آجل");
        page.slChoose("العميل", customer.name());
        page.slChoose("مندوب", agent.name());
        page.slNotes(marker);
        add(item, "picker");
        page.slQuantity(item.name(), "1");
        var undiscounted = expected("1");
        page.slWaitNet(undiscounted.getNet().toPlainString());
        new ConstructionContractPage(driver).enterGuaranteeDiscount(GUARANTEE);
        var expectedNet = undiscounted.getNet().subtract(new BigDecimal(GUARANTEE));
        page.slWaitNet(expectedNet.toPlainString());
        var draft = new ConstructionContractPage(driver).constructionInvoiceFlags();
        DecimalAmountAssertions.amount(draft.get("untaxableDiscountValue"), GUARANTEE);
        DecimalAmountAssertions.amount(
                draft.get("netBeforeTaxes"), undiscounted.getBeforeTax().toPlainString());
        DecimalAmountAssertions.amount(
                draft.get("totalTaxes"), undiscounted.getTax().toPlainString());
        DecimalAmountAssertions.amount(draft.get("net"), expectedNet.toPlainString());
        var invoice = saveOwned(adjusted(undiscounted, expectedNet));
        Map<String, Object> stored = data.read(invoice);
        DecimalAmountAssertions.amount(stored.get("untaxableDiscountValue"), GUARANTEE);
        DecimalAmountAssertions.amount(
                stored.get("netBeforeTaxes"), undiscounted.getBeforeTax().toPlainString());
        DecimalAmountAssertions.amount(
                stored.get("totalTaxes"), undiscounted.getTax().toPlainString());
        DecimalAmountAssertions.amount(stored.get("net"), expectedNet.toPlainString());
        sameNumber(data.balance(item, 1), "999");
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(30))
                .until(
                        d ->
                                customerBalance(data.read(customer))
                                                .subtract(customerBalance(customerBefore))
                                                .compareTo(expectedNet)
                                        == 0);
    }

    private static InvoiceTotals adjusted(InvoiceTotals undiscounted, BigDecimal expectedNet) {
        var totals = new InvoiceTotals();
        totals.setBeforeTax(undiscounted.getBeforeTax());
        totals.setTax(undiscounted.getTax());
        totals.setNet(expectedNet);
        return totals;
    }
}
