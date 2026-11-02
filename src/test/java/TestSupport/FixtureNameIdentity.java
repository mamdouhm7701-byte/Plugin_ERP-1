/* شرح الملف: مطابقة الاسم أو علامة التجربة قبل التقاط السجل وتنظيفه. القيود اليومية تستخدم وصف القيد بدل خانة الملاحظات؛ لا تُقبل خانة الوصف وحدها كدليل ملكية في باقي الشاشات. */
package TestSupport;

import java.util.*;

final class FixtureNameIdentity {
    private FixtureNameIdentity() {}

    private static List<String> fields(String endpoint) {
        return endpoint.equals("Vouchers")
                ? List.of("arabicName", "englishName", "notes", "fullName", "description")
                : List.of("arabicName", "englishName", "notes", "fullName");
    }

    static boolean matches(String endpoint, Map<?, ?> row, String name) {
        return name != null && fields(endpoint).stream().anyMatch(key -> name.equals(row.get(key)));
    }

    static String reservedName(String endpoint, Map<?, ?> values, Set<String> reserved) {
        return fields(endpoint).stream()
                .map(values::get)
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .filter(reserved::contains)
                .findFirst()
                .orElse(null);
    }
}
