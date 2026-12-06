/* شرح الملف: يمنع دخول حالة HR في ملف المراجعة الموسع دون شرح عربي وخطوات ونتيجة متوقعة، ويراجع أن الحزمة مستقلة عن اختبارات ERP. لا يفتح البرنامج ولا ينشئ بيانات. */
package Plugin_ERP.Util.Allur;

import HumanResourcesTest.HrBaseTest;
import SuiteSupport.ParallelSuitePlanner;
import java.nio.file.Path;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class HrScenarioDescriptionTest {
    @Test
    public void everySelectedHrCaseHasPlainStepsAndExpectedResult() throws Exception {
        var selected =
                ParallelSuitePlanner.selected(
                        Path.of(
                                "src/test/resources/additional/internal/reviews/hr/hr-regression-testng.xml"));
        Assert.assertFalse(selected.isEmpty(), "حزمة HR يجب أن تختار حالات فعلية");
        var missing = new TreeSet<String>();
        for (var entry : selected.entrySet()) {
            var type = Class.forName(entry.getKey());
            Assert.assertTrue(
                    HrBaseTest.class.isAssignableFrom(type), "حزمة HR اختارت كلاس خارج الموديول");
            for (String method : entry.getValue()) {
                String key = entry.getKey() + "#" + method;
                String html = ScenarioCaseDescriptions.html(entry.getKey(), method);
                if (html == null) {
                    missing.add(key);
                    continue;
                }
                Assert.assertTrue(
                        html.contains("خطوات التجربة") && html.contains("النتيجة المطلوبة"), key);
                for (String technical :
                        List.of(
                                "WebDriver",
                                "Selenium",
                                "localStorage",
                                "app/create",
                                "fixture",
                                "DTO"))
                    Assert.assertFalse(
                            html.contains(technical),
                            key + " يحتوي شرحًا تقنيًا بدل خطوات المستخدم: " + technical);
            }
        }
        Assert.assertTrue(missing.isEmpty(), "حالات HR بلا شرح عربي: " + missing);
    }
}
