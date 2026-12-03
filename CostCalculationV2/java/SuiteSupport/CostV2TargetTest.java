package SuiteSupport;

import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class CostV2TargetTest {
    private JSONObject preparation(){return new JSONObject().put("mode","preparation")
            .put("origin",CostV2Target.ORDINARY_TEST_ORIGIN).put("authorization","User preparation instruction")
            .put("v2Qualified",false).put("integrationAuthorized",false);}
    @Test public void ordinaryPreparationDoesNotBorrowHistoricalVersionEvidence()throws Exception {
        Assert.assertEquals(CostV2Target.validate(preparation()).getString("origin"),CostV2Target.ORDINARY_TEST_ORIGIN);
        Assert.assertEquals(CostV2Target.validate(preparation().put("origin",CostV2Target.HISTORICAL_ORIGIN)).getString("origin"),CostV2Target.HISTORICAL_ORIGIN);
        Assert.assertTrue(CostV2Target.preparation());
        Assert.assertFalse(CostV2Target.configuration().getBoolean("v2Qualified"));
        CostCalculationV2.CostV2Session.requireVersion();
        var target=preparation().put("v2Qualified",true);
        Assert.expectThrows(IllegalArgumentException.class,()->CostV2Target.validate(target));
    }
    @Test public void unknownOriginAndImplicitIntegrationAreRejected() {
        Assert.expectThrows(IllegalArgumentException.class,()->CostV2Target.validate(preparation().put("origin","https://unrelated.example")));
        Assert.expectThrows(IllegalArgumentException.class,()->CostV2Target.validate(preparation().put("integrationAuthorized",true)));
        Assert.expectThrows(IllegalArgumentException.class,()->CostV2Target.validate(preparation().put("mode","verification")));
        Assert.expectThrows(IllegalStateException.class,()->CostV2Target.requireKnownOrigin("https://unrelated.example"));
        CostV2Target.requireKnownOrigin(CostV2Target.HISTORICAL_ORIGIN);
    }
}
