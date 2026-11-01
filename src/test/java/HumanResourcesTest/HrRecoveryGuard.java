/* شرح الملف: يمنع تنظيف موظف له سجل حركة قديمة لم يتأكد حذفها، ويبقي بيانات الاسترجاع للمراجعة. */
package HumanResourcesTest;

import java.nio.file.*;
import java.util.*;

final class HrRecoveryGuard {
    private HrRecoveryGuard() {}

    static boolean hasPendingMovement(Object employeeId) throws Exception {
        Path folder = Path.of("target", "hr-movement-fixtures");
        if (!Files.isDirectory(folder)) return false;
        try (var files = Files.list(folder)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                Object raw = new org.json.simple.parser.JSONParser().parse(Files.readString(file));
                if (!(raw instanceof Map<?, ?> state))
                    throw new IllegalStateException(
                            "سجل استرجاع حركة غير معروف؛ راجعه قبل حذف الموظف");
                if (employeeId.toString().equals(Objects.toString(state.get("employeeId"))))
                    return true;
            }
        }
        return false;
    }
}
