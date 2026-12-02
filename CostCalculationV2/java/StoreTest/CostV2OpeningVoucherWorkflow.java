package StoreTest;

import Plugin_ERP.System_Modules.Login.StoreModel.AdditionOrderPage;
import Plugin_ERP.Util.AppDatePicker;
import TestSupport.WorkflowEntity;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;
import org.testng.Assert;

/** Borrowed owned item/store references; this adapter journals and cleans only its receiving documents. */
public final class CostV2OpeningVoucherWorkflow implements AutoCloseable {
    public record Document(Object id, String marker, Map<String, Object> values) {}
    public record Change(String status, Map<String, Object> before, Map<String, Object> after, String evidenceFile) {}
    private final StoreTestData data;
    private final AdditionOrderPage page;
    private final WebDriver driver;
    private final WorkflowEntity item, store, agent;
    private final Path evidence;
    private final List<StoreTestData.Record> documents = new ArrayList<>();

    public CostV2OpeningVoucherWorkflow(WebDriver driver, WorkflowEntity item, WorkflowEntity store,
            WorkflowEntity agent, Path evidence) {
        this.driver = driver; this.item = item; this.store = store; this.agent = agent;
        this.evidence = evidence;
        data = new StoreTestData(driver, UUID.randomUUID().toString().substring(0, 12), "COST_V2_TEST-");
        data.beginScenario();
        page = new AdditionOrderPage(driver);
    }

    public Document create(String quantity,String cost,LocalDate date) throws Exception {
        return create(quantity,cost,date,null,false);
    }
    public Document create(String quantity,String cost,LocalDate date,String unit) throws Exception {
        return create(quantity,cost,date,unit,false);
    }
    @SuppressWarnings("unchecked")
    public Document create(String quantity,String cost,LocalDate date,String unit,boolean duplicate) throws Exception {
        return create(quantity,cost,date,unit,duplicate,true);
    }
    public Document createRegular(String quantity,String cost,LocalDate date)throws Exception{
        return create(quantity,cost,date,null,false,false);
    }
    private Document create(String quantity,String cost,LocalDate date,String unit,boolean duplicate,boolean opening) throws Exception {
        String marker = "COST_V2_TEST-opening-voucher-" + UUID.randomUUID().toString().substring(0, 12);
        page.smOpen("addition-order/new");
        new WebDriverWait(driver, Duration.ofSeconds(90)).until(ExpectedConditions.invisibilityOfElementLocated(By.id("loading-bg")));
        page.smCapture(marker, store.id(), item.id());
        page.smChoose("المخزن", store.name());
        page.smChoose("نوع البند", "المندوبين");
        page.smChoose("المندوبين", agent.name());
        var controls = driver.findElements(By.cssSelector("form input[type='checkbox']")).stream().map(input -> {
            var rect = input.getRect();
            return Map.of("markup", input.findElement(By.xpath("..")).getDomProperty("outerHTML"),
                    "x", rect.x, "y", rect.y, "width", rect.width, "height", rect.height);
        }).toList();
        Files.writeString(evidence.resolve("opening-voucher-native-controls.json"), new JSONObject(Map.of("controls", controls)).toString(2));
        page.opening(opening);
        page.smNotes(marker);
        if (!page.smCurrentDate().equals(date))
            Assert.assertTrue(new AppDatePicker(driver).selectField("date", date.toString()), "Opening date control unavailable");
        page.smAddPicker(item.name());
        if(unit!=null)page.unit(item.name(),unit);
        page.smQuantity(item.name(), quantity);
        page.costPrice(item.name(), cost);
        Files.writeString(evidence.resolve("opening-voucher-before-save.json"), new JSONObject(Map.of(
                "marker", marker, "line", page.smLineValues(item.name()), "date", date.toString())).toString(2));
        return saveReceiving(marker,duplicate,opening);
    }

