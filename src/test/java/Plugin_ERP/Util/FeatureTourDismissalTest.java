package Plugin_ERP.Util;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Interactive;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class FeatureTourDismissalTest {
    @Test
    public void absentTourReturnsAfterOneLookupWithoutTouchingOtherDialogs() {
        var page = new Page();
        FeatureTourDismissal.dismissIfPresent(page.driver);
        Assert.assertEquals(page.lookups, 1);
        Assert.assertTrue(page.actions.isEmpty());
    }

    @Test
    public void hiddenTourIsIgnored() {
        var page = new Page();
        page.step = 1;
        page.hidden = true;
        FeatureTourDismissal.dismissIfPresent(page.driver);
        Assert.assertTrue(page.actions.isEmpty());
    }

    @Test
    public void oneStepTourClosesWithoutAdvancingOrChangingPreferences() {
        var page = new Page();
        page.step = 2;
        FeatureTourDismissal.dismissIfPresent(page.driver);
        Assert.assertEquals(page.actions, List.of("close"));
        Assert.assertEquals(page.step, 0);
    }

    @Test
    public void hiddenCloseAdvancesToTheLastStepThenCloses() {
        var page = new Page();
        page.step = 1;
        FeatureTourDismissal.dismissIfPresent(page.driver);
        Assert.assertEquals(page.actions, List.of("next", "close"));
        Assert.assertEquals(page.step, 0);
    }

    @Test
    public void staleTooltipIsReacquired() {
        var page = new Page();
        page.step = 2;
        page.staleOnce = true;
        FeatureTourDismissal.dismissIfPresent(page.driver);
        Assert.assertEquals(page.actions, List.of("close"));
    }

    @Test
    public void stalledTourFailsWithinBoundWithoutRepeatedNextClicks() {
        var page = new Page();
        page.step = 1;
        page.stalled = true;
        var failure =
                Assert.expectThrows(
                        TimeoutException.class,
                        () ->
                                FeatureTourDismissal.dismissIfPresent(
                                        page.driver, Duration.ofMillis(250)));
        Assert.assertTrue(failure.getMessage().contains("feature tour did not close"));
        Assert.assertEquals(page.actions, List.of("next"));
    }

    @Test
    public void decoratorClosesLateAndRepeatedToursBeforeNativeActions() {
        var page = new Page();
        var driver = BrowserSessionHealth.decorate(page.driver);
        try {
            var field = driver.findElement(By.id("business-field"));
            page.step = 1; // Appeared after the element was located.
            field.click();
            page.step = 2; // A later route may show the optional tour again.
            field.sendKeys("owned");
            field.clear();
            Assert.assertEquals(
                    page.actions, List.of("next", "close", "click", "close", "sendKeys", "clear"));
        } finally {
            BrowserSessionHealth.release(driver);
        }
    }

    @Test
    public void decoratorAlsoProtectsActionSequences() {
        var page = new Page();
        var driver = BrowserSessionHealth.decorate(page.driver);
        try {
            page.step = 2;
            ((Interactive) driver).perform(List.of());
            Assert.assertEquals(page.actions, List.of("close", "perform"));
        } finally {
            BrowserSessionHealth.release(driver);
        }
    }

    @Test
    public void ordinaryBusinessClickFailureStillPropagates() {
        var page = new Page();
        var driver = BrowserSessionHealth.decorate(page.driver);
        try {
            page.rejectBusinessAction = true;
            Assert.expectThrows(
                    ElementClickInterceptedException.class,
                    () -> driver.findElement(By.id("business-field")).click());
            Assert.assertTrue(page.actions.isEmpty());
            Assert.assertTrue(BrowserSessionHealth.available(driver));
        } finally {
            BrowserSessionHealth.release(driver);
        }
    }

    @Test
    public void tourAppearingBetweenTheCheckAndClickIsClosedBeforeOneSafeRetry() {
        var page = new Page();
        var driver = BrowserSessionHealth.decorate(page.driver);
        try {
            page.tourDuringClick = true;
            driver.findElement(By.id("business-field")).click();
            Assert.assertEquals(page.actions, List.of("next", "close", "click"));
            Assert.assertEquals(page.businessAttempts, 2);
        } finally {
            BrowserSessionHealth.release(driver);
        }
    }

    @Test
    public void safeRetryRetainsBothFailuresAndDoesNotRetryTheBusinessError() {
        var page = new Page();
        var driver = BrowserSessionHealth.decorate(page.driver);
        try {
            page.tourDuringClick = true;
            page.rejectBusinessAction = true;
            var failure =
                    Assert.expectThrows(
                            ElementClickInterceptedException.class,
                            () -> driver.findElement(By.id("business-field")).click());
            Assert.assertTrue(failure.getMessage().contains("business modal"));
            Assert.assertEquals(failure.getSuppressed().length, 1);
            Assert.assertEquals(page.businessAttempts, 2);
            Assert.assertEquals(page.actions, List.of("next", "close"));
        } finally {
            BrowserSessionHealth.release(driver);
        }
    }

    @Test
    public void navigationInstallsTheWatcherBeforeAnyBusinessInteraction() {
        var scripts = new ArrayList<String>();
        WebDriver raw = scriptDriver(scripts, new ArrayDeque<>(List.of(false, false)));
        var driver = BrowserSessionHealth.decorate(raw);
        try {
            driver.get("https://offline.invalid");
            driver.navigate().refresh();
            Assert.assertEquals(scripts.size(), 2);
            Assert.assertTrue(scripts.stream().allMatch(s -> s.contains("MutationObserver")));
        } finally {
            BrowserSessionHealth.release(driver);
        }
    }

    @Test
    public void scriptWatcherCompletesTheTourWithoutSendingANativeOffscreenClick() {
        var scripts = new ArrayList<String>();
        WebDriver driver = scriptDriver(scripts, new ArrayDeque<>(List.of(true, false)));
        FeatureTourDismissal.dismissIfPresent(driver);
        Assert.assertEquals(scripts.size(), 2);
    }

    @Test
    public void terminalFailureInstallingWatcherBlocksFurtherCommandsButAllowsQuit() {
        var scripts = new ArrayList<String>();
        WebDriver raw = scriptDriver(scripts, new ArrayDeque<>());
        var driver = BrowserSessionHealth.decorate(raw);
        try {
            Assert.expectThrows(
                    TimeoutException.class, () -> driver.get("https://offline.invalid"));
            Assert.assertFalse(BrowserSessionHealth.available(driver));
            Assert.expectThrows(WebDriverException.class, driver::getTitle);
            Assert.assertEquals(scripts.size(), 1);
            driver.quit();
        } finally {
            BrowserSessionHealth.release(driver);
        }
    }

    @Test
    public void switchingToReportDoesNotInjectErpScriptBeforeCallerReadiness() {
        var scripts = new ArrayList<String>();
        var raw = scriptDriver(scripts, new ArrayDeque<>(List.of(false)));
        var driver = BrowserSessionHealth.decorate(raw);
        try {
            driver.switchTo().window("report");
            Assert.assertTrue(scripts.isEmpty());
            Assert.assertTrue(BrowserSessionHealth.available(driver));
            driver.get("https://offline.invalid");
            Assert.assertEquals(scripts.size(), 1);
        } finally {
            BrowserSessionHealth.release(driver);
        }
    }

    private static WebDriver scriptDriver(List<String> scripts, Queue<Boolean> results) {
        return (WebDriver)
                Proxy.newProxyInstance(
                        FeatureTourDismissalTest.class.getClassLoader(),
                        new Class<?>[] {WebDriver.class, JavascriptExecutor.class},
                        (p, method, args) -> {
                            if (method.getDeclaringClass() == Object.class)
                                return objectMethod(p, method, args);
                            return switch (method.getName()) {
                                case "get", "refresh", "quit" -> null;
                                case "switchTo" ->
                                        proxy(WebDriver.TargetLocator.class, (n, m, a) -> p);
                                case "navigate" ->
                                        proxy(WebDriver.Navigation.class, (n, m, a) -> null);
                                case "executeScript" -> {
                                    scripts.add((String) args[0]);
                                    if (results.isEmpty())
                                        throw new TimeoutException(
                                                "Timed out receiving message from renderer");
                                    yield results.remove();
                                }
                                default -> throw new AssertionError(method.getName());
                            };
                        });
    }

    @Test
    public void terminalBrowserFailureDoesNotAttemptPopupRecovery() {
        var page = new Page();
        var driver = BrowserSessionHealth.decorate(page.driver);
        try {
            BrowserSessionHealth.observe(driver, new WebDriverException("tab crashed"));
            Assert.expectThrows(WebDriverException.class, () -> driver.findElement(By.id("x")));
            Assert.assertEquals(page.lookups, 0);
            driver.quit();
            Assert.assertEquals(page.actions, List.of("quit"));
        } finally {
            BrowserSessionHealth.release(driver);
        }
    }

    private static final class Page {
        int step;
        int lookups;
        boolean hidden;
        boolean staleOnce;
        boolean stalled;
        boolean rejectBusinessAction;
        boolean tourDuringClick;
        int businessAttempts;
        final List<String> actions = new ArrayList<>();
        final WebElement close = button("close");
        final WebElement next = button("next");
        final WebElement tour =
                proxy(
                        WebElement.class,
                        (p, method, args) -> {
                            return switch (method.getName()) {
                                case "isDisplayed" -> {
                                    if (staleOnce) {
                                        staleOnce = false;
                                        throw new StaleElementReferenceException("tour remounted");
                                    }
                                    yield !hidden;
                                }
                                case "getText" -> "feature step " + step;
                                case "findElements" -> {
                                    String selector = args[0].toString();
                                    if (selector.equals("By.cssSelector: .introjs-skipbutton"))
                                        yield List.of(close);
                                    Assert.assertEquals(
                                            selector,
                                            "By.cssSelector:"
                                                    + " .introjs-nextbutton:not(.introjs-hidden):not(.introjs-disabled)");
                                    yield step == 1 ? List.of(next) : List.of();
                                }
                                default -> throw new AssertionError(method.getName());
                            };
                        });
        final WebElement field =
                proxy(
                        WebElement.class,
                        (p, method, args) -> {
                            Assert.assertTrue(
                                    Set.of("click", "sendKeys", "clear")
                                            .contains(method.getName()));
                            businessAttempts++;
                            if (tourDuringClick) {
                                tourDuringClick = false;
                                step = 1;
                                throw new ElementClickInterceptedException(
                                        "Other element would receive the click: <div"
                                                + " class='introjs-overlay'>");
                            }
                            Assert.assertEquals(
                                    step, 0, "Native action ran behind the feature tour");
                            if (rejectBusinessAction)
                                throw new ElementClickInterceptedException("business modal");
                            actions.add(method.getName());
                            return null;
                        });
        final WebDriver driver =
                (WebDriver)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebDriver.class, Interactive.class},
                                (p, method, args) -> {
                                    if (method.getDeclaringClass() == Object.class)
                                        return objectMethod(p, method, args);
                                    return switch (method.getName()) {
                                        case "findElements" -> {
                                            Assert.assertEquals(
                                                    args[0].toString(),
                                                    "By.cssSelector:"
                                                            + " .introjs-tooltip.plugin-tour-tooltip");
                                            lookups++;
                                            yield step == 0 ? List.of() : List.of(tour);
                                        }
                                        case "findElement" -> field;
                                        case "perform", "quit" -> {
                                            Assert.assertEquals(step, 0);
                                            actions.add(method.getName());
                                            yield null;
                                        }
                                        default -> throw new AssertionError(method.getName());
                                    };
                                });

        private WebElement button(String name) {
            return proxy(
                    WebElement.class,
                    (p, method, args) ->
                            switch (method.getName()) {
                                case "isDisplayed" -> name.equals("next") || step == 2;
                                case "isEnabled" -> true;
                                case "click" -> {
                                    actions.add(name);
                                    if (!stalled) step = name.equals("close") ? 0 : 2;
                                    yield null;
                                }
                                default -> throw new AssertionError(method.getName());
                            });
        }
    }

    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(
                Proxy.newProxyInstance(
                        type.getClassLoader(),
                        new Class<?>[] {type},
                        (p, method, args) ->
                                method.getDeclaringClass() == Object.class
                                        ? objectMethod(p, method, args)
                                        : handler.invoke(p, method, args)));
    }

    private static Object objectMethod(Object proxy, Method method, Object[] args) {
        return switch (method.getName()) {
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            case "toString" -> "local-tour-contract";
            default -> throw new AssertionError(method.getName());
        };
    }
}
