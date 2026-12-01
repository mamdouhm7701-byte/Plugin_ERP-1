package Purches;

import Plugin_ERP.Drivers.WebDriverFactory;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

/** Shared opening assertions; preserves failed readbacks and selects the exact supplied warehouse. */
final class CostV2OpeningCheckpoints {
    private final PurchaseTestData.Record control;
    private final List<String> checkpointDifferences;
    CostV2OpeningCheckpoints(PurchaseTestData.Record control,List<String> differences) {
        this.control=control;this.checkpointDifferences=differences;
    }
    @SuppressWarnings("unchecked")
    Map<String, Object> snapshot(PurchaseTestData data, PurchaseTestData.Record item,
            PurchaseTestData.Record store, String phase, String quantity, String cost,
            Path output, List<Map<String, Object>> steps) throws Exception {
        var quantityObservations=new ArrayList<Map<String,Object>>();
        try {
            new WebDriverWait(WebDriverFactory.getDriver(), Duration.ofSeconds(45)).until(d -> {
                var state=data.read(item);
                Assert.assertTrue(data.owns(item,state), "Opening checkpoint item ownership required");
                var row=((List<Map<String,Object>>)state.get("stores")).stream()
                        .filter(value -> store.id().equals(value.get("storeId"))).findFirst().orElseThrow();
                quantityObservations.add(Map.of("at",java.time.Instant.now().toString(),"stock",row));
                return new BigDecimal(row.get("currentBalance").toString()).compareTo(new BigDecimal(quantity))==0;
            });
        } finally {
            Files.writeString(output.resolve(phase+"-stock-observations.json"),new org.json.JSONArray(quantityObservations).toString(2));
        }
        var stored = data.read(item);
        var stock = ((List<Map<String, Object>>) stored.get("stores")).stream()
                .filter(row -> store.id().equals(row.get("storeId"))).findFirst().orElseThrow();
        if (cost != null && phase.startsWith("after-") && !unitMatches(stock.get("costPrice"), cost)) {
            var observations = new ArrayList<Map<String, Object>>();
            try {
                new WebDriverWait(WebDriverFactory.getDriver(), Duration.ofSeconds(20)).until(d -> {
                    var state = data.read(item);
                    var row = ((List<Map<String, Object>>) state.get("stores")).stream()
                            .filter(value -> store.id().equals(value.get("storeId"))).findFirst().orElseThrow();
                    observations.add(Map.of("at", java.time.Instant.now().toString(), "stock", row));
                    return unitMatches(row.get("costPrice"), cost);
                });
            } catch (TimeoutException stillDifferent) { /* retain every observed difference below */ }
            Files.writeString(output.resolve(phase + "-cost-observations.json"), new org.json.JSONArray(observations).toString(2));
            stored = data.read(item);
            stock = ((List<Map<String, Object>>) stored.get("stores")).stream()
                    .filter(row -> store.id().equals(row.get("storeId"))).findFirst().orElseThrow();
        }
        Assert.assertEquals(new BigDecimal(stock.get("currentBalance").toString()).compareTo(new BigDecimal(quantity)), 0);
        var step = new LinkedHashMap<String, Object>();
        step.put("observedAt", java.time.Instant.now().toString());
        step.put("phase", phase); step.put("expectedQuantity", quantity);
        step.put("expectedCost", cost); step.put("actualStock", stock);
        step.put("actualDerivedInventoryValue",new BigDecimal(stock.get("currentBalance").toString()).multiply(new BigDecimal(stock.get("costPrice").toString())));
        if(cost!=null)step.put("expectedDerivedInventoryValue",new BigDecimal(quantity).multiply(new BigDecimal(cost)));
        step.put("valuationBasis","Derived quantity × unit cost; printed report verified separately");
        if (control != null) {
            var unchanged = data.read(control);
            var controlStock = ((List<Map<String, Object>>) unchanged.get("stores")).stream()
                    .filter(row -> store.id().equals(row.get("storeId"))).findFirst().orElseThrow();
            step.put("unaffectedItem", controlStock);
            Assert.assertEquals(new BigDecimal(controlStock.get("currentBalance").toString()).compareTo(BigDecimal.ZERO), 0);
            Assert.assertEquals(new BigDecimal(controlStock.get("costPrice").toString()).compareTo(new BigDecimal("7")), 0);
        }
        steps.add(step);
        Files.writeString(output.resolve(phase + ".json"), new JSONObject(stored).toString(2));
        if (cost != null && !unitMatches(stock.get("costPrice"), cost))
            checkpointDifferences.add(phase + ": expected unit cost " + cost + ", actual " + stock.get("costPrice"));
        return stock;
    }

    private static boolean unitMatches(Object actual, String expected) {
        return new BigDecimal(actual.toString()).setScale(6, java.math.RoundingMode.HALF_UP)
                .compareTo(new BigDecimal(expected)) == 0;
    }

}
