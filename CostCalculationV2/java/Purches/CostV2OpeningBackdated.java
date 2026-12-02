package Purches;

import CostCalculationV2.CostOracle;
import Invoice.SalesWorkflow;
import StoreTest.CostV2OpeningVoucherWorkflow;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

/** Insert a dated opening receipt only after the owned purchase and sale already exist. */
final class CostV2OpeningBackdated {
    record Inserted(CostV2OpeningVoucherWorkflow.Document document, CostOracle.OpeningReference expected) {}
    private CostV2OpeningBackdated() {}

    static Inserted insert(WebDriver driver, CostV2OpeningVoucherWorkflow workflow, PurchaseTestData data,
            PurchaseTestData.Record item, SalesWorkflow sales, SalesWorkflow.Document sale, String policy,
            Path output, List<String> differences, CostV2OpeningPaired.Checkpoint checkpoint) throws Exception {
        var result=new LinkedHashMap<String,Object>();
        result.put("caseId", "COST-V2-OPEN-14");
        result.put("beforeItem", data.read(item)); result.put("beforeSale", sales.readOwned(sale));
        LocalDate date=LocalDate.now(ZoneId.of("Africa/Cairo")).minusDays(1);
        result.put("requestedOpeningDate",date.toString());
        // Creation order is purchase50@20, sale30@20, then opening100@10.
        // Its older document date does not put it before the already-created sale.
        var remaining=CostOracle.openingReference(policy.equals("LastPrice") ? CostOracle.Policy.LAST_PRICE
                : CostOracle.Policy.AVERAGE,new BigDecimal("20"),new BigDecimal("20"),
                new BigDecimal("100"),BigDecimal.TEN,BigDecimal.ZERO);
        var expected=new CostOracle.OpeningReference(remaining.quantity(),remaining.displayedUnitCost(),
                new BigDecimal("600"),remaining.inventoryValue());
        result.put("orderingRule","User r6: document creation time; existing sale COGS600 remains, new opening is appended");
        result.put("expected",Map.of("quantity",expected.quantity(),"unitCost",expected.displayedUnitCost(),
                "COGS",expected.saleCost(),"inventoryValue",expected.inventoryValue()));
        try {
            var document=workflow.create("100","10",date);
            result.put("opening",document.values());
            Assert.assertTrue(document.values().get("transactionDate").toString().startsWith(date.toString()),
                    "Native opening date must persist unchanged");
            checkpoint.read(item,"after-backdated-opening", "120",expected.displayedUnitCost().toPlainString());
            var observations=new ArrayList<Map<String,Object>>();
            try {
                new WebDriverWait(driver,Duration.ofSeconds(20)).until(d -> {
                    var historical=sales.readOwned(sale);
                    BigDecimal actual=cogs(historical);
                    observations.add(Map.of("at",Instant.now().toString(),"sale",historical,"COGS",actual));
                    return actual.setScale(2,java.math.RoundingMode.HALF_UP).compareTo(expected.saleCost())==0;
                });
            } catch(TimeoutException mismatch) {
                differences.add("Backdated opening changed earlier-created sale COGS600 contrary to creation-order oracle");
            }
            result.put("historicalSaleObservations",observations);
            result.put("status","Applied – dated opening inserted after existing purchase and sale; compare numerical evidence");
            return new Inserted(document,expected);
        } catch(Exception | AssertionError failure) {
            result.put("failureType",failure.getClass().getName());
            result.put("status","Blocked – classify native rejection or numerical failure from actual evidence");
            throw failure;
        } finally {
            result.put("afterItem",data.read(item)); result.put("afterSale",sales.readOwned(sale));
            Files.writeString(output.resolve("backdated-opening-insertion.json"),new JSONObject(result).toString(2));
        }
    }

    @SuppressWarnings("unchecked")
    private static BigDecimal cogs(Map<String,Object> sale) {
        var line=((List<Map<String,Object>>)sale.get("lines")).getFirst();
        return new BigDecimal(line.get("quantity").toString()).multiply(new BigDecimal(line.get("costPrice").toString()));
    }
}
