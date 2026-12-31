/* شرح الملف: يستبعد من تشغيل حسبة حالات الشاشات المخفية عنها، ويسجلها كخارج النطاق وليست نجاحًا. */
package SuiteSupport;

import Plugin_ERP.Util.HesbaProduct;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;
import org.testng.xml.*;

final class HesbaApplicability {
    private static final Path RULES = Path.of("src/test/resources/suites/hesba-hidden.json");

    private HesbaApplicability() {}

    /** Hidden entry (class or class#method) mapped to the screen Hesba does not show. */
    static Map<String, String> hidden(Path project) {
        try {
            var result = new LinkedHashMap<String, String>();
            var screens =
                    new JSONObject(Files.readString(project.resolve(RULES)))
                            .getJSONArray("screens");
            for (int i = 0; i < screens.length(); i++) {
                var screen = screens.getJSONObject(i);
                var tests = screen.getJSONArray("tests");
                for (int j = 0; j < tests.length(); j++)
                    result.put(tests.getString(j), screen.getString("screen"));
            }
            return result;
        } catch (IOException failure) {
            throw new IllegalStateException("تعذر قراءة قائمة الشاشات المخفية عن حسبة", failure);
        }
    }

    static String screen(Map<String, String> hidden, String type, String method) {
        String whole = hidden.get(type);
        return whole != null ? whole : hidden.get(type + "#" + method);
    }

    static List<Map<String, Object>> apply(List<XmlSuite> suites) {
        return apply(HesbaProduct.active(), suites);
    }

    static List<Map<String, Object>> apply(boolean hesba, List<XmlSuite> suites) {
        var omitted = new ArrayList<Map<String, Object>>();
        if (hesba) filter(hidden(Path.of("")), suites, omitted);
        return omitted;
    }

    private static void filter(
            Map<String, String> hidden, List<XmlSuite> suites, List<Map<String, Object>> omitted) {
        for (var suite : suites) {
            for (var test : suite.getTests()) {
                var retained = new ArrayList<XmlClass>();
                for (var type : test.getXmlClasses()) {
                    String name = type.getName();
                    if (hidden.keySet().stream()
                            .noneMatch(k -> k.equals(name) || k.startsWith(name + "#"))) {
                        retained.add(type);
                        continue;
                    }
                    var kept = new ArrayList<XmlInclude>();
                    var removed = new TreeMap<String, List<String>>();
                    for (String method : BusinessLevelContracts.methods(type)) {
                        String screen = screen(hidden, name, method);
                        if (screen == null) kept.add(new XmlInclude(method));
                        else removed.computeIfAbsent(screen, key -> new ArrayList<>()).add(method);
                    }
                    removed.forEach(
                            (screen, methods) ->
                                    omitted.add(
                                            Map.of(
                                                    "class",
                                                    name,
                                                    "methods",
                                                    methods,
                                                    "reason",
                                                    "مخفي عن حسبة: " + screen,
                                                    "countsAsPassed",
                                                    false)));
                    if (removed.isEmpty()) retained.add(type);
                    else if (!kept.isEmpty()) {
                        type.setIncludedMethods(kept);
                        type.setExcludedMethods(new ArrayList<>());
                        retained.add(type);
                    }
                }
                test.setXmlClasses(retained);
            }
            filter(hidden, suite.getChildSuites(), omitted);
        }
    }
}
