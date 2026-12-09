package Plugin_ERP.System_Modules.Login.Invoice;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.openqa.selenium.*;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Prevent repeated-item edits from silently changing the first row twice. */
public final class SalesLineOccurrenceTest {
    @Test
    public void secondOccurrenceIgnoresHiddenRowsAndLeavesFirstRowUntouched() {
        var edits = new ArrayList<String>();
        var page = page(edits);
        page.slSetLine("owned-item", 1, "الكمية", "6");
        Assert.assertEquals(edits, List.of("second"));
    }

    @Test
    public void existingOverloadStillEditsTheFirstVisibleRow() {
        var edits = new ArrayList<String>();
        page(edits).slSetLine("owned-item", "الكمية", "6");
        Assert.assertEquals(edits, List.of("first"));
    }

    @Test
    public void negativeOccurrenceCannotEditAnyRow() {
        var edits = new ArrayList<String>();
        var page = page(edits);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> page.slSetLine("owned-item", -1, "الكمية", "6"));
        Assert.assertTrue(edits.isEmpty());
    }

    private static SalesModulePage page(List<String> edits) {
        var header =
                element(
                        (name, args) ->
                                switch (name) {
                                    case "getDomProperty" -> "الكمية";
                                    case "getDomAttribute" -> "1";
                                    default -> throw new AssertionError(name);
                                });
        var table =
                element(
                        (name, args) ->
                                switch (name) {
                                    case "findElements" -> List.of(header);
                                    default -> throw new AssertionError(name);
                                });
        var rows =
                List.of(
                        row("hidden", false, table, edits),
                        row("first", true, table, edits),
                        row("second", true, table, edits));
        WebDriver driver =
                (WebDriver)
                        Proxy.newProxyInstance(
                                SalesLineOccurrenceTest.class.getClassLoader(),
                                new Class<?>[] {WebDriver.class},
                                (proxy, method, args) ->
                                        switch (method.getName()) {
                                            case "findElements" -> rows;
                                            case "toString" -> "offline-line-driver";
                                            default -> throw new AssertionError(method.getName());
                                        });
        return new SalesModulePage(driver) {
            @Override
            protected Object js(String script, Object... args) {
                return null;
            }
        };
    }

    private static WebElement row(
            String label, boolean visible, WebElement table, List<String> edits) {
        var input =
                element(
                        (name, args) ->
                                switch (name) {
                                    case "isDisplayed", "isEnabled" -> true;
                                    case "click" -> null;
                                    case "getDomProperty" -> "1";
                                    case "sendKeys" -> {
                                        edits.add(label);
                                        yield null;
                                    }
                                    default -> throw new AssertionError(name);
                                });
        return element(
                (name, args) ->
                        switch (name) {
                            case "isDisplayed" -> visible;
                            case "findElement" -> table;
                            case "findElements" -> List.of(input);
                            default -> throw new AssertionError(name);
                        });
    }

    @FunctionalInterface
    private interface Call {
        Object invoke(String method, Object[] arguments);
    }

    private static WebElement element(Call call) {
        return (WebElement)
                Proxy.newProxyInstance(
                        SalesLineOccurrenceTest.class.getClassLoader(),
                        new Class<?>[] {WebElement.class},
                        (proxy, method, args) -> call.invoke(method.getName(), args));
    }
}
