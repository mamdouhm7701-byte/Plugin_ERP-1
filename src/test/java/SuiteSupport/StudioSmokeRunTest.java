/* شرح الملف: يثبت أن الاستوديو يفرق بين جاهزية التقرير واكتمال التنضيف ويعرض آخر حالة نشطة. */
package SuiteSupport;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import javax.imageio.ImageIO;
import org.json.JSONArray;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class StudioSmokeRunTest {
    @Test
    public void stopOnlyHasItsOwnCompletedStateAfterChildSavesTheOutcome() throws Exception {
        var output = Files.createTempDirectory("studio-stop-only-state-");
        var run = new StudioSmokeRun(output);
        run.setPaused(true);
        run.requestStop(true);
        Assert.assertFalse(run.snapshot().getBoolean("pauseRequested"));
        Assert.assertEquals(run.snapshot().getString("phase"), "stopping");
        Files.writeString(
                output.resolve("round-completion.json"),
                "{\"cleaned\":false,\"stopped\":true,\"stopOnly\":true,\"exitCode\":2}");
        run.complete(2);
        Assert.assertEquals(run.snapshot().getString("phase"), "stopped-only");
        Assert.assertFalse(run.snapshot().getBoolean("active"));
    }

    @Test
    public void pauseAndResumeKeepTheSameRunAndItsResults() throws Exception {
        var run = new StudioSmokeRun(Files.createTempDirectory("studio-pause-state-"));
        String id = run.id();
        run.progress("[بدأت الحالة 1] فاتورة المبيعات");
        run.setPaused(true);
        run.progress("[نجحت] فاتورة المبيعات | 2 ثانية");
        Assert.assertTrue(run.snapshot().getBoolean("pauseRequested"));
        Assert.assertTrue(run.snapshot().getBoolean("active"));
        Assert.assertEquals(run.snapshot().getInt("passed"), 1);
        run.setPaused(false);
        Assert.assertEquals(run.snapshot().getString("localId"), id);
        Assert.assertFalse(run.snapshot().getBoolean("pauseRequested"));
        Assert.assertEquals(run.snapshot().getInt("passed"), 1);
        run.setPaused(true);
        run.requestStop();
        Assert.assertFalse(run.snapshot().getBoolean("pauseRequested"));
        Assert.expectThrows(IllegalStateException.class, () -> run.setPaused(false));
    }

    @Test
    public void stopWaitsForCleanupAndPreservesFailureToConfirmCleanup() throws Exception {
        var output = Files.createTempDirectory("studio-stop-state-");
        var run = new StudioSmokeRun(output);
        run.requestStop();
        run.requestStop();
        Assert.assertTrue(Files.isRegularFile(output.resolve(StudioStopControl.FILE)));
        Assert.assertTrue(run.snapshot().getBoolean("active"));
        Assert.assertEquals(run.snapshot().getString("phase"), "stopping");
        run.progress("[Studio] setup");
        Assert.assertEquals(run.snapshot().getString("phase"), "stopping");
        run.progress("[Studio] cleanup");
        Assert.assertEquals(run.snapshot().getString("phase"), "cleanup");
        run.complete(1);
        Assert.assertEquals(run.snapshot().getString("phase"), "stopped");
        Assert.assertFalse(run.snapshot().getBoolean("active"));

        var blocked = new StudioSmokeRun(Files.createTempDirectory("studio-stop-blocked-"));
        blocked.requestStop();
        blocked.complete(2);
        Assert.assertEquals(blocked.snapshot().getString("phase"), "blocked");

        var cleaning = new StudioSmokeRun(Files.createTempDirectory("studio-stop-cleanup-"));
        cleaning.progress("[Studio] cleanup");
        cleaning.requestStop();
        Assert.assertEquals(cleaning.snapshot().getString("phase"), "cleanup");
        Assert.assertTrue(cleaning.snapshot().getBoolean("stopRequested"));
    }

    @Test
    public void reportCanBeReadyWhileCleanupIsStillActive() throws Exception {
        var run = new StudioSmokeRun(Files.createTempDirectory("studio-state-"));
        run.progress("[بدأت الحالة 1] فاتورة المبيعات");
        run.progress("[بدأت الحالة 2] إضافة وحدة");
        run.progress("[نجحت] إضافة وحدة | 2 ثانية");
        Assert.assertEquals(run.snapshot().getString("current"), "فاتورة المبيعات");
        run.progress("[فشلت] فاتورة المبيعات | 3 ثانية");
        Files.createDirectories(run.report().getParent());
        Files.writeString(run.report(), "<p>مثال التقرير</p>");
        run.progress("[Studio] cleanup");
        var during = run.snapshot();
        Assert.assertTrue(during.getBoolean("active"));
        Assert.assertTrue(during.getBoolean("reportReady"));
        Assert.assertEquals(during.getString("phase"), "cleanup");
        Assert.assertEquals(during.getInt("passed"), 1);
        Assert.assertEquals(during.getInt("failed"), 1);
        run.complete(2);
        var stopped = run.snapshot();
        Assert.assertFalse(stopped.getBoolean("active"));
        Assert.assertEquals(stopped.getString("phase"), "blocked");
        Assert.assertTrue(stopped.getBoolean("reportReady"));
    }

    @Test
    public void readsWorkerFramesAndCaseTotalsWithoutArabicConsoleOutput() throws Exception {
        var output = Files.createTempDirectory("studio-preview-");
        var run = new StudioSmokeRun(output);
        var preview = Files.createDirectories(StudioSmokeRun.previewDirectory(output));
        var counters =
                new JSONObject()
                        .put("passed", 3)
                        .put("failed", 1)
                        .put("skipped", 1)
                        .put("updatedAt", "2026-11-08T12:00:00Z")
                        .put(
                                "active",
                                new JSONArray()
                                        .put(
                                                new JSONObject()
                                                        .put("thread", 42)
                                                        .put("label", "فاتورة")));
        Files.writeString(preview.resolve("state.json"), counters.toString());
        ImageIO.write(
                new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB),
                "jpg",
                preview.resolve("browser-42.jpg").toFile());
        run.progress("[??????] ???? | 2 ????");

        var state = run.snapshot();
        Assert.assertEquals(state.getInt("passed"), 3);
        Assert.assertEquals(state.getInt("failed"), 1);
        Assert.assertEquals(state.getInt("skipped"), 1);
        var worker = state.getJSONArray("activeCases").getJSONObject(0);
        Assert.assertEquals(worker.getInt("thread"), 42);
        var frame = state.getJSONArray("frames").getJSONObject(0);
        Assert.assertEquals(frame.getString("worker"), "42");
        Assert.assertTrue(frame.getString("image").startsWith("data:image/jpeg;base64,"));

        run.complete(1);
        Assert.assertTrue(run.snapshot().getJSONArray("activeCases").isEmpty());
        Assert.assertEquals(run.snapshot().getJSONArray("frames").length(), 1);
    }

    @Test
    public void nextPolicyReturnsToSetupWithoutLosingFinishedCaseCounts() throws Exception {
        var run = new StudioSmokeRun(Files.createTempDirectory("studio-round-state-"));
        run.progress("[بدأت الحالة 1] فاتورة");
        run.progress("[نجحت] فاتورة | 2 ثانية");
        run.progress("[Studio] cleanup");
        Assert.assertEquals(run.snapshot().getString("phase"), "cleanup");
        run.progress("[Studio] setup");
        Assert.assertEquals(run.snapshot().getString("phase"), "setup");
        run.progress("[بدأت الحالة 2] فاتورة أخرى");
        Assert.assertEquals(run.snapshot().getString("phase"), "running");
        Assert.assertEquals(run.snapshot().getInt("passed"), 1);
    }

    @Test
    public void snapshotShowsCleanupChoiceWithoutTreatingMissingEvidenceAsRetention()
            throws Exception {
        var defaults = new StudioSmokeRun(Files.createTempDirectory("studio-cleanup-default-"));
        Assert.assertTrue(defaults.snapshot().getBoolean("cleanupEnabled"));
        Assert.assertFalse(defaults.snapshot().getBoolean("retainedByUser"));
        Assert.assertEquals(defaults.snapshot().getLong("cleanupMillis"), -1);
        var retainedChoice =
                new StudioSmokeRun(
                        Files.createTempDirectory("studio-cleanup-off-"),
                        "suites/levels/smoke-testng.xml",
                        StudioRunOptions.from(new JSONObject().put("cleanUpTestData", false)));
        Assert.assertFalse(retainedChoice.snapshot().getBoolean("cleanupEnabled"));
        Assert.assertFalse(retainedChoice.snapshot().getBoolean("retainedByUser"));
        retainedChoice.progress("[Studio] retain");
        Assert.assertEquals(retainedChoice.snapshot().getString("phase"), "cleanup");
        Assert.assertEquals(
                retainedChoice.snapshot().getString("current"),
                "الاحتفاظ ببيانات التجربة حسب الاختيار");
    }
}
