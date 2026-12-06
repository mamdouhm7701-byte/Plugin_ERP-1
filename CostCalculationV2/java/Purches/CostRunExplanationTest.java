package Purches;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class CostRunExplanationTest {
    @Test public void eachInvocationExplainsTheRealTaxAndRetainsSelectedDiscount(){
        for(var discount:DiscountLevel.values())for(var tax:TaxPolicy.values()){
            var branch=new BranchSnapshot("http://owned.test","branch",ActivityType.PUBLIC,discount,TaxPolicy.NET_BASED,StocktakingMethod.PERIODIC);
            var values=CostRunExplanation.values(branch,tax,"LastPrice",false,true);
            Assert.assertEquals(values.get("طريقة الضريبة في هذه التجربة"),CostRunExplanation.tax(tax));
            Assert.assertEquals(values.get("طريقة الخصم"),discount==DiscountLevel.ITEMS?"خصم على كل صنف":"خصم على الفاتورة");
            Assert.assertEquals(values.get("نسبة الضريبة"),"15٪");
            Assert.assertTrue(values.get("نطاق رحلة الشراء").contains("الثلاثة"));
            Assert.assertFalse(values.values().stream().anyMatch(v->v.matches("(?s).*[A-Za-z].*")));
        }
    }
    @Test public void journeyRetainsAllThreeTaxPoliciesButSeparatesTheCasesPerInvocation(){
        var rows=new CostV2PurchaseLifecycle().configurations();Assert.assertEquals(rows.length,12);
        Assert.assertEquals(Arrays.stream(rows).map(r->r[1]).collect(java.util.stream.Collectors.toSet()),Set.of(TaxPolicy.values()));
        var direct=CostRunExplanation.planned(TaxPolicy.NET_BASED,true,true,false);
        Assert.assertTrue(direct.containsAll(Set.of(1,160,162)));Assert.assertFalse(direct.contains(8));
        Assert.assertFalse(direct.contains(165));Assert.assertFalse(direct.contains(170));
        var receipt=CostRunExplanation.planned(TaxPolicy.ITEM_BASED,false,true,true);
        Assert.assertEquals(receipt,Set.of(8,80,82));
        String html=Plugin_ERP.Util.Allur.ScenarioCaseDescriptions.scopedCostHtml(
                "Purches.CostV2PurchaseLifecycle","createEditItemsDatesAndDelete",receipt);
        Assert.assertTrue(html.contains("الحالة 8 —"));Assert.assertFalse(html.contains("الحالة 1 —"));
        Assert.assertFalse(html.contains("الحالة 160"));Assert.assertFalse(html.contains("الحالة 165"));
    }
}
