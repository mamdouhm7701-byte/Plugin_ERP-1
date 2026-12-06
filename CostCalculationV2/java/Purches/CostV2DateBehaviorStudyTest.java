package Purches;

import Invoice.CostV2SalesEdits;
import StoreTest.CostV2OpeningVoucherWorkflow;
import TestSupport.WorkflowEntity;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** Date behavior is recorded separately from unconfirmed date/creation-time valuation precedence. */
public final class CostV2DateBehaviorStudyTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] futureSale()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"future-sale-behavior","future-sale-observed");
    }
    @Test(dataProvider="futureSale",groups={"cost-v2","future-date-behavior-study"})
    public void observeFutureSaleEffectWithoutAdoptingItAsAnApprovedRule(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"future-sale-behavior",c->{
            String id="CV2-097";c.result.put("caseIds",List.of(id));var item=c.item("future-sale-behavior",100,10);var control=c.item("future-control",17,7);
            var date=today().plusDays(1);var sales=CostV2GapCasesTest.flow(c,item);var sale=sales.sell("4",date);var saved=sales.readOwned(sale);
            c.result.put("futureSale",saved);Assert.assertTrue(saved.get("transactionDate").toString().startsWith(date.toString()));
            CostV2GapCasesTest.saleCost(c,saved,"4","10",id);c.result.put("stockImmediatelyAfterFutureSale",c.readStock(item,1));
            c.snapshot(control,1,"future-control-unchanged","17","7",id);
            observed(c,id,"future-sale-observed","Future date is persisted and known cost10 checked; whether future-dated sales affect today's balance is recorded, not inferred as the intended timing rule.");
        });
    }
    @DataProvider public Object[][] backdatedReturn()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"backdated-return-behavior","backdated-return-observed");
    }
    @Test(dataProvider="backdatedReturn",groups={"cost-v2","return-date-behavior-study"})
    public void observeBackdatedReturnValuationWithoutChoosingDocumentDayOrExecutionDay(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"backdated-return-behavior",c->{
            String id="CV2-102";c.result.put("caseIds",List.of(id));var item=c.item("backdated-return",0,0);var purchases=new CostV2PurchaseGaps(c);
            var firstDay=today().minusDays(3);purchases.create(item,"10","10",firstDay);
            var sales=CostV2GapCasesTest.flow(c,item);var sale=sales.sell("4",firstDay.plusDays(1));var original=sales.readOwned(sale);
            purchases.create(item,"10","30",today());var returns=CostV2GapCasesTest.flow(c,item);var returned=returns.returnPart(sale,"1");
            var before=returns.readOwned(returned);c.result.put("returnBeforeDateChange",before);
            String currentCost=policy.equals("LastPrice")?"30":"22.5";
            // Creation sequence:10@10, sale4@10,10@30 =>16 units/value360 (Average22.5).
            CostV2GapCasesTest.saleCost(c,original,"4","10",id);
            CostV2GapCasesTest.saleCost(c,before,"1",currentCost,id);
            c.snapshot(item,1,"return-before-date-edit","17",currentCost,id);
            var after=new CostV2SalesEdits(c.driver,returns,item.name()).edit(returned,"date",firstDay.plusDays(1).toString());
            if(Boolean.TRUE.equals(after.get("costEditBlocked"))){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","return-date-unavailable","caseIds",List.of(id),"status","Blocked",
                        "reason","Native saved-return date action unavailable; no forced change")));c.persist();return;
            }
            c.result.put("returnAfterDateChange",after);c.result.put("originalSaleBefore",original);c.result.put("originalSaleAfter",sales.readOwned(sale));
            Assert.assertTrue(after.get("transactionDate").toString().startsWith(firstDay.plusDays(1).toString()));
            CostV2GapCasesTest.saleCost(c,after,"1",currentCost,id);
            CostV2GapCasesTest.saleCost(c,sales.readOwned(sale),"4","10",id);
            c.snapshot(item,1,"backdated-return-quantity","17",currentCost,id);
            c.result.put("backdatedReturnOracle","User-confirmed creation order: changing the saved return document date cannot move its creation before the second purchase. Average22.5/Last30, original sale remains10.");
            c.steps.add(new LinkedHashMap<>(Map.of("phase","backdated-return-observed","caseIds",List.of(id),"numericalStatus","Matched")));c.persist();
        });
    }
    @DataProvider public Object[][] receiptDate()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"linked-receipt-before-source","receipt-before-source-observed");
    }
    @Test(dataProvider="receiptDate",groups={"cost-v2","linked-receipt-date-study"})
    public void observeLinkedReceiptDateBeforeItsSourceWithoutAssumingAcceptance(String policy)throws Exception{
        CostV2OwnedCase.runIndirectPurchases(this,policy,"linked-receipt-before-source",c->{
            String id="CV2-084";c.result.put("caseIds",List.of(id));var item=c.item("receipt-before-source",0,0);
            var source=new CostV2PurchaseGaps(c).create(item,"10","20",today().minusDays(1));var original=c.data.read(source);
            var page=new Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage(c.driver);
            page.puOpenLinkedReceipt(c.data.supplier().name(),original.get("code").toString(),source.id());
            var receipts=new CostV2OpeningVoucherWorkflow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.agent()),c.output);
            c.dependencies.add(receipts);var receipt=receipts.receivePurchase(source.id(),"4");
            var sourceBeforeDateEdit=c.data.read(source);
            Assert.assertTrue(CostV2SourceDocument.differences(original,sourceBeforeDateEdit).isEmpty(),"Receiving changed source purchase financial fields");
            var changed=receipts.editDate(receipt,today().minusDays(2));
            c.result.put("receiptBeforeSourceDateAttempt",Map.of("status",changed.status(),"evidence",changed.evidenceFile()));
            if(!changed.status().startsWith("Applied")&&!changed.status().startsWith("Rejected")){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","receipt-date-unavailable","caseIds",List.of(id),"status","Blocked",
                        "reason","Native linked-receipt date editing unavailable; no acceptance/rejection rule inferred")));c.persist();return;
            }
            var sourceAfterDateEdit=c.data.read(source);c.result.put("purchaseBeforeReceiptDateEdit",sourceBeforeDateEdit);c.result.put("purchaseAfterReceiptDateEdit",sourceAfterDateEdit);
            Assert.assertTrue(CostV2SourceDocument.differences(original,sourceAfterDateEdit).isEmpty(),"Receipt date editing changed source purchase financial fields");
            Assert.assertEquals(((Map<?,?>)((List<?>)sourceAfterDateEdit.get("lines")).getFirst()).get("consumedQuantity"),
                    ((Map<?,?>)((List<?>)sourceBeforeDateEdit.get("lines")).getFirst()).get("consumedQuantity"),"Date-only edit changed linked consumed quantity");
            c.snapshot(item,1,"receipt-date-stock-unchanged","4","20",id);
            observed(c,id,"receipt-before-source-observed","Native date outcome is preserved; independent stock/source checks do not approve permitting or prohibiting receipt dates before their purchase source.");
        });
    }
    private static void observed(CostV2OwnedCase c,String id,String phase,String reason)throws Exception{
        c.steps.add(new LinkedHashMap<>(Map.of("phase",phase,"caseIds",List.of(id),"numericalStatus","Observed","status","Blocked","reason",reason)));c.persist();
    }
    private static LocalDate today(){return LocalDate.now(ZoneId.of("Africa/Cairo"));}
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}
