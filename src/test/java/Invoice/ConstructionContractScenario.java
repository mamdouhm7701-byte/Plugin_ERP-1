/* شرح الملف: تجهيز عقد مملوك للتجربة وحفظه وتحويله والتحقق من الكميات والمبالغ المتبقية؛ تستخدمه حالات العقود دون تكرار خطواتها. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.BranchProfiles.BranchProfiles;
import Plugin_ERP.Business.Calculator.*;
import Plugin_ERP.Models.DiscountType;
import io.qameta.allure.Allure;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

abstract class ConstructionContractScenario extends SalesScenarioTest {
    protected static final String CONTRACT = "ItemTransactions-Contract";
    protected static final String SALES = "ItemTransactions-Sales";
    protected String endpoint;

    protected static void assertLine(
            Map<String, Object> document, SalesTestData.Record record, String quantity) {
        var matches =
                ((List<?>) document.get("lines"))
                        .stream()
                                .map(value -> (Map<?, ?>) value)
                                .filter(line -> record.id().equals(line.get("itemId")))
                                .toList();
        Assert.assertEquals(matches.size(), 1, "Exactly one owned line must survive conversion");
        sameNumber(matches.getFirst().get("quantity"), quantity);
    }

    protected void openContract() {
        endpoint = CONTRACT;
        page.slOpen("contracts/new");
        page.slFormReady();
        page.slCapture(marker, data.store(1).id(), item.id(), endpoint);
        page.slChoose("المخزن", data.store(1).name());
        page.slChoose("العميل", customer.name());
        page.slChoose("مندوب", agent.name());
        page.slChoose("نوع العقد", "عقود");
        page.slNotes(marker);
    }

    protected SalesTestData.Record bill(
            SalesTestData.Record contract, String available, String quantity, String stage) {
        marker = "QA-SL-" + stage + "-" + UUID.randomUUID().toString().substring(0, 12);
        endpoint = SALES;
        page.slOpen(
                "invoice/new?sourceTransactionId="
                        + contract.id()
                        + "&sourceTransactionType=Contract");
        page.slFormReady();
        new WebDriverWait(driver, Duration.ofSeconds(35))
                .until(
                        d ->
                                contract.id().equals(page.slDocument().get("sourceTransactionId"))
                                        && page.slDocument().get("lines") instanceof List<?> lines
                                        && lines.size() == 1);
        var loaded = page.slDocument();
        Assert.assertEquals(loaded.get("dealerId"), customer.id());
        Assert.assertEquals(loaded.get("storeId"), data.store(1).id());
        Assert.assertEquals(loaded.get("agentId"), agent.id());
        Assert.assertEquals(loaded.get("paymentType"), "Credit");
        var line = (Map<?, ?>) ((List<?>) loaded.get("lines")).getFirst();
        Assert.assertEquals(line.get("itemId"), item.id());
        sameNumber(line.get("quantity"), available);
        page.slCapture(marker, data.store(1).id(), item.id(), endpoint);
        page.slNotes(marker);
        page.slQuantity(item.name(), quantity);
        var invoice = saveOwned(expected(quantity));
        var stored = data.read(invoice);
        Assert.assertEquals(stored.get("sourceTransactionId"), contract.id());
        Assert.assertEquals(stored.get("sourceTransactionType"), "Contract");
        Assert.assertEquals(stored.get("dealerId"), customer.id());
        Assert.assertEquals(stored.get("storeId"), data.store(1).id());
        var savedLine = (Map<?, ?>) ((List<?>) stored.get("lines")).getFirst();
        Assert.assertEquals(savedLine.get("itemId"), item.id());
        sameNumber(savedLine.get("quantity"), quantity);
        return invoice;
    }

    protected void assertRemaining(SalesTestData.Record contract, String quantity) {
        page.slOpen(
                "invoice/new?sourceTransactionId="
                        + contract.id()
                        + "&sourceTransactionType=Contract");
        page.slFormReady();
        Allure.addAttachment("Owned contract conversion URL", driver.getCurrentUrl());
        new WebDriverWait(driver, Duration.ofSeconds(35))
                .until(
                        d ->
                                contract.id().equals(page.slDocument().get("sourceTransactionId"))
                                        && customer.id().equals(page.slDocument().get("dealerId"))
                                        && agent.id().equals(page.slDocument().get("agentId")));
        var source = page.slDocument();
        Allure.addAttachment(
                "Owned contract native remaining-quantity view",
                "application/json",
                new org.json.JSONObject(
                                Map.of(
                                        "contract",
                                        data.read(contract),
                                        "sourceForm",
                                        source,
                                        "expectedRemaining",
                                        quantity))
                        .toString(2),
                ".json");
        var lines =
                ((List<?>) source.get("lines"))
                        .stream()
                                .map(value -> (Map<?, ?>) value)
                                .filter(line -> item.id().equals(line.get("itemId")))
                                .toList();
        if (new BigDecimal(quantity).signum() == 0)
            Assert.assertTrue(
                    lines.isEmpty(), "A fully billed owned line must not remain available");
        else {
            Assert.assertEquals(lines.size(), 1);
            sameNumber(lines.getFirst().get("quantity"), quantity);
        }
    }

    protected Plugin_ERP.Models.InvoiceTotals expected(String quantity) {
        return expected(List.of(invoiceLine("owned-contract", quantity, "100")));
    }

    protected static PolicyInvoiceLine invoiceLine(String key, String quantity, String price) {
        return new PolicyInvoiceLine(
                key,
                new BigDecimal(quantity),
                new BigDecimal(price),
                BigDecimal.ZERO,
                DiscountType.VALUE,
                false);
    }

    protected Plugin_ERP.Models.InvoiceTotals expected(List<PolicyInvoiceLine> lines) {
        return BranchInvoiceCalculator.calculate(
                lines,
                BranchProfiles.selected().orElseThrow().expected().taxPolicy(),
                2,
                BranchInvoiceCalculator.TaxRounding.INVOICE);
    }

    protected SalesTestData.Record saveOwned(Plugin_ERP.Models.InvoiceTotals expected) {
        page.slWaitNet(expected.getNet().toPlainString());
        new WebDriverWait(driver, Duration.ofSeconds(30)).until(d -> !page.slSaveDisabled());
        page.slSave(false);
        new WebDriverWait(driver, Duration.ofSeconds(45))
                .until(
                        d -> {
                            data.rememberAttempts(page.slAttempts(), page.slSaves(), marker);
                            return !page.slSaves().isEmpty();
                        });
        page.slSettled();
        var record = capture().getLast();
        var stored = data.read(record);
        TestSupport.DecimalAmountAssertions.amount(
                stored.get("netBeforeTaxes"), expected.getBeforeTax().toPlainString());
        TestSupport.DecimalAmountAssertions.amount(
                stored.get("totalTaxes"), expected.getTax().toPlainString());
        TestSupport.DecimalAmountAssertions.amount(
                stored.get("net"), expected.getNet().toPlainString());
        Allure.addAttachment(
                "Owned activity saved document",
                "application/json",
                new org.json.JSONObject(
                                Map.of(
                                        "endpoint",
                                        endpoint,
                                        "sent",
                                        record.values(),
                                        "stored",
                                        stored))
                        .toString(2),
                ".json");
        page.slDismiss();
        return record;
    }

    @Override
    protected List<SalesTestData.Record> capture() {
        return ActivityDocumentCapture.collect(data, page, marker, endpoint);
    }

    protected SalesTestData.Record createOwnedContract(String quantity) {
        return createOwnedContract(quantity, "عقود");
    }

    protected SalesTestData.Record createOwnedContract(String quantity, String contractType) {
        Assert.assertEquals(
                BranchProfiles.selected().orElseThrow().expected().activityType(),
                ActivityType.CONSTRUCTION);
        if (item == null) {
            item =
                    data.fixture(
                            "contract-lifecycle-item",
                            "Items",
                            TestSupport.PolicyItemRecipe.create(data.itemValues(), "100", false));
            allowedItems.add(item.id());
        }
        customer = data.customer();
        agent = data.agent();
        openContract();
        page.slChoose("نوع العقد", contractType);
        add(item, "picker");
        page.slQuantity(item.name(), quantity);
        return saveOwned(expected(quantity));
    }

    protected SalesTestData.Record saveOwnedSalesInvoice(String quantity) {
        marker = "QA-SL-SALE-" + UUID.randomUUID().toString().substring(0, 12);
        endpoint = SALES;
        var customerBefore = data.read(customer);
        page.slOpen("invoice/new");
        page.slFormReady();
        page.slCapture(marker, data.store(1).id(), item.id(), endpoint);
        page.slChoose("المخزن", data.store(1).name());
        page.slChoose("نوع السداد", "آجل");
        page.slChoose("العميل", customer.name());
        page.slChoose("مندوب", agent.name());
        page.slNotes(marker);
        add(item, "picker");
        page.slQuantity(item.name(), quantity);
        var invoice = saveOwned(expected(quantity));
        sameNumber(
                data.balance(item, 1),
                new BigDecimal("1000").subtract(new BigDecimal(quantity)).toPlainString());
        var expectedNet = expected(quantity).getNet();
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(
                        d ->
                                customerBalance(data.read(customer))
                                                .subtract(customerBalance(customerBefore))
                                                .compareTo(expectedNet)
                                        == 0);
        return invoice;
    }
}
