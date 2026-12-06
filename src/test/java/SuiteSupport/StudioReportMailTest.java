package SuiteSupport;

import java.nio.file.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.ZipFile;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class StudioReportMailTest {
    @Test
    public void stoppedRunsKeepTheirCleanupOutcomeWithoutClaimingFullSuiteSuccess()
            throws Exception {
        Path run = fixture();
        Path result = run.resolve("allure-results/one-result.json");
        Files.writeString(
                result,
                new JSONObject(Files.readString(result)).put("status", "passed").toString());
        Files.writeString(
                run.resolve("round-completion.json"),
                "{\"cleaned\":true,\"stopped\":true,\"exitCode\":0}");
        Path bundle =
                StudioReportMail.packageReport(
                        run, "stopped", run.resolve("report-open-directly/index.html"));
        Assert.assertTrue(
                Files.readString(bundle.resolve("subject.txt")).contains("تشغيل غير مكتمل"));
        Assert.assertTrue(Files.readString(bundle.resolve("summary.txt")).contains("التنضيف مؤكد"));
    }

    @Test
    public void passingCasesCannotMakeUnconfirmedCleanupLookLikeAnOverallSuccess()
            throws Exception {
        Path run = fixture();
        Path result = run.resolve("allure-results/one-result.json");
        Files.writeString(
                result,
                new JSONObject(Files.readString(result)).put("status", "passed").toString());
        Path bundle =
                StudioReportMail.packageReport(
                        run, "id", run.resolve("report-open-directly/index.html"));
        Assert.assertTrue(
                Files.readString(bundle.resolve("subject.txt")).contains("التنضيف غير مؤكد"));
        Assert.assertFalse(
                Files.readString(bundle.resolve("summary.txt")).contains("نجح التشغيل بالكامل"));
    }

    @Test
    public void interruptedDeliveryDoesNotLookPermanentlyInProgressAfterRestart() throws Exception {
        Path run = fixture();
        Files.writeString(
                run.resolve("mail-status.json"),
                new JSONObject().put("status", "sending").put("ownerPid", 99999991).toString());
        Assert.assertEquals(StudioReportMail.status(run), "unconfirmed");
    }

    private static Path fixture() throws Exception {
        Path run = Files.createTempDirectory("studio-mail-contract-").toAbsolutePath();
        Files.writeString(
                run.resolve("request.json"),
                "{\"tenant\":\"SavedTenant\",\"level\":\"XML:original.xml\"}");
        Files.writeString(
                run.resolve("round-completion.json"), "{\"cleaned\":false,\"exitCode\":2}");
        Path results = Files.createDirectory(run.resolve("allure-results"));
        Files.writeString(
                results.resolve("one-result.json"),
                "{\"uuid\":\"one\",\"fullName\":\"fake.test\",\"status\":\"failed\",\"start\":100,\"stop\":400,\"statusDetails\":{\"message\":\"example"
                        + " failure\"}}");
        Files.writeString(
                results.resolve("two-result.json"),
                "{\"uuid\":\"two\",\"status\":\"passed\",\"start\":150,\"stop\":450}");
        Files.writeString(
                Files.createDirectory(run.resolve("testng")).resolve("index.html"), "saved TestNG");
        Files.writeString(
                Files.createDirectory(run.resolve("report-open-directly")).resolve("index.html"),
                "saved Allure");
        return run;
    }

    @Test
    public void sendsTheSelectedSavedRunAndPreservesUnconfirmedCleanupAndPartialDelivery()
            throws Exception {
        Path run = fixture();
        var calls = new AtomicInteger();
        StudioReportMail.send(
                run,
                "selected-run",
                run.resolve("report-open-directly/index.html"),
                bundle -> {
                    calls.incrementAndGet();
                    Assert.assertEquals(StudioReportMail.status(run), "sending");
                    String summary = Files.readString(bundle.resolve("summary.txt"));
                    Assert.assertTrue(summary.contains("SavedTenant"));
                    Assert.assertTrue(summary.contains("selected-run"));
                    Assert.assertTrue(summary.contains("اكتمال التنضيف غير مؤكد"));
                    Assert.assertTrue(summary.contains("Passed: 1"));
                    try (var zip = new ZipFile(bundle.resolve("allure-report.zip").toFile())) {
                        Assert.assertNotNull(zip.getEntry("index.html"));
                    }
                    Files.writeString(
                            bundle.resolve("delivery-status.txt"),
                            "SMTP accepted; reports=partial");
                });
        Assert.assertEquals(calls.get(), 1);
        Assert.assertEquals(StudioReportMail.status(run), "partial");
        Assert.assertTrue(Files.isRegularFile(run.resolve("allure-results/one-result.json")));
    }

    @Test
    public void deliveryFailureIsUnconfirmedWithoutAnAutomaticRetry() throws Exception {
        Path run = fixture();
        var calls = new AtomicInteger();
        Assert.expectThrows(
                java.io.IOException.class,
                () ->
                        StudioReportMail.send(
                                run,
                                "id",
                                run.resolve("report-open-directly/index.html"),
                                bundle -> {
                                    calls.incrementAndGet();
                                    throw new java.io.IOException("SMTP response lost");
                                }));
        Assert.assertEquals(calls.get(), 1);
        Assert.assertEquals(StudioReportMail.status(run), "unconfirmed");
    }
}
