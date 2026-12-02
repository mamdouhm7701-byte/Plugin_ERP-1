package StoreTest;

import CostCalculationV2.CostOracle;
import Plugin_ERP.System_Modules.Login.StoreModel.TransferAcceptancePage;
import TestSupport.WorkflowEntity;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

/** Full-document acceptance against two warehouses with distinct opening costs. */
public final class CostV2TransferAcceptance {
    private final WebDriver driver;
    private final Path output;
    private final Map<String,Object> evidence=new LinkedHashMap<>();
    private final List<Map<String,Object>> steps=new ArrayList<>();
    private final List<String> differences=new ArrayList<>();
    private final WebDriverWait wait;
    private StoreTestData data;
    private StoreTestData.Record item,control,source,destination;
    private Object controlBefore;

    public CostV2TransferAcceptance(WebDriver driver,Path output) {
        this.driver=driver;this.output=output;
        wait=new WebDriverWait(driver,Duration.ofSeconds(35));
    }

    public void execute(String policy,boolean accept) throws Exception {
        execute(policy,accept,true);
    }

    void executeImmediate(String policy) throws Exception { execute(policy,true,false); }

    private void execute(String policy,boolean accept,boolean requiresDecision) throws Exception {
        execute(policy,accept,requiresDecision,null);
    }
    public void executePending(String policy,boolean delete) throws Exception {
        execute(policy,false,true,delete?"delete":"observe");
    }
    private void execute(String policy,boolean accept,boolean requiresDecision,String pendingMode) throws Exception {
        Files.createDirectories(output);
        evidence.put("requiresDecision",requiresDecision);
        evidence.put("decision",accept?"Accepted":"Rejected");
        evidence.put("caseIds", !requiresDecision ? List.of("CV2-032")
                : accept ? List.of("CV2-032", "CV2-034", "CV2-036") : List.of("CV2-033"));
        if(pendingMode!=null)evidence.put("caseIds",List.of(pendingMode.equals("delete")?"CV2-124":"CV2-123"));
        evidence.put("executionTarget",SuiteSupport.CostV2Target.configuration());
        evidence.put("costPolicy",policy);
        evidence.put("steps",steps);
        evidence.put("differences",differences);
        data=new StoreTestData(driver,UUID.randomUUID().toString().substring(0,12),"COST_V2_TEST-");
        data.beginScenario();
        TransferWorkflow flow=null;
        Throwable originalFailure=null;
        try {
            source=data.store(1);destination=data.store(2);
            control=data.item(1);
            controlBefore=data.read(control).get("stores");
            var values=data.itemValues();
            values.put("stores",List.of(stock(source,100,10),stock(destination,50,20)));
            item=data.fixture("acceptance-item","Items",values);
            snapshot("before","100","10","50","20");
            flow=new TransferWorkflow(driver,new WorkflowEntity(item.id(),item.name()),"COST_V2_TEST-");
            flow.transfer(new WorkflowEntity(source.id(),source.name()),new WorkflowEntity(destination.id(),destination.name()),"100");
            var transfer=flow.savedTransfer();
            var saved=data.read(transfer);
            var code=saved.get("code").toString();
            evidence.put("transferId",transfer.id());
            evidence.put("code",code);
            evidence.put("initialStatus",saved.get("storageTransferStatus"));
            persist();
            if(!requiresDecision) {
                Assert.assertEquals(saved.get("storageTransferStatus"),"Accepted");
                var expected=CostOracle.openingReference(policy.equals("LastPrice")
                        ? CostOracle.Policy.LAST_PRICE : CostOracle.Policy.AVERAGE,
                        new BigDecimal("50"),new BigDecimal("20"),new BigDecimal("100"),BigDecimal.TEN,BigDecimal.ZERO);
                snapshot("after-decision","0",null,"150",expected.displayedUnitCost().toPlainString());
                Assert.assertTrue(differences.isEmpty(),String.join("; ",differences));
                evidence.put("status","Same-branch transfer quantities and independent destination cost matched");
                return;
            }
            if(!"Pending".equals(saved.get("storageTransferStatus"))) {
                evidence.put("fixtureStatus","UNQUALIFIED: native creation did not produce Pending; no decision/pending success inferred");persist();
                throw new org.testng.SkipException("Fixture requires genuinely Pending transfer; automatic acceptance cannot qualify this case");
            }
            evidence.put("pendingRule","User r6: no inventory effect before acceptance; rejection/cancellation does not reverse an earlier stock deduction");
            snapshot("pending","100","10","50","20");
            if(pendingMode!=null) {
                if(pendingMode.equals("delete")) {
                    var transferPage=new Plugin_ERP.System_Modules.Login.StoreModel.StoreModulePage(driver);
                    transferPage.smFind("storage-transfer",transfer.name(),transfer.id(),saved.get("code"));
                    transferPage.smDeleteOwn(transfer.name(),true);
                    wait.until(d->data.read(transfer)==null);
                    snapshot("pending-deleted","100","10","50","20");
                }
                Assert.assertTrue(differences.isEmpty(),String.join("; ",differences));
                evidence.put("status","Scoped pending stock/cost checks matched without accepting quantity");return;
            }
            Object pendingStock=data.read(item).get("stores");
            var page=new TransferAcceptancePage(driver);
            page.openOwnedPreview(transfer.id(),code);
            Assert.assertEquals(page.notes(),transfer.name());
            if(accept) {
                String typed=policy.equals("LastPrice")?"101":"99";
                evidence.put("attemptedQuantity",typed);
                evidence.put("editable",page.tryDisplayedQuantity(item.name(),typed));
            }
            Assert.assertTrue(page.decide(transfer.name(),accept),"Native decision is unavailable");
            String expectedStatus=accept?"Accepted":"Rejected";
            try {
                wait.until(d -> expectedStatus.equals(data.read(transfer).get("storageTransferStatus")));
            } catch(org.openqa.selenium.TimeoutException unconfirmed) {
                boolean explicitError=driver.findElements(org.openqa.selenium.By.cssSelector(".swal2-icon-error,.swal2-error,.text-danger"))
                        .stream().anyMatch(org.openqa.selenium.WebElement::isDisplayed);
                if(!accept || !Boolean.TRUE.equals(evidence.get("editable")) || !explicitError
                        || !"Pending".equals(data.read(transfer).get("storageTransferStatus"))) throw unconfirmed;
                Assert.assertEquals(data.read(item).get("stores"),pendingStock,"Rejected partial decision changed stock");
                evidence.put("partialDecision","Explicitly rejected; pending document and both warehouses unchanged");
                page.openOwnedPreview(transfer.id(),code);
                Assert.assertTrue(page.decide(transfer.name(),true));
                wait.until(d -> expectedStatus.equals(data.read(transfer).get("storageTransferStatus")));
            }
            var after=data.read(transfer);
            var line=(Map<?,?>)((List<?>)after.get("lines")).getFirst();
            Assert.assertEquals(line.get("itemId"),item.id());
            evidence.put("decisionQuantity",line.get("quantity"));
            var oracle=CostOracle.openingReference(policy.equals("LastPrice")?CostOracle.Policy.LAST_PRICE:CostOracle.Policy.AVERAGE,
                    new BigDecimal("50"),new BigDecimal("20"),new BigDecimal("100"),BigDecimal.TEN,BigDecimal.ZERO);
            String destinationCost=accept?oracle.displayedUnitCost().toPlainString():"20";
            snapshot("after-decision",accept?"0":"100",accept?null:"10",accept?"150":"50",destinationCost);
            Assert.assertEquals(number(line.get("quantity")).compareTo(new BigDecimal("100")),0,
                    "Approval must retain the entire requested transfer quantity");
            if(accept) {
                page.openOwnedPreview(transfer.id(),code);
                boolean available=page.decide(transfer.name(),true);
                evidence.put("repeatAcceptanceAvailable",available);
                if(available) {
                    // Wait for the native decision request to finish before the final readback.
                    wait.until(d -> Boolean.TRUE.equals(Plugin_ERP.Util.VueComponentAccess.execute(d,
                            "return !!document.querySelector('.swal2-popup') || !location.hash.includes('/edit/');")));
                }
                Assert.assertEquals(data.read(transfer).get("storageTransferStatus"),"Accepted");
                snapshot("repeat-acceptance","0",null,"150",destinationCost);
            }
            Assert.assertTrue(differences.isEmpty(),String.join("; ",differences));
            evidence.put("status","Scoped decision checks matched, including user-confirmed unchanged stock/cost while pending");
        } catch (Exception | AssertionError failure) {
            originalFailure=failure;
            evidence.put("status", "Incomplete or failed; inspect numerical evidence and error type");
            evidence.put("errorType", failure.getClass().getSimpleName());
            if(flow!=null&&flow.costNativeFailureDiagnostics()!=null)
                evidence.put("nativeTransferSaveDiagnostic",flow.costNativeFailureDiagnostics());
            persist();
            throw failure;
        } finally {
            try {
                if(flow!=null)flow.close();
                data.close();
                evidence.put("cleanup","Completed");
            } catch(Exception | AssertionError failure) {
                evidence.put("cleanup","Dependent journals retained");
                System.setProperty("costv2.cleanup.incomplete","true");
                if(originalFailure==null) throw failure;
                originalFailure.addSuppressed(failure);
            } finally {persist();}
        }
    }

