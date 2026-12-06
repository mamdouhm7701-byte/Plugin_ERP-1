package Purches;

import StoreTest.CostV2WarehouseFlow;
import TestSupport.WorkflowEntity;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.testng.annotations.*;

/** Missing historical/compound manufacturing recipes, using a single warehouse capture adapter. */
public final class CostV2ManufacturingGapsTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] dependentDeletion()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"manufacturing-delete-after-sale","manufacturing-delete-observed");
    }
    @Test(dataProvider="dependentDeletion",groups={"cost-v2","manufacturing-deletion-after-sale"})
    public void deleteManufacturingAfterSaleReversesRawAndOutputOnce(String policy)throws Exception{
        CostV2OwnedCase.runNegativePolicy(this,policy,"manufacturing-delete-after-sale","None",c->{
            var ids=List.of("CV2-060","CV2-115");c.result.put("caseIds",ids);var raw=c.item("deleted-manufacturing-raw",100,10);
            var product=product(c,raw,"deleted-manufacturing-product");
            var manufacturing=new CostV2WarehouseFlow(c.driver,ref(product),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.MANUFACTURING);
            c.dependencies.add(manufacturing);var made=manufacturing.create("4",LocalDate.now(ZoneId.of("Africa/Cairo")));
            c.result.put("manufacturingBeforeDeletion",made);c.snapshot(raw,1,"raw-before-dependent-deletion","92","10","CV2-060","CV2-115");
            var sales=CostV2GapCasesTest.flow(c,product);var sale=sales.sell("2");var before=sales.readOwned(sale);
            c.result.put("saleBeforeManufacturingDeletion",before);CostV2GapCasesTest.saleCost(c,before,"2","20","CV2-060");
            c.result.put("nativeManufacturingDeletion",manufacturing.deleteNative());
            c.snapshot(raw,1,"raw-restored-after-dependent-deletion","100","10","CV2-060","CV2-115");
            c.snapshot(product,1,"output-reversed-after-dependent-deletion","-2",null,"CV2-060","CV2-115");
            c.result.put("saleAfterManufacturingDeletion",sales.readOwned(sale));c.result.put("productAfterSourceDeletion",c.readStock(product,1));
            c.steps.add(new LinkedHashMap<>(Map.of("phase","manufacturing-delete-observed","caseIds",ids,"numericalStatus","Observed","status","Blocked",
                    "reason","User-confirmed deletion and raw/output quantity reversals are checked. Valuation of remaining negative product and sale after removing its sole cost source needs an independent rule; observation is not a financial pass.")));c.persist();
        });
    }
    @DataProvider public Object[][] exhaustedProduct()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"exhausted-manufactured-return","exhausted-product-final");
    }
    @Test(dataProvider="exhaustedProduct",groups={"cost-v2","manufactured-product-zero-balance-return"})
    public void saleReturnAfterCompleteManufacturedProductDamageUsesKnownDayCost(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"exhausted-manufactured-return",c->{
            String id="CV2-232";c.result.put("caseIds",List.of(id));var raw=c.item("exhausted-product-raw",100,10);
            var product=product(c,raw,"exhausted-product");var today=LocalDate.now(ZoneId.of("Africa/Cairo"));
            var manufacturing=new CostV2WarehouseFlow(c.driver,ref(product),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.MANUFACTURING);
            c.dependencies.add(manufacturing);var made=manufacturing.create("10",today);
            CostV2GapCasesTest.saleCost(c,made,"10","20",id);c.snapshot(raw,1,"raw-after-ten-products","80","10",id);
            c.snapshot(product,1,"ten-manufactured-products","10","20",id);
            var sales=CostV2GapCasesTest.flow(c,product);var sale=sales.sell("4");
            CostV2GapCasesTest.saleCost(c,sales.readOwned(sale),"4","20",id);c.snapshot(product,1,"before-complete-damage","6","20",id);
            var damage=new CostV2WarehouseFlow(c.driver,ref(product),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.DAMAGE);
            c.dependencies.add(damage);var damaged=damage.create("6",today);
            CostV2GapCasesTest.saleCost(c,damaged,"6","20",id);c.snapshot(product,1,"zero-after-complete-damage","0","20",id);
            var returns=CostV2GapCasesTest.flow(c,product);var returned=returns.returnPart(sale,"2");
            CostV2GapCasesTest.saleCost(c,returns.readOwned(returned),"2","20",id);
            c.result.put("dayCostBasis","Only product source is manufacturing10 consuming raw20@10, total200, day unit20. No other product receipt/cost change; full damage removes quantity, not the known day's cost source.");
            c.snapshot(raw,1,"return-does-not-restore-raw","80","10",id);
            c.snapshot(product,1,"exhausted-product-final","2","20",id);
        });
    }
    @DataProvider public Object[][] multilevel()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"two-level-manufacturing","two-level-manufacturing-final");
    }
    @Test(dataProvider="multilevel",groups={"cost-v2","two-level-manufacturing"})
    public void twoManufacturingLevelsConsumeEachComponentOnce(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"two-level-manufacturing",c->{
            String id="CV2-110";c.result.put("caseIds",List.of(id));c.result.put("supportQualification","Two-level BOM fixture/native creation must succeed; no successful support claim from preparation alone");
            var raw=c.item("two-level-raw",100,10);var intermediate=product(c,raw,"two-level-intermediate");
            var finished=product(c,intermediate,"two-level-finished",3);var day=LocalDate.now(ZoneId.of("Africa/Cairo")).minusDays(1);
            var first=new CostV2WarehouseFlow(c.driver,ref(intermediate),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.MANUFACTURING);
            c.dependencies.add(first);var madeIntermediate=first.create("6",day);c.result.put("intermediateManufacturing",madeIntermediate);
            CostV2GapCasesTest.saleCost(c,madeIntermediate,"6","20",id);
            c.snapshot(raw,1,"raw-after-intermediate","88","10",id);c.snapshot(intermediate,1,"intermediate-before-finished","6","20",id);
            var second=new CostV2WarehouseFlow(c.driver,ref(finished),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.MANUFACTURING);
            c.dependencies.add(second);var madeFinished=second.create("2",day.plusDays(1));c.result.put("finishedManufacturing",madeFinished);
            CostV2GapCasesTest.saleCost(c,madeFinished,"2","60",id);c.snapshot(raw,1,"raw-not-consumed-twice","88","10",id);
            c.snapshot(intermediate,1,"intermediate-fully-consumed","0",null,id);
            c.result.put("twoLevelOracle","Intermediate6 consumes raw12@10,value120;finished2 consumes intermediate6@20,value120;finished unit60;raw88 remains");
            c.snapshot(finished,1,"two-level-manufacturing-final","2","60",id);
        });
    }
    @DataProvider public Object[][] rawPriceChain()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"raw-price-manufacture-sale-return","raw-price-chain-final");
    }
    @Test(dataProvider="rawPriceChain",groups={"cost-v2","raw-price-manufacture-sale-return"})
    public void historicalRawPurchaseEditRecalculatesManufacturingSaleAndReturn(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"raw-price-manufacture-sale-return",c->{
            String id="CV2-182";c.result.put("caseIds",List.of(id));var raw=c.item("raw-price-chain",0,0);
            var day=LocalDate.now(ZoneId.of("Africa/Cairo")).minusDays(3);var purchases=new CostV2PurchaseGaps(c);
            var purchase=purchases.create(raw,"100","10",day);var product=product(c,raw,"raw-price-chain-product");
            var manufacturing=new CostV2WarehouseFlow(c.driver,ref(product),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.MANUFACTURING);
            c.dependencies.add(manufacturing);c.result.put("manufacturingBeforeEdit",manufacturing.create("4",day.plusDays(1)));
            var sales=CostV2GapCasesTest.flow(c,product);var sale=sales.sell("2",day.plusDays(2));
            var returns=CostV2GapCasesTest.flow(c,product);var returned=returns.returnPart(sale,"1");
            c.result.put("saleBeforeRawEdit",sales.readOwned(sale));c.result.put("returnBeforeRawEdit",returns.readOwned(returned));
            c.snapshot(raw,1,"raw-before-chain-edit","92","10",id);c.snapshot(product,1,"product-before-chain-edit","3","20",id);
            if(!purchases.editPrice(purchase,raw,"15")){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","raw-chain-edit-unavailable","caseIds",List.of(id),"status","Blocked",
                        "reason","Native source price editing unavailable with manufacturing/sale/return dependants; no forced update")));c.persist();return;
            }
            var made=manufacturing.read();var sold=sales.readOwned(sale);var back=returns.readOwned(returned);
            c.result.put("manufacturingAfterRawEdit",made);c.result.put("saleAfterRawEdit",sold);c.result.put("returnAfterRawEdit",back);
            CostV2GapCasesTest.saleCost(c,made,"4","30",id);CostV2GapCasesTest.saleCost(c,sold,"2","30",id);
            CostV2GapCasesTest.saleCost(c,back,"1","30",id);c.snapshot(raw,1,"raw-after-chain-edit","92","15",id);
            c.snapshot(product,1,"raw-price-chain-final","3","30",id);
        });
    }
    @DataProvider public Object[][] manufacturingDate()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"manufacturing-date-history","manufacturing-date-final");
    }
    @Test(dataProvider="manufacturingDate",groups={"cost-v2","manufacturing-date-history"})
    public void manufacturingDateChangeUsesComponentsAtItsNewDate(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"manufacturing-date-history",c->{
            String id="CV2-109";c.result.put("caseIds",List.of(id));var raw=c.item("manufacturing-date-raw",0,0);
            var day=LocalDate.now(ZoneId.of("Africa/Cairo")).minusDays(3);var purchases=new CostV2PurchaseGaps(c);
            purchases.create(raw,"100","10",day);purchases.create(raw,"100","20",day.plusDays(2));
            var product=product(c,raw,"manufacturing-date-product");
            var flow=new CostV2WarehouseFlow(c.driver,ref(product),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.MANUFACTURING);
            c.dependencies.add(flow);var before=flow.create("4",day.plusDays(3));c.result.put("manufacturingBeforeDateEdit",before);
            c.snapshot(product,1,"before-manufacturing-date-edit","4",policy.equals("LastPrice")?"40":"30",id);
            var after=flow.editDate(day.plusDays(1));c.result.put("manufacturingAfterDateEdit",after);
            String productCost=policy.equals("LastPrice")?"40":"30";
            CostV2GapCasesTest.saleCost(c,after,"4",productCost,id);
            String rawCost=policy.equals("LastPrice")?"20":"15";
            c.snapshot(raw,1,"raw-after-manufacturing-date-edit","192",rawCost,id);
            c.result.put("dateOracle","User r6 creation order:purchase100@10,purchase100@20,manufacture4 consuming8. Date-only edit preserves creation order:raw192 at Average15/Last20;product4 at Average30/Last40.");
            c.snapshot(product,1,"manufacturing-date-final","4",productCost,id);
        });
    }
    @DataProvider public Object[][] history(java.lang.reflect.Method method)throws Exception{
        boolean edit=method.getName().equals("rawPurchasePriceEditRecalculatesManufacturedCost");
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),
                edit?"raw-price-after-manufacturing":"two-manufacturing-sale-return",
                edit?"raw-edit-manufacturing-final":"two-manufacturing-return-final");
    }
    @Test(dataProvider="history",groups={"cost-v2","manufacturing-raw-history"})
    public void rawPurchasePriceEditRecalculatesManufacturedCost(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"raw-price-after-manufacturing",c->{
            String id="CV2-023";c.result.put("caseIds",List.of(id));var raw=c.item("historical-raw-price",0,0);
            var day=LocalDate.now(ZoneId.of("Africa/Cairo")).minusDays(1);var purchases=new CostV2PurchaseGaps(c);
            var purchase=purchases.create(raw,"100","10",day);var product=product(c,raw,"raw-price-product");
            var manufacturing=new CostV2WarehouseFlow(c.driver,ref(product),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.MANUFACTURING);
            c.dependencies.add(manufacturing);c.result.put("manufacturingBeforeRawEdit",manufacturing.create("4",day.plusDays(1)));
            c.snapshot(raw,1,"raw-before-price-edit","92","10",id);c.snapshot(product,1,"product-before-raw-edit","4","20",id);
            if(!purchases.editPrice(purchase,raw,"15")){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","raw-price-edit-unavailable","caseIds",List.of(id),"status","Blocked",
                        "reason","Native purchase edit after manufacturing unavailable; conditional business support is not inferred")));c.persist();return;
            }
            var savedPurchase=c.data.read(purchase);var line=(Map<?,?>)((List<?>)savedPurchase.get("lines")).getFirst();
            org.testng.Assert.assertEquals(CostV2OwnedCase.number(line.get("price")).intValueExact(),15);
            org.testng.Assert.assertEquals(CostV2OwnedCase.number(line.get("quantity")).intValueExact(),100);
            c.result.put("purchaseAfterRawEdit",savedPurchase);var after=manufacturing.read();c.result.put("manufacturingAfterRawEdit",after);
            CostV2GapCasesTest.saleCost(c,after,"4","30",id);c.snapshot(raw,1,"raw-after-price-edit","92","15",id);
            c.snapshot(product,1,"raw-edit-manufacturing-final","4","30",id);
        });
    }
    @Test(dataProvider="history",groups={"cost-v2","manufacturing-two-cost-sale-return"})
    public void laterManufacturingAndReturnUseCurrentProductCost(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"two-manufacturing-sale-return",c->{
            String id="CV2-181";c.result.put("caseIds",List.of(id));var raw=c.item("two-manufacturing-raw",0,0);
            var product=product(c,raw,"two-manufacturing-product");var day=LocalDate.now(ZoneId.of("Africa/Cairo")).minusDays(5);
            var purchases=new CostV2PurchaseGaps(c);purchases.create(raw,"20","10",day);
            var first=new CostV2WarehouseFlow(c.driver,ref(product),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.MANUFACTURING);
            c.dependencies.add(first);var firstMade=first.create("10",day.plusDays(1));c.result.put("firstManufacturing",firstMade);
            CostV2GapCasesTest.saleCost(c,firstMade,"10","20",id);
            c.snapshot(raw,1,"first-manufacturing-raw-exhausted","0",null,id);c.snapshot(product,1,"first-manufacturing-product","10","20",id);
            var sales=CostV2GapCasesTest.flow(c,product);var sold=sales.sell("4",day.plusDays(2));
            c.result.put("saleBeforeSecondManufacturing",sales.readOwned(sold));CostV2GapCasesTest.saleCost(c,sales.readOwned(sold),"4","20",id);
            c.snapshot(product,1,"after-first-manufacturing-sale","6","20",id);
            purchases.create(raw,"20","15",day.plusDays(3));
            var second=new CostV2WarehouseFlow(c.driver,ref(product),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.MANUFACTURING);
            c.dependencies.add(second);var secondMade=second.create("10",day.plusDays(4));c.result.put("secondManufacturing",secondMade);
            CostV2GapCasesTest.saleCost(c,secondMade,"10","30",id);c.snapshot(raw,1,"second-manufacturing-raw-exhausted","0",null,id);
            String cost=policy.equals("LastPrice")?"30":"26.25";
            c.snapshot(product,1,"before-linked-product-return","16",cost,id);
            var returns=CostV2GapCasesTest.flow(c,product);var returned=returns.returnPart(sold,"1");var after=returns.readOwned(returned);
            c.result.put("returnAfterSecondManufacturing",after);CostV2GapCasesTest.saleCost(c,after,"1",cost,id);
            CostV2GapCasesTest.saleCost(c,sales.readOwned(sold),"4","20",id);
            c.result.put("costOracle","First product10@20, sale4@20, second product10@30:16 units,value420;Average26.25/Last30; current-day return1 retains that cost");
            c.snapshot(product,1,"two-manufacturing-return-final","17",cost,id);
        });
    }
    private static PurchaseTestData.Record product(CostV2OwnedCase c,PurchaseTestData.Record raw,String label){
        return product(c,raw,label,2);
    }
    private static PurchaseTestData.Record product(CostV2OwnedCase c,PurchaseTestData.Record raw,String label,int required){
        var values=c.data.itemValues();values.put("isTaxable",false);values.put("itemTax",0);
        values.put("stores",List.of(CostV2OwnedCase.stock(c.data.store(1),0,0)));values.put("isManufacturingItem",true);
        values.put("componentsStoreId",c.data.store(1).id());
        values.put("components",List.of(PurchaseTestData.fields("componentId",raw.id(),"unitId",c.data.unit(1).id(),"requiredQuantity",required)));
        return c.data.fixture(label,"Items",values);
    }
    @DataProvider public Object[][] zeroOutput()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"manufacturing-zero-output","zero-output-final");
    }
    @Test(dataProvider="zeroOutput",groups={"cost-v2","manufacturing-zero-output"})
    public void zeroOutputPreservesComponentsAndProductCost(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"manufacturing-zero-output",c->{
            c.result.put("caseIds",List.of("CV2-112"));var raw=c.item("zero-output-raw",100,10);
            var values=c.data.itemValues();values.put("isTaxable",false);values.put("itemTax",0);
            values.put("stores",List.of(CostV2OwnedCase.stock(c.data.store(1),0,0)));
            values.put("isManufacturingItem",true);values.put("componentsStoreId",c.data.store(1).id());
            values.put("components",List.of(PurchaseTestData.fields("componentId",raw.id(),"unitId",c.data.unit(1).id(),"requiredQuantity",2)));
            var product=c.data.fixture("zero-output-product","Items",values);
            var flow=new CostV2WarehouseFlow(c.driver,ref(product),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.MANUFACTURING);
            c.dependencies.add(flow);var evidence=flow.rejectQuantity("0",LocalDate.now(ZoneId.of("Africa/Cairo")));
            var row=new LinkedHashMap<>(evidence);row.put("phase","zero-output-rejected");row.put("caseIds",List.of("CV2-112"));
            row.put("numericalStatus",Boolean.TRUE.equals(evidence.get("rejected"))?"Matched":"Mismatch");c.steps.add(row);
            if(!Boolean.TRUE.equals(evidence.get("rejected")))c.differences.add("Zero-output manufacturing was saved");c.persist();
            c.snapshot(product,1,"zero-output-product-unchanged","0","0","CV2-112");
            c.snapshot(raw,1,"zero-output-final","100","10","CV2-112");
        });
    }
    @DataProvider public Object[][] missing()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-022","CV2-055","CV2-056","CV2-108"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"manufacturing-"+id,"saved-sale-cost"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="missing",groups={"cost-v2","manufacturing-cost-gaps"})
    public void historicalManufacturingSalesReturnsAndExistingProduct(String policy,String id)throws Exception{
        CostV2OwnedCase.run(this,policy,"manufacturing-"+id,c->{
            c.result.put("caseIds",List.of(id));var today=LocalDate.now(ZoneId.of("Africa/Cairo"));
            boolean historical=id.equals("CV2-022"),prior=id.equals("CV2-108"),purchase=id.equals("CV2-055")||historical;
            var raw=c.item("raw-"+id,purchase?0:100,prior?15:purchase?0:10);
            if(purchase){
                var p=new CostV2PurchaseGaps(c);p.create(raw,"100","10",today.minusDays(3));
                if(historical)p.create(raw,"100","20",today.minusDays(1));
            }
            var values=c.data.itemValues();values.put("isTaxable",false);values.put("itemTax",0);
            values.put("stores",List.of(CostV2OwnedCase.stock(c.data.store(1),prior?10:0,prior?20:0)));
            values.put("isManufacturingItem",true);values.put("componentsStoreId",c.data.store(1).id());
            values.put("components",List.of(PurchaseTestData.fields("componentId",raw.id(),"unitId",c.data.unit(1).id(),"requiredQuantity",2)));
            var product=c.data.fixture("product-"+id,"Items",values);
            var flow=new CostV2WarehouseFlow(c.driver,ref(product),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.MANUFACTURING);
            c.dependencies.add(flow);String produced=prior?"10":"4";
            var manufacturing=flow.create(produced,historical?today.minusDays(2):today);c.result.put("manufacturing",manufacturing);
            c.snapshot(raw,1,"raw-after-manufacturing",historical?"192":prior?"80":"92",historical?(policy.equals("LastPrice")?"20":"15"):prior?"15":"10",id);
            String productCost=historical?(policy.equals("LastPrice")?"40":"30"):prior?(policy.equals("LastPrice")?"30":"25"):"20";
            c.snapshot(product,1,"product-after-manufacturing",prior?"20":"4",productCost,id);
            if(id.equals("CV2-055")){
                var sales=CostV2GapCasesTest.flow(c,product);var sale=sales.sell("1");
                c.snapshot(raw,1,"raw-after-sale","92","10",id);c.snapshot(product,1,"product-after-sale","3","20",id);
                CostV2GapCasesTest.saleCost(c,sales.readOwned(sale),"1","20",id);
            }else if(id.equals("CV2-056")){
                var sales=CostV2GapCasesTest.flow(c,product);var sale=sales.sell("2");
                var returns=CostV2GapCasesTest.flow(c,product);var returned=returns.returnPart(sale,"1");
                c.snapshot(raw,1,"raw-after-return","92","10",id);c.snapshot(product,1,"product-after-return","3","20",id);
                CostV2GapCasesTest.saleCost(c,returns.readOwned(returned),"1","20",id);
            }else CostV2GapCasesTest.saleCost(c,manufacturing,produced,historical?productCost:prior?"30":"20",id);
        });
    }
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}
