/* شرح الملف: يصف بيانات بنود الموظف والتابعين وأرصدة الإجازات التي نجهزها للحالات، ويقرأ القوائم المحفوظة من الموظف المحدد فقط. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.HrEmployeePage;
import java.util.*;
import org.openqa.selenium.WebDriver;

final class HrEmployeeTabData {
    private HrEmployeeTabData() {}

    static Map<String, Object> salaryItem(HrTestData.Record item, String value, String total) {
        var row = new LinkedHashMap<String, Object>();
        row.put("salaryItemId", item.id());
        for (String key : List.of("code", "arabicName", "englishName", "itemType", "nature"))
            row.put(key, item.values().get(key));
        row.put("value", value);
        row.put("total", total);
        return row;
    }

    static Map<String, Object> dependent(String name) {
        return Map.of(
                "affiliateName",
                name,
                "residencyNumber",
                "1234567890",
                "contactNumber",
                "0500000000",
                "gender",
                "female",
                "relativeRelation",
                "daughter",
                "itemIndex",
                1);
    }

    static Map<String, Object> balance(HrTestData.Record vacation, int actual) {
        return Map.of(
                "lineSerial",
                1,
                "vacationId",
                vacation.id(),
                "vacationName",
                vacation.name(),
                "actualValue",
                actual,
                "availableValue",
                actual,
                "consumedValue",
                0);
    }

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> collection(WebDriver driver, Object employeeId, String key) {
        Object raw = new HrEmployeePage(driver).readId(employeeId).get(key);
        if (!(raw instanceof List<?> rows))
            throw new AssertionError("قائمة الموظف المحفوظة غير معروفة: " + key);
        return rows.stream().map(row -> (Map<String, Object>) row).toList();
    }
}
