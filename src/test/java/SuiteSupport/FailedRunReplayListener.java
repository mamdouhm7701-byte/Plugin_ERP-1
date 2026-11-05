/* شرح الملف: يعيد ربط زر إعادة الفاشل بإعدادات البيزنس المحفوظة، ويمنع إدراج خطوات التجهيز والتنظيف كحالات اختبار. */
package SuiteSupport;

import java.nio.file.*;
import java.util.*;
import org.testng.*;
import org.testng.xml.*;

public class FailedRunReplayListener
        implements IAlterSuiteListener,
                ISuiteListener,
                IMethodInterceptor,
                IInvokedMethodListener,
                IExecutionListener,
                ITestListener {
    private FailedRunMatrixListener delegate;

    FailedRunMatrixListener replay(List<org.json.JSONObject> contexts, Set<String> wanted) {
        return new FailedRunMatrixListener(contexts, wanted);
    }

    static Set<String> selectedMethods(List<XmlSuite> suites) {
        var methods = new TreeSet<String>();
        for (var suite : suites) {
            for (var test : suite.getTests())
                for (var type : test.getXmlClasses())
                    for (var method : type.getIncludedMethods())
                        if (FailedRunStore.isCase(type.getName(), method.getName()))
                            methods.add(type.getName() + "#" + method.getName());
            methods.addAll(selectedMethods(suite.getChildSuites()));
        }
        return methods;
    }

    private static boolean hasRunner(List<XmlSuite> suites) {
        for (var suite : suites) {
            for (String listener : suite.getListeners())
                if (Set.of(
                                BusinessRunListener.class.getName(),
                                BusinessMatrixSuiteListener.class.getName(),
                                XmlReviewSuiteListener.class.getName(),
                                NativeInteractiveSuiteListener.class.getName())
                        .contains(listener)) return true;
            if (hasRunner(suite.getChildSuites())) return true;
        }
        return false;
    }

    static boolean retryFile(String file) {
        if (file == null) return false;
        String name = file.replace('\\', '/');
        return name.endsWith("/testng-failed.xml") || name.equals("testng-failed.xml");
    }

    static boolean retrySuite(XmlSuite suite) {
        if (retryFile(suite.getFileName())) return true;
        String file = Objects.toString(suite.getFileName(), "").replace('\\', '/');
        String name = Objects.toString(suite.getName(), "");
        // IntelliJ uses this filename for ordinary Run/Debug selections as well.
        return (file.equals("temp-testng-customsuite.xml")
                        || file.endsWith("/temp-testng-customsuite.xml"))
                && name.startsWith("Failed suite [")
                && name.endsWith("]");
    }

    @Override
    public void alter(List<XmlSuite> suites) {
        boolean explicit =
                suites.stream()
                        .anyMatch(suite -> "true".equals(suite.getParameter("erp.rerun.failed")));
        if (!explicit && hasRunner(suites)) return;
        if (!explicit && suites.stream().noneMatch(FailedRunReplayListener::retrySuite)) return;
        var wanted = selectedMethods(suites);
        if (!explicit
                && (wanted.isEmpty()
                        || wanted.stream()
                                .anyMatch(
                                        method ->
                                                method.startsWith("HumanResourcesTest.")
                                                        || method.startsWith("SuiteSupport.")
                                                        || method.startsWith("TestSupport."))))
            return;
        if (!Files.isRegularFile(FailedRunStore.root().resolve("latest.json"))) {
            if (explicit)
                throw new IllegalStateException("لا توجد إعدادات تشغيل سابقة محفوظة لإعادة الفاشل");
            return;
        }
        try {
            var contexts = FailedRunStore.latest();
            var saved = new HashSet<String>();
            for (var context : contexts)
                for (Object item : context.getJSONArray("failedMethods"))
                    saved.add(item.toString());
            if (!explicit && !saved.containsAll(wanted))
                throw new IllegalStateException(
                        "TEST_CONFIGURATION: ملف إعادة الفاشل يضم حالات غير مرتبطة بالإعدادات المحفوظة؛ استخدم ERP - Rerun failed with original settings");
            Path output = Path.of("target/failed-replays/" + UUID.randomUUID()).toAbsolutePath();
            Files.createDirectories(output);
            System.setProperty(
                    "allure.results.directory", output.resolve("allure-results").toString());
            System.setProperty(
                    "allure.report.directory", output.resolve("allure-report").toString());
            delegate = replay(contexts, explicit ? Set.of() : wanted);
            delegate.alter(suites);
            System.out.println(
                    "إعادة الفاشل بنفس الإعدادات المحفوظة؛ تجهيز وتنظيف آمن، والنتائج منفصلة: "
                            + output);
        } catch (Exception failure) {
            throw new IllegalStateException(
                    "تعذر استرجاع إعدادات إعادة الفاشل قبل بدء التنفيذ", failure);
        }
    }

    @Override
    public void onStart(ISuite suite) {
        if (delegate != null) delegate.onStart(suite);
    }

    @Override
    public void onFinish(ISuite suite) {
        if (delegate != null) delegate.onFinish(suite);
    }

    @Override
    public List<IMethodInstance> intercept(List<IMethodInstance> methods, ITestContext context) {
        return delegate == null ? methods : delegate.intercept(methods, context);
    }

    @Override
    public void beforeInvocation(IInvokedMethod method, ITestResult result) {
        if (delegate != null) delegate.beforeInvocation(method, result);
    }

    @Override
    public void onExecutionFinish() {
        if (delegate != null) delegate.onExecutionFinish();
    }

    @Override
    public void onTestFailure(ITestResult result) {
        record(result);
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        record(result);
    }

    private void record(ITestResult result) {
        FailedRunStore.failed(
                result.getTestClass().getRealClass().getName(), result.getMethod().getMethodName());
    }
}
