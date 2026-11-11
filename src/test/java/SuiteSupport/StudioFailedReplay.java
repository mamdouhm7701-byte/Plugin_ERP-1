package SuiteSupport;

import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import org.json.*;

final class StudioFailedReplay {
    private StudioFailedReplay() {}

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
            var context = new JSONObject(Files.readString(file));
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
            var failures = context.getJSONArray("failedMethods");
            if (!failures.isEmpty()) contexts.add(context);
        }
        return contexts;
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
        if (input.optBoolean("shareSalesBrowseData") != saved.optBoolean("shareSalesBrowseData"))
            throw new IllegalArgumentException(
                    "إعادة المشاكل بتستخدم إعداد مشاركة بيانات المبيعات الأصلي");
        if (!input.optString("paginationScope", "case")
                .equals(saved.optString("paginationScope", "case")))
            throw new IllegalArgumentException("إعادة المشاكل بتستخدم نطاق Pagination الأصلي");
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
