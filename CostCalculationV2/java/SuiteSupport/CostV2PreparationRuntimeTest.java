package SuiteSupport;

import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Offline runtime boundaries: no application session, private configuration read or business writes. */
public final class CostV2PreparationRuntimeTest {
    @Test public void explicitCatalogMethodAndPolicyAreRequired(){
        var catalog=new JSONObject().put("entries",new JSONArray().put(new JSONObject().put("methods",new JSONArray()
                .put("Purches.CostV2NegativeCasesTest#negativeSaleAndReturnUseTheKnownDayCost"))));
        CostV2PreparationRuntime.validateSelection(catalog,"Purches.CostV2NegativeCasesTest","negativeSaleAndReturnUseTheKnownDayCost","LastPrice");
        Assert.expectThrows(IllegalArgumentException.class,()->CostV2PreparationRuntime.validateSelection(catalog,"Invoice.SalesTest","save","LastPrice"));
        Assert.expectThrows(IllegalArgumentException.class,()->CostV2PreparationRuntime.validateSelection(catalog,"Purches.CostV2NegativeCasesTest","unknown","LastPrice"));
        Assert.expectThrows(IllegalArgumentException.class,()->CostV2PreparationRuntime.validateSelection(catalog,"Purches.CostV2NegativeCasesTest","negativeSaleAndReturnUseTheKnownDayCost","Legacy"));
    }
    @Test public void onlyDedicatedRuntimeChildrenAreAccepted()throws Exception{
        Path source=Files.createTempDirectory("cost-runtime-boundary-").toAbsolutePath();
        var marker=new JSONObject().put("purpose","COST_V2_ISOLATED_PREPARATION");
        CostV2PreparationRuntime.validateLocation(source,source.resolve("target/cost-v2-isolated-runtime/new-owned-run"),marker);
        for(Path invalid:List.of(source,source.resolve("target"),source.resolve("target/cost-v2-isolated-runtime")))
            Assert.expectThrows(IllegalArgumentException.class,()->CostV2PreparationRuntime.validateLocation(source,invalid,marker));
        Assert.expectThrows(IllegalArgumentException.class,()->CostV2PreparationRuntime.validateLocation(source,
                source.resolve("target/cost-v2-isolated-runtime/new-owned-run"),new JSONObject()));
    }
    @Test public void policyAndVariantFilteringCannotExpandTheSelection(){
        var rows=List.of(new Object[]{"PricesAverage","CV2-042"},new Object[]{"LastPrice","CV2-042"},new Object[]{"LastPrice","CV2-104"});
        var selected=CostV2PreparationRuntime.filter(rows.iterator(),"LastPrice","CV2-042");
        Assert.assertTrue(selected.hasNext());Assert.assertEquals(selected.next(),new Object[]{"LastPrice","CV2-042"});Assert.assertFalse(selected.hasNext());
        Assert.assertFalse(CostV2PreparationRuntime.filter(rows.iterator(),"LastPrice","CV2-999").hasNext());
    }
}
