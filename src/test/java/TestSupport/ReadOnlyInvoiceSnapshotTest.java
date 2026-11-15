package TestSupport;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.*;

public final class ReadOnlyInvoiceSnapshotTest {
    private Map<String, Object> invoice() {
        var row = new HashMap<String, Object>();
        row.put("dealerId", "owned");
        row.put("isPosted", false);
        row.put("net", 100);
        row.put("transactionDate", "2026-01-01");
        row.put(
                "lines",
                new ArrayList<>(List.of(new HashMap<>(Map.of("itemId", "item", "quantity", 1)))));
        return row;
    }

    @Test
    public void refusesChangedAmountsLinesAndDatesAndDetachedRecords() {
        for (String field : List.of("net", "transactionDate", "lines", "dealerId", "isPosted")) {
            var guard = new ReadOnlyInvoiceSnapshot();
            var row = invoice();
            guard.verify("invoice", row, "owned");
            row.put(field, field.equals("isPosted") ? true : "changed");
            Assert.expectThrows(AssertionError.class, () -> guard.verify("invoice", row, "owned"));
        }
        Assert.expectThrows(
                AssertionError.class,
                () -> new ReadOnlyInvoiceSnapshot().verify("invoice", null, "owned"));
    }

    @Test
    public void keepsSnapshotsIndependentAndAcceptsEquivalentReads() {
        var guard = new ReadOnlyInvoiceSnapshot();
        var row = invoice();
        guard.verify("invoice", row, "owned");
        guard.verify("invoice", invoice(), "owned");
        ((Map<String, Object>) ((List<?>) row.get("lines")).getFirst()).put("quantity", 2);
        Assert.expectThrows(AssertionError.class, () -> guard.verify("invoice", row, "owned"));
    }
}
