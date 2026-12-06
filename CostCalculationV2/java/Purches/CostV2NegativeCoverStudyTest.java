package Purches;

import StoreTest.CostV2OpeningVoucherWorkflow;
import TestSupport.WorkflowEntity;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** Bounded behavioral study: record coverage of negative stock, never turn observed valuation into an oracle. */
public final class CostV2NegativeCoverStudyTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-059","CV2-086","CV2-183"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"negative-cover-study-"+id,"negative-cover-observed"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="missing",groups={"cost-v2","negative-cover-behavior-study"})
    public void observeNegativeCoverWithoutInventingPositiveTransitionValuation(String policy,String id)throws Exception{
        CostV2OwnedCase.runNegativePolicy(this,policy,"negative-cover-study-"+id,"None",c->{
            c.result.put("caseIds",List.of(id));var item=c.item("negative-cover-study",2,10);var control=c.item("negative-cover-control",17,7);
            var sales=CostV2GapCasesTest.flow(c,item);var sale=sales.sell(id.equals("CV2-183")?"7":"5");
            var saleBefore=sales.readOwned(sale);c.result.put("negativeSaleBeforeCover",saleBefore);
            CostV2GapCasesTest.saleCost(c,saleBefore,id.equals("CV2-183")?"7":"5","10",id);
            c.snapshot(item,1,"negative-before-cover",id.equals("CV2-183")?"-5":"-3","10",id);
            var day=LocalDate.now(ZoneId.of("Africa/Cairo"));
            if(id.equals("CV2-086")){
                var receipts=new CostV2OpeningVoucherWorkflow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.agent()),c.output);
                c.dependencies.add(receipts);var receipt=receipts.createRegular("10","20",day);c.result.put("coverReceipt",receipts.read(receipt));
            }else {
                var purchases=new CostV2PurchaseGaps(c);
                if(id.equals("CV2-183")){
                    var partial=purchases.create(item,"2","20",day);c.result.put("partialCoverPurchase",c.data.read(partial));
                    c.snapshot(item,1,"partially-covered-negative","-3",null,id);
                    var saleAfterPartial=sales.readOwned(sale);c.result.put("saleAfterPartialCover",saleAfterPartial);
                    CostV2GapCasesTest.saleCost(c,saleAfterPartial,"7","10",id);
                    var complete=purchases.create(item,"3","20",day);c.result.put("completeCoverPurchase",c.data.read(complete));
                }else {var purchase=purchases.create(item,"10","20",day);c.result.put("coverPurchase",c.data.read(purchase));}
            }
            c.snapshot(item,1,"covered-quantity",id.equals("CV2-183")?"0":"7",null,id);
            var after=c.readStock(item,1);c.result.put("observedStockAfterCover",after);var saleAfter=sales.readOwned(sale);c.result.put("saleAfterCover",saleAfter);
            CostV2GapCasesTest.saleCost(c,saleAfter,id.equals("CV2-183")?"7":"5","10",id);
            var sourceLine=(Map<?,?>)((List<?>)saleAfter.get("lines")).getFirst();
            Assert.assertEquals(CostV2OwnedCase.number(sourceLine.get("costPrice")).intValueExact(),10);
            c.snapshot(control,1,"cover-control-unchanged","17","7",id);
            c.steps.add(new LinkedHashMap<>(Map.of("phase","negative-cover-observed","caseIds",List.of(id),"numericalStatus","Observed",
                    "status","Blocked","reason","Quantity and known pre-cover day cost checked. Post-cover valuation and any repricing of past sales are observations only; require independent intended-rule decision after comparing both policies.",
                    "observedUnitCost",after.get("costPrice"))));c.persist();
        });
    }
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}
