/* شرح الملف: يسترجع قائمة الفاشل وإعدادات التشغيل من تقرير قديم محفوظ، مع استبعاد خطوات التجهيز والتنظيف وعدم الاحتياج للداتا القديمة. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import java.nio.file.*;
import java.util.*;
import org.json.*;

public final class FailedRunContextImport {
    private FailedRunContextImport() {}

    static Set<String> failures(Path results) throws Exception {
        var methods = new TreeSet<String>();
        try (var files = Files.list(results)) {
            for (Path file : files.filter(p -> p.toString().endsWith("-result.json")).toList()) {
                var result = new JSONObject(Files.readString(file));
                if (!Set.of("failed", "broken", "skipped").contains(result.optString("status")))
                    continue;
                String name = result.optString("fullName");
                int separator = name.lastIndexOf('.');
                if (separator < 1) continue;
                String type = name.substring(0, separator), method = name.substring(separator + 1);
                if (FailedRunStore.isCase(type, method)) methods.add(type + "#" + method);
            }
        }
        return Set.copyOf(methods);
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2)
            throw new IllegalArgumentException(
                    "Usage: original-business-output reviewed-allure-results");
        Path original = Path.of(args[0]), results = Path.of(args[1]);
        var settings = new JSONObject(Files.readString(original.resolve("run-settings.json")));
        var expected =
                new JSONObject(Files.readString(original.resolve("preparation/verified.json")))
                        .getJSONObject("expected");
        var profile = BranchSnapshot.from(expected.toMap());
        var fields = new JSONObject(Files.readString(original.resolve("preparation/request.json")));
        var target = settings.getJSONObject("target");
        var selected =
                new BusinessRunDialog.Selection(
                        new BusinessRunRequest(
                                profile.activityType(),
                                profile.discountLevel(),
                                profile.taxPolicy(),
                                profile.stocktakingMethod(),
                                fields.getBoolean("enableAdditionalTax")),
                        "Regression",
                        settings.getString("execution"),
                        new BusinessRunTarget(
                                target.getString("environment"),
                                target.getString("tenant"),
                                target.getString("url"),
                                "",
                                null),
                        settings.getInt("requestedBrowsers"),
                        settings.optBoolean("resourceProtection", true));
        var methods = failures(results);
        if (methods.isEmpty())
            throw new IllegalStateException(
                    "No actual failed test methods exist in the reviewed results");
        FailedRunStore.save(selected, "import-" + UUID.randomUUID());
        Path context = FailedRunStore.checked(Path.of(System.getProperty("erp.rerun.context")));
        var record =
                new JSONObject(Files.readString(context))
                        .put("failedMethods", methods)
                        .put("source", "IMPORTED_REVIEWED_RESULTS")
                        .put("originalEvidence", original.toAbsolutePath().toString());
        Files.writeString(context, record.toString(2));
        System.out.println("Imported actual failed methods: " + methods.size());
        System.out.println(
                "Execution: "
                        + selected.execution()
                        + "; browsers: "
                        + selected.workers()
                        + "; resource protection: "
                        + selected.resourceProtection());
        selected.target().clearSecrets();
    }
}
