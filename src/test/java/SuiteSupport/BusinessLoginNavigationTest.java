package SuiteSupport;

import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public final class BusinessLoginNavigationTest {
    @Test
    public void allowsColdLoginToLoadThenRestoresTheExistingTimeout() {
        verify(false);
    }

    @Test
    public void retainsTheOriginalFailureForTheOwningPreparationToCloseTheBrowser() {
        verify(true);
    }

    private static void verify(boolean fail) {
        var timeouts = new ArrayList<Duration>();
        var navigation = new ArrayList<String>();
        var original = new TimeoutException("renderer timeout");
        var configured =
                (WebDriver.Timeouts)
                        Proxy.newProxyInstance(
                                WebDriver.Timeouts.class.getClassLoader(),
                                new Class<?>[] {WebDriver.Timeouts.class},
                                (self, method, args) -> {
                                    if (method.getName().equals("getPageLoadTimeout"))
                                        return Duration.ofSeconds(60);
                                    if (method.getName().equals("pageLoadTimeout"))
                                        timeouts.add((Duration) args[0]);
                                    return self;
                                });
        var options =
                (WebDriver.Options)
                        Proxy.newProxyInstance(
                                WebDriver.Options.class.getClassLoader(),
                                new Class<?>[] {WebDriver.Options.class},
                                (self, method, args) -> configured);
        var browser =
                (WebDriver)
                        Proxy.newProxyInstance(
                                WebDriver.class.getClassLoader(),
                                new Class<?>[] {WebDriver.class},
                                (self, method, args) -> {
                                    if (method.getName().equals("manage")) return options;
                                    if (method.getName().equals("get")) {
                                        navigation.add((String) args[0]);
                                        Assert.assertEquals(
                                                timeouts, List.of(Duration.ofSeconds(120)));
                                        if (fail) throw original;
                                    }
                                    return null;
                                });
        if (fail) {
            Assert.assertSame(
                    Assert.expectThrows(
                            TimeoutException.class,
                            () ->
                                    BusinessBranchPreparation.openLogin(
                                            browser, "https://example.invalid/")),
                    original);
            Assert.assertEquals(timeouts, List.of(Duration.ofSeconds(120)));
        } else {
            BusinessBranchPreparation.openLogin(browser, "https://example.invalid/");
            Assert.assertEquals(timeouts, List.of(Duration.ofSeconds(120), Duration.ofSeconds(60)));
        }
        Assert.assertEquals(navigation, List.of("https://example.invalid/#/login"));
    }
}
