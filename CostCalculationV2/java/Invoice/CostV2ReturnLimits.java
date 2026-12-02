package Invoice;

import Plugin_ERP.System_Modules.Login.Invoice.SalesModulePage;
import TestSupport.WorkflowEntity;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

/** Rejected linked returns: observe native feedback, captured writes and owned recovery separately. */
public final class CostV2ReturnLimits implements AutoCloseable {
    private final SalesTestData data;
    private final SalesModulePage page;
    private final WebDriver driver;
    private final WorkflowEntity item,store;
    private String marker;
    private boolean borrowedEdit;
    public CostV2ReturnLimits(WebDriver driver,WorkflowEntity item,WorkflowEntity store){
        this.driver=driver;this.item=item;this.store=store;
        data=new SalesTestData(driver,UUID.randomUUID().toString().substring(0,12),"sales","COST_V2_TEST-");
        data.beginScenario();page=new SalesModulePage(driver);
    }
    public Map<String,Object> reject(SalesWorkflow.Document source,String quantity,SalesWorkflow.Document edit,String maximum){
        borrowedEdit=edit!=null;
        marker=edit==null?"COST_V2_TEST-return-limit-"+UUID.randomUUID().toString().substring(0,12):edit.note();
        if(edit==null)page.slLinkedReturn(source.id(),item.name());
        else page.slEdit("return-sales",edit.id(),edit.note(),item.name());
        var result=new LinkedHashMap<String,Object>();result.put("attemptedQuantity",quantity);
        if(!page.slHasDocumentSaveAction()||page.slLineReadOnly(item.name(),"الكمية")){
            result.put("status","Blocked");result.put("reason","Native linked return quantity editing unavailable");return result;
        }
        page.slCapture(marker,store.id(),item.id(),"ItemTransactions-ReturnSales");
        var before=data.documentIdentities();
        if(edit==null)page.slNotes(marker);
        try{page.slQuantity(item.name(),quantity);}
        catch(org.openqa.selenium.TimeoutException unavailable){
            String visible=page.slLineValues(item.name()).get("الكمية");
            if(visible==null||new java.math.BigDecimal(visible.replace(",","")).compareTo(new java.math.BigDecimal(maximum))!=0
                    ||new java.math.BigDecimal(quantity).compareTo(new java.math.BigDecimal(maximum))<=0)throw unavailable;
            capture();data.verifyNoNewDocuments(before);
            Assert.assertTrue(page.slSaves().isEmpty(),"Native input bound must not commit a return");
            result.put("visibleBoundedQuantity",visible);result.put("maximumReturnable",maximum);
            result.put("status","Blocked");
            result.put("reason","Requested excess input was not confirmed; observed maximum retained. Native bounding versus interaction timeout remains unqualified; no Save attempted");
            return result;
        }
        try{
            if(page.slSaveDisabled())result.put("feedback","Native Save disabled");
            else {
                page.slSave(false);
                new WebDriverWait(driver,Duration.ofSeconds(30)).until(d->{
                    capture();return !page.slSaves().isEmpty()||!page.slSaveErrors().equals("[]")
                            ||d.findElements(org.openqa.selenium.By.cssSelector("small.text-danger,.invalid-feedback,.swal2-icon-error"))
                                .stream().anyMatch(org.openqa.selenium.WebElement::isDisplayed);
                });page.slSettled();
                if(page.slSaves().isEmpty())result.put("feedback",page.slValidation());
            }
        }finally{capture();result.put("capturedSaves",page.slSaves());result.put("saveErrors",page.slSaveErrors());}
        result.put("capturedAttempts",page.slAttempts());
        boolean rejected=page.slSaves().isEmpty();result.put("rejected",rejected);
        result.put("numericalStatus",rejected?"Matched":"Mismatch");
        if(edit==null)try{data.verifyNoNewDocuments(before);}
        catch(AssertionError unexpected){
            result.put("documentIdentityMismatch",true);result.put("identityVerificationFailure",unexpected.getMessage());
            var added=new HashSet<>(data.documentIdentities());added.removeAll(before);result.put("newlyTrackedDocuments",added);
            if(!added.isEmpty()){
                result.put("rejected",false);result.put("numericalStatus","Mismatch");
            }else{
                result.put("status","Blocked");result.put("reason","Rejection observed but uncertain-write identity verification did not complete; no committed document is inferred");
                result.remove("numericalStatus");result.remove("rejected");
            }
        }
        page.slDismiss();
        return result;
    }
    @SuppressWarnings("unchecked") private void capture(){
        if(borrowedEdit)return; // The caller captures edits in the original document owner's journal.
        if(marker==null||!marker.equals(page.slCaptureMarker()))return;
        data.rememberAttempts(page.slAttempts(),page.slSaves(),marker);
        for(var saved:page.slSaves())data.track("ItemTransactions-ReturnSales",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
    }
    @Override public void close(){capture();data.close();}
}
