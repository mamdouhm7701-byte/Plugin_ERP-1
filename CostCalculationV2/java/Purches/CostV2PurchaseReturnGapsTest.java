package Purches;

import Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** Returns retain source prices; stock valuation uses the owner-confirmed current cost. */
public final class CostV2PurchaseReturnGapsTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] valuationStudy()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-140","CV2-144"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"purchase-return-study-"+id,"purchase-return-observed"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="valuationStudy",groups={"cost-v2","purchase-return-valuation-study"})
    public void observeChangedCostAndUnreceivedIndirectPurchaseReturnValuation(String policy,String id)throws Exception{
        CostV2OwnedCase.Scenario scenario=c->{
            c.result.put("caseIds",List.of(id));boolean indirect=id.equals("CV2-144");var item=c.item("return-valuation-study",0,0);
            var day=LocalDate.now(ZoneId.of("Africa/Cairo"));var purchases=new CostV2PurchaseGaps(c);
            var source=purchases.create(item,"10",indirect?"20":"10",day);var original=c.data.read(source);
            if(!indirect)purchases.create(item,"10","30",day);
            c.snapshot(item,1,"before-return-valuation-study",indirect?"0":"20",indirect?"0":policy.equals("LastPrice")?"30":"20",id);
            var page=new PurchaseModulePage(c.driver);page.puLinkedReturn(source.id(),item.name());
            if(page.puLineReadOnly(item.name(),"الكمية")){blocked(c,"linked-return-study-quantity-unavailable",id);return;}
            String marker="QA-PU-return-study-"+UUID.randomUUID().toString().substring(0,12);
            page.puCapture(marker,c.data.store(1).id(),item.id(),"ReturnPurchases");page.puNotes(marker);page.puQuantity(item.name(),"4");
            var returned=save(c,page,marker,null);var stored=c.data.read(returned);c.result.put("returnValuationDocument",stored);
            Assert.assertEquals(returned.values().get("sourceTransactionId"),source.id(),"Native return must send the exact owned purchase source");
            var lines=(List<?>)stored.get("lines");Assert.assertEquals(lines.size(),1);var line=(Map<?,?>)lines.getFirst();
            Assert.assertEquals(line.get("itemId"),item.id());Assert.assertEquals(CostV2OwnedCase.number(line.get("quantity")).intValueExact(),4);
            Assert.assertEquals(CostV2OwnedCase.number(line.get("price")).intValueExact(),indirect?20:10);
            var sourceAfter=c.data.read(source);var changes=CostV2SourceDocument.differences(original,sourceAfter);
            c.result.put("purchaseSourceBeforeReturn",original);c.result.put("purchaseSourceAfterReturn",sourceAfter);c.result.put("sourceFinancialDifferences",changes);
            Assert.assertTrue(changes.isEmpty(),"Linked return changed original purchase financial fields: "+changes);
            if(!indirect&&policy.equals("PricesAverage")){
                c.result.put("returnValuationRule","OWNER-CONFIRMED-20261207: current cost at return time; source commercial price remains unchanged");
                c.snapshot(item,1,"purchase-return-observed","16","20",id);
            }
            else if(!indirect)c.snapshot(item,1,"changed-cost-return-quantity","16",null,id);
            c.result.put("stockAfterReturnValuationStudy",c.readStock(item,1));
            if(indirect)c.steps.add(new LinkedHashMap<>(Map.of("phase","purchase-return-observed","caseIds",List.of(id),"numericalStatus","Observed","status","Blocked",
                    "reason","Unreceived indirect purchase and source-linked return are persisted; whether inventory changes before a linked stock movement remains unconfirmed.")));
            else if(!policy.equals("PricesAverage"))c.steps.add(new LinkedHashMap<>(Map.of("phase","purchase-return-observed","caseIds",List.of(id),"numericalStatus","Observed","status","Blocked",
                    "reason","Owner confirmation covers current average valuation; the distinct LastPrice valuation rule is not inferred from it.")));
            c.persist();
        };
        if(id.equals("CV2-144"))CostV2OwnedCase.runIndirectPurchases(this,policy,"purchase-return-study-"+id,scenario);
        else CostV2OwnedCase.run(this,policy,"purchase-return-study-"+id,scenario);
    }
    @DataProvider public Object[][] remainingLimit()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"confirmed-purchase-return-limit","confirmed-purchase-return-final");
    }
    @Test(dataProvider="remainingLimit",groups={"cost-v2","confirmed-source-limits"})
    public void cumulativePurchaseReturnsCannotExceedSourceQuantity(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"confirmed-purchase-return-limit",c->{
            String id="CV2-143";c.result.put("caseIds",List.of(id));var item=c.item("cumulative-purchase-return-limit",0,0);
            var source=new CostV2PurchaseGaps(c).create(item,"10","10",LocalDate.now(ZoneId.of("Africa/Cairo")));
            var original=c.data.read(source);var page=new PurchaseModulePage(c.driver);
            page.puLinkedReturn(source.id(),item.name());
            if(page.puLineReadOnly(item.name(),"الكمية")){blocked(c,"first-return-quantity-unavailable",id);return;}
            String marker="QA-PU-return-limit-first-"+UUID.randomUUID().toString().substring(0,12);
            page.puCapture(marker,c.data.store(1).id(),item.id(),"ReturnPurchases");page.puNotes(marker);page.puQuantity(item.name(),"4");
            var partial=save(c,page,marker,null);var before=c.data.read(partial);
            Assert.assertEquals(partial.values().get("sourceTransactionId"),source.id(),"First partial return must retain the owned source");
            var sourceAfterPartial=c.data.read(source);
            c.snapshot(item,1,"before-cumulative-return-excess","6","10",id);
            var identities=c.data.documentIdentities();page.puLinkedReturn(source.id(),item.name());
            if(page.puLineReadOnly(item.name(),"الكمية")){blocked(c,"second-return-quantity-unavailable",id);return;}
            String excess="QA-PU-return-limit-excess-"+UUID.randomUUID().toString().substring(0,12);
            page.puCapture(excess,c.data.store(1).id(),item.id(),"ReturnPurchases");page.puNotes(excess);
            boolean disabled=false;String feedback="";
            try {
                page.puQuantity(item.name(),"7");disabled=page.puSaveDisabled();
                if(!disabled){page.puSave(false);page.puWaitSaveOutcome();page.puSettled();}
                if(!disabled&&page.puSaves().isEmpty()&&page.puSaveErrors().equals("[]"))feedback=page.puValidation();
            } finally {
                c.data.rememberAttempts(page.puAttempts(),page.puSaves(),excess);
                for(var saved:page.puSaves()) {
                    Assert.assertEquals(saved.get("endpoint"),"ReturnPurchases");
                    c.data.track("ReturnPurchases",saved.get("id"),excess,(Map<String,Object>)saved.get("values"));
                }
                c.result.put("excessPurchaseReturn",Map.of("attemptedQuantity",7,"maximumRemaining",6,
                        "capturedSaves",page.puSaves(),"saveErrors",page.puSaveErrors()));c.persist();
            }
            boolean rejected=page.puSaves().isEmpty()&&(disabled||!feedback.isBlank()||!page.puSaveErrors().equals("[]"));
            c.result.put("excessPurchaseReturnFeedback",feedback);
            if(!rejected)c.differences.add("Cumulative purchase return excess was saved or lacked explicit rejection");
            if(page.puSaves().isEmpty())c.data.verifyNoNewDocuments(identities);
            Assert.assertEquals(c.data.read(partial),before,"Excess attempt changed first return");
            var sourceAfterExcess=c.data.read(source);c.result.put("purchaseSourceAfterPartialReturn",sourceAfterPartial);c.result.put("purchaseSourceAfterExcessAttempt",sourceAfterExcess);
            Assert.assertTrue(CostV2SourceDocument.differences(original,sourceAfterExcess).isEmpty(),"Excess attempt changed source purchase financial fields");
            var beforeLine=(Map<?,?>)((List<?>)sourceAfterPartial.get("lines")).getFirst();var afterLine=(Map<?,?>)((List<?>)sourceAfterExcess.get("lines")).getFirst();
            Assert.assertEquals(afterLine.get("consumedQuantity"),beforeLine.get("consumedQuantity"),"Excess attempt changed source returned quantity");
            c.snapshot(item,1,"confirmed-purchase-return-final","6","10",id);
        });
    }
    @DataProvider public Object[][] returnSale()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"purchase-return-sale-chain","purchase-return-sale-final");
    }
    @Test(dataProvider="returnSale",groups={"cost-v2","purchase-return-sale-chain"})
    public void purchaseReturnThenSaleHasOneStockEffectEach(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"purchase-return-sale-chain",c->{
            String id="CV2-228";c.result.put("caseIds",List.of(id));var item=c.item("purchase-return-sale",0,0);
            var source=new CostV2PurchaseGaps(c).create(item,"20","10",LocalDate.now(ZoneId.of("Africa/Cairo")));
            var original=c.data.read(source);var page=new PurchaseModulePage(c.driver);page.puLinkedReturn(source.id(),item.name());
            if(page.puLineReadOnly(item.name(),"الكمية")){blocked(c,"purchase-return-line-unavailable",id);return;}
            String marker="QA-PU-return-sale-"+UUID.randomUUID().toString().substring(0,12);
            page.puCapture(marker,c.data.store(1).id(),item.id(),"ReturnPurchases");page.puNotes(marker);page.puQuantity(item.name(),"5");
            var returned=save(c,page,marker,null);var returnedValues=c.data.read(returned);c.result.put("purchaseReturn",returnedValues);
            var lines=(List<?>)returnedValues.get("lines");Assert.assertEquals(lines.size(),1);var line=(Map<?,?>)lines.getFirst();
            Assert.assertEquals(line.get("itemId"),item.id());Assert.assertEquals(CostV2OwnedCase.number(line.get("quantity")).intValueExact(),5);
            c.snapshot(item,1,"after-purchase-return-before-sale","15","10",id);
            var sales=CostV2GapCasesTest.flow(c,item);var sold=sales.sell("4");c.result.put("saleAfterPurchaseReturn",sales.readOwned(sold));
            CostV2GapCasesTest.saleCost(c,sales.readOwned(sold),"4","10",id);
            var after=c.data.read(source);
            for(String key:List.of("id","storeId","transactionDate","total","net"))Assert.assertEquals(after.get(key),original.get(key));
            var originalLine=(Map<?,?>)((List<?>)original.get("lines")).getFirst();var savedLine=(Map<?,?>)((List<?>)after.get("lines")).getFirst();
            for(String key:List.of("itemId","unitId","quantity","price"))Assert.assertEquals(savedLine.get(key),originalLine.get(key));
            c.result.put("returnCostScope","Single constant-price source10; no changed-price purchase-return valuation rule inferred");
            c.snapshot(item,1,"purchase-return-sale-final","11","10",id);
        });
    }
    @DataProvider public Object[][] missing()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-141","CV2-142"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"purchase-return-"+id,"return-final-stock"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="missing",groups={"cost-v2","purchase-return-cost-gaps"})
    public void linkedReturnQuantityReplacementAndOwnedReversal(String policy,String id)throws Exception{
        CostV2OwnedCase.run(this,policy,"purchase-return-"+id,c->{
            c.result.put("caseIds",List.of(id));var item=c.item("purchase-return",0,0);
            var source=new CostV2PurchaseGaps(c).create(item,"100","10",LocalDate.now(ZoneId.of("Africa/Cairo")));
            var original=c.data.read(source);String marker="QA-PU-purchase-return-"+UUID.randomUUID().toString().substring(0,12);
            var page=new PurchaseModulePage(c.driver);page.puLinkedReturn(source.id(),item.name());
            if(page.puLineReadOnly(item.name(),"الكمية")){
                blocked(c,"linked-return-quantity-unavailable",id);return;
            }
            page.puCapture(marker,c.data.store(1).id(),item.id(),"ReturnPurchases");page.puNotes(marker);page.puQuantity(item.name(),"4");
            var returned=save(c,page,marker,null);c.result.put("createdReturn",c.data.read(returned));
            c.snapshot(item,1,"partial-purchase-return","96","10",id);
            if(id.equals("CV2-141")){
                page.puEdit("return-purch",returned.id(),marker,item.name());
                if(!page.puHasDocumentSaveAction()||page.puSaveDisabled()||page.puLineReadOnly(item.name(),"الكمية")){
                    blocked(c,"saved-return-edit-unavailable",id);return;
                }
                page.puCapture(marker,c.data.store(1).id(),item.id(),"ReturnPurchases");page.puQuantity(item.name(),"6");
                var edited=save(c,page,marker,returned.id());c.result.put("editedReturn",c.data.read(edited));
                var line=(Map<?,?>)((List<?>)c.data.read(edited).get("lines")).getFirst();
                Assert.assertEquals(CostV2OwnedCase.number(line.get("quantity")).intValueExact(),6);
                Assert.assertEquals(CostV2OwnedCase.number(c.data.read(edited).get("net")).compareTo(new java.math.BigDecimal("60")),0);
            }else{
                c.data.deleteOwned(returned);Assert.assertNull(c.data.read(returned));
                c.result.put("returnDeletionMode","Existing owned service reversal; native UI deletion is not qualified");
            }
            var after=c.data.read(source);
            for(String key:List.of("id","net","total","transactionDate","storeId"))
                Assert.assertEquals(after.get(key),original.get(key),"Return changed source "+key);
            var sourceLine=(Map<?,?>)((List<?>)after.get("lines")).getFirst();
            var originalLine=(Map<?,?>)((List<?>)original.get("lines")).getFirst();
            for(String key:List.of("itemId","quantity","price","costPrice","net"))
                Assert.assertEquals(sourceLine.get(key),originalLine.get(key),"Return changed source line "+key);
            c.snapshot(item,1,"return-final-stock",id.equals("CV2-141")?"94":"100","10",id);
        });
    }
    @SuppressWarnings("unchecked") private static PurchaseTestData.Record save(CostV2OwnedCase c,PurchaseModulePage page,String marker,Object expectedId)throws Exception{
        try{page.puSave(false);page.puWaitSaveOutcome();page.puSettled();}
        finally{
            c.data.rememberAttempts(page.puAttempts(),page.puSaves(),marker);
            for(var saved:page.puSaves())c.data.track("ReturnPurchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
        }
        Assert.assertEquals(page.puSaves().size(),1,page.puSaveErrors());var saved=page.puSaves().getFirst();
        Assert.assertEquals(saved.get("endpoint"),"ReturnPurchases");if(expectedId!=null)Assert.assertEquals(saved.get("id"),expectedId);
        var record=new PurchaseTestData.Record("ReturnPurchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
        page.puDismiss();return record;
    }
    private static void blocked(CostV2OwnedCase c,String phase,String id)throws Exception{
        c.steps.add(new LinkedHashMap<>(Map.of("phase",phase,"caseIds",List.of(id),"status","Blocked",
                "reason","Native quantity action unavailable; no forced mutation")));c.persist();
    }
}
