/* شرح الملف: يحدد بيانات بداية موظف التجربة: أساسي 3000 وتعيين 1 يناير 2026، دون تابعين أو بنود راتب أو أرصدة إجازات. يمكن لكل حالة تغيير ما تحتاجه فقط. */
package HumanResourcesTest;

import java.util.*;

final class HrEmployeeDefaults {
    private HrEmployeeDefaults() {}

    static Map<String, Object> fields(Object branchId) {
        var fields = new LinkedHashMap<String, Object>();
        fields.put("gender", "male");
        fields.put("basicSalary", 3000);
        fields.put("hireDate", "2026-01-01");
        fields.put("transactionDate", "2026-01-01");
        fields.put("branchId", branchId);
        for (String list : List.of("salaryItems", "affiliateInformations", "vacationsBalances"))
            fields.put(list, List.of());
        return fields;
    }
}
