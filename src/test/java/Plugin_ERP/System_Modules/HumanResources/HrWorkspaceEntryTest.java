package Plugin_ERP.System_Modules.HumanResources;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchWindowException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chromium.HasCdp;
import org.openqa.selenium.remote.CommandPayload;
import org.openqa.selenium.remote.DriverCommand;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.remote.RemoteWebElement;
import org.openqa.selenium.remote.Response;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class HrWorkspaceEntryTest {
    @Test
    public void healthyHandoffDoesNotRefreshOrClickTwice() {
        var browser = new HandoffBrowser();
        browser.enter();
        Assert.assertEquals(browser.events, List.of("click", "dashboard"));
    }

    @Test
    public void retriesOnceFromAuthenticatedErpWhenClickOpensNothing() {
        var browser = new HandoffBrowser();
        browser.firstClick = () -> {};
        browser.enter();
        Assert.assertEquals(
                browser.events, List.of("click", "cache", "refresh", "auth", "click", "dashboard"));
    }

    @Test
    public void goesBackFromStalledSameTabBeforeRequestingANewHandoff() {
        var browser = new HandoffBrowser();
        browser.firstClick = () -> browser.erpPage = HandoffBrowser.HR;
        browser.enter();
        Assert.assertEquals(
                browser.events,
                List.of("click", "back", "cache", "refresh", "auth", "click", "dashboard"));
    }

    @Test
    public void doesNotRefreshAnIntermediatePageAfterGoingBack() {
        var browser = new HandoffBrowser();
        browser.firstClick = () -> browser.erpPage = HandoffBrowser.HR;
        browser.backPage = "https://erp.example.invalid/#/login";
        Assert.expectThrows(IllegalStateException.class, browser::enter);
        Assert.assertEquals(browser.events, List.of("click", "back"));
    }

    @Test
    public void rendererFailureDoesNotTriggerRecoveryCommands() {
        var browser = new HandoffBrowser();
        browser.firstClick = () -> browser.rendererFailed = true;
        var error = Assert.expectThrows(TimeoutException.class, browser::enter);
        Assert.assertTrue(error.getMessage().contains("renderer"));
        Assert.assertEquals(browser.events, List.of("click"));
    }

    @Test
    public void closesOnlyTheNewStalledTab() {
        var browser = new HandoffBrowser();
        browser.firstClick = () -> browser.handles.add("stalled");
        browser.enter();
        Assert.assertEquals(
                browser.events,
                List.of(
                        "click",
                        "close:stalled",
                        "cache",
                        "refresh",
                        "auth",
                        "click",
                        "dashboard"));
    }

    @Test
    public void reopensIfTheNewWindowDisappearsBeforeSwitching() {
        var browser = new HandoffBrowser();
        browser.firstClick = () -> browser.handles.add("disappearing");
        browser.enter();
        Assert.assertEquals(
                browser.events, List.of("click", "cache", "refresh", "auth", "click", "dashboard"));
    }

    @Test
    public void persistentFailurePreservesBothAttempts() {
        var browser = new HandoffBrowser();
        browser.firstClick = browser.nextClick = () -> {};
        var error = Assert.expectThrows(TimeoutException.class, browser::enter);
        Assert.assertEquals(browser.events, List.of("click", "cache", "refresh", "auth", "click"));
        Assert.assertEquals(error.getSuppressed().length, 1);
        Assert.assertTrue(error.getSuppressed()[0] instanceof TimeoutException);
        Assert.assertTrue(error.getMessage().contains("شؤون الموظفين"));
    }

    @Test
    public void refusesAnotherClickWhenErpAuthenticationIsLost() {
        var browser = new HandoffBrowser();
        browser.firstClick = () -> browser.authenticated = false;
        Assert.expectThrows(TimeoutException.class, browser::enter);
        Assert.assertEquals(
                browser.events.subList(0, 4), List.of("click", "cache", "refresh", "auth"));
        Assert.assertTrue(browser.events.stream().skip(4).allMatch("auth"::equals));
    }

    @Test
    public void refusesALatePopupBeforeTheSecondClick() {
        var browser = new HandoffBrowser();
        browser.firstClick = () -> browser.latePopup = true;
        Assert.expectThrows(IllegalStateException.class, browser::enter);
        Assert.assertEquals(browser.events, List.of("click", "cache", "refresh", "auth"));
        Assert.assertTrue(browser.handles.contains("late"));
    }

    @Test
    public void noRecoveryWithoutTheOriginalErpWindow() {
        var browser = new HandoffBrowser();
        browser.firstClick = () -> browser.handles.remove("erp");
        Assert.expectThrows(TimeoutException.class, browser::enter);
        Assert.assertEquals(browser.events, List.of("click"));
    }

    @Test
    public void doesNotTouchUnexpectedWindowsOrFollowAnUntrustedSameTabRedirect() {
        var browser = new HandoffBrowser();
        browser.firstClick = () -> browser.handles.addAll(List.of("one", "two"));
        Assert.expectThrows(IllegalStateException.class, browser::enter);
        Assert.assertEquals(browser.events, List.of("click"));
        var redirected = new HandoffBrowser();
        redirected.firstClick = () -> redirected.erpPage = "https://unknown.example.invalid";
        Assert.expectThrows(IllegalStateException.class, redirected::enter);
        Assert.assertEquals(redirected.events, List.of("click"));
    }

    private static final class HandoffBrowser extends RemoteWebDriver implements HasCdp {
        static final String ERP = "https://erp.example.invalid/#/home";
        static final String HR = "https://hr.example.invalid/";
        final Set<String> handles = new HashSet<>(Set.of("erp", "unrelated"));
        final List<String> events = new ArrayList<>();
        String active = "erp";
        String erpPage = ERP;
        String backPage = ERP;
        boolean authenticated = true;
        boolean latePopup;
        boolean rendererFailed;
        Runnable nextClick = () -> handles.add("ready");
        Runnable firstClick = nextClick;

        void enter() {
            try {
                new HrWorkspace(this, Duration.ZERO).enterFrom(ERP);
                HrWorkspace.requireOrigin(this);
                Assert.assertEquals(active, "ready");
                Assert.assertEquals(handles, Set.of("erp", "unrelated", "ready"));
            } finally {
                HrWorkspace.release(this);
            }
        }

        public String getWindowHandle() {
            return active;
        }

        public Set<String> getWindowHandles() {
            if (rendererFailed)
                throw new TimeoutException("Timed out receiving message from renderer");
            return Set.copyOf(handles);
        }

        public String getCurrentUrl() {
            return active.equals("erp") ? erpPage : HR;
        }

        public List<WebElement> findElements(By by) {
            Assert.assertEquals(getCurrentUrl(), ERP);
            return List.of(
                    new RemoteWebElement() {
                        public boolean isDisplayed() {
                            return true;
                        }

                        public String getText() {
                            return "شئون الموظفين";
                        }

                        public String getDomProperty(String name) {
                            return HR;
                        }

                        public void click() {
                            Runnable action = events.isEmpty() ? firstClick : nextClick;
                            events.add("click");
                            action.run();
                        }
                    });
        }

        public Object executeScript(String script, Object... arguments) {
            if (script.contains("window.name")) return "";
            if (getCurrentUrl().equals(ERP)) {
                events.add("auth");
                return authenticated;
            }
            if (script.contains("documentState:")) return Map.of("authenticated", false);
            if (script.contains("v?._isMounted")) events.add("dashboard");
            return active.equals("ready");
        }

        public Map<String, Object> executeCdpCommand(String command, Map<String, Object> params) {
            Assert.assertEquals(command, "Network.clearBrowserCache");
            Assert.assertEquals(getCurrentUrl(), ERP);
            events.add("cache");
            return Map.of();
        }

        public void close() {
            events.add("close:" + active);
            handles.remove(active);
        }

        protected Response execute(CommandPayload command) {
            switch (command.getName()) {
                case DriverCommand.SWITCH_TO_WINDOW -> {
                    String target = command.getParameters().get("handle").toString();
                    if (target.equals("disappearing")) {
                        handles.remove(target);
                        throw new NoSuchWindowException("Closed during handoff");
                    }
                    Assert.assertTrue(handles.contains(target));
                    active = target;
                }
                case DriverCommand.GO_BACK -> {
                    events.add("back");
                    erpPage = backPage;
                }
                case DriverCommand.REFRESH -> {
                    Assert.assertEquals(getCurrentUrl(), ERP);
                    events.add("refresh");
                    if (latePopup) handles.add("late");
                }
                default -> throw new AssertionError(command.getName());
            }
            return new Response();
        }
    }

    @Test
    public void clicksOnlyOneVisibleBranchWithoutPointerActions() {
        class Option extends RemoteWebElement {
            boolean visible;
            int clicks;

            public boolean isDisplayed() {
                return visible;
            }

            public boolean isEnabled() {
                return true;
            }

            public void click() {
                clicks++;
            }
        }
        var first = new Option();
        var second = new Option();
        var locator = By.id("branch");
        var driver =
                new RemoteWebDriver() {
                    public List<WebElement> findElements(By by) {
                        Assert.assertEquals(by, locator);
                        return List.of(first, second);
                    }
                };
        Assert.assertFalse(HrWorkspace.clickBranchOption(driver, locator));
        second.visible = true;
        Assert.assertTrue(HrWorkspace.clickBranchOption(driver, locator));
        first.visible = true;
        Assert.expectThrows(
                IllegalStateException.class, () -> HrWorkspace.clickBranchOption(driver, locator));
        Assert.assertEquals(first.clicks, 0);
        Assert.assertEquals(second.clicks, 1);
    }

    @Test
    public void normalizesHomeAndEmployeePathsWithoutLosingTheRootSlash() {
        for (String root : java.util.List.of("", "/", "///"))
            Assert.assertEquals(HrWorkspaceNavigation.normalizedRoute(root), "/");
        for (String employees : java.util.List.of("employees", "/employees", "employees/"))
            Assert.assertEquals(HrWorkspaceNavigation.normalizedRoute(employees), "/employees");
        Assert.assertEquals(
                HrWorkspaceNavigation.normalizedRoute("/employees/edit/owned/"),
                "/employees/edit/owned");
    }

    @Test
    public void permitsStandardHttpsUpgradeButRequiresExplicitTrustForAnotherOrigin() {
        String link = "http://hr.example.invalid";
        String redirect = "https://workspace.example.invalid";
        Assert.assertTrue(
                HrWorkspace.trustedEntryOrigin(
                        "https://hr.example.invalid/#/employees", link, null));
        Assert.assertFalse(
                HrWorkspace.trustedEntryOrigin(link, "https://hr.example.invalid", null));
        Assert.assertFalse(
                HrWorkspace.trustedEntryOrigin("https://hr.example.invalid:8443", link, null));
        Assert.assertFalse(HrWorkspace.trustedEntryOrigin(redirect, link, null));
        Assert.assertTrue(
                HrWorkspace.trustedEntryOrigin(redirect + "/#/employees", link, redirect));
    }

    @Test
    public void hrHandoffPinsLinkOriginWithoutRetainingSsoParameters() {
        String erp = "https://tenant.example.invalid/erp/#/dashboard";
        String expected =
                HrWorkspace.linkOrigin(
                        erp, "//hr.tenant.example.invalid:8443/hr?tempToken=synthetic");
        Assert.assertEquals(expected, "https://hr.tenant.example.invalid:8443");
        HrWorkspace.requireOrigin("https://hr.tenant.example.invalid:8443/#/employees", expected);
        Assert.expectThrows(
                IllegalStateException.class,
                () ->
                        HrWorkspace.requireOrigin(
                                "https://hr.tenant.example.invalid/#/employees", expected));
        Assert.expectThrows(
                IllegalStateException.class, () -> HrWorkspace.requireOrigin(expected, erp));
        Assert.assertTrue(HrWorkspace.sameOrigin("https://TENANT.example.invalid:443/erp", erp));
        Assert.expectThrows(IllegalStateException.class, () -> HrWorkspace.linkOrigin(erp, "#"));
        Assert.expectThrows(
                IllegalStateException.class,
                () -> HrWorkspace.linkOrigin(erp, "javascript:void(0)"));
    }
}
