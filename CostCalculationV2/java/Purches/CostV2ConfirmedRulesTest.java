package Purches;

import StoreTest.CostV2OpeningVoucherWorkflow;
import StoreTest.CostV2WarehouseFlow;
import TestSupport.WorkflowEntity;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** User-confirmed r6 rules, reusing native workflow owners and per-case replay exclusions. */
public final class CostV2ConfirmedRulesTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] receivingLimit()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"confirmed-receiving-limit","confirmed-receiving-final");
    }
    @Test(dataProvider="receivingLimit",groups={"cost-v2","confirmed-source-limits"})
    public void receivingCannotExceedRemainingPurchaseQuantity(String policy)throws Exception{
        CostV2OwnedCase.runIndirectPurchases(this,policy,"confirmed-receiving-limit",c->{
            String id="CV2-083";c.result.put("caseIds",List.of(id));var item=c.item("receiving-limit",0,0);
            var source=new CostV2PurchaseGaps(c).create(item,"10","20",today());
            var original=c.data.read(source);var control=c.item("receiving-limit-control",17,7);
            var page=new Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage(c.driver);
            page.puOpenLinkedReceipt(c.data.supplier().name(),original.get("code").toString(),source.id());
            var receipts=new CostV2OpeningVoucherWorkflow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.agent()),c.output);
            c.dependencies.add(receipts);var partial=receipts.receivePurchase(source.id(),"4");
            var sourceAfterPartial=c.data.read(source);
            var before=c.data.read(item).get("stores");var receiptBefore=receipts.read(partial);
            c.result.put("partialReceiptBeforeExcessAttempt",receiptBefore);c.persist();
            c.snapshot(item,1,"before-excess-receipt","4","20",id);
            page.puOpenLinkedReceipt(c.data.supplier().name(),original.get("code").toString(),source.id());
            var attempt=receipts.rejectPurchaseQuantity(source.id(),"7");c.result.put("excessReceipt",attempt);
            if(!Boolean.TRUE.equals(attempt.get("rejected")))c.differences.add("Excess receiving quantity was saved");
            if(!Objects.equals(c.data.read(item).get("stores"),before))c.differences.add("Rejected receipt changed stock");
            Assert.assertEquals(receipts.read(partial),receiptBefore,"Excess attempt changed first receipt");
            var sourceAfterExcess=c.data.read(source);c.result.put("sourceAfterPartialReceipt",sourceAfterPartial);c.result.put("sourceAfterExcessAttempt",sourceAfterExcess);
            Assert.assertTrue(CostV2SourceDocument.differences(original,sourceAfterExcess).isEmpty(),"Excess attempt changed source purchase financial fields");
            var beforeLine=(Map<?,?>)((List<?>)sourceAfterPartial.get("lines")).getFirst();var afterLine=(Map<?,?>)((List<?>)sourceAfterExcess.get("lines")).getFirst();
            Assert.assertEquals(afterLine.get("consumedQuantity"),beforeLine.get("consumedQuantity"),"Excess attempt changed remaining source quantity");
            c.snapshot(control,1,"receiving-control-unchanged","17","7",id);
            c.snapshot(item,1,"confirmed-receiving-final","4","20",id);
        });
    }
    @DataProvider public Object[][] rawLimit()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"confirmed-manufacturing-insufficient","confirmed-manufacturing-final");
    }
    @Test(dataProvider="rawLimit",groups={"cost-v2","confirmed-manufacturing-limits"})
    public void insufficientRawRejectsEntireManufacturing(String policy)throws Exception{
        CostV2OwnedCase.runNegativePolicy(this,policy,"confirmed-manufacturing-insufficient","Error",c->{
            String id="CV2-111";c.result.put("caseIds",List.of(id));var raw=c.item("insufficient-raw",3,10);
            var values=c.data.itemValues();values.put("isTaxable",false);values.put("itemTax",0);
            values.put("stores",List.of(CostV2OwnedCase.stock(c.data.store(1),0,0)));
            values.put("isManufacturingItem",true);values.put("componentsStoreId",c.data.store(1).id());
            values.put("components",List.of(PurchaseTestData.fields("componentId",raw.id(),"unitId",c.data.unit(1).id(),"requiredQuantity",2)));
            var product=c.data.fixture("insufficient-product","Items",values);var control=c.item("manufacturing-limit-control",17,7);
            var rawBefore=c.data.read(raw).get("stores");var productBefore=c.data.read(product).get("stores");
            var flow=new CostV2WarehouseFlow(c.driver,ref(product),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.MANUFACTURING);
            c.dependencies.add(flow);var attempt=flow.rejectQuantity("2",today());c.result.put("insufficientManufacturing",attempt);
            if(!Boolean.TRUE.equals(attempt.get("rejected")))c.differences.add("Manufacturing consumed more raw than available");
            if(!Objects.equals(c.data.read(raw).get("stores"),rawBefore))c.differences.add("Rejected manufacturing changed raw");
            if(!Objects.equals(c.data.read(product).get("stores"),productBefore))c.differences.add("Rejected manufacturing changed product");
            c.snapshot(control,1,"manufacturing-control-unchanged","17","7",id);
            c.snapshot(product,1,"confirmed-manufacturing-product","0","0",id);
            c.snapshot(raw,1,"confirmed-manufacturing-final","3","10",id);
        });
    }
    @DataProvider public Object[][] ordering()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-062","CV2-192"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"confirmed-order-"+id,"confirmed-order-final"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="ordering",groups={"cost-v2","confirmed-creation-order"})
    public void sameDatePurchaseOrderUsesCreationSequence(String policy,String id)throws Exception{
        CostV2OwnedCase.run(this,policy,"confirmed-order-"+id,c->{
            c.result.put("caseIds",List.of(id));var item=c.item("creation-order",0,0);var purchases=new CostV2PurchaseGaps(c);
            var first=purchases.create(item,"10","10",today());var second=purchases.create(item,"10","30",today());
            c.result.put("creationSequence",List.of(first.id(),second.id()));c.result.put("orderingBasis","User: document creation time; sequential native saves on the same document date");
            c.snapshot(item,1,"same-date-before-edit","20",policy.equals("LastPrice")?"30":"20",id);
            if(id.equals("CV2-192")&&!purchases.editPrice(first,item,"20")){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","first-purchase-edit-unavailable","caseIds",List.of(id),"status","Blocked",
                        "reason","User permits historical edits; current native action is unavailable. No forced update or pass.")));c.persist();return;
            }
            var a=c.data.read(first);var b=c.data.read(second);c.result.put("firstPurchaseAfter",a);c.result.put("secondPurchaseAfter",b);
            Assert.assertEquals(CostV2OwnedCase.number(((Map<?,?>)((List<?>)a.get("lines")).getFirst()).get("price")).intValueExact(),id.equals("CV2-192")?20:10);
            Assert.assertEquals(CostV2OwnedCase.number(((Map<?,?>)((List<?>)b.get("lines")).getFirst()).get("price")).intValueExact(),30);
            String cost=policy.equals("LastPrice")?"30":id.equals("CV2-192")?"25":"20";
            var sales=CostV2GapCasesTest.flow(c,item);var sale=sales.sell("4");
            CostV2GapCasesTest.saleCost(c,CostV2GapCasesTest.settledSale(c,sales,sale,"4",cost),"4",cost,id);
            c.snapshot(item,1,"confirmed-order-final","16",cost,id);
        });
    }
    private static LocalDate today(){return LocalDate.now(ZoneId.of("Africa/Cairo"));}
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}
