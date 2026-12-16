/* شرح الملف: يراجع حدود تغيير إعدادات فرع التجربة: يقبل العلمين المحددين فقط، ويرفض القيم الناقصة، ويثبت إعادة كل إعداد لقيمته الأصلية حتى لو لم يكتمل التغيير. لا يفتح البرنامج ولا يغير بياناته. */
package TestSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class OwnedBranchOptionsTest {
    @Test
    public void opaqueNumericDefaultsCanBeRestoredButCannotBeRequestedAsNamedPolicies() {
        var original = Map.of("negativeItemBalancePolicy", 0L);
        var desired = Map.of("negativeItemBalancePolicy", "Error");
        Assert.assertEquals(
                OwnedBranchOptions.restoration(desired, original, desired),
                Map.of("negativeItemBalancePolicy", 0));
        Assert.assertEquals(
                OwnedBranchOptions.restoration(original, original, desired),
                Map.of("negativeItemBalancePolicy", 0));
        Assert.expectThrows(
                IllegalArgumentException.class, () -> OwnedBranchOptions.validated(original));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> OwnedBranchOptions.storedOptions(Map.of("negativeItemBalancePolicy", 2)));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> OwnedBranchOptions.storedOptions(Map.of("allowBypassCreditLimit", 0)));
    }

    @Test
    public void salesPoliciesRetainTheirTypesAndRejectUnsupportedOrMissingValues() {
        var desired =
                Map.<String, Object>of(
                        "minSalesPricePolicy",
                        "Error",
                        "negativeItemBalancePolicy",
                        "None",
                        "allowBypassCreditLimit",
                        false,
                        "isItemTransactionLineDuplicate",
                        true);
        Assert.assertEquals(OwnedBranchOptions.validated(desired), desired);
        for (var invalid :
                List.of(
                        Map.of("minSalesPricePolicy", true),
                        Map.of("negativeItemBalancePolicy", "error"),
                        Map.of("allowBypassCreditLimit", "false"),
                        Map.of("sellingBelowCost", "Error")))
            Assert.expectThrows(
                    IllegalArgumentException.class, () -> OwnedBranchOptions.validated(invalid));
        Assert.expectThrows(
                IllegalStateException.class,
                () ->
                        OwnedBranchOptions.restoration(
                                Map.of("minSalesPricePolicy", "Warning"),
                                Map.of("minSalesPricePolicy", "None"),
                                Map.of("minSalesPricePolicy", "Error")));
        Assert.assertEquals(
                OwnedBranchOptions.restoration(
                        Map.of("minSalesPricePolicy", "Error"),
                        Map.of("minSalesPricePolicy", "Warning"),
                        Map.of("minSalesPricePolicy", "Error")),
                Map.of("minSalesPricePolicy", "Warning"));
    }

    @Test
    public void acceptsOnlyExplicitSupportedFlagsAndKeepsAnImmutableSnapshot() {
        Assert.assertEquals(
                OwnedBranchOptions.validated(Map.of("enableStorageTransferAcceptance", true)),
                Map.of("enableStorageTransferAcceptance", true));
        Assert.assertEquals(
                OwnedBranchOptions.validated(Map.of("enableBlockSystem", true)),
                Map.of("enableBlockSystem", true));
        var input = new HashMap<>(Map.of("enableCostCenters", true));
        var snapshot = OwnedBranchOptions.validated(input);
        input.put("enableCostCenters", false);
        Assert.assertEquals(snapshot, Map.of("enableCostCenters", true));
        Assert.expectThrows(
                UnsupportedOperationException.class,
                () -> snapshot.put("enableCostCenters", false));
        for (var invalid :
                List.of(
                        Map.<String, Boolean>of(),
                        Map.of("isMaster", true),
                        Map.of("enableCostCenters", true, "unrelated", false)))
            Assert.expectThrows(
                    IllegalArgumentException.class, () -> OwnedBranchOptions.validated(invalid));
        var missing = new HashMap<String, Boolean>();
        missing.put("enableLoyaltyPointsSystem", null);
        Assert.expectThrows(
                IllegalArgumentException.class, () -> OwnedBranchOptions.validated(missing));
    }

    @Test
    public void restoresBothOriginalStatesAfterFullOrPartialOptionChanges() {
        var original = Map.of("enableCostCenters", false, "enableLoyaltyPointsSystem", true);
        var desired = Map.of("enableCostCenters", true, "enableLoyaltyPointsSystem", false);
        for (var current :
                List.of(
                        original,
                        desired,
                        Map.of("enableCostCenters", true, "enableLoyaltyPointsSystem", true),
                        Map.of("enableCostCenters", false, "enableLoyaltyPointsSystem", false)))
            Assert.assertEquals(
                    OwnedBranchOptions.restoration(current, original, desired), original);
    }

    @Test
    public void refusesIncompleteOrUnrelatedRestorationScope() {
        var one = Map.of("enableCostCenters", true);
        var two = Map.of("enableCostCenters", false, "enableLoyaltyPointsSystem", false);
        Assert.expectThrows(
                IllegalStateException.class, () -> OwnedBranchOptions.restoration(one, two, one));
        Assert.expectThrows(
                IllegalStateException.class, () -> OwnedBranchOptions.restoration(two, one, one));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> OwnedBranchOptions.restoration(Map.of("isMaster", false), one, one));
    }
}
