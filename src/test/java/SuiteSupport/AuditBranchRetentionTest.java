/* شرح الملف: يثبت حفظ فرع الجرد والخزينة بدون حذف سجلاته، ورفض اعتبار بيانات التنظيف المتعطلة احتفاظًا مقصودًا. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.nio.file.*;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

public class AuditBranchRetentionTest {
    @Test
    public void retainsOnlyExplicitlyOwnedAuditBranchWithoutDeletingJournals() throws Exception {
        Path project = Files.createTempDirectory("audit-retention-");
        var profile = profile();
        var registry = registry(project, profile);
        Path journal = project.resolve("target/inventory-audit-documents/history.json");
        Files.createDirectories(journal.getParent());
        Files.writeString(journal, "[{\"branchId\":\"owned\"}]");
        AuditBranchRetention.complete(project, profile, project.resolve("evidence"));
        Assert.assertEquals(
                new JSONObject(Files.readString(registry)).getString("status"), "RETAINED_AUDIT");
        Assert.assertTrue(Files.exists(journal));
        Assert.assertEquals(
                new JSONObject(Files.readString(project.resolve("evidence/branch-cleanup.json")))
                        .getString("status"),
                "RETAINED_AUDIT");
        Path unresolved = project.resolve("target/sales-fixtures/failed.json");
        Files.createDirectories(unresolved.getParent());
        Files.writeString(unresolved, "[{\"branchId\":\"owned\"}]");
        Assert.expectThrows(
                IllegalStateException.class,
                () -> AuditBranchRetention.complete(project, profile, project.resolve("evidence")));
        Assert.assertTrue(Files.exists(unresolved));
        var changed =
                new JSONObject(Files.readString(registry)).put("origin", "https://other.invalid");
        Files.writeString(registry, changed.toString());
        Assert.expectThrows(
                IllegalStateException.class,
                () -> AuditBranchRetention.complete(project, profile, project.resolve("evidence")));
    }

    @Test
    public void persistentIdentityIsScopedToTenantAndUserWithoutStoringEither() throws Exception {
        Path root = Path.of("workspace");
        var first = AuditBranchRetention.identityScope(root, "TenantOne", "private-user");
        Assert.assertEquals(
                first, AuditBranchRetention.identityScope(root, "TenantOne", "private-user"));
        Assert.assertNotEquals(
                first, AuditBranchRetention.identityScope(root, "TenantTwo", "private-user"));
        Assert.assertNotEquals(
                first, AuditBranchRetention.identityScope(root, "TenantOne", "other-user"));
        Assert.assertFalse(first.toString().contains("private-user"));
        Assert.assertFalse(first.toString().contains("TenantOne"));
    }

    private static BranchProfile profile() {
        return new BranchProfile(
                "business-0123456789abcdef",
                new BranchSnapshot(
                        "https://example.invalid",
                        "owned",
                        ActivityType.PUBLIC,
                        DiscountLevel.TRANSACTION,
                        TaxPolicy.NET_BASED,
                        StocktakingMethod.PERIODIC));
    }

    private static Path registry(Path project, BranchProfile profile) throws Exception {
        Path file = project.resolve("config/business-branch-state/0123456789abcdef.json");
        Files.createDirectories(file.getParent());
        Files.writeString(
                file,
                new JSONObject()
                        .put("profile", profile.name())
                        .put("branchId", "owned")
                        .put("origin", profile.expected().origin())
                        .put("purpose", "AUDIT")
                        .put("status", "VERIFIED")
                        .toString());
        return file;
    }
}
