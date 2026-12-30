package Plugin_ERP.System_Modules.Login.Coverage;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class KitchenOrderCompletionOwnershipTest {
    @Test
    public void onlyTheActiveCheckboxOnTheExactCardReceivesSpaceOnce() {
        var marked = new AtomicBoolean();
        var ambiguous = new AtomicBoolean();
        var target =
                (WebElement)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebElement.class},
                                (proxy, method, args) ->
                                        switch (method.getName()) {
                                            case "isEnabled" -> true;
                                            case "isSelected" -> marked.get();
                                            case "sendKeys" -> {
                                                Assert.assertEquals(
                                                        (CharSequence[]) args[0],
                                                        new CharSequence[] {Keys.SPACE});
                                                Assert.assertFalse(marked.getAndSet(true));
                                                yield null;
                                            }
                                            default -> throw new AssertionError(method.getName());
                                        });
        var inactive =
                (WebElement)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebElement.class},
                                (proxy, method, args) -> {
                                    throw new AssertionError("Touched inactive line control");
                                });
        var card =
                (WebElement)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebElement.class},
                                (proxy, method, args) -> {
                                    if (method.getName().equals("isDisplayed")) return true;
                                    Assert.assertEquals(method.getName(), "findElements");
                                    Assert.assertTrue(args[0].toString().contains(".//tr["));
                                    Assert.assertTrue(args[0].toString().contains("owned-item"));
                                    return List.of(inactive, target);
                                });
        var driver =
                (WebDriver)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebDriver.class, JavascriptExecutor.class},
                                (proxy, method, args) -> {
                                    if (method.getName().equals("findElements")) {
                                        Assert.assertTrue(args[0].toString().contains("# 14"));
                                        return List.of(card);
                                    }
                                    Assert.assertEquals(method.getName(), "executeScript");
                                    if (args[0].toString().contains("scrollIntoView")) return null;
                                    Assert.assertTrue(
                                            args[0].toString().contains("getClientRects"));
                                    return ambiguous.get() || ((Object[]) args[1])[0] == target;
                                });
        String xpath = KitchenOrdersBoardPage.cardXpath("14", "owned-item");
        var input = KitchenOrderCompletionPage.lineCheckbox(driver, xpath, "owned-item");
        Assert.assertSame(input, target);
        KitchenOrderCompletionPage.selectLine(input);
        KitchenOrderCompletionPage.selectLine(input);
        Assert.assertTrue(marked.get());
        ambiguous.set(true);
        Assert.expectThrows(
                IllegalStateException.class,
                () -> KitchenOrderCompletionPage.lineCheckbox(driver, xpath, "owned-item"));
    }

    private Map<String, Object> projection(String id, String code, Object line) {
        return Map.of("id", id, "code", code, "lines", List.of(line));
    }

    @Test
    public void projectedOrderRequiresIndependentDetailOwnershipEvenWhenEveryListedFieldMatches() {
        var listed =
                Map.<String, Object>of(
                        "id",
                        "owned-id",
                        "code",
                        "1",
                        "notes",
                        "QA-SP-owned",
                        "lines",
                        List.of(Map.of("itemId", "owned-item")));
        Assert.assertTrue(
                KitchenOrderCompletionPage.ownedMetadata(
                        listed, "owned-id", "1", "QA-SP-owned", "owned-item", true));
        Assert.assertFalse(
                KitchenOrderCompletionPage.ownedMetadata(
                        listed, "owned-id", "1", "QA-SP-owned", "owned-item", false));
    }

    @Test
    public void
            omittedKitchenProjectionFieldsRequirePositiveDetailsAndNeverPermitConflictingIdentity() {
        var minimal = projection("owned-id", "1", Map.of("lineSerial", 1));
        Assert.assertTrue(
                KitchenOrderCompletionPage.ownedMetadata(
                        minimal, "owned-id", "1", "QA-SP-owned", "owned-item", true));
        Assert.assertFalse(
                KitchenOrderCompletionPage.ownedMetadata(
                        minimal, "owned-id", "1", "QA-SP-owned", "owned-item", false));
        Assert.assertFalse(
                KitchenOrderCompletionPage.ownedMetadata(
                        minimal, "other-id", "1", "QA-SP-owned", "owned-item", true));
        Assert.assertFalse(
                KitchenOrderCompletionPage.ownedMetadata(
                        minimal, "owned-id", "2", "QA-SP-owned", "owned-item", true));
        Assert.assertFalse(
                KitchenOrderCompletionPage.ownedMetadata(
                        projection("owned-id", "1", Map.of("itemId", "foreign-item")),
                        "owned-id",
                        "1",
                        "QA-SP-owned",
                        "owned-item",
                        true));
        Assert.assertFalse(
                KitchenOrderCompletionPage.ownedMetadata(
                        Map.of(
                                "id",
                                "owned-id",
                                "code",
                                "1",
                                "notes",
                                "foreign-marker",
                                "lines",
                                List.of(Map.of("itemId", "owned-item"))),
                        "owned-id",
                        "1",
                        "QA-SP-owned",
                        "owned-item",
                        true));
        Assert.assertFalse(
                KitchenOrderCompletionPage.ownedMetadata(
                        Map.of("id", "owned-id", "code", "1", "lines", List.of()),
                        "owned-id",
                        "1",
                        "QA-SP-owned",
                        "owned-item",
                        true));
    }
}
