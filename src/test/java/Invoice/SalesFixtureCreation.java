/* شرح الملف: إنشاء سجل تجهيز واحد مع تسجيل محاولته قبل الإرسال، والاحتفاظ به للاسترجاع إذا ضاعت النتيجة.
 * فائدته: يفصل شكل إنشاء البيانات عن إدارة الحالة وتنظيفها، دون إعادة طلب قد يكون حُفظ بالفعل.
 */
package Invoice;

import static Invoice.SalesFixtureEndpoints.*;
import static Invoice.SalesTestData.fields;

import Invoice.SalesFixtureApi.ApiFailure;
import Invoice.SalesTestData.Record;
import java.util.*;

final class SalesFixtureCreation {
    private final SalesTestData data;
    private final List<Record> created;
    private final Map<String, Record> fixtures;
    private final List<Map<String, Object>> uncertainDocuments;
    private final String suffix;

    SalesFixtureCreation(
            SalesTestData data,
            List<Record> created,
            Map<String, Record> fixtures,
            List<Map<String, Object>> uncertainDocuments,
            String suffix) {
        this.data = data;
        this.created = created;
        this.fixtures = fixtures;
        this.uncertainDocuments = uncertainDocuments;
        this.suffix = suffix;
    }

    Record create(String key, String endpoint, Map<String, Object> values) {

        if (fixtures.containsKey(key)) return fixtures.get(key);
        String name = key.startsWith(data.prefix) ? key : data.prefix + key + "-" + suffix;
        boolean invoice = TestSupport.InvoiceCreationGuard.invoice(endpoint);
        if (invoice) {
            for (var pending : new ArrayList<>(uncertainDocuments)) {
                if (endpoint.equals(pending.get("endpoint"))
                        && name.equals(pending.get("name"))
                        && TestSupport.InvoiceCreationGuard.manages(pending)) {
                    var adopted = data.resolveInvoiceAttempt(pending);
                    if (Boolean.TRUE.equals(adopted.get("resolvedAbsent")))
                        throw new AssertionError(
                                "Invoice create is RESOLVED_ABSENT; creation will not be retried in"
                                        + " this case");
                    var storedValues = (Map<String, Object>) pending.get("values");
                    var record = new Record(endpoint, adopted.get("id"), name, storedValues);
                    fixtures.put(key, record);
                    uncertainDocuments.remove(pending);
                    data.journalAttempts();
                    return record;
                }
            }
            TestSupport.InvoiceCreationGuard.reference(endpoint, suffix, key, values);
        }
        values.put("arabicName", name);
        values.put("englishName", name);
        values.put("notes", MOVEMENTS.contains(endpoint) ? name : "Owned Sales test fixture");
        Map<String, Object> attempt =
                MASTERS.contains(endpoint)
                        ? data.rememberFixtureAttempt(endpoint, name, values)
                        : MOVEMENTS.contains(endpoint)
                                ? data.rememberSeedAttempt(endpoint, name, values)
                                : null;
        Map<String, Object> response;
        try {
            response =
                    invoice
                            ? new TestSupport.InvoiceCreationGuard()
                                    .create(
                                            attempt,
                                            () -> data.call("create", endpoint, values),
                                            () -> data.findInvoiceByReference(attempt),
                                            stored ->
                                                    data.trackCreatedInvoice(
                                                            endpoint,
                                                            stored.get("id"),
                                                            name,
                                                            stored),
                                            data::journalAttempts)
                            : data.call("create", endpoint, values);
        } catch (ApiFailure | org.openqa.selenium.TimeoutException failure) {
            if (attempt != null && failure instanceof org.openqa.selenium.TimeoutException) {
                attempt.put("creationTimedOut", true);
                data.journalAttempts();
            }
            // Retain a partial commit for cleanup; the original creation still fails.
            if (endpoint.equals("Items"))
                try {
                    data.recoverAttemptedItems(
                            List.of(fields("endpoint", endpoint, "values", values)));
                } catch (RuntimeException | AssertionError recovery) {
                    failure.addSuppressed(recovery);
                }
            throw failure;
        }
        Object id = response.get("id");
        if (id == null) throw new AssertionError("Fixture API did not return an ID: " + endpoint);
        Record record = new Record(endpoint, id, name, values);
        if (invoice) data.trackCreatedInvoice(endpoint, id, name, values);
        else {
            created.add(record);
            data.journal();
        }
        if (attempt != null) {
            uncertainDocuments.remove(attempt);
            data.journalAttempts();
        }
        fixtures.put(key, record);
        return record;
    }
}
