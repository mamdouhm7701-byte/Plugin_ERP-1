/* شرح الملف: يحسب استحقاق الأيام والنسبة من الأساسي بمرجع مستقل عن HR: الأساسي السنوي مقسوم على 365، وعدد الأيام حسب الشهر وتاريخ التعيين. لا يخصم غيابًا أو إجازة تلقائيًا. */
package Plugin_ERP.Business.HumanResources;

import java.math.*;
import java.time.*;

public final class HrSalaryExpectation {
    private static final MathContext CALCULATION = new MathContext(24, RoundingMode.HALF_UP);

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
        if (monthlyBasic == null || monthlyBasic.signum() < 0)
            throw new IllegalArgumentException("الراتب الأساسي يجب أن يكون غير سالب");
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

    public static BigDecimal itemTotal(
            BigDecimal basic, ItemNature nature, BigDecimal quantity, BigDecimal hoursPerDay) {
        dailyBasic(basic);
        if (quantity == null || quantity.signum() < 0)
            throw new IllegalArgumentException("قيمة البند يجب أن تكون غير سالبة");
        return switch (nature) {
            case VALUE -> quantity;
            case PERCENTAGE -> basic.multiply(quantity, CALCULATION).movePointLeft(2);
            case DAYS -> dailyBasic(basic).multiply(quantity, CALCULATION);
            case HOURS -> {
                if (hoursPerDay == null || hoursPerDay.signum() <= 0)
                    throw new IllegalArgumentException("عدد ساعات اليوم مطلوب لحساب بند الساعات");
                yield dailyBasic(basic)
                        .divide(hoursPerDay, CALCULATION)
                        .multiply(quantity, CALCULATION);
            }
        };
    }
}
