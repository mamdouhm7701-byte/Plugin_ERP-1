package Purches;

import StoreTest.CostV2OpeningVoucherWorkflow;
import TestSupport.WorkflowEntity;
import java.math.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.*;
import org.testng.Assert;

/** Boundary variants reuse the native opening adapters and their existing recovery journals. */
final class CostV2OpeningBoundaries implements AutoCloseable {
    private record Variant(String id,String quantity,String cost,boolean duplicate) {}
    private static final class NativeNegativeRejected extends RuntimeException {}
    private final WebDriver driver;
    private final PurchaseTestData data;
    private final PurchaseTestData.Record control,store;
    private final Path output;
    private final List<String> differences;
    private final List<CostV2OpeningVoucherWorkflow> vouchers=new ArrayList<>();

    CostV2OpeningBoundaries(WebDriver driver,PurchaseTestData data,PurchaseTestData.Record control,
            PurchaseTestData.Record store,Path output,List<String> differences) {
        this.driver=driver;this.data=data;this.control=control;this.store=store;
        this.output=output;this.differences=differences;
    }

    @SuppressWarnings("unchecked")
    Map<String,Object> execute(boolean receiving) throws Exception {
        Object precision=Plugin_ERP.Util.VueComponentAccess.execute(driver,
                "return erpVue.root()?.$store?.getters['app/currentBranch']?.decimalDigits;");
        if(!(precision instanceof Number) || ((Number)precision).intValue()<0 || ((Number)precision).intValue()>10)
            throw new IllegalStateException("Actual branch decimalDigits unavailable; no precision assumption permitted");
        int digits=((Number)precision).intValue();
        var result=new LinkedHashMap<String,Object>();var records=new ArrayList<Map<String,Object>>();
        result.put("caseId",receiving?"COST-V2-OPEN-06":"COST-V2-OPEN-01");result.put("variants",records);
        result.put("branchDecimalDigits",digits);
        result.put("confirmedRules","Negative forbidden; zero quantity with cost10 retains10; manual cost HALF_UP at branch decimalDigits");
        result.put("linkedRestrictions","Reuse executed cases03/04/05 and08/09/10; do not duplicate them here");
        try {
            for(var variant:List.of(new Variant("ZERO-QTY","0","10",false),new Variant("NEGATIVE-QTY","-1","10",false),
                    new Variant("ZERO-COST","100","0",false),new Variant("PRECISION","100","10.123456",false),
                    new Variant("DUPLICATE-SAVE","100","10",true))) {
                var row=new LinkedHashMap<String,Object>();records.add(row);row.put("variantId",variant.id());
                row.put("requestedQuantity",variant.quantity());row.put("requestedUnitCost",variant.cost());
                var before=data.read(control).get("stores");row.put("controlBefore",before);
                Path variantOutput=output.resolve("boundary-"+variant.id());Files.createDirectories(variantOutput);
                PurchaseTestData.Record item=null;
                try {
                    if(receiving) {
                        var recipe=new PurchaseFixtureDefinitions(data).itemValues();
                        ((List<Map<String,Object>>)recipe.get("stores")).forEach(s -> {s.put("openingBalance",0);s.put("costPrice",0);});
                        item=data.fixture("boundary-"+variant.id(),"Items",recipe);row.put("itemBefore",data.read(item));
                        var agent=data.agent();
                        var workflow=new CostV2OpeningVoucherWorkflow(driver,entity(item),entity(store),entity(agent),variantOutput);
                        vouchers.add(workflow);
                        var document=workflow.create(variant.quantity(),variant.cost(),LocalDate.now(ZoneId.of("Africa/Cairo")),null,variant.duplicate());
                        row.put("openingVoucher",document.values());
                    } else {
                        String suffix=UUID.randomUUID().toString().substring(0,12);
                        item=CostV2NativeMasterOpening.create(driver,data,"COST_V2_TEST-boundary-"+suffix,suffix,store,row,
                                new CostV2NativeMasterOpening.Opening(variant.quantity(),variant.cost(),data.unit(1)),page -> {
                                    if(!variant.id().equals("NEGATIVE-QTY"))return;
                                    var errors=driver.findElements(By.xpath("//form//*[@data-title='الرصيد الإفتتاحي']//*[contains(@class,'text-danger')]"))
                                            .stream().filter(WebElement::isDisplayed).map(WebElement::getText).filter(s -> !s.isBlank()).toList();
                                    if(!errors.isEmpty()) {
                                        row.put("negativeFieldErrors",errors);row.put("openingSaveAttempts",page.prAttempts());
                                        row.put("openingSaves",page.prSaves());throw new NativeNegativeRejected();
                                    }
                                },variant.duplicate());
                    }
                    row.put("status","Applied – compare independent quantity and configured precision");
                } catch(NativeNegativeRejected rejected) {
                    row.put("status","Rejected – native negative opening field; no save attempted");
                } catch(Exception | AssertionError failure) {
                    row.put("failureType",failure.getClass().getName());
                    row.put("status","Blocked – native rejection or partial-save outcome requires evidence classification");
                    if(!variant.id().equals("NEGATIVE-QTY"))
                        differences.add("Opening boundary "+variant.id()+" save or validation failed; inspect preserved failure evidence");
                } finally {
                    if(item!=null) {
                        var stored=data.read(item);row.put("itemAfter",stored);
                        var stock=((List<Map<String,Object>>)stored.get("stores")).stream()
                                .filter(s -> store.id().equals(s.get("storeId"))).findFirst().orElse(null);
                        row.put("actualStock",stock);
                        if(stock!=null && row.get("status").toString().startsWith("Applied")) {
                            if(variant.id().equals("NEGATIVE-QTY")) {
                                row.put("status","Blocked – saved outcome cannot be called native atomic rejection");
                                if(decimal(stock.get("currentBalance")).signum()<0)
                                    differences.add("Forbidden negative opening stock was persisted");
                            }
                            else {
                                var reference=CostCalculationV2.CostOracle.openingInitialization(new BigDecimal(variant.quantity()),new BigDecimal(variant.cost()),digits);
                                BigDecimal expectedCost=reference.unitCost();
                                row.put("expectedInventoryValue",reference.inventoryValue());
                                row.put("expectedUnitCost",expectedCost);row.put("expectedQuantity",new BigDecimal(variant.quantity()));
                                if(decimal(stock.get("currentBalance")).compareTo(new BigDecimal(variant.quantity()))!=0)
                                    differences.add("Opening boundary "+variant.id()+" stock quantity mismatch");
                                if(decimal(stock.get("costPrice")).compareTo(expectedCost)!=0)
                                    differences.add("Opening boundary "+variant.id()+" unit cost differs from confirmed branch precision rule");
                            }
                        }
                    }
                    var after=data.read(control).get("stores");row.put("controlAfter",after);
                    Files.write(variantOutput.resolve("native-result.png"),((TakesScreenshot)driver).getScreenshotAs(OutputType.BYTES));
                    Files.writeString(output.resolve("opening-boundary-variants.json"),new JSONObject(result).toString(2));
                    Assert.assertEquals(after,before,"Boundary variant changed an independent control item");
                }
            }
            return result;
        } finally {Files.writeString(output.resolve("opening-boundary-variants.json"),new JSONObject(result).toString(2));}
    }
    private static BigDecimal decimal(Object value) {return new BigDecimal(value.toString());}
    private static WorkflowEntity entity(PurchaseTestData.Record record) {return new WorkflowEntity(record.id(),record.name());}
    @Override public void close() throws Exception {
        Throwable failure=null;
        for(var workflow:vouchers)try {workflow.close();}catch(Throwable problem){if(failure==null)failure=problem;}
        if(failure!=null)throw new IllegalStateException("Boundary receiving cleanup incomplete; preserve parent dependencies",failure);
    }
}
