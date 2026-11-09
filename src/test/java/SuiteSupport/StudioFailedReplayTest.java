package SuiteSupport;

import org.json.*;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.file.*;
import java.util.*;

public final class StudioFailedReplayTest {
    private static JSONObject selection() {
        return new JSONObject()
                .put("environment", "Cloud")
                .put("tenant", "SavedTenant")
                .put("url", "https://example.invalid")
                .put("execution", "LocalHeadless")
                .put("workers", 3)
                .put("resourceProtection", true)
                .put("activity", "PUBLIC")
                .put("discount", "TRANSACTION")
                .put("tax", "NET_BASED")
                .put("stocktaking", "PERIODIC")
                .put("additionalTax", false)
                .put("level", "XML:original.xml")
                .put("userHash", "opaque-hash");
    }

    private static JSONObject context() {
        return new JSONObject()
                .put("selection", selection())
                .put("failedMethods", new JSONArray().put("example.Test#failedMethod"));
    }

    @Test
    public void readsOnlyTheSelectedRunsDedicatedContextsAndRejectsChangedExecution()
            throws Exception {
        Path project = Files.createTempDirectory("studio-replay-").toAbsolutePath();
        Path run = Files.createDirectory(project.resolve("run"));
        Files.writeString(run.resolve("request.json"), selection().toString());
        String session = "session-" + UUID.randomUUID();
        Path store = Files.createDirectories(run.resolve("rerun-context").resolve(session));
        Files.writeString(
                store.getParent().resolve("latest.json"),
                new JSONObject().put("session", session).toString());
        Files.writeString(store.resolve("one.json"), context().toString());
        var contexts = StudioFailedReplay.contexts(project, run);
        Assert.assertEquals(contexts.size(), 1);
        Assert.assertEquals(StudioFailedReplay.count(project, run), 1);
        Files.writeString(
                store.resolve("one.json"),
                context().put("selection", selection().put("workers", 4)).toString());
        Assert.expectThrows(
                IllegalStateException.class, () -> StudioFailedReplay.contexts(project, run));
    }

    @Test
    public void legacyImportUsesExactEvidenceIdsFromThatRunsLog() throws Exception {
        Path project = Files.createTempDirectory("studio-replay-legacy-").toAbsolutePath();
        Path run = Files.createDirectory(project.resolve("run"));
        Files.writeString(run.resolve("request.json"), selection().toString());
        String name = "business-" + UUID.randomUUID();
        Files.writeString(
                run.resolve("run.log"),
                "Native TestNG run; evidence and coverage limits: target/validation/" + name);
        Path session =
                Files.createDirectories(
                        project.resolve("target/rerun-context/session-" + UUID.randomUUID()));
        Files.writeString(session.resolve(name + ".json"), context().toString());
        Files.writeString(
                session.resolve("unrelated.json"),
                context().put("selection", selection().put("tenant", "OtherTenant")).toString());
        Assert.assertEquals(StudioFailedReplay.contexts(project, run).size(), 1);
        Files.writeString(run.resolve("run.log"), "Unrelated execution");
        Assert.assertTrue(StudioFailedReplay.contexts(project, run).isEmpty());
    }

    @Test
    public void savedFailuresCanBeReplayedWithPendingRecovery() throws Exception {
        Path project = Files.createTempDirectory("studio-replay-recovery-").toAbsolutePath();
        Path runs = project.resolve("target/react-studio-runs");
        String id = UUID.randomUUID().toString();
        Path run = Files.createDirectories(runs.resolve(id));
        Files.writeString(run.resolve("request.json"), selection().toString());
        Path completion = run.resolve("round-completion.json");
        String blocked = "{\"cleaned\":false,\"exitCode\":2}";
        Files.writeString(completion, blocked);
        Path store = Files.createDirectories(run.resolve("rerun-context"));
        String session = "session-" + UUID.randomUUID();
        Files.writeString(
                store.resolve("latest.json"), new JSONObject().put("session", session).toString());
        Files.writeString(
                Files.createDirectory(store.resolve(session)).resolve("case.json"),
                context().toString());
        Path journal =
                Files.createDirectories(project.resolve("target/test-fixtures"))
                        .resolve("pending.json");
        String pending = "[{\"branchId\":\"owned\"}]";
        Files.writeString(journal, pending);
        var history = new StudioRunHistory(project, new StudioAllureReport(runs));
        var saved = history.list("", false).getJSONObject(0);
        Assert.assertEquals(saved.getInt("issueCount"), 1);
        Assert.assertTrue(saved.getBoolean("canRetryIssues"));
        Assert.assertEquals(saved.getString("phase"), "blocked");
        Assert.assertEquals(history.retry(id, true).getString("suite"), "original.xml");
        Assert.expectThrows(IllegalStateException.class, () -> history.retry(id));
        Assert.assertEquals(Files.readString(completion), blocked);
        Assert.assertEquals(Files.readString(journal), pending);
        Assert.assertTrue(history.list(id, true).isEmpty());
    }

    @Test
    public void replayCannotChangeExecutionButMailAndVideoCanChange() {
        var saved = selection().put("suite", "original.xml").put("headless", true);
        var edited =
                new JSONObject(saved.toString()).put("sendMail", true).put("recordVideo", true);
        StudioFailedReplay.validateSelection(edited, saved);
        edited.put("workers", 6);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> StudioFailedReplay.validateSelection(edited, saved));
    }
}
