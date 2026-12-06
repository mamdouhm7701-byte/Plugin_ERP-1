package Purches;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.util.*;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.openqa.selenium.*;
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
            Assert.assertTrue(values.get("نطاق رحلة الشراء").contains("المختارة في الاستوديو"));
            Assert.assertFalse(values.values().stream().anyMatch(v->v.matches("(?s).*[A-Za-z].*")));
        }
    }
    @Test public void journeyUsesTheSelectedTaxPolicyAndKeepsAllThreeAvailableInSeparateRuns(){
        for(var tax:TaxPolicy.values()){
            var branch=new BranchSnapshot("http://owned.test","branch",ActivityType.PUBLIC,DiscountLevel.TRANSACTION,tax,StocktakingMethod.PERIODIC);
            try(var scope=BranchProfileScope.bind(new BranchProfile("selected-cost-policy",branch))){
                var rows=new CostV2PurchaseLifecycle().configurations();Assert.assertEquals(rows.length,4);
                Assert.assertEquals(Arrays.stream(rows).map(r->r[1]).collect(java.util.stream.Collectors.toSet()),Set.of(tax));
                Assert.assertEquals(Arrays.stream(rows).map(r->r[0]).collect(java.util.stream.Collectors.toSet()),Set.of("PricesAverage","LastPrice"));
                Assert.assertEquals(Arrays.stream(rows).map(r->r[2]).collect(java.util.stream.Collectors.toSet()),Set.of(true,false));
            }
        }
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
    @Test public void staleCrossPolicyConfigurationCannotSwitchTheStudioSelection(){
        var rows=CostV2PurchaseLifecycle.configurations(TaxPolicy.ITEM_BASED,"PricesAverage:ITEM_BASED:false");
        Assert.assertEquals(rows.length,1);Assert.assertEquals(rows[0][1],TaxPolicy.ITEM_BASED);
        Assert.expectThrows(IllegalArgumentException.class,()->CostV2PurchaseLifecycle.configurations(TaxPolicy.NET_BASED,"PricesAverage:ITEM_BASED:false"));
        Assert.expectThrows(IllegalArgumentException.class,()->CostV2PurchaseLifecycle.configurations(TaxPolicy.NET_BASED,"PricesAverage:NET_BASED:false,LastPrice:PRICE_INCLUDED:true"));
    }
    @Test public void ordinaryCostCasesRetainTheSelectedActivityDiscountTaxAndStocktaking(){
        var branch=new BranchSnapshot("http://owned.test","branch",ActivityType.CONSTRUCTION,DiscountLevel.ITEMS,TaxPolicy.PRICE_INCLUDED,StocktakingMethod.CONTINUOUS);
        try(var scope=BranchProfileScope.bind(new BranchProfile("selected-business-policy",branch))){
            var request=CostV2OwnedCase.businessRequest(CostScenarioSettings.selected().taxPolicy(),CostScenarioSettings.selected().discountLevel());
            Assert.assertEquals(request.activity(),branch.activityType());
            Assert.assertEquals(request.discount(),branch.discountLevel());
            Assert.assertEquals(request.tax(),branch.taxPolicy());
            Assert.assertEquals(request.stocktaking(),branch.stocktakingMethod());
        }
    }
    private static WebDriver dateDriver(int appearsAfter){
        var reads=new AtomicInteger();
        var value=(WebElement)Proxy.newProxyInstance(CostRunExplanationTest.class.getClassLoader(),new Class<?>[]{WebElement.class},
                (proxy,method,args)->method.getName().equals("getText")?"2026-12-06":null);
        var group=(WebElement)Proxy.newProxyInstance(CostRunExplanationTest.class.getClassLoader(),new Class<?>[]{WebElement.class},
                (proxy,method,args)->switch(method.getName()){
                    case "isDisplayed"->true;
                    case "getDomAttribute"->"date";
                    case "findElement"->value;
                    case "click"->throw new AssertionError("Readiness must not click or change the date");
                    default->null;
                });
        return (WebDriver)Proxy.newProxyInstance(CostRunExplanationTest.class.getClassLoader(),new Class<?>[]{WebDriver.class},
                (proxy,method,args)->switch(method.getName()){
                    case "findElements"->reads.incrementAndGet()>appearsAfter?List.of(group):List.of();
                    case "toString"->"offline-datepicker";
                    default->null;
                });
    }
    @Test public void editDateWaitsForItsNativeFieldButDoesNotInventAnUnavailableControl(){
        Assert.assertTrue(CostV2PurchaseLifecycle.awaitDateField(dateDriver(1),Duration.ofSeconds(2)));
        Assert.assertFalse(CostV2PurchaseLifecycle.awaitDateField(dateDriver(Integer.MAX_VALUE),Duration.ofMillis(1)));
    }
}
