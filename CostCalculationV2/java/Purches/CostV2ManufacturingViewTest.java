package Purches;

import StoreTest.CostV2WarehouseFlow;
import TestSupport.WorkflowEntity;
import Plugin_ERP.Util.*;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

/** Native consumed-material view is distinct from the output order and printed manufacturing report.
 * A missing/ambiguous relation or print contract stays partial, never a report pass. */
public final class CostV2ManufacturingViewTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"manufacturing-consumed-view","manufacturing-consumed-view-observed");
    }
    @Test(dataProvider="missing",groups={"cost-v2","manufacturing-consumed-view"})
    @SuppressWarnings("unchecked")
    public void nativeConsumedMaterialViewReconcilesOwnedManufacturingWithoutClaimingUnqualifiedPrint(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"manufacturing-consumed-view",c->{
            String id="CV2-200";c.result.put("caseIds",List.of(id));var raw=c.item("consumed-view-raw",100,10);var control=c.item("consumed-view-control",17,7);
            var values=c.data.itemValues();values.put("isTaxable",false);values.put("itemTax",0);values.put("isManufacturingItem",true);
            values.put("componentsStoreId",c.data.store(1).id());values.put("stores",List.of(CostV2OwnedCase.stock(c.data.store(1),0,0)));
            values.put("components",List.of(PurchaseTestData.fields("componentId",raw.id(),"unitId",c.data.unit(1).id(),"requiredQuantity",2)));
            var product=c.data.fixture("consumed-view-product","Items",values);var flow=new CostV2WarehouseFlow(c.driver,ref(product),ref(c.data.store(1)),null,CostV2WarehouseFlow.Mode.MANUFACTURING);
            c.dependencies.add(flow);var made=flow.create("4",LocalDate.now(ZoneId.of("Africa/Cairo")));c.result.put("outputManufacturingOrder",made);
            CostV2GapCasesTest.saleCost(c,made,"4","20",id);c.snapshot(raw,1,"consumed-view-raw-before","92","10",id);c.snapshot(product,1,"consumed-view-product-before","4","20",id);
            Map<String,Object> view;
            try{
                Object consumedId=flow.openLinkedConsumedMaterialView();c.result.put("linkedConsumedMaterialId",consumedId);c.persist();
                view=(Map<String,Object>)new WebDriverWait(c.driver,Duration.ofSeconds(35)).until(d->VueComponentAccess.execute(d,"""
                    const vm=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default,s=vm?.selectedItem;
                    if(erpVue.root().$router.currentRoute.name!=='manufacturingExchangeOrder'||!s?.id||!s.lines?.length)return null;
                    if(!s.lines.every(l=>l.itemId===arguments[0]))return null;
                    return JSON.parse(JSON.stringify(s));
                    """,raw.id()));
            }catch(TimeoutException unavailable){
                observed(c,id,"Native orders list did not expose one consumed row with exact output-source/store linkage and native preview, or its owned raw view did not load. No output-ID substitution, code-only matching or report pass.");return;
            }
            Assert.assertEquals(view.get("id"),c.result.get("linkedConsumedMaterialId"),"Native view must resolve the exact source-linked consumed document");
            c.result.put("nativeConsumedMaterialView",view);c.persist();
            Assert.assertEquals(view.get("storeId"),c.data.store(1).id());var lines=(List<?>)view.get("lines");Assert.assertEquals(lines.size(),1);
            var line=(Map<?,?>)lines.getFirst();Assert.assertEquals(line.get("unitId"),c.data.unit(1).id());
            Assert.assertEquals(CostV2OwnedCase.number(line.get("quantity")).intValueExact(),8,"4 outputs must consume2 raw units each, not an output quantity masquerading as raw consumption");
            Assert.assertEquals(CostV2OwnedCase.number(line.get("costPrice")).intValueExact(),10);
            Assert.assertEquals(CostV2OwnedCase.number(line.get("total")).intValueExact(),80);
            var rows=c.driver.findElements(By.xpath("//table/tbody/tr[.//td[contains(normalize-space(),'"+raw.name()+"')]]"))
                    .stream().filter(WebElement::isDisplayed).toList();
            if(rows.size()!=1){observed(c,id,"Owned consumed data readback matched but native rendered row is missing or ambiguous; no report content pass.");return;}
            var displayed=DisplayedTableRow.values(rows.getFirst());c.result.put("displayedConsumedRawRow",displayed);
            for(var entry:Map.of("Count","8","costPrice","10","total","80").entrySet()){
                String heading=VueComponentAccess.execute(c.driver,"return erpVue.root().$t(arguments[0]);",entry.getKey()).toString();
                if(!displayed.containsKey(heading)){observed(c,id,"Native cost/quantity column unavailable; explicit readback is not substituted for rendered report values");return;}
                Assert.assertEquals(DecimalAmountComparison.decimal(displayed.get(heading)).compareTo(new java.math.BigDecimal(entry.getValue())),0,"Native consumed row "+entry.getKey());
            }
            c.snapshot(raw,1,"consumed-view-readonly-raw","92","10",id);c.snapshot(product,1,"consumed-view-readonly-product","4","20",id);c.snapshot(control,1,"consumed-view-control","17","7",id);
            observed(c,id,"Native consumed-material view and rendered quantity/cost/total reconciled. Published print identifier ManufacturingExchangeOrder-ar is known, but printed report identity/columns are not qualified; CV2-200 remains partial.");
        });
    }
    private static void observed(CostV2OwnedCase c,String id,String reason)throws Exception{
        c.steps.add(new LinkedHashMap<>(Map.of("phase","manufacturing-consumed-view-observed","caseIds",List.of(id),"numericalStatus","Observed","status","Blocked","reason",reason)));c.persist();
    }
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}
