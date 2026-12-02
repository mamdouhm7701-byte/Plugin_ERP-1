package Purches;

import Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage;
import java.time.*;
import java.util.*;
import org.testng.Assert;

/** Native missing purchase journeys. Every saved/uncertain request retains its existing journal. */
final class CostV2PurchaseGaps {
    private final CostV2OwnedCase c;
    private final PurchaseModulePage page;
    private final CostV2PurchaseLifecycle purchases=new CostV2PurchaseLifecycle();
    CostV2PurchaseGaps(CostV2OwnedCase c){this.c=c;page=new PurchaseModulePage(c.driver);}

    void middlePurchase(boolean edit)throws Exception {
        c.result.put("caseIds",List.of(edit?"CV2-052":"CV2-053"));
        var item=c.item("middle-purchase",0,0);
        var day=LocalDate.now(ZoneId.of("Africa/Cairo")).minusDays(3);
        var first=create(item,"10","10",day);
        var middle=create(item,"10","20",day.plusDays(1));
        var last=create(item,"10","30",day.plusDays(2));
        c.result.put("orderedPurchaseIds",List.of(first.id(),middle.id(),last.id()));
        if(edit){
            if(open(middle,item)){
                page.puSetLine(item.name(),"سعر الشراء","40");save(middle);
                c.snapshot(item,1,"middle-price-edited","30",cost("800","30","30"),"CV2-052");
            }else blocked("middle-edit-unavailable","CV2-052");
            return;
        }
        delete(middle);
        c.snapshot(item,1,"middle-deleted","20",c.policy.equals("LastPrice")?"30":"20","CV2-053");
        Assert.assertNotNull(c.data.read(first));Assert.assertNotNull(c.data.read(last));
    }

    void independentLines()throws Exception {
        c.result.put("caseIds",List.of("CV2-196"));
        var a=c.item("line-a",0,0);var b=c.item("line-b",0,0);
        var invoice=create(a,"10","10",LocalDate.now(ZoneId.of("Africa/Cairo")));
        if(!open(invoice,a)){blocked("independent-lines-unavailable","CV2-196");return;}
        page.puAddPicker(b.name());page.puQuantity(b.name(),"10");page.puSetLine(b.name(),"سعر الشراء","30");save(invoice);
        c.snapshot(b,1,"line-b-before","10","30","CV2-196");
        Assert.assertTrue(open(invoice,a));page.puSetLine(a.name(),"سعر الشراء","20");save(invoice);
        c.snapshot(a,1,"line-a-after","10","20","CV2-196");
        c.snapshot(b,1,"line-b-after","10","30","CV2-196");
        var ids=((List<?>)c.data.read(invoice).get("lines")).stream().map(v->((Map<?,?>)v).get("itemId")).toList();
        Assert.assertEquals(new HashSet<>(ids),Set.of(a.id(),b.id()));Assert.assertEquals(ids.size(),2);
    }

    void discardAndRecreate(boolean discard)throws Exception {
        c.result.put("caseIds",List.of(discard?"CV2-221":"CV2-195"));
        if(discard){
        var item=c.item("discard-recreate",100,10);
        var invoice=create(item,"10","10",LocalDate.now(ZoneId.of("Africa/Cairo")));
        var original=c.data.read(invoice);var before=c.data.read(item).get("stores");
        if(open(invoice,item)){
            page.puSetLine(item.name(),"سعر الشراء","20");page.puOpen("purch-invoice");
            page.puEdit("purch-invoice",invoice.id(),invoice.name(),item.name());
            Assert.assertEquals(c.data.read(invoice),original,"Unsaved edit changed the persisted invoice");
            Assert.assertEquals(c.data.read(item).get("stores"),before,"Unsaved edit changed stock");
            c.snapshot(item,1,"discarded-price","110","10","CV2-221");
        }else blocked("discard-edit-unavailable","CV2-221");
        return;
        }
        var fresh=c.item("recreate-only",0,0);
        var old=create(fresh,"10","20",LocalDate.now(ZoneId.of("Africa/Cairo")));
        delete(old);c.snapshot(fresh,1,"old-purchase-deleted","0",null,"CV2-195");
        var replacement=create(fresh,"10","20",LocalDate.now(ZoneId.of("Africa/Cairo")));
        Assert.assertNotEquals(replacement.id(),old.id());Assert.assertNull(c.data.read(old));
        c.snapshot(fresh,1,"replacement-once","10","20","CV2-195");
    }

