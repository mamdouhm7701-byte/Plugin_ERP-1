package Purches;

import java.nio.file.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import Plugin_ERP.Tests.LoginTest.BaseTest;

public final class CostV2ClassFixturesTest {
    public static final class Rows {
        static final List<String> captured=new ArrayList<>();
        @org.testng.annotations.DataProvider public Object[][] rows(){return new Object[][]{{"linked","2"},{"linked","4"},{"free","2"}};}
        @Test(dataProvider="rows") public void record(String mode,String quantity){captured.add(mode+":"+quantity);}
    }
    @Test public void originalTestNgInvocationSelectionCanReplayOnlyTheFailedDataRow(){
        Rows.captured.clear();
        var suite=new org.testng.xml.XmlSuite();suite.setName("Offline exact row selection");
        var test=new org.testng.xml.XmlTest(suite);test.setName("One native TestNG data row");
        var type=new org.testng.xml.XmlClass(Rows.class);
        type.setIncludedMethods(List.of(new org.testng.xml.XmlInclude("record",List.of(0),0)));
        test.setXmlClasses(List.of(type));
        var runner=new org.testng.TestNG();runner.setUseDefaultListeners(false);runner.setXmlSuites(List.of(suite));
        runner.setOutputDirectory("target/cost-row-selection-contract-"+UUID.randomUUID());runner.run();
        Assert.assertFalse(runner.hasFailure());Assert.assertEquals(Rows.captured,List.of("linked:2"));
    }
    @Test public void everyCataloguedNativeCostClassUsesTheOriginalBaseTest()throws Exception{
        var catalog=new org.json.JSONObject(Files.readString(Path.of("CostCalculationV2/catalog.json")));
        var classes=new TreeSet<String>();
        for(Object ref:catalog.getJSONArray("entries").getJSONObject(0).getJSONArray("methods"))
            classes.add(ref.toString().split("#",2)[0]);
        Assert.assertFalse(classes.isEmpty());
        for(String name:classes)Assert.assertTrue(BaseTest.class.isAssignableFrom(Class.forName(name)),name);
        var listeners=BaseTest.class.getAnnotation(org.testng.annotations.Listeners.class).value();
        Assert.assertTrue(Arrays.asList(listeners).contains(Plugin_ERP.Listeners.TestNGListeners.class));
        Assert.assertTrue(Arrays.asList(listeners).contains(io.qameta.allure.testng.AllureTestNg.class));
    }
    @Test public void nativePurchasesInheritTheActualOriginalModuleLifecycle()throws Exception{
        var catalog=new org.json.JSONObject(Files.readString(Path.of("CostCalculationV2/catalog.json")));
        for(Object ref:catalog.getJSONArray("entries").getJSONObject(0).getJSONArray("methods")){
            String name=ref.toString().split("#",2)[0];
            if(!name.startsWith("Purches."))continue;
            Class<?> type=Class.forName(name);
            Assert.assertEquals(type.getSuperclass(),PurchaseScenarioTest.class,name);
            Assert.assertEquals(type.getMethod("beginPurchaseScenario").getDeclaringClass(),PurchaseScenarioTest.class);
            Assert.assertEquals(type.getMethod("cleanPurchasePage").getDeclaringClass(),PurchaseScenarioTest.class);
            Assert.assertEquals(type.getMethod("setup").getDeclaringClass(),BaseTest.class);
        }
    }
    @Test public void originalPurchaseDataSharesReferencesButKeepsMutableCasesIndependent(){
        var api=new PurchaseFixtureApiStub();
        var data=new PurchaseTestData(api.driver());
        var items=new HashSet<Object>();var suppliers=new HashSet<Object>();Object store=null;
        for(int i=0;i<4;i++){
            data.beginScenario();var next=data.store(1);
            if(store!=null)Assert.assertEquals(next.id(),store);store=next.id();
            var item=data.fixture("item","Items",data.itemValues());var supplier=data.supplier();
            Assert.assertTrue(items.add(item.id()));Assert.assertTrue(suppliers.add(supplier.id()));
            Assert.assertTrue(api.deletes.isEmpty());
        }
        data.close();Assert.assertTrue(api.records.isEmpty());
        Assert.assertEquals(Collections.frequency(api.deletes,store.toString()),1);
        for(Object item:items)Assert.assertEquals(Collections.frequency(api.deletes,item.toString()),1);
    }
    @Test public void originalOwnershipGuardStillRefusesForeignCostRecords(){
        var api=new PurchaseFixtureApiStub();
        var data=new PurchaseTestData(api.driver());
        data.beginScenario();var item=data.fixture("item","Items",data.itemValues());
        var stored=api.records.get(item.id().toString());var original=new LinkedHashMap<>(stored);
        stored.put("arabicName","foreign");stored.put("englishName","foreign");stored.put("notes","foreign");
        Assert.expectThrows(AssertionError.class,data::close);
        Assert.assertTrue(api.records.containsKey(item.id().toString()));
        Assert.assertFalse(api.deletes.contains(item.id().toString()));
        stored.clear();stored.putAll(original);data.close();
    }
}
