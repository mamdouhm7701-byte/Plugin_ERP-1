package Purches;

import StoreTest.CostV2WarehouseFlow;
import TestSupport.WorkflowEntity;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** Explicit owned-branch None/Error controls qualified by native branchPrem metadata on ordinary Test. */
public final class CostV2NegativeCasesTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] noHistory()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-093","CV2-103"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"no-history-day-cost-"+id,"no-history-day-final"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="noHistory",groups={"cost-v2","no-history-day-cost"})
    public void noIncomingHistoryUsesIndependentlyConfiguredDayCost(String policy,String id)throws Exception{
        CostV2OwnedCase.runNegativePolicy(this,policy,"no-history-day-cost-"+id,"None",c->{
            c.result.put("caseIds",List.of(id));var item=c.item("no-history-day-cost",0,17);
            var before=c.readStock(item,1);
            if(CostV2OwnedCase.number(before.get("currentBalance")).signum()!=0
                    ||CostV2OwnedCase.number(before.get("costPrice")).compareTo(new java.math.BigDecimal("17"))!=0)
                throw new org.testng.SkipException("No-history fixture did not retain independently configured zero-balance day cost17; do not derive expected cost from the tested transaction");
            c.result.put("dayCostBasis","New owned item, no incoming transaction, zero opening quantity, explicitly configured warehouse cost17 before transaction");
            var nativeCost=CostV2NativeItemCost.open(c,item,"no-history-cost-before-transaction");
            Assert.assertEquals(Plugin_ERP.Util.DecimalAmountComparison.decimal(nativeCost.displayedCost()).compareTo(new java.math.BigDecimal("17")),0,
                    "Native labelled day cost must confirm independent fixture value17 before transaction");
            var sales=CostV2GapCasesTest.flow(c,item);
            var document=id.equals("CV2-103")?sales.freeReturn("1"):sales.sell("1");
            CostV2GapCasesTest.saleCost(c,sales.readOwned(document),"1","17",id);
            c.snapshot(item,1,"no-history-day-final",id.equals("CV2-103")?"1":"-1","17",id);
        });
    }
    @DataProvider public Object[][] preventedSale()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"prevent-negative-sale","prevent-negative-sale-final");
    }
    @Test(dataProvider="preventedSale",groups={"cost-v2","configured-prevent-negative"})
    public void saleCannotExceedAvailableStockWhenNegativeIsPrevented(String policy)throws Exception{
        CostV2OwnedCase.runNegativePolicy(this,policy,"prevent-negative-sale","Error",c->{
            String id="CV2-094";c.result.put("caseIds",List.of(id));var item=c.item("prevent-negative-sale",2,10);
            var before=c.data.read(item).get("stores");var sales=CostV2GapCasesTest.flow(c,item);
            var attempt=sales.rejectSale("3");c.result.put("aboveAvailableSale",attempt);
            if(!Boolean.TRUE.equals(attempt.get("rejected")))c.differences.add("Sale exceeded available stock under Error policy");
            if(!Objects.equals(c.data.read(item).get("stores"),before))c.differences.add("Rejected sale changed stock");
            c.snapshot(item,1,"prevent-negative-sale-final","2","10",id);
        });
    }
    @DataProvider public Object[][] preventedTransfer()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"prevent-negative-transfer","prevent-negative-transfer-final");
    }
    @Test(dataProvider="preventedTransfer",groups={"cost-v2","configured-prevent-negative"})
    public void transferCannotExceedSourceStockWhenNegativeIsPrevented(String policy)throws Exception{
        CostV2OwnedCase.runNegativePolicy(this,policy,"prevent-negative-transfer","Error",c->{
            String id="CV2-127";c.result.put("caseIds",List.of(id));var destination=c.data.store(2);
            var values=c.data.itemValues();values.put("isTaxable",false);values.put("itemTax",0);
            values.put("stores",List.of(CostV2OwnedCase.stock(c.data.store(1),100,10),CostV2OwnedCase.stock(destination,0,0)));
            var item=c.data.fixture("prevent-negative-transfer","Items",values);var before=c.data.read(item).get("stores");
            var flow=new CostV2WarehouseFlow(c.driver,ref(item),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.TRANSFER);
            c.dependencies.add(flow);var attempt=flow.rejectTransferQuantity(ref(destination),"101");c.result.put("aboveSourceTransfer",attempt);
            if(!Boolean.TRUE.equals(attempt.get("rejected")))c.differences.add("Transfer exceeded source stock under Error policy");
            if(!Objects.equals(c.data.read(item).get("stores"),before))c.differences.add("Rejected transfer changed either warehouse");
            c.snapshot(item,2,"prevent-negative-transfer-destination","0","0",id);
            c.snapshot(item,1,"prevent-negative-transfer-final","100","10",id);
        });
    }
    @DataProvider public Object[][] negativeSales()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-042","CV2-104"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"negative-day-cost-"+id,"negative-day-final"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="negativeSales",groups={"cost-v2","confirmed-negative-day-cost"})
    public void negativeSaleAndReturnUseTheKnownDayCost(String policy,String id)throws Exception{
        CostV2OwnedCase.runNegativePolicy(this,policy,"negative-day-cost-"+id,"None",c->{
            c.result.put("caseIds",List.of(id));var item=c.item("negative-day",2,10);var control=c.item("negative-control",17,7);
            c.snapshot(item,1,"known-day-cost-before-negative","2","10",id);
            var sales=CostV2GapCasesTest.flow(c,item);var sale=sales.sell("5");var original=sales.readOwned(sale);
            CostV2GapCasesTest.saleCost(c,original,"5","10",id);c.snapshot(item,1,"after-negative-sale","-3","10",id);
            if(id.equals("CV2-104")) {
                var returns=CostV2GapCasesTest.flow(c,item);var returned=returns.returnPart(sale,"2");
                CostV2GapCasesTest.saleCost(c,returns.readOwned(returned),"2","10",id);
                var after=sales.readOwned(sale);var sourceDifferences=CostV2SourceDocument.differences(original,after);
                c.result.put("negativeSaleBeforeReturn",original);c.result.put("negativeSaleAfterReturn",after);
                c.result.put("sourceFinancialDifferences",sourceDifferences);c.persist();
                Assert.assertTrue(sourceDifferences.isEmpty(),"Partial return changed original sale financial fields: "+sourceDifferences);
            }
            c.snapshot(control,1,"negative-control-unchanged","17","7",id);
            c.snapshot(item,1,"negative-day-final",id.equals("CV2-104")?"-1":"-3","10",id);
        });
    }
    @DataProvider public Object[][] negativeRaw()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"manufacturing-negative-raw","negative-raw-final");
    }
    @Test(dataProvider="negativeRaw",groups={"cost-v2","confirmed-negative-raw-rejection"})
    public void manufacturingRejectsAlreadyNegativeRawEvenWhenSalesAllowNegative(String policy)throws Exception{
        CostV2OwnedCase.runNegativePolicy(this,policy,"manufacturing-negative-raw","None",c->{
            String id="CV2-113";c.result.put("caseIds",List.of(id));var raw=c.item("negative-raw",1,10);
            var sales=CostV2GapCasesTest.flow(c,raw);var sale=sales.sell("2");
            CostV2GapCasesTest.saleCost(c,sales.readOwned(sale),"2","10",id);c.snapshot(raw,1,"negative-raw-prerequisite","-1","10",id);
            var values=c.data.itemValues();values.put("isTaxable",false);values.put("itemTax",0);
            values.put("stores",List.of(CostV2OwnedCase.stock(c.data.store(1),0,0)));
            values.put("isManufacturingItem",true);values.put("componentsStoreId",c.data.store(1).id());
            values.put("components",List.of(PurchaseTestData.fields("componentId",raw.id(),"unitId",c.data.unit(1).id(),"requiredQuantity",2)));
            var product=c.data.fixture("negative-raw-product","Items",values);
            var rawBefore=c.data.read(raw).get("stores");var productBefore=c.data.read(product).get("stores");
            var flow=new CostV2WarehouseFlow(c.driver,ref(product),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.MANUFACTURING);
            c.dependencies.add(flow);var attempt=flow.rejectQuantity("2",LocalDate.now(ZoneId.of("Africa/Cairo")));
            c.result.put("negativeRawManufacturingAttempt",attempt);
            if(!Boolean.TRUE.equals(attempt.get("rejected")))c.differences.add("Manufacturing accepted already-negative raw");
            if(!Objects.equals(c.data.read(raw).get("stores"),rawBefore))c.differences.add("Rejected manufacturing changed negative raw");
            if(!Objects.equals(c.data.read(product).get("stores"),productBefore))c.differences.add("Rejected manufacturing changed output");
            c.snapshot(product,1,"negative-raw-output-unchanged","0","0",id);
            c.snapshot(raw,1,"negative-raw-final","-1","10",id);
        });
    }
    @DataProvider public Object[][] preventedOutwards()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-138","CV2-139"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"prevent-negative-outward-"+id,"prevent-negative-final"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="preventedOutwards",groups={"cost-v2","configured-prevent-negative"})
    public void exchangeAndDamageCannotExceedStockWhenNegativeIsPrevented(String policy,String id)throws Exception{
        CostV2OwnedCase.runNegativePolicy(this,policy,"prevent-negative-outward-"+id,"Error",c->{
            c.result.put("caseIds",List.of(id));var item=c.item("prevent-negative-outward",2,10);var control=c.item("prevent-negative-control",17,7);
            var before=c.data.read(item).get("stores");
            var flow=new CostV2WarehouseFlow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.customer()),
                    id.equals("CV2-139")?CostV2WarehouseFlow.Mode.DAMAGE:CostV2WarehouseFlow.Mode.EXCHANGE);
            c.dependencies.add(flow);var attempt=flow.rejectQuantity("3",LocalDate.now(ZoneId.of("Africa/Cairo")));
            c.result.put("aboveAvailableOutward",attempt);
            if(!Boolean.TRUE.equals(attempt.get("rejected")))c.differences.add("Outward above stock was accepted under Error policy");
            if(!Objects.equals(c.data.read(item).get("stores"),before))c.differences.add("Rejected outward changed stock");
            c.snapshot(control,1,"prevent-negative-control-unchanged","17","7",id);
            c.snapshot(item,1,"prevent-negative-final","2","10",id);
        });
    }
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}
