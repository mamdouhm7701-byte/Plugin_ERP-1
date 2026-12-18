/* شرح الملف: يجمع مجموعات الفشل ومقارنة إعادة الاختبار وملف الحالات الفاشلة. */
package Plugin_ERP.Util.Allur;

import Plugin_ERP.Util.Allur.ReviewJson.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.*;

final class BugReportAssembly {
    private BugReportAssembly() {}

    static JSONArray groups(JSONArray failures) {
        var grouped = new LinkedHashMap<String, JSONArray>();
        for (int i = 0; i < failures.length(); i++) {
            JSONObject row = failures.getJSONObject(i);
            String key =
                    !row.optString("causeGroup").isBlank()
                            ? "cause:" + row.optString("causeGroup")
                            : row.optString("issueId").isBlank()
                                    ? row.optString("id")
                                    : "issue:" + row.optString("issueId");
            grouped.computeIfAbsent(key, ignored -> new JSONArray()).put(row);
        }
        JSONArray groups = new JSONArray();
        for (var item : grouped.entrySet()) {
            if (item.getValue().length() < 2
                    || (!item.getKey().startsWith("cause:") && !item.getKey().startsWith("issue:")))
                continue;
            JSONObject first = item.getValue().getJSONObject(0);
            JSONArray ids = new JSONArray();
            for (int i = 0; i < item.getValue().length(); i++)
                ids.put(item.getValue().getJSONObject(i).optString("id"));
            groups.put(
                    new JSONObject()
                            .put("id", item.getKey())
                            .put("title", first.optString("title"))
                            .put("rootCause", first.optString("rootCause"))
                            .put("classification", first.optString("classification"))
                            .put("verification", first.optString("verification"))
                            .put("module", first.optString("module"))
                            .put("screen", first.optString("screen"))
                            .put("count", item.getValue().length())
                            .put("ids", ids)
                            .put(
                                    "impact",
                                    "CONFIRMED_APPLICATION"
                                                    .equals(first.optString("classification"))
                                            ? "قد يؤثر على العملية المسجلة في القاعدة المرتبطة."
                                            : "الأثر غير مثبت قبل إكمال التحقيق.")
                            .put("evidence", first.optString("message")));
        }
        return groups;
    }

    static JSONObject comparison(Path run, JSONArray failures, Set<String> executed) {
        JSONObject request = BugReportEvidence.readObject(run.resolve("request.json"));
        String previousId = request.optString("rerunSource");
        JSONArray resolved = new JSONArray();
        JSONArray stillFailing = new JSONArray();
        JSONArray newFailures = new JSONArray();
        JSONArray notRetested = new JSONArray();
        JSONObject result =
                new JSONObject()
                        .put("previousRunId", previousId)
                        .put("resolved", resolved)
                        .put("stillFailing", stillFailing)
                        .put("newFailures", newFailures)
                        .put("notRetested", notRetested);
        if (previousId.isBlank()) return result;
        Path previous =
                run.getParent() == null
                        ? null
                        : run.getParent()
                                .resolve(previousId)
                                .resolve("qa-reports")
                                .resolve(previousId);
        if (previous == null || !Files.isRegularFile(previous.resolve("failure-details.json")))
            return result.put("note", "تقرير التشغيل السابق غير متاح للمقارنة.");
        JSONObject old = BugReportEvidence.readObject(previous.resolve("failure-details.json"));
        var before = names(old.optJSONArray("failures"));
        var previousExecuted = namesFrom(old.optJSONArray("executedIds"), before);
        var now = names(failures);
        for (String name : before) {
            if (now.contains(name)) stillFailing.put(name);
            else if (executed.contains(name)) resolved.put(name);
            else notRetested.put(name);
        }
        for (String name : now) if (!before.contains(name)) newFailures.put(name);
        for (String name : previousExecuted)
            if (!executed.contains(name) && !contains(notRetested, name)) notRetested.put(name);
        return result.put("resolved", resolved)
                .put("stillFailing", stillFailing)
                .put("newFailures", newFailures)
                .put("notRetested", notRetested)
                .put(
                        "note",
                        "نجاح إعادة الاختبار لا يغلق عيب التطبيق تلقائيًا ويحتاج تحققًا مستقلًا.");
    }

    static JSONArray executedIds(List<FailureReviewResults.Entry> entries) throws Exception {
        JSONArray ids = new JSONArray();
        for (var entry : entries) {
            if (entry.configuration()) continue;
            ids.put(identity(entry.test(), false));
        }
        return ids;
    }

    static String identity(JSONObject test, boolean configuration) throws Exception {
        return HexFormat.of()
                .formatHex(
                        MessageDigest.getInstance("SHA-256")
                                .digest(
                                        (test.optString("fullName", test.optString("name"))
                                                        + "|"
                                                        + BugReportEvidence.parameters(test)
                                                        + "|"
                                                        + configuration)
                                                .getBytes(StandardCharsets.UTF_8)));
    }

    static String failedXml(JSONArray failures) {
        var methods = new TreeMap<String, Set<String>>();
        for (int i = 0; i < failures.length(); i++) {
            JSONObject row = failures.getJSONObject(i);
            if (row.optBoolean("configuration")) continue;
            methods.computeIfAbsent(row.optString("className"), ignored -> new TreeSet<>())
                    .add(row.optString("method"));
        }
        var xml =
                new StringBuilder(
                        "<?xml version=\"1.0\" encoding=\"UTF-8\"?><suite name=\"failed-cases\" parallel=\"none\"><test name=\"failed\"><classes>");
        methods.forEach(
                (type, names) -> {
                    xml.append("<class name=\"")
                            .append(BugReportPaths.escape(type))
                            .append("\"><methods>");
                    names.forEach(
                            name ->
                                    xml.append("<include name=\"")
                                            .append(BugReportPaths.escape(name))
                                            .append("\"/>"));
                    xml.append("</methods></class>");
                });
        return xml.append("</classes></test></suite>").toString();
    }

    private static Set<String> names(JSONArray failures) {
        var names = new TreeSet<String>();
        if (failures == null) return names;
        for (int i = 0; i < failures.length(); i++)
            names.add(failures.getJSONObject(i).optString("id"));
        return names;
    }

    private static Set<String> namesFrom(JSONArray ids, Set<String> fallback) {
        if (ids == null || ids.length() == 0) return fallback;
        var names = new TreeSet<String>();
        for (int i = 0; i < ids.length(); i++) names.add(ids.getString(i));
        return names;
    }

    private static boolean contains(JSONArray array, String value) {
        for (int i = 0; i < array.length(); i++) if (value.equals(array.getString(i))) return true;
        return false;
    }
}
