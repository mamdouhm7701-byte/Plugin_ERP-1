package SuiteSupport;

import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class StudioRemoteReportsTest {
    @Test
    public void downloadsOnlyTheSelectedErpRunsExactArtifactAttempt() throws Exception {
        var downloads = new AtomicInteger();
        try (var client =
                new DesktopGitHubClient(
                        (command, environment, input) -> {
                            if (command.get(1).equals("run")) {
                                downloads.incrementAndGet();
                                Assert.assertTrue(command.contains("42"));
                                Assert.assertTrue(command.contains("erp-42-2"));
                                Assert.assertTrue(command.contains("example/erp"));
                                return new DesktopCommands.Result(0, "", "");
                            }
                            String result =
                                    switch (command.get(2)) {
                                        case "user" -> "{\"login\":\"tester\"}";
                                        case "repos/example/erp/actions/runs/42" ->
                                                "{\"id\":42,\"path\":\".github/workflows/erp-live.yml\",\"status\":\"completed\",\"run_attempt\":2}";
                                        case "repos/example/erp/actions/runs/42/artifacts?name=erp-42-2" ->
                                                "{\"artifacts\":[{\"id\":8,\"name\":\"erp-42-2\",\"expired\":false}]}";
                                        case "repos/example/erp/actions/artifacts/8" ->
                                                "{\"id\":8,\"name\":\"erp-42-2\",\"expired\":false}";
                                        default -> throw new AssertionError(command);
                                    };
                            return new DesktopCommands.Result(0, result, "");
                        })) {
            Assert.assertEquals(
                    client.downloadReport(
                            DesktopGitHubClient.reference("example/erp", "42"),
                            Files.createTempDirectory("remote-download-")),
                    "42-2");
            Assert.assertEquals(downloads.get(), 1);
        }
    }

    @Test
    public void importsOnlyEvidenceForLocalReviewAndPreservesTheOriginalExitStatus()
            throws Exception {
        Path project = Files.createTempDirectory("remote-replay-import-").toAbsolutePath();
        var history =
                new StudioRunHistory(
                        project,
                        new StudioAllureReport(project.resolve("target/react-studio-runs")));
        history.rememberGitHub(
                new JSONObject()
                        .put("runId", 42)
                        .put("url", "https://github.com/example/erp/actions/runs/42")
                        .put("phase", "failed")
                        .put("active", false));
        var downloads = new AtomicInteger();
        var remote =
                new StudioRemoteReports(
                        project,
                        history,
                        () ->
                                new DesktopGitHubClient() {
                                    @Override
                                    String downloadReport(Receipt receipt, Path folder)
                                            throws Exception {
                                        downloads.incrementAndGet();
                                        Assert.assertEquals(receipt.id(), 42L);
                                        Path run =
                                                Files.createDirectories(
                                                        folder.resolve("github-run/42-2"));
                                        Files.createDirectory(run.resolve("allure-results"));
                                        Files.writeString(
                                                run.resolve("request.json"),
                                                "{\"level\":\"XML:suites/levels/smoke-testng.xml\"}");
                                        Files.writeString(
                                                run.resolve("completion.json"),
                                                "{\"cleaned\":false,\"exitCode\":2}");
                                        return "42-2";
                                    }

                                    @Override
                                    Receipt dispatch(DesktopGitHubRequest request) {
                                        throw new AssertionError("Import must not dispatch a run");
                                    }
                                });
        String id = remote.importIssues(42);
        Path imported = project.resolve("target/react-studio-runs").resolve(id);
        Assert.assertTrue(Files.isRegularFile(imported.resolve("request.json")));
        Assert.assertFalse(
                new JSONObject(Files.readString(imported.resolve("round-completion.json")))
                        .getBoolean("cleaned"));
        Assert.assertEquals(
                new JSONObject(Files.readString(imported.resolve("round-completion.json")))
                        .getInt("exitCode"),
                2);
        Assert.assertFalse(history.list("", false).getJSONObject(0).optBoolean("canRetry"));
        Assert.assertEquals(downloads.get(), 1);
    }
}
