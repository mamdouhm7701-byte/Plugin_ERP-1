/* شرح الملف: يراجع حساب الفترة والرصيد السابق دون فتح البرنامج، حتى لا تؤخذ النتيجة المتوقعة من التقرير نفسه. */
package FinancialMovementsTest;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class DealerStatementPeriodExpectationTest {
    private final LocalDate date = LocalDate.of(2026, 11, 2);
    private final BigDecimal amount = new BigDecimal("100.25");

    @Test
    public void customerMovementIncludesBothPeriodEndpoints() {
        for (var from : java.util.List.of(date.minusDays(1), date)) {
            var value = DealerStatementPeriodExpectation.calculate(false, date, from, date, amount);
            Assert.assertTrue(value.movementIncluded());
            Assert.assertEquals(value.previous().signum(), 0);
            Assert.assertEquals(value.debit().signum(), 0);
            Assert.assertEquals(value.credit(), amount);
            Assert.assertEquals(value.balance(), amount.negate());
        }
        var start =
                DealerStatementPeriodExpectation.calculate(
                        false, date, date, date.plusDays(1), amount);
        Assert.assertTrue(start.movementIncluded());
    }

    @Test
    public void futureMovementDoesNotLeakIntoEarlierPeriod() {
        var value =
                DealerStatementPeriodExpectation.calculate(
                        false, date, date.minusDays(1), date.minusDays(1), amount);
        Assert.assertFalse(value.movementIncluded());
        Assert.assertEquals(value.previous().signum(), 0);
        Assert.assertEquals(value.debit().signum(), 0);
        Assert.assertEquals(value.credit().signum(), 0);
        Assert.assertEquals(value.balance().signum(), 0);
    }

    @Test
    public void earlierMovementCarriesForwardWithoutBecomingPeriodTurnover() {
        for (boolean supplier : new boolean[] {false, true}) {
            var value =
                    DealerStatementPeriodExpectation.calculate(
                            supplier, date, date.plusDays(1), date.plusDays(1), amount);
            Assert.assertFalse(value.movementIncluded());
            Assert.assertEquals(value.previous(), supplier ? amount : amount.negate());
            Assert.assertEquals(value.balance(), value.previous());
            Assert.assertEquals(value.debit().signum(), 0);
            Assert.assertEquals(value.credit().signum(), 0);
        }
    }

    @Test
    public void supplierPaymentIsDebitWithinItsPeriod() {
        var value = DealerStatementPeriodExpectation.calculate(true, date, date, date, amount);
        Assert.assertEquals(value.debit(), amount);
        Assert.assertEquals(value.credit().signum(), 0);
        Assert.assertEquals(value.balance(), amount);
    }

    @Test
    public void invalidPeriodOrAmountIsRejected() {
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        DealerStatementPeriodExpectation.calculate(
                                false, date, date, date.minusDays(1), amount));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        DealerStatementPeriodExpectation.calculate(
                                false, date, date, date, BigDecimal.ZERO));
    }
}
