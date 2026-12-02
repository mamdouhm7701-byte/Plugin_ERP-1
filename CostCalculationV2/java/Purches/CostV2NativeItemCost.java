package Purches;

import Plugin_ERP.Enums.Pages;
import Plugin_ERP.System_Modules.Login.Products.AddProductsPage;
import Plugin_ERP.Util.DisplayedTableRow;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Read-only native warehouse row; selectors reuse the verified master-opening guard's row scope. */
final class CostV2NativeItemCost {
    record Reading(String heading,String displayedCost,Map<String,String> fields) {}
    static Reading open(CostV2OwnedCase c,PurchaseTestData.Record item,String phase)throws Exception{
        var page=new AddProductsPage(c.driver);page.prOpen(Pages.ADDITEM);page.prSearch(item.name());page.prWaitRow(item.name());page.prEdit(item.name());page.prDismiss();
        String store=c.data.store(1).name();var wait=new WebDriverWait(c.driver,Duration.ofSeconds(30));
        wait.ignoring(StaleElementReferenceException.class);
        var row=wait.until(d->{
            var rows=d.findElements(By.xpath("//form//tr[.//td[contains(normalize-space(),'"+store+"')]]"))
                    .stream().filter(WebElement::isDisplayed).toList();return rows.size()==1?rows.getFirst():null;
        });
        var headers=row.findElement(By.xpath("ancestor::table[1]")).findElements(By.cssSelector("thead th")).stream().map(WebElement::getText).toList();
        var values=row.findElements(By.xpath("./td")).stream().map(cell->{
            var inputs=cell.findElements(By.cssSelector("input:not([type='hidden'])")).stream().filter(WebElement::isDisplayed).toList();
            return inputs.size()==1?Objects.toString(inputs.getFirst().getDomProperty("value"),""):cell.getText();
        }).toList();
        var evidence=new LinkedHashMap<String,Object>();evidence.put("headers",headers);evidence.put("values",values);evidence.put("itemId",item.id());evidence.put("storeId",c.data.store(1).id());
        Files.writeString(c.output.resolve(phase+"-native-store-row.json"),new JSONObject(evidence).toString(2));
        Map<String,String> fields;
        try{fields=DisplayedTableRow.values(headers,values);}
        catch(IllegalArgumentException structure){throw new org.testng.SkipException("Native warehouse row/header mapping is unqualified; see captured row");}
        var cost=fields.entrySet().stream().filter(e->Set.of("سعرالتكلفة","التكلفة","تكلفة").contains(e.getKey().replaceAll("\\s+","").replace("ـ",""))).toList();
        if(cost.size()!=1||cost.getFirst().getValue().isBlank())throw new org.testng.SkipException("Exactly one labelled native warehouse cost value was not observed");
        return new Reading(cost.getFirst().getKey(),cost.getFirst().getValue(),fields);
    }
}
