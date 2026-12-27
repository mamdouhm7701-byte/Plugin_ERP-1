package SuiteSupport;

import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import org.json.*;

final class StudioFailedReplay {
    private StudioFailedReplay() {}

    static JSONObject sharingSettings(Path run) throws java.io.IOException {
        for (String name : List.of("effective-settings.json", "matrix-summary.json")) {
            Path file = run.resolve(name);
            if (Files.isRegularFile(file)) {
                var settings =
                        new JSONObject(Files.readString(file)).optJSONObject("sharingSettings");
                if (settings != null) return settings;
            }
        }
        return null;
    }

    static List<JSONObject> contexts(Path project, Path run) throws Exception {
        var request = new JSONObject(Files.readString(run.resolve("request.json")));
        var files = new ArrayList<Path>();
        Path store = run.resolve("rerun-context");
        if (Files.isRegularFile(store.resolve("latest.json"))) {
            String session =
                    new JSONObject(Files.readString(store.resolve("latest.json")))
                            .getString("session");
            if (!session.matches("session-[a-f0-9-]{36}"))
                throw new IllegalStateException("Invalid replay session");
            try (var entries = Files.list(store.resolve(session))) {
                files.addAll(entries.filter(p -> p.toString().endsWith(".json")).sorted().toList());
            }
        } else if (Files.isRegularFile(run.resolve("run.log"))) {
            // Older runs recorded exact native evidence identities in their own log.
            var names = new TreeSet<String>();
            var pattern = Pattern.compile("business-[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}");
            for (String line : Files.readAllLines(run.resolve("run.log"))) {
                if (!line.startsWith("Native TestNG run; evidence and coverage limits: ")) continue;
                var matcher = pattern.matcher(line);
                while (matcher.find()) names.add(matcher.group() + ".json");
            }
            Path legacy = project.resolve("target/rerun-context");
            if (!names.isEmpty() && Files.isDirectory(legacy))
                try (var sessions = Files.list(legacy)) {
                    for (Path session : sessions.filter(Files::isDirectory).toList())
                        for (String name : names)
                            if (Files.isRegularFile(session.resolve(name)))
                                files.add(session.resolve(name));
                }
        }
        var contexts = new ArrayList<JSONObject>();
        for (Path file : files) {
            if (!file.toRealPath().equals(file.toAbsolutePath().normalize())
                    || Files.size(file) > 2 * 1024 * 1024)
                throw new IllegalStateException("Invalid saved replay evidence");
            contexts.add(new JSONObject(Files.readString(file)));
        }
        if (files.isEmpty()
                && !Files.exists(store.resolve("latest.json"))
                && request.has("rerunContexts")
                && preparationFailedBeforeTests(run)) {
            for (Object item : request.getJSONArray("rerunContexts"))
                contexts.add((JSONObject) item);
        }
        var failures = new ArrayList<JSONObject>();
        for (var context : contexts) {
            var original = context.getJSONObject("selection");
            for (String key :
                    List.of(
                            "environment",
                            "tenant",
                            "url",
                            "execution",
                            "workers",
                            "resourceProtection"))
                if (!Objects.equals(original.opt(key), request.opt(key)))
                    throw new IllegalStateException(
                            "إعدادات المشاكل المحفوظة مش مطابقة للتشغيل المحدد");
            if (!context.getJSONArray("failedMethods").isEmpty()) failures.add(context);
        }
        return failures;
    }

    static boolean preparationFailedBeforeTests(Path run) throws java.io.IOException {
        Path file = run.resolve("matrix-summary.json");
        if (!Files.isRegularFile(file)) return false;
        var summary = new JSONObject(Files.readString(file));
        var finished = summary.optJSONArray("finishedRounds");
        if (!summary.optBoolean("blocked")
                || summary.optInt("plannedRounds") < 1
                || finished == null
                || finished.length() != summary.optInt("plannedRounds")) return false;
        for (Object item : finished) {
            var round = (JSONObject) item;
            if (round.optBoolean("prepared")
                    || !"NOT_STARTED".equals(round.optString("completion"))) return false;
        }
        return true;
    }

