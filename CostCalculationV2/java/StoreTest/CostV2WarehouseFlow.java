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
    public enum Mode { EXCHANGE, DAMAGE, MANUFACTURING }
    private final WebDriver driver;
    private final StoreTestData data;
    private final StoreModulePage page;
    private final WorkflowEntity item,store,customer;
    private final StoreMovementKind kind;
    private String marker;
    private StoreTestData.Record document;
    public CostV2WarehouseFlow(WebDriver driver,WorkflowEntity item,WorkflowEntity store,WorkflowEntity customer,Mode mode){
        this.driver=driver;this.item=item;this.store=store;this.customer=customer;
        kind=StoreMovementKind.valueOf(mode.name());
        data=new StoreTestData(driver,UUID.randomUUID().toString().substring(0,12),"COST_V2_TEST-");data.beginScenario();
        page=kind==StoreMovementKind.MANUFACTURING?new Plugin_ERP.System_Modules.Login.StoreModel.ManufacturingPage(driver):new StoreModulePage(driver);
    }
    public Map<String,Object> create(String quantity,LocalDate date){
        prepare(quantity,date);save(quantity);return read();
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
        prepare(quantity,date);var evidence=new LinkedHashMap<String,Object>();evidence.put("attemptedQuantity",quantity);
        try{
            evidence.put("saveDisabled",page.smSaveDisabled());
            if(!page.smSaveDisabled())page.smSave(false);page.smSettled();capture();
            if(page.smSaves().isEmpty())evidence.put("visibleRejection",page.smAwaitInvalidQuantity(item.name()));
        }finally{capture();evidence.put("capturedSaves",page.smSaves());evidence.put("saveErrors",page.smSaveErrors());}
        evidence.put("rejected",page.smSaves().isEmpty());return evidence;
    }
    public Map<String,Object> edit(String quantity){
        Assert.assertNotNull(document);page.smEdit(kind.route,document.id(),marker,item.name());
        if(page.smSaveDisabled())throw new org.testng.SkipException("Native outward edit is disabled");
        page.smCapture(marker,store.id(),item.id());page.smQuantity(item.name(),quantity);
        Object id=document.id();save(quantity);Assert.assertEquals(document.id(),id);return read();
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
    @Override public void close(){capture();data.close();}
}
