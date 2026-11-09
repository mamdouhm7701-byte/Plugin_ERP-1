/* شرح الملف: يثبت توصيل GitHub ومتابعة نفس الرن ومنع إرسال طلب جديد بعد إرسال غير مؤكد. */
package SuiteSupport;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class StudioGitHubRunTest {
    private static JSONObject request() {
        return StudioSelectionsTest.input()
                .put("repository", "example/erp")
                .put("branch", "main")
                .put("runner", "hosted")
                .put("suite", "suites/levels/regression-testng.xml");
    }

    private static DesktopGitHubClient fake(
            AtomicInteger dispatches, boolean uncertain, boolean completed) {
        return new DesktopGitHubClient(
                (command, environment, input) -> {
                    String route = command.get(command.indexOf("api") + 1);
                    String output;
                    if (route.equals("user")) output = "{'login':'qa'}";
                    else if (route.equals("repos/example/erp"))
                        output = "{'default_branch':'main'}";
                    else if (route.contains("/contents/"))
                        output =
                                new JSONObject()
                                        .put(
                                                "content",
                                                Base64.getEncoder()
                                                        .encodeToString(
                                                                "workflow_dispatch"
                                                                        .getBytes(
                                                                                StandardCharsets
                                                                                        .UTF_8)))
                                        .toString();
                    else if (route.endsWith("/dispatches")) {
                        dispatches.incrementAndGet();
                        output = uncertain ? "" : "{'workflow_run_id':42}";
                    } else if (route.endsWith("/actions/runs/42"))
                        output =
                                completed
                                        ? "{'id':42,'status':'completed','conclusion':'success','run_attempt':1}"
                                        : "{'id':42,'status':'in_progress','conclusion':null,'run_attempt':1}";
                    else if (route.contains("/jobs?")) output = "{'jobs':[]}";
                    else if (route.contains("/artifacts?")) output = "{'artifacts':[]}";
                    else if (route.contains("/actions/workflows/")) output = "{'state':'active'}";
                    else throw new IllegalStateException("Unexpected synthetic route");
                    return new DesktopCommands.Result(0, output.replace('\'', '"'), "");
                });
    }

    private static void await(java.util.function.BooleanSupplier ready) {
        long end = System.nanoTime() + java.time.Duration.ofSeconds(5).toNanos();
        while (!ready.getAsBoolean() && System.nanoTime() < end)
            java.util.concurrent.locks.LockSupport.parkNanos(1_000_000);
        Assert.assertTrue(ready.getAsBoolean(), "Expected synthetic bridge state");
    }

    @Test
    public void preflightDoesNotDispatchAndCompletionUsesExactRun() throws Exception {
        var sent = new AtomicInteger();
        var run = new StudioGitHubRun(fake(sent, false, true));
        try {
            run.check(request());
            Assert.assertEquals(sent.get(), 0);
            run.start(request());
            await(() -> run.snapshot().optLong("runId") == 42 && !run.active());
            Assert.assertEquals(run.snapshot().getString("phase"), "done");
            Assert.assertEquals(
                    run.snapshot().getString("url"),
                    "https://github.com/example/erp/actions/runs/42");
            Assert.assertFalse(run.snapshot().getBoolean("countsAvailable"));
            Assert.assertEquals(sent.get(), 1);
        } finally {
            run.close();
        }
    }

    @Test
    public void uncertainDispatchBlocksResubmissionAndCanAttachExactRun() throws Exception {
        var sent = new AtomicInteger();
        var run = new StudioGitHubRun(fake(sent, true, false));
        try {
            run.check(request());
            run.start(request());
            await(() -> run.snapshot().getBoolean("uncertain"));
            Assert.assertTrue(run.active());
            Assert.expectThrows(IllegalStateException.class, () -> run.start(request()));
            run.refresh();
            Assert.assertEquals(sent.get(), 1);
            var state =
                    run.watch(
                            new JSONObject()
                                    .put("repository", "example/erp")
                                    .put("reference", "42"));
            Assert.assertEquals(state.getLong("runId"), 42);
            Assert.assertFalse(state.getBoolean("uncertain"));
            Assert.expectThrows(
                    IllegalStateException.class,
                    () ->
                            run.watch(
                                    new JSONObject()
                                            .put("repository", "example/erp")
                                            .put("reference", "43")));
            Assert.assertEquals(sent.get(), 1);
        } finally {
            run.close();
        }
    }

    @Test
    public void requiresMatchingPreflightAndRejectsLocalOnlySuite() throws Exception {
        var sent = new AtomicInteger();
        var run = new StudioGitHubRun(fake(sent, false, true));
        try {
            Assert.expectThrows(IllegalArgumentException.class, () -> run.start(request()));
            run.check(request());
            Assert.expectThrows(
                    IllegalArgumentException.class,
                    () -> run.start(request().put("branch", "another")));
            Assert.expectThrows(
                    IllegalArgumentException.class,
                    () -> run.start(request().put("suite", StudioSelections.MATRIX)));
            Assert.assertEquals(sent.get(), 0);
        } finally {
            run.close();
        }
    }
}
