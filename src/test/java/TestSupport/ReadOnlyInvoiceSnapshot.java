/* شرح الملف: يحفظ القيم الأساسية لفواتير الاستعراض ويرفض مشاركتها إذا تغير مبلغ أو صنف أو عميل أو تاريخ أو حالة ترحيل. */
package TestSupport;

import java.util.*;

public final class ReadOnlyInvoiceSnapshot {
    private final Map<Object, Map<String, Object>> invoices = new HashMap<>();

    public void verify(Object id, Map<String, Object> stored, Object dealerId) {
        if (stored == null
                || !Boolean.FALSE.equals(stored.get("isPosted"))
                || !dealerId.equals(stored.get("dealerId")))
            throw new AssertionError(
                    "dataset تلوّث: الفاتورة مفقودة أو مرحّلة أو تخص متعاملًا آخر");
        var fields = new LinkedHashMap<String, Object>();
        for (String field :
                List.of(
                        "dealerId",
                        "storeId",
                        "agentId",
                        "transactionDate",
                        "transactionType",
                        "paymentType",
                        "isPosted",
                        "paid",
                        "total",
                        "net",
                        "discountValue",
                        "totalTaxes",
                        "lines",
                        "payments",
                        "notes",
                        "referenceNumber")) fields.put(field, stored.get(field));
        // نسخة مستقلة حتى لو كانت الاستجابة محلية وتغيّرت في اختبار التحقق.
        Map<String, Object> snapshot = new org.json.JSONObject(fields).toMap();
        var original = invoices.putIfAbsent(id, snapshot);
        if (original != null && !original.equals(snapshot))
            throw new AssertionError("dataset تلوّث: تغيرت بيانات فاتورة الاستعراض " + id);
    }
}
