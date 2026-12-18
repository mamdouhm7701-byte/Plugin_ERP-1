/* شرح الملف: يدير سجل تقارير الأعطال والحذف الآمن وإعادة التوليد وتحديث التصنيف. */
package Plugin_ERP.Util.Allur;

import Plugin_ERP.Util.Allur.ReviewJson.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

public final class BugReportStore {
    private BugReportStore() {}

    public static synchronized void refreshIndex() {
        try {
            JSONArray reports = list();
            Path central = BugReportPaths.centralRoot();
            Files.createDirectories(central);
            Files.writeString(central.resolve("index.json"), reports.toString());
            Files.writeString(central.resolve("index.html"), BugReportHtml.index(reports));
        } catch (Exception failure) {
            Plugin_ERP.Bots.LogUtils.warn(
                    "Bug report index unavailable ("
                            + failure.getClass().getSimpleName()
                            + "); generated reports retained.");
        }
    }

    public static JSONArray list() throws Exception {
        var reports = new ArrayList<JSONObject>();
        for (Path root : roots()) collect(root, reports);
        reports.sort(
                Comparator.comparing((JSONObject row) -> row.optString("generatedAt")).reversed());
        JSONArray array = new JSONArray();
        for (JSONObject row : reports) array.put(row);
        return array;
    }

    public static String listJson() throws Exception {
        return list().toString();
    }

    public static String detailsJson(Path run) {
        return details(run).toString();
    }

    public static String summaryJson(Path run) {
        return summary(run).toString();
    }

    public static Path html(Path run) {
        String id = run.getFileName().toString();
        Path file =
                run.resolve("qa-reports")
                        .resolve(BugReportPaths.safeRunId(id))
                        .resolve("bug-report.html");
        return Files.isRegularFile(file) ? file : null;
    }

    public static Path regenerate(Path results, String runId) throws Exception {
        if (!Files.isDirectory(results))
            throw new IllegalStateException("نتائج التشغيل الأصلية غير متاحة لإعادة توليد التقرير");
        return BugReportGenerator.generate(results, runId);
    }

    public static void deleteHtml(Path run) throws Exception {
        Path reports = run.resolve("qa-reports").toAbsolutePath().normalize();
        Path directory = reports.resolve(BugReportPaths.safeRunId(run.getFileName().toString()));
        BugReportPaths.checked(reports, directory);
        Files.deleteIfExists(directory.resolve("bug-report.html"));
        Files.deleteIfExists(directory.resolve("execution-summary.json"));
        Files.deleteIfExists(directory.resolve("failure-details.json"));
        Files.deleteIfExists(directory.resolve("failed-tests.xml"));
        refreshIndex();
    }

    public static JSONObject classify(
            Path run, String failureId, String classification, String note) throws Exception {
        Path directory =
                run.resolve("qa-reports")
                        .resolve(BugReportPaths.safeRunId(run.getFileName().toString()));
        Path historyFile = directory.resolve("classification-history.json");
        JSONObject history =
                Files.isRegularFile(historyFile)
                        ? new JSONObject(Files.readString(historyFile))
                        : new JSONObject();
        JSONObject previous = history.optJSONObject(failureId);
        var kind = BugClassification.parse(classification);
        JSONArray changes =
                previous == null || previous.optJSONArray("changes") == null
                        ? new JSONArray()
                        : previous.getJSONArray("changes");
        changes.put(
                new JSONObject()
                        .put("at", Instant.now().toString())
                        .put("from", previous == null ? "" : previous.optString("manual"))
                        .put("to", kind.name())
                        .put("note", BugReportPaths.redact(note)));
        history.put(
                failureId,
                new JSONObject()
                        .put("automated", previous == null ? "" : previous.optString("automated"))
                        .put("manual", kind.name())
                        .put("note", BugReportPaths.redact(note))
                        .put("changes", changes));
        Files.createDirectories(directory);
        Files.writeString(historyFile, history.toString());
        Path results = run.resolve("allure-results");
        regenerate(results, run.getFileName().toString());
        return history.getJSONObject(failureId);
    }

