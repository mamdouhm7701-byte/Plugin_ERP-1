/* شرح الملف: خطوات حفظ مستند البيع والتحقق من العلاقات والمدفوعات.
 */
package Invoice;

import Plugin_ERP.System_Modules.Login.Invoice.*;
import io.qameta.allure.Allure;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

final class SalesPersistenceChecks {
    private final SalesScenarioTest owner;

    SalesPersistenceChecks(SalesScenarioTest owner) {
        this.owner = owner;
    }

    Map<String, Object> awaitStock(BigDecimal expected, String reason) {
        var actual = new java.util.concurrent.atomic.AtomicReference<BigDecimal>();
        try {
            return new WebDriverWait(owner.caseDriver(), Duration.ofSeconds(30))
                    .until(
                            d -> {
                                var stored = owner.data.read(owner.item);
                                actual.set(owner.stockBalance(stored, 1));
                                return actual.get().compareTo(expected) == 0 ? stored : null;
                            });
        } catch (TimeoutException failure) {
            Allure.addAttachment(
                    "Owned stock evidence",
                    "application/json",
                    new org.json.JSONObject(
                                    SalesTestData.fields(
                                            "reason",
                                            reason,
                                            "expected",
                                            expected,
                                            "actual",
                                            actual.get(),
                                            "document",
                                            owner.page.slDocument()))
                            .toString(),
                    ".json");
            throw new AssertionError(
                    reason + ": expected " + expected + ", actual " + actual.get(), failure);
        }
    }

    static boolean rejected(org.json.JSONObject state, int priorSaves) {
        var errors = state.optJSONArray("errors");
        if (state.optInt("pending", -1) != 0
                || state.optInt("saved", -1) != priorSaves
                || errors == null
                || errors.isEmpty()) return false;
        var last = errors.optString(errors.length() - 1);
        try {
            var reasons = new org.json.JSONObject(last).optJSONArray("errors");
            return reasons != null
                    && !reasons.isEmpty()
                    && reasons.optJSONObject(0) != null
                    && !reasons.getJSONObject(0).optString("code").isBlank();
        } catch (org.json.JSONException unknownResponse) {
            return false;
        }
    }

    SalesTestData.Record save(boolean print) {
        return save(print, owner.data.store(1).id());
    }

    SalesTestData.Record save(boolean print, Object expectedStoreId) {
        if (!owner.data.store(1).id().equals(expectedStoreId))
            Assert.assertEquals(
                    expectedStoreId,
                    owner.data.store(2).id(),
                    "Saved document must use an owned scenario store");
        Map<String, Object> before = owner.page.slDocument();
        if (owner.paymentType.equals("Cash")
                && owner.kind() != SalesDocumentKind.QUOTATION
                && ((List<?>) before.get("payments")).isEmpty())
            owner.page.slAddOtherPayment(owner.payment.name(), owner.page.slTotals().get("الصافي"));
        int count = owner.page.slSaves().size();
        var previousErrors = owner.page.slSaveErrors();
        owner.page.slSave(print);
        var feedback = new java.util.concurrent.atomic.AtomicReference<String>();
        try {
            new WebDriverWait(owner.caseDriver(), Duration.ofSeconds(45))
                    .until(
                            d -> {
                                var attempts = owner.page.slAttempts();
                                var saves = owner.page.slSaves();
                                owner.data.rememberAttempts(attempts, saves, owner.marker);
                                if (saves.size() > count) return true;
                                String status = owner.page.slSaveFeedback();
                                var state = new org.json.JSONObject(status);
                                if (!state.getJSONArray("messages").isEmpty()) feedback.set(status);
                                if (previousErrors.equals("[]")
                                        && !attempts.isEmpty()
                                        && rejected(state, count)) {
                                    throw new AssertionError(
                                            "Owned sales save rejected: " + status);
                                }
                                return false;
                            });
        } catch (TimeoutException e) {
            throw new AssertionError(
                    "Sales document was not saved: "
                            + (feedback.get() == null
                                    ? owner.page.slSaveFeedback()
                                    : feedback.get()),
                    e);
        }
        owner.page.slSettled();
        var records = owner.capture();
        var record = records.get(records.size() - 1);
        Assert.assertEquals(
                record.endpoint(),
                owner.kind().endpoint,
                "Saved document must match the current journey step");
        Map<String, Object> stored = owner.data.read(record);
        Allure.addAttachment(
                "Saved sales document",
                "application/json",
                new org.json.JSONObject(
                                SalesTestData.fields("sent", record.values(), "stored", stored))
                        .toString(),
                ".json");
        Assert.assertNotNull(stored);
        Assert.assertEquals(stored.get("notes"), record.name(), "مطابقة الملاحظات");
        Assert.assertEquals(stored.get("storeId"), expectedStoreId, "مطابقة المخزن");
        Assert.assertEquals(stored.get("dealerId"), owner.customer.id(), "مطابقة العميل أو المورد");
        Assert.assertEquals(stored.get("agentId"), owner.agent.id(), "مطابقة المندوب");
        Assert.assertTrue(
                owner.kind().type.equalsIgnoreCase(stored.get("transactionType").toString()),
                "التحقق من نوع الحركة");
        List<Map<String, Object>> lines = (List<Map<String, Object>>) stored.get("lines");
        Assert.assertFalse(lines.isEmpty());
        Assert.assertTrue(
                lines.stream().allMatch(l -> owner.allowedItems.contains(l.get("itemId"))),
                "Saved document contains an item outside this test");
        if (owner.paymentType.equals("Cash") && owner.kind() != SalesDocumentKind.QUOTATION) {
            var payments = (List<Map<String, Object>>) stored.get("payments");
            Assert.assertFalse(payments.isEmpty());
            Assert.assertTrue(
                    payments.stream()
                            .allMatch(
                                    p -> owner.payment.id().equals(p.get("otherPaymentMethodId"))),
                    "Unexpected payment method on owned document");
            Assert.assertEquals(
                    payments.stream()
                            .map(p -> owner.number(p.get("value")))
                            .reduce(BigDecimal.ZERO, BigDecimal::add)
                            .compareTo(owner.number(stored.get("net"))),
                    0,
                    "مطابقة الصافي");
        }
        if (print)
            owner.page.slVerifyPrintedReport(
                    owner.mainWindow,
                    owner.item.name(),
                    () -> owner.printContentAssertions.accept(stored));
        else owner.page.slDismiss();
        return record;
    }
}
