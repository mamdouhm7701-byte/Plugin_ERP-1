/* شرح الملف: يولّد تقرير أعطال HTML من نتائج التشغيل المحفوظة دون تغيير رمز الخروج أو الأدلة الأصلية. */
package Plugin_ERP.Util.Allur;

import Plugin_ERP.Util.Allur.ReviewJson.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

public final class BugReportGenerator {
    private BugReportGenerator() {}

    public static void generateSafely() {
        try {
            generate(
                    AllureConstants.ALLURE_RESULTS_DIR,
                    System.getProperty("allure.run.id", "unidentified-run"));
        } catch (Exception failure) {
            Plugin_ERP.Bots.LogUtils.warn(
                    "Bug report unavailable ("
                            + failure.getClass().getSimpleName()
                            + "); original results retained.");
        }
    }

    public static synchronized Path generate(Path results, String runId) throws Exception {
        Path run = results.toAbsolutePath().normalize().getParent();
        Path output = BugReportPaths.runDirectory(results, runId);
        Files.createDirectories(output);
        var entries = BugReportEvidence.read(results);
        var counts = BugReportEvidence.counts(entries, run);
        JSONObject history = history(output);
        JSONArray failures = new JSONArray();
        JSONArray modules = new JSONArray();
        var moduleStats = new LinkedHashMap<String, int[]>();
        var executed = new LinkedHashSet<String>();
        long start = Long.MAX_VALUE, stop = 0;
        for (var entry : entries) {
            if (!entry.configuration())
                executed.add(BugReportAssembly.identity(entry.test(), false));
            JSONObject test = entry.test();
            start = Math.min(start, number(test, "start", start));
            stop = Math.max(stop, number(test, "stop", stop));
            String module = module(test);
            int[] stats = moduleStats.computeIfAbsent(module, ignored -> new int[4]);
            String status = test.optString("status");
            if (entry.configuration() || Set.of("failed", "broken").contains(status)) stats[1]++;
            else if ("passed".equals(status)) stats[0]++;
            else if ("skipped".equals(status)) stats[2]++;
            stats[3]++;
            if (!(entry.configuration() || Set.of("failed", "broken").contains(status))) continue;
            failures.put(failure(entry, history, runId));
        }
        for (var item : moduleStats.entrySet())
            modules.put(
                    new JSONObject()
                            .put("module", item.getKey())
                            .put("passed", item.getValue()[0])
                            .put("failed", item.getValue()[1])
                            .put("skipped", item.getValue()[2])
                            .put("total", item.getValue()[3]));
        JSONObject summary = summary(run, runId, counts, start, stop, failures);
        JSONObject details =
                new JSONObject()
                        .put("runId", runId)
                        .put("failures", failures)
                        .put("groups", BugReportAssembly.groups(failures))
                        .put("modules", modules)
                        .put("executedIds", BugReportAssembly.executedIds(entries))
                        .put("comparison", BugReportAssembly.comparison(run, failures, executed));
        Files.writeString(output.resolve("execution-summary.json"), summary.toString());
        Files.writeString(output.resolve("failure-details.json"), details.toString());
        Files.writeString(
                output.resolve("failed-tests.xml"), BugReportAssembly.failedXml(failures));
        for (int i = 0; i < failures.length(); i++) {
            JSONObject row = failures.getJSONObject(i);
            if (history.optJSONObject(row.optString("id")) == null)
                history.put(
                        row.optString("id"),
                        new JSONObject()
                                .put("automated", row.optString("automatedClassification"))
                                .put("manual", "")
                                .put("changes", new JSONArray()));
        }
        Files.writeString(output.resolve("classification-history.json"), history.toString());
        Files.writeString(
                output.resolve("bug-report.html"), BugReportHtml.render(summary, details));
        BugReportStore.refreshIndex();
        System.out.println("تقرير الأعطال: " + output.resolve("bug-report.html"));
        return output.resolve("bug-report.html");
    }

