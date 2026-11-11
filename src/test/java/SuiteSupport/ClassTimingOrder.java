/* شرح الملف: يبدأ بالكلاسات المستقلة الأطول حسب قياسات ناجحة سابقة، دون حذف حالة أو تغيير ترتيب خطواتها. */
package SuiteSupport;

import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;
import org.testng.xml.XmlClass;

final class ClassTimingOrder {
    private static final int HISTORY_LIMIT = 32;

    private ClassTimingOrder() {}

    static void sort(List<XmlClass> classes) {
        if ("false"
                .equalsIgnoreCase(Plugin_ERP.Util.PropertyReader.getProperty("suite.longestFirst")))
            return;
        String explicit = System.getProperty("suite.timings.file", "");
        try {
            var times =
                    explicit.isBlank()
                            ? recentTimings(Path.of("target", "validation"), classes)
                            : read(Path.of(explicit));
            if (!times.isEmpty()) sort(classes, times);
        } catch (Exception failure) {
            System.err.println(
                    "Class timing history unavailable; preserving XML order ("
                            + failure.getClass().getSimpleName()
                            + ")");
        }
    }

    static Map<String, Double> recentTimings(Path root, List<XmlClass> classes)
            throws java.io.IOException {
        if (classes.size() < 2 || !Files.isDirectory(root)) return Map.of();
        var remaining = new HashMap<String, Set<String>>();
        for (var type : classes) {
            var methods = BusinessLevelContracts.methods(type);
            if (!methods.isEmpty()) remaining.put(type.getName(), methods);
        }
        var times = new HashMap<String, Double>();
        if (remaining.isEmpty()) return times;
        try (var paths =
                Files.find(
                        root,
                        2,
                        (p, a) ->
                                a.isRegularFile()
                                        && p.getFileName()
                                                .toString()
                                                .equals("performance-completed.json"))) {
            var newest =
                    paths.sorted(
                                    Comparator.comparingLong((Path p) -> p.toFile().lastModified())
                                            .reversed()
                                            .thenComparing(Path::toString))
                            .limit(HISTORY_LIMIT)
                            .toList();
            for (Path file : newest) {
                Map<String, Double> matched;
                try {
                    matched = read(file, remaining);
                } catch (java.io.IOException | org.json.JSONException invalidHistory) {
                    continue;
                }
                times.putAll(matched);
                matched.keySet().forEach(remaining::remove);
                if (remaining.isEmpty()) break;
            }
        }
        return times;
    }

    static Map<String, Double> read(Path source) throws java.io.IOException {
        return read(source, Map.of());
    }

    private static Map<String, Double> read(Path source, Map<String, Set<String>> expected)
            throws java.io.IOException {
        var data = new JSONObject(Files.readString(source));
        var executed = new HashMap<String, Set<String>>();
        var totals = new HashMap<String, Double>();
        var invalid = new HashSet<String>();
        for (Object item : data.getJSONArray("measurements")) {
            var row = (JSONObject) item;
            if (!"invocation".equals(row.optString("operation"))) continue;
            String target = row.optString("target");
            int dot = target.lastIndexOf('.');
            if (dot < 0) continue;
            String type = target.substring(0, dot);
            if (!expected.isEmpty() && !expected.containsKey(type)) continue;
            double duration = row.optDouble("totalMilliseconds", Double.NaN);
            if ("execution".equals(row.optString("phase")) && row.optLong("calls") > 0)
                executed.computeIfAbsent(type, ignored -> new HashSet<>())
                        .add(target.substring(dot + 1));
            if (row.optLong("failedCalls") > 0 || !Double.isFinite(duration) || duration < 0)
                invalid.add(type);
            else totals.merge(type, duration, Double::sum);
        }
        invalid.forEach(totals::remove);
        if (!expected.isEmpty())
            totals.keySet().removeIf(type -> !expected.get(type).equals(executed.get(type)));
        return totals;
    }

    private static boolean externalDependency(org.testng.annotations.Test test, XmlClass type) {
        if (test.dependsOnGroups().length > 0) return true;
        Set<String> methods = new HashSet<>();
        for (var method : type.getSupportClass().getMethods()) methods.add(method.getName());
        return Arrays.stream(test.dependsOnMethods())
                .anyMatch(dependency -> !methods.contains(dependency));
    }

    static void sort(List<XmlClass> classes, Map<String, Double> times) {
        for (XmlClass type : classes) {
            for (var method : type.getSupportClass().getMethods()) {
                var test = method.getAnnotation(org.testng.annotations.Test.class);
                if (test != null && externalDependency(test, type)) return;
            }
            var test = type.getSupportClass().getAnnotation(org.testng.annotations.Test.class);
            if (test != null && externalDependency(test, type)) return;
        }
        // List.sort is stable: classes without history keep their relative XML order.
        classes.sort(
                Comparator.comparingDouble((XmlClass c) -> times.getOrDefault(c.getName(), 0.0))
                        .reversed());
    }
}
