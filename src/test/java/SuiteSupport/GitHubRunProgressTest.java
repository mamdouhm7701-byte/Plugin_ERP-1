/* شرح الملف: يراجع وضوح سجل التقدم وعدم كشف تفاصيل الأخطاء الخاصة أو تغيير نتائج الحالات. */
package SuiteSupport;

import java.io.*;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import org.testng.*;
import org.testng.annotations.Test;

public final class GitHubRunProgressTest {
    private static ITestResult result(String name, int status) {
        var type =
                (ITestClass)
                        Proxy.newProxyInstance(
                                ITestClass.class.getClassLoader(),
                                new Class<?>[] {ITestClass.class},
                                (proxy, method, args) ->
                                        switch (method.getName()) {
                                            case "getName" -> GitHubRunProgressTest.class.getName();
                                            case "getRealClass" -> GitHubRunProgressTest.class;
                                            default -> null;
                                        });
        var testMethod =
                (ITestNGMethod)
                        Proxy.newProxyInstance(
                                ITestNGMethod.class.getClassLoader(),
                                new Class<?>[] {ITestNGMethod.class},
                                (proxy, method, args) ->
                                        method.getName().equals("getMethodName") ? name : null);
        return (ITestResult)
                Proxy.newProxyInstance(
                        ITestResult.class.getClassLoader(),
                        new Class<?>[] {ITestResult.class},
                        (proxy, method, args) ->
                                switch (method.getName()) {
                                    case "getTestClass" -> type;
                                    case "getMethod" -> testMethod;
                                    case "getStatus" -> status;
                                    case "getThrowable" ->
                                            new AssertionError("private-failure-payload");
                                    case "hashCode" -> System.identityHashCode(proxy);
                                    case "equals" -> proxy == args[0];
                                    default -> null;
                                });
    }

    @Test
    public void progressPreservesOutcomesAndDoesNotPrintFailurePayloads() {
        var bytes = new ByteArrayOutputStream();
        var success = result("succeeds", ITestResult.SUCCESS);
        var failure = result("fails", ITestResult.FAILURE);
        var skipped = result("skips", ITestResult.SKIP);
        try (var progress =
                new GitHubRunProgress(new PrintStream(bytes, true, StandardCharsets.UTF_8))) {
            progress.phase("تجهيز بيانات التجربة");
            progress.onTestStart(success);
            progress.reportWaiting();
            progress.onTestSuccess(success);
            progress.onTestStart(failure);
            progress.onTestFailure(failure);
            progress.onTestSkipped(skipped);
            progress.phase("تنظيف بيانات التجربة");
        }
        String log = bytes.toString(StandardCharsets.UTF_8);
        Assert.assertTrue(log.contains("نجح 1 | فشل 1 | لم ينفذ 1"), log);
        Assert.assertTrue(log.contains("[بدأت الحالة"), log);
        Assert.assertTrue(log.contains("[جاري]"), log);
        Assert.assertTrue(log.contains("تجهيز بيانات التجربة"), log);
        Assert.assertTrue(log.contains("تنظيف بيانات التجربة"), log);
        Assert.assertFalse(log.contains("private-failure-payload"), log);
        Assert.assertEquals(failure.getStatus(), ITestResult.FAILURE);
        Assert.assertEquals(skipped.getStatus(), ITestResult.SKIP);
    }
}
