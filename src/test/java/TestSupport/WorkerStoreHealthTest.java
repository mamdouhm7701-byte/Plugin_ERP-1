/* شرح الملف: يفحص مطابقة هوية المخزن ورصيد حسابه، ويرفض الرصيد المفقود أو غير المفهوم بدل اعتباره صفرًا. */
package TestSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class WorkerStoreHealthTest {
    @Test(
            description =
                    "PERF-STORE-001-M17: تعريف المخزن دون حقل الفرع يظل قابلًا للفحص مع تحقق الربط"
                            + " عند المزود")
    public void storeDefinitionMayOmitBranchWhileAccountAndIdentityRemainRequired() {
        var value = store();
        value.remove("branchId");
        var expected =
                new WorkerStoreJournal.Store(
                        "store",
                        "QA-SL-store",
                        Map.of("accountId", "account"),
                        WorkerStoreHealth.capture(value, account()));
        WorkerStoreHealth.verify(expected, value, account());
        value.put("branchId", "unexpected-branch");
        Assert.expectThrows(
                IllegalStateException.class,
                () -> WorkerStoreHealth.verify(expected, value, account()));
    }

    private Map<String, Object> store() {
        return new LinkedHashMap<>(
                Map.of(
                        "id",
                        "store",
                        "arabicName",
                        "QA-SL-store",
                        "englishName",
                        "QA-SL-store",
                        "accountId",
                        "account",
                        "branchId",
                        "branch"));
    }

    private Map<String, Object> account() {
        return new LinkedHashMap<>(
                Map.of(
                        "id",
                        "account",
                        "currentDebit",
                        0,
                        "currentCredit",
                        "0.00",
                        "prevDebit",
                        0,
                        "prevCredit",
                        0));
    }

    @Test(description = "PERF-STORE-001-M17: اختلاف تمثيل الصفر لا يعد اختلافًا في الرصيد")
    public void numericallyEqualBalanceFormatsMatch() {
        var row = account();
        var expected =
                new WorkerStoreJournal.Store(
                        "store",
                        "QA-SL-store",
                        Map.of("accountId", "account"),
                        WorkerStoreHealth.capture(store(), row));
        row.put("currentDebit", "0.000");
        WorkerStoreHealth.verify(expected, store(), row);
    }

    @DataProvider
    public Object[][] invalidBalances() {
        return new Object[][] {
            {"currentDebit", null},
            {"currentCredit", "unknown"},
            {"prevDebit", "NaN"},
            {"prevCredit", List.of()}
        };
    }

    @Test(
            dataProvider = "invalidBalances",
            description = "PERF-STORE-001-M17: الرصيد غير المتاح أو غير المفهوم يمنع المشاركة")
    public void unavailableOrUnparseableBalancesAreNotAssumedZero(String key, Object value) {
        var row = account();
        row.put(key, value);
        Assert.expectThrows(
                IllegalStateException.class, () -> WorkerStoreHealth.capture(store(), row));
    }

    @Test(
            description =
                    "PERF-STORE-001-M15/M17: تغيير الحساب أو الرصيد أو اسم المخزن يمنع إعادة"
                            + " الاستخدام")
    public void balanceAccountAndOwnershipChangesAreRejected() {
        var expected =
                new WorkerStoreJournal.Store(
                        "store",
                        "QA-SL-store",
                        Map.of("accountId", "account"),
                        WorkerStoreHealth.capture(store(), account()));
        var changed = account();
        changed.put("currentDebit", "0.01");
        Assert.expectThrows(
                IllegalStateException.class,
                () -> WorkerStoreHealth.verify(expected, store(), changed));
        var other = store();
        other.put("accountId", "foreign-account");
        Assert.expectThrows(
                IllegalStateException.class,
                () -> WorkerStoreHealth.verify(expected, other, account()));
        other.put("arabicName", "foreign-store");
        Assert.expectThrows(
                IllegalStateException.class,
                () -> WorkerStoreHealth.verify(expected, other, account()));
    }
}
