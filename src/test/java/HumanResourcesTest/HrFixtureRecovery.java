/* شرح الملف: يكمل حذف تعريف HR واحد من سجل الاسترجاع المحدد بعد التأكد من البيئة والاسم ومعرف السجل، ولا ينظف بيانات المستخدم أو كل سجلات HR. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import java.nio.file.*;
import java.util.*;

public final class HrFixtureRecovery extends HrBaseTest {
    public static void main(String[] args) throws Exception {
        if (args.length != 1 || !args[0].matches("QA-HR-[a-f0-9-]+"))
            throw new IllegalArgumentException("حدد اسم سجل استرجاع HR واحد يبدأ QA-HR فقط");
        Path root = Path.of("target", "hr-fixtures").toAbsolutePath().normalize(),
                file = root.resolve(args[0] + ".json").normalize();
        if (!file.startsWith(root) || !Files.isRegularFile(file))
            throw new IllegalArgumentException("سجل الاسترجاع المحدد غير موجود");
        var record =
                (Map<?, ?>) new org.json.simple.parser.JSONParser().parse(Files.readString(file));
        var recovery = new HrFixtureRecovery();
        try {
            recovery.startHr();
            if (!HrWorkspace.sameOrigin(
                    recovery.driver.getCurrentUrl(), Objects.toString(record.get("origin"))))
                throw new IllegalStateException("بيئة الاسترجاع مختلفة عن بيئة السجل");
            var screen = HrMasterScreen.valueOf(Objects.toString(record.get("screen")));
            var page = new HrMasterPage(recovery.driver);
            page.open(screen);
            for (String key : List.of("updatedName", "originalName")) {
                String name = Objects.toString(record.get(key));
                if (!name.equals(args[0]) && !name.equals(args[0] + "-edited"))
                    throw new IllegalStateException("الاسم لا يطابق سجل الاسترجاع المحدد");
                var current = page.record(screen, name);
                if (current != null) {
                    if (record.get("id") != null
                            && !Objects.toString(record.get("id"))
                                    .equals(Objects.toString(current.get("id"))))
                        throw new IllegalStateException("رفض التنظيف: معرف تعريف HR تغير");
                    page.delete(name);
                    page.awaitDeleted(screen, name);
                }
            }
            Files.delete(file);
            System.out.println("اكتمل تنظيف تعريف HR المحدد والتحقق من غيابه");
        } finally {
            recovery.stopHr();
        }
    }
}
