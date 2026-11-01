/* شرح الملف: يراجع حساب أيام التعيين وفبراير والسنة الكبيسة، ويثبت أساس 365 والنسبة من الأساسي دون نسخ أرقام التطبيق. */
package Plugin_ERP.Business.HumanResources;

import java.math.*;
import java.time.*;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public final class HrSalaryExpectationTest {
    @Test
    public void partialJanuaryUsesAnnualRateNotDivisionBy31() {
        int days =
                HrSalaryExpectation.eligibleDays(
                        YearMonth.of(2026, 1), LocalDate.of(2026, 1, 15), true);
        Assert.assertEquals(days, 17);
        Assert.assertEquals(
                HrSalaryExpectation.finalAmount(
                        HrSalaryExpectation.forDays(new BigDecimal("3000"), days)),
                new BigDecimal("1676.71"));
        Assert.assertEquals(
                HrSalaryExpectation.finalAmount(
                        HrSalaryExpectation.percentageForDays(
                                new BigDecimal("3000"), new BigDecimal("10"), days)),
                new BigDecimal("167.67"));
    }

    @Test
    public void calendarControlsDaysButDailyDenominatorStays365() {
        Assert.assertEquals(
                HrSalaryExpectation.eligibleDays(
                        YearMonth.of(2026, 2), LocalDate.of(2025, 1, 1), true),
                28);
        Assert.assertEquals(
                HrSalaryExpectation.eligibleDays(
                        YearMonth.of(2028, 2), LocalDate.of(2025, 1, 1), true),
                29);
        Assert.assertEquals(
                HrSalaryExpectation.dailyBasic(new BigDecimal("3000")),
                new BigDecimal("98.6301369863013698630137"));
    }

    @Test
    public void futureHireHasNoSalaryAndHireDayIsAnExplicitChoice() {
        Assert.assertEquals(
                HrSalaryExpectation.eligibleDays(
                        YearMonth.of(2026, 1), LocalDate.of(2026, 2, 1), true),
                0);
        Assert.assertEquals(
                HrSalaryExpectation.eligibleDays(
                        YearMonth.of(2026, 1), LocalDate.of(2026, 1, 31), true),
                1);
        Assert.assertEquals(
                HrSalaryExpectation.eligibleDays(
                        YearMonth.of(2026, 1), LocalDate.of(2026, 1, 31), false),
                0);
    }

    @Test
    public void rejectsNegativeOrImpossiblePayrollInputs() {
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> HrSalaryExpectation.forDays(new BigDecimal("3000"), 32));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> HrSalaryExpectation.dailyBasic(new BigDecimal("-1")));
    }

    @DataProvider
    public Object[][] itemAmounts() {
        return new Object[][] {
            {HrSalaryExpectation.ItemNature.VALUE, "100", "100.00"},
            {HrSalaryExpectation.ItemNature.PERCENTAGE, "10", "300.00"},
            {HrSalaryExpectation.ItemNature.DAYS, "2", "197.26"},
            {HrSalaryExpectation.ItemNature.HOURS, "2", "24.66"}
        };
    }

    @Test(dataProvider = "itemAmounts")
    public void salaryItemAmountUsesIndependentBasicRate(
            HrSalaryExpectation.ItemNature nature, String value, String expected) {
        Assert.assertEquals(
                HrSalaryExpectation.finalAmount(
                        HrSalaryExpectation.itemTotal(
                                new BigDecimal("3000"),
                                nature,
                                new BigDecimal(value),
                                new BigDecimal("8"))),
                new BigDecimal(expected));
    }

    @DataProvider
    public Object[][] calendarMonths() {
        return new Object[][] {
            {"2026-01", "2026-01-01", "3000.00"},
            {"2026-02", "2026-01-01", "3000.00"},
            {"2026-01", "2026-01-31", "98.63"},
            {"2026-01", "2026-02-01", "0.00"}
        };
    }

    @Test(dataProvider = "calendarMonths")
    public void fullMonthKeepsMonthlyBasicAndPartialMonthUses365(
            String month, String hireDate, String expected) {
        Assert.assertEquals(
                HrSalaryExpectation.finalAmount(
                        HrSalaryExpectation.forMonth(
                                new BigDecimal("3000"),
                                YearMonth.parse(month),
                                LocalDate.parse(hireDate),
                                true)),
                new BigDecimal(expected));
    }

    @Test
    public void hoursNeedAnExplicitPositiveWorkdayLength() {
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        HrSalaryExpectation.itemTotal(
                                new BigDecimal("3000"),
                                HrSalaryExpectation.ItemNature.HOURS,
                                BigDecimal.ONE,
                                BigDecimal.ZERO));
    }
}