    PurchaseTestData.Record create(PurchaseTestData.Record item,String quantity,String price,LocalDate date)throws Exception {
        return purchases.openingFollowUp(page,c.data,item,"COST_V2_TEST-gap-"+UUID.randomUUID().toString().substring(0,12),c.output,quantity,price,date);
    }
    PurchaseModulePage draft(PurchaseTestData.Record item,String marker,String quantity,String price){
        var store=c.data.store(1);var supplier=c.data.supplier();var agent=c.data.agent();
        page.puOpen("purch-invoice/new");page.puFormReady();
        page.puAwaitOwnedLookups(store.id(),supplier.id(),agent.id());page.puCapture(marker,store.id(),item.id(),"Purchases");
        page.puChoose("المخزن",store.name());page.puChoose("نوع السداد","آجل");
        page.puChoose("المورد",supplier.name());page.puChoose("مندوب",agent.name());page.puNotes(marker);
        page.puAddPicker(item.name());page.puQuantity(item.name(),quantity);page.puSetLine(item.name(),"سعر الشراء",price);return page;
    }
    @SuppressWarnings("unchecked") void doubleSave()throws Exception {
        c.result.put("caseIds",List.of("CV2-219"));var item=c.item("double-save",0,0);
        String marker="COST_V2_TEST-double-"+UUID.randomUUID().toString().substring(0,12);
        draft(item,marker,"10","20");
        var before=c.data.documentIdentities();
        try{
            var button=new org.openqa.selenium.support.ui.WebDriverWait(c.driver,java.time.Duration.ofSeconds(20))
                    .until(org.openqa.selenium.support.ui.ExpectedConditions.elementToBeClickable(
                            org.openqa.selenium.By.xpath("//button[@data-action-type='save' and normalize-space()='حفظ']")));
            new org.openqa.selenium.interactions.Actions(c.driver).doubleClick(button).perform();
            page.puWaitSaveOutcome();page.puSettled();
        }finally{
            c.data.rememberAttempts(page.puAttempts(),page.puSaves(),marker);
            for(var saved:page.puSaves())c.data.track("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
            c.result.put("doubleClickSaves",page.puSaves());c.result.put("doubleClickErrors",page.puSaveErrors());c.persist();
        }
        var ids=page.puSaves().stream().map(row->row.get("id")).collect(java.util.stream.Collectors.toSet());
        var after=new HashSet<>(c.data.documentIdentities());after.removeAll(before);
        boolean matched=ids.size()==1&&!ids.contains(null)&&after.size()==1;
        c.steps.add(new LinkedHashMap<>(Map.of("phase","double-save-identities","caseIds",List.of("CV2-219"),
                "uniqueSavedIds",ids,"newOwnedDocuments",after,"numericalStatus",matched?"Matched":"Mismatch")));
        if(!matched)c.differences.add("Double click did not produce exactly one owned purchase");c.persist();
        c.snapshot(item,1,"double-save-stock","10","20","CV2-219");
    }
    private String cost(String total,String quantity,String last){return c.policy.equals("LastPrice")?last:
            new java.math.BigDecimal(total).divide(new java.math.BigDecimal(quantity),6,java.math.RoundingMode.HALF_UP).toPlainString();}
    private boolean open(PurchaseTestData.Record invoice,PurchaseTestData.Record item){
        page.puEdit("purch-invoice",invoice.id(),invoice.name(),item.name());
        if(!page.puHasDocumentSaveAction()||page.puSaveDisabled())return false;
        page.puCapture(invoice.name(),c.data.store(1).id(),item.id(),"Purchases");return true;
    }
    boolean editPrice(PurchaseTestData.Record invoice,PurchaseTestData.Record item,String price)throws Exception{
        if(!open(invoice,item))return false;
        page.puSetLine(item.name(),"سعر الشراء",price);save(invoice);return true;
    }
    boolean editDate(PurchaseTestData.Record invoice,PurchaseTestData.Record item,LocalDate date)throws Exception{
        if(!open(invoice,item))return false;
        if(!new Plugin_ERP.Util.AppDatePicker(c.driver).selectField("date",date.toString()))return false;
        save(invoice);
        Assert.assertTrue(c.data.read(invoice).get("transactionDate").toString().startsWith(date.toString()),
                "Saved purchase did not retain the requested native date");return true;
    }
    boolean editWarehouse(PurchaseTestData.Record invoice,PurchaseTestData.Record item,PurchaseTestData.Record destination)throws Exception{
        if(!open(invoice,item))return false;
        var choices=c.driver.findElements(org.openqa.selenium.By.xpath("//*[self::label or self::legend]"
                +"[(normalize-space()='المخزن' or normalize-space(text())='المخزن')]/following::input[contains(@class,'vs__search')][1]"));
        if(choices.size()!=1||!choices.getFirst().isEnabled()||choices.getFirst().getDomAttribute("readonly")!=null)return false;
        page.puChoose("المخزن",destination.name());page.puCapture(invoice.name(),destination.id(),item.id(),"Purchases");
        save(invoice);Assert.assertEquals(c.data.read(invoice).get("storeId"),destination.id());return true;
    }
    private void blocked(String phase,String id)throws Exception {
        c.steps.add(new LinkedHashMap<>(Map.of("phase",phase,"caseIds",List.of(id),"status","Blocked",
                "reason","Native purchase editing is unavailable; no forced service mutation")));c.persist();
    }
    @SuppressWarnings("unchecked") private void save(PurchaseTestData.Record invoice)throws Exception {
        try{page.puSave(false);page.puWaitSaveOutcome();page.puSettled();}
        finally{
            c.data.rememberAttempts(page.puAttempts(),page.puSaves(),invoice.name());
            for(var saved:page.puSaves())c.data.track("Purchases",saved.get("id"),invoice.name(),(Map<String,Object>)saved.get("values"));
        }
        Assert.assertEquals(page.puSaves().size(),1,page.puSaveErrors());
        Assert.assertEquals(page.puSaves().getFirst().get("id"),invoice.id());
        c.result.put("lastSavedInvoice",c.data.read(invoice));c.persist();page.puDismiss();
    }
    void delete(PurchaseTestData.Record invoice){
        String code=c.data.read(invoice).get("code").toString();page.puDeleteOwned(c.data.supplier().name(),code);
        Assert.assertNull(c.data.read(invoice),"Owned invoice still exists after native deletion");
    }
}
