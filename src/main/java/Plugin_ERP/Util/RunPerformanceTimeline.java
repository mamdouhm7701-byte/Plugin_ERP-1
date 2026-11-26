package Plugin_ERP.Util;

import java.time.Instant;
import java.util.*;

/** Wall-clock boundaries, separate from cumulative invocation/request work. */
public final class RunPerformanceTimeline {
    private final long started = System.nanoTime();
    private final String startedAt = Instant.now().toString();
    private final String boundary;
    private final Map<String, Double> milestones = new LinkedHashMap<>();
    private final List<Map<String, Object>> reports = new ArrayList<>();
    private String completion = "IN_PROGRESS";
    private Double elapsedThroughCleanup;

    public RunPerformanceTimeline(String boundary) {
        this.boundary = boundary;
    }

    public synchronized void mark(String name) {
        milestones.putIfAbsent(name, elapsed());
    }

    public synchronized void finish(String status) {
        if (elapsedThroughCleanup != null) return;
        completion = status;
        elapsedThroughCleanup = elapsed();
    }

    public final class ReportScope implements AutoCloseable {
        private final double start = elapsed();
        private final String operation;
        private boolean closed;

        private ReportScope(String operation) {
            this.operation = operation;
        }

        @Override
        public void close() {
            synchronized (RunPerformanceTimeline.this) {
                if (closed) return;
                closed = true;
                reports.add(
                        Map.of(
                                "operation",
                                operation,
                                "startedAtMilliseconds",
                                start,
                                "finishedAtMilliseconds",
                                elapsed(),
                                "overlapsRun",
                                elapsedThroughCleanup == null || start < elapsedThroughCleanup));
            }
        }
    }

    public ReportScope reporting() {
        return reporting("report-preparation");
    }

    public ReportScope reporting(String operation) {
        return new ReportScope(operation);
    }

    public synchronized boolean finished() {
        return elapsedThroughCleanup != null;
    }

    public synchronized Map<String, Object> snapshot() {
        var result = new LinkedHashMap<String, Object>();
        result.put("startedAt", startedAt);
        result.put("boundary", boundary);
        result.put("completion", completion);
        result.put("milestoneMilliseconds", new LinkedHashMap<>(milestones));
        result.put("reportIntervals", List.copyOf(reports));
        result.put(
                "reportCoverage",
                "Synchronous observed report work only; detached-launch intervals do not measure"
                        + " detached job completion");
        if (elapsedThroughCleanup != null)
            result.put("elapsedThroughCleanupMilliseconds", elapsedThroughCleanup);
        result.put(
                "note",
                "Wall time includes gaps and overlapping reports. Do not add nested or parallel"
                        + " work.");
        return result;
    }

    private double elapsed() {
        return (System.nanoTime() - started) / 1_000_000.0;
    }
}
