/* شرح الملف: اختبارات حذف فرع التجربة فقط بعد التأكد من انتهاء تنظيف بياناته.
 */
package SuiteSupport;

import java.nio.file.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class BusinessBranchCleanupTest {
    @Test
    public void originalGuardKeepsHistoricalCostJournalsBlockingRegardlessOfOrigin()
            throws Exception {
        Path project = Files.createTempDirectory("original-historical-recovery-");
        Path file = project.resolve("target/purchase-fixtures/historical.json");
        Files.createDirectories(file.getParent());
        String text =
                "[{\"branchId\":\"same-id\",\"origin\":\"http://historical\",\"name\":\"COST_V2_TEST-owned\"}]";
        Files.writeString(file, text);
        Assert.assertEquals(
                BusinessBranchCleanup.pendingRecoveryFiles(project, "same-id"),
                java.util.List.of("target/purchase-fixtures/historical.json"));
        Assert.assertEquals(Files.readString(file), text);
    }

    @Test
    public void absentBranchRequiresCompleteIdentityAndPaginationEvidence() {
        var valid =
                new org.json.JSONObject(
                        """
                        {"status":"ALREADY_ABSENT","absence":{
                          "complete":true,"idFound":false,"ownerFound":false,"seen":22,"total":22}}
                        """);
        Assert.assertTrue(BusinessBranchCleanup.deletionConfirmed(valid));
        for (String field :
                java.util.List.of("complete", "idFound", "ownerFound", "seen", "total")) {
            var missing = new org.json.JSONObject(valid.toString());
            missing.getJSONObject("absence").remove(field);
            Assert.assertFalse(BusinessBranchCleanup.deletionConfirmed(missing), field);
        }
        for (var mismatch :
                java.util.Map.of(
                                "complete",
                                false,
                                "idFound",
                                true,
                                "ownerFound",
                                true,
                                "seen",
                                21,
                                "total",
                                23)
                        .entrySet()) {
            var invalid = new org.json.JSONObject(valid.toString());
            invalid.getJSONObject("absence").put(mismatch.getKey(), mismatch.getValue());
            Assert.assertFalse(BusinessBranchCleanup.deletionConfirmed(invalid), mismatch.getKey());
        }
        for (Object count : java.util.List.of(-1, 22.5, "22")) {
            var invalid = new org.json.JSONObject(valid.toString());
            invalid.getJSONObject("absence").put("seen", count).put("total", count);
            Assert.assertFalse(BusinessBranchCleanup.deletionConfirmed(invalid));
        }
        for (String status :
                java.util.List.of("OWNERSHIP_REFUSED", "READ_REFUSED", "ABSENCE_UNCERTAIN")) {
            var refused = new org.json.JSONObject(valid.toString()).put("status", status);
            Assert.assertFalse(BusinessBranchCleanup.deletionConfirmed(refused));
        }
        Assert.assertTrue(
                BusinessBranchCleanup.deletionConfirmed(
                        new org.json.JSONObject().put("status", "DELETED")));
    }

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
