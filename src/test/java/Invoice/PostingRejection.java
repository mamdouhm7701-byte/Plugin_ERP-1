package Invoice;

import Plugin_ERP.Util.VueComponentAccess;
import io.qameta.allure.Allure;
import java.math.BigDecimal;
import java.util.*;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;

/** ERP-1754. Compare the isolated branch journal and account movements across one rejection. */
final class PostingRejection {
    private PostingRejection() {}

    record Snapshot(Map<Object, Boolean> canceled, Map<Object, BigDecimal> balances) {}

    static Snapshot snapshot(SalesTestData data) {
        var rows = (List<?>) data.lookup("vouchers?pageNumber=1&pageSize=500").get("pageData");
        Assert.assertTrue(rows.size() < 500, "تعذّر التحقق من جميع القيود في صفحة واحدة");
        var states = new HashMap<Object, Boolean>();
        var balances = new HashMap<Object, BigDecimal>();
        for (Object row : rows) {
            var id = Objects.requireNonNull(((Map<?, ?>) row).get("id"));
            var voucher = data.lookup("Vouchers/" + id);
            Assert.assertEquals(voucher.get("id"), id);
            boolean canceled = (Boolean) voucher.get("isCanceled");
            Assert.assertNull(states.put(id, canceled));
            if (canceled) continue;
            for (Object entry : (List<?>) voucher.get("lines")) {
                var line = (Map<?, ?>) entry;
                var debit = new BigDecimal(Objects.toString(line.get("debit"), "0"));
                var credit = new BigDecimal(Objects.toString(line.get("credit"), "0"));
                balances.merge(
                        Objects.requireNonNull(line.get("accountId")),
                        debit.subtract(credit),
                        BigDecimal::add);
            }
        }
        balances.replaceAll((id, balance) -> balance.stripTrailingZeros());
        return new Snapshot(states, balances);
    }

    static void recordCost(Map<String, Object> saved) {
        var lines = (List<?>) saved.get("lines");
        Assert.assertEquals(lines.size(), 1);
        var line = (Map<?, ?>) lines.getFirst();
        var cost = new BigDecimal(Objects.requireNonNull(line.get("costPrice")).toString());
        Allure.step("إذن التصنيع " + saved.get("code") + " | تكلفة الوحدة قبل الطلب " + cost);
    }

    static boolean confirmed(WebDriver driver) {
        Object result =
                VueComponentAccess.execute(
                        driver, "return window.__reportPosting?.operations || []");
        if (!(result instanceof List<?> ops)
                || ops.size() != 1
                || !(ops.getFirst() instanceof Map<?, ?> op)
                || !"Posting/post".equals(op.get("url"))
                || !"rejected".equals(op.get("state"))
                || !(op.get("status") instanceof Number status)
                || status.intValue() != 400) return false;
        var detail = Objects.toString(op.get("detail"), "").strip().replaceAll("\\s+", " ");
        if (!detail.contains("لا توجد حركات ليتم ترحيلها")) return false;
        Allure.step("رفض الترحيل 400 — " + detail);
        return true;
    }
}
