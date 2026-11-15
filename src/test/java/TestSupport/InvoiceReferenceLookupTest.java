package TestSupport;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.*;

public final class InvoiceReferenceLookupTest {
    private Map<String, Object> values() {
        return new HashMap<>(
                Map.of(
                        "referenceNumber",
                        "FI-run-case-unique",
                        "dealerId",
                        "owned-dealer",
                        "storeId",
                        "owned-store",
                        "transactionType",
                        "Purch",
                        "net",
                        100,
                        "lines",
                        List.of(Map.of("itemId", "item", "quantity", 1))));
    }

    private Map<String, Object> stored(String id) {
        var stored = values();
        stored.put("id", id);
        stored.put("isPosted", false);
        stored.put("branchId", "owned-branch");
        return stored;
    }

    private Map<String, Object> attempt() {
        return new HashMap<>(
                Map.of("endpoint", "Purchases", "branchId", "owned-branch", "values", values()));
    }

    @Test
    public void wrongOwnershipAmountsAndReferenceAreNotAdopted() {
        var record = stored("one");
        record.put("net", 999);
        var matches =
                InvoiceReferenceLookup.find(
                        attempt(),
                        (url, query) ->
                                Map.of(
                                        "entity",
                                        Map.of(
                                                "pageData",
                                                List.of(Map.of("id", "one")),
                                                "totalRecords",
                                                1)),
                        id -> record,
                        row -> true,
                        row -> Assert.fail());
        Assert.assertEquals(matches.size(), 1);
        Assert.assertFalse(matches.getFirst().verified());
        record.put("net", 100);
        Assert.assertFalse(
                InvoiceReferenceLookup.find(
                                attempt(),
                                (url, query) ->
                                        Map.of(
                                                "entity",
                                                Map.of(
                                                        "pageData",
                                                        List.of(Map.of("id", "one")),
                                                        "totalRecords",
                                                        1)),
                                id -> record,
                                row -> false,
                                row -> Assert.fail())
                        .getFirst()
                        .verified());
        record.put("referenceNumber", "another-run");
        Assert.assertTrue(
                InvoiceReferenceLookup.find(
                                attempt(),
                                (url, query) ->
                                        Map.of(
                                                "entity",
                                                Map.of(
                                                        "pageData",
                                                        List.of(Map.of("id", "one")),
                                                        "totalRecords",
                                                        1)),
                                id -> record,
                                row -> true,
                                row -> Assert.fail())
                        .isEmpty());
    }

    @Test
    public void verifiedMatchIsRecordedBeforeALaterLookupFailure() {
        var journal = new ArrayList<Map<String, Object>>();
        Assert.expectThrows(
                IllegalStateException.class,
                () ->
                        InvoiceReferenceLookup.find(
                                attempt(),
                                (url, query) ->
                                        Map.of(
                                                "entity",
                                                Map.of(
                                                        "pageData",
                                                        List.of(
                                                                Map.of("id", "one"),
                                                                Map.of("id", "two")),
                                                        "totalRecords",
                                                        2)),
                                id -> {
                                    if (id.equals("two"))
                                        throw new IllegalStateException("network failed");
                                    return stored("one");
                                },
                                row -> true,
                                journal::add));
        Assert.assertEquals(journal.size(), 1);
        Assert.assertEquals(journal.getFirst().get("id"), "one");
    }

    @Test
    public void unverifiedIdsSurviveALaterLookupFailure() {
        var attempt = new HashMap<String, Object>(attempt());
        var foreign = stored("foreign");
        foreign.put("net", 999);
        Assert.expectThrows(
                IllegalStateException.class,
                () ->
                        InvoiceReferenceLookup.find(
                                attempt,
                                (url, query) ->
                                        Map.of(
                                                "entity",
                                                Map.of(
                                                        "pageData",
                                                        List.of(
                                                                Map.of("id", "foreign"),
                                                                Map.of("id", "unreadable")),
                                                        "totalRecords",
                                                        2)),
                                id -> {
                                    if (id.equals("unreadable"))
                                        throw new IllegalStateException("network");
                                    return foreign;
                                },
                                row -> true,
                                row -> Assert.fail()));
        Assert.assertEquals(attempt.get("unverifiedIds"), List.of("foreign", "unreadable"));
    }
}
