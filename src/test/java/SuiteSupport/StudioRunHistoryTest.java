package SuiteSupport;

import java.nio.file.Files;
import java.nio.file.Path;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class StudioRunHistoryTest {
    @Test
    public void interruptedRunsCanMailSavedResultsWhileReplayStillRequiresConfirmedCleanup()
            throws Exception {
        Path project = Files.createTempDirectory("studio-interrupted-mail-").toAbsolutePath();
        String id = java.util.UUID.randomUUID().toString();
        Path run = Files.createDirectories(project.resolve("target/react-studio-runs").resolve(id));
        Files.writeString(
                run.resolve("request.json"), "{\"level\":\"XML:suites/levels/smoke-testng.xml\"}");
        Files.writeString(
                Files.createDirectory(run.resolve("allure-results")).resolve("case-result.json"),
                "{\"uuid\":\"case\",\"status\":\"passed\"}");
        var history = new StudioRunHistory(project, new StudioAllureReport(run.getParent()));
        var saved = history.list("", false).getJSONObject(0);
        Assert.assertTrue(saved.getBoolean("canMail"));
        Assert.assertFalse(saved.getBoolean("canRetry"));
        Assert.assertTrue(history.recorded(id));
        Assert.expectThrows(IllegalStateException.class, () -> history.retry(id));
    }

    private static final String RUN = "f4dfd7a4-44ae-467e-8dd0-bd0d0614f2a6";

    @Test
    public void reloadsHistoricalOutcomesAndRejectsRetryAfterUnconfirmedCleanup() throws Exception {
        Path project = Files.createTempDirectory("studio-history-").toAbsolutePath();
        Path runs = project.resolve("target/react-studio-runs");
        Path run = Files.createDirectories(runs.resolve(RUN));
        var request =
                new JSONObject()
                        .put("level", "XML:suites/levels/smoke-testng.xml")
                        .put("environment", "Cloud")
                        .put("tenant", "Demo")
                        .put("activity", "RESTAURANT")
                        .put("discount", "TRANSACTION")
                        .put("tax", "NET_BASED")
                        .put("stocktaking", "PERIODIC")
                        .put("workers", 3)
                        .put("execution", "LocalHeadless")
                        .put("costPolicy", "LastPrice")
                        .put("additionalTax", false)
                        .put("directSales", false)
                        .put("directPurchases", true)
                        .put("resourceProtection", false)
                        .put("url", "https://example.invalid");
        Files.writeString(run.resolve("request.json"), request.toString());
        Path marker = run.resolve("round-completion.json");
        Files.writeString(marker, "{\"cleaned\":true,\"exitCode\":1}");
        Path summary =
                Files.createDirectories(run.resolve("failure-review")).resolve("summary.json");
        Files.writeString(summary, "{\"passed\":10,\"failedOrBroken\":1,\"skipped\":0}");

        var history = new StudioRunHistory(project, new StudioAllureReport(runs));
        var entry = history.list("", false).getJSONObject(0);
        Assert.assertEquals(entry.getString("phase"), "failed");
        Assert.assertEquals(entry.getInt("passed"), 10);
        Assert.assertEquals(entry.getInt("failed"), 1);
        Assert.assertTrue(entry.getBoolean("canRetry"));
        var saved = history.retry(RUN);
        Assert.assertEquals(saved.getString("suite"), "suites/levels/smoke-testng.xml");
        Assert.assertEquals(saved.getInt("workers"), 3);
        Assert.assertFalse(saved.getBoolean("directSales"));
        Assert.assertEquals(saved.getString("costPolicy"), "LastPrice");
        Assert.assertTrue(saved.getBoolean("directPurchases"));
        Assert.assertTrue(saved.getBoolean("headless"));
        Assert.assertFalse(saved.getBoolean("resourceProtection"));
        Assert.assertTrue(saved.getString("loginUrl").isEmpty());
        Files.writeString(
                run.resolve("request.json"), request.put("customLoginUrl", true).toString());
        var explicitRetry = history.retry(RUN);
        Assert.assertEquals(explicitRetry.getString("loginUrl"), request.getString("url"));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        StudioFailedReplay.validateSelection(
                                new JSONObject(explicitRetry.toString())
                                        .put("loginUrl", "https://different.invalid"),
                                explicitRetry));

        Files.writeString(marker, "{\"cleaned\":true,\"exitCode\":1,\"stopped\":true}");
        Assert.assertEquals(history.list("", false).getJSONObject(0).getString("phase"), "stopped");
        Assert.assertTrue(history.list("", false).getJSONObject(0).getBoolean("canRetry"));

        Files.writeString(
                marker, "{\"cleaned\":false,\"exitCode\":2,\"stopped\":true,\"stopOnly\":true}");
        Assert.assertEquals(
                history.list("", false).getJSONObject(0).getString("phase"), "stopped-only");

        Files.writeString(marker, "{\"cleaned\":false,\"exitCode\":2}");
        Assert.assertFalse(history.list("", false).getJSONObject(0).getBoolean("canRetry"));
        Assert.expectThrows(IllegalStateException.class, () -> history.retry(RUN));
        Assert.expectThrows(IllegalArgumentException.class, () -> history.retry("../run"));
    }

    @Test
    public void preservesActiveGitHubRunsUntilTheirCompletionIsConfirmed() throws Exception {
        Path project = Files.createTempDirectory("studio-history-active-").toAbsolutePath();
        Path runs = project.resolve("target/react-studio-runs");
        var allure = new StudioAllureReport(runs);
        var running =
                new JSONObject()
                        .put("runId", 42)
                        .put("url", "https://github.com/example/erp/actions/runs/42")
                        .put("phase", "running")
                        .put("active", true);
        new StudioRunHistory(project, allure).rememberGitHub(running);

        var restored = new StudioRunHistory(project, allure);
        Assert.assertEquals(restored.activeGitHubRuns(), java.util.Set.of(42L));
        Assert.assertTrue(restored.list("", false).getJSONObject(0).getBoolean("savedSnapshot"));

        restored.rememberGitHub(
                new JSONObject(running.toString()).put("phase", "done").put("active", false));
        Assert.assertTrue(new StudioRunHistory(project, allure).activeGitHubRuns().isEmpty());
    }

    @Test
    public void reloadsOnlyConfirmedGitHubIdentityWithoutFramesOrSecrets() throws Exception {
        Path project = Files.createTempDirectory("studio-github-history-").toAbsolutePath();
        Path runs = project.resolve("target/react-studio-runs");
        var allure = new StudioAllureReport(runs);
        var history = new StudioRunHistory(project, allure);
        var snapshot =
                new JSONObject()
                        .put("runId", 42)
                        .put("url", "https://github.com/example/erp/actions/runs/42")
                        .put("phase", "failed")
                        .put("countsAvailable", true)
                        .put("passed", 2)
                        .put("failed", 1)
                        .put("skipped", 0)
                        .put("frames", "private")
                        .put("remoteError", "private");
        history.rememberGitHub(snapshot);
        history.rememberGitHub(new JSONObject(snapshot.toString()).put("runId", 43));

        var entries = new StudioRunHistory(project, allure).list("", false);
        Assert.assertEquals(entries.length(), 1);
        var result = entries.getJSONObject(0);
        Assert.assertEquals(result.getLong("runId"), 42L);
        Assert.assertEquals(result.getInt("failed"), 1);
        Assert.assertFalse(result.has("frames"));
        Assert.assertFalse(result.has("remoteError"));
    }
}
