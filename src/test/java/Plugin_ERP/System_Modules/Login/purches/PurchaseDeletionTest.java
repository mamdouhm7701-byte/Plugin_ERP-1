package Plugin_ERP.System_Modules.Login.purches;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class PurchaseDeletionTest {
    private static WebDriver driver() {
        return driver(false);
    }

    private static WebDriver driver(boolean disabled) {
        WebElement control =
                (WebElement)
                        Proxy.newProxyInstance(
                                PurchaseDeletionTest.class.getClassLoader(),
                                new Class<?>[] {WebElement.class},
                                (proxy, method, args) ->
                                        switch (method.getName()) {
                                            case "isDisplayed" -> true;
                                            case "isEnabled" -> !disabled;
                                            default -> null;
                                        });
        return (WebDriver)
                Proxy.newProxyInstance(
                        PurchaseDeletionTest.class.getClassLoader(),
                        new Class<?>[] {WebDriver.class, JavascriptExecutor.class},
                        (proxy, method, args) -> {
                            return switch (method.getName()) {
                                case "findElements" ->
                                        disabled
                                                        && args[0].toString()
                                                                .contains(
                                                                        "data-action-type='delete'")
                                                ? List.of(control)
                                                : List.of();
                                case "getWindowHandle" -> "offline-window";
                                case "getWindowHandles" -> Set.of("offline-window");
                                case "toString" -> "offline-driver";
                                case "hashCode" -> System.identityHashCode(proxy);
                                case "equals" -> proxy == args[0];
                                default -> null;
                            };
                        });
    }

    private static final class Page extends PurchaseModulePage {
        List<Map<String, Object>> rows = List.of(Map.of("id", "owned-7", "code", "1"));
        final List<By> clicks = new ArrayList<>();
        boolean unavailable, dismissed, verifiedAbsent;

        Page(WebDriver driver) {
            super(driver);
        }

        @Override
        public void puListScope(String supplier) {}

        @Override
        public void puListText(String name, String code) {}

        @Override
        public List<Map<String, Object>> puListRows() {
            return rows;
        }

        @Override
        protected void puClick(By locator) {
            clicks.add(locator);
            if (unavailable) throw new TimeoutException("Inherited list-filter message");
        }

        @Override
        public void puDismiss() {
            dismissed = true;
        }

        @Override
        public void puWaitListIds(Set<Object> expected) {
            Assert.assertTrue(expected.isEmpty());
            verifiedAbsent = true;
        }
    }

    @Test
    public void deletesByVerifiedRecordIdentityAndChecksAbsenceAfterConfirmation() {
        var driver = driver();
        var page = new Page(driver);
        new PurchaseDocumentTransitions(
                        page, driver, new WebDriverWait(driver, Duration.ofMillis(1)))
                .puDeleteOwned("QA-PU-owned-supplier", "1");
        Assert.assertEquals(page.clicks.size(), 2);
        Assert.assertTrue(page.clicks.getFirst().toString().contains("owned-7"));
        Assert.assertFalse(page.clicks.getFirst().toString().contains("normalize-space"));
        Assert.assertTrue(page.clicks.getLast().toString().contains("swal2-confirm"));
        Assert.assertTrue(page.dismissed);
        Assert.assertTrue(page.verifiedAbsent);
    }

    @Test
    public void unavailableDeleteNeverClicksConfirmationOrReportsAbsence() {
        var driver = driver();
        var page = new Page(driver);
        page.unavailable = true;
        var failure =
                Assert.expectThrows(
                        TimeoutException.class,
                        () ->
                                new PurchaseDocumentTransitions(
                                                page,
                                                driver,
                                                new WebDriverWait(driver, Duration.ofMillis(1)))
                                        .puDeleteOwned("QA-PU-owned-supplier", "1"));
        Assert.assertTrue(failure.getMessage().contains("Delete control"));
        Assert.assertNotNull(failure.getCause());
        Assert.assertEquals(page.clicks.size(), 1);
        Assert.assertFalse(page.dismissed);
        Assert.assertFalse(page.verifiedAbsent);
    }

    @Test
    public void nativeDisabledDeleteIsReportedAsDisabledWithoutAnyConfirmationClick() {
        var driver = driver(true);
        var page = new Page(driver);
        page.unavailable = true;
        var failure =
                Assert.expectThrows(
                        TimeoutException.class,
                        () ->
                                new PurchaseDocumentTransitions(
                                                page,
                                                driver,
                                                new WebDriverWait(driver, Duration.ofMillis(1)))
                                        .puDeleteOwned("QA-PU-owned-supplier", "1"));
        Assert.assertTrue(failure.getMessage().contains("application keeps"));
        Assert.assertTrue(failure.getMessage().contains("disabled"));
        Assert.assertEquals(page.clicks.size(), 1);
        Assert.assertFalse(page.verifiedAbsent);
    }

    @Test
    public void ambiguousOrWrongCodesNeverReachDelete() {
        var driver = driver();
        var page = new Page(driver);
        for (var rows :
                List.of(
                        List.<Map<String, Object>>of(
                                Map.of("id", "a", "code", "1"), Map.of("id", "b", "code", "1")),
                        List.<Map<String, Object>>of(Map.of("id", "a", "code", "2")))) {
            page.rows = rows;
            Assert.expectThrows(
                    TimeoutException.class,
                    () ->
                            new PurchaseDocumentTransitions(
                                            page,
                                            driver,
                                            new WebDriverWait(driver, Duration.ofMillis(1)))
                                    .puDeleteOwned("QA-PU-owned-supplier", "1"));
        }
        Assert.assertTrue(page.clicks.isEmpty());
    }
}
