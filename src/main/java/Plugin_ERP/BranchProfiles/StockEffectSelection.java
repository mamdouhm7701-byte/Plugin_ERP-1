package Plugin_ERP.BranchProfiles;

import Plugin_ERP.Util.VueComponentAccess;
import java.util.Map;
import org.openqa.selenium.WebDriver;

/** Immutable stock-effect choices for the branch created by this business run. */
public final class StockEffectSelection {
    private StockEffectSelection() {}

    public static boolean sales() {
        return selected("business.directSales");
    }

    public static boolean purchases() {
        return selected("business.directPurchases");
    }

    private static boolean selected(String key) {
        String value = System.getProperty(key, "true");
        if (!value.equals("true") && !value.equals("false"))
            throw new IllegalArgumentException(key + " must be true or false");
        return Boolean.parseBoolean(value);
    }

    public static void verify(WebDriver driver) {
        if (System.getProperty("business.directSales") == null
                && System.getProperty("business.directPurchases") == null
                && System.getProperty("business.costPolicy") == null) return;
        var actual =
                (Map<?, ?>)
                        VueComponentAccess.execute(
                                driver,
                                "const b=erpVue.root()?.$store?.getters['app/currentBranch'];return b?{sales:b.immediatelyUpdateItemBalanceOnSales,purchases:b.immediatelyUpdateItemBalanceOnPurch,costPolicy:b.costPricePolicy}:null;");
        verify(actual, sales(), purchases());
        CostPolicySelection.verify(actual.get("costPolicy"));
    }

    public static void verify(Map<?, ?> actual, boolean sales, boolean purchases) {
        if (actual == null
                || !Boolean.valueOf(sales).equals(actual.get("sales"))
                || !Boolean.valueOf(purchases).equals(actual.get("purchases")))
            throw new IllegalStateException(
                    "Branch direct sales/purchases differ from the run selection");
    }
}
