package SuiteSupport;

import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.file.*;
import java.util.UUID;

public final class StudioHistoryDeletionTest {
    @Test
    public void individualDeletionSurvivesRestartAndPreservesReportAndRecoveryEvidence()
            throws Exception {
        Path project = Files.createTempDirectory("studio-history-delete-").toAbsolutePath();
        String id = UUID.randomUUID().toString();
        Path folder = local(project, id);
        Path report = folder.resolve("report.html");
        Path journal =
                Files.createDirectories(project.resolve("target/sales-fixtures"))
                        .resolve("recovery.json");
        Files.writeString(report, "report evidence");
        Files.writeString(journal, "owned recovery evidence");
        var history = history(project);
        Assert.assertEquals(history.delete(new JSONObject().put("localId", id), "", false), 1);
        Assert.assertTrue(history(project).list("", false).isEmpty());
        Assert.assertEquals(history.delete(new JSONObject().put("localId", id), "", false), 0);
        Assert.assertEquals(Files.readString(report), "report evidence");
        Assert.assertEquals(Files.readString(journal), "owned recovery evidence");
        Assert.assertTrue(Files.isRegularFile(folder.resolve("request.json")));
        Assert.assertTrue(Files.isRegularFile(folder.resolve("round-completion.json")));
    }

    @Test
    public void deleteAllCoversOlderPagesButPreservesActiveRunsAndFutureRuns() throws Exception {
        Path project = Files.createTempDirectory("studio-history-clear-").toAbsolutePath();
        for (int i = 0; i < 85; i++) local(project, UUID.randomUUID().toString());
        String active = UUID.randomUUID().toString();
        Path activeFolder = local(project, active);
        Files.delete(activeFolder.resolve("round-completion.json"));
        var history = history(project);
        history.rememberGitHub(remote(42, true));
        history.rememberGitHub(remote(43, false));
        Assert.assertEquals(history.list(active, true).length(), 40);
        Assert.assertEquals(history.delete(new JSONObject().put("all", true), active, true), 86);
        var restored = history(project);
        var remaining = restored.list(active, true);
        Assert.assertEquals(remaining.length(), 1);
        Assert.assertEquals(remaining.getJSONObject(0).getLong("runId"), 42L);
        Assert.assertEquals(restored.activeGitHubRuns(), java.util.Set.of(42L));
        Assert.assertFalse(Files.exists(activeFolder.resolve("history-hidden.json")));
        local(project, UUID.randomUUID().toString());
        Assert.assertEquals(restored.list(active, true).length(), 2);
        restored.rememberGitHub(remote(43, false).put("phase", "failed"));
        Assert.assertEquals(
                restored.list(active, true).length(),
                2,
                "A refreshed deleted snapshot must stay deleted");
    }

    @Test
    public void rejectsActiveRunsStaleIdsAndAmbiguousRequests() throws Exception {
        Path project = Files.createTempDirectory("studio-history-guards-").toAbsolutePath();
        String active = UUID.randomUUID().toString();
        local(project, active);
        var history = history(project);
        history.rememberGitHub(remote(42, true));
        Assert.expectThrows(
                IllegalStateException.class,
                () -> history.delete(new JSONObject().put("runId", 42), active, true));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> history.delete(new JSONObject().put("localId", active), active, true));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> history.delete(new JSONObject().put("localId", "../other"), "", false));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        history.delete(
                                new JSONObject().put("all", true).put("runId", 42), "", false));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        history.delete(
                                new JSONObject().put("localId", active).put("runId", 42),
                                "",
                                false));
        Assert.expectThrows(
                IllegalArgumentException.class, () -> history.delete(new JSONObject(), "", false));
        Assert.assertEquals(history.list("", false).length(), 2);
    }

    private static StudioRunHistory history(Path project) {
        return new StudioRunHistory(
                project, new StudioAllureReport(project.resolve("target/react-studio-runs")));
    }

    private static Path local(Path project, String id) throws Exception {
        Path folder =
                Files.createDirectories(project.resolve("target/react-studio-runs").resolve(id));
        Files.writeString(
                folder.resolve("request.json"),
                "{\"level\":\"XML:suites/levels/smoke-testng.xml\"}");
        Files.writeString(
                folder.resolve("round-completion.json"), "{\"cleaned\":true,\"exitCode\":0}");
        return folder;
    }

    private static JSONObject remote(long id, boolean active) {
        return new JSONObject()
                .put("runId", id)
                .put("url", "https://github.com/example/erp/actions/runs/" + id)
                .put("active", active)
                .put("phase", active ? "running" : "done");
    }
}
