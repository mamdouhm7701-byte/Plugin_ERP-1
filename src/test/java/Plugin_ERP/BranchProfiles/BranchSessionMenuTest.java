package Plugin_ERP.BranchProfiles;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.List;
import org.openqa.selenium.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class BranchSessionMenuTest {
    @Test
    public void closedMenuUsesNativeClickAndReacquiresDelayedOptions() {
        var menu = new Menu();
        menu.delay = 1;
        BranchSessionSelector.selectMenu(menu.driver(), "owned", Duration.ofSeconds(3));
        Assert.assertEquals(menu.clicks, 1);
        Assert.assertEquals(menu.selections, 1);
    }

    @Test
    public void expandedMenuIsNotClosedWhileOptionsHydrate() {
        var menu = new Menu();
        menu.expanded = true;
        menu.delay = 1;
        BranchSessionSelector.selectMenu(menu.driver(), "owned", Duration.ofSeconds(3));
        Assert.assertEquals(menu.clicks, 0);
        Assert.assertEquals(menu.selections, 1);
    }

    @Test
    public void menuClosedByDashboardRerenderIsReopenedBeforeSelection() {
        var menu = new Menu();
        menu.replaceAfterOpen = true;
        BranchSessionSelector.selectMenu(menu.driver(), "owned", Duration.ofSeconds(3));
        Assert.assertEquals(menu.clicks, 2);
        Assert.assertEquals(menu.selections, 1);
    }

    @Test
    public void duplicateVisibleNamesNeverSelectAnArbitraryBranch() {
        var menu = new Menu();
        menu.expanded = true;
        menu.ambiguous = true;
        Assert.expectThrows(
                IllegalStateException.class,
                () -> BranchSessionSelector.selectMenu(menu.driver(), "owned", Duration.ZERO));
        Assert.assertEquals(menu.selections, 0);
    }

    @Test
    public void missingMenuRetainsBoundedDiagnosticFailure() {
        var menu = new Menu();
        menu.missing = true;
        var failure =
                Assert.expectThrows(
                        TimeoutException.class,
                        () ->
                                BranchSessionSelector.selectMenu(
                                        menu.driver(), "owned", Duration.ZERO));
        Assert.assertTrue(failure.getMessage().contains("native menu"));
        Assert.assertEquals(menu.selections, 0);
    }

    private static final class Menu {
        boolean expanded, replaceAfterOpen, ambiguous, missing;
        int clicks, selections, delay;

        WebDriver driver() {
            return proxy(
                    WebDriver.class,
                    (p, m, a) -> {
                        if (m.getName().equals("findElements")) {
                            boolean toggle = a[0].toString().endsWith("[@aria-haspopup='true']");
                            if (missing) return List.of();
                            if (toggle) return List.of(element(true));
                            if (replaceAfterOpen && clicks == 1) {
                                replaceAfterOpen = false;
                                expanded = false;
                            }
                            if (!expanded || delay-- > 0) return List.of();
                            return ambiguous
                                    ? List.of(element(false), element(false))
                                    : List.of(element(false));
                        }
                        throw new AssertionError(m.getName());
                    });
        }

        WebElement element(boolean toggle) {
            return proxy(
                    WebElement.class,
                    (p, m, a) ->
                            switch (m.getName()) {
                                case "isDisplayed" -> true;
                                case "getAttribute" -> Boolean.toString(expanded);
                                case "click" -> {
                                    Assert.assertTrue(toggle);
                                    clicks++;
                                    expanded = !expanded;
                                    yield null;
                                }
                                case "sendKeys" -> {
                                    Assert.assertFalse(
                                            toggle,
                                            "Menu opening must use its native click handler");
                                    selections++;
                                    yield null;
                                }
                                default -> throw new AssertionError(m.getName());
                            });
        }
    }

    private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler) {
        return type.cast(
                Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
    }
}
