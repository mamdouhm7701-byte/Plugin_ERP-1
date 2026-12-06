package Purches;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.*;

/** Tax-policy transition uses the existing reviewed configuration workflow and exact owned identity.
 * Historical repricing is observed, never adopted as an approved oracle. Shared tax rates stay read-only. */
public final class CostV2TaxPolicyStudyTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"owned-tax-policy-history","owned-tax-policy-observed");
    }
    @Test(dataProvider="missing",groups={"cost-v2","owned-tax-policy-history-study"})
    public void observeNativeTaxPolicyChangeAfterTaxablePurchaseThroughVerifiedTransition(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"owned-tax-policy-history",c->{
            String id="CV2-177";c.result.put("caseIds",List.of(id));var values=c.data.itemValues();values.put("isTaxable",true);values.put("itemTax",15);
            values.put("stores",List.of(CostV2OwnedCase.stock(c.data.store(1),0,0)));var item=c.data.fixture("tax-policy-history","Items",values);
            var supplier=new PurchaseFixtureDefinitions(c.data).supplier(true);var source=taxPurchase(c,item,supplier,"10");
            var original=c.data.read(source);c.result.put("taxablePurchaseBeforePolicyChange",original);
            Assert.assertEquals(CostV2OwnedCase.number(original.get("totalTaxes")).compareTo(new BigDecimal("150")),0);
            Assert.assertEquals(CostV2OwnedCase.number(original.get("net")).compareTo(new BigDecimal("1150")),0);
            c.snapshot(item,1,"tax-policy-history-baseline","10","100",id);
            var before=BranchProfileReader.capture(c.driver,Duration.ofSeconds(30));c.ownedProfile().verify(before);
            var page=new BranchSettingsPage(c.driver,before);page.openForm();Assert.assertEquals(page.formValues().get("taxPolicy"),"NetBased");
            try{page.requireEditable(Set.of("taxPolicy"));}
            catch(IllegalStateException disabled){
                c.result.put("nativeTaxPolicyControl","Disabled after taxable purchase history; no Save or forced value assignment");
                Assert.assertTrue(CostV2SourceDocument.differences(original,c.data.read(source)).isEmpty());
                c.snapshot(item,1,"disabled-tax-policy-stock-unchanged","10","100",id);
                observed(c,id,"Native tax-policy field disabled after history. This is interface evidence, not a passed intended prohibition; user permits owned settings changes.");return;
            }
            var requested=new LinkedHashMap<String,Object>(before.fields());requested.put("taxPolicy","PriceIncluded");
            var target=new BranchProfile(c.ownedProfile().name(),BranchSnapshot.from(requested));
            var intent=new JSONObject().put("origin",before.origin()).put("ownedBranchId",before.branchId()).put("field","taxPolicy")
                    .put("before","NetBased").put("requested","PriceIncluded").put("status","NATIVE_TRANSITION_PENDING")
                    .put("originalOwnerProfilePreserved",true);
            Files.writeString(c.output.resolve("branch-setting-intent.json"),intent.toString(2));
            var originalData=c.data;var originalStore=originalData.store(1);var originalAgent=originalData.agent();
            BranchConfigurationWorkflow.apply(new BranchConfigurationPlan(before,target),page);
            try(var scope=BranchProfileScope.bind(target)){
                c.data=new PurchaseTestData(c.driver);
                try{
                    intent.put("status","NATIVE_SAVED_TARGET_AND_UNRELATED_FIELDS_VERIFIED");
                    Files.writeString(c.output.resolve("branch-setting-intent.json"),intent.toString(2));
                    c.result.put("taxPolicyTransition",Map.of("before",before.fields(),"verifiedTarget",target.expected().fields()));
                    c.result.put("historicalPurchaseAfterPolicyChange",c.data.read(source));
                    target.verify(BranchProfileReader.capture(c.driver,Duration.ofSeconds(30)));
                    var following=taxPurchase(c,item,supplier,"5",originalStore,originalAgent);
                    c.result.put("followingTaxablePurchase",c.data.read(following));
                    var itemAfter=c.data.read(item);c.result.put("postTransitionStock",itemAfter);
                    var stock=((List<?>)itemAfter.get("stores")).stream().map(v->(Map<?,?>)v)
                            .filter(v->originalStore.id().equals(v.get("storeId"))).findFirst().orElseThrow();
                    Assert.assertEquals(CostV2OwnedCase.number(stock.get("currentBalance")),new java.math.BigDecimal("15"));
                }finally{c.data.close();}
                var after=BranchProfileReader.capture(c.driver,Duration.ofSeconds(30));
                BranchConfigurationWorkflow.apply(new BranchConfigurationPlan(after,new BranchProfile(target.name(),before)),
                        new BranchSettingsPage(c.driver,after));
            }finally{c.data=originalData;}
            observed(c,id,"Native tax-policy transition and future taxable purchase observed. Historical reversal/repricing versus future-only application requires an independent rule; actual inventory cost is not an expected value.");
        });
    }
    @SuppressWarnings("unchecked")
    private static PurchaseTestData.Record taxPurchase(CostV2OwnedCase c,PurchaseTestData.Record item,PurchaseTestData.Record supplier,String quantity)throws Exception{
        return taxPurchase(c,item,supplier,quantity,c.data.store(1),c.data.agent());
    }
    @SuppressWarnings("unchecked")
    private static PurchaseTestData.Record taxPurchase(CostV2OwnedCase c,PurchaseTestData.Record item,
            PurchaseTestData.Record supplier,String quantity,PurchaseTestData.Record store,PurchaseTestData.Record agent)throws Exception{
        String marker="QA-PU-policy-tax-"+UUID.randomUUID().toString().substring(0,12);
        var page=new PurchaseModulePage(c.driver);page.puOpen("purch-invoice/new");page.puFormReady();
        var profile=TestSupport.SalesTaxProfile.capture(c.driver);
        if(profile.rates().size()!=1||profile.rates().getFirst().compareTo(new BigDecimal("15"))!=0)
            throw new org.testng.SkipException("Tax history requires existing single15% rate; no shared rate changes");
        page.puAwaitOwnedLookups(store.id(),supplier.id(),agent.id());page.puCapture(marker,store.id(),item.id(),"Purchases");
        page.puChoose("المخزن",store.name());page.puChoose("نوع السداد","آجل");page.puChoose("المورد",supplier.name());page.puChoose("مندوب",agent.name());
        page.puNotes(marker);page.puAddPicker(item.name());page.puQuantity(item.name(),quantity);page.puSetLine(item.name(),"سعر الشراء","100");
        try{page.puSave(false);page.puWaitSaveOutcome();page.puSettled();}
        finally{
            c.data.rememberAttempts(page.puAttempts(),page.puSaves(),marker);
            for(var saved:page.puSaves())c.data.track("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
        }
        Assert.assertEquals(page.puSaves().size(),1,page.puSaveErrors());var saved=page.puSaves().getFirst();page.puDismiss();
        return new PurchaseTestData.Record("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
    }
    private static void observed(CostV2OwnedCase c,String id,String reason)throws Exception{
        c.steps.add(new LinkedHashMap<>(Map.of("phase","owned-tax-policy-observed","caseIds",List.of(id),"numericalStatus","Observed","status","Blocked","reason",reason)));c.persist();
    }
}
