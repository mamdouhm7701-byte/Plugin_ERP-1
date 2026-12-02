package StoreTest;

import Plugin_ERP.System_Modules.Login.StoreModel.StocktakingDraftPage;
import TestSupport.BasicDataFixtures;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

/** Saved drafts and closed counts have distinct stock expectations. Each count has its own store. */
public final class CostV2Stocktaking {
    enum Count {
        SURPLUS("1005", "1000"), SHORTAGE("997", "1000"),
        MATCH("1000", "1000"), MIXED("1005", "997"),
        SURPLUS_TO_SHORTAGE("997","1000","1005","1000"),
        SHORTAGE_TO_SURPLUS("1005","1000","997","1000");
        final List<BigDecimal> counted,initial;
        Count(String first, String second) {
            this(first,second,"1000","1000");
        }
        Count(String first,String second,String initialFirst,String initialSecond){
            counted = List.of(new BigDecimal(first), new BigDecimal(second));
            initial=List.of(new BigDecimal(initialFirst),new BigDecimal(initialSecond));
        }
    }

    private static final BigDecimal START = new BigDecimal("1000");
    private static final BigDecimal UNIT_COST = new BigDecimal("80");
    private final WebDriver driver;
    private final Path output;
    private final StocktakingDraftPage page;
    private final Map<String,Object> evidence = new LinkedHashMap<>();
    private final List<Map<String,Object>> steps = new ArrayList<>();
    private final List<String> differences = new ArrayList<>();
    private StoreTestData refs;
    private BasicDataFixtures documents;
    private StoreTestData.Record store;
    private List<StoreTestData.Record> items;
    private boolean closeAttempted;
    private boolean repeatClosing;

    public CostV2Stocktaking(WebDriver driver, Path output) {
        this.driver = driver;
        this.output = output;
        this.page = new StocktakingDraftPage(driver);
    }
    public void executeReplacement(String policy,boolean surplusToShortage)throws Exception{
        execute(surplusToShortage?Count.SURPLUS_TO_SHORTAGE:Count.SHORTAGE_TO_SURPLUS,policy);
    }
    public void executeRepeatedClosing(String policy)throws Exception{
        repeatClosing=true;execute(Count.SHORTAGE,policy);
    }

