package Purches;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** User-confirmed rule: a purchase discount changes invoice amounts, never inventory unit cost. */
public final class CostV2PurchaseDiscountTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] itemDiscount()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"item-discount-inventory","item-discount-final");
    }
    @Test(dataProvider="itemDiscount",groups={"cost-v2","purchase-item-discount-inventory"})
    public void itemDiscountLeavesInventoryUnitCostUnchanged(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"item-discount-inventory",Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy.NET_BASED,
                Plugin_ERP.BranchProfiles.BranchPolicies.DiscountLevel.ITEMS,c->{
            String id="CV2-076";c.result.put("caseIds",List.of(id));var item=c.item("item-discount",0,0);
            String marker="QA-PU-item-discount-"+UUID.randomUUID().toString().substring(0,12);
            var page=new CostV2PurchaseGaps(c).draft(item,marker,"10","100");
            var headers=c.driver.findElements(org.openqa.selenium.By.cssSelector("form table thead th")).stream()
                    .filter(org.openqa.selenium.WebElement::isDisplayed).map(e->e.getDomProperty("textContent").trim()).toList();
            c.result.put("observedPurchaseLineHeadings",headers);c.persist();
            var percentage=headers.stream().filter(h->h.contains("خصم")&&(h.contains("نسبة")||h.contains("%"))).toList();
            if(percentage.size()!=1)throw new org.testng.SkipException("Exactly one native line discount-percentage heading must be observed; no heading or selector guessed");
            var limit=page.puUserDiscountLimit();
            if(limit!=null&&limit.compareTo(BigDecimal.TEN)<0)throw new org.testng.SkipException("Required10% exceeds native allowance; no permission override");
            var input=CostV2PurchaseNumericControl.enter(c.driver,item.name(),percentage.getFirst(),"10");
            c.result.put("nativeItemDiscount",input);c.persist();
            if(!input.get("visible").matches("10(?:[.]0+)?"))throw new org.testng.SkipException("Native line discount10% not confirmed; no normalized input saved");
            var stored=save(c,page,marker,limit);c.result.put("discountedPurchase",stored);
            var lines=(List<?>)stored.get("lines");Assert.assertEquals(lines.size(),1);var line=(Map<?,?>)lines.getFirst();
            Assert.assertEquals(line.get("itemId"),item.id());
            Assert.assertEquals(CostV2OwnedCase.number(line.get("quantity")).intValueExact(),10);
            Assert.assertEquals(CostV2OwnedCase.number(line.get("price")).intValueExact(),100);
            Assert.assertEquals(CostV2OwnedCase.number(line.get("discountPercentage")).intValueExact(),10);
            Assert.assertEquals(CostV2OwnedCase.number(stored.get("netBeforeTaxes")).compareTo(new BigDecimal("900")),0);
            c.result.put("confirmedRule","User2026-12-02: line discount changes invoice amount900, not inventory value1000 or unit cost100");
            page.puDismiss();c.snapshot(item,1,"item-discount-final","10","100",id);
        });
    }
    @DataProvider public Object[][] missing()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"invoice-discount-inventory","discount-inventory-final");
    }
    @Test(dataProvider="missing",groups={"cost-v2","purchase-discount-inventory"})
    @SuppressWarnings("unchecked")
    public void invoiceDiscountDoesNotReduceEitherItemInventoryCost(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"invoice-discount-inventory",c->{
            String id="CV2-077";c.result.put("caseIds",List.of(id));
            c.result.put("confirmedRule","User2026-12-02: purchase discount does not change inventory cost. No proportional inventory discount allocation.");
            var a=c.item("discount-a",0,0);var b=c.item("discount-b",0,0);
            String marker="QA-PU-discount-"+UUID.randomUUID().toString().substring(0,12);
            var page=new CostV2PurchaseGaps(c).draft(a,marker,"10","10");
            page.puAddPicker(b.name());page.puQuantity(b.name(),"5");page.puSetLine(b.name(),"سعر الشراء","20");
            var limit=page.puUserDiscountLimit();c.result.put("observedUserDiscountLimit",limit);
            if(limit!=null&&limit.compareTo(BigDecimal.TEN)<0)
                throw new org.testng.SkipException("User discount allowance below required10%; no permission override");
            page.puDiscount("20",false);
            var stored=save(c,page,marker,limit);
            c.result.put("discountedPurchase",stored);c.persist();
            var lines=(List<?>)stored.get("lines");Assert.assertEquals(lines.size(),2);
            Assert.assertEquals(lines.stream().map(v->((Map<?,?>)v).get("itemId")).collect(java.util.stream.Collectors.toSet()),Set.of(a.id(),b.id()));
            boolean amounts=CostV2OwnedCase.number(stored.get("total")).compareTo(new BigDecimal("200"))==0
                    &&CostV2OwnedCase.number(stored.get("discountValue")).compareTo(new BigDecimal("20"))==0
                    &&CostV2OwnedCase.number(stored.get("netBeforeTaxes")).compareTo(new BigDecimal("180"))==0;
            c.steps.add(new LinkedHashMap<>(Map.of("phase","discount-invoice-amounts","caseIds",List.of(id),
                    "expectedTotal","200","expectedDiscount","20","expectedBeforeTax","180","numericalStatus",amounts?"Matched":"Mismatch")));
            if(!amounts)c.differences.add(id+" invoice total/discount/before-tax mismatch");
            page.puDismiss();c.snapshot(a,1,"discount-item-a","10","10",id);
            c.snapshot(b,1,"discount-inventory-final","5","20",id);
            c.result.put("expectedInventoryValue","200");c.result.put("expectedInvoiceBeforeTax","180");c.persist();
        });
    }

    @SuppressWarnings("unchecked")
    private static Map<String,Object> save(CostV2OwnedCase c,Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage page,
                                           String marker,BigDecimal limit)throws Exception {
        try{page.puSave(false);page.puWaitSaveOutcome();page.puSettled();}
        finally{
            c.data.rememberAttempts(page.puAttempts(),page.puSaves(),marker);
            for(var saved:page.puSaves())c.data.track("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
            c.result.put("discountSaveErrors",page.puSaveErrors());c.result.put("discountCapturedSaves",page.puSaves());c.persist();
        }
        if(page.puSaves().isEmpty()){
            Assert.assertTrue(page.puSaveErrors().contains("DiscountPercentageGreaterThanAllowedDiscountPercentageForThatUser"),
                "Discount did not persist and no recognized permission rejection was captured: "+page.puSaveErrors());
            Assert.assertNull(limit,"Exposed allowed discount must not contradict the native permission rejection");
            throw new org.testng.SkipException("Discount permission rejection observed with no exposed allowance; inventory rule not qualified");
        }
        Assert.assertEquals(page.puSaves().size(),1,page.puSaveErrors());var saved=page.puSaves().getFirst();
        var stored=c.data.read(new PurchaseTestData.Record("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values")));
        return stored;
    }
}
