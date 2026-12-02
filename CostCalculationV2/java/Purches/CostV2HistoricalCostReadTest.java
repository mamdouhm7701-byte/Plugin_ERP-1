package Purches;

import CostCalculationV2.CostOracle;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.testng.annotations.*;
import org.testng.Assert;

/** Functional historical-cost evidence: an already saved earlier sale is re-read after a later receipt. */
public final class CostV2HistoricalCostReadTest {
    @DataProvider public Object[][] transferHistory()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"source-price-transfer-sale","source-price-transfer-final");
    }
    @Test(dataProvider="transferHistory",groups={"cost-v2","purchase-history-across-warehouses"})
    public void sourcePurchasePriceEditRecalculatesTransferredSale(String policy)throws Exception{
        CostV2OwnedCase.run(policy,"source-price-transfer-sale",c->{
            String id="CV2-186";c.result.put("caseIds",List.of(id));var destination=c.data.store(2);
            var values=c.data.itemValues();values.put("isTaxable",false);values.put("itemTax",0);
            values.put("stores",List.of(CostV2OwnedCase.stock(c.data.store(1),0,0),CostV2OwnedCase.stock(destination,0,0)));
            var item=c.data.fixture("source-price-transfer","Items",values);var purchases=new CostV2PurchaseGaps(c);
            var purchase=purchases.create(item,"10","20",LocalDate.now(ZoneId.of("Africa/Cairo")));
            var transfer=new StoreTest.TransferWorkflow(c.driver,new TestSupport.WorkflowEntity(item.id(),item.name()),"COST_V2_TEST-");
            c.dependencies.add(transfer);transfer.transfer(new TestSupport.WorkflowEntity(c.data.store(1).id(),c.data.store(1).name()),
                    new TestSupport.WorkflowEntity(destination.id(),destination.name()),"4");
            var sales=new Invoice.SalesWorkflow(c.driver,new TestSupport.WorkflowEntity(item.id(),item.name()),
                    new TestSupport.WorkflowEntity(destination.id(),destination.name()),
                    new TestSupport.WorkflowEntity(c.data.customer().id(),c.data.customer().name()),
                    new TestSupport.WorkflowEntity(c.data.agent(false).id(),c.data.agent(false).name()),"COST_V2_TEST-");
            c.dependencies.add(sales);var sale=sales.sell("1");c.result.put("destinationSaleBeforeSourceEdit",sales.readOwned(sale));
            c.snapshot(item,1,"source-before-price-edit","6","20",id);c.snapshot(item,2,"destination-before-source-edit","3","20",id);
            CostV2GapCasesTest.saleCost(c,sales.readOwned(sale),"1","20",id);
            if(!purchases.editPrice(purchase,item,"30")){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","source-edit-with-transfer-unavailable","caseIds",List.of(id),"status","Blocked",
                        "reason","Native historical source edit unavailable with transfer/sale dependants; no forced update")));c.persist();return;
            }
            var after=sales.readOwned(sale);c.result.put("destinationSaleAfterSourceEdit",after);
            Assert.assertEquals(after.get("storeId"),destination.id());CostV2GapCasesTest.saleCost(c,after,"1","30",id);
            c.snapshot(item,1,"source-after-price-edit","6","30",id);
            c.snapshot(item,2,"source-price-transfer-final","3","30",id);
        });
    }
    @DataProvider public Object[][] movedPurchase()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"purchase-moved-after-sale","moved-purchase-final");
    }
    @Test(dataProvider="movedPurchase",groups={"cost-v2","purchase-date-dependent-sale"})
    public void movingSecondPurchaseAfterSaleRecalculatesHistoricalCost(String policy)throws Exception{
        CostV2OwnedCase.run(policy,"purchase-moved-after-sale",c->{
            String id="CV2-178";c.result.put("caseIds",List.of(id));var item=c.item("purchase-moved-after-sale",0,0);
            var day=LocalDate.now(ZoneId.of("Africa/Cairo")).minusDays(4);var purchases=new CostV2PurchaseGaps(c);
            var first=purchases.create(item,"10","10",day);var second=purchases.create(item,"10","30",day.plusDays(2));
            var sales=CostV2GapCasesTest.flow(c,item);var sale=sales.sell("4",day.plusDays(3));
            c.result.put("saleBeforePurchaseDateChange",sales.readOwned(sale));
            c.snapshot(item,1,"before-purchase-date-change","16",policy.equals("LastPrice")?"30":"20",id);
            if(!purchases.editDate(second,item,day.plusDays(4))){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","historical-date-edit-unavailable","caseIds",List.of(id),"status","Blocked",
                        "reason","Native saved purchase date editing unavailable; no service date update")));c.persist();return;
            }
            Assert.assertNotNull(c.data.read(first));var after=sales.readOwned(sale);c.result.put("saleAfterPurchaseDateChange",after);
            Assert.assertTrue(after.get("transactionDate").toString().startsWith(day.plusDays(3).toString()));
            CostV2GapCasesTest.saleCost(c,after,"4","10",id);
            c.result.put("currentCostOracle","Receipt10@10, sale4@10, later receipt10@30: remaining16;Average360/16=22.5,LastPrice30");
            c.snapshot(item,1,"moved-purchase-final","16",policy.equals("LastPrice")?"30":"22.5",id);
        });
    }
    @DataProvider public Object[][] sequences(java.lang.reflect.Method method)throws Exception{
        boolean deletion=method.getName().equals("middleReceiptDeletionRecalculatesFollowingSale");
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),
                deletion?"middle-receipt-before-sale":"incoming-source-identities",
                deletion?"following-sale-after-delete":"two-incoming-sources-final");
    }
    @Test(dataProvider="sequences",groups={"cost-v2","incoming-source-traceability"})
    public void eachIncomingSourceMatchesSavedFunctionalHistory(String policy)throws Exception{
        CostV2OwnedCase.run(policy,"incoming-source-identities",c->{
            String id="CV2-191";c.result.put("caseIds",List.of(id));var item=c.item("incoming-identities",0,0);
            var day=LocalDate.now(ZoneId.of("Africa/Cairo")).minusDays(1);var purchases=new CostV2PurchaseGaps(c);
            var first=purchases.create(item,"10","10",day);c.snapshot(item,1,"first-incoming","10","10",id);
            var second=purchases.create(item,"10","30",day.plusDays(1));
            Assert.assertNotEquals(first.id(),second.id());var sources=new ArrayList<Map<String,Object>>();
            for(var source:List.of(first,second)){
                var stored=c.data.read(source);var line=(Map<?,?>)((List<?>)stored.get("lines")).getFirst();
                Assert.assertEquals(stored.get("id"),source.id());Assert.assertEquals(stored.get("storeId"),c.data.store(1).id());
                Assert.assertEquals(line.get("itemId"),item.id());Assert.assertEquals(line.get("unitId"),c.data.unit(1).id());
                Assert.assertEquals(CostV2OwnedCase.number(line.get("quantity")).intValueExact(),10);
                Assert.assertEquals(CostV2OwnedCase.number(line.get("price")).intValueExact(),source==first?10:30);
                Assert.assertTrue(stored.get("transactionDate").toString().startsWith((source==first?day:day.plusDays(1)).toString()));
                sources.add(stored);
            }
            c.result.put("savedIncomingSources",sources);
            c.result.put("historyAssertionBasis","Two distinct owned source documents, exact line identities and quantity/cost checkpoints; functional evidence only, no database cost-ledger row access claimed");
            c.snapshot(item,1,"two-incoming-sources-final","20",policy.equals("LastPrice")?"30":"20",id);
        });
    }
    @Test(dataProvider="sequences",groups={"cost-v2","historical-inward-delete-sale"})
    public void middleReceiptDeletionRecalculatesFollowingSale(String policy)throws Exception{
        CostV2OwnedCase.run(policy,"middle-receipt-before-sale",c->{
            String id="CV2-179";c.result.put("caseIds",List.of(id));var item=c.item("middle-receipt-sale",0,0);
            var day=LocalDate.now(ZoneId.of("Africa/Cairo")).minusDays(2);var purchases=new CostV2PurchaseGaps(c);
            var first=purchases.create(item,"10","10",day);var middle=purchases.create(item,"10","30",day.plusDays(1));
            var sales=CostV2GapCasesTest.flow(c,item);var sale=sales.sell("4",day.plusDays(2));
            c.snapshot(item,1,"before-middle-receipt-delete","16",policy.equals("LastPrice")?"30":"20",id);
            c.result.put("followingSaleBeforeDeletion",sales.readOwned(sale));purchases.delete(middle);
            Assert.assertNull(c.data.read(middle));Assert.assertNotNull(c.data.read(first));
            var after=sales.readOwned(sale);c.result.put("followingSaleAfterDeletion",after);
            c.snapshot(item,1,"after-middle-receipt-delete","6","10",id);
            CostV2GapCasesTest.saleCost(c,after,"4","10",id);
            c.snapshot(item,1,"following-sale-after-delete","6","10",id);
        });
    }
    @DataProvider public Object[][] missing()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"historical-cost-read","saved-sale-cost");
    }
    @Test(dataProvider="missing",groups={"cost-v2","historical-cost-stability"})
    public void laterPurchaseDoesNotRewriteEarlierDateCost(String policy)throws Exception{
        CostV2OwnedCase.run(policy,"historical-cost-read",c->{
            c.result.put("caseIds",List.of("CV2-194"));var item=c.item("historical-cost-read",0,0);
            var today=LocalDate.now(ZoneId.of("Africa/Cairo"));var purchases=new CostV2PurchaseGaps(c);
            var first=purchases.create(item,"100","10",today.minusDays(2));
            var sales=CostV2GapCasesTest.flow(c,item);var sale=sales.sell("4",today.minusDays(1));var before=sales.readOwned(sale);
            c.result.put("historicalSaleBeforeLaterPurchase",before);
            var oldLine=(Map<?,?>)((List<?>)before.get("lines")).getFirst();
            if(CostV2OwnedCase.number(oldLine.get("costPrice")).compareTo(BigDecimal.TEN)!=0)
                c.differences.add("Historical sale did not initially use day2 cost10");
            var later=purchases.create(item,"100","20",today);
            c.result.put("purchaseSequence",List.of(Map.of("id",first.id(),"date",today.minusDays(2).toString()),Map.of("id",later.id(),"date",today.toString())));
            var expected=CostOracle.openingReference(policy.equals("LastPrice")?CostOracle.Policy.LAST_PRICE:CostOracle.Policy.AVERAGE,
                    new BigDecimal("96"),BigDecimal.TEN,new BigDecimal("100"),new BigDecimal("20"),BigDecimal.ZERO);
            c.snapshot(item,1,"current-stock-after-later-purchase","196",expected.displayedUnitCost().toPlainString(),"CV2-194");
            var after=sales.readOwned(sale);c.result.put("historicalSaleAfterLaterPurchase",after);
            var newLine=(Map<?,?>)((List<?>)after.get("lines")).getFirst();
            if(CostV2OwnedCase.number(newLine.get("costPrice")).compareTo(CostV2OwnedCase.number(oldLine.get("costPrice")))!=0)
                c.differences.add("Later purchase rewrote earlier historical sale cost");
            c.result.put("historyAssertionBasis","Functional saved earlier-date COGS readback; no database-row claim");
            CostV2GapCasesTest.saleCost(c,after,"4","10","CV2-194");
        });
    }
}
