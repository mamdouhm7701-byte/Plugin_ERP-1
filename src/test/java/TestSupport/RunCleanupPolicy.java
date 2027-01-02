/* شرح الملف: سياسة تنضيف بيانات التجربة محليًا وعلى GitHub. الافتراضي هو التنضيف. */
package TestSupport;

import org.json.JSONObject;

public final class RunCleanupPolicy {
    public static final String ENABLED = "fixture.cleanup.enabled";
    public static final String LEVEL = "erp.run.level";

    private RunCleanupPolicy() {}

    public static void install(JSONObject request) {
        String level = request.optString("level");
        System.setProperty(LEVEL, level);
        boolean requested =
                !request.has("cleanUpTestData") || request.optBoolean("cleanUpTestData", true);
        System.setProperty(ENABLED, Boolean.toString(!allowsRetention(level) || requested));
    }

    private static boolean allowsRetention(String level) {
        if (level == null) return false;
        String path = level.startsWith("XML:") ? level.substring(4) : level;
        if (path.contains("|"))
            return java.util.Arrays.stream(path.split("\\|", -1))
                    .allMatch(RunCleanupPolicy::combinableScreen);
        if (smoke(level)
                || "Sanity".equals(level)
                || "E2E".equals(level)
                || "Business checks".equals(level)
                || "Regression".equals(level)) return true;
        return path.equals("suites/features/cost-stock-v2-testng.xml")
                || path.equals("reports-regression-testng.xml")
                || path.matches("suites/report-smoke/[a-z]+-testng[.]xml")
                || path.matches("suites/sprints/[a-z0-9-]+-testng[.]xml")
                || path.matches("CostCalculationV2/suites/[a-z0-9-]+-testng[.]xml")
                || path.matches(
                        "additional/internal/reviews/hr/hr-(regression|review|e2e)-testng[.]xml")
                || path.matches(
                        "suites/(business|modules|hr)/([a-zA-Z0-9_-]+/)*[a-zA-Z0-9_-]+-testng[.]xml")
                || path.equals("suites/levels/regression-testng.xml")
                || path.equals("regression-testng.xml")
                || path.equals("suites/levels/sanity-testng.xml")
                || path.equals("sanity-testng.xml")
                || path.equals("suites/levels/e2e-testng.xml")
                || path.equals("e2e-testng.xml");
    }

    public static boolean combinableScreen(String path) {
        return !path.contains("/reviews/")
                && path.matches(
                        "suites/(business|modules)/([a-zA-Z0-9_-]+/)*[a-zA-Z0-9_-]+-testng[.]xml");
    }

    public static boolean smoke(String level) {
        if (level == null || level.isBlank() || level.contains("|")) return false;
        if ("Smoke".equals(level)) return true;
        String path = level.startsWith("XML:") ? level.substring(4) : level;
        return path.equals("suites/levels/smoke-testng.xml")
                || path.equals("smoke-testng.xml")
                || path.endsWith("/smoke-testng.xml");
    }

    public static boolean cleanupEnabled() {
        if (!allowsRetention(System.getProperty(LEVEL, ""))) return true;
        return !"false".equalsIgnoreCase(System.getProperty(ENABLED, "true"));
    }

    public static boolean retainOwnedFixtures() {
        return !cleanupEnabled();
    }
}
