/* شرح الملف: يتأكد أن البحث عن السند يستخدم عمود الكود في جدوله نفسه، حتى لو كانت الشاشة تعرض جدولًا آخر. */
package Plugin_ERP.System_Modules.Login.FinancialMovements;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.List;

public class FinancialRecordListTest {
    @Test
    public void retainedSettlementReportsItsMarkerInsteadOfAnOpaqueCondition() {
        WebElement row =
                element(
                        (method, args) ->
                                switch (method) {
                                    case "isDisplayed" -> true;
                                    case "findElements" -> List.of(text("owned settlement"));
                                    default -> null;
                                });
        WebDriver driver =
                (WebDriver)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebDriver.class},
                                (proxy, method, args) ->
                                        method.getName().equals("findElements")
                                                ? List.of(row)
                                                : null);
        var wait = new WebDriverWait(driver, Duration.ofMillis(30));
        wait.pollingEvery(Duration.ofMillis(5));
        var list = new FinancialRecordList(null, driver, wait);
        TimeoutException failure =
                Assert.expectThrows(
                        TimeoutException.class, () -> list.waitForRemoval("owned settlement"));
        Assert.assertTrue(failure.getMessage().contains("owned settlement"));
        Assert.assertTrue(failure.getMessage().contains("التخصيص"));
    }

    private WebElement text(String value) {
        return element(
                (method, args) ->
                        (method.equals("getDomProperty") || method.equals("getText"))
                                ? value
                                : null);
    }

    private interface Answer {
        Object call(String method, Object[] args);
    }

    private WebElement element(Answer answer) {
        return (WebElement)
                Proxy.newProxyInstance(
                        getClass().getClassLoader(),
                        new Class<?>[] {WebElement.class},
                        (proxy, method, args) -> answer.call(method.getName(), args));
    }

    @Test
    public void codeColumnBelongsToTheRowsTable() {
        WebElement table =
                element(
                        (method, args) ->
                                method.equals("findElements")
                                        ? List.of(text("التاريخ"), text("الكود"))
                                        : null);
        WebElement row =
                element(
                        (method, args) ->
                                switch (method) {
                                    case "findElement" -> table;
                                    case "findElements" -> List.of(text("2026-10-30"), text("42"));
                                    default -> null;
                                });
        WebDriver driver =
                (WebDriver)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebDriver.class},
                                (proxy, method, args) -> {
                                    if (method.getName().equals("findElements"))
                                        return List.of(text("الكود"));
                                    return null;
                                });
        var list = new FinancialRecordList(null, driver, null);
        list.identifyMovement("owned", "42");
        Assert.assertTrue(list.matchesOwnedRow(row, "owned"));
        list.identifyMovement("another", "43");
        Assert.assertFalse(list.matchesOwnedRow(row, "another"));
    }

    @org.testng.annotations.DataProvider
    public Object[][] taxAssets() {
        return new Object[][] {
            {"/img/check.abc.png", true},
            {"/img/x.abc.png", false},
            {"https://example.invalid/img/check.abc.png?v=1", true},
            {"/img/x.abc.png?v=2", false}
        };
    }

    @Test(dataProvider = "taxAssets")
    public void readsTaxFlagFromItsOwnColumnWithoutDependingOnAssetHash(
            String source, boolean expected) {
        Assert.assertEquals(
                taxList(List.of("الكود", "خاضع للضريبة"), List.of(source)).taxApplied("owned"),
                expected);
    }

    @Test
    public void missingAndAmbiguousTaxEvidenceIsRejected() {
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        taxList(List.of("الكود", "الحالة"), List.of("/img/check.a.png"))
                                .taxApplied("owned"));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        taxList(
                                        List.of("خاضع للضريبة", "خاضع للضريبة"),
                                        List.of("/img/check.a.png"))
                                .taxApplied("owned"));
        Assert.expectThrows(
                AssertionError.class,
                () -> taxList(List.of("الكود", "خاضع للضريبة"), List.of()).taxApplied("owned"));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        taxList(
                                        List.of("الكود", "خاضع للضريبة"),
                                        List.of("/img/check.a.png", "/img/x.a.png"))
                                .taxApplied("owned"));
    }

    @Test
    public void unknownTaxSymbolCannotPassAsUntaxable() {
        var failure =
                Assert.expectThrows(
                        AssertionError.class,
                        () ->
                                taxList(
                                                List.of("الكود", "خاضع للضريبة"),
                                                List.of("/img/unknown.a.png"))
                                        .taxApplied("owned"));
        Assert.assertTrue(failure.getMessage().contains("غير معروفة"));
    }

    private FinancialRecordList taxList(List<String> headings, List<String> sources) {
        var table =
                element(
                        (method, args) ->
                                method.equals("findElements")
                                        ? headings.stream().map(this::text).toList()
                                        : null);
        var icons =
                sources.stream()
                        .map(
                                src ->
                                        element(
                                                (method, args) ->
                                                        switch (method) {
                                                            case "isDisplayed" -> true;
                                                            case "getDomAttribute" -> src;
                                                            default -> null;
                                                        }))
                        .toList();
        var flag = element((method, args) -> method.equals("findElements") ? icons : "");
        var cells = List.of(text("owned"), flag);
        var row =
                element(
                        (method, args) ->
                                switch (method) {
                                    case "isDisplayed" -> true;
                                    case "findElement" -> table;
                                    case "findElements" -> cells;
                                    default -> null;
                                });
        var driver =
                (WebDriver)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebDriver.class},
                                (proxy, method, args) ->
                                        method.getName().equals("findElements")
                                                ? List.of(row)
                                                : null);
        return new FinancialRecordList(
                null, driver, new WebDriverWait(driver, Duration.ofMillis(50)));
    }
}
