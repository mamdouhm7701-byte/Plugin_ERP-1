package Invoice;

import Plugin_ERP.System_Modules.Login.Invoice.SalesModulePage;
import Plugin_ERP.Util.AppDatePicker;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.*;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

/** Native edits of an already-owned SalesWorkflow document; no new fixture owner. */
public final class CostV2SalesEdits {
    private final WebDriver driver;
    private final SalesModulePage page;
    private final SalesWorkflow flow;
    private final String item;
    public CostV2SalesEdits(WebDriver driver,SalesWorkflow flow,String item) {
        this.driver=driver;this.flow=flow;this.item=item;page=new SalesModulePage(driver);
    }
    public Map<String,Object> edit(SalesWorkflow.Document document,String field,String value) {
        flow.capture();page.slEdit(document.endpoint().equals("ItemTransactions-ReturnSales")?"return-sales":"invoice",
                document.id(),document.note(),item);
        Assert.assertEquals(page.slDocument().get("id"),document.id());
        if(!page.slHasDocumentSaveAction()) {
            var blocked=new LinkedHashMap<String,Object>(flow.readOwned(document));
            blocked.put("costEditBlocked",true);
            blocked.put("quantityReadOnly",page.slLineReadOnly(item,"الكمية"));
            blocked.put("priceReadOnly",page.slLineReadOnly(item,"السعر"));
            return blocked;
        }
        page.slCapture(document.note(),document.values().get("storeId"),document.values().get("lines") instanceof List<?> rows
                ? ((Map<?,?>)rows.getFirst()).get("itemId"):null,document.endpoint());
        if(field.equals("date")) Assert.assertTrue(new AppDatePicker(driver).selectField("date",value),"Native date unavailable");
        else if(field.equals("quantity"))page.slQuantity(item,value);
        else if(field.equals("price"))page.slSetLine(item,"السعر",value);
        else throw new IllegalArgumentException("Unsupported sales edit");
        try {
            Assert.assertFalse(page.slSaveDisabled(),"Native save is disabled; no force save");page.slSave(false);
            new WebDriverWait(driver,Duration.ofSeconds(40)).until(d->{flow.capture();return !page.slSaves().isEmpty();});
            page.slSettled();flow.capture();
        }finally{flow.capture();}
        var stored=flow.readOwned(document);
        if(field.equals("date"))Assert.assertTrue(stored.get("transactionDate").toString().startsWith(value));
        else {
            var line=(Map<?,?>)((List<?>)stored.get("lines")).getFirst();
            Assert.assertEquals(new BigDecimal(line.get(field.equals("price")?"price":"quantity").toString()).compareTo(new BigDecimal(value)),0);
        }
        page.slDismiss();return stored;
    }
    public Map<String,Object> replaceItem(SalesWorkflow.Document document,String replacement,String quantity){
        flow.capture();page.slEdit("invoice",document.id(),document.note(),item);
        Assert.assertEquals(page.slDocument().get("id"),document.id());
        if(!page.slHasDocumentSaveAction()||page.slSaveDisabled()){
            var blocked=new LinkedHashMap<String,Object>(flow.readOwned(document));blocked.put("costEditBlocked",true);return blocked;
        }
        page.slCapture(document.note(),document.values().get("storeId"),
                ((Map<?,?>)((List<?>)document.values().get("lines")).getFirst()).get("itemId"),document.endpoint());
        page.slRemoveLine(item);page.slAddPicker(replacement);page.slQuantity(replacement,quantity);page.slSetLine(replacement,"السعر","100");
        try{page.slSave(false);new WebDriverWait(driver,Duration.ofSeconds(40)).until(d->{flow.capture();return !page.slSaves().isEmpty();});page.slSettled();}
        finally{flow.capture();}
        var stored=flow.readOwned(document);Assert.assertEquals(stored.get("id"),document.id());
        Assert.assertEquals(((List<?>)stored.get("lines")).size(),1);page.slDismiss();return stored;
    }
}
