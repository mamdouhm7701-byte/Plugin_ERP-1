/* شرح الملف: يقرأ دليل الشاشات المنظم، ويوضح الحالات المناسبة للنشاط والإعدادات قبل بدء التشغيل. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BusinessRunRequest;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.testng.xml.*;

final class SuiteOrganization {
    private SuiteOrganization() {}

    static String canonicalPath(Path project, String path) {
        Path aliases = project.resolve("src/test/resources/suites/path-aliases.json");
        try {
            return Files.isRegularFile(aliases)
                    ? new JSONObject(Files.readString(aliases)).optString(path, path)
                    : path;
        } catch (java.io.IOException failure) {
            throw new IllegalStateException("Could not read suite path aliases", failure);
        }
    }

    static JSONArray array(JSONObject value, String key) {
        var found = value.optJSONArray(key);
        return found == null ? new JSONArray() : found;
    }

    static JSONObject object(JSONObject value, String key) {
        var found = value.optJSONObject(key);
        return found == null ? new JSONObject() : found;
    }

    static JSONObject catalog(Path project) {
        Path file = project.resolve("src/test/resources/suites/catalog.json");
        try {
            return Files.exists(file) ? new JSONObject(Files.readString(file)) : new JSONObject();
        } catch (Exception failure) {
            throw new IllegalStateException("تعذر قراءة دليل الشاشات", failure);
        }
    }

    static Map<String, JSONObject> entries(Path project) {
        var result = new LinkedHashMap<String, JSONObject>();
        if (Boolean.getBoolean("costv2.localOnly")) {
            try {
                var isolated =
                        new JSONObject(
                                Files.readString(
                                        project.resolve("CostCalculationV2/catalog.json")));
                for (Object row : isolated.getJSONArray("entries")) {
                    var entry = (JSONObject) row;
                    result.put(entry.getString("path"), entry);
                }
                return result;
            } catch (java.io.IOException failure) {
                throw new IllegalStateException(
                        "Could not read isolated Cost V2 catalogue", failure);
            }
        }
        for (Object row : array(catalog(project), "entries")) {
            var entry = (JSONObject) row;
            result.put(entry.getString("path"), entry);
        }
        return result;
    }

    static String description(JSONObject entry) {
        if (RunCodeFingerprint.isCostV2Path(entry.getString("path")))
            return entry.getString("label")
                    + "\n"
                    + entry.getString("module")
                    + "\nيشغّل حالات هذا الملف فقط، بالتتابع، في مساحة تكلفة مستقلة وسجلات جديدة."
                    + "\nالعدد المفهرس: "
                    + entry.optInt("count")
                    + " عائلة اختبار قبل بيانات السياسات؛ ليس عدد نجاحات."
                    + "\nتُحفظ الأدلة وسجلات التنظيف؛ الحالات المكتملة في نفس السياق لا تعاد تلقائيًا."
                    + "\n"
                    + String.join(
                            "\n",
                            array(entry, "examples").toList().stream()
                                    .map(Object::toString)
                                    .toList());

        String purpose =
                entry.optString("kind").equals("شاشة")
                        ? "كل الاختبارات المكتوبة حاليًا لهذه الشاشة."
                        : entry.optString("kind").equals("موديول كامل")
                                ? "كل اختبارات شاشات هذا الموديول، مع إزالة التكرار."
                                : entry.getString("path").contains("smoke-")
                                        ? "عينة سريعة من الأساسيات المشتركة قبل التشغيل الأوسع."
                                        : entry.getString("path").contains("sanity-")
                                                ? "مراجعة مركزة لأهم الوظائف والحالات السلبية."
                                                : entry.getString("path").contains("e2e-")
                                                        ? "دورات عمل كاملة تربط الخطوات والشاشات"
                                                                + " ونتائجها."
                                                        : "جميع اختبارات ERP الوظيفية المتاحة، مع"
                                                                + " بيزنس النشاط والإعداد المختار.";
        return entry.getString("label")
                + "\n"
                + entry.getString("module")
                + "\n"
                + purpose
                + "\nالعدد المفهرس قبل تطبيق الإعدادات: "
                + (Boolean.getBoolean("tests.pagination.enabled")
                        ? entry.optInt("count")
                        : entry.optInt("defaultRunnableMethodCount", entry.optInt("count")))
                + " حالة أو عائلة حالات، دون اعتباره إثباتًا لاكتمال التغطية أو النجاح.\n"
                + "تُطبق إعدادات النشاط والضريبة والخصم والجرد التي تختارها، وتُنظف بيانات التجربة"
                + " المملوكة.\n"
                + "بعض الاختبارات تتكرر لكل مجموعة بيانات. العدد لا يعني نجاح التشغيل.\n"
                + String.join(
                        "\n",
                        array(entry, "examples").toList().stream().map(v -> "• " + v).toList());
    }

    static boolean applicable(JSONObject rule, BusinessRunRequest request) {
        if (request == null)
            return array(rule, "activities").isEmpty()
                    && !rule.optBoolean("profile")
                    && !rule.has("additional")
                    && !rule.has("discounts")
                    && !rule.has("taxes");
        var activities = array(rule, "activities").toList();
        if (!activities.isEmpty() && !activities.contains(request.activity().code())) return false;
        if (rule.has("discounts")
                && !array(rule, "discounts").toList().contains(request.discount().code()))
            return false;
        if (rule.has("taxes")
                && !rule.getJSONArray("taxes").toList().contains(request.tax().code()))
            return false;
        return !rule.has("additional") || rule.getBoolean("additional") == request.additionalTax();
    }

    static List<Map<String, Object>> apply(BusinessRunRequest request, List<XmlSuite> suites) {
        var rules = object(catalog(Path.of("")), "rules");
        var omitted = new ArrayList<Map<String, Object>>();
        filter(request, suites, rules, omitted);
        return omitted;
    }

    static boolean hasCases(List<XmlSuite> suites) {
        return suites.stream()
                .anyMatch(
                        s ->
                                s.getTests().stream().anyMatch(t -> !t.getXmlClasses().isEmpty())
                                        || hasCases(s.getChildSuites()));
    }

    private static String reason(JSONObject rule, BusinessRunRequest request) {
        if (request == null)
            return "يحتاج إعداد بيزنس محدد قبل التشغيل؛ استخدم شاشة اختيار النشاط والإعدادات.";
        var activities = array(rule, "activities").toList();
        if (!activities.isEmpty() && !activities.contains(request.activity().code()))
            return "شاشة خاصة بنشاط مختلف: "
                    + activities
                    + "؛ النشاط المختار "
                    + request.activity().code();
        if (rule.has("taxes") && !array(rule, "taxes").toList().contains(request.tax().code()))
            return "تحتاج سياسة ضريبة مختلفة: "
                    + array(rule, "taxes")
                    + "؛ المختار "
                    + request.tax().code();
        if (rule.has("discounts")
                && !array(rule, "discounts").toList().contains(request.discount().code()))
            return "تحتاج نوع خصم مختلف: "
                    + array(rule, "discounts")
                    + "؛ المختار "
                    + request.discount().code();
        return "تحتاج "
                + (rule.optBoolean("additional") ? "تفعيل" : "إيقاف")
                + " الضريبة الإضافية للمطاعم.";
    }

    private static void filter(
            BusinessRunRequest request,
            List<XmlSuite> suites,
            JSONObject rules,
            List<Map<String, Object>> omitted) {
        for (var suite : suites) {
            for (var test : suite.getTests()) {
                var retained = new ArrayList<XmlClass>();
                for (var type : test.getXmlClasses()) {
                    var rule = rules.optJSONObject(type.getName());
                    if (rule != null && !applicable(rule, request)) {
                        omitted.add(
                                Map.of(
                                        "class",
                                        type.getName(),
                                        "methods",
                                        BusinessLevelContracts.methods(type),
                                        "reason",
                                        reason(rule, request),
                                        "countsAsPassed",
                                        false));
                        continue;
                    }
                    if (request != null
                            && (type.getName()
                                            .equals(
                                                    "SpecialSalesTest.RestaurantAdditionalTaxSmokeTest")
                                    || type.getName().equals("Invoice.CarShowroomSalesTest"))) {
                        var methods = new TreeSet<>(BusinessLevelContracts.methods(type));
                        var before = new TreeSet<>(methods);
                        if (!request.discount().name().equals("TRANSACTION"))
                            methods.remove("discountPrecedesAdditionalTax");
                        if (!request.tax().code().equals("NetBased"))
                            methods.remove(
                                    "ownedChassisSalesReportMatchesSerialColorDateInvoicePriceAndTotals");
                        before.removeAll(methods);
                        if (!before.isEmpty())
                            omitted.add(
                                    Map.of(
                                            "class",
                                            type.getName(),
                                            "methods",
                                            before,
                                            "reason",
                                            "هذه الحالات تحتاج سياسة ضريبة على الصافي أو خصم على"
                                                    + " الحركة؛ بقية حالات الشاشة باقية.",
                                            "countsAsPassed",
                                            false));
                        if (methods.isEmpty()) continue;
                        type.setIncludedMethods(methods.stream().map(XmlInclude::new).toList());
                    }
                    retained.add(type);
                }
                test.setXmlClasses(retained);
            }
            filter(request, suite.getChildSuites(), rules, omitted);
        }
    }

    static List<XmlClass> business(BusinessRunRequest request, List<XmlClass> originals) {
        var selected = new LinkedHashMap<String, XmlClass>();
        originals.forEach(c -> selected.put(c.getName(), c));
        var config = catalog(Path.of(""));
        var rules = object(config, "rules");
        for (Object raw : array(config, "entries")) {
            var entry = (JSONObject) raw;
            if (!entry.getString("path").startsWith("suites/business/") || !entry.has("methods"))
                continue;
            for (Object value : entry.getJSONArray("methods")) {
                String cls = value.toString().split("#")[0];
                if (applicable(object(rules, cls), request)) selected.put(cls, new XmlClass(cls));
            }
        }
        return new ArrayList<>(selected.values());
    }
}
