package Purches;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.openqa.selenium.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** Discover declared native quantity bounds; never invent a server limit or smallest increment. */
public final class CostV2QuantityLimitsTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-209","CV2-210"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"quantity-limit-"+id,"quantity-limit-final"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="missing",groups={"cost-v2","declared-purchase-quantity-limits"})
    public void declaredNativeMaximumAndNextIncrement(String policy,String id)throws Exception{
        CostV2OwnedCase.run(this,policy,"quantity-limit-"+id,c->{
            c.result.put("caseIds",List.of(id));var item=c.item("quantity-bound",0,0);
            String marker="QA-PU-limit-"+UUID.randomUUID().toString().substring(0,12);
            var helper=new CostV2PurchaseGaps(c);var page=helper.draft(item,marker,"1","1");
            var input=CostV2PurchaseNumericControl.input(c.driver,item.name(),"الكمية");
            String maximum=Objects.toString(input.getDomAttribute("max"),""),step=Objects.toString(input.getDomAttribute("step"),"");
            c.result.put("declaredInputBounds",Map.of("max",maximum,"step",step));c.persist();
            BigDecimal max=positive(maximum),increment=positive(step);
            if(max==null||id.equals("CV2-210")&&increment==null)
                throw new org.testng.SkipException("Native maximum/explicit increment unavailable; no arbitrary boundary was chosen");
            if(id.equals("CV2-209")){
                var saved=helper.create(item,max.toPlainString(),"1",LocalDate.now(ZoneId.of("Africa/Cairo")));
                var stored=c.data.read(saved);c.result.put("largeQuantityInvoice",stored);
                Assert.assertEquals(CostV2OwnedCase.number(stored.get("net")).compareTo(max),0,"Large exact invoice value changed");
                c.snapshot(item,1,"quantity-limit-final",max.toPlainString(),"1",id);return;
            }
            BigDecimal attempted=max.add(increment);var before=c.data.documentIdentities();
            input.sendKeys(Keys.chord(Keys.CONTROL,"a"),attempted.toPlainString(),Keys.TAB);
            String actual=Objects.toString(input.getDomProperty("value"),""),validation=Objects.toString(input.getDomProperty("validationMessage"),"");
            boolean clamped=!actual.equals(attempted.toPlainString())&&numericDifferent(actual,attempted);
            boolean disabled=page.puSaveDisabled();
            try{if(!clamped&&!disabled){page.puSave(false);page.puSettled();}}
            finally{
                c.data.rememberAttempts(page.puAttempts(),page.puSaves(),marker);
                for(var saved:page.puSaves())c.data.track("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
            }
            boolean visibleError=c.driver.findElements(By.cssSelector("small.text-danger,.invalid-feedback,.swal2-icon-error"))
                    .stream().anyMatch(WebElement::isDisplayed);
            String message=visibleError?page.puValidation():"";
            boolean feedback=disabled||!validation.isBlank()||!page.puSaveErrors().equals("[]")||!message.isBlank();
            boolean rejected=!clamped&&feedback&&page.puSaves().isEmpty();
            var evidence=new LinkedHashMap<String,Object>();evidence.put("phase","above-declared-maximum");evidence.put("caseIds",List.of(id));
            evidence.put("attemptedQuantity",attempted);evidence.put("visibleQuantity",actual);evidence.put("browserValidation",validation);
            evidence.put("visibleValidation",message);
            evidence.put("capturedSaves",page.puSaves());evidence.put("saveErrors",page.puSaveErrors());
            evidence.put("numericalStatus",rejected?"Matched":"Mismatch");c.steps.add(evidence);
            if(!rejected)c.differences.add("Above-limit input was saved, silently changed, or not explicitly rejected");
            try{c.data.verifyNoNewDocuments(before);}catch(AssertionError unexpected){c.differences.add("Above-limit input committed a new owned document");}
            c.persist();c.snapshot(item,1,"quantity-limit-final","0","0",id);
        });
    }
    private static BigDecimal positive(String value){try{var n=new BigDecimal(value);return n.signum()>0?n:null;}catch(NumberFormatException ignored){return null;}}
    private static boolean numericDifferent(String value,BigDecimal expected){try{return new BigDecimal(value).compareTo(expected)!=0;}catch(NumberFormatException invalid){return true;}}
}
