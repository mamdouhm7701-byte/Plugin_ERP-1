package Purches;

import StoreTest.*;
import TestSupport.WorkflowEntity;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.json.JSONObject;
import org.testng.annotations.*;

/** Reuse count/adjustment workflow with caller-owned historical sources; closed audit is retained. */
public final class CostV2StocktakingChainTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-057","CV2-117","CV2-118","CV2-184","CV2-231"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"count-chain-"+id,"count-chain-observed"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="missing",groups={"cost-v2","stocktaking-source-chains","retained-inventory-audit"})
    public void historicalSourceAndOwnedStocktakingHaveOneAdjustmentEach(String policy,String id)throws Exception{
        CostV2OwnedCase.runNegativePolicy(this,policy,"count-chain-"+id,"None",c->{
            c.result.put("caseIds",List.of(id));boolean empty=id.equals("CV2-117"),negative=id.equals("CV2-118");
            var item=c.item("count-chain",negative?2:0,negative?10:0);var day=LocalDate.now(ZoneId.of("Africa/Cairo"));
            var purchases=new CostV2PurchaseGaps(c);String start="0",counted="5";BigDecimal knownCost=null;
            if(negative){
                var sales=CostV2GapCasesTest.flow(c,item);var sale=sales.sell("5");
                CostV2GapCasesTest.saleCost(c,sales.readOwned(sale),"5","10",id);c.snapshot(item,1,"negative-before-count","-3","10",id);
                start="-3";counted="2";
            }else if(!empty){
                purchases.create(item,"100","10",day);
                if(id.equals("CV2-057")){
                    var outward=new CostV2WarehouseFlow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.customer()),CostV2WarehouseFlow.Mode.EXCHANGE);
                    c.dependencies.add(outward);CostV2GapCasesTest.saleCost(c,outward.create("20",day),"20","10",id);
                    var receipt=new CostV2OpeningVoucherWorkflow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.agent()),c.output);
                    c.dependencies.add(receipt);var received=receipt.createRegular("10","20",day);c.result.put("receiptBeforeCount",receipt.read(received));
                    start="90";counted="92";
                    c.result.put("beforeSurplusCostBasis","After100@10,issue20@10,receipt10@20:quantity90,value1000;Average1000/90,Last20. Surplus valuation is independently unresolved.");
                }else if(id.equals("CV2-184")){
                    var sales=CostV2GapCasesTest.flow(c,item);var sale=sales.sell("20");CostV2GapCasesTest.saleCost(c,sales.readOwned(sale),"20","10",id);
                    start="80";counted="85";knownCost=BigDecimal.TEN;
                }else {start="100";counted="90";knownCost=BigDecimal.TEN;}
            }
            c.snapshot(item,1,"before-owned-count-chain",start,knownCost==null?null:knownCost.toPlainString(),id);
            // No cleanup removes sources linked to a closed or uncertain inventory audit.
            c.retainInventoryAudit();var count=new CostV2Stocktaking(c.driver,c.output);
            if(id.equals("CV2-184"))count.executeBorrowedDeletion(policy,ref(c.data.store(1)),ref(item),item.values(),new BigDecimal(start),new BigDecimal(counted),knownCost,id);
            else count.executeBorrowed(policy,ref(c.data.store(1)),ref(item),item.values(),new BigDecimal(start),new BigDecimal(counted),knownCost,id);
            var child=new JSONObject(Files.readString(c.output.resolve("stocktaking-result.json")));
            if(!child.optBoolean("checksCompleted")||!child.getJSONArray("differences").isEmpty())
                throw new AssertionError("Owned count did not complete independent stock and complete-pagination adjustment checks");
            if(id.equals("CV2-231")){
                var following=purchases.create(item,"10","20",day);c.result.put("purchaseAfterCountShortage",c.data.read(following));
                c.snapshot(item,1,"shortage-then-purchase","100",policy.equals("LastPrice")?"20":"11",id);
            }else c.snapshot(item,1,"after-owned-count-chain",id.equals("CV2-184")?"80":counted,knownCost==null?null:knownCost.toPlainString(),id);
            boolean valuationUnresolved=knownCost==null;
            var end=new LinkedHashMap<String,Object>();end.put("phase","count-chain-observed");end.put("caseIds",List.of(id));
            end.put("numericalStatus",valuationUnresolved?"Observed":"Matched");end.put("auditOwnerRetention",true);
            if(valuationUnresolved){end.put("status","Blocked");end.put("reason","Quantity/adjustment chain qualified; surplus/no-history/negative-to-positive count valuation is recorded, not adopted as intended financial behavior");}
            c.steps.add(end);c.persist();
        });
    }
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}
