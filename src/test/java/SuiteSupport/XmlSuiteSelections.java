/* شرح الملف: يجمع الشاشات المختارة ويمنع تكرار نفس الاختبار، مع الحفاظ على فلاتر بيانات الشاشة. */
package SuiteSupport;

import java.nio.file.*;
import java.util.*;
import org.testng.xml.*;

final class XmlSuiteSelections {
    private XmlSuiteSelections() {}

    static List<XmlSuite> combine(Path project, String selection, int workers, Path output)
            throws Exception {
        var methods = new LinkedHashMap<String, Set<String>>();
        var rows = new HashMap<String, Set<String>>();
        var fullRows = new HashSet<String>();
        var listeners = new LinkedHashSet<String>();
        String[] paths = selection.split("\\|", -1);
        for (int i = 0; i < paths.length; i++) {
            if (paths[i].contains("/reviews/")
                    || (!paths[i].startsWith("suites/modules/")
                            && !paths[i].startsWith("suites/business/")))
                throw new IllegalArgumentException("اجمع ملفات الشاشات والموديولات فقط.");
            var plan = XmlSuiteCatalog.plan(project, paths[i], 1, output.resolve("selection-" + i));
            for (var suite : plan)
                for (var test : suite.getTests()) {
                    listeners.addAll(suite.getListeners());
                    for (var type : test.getXmlClasses()) {
                        methods.computeIfAbsent(type.getName(), k -> new TreeSet<>())
                                .addAll(BusinessLevelContracts.methods(type));
                        String filter = test.getParameter("screen.rows." + type.getName());
                        if (filter == null) {
                            if (hasDataRows(type)) fullRows.add(type.getName());
                        } else
                            rows.computeIfAbsent(type.getName(), k -> new TreeSet<>())
                                    .addAll(List.of(filter.split(",")));
                    }
                }
        }
        var suite = new XmlSuite();
        suite.setName("Selected screens — merged without duplicates");
        suite.setParallel(XmlSuite.ParallelMode.NONE);
        suite.setConfigFailurePolicy(XmlSuite.FailurePolicy.CONTINUE);
        suite.setListeners(new ArrayList<>(listeners));
        var test = new XmlTest(suite);
        test.setName("الشاشات المختارة");
        test.setPreserveOrder(true);
        var classes = new ArrayList<XmlClass>();
        methods.forEach(
                (name, picks) -> {
                    var type = new XmlClass(name);
                    type.setIncludedMethods(picks.stream().map(XmlInclude::new).toList());
                    classes.add(type);
                    if (!fullRows.contains(name) && rows.containsKey(name))
                        test.addParameter("screen.rows." + name, String.join(",", rows.get(name)));
                });
        test.setXmlClasses(classes);
        Files.createDirectories(output);
        Files.writeString(
                output.resolve("xml-selection.json"),
                new org.json.JSONObject(
                                Map.of(
                                        "selectedFiles",
                                        List.of(paths),
                                        "uniqueMethods",
                                        methods.values().stream().mapToInt(Set::size).sum(),
                                        "requestedBrowsers",
                                        workers,
                                        "duplicatesRemoved",
                                        true))
                        .toString(2));
        return workers > 1 && test.getLocalParameters().isEmpty()
                ? BusinessSuiteScheduling.partition(List.of(suite), workers)
                : List.of(suite);
    }

    private static boolean hasDataRows(XmlClass type) throws ClassNotFoundException {
        var selected = BusinessLevelContracts.methods(type);
        for (var method : Class.forName(type.getName()).getMethods()) {
            var test = method.getAnnotation(org.testng.annotations.Test.class);
            if (test != null
                    && selected.contains(method.getName())
                    && !test.dataProvider().isBlank()) return true;
        }
        return false;
    }
}
