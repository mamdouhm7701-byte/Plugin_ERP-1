package SuiteSupport;

import Plugin_ERP.Util.Allur.BugReportPaths;
import Plugin_ERP.Util.Allur.BugReportStore;
import java.awt.Desktop;
import java.nio.file.Files;
import java.nio.file.Path;
import org.json.*;

final class StudioBugReport {
    private final Path project;
    private final Path runs;

    StudioBugReport(Path project, Path runs) {
        this.project = project;
        this.runs = runs;
    }

    JSONObject history() throws Exception {
        return new JSONObject().put("reports", new JSONArray(BugReportStore.listJson()));
    }

    JSONObject open(JSONObject input) throws Exception {
        Path html = ensure(input);
        Desktop.getDesktop().browse(html.toUri());
        return new JSONObject().put("path", html.toString());
    }

    JSONObject folder(JSONObject input) throws Exception {
        Path run = run(input);
        Path directory = run.resolve("qa-reports");
        if (!Files.isDirectory(directory))
            throw new IllegalStateException("مجلد تقرير الأعطال غير موجود");
        Desktop.getDesktop().open(directory.toFile());
        return new JSONObject();
    }

    JSONObject delete(JSONObject input) throws Exception {
        BugReportStore.deleteHtml(run(input));
        return history();
    }

    JSONObject regenerate(JSONObject input) throws Exception {
        Path run = run(input);
        BugReportStore.regenerate(run.resolve("allure-results"), run.getFileName().toString());
        return status(run);
    }

    JSONObject classify(JSONObject input) throws Exception {
        Path run = run(input);
        BugReportStore.classify(
                run,
                input.getString("failureId"),
                input.getString("classification"),
                input.optString("note"));
        return details(input);
    }

    JSONObject details(JSONObject input) throws Exception {
        Path run = run(input);
        return new JSONObject()
                .put("summary", new JSONObject(BugReportStore.summaryJson(run)))
                .put("details", new JSONObject(BugReportStore.detailsJson(run)))
                .put("status", status(run));
    }

    JSONObject compare(JSONObject input) throws Exception {
        Path current = run(input);
        Path previous = folder(input.getString("previousId"));
        return new JSONObject(BugReportStore.compareJson(current, previous));
    }

    JSONObject rerun(JSONObject input) throws Exception {
        Path run = run(input);
        var saved =
                new StudioRunHistory(project, new StudioAllureReport(runs))
                        .retry(run.getFileName().toString(), true);
        JSONArray methods = selectedMethods(run, input);
        if (methods.isEmpty()) throw new IllegalStateException("مفيش حالات فاشلة محددة للإعادة");
        return saved.put("rerunSource", run.getFileName().toString())
                .put("rerunMethods", methods)
                .put(
                        "limitation",
                        "إعادة التشغيل الحالية على مستوى الطريقة. صفوف DataProvider التابعة لنفس الطريقة قد تعمل كلها.");
    }

    void enrich(JSONObject entry) {
        if (!entry.has("localId")) return;
        try {
            Path run = folder(entry.getString("localId"));
            var status = status(run);
            for (String key : status.keySet()) entry.put(key, status.get(key));
        } catch (Exception unavailable) {
            entry.put("bugReportAvailable", false);
        }
    }

    private JSONObject status(Path run) {
        var summary = new JSONObject(BugReportStore.summaryJson(run));
        Path html = BugReportStore.html(run);
        boolean evidence = Files.isDirectory(run.resolve("allure-results"));
        return new JSONObject()
                .put("bugReportAvailable", html != null)
                .put("bugReportGeneratedAt", summary.optString("generatedAt"))
                .put("bugReportEvidence", evidence)
                .put("confirmedBugs", summary.optInt("confirmedBugs"))
                .put("suspectedBugs", summary.optInt("suspectedBugs"))
                .put("automationIssues", summary.optInt("automationIssues"))
                .put(
                        "bugReportStatus",
                        html != null
                                ? "متاح"
                                : evidence ? "يمكن إعادة التوليد" : "الأدلة الأصلية غير متاحة");
    }

    private Path ensure(JSONObject input) throws Exception {
        Path run = run(input);
        Path html = BugReportStore.html(run);
        if (html != null) return html;
        return BugReportStore.regenerate(
                run.resolve("allure-results"), run.getFileName().toString());
    }

    private JSONArray selectedMethods(Path run, JSONObject input) throws Exception {
        var details = new JSONObject(BugReportStore.detailsJson(run));
        var failures = details.optJSONArray("failures");
        var selected = input.optJSONArray("methods");
        String classification = input.optString("classification");
        String groupId = input.optString("groupId");
        var groupIds = new java.util.HashSet<String>();
        if (!groupId.isBlank()) {
            var groups = details.optJSONArray("groups");
            if (groups != null)
                for (int i = 0; i < groups.length(); i++) {
                    var group = groups.getJSONObject(i);
                    if (!groupId.equals(group.optString("id"))) continue;
                    var ids = group.optJSONArray("ids");
                    if (ids != null)
                        for (int j = 0; j < ids.length(); j++) groupIds.add(ids.getString(j));
                }
        }
        var unique = new java.util.TreeSet<String>();
        if (failures != null)
            for (int i = 0; i < failures.length(); i++) {
                var row = failures.getJSONObject(i);
                if (row.optBoolean("configuration")) continue;
                String method = row.getString("className") + "#" + row.getString("method");
                if (selected != null
                        && selected.length() > 0
                        && !contains(selected, method)
                        && !contains(selected, row.optString("id"))) continue;
                if (!classification.isBlank()
                        && !classification.equals(row.optString("classification"))) continue;
                if (!groupId.isBlank() && !groupIds.contains(row.optString("id"))) continue;
                unique.add(method);
            }
        var methods = new JSONArray();
        unique.forEach(methods::put);
        return methods;
    }

    private static boolean contains(JSONArray values, String expected) {
        for (int i = 0; i < values.length(); i++)
            if (expected.equals(values.getString(i))) return true;
        return false;
    }

    private Path run(JSONObject input) throws Exception {
        return folder(input.getString("localId"));
    }

    private Path folder(String id) throws Exception {
        Path run = runs.resolve(BugReportPaths.safeRunId(id)).normalize();
        if (!id.matches("[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}")
                || !Files.isDirectory(run)
                || !run.toRealPath().equals(run.toAbsolutePath().normalize()))
            throw new IllegalArgumentException("تشغيل الاستوديو المحدد غير موجود");
        return run;
    }
}
