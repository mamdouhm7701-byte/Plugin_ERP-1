package Purches;

import Invoice.SalesWorkflow;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.System_Modules.Login.Invoice.SalesModulePage;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

/** Later transactions do not impose a business deletion lock; missing native actions stay blocked. */
public final class CostV2ConfirmedDeletionTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-091","CV2-105","CV2-188"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"confirmed-deletion-"+id,"confirmed-deletion-final"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="missing",groups={"cost-v2","confirmed-dependent-deletion"})
    public void followingTransactionsDoNotPreventNativeSaleOrReturnDeletion(String policy,String id)throws Exception{
        CostV2OwnedCase.run(this,policy,"confirmed-deletion-"+id,c->{
            c.result.put("caseIds",List.of(id));boolean saleCase=id.equals("CV2-091"),linkedSale=id.equals("CV2-188");
            var item=c.item("dependent-deletion",saleCase||linkedSale?0:100,saleCase||linkedSale?0:10);
            var purchases=new CostV2PurchaseGaps(c);var day=LocalDate.now(ZoneId.of("Africa/Cairo"));
            var first=saleCase||linkedSale?purchases.create(item,linkedSale?"20":"10","10",day):null;
            var sales=CostV2GapCasesTest.flow(c,item);var sale=sales.sell(saleCase?"4":"10");
            SalesWorkflow.Document target=sale;PurchaseTestData.Record second=null;
            SalesWorkflow.Document linkedReturn=null;
            SalesWorkflow followingFlow=null;SalesWorkflow.Document followingSale=null;
            if(saleCase)second=purchases.create(item,"10","30",day);
            else {
                var returns=CostV2GapCasesTest.flow(c,item);linkedReturn=returns.returnPart(sale,"4");
                c.result.put("linkedReturnBeforeSourceDeletion",returns.readOwned(linkedReturn));
                if(!linkedSale){target=linkedReturn;followingFlow=CostV2GapCasesTest.flow(c,item);followingSale=followingFlow.sell("2");}
            }
            var borrowed=new PurchaseTestData.Record(target.endpoint(),target.id(),target.note(),target.values());
            var original=c.data.read(borrowed);Assert.assertNotNull(original);c.result.put("documentBeforeDeletion",original);
            var sourceSale=sales.readOwned(sale);
            var page=new SalesModulePage(c.driver);page.slEdit(saleCase||linkedSale?"invoice":"return-sales",target.id(),target.note(),item.name());
            Assert.assertEquals(page.slDocument().get("id"),target.id());
            if(!page.slHasDocumentDeleteAction()){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","native-deletion-unavailable","caseIds",List.of(id),"status","Blocked",
                        "reason","User confirms deletion is allowed despite later transactions; native UI exposes no document Delete action. No service bypass.")));
                c.persist();return;
            }
            var buttons=c.driver.findElements(By.xpath("//button[not(ancestor::tbody) and (@data-action-type='delete' or normalize-space()='حذف' or @title='حذف')] | //a[@role='menuitem' and normalize-space()='حذف']"))
                    .stream().filter(e->e.isDisplayed()&&e.isEnabled()).toList();
            Assert.assertEquals(buttons.size(),1,"Exactly one enabled document Delete required");buttons.getFirst().click();
            var screen=new ScreenPage(c.driver);
            new WebDriverWait(c.driver,Duration.ofSeconds(30)).until(d->screen.confirmationVisible()||c.data.read(borrowed)==null);
            if(screen.confirmationVisible())screen.confirm(true);
            new WebDriverWait(c.driver,Duration.ofSeconds(30)).until(d->c.data.read(borrowed)==null);
            c.result.put("deletionMode","Native document Delete and nullable owned-identity readback; original workflow retains cleanup ownership");
            if(linkedSale){
                Assert.assertNotNull(c.data.read(first));
                var returnRecord=new PurchaseTestData.Record(linkedReturn.endpoint(),linkedReturn.id(),linkedReturn.note(),linkedReturn.values());
                c.result.put("linkedReturnAfterSourceDeletion",c.data.read(returnRecord));c.result.put("stockAfterLinkedSaleDeletion",c.readStock(item,1));
                c.steps.add(new LinkedHashMap<>(Map.of("phase","confirmed-deletion-final","caseIds",List.of(id),"numericalStatus","Observed","status","Blocked",
                        "reason","Native source deletion is checked. Remaining/cascaded linked-return identity, stock and cost are recorded; intended linked-return handling after source deletion is not inferred from actual behavior.")));c.persist();return;
            }
            if(saleCase){Assert.assertNotNull(c.data.read(first));Assert.assertNotNull(c.data.read(second));}
            else {
                var after=sales.readOwned(sale);var changes=CostV2SourceDocument.differences(sourceSale,after);
                c.result.put("sourceSaleBeforeReturnDeletion",sourceSale);c.result.put("sourceSaleAfterReturnDeletion",after);
                c.result.put("sourceFinancialDifferences",changes);c.persist();
                Assert.assertTrue(changes.isEmpty(),"Deleting return changed source financial fields: "+changes);
                CostV2GapCasesTest.saleCost(c,followingFlow.readOwned(followingSale),"2","10",id);
            }
            c.snapshot(item,1,"confirmed-deletion-final",saleCase?"20":"88",saleCase?(policy.equals("LastPrice")?"30":"20"):"10",id);
        });
    }
}
