/* شرح الملف: اختبار سلامة تجهيز الخطوات المشتركة للحالات ثم تنظيف بياناتها، ضمن الحركات المالية.
 */
package FinancialMovementsTest;

import Plugin_ERP.System_Modules.Login.FinancialMovements.*;
import Plugin_ERP.Tests.LoginTest.BaseTest;
import io.qameta.allure.*;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;
import org.testng.Assert;
import org.testng.annotations.*;

public abstract class FinancialScenarioTest extends BaseTest {
    final org.openqa.selenium.WebDriver caseDriver() {
        return driver;
    }

    protected abstract FinancialMovementKind kind();

    protected abstract FinancialMovementPage movementPage();

    protected FinancialTestData data;
    protected FinancialMovementPage page;
    protected String marker, mainWindow;
    String expectedNotes;
    private final List<FinancialTestData> pending = new ArrayList<>();
    FinancialTestData.Record party;
    String fromType = "Safe", toType = "Bank";
    boolean directAccountMode;

    @BeforeMethod(alwaysRun = true)
    public void newFinancialScenario() {
        requirePreparedSession();
        marker = "QA-FM-" + UUID.randomUUID().toString().substring(0, 12);
        expectedNotes = marker;
        if (data == null) {
            data = new FinancialTestData(driver);
            pending.add(data);
        }
        data.beginScenario();
        page = movementPage();
        mainWindow = driver.getWindowHandle();
        party = null;
        fromType = "Safe";
        toType = "Bank";
        allocationInvoice = null;
    }

    void prepare(boolean accountMode) {
        prepare(accountMode, null);
    }

    private void prepare(boolean accountMode, String omitted) {
        directAccountMode = accountMode;
        boolean needsParty = !"party".equals(omitted);
        boolean needsPaymentFixture =
                !"payment".equals(omitted) && !"paymentOption".equals(omitted);
        switch (kind()) {
            case RECEIPT, CUSTOMER_DISCOUNT -> {
                if (needsParty) party = data.customer(1);
                data.agent(false);
            }
            case PAYMENT, SUPPLIER_DISCOUNT -> {
                if (needsParty) party = data.supplier(1);
                data.agent(true);
            }
            case EXPENSE -> {
                if (needsParty)
                    party = accountMode ? data.account("expense-direct") : data.expense();
            }
            case INCOME -> {
                if (needsParty) party = accountMode ? data.account("income-direct") : data.income();
            }
            case TRANSFER -> {
                data.party(fromType, 1);
                data.party(toType, 2);
            }
        }
        if (needsPaymentFixture && !kind().discount() && kind() != FinancialMovementKind.TRANSFER)
            data.payment();
        openNewMovement();
        if (accountMode) page.movementType("Accounts");
    }

    private void openNewMovement() {
        page.openList(kind().route);
        page.openNew();
        page.captureSaves(marker);
    }

    void fill(String amount, boolean accountMode, boolean tax) {
        fill(amount, accountMode, tax, null);
    }

    void fill(String amount, boolean accountMode, boolean tax, String omitted) {
        if (kind() == FinancialMovementKind.TRANSFER) {
            page.transferParty(1, fromType, data.party(fromType, 1).name());
            if ("toParty".equals(omitted)) page.selectTransferType(2, toType);
            else page.transferParty(2, toType, data.party(toType, 2).name());
        } else {
            if (!"party".equals(omitted))
                page.choose(accountMode ? "رقم الحساب" : kind().partyLabel, party.name());
            if (kind() == FinancialMovementKind.RECEIPT
                    || kind() == FinancialMovementKind.PAYMENT
                    || kind().discount())
                page.choose(
                        "مندوب",
                        data.agent(
                                        kind() == FinancialMovementKind.PAYMENT
                                                || kind()
                                                        == FinancialMovementKind.SUPPLIER_DISCOUNT)
                                .name());
            if (!kind().discount() && !"payment".equals(omitted)) {
                if ("paymentOption".equals(omitted)) page.choose("طريقة الدفع", "اخري");
                else page.payment(data.payment().name());
            }
        }
        page.amount(amount);
        page.notes(expectedNotes);
        if (kind() == FinancialMovementKind.EXPENSE) page.taxable(tax);
    }

