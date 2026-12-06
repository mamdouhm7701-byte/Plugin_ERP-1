package Purches;

import Plugin_ERP.Enums.Pages;
import Plugin_ERP.System_Modules.Login.Products.AddProductsPage;
import StoreTest.CostV2WarehouseFlow;
import TestSupport.WorkflowEntity;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

/** Native BOM-definition changes and new consumption are separated from unconfirmed historical repricing. */
public final class CostV2MasterHistoryStudyTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"bom-definition-history","bom-definition-observed");
    }
    @Test(dataProvider="missing",groups={"cost-v2","bom-definition-history-study"})
    @SuppressWarnings("unchecked")
    public void changedBomDefinitionUsesNewConsumptionWithoutInventingHistoricalRecalculation(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"bom-definition-history",c->{
            String id="CV2-151";c.result.put("caseIds",List.of(id));var raw=c.item("bom-history-raw",100,10);
            var values=c.data.itemValues();values.put("isTaxable",false);values.put("itemTax",0);values.put("isManufacturingItem",true);
            values.put("componentsStoreId",c.data.store(1).id());values.put("stores",List.of(CostV2OwnedCase.stock(c.data.store(1),0,0)));
            values.put("components",List.of(PurchaseTestData.fields("componentId",raw.id(),"unitId",c.data.unit(1).id(),"requiredQuantity",2)));
            var product=c.data.fixture("bom-history-product","Items",values);var day=LocalDate.now(ZoneId.of("Africa/Cairo"));
            var first=new CostV2WarehouseFlow(c.driver,ref(product),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.MANUFACTURING);
            c.dependencies.add(first);var old=first.create("4",day);c.result.put("manufacturingBeforeDefinitionChange",old);
            CostV2GapCasesTest.saleCost(c,old,"4","20",id);c.snapshot(raw,1,"raw-before-bom-definition-change","92","10",id);
            c.snapshot(product,1,"product-before-bom-definition-change","4","20",id);
            var page=new AddProductsPage(c.driver);page.prOpen(Pages.ADDITEM);page.prSearch(product.name());page.prWaitRow(product.name());page.prEdit(product.name());
            page.prTab("المكونات");var input=By.xpath("//form//tr[.//td[contains(normalize-space(),'"+raw.name()+"')]]//input[@type='number'][1]");
            var controls=c.driver.findElements(input).stream().filter(WebElement::isDisplayed).toList();
            if(controls.size()!=1||!controls.getFirst().isEnabled()||Boolean.parseBoolean(controls.getFirst().getDomProperty("readOnly")))
                throw new org.testng.SkipException("Native owned BOM required-quantity field unavailable; no forced master update");
            page.prType(input,"3");page.prCapture(product.name());
            try{page.prSave();new WebDriverWait(c.driver,Duration.ofSeconds(35)).until(d->!page.prSaves().isEmpty());page.prSettled();}
            finally{
                for(var saved:page.prSaves())c.data.track("Items",saved.get("id"),product.name(),(Map<String,Object>)saved.get("values"));
                if(page.prSaves().isEmpty())c.data.recoverAttemptedItems(page.prAttempts());
                c.result.put("bomMasterSaveAttempts",page.prAttempts());c.persist();
            }
            Assert.assertEquals(page.prSaves().size(),1,page.prSaveErrors());Assert.assertEquals(page.prSaves().getFirst().get("id"),product.id());
            var savedProduct=c.data.read(product);var components=(List<?>)savedProduct.get("components");Assert.assertEquals(components.size(),1);
            var component=(Map<?,?>)components.getFirst();Assert.assertEquals(component.get("componentId"),raw.id());
            Assert.assertEquals(CostV2OwnedCase.number(component.get("requiredQuantity")).compareTo(new BigDecimal("3")),0);
            c.result.put("oldManufacturingAfterDefinitionChange",first.read());c.result.put("rawAfterDefinitionChange",c.readStock(raw,1));
            c.result.put("productAfterDefinitionChange",c.readStock(product,1));
            var beforeRaw=CostV2OwnedCase.number(c.readStock(raw,1).get("currentBalance"));var beforeProduct=CostV2OwnedCase.number(c.readStock(product,1).get("currentBalance"));
            var second=new CostV2WarehouseFlow(c.driver,ref(product),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.MANUFACTURING);
            c.dependencies.add(second);var made=second.create("1",day);c.result.put("manufacturingWithNewDefinition",made);
            CostV2GapCasesTest.saleCost(c,made,"1","30",id);
            c.snapshot(raw,1,"new-definition-consumes-three-only",beforeRaw.subtract(new BigDecimal("3")).toPlainString(),"10",id);
            c.snapshot(product,1,"new-definition-adds-one-product",beforeProduct.add(BigDecimal.ONE).toPlainString(),null,id);
            c.steps.add(new LinkedHashMap<>(Map.of("phase","bom-definition-observed","caseIds",List.of(id),"numericalStatus","Observed","status","Blocked",
                    "reason","Saved new BOM3 and subsequent manufacture1 consuming3@10 with unit cost30 are checked. Existing manufacturing/master stock repricing after definition edits is observation, not an approved historical rule.")));c.persist();
        });
    }
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}
