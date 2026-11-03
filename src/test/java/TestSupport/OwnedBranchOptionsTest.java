/* شرح الملف: يراجع حدود تغيير إعدادات فرع التجربة: يقبل العلمين المحددين فقط، ويرفض القيم الناقصة، ويثبت إعادة كل إعداد لقيمته الأصلية حتى لو لم يكتمل التغيير. لا يفتح البرنامج ولا يغير بياناته. */
package TestSupport;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.*;

public final class OwnedBranchOptionsTest {
    @Test
    public void acceptsOnlyExplicitSupportedFlagsAndKeepsAnImmutableSnapshot() {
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
