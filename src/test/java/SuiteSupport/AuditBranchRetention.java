/* شرح الملف: يحدد حالات الجرد وتسليم الخزينة التي تحتاج فرعًا محفوظًا، ويسجل الاحتفاظ المقصود بدون إخفاء أي بيانات فشل تنظيف أخرى. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.Util.PropertyReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.json.JSONObject;

final class AuditBranchRetention {
    private static final Set<String> CLASSES =
            Set.of(
                    "Plugin_ERP.Tests.LoginTest.BasicDataTest.TreasuryHandoverTest",
                    "FinancialMovementsTest.TreasuryLedgerCoverageTest",
                    "StoreTest.ShortageAdjustmentCoverageTest",
                    "StoreTest.OverflowAdjustmentCoverageTest");
    private static final Set<String> JOURNALS =
            Set.of(
                    "treasury-audit",
                    "treasury-audit-masters",
                    "treasury-audit-financial",
                    "inventory-audit-documents",
                    "inventory-audit-masters");

    private AuditBranchRetention() {}

    static boolean requiresRetention(String method) {
        return CLASSES.contains(method.substring(0, method.indexOf('#')));
    }

    static Path identityScope(Path project, String tenant, String username) throws Exception {
        String identity = Objects.requireNonNull(tenant) + "\n" + Objects.requireNonNull(username);
        String hash =
                HexFormat.of()
                        .formatHex(
                                MessageDigest.getInstance("SHA-256")
                                        .digest(identity.getBytes(StandardCharsets.UTF_8)));
        return project.resolve("config/audit-branch-scope").resolve(hash);
    }

    static Path identityScope(Path project) throws Exception {
        return identityScope(
                project, PropertyReader.getProperty("Tenant"), PropertyReader.getValidUsername());
    }

    static void complete(Path project, BranchProfile profile, Path output) throws Exception {
        if (!profile.name().matches("business-[a-f0-9]{16}"))
            throw new IllegalStateException("Only registered owned audit branches may be retained");
        Path registry =
                project.resolve("config/business-branch-state")
                        .resolve(profile.name().substring("business-".length()) + ".json");
        var state = new JSONObject(Files.readString(registry));
        if (!"AUDIT".equals(state.optString("purpose"))
                || !profile.name().equals(state.optString("profile"))
                || !profile.expected().branchId().equals(state.optString("branchId"))
                || !profile.expected().origin().equals(state.optString("origin"))
                || "DELETED".equals(state.optString("status")))
            throw new IllegalStateException("Audit branch ownership or purpose mismatch");
        var pending =
                BusinessBranchCleanup.pendingRecoveryFiles(project, profile.expected().branchId());
        var unexpected =
                pending.stream()
                        .filter(
                                path ->
                                        !JOURNALS.contains(
                                                Path.of(path).getParent().getFileName().toString()))
                        .toList();
        Files.createDirectories(output);
        Files.writeString(
                output.resolve("branch-cleanup.json"),
                new JSONObject()
                        .put(
                                "status",
                                unexpected.isEmpty() ? "RETAINED_AUDIT" : "RECOVERY_REQUIRED")
                        .put("branchId", profile.expected().branchId())
                        .put("journals", pending)
                        .put("unexpectedRecovery", unexpected)
                        .put("deleted", false)
                        .toString(2));
        if (!unexpected.isEmpty())
            throw new IllegalStateException(
                    "Unexpected recovery remains in audit branch: " + unexpected);
        state.put("status", "RETAINED_AUDIT").put("retained", true);
        Files.writeString(registry, state.toString(2));
        System.out.println(
                "فرع الجرد وتسليم الخزينة محفوظ عمدًا بسجلاته؛ لا يُحذف: " + profile.name());
    }
}
