package SuiteSupport;

import java.nio.file.*;
import java.util.*;
import org.json.JSONArray;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Local guards against replaying completed cost contexts or launching unrelated suites. */
public final class CostV2OpeningSelectionTest {
    @Test public void advancedStudioScopeExcludesCompletedAndUnrelatedContexts() throws Exception {
        var suites=plan();
        var names=CostV2OpeningSelection.apply(suites,new JSONArray(List.of("paired","backdated-voucher")));
        Assert.assertEquals(names.size(),2);
        var tests=suites.getFirst().getTests();
        Assert.assertEquals(tests.size(),2);
        Assert.assertEquals(tests.stream().map(t -> t.getLocalParameters().get("openingPath")).collect(java.util.stream.Collectors.toSet()),
                Set.of("paired","backdated-voucher"));
        tests.forEach(t -> Assert.assertEquals(t.getXmlClasses().getFirst().getName(),"Purches.CostV2OpeningBalanceLifecycle"));
    }

    @Test public void invalidScopeRejectsWithoutPartiallyChangingPlan() throws Exception {
        for(var scope:List.of(new JSONArray(),new JSONArray(List.of("unknown")),new JSONArray(List.of("paired","paired")))) {
            var suites=plan();int original=suites.getFirst().getTests().size();
            Assert.expectThrows(IllegalArgumentException.class,() -> CostV2OpeningSelection.apply(suites,scope));
            Assert.assertEquals(suites.getFirst().getTests().size(),original);
        }
    }

    @Test public void scopeCannotBeAppliedToAnotherSuite() {
        String before=System.getProperty(CostV2OpeningSelection.PROPERTY);
        try {
            System.setProperty(CostV2OpeningSelection.PROPERTY,"paired,backdated-voucher");
            Assert.expectThrows(IllegalArgumentException.class,() -> CostV2OpeningSelection.requested("XML:other.xml"));
            Assert.assertEquals(CostV2OpeningSelection.requested(RunCodeFingerprint.COST_V2_LEVEL).toList(),
                    List.of("paired","backdated-voucher"));
        } finally {
            if(before==null)System.clearProperty(CostV2OpeningSelection.PROPERTY);
            else System.setProperty(CostV2OpeningSelection.PROPERTY,before);
        }
    }

    private List<org.testng.xml.XmlSuite> plan() throws Exception {
        return XmlSuiteCatalog.plan(Path.of(""),"suites/features/cost-stock-v2-testng.xml",3,
                Files.createTempDirectory("cost-v2-opening-scope-"));
    }

    @Test public void exactContextSelectsOnlyOneStocktakingPolicy() throws Exception {
        var suites=plan();
        String name="Stocktaking reconciliation - Last Price";
        Assert.assertEquals(CostV2OpeningSelection.apply(suites,new JSONArray(List.of(name)),true),List.of(name));
        var tests=suites.getFirst().getTests();
        Assert.assertEquals(tests.size(),1);
        Assert.assertEquals(tests.getFirst().getLocalParameters().get("costPolicy"),"LastPrice");
        Assert.assertEquals(tests.getFirst().getXmlClasses().getFirst().getIncludedMethods().getFirst().getName(),"countAndReconcile");
    }
}
