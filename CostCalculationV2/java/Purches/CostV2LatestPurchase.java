package Purches;

import CostCalculationV2.CostOracle;
import Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage;
import java.math.BigDecimal;
import java.util.*;
import org.testng.Assert;

/** CV2-003/004/068/071/072/073: mutations of the latest receipt, not the historical invoice. */
final class CostV2LatestPurchase {
    private final CostV2OwnedCase c;
    private final PurchaseModulePage page;
    private PurchaseTestData.Record a,b,invoice;

    CostV2LatestPurchase(CostV2OwnedCase c){this.c=c;page=new PurchaseModulePage(c.driver);}

    void execute() throws Exception {
        c.result.put("caseIds",List.of("CV2-003","CV2-004","CV2-068","CV2-071","CV2-072","CV2-073"));
        a=c.item("latest-main",100,10);b=c.item("latest-added",0,0);
        var control=c.item("control",17,7);Object before=c.data.read(control).get("stores");
        String marker="COST_V2_TEST-latest-"+UUID.randomUUID().toString().substring(0,12);
        invoice=new CostV2PurchaseLifecycle().openingFollowUp(page,c.data,a,marker,c.output,"10","30");
        c.result.put("originalInvoice",c.data.read(invoice));
        open();page.puQuantity(a.name(),"20");save();
        c.snapshot(a,1,"latest-quantity","120",cost(20,30),"CV2-004");
        open();page.puSetLine(a.name(),"سعر الشراء","5");save();
        c.snapshot(a,1,"latest-price-lower","120",cost(20,5),"CV2-003","CV2-068");
        open();page.puAddPicker(b.name());page.puQuantity(b.name(),"4");page.puSetLine(b.name(),"سعر الشراء","8");save();
        c.snapshot(a,1,"added-line-original-unchanged","120",cost(20,5),"CV2-071");
        c.snapshot(b,1,"added-line-b","4","8","CV2-071");
        open();save();
        c.snapshot(a,1,"unchanged-save-a","120",cost(20,5),"CV2-073");
        c.snapshot(b,1,"unchanged-save-b","4","8","CV2-073");
        open();page.puRemoveLine(b.name());save();
        c.snapshot(a,1,"remove-line-original-unchanged","120",cost(20,5),"CV2-072");
        c.snapshot(b,1,"remove-line-b","0",null,"CV2-072");
        Assert.assertEquals(c.data.read(control).get("stores"),before,"Purchase mutations changed control item");
    }

    private String cost(int quantity,int price) {
        return CostOracle.openingReference(c.policy.equals("LastPrice")?CostOracle.Policy.LAST_PRICE:CostOracle.Policy.AVERAGE,
                new BigDecimal("100"),BigDecimal.TEN,BigDecimal.valueOf(quantity),BigDecimal.valueOf(price),BigDecimal.ZERO)
                .displayedUnitCost().toPlainString();
    }
    private void open() {
        page.puEdit("purch-invoice",invoice.id(),invoice.name(),a.name());
        if(page.puSaveDisabled())throw new org.testng.SkipException("BLOCKED: native latest-purchase editing is disabled");
        page.puCapture(invoice.name(),c.data.store(1).id(),a.id(),"Purchases");
    }
    @SuppressWarnings("unchecked") private void save()throws Exception {
        try{page.puSave(false);page.puWaitSaveOutcome();page.puSettled();}
        finally {
            c.data.rememberAttempts(page.puAttempts(),page.puSaves(),invoice.name());
            for(var captured:page.puSaves())c.data.track("Purchases",captured.get("id"),invoice.name(),(Map<String,Object>)captured.get("values"));
        }
        Assert.assertEquals(page.puSaves().size(),1,page.puSaveErrors());
        Assert.assertEquals(page.puSaves().getFirst().get("id"),invoice.id());
        c.result.put("latestSavedInvoice",c.data.read(invoice));c.persist();page.puDismiss();
    }
}
