package Purches;

import StoreTest.CostV2OpeningVoucherWorkflow;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.json.JSONObject;
import org.testng.Assert;

/** Independent receipt against an existing owned master opening; no duplicated item setup. */
final class CostV2OpeningCombination {
    private CostV2OpeningCombination() {}

    @SuppressWarnings("unchecked")
    static CostV2OpeningVoucherWorkflow.Document save(CostV2OpeningVoucherWorkflow workflow,
            PurchaseTestData data, PurchaseTestData.Record item, PurchaseTestData.Record control,
            Path output) throws Exception {
        var before = state(data, item, control);
        var evidence = new LinkedHashMap<String, Object>();
        evidence.put("caseId", "COST-V2-OPEN-11");
        evidence.put("before", before);
        evidence.put("independentSource", "Item Master 100 @ 10 plus separate opening receipt 50 @ 20");
        try {
            var document = workflow.create("50", "20", LocalDate.now(ZoneId.of("Africa/Cairo")));
            evidence.put("voucher", document.values());
            var lines = (List<Map<String, Object>>) document.values().get("lines");
            Assert.assertEquals(new java.math.BigDecimal(lines.getFirst().get("quantity").toString()).compareTo(
                    new java.math.BigDecimal("50")), 0);
            Assert.assertEquals(new java.math.BigDecimal(lines.getFirst().get("costPrice").toString()).compareTo(
                    new java.math.BigDecimal("20")), 0);
            evidence.put("status", "Saved independent source; numerical reconciliation follows in lifecycle");
            return document;
        } catch (Exception | AssertionError failure) {
            evidence.put("failureType", failure.getClass().getName());
            evidence.put("status", "Blocked – save/rejection requires classification; not a passed prohibition");
            throw failure;
        } finally {
            var after = state(data, item, control);
            evidence.put("after", after);
            evidence.put("unchangedFunctionalState", before.equals(after));
            Files.writeString(output.resolve("combined-opening-source.json"), new JSONObject(evidence).toString(2));
        }
    }

    private static Map<String, Object> state(PurchaseTestData data, PurchaseTestData.Record item,
            PurchaseTestData.Record control) {
        var stored = data.read(item);
        Assert.assertTrue(data.owns(item, stored), "Combined opening item ownership required");
        return Map.of("itemStores", stored.get("stores"), "controlStores", data.read(control).get("stores"));
    }
}
