/* شرح الملف: يسجّل احتفاظ التشغيل المقصود بفرع التجربة وسجلاته دون اعتباره فشل تنضيف أو حجز تشغيل مستقل لاحق. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchProfile;
import java.nio.file.Files;
import java.nio.file.Path;
import org.json.JSONObject;

final class RunOwnedFixtureRetention {
    private RunOwnedFixtureRetention() {}

    static void complete(
            Path project,
            BranchProfile profile,
            Path output,
            long startedNanos,
            long journalStartMillis)
            throws Exception {
        if (!profile.name().matches("business-[a-f0-9]{16}"))
            throw new IllegalStateException("Only registered owned branches may be retained");
        Path registry =
                project.resolve("config/business-branch-state")
                        .resolve(profile.name().substring("business-".length()) + ".json");
        var state = new JSONObject(Files.readString(registry));
        if (!profile.name().equals(state.optString("profile"))
                || !profile.expected().branchId().equals(state.optString("branchId"))
                || !profile.expected().origin().equals(state.optString("origin"))
                || "DELETED".equals(state.optString("status")))
            throw new IllegalStateException("Retained branch ownership mismatch");
        var pending =
                BusinessBranchCleanup.journalFilesSince(
                        project, profile.expected().branchId(), journalStartMillis);
        Files.createDirectories(output);
        Files.writeString(
                output.resolve("branch-cleanup.json"),
                new JSONObject()
                        .put("status", "RETAINED_BY_USER")
                        .put("branchId", profile.expected().branchId())
                        .put("journals", pending)
                        .put("deleted", false)
                        .toString(2));
        Files.writeString(
                output.resolve("cleanup-policy.json"),
                new JSONObject()
                        .put("cleanupEnabled", false)
                        .put("status", "RETAINED_BY_USER")
                        .put("cleanupMillis", (System.nanoTime() - startedNanos) / 1_000_000)
                        .put("journals", pending)
                        .toString(2));
        state.put("status", "RETAINED_BY_USER").put("retained", true);
        Files.writeString(registry, state.toString(2));
        System.out.println(
                "تنظيف بيانات التجربة مقفول؛ الفرع والسجلات محفوظة عمدًا: " + profile.name());
    }
}
