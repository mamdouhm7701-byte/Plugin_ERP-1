/* شرح الملف: قراءة رصيد الصنف في مخزن التجربة المحدد، والفشل إذا لم تُعد البيانات هذا المخزن بدل افتراض رصيد صفر. */
package TestSupport;

import java.util.*;
import java.util.function.Supplier;

public final class FixtureStockBalance {
    private FixtureStockBalance() {}

    public static Object read(Map<String, Object> item, Supplier<Object> storeId) {
        List<?> stores = (List<?>) item.get("stores");
        if (stores.isEmpty()) throw new AssertionError("Owned store balance missing");
        Object expectedStoreId = storeId.get();
        for (Object value : stores) {
            Map<?, ?> row = (Map<?, ?>) value;
            if (expectedStoreId.equals(row.get("storeId"))) return row.get("currentBalance");
        }
        throw new AssertionError("Owned store balance missing");
    }
}
