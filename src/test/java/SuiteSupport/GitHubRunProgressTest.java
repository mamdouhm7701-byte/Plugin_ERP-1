/* شرح الملف: يراجع وضوح سجل التقدم وعدم كشف تفاصيل الأخطاء الخاصة أو تغيير نتائج الحالات. */
package SuiteSupport;

import org.json.JSONObject;
import org.testng.*;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.xml.*;

import java.io.*;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;

public final class GitHubRunProgressTest {
    @Test
    public void keepsCombinedTotalsAcrossErpAndHrEnginesWithoutReaddingCompletedCases()
            throws Exception {
        Path preview =
                Files.createTempDirectory(
                        Files.createDirectories(Path.of("target")), "hr-level-progress-");
        String previousStudio = System.getProperty("erp.react.studio");
        String previousPreview = System.getProperty("erp.studio.preview.dir");
        try {
            System.setProperty("erp.react.studio", "true");
            System.setProperty("erp.studio.preview.dir", preview.toString());
            var plans = new java.util.ArrayList<XmlSuite>();
            for (String stage : List.of("ERP", "HR")) {
                var suite = new XmlSuite();
                suite.setName(stage);
                var group = new XmlTest(suite);
                group.setName(stage);
                group.setXmlClasses(List.of(new XmlClass(PlanCase.class)));
                plans.add(suite);
            }
            try (var progress = new GitHubRunProgress()) {
                progress.plan(List.of(plans.get(1)));
                for (var suite : plans) {
                    var engine = BusinessStabilityChild.engine();
                    engine.setUseDefaultListeners(false);
                    engine.setXmlSuites(List.of(suite));
                    engine.addListener(progress);
                    engine.run();
                    Assert.assertEquals(engine.getStatus(), 0);
                    var state = new JSONObject(Files.readString(preview.resolve("state.json")));
                    Assert.assertEquals(state.getInt("totalCases"), 2);
                    Assert.assertEquals(
                            state.getInt("remainingCases"), suite.getName().equals("ERP") ? 1 : 0);
                }
                progress.plan(plans);
                var state = new JSONObject(Files.readString(preview.resolve("state.json")));
                Assert.assertEquals(state.getInt("totalCases"), 2);
                Assert.assertEquals(state.getInt("remainingCases"), 0);
                Assert.assertEquals(state.getInt("passed"), 4);
            }
        } finally {
            if (previousStudio == null) System.clearProperty("erp.react.studio");
            else System.setProperty("erp.react.studio", previousStudio);
            if (previousPreview == null) System.clearProperty("erp.studio.preview.dir");
            else System.setProperty("erp.studio.preview.dir", previousPreview);
        }
    }

    @Test
    public void publishesTheWholePlanBeforeExecutionAndCountsMultipleRowsOnce() throws Exception {
        Path preview =
                Files.createTempDirectory(
                        Files.createDirectories(Path.of("target")), "plan-progress-");
        String previousStudio = System.getProperty("erp.react.studio");
        String previousPreview = System.getProperty("erp.studio.preview.dir");
        try {
            System.setProperty("erp.react.studio", "true");
            System.setProperty("erp.studio.preview.dir", preview.toString());
            var engine = BusinessStabilityChild.engine();
            engine.setUseDefaultListeners(false);
            engine.addListener(
                    new IAlterSuiteListener() {
                        @Override
                        public void alter(List<XmlSuite> suites) {
                            suites.clear();
                            for (int i = 1; i <= 2; i++) {
                                var suite = new XmlSuite();
                                suite.setName("Plan round " + i);
                                var group = new XmlTest(suite);
                                group.setName("Cases");
                                group.setXmlClasses(List.of(new XmlClass(PlanCase.class)));
                                suites.add(suite);
                            }
                        }
                    });
            try (var progress = new GitHubRunProgress()) {
                engine.addListener(progress);
                engine.addListener(
                        new IInvokedMethodListener() {
                            @Override
                            public void beforeInvocation(
                                    IInvokedMethod method, ITestResult result) {
                                if (!method.isTestMethod()) return;
                                try {
                                    var state =
                                            new JSONObject(
                                                    Files.readString(
                                                            preview.resolve("state.json")));
                                    Assert.assertEquals(state.getInt("totalCases"), 2);
                                    int row = (Integer) result.getParameters()[0];
                                    int round =
                                            result.getTestContext()
                                                            .getSuite()
                                                            .getName()
                                                            .endsWith("1")
                                                    ? 1
                                                    : 2;
                                    Assert.assertEquals(
                                            state.getInt("remainingCases"), 4 - round - row);
                                } catch (IOException failure) {
                                    throw new AssertionError(failure);
                                }
                            }
                        });
                engine.run();
                Assert.assertEquals(engine.getStatus(), 0);
                var state = new JSONObject(Files.readString(preview.resolve("state.json")));
                Assert.assertEquals(state.getInt("totalCases"), 2);
                Assert.assertEquals(state.getInt("remainingCases"), 0);
                Assert.assertEquals(state.getInt("passed"), 4);
            }
        } finally {
            if (previousStudio == null) System.clearProperty("erp.react.studio");
            else System.setProperty("erp.react.studio", previousStudio);
            if (previousPreview == null) System.clearProperty("erp.studio.preview.dir");
            else System.setProperty("erp.studio.preview.dir", previousPreview);
        }
    }

    public static final class PlanCase {
        @DataProvider
        public Object[][] rows() {
            return new Object[][] {{1}, {2}};
        }

        @Test(dataProvider = "rows")
        public void recordsRows(int row) {
            Assert.assertTrue(row > 0);
        }
    }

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
