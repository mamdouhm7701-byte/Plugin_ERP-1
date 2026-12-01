package Purches;

import Plugin_ERP.Enums.Pages;
import Plugin_ERP.System_Modules.Login.Products.AddProductsPage;
import java.time.Duration;
import java.util.*;
import java.util.function.Consumer;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

/** Existing native opening save and recovery, extracted intact for additional opening scenarios. */
final class CostV2NativeMasterOpening {
    private CostV2NativeMasterOpening() {}
    record Opening(String quantity,String cost,PurchaseTestData.Record unit) {}
    static PurchaseTestData.Record create(WebDriver driver,PurchaseTestData data,String marker,String suffix,
            PurchaseTestData.Record store,Map<String,Object> result,Consumer<AddProductsPage> customize) throws Exception {
        return create(driver,data,marker,suffix,store,result,new Opening("100","10",data.unit(1)),customize,false);
    }
    static PurchaseTestData.Record create(WebDriver driver,PurchaseTestData data,String marker,String suffix,
            PurchaseTestData.Record store,Map<String,Object> result,Opening opening,Consumer<AddProductsPage> customize) throws Exception {
        return create(driver,data,marker,suffix,store,result,opening,customize,false);
    }
    @SuppressWarnings("unchecked")
    static PurchaseTestData.Record create(WebDriver driver,PurchaseTestData data,String marker,String suffix,
            PurchaseTestData.Record store,Map<String,Object> result,Opening opening,Consumer<AddProductsPage> customize,
            boolean duplicate) throws Exception {
        var category=data.category(); var unit=opening.unit();
            var itemPage = new AddProductsPage(driver);
            itemPage.prOpen(Pages.ADDITEM);
            new WebDriverWait(driver, Duration.ofSeconds(90)).until(
                    org.openqa.selenium.support.ui.ExpectedConditions.invisibilityOfElementLocated(By.id("loading-bg")));
            itemPage.prNew();
            itemPage.prCapture(marker);
            itemPage.prArabic(marker);
            itemPage.prEnglish(marker);
            itemPage.prNotes(marker);
            itemPage.prChoose("الفئة", category.name());
            itemPage.prChoose("الوحدة الأساسية", unit.name());
            itemPage.prField("mainUnitBarcode", "CV2" + suffix.replace("-", ""));
            itemPage.prField("salesPrice", "100");
            itemPage.prField("minSalesPrice", "90");
            itemPage.prField("maxSalesPrice", "110");
            itemPage.prStock(store.name(), opening.quantity(), "0", opening.cost());
            customize.accept(itemPage);
            try {
                if(duplicate) {
                    var buttons=driver.findElements(By.xpath("//form//button[@data-action-type='save' or normalize-space()='حفظ']"))
                            .stream().filter(e -> e.isDisplayed() && e.isEnabled()).toList();
                    Assert.assertEquals(buttons.size(),1,"Unique native master Save required");
                    new org.openqa.selenium.interactions.Actions(driver).scrollToElement(buttons.getFirst()).doubleClick(buttons.getFirst()).perform();
                } else itemPage.prSave();
                new WebDriverWait(driver, Duration.ofSeconds(45)).until(d -> !itemPage.prSaves().isEmpty());
                itemPage.prSettled();
            } finally {
                result.put("openingSaveAttempts", itemPage.prAttempts());
                result.put("openingSaves", itemPage.prSaves());
                for (var savedItem : itemPage.prSaves()) {
                    Assert.assertEquals(savedItem.get("endpoint"), "Items");
                    data.track("Items", savedItem.get("id"), marker, (Map<String, Object>) savedItem.get("values"));
                }
                if (itemPage.prSaves().isEmpty()) data.recoverAttemptedItems(itemPage.prAttempts());
            }
            if(duplicate) {
                Assert.assertFalse(itemPage.prSaves().isEmpty(),itemPage.prSaveErrors());
                Assert.assertEquals(itemPage.prSaves().stream().map(v -> v.get("id")).distinct().count(),1L,"Duplicate Save created multiple items");
            } else Assert.assertEquals(itemPage.prSaves().size(), 1, itemPage.prSaveErrors());
            var saved = itemPage.prSaves().getFirst();
            Assert.assertEquals(saved.get("endpoint"), "Items");
            var values = (Map<String, Object>) saved.get("values");
            return new PurchaseTestData.Record("Items", saved.get("id"), marker, values);
    }
}