    @SuppressWarnings("unchecked")
    List<FinancialTestData.Record> capture() {
        List<FinancialTestData.Record> out = new ArrayList<>();
        if (page == null || !marker.equals(page.captureMarker())) return out;
        data.rememberAttempts(page.capturedAttempts(), marker);
        for (Map<String, Object> saved : page.capturedSaves()) {
            Map<String, Object> values = (Map<String, Object>) saved.get("values");
            String endpoint = (String) saved.get("endpoint");
            Assert.assertEquals(endpoint, kind().endpoint, "Unexpected financial endpoint");
            Object id = saved.get("id");
            String note = (String) values.get("notes");
            Assert.assertTrue(note.startsWith(marker), "Refuse to track an unrelated movement");
            data.track(endpoint, id, note, values);
            out.add(new FinancialTestData.Record(endpoint, id, note, values));
        }
        return out;
    }

    FinancialTestData.Record persist(boolean print, String amount) {
        return new FinancialPersistenceChecks(this).persist(print, amount);
    }

    void assertOwnedRelationships(Map<String, Object> stored) {
        new FinancialPersistenceChecks(this).assertOwnedRelationships(stored);
    }

    protected void create(
            boolean print, boolean allocation, boolean tax, boolean accountMode, String amount) {
        prepare(accountMode);
        fill(amount, accountMode, tax);
        if (tax || kind().discount()) assertTaxIdentity();
        if (allocation) allocateOwnInvoice(amount);
        persist(print, amount);
    }

    protected void edit(boolean print, boolean tax) {
        edit(print, tax, false);
    }

    protected void edit(boolean print, boolean tax, boolean accountMode) {
        prepare(accountMode);
        fill("100", accountMode, tax);
        FinancialTestData.Record saved = persist(false, "100");
        if (kind() == FinancialMovementKind.TRANSFER) {
            data.bank(1);
            data.safe(2);
            page.openList(kind().route);
        }
        page.editOwned(marker);
        page.captureSaves(marker);
        page.amount("200.25");
        expectedNotes = marker + "-updated";
        page.notes(expectedNotes);
        if (kind() == FinancialMovementKind.TRANSFER) {
            fromType = "Bank";
            toType = "Safe";
            page.transferParty(1, fromType, data.bank(1).name());
            page.transferParty(2, toType, data.safe(2).name());
        }
        persist(print, "200.25");
        TestSupport.DecimalAmountAssertions.amount(data.read(saved).get("value"), "200.25");
    }

    protected void deleteOwn() {
        prepare(false);
        fill("100", false, false);
        FinancialTestData.Record saved = persist(false, "100");
        page.requestDeleteOwned(marker);
        page.confirmDelete(true);
        page.waitForRemoval(marker);
        Assert.assertNull(data.read(saved), "Deleted movement still returned by API");
    }

    protected void transfer(String from, String to, boolean print) {
        fromType = from;
        toType = to;
        create(print, false, false, false, "100.25");
    }

    protected void invalid(String field) {
        prepare(false, field);
        fill("100", false, false, field);
        switch (field) {
            case "value" -> page.amount("0");
            case "negative" -> page.amount("-1");
            case "party", "payment", "paymentOption" -> {}
            case "date" -> page.outsideFiscalYear();
            case "sameParty" -> page.transferParty(2, fromType, data.party(fromType, 1).name());
            case "toParty" -> {}
            default -> throw new IllegalArgumentException(field);
        }
        page.saveMovement();
        new WebDriverWait(driver, Duration.ofSeconds(15))
                .ignoring(StaleElementReferenceException.class)
                .until(
                        d ->
                                !page.validationMessages().isEmpty()
                                        || !page.capturedSaves().isEmpty());
        page.awaitSavesSettled();
        capture();
        Assert.assertTrue(page.capturedSaves().isEmpty(), "Invalid movement was saved: " + field);
        Assert.assertTrue(page.isFormPresent(), "Invalid submission unexpectedly left the form");
        Assert.assertTrue(
                page.validationFor(field, kind().partyLabel),
                "Expected validation for " + field + ": " + page.validationMessages());
    }

    FinancialTestData.Record allocationInvoice;

    protected void allocateOwnInvoice(String amount) {
        allocationInvoice =
                data.invoice(
                        kind() == FinancialMovementKind.PAYMENT
                                || kind() == FinancialMovementKind.SUPPLIER_DISCOUNT,
                        new BigDecimal(amount));
        Map<String, Object> invoice = data.read(allocationInvoice);
        Assert.assertNotNull(invoice, "Owned allocation invoice missing");
        page.allocate(invoice.get("code").toString(), amount);
    }

