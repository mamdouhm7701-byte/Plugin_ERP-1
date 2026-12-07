/* شرح الملف: تنفيذ رحلة تمر بأكثر من مستند مع مراجعة الربط بينها، ضمن المبيعات.
 */
package Invoice;

import Plugin_ERP.System_Modules.Login.Invoice.SalesModulePage;
import TestSupport.WorkflowEntity;
import io.qameta.allure.Allure;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

public final class SalesWorkflow implements AutoCloseable {
    public record Document(
            Object id, String code, String note, String endpoint, Map<String, Object> values) {}

    private final SalesTestData data;
    private final SalesModulePage page;
    private final WebDriverWait wait;
    private final WorkflowEntity item, store, customer, agent;
    private String marker;
    private final String prefix;
    private final WebDriver driver;
    private TestSupport.SalesTaxProfile salesTax;

    public String net(String beforeTax) {
        return salesTax.net(beforeTax);
    }

    private SalesDocumentKind kind = SalesDocumentKind.INVOICE;

    public SalesWorkflow(
            WebDriver driver,
            WorkflowEntity item,
            WorkflowEntity store,
            WorkflowEntity customer,
            WorkflowEntity agent) {
        this(driver, item, store, customer, agent, "QA-SL-");
    }

    public SalesWorkflow(
            WebDriver driver,
            WorkflowEntity item,
            WorkflowEntity store,
            WorkflowEntity customer,
            WorkflowEntity agent,
            String prefix) {
        this.prefix = prefix;
        this.driver = driver;
        this.item = item;
        this.store = store;
        this.customer = customer;
        this.agent = agent;
        data =
                new SalesTestData(
                        driver, UUID.randomUUID().toString().substring(0, 12), "sales", prefix);
        data.beginScenario();
        page = new SalesModulePage(driver);
        wait = new WebDriverWait(driver, Duration.ofSeconds(45));
    }

    public Document sell(String quantity) {
        return sell(quantity, null);
    }

    public Document sell(String quantity, java.time.LocalDate date) {
        return create(SalesDocumentKind.INVOICE, quantity, date);
    }

    public Document quote(String quantity) {
        return create(SalesDocumentKind.QUOTATION, quantity, null);
    }

    public Document order(String quantity) {
        return create(SalesDocumentKind.ORDER, quantity, null);
    }

    private Document create(
            SalesDocumentKind requested, String quantity, java.time.LocalDate date) {
        prepare(requested, quantity, date);
        var document = save(quantity, null);
        if (date != null)
            Assert.assertTrue(
                    readOwned(document)
                            .get("transactionDate")
                            .toString()
                            .startsWith(date.toString()),
                    "Saved sale must retain its requested historical creation date");
        return document;
    }

    private void prepare(SalesDocumentKind requested, String quantity, java.time.LocalDate date) {
        capture();
        kind = requested;
        page.slOpen(kind.route + "/new");
        page.slFormReady();
        beginCapture();
        page.slChoose("المخزن", store.name());
        if (kind != SalesDocumentKind.QUOTATION) page.slChoose("نوع السداد", "آجل");
        page.slChoose("العميل", customer.name());
        page.slChoose("مندوب", agent.name());
        if (page.slHasChoice("قوائم الأسعار") && !page.slChoiceEmpty("قوائم الأسعار"))
            page.slClearChoice("قوائم الأسعار");
        salesTax = TestSupport.SalesTaxProfile.capture(driver);
        page.slNotes(marker);
        if (date != null
                && !new Plugin_ERP.Util.AppDatePicker(driver).selectField("date", date.toString()))
            throw new org.testng.SkipException(
                    "Native sales creation date is unavailable; no forced date mutation");
        page.slAddPicker(item.name());
        page.slQuantity(item.name(), quantity);
        page.slSetLine(item.name(), "السعر", "100");
        page.slWaitNet(
                net(new BigDecimal(quantity).multiply(new BigDecimal("100")).toPlainString()));
        if (date != null)
            Assert.assertEquals(
                    new Plugin_ERP.Util.AppDatePicker(driver).fieldValue("date"),
                    date.toString(),
                    "Native sale draft must retain its requested date after line entry");
    }

    /** Explicit negative-stock rejection using the same native draft and durable capture owner. */
    public Map<String, Object> rejectSale(String quantity) {
        prepare(SalesDocumentKind.INVOICE, quantity, null);
        var before = data.documentIdentities();
        var evidence = new java.util.LinkedHashMap<String, Object>();
        evidence.put("attemptedQuantity", quantity);
        try {
            boolean disabled = page.slSaveDisabled();
            evidence.put("saveDisabled", disabled);
            if (!disabled) page.slSave(false);
            wait.until(
                    d -> {
                        capture();
                        return !page.slSaves().isEmpty()
                                || page.slSaveDisabled()
                                || !page.slSaveErrors().equals("[]")
                                || d
                                        .findElements(
                                                org.openqa.selenium.By.cssSelector(
                                                        "form [aria-invalid='true'],form input:invalid,.invalid-feedback,.text-danger,.swal2-icon-error"))
                                        .stream()
                                        .anyMatch(org.openqa.selenium.WebElement::isDisplayed);
                    });
            page.slSettled();
        } finally {
            capture();
            evidence.put("capturedSaves", page.slSaves());
            evidence.put("saveErrors", page.slSaveErrors());
        }
        boolean rejected = page.slSaves().isEmpty();
        evidence.put("rejected", rejected);
        if (rejected) data.verifyNoNewDocuments(before);
        return evidence;
    }

