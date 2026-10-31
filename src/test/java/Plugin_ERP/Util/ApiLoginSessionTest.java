/* شرح الملف: يمنع خلط جلسات الحسابات والبيئات ويتأكد أن إعادة الاستخدام لا تطلب تسجيل دخول جديدًا. */
package Plugin_ERP.Util;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;
import org.openqa.selenium.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class ApiLoginSessionTest {
    private WebDriver driver(String origin, AtomicInteger requests) {
        var current = new java.util.concurrent.atomic.AtomicReference<>(origin + "/#/login");
        return (WebDriver)
                Proxy.newProxyInstance(
                        getClass().getClassLoader(),
                        new Class<?>[] {WebDriver.class, JavascriptExecutor.class},
                        (p, m, a) -> {
                            if (m.getName().equals("getCurrentUrl")) return current.get();
                            if (m.getName().equals("get")) current.set(a[0].toString());
                            if (m.getName().equals("executeScript")) {
                                String script = a[0].toString();
                                if (script.contains("dispatch('auth/login'"))
                                    requests.incrementAndGet();
                                if (script.contains("JSON.stringify"))
                                    return "{\"token\":\"test-only-token\",\"defaultBranchId\":1}";
                                return true;
                            }
                            return null;
                        });
    }

    @Test
    public void reusesOnlySameAccountAndPassword() {
        String env = System.getProperty("Environment"), url = System.getProperty("TestURL");
        try {
            System.setProperty("Environment", "Test");
            System.setProperty("TestURL", "https://auth.example.invalid");
            String user = "unit-" + java.util.UUID.randomUUID();
            var count = new AtomicInteger();
            ApiLoginSession.login(driver("https://auth.example.invalid", count), user, "one");
            ApiLoginSession.login(driver("https://auth.example.invalid", count), user, "one");
            Assert.assertEquals(count.get(), 1);
            Assert.assertTrue(
                    ApiLoginSession.restoreBeforeOpening(
                            driver("https://auth.example.invalid", count),
                            "https://auth.example.invalid",
                            user,
                            "one"));
            Assert.assertFalse(
                    ApiLoginSession.restoreBeforeOpening(
                            driver("https://other.example.invalid", count),
                            "https://other.example.invalid",
                            user,
                            "one"));
            Assert.assertEquals(count.get(), 1);
            ApiLoginSession.login(driver("https://auth.example.invalid", count), user, "two");
            Assert.assertEquals(count.get(), 2);
            ApiLoginSession.login(
                    driver("https://auth.example.invalid", count), user + "-other", "one");
            Assert.assertEquals(count.get(), 3);
        } finally {
            restore("Environment", env);
            restore("TestURL", url);
        }
    }

    @Test
    public void refusesCredentialsAfterOriginChanged() {
        String env = System.getProperty("Environment"), url = System.getProperty("TestURL");
        try {
            System.setProperty("Environment", "Test");
            System.setProperty("TestURL", "https://auth.example.invalid");
            var count = new AtomicInteger();
            Assert.expectThrows(
                    IllegalStateException.class,
                    () ->
                            ApiLoginSession.login(
                                    driver("https://other.example.invalid", count),
                                    "user",
                                    "secret"));
            Assert.assertEquals(count.get(), 0);
        } finally {
            restore("Environment", env);
            restore("TestURL", url);
        }
    }

    private void restore(String key, String value) {
        if (value == null) System.clearProperty(key);
        else System.setProperty(key, value);
    }
}