    static JSONObject failure(FailureReviewResults.Entry entry, JSONObject history, String runId)
            throws Exception {
        JSONObject test = entry.test();
        String message =
                BugReportPaths.redact(
                        test.optJSONObject("statusDetails") == null
                                ? ""
                                : test.getJSONObject("statusDetails").optString("message"));
        String trace =
                BugReportPaths.redact(
                        test.optJSONObject("statusDetails") == null
                                ? ""
                                : test.getJSONObject("statusDetails").optString("trace"));
        String className = BugReportEvidence.className(test);
        String method = BugReportEvidence.methodName(test);
        String fullName = test.optString("fullName", className + "." + method);
        var issue = ReportResultMetadata.knownIssue(fullName, message);
        if (issue == null)
            issue = ReportResultMetadata.knownIssue(className + "." + method, message);
        String confirmed =
                issue != null && issue.optBoolean("confirmed") ? issue.optString("kind") : "";
        var decision =
                BugClassification.classify(
                        entry.configuration() ? "failed" : test.optString("status"),
                        message,
                        trace,
                        confirmed,
                        entry.configuration(),
                        BugReportEvidence.cleanup(test));
        String id = BugReportAssembly.identity(test, entry.configuration());
        JSONObject previous = history.optJSONObject(id);
        String automated = decision.kind().name();
        String current =
                previous == null || previous.optString("manual").isBlank()
                        ? automated
                        : previous.optString("manual");
        var screen = ScenarioReportCatalog.screenFor(className);
        var explanation = ScenarioCaseDescriptions.explanation(className, method);
        String[] values = BugReportEvidence.expectedActual(message);
        String step = BugReportEvidence.lastFailedStep(test.optJSONArray("steps"));
        var requests = RequestFailureExplanation.fromRecordedText(message + "\n" + trace);
        JSONObject row =
                new JSONObject()
                        .put("id", id)
                        .put("runId", runId)
                        .put("module", screen == null ? module(test) : screen.module())
                        .put("screen", screen == null ? "غير مسجل" : screen.screen())
                        .put(
                                "title",
                                explanation == null
                                        ? test.optString("name", method)
                                        : explanation.title())
                        .put("scenario", explanation == null ? "" : explanation.objective())
                        .put("className", className)
                        .put("method", method)
                        .put("fullName", fullName)
                        .put("parameters", BugReportEvidence.parameters(test))
                        .put(
                                "preconditions",
                                explanation == null ? "غير مسجلة" : explanation.preconditions())
                        .put(
                                "testData",
                                explanation == null
                                        ? BugReportEvidence.parameters(test)
                                        : explanation.data())
                        .put("steps", steps(explanation))
                        .put(
                                "expected",
                                explanation == null
                                        ? (values[0].isBlank() ? "غير مسجل" : values[0])
                                        : explanation.expected())
                        .put(
                                "actual",
                                values[1].isBlank()
                                        ? ReadableFailure.describe(message, step)
                                        : values[1])
                        .put("failurePoint", step.isBlank() ? "غير مسجل" : step)
                        .put("expectedValue", values[0])
                        .put("actualValue", values[1])
                        .put("message", message)
                        .put("apiEvidence", api(requests))
                        .put("applicationError", applicationError(message))
                        .put(
                                "automationError",
                                decision.kind() == BugClassification.Kind.AUTOMATION ? message : "")
                        .put("durationMs", duration(test))
                        .put("rootCause", issue == null ? "غير مثبت" : issue.optString("rule"))
                        .put(
                                "recommendation",
                                OutcomeClassification.source(message, trace, confirmed).review())
                        .put("automatedClassification", automated)
                        .put("classification", current)
                        .put("classificationLabel", BugClassification.parse(current).label())
                        .put("classificationReason", decision.reason())
                        .put(
                                "verification",
                                previous != null && !previous.optString("manual").isBlank()
                                        ? "مراجعة يدوية"
                                        : decision.verification())
                        .put("issueId", issue == null ? "" : issue.optString("id"))
                        .put("causeGroup", issue == null ? "" : issue.optString("causeGroup"))
                        .put("configuration", entry.configuration())
                        .put("status", test.optString("status"))
                        .put("trace", technical(trace));
        if (previous != null) row.put("manualNote", previous.optString("note"));
        return row;
    }

