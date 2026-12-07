package Purches;

import Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage;
import java.util.*;
import org.testng.Assert;

/** Zero lines are allowed without stock effects; negative and nonnumeric input must be rejected. */
final class CostV2PurchaseBoundaries {
    private final CostV2OwnedCase c;
    private final PurchaseModulePage page;
    CostV2PurchaseBoundaries(CostV2OwnedCase c){this.c=c;page=new PurchaseModulePage(c.driver);}

    void execute()throws Exception {
        c.result.put("caseIds",List.of("CV2-205","CV2-206","CV2-207","CV2-218","CV2-220","CV2-064","CV2-193"));
        c.result.put("zeroQuantityRule","OWNER-CONFIRMED-20261207: zero lines may be saved without stock/cost effects; valid companion lines keep their own effect");
        invalid("zero-quantity","0","20","CV2-205");
        invalid("negative-quantity","-1","20","CV2-206");
        invalid("negative-price","1","-1","CV2-207");
        invalid("nonnumeric-quantity","abc","20","CV2-218");
        invalid("mixed-valid-invalid","0","20","CV2-220");
    }

    @SuppressWarnings("unchecked")
    private void invalid(String name,String quantity,String price,String id)throws Exception {
        var item=c.item(name,10,10);String marker="QA-PU-invalid-"+UUID.randomUUID().toString().substring(0,12);
        var supplier=c.data.supplier();var agent=c.data.agent();var store=c.data.store(1);
        page.puOpen("purch-invoice/new");page.puFormReady();
        page.puAwaitOwnedLookups(store.id(),supplier.id(),agent.id());
        page.puCapture(marker,store.id(),item.id(),"Purchases");
        page.puChoose("المخزن",store.name());page.puChoose("نوع السداد","آجل");
        page.puChoose("المورد",supplier.name());page.puChoose("مندوب",agent.name());page.puNotes(marker);
        page.puAddPicker(item.name());
        var nativeQuantity=CostV2PurchaseNumericControl.enter(c.driver,item.name(),"الكمية",quantity);
        var nativePrice=CostV2PurchaseNumericControl.enter(c.driver,item.name(),"سعر الشراء",price);
        PurchaseTestData.Record valid=null;
        if(name.equals("mixed-valid-invalid")){
            valid=c.item("valid-companion",10,10);page.puAddPicker(valid.name());
            page.puQuantity(valid.name(),"2");page.puSetLine(valid.name(),"سعر الشراء","20");
        }
        var before=c.data.documentIdentities();
        var row=new LinkedHashMap<String,Object>();c.steps.add(row);
        row.put("phase",name);row.put("caseIds",quantity.equals("0")?List.of(id):List.of(id,"CV2-064","CV2-193"));
        row.put("attemptedQuantity",quantity);row.put("attemptedPrice",price);
        row.put("nativeQuantity",nativeQuantity);row.put("nativePrice",nativePrice);
        row.put("visibleLine",page.puLineValues(item.name()));row.put("nativeSaveDisabled",page.puSaveDisabled());
        boolean changed=normalizedNumber(quantity,nativeQuantity.get("visible"))||normalizedNumber(price,nativePrice.get("visible"));
        if(changed){
            row.put("status","Blocked");row.put("reason","Native control changed the attempted numeric value; no normalized valid purchase was saved as an invalid-input test");
            c.persist();c.snapshot(item,1,name+"-unchanged-stock","10","10",id);
            if(valid!=null)c.snapshot(valid,1,name+"-valid-line-atomic","10","10",id);return;
        }
        try {
            if(!page.puSaveDisabled()){
                page.puSave(false);
                if(nativeQuantity.get("validationMessage").isBlank()&&nativePrice.get("validationMessage").isBlank())page.puWaitSaveOutcome();
                page.puSettled();
            }
        }finally {
            c.data.rememberAttempts(page.puAttempts(),page.puSaves(),marker);
            for(var saved:page.puSaves())c.data.track("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
            row.put("capturedSaves",page.puSaves());row.put("saveErrors",page.puSaveErrors());c.persist();
        }
        boolean rejected=page.puSaves().isEmpty();row.put("rejected",rejected);
        if(quantity.equals("0")){
            Assert.assertEquals(page.puSaves().size(),1,"A permitted zero-quantity invoice must save once: "+page.puSaveErrors());
            var saved=page.puSaves().getFirst();var document=new PurchaseTestData.Record("Purchases",saved.get("id"),marker,(Map<String,Object>)saved.get("values"));
            var stored=c.data.read(document);row.put("savedZeroQuantityInvoice",stored);
            Assert.assertEquals(stored.get("id"),document.id());Assert.assertEquals(stored.get("storeId"),store.id());
            var lines=(List<?>)stored.get("lines");Assert.assertEquals(lines.size(),valid==null?1:2);
            var zero=lines.stream().map(v->(Map<?,?>)v).filter(v->item.id().equals(v.get("itemId"))).toList();
            Assert.assertEquals(zero.size(),1);Assert.assertEquals(CostV2OwnedCase.number(zero.getFirst().get("quantity")).signum(),0);
            Assert.assertEquals(CostV2OwnedCase.number(zero.getFirst().get("net")).signum(),0);
            Assert.assertEquals(CostV2OwnedCase.number(stored.get("net")).compareTo(new java.math.BigDecimal(valid==null?"0":"40")),0);
            c.data.recoverUncertainDocuments();var added=new HashSet<>(c.data.documentIdentities());added.removeAll(before);
            Assert.assertEquals(added,Set.of("Purchases/"+document.id()),"Permitted zero attempt must not create duplicate documents");
            row.put("numericalStatus","Matched");row.put("expectedOutcome","Permitted zero line saved once without stock or cost effect");
            c.snapshot(item,1,name+"-unchanged-stock","10","10",id);
            if(valid!=null){
                Object validId=valid.id();var companions=lines.stream().map(v->(Map<?,?>)v).filter(v->validId.equals(v.get("itemId"))).toList();
                Assert.assertEquals(companions.size(),1);Assert.assertEquals(CostV2OwnedCase.number(companions.getFirst().get("quantity")).intValueExact(),2);
                Assert.assertEquals(CostV2OwnedCase.number(companions.getFirst().get("net")).intValueExact(),40);
                var expected=CostCalculationV2.CostOracle.openingReference(c.policy.equals("LastPrice")?CostCalculationV2.CostOracle.Policy.LAST_PRICE:CostCalculationV2.CostOracle.Policy.AVERAGE,
                        java.math.BigDecimal.TEN,java.math.BigDecimal.TEN,new java.math.BigDecimal("2"),new java.math.BigDecimal("20"),java.math.BigDecimal.ZERO).displayedUnitCost().toPlainString();
                c.snapshot(valid,1,name+"-valid-line-atomic","12",expected,id);
            }
            page.puDismiss();c.persist();return;
        }
        row.put("numericalStatus",rejected?"Matched":"Mismatch");
        if(!rejected)c.differences.add(name+" invalid document saved");
        try{c.data.verifyNoNewDocuments(before);}catch(AssertionError unexpected){c.differences.add(name+" document identities changed");row.put("documentIdentityMismatch",true);}
        c.snapshot(item,1,name+"-unchanged-stock","10","10",id,"CV2-064","CV2-193");
        if(valid!=null)c.snapshot(valid,1,name+"-valid-line-atomic","10","10",id);
        c.persist();
    }
    private static boolean normalizedNumber(String requested,String visible){
        try{return new java.math.BigDecimal(requested).compareTo(new java.math.BigDecimal(visible))!=0;}
        catch(NumberFormatException nonnumeric){return false;}
    }
}
