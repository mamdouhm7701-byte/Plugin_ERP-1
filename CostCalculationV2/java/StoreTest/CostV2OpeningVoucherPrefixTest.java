package StoreTest;

import org.testng.Assert;
import org.testng.annotations.Test;

/** Local ownership contracts; no browser or external request. */
public final class CostV2OpeningVoucherPrefixTest {
    @Test
    public void costPrefixSurvivesRecoveryAndCleansOnlyOwnedReferences() throws Exception {
        var api = new StoreFixtureApiStub();
        var data = new StoreTestData(api.driver(), "c05c05c0-127", "COST_V2_TEST-");
        var unit = data.unit(1);
        Assert.assertTrue(unit.name().startsWith("COST_V2_TEST-"));
        var resumed = StoreTestData.resume(api.driver(), "c05c05c0-127", "COST_V2_TEST-");
        Assert.assertTrue(resumed.owns(unit, resumed.read(unit)));
        resumed.close();
        Assert.assertTrue(api.records.isEmpty());
    }

    @Test
    public void unrecognizedPrefixIsRejectedBeforeBrowserAccess() {
        Assert.expectThrows(IllegalArgumentException.class,
                () -> new StoreTestData(null, "c05c05c0-128", "UNOWNED-"));
    }
}
