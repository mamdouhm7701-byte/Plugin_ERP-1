/* شرح الملف: يحدد عمود عمر الدين من عدد الأيام بصورة مستقلة، وفق الحدود التي جرى رصدها في تقرير العميل والمورد. لا يقرأ قيمة التقرير ليختار العمود، ولا يحسب سدادًا جزئيًا أو تاريخ استحقاق غير محفوظ. */
package FinancialMovementsTest;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

final class DealerDebtAgeBuckets {
    private DealerDebtAgeBuckets() {}

    static List<String> columns(boolean supplier) {
        return supplier
                ? List.of("من1_30", "من30_45", "من45_60", "من60_90", "من90_120", "من120+السابق")
                : List.of("من1_30", "من30_60", "من60_90", "من90_120", "من120+السابق");
    }

    static String column(boolean supplier, LocalDate movementDate, LocalDate asOf) {
        long days = ChronoUnit.DAYS.between(movementDate, asOf);
        if (days < 0)
            throw new IllegalArgumentException("Future invoice is outside this aging recipe");
        if (days < 30) return "من1_30";
        if (supplier && days < 45) return "من30_45";
        if (days < 60) return supplier ? "من45_60" : "من30_60";
        if (days < 90) return "من60_90";
        if (days < 120) return "من90_120";
        return "من120+السابق";
    }
}
