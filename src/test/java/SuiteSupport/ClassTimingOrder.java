/* شرح الملف: يبدأ بالكلاسات المستقلة الأطول حسب قياسات ناجحة سابقة، دون حذف حالة أو تغيير ترتيب خطواتها. */
package SuiteSupport;

import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;
import org.testng.xml.XmlClass;

final class ClassTimingOrder {
    private ClassTimingOrder() {}

    static void sort(List<XmlClass> classes) {
        if ("false"
                .equalsIgnoreCase(Plugin_ERP.Util.PropertyReader.getProperty("suite.longestFirst")))
            return;
        String explicit = System.getProperty("suite.timings.file", "");
        try {
            Path source = explicit.isBlank() ? latest() : Path.of(explicit);
            if (source != null) sort(classes, read(source));
        } catch (Exception failure) {
            System.err.println(
                    "Class timing history unavailable; preserving XML order ("
                            + failure.getClass().getSimpleName()
                            + ")");
        }
    }

    private static Path latest() throws java.io.IOException {
        Path root = Path.of("target", "validation");
        if (!Files.isDirectory(root)) return null;
        try (var paths =
                Files.find(
                        root,
                        2,
                        (p, a) ->
                                a.isRegularFile()
                                        && p.getFileName()
                                                .toString()
                                                .equals("performance-completed.json"))) {
            return paths.max(Comparator.comparingLong(p -> p.toFile().lastModified())).orElse(null);
        }
    }

    static Map<String, Double> read(Path source) throws java.io.IOException {
        var data = new JSONObject(Files.readString(source));
        var totals = new HashMap<String, Double>();
        var invalid = new HashSet<String>();
        for (Object item : data.getJSONArray("measurements")) {
            var row = (JSONObject) item;
            if (!"invocation".equals(row.optString("operation"))) continue;
            String target = row.optString("target");
            int dot = target.lastIndexOf('.');
            if (dot < 0) continue;
            String type = target.substring(0, dot);
            double duration = row.optDouble("totalMilliseconds", 0);
            if (row.optLong("failedCalls") > 0 || !Double.isFinite(duration) || duration < 0)
                invalid.add(type);
            else totals.merge(type, duration, Double::sum);
        }
        invalid.forEach(totals::remove);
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