    public Document receivePurchase(Object sourceId,String quantity) throws Exception {
        var wait=new WebDriverWait(driver,Duration.ofSeconds(45));
        wait.until(d -> d.getCurrentUrl().contains("sourceTransactionId="+sourceId)
                && !d.findElements(By.xpath("//form//tbody/tr//td[contains(normalize-space(),'"+item.name()+"')]")).isEmpty());
        String marker="COST_V2_TEST-receipt-"+UUID.randomUUID().toString().substring(0,12);
        page.smCapture(marker,store.id(),item.id());
        page.smNotes(marker);
        page.smQuantity(item.name(),quantity);
        var document=saveReceiving(marker,false,false);
        var sent=(Map<?,?>)page.smSaves().getLast().get("values");
        var binding=new LinkedHashMap<String,Object>();
        binding.put("expectedSourceId",sourceId);
        binding.put("sentSourceId",sent.get("sourceTransactionId"));
        binding.put("readbackHasSourceField",document.values().containsKey("sourceTransactionId"));
        binding.put("readbackSourceQualified",document.values().get("sourceTransactionId")!=null);
        binding.put("savedReceiptId",document.id());
        Files.writeString(evidence.resolve("linked-receipt-source-binding.json"),new JSONObject(binding).toString(2));
        Assert.assertEquals(sent.get("sourceTransactionId"),sourceId,"Native receipt must send the owned purchase source");
        if(document.values().get("sourceTransactionId")!=null)
            Assert.assertEquals(document.values().get("sourceTransactionId"),sourceId);
        return document;
    }

    /** Native excess attempt; even unexpected successful writes remain in this owner's journal. */
    @SuppressWarnings("unchecked")
    public Map<String,Object> rejectPurchaseQuantity(Object sourceId,String quantity) throws Exception {
        new WebDriverWait(driver,Duration.ofSeconds(45)).until(d ->
                d.getCurrentUrl().contains("sourceTransactionId="+sourceId)
                && !d.findElements(By.xpath("//form//tbody/tr//td[contains(normalize-space(),'"+item.name()+"')]")).isEmpty());
        String marker="COST_V2_TEST-receipt-limit-"+UUID.randomUUID().toString().substring(0,12);
        page.smCapture(marker,store.id(),item.id());page.smNotes(marker);
        var result=new LinkedHashMap<String,Object>();result.put("attemptedQuantity",quantity);
        try {
            page.smQuantity(item.name(),quantity);
            boolean disabled=page.smSaveDisabled();result.put("saveDisabled",disabled);
            if(!disabled)page.smSave(false);
            page.smSettled();
            if(page.smSaves().isEmpty()) {
                new WebDriverWait(driver,Duration.ofSeconds(25)).until(d -> !page.smSaves().isEmpty()
                        ||page.smSaveDisabled()||!page.smSaveErrors().equals("[]")
                        ||d.findElements(By.cssSelector("form [aria-invalid='true'],form input:invalid,.invalid-feedback,.text-danger,.swal2-icon-error"))
                            .stream().anyMatch(WebElement::isDisplayed));
                result.put("explicitRejectionObserved",page.smSaves().isEmpty());
            }
        } finally {
            data.rememberAttempts(page.smAttempts(),page.smSaves(),marker);
            for(var saved:page.smSaves()) {
                Assert.assertEquals(saved.get("endpoint"),"AdditionOrders");
                var values=(Map<String,Object>)saved.get("values");
                data.track("AdditionOrders",saved.get("id"),marker,values);
                if(documents.stream().noneMatch(d->d.id().equals(saved.get("id"))))
                    documents.add(new StoreTestData.Record("AdditionOrders",saved.get("id"),marker,values));
            }
            result.put("capturedSaves",page.smSaves());result.put("saveErrors",page.smSaveErrors());
            Files.writeString(evidence.resolve("excess-receipt-attempt.json"),new JSONObject(result).toString(2));
        }
        result.put("rejected",page.smSaves().isEmpty()&&Boolean.TRUE.equals(result.get("explicitRejectionObserved")));return result;
    }

