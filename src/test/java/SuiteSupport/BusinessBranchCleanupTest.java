/* شرح الملف: اختبارات حذف فرع التجربة فقط بعد التأكد من انتهاء تنظيف بياناته.
 */
package SuiteSupport;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.file.*;

public final class BusinessBranchCleanupTest {
    @Test
    public void githubArtifactsIncludeEveryAuditJournalRequiredForRecovery() throws Exception {
        String workflow = Files.readString(Path.of(".github/workflows/erp-live.yml"));
        for (String folder :
                java.util.List.of(
                        "hr-case-movements",
                        "hr-case-payrolls",
                        "dealer-page-records",
                        "posting-recovery",
                        "treasury-audit",
                        "treasury-audit-masters",
                        "treasury-audit-financial",
                        "inventory-audit-documents",
                        "inventory-audit-masters")) {
            Assert.assertTrue(
                    workflow.contains("target/" + folder + "/")
                            || folder.endsWith("recovery")
                                    && workflow.contains("target/*recovery*/"),
                    "Recovery journal must survive hosted runner disposal: " + folder);
        }
    }

    @Test
    public void retainedFinancialAndAuditHistoryPreventsBranchDeletion() throws Exception {
        for (String name :
                java.util.List.of(
                        "hr-case-fixtures",
                        "hr-case-movements",
                        "hr-case-payrolls",
                        "dealer-page-records",
                        "posting-recovery",
                        "treasury-audit",
                        "treasury-audit-masters",
                        "treasury-audit-financial",
                        "inventory-audit-documents",
                        "inventory-audit-masters")) {
            Path project = Files.createTempDirectory("retained-branch-");
            Path directory = project.resolve("target").resolve(name);
            Files.createDirectories(directory);
            Files.writeString(directory.resolve("retained.json"), "[{\"branchId\":\"owned\"}]");
            Assert.assertTrue(BusinessBranchCleanup.pendingRecovery(project, "owned"), name);
            Assert.assertFalse(BusinessBranchCleanup.pendingRecovery(project, "other"), name);
            Assert.assertEquals(
                    BusinessBranchCleanup.pendingRecoveryFiles(project, "owned"),
                    java.util.List.of("target/" + name + "/retained.json"));
        }
    }

    @Test
    public void pendingFixtureOrLostCreateRetainsOnlyItsBranch() throws Exception {
        Path project = Files.createTempDirectory("branch-cleanup-");
        Path fixtures = project.resolve("target/sales-fixtures");
        Path attempts = project.resolve("target/sales-attempts");
        Files.createDirectories(fixtures);
        Files.createDirectories(attempts);
        Files.writeString(fixtures.resolve("foreign.json"), "[{\"branchId\":\"foreign\"}]");
        Assert.assertFalse(BusinessBranchCleanup.pendingRecovery(project, "owned"));
        Files.writeString(
                attempts.resolve("pending.json"),
                "[{\"_branchProfile\":{\"expected\":{\"branchId\":\"owned\"}}}]");
        Assert.assertTrue(BusinessBranchCleanup.pendingRecovery(project, "owned"));
        Files.writeString(attempts.resolve("pending.json"), "[]");
        Assert.assertFalse(BusinessBranchCleanup.pendingRecovery(project, "owned"));
        Files.writeString(fixtures.resolve("owned.json"), "[{\"branchId\":\"owned\"}]");
        Assert.assertTrue(BusinessBranchCleanup.pendingRecovery(project, "owned"));
    }

    @Test
    public void malformedJournalCannotAuthorizeBranchDeletion() throws Exception {
        Path project = Files.createTempDirectory("branch-cleanup-corrupt-");
        Path directory = project.resolve("target/sales-fixtures");
        Files.createDirectories(directory);
        Files.writeString(directory.resolve("broken.json"), "not-json");
        Assert.expectThrows(
                org.json.JSONException.class,
                () -> BusinessBranchCleanup.pendingRecovery(project, "owned"));
    }
}
