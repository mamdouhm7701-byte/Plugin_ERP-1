/* شرح الملف: يراجع أن حالات إعادة الفاشل مناسبة لنشاط وإعدادات التشغيل الأصلية، ويسجل الحالات الخارجة عن النطاق بأسمائها وسببها دون حذفها من سجل الفاشل أو اعتبارها ناجحة. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BusinessRunRequest;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.testng.xml.*;

final class FailedRunApplicability {
    private FailedRunApplicability() {}

    static Set<String> retain(
            BusinessRunRequest business, Set<String> methods, Path folder, int number)
            throws Exception {
        var suite = new XmlSuite();
        suite.setName("Original business applicability for failed cases");
        var test = new XmlTest(suite);
        var grouped = new TreeMap<String, List<XmlInclude>>();
        for (String method : methods) {
            int separator = method.lastIndexOf('#');
            grouped.computeIfAbsent(method.substring(0, separator), ignored -> new ArrayList<>())
                    .add(new XmlInclude(method.substring(separator + 1)));
        }
        var types = new ArrayList<XmlClass>();
        grouped.forEach(
                (name, selected) -> {
                    var type = new XmlClass(name);
                    type.setIncludedMethods(selected);
                    types.add(type);
                });
        test.setXmlClasses(types);
        var suites = new ArrayList<>(List.of(suite));
        var omitted = new ArrayList<>(SuiteOrganization.apply(business, suites));
        omitted.addAll(BusinessActivityApplicability.apply(business.activity(), suites));
        var retained = BusinessRegressionMatrix.methods(suites);
        Files.createDirectories(folder);
        Files.writeString(
                folder.resolve("rerun-applicability-" + number + ".json"),
                new JSONObject()
                        .put("business", business.toString())
                        .put("requested", new TreeSet<>(methods))
                        .put("scheduled", new TreeSet<>(retained))
                        .put("notApplicable", omitted)
                        .put("countsAsPassed", false)
                        .put("originalFailureContextPreserved", true)
                        .toString(2));
        if (!omitted.isEmpty())
            System.out.println(
                    "حالات خارج إعداد إعادة التشغيل: "
                            + (methods.size() - retained.size())
                            + "؛ ليست نجاحًا. السبب محفوظ في rerun-applicability-"
                            + number
                            + ".json");
        return retained;
    }
}
