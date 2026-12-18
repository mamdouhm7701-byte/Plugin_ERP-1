/* شرح الملف: يقرأ نتائج Allure ويحسب العدادات من الملفات الفعلية دون اختراع أرقام ناقصة. */
package Plugin_ERP.Util.Allur;

import Plugin_ERP.Util.Allur.ReviewJson.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class BugReportEvidence {
    private static final Pattern VALUES =
            Pattern.compile("expected \\[(.*?)\\] but found \\[(.*)\\]", Pattern.CASE_INSENSITIVE);

    record Counts(
            int invocations,
            int uniqueCases,
            int passed,
            int failed,
            int skipped,
            int unknownStatus,
            int setupFailures,
            int cleanupFailures,
            Integer planned,
            Integer remaining,
            boolean remainingKnown) {}

    private BugReportEvidence() {}

    static List<FailureReviewResults.Entry> read(Path results) throws Exception {
        if (!Files.isDirectory(results)) return List.of();
        return FailureReviewResults.read(results);
    }

    static Counts counts(List<FailureReviewResults.Entry> entries, Path run) throws Exception {
        int passed = 0, failed = 0, skipped = 0, unknown = 0, setup = 0, cleanup = 0;
        var unique = new HashSet<String>();
        int invocations = 0;
        for (var entry : entries) {
            if (entry.configuration()) {
                if (cleanup(entry.test())) cleanup++;
                else setup++;
                continue;
            }
            invocations++;
            unique.add(entry.test().optString("fullName", entry.test().optString("name")));
            String status = entry.test().optString("status");
            if ("passed".equals(status)) passed++;
            else if ("skipped".equals(status)) skipped++;
            else if (Set.of("failed", "broken").contains(status)) failed++;
            else unknown++;
        }
        Integer planned = planned(run);
        Integer remaining = remaining(run, planned);
        return new Counts(
                invocations,
                unique.size(),
                passed,
                failed,
                skipped,
                unknown,
                setup,
                cleanup,
                planned,
                remaining,
                remaining != null);
    }

    static boolean cleanup(JSONObject test) {
        String name = test.optString("name") + " " + test.optString("fullName");
        return name.contains("تنظيف") || name.toLowerCase(Locale.ROOT).contains("after");
    }

    static String lastFailedStep(JSONArray steps) {
        String last = "";
        if (steps == null) return last;
        for (int i = 0; i < steps.length(); i++) {
            JSONObject step = steps.getJSONObject(i);
            if (Set.of("failed", "broken").contains(step.optString("status")))
                last = step.optString("name");
            String child = lastFailedStep(step.optJSONArray("steps"));
            if (!child.isBlank()) last = child;
        }
        return last;
    }

    static String[] expectedActual(String message) {
        Matcher matcher = VALUES.matcher(message == null ? "" : message);
        return matcher.find()
                ? new String[] {matcher.group(1), matcher.group(2)}
                : new String[] {"", ""};
    }

    static String parameters(JSONObject test) {
        JSONArray values = test.optJSONArray("parameters");
        if (values == null) return "";
        var parts = new ArrayList<String>();
        for (int i = 0; i < values.length(); i++) {
            JSONObject parameter = values.getJSONObject(i);
            String name = parameter.optString("name");
            if (parameter.optBoolean("excluded")
                    || name.toLowerCase(Locale.ROOT)
                            .matches(".*(password|secret|token|كلمة المرور).*")) continue;
            parts.add(name + "=" + BugReportPaths.redact(parameter.optString("value")));
        }
        return String.join("، ", parts);
    }

    static String className(JSONObject test) {
        JSONArray labels = test.optJSONArray("labels");
        if (labels != null)
            for (int i = 0; i < labels.length(); i++)
                if ("testClass".equals(labels.getJSONObject(i).optString("name")))
                    return labels.getJSONObject(i).optString("value");
        String full = test.optString("fullName");
        int split = full.lastIndexOf('.');
        return split < 1 ? full : full.substring(0, split);
    }

    static String methodName(JSONObject test) {
        String full = test.optString("fullName", test.optString("name"));
        int split = full.lastIndexOf('.');
        return split < 0 ? full : full.substring(split + 1);
    }

    static JSONObject readObject(Path file) {
        try {
            if (!Files.isRegularFile(file) || Files.size(file) > 8 * 1024 * 1024)
                return new JSONObject();
            return new JSONObject(Files.readString(file));
        } catch (Exception unavailable) {
            Plugin_ERP.Bots.LogUtils.debug(
                    "Bug report metadata unavailable: " + unavailable.getClass().getSimpleName());
            return new JSONObject();
        }
    }

    private static Integer planned(Path run) {
        JSONObject preview = readObject(run.resolve("live-preview/state.json"));
        if (preview.has("totalCases")) return preview.optInt("totalCases");
        JSONObject matrix = readObject(run.resolve("matrix-summary.json"));
        if (matrix.has("plannedCases")) return matrix.optInt("plannedCases");
        return null;
    }

    private static Integer remaining(Path run, Integer planned) {
        if (planned == null) return null;
        JSONObject preview = readObject(run.resolve("live-preview/state.json"));
        if (!preview.has("remainingCases")) return null;
        int remaining = preview.optInt("remainingCases");
        int previewDone =
                preview.optInt("passed") + preview.optInt("failed") + preview.optInt("skipped");
        if (remaining < 0 || previewDone + remaining != planned) return null;
        return remaining;
    }
}
