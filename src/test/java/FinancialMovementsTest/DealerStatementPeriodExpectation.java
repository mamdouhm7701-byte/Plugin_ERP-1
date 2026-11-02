/* شرح الملف: يحسب أثر سند معلوم على فترة كشف الحساب: قبل الفترة يصبح رصيدًا سابقًا، وداخلها يصبح حركة، وبعدها لا يؤثر. الحسبة مستقلة عن أرقام التقرير وتشمل يومَي البداية والنهاية. */
package FinancialMovementsTest;

import java.math.BigDecimal;
import java.time.LocalDate;

record DealerStatementPeriodExpectation(
        BigDecimal previous,
        BigDecimal debit,
        BigDecimal credit,
        BigDecimal balance,
        boolean movementIncluded) {
    static DealerStatementPeriodExpectation calculate(
            boolean supplier,
            LocalDate movementDate,
            LocalDate from,
            LocalDate to,
            BigDecimal amount) {
        if (from.isAfter(to)) throw new IllegalArgumentException("Invalid statement date range");
        if (amount.signum() <= 0) throw new IllegalArgumentException("Positive movement required");
        boolean included = !movementDate.isBefore(from) && !movementDate.isAfter(to);
        BigDecimal signed = supplier ? amount : amount.negate();
        BigDecimal previous = movementDate.isBefore(from) ? signed : BigDecimal.ZERO;
        BigDecimal debit = included && supplier ? amount : BigDecimal.ZERO;
        BigDecimal credit = included && !supplier ? amount : BigDecimal.ZERO;
        return new DealerStatementPeriodExpectation(
                previous, debit, credit, previous.add(debit).subtract(credit), included);
    }
}