    public Document returnPart(Document source, String quantity) {
        capture();
        kind = SalesDocumentKind.RETURN;
        page.slLinkedReturn(source.id(), item.name());
        beginCapture();
        salesTax = TestSupport.SalesTaxProfile.capture(driver);
        page.slNotes(marker);
        Assert.assertEquals(page.slDocument().get("sourceTransactionId"), source.id());
        page.slQuantity(item.name(), quantity);
        page.slWaitNet(
                net(new BigDecimal(quantity).multiply(new BigDecimal("100")).toPlainString()));
        return save(quantity, source.id());
    }

    public Document freeReturn(String quantity) {
        capture();
        kind = SalesDocumentKind.RETURN;
        page.slOpen(kind.route + "/new");
        page.slFormReady();
        beginCapture();
        page.slChoose("المخزن", store.name());
        page.slChoose("نوع السداد", "آجل");
        page.slChoose("العميل", customer.name());
        page.slChoose("مندوب", agent.name());
        salesTax = TestSupport.SalesTaxProfile.capture(driver);
        page.slNotes(marker);
        page.slAddPicker(item.name());
        page.slQuantity(item.name(), quantity);
        page.slSetLine(item.name(), "السعر", "100");
        page.slWaitNet(
                net(new BigDecimal(quantity).multiply(new BigDecimal("100")).toPlainString()));
        return save(quantity, null);
    }

    public Map<String, Object> readOwned(Document document) {
        var record =
                new SalesTestData.Record(
                        document.endpoint(), document.id(), document.note(), document.values());
        var stored = data.read(record);
        Assert.assertTrue(
                stored != null && data.owns(record, stored), "Refusing unrelated sales readback");
        return stored;
    }

    private void beginCapture() {
        marker = prefix + "E2E-" + UUID.randomUUID().toString().substring(0, 12);
        page.slCapture(marker, store.id(), item.id(), kind.endpoint);
    }

    @SuppressWarnings("unchecked")
    private Document save(String quantity, Object sourceId) {
        page.slSave(false);
        wait.until(
                d -> {
                    capture();
                    return !page.slSaves().isEmpty();
                });
        page.slSettled();
        capture();
        var saved = page.slSaves().get(page.slSaves().size() - 1);
        var values = (Map<String, Object>) saved.get("values");
        var record = new SalesTestData.Record(kind.endpoint, saved.get("id"), marker, values);
        var stored = data.read(record);
        Assert.assertNotNull(stored);
        Assert.assertEquals(stored.get("dealerId"), customer.id(), "مطابقة العميل أو المورد");
        Assert.assertEquals(stored.get("agentId"), agent.id(), "مطابقة المندوب");
        Assert.assertEquals(stored.get("storeId"), store.id(), "مطابقة المخزن");
        Assert.assertEquals(stored.get("notes"), marker, "مطابقة الملاحظات");
        var lines = (List<Map<String, Object>>) stored.get("lines");
        Assert.assertEquals(lines.size(), 1);
        Assert.assertEquals(lines.get(0).get("itemId"), item.id(), "مطابقة الصنف");
        same(lines.get(0).get("quantity"), new BigDecimal(quantity));
        TestSupport.DecimalAmountAssertions.matchesExpected(
                stored.get("net"),
                new BigDecimal(
                        net(
                                new BigDecimal(quantity)
                                        .multiply(new BigDecimal("100"))
                                        .toPlainString())));
        if (sourceId != null) Assert.assertEquals(stored.get("sourceTransactionId"), sourceId);
        Allure.addAttachment(
                "Supply chain sales document",
                "application/json",
                new org.json.JSONObject(stored).toString(),
                ".json");
        page.slDismiss();
        return new Document(
                record.id(), String.valueOf(stored.get("code")), marker, kind.endpoint, values);
    }

    @SuppressWarnings("unchecked")
    public void capture() {
        if (marker == null || !marker.equals(page.slCaptureMarker())) return;
        data.rememberAttempts(page.slAttempts(), page.slSaves(), marker);
        for (var saved : page.slSaves()) {
            Assert.assertEquals(saved.get("endpoint"), kind.endpoint);
            data.track(
                    kind.endpoint,
                    saved.get("id"),
                    marker,
                    (Map<String, Object>) saved.get("values"));
        }
    }

    private static void same(Object actual, BigDecimal expected) {
        Assert.assertNotNull(actual);
        Assert.assertEquals(new BigDecimal(actual.toString()).compareTo(expected), 0);
    }

    @Override
    public void close() {
        capture();
        data.close();
    }
}
