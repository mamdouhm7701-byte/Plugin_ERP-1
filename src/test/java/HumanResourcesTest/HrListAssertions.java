/* شرح الملف: يتأكد أن كل عمود ظاهر في استعراض HR مذكور ضمن مراجعة الحالة، حتى لا يمر عمود جديد أو قديم دون فحص. زر الإجراءات يختبر في حالات مستقلة ولا يعامل كبيان نصي. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.HrTablePage;
import java.util.*;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;

final class HrListAssertions {
    private HrListAssertions() {}

    static void everyColumn(WebDriver driver, Map<String, String> actual, String... keys) {
        var labels = new HrTablePage(driver);
        var expected = new LinkedHashSet<String>();
        for (String key : keys) expected.add(labels.label(key));
        Assert.assertEquals(
                actual.keySet(),
                expected,
                "الاستعراض يحتوي أعمدة لم تراجعها الحالة أو يفتقد عمودًا مطلوبًا");
    }
}
