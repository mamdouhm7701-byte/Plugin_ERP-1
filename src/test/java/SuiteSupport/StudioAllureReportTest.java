package SuiteSupport;

import java.nio.file.*;
import java.util.UUID;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class StudioAllureReportTest {
    @Test
    public void aPartiallyWrittenFirstResultDoesNotGenerateAnEmptyPreview() throws Exception {
        Path runs = Files.createTempDirectory("studio-allure-writing-").toAbsolutePath();
        String id = UUID.randomUUID().toString();
        Path results = Files.createDirectories(runs.resolve(id).resolve("allure-results"));
        Files.writeString(results.resolve("first-result.json"), "{\"uuid\":");
        var report = new StudioAllureReport(runs);
        var failure =
                Assert.expectThrows(IllegalStateException.class, () -> report.prepare(id, true));
        Assert.assertTrue(failure.getMessage().contains("أول نتيجة"));
        Assert.assertFalse(
                Files.exists(runs.resolve(id).resolve("report-open-directly/index.html")));
    }

    @Test
    public void previewsAreFreshAndDoNotBecomeTheFinalCachedReport() throws Exception {
        Path runs = Files.createTempDirectory("studio-allure-preview-").toAbsolutePath();
        String id = UUID.randomUUID().toString();
        Path results = Files.createDirectories(runs.resolve(id).resolve("allure-results"));
        result(results, "first", "passed");
        Files.writeString(results.resolve("in-flight-result.json"), "{\"uuid\":");
        Files.writeString(results.resolve("evidence.txt"), "original attachment");
        var reports = new StudioAllureReport(runs);
        Assert.assertTrue(reports.available(id));
        Assert.assertEquals(reports.latestCompleted(), "");

        Path preview = reports.prepare(id, true);
        Path firstSnapshot = preview.getParent().getParent().resolve("results");
        Assert.assertTrue(Files.size(preview) > 0);
        Assert.assertTrue(Files.isRegularFile(firstSnapshot.resolve("first-result.json")));
        Assert.assertFalse(Files.exists(firstSnapshot.resolve("in-flight-result.json")));
        Assert.assertEquals(
                Files.readString(firstSnapshot.resolve("evidence.txt")), "original attachment");
        Assert.assertFalse(
                Files.exists(runs.resolve(id).resolve("report-open-directly/index.html")));

        result(results, "second", "failed");
        Path refreshed = reports.prepare(id, true);
        Assert.assertNotEquals(refreshed, preview);
        Assert.assertFalse(Files.exists(firstSnapshot.resolve("second-result.json")));
        Assert.assertTrue(
                Files.exists(
                        refreshed.getParent().getParent().resolve("results/second-result.json")));
        // The partially written source was preserved rather than modified or deleted.
        Assert.assertEquals(
                Files.readString(results.resolve("in-flight-result.json")), "{\"uuid\":");
        Files.writeString(
                results.resolve("in-flight-result.json"),
                new JSONObject()
                        .put("uuid", "last")
                        .put("name", "last")
                        .put("status", "passed")
                        .toString());
        Files.writeString(
                runs.resolve(id).resolve("round-completion.json"),
                "{\"cleaned\":true,\"exitCode\":1}");
        Path completed = reports.prepare(id);
        Assert.assertEquals(completed, runs.resolve(id).resolve("report-open-directly/index.html"));
        Assert.assertNotEquals(completed, preview);
        Assert.assertTrue(Files.size(completed) > 0);
        Assert.assertEquals(reports.latestCompleted(), id);
        Assert.assertEquals(reports.prepare(id), completed);
        Assert.assertFalse(reports.available("../outside"));
        Assert.expectThrows(IllegalStateException.class, () -> reports.prepare("../outside", true));
    }

    @Test
    public void generatesReportInsideTheCopiedProjectWithoutChangingResults() throws Exception {
        Path runs =
                Files.createDirectories(
                                Path.of("target", "allure-path-contract-" + UUID.randomUUID()))
                        .toAbsolutePath()
                        .normalize();
        String id = UUID.randomUUID().toString();
        Path results = Files.createDirectories(runs.resolve(id).resolve("allure-results"));
        result(results, "local-path", "passed");
        String original = Files.readString(results.resolve("local-path-result.json"));
        Path report = new StudioAllureReport(runs).prepare(id);
        Assert.assertTrue(Files.size(report) > 0);
        Assert.assertTrue(Files.readString(report).toLowerCase().contains("<html"));
        Assert.assertEquals(Files.readString(results.resolve("local-path-result.json")), original);
    }

    private static void result(Path folder, String id, String status) throws Exception {
        Files.writeString(
                folder.resolve(id + "-result.json"),
                new JSONObject()
                        .put("uuid", id)
                        .put("historyId", id)
                        .put("name", id)
                        .put("fullName", "synthetic." + id)
                        .put("status", status)
                        .put("stage", "finished")
                        .put("start", 1)
                        .put("stop", 2)
                        .toString());
    }
}