    @SuppressWarnings("unchecked")
    private Document saveReceiving(String marker,boolean duplicate,boolean opening) throws Exception {
        return saveReceiving(marker,duplicate,opening,item.id());
    }
    @SuppressWarnings("unchecked")
    private Document saveReceiving(String marker,boolean duplicate,boolean opening,Object expectedItem) throws Exception {
        try {
            if(duplicate) {
                var buttons=driver.findElements(By.cssSelector("form button[data-action-type='save']"))
                        .stream().filter(e -> e.isDisplayed() && e.isEnabled()).toList();
                Assert.assertEquals(buttons.size(),1,"Unique native receiving Save required");
                new org.openqa.selenium.interactions.Actions(driver).scrollToElement(buttons.getFirst()).doubleClick(buttons.getFirst()).perform();
            } else page.smSave(false);
            new WebDriverWait(driver, Duration.ofSeconds(45)).until(d -> !page.smSaves().isEmpty());
            page.smSettled();
        } finally {
            data.rememberAttempts(page.smAttempts(), page.smSaves(), marker);
            for(var saved:page.smSaves()) {
                Assert.assertEquals(saved.get("endpoint"),"AdditionOrders");
                var values=(Map<String,Object>)saved.get("values");
                data.track("AdditionOrders",saved.get("id"),marker,values);
                if(documents.stream().noneMatch(d -> d.id().equals(saved.get("id"))))
                    documents.add(new StoreTestData.Record("AdditionOrders",saved.get("id"),marker,values));
            }
            if(opening || page.smSaves().isEmpty()) Files.writeString(evidence.resolve(opening?"opening-voucher-attempts.json":"linked-receipt-attempts.json"), new JSONObject(Map.of(
                    "attempts", page.smAttempts(), "saves", page.smSaves(), "errors", page.smSaveErrors())).toString(2));
        }
        if(duplicate) {
            Assert.assertFalse(page.smSaves().isEmpty(),page.smSaveErrors());
            Assert.assertEquals(page.smSaves().stream().map(v -> v.get("id")).distinct().count(),1L,"Duplicate Save created multiple opening vouchers");
        } else Assert.assertEquals(page.smSaves().size(), 1, page.smSaveErrors());
        var saved = page.smSaves().getFirst();
        Assert.assertEquals(saved.get("endpoint"), "AdditionOrders");
        var values = (Map<String, Object>) saved.get("values");
        data.track("AdditionOrders", saved.get("id"), marker, values);
        var owned = new StoreTestData.Record("AdditionOrders", saved.get("id"), marker, values);
        if(documents.stream().noneMatch(d -> d.id().equals(owned.id())))documents.add(owned);
        var stored = data.read(owned);
        if(opening) Files.writeString(evidence.resolve("opening-voucher-readback.json"), new JSONObject(stored).toString(2));
        Assert.assertTrue(data.owns(owned, stored));
        Assert.assertEquals(stored.get("isOpening"), opening, "Receiving must persist the requested document type");
        Assert.assertEquals(stored.get("storeId"), store.id());
        var lines = (List<Map<String, Object>>) stored.get("lines");
        Assert.assertEquals(lines.size(), 1);
        Assert.assertEquals(lines.getFirst().get("itemId"), expectedItem);
        return new Document(saved.get("id"), marker, stored);
    }

    public Map<String, Object> read(Document document) {
        return data.read(owned(document));
    }
    public Document replaceRegularItem(Document document,WorkflowEntity replacement,String quantity,String cost)throws Exception{
        var record=owned(document);var before=data.read(record);Assert.assertTrue(data.owns(record,before));
        Assert.assertEquals(before.get("isOpening"),false,"Replacement recipe requires regular receiving");
        page.smEdit("addition-order",document.id(),document.marker(),item.name());
        if(page.smSaveDisabled())throw new org.testng.SkipException("Native regular receipt editing disabled");
        page.smCapture(document.marker(),store.id(),replacement.id());page.smRemoveLine(item.name());
        page.smAddPicker(replacement.name());page.smQuantity(replacement.name(),quantity);
        if(!page.lineEditable(replacement.name(),"سعر التكلفة"))
            throw new org.testng.SkipException("Native replacement receipt cost is read-only; draft not saved");
        page.costPrice(replacement.name(),cost);
        var updated=saveReceiving(document.marker(),false,false,replacement.id());
        Assert.assertEquals(updated.id(),document.id());
        var savedLine=(Map<?,?>)((List<?>)updated.values().get("lines")).getFirst();
        Assert.assertEquals(new java.math.BigDecimal(savedLine.get("quantity").toString()).compareTo(new java.math.BigDecimal(quantity)),0);
        Assert.assertEquals(new java.math.BigDecimal(savedLine.get("costPrice").toString()).compareTo(new java.math.BigDecimal(cost)),0);
        return updated;
    }

    private StoreTestData.Record owned(Document document) {
        return documents.stream().filter(r -> r.id().equals(document.id()) && r.name().equals(document.marker()))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Refuse an unowned receiving document"));
    }

