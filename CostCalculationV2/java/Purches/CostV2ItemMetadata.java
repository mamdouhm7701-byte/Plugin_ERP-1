package Purches;

import Plugin_ERP.Enums.Pages;
import Plugin_ERP.System_Modules.Login.Products.AddProductsPage;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

/** CV2-065: an owned item's English display name is independent of its financial history. */
final class CostV2ItemMetadata {
    @SuppressWarnings("unchecked") static void execute(CostV2OwnedCase c)throws Exception{
        c.result.put("caseIds",List.of("CV2-065"));var item=c.item("metadata-only",90,10);
        var p=new CostV2PurchaseGaps(c);var invoice=p.create(item,"10","10",java.time.LocalDate.now(java.time.ZoneId.of("Africa/Cairo")));
        var originalInvoice=c.data.read(invoice);var before=c.data.read(item);Object originalStock=before.get("stores");
        var page=new AddProductsPage(c.driver);page.prOpen(Pages.ADDITEM);page.prSearch(item.name());page.prWaitRow(item.name());page.prEdit(item.name());
        String changed=item.name()+" DISPLAY";page.prCapture(item.name());page.prEnglish(changed);
        try{
            page.prSave();new WebDriverWait(c.driver,Duration.ofSeconds(40)).until(d->!page.prSaves().isEmpty());page.prSettled();
        }finally{
            for(var saved:page.prSaves()){
                Assert.assertEquals(saved.get("endpoint"),"Items");
                c.data.track("Items",saved.get("id"),item.name(),(Map<String,Object>)saved.get("values"));
            }
            if(page.prSaves().isEmpty())c.data.recoverAttemptedItems(page.prAttempts());
            c.result.put("metadataSaveAttempts",page.prAttempts());c.result.put("metadataSaves",page.prSaves());c.persist();
        }
        Assert.assertEquals(page.prSaves().size(),1,page.prSaveErrors());Assert.assertEquals(page.prSaves().getFirst().get("id"),item.id());
        var after=c.data.read(item);Assert.assertEquals(after.get("englishName"),changed);
        Assert.assertEquals(after.get("stores"),originalStock,"Display name change modified warehouse balances/cost");
        var afterInvoice=c.data.read(invoice);
        for(String key:List.of("id","net","total","totalTaxes","transactionDate","storeId"))
            Assert.assertEquals(afterInvoice.get(key),originalInvoice.get(key),"Display name changed purchase "+key);
        var oldLines=(List<?>)originalInvoice.get("lines");var newLines=(List<?>)afterInvoice.get("lines");
        Assert.assertEquals(newLines.size(),oldLines.size());
        for(int i=0;i<oldLines.size();i++)for(String key:List.of("itemId","quantity","price","costPrice","net","unitId"))
            Assert.assertEquals(((Map<?,?>)newLines.get(i)).get(key),((Map<?,?>)oldLines.get(i)).get(key),"Display name changed financial line "+key);
        c.snapshot(item,1,"metadata-only-saved","100","10","CV2-065");
    }
}
