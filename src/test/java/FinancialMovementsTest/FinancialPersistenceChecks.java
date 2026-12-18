/* شرح الملف: خطوات حفظ الحركة المالية ومطابقة المتعامل والحساب وطباعتها.
 */
package FinancialMovementsTest;

import Plugin_ERP.System_Modules.Login.FinancialMovements.*;
import io.qameta.allure.*;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;
import org.testng.Assert;
import org.testng.annotations.*;

final class FinancialPersistenceChecks {
    static boolean hasHijriReceiptDate(String text, java.time.LocalDate date) {
        var expected =
                java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ROOT)
                        .format(java.time.chrono.HijrahDate.from(date));
        return text.lines().map(String::strip).anyMatch(expected::equals);
    }

    private final FinancialScenarioTest owner;

    FinancialPersistenceChecks(FinancialScenarioTest owner) {
        this.owner = owner;
    }

    FinancialTestData.Record persist(boolean print, String amount) {
        if (!owner.page.hasSaveStarted()) {
            if (print) owner.page.saveAndPrintMovement();
            else owner.page.saveMovement();
        }
        try {
            new WebDriverWait(owner.caseDriver(), Duration.ofSeconds(30))
                    .until(
                            d -> {
                                owner.data.rememberAttempts(
                                        owner.page.capturedAttempts(), owner.marker);
                                return !owner.page.capturedSaves().isEmpty();
                            });
        } catch (TimeoutException e) {
            throw new AssertionError(
                    "Movement save did not complete. Validation: "
                            + owner.page.validationMessages(),
                    e);
        }
        List<FinancialTestData.Record> saves = owner.capture();
        FinancialTestData.Record record = saves.get(saves.size() - 1);
        Map<String, Object> stored = owner.data.read(record);
        Assert.assertNotNull(stored, "Movement was not persisted");
        owner.page.identifyMovement(owner.marker, stored.get("code"));
        Assert.assertEquals(stored.get("notes"), owner.expectedNotes, "مطابقة الملاحظات");
        Assert.assertEquals(
                new BigDecimal(stored.get("value").toString()).compareTo(new BigDecimal(amount)),
                0,
                "Persisted amount differs");
        try {
            owner.assertOwnedRelationships(stored);
        } catch (AssertionError mismatch) {
            var requests = new ArrayList<Map<String, Object>>();
            for (var attempt : owner.page.capturedAttempts()) {
                if (!(attempt.get("values") instanceof Map<?, ?> values)) continue;
                var safe = new LinkedHashMap<String, Object>();
                safe.put("endpoint", attempt.get("endpoint"));
                for (String field : List.of("agentId", "dealerId", "value", "notes"))
                    safe.put(field, values.get(field));
                requests.add(safe);
            }
            var persisted = new LinkedHashMap<String, Object>();
            for (String field : List.of("id", "code", "agentId", "dealerId", "value", "notes"))
                persisted.put(field, stored.get(field));
            Allure.addAttachment(
                    "دليل اختلاف روابط السند: الطلب المرسل والسجل المحفوظ",
                    "application/json",
                    new org.json.JSONObject(Map.of("requests", requests, "saved", persisted))
                            .toString(),
                    ".json");
            throw mismatch;
        }
        if (owner.allocationInvoice != null) {
            Object allocations =
                    stored.get(
                            owner.kind().discount()
                                    ? "discountTransactionAllocations"
                                    : "financialTransactionAllocations");
            Assert.assertTrue(
                    allocations instanceof List<?> rows && rows.size() == 1,
                    "Expected one owned invoice allocation");
            Map<?, ?> allocated = (Map<?, ?>) ((List<?>) allocations).get(0);
            Assert.assertEquals(allocated.get("itemTransactionId"), owner.allocationInvoice.id());
            Object allocatedAmount =
                    allocated.get(owner.kind().discount() ? "allocatedValue" : "value");
            Assert.assertNotNull(
                    allocatedAmount, "Persisted allocation amount missing: " + allocated);
            Assert.assertEquals(
                    new BigDecimal(allocatedAmount.toString()).compareTo(new BigDecimal(amount)),
                    0);
        }
        if (print) {
            String report =
                    Plugin_ERP.Bots.WaitActions.awaitSecondaryTab(
                            owner.caseDriver(), owner.mainWindow, Duration.ofSeconds(30));
            owner.caseDriver().switchTo().window(report);
            try {
                owner.page.awaitReport();
                owner.page.AssertTextInReport(owner.marker);
                owner.page.AssertNumberInReport(amount);
                var date =
                        java.time.LocalDate.parse(
                                stored.get("transactionDate").toString().substring(0, 10));
                if (owner.kind() == FinancialMovementKind.RECEIPT
                        && hasHijriReceiptDate(
                                owner.caseDriver().findElement(By.tagName("body")).getText(),
                                date)) {
                    Allure.step("مطابقة التاريخ الهجري المطبوع مع تاريخ سند القبض المحفوظ " + date);
                } else {
                    owner.page.AssertDateInReport(
                            date.format(
                                    java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
                }
                if (owner.party != null) owner.page.AssertTextInReport(owner.party.name());
                if (owner.kind() == FinancialMovementKind.TRANSFER) {
                    owner.page.AssertTextInReport(owner.data.party(owner.fromType, 1).name());
                    owner.page.AssertTextInReport(owner.data.party(owner.toType, 2).name());
                } else if (!owner.kind().discount()) {
                    owner.page.AssertTextInReport("اخري");
                    owner.page.AssertTextInReport(owner.data.bank(1).name());
                }
            } catch (RuntimeException | AssertionError failure) {
                owner.page.attachReportEvidence();
                throw failure;
            } finally {
                owner.caseDriver().close();
                owner.caseDriver().switchTo().window(owner.mainWindow);
            }
        }
        owner.page.waitForList();
        FinancialListAssertions.verify(owner, amount);
        return record;
    }

    void assertOwnedRelationships(Map<String, Object> stored) {
        if (owner.kind() == FinancialMovementKind.TRANSFER) {
            Assert.assertEquals(stored.get("fromType"), owner.fromType);
            Assert.assertEquals(stored.get("toType"), owner.toType);
            Assert.assertEquals(
                    stored.get("from" + owner.fromType + "Id"),
                    owner.data.party(owner.fromType, 1).id());
            Assert.assertEquals(
                    stored.get("to" + owner.toType + "Id"), owner.data.party(owner.toType, 2).id());
        } else if (owner.kind() == FinancialMovementKind.EXPENSE
                || owner.kind() == FinancialMovementKind.INCOME) {
            String key =
                    owner.directAccountMode
                            ? "accountId"
                            : owner.kind() == FinancialMovementKind.EXPENSE
                                    ? "expenseId"
                                    : "incomeId";
            Assert.assertEquals(
                    stored.get(key), owner.party.id(), "Movement must use its own account/type");
        } else {
            Assert.assertEquals(
                    stored.get("dealerId"), owner.party.id(), "Movement must use its own dealer");
            Assert.assertEquals(
                    stored.get("agentId"),
                    owner.data
                            .agent(
                                    owner.kind() == FinancialMovementKind.PAYMENT
                                            || owner.kind()
                                                    == FinancialMovementKind.SUPPLIER_DISCOUNT)
                            .id(),
                    "مطابقة المندوب");
        }
        if (!owner.kind().discount() && owner.kind() != FinancialMovementKind.TRANSFER) {
            Assert.assertEquals(stored.get("paymentMethodId"), owner.data.payment().id());
            Assert.assertEquals(stored.get("bankId"), owner.data.bank(1).id(), "مطابقة البنك");
        }
    }
}
