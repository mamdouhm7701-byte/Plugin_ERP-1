package Purches;

import org.testng.Assert;
import org.testng.annotations.Test;

public final class CostV2FixturePrefixTest {
    @Test
    public void customPrefixKeepsOwnershipAndCleanup() {
        var api = new PurchaseFixtureApiStub();
        var data = new PurchaseTestData(api.driver(),"c05c05c0-123","COST_V2_TEST-");
        var unit = data.unit(1);
        Assert.assertTrue(unit.name().startsWith("COST_V2_TEST-"));
        Assert.assertTrue(data.owns(unit,data.read(unit)));
        data.close();
        Assert.assertTrue(api.records.isEmpty());
    }
    @Test
    public void customPrefixCanResumeOwnedJournal() throws Exception {
        var api = new PurchaseFixtureApiStub();
        var original = new PurchaseTestData(api.driver(),"c05c05c0-125","COST_V2_TEST-");
        var unit = original.unit(1);
        var resumed = PurchaseTestData.resume(api.driver(),"c05c05c0-125","COST_V2_TEST-");
        Assert.assertTrue(resumed.owns(unit,resumed.read(unit)));
        resumed.close();
        Assert.assertTrue(api.records.isEmpty());
    }
    @Test
    public void rejectsUnrecognizedPrefixBeforeBrowserAccess() {
        Assert.expectThrows(IllegalArgumentException.class,
                () -> new PurchaseTestData(null,"c05c05c0-124","UNOWNED-"));
    }
}
