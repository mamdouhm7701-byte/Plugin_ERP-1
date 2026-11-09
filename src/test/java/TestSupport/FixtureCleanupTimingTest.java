/* شرح الملف: يتأكد أن قياس وقت التنظيف يفصل المراحل، ويحتفظ بسبب الفشل، ولا يخلط أوقات الحالات أو المتصفحات. */
package TestSupport;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class FixtureCleanupTimingTest {
    private record Row(String endpoint, Object id, String name, Map<String, Object> values)
            implements OwnedFixtureRecord {}

    private final Row row = new Row("Items", "owned", "QA-owned", Map.of());

    private void recorded(java.util.function.Consumer<Path> test) throws Exception {
        Path folder = Files.createTempDirectory(Path.of("target"), "cleanup-timing-contract-");
        String previous = System.getProperty("erp.run.evidence.output");
        System.setProperty("erp.run.evidence.output", folder.toString());
        try {
            test.accept(folder);
        } finally {
            if (previous == null) System.clearProperty("erp.run.evidence.output");
            else System.setProperty("erp.run.evidence.output", previous);
        }
    }

    private JSONObject last(Path folder) {
        try {
            return new JSONObject(
                    Files.readAllLines(folder.resolve("cleanup-record-times.jsonl")).getLast());
        } catch (Exception failure) {
            throw new AssertionError(failure);
        }
    }

    @Test
    public void successfulAndFailedRequestsRetainSeparateMeasuredAndUnknownTimes()
            throws Exception {
        recorded(
                folder -> {
                    var scope = FixtureCleanupTiming.begin();
                    FixtureCleanupTiming.measure("guard", () -> {});
                    FixtureCleanupTiming.request("get", () -> Map.of("_fixtureDispatchMs", 0.0));
                    var failure = new org.openqa.selenium.TimeoutException("lost response");
                    Assert.assertSame(
                            Assert.expectThrows(
                                    org.openqa.selenium.TimeoutException.class,
                                    () ->
                                            FixtureCleanupTiming.request(
                                                    "delete",
                                                    () -> {
                                                        throw failure;
                                                    })),
                            failure);
                    FixtureCleanupTiming.measure("journal", () -> {});
                    scope.finish(row, false);
                    var result = last(folder);
                    Assert.assertFalse(result.getBoolean("removed"));
                    Assert.assertEquals(result.getJSONObject("calls").getInt("read"), 1);
                    Assert.assertEquals(result.getJSONObject("calls").getInt("delete"), 1);
                    Assert.assertEquals(result.getJSONObject("calls").getInt("dispatchUnknown"), 1);
                    Assert.assertEquals(
                            result.getJSONObject("calls").getInt("dispatchMeasured"), 1);
                    Assert.assertTrue(result.getJSONObject("phaseMilliseconds").has("guard"));
                    Assert.assertTrue(result.getJSONObject("phaseMilliseconds").has("journal"));
                    Assert.assertTrue(result.getJSONObject("phaseMilliseconds").has("delete"));
                    Assert.assertTrue(result.has("threadId"));
                    Assert.assertTrue(result.has("startedAt"));
                });
    }

    @Test
    public void finishedScopeDoesNotLeakIntoAnotherCaseOrThread() throws Exception {
        recorded(
                folder -> {
                    var scope = FixtureCleanupTiming.begin();
                    CompletableFuture.runAsync(
                                    () -> FixtureCleanupTiming.request("delete", () -> Map.of()))
                            .join();
                    FixtureCleanupTiming.request("get", () -> Map.of());
                    scope.finish(row, true);
                    FixtureCleanupTiming.request("delete", () -> Map.of());
                    scope.finish(row, false);
                    Assert.assertEquals(last(folder).getJSONObject("calls").getInt("read"), 1);
                    Assert.assertFalse(last(folder).getJSONObject("calls").has("delete"));
                    var second = FixtureCleanupTiming.begin();
                    second.finish(row, true);
                    Assert.assertTrue(last(folder).getJSONObject("calls").isEmpty());
                });
    }

    @Test
    public void unreadableMetricsDestinationNeverChangesCleanupOutcome() throws Exception {
        String previous = System.getProperty("erp.run.evidence.output");
        System.setProperty("erp.run.evidence.output", Path.of(".").toAbsolutePath().toString());
        try {
            var scope = FixtureCleanupTiming.begin();
            scope.finish(row, true);
            Assert.assertEquals(
                    FixtureCleanupTiming.request("get", () -> "unchanged"), "unchanged");
        } finally {
            if (previous == null) System.clearProperty("erp.run.evidence.output");
            else System.setProperty("erp.run.evidence.output", previous);
        }
    }
}
