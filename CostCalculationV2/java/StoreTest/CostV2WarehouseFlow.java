package StoreTest;

import Plugin_ERP.System_Modules.Login.StoreModel.StoreModulePage;
import Plugin_ERP.Util.AppDatePicker;
import TestSupport.WorkflowEntity;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

/** Cost-only adapter over verified warehouse pages and the existing owned movement journal. */
public final class CostV2WarehouseFlow implements AutoCloseable {
    public enum Mode { EXCHANGE, DAMAGE, MANUFACTURING, TRANSFER }
    private final WebDriver driver;
    private final StoreTestData data;
    private final StoreModulePage page;
    private final WorkflowEntity item,store,customer;
    private final StoreMovementKind kind;
    private String marker;
    private StoreTestData.Record document;
    private Map<String,Object> linkedSaleSourceEvidence;
    private final Map<String,Object> editEvidence=new LinkedHashMap<>();
    public Map<String,Object> editEvidence(){return Collections.unmodifiableMap(editEvidence);}
    public Map<String,Object> linkedSaleSourceEvidence(){return Objects.requireNonNull(linkedSaleSourceEvidence);}
    public CostV2WarehouseFlow(WebDriver driver,WorkflowEntity item,WorkflowEntity store,WorkflowEntity customer,Mode mode){
        this.driver=driver;this.item=item;this.store=store;this.customer=customer;
        kind=StoreMovementKind.valueOf(mode.name());
        data=new StoreTestData(driver,UUID.randomUUID().toString().substring(0,12),"COST_V2_TEST-");data.beginScenario();
        if(kind==StoreMovementKind.MANUFACTURING)data.costReferences.bind(item,store,data::read);
        page=kind==StoreMovementKind.MANUFACTURING?new Plugin_ERP.System_Modules.Login.StoreModel.ManufacturingPage(driver):new StoreModulePage(driver);
    }
    public Map<String,Object> create(String quantity,LocalDate date){
        prepare(quantity,date);save(quantity);return read();
    }
    /** Published exchange-order source contract: explicit Sales source query and remaining lines. */
    public Map<String,Object> createLinkedSaleIssue(Object sourceId,String quantity){
        if(kind!=StoreMovementKind.EXCHANGE||sourceId==null)throw new IllegalArgumentException("Owned sale source and exchange mode required");
        marker="COST_V2_TEST-linked-sale-issue-"+UUID.randomUUID().toString().substring(0,12);
        page.smOpen("exchange-order/new?sourceTransactionId="+java.net.URLEncoder.encode(sourceId.toString(),java.nio.charset.StandardCharsets.UTF_8)+"&sourceTransactionType=Sales");
        new WebDriverWait(driver,Duration.ofSeconds(40)).until(d->Boolean.TRUE.equals(Plugin_ERP.Util.VueComponentAccess.execute(d,"""
            const vm=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default,s=vm?.selectedItem;
            return String(s?.sourceTransactionId)===String(arguments[0])&&s?.storeId===arguments[1]
              &&s.lines?.some(l=>l.itemId===arguments[2]);
            """,sourceId,store.id(),item.id())));
        page.smCapture(marker,store.id(),item.id());page.smNotes(marker);page.smQuantity(item.name(),quantity);
        save(quantity);var saved=read();var sent=(Map<?,?>)page.smSaves().getLast().get("values");
        Assert.assertEquals(sent.get("sourceTransactionId"),sourceId,"Native issue must send the exact owned sale source");
        linkedSaleSourceEvidence=new LinkedHashMap<>();linkedSaleSourceEvidence.put("expectedSourceId",sourceId);
        linkedSaleSourceEvidence.put("sentSourceId",sent.get("sourceTransactionId"));
        linkedSaleSourceEvidence.put("readbackHasSourceField",saved.containsKey("sourceTransactionId"));
        linkedSaleSourceEvidence.put("readbackSourceId",saved.get("sourceTransactionId"));
        linkedSaleSourceEvidence.put("readbackQualified",sourceId.equals(saved.get("sourceTransactionId")));
        return saved;
    }
    public Map<String,Object> rejectSameWarehouse(){
        if(kind!=StoreMovementKind.TRANSFER)throw new IllegalStateException("Same-store check requires transfer mode");
        marker="COST_V2_TEST-same-store-"+UUID.randomUUID().toString().substring(0,12);
        page.smOpen("storage-transfer/new");page.smCapture(marker,store.id(),item.id());
        page.smChoose("من مخزن",store.name());
        try{page.smChoose("الي مخزن",store.name());
            String feedback=page.smValidation();Assert.assertTrue(feedback.contains("مخزن"),"Same-store selection did not show its native rejection");
            Assert.assertTrue(page.smSaves().isEmpty(),"Same-store selection must not save a movement");
            return Map.of("feedback",feedback,"rejected",true,"capturedSaves",page.smSaves(),"saveErrors",page.smSaveErrors());
        }finally{capture();}
    }
    private void prepare(String quantity,LocalDate date){
        marker="COST_V2_TEST-outward-"+UUID.randomUUID().toString().substring(0,12);
        page.smOpen(kind.route+"/new");page.smCapture(marker,store.id(),item.id());page.smChoose("المخزن",store.name());
        if(kind.party()){
            page.smChoose("نوع البند","العملاء");page.smChoose("العملاء",customer.name());
            if(!page.smChoiceSelected("المخزن",store.name()))page.smChoose("المخزن",store.name());
        }
        if(kind!=StoreMovementKind.MANUFACTURING)page.smNotes(marker);
        page.smAddPicker(item.name());page.smQuantity(item.name(),quantity);
        Assert.assertTrue(new AppDatePicker(driver).selectField("date",date.toString()),"Native movement date unavailable");
    }
    public Map<String,Object> rejectQuantity(String quantity,LocalDate date){
        prepare(quantity,date);return attemptRejection(quantity);
    }
    public Map<String,Object> rejectTransferQuantity(WorkflowEntity destination,String quantity){
        if(kind!=StoreMovementKind.TRANSFER)throw new IllegalStateException("Transfer mode required");
        marker="COST_V2_TEST-transfer-limit-"+UUID.randomUUID().toString().substring(0,12);
        page.smOpen("storage-transfer/new");page.smCapture(marker,store.id(),item.id());
        page.smChoose("من مخزن",store.name());page.smChoose("الي مخزن",destination.name());
        page.smNotes(marker);page.smAddPicker(item.name());page.smQuantity(item.name(),quantity);
        return attemptRejection(quantity);
    }
    private Map<String,Object> attemptRejection(String quantity){
        var evidence=new LinkedHashMap<String,Object>();evidence.put("attemptedQuantity",quantity);
        try{
            evidence.put("saveDisabled",page.smSaveDisabled());
            if(!page.smSaveDisabled())page.smSave(false);page.smSettled();capture();
            if(page.smSaves().isEmpty()) {
                boolean feedback=new WebDriverWait(driver,Duration.ofSeconds(25)).until(d -> {
                    capture();
                    return !page.smSaves().isEmpty()||page.smSaveDisabled()||!page.smSaveErrors().equals("[]")
                            ||d.findElements(org.openqa.selenium.By.cssSelector("form [aria-invalid='true'],form input:invalid,.invalid-feedback,.text-danger,.swal2-icon-error"))
                                .stream().anyMatch(org.openqa.selenium.WebElement::isDisplayed);
                });
                evidence.put("explicitRejectionObserved",feedback&&page.smSaves().isEmpty());
            }
        }finally{capture();evidence.put("capturedSaves",page.smSaves());evidence.put("saveErrors",page.smSaveErrors());}
        evidence.put("rejected",page.smSaves().isEmpty()&&Boolean.TRUE.equals(evidence.get("explicitRejectionObserved")));return evidence;
    }
    public Map<String,Object> edit(String quantity){
        Assert.assertNotNull(document);
        editEvidence.clear();editEvidence.put("before",read());
        page.smEdit(kind.route,document.id(),marker,item.name());
        if(page.smSaveDisabled())throw new org.testng.SkipException("Native outward edit is disabled");
        page.smCapture(marker,store.id(),item.id());page.smQuantity(item.name(),quantity);
        Object id=document.id();
        try {
            save(quantity);Assert.assertEquals(document.id(),id);
            var after=read();editEvidence.put("after",after);return after;
        } finally {
            try {
                editEvidence.put("sentAttempts",page.smAttempts());
                editEvidence.put("capturedSaves",page.smSaves());
            } catch(RuntimeException|AssertionError evidenceFailure) {
                editEvidence.put("captureError",evidenceFailure.getClass().getSimpleName());
            }
        }
    }
    public Map<String,Object> editDate(LocalDate date){
        Assert.assertNotNull(document);var before=read();
        String quantity=((Map<?,?>)((List<?>)before.get("lines")).getFirst()).get("quantity").toString();
        page.smEdit(kind.route,document.id(),marker,item.name());
        if(page.smSaveDisabled()||!new AppDatePicker(driver).selectField("date",date.toString()))
            throw new org.testng.SkipException("Native movement date editing is unavailable; no forced date update");
        page.smCapture(marker,store.id(),item.id());Object id=document.id();save(quantity);
        Assert.assertEquals(document.id(),id);var after=read();
        Assert.assertTrue(after.get("transactionDate").toString().startsWith(date.toString()),"Saved movement date differs from requested native edit");
        return after;
    }
    private void save(String quantity){
        try{
            page.smSave(false);new WebDriverWait(driver,Duration.ofSeconds(40)).until(d->{capture();return !page.smSaves().isEmpty();});
            page.smSettled();
        }finally{capture();}
        Assert.assertEquals(page.smSaves().size(),1,page.smSaveErrors());
        var saved=read();Assert.assertEquals(saved.get("storeId"),store.id());
        if(kind!=StoreMovementKind.MANUFACTURING)Assert.assertEquals(saved.get("notes"),marker);
        var lines=(List<?>)saved.get("lines");Assert.assertEquals(lines.size(),1);
        var line=(Map<?,?>)lines.getFirst();Assert.assertEquals(line.get("itemId"),item.id());
        Assert.assertEquals(new BigDecimal(line.get("quantity").toString()).compareTo(new BigDecimal(quantity)),0);
        page.smDismiss();
    }
    @SuppressWarnings("unchecked") private void capture(){
        if(marker==null||!marker.equals(page.smCaptureMarker()))return;
        data.rememberAttempts(page.smAttempts(),page.smSaves(),marker);
        for(var saved:page.smSaves()){
            Assert.assertEquals(saved.get("endpoint"),kind.endpoint);
            var values=(Map<String,Object>)saved.get("values");data.track(kind.endpoint,saved.get("id"),marker,values);
            document=new StoreTestData.Record(kind.endpoint,saved.get("id"),marker,values);
        }
    }
    public Map<String,Object> read(){Assert.assertNotNull(document);var stored=data.read(document);
        Assert.assertTrue(stored!=null&&data.owns(document,stored),"Refusing unrelated movement readback");return stored;}
    /** Published orders/editItem opens a consumed row's own ID, never the output ID.
     * Exact persisted source/store linkage must exist; matching codes are insufficient. */
    @SuppressWarnings("unchecked") public Object openLinkedConsumedMaterialView(){
        if(kind!=StoreMovementKind.MANUFACTURING)throw new IllegalStateException("Manufacturing only");
        read();page.smOpen("orders");
        Object linked=new WebDriverWait(driver,Duration.ofSeconds(15)).until(d->
            Plugin_ERP.Util.VueComponentAccess.execute(d,"""
                const vm=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
                if(!Array.isArray(vm?.itemsArray))return null;
                const rows=vm.itemsArray.filter(r=>r.transactionType==='ManufacturingExchangeOrder'
                    &&r.sourceTransactionId===arguments[0]&&r.storeId===arguments[1]);
                if(rows.length!==1||!rows[0].id||rows[0].id===arguments[0])return null;
                return rows[0].id;
                """,document.id(),store.id()));
        var preview=org.openqa.selenium.By.id("invoice-row-"+linked+"-prev-icon");
        new WebDriverWait(driver,Duration.ofSeconds(20)).until(d->{
            var controls=d.findElements(preview).stream().filter(org.openqa.selenium.WebElement::isDisplayed).toList();
            if(controls.size()!=1)return false;controls.getFirst().click();return true;});
        new WebDriverWait(driver,Duration.ofSeconds(25)).until(d->Boolean.TRUE.equals(
            Plugin_ERP.Util.VueComponentAccess.execute(d,"""
                const r=erpVue.root().$router.currentRoute;
                return r.name==='manufacturingExchangeOrder'&&r.params.id===arguments[0];
                """,linked)));
        return linked;
    }
    public Map<String,Object> deleteNative(){
        var before=read();page.smFind(kind.list,marker,document.id(),before.get("code"));page.smDeleteOwn(marker,true);
        new WebDriverWait(driver,Duration.ofSeconds(30)).until(d->data.read(document)==null);
        return Map.of("deletedId",document.id(),"endpoint",kind.endpoint,"mode","Native owned-row Delete with absence readback");
    }
    @Override public void close(){capture();data.close();}
}
