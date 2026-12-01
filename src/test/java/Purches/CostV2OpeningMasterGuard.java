package Purches;

import Invoice.SalesWorkflow;
import Plugin_ERP.Enums.Pages;
import Plugin_ERP.System_Modules.Login.Products.AddProductsPage;
import Plugin_ERP.Util.FormInteractions;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.*;

/** Native linked-movement guard probe; it neither changes a hidden value nor forces a Save. */
final class CostV2OpeningMasterGuard {
    private final WebDriver driver;
    private final PurchaseTestData data;
    private final PurchaseTestData.Record item, store, purchase, control;
    private final Path output;
    private final List<Map<String, Object>> operations;
    private final List<String> differences;

    CostV2OpeningMasterGuard(WebDriver driver, PurchaseTestData data, PurchaseTestData.Record item,
            PurchaseTestData.Record store, PurchaseTestData.Record purchase, PurchaseTestData.Record control,
            Path output, List<Map<String, Object>> operations, List<String> differences) {
        this.driver=driver; this.data=data; this.item=item; this.store=store;
        this.purchase=purchase; this.control=control; this.output=output;
        this.operations=operations; this.differences=differences;
    }

    void check(String caseId, boolean remove, SalesWorkflow sales, SalesWorkflow.Document sale) throws Exception {
        if (!Set.of("COST-V2-OPEN-03", "COST-V2-OPEN-04", "COST-V2-OPEN-05").contains(caseId))
            throw new IllegalArgumentException("Unknown master opening guard");
        var before=state(sales, sale);
        var page=new AddProductsPage(driver);
        page.prOpen(Pages.ADDITEM);
        var ready=new WebDriverWait(driver, Duration.ofSeconds(35));
        ready.ignoring(StaleElementReferenceException.class);
        ready.until(ExpectedConditions.invisibilityOfElementLocated(By.id("loading-bg")));
        page.prEdit(item.name());
        page.prDismiss();
        page.prCapture(item.name());
        String icon=remove ? "-delete-icon" : "-preview-icon";
        By button=By.xpath("//form//tr[.//td[contains(normalize-space(),'"+store.name()
                +"')]]//button[.//*[contains(@id,'"+icon+"')]]");
        var interactions=new FormInteractions(ready, e -> new Actions(driver).scrollToElement(e).perform());
        interactions.click(button);
        String rejection=null;
        try {
            rejection=new WebDriverWait(driver, Duration.ofSeconds(20)).until(d -> {
                for(var popup:d.findElements(By.cssSelector(".swal2-popup")))
                    if(popup.isDisplayed() && popup.findElements(By.cssSelector(".swal2-error")).stream().anyMatch(WebElement::isDisplayed))
                        return popup.getText();
                return null;
            });
        } catch (TimeoutException unqualified) { /* never turn a missing alert into a passed restriction */ }
        var after=state(sales, sale);
        boolean unchanged=before.equals(after);
        var record=new LinkedHashMap<String,Object>();
        record.put("caseId",caseId);record.put("action",remove?"remove linked store opening":"edit linked store opening");
        record.put("nativeRejection",rejection);record.put("before",before);record.put("after",after);
        record.put("unchanged",unchanged);record.put("masterWriteAttempts",page.prAttempts());
        record.put("status",rejection!=null && unchanged && page.prAttempts().isEmpty()
                ? "Rejected – unchanged functional state verified" : "Blocked – native restriction not fully qualified");
        operations.add(record);
        Files.write(output.resolve(caseId+"-native-guard.png"),((TakesScreenshot)driver).getScreenshotAs(OutputType.BYTES));
        Files.writeString(output.resolve("master-guard-operations.json"),new org.json.JSONArray(operations).toString(2));
        if(!unchanged || !page.prAttempts().isEmpty()) differences.add(caseId+": linked master guard attempted a write or mutated functional state");
        page.prDismiss();
    }

    @SuppressWarnings("unchecked")
    private Map<String,Object> state(SalesWorkflow sales, SalesWorkflow.Document sale) {
        var stored=data.read(item);
        if(!data.owns(item,stored))throw new IllegalStateException("Master item ownership could not be verified");
        var stock=((List<Map<String,Object>>)stored.get("stores")).stream()
                .filter(row->store.id().equals(row.get("storeId"))).findFirst().orElseThrow();
        var result=new LinkedHashMap<String,Object>();result.put("stock",stock);
        result.put("purchaseLines",data.read(purchase).get("lines"));
        if(sales!=null && sale!=null)result.put("saleLines",sales.readOwned(sale).get("lines"));
        if(control!=null)result.put("controlStores",data.read(control).get("stores"));
        return result;
    }
}