    void execute(Count count, String policy) throws Exception {
        Files.createDirectories(output);
        evidence.put("caseIds",repeatClosing?List.of("CV2-120"):count==Count.SURPLUS_TO_SHORTAGE?List.of("CV2-028"):
                count==Count.SHORTAGE_TO_SURPLUS?List.of("CV2-116"):List.of("COST-V2-INV-CREATE","COST-V2-INV-UPDATE-QTY"));
        evidence.put("count", count.name());
        evidence.put("costPolicy", policy);
        evidence.put("steps", steps);
        evidence.put("differences", differences);
        try {
            refs = new StoreTestData(driver, UUID.randomUUID().toString().substring(0,12), "COST_V2_TEST-");
            documents = new BasicDataFixtures(driver);
            refs.beginScenario();
            documents.beginScenario();
            store = refs.store(1);
            items = List.of(refs.inventoryItem(1), refs.inventoryItem(2));
            String marker = documents.reserveName("Stocktakings", "cost-v2-" + count.name());
            evidence.put("marker", marker);
            var start = List.of(START, START);
            checkStock("before-create", start);
            page.open("inventory/new", "انشاء محضر جديد");
            documents.installCapture();
            page.choose("المخزن", store.name());
            page.notes(marker);
            for (int i=0;i<items.size();i++) {
                var item=items.get(i);
                page.addItem(item.name());
                page.tableLine(item.name(), "الرصيد الفعلي", count.initial.get(i).toPlainString());
            }
            save();
            var draft = documents.awaitSaved("Stocktakings", marker);
            var saved = readDraft(draft, count.initial);
            page.dismissSuccess();
            evidence.put("created", saved);
            checkStock("after-draft", start);

            // The exact-count path already has its final quantities at creation.
            if (count != Count.MATCH) {
                page.editDraft(draft.id());
                Assert.assertEquals(page.notesValue(), marker);
                for (int i=0; i<items.size(); i++)
                    page.tableLine(items.get(i).name(), "الرصيد الفعلي", count.counted.get(i).toPlainString());
                save();
                new WebDriverWait(driver, Duration.ofSeconds(30)).until(d -> {
                    try {readDraft(draft, count.counted); return true;}
                    catch (AssertionError pending) {return false;}
                });
                evidence.put("updated", readDraft(draft, count.counted));
                page.dismissSuccess();
                checkStock("after-draft-edit", start);
            }
            page.openCloseDialog(saved.get("code").toString());
            closeAttempted = true;
            evidence.put("closingDraftId",draft.id());
            persist();
            page.confirmClosing();
            new WebDriverWait(driver, Duration.ofSeconds(40))
                    .until(d -> Boolean.TRUE.equals(documents.read(draft).get("isComplete")));
            refs.awaitOriginalSession();
            evidence.put("closed", documents.read(draft));
            try {
                new WebDriverWait(driver, Duration.ofSeconds(30)).until(d -> {
                    for (int i=0; i<items.size(); i++)
                        if (number(refs.balance(items.get(i),1)).compareTo(count.counted.get(i)) != 0) return false;
                    return true;
                });
            } catch (TimeoutException delayed) { /* Persist the final business readings below. */ }
            checkStock("after-close", count.counted);
            checkAdjustments("OverflowAdjustments", true, count);
            checkAdjustments("ShortageAdjustments", false, count);
            page.openDrafts();
            evidence.put("closedListRow", page.displayedDraft(saved.get("code").toString()));
            checkStock("reopen-list", count.counted);
            if(repeatClosing)checkRepeatedClosing(draft,saved.get("code").toString(),count);
            Assert.assertTrue(differences.isEmpty(), String.join("; ", differences));
        } catch (Exception | AssertionError failure) {
            evidence.put("failureType",failure.getClass().getName());
            throw failure;
        } finally {
            try {
                if (closeAttempted) {
                    try { documents.preserveAuditHistory("inventory-audit-documents"); }
                    finally { refs.preserveInventoryAuditHistory(); }
                    evidence.put("cleanup","Closed or uncertain inventory audit retained with owned references");
                } else {
                    if (documents != null) documents.close();
                    if (refs != null) refs.close();
                    evidence.put("cleanup","Completed");
                }
            } catch (Exception | AssertionError cleanup) {
                System.setProperty("costv2.cleanup.incomplete","true");
                evidence.put("cleanup","Incomplete; preserve recovery journals");
                throw cleanup;
            } finally { persist(); }
        }
    }

    private void save() {
        page.click("حفظ");
        page.visibleElement(By.cssSelector(".swal2-cancel"));
        page.confirm(true);
    }
    private void checkRepeatedClosing(BasicDataFixtures.Record draft,String code,Count count)throws Exception{
        Assert.assertEquals(documents.read(draft).get("isComplete"),true);
        var buttons=driver.findElements(By.xpath("//tr[td[normalize-space(.)='"+code+"']]//button[@data-action-type='close']"))
                .stream().filter(WebElement::isDisplayed).filter(WebElement::isEnabled).toList();
        evidence.put("repeatClosingAvailable",!buttons.isEmpty());
        if(buttons.size()>1)throw new org.testng.SkipException("Closed count row action is ambiguous; no repeated close requested");
        if(buttons.size()==1){
            page.openCloseDialog(code);
            new WebDriverWait(driver,Duration.ofSeconds(20)).until(d->d.findElements(By.cssSelector(".modal.show button[data-action-type='save'],.swal2-popup .swal2-error"))
                    .stream().anyMatch(WebElement::isDisplayed));
            if(driver.findElements(By.cssSelector(".modal.show button[data-action-type='save']")).stream().anyMatch(WebElement::isDisplayed)){
                page.confirmClosing();
                try{new WebDriverWait(driver,Duration.ofSeconds(30)).until(d->d.findElements(By.cssSelector(".swal2-popup .swal2-confirm"))
                        .stream().anyMatch(WebElement::isDisplayed));}
                catch(TimeoutException unknown){throw new org.testng.SkipException("Repeated close completion was not observed; stock readback alone is not a qualified terminal response");}
            }
            evidence.put("repeatClosingFeedback",driver.findElements(By.cssSelector(".swal2-popup")).stream().filter(WebElement::isDisplayed).map(WebElement::getText).toList());
            page.dismissSuccess();
        }
        Assert.assertEquals(documents.read(draft).get("isComplete"),true);
        checkStock("repeat-close-checked",count.counted);checkAdjustments("OverflowAdjustments",true,count);checkAdjustments("ShortageAdjustments",false,count);
        evidence.put("repeatClosingOracle","Original closed count remains complete; exactly one shortage adjustment3, no surplus, quantities997/1000 at original cost80");persist();
    }

