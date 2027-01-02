/* شرح الملف: يقرأ حزم المشروع بوصفها، ويتأكد أن الاختيارات تخص تشغيلًا موجودًا فعلًا. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.BranchProfiles.BusinessRunRequest;
import Plugin_ERP.Util.PropertyReader;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Set;
import org.json.*;

final class StudioSelections {
    static final String MATRIX = "regression-business-matrix-testng.xml";

    private StudioSelections() {}

    static JSONArray catalog(Path project) {
        var result = new JSONArray();
        var organized = SuiteOrganization.entries(project);
        var hidden = HesbaApplicability.hidden(project);
        for (var entry :
                XmlSuiteCatalog.load(project).stream()
                        .filter(
                                entry ->
                                        organized.containsKey(entry.path())
                                                && !organized
                                                        .get(entry.path())
                                                        .optBoolean("studioHidden"))
                        .toList())
            result.put(
                    new JSONObject()
                            .put("path", entry.path())
                            .put("label", entry.label())
                            .put("module", entry.module())
                            .put("description", entry.description())
                            .put("remote", DesktopGitHubRequest.supported(entry.path()))
                            .put("hesbaHidden", hiddenCount(hidden, organized.get(entry.path())))
                            .put("total", methodCount(organized.get(entry.path()))));
        for (var entry :
                StudioHrRun.entries(project).stream()
                        .filter(
                                entry ->
                                        organized.containsKey(entry.path())
                                                && !organized
                                                        .get(entry.path())
                                                        .optBoolean("studioHidden"))
                        .toList())
            result.put(
                    new JSONObject()
                            .put("path", entry.path())
                            .put("label", entry.label())
                            .put("module", entry.module())
                            .put("description", entry.description())
                            .put("remote", true));
        for (var entry : SprintMatrixListener.entries(project))
            result.put(
                    new JSONObject()
                            .put("path", entry.path())
                            .put("label", entry.label())
                            .put("module", entry.module())
                            .put("description", entry.description())
                            .put("remote", true));
        return result;
    }

    static JSONObject hesba(java.util.Properties properties) {
        var result = new JSONObject();
        for (String environment : java.util.List.of("Cloud", "Test"))
            result.put(
                    environment,
                    BusinessRunTarget.tenants(properties, environment).stream()
                            .filter(
                                    key ->
                                            Plugin_ERP.Util.HesbaProduct.isHesbaUrl(
                                                    properties.getProperty(key)))
                            .toList());
        return result.put(
                "screens",
                HesbaApplicability.hidden(Path.of("")).values().stream().distinct().toList());
    }

    private static int methodCount(JSONObject entry) {
        var methods = entry.optJSONArray("methods");
        return methods == null ? 0 : methods.length();
    }

    private static long hiddenCount(java.util.Map<String, String> hidden, JSONObject entry) {
        var methods = entry.optJSONArray("methods");
        if (methods == null) return 0;
        return methods.toList().stream()
                .map(value -> value.toString().split("#", 2))
                .filter(
                        parts ->
                                parts.length == 2
                                        && HesbaApplicability.screen(hidden, parts[0], parts[1])
                                                != null)
                .count();
    }

    static String suite(JSONObject input) {
        String selection = input.optString("suite", "suites/levels/smoke-testng.xml");
        var project = Path.of("");
        var available = new java.util.HashSet<String>();
        for (Object entry : catalog(project)) available.add(((JSONObject) entry).getString("path"));
        var selected = new java.util.LinkedHashSet<String>();
        for (String part : selection.split("\\|", -1)) {
            String path = SuiteOrganization.canonicalPath(project, part.strip());
            if (!available.contains(path))
                throw new IllegalArgumentException("اختار حزمة من دليل المشروع");
            if (selection.contains("|") && !TestSupport.RunCleanupPolicy.combinableScreen(path))
                throw new IllegalArgumentException("اجمع ملفات الشاشات والموديولات فقط.");
            selected.add(path);
        }
        return String.join("|", selected);
    }

    static BusinessRunDialog.Selection selection(JSONObject input) {
        String environment = input.getString("environment");
        String tenant = input.getString("tenant").strip();
        String suite = StudioSelections.suite(input);
        String loginUrl = input.optString("loginUrl").strip();
        if (!Set.of("Cloud", "Test").contains(environment))
            throw new IllegalArgumentException("اختار بيئة وتننت من القائمة");
        boolean configuredTenant =
                BusinessRunTarget.tenants(PropertyReader.loadProperties(), environment)
                        .contains(tenant);
        if (!configuredTenant && loginUrl.isEmpty())
            throw new IllegalArgumentException("اختار بيئة وتننت من القائمة");
        int workers = input.getInt("workers");
        if (workers < 1 || workers > 6)
            throw new IllegalArgumentException("اختار من 1 إلى 6 متصفحات");
        var business =
                new BusinessRunRequest(
                        ActivityType.valueOf(input.getString("activity")),
                        DiscountLevel.valueOf(input.getString("discount")),
                        TaxPolicy.valueOf(input.getString("tax")),
                        StocktakingMethod.valueOf(input.getString("stocktaking")),
                        input.getBoolean("additionalTax"),
                        input.optBoolean("directSales", true),
                        input.optBoolean("directPurchases", true),
                        input.optString("costPolicy", "PricesAverage"));
        if (suite.equals(XmlSuiteCatalog.SALES_POLICY_REVIEW)
                && business.activity() != ActivityType.RESTAURANT)
            throw new IllegalArgumentException(
                    "مراجعة الفواتير بالتركيبات الست تتطلب اختيار المطاعم");
        var target =
                loginUrl.isEmpty()
                        ? BusinessRunTarget.configured(environment, tenant)
                        : new BusinessRunTarget(environment, tenant, loginUrl, "", null);
        if (SprintMatrixListener.isSprint(suite)
                && Plugin_ERP.Util.HesbaProduct.isHesbaUrl(target.description().get("url")))
            throw new IllegalArgumentException("ملفات الاسبرنت خاصة ببلاجن.");
        if (!loginUrl.isEmpty()) {
            if (!configuredTenant
                    && environment.equals("Test")
                    && Objects.toString(PropertyReader.getProperty(tenant + ".Username"), "")
                            .isBlank())
                throw new IllegalArgumentException("بيانات الدخول المحلية مش متسجلة للتننت المرسل");
            target.settings().clear();
        }
        return new BusinessRunDialog.Selection(
                business,
                suite.equals(StudioSelections.MATRIX) ? "MATRIX" : "XML:" + suite,
                input.getBoolean("headless") ? "LocalHeadless" : "Local",
                target,
                workers,
                input.getBoolean("resourceProtection"));
    }

    static DesktopRunDraft draft(JSONObject input) {
        return new DesktopRunDraft(
                new BusinessRunRequest(
                        ActivityType.valueOf(input.getString("activity")),
                        DiscountLevel.valueOf(input.getString("discount")),
                        TaxPolicy.valueOf(input.getString("tax")),
                        StocktakingMethod.valueOf(input.getString("stocktaking")),
                        input.getBoolean("additionalTax"),
                        input.optBoolean("directSales", true),
                        input.optBoolean("directPurchases", true),
                        input.optString("costPolicy", "PricesAverage")),
                input.getString("environment"),
                input.getString("tenant"),
                input.getInt("workers"),
                input.getBoolean("headless"),
                input.getBoolean("resourceProtection"));
    }

    static String savedSuite(JSONObject request) {
        String level = request.getString("level");
        if (level.equals("MATRIX")) return StudioSelections.MATRIX;
        if (level.startsWith("XML:")) return level.substring(4);
        if (Set.of("Smoke", "Sanity", "E2E", "Regression").contains(level))
            return "suites/levels/" + level.toLowerCase(java.util.Locale.ROOT) + "-testng.xml";
        throw new IllegalArgumentException("حزمة التشغيل المحفوظة غير معروفة");
    }
}