    static String preparationProblem(Path run) {
        try {
            Path completion = run.resolve("round-completion.json");
            if (Files.isRegularFile(completion)) {
                String problem = new JSONObject(Files.readString(completion)).optString("problem");
                if (!problem.isBlank()) return problem;
            }
            if (!preparationFailedBeforeTests(run)) return "";
            String reason =
                    new JSONObject(Files.readString(run.resolve("matrix-summary.json")))
                            .optString("blockReason")
                            .toLowerCase(Locale.ROOT);
            if (reason.contains("timed out receiving message from renderer"))
                return "المتصفح علّق أثناء تحميل صفحة الدخول. حالات الاختبار لم تبدأ. تقدر تعيد"
                        + " الفاشل من السجل بعد مراجعة اتصال الموقع.";
            return "تجهيز التشغيل توقف قبل بدء حالات الاختبار. راجع سجل التشغيل، وتقدر تعيد الفاشل"
                    + " من السجل.";
        } catch (java.io.IOException | JSONException unavailable) {
            return "";
        }
    }

    static int count(Path project, Path run) {
        try {
            return contexts(project, run).stream()
                    .mapToInt(c -> c.getJSONArray("failedMethods").length())
                    .sum();
        } catch (Exception unavailable) {
            return 0;
        }
    }

    static void validateSelection(JSONObject input, JSONObject saved) {
        var actual = saved.optJSONObject("sharingSettings");
        var proposed = new JSONObject(StudioRunOptions.from(input).sharingSettings());
        if (saved.optInt("sharingSettingsVersion", 1)
                        != Plugin_ERP.Util.FixtureSharingSettings.VERSION
                || actual == null
                || !actual.similar(proposed))
            throw new IllegalArgumentException(
                    "إعدادات المشاركة في التشغيل القديم مختلفة أو غير مكتملة. ابدأ تشغيلًا جديدًا"
                            + " بالإعدادات الحالية");
        if (!input.optString("loginUrl").strip().equals(saved.optString("loginUrl")))
            throw new IllegalArgumentException("إعادة المشاكل بتستخدم رابط التشغيل الأصلي");
        if (StudioRunOptions.from(input).shareSalesBrowseData()
                != StudioRunOptions.from(saved).shareSalesBrowseData())
            throw new IllegalArgumentException(
                    "إعادة المشاكل بتستخدم إعداد مشاركة بيانات المبيعات الأصلي");
        if (StudioRunOptions.from(input).cleanUpTestData()
                != StudioRunOptions.from(saved).cleanUpTestData())
            throw new IllegalArgumentException(
                    "إعادة المشاكل بتستخدم إعداد تنضيف بيانات التجربة الأصلي");
        if (!input.optString("paginationScope", "case")
                .equals(saved.optString("paginationScope", "case")))
            throw new IllegalArgumentException("إعادة المشاكل بتستخدم نطاق Pagination الأصلي");
        if (!input.optString("costPolicy", "PricesAverage")
                .equals(saved.optString("costPolicy", "PricesAverage")))
            throw new IllegalArgumentException("إعادة المشاكل تستخدم طريقة التكلفة الأصلية");
        for (String key : List.of("directSales", "directPurchases"))
            if (input.optBoolean(key, true) != saved.optBoolean(key, true))
                throw new IllegalArgumentException(
                        "إعادة المشاكل تستخدم اختيار المباشر وغير المباشر الأصلي");
        for (String key :
                List.of(
                        "suite",
                        "environment",
                        "tenant",
                        "activity",
                        "discount",
                        "tax",
                        "stocktaking",
                        "workers",
                        "headless",
                        "additionalTax",
                        "resourceProtection"))
            if (!Objects.equals(input.opt(key), saved.opt(key)))
                throw new IllegalArgumentException(
                        "إعادة المشاكل بتستخدم إعدادات التشغيل الأصلية؛ تقدر تغيّر البريد والفيديو"
                                + " فقط");
    }
}
