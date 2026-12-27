/* شرح الملف: يعرض حالة الفرع من ملفات التجهيز والتنظيف الحالية، ويمنع بدء عمل جديد على فرع انتهى تشغيله ببيانات معلقة. */
package SuiteSupport;

import java.nio.file.*;
import java.util.*;
import org.json.*;

public final class BranchLifecycleView {
    private BranchLifecycleView() {}

    static void sources(Path project, Path run, Path cleanup, String profile) throws Exception {
        if (!profile.matches("business-[a-f0-9]{16}")) return;
        Files.writeString(
                run.resolve("branch-lifecycle-source.json"),
                new JSONObject()
                        .put("profile", profile)
                        .put(
                                "cleanupFolder",
                                project.relativize(cleanup.toAbsolutePath()).toString())
                        .toString(2));
    }

    static JSONObject read(Path project, Path run) {
        try {
            var source = json(run.resolve("branch-lifecycle-source.json"));
            if (source.isEmpty()) return new JSONObject();
            String profile = source.getString("profile");
            if (!profile.matches("business-[a-f0-9]{16}")) return new JSONObject();
            Path cleanupFolder = project.resolve(source.getString("cleanupFolder")).normalize();
            if (!cleanupFolder.startsWith(project.resolve("target"))) return new JSONObject();
            var registry =
                    json(
                            project.resolve(
                                    "config/business-branch-state/"
                                            + profile.substring(9)
                                            + ".json"));
            var cleanup = json(cleanupFolder.resolve("branch-cleanup.json"));
            Path erpCompletion = run.resolve("erp-completion.json");
            var completion =
                    json(
                            Files.isRegularFile(erpCompletion)
                                    ? erpCompletion
                                    : run.resolve("round-completion.json"));
            String branch = registry.optString("branchId");
            boolean pending = false;
            for (Object item :
                    cleanup.optJSONArray("journals") == null
                            ? new JSONArray()
                            : cleanup.getJSONArray("journals")) {
                Path journal = project.resolve(String.valueOf(item)).normalize();
                if (!journal.startsWith(project.resolve("target")))
                    throw new IllegalArgumentException("Cleanup journal is outside target");
                if (Files.isRegularFile(journal)
                        && !new JSONArray(Files.readString(journal)).isEmpty()) pending = true;
            }
            return calculate(registry, cleanup, completion, pending);
        } catch (Exception failure) {
            return new JSONObject()
                    .put("status", "VERIFIED_CLEANUP_PENDING")
                    .put("hold", true)
                    .put("label", "تعذر تأكيد حالة تنظيف الفرع؛ يحتاج مراجعة");
        }
    }

    static JSONObject calculate(
            JSONObject registry, JSONObject cleanup, JSONObject completion, boolean pending) {
        boolean recovery = cleanup.optString("status").equals("RECOVERY_REQUIRED");
        boolean retained = cleanup.optString("status").equals("RETAINED_BY_USER");
        boolean confirmedClean =
                !pending
                        && (registry.optString("status").equals("DELETED")
                                || completion.optBoolean("cleaned"));
        boolean hold =
                !retained
                        && (pending
                                || recovery
                                || (completion.has("cleaned")
                                        && !completion.optBoolean("cleaned")));
        String status =
                recovery
                        ? "RECOVERY_REQUIRED"
                        : retained
                                ? "RETAINED_BY_USER"
                                : confirmedClean ? "READY_CLEANED" : "VERIFIED_CLEANUP_PENDING";
        String label =
                recovery
                        ? "الفرع محتفظ ببيانات تحتاج استرجاعًا"
                        : retained
                                ? "بيانات التجربة محفوظة عمدًا حسب اختيار التشغيل"
                                : confirmedClean
                                        ? "اكتمل تنظيف بيانات الفرع"
                                        : "الفرع مجهّز والتنظيف لم يتأكد";
        return new JSONObject()
                .put("status", status)
                .put("hold", hold)
                .put("label", label)
                .put("preparationStatus", registry.optString("status"))
                .put("cleanupStatus", cleanup.optString("status"))
                .put("pendingJournal", pending);
    }

    public static void requireUsable(Path project, String branchId) throws Exception {
        if (branchId == null || branchId.isBlank()) return;
        if (branchId.equals(System.getProperty("erp.active.owned.branch"))) return;
        if (!BusinessBranchCleanup.pendingRecovery(project, branchId)) return;
        throw new IllegalStateException(
                "BRANCH_HOLD: توجد بيانات معلقة تمنع إعادة استخدام الفرع حتى اكتمال الاسترجاع");
    }

    static void report(Path project, Path run) throws Exception {
        var state = read(project, run);
        if (state.isEmpty()) return;
        String fragment =
                "<section id='branch-lifecycle'><h2>حالة الفرع عند انتهاء التشغيل</h2><p>"
                        + state.optString("label")
                        + "</p><p>"
                        + state.optString("status")
                        + "</p><p>"
                        + (state.optBoolean("hold")
                                ? "الفرع محجوز حتى حل البيانات المعلقة"
                                : state.optString("status").equals("RETAINED_BY_USER")
                                        ? "البيانات محفوظة عمدًا وليست فشل تنضيف"
                                        : "اكتمل التحقق من التنظيف")
                        + "</p></section>";
        Files.writeString(
                run.resolve("branch-lifecycle.html"),
                "<!doctype html><html lang='ar' dir='rtl'><meta charset='utf-8'><title>حالة"
                        + " الفرع</title>"
                        + fragment
                        + "</html>");
        Path summaryFile = run.resolve("failure-review/summary.json");
        if (Files.isRegularFile(summaryFile)) {
            var summary = json(summaryFile);
            summary.put("branchLifecycle", state);
            Files.writeString(summaryFile, summary.toString(2));
        }
        Path reportFile = run.resolve("failure-review/summary.html");
        if (Files.isRegularFile(reportFile)) {
            String html = Files.readString(reportFile);
            if (!html.contains("id='branch-lifecycle'") && html.contains("</body>"))
                Files.writeString(reportFile, html.replace("</body>", fragment + "</body>"));
        }
    }

    private static JSONObject json(Path file) throws Exception {
        return Files.isRegularFile(file)
                ? new JSONObject(Files.readString(file))
                : new JSONObject();
    }
}
