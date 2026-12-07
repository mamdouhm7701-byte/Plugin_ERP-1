package Purches;

import StoreTest.CostV2WarehouseFlow;
import TestSupport.WorkflowEntity;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.testng.annotations.*;

/** Missing independent exchange/damage cases; each ID/policy has its own completion checkpoint. */
public final class CostV2OutwardCasesTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] sameWarehouse()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"same-warehouse-transfer","same-warehouse-final");
    }
    @Test(dataProvider="sameWarehouse",groups={"cost-v2","same-warehouse-transfer"})
    public void sameWarehouseTransferIsRejectedWithoutStockEffect(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"same-warehouse-transfer",c->{
            String id="CV2-128";c.result.put("caseIds",List.of(id));var item=c.item("same-store-transfer",100,10);
            var flow=new CostV2WarehouseFlow(c.driver,ref(item),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.TRANSFER);
            c.dependencies.add(flow);var rejection=flow.rejectSameWarehouse();c.result.put("sameWarehouseNativeRejection",rejection);
            c.steps.add(new LinkedHashMap<>(Map.of("phase","same-warehouse-native-rejection","caseIds",List.of(id),"numericalStatus","Matched",
                    "assertionBasis","Existing StoreInputValidation.sameStore native rejection; no saved movement or service bypass")));
            c.snapshot(item,1,"same-warehouse-final","100","10",id);
        });
    }
    @DataProvider public Object[][] dateEdit()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"purchase-date-outward-history","outward-history-final");
    }
    @Test(dataProvider="dateEdit",groups={"cost-v2","purchase-date-outward-history"})
    public void changedPurchaseDateRecalculatesExchangeAndDamage(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"purchase-date-outward-history",c->{
            String id="CV2-190";c.result.put("caseIds",List.of(id));var item=c.item("outward-date-history",0,0);
            var day=LocalDate.now(ZoneId.of("Africa/Cairo")).minusDays(3);var purchases=new CostV2PurchaseGaps(c);
            purchases.create(item,"100","10",day.plusDays(1));var later=purchases.create(item,"100","20",day.plusDays(3));
            var exchange=new CostV2WarehouseFlow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.customer()),CostV2WarehouseFlow.Mode.EXCHANGE);
            var damage=new CostV2WarehouseFlow(c.driver,ref(item),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.DAMAGE);
            c.dependencies.add(exchange);c.dependencies.add(damage);
            var exchanged=exchange.create("4",day.plusDays(2));var damaged=damage.create("3",day.plusDays(2));
            c.result.put("exchangeBeforeDateChange",exchanged);c.result.put("damageBeforeDateChange",damaged);
            String expected=policy.equals("LastPrice")?"20":"15";
            CostV2GapCasesTest.saleCost(c,exchanged,"4",expected,id);CostV2GapCasesTest.saleCost(c,damaged,"3",expected,id);
            if(!purchases.editDate(later,item,day)){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","purchase-date-edit-unavailable","caseIds",List.of(id),
                        "status","Blocked","reason","Native historical date editing unavailable; no forced saved-document mutation")));c.persist();return;
            }
            c.result.put("orderingRule","User r6:creation order purchase100@10,purchase100@20,exchange4,damage3 remains unchanged after date-only edit;Average15,Last20");
            c.result.put("exchangeAfterDateChange",exchange.read());c.result.put("damageAfterDateChange",damage.read());
            CostV2GapCasesTest.saleCost(c,exchange.read(),"4",expected,id);CostV2GapCasesTest.saleCost(c,damage.read(),"3",expected,id);
            c.snapshot(item,1,"outward-history-final","193",expected,id);
        });
    }
    @DataProvider public Object[][] missing()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-133","CV2-134","CV2-135","CV2-136","CV2-137"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"outward-"+id,"saved-sale-cost"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="missing",groups={"cost-v2","independent-outward-cost"})
    public void independentExchangeDamageAndHistoricalCost(String policy,String id)throws Exception{
        CostV2OwnedCase.run(this,policy,"outward-"+id,c->{
            c.result.put("caseIds",List.of(id));boolean purchases=id.equals("CV2-133")||id.equals("CV2-135");
            boolean damage=id.equals("CV2-136")||id.equals("CV2-137");boolean edit=id.equals("CV2-134")||id.equals("CV2-137");
            var item=c.item("outward-"+id,purchases?0:100,purchases?0:10);
            var today=LocalDate.now(ZoneId.of("Africa/Cairo"));String cost="10";
            if(purchases){
                var p=new CostV2PurchaseGaps(c);p.create(item,"10","10",today.minusDays(3));p.create(item,"10","30",today.minusDays(1));
                cost=policy.equals("LastPrice")?"30":"20";
            }
            var flow=new CostV2WarehouseFlow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.customer()),
                    damage?CostV2WarehouseFlow.Mode.DAMAGE:CostV2WarehouseFlow.Mode.EXCHANGE);
            c.dependencies.add(flow);var document=flow.create("4",id.equals("CV2-135")?today.minusDays(2):today);
            if(edit){
                try{document=flow.edit("6");}
                finally{c.result.put("movementEditEvidence",flow.editEvidence());c.persist();}
            }
            String stockCost=cost;
            c.snapshot(item,1,"outward-stock",purchases?"16":edit?"94":"96",stockCost,id);
            CostV2GapCasesTest.saleCost(c,document,edit?"6":"4",cost,id);
        });
    }
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}