    public Change edit(Document document, String field, String value) throws Exception {
        if (!Set.of("quantity", "cost").contains(field)) throw new IllegalArgumentException("Unknown opening field");
        var record = owned(document);
        var before = data.read(record);
        Assert.assertTrue(data.owns(record, before));
        String file = "history-" + field + "-" + UUID.randomUUID();
        String status = "Blocked – native operation unqualified";
        try {
            page.smEdit("addition-order", document.id(), document.marker(), item.name());
            page.smCapture(document.marker(), store.id(), item.id());
            String heading = field.equals("quantity") ? "الكمية" : "سعر التكلفة";
            if (!page.lineEditable(item.name(), heading) || page.smSaveDisabled()) status = "Locked – native field or Save disabled";
            else {
                if (field.equals("quantity")) page.smQuantity(item.name(), value);
                else page.costPrice(item.name(), value);
                if (page.smSaveDisabled()) status = "Locked – native Save disabled after input";
                else {
                    page.smSave(false);
                    new WebDriverWait(driver, Duration.ofSeconds(45)).until(d -> !page.smSaves().isEmpty());
                    page.smSettled();
                    status = "Applied";
                }
            }
        } catch (TimeoutException | ElementNotInteractableException unavailable) {
            status = "Blocked – native operation did not complete: " + unavailable.getClass().getSimpleName();
        } finally {
            data.rememberAttempts(page.smAttempts(), page.smSaves(), document.marker());
            Files.writeString(evidence.resolve(file + "-attempts.json"), new JSONObject(Map.of(
                    "attempts", page.smAttempts(), "saves", page.smSaves(), "errors", page.smSaveErrors())).toString(2));
            Files.write(evidence.resolve(file + ".png"), ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
        }
        var after = data.read(record);
        String key = field.equals("quantity") ? "quantity" : "costPrice";
        var oldLine = (Map<?, ?>) ((List<?>) before.get("lines")).getFirst();
        var newLine = (Map<?, ?>) ((List<?>) after.get("lines")).getFirst();
        if (!status.equals("Applied") && new java.math.BigDecimal(newLine.get(key).toString()).compareTo(new java.math.BigDecimal(value)) == 0
                && new java.math.BigDecimal(oldLine.get(key).toString()).compareTo(new java.math.BigDecimal(value)) != 0)
            status = "Applied – recovered by owned readback";
        return change(file, status, before, after);
    }

    public Change delete(Document document) throws Exception {
        var record = owned(document);
        var before = data.read(record);
        Assert.assertTrue(data.owns(record, before));
        String file = "history-delete-" + UUID.randomUUID();
        String status = "Applied";
        try {
            page.smFind("orders", document.marker(), document.id(), before.get("code"));
            page.smDeleteOwn(document.marker(), true);
        } catch (TimeoutException | ElementNotInteractableException unavailable) {
            status = "Blocked – native delete did not complete: " + unavailable.getClass().getSimpleName();
        }
        Files.write(evidence.resolve(file + ".png"), ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
        var after = data.read(record);
        if (after == null) status = "Applied";
        return change(file, status, before, after);
    }
    public Change editDate(Document document,LocalDate date)throws Exception{
        var record=owned(document);var before=data.read(record);Assert.assertTrue(data.owns(record,before));
        String file="receipt-date-"+UUID.randomUUID();String status="Blocked – native date editing unavailable";
        try{
            page.smEdit("addition-order",document.id(),document.marker(),item.name());
            page.smCapture(document.marker(),store.id(),item.id());
            if(!page.smSaveDisabled()&&new AppDatePicker(driver).selectField("date",date.toString())){
                page.smSave(false);
                new WebDriverWait(driver,Duration.ofSeconds(30)).until(d->!page.smSaves().isEmpty()||!page.smSaveErrors().equals("[]")
                        ||d.findElements(By.cssSelector(".swal2-icon-error,.invalid-feedback,form [aria-invalid='true']")).stream().anyMatch(WebElement::isDisplayed));
                page.smSettled();status=page.smSaves().isEmpty()?"Rejected – native validation":"Applied";
            }
        }finally{
            data.rememberAttempts(page.smAttempts(),page.smSaves(),document.marker());
            Files.writeString(evidence.resolve(file+"-attempts.json"),new JSONObject(Map.of("attempts",page.smAttempts(),"saves",page.smSaves(),"errors",page.smSaveErrors())).toString(2));
        }
        var after=data.read(record);
        if(after!=null&&String.valueOf(after.get("transactionDate")).startsWith(date.toString()))status="Applied – owned date readback confirmed";
        return change(file,status,before,after);
    }

    private Change change(String file, String status, Map<String, Object> before, Map<String, Object> after) throws Exception {
        var details = new LinkedHashMap<String, Object>();
        details.put("status", status); details.put("before", before); details.put("after", after);
        Files.writeString(evidence.resolve(file + ".json"), new JSONObject(details).toString(2));
        return new Change(status, before, after, file + ".json");
    }

    @Override
    public void close() {
        for (var document : documents) {
            var stored = data.read(document);
            if (stored != null && Boolean.TRUE.equals(stored.get("isPosted")))
                throw new IllegalStateException("Posted opening voucher retained; no implicit unposting");
        }
        data.close();
    }
}
