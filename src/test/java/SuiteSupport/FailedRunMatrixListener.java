/* شرح الملف: يعيد الحالات المتعثرة بنفس البيئة وإعدادات البيزنس والمتصفحات، ويجهز لها فروعًا سليمة مع فصل الجرد والخزينة المحفوظين. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.testng.xml.*;

class FailedRunMatrixListener extends BusinessMatrixSuiteListener {
    private final List<JSONObject> contexts;
    private final Set<String> requested;

    FailedRunMatrixListener(List<JSONObject> contexts, Set<String> requested) {
        this.contexts = contexts;
        this.requested = requested;
    }

    static BusinessRunDialog.Selection selection(JSONObject value) throws Exception {
        var target =
                new BusinessRunTarget(
                        value.getString("environment"),
                        value.getString("tenant"),
                        value.getString("url"),
                        "",
                        null);
        var settings = target.settings();
        String prefix =
                value.getString("environment").equals("Test") ? "Test" : value.getString("tenant");
        if (!FailedRunStore.userHash(settings.get(prefix + ".Username"))
                .equals(value.getString("userHash")))
            throw new IllegalStateException(
                    "TEST_CONFIGURATION: مستخدم إعادة التشغيل مختلف عن المستخدم الأصلي؛ راجع بيانات"
                            + " الدخول المحلية");
        settings.clear();
        return new BusinessRunDialog.Selection(
                new BusinessRunRequest(
                        ActivityType.valueOf(value.getString("activity")),
                        DiscountLevel.valueOf(value.getString("discount")),
                        TaxPolicy.valueOf(value.getString("tax")),
                        StocktakingMethod.valueOf(value.getString("stocktaking")),
                        value.getBoolean("additionalTax"),
                        value.optBoolean("directSales", true),
                        value.optBoolean("directPurchases", true),
                        value.optString("costPolicy", "PricesAverage")),
                value.getString("level"),
                value.getString("execution"),
                target,
                value.getInt("workers"),
                value.getBoolean("resourceProtection"));
    }

    @Override
    BusinessRunDialog.Selection choose() throws Exception {
        if (contexts.isEmpty())
            throw new IllegalStateException("لا توجد حالات متعثرة محفوظة لإعادتها");
        var first = contexts.getFirst().getJSONObject("selection");
        for (var context : contexts) {
            var other = context.getJSONObject("selection");
            for (String key :
                    List.of(
                            "environment",
                            "tenant",
                            "url",
                            "userHash",
                            "execution",
                            "workers",
                            "resourceProtection",
                            "level"))
                if (!first.get(key).equals(other.get(key)))
                    throw new IllegalStateException(
                            "Mixed execution contexts require separate reruns");
        }
        return selection(first);
    }

    @Override
    List<BusinessRegressionMatrix.Round> planRounds(Path folder) throws Exception {
        var byBusiness = new LinkedHashMap<BusinessRunRequest, Set<String>>();
        for (var context : contexts) {
            var choice = selection(context.getJSONObject("selection"));
            try {
                var methods =
                        byBusiness.computeIfAbsent(choice.business(), ignored -> new TreeSet<>());
                for (Object item : context.getJSONArray("failedMethods")) {
                    String key = item.toString();
                    int separator = key.lastIndexOf('#');
                    if (separator < 1
                            || !FailedRunStore.isCase(
                                    key.substring(0, separator), key.substring(separator + 1)))
                        throw new IllegalStateException(
                                "Saved rerun method is not a test case: " + key);
                    if (requested.isEmpty() || requested.contains(key)) methods.add(key);
                }
            } finally {
                choice.target().clearSecrets();
            }
        }
        int scopeNumber = 0;
        for (var entry : byBusiness.entrySet())
            entry.setValue(
                    FailedRunApplicability.retain(
                            entry.getKey(), entry.getValue(), folder, ++scopeNumber));
        var result = new ArrayList<BusinessRegressionMatrix.Round>();
        byBusiness.forEach(
                (business, methods) -> {
                    for (boolean audit : List.of(false, true)) {
                        var scope = new TreeSet<String>();
                        methods.stream()
                                .filter(
                                        method ->
                                                AuditBranchRetention.requiresRetention(method)
                                                        == audit)
                                .forEach(scope::add);
                        if (!scope.isEmpty())
                            result.add(
                                    new BusinessRegressionMatrix.Round(
                                            business, Set.copyOf(scope), audit));
                    }
                });
        if (result.isEmpty())
            throw new IllegalStateException(
                    "لا توجد حالات مناسبة لإعداد إعادة التشغيل؛ راجع ملفات rerun-applicability في"
                            + " مجلد النتائج. الحالات الأصلية محفوظة ولم تُحسب ناجحة.");
        return result;
    }

    @Override
    List<XmlSuite> planSuites(BusinessRegressionMatrix.Round round, int workers, Path folder) {
        var classes = new TreeMap<String, List<XmlInclude>>();
        for (String key : round.methods()) {
            int separator = key.lastIndexOf('#');
            classes.computeIfAbsent(key.substring(0, separator), ignored -> new ArrayList<>())
                    .add(new XmlInclude(key.substring(separator + 1)));
        }
        var suite = new XmlSuite();
        suite.setName("إعادة الحالات المتعثرة بنفس إعدادات التشغيل");
        var test = new XmlTest(suite);
        test.setName(suite.getName());
        var types = new ArrayList<XmlClass>();
        classes.forEach(
                (type, methods) -> {
                    var item = new XmlClass(type);
                    item.setIncludedMethods(methods);
                    types.add(item);
                });
        test.setXmlClasses(types);
        return BusinessSuiteScheduling.partition(new ArrayList<>(List.of(suite)), workers);
    }
}
