package SuiteSupport;

import org.json.*;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.file.*;

public final class BranchLifecycleViewTest {
    @Test
    public void erpBranchStateUsesItsOwnCompletionWhileHrCleanupRemainsPending() throws Exception {
        Path project = Files.createTempDirectory("branch-hr-stage-").toAbsolutePath();
        Path run = Files.createDirectories(project.resolve("target/run"));
        Path cleanup = Files.createDirectories(project.resolve("target/validation/owned"));
        Path registry = project.resolve("config/business-branch-state/0123456789abcdef.json");
        Files.createDirectories(registry.getParent());
        Files.writeString(registry, new JSONObject().put("status", "VERIFIED").toString());
        Files.writeString(
                run.resolve("erp-completion.json"),
                new JSONObject().put("cleaned", true).toString());
        Files.writeString(
                run.resolve("round-completion.json"),
                new JSONObject().put("cleaned", false).toString());
        BranchLifecycleView.sources(project, run, cleanup, "business-0123456789abcdef");
        Assert.assertEquals(
                BranchLifecycleView.read(project, run).getString("status"), "READY_CLEANED");
        Assert.assertFalse(BranchLifecycleView.read(project, run).getBoolean("hold"));
    }

    @Test
    public void derivesRecoveryOnlyFromCleanupFileAndHoldsUnfinishedBranches() {
        var registry = new JSONObject().put("status", "VERIFIED");
        var incomplete = new JSONObject().put("cleaned", false);
        var pending = BranchLifecycleView.calculate(registry, new JSONObject(), incomplete, true);
        Assert.assertEquals(pending.getString("status"), "VERIFIED_CLEANUP_PENDING");
        Assert.assertTrue(pending.getBoolean("hold"));
        var recovery =
                BranchLifecycleView.calculate(
                        registry,
                        new JSONObject().put("status", "RECOVERY_REQUIRED"),
                        incomplete,
                        true);
        Assert.assertEquals(recovery.getString("status"), "RECOVERY_REQUIRED");
        Assert.assertTrue(recovery.getBoolean("hold"));
        Assert.assertEquals(registry.getString("status"), "VERIFIED");
    }

    @Test
    public void cleanCompletionCannotHidePendingJournalAndReadyMeansNoPendingData() {
        var registry = new JSONObject().put("status", "VERIFIED");
        Assert.assertTrue(
                BranchLifecycleView.calculate(
                                registry,
                                new JSONObject(),
                                new JSONObject().put("cleaned", true),
                                true)
                        .getBoolean("hold"));
        var clean =
                BranchLifecycleView.calculate(
                        registry, new JSONObject(), new JSONObject().put("cleaned", true), false);
        Assert.assertEquals(clean.getString("status"), "READY_CLEANED");
        Assert.assertFalse(clean.getBoolean("hold"));
    }

    @Test
    public void readOnlyViewPreventsReuseWithoutEditingRegistry() throws Exception {
        Path project = Files.createTempDirectory("branch-hold-contract-");
        Path journal = project.resolve("target/purchase-fixtures/owned.json");
        Files.createDirectories(journal.getParent());
        Files.writeString(
                journal,
                new JSONArray()
                        .put(new JSONObject().put("branchId", "held-branch").put("id", "owned"))
                        .toString());
        Path cleanup = project.resolve("target/validation/owned/branch-cleanup.json");
        Files.createDirectories(cleanup.getParent());
        String content =
                new JSONObject()
                        .put("status", "RECOVERY_REQUIRED")
                        .put("branchId", "held-branch")
                        .toString();
        Files.writeString(cleanup, content);
        Assert.expectThrows(
                IllegalStateException.class,
                () -> BranchLifecycleView.requireUsable(project, "held-branch"));
        BranchLifecycleView.requireUsable(project, "another-branch");
        Assert.assertEquals(Files.readString(cleanup), content);
    }

    @Test
    public void reportAndStudioReadTheSameSourcesWithoutChangingTheirStatus() throws Exception {
        Path project = Files.createTempDirectory("branch-view-contract-").toAbsolutePath();
        Path run = project.resolve("target/run");
        Path cleanup = project.resolve("target/validation/owned");
        Path registry = project.resolve("config/business-branch-state/0123456789abcdef.json");
        Files.createDirectories(run.resolve("failure-review"));
        Files.createDirectories(cleanup);
        Files.createDirectories(registry.getParent());
        String original =
                new JSONObject().put("status", "VERIFIED").put("branchId", "owned").toString();
        Files.writeString(registry, original);
        String cleanupOriginal = new JSONObject().put("status", "RECOVERY_REQUIRED").toString();
        Files.writeString(cleanup.resolve("branch-cleanup.json"), cleanupOriginal);
        Files.writeString(
                run.resolve("round-completion.json"),
                new JSONObject().put("cleaned", false).toString());
        Files.writeString(run.resolve("failure-review/summary.json"), "{}");
        Files.writeString(run.resolve("failure-review/summary.html"), "<html><body></body></html>");
        BranchLifecycleView.sources(project, run, cleanup, "business-0123456789abcdef");
        BranchLifecycleView.report(project, run);
        Assert.assertEquals(
                BranchLifecycleView.read(project, run).getString("status"), "RECOVERY_REQUIRED");
        Assert.assertTrue(
                Files.readString(run.resolve("failure-review/summary.html"))
                        .contains("RECOVERY_REQUIRED"));
        Assert.assertEquals(Files.readString(registry), original);
        Assert.assertEquals(
                Files.readString(cleanup.resolve("branch-cleanup.json")), cleanupOriginal);
    }
}
