/* شرح الملف: يعرض الحالة الجاري تجربتها ونتيجتها ومدة الانتظار، ويبين تجهيز البيانات وتنظيفها أثناء تشغيل GitHub. */
package SuiteSupport;

import Plugin_ERP.Util.Allur.ScenarioCaseDescriptions;

import org.testng.*;
import org.testng.xml.XmlSuite;

import java.io.PrintStream;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

final class GitHubRunProgress implements ITestListener, IInvokedMethodListener, AutoCloseable {
    private record Active(String label, long started, long thread) {}

    private record CaseKey(String suite, String group, String type, String method) {}

    private final PrintStream output;
    private final ConcurrentMap<ITestResult, Active> active = new ConcurrentHashMap<>();
    private final AtomicInteger started = new AtomicInteger();
    private final AtomicInteger passed = new AtomicInteger();
    private final AtomicInteger failed = new AtomicInteger();
    private final AtomicInteger skipped = new AtomicInteger();
    private final Set<CaseKey> awaitingResult = ConcurrentHashMap.newKeySet();
    private final Set<CaseKey> planned = ConcurrentHashMap.newKeySet();
    private volatile int totalCases = -1;
    private final ScheduledExecutorService heartbeat;
    private volatile Active phase = new Active("تجهيز التشغيل", System.nanoTime(), 0);
    private volatile boolean completed;
    private volatile String problem = "";

    void problem(String message) {
        problem = message;
        preview();
    }

    GitHubRunProgress() {
        this(System.out);
    }

    GitHubRunProgress(PrintStream output) {
        this.output = output;
        heartbeat =
                Executors.newSingleThreadScheduledExecutor(
                        task -> {
                            var thread = new Thread(task, "github-run-progress");
                            thread.setDaemon(true);
                            return thread;
                        });
        heartbeat.scheduleAtFixedRate(this::reportWaiting, 30, 30, TimeUnit.SECONDS);
    }

    void phase(String label) {
        phase = new Active(label, System.nanoTime(), 0);
        output.println("[التقدم] " + label);
        preview();
    }

    void plan(List<XmlSuite> suites) {
        addPlannedCases(suites);
        totalCases = planned.size();
        preview();
    }

    private void addPlannedCases(List<XmlSuite> suites) {
        for (var suite : suites) {
            for (var group : suite.getTests())
                for (var type : group.getXmlClasses())
                    for (String method : BusinessLevelContracts.methods(type))
                        addPlannedCase(
                                new CaseKey(
                                        suite.getName(), group.getName(), type.getName(), method));
            addPlannedCases(suite.getChildSuites());
        }
    }

    private void addPlannedCase(CaseKey key) {
        if (planned.add(key)) awaitingResult.add(key);
    }

    private static String label(ITestResult result) {
        String title =
                ScenarioCaseDescriptions.title(
                        result.getTestClass().getName(), result.getMethod().getMethodName());
        return title == null || title.isBlank()
                ? result.getTestClass().getRealClass().getSimpleName()
                        + " / "
                        + result.getMethod().getMethodName()
                : title;
    }

    private static long seconds(Active item) {
        return Duration.ofNanos(System.nanoTime() - item.started()).toSeconds();
    }

    @Override
    public void onStart(ITestContext context) {
        output.println(
                "[المجموعة] "
                        + context.getName()
                        + " | طرق الاختبار المختارة: "
                        + context.getAllTestMethods().length);
    }

    @Override
    public void onTestStart(ITestResult result) {
        String label = label(result);
        active.put(result, new Active(label, System.nanoTime(), Thread.currentThread().threadId()));
        output.println("[بدأت الحالة " + started.incrementAndGet() + "] " + label);
        preview();
    }

    private void finish(ITestResult result, String status, AtomicInteger counter) {
        counter.incrementAndGet();
        Active running = active.remove(result);
        if (totalCases >= 0) {
            var group = result.getTestContext().getCurrentXmlTest();
            awaitingResult.remove(
                    new CaseKey(
                            group.getSuite().getName(),
                            group.getName(),
                            result.getTestClass().getRealClass().getName(),
                            result.getMethod().getMethodName()));
        }
        preview();
        output.println(
                "["
                        + status
                        + "] "
                        + label(result)
                        + " | "
                        + (running == null ? 0 : seconds(running))
                        + " ثانية");
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        finish(result, "نجحت", passed);
    }

    @Override
    public void onTestFailure(ITestResult result) {
        finish(result, "فشلت", failed);
    }

    @Override
    public void onTestFailedButWithinSuccessPercentage(ITestResult result) {
        finish(result, "فشلت ضمن نسبة السماح", failed);
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        finish(result, "لم تنفذ", skipped);
    }

    @Override
    public void beforeInvocation(IInvokedMethod method, ITestResult result) {
        if (method.isConfigurationMethod())
            active.put(
                    result,
                    new Active(
                            "تجهيز أو تنظيف: "
                                    + result.getTestClass().getRealClass().getSimpleName()
                                    + " / "
                                    + method.getTestMethod().getMethodName(),
                            System.nanoTime(),
                            Thread.currentThread().threadId()));
    }

    @Override
    public void afterInvocation(IInvokedMethod method, ITestResult result) {
        if (method.isConfigurationMethod()) active.remove(result);
    }

    void reportWaiting() {
        Active current = phase;
        output.println(
                "[متابعة] "
                        + current.label()
                        + " | منذ "
                        + seconds(current)
                        + " ثانية | نجح "
                        + passed.get()
                        + " | فشل "
                        + failed.get()
                        + " | لم ينفذ "
                        + skipped.get());
        active.values()
                .forEach(
                        item ->
                                output.println(
                                        "[جاري] "
                                                + item.label()
                                                + " | "
                                                + seconds(item)
                                                + " ثانية"));
        output.flush();
        preview();
    }

    private synchronized void preview() {
        var folder = Plugin_ERP.Util.LiveBrowserPreview.directory();
        if (folder == null) return;
        try {
            java.nio.file.Files.createDirectories(folder);
            var cases =
                    active.values().stream()
                            .map(
                                    item ->
                                            java.util.Map.of(
                                                    "label",
                                                    item.label(),
                                                    "thread",
                                                    item.thread(),
                                                    "seconds",
                                                    seconds(item)))
                            .toList();
            var state =
                    new org.json.JSONObject()
                            .put("updatedAt", java.time.Instant.now().toString())
                            .put("phase", phase.label())
                            .put("passed", passed.get())
                            .put("failed", failed.get())
                            .put("skipped", skipped.get())
                            .put("completed", completed)
                            .put("active", cases);
            state.put("problem", problem);
            if (totalCases >= 0) {
                state.put("totalCases", totalCases);
                state.put("remainingCases", awaitingResult.size());
            }
            var temporary = folder.resolve("state.tmp");
            java.nio.file.Files.writeString(temporary, state.toString());
            java.nio.file.Files.move(
                    temporary,
                    folder.resolve("state.json"),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (java.io.IOException unavailable) {
            output.println("تعذر تحديث المعاينة المرئية؛ حالة الاختبارات مسجلة في النتائج");
        }
    }

    @Override
    public void close() {
        completed = true;
        preview();
        heartbeat.shutdownNow();
        output.println(
                "[ملخص الحالات] نجح "
                        + passed.get()
                        + " | فشل "
                        + failed.get()
                        + " | لم ينفذ "
                        + skipped.get());
        active.clear();
    }
}
