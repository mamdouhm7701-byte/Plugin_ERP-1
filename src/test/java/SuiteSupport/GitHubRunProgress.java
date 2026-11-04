/* شرح الملف: يعرض الحالة الجاري تجربتها ونتيجتها ومدة الانتظار، ويبين تجهيز البيانات وتنظيفها أثناء تشغيل GitHub. */
package SuiteSupport;

import Plugin_ERP.Util.Allur.ScenarioCaseDescriptions;
import java.io.PrintStream;
import java.time.Duration;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.testng.*;

final class GitHubRunProgress implements ITestListener, IInvokedMethodListener, AutoCloseable {
    private record Active(String label, long started) {}

    private final PrintStream output;
    private final ConcurrentMap<ITestResult, Active> active = new ConcurrentHashMap<>();
    private final AtomicInteger started = new AtomicInteger();
    private final AtomicInteger passed = new AtomicInteger();
    private final AtomicInteger failed = new AtomicInteger();
    private final AtomicInteger skipped = new AtomicInteger();
    private final ScheduledExecutorService heartbeat;
    private volatile Active phase = new Active("تجهيز التشغيل", System.nanoTime());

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
        phase = new Active(label, System.nanoTime());
        output.println("[التقدم] " + label);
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
        active.put(result, new Active(label, System.nanoTime()));
        output.println("[بدأت الحالة " + started.incrementAndGet() + "] " + label);
    }

    private void finish(ITestResult result, String status, AtomicInteger counter) {
        counter.incrementAndGet();
        Active running = active.remove(result);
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
                            System.nanoTime()));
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
    }

    @Override
    public void close() {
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
