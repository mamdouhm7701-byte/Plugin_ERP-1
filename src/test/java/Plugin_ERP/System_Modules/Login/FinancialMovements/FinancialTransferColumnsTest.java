/* شرح الملف: يتأكد أن تكرار عناوين أطراف التحويل لا يخلط المصدر والوجهة، حتى عند تحويل بنك إلى بنك، ويرفض الجدول الناقص أو ترتيب الأعمدة المختلف. */
package Plugin_ERP.System_Modules.Login.FinancialMovements;

import org.testng.Assert;
import org.testng.annotations.*;

import java.util.*;

public final class FinancialTransferColumnsTest {
    private static final List<String> PARTIES = List.of("خزينة", "البنك", "العميل", "المورد");

    private List<String> headers() {
        var h = new ArrayList<>(List.of("الكود", "التاريخ"));
        h.addAll(PARTIES);
        h.addAll(PARTIES);
        h.addAll(List.of("رقم التحويل", "القيمة", "تم المراجعة", "الحالة", ""));
        return h;
    }

    private List<String> cells(int from, int to) {
        var v = new ArrayList<>(Collections.nCopies(15, ""));
        v.set(0, "1");
        v.set(1, "2026-11-02");
        v.set(2 + from, "source-owned");
        v.set(6 + to, "destination-owned");
        v.set(11, "100");
        return v;
    }

    @DataProvider
    public Object[][] partyPairs() {
        var rows = new ArrayList<Object[]>();
        for (int from = 0; from < 4; from++)
            for (int to = 0; to < 4; to++) rows.add(new Object[] {from, to});
        return rows.toArray(Object[][]::new);
    }

    @Test(dataProvider = "partyPairs")
    public void retainsBothPartyGroupsForEveryTypePair(int from, int to) {
        var row = FinancialTransferColumns.values(headers(), cells(from, to));
        for (int i = 0; i < 4; i++) {
            Assert.assertEquals(row.get("من " + PARTIES.get(i)), i == from ? "source-owned" : "");
            Assert.assertEquals(
                    row.get("إلى " + PARTIES.get(i)), i == to ? "destination-owned" : "");
        }
        Assert.assertEquals(row.get("القيمة"), "100");
        Assert.assertEquals(row.get("الكود"), "1");
    }

    @Test
    public void rejectsMissingReorderedAndExtraPartyGroups() {
        var incomplete = headers();
        incomplete.remove(9);
        Assert.expectThrows(
                AssertionError.class,
                () -> FinancialTransferColumns.values(incomplete, cells(0, 1)));
        var reordered = headers();
        Collections.swap(reordered, 7, 8);
        Assert.expectThrows(
                AssertionError.class,
                () -> FinancialTransferColumns.values(reordered, cells(0, 1)));
        var extra = headers();
        extra.set(12, "خزينة");
        Assert.expectThrows(
                AssertionError.class, () -> FinancialTransferColumns.values(extra, cells(0, 1)));
    }

    @Test
    public void stillRejectsDuplicateUnrelatedColumns() {
        var h = headers();
        h.set(12, "القيمة");
        Assert.expectThrows(
                AssertionError.class, () -> FinancialTransferColumns.values(h, cells(0, 1)));
    }
}
