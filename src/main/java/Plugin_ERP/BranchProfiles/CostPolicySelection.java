package Plugin_ERP.BranchProfiles;

import java.util.List;

/** Native branch cost-price policy selected once for a business run. */
public final class CostPolicySelection {
    private CostPolicySelection() {}

    public static String requireValid(String value) {
        if (value == null || !List.of("PricesAverage", "LastPrice").contains(value))
            throw new IllegalArgumentException("Choose PricesAverage or LastPrice");
        return value;
    }

    public static String selected() {
        return requireValid(System.getProperty("business.costPolicy", "PricesAverage"));
    }

    public static List<String> policies() {
        return System.getProperty("business.costPolicy") == null
                ? List.of("PricesAverage", "LastPrice")
                : List.of(selected());
    }

    public static void verify(Object actual) {
        if (System.getProperty("business.costPolicy") != null && !selected().equals(actual))
            throw new IllegalStateException("Branch cost policy differs from the run selection");
    }
}
