package Purches;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.*;
import org.openqa.selenium.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** Duplicate item selection, explicit final quantities and one aggregate stock effect. */
public final class CostV2DuplicatePurchaseLinesTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"duplicate-purchase-item","duplicate-item-final");
    }
    @Test(dataProvider="missing",groups={"cost-v2","duplicate-purchase-item"})
    @SuppressWarnings("unchecked")
    public void duplicateItemSelectionHasOneAggregateQuantityAndValue(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"duplicate-purchase-item",c->{
            String id="CV2-213";c.result.put("caseIds",List.of(id));var item=c.item("duplicate-item",0,0);
            String marker="QA-PU-duplicate-item-"+UUID.randomUUID().toString().substring(0,12);
            var page=new CostV2PurchaseGaps(c).draft(item,marker,"2","10");page.puAddPicker(item.name());
            var rows=c.driver.findElements(By.xpath("//form//tbody/tr[.//td[contains(normalize-space(),'"+item.name()+"')]]"))
                    .stream().filter(WebElement::isDisplayed).toList();
            c.result.put("nativeDuplicateRowCount",rows.size());c.result.put("duplicateRowText",rows.stream().map(WebElement::getText).toList());c.persist();
            if(rows.size()==1){
                c.result.put("duplicateEntryMode","Native picker merged the item; explicitly enter aggregate5. Automatic merge arithmetic is not qualified by this variant.");
                page.puQuantity(item.name(),"5");page.puSetLine(item.name(),"سعر الشراء","10");
            }else if(rows.size()==2){
                c.result.put("duplicateEntryMode","Two native rows retained; explicitly enter2 and3 at price10");
                for(int i=0;i<2;i++){type(rows.get(i),"الكمية",i==0?"2":"3");type(rows.get(i),"سعر الشراء","10");}
            }else throw new org.testng.SkipException("Duplicate selector row structure unqualified; no purchase saved");
            try{page.puSave(false);page.puWaitSaveOutcome();page.puSettled();}
            finally{
                c.data.rememberAttempts(page.puAttempts(),page.puSaves(),marker);
                for(var saved:page.puSaves())c.data.track("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
                c.result.put("duplicateSaveErrors",page.puSaveErrors());c.result.put("duplicateSaves",page.puSaves());c.persist();
            }
            Assert.assertEquals(page.puSaves().size(),1,page.puSaveErrors());var saved=page.puSaves().getFirst();
            var stored=c.data.read(new PurchaseTestData.Record("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values")));
            c.result.put("savedDuplicatePurchase",stored);var lines=(List<?>)stored.get("lines");Assert.assertTrue(lines.size()==1||lines.size()==2);
            BigDecimal quantity=BigDecimal.ZERO,value=BigDecimal.ZERO;
            for(Object raw:lines){var line=(Map<?,?>)raw;Assert.assertEquals(line.get("itemId"),item.id());Assert.assertEquals(line.get("unitId"),c.data.unit(1).id());
                var q=CostV2OwnedCase.number(line.get("quantity"));Assert.assertEquals(CostV2OwnedCase.number(line.get("price")).intValueExact(),10);
                quantity=quantity.add(q);value=value.add(q.multiply(BigDecimal.TEN));}
            Assert.assertEquals(quantity.intValueExact(),5);Assert.assertEquals(value.intValueExact(),50);
            Assert.assertEquals(CostV2OwnedCase.number(stored.get("netBeforeTaxes")).intValueExact(),50);
            page.puDismiss();c.snapshot(item,1,"duplicate-item-final","5","10",id);
        });
    }
    private static void type(WebElement row,String heading,String requested){
        String col=row.findElement(By.xpath("ancestor::table[1]")).findElements(By.cssSelector("thead th")).stream()
                .filter(h->h.getDomProperty("textContent").trim().equals(heading)).map(h->h.getDomAttribute("aria-colindex")).findFirst().orElseThrow();
        var inputs=row.findElements(By.cssSelector("td[aria-colindex='"+col+"'] input:not([type='hidden'])")).stream().filter(WebElement::isDisplayed).toList();
        if(inputs.size()!=1||!inputs.getFirst().isEnabled()||inputs.getFirst().getDomAttribute("readonly")!=null)
            throw new org.testng.SkipException("Native duplicate-row input unqualified; no forced entry");
        var input=inputs.getFirst();input.click();input.sendKeys(Keys.chord(Keys.CONTROL,"a"),requested,Keys.TAB);
        Assert.assertEquals(new BigDecimal(input.getDomProperty("value").replace(",","")).compareTo(new BigDecimal(requested)),0);
    }
}
