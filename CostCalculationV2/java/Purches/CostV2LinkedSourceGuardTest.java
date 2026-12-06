package Purches;

import Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage;
import StoreTest.CostV2OpeningVoucherWorkflow;
import TestSupport.WorkflowEntity;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** The specifically confirmed exception: indirect purchase invoice with a linked receipt. */
public final class CostV2LinkedSourceGuardTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"indirect-source-delete-guard","indirect-source-guard-final");
    }
    @Test(dataProvider="missing",groups={"cost-v2","confirmed-linked-purchase-guard"})
    public void linkedReceivingPreventsDeletingItsIndirectPurchaseInvoice(String policy)throws Exception{
        CostV2OwnedCase.runIndirectPurchases(this,policy,"indirect-source-delete-guard",c->{
            String id="CV2-085";c.result.put("caseIds",List.of(id));var item=c.item("indirect-source-guard",0,0);
            var source=new CostV2PurchaseGaps(c).create(item,"10","20",LocalDate.now(ZoneId.of("Africa/Cairo")));
            var original=c.data.read(source);String code=original.get("code").toString();var page=new PurchaseModulePage(c.driver);
            page.puOpenLinkedReceipt(c.data.supplier().name(),code,source.id());
            var receipts=new CostV2OpeningVoucherWorkflow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.agent()),c.output);
            c.dependencies.add(receipts);var receipt=receipts.receivePurchase(source.id(),"4");var receiptBefore=receipts.read(receipt);
            var sourceBeforeDelete=c.data.read(source);
            Assert.assertTrue(CostV2SourceDocument.differences(original,sourceBeforeDelete).isEmpty(),"Receiving changed source purchase financial fields");
            c.snapshot(item,1,"before-indirect-source-deletion","4","20",id);
            page.puOpen("purch-invoice");page.puListScope(c.data.supplier().name());page.puListText("filteredCode",code);
            new WebDriverWait(c.driver,Duration.ofSeconds(30)).until(d->page.puListRows().size()==1
                    &&code.equals(String.valueOf(page.puListRows().getFirst().get("code"))));
            var buttons=c.driver.findElements(By.xpath("//table//tbody/tr[.//td[normalize-space()='"+code+"']]//button[@data-action-type='delete']"))
                    .stream().filter(WebElement::isDisplayed).toList();
            if(buttons.size()!=1){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","linked-delete-action-unqualified","caseIds",List.of(id),"status","Blocked",
                        "reason","No unique native owned-row Delete action; cannot attribute missing UI to the confirmed source-link guard")));c.persist();return;
            }
            boolean disabled=!buttons.getFirst().isEnabled();c.result.put("linkedSourceDeleteDisabled",disabled);
            if(!disabled){
                buttons.getFirst().click();
                new WebDriverWait(c.driver,Duration.ofSeconds(20)).until(ExpectedConditions.elementToBeClickable(By.cssSelector("button.swal2-confirm"))).click();
                new WebDriverWait(c.driver,Duration.ofSeconds(30)).until(d->c.data.read(source)==null
                        ||d.findElements(By.cssSelector(".swal2-icon-error,.invalid-feedback,.text-danger,.b-toast-danger,.v-toast__item--error"))
                            .stream().anyMatch(WebElement::isDisplayed));
                var feedback=c.driver.findElements(By.cssSelector(".swal2-html-container,.swal2-title,.b-toast-danger,.v-toast__item--error"))
                        .stream().filter(WebElement::isDisplayed).map(WebElement::getText).filter(t->!t.isBlank()).toList();
                c.result.put("linkedSourceDeletionFeedback",feedback);
            }
            var sourceAfterDelete=c.data.read(source);c.result.put("sourceBeforeForbiddenDelete",sourceBeforeDelete);c.result.put("sourceAfterForbiddenDelete",sourceAfterDelete);
            boolean unchanged=Objects.equals(sourceAfterDelete,sourceBeforeDelete)&&Objects.equals(receipts.read(receipt),receiptBefore);
            if(!unchanged)c.differences.add("Linked indirect purchase or receipt changed after forbidden source deletion");
            c.steps.add(new LinkedHashMap<>(Map.of("phase","linked-source-deletion-decision","caseIds",List.of(id),
                    "numericalStatus",unchanged?"Matched":"Mismatch","nativeActionDisabled",disabled)));
            c.snapshot(item,1,"indirect-source-guard-final","4","20",id);
        });
    }
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}
