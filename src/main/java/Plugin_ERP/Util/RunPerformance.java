/* شرح الملف: يقيس التجهيز والخطوات والتنظيف وطلبات البيانات وانتظار التوازي دون تغيير تنفيذها أو تسجيل بيانات الدخول. */
package Plugin_ERP.Util;

import org.testng.ITestResult;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class RunPerformance {
    public record Timing(
            String phase,
            String operation,
            String target,
            long calls,
            long failedCalls,
            long totalNanos,
            long maxNanos) {}

    public static final class Collector {
        private final Map<String, Timing> timings = new ConcurrentHashMap<>();

        public void record(
                String phase, String operation, String target, long nanos, boolean failed) {
            String cleanTarget = target.split("\\?", 2)[0];
            String key = phase + "/" + operation + "/" + cleanTarget;
            timings.compute(
                    key,
                    (ignored, old) ->
                            new Timing(
                                    phase,
                                    operation,
                                    cleanTarget,
                                    old == null ? 1 : old.calls() + 1,
                                    (old == null ? 0 : old.failedCalls()) + (failed ? 1 : 0),
                                    (old == null ? 0 : old.totalNanos()) + Math.max(0, nanos),
                                    Math.max(
                                            old == null ? 0 : old.maxNanos(), Math.max(0, nanos))));
        }

        public List<Timing> snapshot() {
            return timings.values().stream()
                    .sorted(Comparator.comparingLong(Timing::totalNanos).reversed())
                    .toList();
        }
    }

    private static final Map<Path, Collector> COLLECTORS = new ConcurrentHashMap<>();
    private static final String START = RunPerformance.class.getName() + ".start";
    private static final ThreadLocal<RequestScope> REQUEST_SCOPE = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> IN_REQUEST = new ThreadLocal<>();
    private static final Set<Path> INCOMPLETE = ConcurrentHashMap.newKeySet();
    private static final Map<Path, RunPerformanceTimeline> TIMELINES = new ConcurrentHashMap<>();

    public static RunPerformanceTimeline timeline(Path folder, String boundary) {
        Path output = folder.toAbsolutePath().normalize().resolve("performance.json");
        COLLECTORS.computeIfAbsent(output, ignored -> new Collector());
        return TIMELINES.computeIfAbsent(output, ignored -> new RunPerformanceTimeline(boundary));
    }

    public static void attachTimeline(Path folder, RunPerformanceTimeline timeline) {
        Path output = folder.toAbsolutePath().normalize().resolve("performance.json");
        COLLECTORS.computeIfAbsent(output, ignored -> new Collector());
        TIMELINES.putIfAbsent(output, timeline);
    }

    public static RunPerformanceTimeline.ReportScope reporting(String operation) {
        String folder = System.getProperty("erp.run.evidence.output", "");
        if (folder.isBlank()) return null;
        var clock =
                TIMELINES.get(
                        Path.of(folder).toAbsolutePath().normalize().resolve("performance.json"));
        return clock == null ? null : clock.reporting(operation);
    }

    /** Binds only measurements; never transfers a browser or application context. */
    public static final class RequestScope implements AutoCloseable {
        private final RequestScope previous = REQUEST_SCOPE.get();
        private final long thread = Thread.currentThread().threadId();
        private final String phase;
        private final Path output;
        private boolean closed;

        private RequestScope(Path folder, String phase) {
            this.output = folder.toAbsolutePath().normalize().resolve("performance.json");
            this.phase = phase;
            REQUEST_SCOPE.set(this);
        }

        @Override
        public void close() {
            if (closed) return;
            if (thread != Thread.currentThread().threadId() || REQUEST_SCOPE.get() != this)
                throw new IllegalStateException("Measurement scope must close on its owner thread");
            if (previous == null) REQUEST_SCOPE.remove();
            else REQUEST_SCOPE.set(previous);
            closed = true;
        }
    }

    public static RequestScope requests(Path folder, String phase) {
        return new RequestScope(folder, phase);
    }

    public static void incomplete(Path folder) {
        INCOMPLETE.add(folder.toAbsolutePath().normalize().resolve("performance.json"));
    }

    public static boolean measurementIncomplete(Path folder) {
        return INCOMPLETE.contains(folder.toAbsolutePath().normalize().resolve("performance.json"));
    }

    private RunPerformance() {}

    public static String phase(org.testng.ITestNGMethod method) {
        if (method.isTest()) return "execution";
        if (method.isAfterMethodConfiguration()
                || method.isAfterClassConfiguration()
                || method.isAfterTestConfiguration()
                || method.isAfterSuiteConfiguration()) return "cleanup";
        return "setup";
    }

    private static boolean protectedResult(ITestResult result) {
        return result != null
                && result.getInstance() instanceof RunEnvironmentGate.ProtectedScenario;
    }

    private static Collector collector() {
        var scope = REQUEST_SCOPE.get();
        if (scope != null)
            return COLLECTORS.computeIfAbsent(scope.output, ignored -> new Collector());
        String evidence = System.getProperty("erp.run.evidence.output", "");
        Path output =
                evidence.isBlank()
                        ? Path.of(
                                "target",
                                "performance-" + ProcessHandle.current().pid(),
                                "performance.json")
                        : Path.of(evidence, "performance.json");
        return COLLECTORS.computeIfAbsent(
                output.toAbsolutePath().normalize(), ignored -> new Collector());
    }

    public static void begin(ITestResult result) {
        if (!protectedResult(result)) return;
        result.setAttribute(START, System.nanoTime());
    }

    public static void end(ITestResult result) {
        if (!protectedResult(result) || !(result.getAttribute(START) instanceof Long start)) return;
        result.removeAttribute(START);
        collector()
                .record(
                        phase(result.getMethod()),
                        "invocation",
                        result.getInstance().getClass().getName()
                                + "."
                                + result.getMethod().getMethodName(),
                        System.nanoTime() - start,
                        result.getThrowable() != null);
    }

    public static <T> T request(String operation, String endpoint, Supplier<T> task) {
        ITestResult result = org.testng.Reporter.getCurrentTestResult();
        var scope = REQUEST_SCOPE.get();
        if ((scope == null && !protectedResult(result)) || Boolean.TRUE.equals(IN_REQUEST.get()))
            return task.get();
        var target = collector();
        String phase = scope == null ? phase(result.getMethod()) : scope.phase;
        long start = System.nanoTime();
        boolean success = false;
        IN_REQUEST.set(true);
        try {
            T value = task.get();
            success = !(value instanceof Map<?, ?> map && map.get("error") != null);
            return value;
        } finally {
            IN_REQUEST.remove();
            target.record(phase, operation, endpoint, System.nanoTime() - start, !success);
        }
    }

    /** Samples from a composite branch command, one row per actual Vue dispatch. */
    public static void branchRequests(Object samples) {
        var scope = REQUEST_SCOPE.get();
        if (scope == null || !(samples instanceof List<?> rows)) return;
        for (Object sample : rows) {
            if (!(sample instanceof Map<?, ?> row)
                    || !(row.get("milliseconds") instanceof Number elapsed)) continue;
            collector()
                    .record(
                            scope.phase,
                            "branch-dispatch." + row.get("action"),
                            "Branches",
                            (long) (elapsed.doubleValue() * 1_000_000),
                            Boolean.TRUE.equals(row.get("failed")));
        }
    }

    public static void unknownBranchResponse() {
        var scope = REQUEST_SCOPE.get();
        if (scope == null) return;
        INCOMPLETE.add(scope.output);
        collector().record(scope.phase, "dispatch-outcome-unknown", "Branches", 0, true);
    }

    public static void lockWait(String name, long nanos) {
        collector().record("scheduling", "class-lock-wait", name, nanos, false);
    }

    public static void stage(String phase, String name, long nanos, boolean failed) {
        collector().record(phase, "branch-lifecycle", name, nanos, failed);
    }

    public static synchronized void write() {
        for (var entry : COLLECTORS.entrySet()) write(entry.getKey(), entry.getValue());
    }

    public static synchronized void complete() {
        write();
        for (Path output : COLLECTORS.keySet()) {
            completeFile(output);
        }
    }

    public static synchronized void complete(Path folder) {
        Path output = folder.toAbsolutePath().normalize().resolve("performance.json");
        var collector = COLLECTORS.get(output);
        if (collector != null) write(output, collector);
        completeFile(output);
    }

    private static void completeFile(Path output) {
        if (INCOMPLETE.contains(output)
                || (TIMELINES.containsKey(output) && !TIMELINES.get(output).finished())) return;
        try {
            if (Files.isRegularFile(output))
                Files.copy(
                        output,
                        output.resolveSibling("performance-completed.json"),
                        StandardCopyOption.REPLACE_EXISTING);
        } catch (java.io.IOException failure) {
            INCOMPLETE.add(output);
            Plugin_ERP.Bots.LogUtils.warn(
                    "Completed timing history unavailable: " + failure.getClass().getSimpleName());
        }
    }

    private static void write(Path output, Collector collector) {
        if (collector.snapshot().isEmpty() && !TIMELINES.containsKey(output)) return;
        try {
            var rows = new ArrayList<Map<String, Object>>();
            for (Timing t : collector.snapshot())
                rows.add(
                        Map.of(
                                "phase",
                                t.phase(),
                                "operation",
                                t.operation(),
                                "target",
                                t.target(),
                                "calls",
                                t.calls(),
                                "failedCalls",
                                t.failedCalls(),
                                "totalMilliseconds",
                                t.totalNanos() / 1_000_000.0,
                                "maxMilliseconds",
                                t.maxNanos() / 1_000_000.0));
            Files.createDirectories(output.toAbsolutePath().getParent());
            var evidence =
                    new LinkedHashMap<String, Object>(
                            Map.of(
                                    "measurementIncomplete",
                                    INCOMPLETE.contains(output),
                                    "requestCoverage",
                                    "Instrumented fixture attempts and branch dispatches only;"
                                            + " nested durations overlap invocations",
                                    "measurements",
                                    rows,
                                    "note",
                                    "Invocation times include nested API calls: do not add the two."
                                            + " Totals across parallel browsers are cumulative, not"
                                            + " elapsed runtime. Failed waits remain visible; no"
                                            + " retries are added."));
            if (TIMELINES.containsKey(output))
                evidence.put("timeline", TIMELINES.get(output).snapshot());
            Files.writeString(output, org.json.simple.JSONValue.toJSONString(evidence));
        } catch (Exception failure) {
            INCOMPLETE.add(output);
            Plugin_ERP.Bots.LogUtils.warn(
                    "Performance summary unavailable: " + failure.getClass().getSimpleName());
        }
    }
}
