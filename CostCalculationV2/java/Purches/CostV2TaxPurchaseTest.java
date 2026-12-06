package Purches;

import CostCalculationV2.CostOracle;
import Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy;
import Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** Exact entered-price100 examples, independent of the older net-price100 purchase matrix. */
public final class CostV2TaxPurchaseTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(var tax:TaxPolicy.values())for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"tax-entered100-"+tax.code(),"tax-purchase-stock"))
            rows.add(new Object[]{policy[0],tax});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="missing",groups={"cost-v2","tax-entered-price-cost"})
    public void enteredHundredSeparatesTaxFromInventoryCost(String policy,TaxPolicy tax)throws Exception{
        execute(policy,tax,false);
    }
    @DataProvider public Object[][] fractional()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"tax-fractional-display","tax-purchase-stock");
    }
    @Test(dataProvider="fractional",groups={"cost-v2","tax-rounding-cost"})
    public void includedPriceFractionIsRoundedForDisplay(String policy)throws Exception{execute(policy,TaxPolicy.PRICE_INCLUDED,true);}
    @DataProvider public Object[][] includedDiscount()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"included-price-discount","tax-purchase-stock");
    }
    @Test(dataProvider="includedDiscount",groups={"cost-v2","included-price-discount-cost"})
    public void includedPriceDiscountLeavesTaxExclusiveInventoryCostUnchanged(String policy)throws Exception{
        execute(policy,TaxPolicy.PRICE_INCLUDED,false,false,true);
    }
    @DataProvider public Object[][] discountPolicies()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(var tax:TaxPolicy.values())for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"tax-discount-inventory-"+tax.code(),"tax-purchase-stock"))
            rows.add(new Object[]{policy[0],tax});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="discountPolicies",groups={"cost-v2","purchase-tax-discount-inventory"})
    public void allTaxPoliciesKeepPurchaseCostIndependentOfDiscount(String policy,TaxPolicy tax)throws Exception{
        execute(policy,tax,false,false,true,true);
    }
    @DataProvider public Object[][] saleReturns()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(var tax:TaxPolicy.values())for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"tax-sale-return-"+tax.code(),"tax-sale-return-final"))
            rows.add(new Object[]{policy[0],tax});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="saleReturns",groups={"cost-v2","tax-sale-return-cost"})
    public void taxPurchaseSaleAndReturnPreserveNetInventoryCost(String policy,TaxPolicy tax)throws Exception{
        execute(policy,tax,false,true);
    }
    @DataProvider public Object[][] mixed()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"tax-mixed-item-based","mixed-item-b-stock");
    }
    @Test(dataProvider="mixed",groups={"cost-v2","mixed-item-tax-cost"})
    public void mixedItemRatesPreserveIndependentCosts(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"tax-mixed-item-based",TaxPolicy.ITEM_BASED,c->{
            c.result.put("caseIds",List.of("CV2-174"));c.result.put("scope","ItemBased only; no NetBased exemption inference");
            var a=taxItem(c,"mixed-tax15",true);var b=taxItem(c,"mixed-tax0",false);
            var supplier=new PurchaseFixtureDefinitions(c.data).supplier(true);var agent=c.data.agent();var store=c.data.store(1);
            String marker="QA-PU-taxmix-"+UUID.randomUUID().toString().substring(0,12);
            var page=new PurchaseModulePage(c.driver);page.puOpen("purch-invoice/new");page.puFormReady();
            var profile=TestSupport.SalesTaxProfile.capture(c.driver);
            if(profile.rates().size()!=1||profile.rates().getFirst().compareTo(new BigDecimal("15"))!=0)
                throw new org.testng.SkipException("Mixed item recipe requires the existing15% company rate");
            page.puAwaitOwnedLookups(store.id(),supplier.id(),agent.id());page.puCapture(marker,store.id(),a.id(),"Purchases");
            page.puChoose("المخزن",store.name());page.puChoose("نوع السداد","آجل");page.puChoose("المورد",supplier.name());
            page.puChoose("مندوب",agent.name());page.puNotes(marker);
            for(var item:List.of(a,b)){page.puAddPicker(item.name());page.puQuantity(item.name(),"10");page.puSetLine(item.name(),"سعر الشراء","100");}
            try{page.puSave(false);page.puWaitSaveOutcome();page.puSettled();}finally{capture(c,page,marker);}
            Assert.assertEquals(page.puSaves().size(),1,page.puSaveErrors());var saved=page.puSaves().getFirst();
            var stored=c.data.read(new PurchaseTestData.Record("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values")));
            c.result.put("mixedTaxInvoice",stored);
            if(CostV2OwnedCase.number(stored.get("totalTaxes")).compareTo(new BigDecimal("150"))!=0
                    ||CostV2OwnedCase.number(stored.get("net")).compareTo(new BigDecimal("2150"))!=0)
                c.differences.add("CV2-174 mixed item tax/net mismatch");
            var lines=(List<?>)stored.get("lines");Assert.assertEquals(lines.size(),2);
            Assert.assertEquals(lines.stream().map(v->((Map<?,?>)v).get("itemId")).collect(java.util.stream.Collectors.toSet()),Set.of(a.id(),b.id()));
            page.puDismiss();c.snapshot(a,1,"mixed-item-a-stock","10","100","CV2-174");
            c.snapshot(b,1,"mixed-item-b-stock","10","100","CV2-174");
        });
    }
    private static PurchaseTestData.Record taxItem(CostV2OwnedCase c,String name,boolean taxable){
        var values=c.data.itemValues();values.put("isTaxable",taxable);values.put("itemTax",taxable?15:0);
        values.put("stores",List.of(CostV2OwnedCase.stock(c.data.store(1),0,0)));return c.data.fixture(name,"Items",values);
    }
    private void execute(String policy,TaxPolicy tax,boolean fractional)throws Exception{
        execute(policy,tax,fractional,false);
    }
    private void execute(String policy,TaxPolicy tax,boolean fractional,boolean saleReturn)throws Exception{
        execute(policy,tax,fractional,saleReturn,false);
    }
    private void execute(String policy,TaxPolicy tax,boolean fractional,boolean saleReturn,boolean discounted)throws Exception{
        execute(policy,tax,fractional,saleReturn,discounted,false);
    }
    private void execute(String policy,TaxPolicy tax,boolean fractional,boolean saleReturn,boolean discounted,boolean compareTax)throws Exception{
        CostV2OwnedCase.run(this,policy,compareTax?"tax-discount-inventory-"+tax.code():discounted?"included-price-discount":saleReturn?"tax-sale-return-"+tax.code():fractional?"tax-fractional-display":"tax-entered100-"+tax.code(),tax,c->{
            String id=compareTax?"CV2-067":discounted?"CV2-175":saleReturn?switch(tax){case NET_BASED->"CV2-163";case ITEM_BASED->"CV2-168";case PRICE_INCLUDED->"CV2-173";}
                    :fractional?"CV2-176":switch(tax){case NET_BASED->"CV2-159";case ITEM_BASED->"CV2-164";case PRICE_INCLUDED->"CV2-169";};
            String quantity=fractional?"1":"10";
            c.result.put("caseIds",List.of(id));
            var values=c.data.itemValues();values.put("isTaxable",true);values.put("itemTax",15);
            values.put("stores",List.of(CostV2OwnedCase.stock(c.data.store(1),0,0)));
            var item=c.data.fixture("tax-entered100","Items",values);
            var supplier=new PurchaseFixtureDefinitions(c.data).supplier(true);var agent=c.data.agent();var store=c.data.store(1);
            String marker="QA-PU-tax100-"+UUID.randomUUID().toString().substring(0,12);
            var page=new PurchaseModulePage(c.driver);page.puOpen("purch-invoice/new");page.puFormReady();
            var profile=TestSupport.SalesTaxProfile.capture(c.driver);
            if(profile.rates().size()!=1||profile.rates().getFirst().compareTo(new BigDecimal("15"))!=0)
                throw new org.testng.SkipException("Controlled tax recipe requires exactly one existing15% rate; no shared tax changes");
            Assert.assertEquals(profile.policy(),tax.code());
            page.puAwaitOwnedLookups(store.id(),supplier.id(),agent.id());page.puCapture(marker,store.id(),item.id(),"Purchases");
            page.puChoose("المخزن",store.name());page.puChoose("نوع السداد","آجل");page.puChoose("المورد",supplier.name());
            page.puChoose("مندوب",agent.name());page.puNotes(marker);page.puAddPicker(item.name());page.puQuantity(item.name(),quantity);
            page.puSetLine(item.name(),"سعر الشراء",discounted&&!compareTax?"115":"100");
            if(discounted){
                var limit=page.puUserDiscountLimit();c.result.put("observedUserDiscountLimit",limit);
                if(limit!=null&&limit.compareTo(BigDecimal.TEN)<0)throw new org.testng.SkipException("Native user allowance below required10%; no permission override");
                page.puDiscount("10",true);
                c.result.put("confirmedDiscountRule","User2026-12-02: purchase discount does not change inventory cost; tax-exclusive original unit price is independent of invoice discount");
            }
            try{page.puSave(false);page.puWaitSaveOutcome();page.puSettled();}
            finally{capture(c,page,marker);}
            Assert.assertEquals(page.puSaves().size(),1,page.puSaveErrors());var saved=page.puSaves().getFirst();
            var invoice=new PurchaseTestData.Record("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
            var stored=c.data.read(invoice);c.result.put("taxInvoice",stored);
            BigDecimal expectedCost=CostOracle.purchaseUnitCost(tax.code(),new BigDecimal(discounted&&!compareTax?"115":"100"),new BigDecimal("15"));
            boolean compareIncluded=compareTax&&tax==TaxPolicy.PRICE_INCLUDED;
            BigDecimal expectedTax=discounted?new BigDecimal(compareIncluded?"117.39":"135"):tax==TaxPolicy.PRICE_INCLUDED?new BigDecimal(fractional?"13.04":"130.43"):new BigDecimal("150");
            BigDecimal expectedNet=discounted?new BigDecimal(compareIncluded?"900":"1035"):tax==TaxPolicy.PRICE_INCLUDED?new BigDecimal(fractional?"100":"1000"):new BigDecimal("1150");
            if(discounted){
                Assert.assertEquals(CostV2OwnedCase.number(stored.get("discountValue")).compareTo(new BigDecimal(compareTax?"100":"115")),0);
                Assert.assertEquals(CostV2OwnedCase.number(stored.get("netBeforeTaxes")).compareTo(new BigDecimal(compareIncluded?"782.61":"900")),0);
            }
            boolean matched=CostV2OwnedCase.number(stored.get("totalTaxes")).compareTo(expectedTax)==0
                    &&CostV2OwnedCase.number(stored.get("net")).compareTo(expectedNet)==0;
            c.steps.add(new LinkedHashMap<>(Map.of("phase","tax-invoice-totals","caseIds",List.of(id),"expectedTax",expectedTax,
                    "actualTax",stored.get("totalTaxes"),"expectedNet",expectedNet,"actualNet",stored.get("net"),"numericalStatus",matched?"Matched":"Mismatch")));
            if(!matched)c.differences.add(id+" saved tax/net differs from entered-price100 recipe");c.persist();
            page.puDismiss();c.snapshot(item,1,"tax-purchase-quantity",quantity,null,id);
            BigDecimal raw=CostV2OwnedCase.number(c.readStock(item,1).get("costPrice"));
            BigDecimal displayed=raw.setScale(2,java.math.RoundingMode.HALF_UP);
            boolean costMatched=displayed.compareTo(expectedCost)==0;
            c.steps.add(new LinkedHashMap<>(Map.of("phase","tax-purchase-stock","caseIds",List.of(id),
                    "actualInternalUnitCost",raw,"actualUnitCostRoundedToTwo",displayed,"expectedUnitCostAtTwo",expectedCost,
                    "assertionBasis","Saved cost rounded to2; internal precision retained; native cost display not qualified",
                    "numericalStatus",costMatched?"Matched":"Mismatch")));
            if(!costMatched)c.differences.add(id+" unit cost differs at confirmed2-decimal display precision");c.persist();
            if(saleReturn){
                String inventoryCost=tax==TaxPolicy.PRICE_INCLUDED
                        ?new BigDecimal("100").divide(new BigDecimal("1.15"),6,java.math.RoundingMode.HALF_UP).toPlainString():"100";
                var sales=CostV2GapCasesTest.flow(c,item);var sold=sales.sell("4");
                c.result.put("taxSale",sales.readOwned(sold));
                CostV2GapCasesTest.saleCost(c,sales.readOwned(sold),"4",inventoryCost,id);
                c.snapshot(item,1,"tax-after-sale","6",inventoryCost,id);
                var returned=sales.returnPart(sold,"2");var returnValues=sales.readOwned(returned);
                c.result.put("taxSalesReturn",returnValues);
                CostV2GapCasesTest.saleCost(c,returnValues,"2",inventoryCost,id);
                c.result.put("costOracle","Entered purchase price excluding VAT;6 decimal internal unit reference, unchanged same-day cost for linked return; revenue/tax are asserted by existing SalesWorkflow independently");
                c.snapshot(item,1,"tax-sale-return-final","8",inventoryCost,id);
            }
        });
    }
    @SuppressWarnings("unchecked") private static void capture(CostV2OwnedCase c,PurchaseModulePage page,String marker){
        c.data.rememberAttempts(page.puAttempts(),page.puSaves(),marker);
        for(var saved:page.puSaves())c.data.track("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
    }
}