    private static JSONObject summary(
            Path run,
            String runId,
            BugReportEvidence.Counts counts,
            long start,
            long stop,
            JSONArray failures)
            throws Exception {
        JSONObject request = BugReportEvidence.readObject(run.resolve("request.json"));
        JSONObject completion = BugReportEvidence.readObject(run.resolve("round-completion.json"));
        if (!completion.has("exitCode"))
            completion = BugReportEvidence.readObject(run.resolve("completion.json"));
        int executed =
                counts.passed() + counts.failed() + counts.skipped() + counts.unknownStatus();
        String interruption = interruption(run, completion, executed);
        JSONObject outcomes = new JSONObject();
        for (var kind : BugClassification.Kind.values()) outcomes.put(kind.name(), 0);
        int confirmed = 0, suspected = 0, automation = 0;
        for (int i = 0; i < failures.length(); i++) {
            String kind = failures.getJSONObject(i).optString("classification");
            outcomes.put(kind, outcomes.optInt(kind) + 1);
            if ("CONFIRMED_APPLICATION".equals(kind)) confirmed++;
            if ("SUSPECTED_APPLICATION".equals(kind)) suspected++;
            if ("AUTOMATION".equals(kind)) automation++;
        }
        return new JSONObject()
                .put("runId", runId)
                .put(
                        "module",
                        request.optString("level", System.getProperty("suiteXmlFile", "غير مسجل")))
                .put("suite", request.optString("level", "غير مسجل"))
                .put(
                        "environment",
                        request.optString(
                                "environment", System.getProperty("Environment", "غير مسجل")))
                .put(
                        "activity",
                        request.optString(
                                "activity", System.getProperty("business.activity", "غير مسجل")))
                .put("generatedAt", Instant.now().toString())
                .put(
                        "startedAt",
                        start == Long.MAX_VALUE ? "" : Instant.ofEpochMilli(start).toString())
                .put("endedAt", stop == 0 ? "" : Instant.ofEpochMilli(stop).toString())
                .put("durationMs", start == Long.MAX_VALUE || stop < start ? 0 : stop - start)
                .put("plannedKnown", counts.planned() != null)
                .put("planned", counts.planned() == null ? 0 : counts.planned())
                .put("executed", executed)
                .put("invocations", counts.invocations())
                .put("uniqueCases", counts.uniqueCases())
                .put("passed", counts.passed())
                .put("failed", counts.failed())
                .put("skipped", counts.skipped())
                .put("unknownStatus", counts.unknownStatus())
                .put("notExecutedKnown", counts.remainingKnown())
                .put("notExecuted", counts.remaining() == null ? 0 : counts.remaining())
                .put("remainingKnown", counts.remainingKnown())
                .put("remaining", counts.remaining() == null ? 0 : counts.remaining())
                .put("passRateKnown", executed > 0)
                .put("passRate", executed == 0 ? 0 : (counts.passed() * 100.0 / executed))
                .put(
                        "completionKnown",
                        counts.remainingKnown() && counts.planned() != null && counts.planned() > 0)
                .put(
                        "completion",
                        !counts.remainingKnown()
                                        || counts.planned() == null
                                        || counts.planned() == 0
                                ? 0
                                : ((counts.planned() - counts.remaining())
                                        * 100.0
                                        / counts.planned()))
                .put("configurationFailures", counts.setupFailures() + counts.cleanupFailures())
                .put("setupFailures", counts.setupFailures())
                .put("cleanupFailures", counts.cleanupFailures())
                .put("interruption", interruption)
                .put("confirmedBugs", confirmed)
                .put("suspectedBugs", suspected)
                .put("automationIssues", automation)
                .put("classifications", outcomes)
                .put("evidenceAvailable", true);
    }

    static JSONObject history(Path output) {
        return BugReportEvidence.readObject(output.resolve("classification-history.json"));
    }

    private static String interruption(Path run, JSONObject completion, int executed) {
        if (completion.has("stopped") && completion.optBoolean("stopped"))
            return "توقف التشغيل بطلب المستخدم أو بإشارة إيقاف.";
        if (!Files.isRegularFile(run.resolve("round-completion.json"))
                && !Files.isRegularFile(run.resolve("completion.json"))
                && executed > 0)
            return "التشغيل لم يسجل اكتمالًا نهائيًا؛ التقرير مبني على النتائج المتاحة.";
        if (completion.has("cleaned") && !completion.optBoolean("cleaned"))
            return "التنظيف غير مؤكد؛ النتائج محفوظة كما سُجلت.";
        return "";
    }

    private static String module(JSONObject test) {
        var screen = ScenarioReportCatalog.screenFor(BugReportEvidence.className(test));
        return screen == null ? "غير محدد" : screen.module();
    }

    private static String steps(ScenarioCaseDescriptions.Explanation explanation) {
        if (explanation == null)
            return "خطوات الإعادة غير مسجلة في وصف الحالة؛ راجع الدليل دون افتراض خطوات.";
        var lines = new ArrayList<String>();
        for (String step : explanation.steps()) lines.add(step.replace(" || ", " — "));
        return String.join("\n", lines);
    }

    private static String api(List<Map<String, Object>> requests) {
        if (requests.isEmpty()) return "لم يُسجل طلب API فاشل لهذه الحالة.";
        var lines = new ArrayList<String>();
        for (var row : requests)
            lines.add(row.get("method") + " " + row.get("path") + " → " + row.get("status"));
        return String.join("\n", lines);
    }

    private static String applicationError(String message) {
        String text = message.toLowerCase(Locale.ROOT);
        return text.contains("status") || text.contains("رفض") || text.contains("خطأ")
                ? message
                : "";
    }

    private static String technical(String trace) {
        String value = BugReportPaths.redact(trace);
        return value.length() > 4000 ? value.substring(0, 4000) + "…" : value;
    }

    private static long duration(JSONObject test) {
        long start = number(test, "start", 0), stop = number(test, "stop", 0);
        return stop >= start ? stop - start : 0;
    }

    private static long number(JSONObject test, String name, long fallback) {
        try {
            return Long.parseLong(test.optString(name, Long.toString(fallback)));
        } catch (NumberFormatException invalid) {
            Plugin_ERP.Bots.LogUtils.debug("Bug report timestamp unavailable");
            return fallback;
        }
    }
}