    protected void assertTaxIdentity() {
        BigDecimal[] v = page.taxValues();
        Assert.assertTrue(
                v[0].add(v[1]).subtract(v[2]).abs().compareTo(new BigDecimal("0.01")) <= 0,
                "Net + tax must equal total");
        Assert.assertTrue(v[1].signum() >= 0, "Tax cannot be negative");
        Assert.assertTrue(
                v[0].multiply(new BigDecimal("0.15"))
                                .subtract(v[1])
                                .abs()
                                .compareTo(new BigDecimal("0.01"))
                        <= 0,
                "Tax must equal 15% of the net amount for the taxable fixture");
    }

    @Story("إغلاق نموذج حركة مالية دون حفظ")
    public void FM_CloseNewWithoutSaving() {
        openNewMovement();
        page.notes(expectedNotes);
        page.closeWithoutSaving();
        Assert.assertFalse(page.hasRow(marker));
    }

    @Story("إلغاء تعديل حركة مملوكة للاختبار")
    public void FM_CancelEditWithoutSaving() {
        prepare(false);
        fill("100", false, false);
        FinancialTestData.Record saved = persist(false, "100");
        page.editOwned(marker);
        page.amount("250");
        page.notes(marker + "-UNSAVED");
        page.closeWithoutSaving();
        Map<String, Object> stored = data.read(saved);
        Assert.assertEquals(stored.get("notes"), marker, "مطابقة الملاحظات");
        Assert.assertEquals(
                new BigDecimal(stored.get("value").toString()).compareTo(new BigDecimal("100")), 0);
    }

    @Story("إلغاء حذف حركة مملوكة للاختبار")
    public void FM_CancelDelete() {
        prepare(false);
        fill("100", false, false);
        FinancialTestData.Record saved = persist(false, "100");
        page.requestDeleteOwned(marker);
        page.confirmDelete(false);
        Assert.assertNotNull(data.read(saved));
        Assert.assertTrue(page.hasRow(marker));
    }

    @Story("رفض قيمة مالية سالبة")
    public void FM_RejectNegativeAmount() {
        invalid("negative");
    }

    @Story("رفض القيمة صفر")
    public void FM_RejectZeroAmount() {
        invalid("value");
    }

    @Story("بنية قائمة الحركات وسجل الاختبار")
    public void FM_ListStructure() {
        prepare(false);
        fill("100", false, false);
        persist(false, "100");
        Assert.assertTrue(page.hasListHeaders());
        page.waitForRow(marker);
    }

    @Story("تصدير قائمة الحركات PDF صالح")
    public void FM_ExportPdf() {
        export("pdf");
    }

    @Story("تصدير قائمة الحركات Excel صالح")
    public void FM_ExportExcel() {
        export("excel");
    }

    void export(String format) {
        prepare(false);
        fill("100", false, false);
        var saved = persist(false, "100");
        page.waitForRow(marker);
        FinancialExportAssertions.assertExportDownloaded(
                driver,
                () -> page.export(format),
                format,
                data.read(saved).get("code").toString(),
                party == null ? data.party(fromType, 1).name() : party.name(),
                new BigDecimal("100"));
    }

    @AfterMethod(alwaysRun = true)
    public void cleanFinancialScenario() {
        if (driver == null) return;
        for (String handle : new ArrayList<>(driver.getWindowHandles()))
            if (!handle.equals(mainWindow)) {
                driver.switchTo().window(handle);
                driver.close();
            }
        driver.switchTo().window(mainWindow);
        if (data != null) {
            if (page != null && marker.equals(page.captureMarker())) {
                data.rememberAttempts(page.capturedAttempts(), marker);
                page.awaitSavesSettled();
            }
            capture();
            if (page != null && marker.equals(page.captureMarker()))
                io.qameta.allure.Allure.addAttachment(
                        "Financial case requests",
                        "application/json",
                        new org.json.JSONArray(page.capturedAttempts()).toString(),
                        ".json");
        }
    }

    @AfterClass(alwaysRun = true)
    public void retryFinancialCleanup() {
        List<String> errors = new ArrayList<>();
        try {
            cleanFinancialScenario();
        } catch (AssertionError | RuntimeException e) {
            errors.add(e.toString());
        }
        for (var context : new ArrayList<>(pending))
            try {
                context.close();
                pending.remove(context);
                if (data == context) data = null;
            } catch (AssertionError | RuntimeException e) {
                errors.add(e.toString());
            }
        if (!errors.isEmpty()) throw new AssertionError(String.join("; ", errors));
    }
}