    private static Map<String,Object> stock(StoreTestData.Record store,int quantity,int cost) {
        return StoreTestData.fields("storeId",store.id(),"openingBalance",quantity,"currentBalance",quantity,
                "costPrice",cost,"isActive",true,"minimumLimit",0,"reorderLimit",0,"itemPlace","QA");
    }

    private void snapshot(String phase,String sourceQty,String sourceCost,String destQty,String destCost) throws Exception {
        var stores=(List<?>)data.read(item).get("stores");
        for(int i=0;i<2;i++) {
            var store=i==0?source:destination;
            var actual=stores.stream().map(v -> (Map<?,?>)v).filter(v -> store.id().equals(v.get("storeId"))).toList();
            Assert.assertEquals(actual.size(),1);
            var row=new LinkedHashMap<String,Object>();steps.add(row);
            row.put("phase",phase);row.put("warehouse",i==0?"source":"destination");
            String quantity=i==0?sourceQty:destQty, cost=i==0?sourceCost:destCost;
            var actualQty=number(actual.getFirst().get("currentBalance"));
            var actualCost=number(actual.getFirst().get("costPrice"));
            row.put("expectedQuantity",quantity);row.put("actualQuantity",actualQty);
            row.put("expectedUnitCost",cost);row.put("actualUnitCost",actualCost);
            row.put("derivedInventoryValue",actualQty.multiply(actualCost));
            if(quantity!=null && actualQty.compareTo(new BigDecimal(quantity))!=0)differences.add(phase+" "+store.name()+" quantity");
            if(cost!=null && actualCost.setScale(6,java.math.RoundingMode.HALF_UP).compareTo(new BigDecimal(cost))!=0)
                differences.add(phase+" "+store.name()+" cost");
        }
        persist();
        Assert.assertEquals(data.read(control).get("stores"),controlBefore,"Transfer modified independent control item");
    }

    private void persist() throws Exception {
        Files.writeString(output.resolve("transfer-result.json"),new JSONObject(evidence).toString(2));
    }

    private static BigDecimal number(Object value){return new BigDecimal(value.toString());}
}
