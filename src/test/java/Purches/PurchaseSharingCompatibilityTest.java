package Purches;

import Plugin_ERP.Util.FixtureSharingSettings;

import org.testng.Assert;
import org.testng.annotations.*;

import java.util.*;

/** MIN-PERF-D1: exercise the unchanged purchase resolver, not a substitute implementation. */
public final class PurchaseSharingCompatibilityTest {
    @DataProvider
    public Object[][] settings() {
        return new Object[][] {
            {null, null, false},
            {null, "class", true},
            {"class", null, true},
            {"class", "case", false},
            {"case", "class", false}
        };
    }

    @Test(dataProvider = "settings")
    public void salesSwitchCannotAlterPurchases(String general, String purchase, boolean expected) {
        var keys =
                List.of(
                        "fixture.dataset.scope",
                        "fixture.purchase.browse.scope",
                        FixtureSharingSettings.SALES);
        var previous = new HashMap<String, String>();
        keys.forEach(key -> previous.put(key, System.getProperty(key)));
        try {
            set(keys.get(0), general);
            set(keys.get(1), purchase);
            for (String sales :
                    Arrays.asList(null, "case", "class", FixtureSharingSettings.MEASURED)) {
                set(FixtureSharingSettings.SALES, sales);
                Assert.assertEquals(PurchaseTestData.usesClassBrowsePair(), expected);
                var snapshot = (Map<?, ?>) FixtureSharingSettings.snapshot().get("purchaseBrowse");
                Assert.assertEquals(snapshot.get("scope"), expected ? "class" : "case");
                Assert.assertEquals(System.getProperty(keys.get(0)), general);
                Assert.assertEquals(System.getProperty(keys.get(1)), purchase);
            }
        } finally {
            previous.forEach(PurchaseSharingCompatibilityTest::set);
        }
    }

    private static void set(String key, String value) {
        if (value == null) System.clearProperty(key);
        else System.setProperty(key, value);
    }
}
