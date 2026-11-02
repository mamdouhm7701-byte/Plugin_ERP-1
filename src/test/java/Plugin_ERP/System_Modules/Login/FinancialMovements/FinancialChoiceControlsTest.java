/* شرح الملف: يراجع أن اختيار المندوب أو طريقة الدفع لا يُعد مكتملًا قبل ظهوره في الحقل. يغطي تأخر ظهور الاختيار وفقدانه وتكراره، ويحافظ على سبب الفشل الأصلي إذا تعذر جمع الدليل. لا يحتاج فتح البرنامج أو إنشاء بيانات. */
package Plugin_ERP.System_Modules.Login.FinancialMovements;

import Plugin_ERP.Util.FormInteractions;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.List;

public final class FinancialChoiceControlsTest {
    @Test
    public void waitsForRetainedSelectionWithoutClickingTheOptionAgain() {
        var harness = new Harness(3, false, false);
        harness.choices().chooseInput(By.id("agent"), "owned");
        Assert.assertTrue(harness.selectionReads >= 3);
        Assert.assertEquals(harness.optionClicks, 1);
    }

    @Test
    public void missingSelectionReportsTheChosenValue() {
        var harness = new Harness(Integer.MAX_VALUE, false, false);
        var failure =
                Assert.expectThrows(
                        TimeoutException.class,
                        () -> harness.choices().chooseInput(By.id("agent"), "owned"));
        Assert.assertTrue(failure.getMessage().contains("الحقل لم يحتفظ بالاختيار المطلوب: owned"));
        Assert.assertEquals(harness.optionClicks, 1);
    }

    @Test
    public void duplicateRetainedSelectionsAreRejected() {
        var harness = new Harness(1, true, false);
        var failure =
                Assert.expectThrows(
                        AssertionError.class,
                        () -> harness.choices().chooseInput(By.id("agent"), "owned"));
        Assert.assertTrue(failure.getMessage().contains("أكثر من اختيار مطابق"));
    }

    @Test
    public void evidenceFailureDoesNotReplaceTheSelectionTimeout() {
        var harness = new Harness(Integer.MAX_VALUE, false, true);
        var failure =
                Assert.expectThrows(
                        TimeoutException.class,
                        () -> harness.choices().chooseInput(By.id("agent"), "owned"));
        Assert.assertTrue(failure.getMessage().contains("owned"));
        Assert.assertEquals(failure.getSuppressed().length, 1);
        Assert.assertSame(failure.getSuppressed()[0], harness.evidenceFailure);
    }

    private interface Answer {
        Object call(String method, Object[] args);
    }

    private static WebElement element(Answer answer) {
        return (WebElement)
                Proxy.newProxyInstance(
                        FinancialChoiceControlsTest.class.getClassLoader(),
                        new Class<?>[] {WebElement.class},
                        (proxy, method, args) -> answer.call(method.getName(), args));
    }

    private static final class Harness {
        final int appearsOnRead;
        final boolean duplicate, failEvidence;
        int optionClicks, selectionReads;
        final JavascriptException evidenceFailure = new JavascriptException("evidence unavailable");
        final WebElement selected =
                element(
                        (method, args) ->
                                switch (method) {
                                    case "isDisplayed" -> true;
                                    case "getText" -> "owned";
                                    default -> null;
                                });
        final WebElement picker =
                element(
                        (method, args) -> {
                            if (!method.equals("findElements")) throw new AssertionError(method);
                            return retained();
                        });
        final WebElement input =
                element(
                        (method, args) ->
                                switch (method) {
                                    case "isDisplayed", "isEnabled" -> true;
                                    case "getDomProperty" -> "owned";
                                    case "getDomAttribute" -> "agent-options";
                                    case "findElement" -> picker;
                                    default -> throw new AssertionError(method);
                                });
        final WebElement option =
                element(
                        (method, args) ->
                                switch (method) {
                                    case "isDisplayed" -> true;
                                    case "getText" -> "owned";
                                    case "click" -> {
                                        optionClicks++;
                                        yield null;
                                    }
                                    default -> throw new AssertionError(method);
                                });

        Harness(int appearsOnRead, boolean duplicate, boolean failEvidence) {
            this.appearsOnRead = appearsOnRead;
            this.duplicate = duplicate;
            this.failEvidence = failEvidence;
        }

        private List<WebElement> retained() {
            if (++selectionReads < appearsOnRead) return List.of();
            return duplicate ? List.of(selected, selected) : List.of(selected);
        }

        FinancialChoiceControls choices() {
            WebDriver driver =
                    (WebDriver)
                            Proxy.newProxyInstance(
                                    getClass().getClassLoader(),
                                    new Class<?>[] {WebDriver.class, JavascriptExecutor.class},
                                    (proxy, method, args) -> {
                                        if (method.getName().equals("findElements"))
                                            return args[0].toString().contains("//ul")
                                                    ? List.of(option)
                                                    : List.of(input);
                                        if (method.getName().equals("executeScript")) {
                                            if (failEvidence) throw evidenceFailure;
                                            return "[]";
                                        }
                                        throw new AssertionError(method.getName());
                                    });
            var ready = new WebDriverWait(driver, Duration.ofMillis(100));
            var forms = new FormInteractions(ready, ignored -> {});
            ready.pollingEvery(Duration.ofMillis(5));
            return new FinancialChoiceControls(null, driver, ready, forms);
        }
    }
}
