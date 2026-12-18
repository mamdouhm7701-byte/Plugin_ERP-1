/* شرح الملف: يثبت مطابقة صفوف إحصائيات الخرسانة للشهر والاسم دون خلط صف أجنبي. */
package Plugin_ERP.System_Modules.Login.Coverage;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class ConcreteDashboardRowsTest {
    @Test
    public void currentMonthSumsOnlyMatchingOwnedQuantity() {
        var rows =
                List.of(
                        Map.of("month", 12, "quantity", 4),
                        Map.of("month", "2026-12", "quantity", 1),
                        Map.of("month", 11, "quantity", 9));
        Assert.assertEquals(
                ConcreteDashboardRows.monthQuantity(rows, 12).compareTo(new BigDecimal("5")), 0);
    }

    @Test
    public void namedRowRequiresTheOwnedArabicName() {
        var rows =
                List.of(
                        Map.of("arabicName", "QA-owned", "totalQuantity", 1),
                        Map.of("arabicName", "foreign", "totalQuantity", 8));
        Assert.assertEquals(ConcreteDashboardRows.named(rows, "QA-owned").get("totalQuantity"), 1);
        Assert.assertNull(ConcreteDashboardRows.named(rows, "missing"));
        Assert.assertFalse(ConcreteDashboardRows.containsName(rows, "missing"));
    }
}
