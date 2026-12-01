package Purches;

import CostCalculationV2.CostOracle;
import Invoice.SalesWorkflow;
import StoreTest.CostV2OpeningVoucherWorkflow;
import TestSupport.WorkflowEntity;
import Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;

/** Same-warehouse paired comparison; borrows the already saved native master opening. */
final class CostV2OpeningPaired implements AutoCloseable {
    @FunctionalInterface interface Checkpoint {
        void read(PurchaseTestData.Record item, String phase, String quantity, String cost) throws Exception;
    }
    @FunctionalInterface interface Valuation {
        void read(PurchaseTestData.Record item, CostOracle.OpeningReference expected, Path output,
                Map<String, Object> result) throws Exception;
    }
    private final WebDriver driver;
    private final PurchaseTestData data;
    private final PurchaseTestData.Record master, store;
    private final Path output;
    private final List<String> differences;
    private final List<SalesWorkflow> sales = new ArrayList<>();
    private CostV2OpeningVoucherWorkflow voucher;

    CostV2OpeningPaired(WebDriver driver, PurchaseTestData data, PurchaseTestData.Record master,
            PurchaseTestData.Record store, Path output, List<String> differences) {
        this.driver=driver; this.data=data; this.master=master; this.store=store;
        this.output=output; this.differences=differences;
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> execute(String policy, Checkpoint checkpoint, Valuation valuation) throws Exception {
        var result = new LinkedHashMap<String, Object>();
        var records = new ArrayList<Map<String, Object>>();
        result.put("caseId", "COST-V2-OPEN-15"); result.put("movements", records);
        result.put("temporalRule", "User confirmed master opening is tenant-level item initialization, unaffected by date; voucher is saved before equal-dated subsequent transactions");
        var masterValues=data.read(master);
        var recipe=new PurchaseFixtureDefinitions(data).itemValues();
        for (var key : new ArrayList<>(recipe.keySet()))
            if (!Set.of("stores", "mainUnitBarcode").contains(key) && masterValues.containsKey(key))
                recipe.put(key, masterValues.get(key));
        ((List<Map<String, Object>>) recipe.get("stores")).forEach(row -> {
            row.put("openingBalance", 0); row.put("costPrice", 0);
        });
        var twin=data.fixture("paired-v", "Items", recipe);
        result.put("masterBefore", masterValues); result.put("voucherItemBefore", data.read(twin));
        var masterBefore=stores(master);
        var agent=data.agent();
        voucher=new CostV2OpeningVoucherWorkflow(driver, entity(twin), entity(store), entity(agent), output);
        checkpoint.read(twin, "paired-voucher-before-opening", "0", "0");
        var opened=voucher.create("100", "10", LocalDate.now(ZoneId.of("Africa/Cairo")));
        result.put("openingVoucher", opened.values());
        checkpoint.read(twin, "paired-voucher-after-opening", "100", "10");
        Assert.assertEquals(stores(master), masterBefore, "Twin opening must not change master item");
        var expected=CostOracle.openingReference(policy.equals("LastPrice") ? CostOracle.Policy.LAST_PRICE
                : CostOracle.Policy.AVERAGE, new BigDecimal("100"), BigDecimal.TEN,
                new BigDecimal("50"), new BigDecimal("20"), new BigDecimal("30"));
        result.put("expected", Map.of("quantity", expected.quantity(), "unitCost", expected.displayedUnitCost(),
                "COGS", expected.saleCost(), "inventoryValue", expected.inventoryValue()));
        try {
            for (var item : List.of(master, twin)) {
                String path=item==master ? "master" : "voucher";
                var other=item==master ? twin : master;
                var unchanged=stores(other);
                checkpoint.read(item, "paired-"+path+"-before-purchase", "100", "10");
                Path transactionOutput=output.resolve("paired-"+path+"-transactions"); Files.createDirectories(transactionOutput);
                var purchase=new CostV2PurchaseLifecycle().openingFollowUp(new PurchaseModulePage(driver),
                        data, item, item.name()+"-paired-purchase", transactionOutput);
                var movement=new LinkedHashMap<String, Object>(); records.add(movement);
                movement.put("path", path); movement.put("purchase", data.read(purchase));
                checkpoint.read(item, "paired-"+path+"-after-purchase", "150", expected.displayedUnitCost().toPlainString());
                Assert.assertEquals(stores(other), unchanged, "Purchase changed the other paired item");
                checkpoint.read(item, "paired-"+path+"-before-sale", "150", expected.displayedUnitCost().toPlainString());
                var workflow=new SalesWorkflow(driver, entity(item), entity(store), entity(data.customer()),
                        entity(data.agent(false)), "COST_V2_TEST-");
                sales.add(workflow);
                var sold=workflow.sell("30"); var stored=workflow.readOwned(sold);
                movement.put("sale", stored);
                var line=((List<Map<String, Object>>)stored.get("lines")).getFirst();
                var cogs=new BigDecimal(line.get("costPrice").toString()).multiply(new BigDecimal("30"));
                movement.put("actualCOGS", cogs);
                if(cogs.setScale(2, java.math.RoundingMode.HALF_UP).compareTo(expected.saleCost())!=0)
                    differences.add("Paired "+path+" sale COGS differs from independent oracle");
                checkpoint.read(item, "paired-"+path+"-after-sale", "120", expected.displayedUnitCost().toPlainString());
                Assert.assertEquals(stores(other), unchanged, "Sale changed the other paired item");
                movement.put("finalStores", stores(item));
                Files.writeString(output.resolve("paired-opening-comparison.json"), new JSONObject(result).toString(2));
            }
            for(var item:List.of(master,twin)) {
                var report=new LinkedHashMap<String,Object>();
                String path=item==master ? "master" : "voucher";
                Path reportPath=output.resolve("paired-"+path+"-valuation"); Files.createDirectories(reportPath);
                result.put(path+"Valuation", report);
                try { valuation.read(item, expected, reportPath, report); }
                catch (Exception | AssertionError failure) {
                    report.put("failureType", failure.getClass().getName());
                    differences.add("Paired "+path+" valuation assertion failed; inspect saved report evidence");
                }
            }
            result.put("status", "Blocked – remaining configuration coverage unqualified");
            return result;
        } finally {
            Files.writeString(output.resolve("paired-opening-comparison.json"), new JSONObject(result).toString(2));
        }
    }

    private Object stores(PurchaseTestData.Record item) {
        var values=data.read(item);
        Assert.assertTrue(data.owns(item, values), "Paired item ownership required");
        return values.get("stores");
    }
    private static WorkflowEntity entity(PurchaseTestData.Record record) {
        return new WorkflowEntity(record.id(), record.name());
    }
    @Override public void close() throws Exception {
        Throwable failure=null;
        for(var workflow:sales) try { workflow.close(); }
        catch(Throwable problem) { if(failure==null)failure=problem; }
        if(failure!=null)throw new IllegalStateException("Paired sales cleanup incomplete; preserve voucher and parent dependencies",failure);
        if(voucher!=null)voucher.close();
    }
}
