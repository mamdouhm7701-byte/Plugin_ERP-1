package SuiteSupport;

import java.nio.file.*;
import java.util.UUID;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class StudioBugReportTest {
    @Test
    public void deletionRemovesOnlyDerivedHtmlAndKeepsRawEvidence() throws Exception {
        Path project = Files.createTempDirectory("studio-bug-report-").toRealPath();
        Path runs = Files.createDirectories(project.resolve("target/react-studio-runs"));
        String id = UUID.randomUUID().toString();
        Path run = Files.createDirectories(runs.resolve(id));
        Path results = Files.createDirectory(run.resolve("allure-results"));
        Files.writeString(
                results.resolve("case-result.json"),
                "{\"fullName\":\"Invoice.Sales.check\",\"name\":\"check\",\"status\":\"failed\",\"statusDetails\":{\"message\":\"expected [1] but found [2]\"}}");
        Files.writeString(run.resolve("request.json"), "{\"level\":\"Smoke\"}");
        Path journal =
                Files.createDirectories(project.resolve("target/sales-fixtures"))
                        .resolve("recovery.json");
        Files.writeString(journal, "owned");
        var reports = new StudioBugReport(project, runs);
        reports.regenerate(new JSONObject().put("localId", id));
        Assert.assertTrue(
                Files.isRegularFile(
                        run.resolve("qa-reports").resolve(id).resolve("bug-report.html")));
        reports.delete(new JSONObject().put("localId", id));
        Assert.assertFalse(
                Files.exists(run.resolve("qa-reports").resolve(id).resolve("bug-report.html")));
        Assert.assertTrue(Files.isRegularFile(results.resolve("case-result.json")));
        Assert.assertEquals(Files.readString(journal), "owned");
        reports.regenerate(new JSONObject().put("localId", id));
        Assert.assertTrue(
                Files.isRegularFile(
                        run.resolve("qa-reports").resolve(id).resolve("bug-report.html")));
    }

    @Test
    public void selectedRerunRejectsUnknownStudioIds() throws Exception {
        Path project = Files.createTempDirectory("studio-bug-rerun-").toRealPath();
        Path runs = Files.createDirectories(project.resolve("target/react-studio-runs"));
        var reports = new StudioBugReport(project, runs);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> reports.rerun(new JSONObject().put("localId", "../other")));
    }
}
