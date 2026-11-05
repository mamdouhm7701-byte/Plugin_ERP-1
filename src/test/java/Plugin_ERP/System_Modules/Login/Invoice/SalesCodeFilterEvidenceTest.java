/* شرح الملف: يثبت أن اختبار فلتر الكود ينتظر تطابق المكتوب والقيمة المربوطة والطلب المرسل، فلا ينسب نتيجة للتطبيق قبل وصول الاختيار الصحيح إليه. لا يفتح البرنامج. */
package Plugin_ERP.System_Modules.Login.Invoice;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

public class SalesCodeFilterEvidenceTest {
    private Map<String, Object> evidence(String entered, String bound, String submitted) {
        return Map.of(
                "entered",
                entered,
                "bound",
                bound,
                "submitted",
                submitted,
                "dealerId",
                "owned-customer");
    }

    private SalesDocumentList list(Supplier<Map<String, Object>> responses, Duration timeout) {
        WebDriver driver =
                (WebDriver)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebDriver.class, JavascriptExecutor.class},
                                (p, method, args) -> {
                                    throw new AssertionError(
                                            "No browser mutation is permitted: "
                                                    + method.getName());
                                });
        var page =
                new SalesModulePage(driver) {
                    @Override
                    protected Object js(String script, Object... args) {
                        Assert.assertTrue(
                                script.contains("performance.getEntriesByType('resource')"));
                        Assert.assertFalse(script.contains("dispatchEvent"));
                        Assert.assertFalse(script.contains(".click("));
                        Assert.assertFalse(script.contains(".value="));
                        return responses.get();
                    }
                };
        var wait = new WebDriverWait(driver, timeout);
        wait.pollingEvery(Duration.ofMillis(5));
        return new SalesDocumentList(page, driver, wait);
    }

    @Test
    public void waitsForBothBoundValueAndSubmittedQueryRatherThanTheInputAlone() {
        AtomicInteger calls = new AtomicInteger();
        var expected = evidence("22", "22", "22");
        var list =
                list(
                        () ->
                                switch (calls.incrementAndGet()) {
                                    case 1 -> evidence("22", "220", "22");
                                    case 2 -> evidence("22", "22", "220");
                                    default -> expected;
                                },
                        Duration.ofSeconds(1));
        Assert.assertEquals(list.slCodeFilterEvidence("22"), expected);
        Assert.assertEquals(calls.get(), 3);
    }

    @Test
    public void oldRequestDoesNotCountAsAProperlyAppliedFilter() {
        var list = list(() -> evidence("22", "22", "220"), Duration.ofMillis(30));
        Assert.expectThrows(TimeoutException.class, () -> list.slCodeFilterEvidence("22"));
    }
}
