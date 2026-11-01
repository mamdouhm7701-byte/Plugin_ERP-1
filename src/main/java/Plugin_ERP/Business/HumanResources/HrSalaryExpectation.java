/* شرح الملف: يحسب بنود الاستحقاق والاستقطاع من الأساسي: النسبة من الراتب الشهري، واليوم بقسمته على 30.4167، والساعة ثُمن اليوم. يحسب أول راتب حسب تاريخ التعيين بقاعدته المستقلة، ولا يخصم غيابًا أو إجازة تلقائيًا. */
package Plugin_ERP.Business.HumanResources;

import java.math.*;
import java.time.*;

public final class HrSalaryExpectation {
    private static final MathContext CALCULATION = new MathContext(24, RoundingMode.HALF_UP);
    private static final BigDecimal AVERAGE_MONTH_DAYS = new BigDecimal("30.4167");
    private static final BigDecimal WORKDAY_HOURS = BigDecimal.valueOf(8);

    private HrSalaryExpectation() {}

    public static int eligibleDays(YearMonth month, LocalDate hireDate, boolean includeHireDate) {
        java.util.Objects.requireNonNull(month);
        java.util.Objects.requireNonNull(hireDate);
        LocalDate start = hireDate.isAfter(month.atDay(1)) ? hireDate : month.atDay(1);
        if (!includeHireDate && start.equals(hireDate)) start = start.plusDays(1);
        if (start.isAfter(month.atEndOfMonth())) return 0;
        return Math.toIntExact(
                java.time.temporal.ChronoUnit.DAYS.between(start, month.atEndOfMonth()) + 1);
    }

    public static BigDecimal dailyBasic(BigDecimal monthlyBasic) {
        requireBasic(monthlyBasic);
        return monthlyBasic
                .multiply(BigDecimal.valueOf(12))
                .divide(BigDecimal.valueOf(365), CALCULATION);
    }

    public static BigDecimal forDays(BigDecimal monthlyBasic, int days) {
        if (days < 0 || days > 31)
            throw new IllegalArgumentException("أيام شهر الاستحقاق بين صفر و31");
        return dailyBasic(monthlyBasic).multiply(BigDecimal.valueOf(days), CALCULATION);
    }

    public static BigDecimal forMonth(
            BigDecimal basic, YearMonth month, LocalDate hireDate, boolean includeHireDate) {
        dailyBasic(basic);
        int days = eligibleDays(month, hireDate, includeHireDate);
        if (days == 0) return BigDecimal.ZERO;
        if (hireDate.isBefore(month.atDay(1))
                || (hireDate.equals(month.atDay(1)) && includeHireDate)) return basic;
        return forDays(basic, days);
    }

    public static BigDecimal percentageForDays(
            BigDecimal monthlyBasic, BigDecimal percentage, int days) {
        if (percentage == null || percentage.signum() < 0)
            throw new IllegalArgumentException("النسبة لا تكون سالبة");
        return forDays(monthlyBasic, days).multiply(percentage, CALCULATION).movePointLeft(2);
    }

    public static BigDecimal finalAmount(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public enum ItemNature {
        VALUE,
        PERCENTAGE,
        DAYS,
        HOURS
    }

    public static BigDecimal itemTotal(BigDecimal basic, ItemNature nature, BigDecimal quantity) {
        requireBasic(basic);
        if (quantity == null || quantity.signum() < 0)
            throw new IllegalArgumentException("قيمة البند يجب أن تكون غير سالبة");
        return switch (nature) {
            case VALUE -> quantity;
            case PERCENTAGE -> basic.multiply(quantity, CALCULATION).movePointLeft(2);
            case DAYS ->
                    basic.divide(AVERAGE_MONTH_DAYS, CALCULATION).multiply(quantity, CALCULATION);
            case HOURS ->
                    basic.divide(AVERAGE_MONTH_DAYS, CALCULATION)
                            .divide(WORKDAY_HOURS, CALCULATION)
                            .multiply(quantity, CALCULATION);
        };
    }

    private static void requireBasic(BigDecimal basic) {
        if (basic == null || basic.signum() < 0)
            throw new IllegalArgumentException("الراتب الأساسي يجب أن يكون غير سالب");
    }
}
