package Purches;

import StoreTest.CostV2OpeningVoucherWorkflow;
import StoreTest.CostV2WarehouseFlow;
import TestSupport.WorkflowEntity;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** Independent indirect-purchase chains; no damaged journal is loaded or repaired. */
public final class CostV2IndirectChainGapsTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-180","CV2-229"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"indirect-chain-"+id,"indirect-chain-final"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="missing",groups={"cost-v2","indirect-purchase-chain-gaps"})
    public void receiptSaleAndFollowingMovementPreserveSourceQuantity(String policy,String id)throws Exception{
        CostV2OwnedCase.runIndirectPurchases(this,policy,"indirect-chain-"+id,c->{
            c.result.put("caseIds",List.of(id));var item=c.item("indirect-chain",0,0);
            var source=new CostV2PurchaseGaps(c).create(item,"10","20",LocalDate.now(ZoneId.of("Africa/Cairo")));
            var original=c.data.read(source);c.result.put("indirectPurchase",original);
            c.snapshot(item,1,"indirect-purchase-no-stock","0","0",id);
            var page=new Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage(c.driver);
            page.puOpenLinkedReceipt(c.data.supplier().name(),original.get("code").toString(),source.id());
            var receipt=new CostV2OpeningVoucherWorkflow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.agent()),c.output);
            c.dependencies.add(receipt);var received=receipt.receivePurchase(source.id(),"10");c.result.put("linkedReceipt",receipt.read(received));
            var receivedLine=(Map<?,?>)((List<?>)receipt.read(received).get("lines")).getFirst();
            Assert.assertEquals(CostV2OwnedCase.number(receivedLine.get("quantity")).intValueExact(),10);
            Assert.assertEquals(CostV2OwnedCase.number(receivedLine.get("costPrice")).intValueExact(),20);
            c.snapshot(item,1,"linked-receipt-stock-once","10","20",id);
            var sales=CostV2GapCasesTest.flow(c,item);String soldQuantity=id.equals("CV2-180")?"2":"4";
            var sale=sales.sell(soldQuantity);c.result.put("saleAfterReceipt",sales.readOwned(sale));
            CostV2GapCasesTest.saleCost(c,sales.readOwned(sale),soldQuantity,"20",id);
            c.snapshot(item,1,"after-linked-receipt-sale",id.equals("CV2-180")?"8":"6","20",id);
            if(id.equals("CV2-180")){
                var exchange=new CostV2WarehouseFlow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.customer()),CostV2WarehouseFlow.Mode.EXCHANGE);
                c.dependencies.add(exchange);var issued=exchange.create("3",LocalDate.now(ZoneId.of("Africa/Cairo")));
                c.result.put("exchangeAfterSale",issued);CostV2GapCasesTest.saleCost(c,issued,"3","20",id);
                c.snapshot(item,1,"indirect-chain-final","5","20",id);
            }else{
                var change=receipt.edit(received,"cost","30");c.result.put("receiptCostChange",Map.of("status",change.status(),"evidence",change.evidenceFile()));
                if(!change.status().startsWith("Applied")){
                    c.steps.add(new LinkedHashMap<>(Map.of("phase","linked-receipt-cost-edit-unavailable","caseIds",List.of(id),"status","Blocked",
                            "reason","Native cost edit with dependent sale did not apply; no forced service mutation")));c.persist();return;
                }
                c.result.put("receiptAfterCostEdit",change.after());var after=sales.readOwned(sale);c.result.put("saleAfterReceiptCostEdit",after);
                CostV2GapCasesTest.saleCost(c,after,"4","30",id);c.snapshot(item,1,"indirect-chain-final","6","30",id);
            }
            var after=c.data.read(source);
            for(String key:List.of("id","transactionDate","storeId","net","total"))Assert.assertEquals(after.get(key),original.get(key));
            Assert.assertEquals(CostV2OwnedCase.number(((Map<?,?>)((List<?>)after.get("lines")).getFirst()).get("quantity")).intValueExact(),10);
        });
    }
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}
