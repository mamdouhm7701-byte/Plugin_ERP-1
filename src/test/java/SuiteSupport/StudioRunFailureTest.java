package SuiteSupport;

import java.nio.file.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class StudioRunFailureTest {
    @Test
    public void preservesCleanupFailureWithoutSavingRawSensitiveText() throws Exception {
        var failure =
                new IllegalStateException(
                        "Owned branch cleanup did not complete",
                        new AssertionError(
                                "Fixture cleanup failed: Fixture delete Stores: "
                                        + "{\"status\":500,\"detail\":\"private-password-value\"}"));
        Path output = Files.createTempDirectory("studio-cleanup-detail-");
        StudioRunFailure.save(output, failure);
        String stored = Files.readString(output.resolve("launch-failure.json"));
        Assert.assertFalse(stored.contains("private-password-value"));
        Assert.assertEquals(StudioRunFailure.details(failure).getInt("httpStatus"), 500);
        Assert.assertTrue(StudioRunFailure.message(output).contains("HTTP 500"));
        Assert.assertFalse(Files.exists(output.resolve("round-completion.json")));
    }

    @Test
    public void doesNotInventAServiceFailureForUnrelatedOrHistoricalRuns() throws Exception {
        Assert.assertFalse(
                StudioRunFailure.details(new IllegalStateException("unavailable"))
                        .has("httpStatus"));
        Path output = Files.createTempDirectory("studio-legacy-failure-");
        Assert.assertEquals(
                StudioRunFailure.message(output), "التشغيل توقف قبل تأكيد اكتمال التنضيف");
    }

    @Test
    public void launchFailuresExposeTheNestedReasonWithoutPrivateRawResponse() throws Exception {
        var failure =
                new IllegalStateException(
                        "private-password", new RuntimeException("net::ERR_INTERNET_DISCONNECTED"));
        var details = StudioRunFailure.details(failure);
        Assert.assertTrue(details.getString("directReason").contains("انقطع"));
        Assert.assertFalse(details.toString().contains("private-password"));
        Path output = Files.createTempDirectory("studio-network-reason-");
        StudioRunFailure.save(output, failure);
        Assert.assertTrue(StudioRunFailure.message(output).contains("انقطع"));
    }
}
