/* شرح الملف: يثبت جمع أوقات الطلبات والفشل دون حفظ بيانات البحث أو اعتبار زمن المتصفحات المتوازي زمنًا فعليًا واحدًا. */
package Plugin_ERP.Util;

import org.testng.Assert;
import org.testng.annotations.Test;

public class RunPerformanceTest {
    @Test
    public void branchSamplesKeepUnknownOutcomesIncompleteRatherThanInventingRequestCounts()
            throws Exception {
        var folder = java.nio.file.Files.createTempDirectory("min-perf-branch-samples-");
        try (var scope = RunPerformance.requests(folder, "cleanup")) {
            RunPerformance.branchRequests(
                    java.util.List.of(
                            java.util.Map.of("action", "get", "milliseconds", 2, "failed", false),
                            java.util.Map.of(
                                    "action", "delete", "milliseconds", 3, "failed", true)));
            RunPerformance.unknownBranchResponse();
        }
        RunPerformance.complete(folder);
        var saved =
                new org.json.JSONObject(
                        java.nio.file.Files.readString(folder.resolve("performance.json")));
        Assert.assertTrue(saved.getBoolean("measurementIncomplete"));
        Assert.assertFalse(
                java.nio.file.Files.exists(folder.resolve("performance-completed.json")));
        Assert.assertEquals(saved.getJSONArray("measurements").length(), 3);
    }

    @Test
    public void explicitScopesCountOutsideCallbacksOnceAndRestoreAfterFailures() throws Exception {
        var folder = java.nio.file.Files.createTempDirectory("min-perf-requests-");
        var original = new IllegalStateException("original transport failure");
        try (var setup = RunPerformance.requests(folder, "setup")) {
            Assert.assertEquals(
                    (int)
                            RunPerformance.request(
                                    "get",
                                    "Items?private=value",
                                    () -> RunPerformance.request("get", "Items", () -> 7)),
                    7);
            try (var cleanup = RunPerformance.requests(folder, "cleanup")) {
                Assert.assertSame(
                        Assert.expectThrows(
                                IllegalStateException.class,
                                () ->
                                        RunPerformance.request(
                                                "delete",
                                                "Items",
                                                () -> {
                                                    throw original;
                                                })),
                        original);
            }
            RunPerformance.request("get", "Accounts", () -> 1);
        }
        RunPerformance.request("get", "NotInstrumented", () -> 1);
        RunPerformance.complete(folder);
        var evidence =
                new org.json.JSONObject(
                        java.nio.file.Files.readString(folder.resolve("performance.json")));
        var rows = evidence.getJSONArray("measurements");
        Assert.assertEquals(rows.length(), 3);
        long calls = 0, failures = 0;
        for (Object value : rows) {
            var row = (org.json.JSONObject) value;
            calls += row.getLong("calls");
            failures += row.getLong("failedCalls");
        }
        Assert.assertEquals(calls, 3L);
        Assert.assertEquals(failures, 1L);
        Assert.assertFalse(evidence.toString().contains("private=value"));
    }

    @Test
    public void lifecycleCompletionAndReportIntervalsAreSeparateFromCumulativeWork()
            throws Exception {
        var folder = java.nio.file.Files.createTempDirectory("min-perf-timeline-");
        var clock = RunPerformance.timeline(folder, "accepted settings before preparation");
        clock.mark("executionStarted");
        try (var report = clock.reporting()) {
            clock.mark("reportPrepared");
        }
        RunPerformance.complete(folder);
        Assert.assertFalse(
                java.nio.file.Files.exists(folder.resolve("performance-completed.json")));
        clock.mark("finalCleanupStarted");
        clock.finish("RECOVERY_REQUIRED");
        clock.finish("CLEANED");
        try (var report = clock.reporting()) {
            /* reporting after cleanup is measured separately */
        }
        RunPerformance.complete(folder);
        var saved =
                new org.json.JSONObject(
                                java.nio.file.Files.readString(
                                        folder.resolve("performance-completed.json")))
                        .getJSONObject("timeline");
        Assert.assertEquals(saved.getString("completion"), "RECOVERY_REQUIRED");
        Assert.assertTrue(saved.getDouble("elapsedThroughCleanupMilliseconds") >= 0);
        Assert.assertTrue(
                saved.getJSONArray("reportIntervals").getJSONObject(0).getBoolean("overlapsRun"));
        Assert.assertFalse(
                saved.getJSONArray("reportIntervals").getJSONObject(1).getBoolean("overlapsRun"));
    }

    @Test
    public void measurementWriteFailureCannotChangeOperationResultOrOriginalException()
            throws Exception {
        var blocked = java.nio.file.Files.createTempFile("min-perf-blocked-", ".file");
        var clock = RunPerformance.timeline(blocked, "offline contract");
        try (var scope = RunPerformance.requests(blocked, "cleanup")) {
            Assert.assertEquals((int) RunPerformance.request("delete", "Items", () -> 42), 42);
        }
        clock.finish("CLEANED");
        RunPerformance.complete(blocked);
        Assert.assertTrue(RunPerformance.measurementIncomplete(blocked));
    }

    @Test
    public void policyRoundsKeepTheirTimingSummariesInSeparateFolders() throws Exception {
        var root = java.nio.file.Files.createTempDirectory("policy-performance-");
        String key = "erp.run.evidence.output", previous = System.getProperty(key);
        try {
            System.setProperty(key, root.resolve("NET_BASED").toString());
            RunPerformance.stage("setup", "first-policy", 10, false);
            System.setProperty(key, root.resolve("ITEM_BASED").toString());
            RunPerformance.stage("setup", "second-policy", 20, false);
            RunPerformance.write();
            Assert.assertFalse(
                    java.nio.file.Files.exists(
                            root.resolve("NET_BASED/performance-completed.json")));
            RunPerformance.complete();
            Assert.assertEquals(
                    java.nio.file.Files.readString(
                            root.resolve("NET_BASED/performance-completed.json")),
                    java.nio.file.Files.readString(root.resolve("NET_BASED/performance.json")));
            var first = java.nio.file.Files.readString(root.resolve("NET_BASED/performance.json"));
            var second =
                    java.nio.file.Files.readString(root.resolve("ITEM_BASED/performance.json"));
            Assert.assertTrue(first.contains("first-policy"));
            Assert.assertFalse(first.contains("second-policy"));
            Assert.assertTrue(second.contains("second-policy"));
            Assert.assertFalse(second.contains("first-policy"));
        } finally {
            if (previous == null) System.clearProperty(key);
            else System.setProperty(key, previous);
        }
    }

    @Test
    public void aggregatesAttemptsAndSeparatesPhasesWithoutQueryData() {
        var collector = new RunPerformance.Collector();
        collector.record("setup", "get", "Items?barcode=private", 10, false);
        collector.record("setup", "get", "Items?name=private", 20, true);
        collector.record("cleanup", "delete", "Items", 5, false);
        var rows = collector.snapshot();
        Assert.assertEquals(rows.size(), 2);
        Assert.assertEquals(rows.getFirst().calls(), 2L);
        Assert.assertEquals(rows.getFirst().totalNanos(), 30L);
        Assert.assertEquals(rows.getFirst().maxNanos(), 20L);
        Assert.assertEquals(rows.getFirst().failedCalls(), 1L);
        Assert.assertEquals(rows.getFirst().target(), "Items");
    }
}
