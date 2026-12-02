/* شرح الملف: اختبارات حذف فرع التجربة فقط بعد التأكد من انتهاء تنظيف بياناته.
 */
package SuiteSupport;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.file.*;

public final class BusinessBranchCleanupTest {
    @Test
    public void foreignCostAuditIsScopedByOriginFolderEndpointAndOwner()throws Exception {
        Path project=Files.createTempDirectory("cost-audit-origin-");
        Path file=project.resolve("target/inventory-audit-documents/audit.json");Files.createDirectories(file.getParent());
        var row=new org.json.JSONObject().put("branchId","reused-id").put("origin",CostV2Target.HISTORICAL_ORIGIN)
                .put("name","QA-BD-cost-v2-MATCH-3441ddfc-4b1-3cafba4f-52f").put("endpoint","Stocktakings")
                .put("id","audit-owned").put("values",new org.json.JSONObject());
        String original=new org.json.JSONArray().put(row).toString();Files.writeString(file,original);
        Assert.assertTrue(BusinessBranchCleanup.pendingRecoveryFiles(project,"reused-id",CostV2Target.ORDINARY_TEST_ORIGIN).isEmpty());
        Assert.assertEquals(Files.readString(file),original,"Preserved audit must never be changed");
        Assert.assertEquals(BusinessBranchCleanup.pendingRecoveryFiles(project,"reused-id",CostV2Target.HISTORICAL_ORIGIN).size(),1);
        for(var mutation:java.util.Map.of("endpoint","Stores","name","QA-BD-unrelated-audit","origin",CostV2Target.ORDINARY_TEST_ORIGIN).entrySet()){
            var changed=new org.json.JSONObject(row.toString()).put(mutation.getKey(),mutation.getValue());
            Files.writeString(file,new org.json.JSONArray().put(changed).toString());
            Assert.assertEquals(BusinessBranchCleanup.pendingRecoveryFiles(project,"reused-id",CostV2Target.ORDINARY_TEST_ORIGIN).size(),1);
        }
        Files.writeString(file,original);Path other=project.resolve("target/purchase-fixtures/audit.json");Files.createDirectories(other.getParent());
        Files.move(file,other);
        Assert.assertEquals(BusinessBranchCleanup.pendingRecoveryFiles(project,"reused-id",CostV2Target.ORDINARY_TEST_ORIGIN).size(),1);
    }
    @Test
    public void costOriginsWithReusedBranchIdRemainDistinctButUnknownJournalsBlock()throws Exception {
        Path project=Files.createTempDirectory("cost-origin-recovery-");
        Path file=project.resolve("target/purchase-fixtures/historical.json");Files.createDirectories(file.getParent());
        var row=new org.json.JSONObject().put("branchId","reused-id").put("origin",CostV2Target.HISTORICAL_ORIGIN)
                .put("name","COST_V2_TEST-store-owned").put("endpoint","Stores").put("id","owned-store")
                .put("values",new org.json.JSONObject());
        var rows=new org.json.JSONArray().put(row);Files.writeString(file,rows.toString());
        Assert.assertTrue(BusinessBranchCleanup.pendingRecovery(project,"reused-id"));
        Assert.assertTrue(BusinessBranchCleanup.pendingRecoveryFiles(project,"reused-id",CostV2Target.ORDINARY_TEST_ORIGIN).isEmpty());
        Assert.assertEquals(BusinessBranchCleanup.pendingRecoveryFiles(project,"reused-id",CostV2Target.HISTORICAL_ORIGIN).size(),1);
        Assert.assertEquals(Files.readString(file),rows.toString(),"Historical journal must remain unchanged");
        var current=new org.json.JSONObject(row.toString()).put("origin",CostV2Target.ORDINARY_TEST_ORIGIN);
        Files.writeString(file,new org.json.JSONArray().put(row).put(current).toString());
        Assert.assertEquals(BusinessBranchCleanup.pendingRecoveryFiles(project,"reused-id",CostV2Target.ORDINARY_TEST_ORIGIN).size(),1,
                "A mixed journal containing current-origin recovery must still block");
        for(String field:java.util.List.of("origin","branchId","name")){
            var unknown=new org.json.JSONObject(row.toString());unknown.remove(field);
            if(field.equals("branchId"))unknown.put("ownerErpBranchId","reused-id");
            Files.writeString(file,new org.json.JSONArray().put(unknown).toString());
            Assert.assertEquals(BusinessBranchCleanup.pendingRecoveryFiles(project,"reused-id",CostV2Target.ORDINARY_TEST_ORIGIN).size(),1,field);
        }
        row.put("_branchProfile",new org.json.JSONObject().put("expected",new org.json.JSONObject().put("branchId","reused-id")));
        Files.writeString(file,new org.json.JSONArray().put(row).toString());
        Assert.assertEquals(BusinessBranchCleanup.pendingRecoveryFiles(project,"reused-id",CostV2Target.ORDINARY_TEST_ORIGIN).size(),1);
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
