package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Util.VueComponentAccess;
import java.util.*;
import org.openqa.selenium.*;
import org.testng.Assert;

/** No document preparation, payroll navigation or inventory close action. */
final class PostingControls {
    private PostingControls() {}

    static void verify(WebDriver driver, String kind) {
        var options = PostingScreenScan.controls(driver).getJSONObject("options");
        String label = options.getString(kind);
        var screen = new ScreenPage(driver);
        var checks = new LinkedHashMap<String, WebElement>();
        for (String key : options.keySet()) {
            var labels =
                    driver.findElements(
                            By.xpath(
                                    "//*[self::legend or self::label][normalize-space(.)="
                                            + ScreenPage.literal(options.getString(key))
                                            + "]"));
            Assert.assertEquals(labels.size(), 1, "تفرّد الخيار " + key);
            var input =
                    labels.getFirst()
                            .findElement(By.xpath("following::input[@type='checkbox'][1]"));
            Assert.assertFalse(checks.containsValue(input), "تكرار ارتباط الخيارات");
            checks.put(key, input);
        }
        var before = state(checks);
        Assert.assertTrue(checks.get(kind).isEnabled(), label);
        VueComponentAccess.execute(
                driver,
                """
                const store=erpVue.root().$store, previous=store.dispatch;
                let attempts=0;
                const guard=store.dispatch=function(action,payload,...rest){
                  if(['Posting/post','Posting/unPost'].includes(payload?.url)){
                    attempts++;
                    throw Error('Posting blocked during control inspection');
                  }
                  return previous.call(store,action,payload,...rest);
                };
                window.__finishControlInspection=()=>{
                  if(store.dispatch!==guard)throw Error('Posting observer replaced');
                  store.dispatch=previous;
                  delete window.__finishControlInspection;
                  return attempts;
                };
                """);
        try {
            boolean changed = !before.get(kind);
            screen.check(label, changed);
            var expected = new LinkedHashMap<>(before);
            expected.put(kind, changed);
            Assert.assertEquals(state(checks), expected, "تغير خيار آخر");
        } finally {
            try {
                for (var key : checks.keySet())
                    if (checks.get(key).isSelected() != before.get(key))
                        screen.check(options.getString(key), before.get(key));
                Assert.assertEquals(state(checks), before);
            } finally {
                var attempts =
                        (Number)
                                VueComponentAccess.execute(
                                        driver, "return window.__finishControlInspection()");
                Assert.assertEquals(attempts.intValue(), 0);
            }
        }
    }

    private static Map<String, Boolean> state(Map<String, WebElement> checks) {
        var values = new LinkedHashMap<String, Boolean>();
        checks.forEach((key, input) -> values.put(key, input.isSelected()));
        return values;
    }
}
