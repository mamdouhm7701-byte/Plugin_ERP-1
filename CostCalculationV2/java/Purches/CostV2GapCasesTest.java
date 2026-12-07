package Purches;

import Invoice.CostV2ReturnLimits;
import Invoice.SalesWorkflow;
import TestSupport.WorkflowEntity;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** Only missing checklist journeys; deliberately not a replay of completed smoke/compound cases. */
public final class CostV2GapCasesTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] replacement()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"sales-item-replacement","sales-item-replacement-final");
    }
    @Test(dataProvider="replacement",groups={"cost-v2","sales-item-replacement"})
    public void savedSaleItemReplacementReversesOriginalAndUsesReplacementCost(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"sales-item-replacement",c->{
            String id="CV2-095";c.result.put("caseIds",List.of(id));var a=c.item("sale-replace-a",100,10);var b=c.item("sale-replace-b",100,30);
            var sales=flow(c,a);var sale=sales.sell("4");var original=sales.readOwned(sale);c.result.put("saleBeforeItemReplacement",original);
            c.snapshot(a,1,"sale-original-item-before-replacement","96","10",id);c.snapshot(b,1,"sale-replacement-item-before","100","30",id);
            var changed=new Invoice.CostV2SalesEdits(c.driver,sales,a.name()).replaceItem(sale,b.name(),"4");c.result.put("saleItemReplacement",changed);
            if(Boolean.TRUE.equals(changed.get("costEditBlocked"))){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","saved-sale-item-edit-unavailable","caseIds",List.of(id),"status","Blocked",
                        "reason","Saved sales invoice exposes no enabled Save; replacement support remains unresolved; no service bypass")));
                org.testng.Assert.assertEquals(sales.readOwned(sale),original);c.snapshot(a,1,"readonly-sale-original-stable","96","10",id);
                c.snapshot(b,1,"readonly-sale-replacement-stable","100","30",id);return;
            }
            var line=(Map<?,?>)((List<?>)changed.get("lines")).getFirst();org.testng.Assert.assertEquals(line.get("itemId"),b.id());
            saleCost(c,changed,"4","30",id);c.snapshot(a,1,"sale-original-item-reversed","100","10",id);
            c.snapshot(b,1,"sales-item-replacement-final","96","30",id);
        });
    }
    @DataProvider public Object[][] policies(java.lang.reflect.Method method)throws Exception{
        String[] scope=switch(method.getName()){
            case "middlePurchaseEdit"->new String[]{"middle-purchase-edit","middle-price-edited"};
            case "purchasePriceEditAfterSale"->new String[]{"purchase-price-after-sale","purchase-edited-after-sale"};
            case "repeatedOwnedDeleteDoesNotReverseStockTwice"->new String[]{"repeated-owned-delete","repeat-delete-final"};
            case "purchaseWarehouseReplacementMovesStockOnce"->new String[]{"purchase-warehouse-replacement","warehouse-replacement-final"};
            case "middlePurchaseDeletion"->new String[]{"middle-purchase-delete","middle-deleted"};
            case "purchaseLinesRemainIndependent"->new String[]{"independent-lines","line-b-after"};
            case "discardedPurchaseEdit"->new String[]{"discard-purchase-edit","discarded-price"};
            case "recreatedPurchase"->new String[]{"recreate-purchase","replacement-once"};
            case "doubleSaveCreatesOnePurchase"->new String[]{"double-save","double-save-stock"};
            case "saleAfterTwoPurchases"->new String[]{"sale-two-purchases","saved-sale-cost"};
            case "sellEntireBalance"->new String[]{"sale-entire-balance","saved-sale-cost"};
            case "itemDisplayNamePreservesFinancialHistory"->new String[]{"item-metadata","metadata-only-saved"};
            case "nonStockDocumentsPreservePurchasedCost"->new String[]{"nonstock-documents","saved-sale-cost"};
            default->throw new IllegalArgumentException("Unknown gap case");
        };return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),scope[0],scope[1]);
    }
    @Test(dataProvider="policies",groups={"cost-v2","purchase-history-gaps"})
    public void middlePurchaseEdit(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"middle-purchase-edit",c->new CostV2PurchaseGaps(c).middlePurchase(true));
    }
    @Test(dataProvider="policies",groups={"cost-v2","purchase-warehouse-replacement"})
    public void purchaseWarehouseReplacementMovesStockOnce(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"purchase-warehouse-replacement",c->{
            String id="CV2-078";c.result.put("caseIds",List.of(id));var destination=c.data.store(2);
            var values=c.data.itemValues();values.put("isTaxable",false);values.put("itemTax",0);
            values.put("stores",List.of(CostV2OwnedCase.stock(c.data.store(1),0,0),CostV2OwnedCase.stock(destination,0,0)));
            var item=c.data.fixture("warehouse-replacement","Items",values);var purchases=new CostV2PurchaseGaps(c);
            var invoice=purchases.create(item,"10","20",LocalDate.now(ZoneId.of("Africa/Cairo")));
            c.snapshot(item,1,"before-warehouse-replacement","10","20",id);c.snapshot(item,2,"destination-before-replacement","0","0",id);
            if(!purchases.editWarehouse(invoice,item,destination)){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","warehouse-edit-unavailable","caseIds",List.of(id),"status","Blocked",
                        "reason","Native purchase warehouse selector unavailable or locked; support remains conditional; no forced write")));c.persist();return;
            }
            var stored=c.data.read(invoice);c.result.put("warehouseReplacedPurchase",stored);var lines=(List<?>)stored.get("lines");
            Assert.assertEquals(lines.size(),1);var line=(Map<?,?>)lines.getFirst();Assert.assertEquals(line.get("itemId"),item.id());
            Assert.assertEquals(CostV2OwnedCase.number(line.get("quantity")).intValueExact(),10);
            Assert.assertEquals(CostV2OwnedCase.number(line.get("price")).intValueExact(),20);
            c.snapshot(item,1,"original-warehouse-reversed","0",null,id);
            c.snapshot(item,2,"warehouse-replacement-final","10","20",id);
        });
    }
    @Test(dataProvider="policies",groups={"cost-v2","repeated-owned-delete"})
    public void repeatedOwnedDeleteDoesNotReverseStockTwice(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"repeated-owned-delete",c->{
            String id="CV2-226";c.result.put("caseIds",List.of(id));var item=c.item("repeated-delete",100,10);
            var purchases=new CostV2PurchaseGaps(c);var invoice=purchases.create(item,"10","10",LocalDate.now(ZoneId.of("Africa/Cairo")));
            var owned=c.data.read(invoice);Assert.assertEquals(owned.get("notes"),invoice.name());
            c.result.put("originalOwnedDocument",owned);purchases.delete(invoice);
            c.snapshot(item,1,"first-delete-stock","100","10",id);Assert.assertNull(c.data.read(invoice));
            c.result.put("repeatDeleteIntent",Map.of("endpoint",invoice.endpoint(),"id",invoice.id(),"ownershipBasis","Exact previously created and natively deleted document; no arbitrary or rediscovered identity"));c.persist();
            try{
                c.result.put("repeatDeleteResponse",c.data.call("delete",invoice.endpoint(),PurchaseTestData.fields("id",invoice.id())));
                c.steps.add(new LinkedHashMap<>(Map.of("phase","repeat-delete-feedback","caseIds",List.of(id),"status","Blocked",
                        "reason","Service accepted the repeated delete; stock idempotency is checked, but the required not-found/rejection feedback is not qualified")));
            }catch(PurchaseFixtureApi.ApiFailure refusal){
                c.result.put("repeatDeleteFailure",Map.of("status",refusal.status,"message",refusal.getMessage()));
                boolean expected=refusal.status==404||refusal.status==410
                        ||refusal.status==400&&refusal.getMessage().contains("Common.ObjectNotFound");
                c.steps.add(new LinkedHashMap<>(Map.of("phase","repeat-delete-feedback","caseIds",List.of(id),
                        "numericalStatus",expected?"Matched":"Mismatch","httpStatus",refusal.status)));
                if(!expected)c.differences.add(id+" repeated delete failed without a qualified not-found rejection");
            }
            Assert.assertNull(c.data.read(invoice));
            c.result.put("repeatDeleteMode","Native first deletion; exact owned service second attempt; a stale native Delete action is not claimed");
            c.snapshot(item,1,"repeat-delete-final","100","10",id);
        });
    }
    @Test(dataProvider="policies",groups={"cost-v2","purchase-dependent-sale-cost"})
    public void purchasePriceEditAfterSale(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"purchase-price-after-sale",c->{
            String id="CV2-051";c.result.put("caseIds",List.of(id,"CV2-074"));var item=c.item("purchase-after-sale",0,0);
            var purchases=new CostV2PurchaseGaps(c);
            var purchase=purchases.create(item,"100","10",LocalDate.now(ZoneId.of("Africa/Cairo")));
            var sales=flow(c,item);var sale=sales.sell("20");
            c.snapshot(item,1,"before-dependent-purchase-edit","80","10",id);
            saleCost(c,settledSale(c,sales,sale,"20","10"),"20","10",id);
            if(!purchases.editPrice(purchase,item,"15")){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","dependent-purchase-edit-unavailable","caseIds",List.of(id),
                        "status","Blocked","reason","User r6 permits source edits despite later sale; native edit is unavailable. No forced write or passing lock assertion.")));
                c.persist();return;
            }
            var stored=c.data.read(purchase);var line=(Map<?,?>)((List<?>)stored.get("lines")).getFirst();
            Assert.assertEquals(CostV2OwnedCase.number(line.get("price")).compareTo(new java.math.BigDecimal("15")),0);
            Assert.assertEquals(CostV2OwnedCase.number(line.get("quantity")).intValueExact(),100);
            c.result.put("editedPurchase",stored);c.result.put("dependentSaleAfterEdit",sales.readOwned(sale));
            // Owner correction 2026-12-07: preserve the cost at sale save time, not the edited receipt cost.
            c.result.put("savedSaleCostRule","Fixed at save: unit10, quantity20, COGS200; later purchase edits do not reprice this sale");
            saleCost(c,settledSale(c,sales,sale,"20","10"),"20","10",id);
            c.snapshot(item,1,"purchase-edited-after-sale","80","15",id);
        });
    }
    @Test(dataProvider="policies",groups={"cost-v2","item-metadata-cost"})
    public void itemDisplayNamePreservesFinancialHistory(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"item-metadata",CostV2ItemMetadata::execute);
    }
    @Test(dataProvider="policies",groups={"cost-v2","nonstock-document-cost"})
    public void nonStockDocumentsPreservePurchasedCost(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"nonstock-documents",c->{
            c.result.put("caseIds",List.of("CV2-061"));var item=c.item("nonstock",0,0);
            new CostV2PurchaseGaps(c).create(item,"10","10",LocalDate.now(ZoneId.of("Africa/Cairo")));
            var nonStock=flow(c,item);c.result.put("quotation",nonStock.readOwned(nonStock.quote("4")));
            c.snapshot(item,1,"after-quotation","10","10","CV2-061");
            c.result.put("salesOrder",nonStock.readOwned(nonStock.order("4")));c.snapshot(item,1,"after-order","10","10","CV2-061");
            var sale=flow(c,item);var document=sale.sell("4");c.snapshot(item,1,"after-actual-sale","6","10","CV2-061");
            saleCost(c,sale.readOwned(document),"4","10","CV2-061");
        });
    }
    @Test(dataProvider="policies",groups={"cost-v2","purchase-history-gaps"})
    public void middlePurchaseDeletion(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"middle-purchase-delete",c->new CostV2PurchaseGaps(c).middlePurchase(false));
    }
    @Test(dataProvider="policies",groups={"cost-v2","purchase-line-gaps"})
    public void purchaseLinesRemainIndependent(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"independent-lines",c->new CostV2PurchaseGaps(c).independentLines());
    }
    @Test(dataProvider="policies",groups={"cost-v2","purchase-unsaved-gaps"})
    public void discardedPurchaseEdit(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"discard-purchase-edit",c->new CostV2PurchaseGaps(c).discardAndRecreate(true));
    }
    @Test(dataProvider="policies",groups={"cost-v2","purchase-unsaved-gaps"})
    public void recreatedPurchase(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"recreate-purchase",c->new CostV2PurchaseGaps(c).discardAndRecreate(false));
    }
    @Test(dataProvider="policies",groups={"cost-v2","purchase-duplicate-save"})
    public void doubleSaveCreatesOnePurchase(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"double-save",c->new CostV2PurchaseGaps(c).doubleSave());
    }
    @Test(dataProvider="policies",groups={"cost-v2","sales-cost-gaps"})
    public void saleAfterTwoPurchases(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"sale-two-purchases",c->{
            c.result.put("caseIds",List.of("CV2-088"));var item=c.item("two-purchases",0,0);
            var p=new CostV2PurchaseGaps(c);var day=LocalDate.now(ZoneId.of("Africa/Cairo")).minusDays(2);
            p.create(item,"10","10",day);p.create(item,"10","30",day.plusDays(1));
            var sale=flow(c,item);var saved=sale.sell("4");
            c.snapshot(item,1,"after-sale","16",policy.equals("LastPrice")?"30":"20","CV2-088");
            saleCost(c,sale.readOwned(saved),"4",policy.equals("LastPrice")?"30":"20","CV2-088");
        });
    }
    @Test(dataProvider="policies",groups={"cost-v2","sales-cost-gaps"})
    public void sellEntireBalance(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"sale-entire-balance",c->{
            c.result.put("caseIds",List.of("CV2-092"));var item=c.item("entire-balance",10,20);
            var flow=flow(c,item);var sale=flow.sell("10");
            c.snapshot(item,1,"entire-balance-sold","0",null,"CV2-092");
            saleCost(c,flow.readOwned(sale),"10","20","CV2-092");
        });
    }
    @DataProvider public Object[][] returnLimits()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-047","CV2-100","CV2-101"))
            for(var row:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"return-limit-"+id,id.equals("CV2-101")?"excess-return":"limit-stock"))
                rows.add(new Object[]{row[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="returnLimits",groups={"cost-v2","sales-return-limits"})
    public void rejectReturnAboveOriginalAndRemaining(String policy,String id)throws Exception{
        CostV2OwnedCase.run(this,policy,"return-limit-"+id,c->{
            c.result.put("caseIds",List.of(id));
            var item=c.item("return-limit",100,10);var source=flow(c,item);var sale=source.sell("10");
            var checker=new CostV2ReturnLimits(c.driver,ref(item),ref(c.data.store(1)));c.dependencies.add(checker);
            if(id.equals("CV2-047")){
                if(rejection(c,checker.reject(sale,"11",null,"10"),"excess-original",id))
                    c.snapshot(item,1,"limit-stock","90","10",id);
                return;
            }
            var returns=flow(c,item);var partial=returns.returnPart(sale,"4");var original=returns.readOwned(partial);
            Map<String,Object> evidence;
            try{evidence=checker.reject(sale,id.equals("CV2-101")?"11":"7",id.equals("CV2-101")?partial:null,
                    id.equals("CV2-101")?"10":"6");}
            finally{returns.capture();}
            boolean observed=rejection(c,evidence,"excess-return",id);
            var after=returns.readOwned(partial);c.result.put("partialReturnBeforeRejectedAttempt",original);
            c.result.put("partialReturnAfterRejectedAttempt",after);c.persist();
            if(!after.equals(original))c.differences.add(id+" rejected return attempt changed the saved partial return");
            if(observed)c.snapshot(item,1,"limit-stock","94","10",id);
            Assert.assertEquals(CostV2OwnedCase.number(((Map<?,?>)((List<?>)source.readOwned(sale).get("lines")).getFirst()).get("quantity")).intValueExact(),10);
        });
    }
    private static boolean rejection(CostV2OwnedCase c,Map<String,Object> evidence,String phase,String id)throws Exception{
        var row=new LinkedHashMap<>(evidence);row.put("phase",phase);row.put("caseIds",List.of(id));c.steps.add(row);
        if(Boolean.FALSE.equals(row.get("rejected")))c.differences.add(phase+" excess return was saved");c.persist();
        return !"Blocked".equals(row.get("status"));
    }
    static SalesWorkflow flow(CostV2OwnedCase c,PurchaseTestData.Record item){
        var flow=new SalesWorkflow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.customer()),ref(c.data.agent(false)));
        c.dependencies.add(flow);return flow;
    }
    static Map<String,Object> settledSale(CostV2OwnedCase c,SalesWorkflow sales,SalesWorkflow.Document sale,String quantity,String unitCost){
        var observation=new LinkedHashMap<String,Object>();
        c.result.put("sale-readback-"+sale.id()+"-"+c.steps.size(),observation);
        return CostSavedSaleReadback.await(()->sales.readOwned(sale),quantity,unitCost,java.time.Duration.ofSeconds(15),observation);
    }
    static void saleCost(CostV2OwnedCase c,Map<String,Object> saved,String quantity,String cost,String id)throws Exception{
        var lines=(List<?>)saved.get("lines");Assert.assertEquals(lines.size(),1);
        var line=(Map<?,?>)lines.getFirst();var actual=CostV2OwnedCase.number(line.get("costPrice"));
        var q=CostV2OwnedCase.number(line.get("quantity"));var expected=CostV2OwnedCase.number(cost);
        boolean matched=actual.compareTo(expected)==0&&q.compareTo(CostV2OwnedCase.number(quantity))==0;
        var row=new LinkedHashMap<String,Object>();row.put("phase","saved-sale-cost");row.put("caseIds",List.of(id));
        row.put("documentId",saved.get("id"));row.put("actualUnitCost",actual);row.put("expectedUnitCost",expected);
        row.put("actualCOGS",actual.multiply(q));row.put("expectedCOGS",expected.multiply(CostV2OwnedCase.number(quantity)));
        row.put("numericalStatus",matched?"Matched":"Mismatch");c.steps.add(row);
        if(!matched)c.differences.add(id+" saved sale cost/quantity");c.persist();
    }
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}
