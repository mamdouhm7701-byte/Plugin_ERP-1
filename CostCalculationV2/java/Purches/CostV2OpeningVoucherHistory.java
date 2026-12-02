package Purches;

import CostCalculationV2.CostOracle;
import Invoice.SalesWorkflow;
import StoreTest.CostV2OpeningVoucherWorkflow;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.support.ui.WebDriverWait;

/** One owned baseline, restored between the three distinct supplemental historical checks. */
final class CostV2OpeningVoucherHistory {
    @FunctionalInterface interface Checkpoint {
        void check(String phase, CostOracle.OpeningReference expected) throws Exception;
    }
    @FunctionalInterface private interface Action {
        CostV2OpeningVoucherWorkflow.Change run() throws Exception;
    }

    private final PurchaseTestData data;
    private final PurchaseTestData.Record item, store;
    private final SalesWorkflow sales;
    private final SalesWorkflow.Document sale;
    private final CostV2OpeningVoucherWorkflow opening;
    private final CostV2OpeningVoucherWorkflow.Document document;
    private final CostOracle.Policy policy;
    private final Path output;
    private final List<String> differences;
    private final List<Map<String, Object>> operations;
    private final Checkpoint checkpoint;

    CostV2OpeningVoucherHistory(PurchaseTestData data, PurchaseTestData.Record item, PurchaseTestData.Record store,
            SalesWorkflow sales, SalesWorkflow.Document sale, CostV2OpeningVoucherWorkflow opening,
            CostV2OpeningVoucherWorkflow.Document document, String policy, Path output,
            List<String> differences, List<Map<String, Object>> operations, Checkpoint checkpoint) {
        this.data=data; this.item=item; this.store=store; this.sales=sales; this.sale=sale;
        this.opening=opening; this.document=document; this.output=output;
        this.policy=policy.equals("LastPrice")?CostOracle.Policy.LAST_PRICE:CostOracle.Policy.AVERAGE;
        this.differences=differences; this.operations=operations; this.checkpoint=checkpoint;
    }

    CostOracle.OpeningReference execute() throws Exception {
        if (apply("COST-V2-OPEN-08", "quantity120", reference("120", "10"),
                () -> opening.edit(document, "quantity", "120"))) {
            if (!apply("COST-V2-OPEN-08", "restore-quantity100", reference("100", "10"),
                    () -> opening.edit(document, "quantity", "100"))) {
                blockedTail("Original opening quantity100 could not be restored"); return reference("120", "10");
            }
        }
        if (apply("COST-V2-OPEN-09", "cost15", reference("100", "15"),
                () -> opening.edit(document, "cost", "15"))) {
            if (!apply("COST-V2-OPEN-09", "restore-cost10", reference("100", "10"),
                    () -> opening.edit(document, "cost", "10"))) {
                blockedTail("Original opening cost10 could not be restored"); return reference("100", "15");
            }
        }
        boolean deleted = apply("COST-V2-OPEN-10", "delete-opening", reference("0", "10"), () -> opening.delete(document));
        return reference(deleted ? "0" : "100", "10");
    }

    private CostOracle.OpeningReference reference(String openingQuantity, String openingCost) {
        return CostOracle.openingReference(policy, new BigDecimal(openingQuantity), new BigDecimal(openingCost),
                new BigDecimal("50"), new BigDecimal("20"), new BigDecimal("30"));
    }

    private boolean apply(String caseId, String phase, CostOracle.OpeningReference expected, Action action) throws Exception {
        var before = state();
        var change = action.run();
        var result = new LinkedHashMap<String, Object>();
        result.put("caseId", caseId); result.put("phase", phase); result.put("nativeStatus", change.status());
        result.put("evidenceFile", change.evidenceFile()); result.put("before", before);
        result.put("expectedQuantity", expected.quantity()); result.put("expectedUnitCost", expected.displayedUnitCost());
        result.put("expectedCOGS", expected.saleCost()); result.put("expectedValue", expected.inventoryValue());
        operations.add(result);
        boolean applied = change.status().startsWith("Applied");
        if (applied) {
            checkpoint.check("after-history-" + phase, expected);
            try {
                new WebDriverWait(Plugin_ERP.Drivers.WebDriverFactory.getDriver(), Duration.ofSeconds(20))
                        .until(d -> saleCost().setScale(2, java.math.RoundingMode.HALF_UP).compareTo(expected.saleCost()) == 0);
            } catch (TimeoutException stillDifferent) { /* final independent comparison below */ }
        }
        var after = state();
        result.put("after", after);
        result.put("actualCOGS", saleCost());
        if (applied) {
            if (saleCost().setScale(2, java.math.RoundingMode.HALF_UP).compareTo(expected.saleCost()) != 0)
                differences.add(caseId + "/" + phase + ": historical sale COGS differs from independent replay");
            result.put("verification", "Independent numerical checkpoints recorded; see all differences");
        } else {
            boolean atomic = before.equals(after);
            result.put("atomicRejection", atomic);
            result.put("verification", "Blocked – native edit/delete support unqualified; unchanged values checked");
            if (!atomic) differences.add(caseId + "/" + phase + ": unconfirmed operation mutated functional state");
        }
        Files.writeString(output.resolve("historical-operations.json"), new org.json.JSONArray(operations).toString(2));
        if (!applied && !before.equals(after))
            throw new IllegalStateException("Unconfirmed opening operation mutated functional state; dependent checks stopped");
        return applied;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> state() {
        var stored = data.read(item);
        var stock = ((List<Map<String, Object>>) stored.get("stores")).stream()
                .filter(row -> store.id().equals(row.get("storeId"))).findFirst().orElseThrow();
        var result = new LinkedHashMap<String, Object>();
        result.put("stock", stock);
        result.put("saleLines", sales.readOwned(sale).get("lines"));
        result.put("opening", opening.read(document));
        return result;
    }

    private BigDecimal saleCost() {
        var line = (Map<?, ?>) ((List<?>) sales.readOwned(sale).get("lines")).getFirst();
        return new BigDecimal(line.get("quantity").toString()).multiply(new BigDecimal(line.get("costPrice").toString()));
    }

    private void blockedTail(String reason) {
        operations.add(Map.of("status", "Blocked", "reason", reason, "remainingCaseIds", List.of("COST-V2-OPEN-09", "COST-V2-OPEN-10")));
    }
}
