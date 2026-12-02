package Purches;

import java.nio.file.Path;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** Fractional secondary-unit purchase reuses native purchase rows and owned journals. */
public final class CostV2PurchaseUnitsTest {
    @DataProvider public Object[][] cartonChain()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"carton-piece-transfer","carton-piece-transfer-final");
    }
    @Test(dataProvider="cartonChain",groups={"cost-v2","carton-piece-transfer"})
    public void cartonPurchasePieceSaleAndCartonTransferNormalizeOnce(String policy)throws Exception{
        CostV2OwnedCase.run(policy,"carton-piece-transfer",c->{
            String id="CV2-189";c.result.put("caseIds",List.of(id));var carton=c.data.unit(2);var destination=c.data.store(2);
            var item=unitItem(c,carton,List.of(CostV2OwnedCase.stock(c.data.store(1),0,0),CostV2OwnedCase.stock(destination,0,0)),"carton-piece-transfer");
            String marker="COST_V2_TEST-carton-chain-"+UUID.randomUUID().toString().substring(0,12);
            var page=new CostV2PurchaseGaps(c).draft(item,marker,"1","100");chooseUnit(c,item,carton);
            page.puQuantity(item.name(),"10");page.puSetLine(item.name(),"سعر الشراء","100");
            var invoice=save(c,page,marker);var purchase=c.data.read(invoice);c.result.put("cartonPurchase",purchase);
            var line=(Map<?,?>)((List<?>)purchase.get("lines")).getFirst();Assert.assertEquals(line.get("unitId"),carton.id());
            Assert.assertEquals(CostV2OwnedCase.number(line.get("quantity")).intValueExact(),10);
            Assert.assertEquals(CostV2OwnedCase.number(line.get("unitConversionRate")).intValueExact(),10);
            page.puDismiss();c.snapshot(item,1,"carton-chain-purchase","100","10",id);
            var sales=CostV2GapCasesTest.flow(c,item);var sale=sales.sell("30");c.result.put("pieceSale",sales.readOwned(sale));
            CostV2GapCasesTest.saleCost(c,sales.readOwned(sale),"30","10",id);c.snapshot(item,1,"piece-sale-before-transfer","70","10",id);
            var transfer=new StoreTest.TransferWorkflow(c.driver,new TestSupport.WorkflowEntity(item.id(),item.name()),"COST_V2_TEST-");
            c.dependencies.add(transfer);transfer.transfer(new TestSupport.WorkflowEntity(c.data.store(1).id(),c.data.store(1).name()),
                    new TestSupport.WorkflowEntity(destination.id(),destination.name()),"2",carton.name());
            var transferred=transfer.readOwnedTransfer();c.result.put("cartonTransfer",transferred);
            Assert.assertEquals(transferred.get("destinationStoreId"),destination.id());
            var moved=(Map<?,?>)((List<?>)transferred.get("lines")).getFirst();Assert.assertEquals(moved.get("unitId"),carton.id());
            Assert.assertEquals(CostV2OwnedCase.number(moved.get("quantity")).intValueExact(),2);
            Assert.assertEquals(CostV2OwnedCase.number(moved.get("unitConversionRate")).intValueExact(),10);
            c.snapshot(item,1,"carton-transfer-source","50","10",id);c.snapshot(item,2,"carton-piece-transfer-final","20","10",id);
            c.result.put("unitOracle","10 cartons purchased=100 pieces;30 pieces sold cost300;2 cartons transferred=20 pieces,value200;source50,destination20");
        });
    }
    @DataProvider public Object[][] unitReplacement()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"purchase-unit-replacement","purchase-unit-replacement-final");
    }
    @Test(dataProvider="unitReplacement",groups={"cost-v2","purchase-unit-replacement"})
    public void savedCartonsReplacedByExplicitEquivalentPieces(String policy)throws Exception{execute(policy,true);}
    @DataProvider public Object[][] missing()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"fractional-secondary-purchase","secondary-purchase-final");
    }
    @Test(dataProvider="missing",groups={"cost-v2","fractional-purchase-units"})
    @SuppressWarnings("unchecked")
    public void fractionalCartonPurchaseNormalizesQuantityAndCostOnce(String policy)throws Exception{
        execute(policy,false);
    }
    private void execute(String policy,boolean replacement)throws Exception{
        CostV2OwnedCase.run(policy,replacement?"purchase-unit-replacement":"fractional-secondary-purchase",c->{
            String id=replacement?"CV2-212":"CV2-211";c.result.put("caseIds",List.of(id));var carton=c.data.unit(2);
            var item=unitItem(c,carton,List.of(CostV2OwnedCase.stock(c.data.store(1),0,0)),"fractional-carton");
            String marker="COST_V2_TEST-fractional-carton-"+UUID.randomUUID().toString().substring(0,12);
            var page=new CostV2PurchaseGaps(c).draft(item,marker,"1","100");
            chooseUnit(c,item,carton);
            page.puQuantity(item.name(),replacement?"10":"1.25");page.puSetLine(item.name(),"سعر الشراء","100");
            var invoice=save(c,page,marker);var stored=c.data.read(invoice);
            c.result.put("fractionalSecondaryPurchase",stored);c.persist();
            var lines=(List<?>)stored.get("lines");Assert.assertEquals(lines.size(),1);var line=(Map<?,?>)lines.getFirst();
            Assert.assertEquals(line.get("itemId"),item.id());Assert.assertEquals(line.get("unitId"),carton.id());
            Assert.assertEquals(CostV2OwnedCase.number(line.get("unitConversionRate")).intValueExact(),10);
            Assert.assertEquals(CostV2OwnedCase.number(line.get("quantity")).compareTo(new java.math.BigDecimal(replacement?"10":"1.25")),0);
            Assert.assertEquals(CostV2OwnedCase.number(line.get("price")).compareTo(new java.math.BigDecimal("100")),0);
            Assert.assertEquals(CostV2OwnedCase.number(line.get("net")).compareTo(new java.math.BigDecimal(replacement?"1000":"125")),0);
            c.result.put("unitOracle",replacement?"10 cartons ×10 pieces=100 base units;1000/100=10; explicit replacement100 pieces@10 retains the same quantity/value":"1.25 cartons ×10 pieces=12.5 base units;125 net/12.5=10 cost per piece; conversion applied once");
            page.puDismiss();
            if(!replacement){c.snapshot(item,1,"secondary-purchase-final","12.5","10",id);return;}
            c.snapshot(item,1,"cartons-before-unit-replacement","100","10",id);
            page.puEdit("purch-invoice",invoice.id(),marker,item.name());
            if(!page.puHasDocumentSaveAction()||page.puSaveDisabled()){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","saved-unit-edit-unavailable","caseIds",List.of(id),"status","Blocked",
                        "reason","Native saved purchase editing unavailable; no forced unit update")));c.persist();return;
            }
            page.puCapture(marker,c.data.store(1).id(),item.id(),"Purchases");chooseUnit(c,item,c.data.unit(1));
            page.puQuantity(item.name(),"100");page.puSetLine(item.name(),"سعر الشراء","10");
            var changed=save(c,page,marker);Assert.assertEquals(changed.id(),invoice.id());var after=c.data.read(changed);
            c.result.put("purchaseAfterUnitReplacement",after);c.result.put("unitReplacementScope","Explicitly enter100 pieces@10 after10 cartons@100; automatic UI conversion is observed separately and not asserted");
            var changedLines=(List<?>)after.get("lines");Assert.assertEquals(changedLines.size(),1);var changedLine=(Map<?,?>)changedLines.getFirst();
            Assert.assertEquals(changedLine.get("unitId"),c.data.unit(1).id());Assert.assertEquals(changedLine.get("itemId"),item.id());
            Assert.assertEquals(CostV2OwnedCase.number(changedLine.get("unitConversionRate")).intValueExact(),1);
            Assert.assertEquals(CostV2OwnedCase.number(changedLine.get("quantity")).intValueExact(),100);
            Assert.assertEquals(CostV2OwnedCase.number(changedLine.get("price")).intValueExact(),10);
            Assert.assertEquals(CostV2OwnedCase.number(changedLine.get("net")).intValueExact(),1000);
            page.puDismiss();c.snapshot(item,1,"purchase-unit-replacement-final","100","10",id);
        });
    }

    private static void chooseUnit(CostV2OwnedCase c,PurchaseTestData.Record item,PurchaseTestData.Record unitRecord){
            // Same row/header/input contract used by PurchaseDocumentLines and AdditionOrderPage.unit.
            var unit=org.openqa.selenium.By.xpath("//form//tbody/tr[.//td[contains(normalize-space(),'"
                    +item.name()+"')]]/td[@aria-colindex=ancestor::table/thead/tr/th"
                    +"[normalize-space(.)='الوحدة']/@aria-colindex]//input[not(@type='hidden')]");
            var controls=c.driver.findElements(unit).stream().filter(org.openqa.selenium.WebElement::isDisplayed).toList();
            if(controls.size()!=1||!controls.getFirst().isEnabled())
                throw new org.testng.SkipException("Native purchase unit selector is missing or ambiguous; no forced unit mutation");
            new Plugin_ERP.Util.FormInteractions(new org.openqa.selenium.support.ui.WebDriverWait(c.driver,java.time.Duration.ofSeconds(25)),
                    e->new org.openqa.selenium.interactions.Actions(c.driver).scrollToElement(e).perform())
                    .choose(unit,unitRecord.name(),Plugin_ERP.Util.FormInteractions.OptionMatch.EXACT);
    }
    private static PurchaseTestData.Record unitItem(CostV2OwnedCase c,PurchaseTestData.Record carton,List<Map<String,Object>> stores,String label){
        var values=c.data.itemValues();values.put("isTaxable",false);values.put("itemTax",0);values.put("stores",stores);
        values.put("subUnits",List.of(PurchaseTestData.fields("unitId",carton.id(),"conversionRate",10,
                "barcode","CV2F"+UUID.randomUUID().toString().replace("-",""),"salesPrice",1000,"minSalesPrice",900,"maxSalesPrice",1100)));
        return c.data.fixture(label,"Items",values);
    }
    @SuppressWarnings("unchecked")
    private static PurchaseTestData.Record save(CostV2OwnedCase c,Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage page,String marker)throws Exception{
            try{page.puSave(false);page.puWaitSaveOutcome();page.puSettled();}
            finally{
                c.data.rememberAttempts(page.puAttempts(),page.puSaves(),marker);
                for(var saved:page.puSaves())c.data.track("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
            }
            Assert.assertEquals(page.puSaves().size(),1,page.puSaveErrors());var saved=page.puSaves().getFirst();
            return new PurchaseTestData.Record("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
    }
}
