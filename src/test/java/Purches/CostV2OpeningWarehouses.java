package Purches;

import CostCalculationV2.CostOracle;
import StoreTest.CostV2OpeningVoucherWorkflow;
import TestSupport.WorkflowEntity;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;

/** Secondary owned warehouse opening; main-warehouse purchase/sale must leave this balance intact. */
final class CostV2OpeningWarehouses implements AutoCloseable {
    @FunctionalInterface interface Checkpoint {
        void read(PurchaseTestData.Record item,PurchaseTestData.Record store,String phase,String quantity,String cost) throws Exception;
    }
    @FunctionalInterface interface Valuation {
        void read(PurchaseTestData.Record item,PurchaseTestData.Record store,CostOracle.OpeningReference expected,
                Path output,Map<String,Object> result) throws Exception;
    }
    private final WebDriver driver;
    private final PurchaseTestData data;
    private final PurchaseTestData.Record item,primary,secondary;
    private final Path output;
    private CostV2OpeningVoucherWorkflow voucher;

    CostV2OpeningWarehouses(WebDriver driver,PurchaseTestData data,PurchaseTestData.Record item,
            PurchaseTestData.Record primary,PurchaseTestData.Record secondary,Path output) {
        this.driver=driver;this.data=data;this.item=item;this.primary=primary;this.secondary=secondary;this.output=output;
    }

    Map<String,Object> initialize(boolean receiving,Checkpoint checkpoint) throws Exception {
        var result=new LinkedHashMap<String,Object>();
        result.put("caseId","COST-V2-OPEN-12");result.put("before",data.read(item));
        try {
            if(receiving) {
                checkpoint.read(item,secondary,"before-secondary-opening","0","0");
                var agent=data.agent();
                Path receiptOutput=output.resolve("secondary-opening");Files.createDirectories(receiptOutput);
                voucher=new CostV2OpeningVoucherWorkflow(driver,new WorkflowEntity(item.id(),item.name()),
                        new WorkflowEntity(secondary.id(),secondary.name()),new WorkflowEntity(agent.id(),agent.name()),receiptOutput);
                var document=voucher.create("50","20",LocalDate.now(ZoneId.of("Africa/Cairo")));
                result.put("openingVoucher",document.values());
            }
            checkpoint.read(item,secondary,"after-secondary-opening","50","20");
            result.put("status","Secondary opening checkpoints recorded; unchanged checks follow every main-store movement");
            return result;
        } finally {
            var after=data.read(item);result.put("after",after);
            Files.writeString(output.resolve("opening-secondary-warehouse.json"),new JSONObject(result).toString(2));
            org.testng.Assert.assertEquals(primaryStock(after),primaryStock((Map<String,Object>)result.get("before")),"Secondary opening changed primary warehouse");
        }
    }

    void valuation(String policy,Valuation valuation,List<String> differences,Map<String,Object> result) throws Exception {
        var reference=CostOracle.openingReference(policy.equals("LastPrice")?CostOracle.Policy.LAST_PRICE:CostOracle.Policy.AVERAGE,
                new BigDecimal("50"),new BigDecimal("20"),BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO);
        Path reportPath=output.resolve("secondary-valuation");Files.createDirectories(reportPath);
        var report=new LinkedHashMap<String,Object>();result.put("secondaryValuation",report);
        try {valuation.read(item,secondary,reference,reportPath,report);}
        catch(Exception | AssertionError failure) {
            report.put("failureType",failure.getClass().getName());
            differences.add("Secondary warehouse valuation assertion failed; inspect its exact store filter evidence");
        }
    }

    @SuppressWarnings("unchecked")
    private Object primaryStock(Map<String,Object> values) {
        return ((List<Map<String,Object>>)values.get("stores")).stream().filter(r -> primary.id().equals(r.get("storeId"))).findFirst().orElseThrow();
    }
    @Override public void close() throws Exception {if(voucher!=null)voucher.close();}
}
