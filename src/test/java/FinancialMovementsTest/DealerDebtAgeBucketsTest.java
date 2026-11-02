/* شرح الملف: يراجع تقسيم الأيام إلى فئات العمر دون الرجوع لأرقام التقرير، مع تمييز تقسيم المورد عن العميل ورفض دين تاريخُه بعد تاريخ التقرير في هذه الحسبة. */
package FinancialMovementsTest;

import org.testng.Assert;
import org.testng.annotations.*;

import java.time.LocalDate;

public final class DealerDebtAgeBucketsTest {
    @DataProvider
    public Object[][] edges() {
        return new Object[][] {
            {0, "من1_30", "من1_30"}, {29, "من1_30", "من1_30"},
            {30, "من30_60", "من30_45"}, {31, "من30_60", "من30_45"},
            {44, "من30_60", "من30_45"}, {45, "من30_60", "من45_60"},
            {46, "من30_60", "من45_60"}, {59, "من30_60", "من45_60"},
            {60, "من60_90", "من60_90"}, {61, "من60_90", "من60_90"},
            {89, "من60_90", "من60_90"}, {90, "من90_120", "من90_120"},
            {91, "من90_120", "من90_120"}, {119, "من90_120", "من90_120"},
            {120, "من120+السابق", "من120+السابق"}, {121, "من120+السابق", "من120+السابق"}
        };
    }

    @Test(dataProvider = "edges")
    public void independentAgeSelectsOneKnownColumn(int days, String customer, String supplier) {
        LocalDate date = LocalDate.of(2026, 1, 10);
        Assert.assertEquals(
                DealerDebtAgeBuckets.column(false, date, date.plusDays(days)), customer);
        Assert.assertEquals(DealerDebtAgeBuckets.column(true, date, date.plusDays(days)), supplier);
        Assert.assertTrue(DealerDebtAgeBuckets.columns(false).contains(customer));
        Assert.assertTrue(DealerDebtAgeBuckets.columns(true).contains(supplier));
    }

    @Test
    public void futureSourceIsRejectedAndSupplierHasItsExtraBucket() {
        LocalDate date = LocalDate.of(2026, 1, 10);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> DealerDebtAgeBuckets.column(false, date, date.minusDays(1)));
        Assert.assertEquals(DealerDebtAgeBuckets.columns(false).size(), 5);
        Assert.assertEquals(DealerDebtAgeBuckets.columns(true).size(), 6);
    }
}
