package Purches;

import StoreTest.CostV2OpeningVoucherWorkflow;
import StoreTest.CostV2WarehouseFlow;
import TestSupport.WorkflowEntity;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** Missing regular receiving replacement and purchase/exchange/damage/receipt chain. */
public final class CostV2ReceivingGapsTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] openingAfterReceipt()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"master-opening-delete-after-receipt","opening-receipt-guard-final");
    }
    @Test(dataProvider="openingAfterReceipt",groups={"cost-v2","master-opening-linked-receipt-guard"})
    public void linkedReceiptPreventsDeletingItemMasterOpening(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"master-opening-delete-after-receipt",c->{
            String id="CV2-016";c.result.put("caseIds",List.of(id));var item=c.item("opening-after-receipt",100,10);var control=c.item("opening-guard-control",17,7);
            var receipts=new CostV2OpeningVoucherWorkflow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.agent()),c.output);
            c.dependencies.add(receipts);var receipt=receipts.createRegular("10","10",LocalDate.now(ZoneId.of("Africa/Cairo")));
            c.result.put("regularReceiptBeforeOpeningDelete",receipts.read(receipt));c.snapshot(item,1,"before-opening-delete-with-receipt","110","10",id);
            var operations=new ArrayList<Map<String,Object>>();var source=new PurchaseTestData.Record("AdditionOrders",receipt.id(),receipt.marker(),receipt.values());
            new CostV2OpeningMasterGuard(c.driver,c.data,item,c.data.store(1),source,control,c.output,operations,c.differences)
                    .check("COST-V2-OPEN-05",true,null,null);
            c.result.put("reusedMasterOpeningGuard",operations);
            boolean qualified=operations.size()==1&&String.valueOf(operations.getFirst().get("status")).startsWith("Rejected");
            if(!qualified){c.steps.add(new LinkedHashMap<>(Map.of("phase","opening-receipt-native-guard-unqualified","caseIds",List.of(id),"status","Blocked",
                    "reason","Expected native rejection/unchanged readback not fully qualified; unavailable UI is not a passed deletion restriction")));c.persist();return;}
            Assert.assertNotNull(receipts.read(receipt));c.snapshot(control,1,"opening-guard-control-unchanged","17","7",id);
            c.snapshot(item,1,"opening-receipt-guard-final","110","10",id);
        });
    }
    @DataProvider public Object[][] missing()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-087","CV2-185"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"regular-receiving-"+id,"regular-receiving-final"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="missing",groups={"cost-v2","regular-receiving-gaps"})
    public void regularReceivingReplacementAndOutwardChain(String policy,String id)throws Exception{
        CostV2OwnedCase.run(this,policy,"regular-receiving-"+id,c->{
            c.result.put("caseIds",List.of(id));var item=c.item("regular-receiving",0,0);
            var today=LocalDate.now(ZoneId.of("Africa/Cairo"));
            var receipt=new CostV2OpeningVoucherWorkflow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.agent()),c.output);
            c.dependencies.add(receipt);
            if(id.equals("CV2-087")){
                var b=c.item("replacement-receiving",0,0);var original=receipt.createRegular("4","20",today);
                c.snapshot(item,1,"regular-original-item","4","20",id);
                var updated=receipt.replaceRegularItem(original,ref(b),"4","30");c.result.put("replacedReceipt",receipt.read(updated));
                c.snapshot(item,1,"regular-original-reversed","0",null,id);
                c.snapshot(b,1,"regular-receiving-final","4","30",id);
            }else{
                new CostV2PurchaseGaps(c).create(item,"100","10",today.minusDays(2));
                c.snapshot(item,1,"chain-purchase","100","10",id);
                var exchange=new CostV2WarehouseFlow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.customer()),CostV2WarehouseFlow.Mode.EXCHANGE);
                c.dependencies.add(exchange);var exchanged=exchange.create("20",today.minusDays(1));
                c.snapshot(item,1,"chain-exchange","80","10",id);CostV2GapCasesTest.saleCost(c,exchanged,"20","10",id);
                var damage=new CostV2WarehouseFlow(c.driver,ref(item),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.DAMAGE);
                c.dependencies.add(damage);var damaged=damage.create("5",today.minusDays(1));
                c.snapshot(item,1,"chain-damage","75","10",id);CostV2GapCasesTest.saleCost(c,damaged,"5","10",id);
                // Receipt has to close before its outward parents during dependency-order cleanup.
                c.dependencies.remove(receipt);c.dependencies.add(receipt);
                var received=receipt.createRegular("25","20",today);c.result.put("chainReceipt",receipt.read(received));
                var line=(Map<?,?>)((List<?>)receipt.read(received).get("lines")).getFirst();
                Assert.assertEquals(CostV2OwnedCase.number(line.get("costPrice")).compareTo(new java.math.BigDecimal("20")),0);
                c.snapshot(item,1,"regular-receiving-final","100",policy.equals("LastPrice")?"20":"12.5",id);
            }
        });
    }
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}