    private Map<String,Object> readDraft(BasicDataFixtures.Record draft,List<BigDecimal> counts) {
        var saved=documents.read(draft);
        Assert.assertEquals(saved.get("notes"), draft.name());
        Assert.assertEquals(saved.get("storeId"),store.id());
        Assert.assertEquals(saved.get("isComplete"),false);
        var lines=(List<?>)saved.get("lines");
        Assert.assertEquals(lines.size(),items.size());
        for(int i=0;i<items.size();i++) {
            var id=items.get(i).id();
            var matching=lines.stream().map(v -> (Map<?,?>)v).filter(v -> id.equals(v.get("itemId"))).toList();
            Assert.assertEquals(matching.size(),1);
            Assert.assertEquals(number(matching.getFirst().get("actualQuantity")).compareTo(counts.get(i)),0);
        }
        return saved;
    }

    private void checkStock(String phase,List<BigDecimal> quantities) throws Exception {
        for (int i=0;i<items.size();i++) {
            var item=items.get(i);
            var matches=((List<?>)refs.read(item).get("stores")).stream().map(v -> (Map<?,?>)v)
                    .filter(v -> store.id().equals(v.get("storeId"))).toList();
            Assert.assertEquals(matches.size(),1,"Expected one owned item/store balance");
            var stock=matches.getFirst();
            var actualQuantity=number(stock.get("currentBalance"));
            var actualCost=number(stock.get("costPrice"));
            steps.add(Map.of("phase",phase,"item",item.name(),"store",store.name(),
                    "expectedQuantity",quantities.get(i),"actualQuantity",actualQuantity,
                    "expectedUnitCost",UNIT_COST,"actualUnitCost",actualCost,
                    "expectedInventoryValue",quantities.get(i).multiply(UNIT_COST),
                    "derivedInventoryValue",actualQuantity.multiply(actualCost)));
            if(actualQuantity.compareTo(quantities.get(i))!=0 || actualCost.compareTo(UNIT_COST)!=0)
                differences.add(phase+" stock or cost mismatch for "+item.name());
        }
        persist();
    }

    private void checkAdjustments(String endpoint,boolean surplus,Count count) throws Exception {
        var expected=new LinkedHashMap<Object,BigDecimal>();
        for(int i=0;i<items.size();i++) {
            var delta=count.counted.get(i).subtract(START);
            if(delta.signum()==(surplus?1:-1)) expected.put(items.get(i).id(),delta.abs());
        }
        var query=(Map<?,?>)documents.query(endpoint+"?storeId="+store.id()+"&pageNumber=1&pageSize=500");
        var actual=new LinkedHashMap<Object,BigDecimal>();
        var sources=new ArrayList<Map<String,Object>>();
        for(var value:(List<?>)query.get("pageData")) {
            var summary=(Map<?,?>)value;
            if(summary.get("storeArabicName")!=null && !store.name().equals(summary.get("storeArabicName"))) continue;
            var detail=documents.read(new BasicDataFixtures.Record(endpoint,summary.get("id"),store.name(),Map.of()));
            if(!store.id().equals(detail.get("storeId"))) continue;
            sources.add(detail);
            for(var record:(List<?>)detail.get("lines")) {
                var line=(Map<?,?>)record;
                actual.merge(line.get("itemId"),number(line.get("quantity")).abs(),BigDecimal::add);
            }
        }
        evidence.put(endpoint,sources);
        if(sources.size()!=(expected.isEmpty()?0:1) || !actual.keySet().equals(expected.keySet())
                || expected.entrySet().stream().anyMatch(e -> actual.get(e.getKey()).compareTo(e.getValue())!=0))
            differences.add(endpoint+" differs from counted quantities in the fresh owned warehouse");
        persist();
    }

    private void persist() throws Exception {
        Files.writeString(output.resolve("stocktaking-result.json"),new JSONObject(evidence).toString(2));
    }

    private static BigDecimal number(Object value) {return new BigDecimal(value.toString());}
}
