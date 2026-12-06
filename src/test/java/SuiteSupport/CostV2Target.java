package SuiteSupport;

import java.nio.file.*;
import java.util.Set;
import org.json.JSONObject;

/** Explicit cost workspace target; preparation evidence never establishes V2 qualification. */
public final class CostV2Target {
    public static final String HISTORICAL_ORIGIN = "http://test.plugin-erp.com:2346";
    public static final String ORDINARY_TEST_ORIGIN = "http://test.plugin-erp.com:15055";

    private CostV2Target() {}

    public static JSONObject configuration() {
        try {
            return validate(
                    new JSONObject(Files.readString(Path.of("CostCalculationV2/target.json"))));
        } catch (java.io.IOException failure) {
            throw new IllegalStateException(
                    "Cost workspace target configuration is unavailable", failure);
        }
    }

    static JSONObject validate(JSONObject target) {
        if (!Set.of("preparation", "verification").contains(target.optString("mode"))
                || !Set.of(HISTORICAL_ORIGIN, ORDINARY_TEST_ORIGIN)
                        .contains(target.optString("origin"))
                || target.optString("authorization").isBlank())
            throw new IllegalArgumentException(
                    "Unrecognized or unauthorized cost workspace target");
        if (target.optBoolean("integrationAuthorized"))
            throw new IllegalArgumentException(
                    "Cost workspace configuration cannot authorize project integration");
        if (target.getString("mode").equals("preparation") && target.optBoolean("v2Qualified"))
            throw new IllegalArgumentException("Preparation target cannot claim V2 qualification");
        if (target.getString("mode").equals("verification")
                && !target.getString("origin").equals(target.optString("verificationTarget")))
            throw new IllegalArgumentException(
                    "Verification requires an explicitly selected verification target");
        return target;
    }

    public static String origin() {
        return configuration().getString("origin");
    }

    /**
     * Report/replay identity follows the same environment selection used by the original BaseTest.
     */
    public static JSONObject executionConfiguration() {
        var target = configuration();
        String actual =
                java.net
                        .URI
                        .create(Plugin_ERP.Util.PropertyReader.getApplicationUrl())
                        .resolve("/")
                        .toString()
                        .replaceAll("/+$", "");
        if (!actual.equals(target.getString("origin"))) {
            target.put("origin", actual)
                    .put("mode", "preparation")
                    .put("v2Qualified", false)
                    .put("authorization", "Original ERP runtime environment/tenant selection");
            target.remove("verificationTarget");
        }
        return target;
    }

    public static boolean preparation() {
        return configuration().getString("mode").equals("preparation");
    }

    public static void requireKnownOrigin(String origin) {
        if (!Set.of(HISTORICAL_ORIGIN, ORDINARY_TEST_ORIGIN).contains(origin))
            throw new IllegalStateException(
                    "Unknown cost recovery origin; original context must be preserved");
    }
}
