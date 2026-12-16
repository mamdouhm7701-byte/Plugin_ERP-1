/* شرح الملف: يطابق صفوف إحصائيات الخرسانة مع الحقول التي يقرأها المصدر: الشهر والكمية والسائق والصنف والمشروع. */
package Plugin_ERP.System_Modules.Login.Coverage;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class ConcreteDashboardRows {
    private ConcreteDashboardRows() {}

    public static BigDecimal monthQuantity(List<?> rows, int month) {
        BigDecimal total = BigDecimal.ZERO;
        for (Object row : rows) {
            if (!(row instanceof Map<?, ?> item) || item.get("quantity") == null) continue;
            if (month(item.get("month")) == month)
                total = total.add(new BigDecimal(item.get("quantity").toString()));
        }
        return total;
    }

    public static Map<?, ?> named(List<?> rows, String arabicName) {
        Map<?, ?> found = null;
        for (Object row : rows) {
            if (!(row instanceof Map<?, ?> item)) continue;
            if (!arabicName.equals(String.valueOf(item.get("arabicName")))) continue;
            if (found != null) throw new IllegalStateException("Duplicate concrete dashboard row");
            found = item;
        }
        return found;
    }

    public static boolean containsName(List<?> rows, String arabicName) {
        return named(rows, arabicName) != null;
    }

    private static int month(Object value) {
        if (value == null) return -1;
        String text = value.toString();
        if (text.length() >= 7 && text.charAt(4) == '-') text = text.substring(5, 7);
        return Integer.parseInt(text.replaceFirst("^0", ""));
    }
}
