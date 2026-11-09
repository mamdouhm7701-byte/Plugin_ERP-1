/* شرح الملف: يفصل وقت قراءة بيانات التنظيف والحذف والتحقق وحفظ سجل الاسترجاع، ويقيس استجابة البرنامج بدون تغيير ترتيب العمل أو عزل الحالات. */
package TestSupport;

import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.function.Supplier;

public final class FixtureCleanupTiming {
    private static final ThreadLocal<Scope> ACTIVE = new ThreadLocal<>();

    private FixtureCleanupTiming() {}

    public static final class Scope {
        private final Scope previous;
        private final long started = System.nanoTime();
        private final Instant startedAt = Instant.now();
        private final Map<String, Long> nanos = new LinkedHashMap<>();
        private final Map<String, Integer> counts = new LinkedHashMap<>();
        private boolean finished;

        private Scope(Scope previous) {
            this.previous = previous;
        }

        private void add(String name, long duration) {
            nanos.merge(name, Math.max(0, duration), Long::sum);
        }

        public void finish(OwnedFixtureRecord record, boolean removed) {
            if (finished) return;
            finished = true;
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
            long total = System.nanoTime() - started;
            var row = new org.json.JSONObject();
            row.put("endpoint", record.endpoint());
            row.put("id", record.id().toString());
            row.put("name", record.name());
            row.put("removed", removed);
            row.put("milliseconds", total / 1_000_000);
            row.put("startedAt", startedAt.toString());
            row.put("finishedAt", Instant.now().toString());
            row.put("threadId", Thread.currentThread().threadId());
            var phases = new LinkedHashMap<String, Double>();
            nanos.forEach((key, value) -> phases.put(key, value / 1_000_000.0));
            long accounted =
                    nanos.entrySet().stream()
                            .filter(
                                    e ->
                                            !e.getKey().startsWith("dispatch")
                                                    && !e.getKey().equals("webdriverOverhead"))
                            .mapToLong(Map.Entry::getValue)
                            .sum();
            phases.put("other", Math.max(0, total - accounted) / 1_000_000.0);
            row.put("phaseMilliseconds", phases);
            row.put("calls", counts);
            append(row);
        }
    }

    public static Scope begin() {
        var scope = new Scope(ACTIVE.get());
        ACTIVE.set(scope);
        return scope;
    }

    static void waited(String phase, long started) {
        Scope scope = ACTIVE.get();
        if (scope != null) scope.add(phase, System.nanoTime() - started);
    }

    public static <T> T measure(String phase, Supplier<T> action) {
        Scope scope = ACTIVE.get();
        if (scope == null) return action.get();
        long started = System.nanoTime();
        try {
            return action.get();
        } finally {
            scope.add(phase, System.nanoTime() - started);
        }
    }

    public static void measure(String phase, Runnable action) {
        measure(
                phase,
                () -> {
                    action.run();
                    return null;
                });
    }

    public static Object request(String action, Supplier<Object> request) {
        Scope scope = ACTIVE.get();
        if (scope == null) return request.get();
        String phase =
                switch (action) {
                    case "get" -> "read";
                    case "delete" -> "delete";
                    default -> "otherApi";
                };
        scope.counts.merge(phase, 1, Integer::sum);
        long started = System.nanoTime();
        Object result = null;
        try {
            result = request.get();
            return result;
        } finally {
            long elapsed = System.nanoTime() - started;
            scope.add(phase, elapsed);
            if (result instanceof Map<?, ?> response
                    && response.get("_fixtureDispatchMs") instanceof Number number
                    && Double.isFinite(number.doubleValue())
                    && number.doubleValue() >= 0) {
                long dispatch = (long) (number.doubleValue() * 1_000_000);
                scope.add("dispatch." + phase, dispatch);
                scope.add("webdriverOverhead", Math.max(0, elapsed - dispatch));
                scope.counts.merge("dispatchMeasured", 1, Integer::sum);
            } else scope.counts.merge("dispatchUnknown", 1, Integer::sum);
        }
    }

    private static void append(org.json.JSONObject row) {
        String folder = System.getProperty("erp.run.evidence.output", "");
        if (folder.isBlank()) return;
        try {
            Path project = Path.of("").toAbsolutePath().normalize();
            Path output = Path.of(folder).toAbsolutePath().normalize();
            if (!output.startsWith(project.resolve("target")))
                throw new IllegalArgumentException("Cleanup timing must stay inside target");
            Files.createDirectories(output);
            synchronized (FixtureCleanupTiming.class) {
                Files.writeString(
                        output.resolve("cleanup-record-times.jsonl"),
                        row + System.lineSeparator(),
                        StandardOpenOption.CREATE,
                        StandardOpenOption.APPEND);
            }
        } catch (Exception failure) {
            Plugin_ERP.Bots.LogUtils.warn(
                    "Cleanup timing could not be saved; cleanup outcome is unchanged.");
        }
    }
}
