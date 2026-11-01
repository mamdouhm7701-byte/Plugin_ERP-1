/* شرح الملف: يتحقق أن اختفاء رسالة النجاح تلقائيًا أثناء إغلاقها لا يعطل الحالة، وأن الزر الظاهر يغلق فعليًا. */
package Plugin_ERP.System_Modules.Login.Coverage;

import org.openqa.selenium.*;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.lang.reflect.Proxy;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class ScreenSuccessDismissalTest {
    private WebDriver driver(java.util.function.Supplier<List<WebElement>> rows) {
        return (WebDriver)
                Proxy.newProxyInstance(
                        getClass().getClassLoader(),
                        new Class<?>[] {WebDriver.class},
                        (proxy, method, args) -> {
                            if (method.getName().equals("findElements")) return rows.get();
                            throw new AssertionError("Unexpected driver call: " + method.getName());
                        });
    }

    @Test
    public void autoClosingMessageDoesNotRequireAButtonThatAlreadyDisappeared() {
        var reads = new AtomicInteger();
        var stale =
                (WebElement)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebElement.class},
                                (proxy, method, args) -> {
                                    throw new StaleElementReferenceException("success auto-closed");
                                });
        new ScreenPage(driver(() -> reads.getAndIncrement() == 0 ? List.of(stale) : List.of()))
                .dismissSuccess();
        Assert.assertTrue(reads.get() >= 2, "يعاد فحص الرسالة بعد اختفائها أثناء القراءة");
    }

    @Test
    public void visibleSuccessButtonIsClickedAndItsDisappearanceConfirmed() {
        var clicked = new AtomicInteger();
        var button =
                (WebElement)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebElement.class},
                                (proxy, method, args) ->
                                        switch (method.getName()) {
                                            case "isDisplayed", "isEnabled" -> true;
                                            case "click" -> {
                                                clicked.incrementAndGet();
                                                yield null;
                                            }
                                            default ->
                                                    throw new AssertionError(
                                                            "Unexpected element call: "
                                                                    + method.getName());
                                        });
        new ScreenPage(driver(() -> clicked.get() == 0 ? List.of(button) : List.of()))
                .dismissSuccess();
        Assert.assertEquals(clicked.get(), 1);
    }
}
