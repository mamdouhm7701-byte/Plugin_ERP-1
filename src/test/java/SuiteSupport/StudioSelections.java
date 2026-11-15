/* شرح الملف: يقرأ حزم المشروع بوصفها، ويتأكد أن الاختيارات تخص تشغيلًا موجودًا فعلًا. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.BranchProfiles.BusinessRunRequest;
import Plugin_ERP.Util.PropertyReader;

import org.json.*;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Set;

final class StudioSelections {
    static final String MATRIX = "regression-business-matrix-testng.xml";

    private StudioSelections() {}

    static JSONArray catalog(Path project) {
        var result = new JSONArray();
        for (var entry : XmlSuiteCatalog.load(project))
            result.put(
                    new JSONObject()
                            .put("path", entry.path())
                            .put("label", entry.label())
                            .put("module", entry.module())
                            .put("description", entry.description())
                            .put(
                                    "includesHr",
                                    StudioHrRun.companion("XML:" + entry.path()).isPresent())
                            .put("remote", DesktopGitHubRequest.supported(entry.path())));
        for (var entry : StudioHrRun.entries(project))
            result.put(
                    new JSONObject()
                            .put("path", entry.path())
                            .put("label", entry.label())
                            .put("module", entry.module())
                            .put("description", entry.description())
                            .put("hr", true)
                            .put("remote", false));
        result.put(
                new JSONObject()
                        .put("path", MATRIX)
                        .put("label", "ريجريشن كل تركيبات البيزنس")
                        .put("module", "ملفات التشغيل الرئيسية")
                        .put(
                                "description",
                                "يبدأ بالريجريشن بالإعداد المختار، ثم يستكمل الحالات المتأثرة بباقي"
                                    + " الأنشطة والضريبة والخصم والجرد. تشغيل طويل، مع فروع المحاضر"
                                    + " والخزينة المحفوظة حسب قواعد المشروع.")
                        .put("remote", false));
        result.put(
                new JSONObject()
                        .put("path", SalesListActivityMatrixListener.FILE)
                        .put("label", "استعراض المبيعات والفلاتر — كل الأنشطة تلقائيًا")
                        .put("module", "المبيعات")
                        .put(
                                "description",
                                "يشغّل استعراض المبيعات في خمسة أنشطة وراء بعض. يحتفظ بالضريبة"
                                        + " والخصم والجرد المختارين ويجهز فرع تجربة لكل نشاط.")
                        .put("remote", false));
        return result;
    }

    static String suite(JSONObject input) {
        String path = input.optString("suite", "suites/levels/smoke-testng.xml");
        if (catalog(Path.of("")).toList().stream()
                .map(value -> (java.util.Map<?, ?>) value)
                .noneMatch(value -> path.equals(value.get("path"))))
            throw new IllegalArgumentException("اختار حزمة من دليل المشروع");
        return path;
    }

    static BusinessRunDialog.Selection selection(JSONObject input) {
        String environment = input.getString("environment");
        String tenant = input.getString("tenant").strip();
        String suite = StudioSelections.suite(input);
        boolean hr = StudioHrRun.isHr(suite);
        String loginUrl = input.optString("loginUrl").strip();
        if (!Set.of("Cloud", "Test").contains(environment))
            throw new IllegalArgumentException("اختار بيئة وتننت من القائمة");
        boolean configuredTenant =
                BusinessRunTarget.tenants(PropertyReader.loadProperties(), environment)
                        .contains(tenant);
        if (!configuredTenant && !(hr && !loginUrl.isEmpty()))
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
                        input.getBoolean("additionalTax"));
        if (suite.equals(XmlSuiteCatalog.SALES_POLICY_REVIEW)
                && business.activity() != ActivityType.RESTAURANT)
            throw new IllegalArgumentException(
                    "مراجعة الفواتير بالتركيبات الست تتطلب اختيار المطاعم");
        var target =
                hr && !loginUrl.isEmpty()
                        ? new BusinessRunTarget(environment, tenant, loginUrl, "", null)
                        : BusinessRunTarget.configured(environment, tenant);
        if (hr
                && !configuredTenant
                && environment.equals("Test")
                && Objects.toString(PropertyReader.getProperty(tenant + ".Username"), "").isBlank())
            throw new IllegalArgumentException(
                    "احفظ بيانات دخول التننت المكتوب في الإعدادات المحلية");
        if (hr) target.settings().clear(); // Reject missing credentials before starting the child.
        return new BusinessRunDialog.Selection(
                business,
                suite.equals(StudioSelections.MATRIX) ? "MATRIX" : "XML:" + suite,
                input.getBoolean("headless") ? "LocalHeadless" : "Local",
                target,
                hr ? 1 : workers,
                !hr && input.getBoolean("resourceProtection"));
    }

    static DesktopRunDraft draft(JSONObject input) {
        return new DesktopRunDraft(
                new BusinessRunRequest(
                        ActivityType.valueOf(input.getString("activity")),
                        DiscountLevel.valueOf(input.getString("discount")),
                        TaxPolicy.valueOf(input.getString("tax")),
                        StocktakingMethod.valueOf(input.getString("stocktaking")),
                        input.getBoolean("additionalTax")),
                input.getString("environment"),
                input.getString("tenant"),
                input.getInt("workers"),
                input.getBoolean("headless"),
                input.getBoolean("resourceProtection"));
    }
}
