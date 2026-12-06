package Purches;

import Plugin_ERP.BranchProfiles.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;

/** Scenario input steps only. Data, context checks, sharing, writes and cleanup belong to the original module. */
public final class CostScenarioSettings implements AutoCloseable {
    static BranchSnapshot selected(){
        return BranchProfileScope.currentOrSelected().orElseThrow().expected();
    }
    private final PurchaseScenarioTest owner;
    private final BranchSnapshot original;
    private Map<String,Object> before;
    private BranchProfileScope scope;
    private CostScenarioSettings(PurchaseScenarioTest owner,Plugin_ERP.BranchProfiles.BusinessRunRequest request,
            Map<String,Object> settings,Path output)throws Exception {
        requireSelectedStockEffects(settings);
        this.owner=owner;
        WebDriver driver=Plugin_ERP.Drivers.WebDriverFactory.getDriver();
        original=BranchProfileReader.capture(driver,Duration.ofSeconds(30));
        var fields=new HashMap<String,Object>(request.fields());
        fields.put("origin",original.origin());fields.put("branchId",original.branchId());
        var target=new BranchProfile(BranchProfiles.selected().orElseThrow().name(),BranchSnapshot.from(fields));
        try{
            if(!target.expected().equals(original)){
                owner.cleanPurchasePage();
                transition(new BranchConfigurationPlan(original,target),new BranchSettingsPage(driver,original));
                scope=BranchProfileScope.bind(target);
                owner.beginPurchaseScenario();
            }
            @SuppressWarnings("unchecked") var prior=(Map<String,Object>)owner.data.call("get","Branches",Map.of("id",original.branchId())).get("entity");
            before=new LinkedHashMap<>();settings.keySet().forEach(key->before.put(key,prior.get(key)));
            apply(driver,owner.data::call,settings,output.resolve("scenario-settings.json"));
        }catch(Exception|Error failure){
            try{close();}catch(Exception|Error restore){failure.addSuppressed(restore);}
            throw failure;
        }
    }
    static void transition(BranchConfigurationPlan plan,BranchConfigurationWorkflow.Settings page){
        page.openForm();
        var originalForm=BranchConfigurationPlan.snapshotForm(page.formValues());
        try{BranchConfigurationWorkflow.apply(plan,page);}
        catch(org.openqa.selenium.TimeoutException uncertain){
            // No second Save: establish persisted settings after session reload, or preserve the failure.
            try{
                page.reloadSession();plan.target().verify(page.current());
                page.openForm();var persisted=page.formValues();
                plan.target().verify(BranchConfigurationPlan.fromForm(plan.before().origin(),persisted));
                BranchConfigurationPlan.verifyUnrelatedFields(originalForm,persisted);
            }catch(RuntimeException|Error unresolved){uncertain.addSuppressed(unresolved);throw uncertain;}
        }
    }
    static CostScenarioSettings open(PurchaseScenarioTest owner,BusinessRunRequest request,Map<String,Object> settings,Path output)throws Exception {
        return new CostScenarioSettings(owner,request,settings,output);
    }
    @FunctionalInterface public interface Request {
        Map<String,Object> call(String action,String endpoint,Map<String,Object> values);
    }
    @SuppressWarnings("unchecked")
    public static Map<String,Object> apply(WebDriver driver,Request request,Map<String,Object> settings,Path evidence)throws Exception {
        requireSelectedStockEffects(settings);
        var selected=BranchProfileScope.currentOrSelected().orElseThrow();
        Map<String,Object> stored=(Map<String,Object>)request.call("get","Branches",Map.of("id",selected.expected().branchId())).get("entity");
        var before=new LinkedHashMap<String,Object>();
        settings.keySet().forEach(k->before.put(k,stored.get(k)));
        Files.createDirectories(evidence.getParent());
        Files.writeString(evidence,new org.json.JSONObject().put("before",before).put("requested",settings).toString(2));
        if(!settings.entrySet().stream().allMatch(e->equal(stored.get(e.getKey()),e.getValue()))){
            var payload=new LinkedHashMap<>(stored);payload.putAll(settings);
            request.call("update","Branches",payload);
            Map<String,Object> actual=(Map<String,Object>)request.call("get","Branches",Map.of("id",selected.expected().branchId())).get("entity");
            settings.forEach((key,value)->Assert.assertTrue(equal(actual.get(key),value),"Saved scenario setting differs: "+key));
            driver.navigate().refresh();
            new org.openqa.selenium.support.ui.WebDriverWait(driver,Duration.ofSeconds(30)).until(d->{
                Object header=Plugin_ERP.Util.VueComponentAccess.execute(d,"return erpVue.root()?.$store?.getters['app/currentBranch']||null;");
                if(!(header instanceof Map<?,?> branch))return false;
                return settings.entrySet().stream().allMatch(e->equal(branch.get(e.getKey()),e.getValue()));
            });
        }
        return before;
    }
    static void requireSelectedStockEffects(Map<String,Object> settings){
        if(System.getProperty("business.costPolicy")!=null && settings.containsKey("costPricePolicy") && !CostPolicySelection.selected().equals(settings.get("costPricePolicy")))
            throw new org.testng.SkipException("Not applicable to the selected cost policy; run this recipe separately with its required policy");
        for(var entry:Map.of("immediatelyUpdateItemBalanceOnSales",StockEffectSelection.sales(),
                "immediatelyUpdateItemBalanceOnPurch",StockEffectSelection.purchases()).entrySet()){
            if(settings.containsKey(entry.getKey())&&!Objects.equals(settings.get(entry.getKey()),entry.getValue()))
                throw new org.testng.SkipException("Not applicable to selected branch stock effect: "+entry.getKey()+"; run this scenario separately with its required mode");
        }
    }
    private static boolean equal(Object actual,Object expected){
        if(actual instanceof Number&&expected instanceof Number)
            return new java.math.BigDecimal(actual.toString()).compareTo(new java.math.BigDecimal(expected.toString()))==0;
        if(actual instanceof String a&&expected instanceof String e&&e.matches("\\d{4}-\\d{2}-\\d{2}"))return a.startsWith(e);
        return Objects.equals(actual,expected);
    }
    @Override public void close()throws Exception {
        WebDriver driver=Plugin_ERP.Drivers.WebDriverFactory.getDriver();
        if(before!=null)apply(driver,owner.data::call,before,Path.of("target/validation/scenario-settings-restored-"+UUID.randomUUID()+".json"));
        var current=BranchProfileReader.capture(driver,Duration.ofSeconds(30));
        try{
            if(!current.equals(original)){
                if(owner.data!=null)owner.cleanPurchasePage();
                transition(new BranchConfigurationPlan(current,new BranchProfile(
                        BranchProfiles.selected().orElseThrow().name(),original)),new BranchSettingsPage(driver,current));
            }
        }finally{if(scope!=null){scope.close();scope=null;}}
    }
}
