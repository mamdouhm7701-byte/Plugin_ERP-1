/* شرح الملف: حصر الحالات المختارة في كل حزمة لكتابة دليل المشروع بأعداد صحيحة.
 */
import java.lang.reflect.Method;
import java.nio.file.*;
import java.util.*;
import org.json.*;

public class DocumentationSuiteInventory {
    public static void main(String[] args) throws Exception {
        JSONArray rows = new JSONArray();
        try (var paths = Files.walk(Path.of("src/test/resources"))) {
            for (Path p :
                    paths.filter(f -> f.getFileName().toString().endsWith("-testng.xml"))
                            .sorted()
                            .toList()) {
                String level =
                        Path.of("src/test/resources")
                                .relativize(p)
                                .toString()
                                .replace('\\', '/')
                                .replaceFirst("-testng\\.xml$", "");
                try {
                    List<String> cases = new ArrayList<>();
                    for (var suite : new org.testng.xml.internal.Parser(p.toString()).parseToList())
                        collect(suite, cases);
                    rows.put(
                            new JSONObject()
                                    .put("file", p.toString().replace('\\', '/'))
                                    .put("selectedMethods", cases.size())
                                    .put("uniqueMethods", new HashSet<>(cases).size())
                                    .put("cases", cases));
                } catch (Exception | LinkageError ex) {
                    rows.put(
                            new JSONObject()
                                    .put("file", p.toString().replace('\\', '/'))
                                    .put("inspectionError", ex.toString()));
                }
            }
        }
        Files.writeString(Path.of("target/documentation-suite-inventory.json"), rows.toString(2));
        for (Object row : rows) {
            JSONObject value = (JSONObject) row;
            if (Set.of(
                            "src/test/resources/smoke-testng.xml",
                            "src/test/resources/sanity-testng.xml",
                            "src/test/resources/e2e-testng.xml",
                            "src/test/resources/regression-testng.xml",
                            "src/test/resources/ci-testng.xml")
                    .contains(value.getString("file")))
                System.out.println(
                        value.getString("file") + ": " + value.optInt("selectedMethods", -1));
        }
    }

    private static void collect(org.testng.xml.XmlSuite suite, List<String> cases)
            throws ClassNotFoundException {
        for (var test : suite.getTests()) {
            for (var selected : test.getXmlClasses()) {
                Class<?> type = Class.forName(selected.getName(), false,
                        DocumentationSuiteInventory.class.getClassLoader());
                var classTest = type.getAnnotation(org.testng.annotations.Test.class);
                if (classTest != null && !classTest.enabled()) continue;
                for (Method method : type.getMethods()) {
                    var annotation = method.getAnnotation(org.testng.annotations.Test.class);
                    if (annotation == null || !annotation.enabled()) continue;
                    boolean included = selected.getIncludedMethods().isEmpty()
                            || selected.getIncludedMethods().stream()
                                    .anyMatch(i -> method.getName().matches(i.getName()));
                    boolean excluded = selected.getExcludedMethods().stream()
                            .anyMatch(i -> method.getName().matches(i));
                    if (included && !excluded) cases.add(type.getName() + "#" + method.getName());
                }
            }
        }
        for (var child : suite.getChildSuites()) collect(child, cases);
    }
}