    public static JSONObject compare(Path current, Path previous) throws Exception {
        JSONObject now = details(current);
        JSONObject before = details(previous);
        JSONArray resolved = new JSONArray();
        JSONArray stillFailing = new JSONArray();
        JSONArray newFailures = new JSONArray();
        JSONArray notRetested = new JSONArray();
        var oldNames = names(before.optJSONArray("failures"));
        var newNames = names(now.optJSONArray("failures"));
        var executed = stringIds(now.optJSONArray("executedIds"));
        if (executed.isEmpty()) executed = newNames;
        for (String name : oldNames) {
            if (newNames.contains(name)) stillFailing.put(name);
            else if (executed.contains(name)) resolved.put(name);
            else notRetested.put(name);
        }
        for (String name : newNames) if (!oldNames.contains(name)) newFailures.put(name);
        return new JSONObject()
                .put("current", current.getFileName().toString())
                .put("previous", previous.getFileName().toString())
                .put("resolved", resolved)
                .put("stillFailing", stillFailing)
                .put("newFailures", newFailures)
                .put("notRetested", notRetested)
                .put("note", "نجاح إعادة الاختبار لا يغلق عيب التطبيق تلقائيًا.");
    }

    public static String compareJson(Path current, Path previous) throws Exception {
        return compare(current, previous).toString();
    }

    public static JSONObject details(Path run) {
        Path file =
                run.resolve("qa-reports")
                        .resolve(run.getFileName().toString())
                        .resolve("failure-details.json");
        return BugReportEvidence.readObject(file);
    }

    public static JSONObject summary(Path run) {
        Path file =
                run.resolve("qa-reports")
                        .resolve(run.getFileName().toString())
                        .resolve("execution-summary.json");
        return BugReportEvidence.readObject(file);
    }

    private static List<Path> roots() throws Exception {
        var roots = new ArrayList<Path>();
        Path target = AllureConstants.PROJECT_DIR.resolve("target");
        roots.add(target.resolve("qa-reports"));
        roots.add(target.resolve("ci").resolve("qa-reports"));
        addChildren(target.resolve("react-studio-runs"), roots);
        addChildren(target.resolve("github-run"), roots);
        addChildren(target.resolve("cost-v2-workspace").resolve("runs"), roots);
        return roots;
    }

    private static void addChildren(Path parent, List<Path> roots) throws Exception {
        if (!Files.isDirectory(parent)) return;
        try (var entries = Files.list(parent)) {
            for (Path child : entries.toList())
                if (Files.isDirectory(child.resolve("qa-reports")))
                    roots.add(child.resolve("qa-reports"));
        }
    }

    private static void collect(Path root, List<JSONObject> reports) throws Exception {
        if (!Files.isDirectory(root)) return;
        try (var entries = Files.list(root)) {
            for (Path directory : entries.toList()) {
                if (!Files.isDirectory(directory)) continue;
                Path summaryFile = directory.resolve("execution-summary.json");
                Path html = directory.resolve("bug-report.html");
                JSONObject summary = BugReportEvidence.readObject(summaryFile);
                Path results =
                        directory.getParent().getParent() == null
                                ? directory
                                : directory.getParent().getParent().resolve("allure-results");
                boolean evidence = Files.isDirectory(results);
                reports.add(
                        new JSONObject()
                                .put("runId", directory.getFileName().toString())
                                .put("generatedAt", summary.optString("generatedAt"))
                                .put("module", summary.optString("module", "غير مسجل"))
                                .put("activity", summary.optString("activity"))
                                .put("environment", summary.optString("environment"))
                                .put("durationMs", summary.optInt("durationMs"))
                                .put("passed", summary.optInt("passed"))
                                .put("failed", summary.optInt("failed"))
                                .put("skipped", summary.optInt("skipped"))
                                .put("confirmedBugs", summary.optInt("confirmedBugs"))
                                .put("suspectedBugs", summary.optInt("suspectedBugs"))
                                .put("automationIssues", summary.optInt("automationIssues"))
                                .put("available", Files.isRegularFile(html))
                                .put("evidenceAvailable", evidence)
                                .put(
                                        "status",
                                        Files.isRegularFile(html)
                                                ? "متاح"
                                                : evidence
                                                        ? "التقرير محذوف ويمكن إعادة توليده"
                                                        : "أدلة التشغيل الأصلية غير متاحة")
                                .put("href", html.toUri().toString())
                                .put("folder", directory.toAbsolutePath().toString()));
            }
        }
    }

    private static Set<String> names(JSONArray failures) {
        var names = new TreeSet<String>();
        if (failures == null) return names;
        for (int i = 0; i < failures.length(); i++)
            names.add(
                    failures.getJSONObject(i).optString("id").isBlank()
                            ? failures.getJSONObject(i).optString("fullName")
                            : failures.getJSONObject(i).optString("id"));
        return names;
    }

    private static Set<String> stringIds(JSONArray values) {
        var names = new TreeSet<String>();
        if (values == null) return names;
        for (int i = 0; i < values.length(); i++) names.add(values.getString(i));
        return names;
    }
}
