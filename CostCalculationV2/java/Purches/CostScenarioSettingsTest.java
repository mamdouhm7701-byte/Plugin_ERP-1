package Purches;

import Plugin_ERP.BranchProfiles.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import org.openqa.selenium.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class CostScenarioSettingsTest {
    private static WebDriver driver(PurchaseFixtureApiStub api){
        WebDriver original=api.driver();
        var navigation=(WebDriver.Navigation)java.lang.reflect.Proxy.newProxyInstance(CostScenarioSettingsTest.class.getClassLoader(),
                new Class<?>[]{WebDriver.Navigation.class},(p,m,a)->null);
        return (WebDriver)java.lang.reflect.Proxy.newProxyInstance(CostScenarioSettingsTest.class.getClassLoader(),
                new Class<?>[]{WebDriver.class,JavascriptExecutor.class},(p,m,a)->{
                    if(m.getName().equals("navigate"))return navigation;
                    if(m.getName().equals("executeScript")&&a[0].toString().contains("currentBranch']||null"))return new LinkedHashMap<>(api.branch);
                    if(m.getName().equals("executeScript")&&a[0].toString().contains("const required=")){
                        var fields=new LinkedHashMap<String,Object>(api.branch);fields.put("origin",api.origin);
                        fields.put("branchId",api.activeBranch);fields.put("additionalEnabled",false);fields.put("additionalRate",0);
                        return fields;
                    }
                    try{return m.invoke(original,a);}
                    catch(InvocationTargetException failure){throw failure.getCause();}
                });
    }
    private static BranchProfile profile(PurchaseFixtureApiStub api){
        api.origin="http://owned.test";
        api.branch.putAll(Map.of("activityType","Public","discountLevel","Transaction",
                "taxPolicy","NetBased","stocktakingMethod","Periodic","costPricePolicy","PricesAverage"));
        var fields=new LinkedHashMap<>(api.branch);fields.put("origin",api.origin);fields.put("branchId",api.activeBranch);
        return new BranchProfile("original-module-contract",BranchSnapshot.from(fields));
    }
    @Test public void scenarioInputsUseTheOriginalFixtureRequestsAndRestoreTheOriginalValues()throws Exception{
        var api=new PurchaseFixtureApiStub();var profile=profile(api);var driver=driver(api);
        try(var scope=BranchProfileScope.bind(profile)){
            var data=new PurchaseTestData(driver);var calls=new ArrayList<String>();
            CostScenarioSettings.Request original=(action,endpoint,values)->{
                calls.add(action+" "+endpoint);return data.call(action,endpoint,values);
            };
            Path output=Files.createTempDirectory("cost-scenario-inputs-");
            var before=CostScenarioSettings.apply(driver,original,Map.of("costPricePolicy","LastPrice"),output.resolve("set.json"));
            Assert.assertEquals(api.branch.get("costPricePolicy"),"LastPrice");
            Assert.assertEquals(calls,List.of("get Branches","update Branches","get Branches"));
            CostScenarioSettings.apply(driver,original,before,output.resolve("restore.json"));
            Assert.assertEquals(api.branch.get("costPricePolicy"),"PricesAverage");
            data.close();Assert.assertTrue(api.deletes.isEmpty());
        }
    }
    @Test public void originalContextGuardRefusesAChangedBranchBeforeScenarioWrites()throws Exception{
        var api=new PurchaseFixtureApiStub();var profile=profile(api);var driver=driver(api);
        try(var scope=BranchProfileScope.bind(profile)){
            var data=new PurchaseTestData(driver);api.activeBranch="foreign-branch";
            Assert.expectThrows(IllegalStateException.class,()->CostScenarioSettings.apply(driver,data::call,
                    Map.of("costPricePolicy","LastPrice"),Files.createTempDirectory("cost-foreign-inputs-").resolve("set.json")));
            Assert.assertEquals(api.branch.get("costPricePolicy"),"PricesAverage");
            Assert.assertTrue(api.deletes.isEmpty());
        }
    }
    static final class NativeSettings implements BranchConfigurationWorkflow.Settings {
        BranchSnapshot current;
        Map<String,Object> form;
        int saves;
        boolean confirmed=true;
        NativeSettings(BranchSnapshot current){this.current=current;form=new LinkedHashMap<>(current.fields());form.put("id",current.branchId());}
        public BranchSnapshot current(){return current;}
        public void openForm(){}
        public Map<String,Object> formValues(){return form;}
        public void requireEditable(Set<String> fields){}
        public void select(String field,String value){form.put(field,value);}
        public void save(){saves++;throw new TimeoutException("No visual save notification");}
        public void reloadSession(){if(confirmed)current=BranchConfigurationPlan.fromForm(current.origin(),form);}
    }
    @Test public void lostSaveNotificationRequiresPersistedTargetAndNeverClicksSaveTwice(){
        var before=new BranchSnapshot("http://owned.test","branch",BranchPolicies.ActivityType.PUBLIC,
                BranchPolicies.DiscountLevel.TRANSACTION,BranchPolicies.TaxPolicy.NET_BASED,BranchPolicies.StocktakingMethod.PERIODIC);
        var fields=new LinkedHashMap<String,Object>(before.fields());fields.put("taxPolicy","ItemBased");
        var target=new BranchProfile("test",BranchSnapshot.from(fields));
        var page=new NativeSettings(before);CostScenarioSettings.transition(new BranchConfigurationPlan(before,target),page);
        Assert.assertEquals(page.saves,1);Assert.assertEquals(page.current,target.expected());
        var rejected=new NativeSettings(before);rejected.confirmed=false;
        Assert.expectThrows(TimeoutException.class,()->CostScenarioSettings.transition(new BranchConfigurationPlan(before,target),rejected));
        Assert.assertEquals(rejected.saves,1);Assert.assertEquals(rejected.current,before);
    }

}
