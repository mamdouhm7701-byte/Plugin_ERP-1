package Purches;

import java.nio.file.Path;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** Fractional secondary-unit purchase reuses native purchase rows and owned journals. */
public final class CostV2PurchaseUnitsTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] factorChange()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"unit-factor-history","unit-factor-final");
    }
    @Test(dataProvider="factorChange",groups={"cost-v2","unit-factor-history"})
    @SuppressWarnings("unchecked")
    public void changedMajorUnitFactorPreservesEarlierBaseUnitsAndUsesNewFactorOnce(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"unit-factor-history",c->{
            String id="CV2-150";c.result.put("caseIds",List.of(id));var carton=c.data.unit(2);
            var item=unitItem(c,carton,List.of(CostV2OwnedCase.stock(c.data.store(1),0,0)),"unit-factor-history");
            String marker="QA-PU-factor-first-"+UUID.randomUUID().toString().substring(0,12);
            var purchasePage=new CostV2PurchaseGaps(c).draft(item,marker,"1","100");chooseUnit(c,item,carton);
            purchasePage.puQuantity(item.name(),"1");purchasePage.puSetLine(item.name(),"سعر الشراء","100");
            var first=save(c,purchasePage,marker);var original=c.data.read(first);purchasePage.puDismiss();
            Assert.assertEquals(CostV2OwnedCase.number(((Map<?,?>)((List<?>)original.get("lines")).getFirst()).get("unitConversionRate")).intValueExact(),10);
            c.snapshot(item,1,"before-factor-change","10","10",id);
            var productPage=new Plugin_ERP.System_Modules.Login.Products.AddProductsPage(c.driver);
            productPage.prOpen(Plugin_ERP.Enums.Pages.ADDITEM);productPage.prSearch(item.name());productPage.prWaitRow(item.name());productPage.prEdit(item.name());
            productPage.prTab("وحدات الصنف");
            productPage.prCapture(item.name());
            String row="//form//tr[.//td[contains(normalize-space(),'"+carton.name()+"')]]";
            c.result.put("nativeSubUnitsAfterExistingPurchase",c.data.read(item).get("subUnits"));c.persist();
            var edits=c.driver.findElements(org.openqa.selenium.By.xpath(row+"//*[local-name()='svg' and contains(@id,'-preview-icon')]"))
                    .stream().filter(org.openqa.selenium.WebElement::isDisplayed).toList();
            boolean nativeEdit=false;
            if(edits.size()==1){
                new org.openqa.selenium.interactions.Actions(c.driver).scrollToElement(edits.getFirst()).click(edits.getFirst()).perform();
                Object editor=new org.openqa.selenium.support.ui.WebDriverWait(c.driver,java.time.Duration.ofSeconds(15)).until(d->
                        Plugin_ERP.Util.VueComponentAccess.execute(d,"""
                        const vm=erpVue.root()?.$router?.currentRoute?.matched?.at(-1)?.instances?.default;
                        if(vm?.isUnitUpdated!==true||vm?.unitItem?.unitId!==arguments[0])return null;
                        return {unitId:vm.unitItem.unitId,conversionRate:vm.unitItem.conversionRate,isUnitUpdated:vm.isUnitUpdated};
                        """,carton.id()));
                c.result.put("nativeUnitEditorAfterTargetedClick",editor);c.persist();
                var factors=c.driver.findElements(org.openqa.selenium.By.cssSelector("form [data-title='معامل التحويل'] input[type='number']"))
                        .stream().filter(org.openqa.selenium.WebElement::isDisplayed).toList();
                if(factors.size()==1&&factors.getFirst().isEnabled()&&!Boolean.parseBoolean(factors.getFirst().getDomProperty("readOnly"))){
                    productPage.AddTransUnit("12");
                    String editLabel=Plugin_ERP.Util.VueComponentAccess.execute(c.driver,"return erpVue.root().$t('edit');").toString();
                    // The page also has a submit button with the same Edit label.
                    // Commit only the unit editor's native non-submit button first.
                    new Plugin_ERP.Util.FormInteractions(new org.openqa.selenium.support.ui.WebDriverWait(c.driver,java.time.Duration.ofSeconds(30)),
                            e->new org.openqa.selenium.interactions.Actions(c.driver).scrollToElement(e).perform())
                            .click(org.openqa.selenium.By.xpath("//form//button[@type='button' and normalize-space()='"+editLabel+"']"));
                    nativeEdit=true;c.result.put("unitFactorEditMode","Native existing-unit editor commit; separate master Save follows");
                }
            }
            var remove=c.driver.findElements(org.openqa.selenium.By.xpath(row+"//*[local-name()='svg' and contains(@class,'feather-trash')]"))
                    .stream().filter(org.openqa.selenium.WebElement::isDisplayed).toList();
            if(!nativeEdit){
                if(!edits.isEmpty())throw new org.testng.SkipException("Existing-unit Edit locks its factor; published native contract hides Delete for isUsed units. No forced assignment or deletion/re-add while edit mode is active.");
                if(remove.size()!=1)throw new org.testng.SkipException("Native unit-factor Edit/remove-readd path unavailable; preserved subunit metadata, no forced assignment");
                var originalUnit=(Map<?,?>)((List<?>)c.data.read(item).get("subUnits")).getFirst();
                new org.openqa.selenium.interactions.Actions(c.driver).scrollToElement(remove.getFirst()).click(remove.getFirst()).perform();
                productPage.prSubunit(carton.name(),originalUnit.get("barcode").toString(),"12");c.result.put("unitFactorEditMode","Native remove/re-add in the item draft, without editing the old purchase");
            }
            try{productPage.prSave();new org.openqa.selenium.support.ui.WebDriverWait(c.driver,java.time.Duration.ofSeconds(35)).until(d->!productPage.prSaves().isEmpty());productPage.prSettled();}
            finally{
                for(var saved:productPage.prSaves())c.data.track("Items",saved.get("id"),item.name(),(Map<String,Object>)saved.get("values"));
                if(productPage.prSaves().isEmpty())c.data.recoverAttemptedItems(productPage.prAttempts());
                c.result.put("unitFactorMasterAttempts",productPage.prAttempts());c.persist();
            }
            Assert.assertEquals(productPage.prSaves().size(),1,productPage.prSaveErrors());Assert.assertEquals(productPage.prSaves().getFirst().get("id"),item.id());
            var afterMaster=c.data.read(item);var unit=(Map<?,?>)((List<?>)afterMaster.get("subUnits")).getFirst();
            Assert.assertEquals(unit.get("unitId"),carton.id());Assert.assertEquals(CostV2OwnedCase.number(unit.get("conversionRate")).intValueExact(),12);
            var firstAfter=c.data.read(first);c.result.put("purchaseBeforeFactorChange",original);c.result.put("oldPurchaseAfterFactorChange",firstAfter);
            Assert.assertTrue(CostV2SourceDocument.differences(original,firstAfter).isEmpty(),"Existing purchase financial/base-unit conversion changed with master factor");
            c.snapshot(item,1,"old-base-quantity-preserved","10","10",id);
            marker="QA-PU-factor-second-"+UUID.randomUUID().toString().substring(0,12);
            purchasePage=new CostV2PurchaseGaps(c).draft(item,marker,"1","120");chooseUnit(c,item,carton);
            purchasePage.puQuantity(item.name(),"1");purchasePage.puSetLine(item.name(),"سعر الشراء","120");
            var second=save(c,purchasePage,marker);var latest=c.data.read(second);c.result.put("newPurchaseWithFactor12",latest);
            Assert.assertEquals(CostV2OwnedCase.number(((Map<?,?>)((List<?>)latest.get("lines")).getFirst()).get("unitConversionRate")).intValueExact(),12);
            c.result.put("unitFactorRuleBasis","User: earlier major unit factor10 means10 purchased base units; new factor12 applies once to new major-unit purchase.10+12=22 base units,value100+120=220,unit10 under both policies");
            c.snapshot(item,1,"unit-factor-final","22","10",id);
        });
    }
    @DataProvider public Object[][] cartonChain()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"carton-piece-transfer","carton-piece-transfer-final");
    }
    @Test(dataProvider="cartonChain",groups={"cost-v2","carton-piece-transfer"})
    public void cartonPurchasePieceSaleAndCartonTransferNormalizeOnce(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"carton-piece-transfer",c->{
            String id="CV2-189";c.result.put("caseIds",List.of(id));var carton=c.data.unit(2);var destination=c.data.store(2);
            var item=unitItem(c,carton,List.of(CostV2OwnedCase.stock(c.data.store(1),0,0),CostV2OwnedCase.stock(destination,0,0)),"carton-piece-transfer");
            String marker="QA-PU-carton-chain-"+UUID.randomUUID().toString().substring(0,12);
            var page=new CostV2PurchaseGaps(c).draft(item,marker,"1","100");chooseUnit(c,item,carton);
            page.puQuantity(item.name(),"10");page.puSetLine(item.name(),"سعر الشراء","100");
            var invoice=save(c,page,marker);var purchase=c.data.read(invoice);c.result.put("cartonPurchase",purchase);
            var line=(Map<?,?>)((List<?>)purchase.get("lines")).getFirst();Assert.assertEquals(line.get("unitId"),carton.id());
            Assert.assertEquals(CostV2OwnedCase.number(line.get("quantity")).intValueExact(),10);
            Assert.assertEquals(CostV2OwnedCase.number(line.get("unitConversionRate")).intValueExact(),10);
            page.puDismiss();c.snapshot(item,1,"carton-chain-purchase","100","10",id);
            var sales=CostV2GapCasesTest.flow(c,item);var sale=sales.sell("30");c.result.put("pieceSale",sales.readOwned(sale));
            CostV2GapCasesTest.saleCost(c,sales.readOwned(sale),"30","10",id);c.snapshot(item,1,"piece-sale-before-transfer","70","10",id);
            var transfer=new StoreTest.TransferWorkflow(c.driver,new TestSupport.WorkflowEntity(item.id(),item.name()));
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
        CostV2OwnedCase.run(this,policy,replacement?"purchase-unit-replacement":"fractional-secondary-purchase",c->{
            String id=replacement?"CV2-212":"CV2-211";c.result.put("caseIds",List.of(id));var carton=c.data.unit(2);
            var item=unitItem(c,carton,List.of(CostV2OwnedCase.stock(c.data.store(1),0,0)),"fractional-carton");
            String marker="QA-PU-fractional-carton-"+UUID.randomUUID().toString().substring(0,12);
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
            page.puCapture(marker,c.data.store(1).id(),item.id(),"Purchases");
            // Saved purchase rows load only their original unit in the published client.
            // Replace the line through the existing native draft controls to reload all item units.
            page.puRemoveLine(item.name());Assert.assertEquals(page.puLineCount(item.name()),0);
            page.puAddPicker(item.name());chooseUnit(c,item,c.data.unit(1));
            c.result.put("unitReplacementMode","Native remove/re-add inside the same owned invoice draft; no intermediate Save or service assignment");
            page.puQuantity(item.name(),"100");page.puSetLine(item.name(),"سعر الشراء","10");
            c.snapshot(item,1,"unit-replacement-draft-preserves-stock","100","10",id);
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
            try{new Plugin_ERP.Util.FormInteractions(new org.openqa.selenium.support.ui.WebDriverWait(c.driver,java.time.Duration.ofSeconds(25)),
                    e->new org.openqa.selenium.interactions.Actions(c.driver).scrollToElement(e).perform())
                    .choose(unit,unitRecord.name(),Plugin_ERP.Util.FormInteractions.OptionMatch.EXACT);
            }catch(org.openqa.selenium.TimeoutException failure){
                var itemValues=c.data.read(item);var details=new LinkedHashMap<String,Object>();
                details.put("expectedUnitId",unitRecord.id());details.put("expectedUnitName",unitRecord.name());
                details.put("mainUnitId",itemValues.get("mainUnitId"));details.put("subUnits",itemValues.get("subUnits"));
                details.put("nativeInputs",c.driver.findElements(unit).stream().map(e->e.getDomProperty("outerHTML")).toList());
                details.put("visibleOptions",c.driver.findElements(org.openqa.selenium.By.cssSelector("ul[role='listbox'] li")).stream()
                        .filter(org.openqa.selenium.WebElement::isDisplayed).map(org.openqa.selenium.WebElement::getText).toList());
                c.result.put("unitSelectionFailure",details);
                try{c.persist();}catch(Exception evidenceFailure){failure.addSuppressed(evidenceFailure);}
                throw failure;
            }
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
