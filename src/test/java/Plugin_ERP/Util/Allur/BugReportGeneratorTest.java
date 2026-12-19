package Plugin_ERP.Util.Allur;

import Plugin_ERP.Util.Allur.ReviewJson.*;
import java.nio.file.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class BugReportGeneratorTest {
    @Test
    public void countersMatchRawResultsAndDoNotInventPlannedCounts() throws Exception {
        Path run = runFolder();
        put(run, result("passed", "Invoice.Sales.passCase", "ok"));
        put(run, result("failed", "Invoice.Sales.failCase", "expected [10] but found [8]"));
        put(run, result("skipped", "Invoice.Sales.skipCase", "skipped"));
        BugReportGenerator.generate(run.resolve("allure-results"), run.getFileName().toString());
        JSONObject summary =
                new JSONObject(
                        Files.readString(
                                run.resolve("qa-reports")
                                        .resolve(run.getFileName().toString())
                                        .resolve("execution-summary.json")));
        Assert.assertEquals(summary.getInt("passed"), 1);
        Assert.assertEquals(summary.getInt("failed"), 1);
        Assert.assertEquals(summary.getInt("skipped"), 1);
        Assert.assertEquals(summary.getInt("unknownStatus"), 0);
        Assert.assertEquals(summary.getInt("executed"), 3);
        Assert.assertFalse(summary.getBoolean("plannedKnown"));
        Assert.assertFalse(summary.getBoolean("remainingKnown"));
        Assert.assertFalse(summary.getBoolean("completionKnown"));
        Assert.assertTrue(
                Files.readString(
                                run.resolve("qa-reports")
                                        .resolve(run.getFileName().toString())
                                        .resolve("bug-report.html"))
                        .contains("تقرير أعطال التشغيل"));
    }

    @Test
    public void timeoutStaysUnknownAndConfirmedRegisterMatchIsRequired() throws Exception {
        var unknown =
                BugClassification.classify(
                        "failed", "expected condition failed: timeout", "", "", false, false);
        Assert.assertEquals(unknown.kind(), BugClassification.Kind.UNKNOWN);
        Path run = runFolder();
        put(
                run,
                result(
                        "failed",
                        "Purches.PurchaseInvoiceCoverageTest.zeroQuantityCannotSave",
                        "حفظ التطبيق بند مشتريات بكمية صفر في Purch"));
        BugReportGenerator.generate(run.resolve("allure-results"), run.getFileName().toString());
        JSONObject details =
                new JSONObject(
                        Files.readString(
                                run.resolve("qa-reports")
                                        .resolve(run.getFileName().toString())
                                        .resolve("failure-details.json")));
        Assert.assertEquals(
                details.getJSONArray("failures").getJSONObject(0).getString("classification"),
                "CONFIRMED_APPLICATION");
    }

    @Test
    public void htmlEscapesContentAndRedactsSecrets() throws Exception {
        Path run = runFolder();
        put(
                run,
                result(
                        "failed",
                        "Invoice.Sales.check",
                        "<script>alert(1)</script> password=secret"));
        Path html =
                BugReportGenerator.generate(
                        run.resolve("allure-results"), run.getFileName().toString());
        String page = Files.readString(html);
        Assert.assertFalse(page.contains("<script>alert(1)</script>"));
        Assert.assertFalse(page.contains("password=secret"));
        Assert.assertTrue(page.contains("[محذوف]") || page.contains("&lt;script&gt;"));
    }

    @Test
    public void unknownStatusIsCountedWithoutInventingPassOrFail() throws Exception {
        Path run = runFolder();
        JSONObject incomplete = result("passed", "Invoice.Sales.incomplete", "ok");
        incomplete.remove("status");
        put(run, incomplete);
        BugReportGenerator.generate(run.resolve("allure-results"), run.getFileName().toString());
        JSONObject summary =
                new JSONObject(
                        Files.readString(
                                run.resolve("qa-reports")
                                        .resolve(run.getFileName().toString())
                                        .resolve("execution-summary.json")));
        Assert.assertEquals(summary.getInt("passed"), 0);
        Assert.assertEquals(summary.getInt("failed"), 0);
        Assert.assertEquals(summary.getInt("unknownStatus"), 1);
        Assert.assertEquals(summary.getInt("executed"), 1);
        Assert.assertEquals(summary.getInt("invocations"), 1);
    }

    @Test
    public void remainingStaysUnknownWhenPreviewCountsDoNotMatchPlannedCases() throws Exception {
        Path run = runFolder();
        put(run, result("passed", "Invoice.Sales.passCase", "ok"));
        put(run, result("failed", "Invoice.Sales.failCase", "expected [10] but found [8]"));
        Files.createDirectories(run.resolve("live-preview"));
        Files.writeString(
                run.resolve("live-preview/state.json"),
                "{\"totalCases\":1,\"remainingCases\":0,\"passed\":1,\"failed\":1,\"skipped\":0}");
        BugReportGenerator.generate(run.resolve("allure-results"), run.getFileName().toString());
        JSONObject summary =
                new JSONObject(
                        Files.readString(
                                run.resolve("qa-reports")
                                        .resolve(run.getFileName().toString())
                                        .resolve("execution-summary.json")));
        Assert.assertTrue(summary.getBoolean("plannedKnown"));
        Assert.assertEquals(summary.getInt("planned"), 1);
        Assert.assertEquals(summary.getInt("executed"), 2);
        Assert.assertFalse(summary.getBoolean("remainingKnown"));
        Assert.assertFalse(summary.getBoolean("completionKnown"));
    }

    @Test
    public void unrelatedFailuresAreNotMergedIntoOneGroup() throws Exception {
        Path run = runFolder();
        put(run, result("failed", "Invoice.Sales.first", "timeout waiting for element"));
        put(run, result("failed", "Invoice.Sales.second", "timeout waiting for element"));
        BugReportGenerator.generate(run.resolve("allure-results"), run.getFileName().toString());
        JSONObject details =
                new JSONObject(
                        Files.readString(
                                run.resolve("qa-reports")
                                        .resolve(run.getFileName().toString())
                                        .resolve("failure-details.json")));
        Assert.assertEquals(details.getJSONArray("failures").length(), 2);
        Assert.assertEquals(details.getJSONArray("groups").length(), 0);
        Assert.assertEquals(
                details.getJSONArray("failures").getJSONObject(0).getString("classification"),
                "UNKNOWN");
    }

    @Test
    public void retestComparisonDoesNotTreatUnrerunFailuresAsResolved() throws Exception {
        Path previous = runFolder();
        put(previous, result("failed", "Invoice.Sales.first", "expected [1] but found [2]"));
        put(previous, result("failed", "Invoice.Sales.second", "expected [3] but found [4]"));
        BugReportGenerator.generate(
                previous.resolve("allure-results"), previous.getFileName().toString());
        Path current = runFolder();
        Files.writeString(
                current.resolve("request.json"),
                "{\"level\":\"Smoke\",\"environment\":\"Cloud\",\"activity\":\"PUBLIC\",\"rerunSource\":\""
                        + previous.getFileName()
                        + "\"}");
        put(current, result("failed", "Invoice.Sales.first", "expected [1] but found [2]"));
        BugReportGenerator.generate(
                current.resolve("allure-results"), current.getFileName().toString());
        JSONObject details =
                new JSONObject(
                        Files.readString(
                                current.resolve("qa-reports")
                                        .resolve(current.getFileName().toString())
                                        .resolve("failure-details.json")));
        JSONObject comparison = details.getJSONObject("comparison");
        Assert.assertEquals(comparison.getJSONArray("stillFailing").length(), 1);
        Assert.assertEquals(comparison.getJSONArray("notRetested").length(), 1);
        Assert.assertEquals(comparison.getJSONArray("resolved").length(), 0);
    }

    @Test
    public void deletingHtmlKeepsAllureResultsAndAllowsRegeneration() throws Exception {
        Path run = runFolder();
        put(run, result("failed", "Invoice.Sales.check", "expected [1] but found [2]"));
        Path results = run.resolve("allure-results");
        BugReportGenerator.generate(results, run.getFileName().toString());
        BugReportStore.deleteHtml(run);
        Assert.assertTrue(Files.isDirectory(results));
        Assert.assertFalse(
                Files.exists(
                        run.resolve("qa-reports")
                                .resolve(run.getFileName().toString())
                                .resolve("bug-report.html")));
        Assert.assertTrue(
                Files.isRegularFile(
                        BugReportStore.regenerate(results, run.getFileName().toString())));
        Assert.expectThrows(
                IllegalArgumentException.class, () -> BugReportPaths.safeRunId("../escape"));
    }

    private static Path runFolder() throws Exception {
        Path run = Files.createTempDirectory("bug-report-run-").toRealPath();
        Files.createDirectory(run.resolve("allure-results"));
        Files.writeString(
                run.resolve("request.json"),
                "{\"level\":\"Smoke\",\"environment\":\"Cloud\",\"activity\":\"PUBLIC\"}");
        return run;
    }

    private static JSONObject result(String status, String fullName, String message) {
        return new JSONObject()
                .put("fullName", fullName)
                .put("name", fullName)
                .put("status", status)
                .put("start", 1)
                .put("stop", 11)
                .put(
                        "statusDetails",
                        new JSONObject().put("message", message).put("trace", message))
                .put(
                        "labels",
                        new JSONArray()
                                .put(
                                        new JSONObject()
                                                .put("name", "testClass")
                                                .put(
                                                        "value",
                                                        fullName.substring(
                                                                0, fullName.lastIndexOf('.')))));
    }

    private static void put(Path run, JSONObject test) throws Exception {
        Files.writeString(
                run.resolve("allure-results")
                        .resolve(test.getString("name").hashCode() + "-result.json"),
                test.toString());
    }
}
