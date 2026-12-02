package Purches;

import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

/** Native invalid-input observation; uses PurchaseDocumentLines' verified row/header contract. */
final class CostV2PurchaseNumericControl {
    private CostV2PurchaseNumericControl() {}
    static WebElement input(WebDriver driver,String item,String heading){
        return new WebDriverWait(driver,Duration.ofSeconds(25)).ignoring(StaleElementReferenceException.class).until(d->{
            var row=d.findElements(By.xpath("//form//tbody/tr[.//td[contains(normalize-space(),'"+item+"')]]")).stream()
                    .filter(WebElement::isDisplayed).findFirst().orElse(null);if(row==null)return null;
            String col=row.findElement(By.xpath("ancestor::table[1]")).findElements(By.cssSelector("thead th")).stream()
                    .filter(e->e.getDomProperty("textContent").trim().equals(heading)).map(e->e.getDomAttribute("aria-colindex")).findFirst().orElseThrow();
            var inputs=row.findElements(By.cssSelector("td[aria-colindex='"+col+"'] input:not([type='hidden'])")).stream().filter(WebElement::isDisplayed).toList();
            if(inputs.size()>1)throw new IllegalStateException("Ambiguous owned numeric input: "+heading);
            return inputs.size()==1?inputs.getFirst():null;
        });
    }
    static Map<String,String> enter(WebDriver driver,String item,String heading,String requested){
        var input=input(driver,item,heading);
        if(!input.isEnabled()||input.getDomAttribute("readonly")!=null)throw new org.testng.SkipException("Native numeric input unavailable: "+heading);
        new org.openqa.selenium.interactions.Actions(driver).scrollToElement(input).perform();
        input.click();input.sendKeys(Keys.chord(Keys.CONTROL,"a"),requested,Keys.TAB);
        var result=new LinkedHashMap<String,String>();result.put("requested",requested);result.put("visible",Objects.toString(input.getDomProperty("value"),""));
        result.put("validationMessage",Objects.toString(input.getDomProperty("validationMessage"),""));
        for(String key:List.of("type","min","max","step"))result.put(key,Objects.toString(input.getDomAttribute(key),""));
        return result;
    }
}
