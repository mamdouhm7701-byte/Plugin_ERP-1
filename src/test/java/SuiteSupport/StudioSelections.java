/* شرح الملف: يقرأ حزم المشروع بوصفها، ويتأكد أن الاختيارات تخص تشغيلًا موجودًا فعلًا. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.BranchProfiles.BusinessRunRequest;
import java.nio.file.Path;
import org.json.*;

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
                            .put("remote", DesktopGitHubRequest.supported(entry.path())));
        result.put(
                new JSONObject()
                        .put("path", MATRIX)
                        .put("label", "ريجريشن كل تركيبات البيزنس")
                        .put("module", "ملفات التشغيل الرئيسية")
                        .put(
                                "description",
                                "يبدأ بالريجريشن بالإعداد المختار، ثم يستكمل الحالات المتأثرة بباقي الأنشطة والضريبة والخصم والجرد. تشغيل طويل، مع فروع المحاضر والخزينة المحفوظة حسب قواعد المشروع.")
                        .put("remote", false));
        result.put(
                new JSONObject()
                        .put("path", SalesListActivityMatrixListener.FILE)
                        .put("label", "استعراض المبيعات والفلاتر — كل الأنشطة تلقائيًا")
                        .put("module", "المبيعات")
                        .put(
                                "description",
                                "يشغّل استعراض المبيعات في خمسة أنشطة وراء بعض. يحتفظ بالضريبة والخصم والجرد المختارين ويجهز فرع تجربة لكل نشاط.")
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
