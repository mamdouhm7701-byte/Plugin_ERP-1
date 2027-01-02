/* شرح الملف: يحوّل اختيارات الشاشة إلى مدخلات GitHub المعروفة، بدون إرسال رابط ERP المحلي أو اسم المستخدم أو كلمة السر. */
package SuiteSupport;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;

record DesktopGitHubRequest(
        String repository,
        String branch,
        String runner,
        String suitePath,
        DesktopRunDraft draft,
        boolean sendMail,
        boolean recordVideo,
        boolean retainTestData) {
    DesktopGitHubRequest(
            String repository,
            String branch,
            String runner,
            String suitePath,
            DesktopRunDraft draft,
            boolean sendMail,
            boolean recordVideo) {
        this(repository, branch, runner, suitePath, draft, sendMail, recordVideo, false);
    }

    DesktopGitHubRequest(
            String repository,
            String branch,
            String runner,
            String suitePath,
            DesktopRunDraft draft) {
        this(repository, branch, runner, suitePath, draft, false, false);
    }

    DesktopGitHubRequest {
        repository = repository.strip();
        branch = branch.strip();
        if (!validRepository(repository))
            throw new IllegalArgumentException("اكتب المستودع بالشكل owner/repository");
        if (branch.isBlank()
                || branch.startsWith("-")
                || branch.contains("..")
                || branch.matches(".*[\\s~^:?*\\[\\\\].*")
                || branch.endsWith(".lock"))
            throw new IllegalArgumentException("اكتب اسم فرع GitHub صالح");
        if (!Set.of("hosted", "self-hosted").contains(runner))
            throw new IllegalArgumentException("اختار نوع جهاز GitHub");
        if (draft.workers() < 3)
            throw new IllegalArgumentException("GitHub بيقبل من ٣ إلى ٦ متصفحات");
        if (!supported(suitePath))
            throw new IllegalArgumentException(
                    "الحزمة دي متاحة محليًا فقط؛ اختار حزمة رئيسية أو شاشة من الأقسام لـGitHub");
        if (hesbaTenant(draft.tenant())
                && (!draft.tenant().equalsIgnoreCase(hesbaTarget(draft.environment()))
                        || costSuite(suitePath)
                        || SprintMatrixListener.isSprint(suitePath)))
            throw new IllegalArgumentException("راجع بيئة حسبة والحزمة المختارة قبل التشغيل.");
    }

    static String hesbaTarget(String environment) {
        return "Test".equals(environment) ? "HesbaTestURL" : "Hesba";
    }

    static boolean hesbaTenant(String tenant) {
        return "HesbaTestURL".equalsIgnoreCase(tenant) || "Hesba".equalsIgnoreCase(tenant);
    }

    boolean hesba() {
        return hesbaTenant(draft.tenant());
    }

    static boolean supported(String path) {
        if (path.contains("|")) {
            var catalog = SuiteOrganization.entries(java.nio.file.Path.of(""));
            return Arrays.stream(path.split("\\|", -1))
                    .allMatch(
                            part ->
                                    TestSupport.RunCleanupPolicy.combinableScreen(part)
                                            && catalog.containsKey(part)
                                            && !catalog.get(part).optBoolean("studioHidden"));
        }
        if (costSuite(path)) return true;
        if (SprintMatrixListener.isSprint(path))
            return SprintMatrixListener.entries(java.nio.file.Path.of("")).stream()
                    .anyMatch(entry -> entry.path().equals(path));
        if (StudioHrRun.isHr(path))
            return StudioHrRun.entries(java.nio.file.Path.of("")).stream()
                    .anyMatch(entry -> entry.path().equals(path));
        if (path.contains("/reviews/")) return false;
        return Set.of(
                                "suites/levels/smoke-testng.xml",
                                "suites/levels/sanity-testng.xml",
                                "suites/levels/e2e-testng.xml",
                                "suites/levels/regression-testng.xml")
                        .contains(path)
                || (path.startsWith("suites/modules/") || path.startsWith("suites/business/"))
                        && path.endsWith("-testng.xml")
                        && !path.contains("..")
                        && !path.contains("|")
                        && !path.contains("\\");
    }

    static boolean costSuite(String path) {
        return "CostCalculationV2/suites/01-purchases-testng.xml".equals(path)
                || "CostCalculationV2/suites/02-sales-returns-testng.xml".equals(path);
    }

    static boolean validRepository(String value) {
        return value.matches("[A-Za-z0-9][A-Za-z0-9-]*/[A-Za-z0-9_.-]+")
                && !Set.of(".", "..").contains(value.substring(value.indexOf('/') + 1));
    }

    JSONObject payload() {
        var business = draft.business();
        String suite =
                switch (suitePath) {
                    case "suites/levels/smoke-testng.xml" -> "Smoke";
                    case "suites/levels/sanity-testng.xml" -> "Sanity";
                    case "suites/levels/e2e-testng.xml" -> "E2E";
                    case "suites/levels/regression-testng.xml" -> "Regression";
                    default -> "Custom XML";
                };
        var inputs =
                new JSONObject()
                        .put("suite", suite)
                        .put("xml_path", suite.equals("Custom XML") ? suitePath : "")
                        .put("environment", draft.environment())
                        .put("tenant", draft.tenant())
                        .put("activity", business.activity().name())
                        .put("tax", business.tax().name())
                        .put("discount", business.discount().name())
                        .put("stocktaking", business.stocktaking().name())
                        .put("additional_tax", business.additionalTax())
                        .put("direct_sales", business.directSales())
                        .put("direct_purchases", business.directPurchases())
                        .put("cost_policy", business.costPolicy())
                        .put("browsers", Integer.toString(draft.workers()))
                        .put("runner", runner);
        // Plugin remains the default on branches that predate the product input.
        if (hesba()) inputs.put("product", "Hesba");
        if (sendMail) inputs.put("send_mail", true);
        if (retainTestData) inputs.put("retain_test_data", true);
        if (recordVideo) inputs.put("record_video", true);
        return new JSONObject().put("ref", branch).put("inputs", inputs);
    }

    static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
