/* شرح الملف: يقارن إعداد مخزن التجربة ورصيد حسابه بالحالة التي كان عليها قبل الاستخدام.
 * فائدته: يمنع إعادة استخدام مخزن تركت فيه حالة سابقة أثرًا ماليًا أو غيرت بياناته.
 */
package TestSupport;

import java.math.BigDecimal;
import java.util.*;

public final class WorkerStoreHealth {
    private WorkerStoreHealth() {}

    public static Map<String, Object> capture(
            Map<String, Object> store, Map<String, Object> account) {
        if (store == null
                || account == null
                || store.get("id") == null
                || account.get("id") == null
                || !Objects.equals(store.get("accountId"), account.get("id")))
            throw new IllegalStateException("Worker store/account identity is unavailable");
        var snapshot = new LinkedHashMap<String, Object>();
        for (String key : List.of("id", "arabicName", "englishName", "accountId")) {
            if (!store.containsKey(key) || store.get(key) == null)
                throw new IllegalStateException("Cannot verify worker store field: " + key);
            snapshot.put(key, store.get(key));
        }
        // Store details may be shared definitions without branchId. The provider verifies
        // exact branch membership and its guarded session separately on every use.
        if (store.get("branchId") != null) snapshot.put("branchId", store.get("branchId"));
        for (String key : List.of("prevDebit", "prevCredit", "currentDebit", "currentCredit")) {
            Object value = account.get(key);
            if (!(value instanceof Number || value instanceof String))
                throw new IllegalStateException(
                        "Cannot verify worker store account balance: " + key);
            try {
                snapshot.put(
                        "account." + key,
                        new BigDecimal(value.toString()).stripTrailingZeros().toPlainString());
            } catch (NumberFormatException failure) {
                throw new IllegalStateException(
                        "Invalid worker store account balance: " + key, failure);
            }
        }
        return Collections.unmodifiableMap(snapshot);
    }

    public static void verify(
            WorkerStoreJournal.Store expected,
            Map<String, Object> store,
            Map<String, Object> account) {
        if (!expected.id().equals(store == null ? null : store.get("id"))
                || !expected.name().equals(store.get("arabicName"))
                || !expected.name().equals(store.get("englishName")))
            throw new IllegalStateException("Worker store ownership changed");
        if (!expected.baseline().equals(capture(store, account)))
            throw new IllegalStateException(
                    "Worker store configuration or account balance changed; retain for recovery");
    }
}
