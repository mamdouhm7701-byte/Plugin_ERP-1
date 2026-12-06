package Purches;

import Plugin_ERP.BranchProfiles.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.*;

/** Only the freshly owned branch is edited. Cost policy is outside the immutable six-field profile. */
public final class CostV2BranchPolicyStudyTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] purchaseSetting()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"branch-direct-purchase-history","branch-direct-purchase-observed");
    }
    @Test(dataProvider="purchaseSetting",groups={"cost-v2","owned-branch-purchase-setting-study"})
    public void observeNativeDirectPurchaseSettingAfterOwnedHistoryWithoutForcingLockedControl(String policy)throws Exception{
        if(System.getProperty("business.directPurchases")!=null)throw new org.testng.SkipException("Not applicable: this historical mode-change study conflicts with the immutable Studio-selected purchase mode; no branch change attempted");
        CostV2OwnedCase.run(this,policy,"branch-direct-purchase-history",c->{
            String id="CV2-157";c.result.put("caseIds",List.of(id));var item=c.item("direct-setting-history",0,0);
            var purchases=new CostV2PurchaseGaps(c);var day=LocalDate.now(ZoneId.of("Africa/Cairo"));
            var first=purchases.create(item,"10","20",day);var before=c.data.read(first);
            c.snapshot(item,1,"before-direct-setting-change","10","20",id);
            var identity=BranchProfileReader.capture(c.driver,Duration.ofSeconds(30));
            if(!identity.branchId().equals(c.result.get("ownedBranchId")))throw new IllegalStateException("Refuse non-owned branch setting change");
            var page=new BranchSettingsPage(c.driver,identity);page.openForm();page.requireEditable(Set.of("costPricePolicy"));
            var controls=c.driver.findElements(org.openqa.selenium.By.xpath("//label[@for='immediatelyUpdateItemBalanceOnPurch']/parent::div//input[@type='checkbox']"))
                    .stream().filter(e->e.isDisplayed()||e.getDomProperty("type").equals("checkbox")).toList();
            if(controls.size()!=1)throw new org.testng.SkipException("Native direct-purchase setting checkbox is missing or ambiguous");
            var control=controls.getFirst();boolean enabled=control.isEnabled();boolean selected=control.isSelected();
            Assert.assertTrue(selected,"Owned direct-purchase fixture must begin with immediate stock effect");
            c.result.put("directPurchaseNativeControl",Map.of("enabled",enabled,"selected",selected,
                    "publishedDisabledCondition","validateBranch.isPurchFound"));c.persist();
            if(!enabled){
                Assert.assertTrue(CostV2SourceDocument.differences(before,c.data.read(first)).isEmpty());
                c.snapshot(item,1,"disabled-direct-setting-stock-unchanged","10","20",id);
                terminal(c,id,"branch-direct-purchase-observed","Native control is disabled after purchase history. User permits a future setting change; no forced assignment, no assertion that this lock is intended behavior.");return;
            }
            var intent=new JSONObject().put("origin",identity.origin()).put("ownedBranchId",identity.branchId())
                    .put("field","immediatelyUpdateItemBalanceOnPurch").put("before",true).put("requested",false).put("status","NATIVE_SAVE_PENDING");
            Files.writeString(c.output.resolve("branch-setting-intent.json"),intent.toString(2));
            // BootstrapVue checkbox: click its associated visible label rather than assigning the Vue model.
            var labels=control.findElements(org.openqa.selenium.By.xpath("following-sibling::label"));
            if(labels.size()!=1)throw new org.testng.SkipException("Native checkbox label is unqualified; no model assignment");
            new org.openqa.selenium.interactions.Actions(c.driver).scrollToElement(labels.getFirst()).click().perform();
            Assert.assertFalse(control.isSelected());page.save();page.openForm();
            Assert.assertEquals(page.formValues().get("immediatelyUpdateItemBalanceOnPurch"),false);
            intent.put("status","NATIVE_SAVED_READBACK_CONFIRMED");Files.writeString(c.output.resolve("branch-setting-intent.json"),intent.toString(2));
            page.reloadSession();c.result.put("originalPurchaseAfterSettingChange",c.data.read(first));
            c.result.put("stockAfterSettingChange",c.readStock(item,1));
            var following=purchases.create(item,"5","30",day);c.result.put("followingIndirectPurchase",c.data.read(following));
            c.result.put("stockAfterFollowingPurchase",c.readStock(item,1));
            terminal(c,id,"branch-direct-purchase-observed","Native mode transition and following purchase observed; historical reversal or future-only application needs an independent intended rule.");
        });
    }
    @DataProvider public Object[][] missing()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"branch-cost-policy-history","branch-cost-policy-observed");
    }
    @Test(dataProvider="missing",groups={"cost-v2","owned-branch-cost-policy-study"})
    public void observeNativeCostPolicyChangeAfterOwnedPurchasesWithoutInventingRepricing(String policy)throws Exception{
        if(System.getProperty("business.costPolicy")!=null)throw new org.testng.SkipException("Not applicable: the selected cost policy is fixed for this run; historical policy-change study did not change the branch");
        CostV2OwnedCase.run(this,policy,"branch-cost-policy-history",c->{
            String id="CV2-156";c.result.put("caseIds",List.of(id));var item=c.item("policy-history",0,0);
            var purchases=new CostV2PurchaseGaps(c);var day=LocalDate.now(ZoneId.of("Africa/Cairo"));
            var first=purchases.create(item,"10","10",day);var second=purchases.create(item,"10","30",day);
            c.result.put("stockBeforeCostPolicyChange",c.readStock(item,1));
            c.snapshot(item,1,"before-cost-policy-change","20",policy.equals("LastPrice")?"30":"20",id);
            var identity=BranchProfileReader.capture(c.driver,Duration.ofSeconds(30));
            if(!identity.branchId().equals(c.result.get("ownedBranchId")))throw new IllegalStateException("Cost-policy study refuses a non-owned branch");
            var page=new BranchSettingsPage(c.driver,identity);page.openForm();Assert.assertEquals(page.formValues().get("costPricePolicy"),policy);
            String target=policy.equals("LastPrice")?"PricesAverage":"LastPrice";
            try{page.requireEditable(Set.of("costPricePolicy"));}
            catch(IllegalStateException disabled){
                c.result.put("nativeCostPolicyField","Disabled after history; no value assignment or Save");
                c.snapshot(item,1,"disabled-cost-policy-stock-unchanged","20",policy.equals("LastPrice")?"30":"20",id);
                observed(c,id,"Native policy control is disabled; intended historical policy-change support remains conditional. No forced setting write or passed lock requirement.");return;
            }
            var intent=new JSONObject().put("origin",identity.origin()).put("ownedBranchId",identity.branchId())
                    .put("field","costPricePolicy").put("before",policy).put("requested",target).put("status","NATIVE_SAVE_PENDING");
            Files.writeString(c.output.resolve("branch-setting-intent.json"),intent.toString(2));
            page.select("costPricePolicy",target);page.save();page.openForm();
            Assert.assertEquals(page.formValues().get("costPricePolicy"),target,"Cost-policy change must persist on the exact owned branch");
            intent.put("status","NATIVE_SAVED_READBACK_CONFIRMED");Files.writeString(c.output.resolve("branch-setting-intent.json"),intent.toString(2));
            c.driver.navigate().refresh();BranchProfileReader.capture(c.driver,Duration.ofSeconds(30));
            c.result.put("newCostPolicy",target);c.result.put("stockAfterPolicyChange",c.readStock(item,1));
            c.result.put("firstPurchaseAfterPolicyChange",c.data.read(first));c.result.put("secondPurchaseAfterPolicyChange",c.data.read(second));
            var third=purchases.create(item,"10","50",day);c.result.put("purchaseAfterPolicyChange",c.data.read(third));
            c.snapshot(item,1,"new-policy-following-quantity","30",null,id);c.result.put("stockAfterNewPolicyPurchase",c.readStock(item,1));
            observed(c,id,"Native policy change and subsequent owned purchase are observed. Historical repricing versus future-only policy application needs an independent business rule; observed unit cost is not an approved oracle.");
        });
    }
    private static void observed(CostV2OwnedCase c,String id,String reason)throws Exception{
        terminal(c,id,"branch-cost-policy-observed",reason);
    }
    private static void terminal(CostV2OwnedCase c,String id,String phase,String reason)throws Exception{
        c.steps.add(new LinkedHashMap<>(Map.of("phase",phase,"caseIds",List.of(id),"numericalStatus","Observed","status","Blocked","reason",reason)));c.persist();
    }
}
