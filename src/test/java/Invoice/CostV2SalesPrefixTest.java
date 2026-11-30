package Invoice;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class CostV2SalesPrefixTest {
    @Test
    public void resumesAndCleansCustomPrefix() throws Exception {
        var api=new SalesFixtureApiStub();
        var data=new SalesTestData(api.driver(),"c05c05c0-126","sales","COST_V2_TEST-");
        var unit=data.unit(1);
        Assert.assertTrue(unit.name().startsWith("COST_V2_TEST-"));
        var restored=SalesTestData.resume(api.driver(),"c05c05c0-126","sales","COST_V2_TEST-");
        Assert.assertTrue(restored.owns(unit,restored.read(unit)));
        restored.close();
        Assert.assertTrue(api.records.isEmpty());
    }
}
