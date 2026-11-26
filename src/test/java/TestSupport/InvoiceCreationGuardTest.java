package TestSupport;

import org.openqa.selenium.TimeoutException;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class InvoiceCreationGuardTest {
    private final InvoiceCreationGuard guard =
            new InvoiceCreationGuard(
                    Clock.fixed(Instant.parse("2026-11-12T10:00:00Z"), ZoneOffset.UTC),
                    millis -> {});

    private Map<String, Object> attempt() {
        var row = new HashMap<String, Object>();
        row.put("endpoint", "Purchases");
        row.put("fixture", true);
        row.put("branchId", "owned-branch");
        row.put("name", "QA-owned");
        row.put("values", new HashMap<>(Map.of("referenceNumber", "FI-run-case-unique")));
        return row;
    }

    private Map<String, Object> invoice(String id) {
        return Map.of("id", id, "referenceNumber", "FI-run-case-unique");
    }

    @Test
    public void timeoutAdoptsOneInvoiceAfterPersistingIntentAndOnlySendsOnce() {
        var attempt = attempt();
        var creates = new AtomicInteger();
        var persisted = new ArrayList<String>();
        var journal = new ArrayList<Map<String, Object>>();
        var result =
                guard.create(
                        attempt,
                        () -> {
                            Assert.assertEquals(persisted, List.of("PREPARED"));
                            creates.incrementAndGet();
                            throw new TimeoutException("response lost");
                        },
                        () -> List.of(new InvoiceCreationGuard.Candidate(invoice("one"), true)),
                        journal::add,
                        () -> persisted.add(String.valueOf(attempt.get("creationStatus"))));
        Assert.assertEquals(creates.get(), 1);
        Assert.assertEquals(result.get("id"), "one");
        Assert.assertEquals(journal.size(), 1);
        Assert.assertEquals(attempt.get("reportTag"), "create-timeout-adopted");
        Assert.assertTrue(attempt.containsKey("requestStartedAt"));
        Assert.assertTrue(attempt.containsKey("requestDurationMs"));
        Assert.assertEquals(attempt.get("lookupOutcome"), "ADOPTED");
    }

    @Test
    public void zeroMatchesRetainsUnresolvedIntentWithoutAnotherCreate() {
        var attempt = attempt();
        var creates = new AtomicInteger();
        var lookups = new AtomicInteger();
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        guard.create(
                                attempt,
                                () -> {
                                    creates.incrementAndGet();
                                    throw new TimeoutException();
                                },
                                () -> {
                                    lookups.incrementAndGet();
                                    return List.of();
                                },
                                stored -> Assert.fail(),
                                () -> {}));
        Assert.assertEquals(creates.get(), 1);
        Assert.assertEquals(lookups.get(), 3);
        Assert.assertEquals(attempt.get("creationStatus"), "UNRESOLVED");
        Assert.assertEquals(attempt.get("lookupOutcome"), "NOT_FOUND_SETTLING");
    }

    @Test
    public void multipleMatchesAreJournaledAndFailWithoutRetry() {
        var attempt = attempt();
        var journal = new ArrayList<Map<String, Object>>();
        var creates = new AtomicInteger();
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        guard.create(
                                attempt,
                                () -> {
                                    creates.incrementAndGet();
                                    throw new TimeoutException();
                                },
                                () ->
                                        List.of(
                                                new InvoiceCreationGuard.Candidate(
                                                        invoice("one"), true),
                                                new InvoiceCreationGuard.Candidate(
                                                        invoice("two"), true)),
                                journal::add,
                                () -> {}));
        Assert.assertEquals(journal.size(), 2);
        Assert.assertEquals(creates.get(), 1);
        Assert.assertEquals(attempt.get("creationStatus"), "UNRESOLVED");
        Assert.assertEquals(attempt.get("lookupOutcome"), "AMBIGUOUS");
    }

    @Test
    public void lookupFailureStopsWithoutResendingAndRetainsIntent() {
        var attempt = attempt();
        var creates = new AtomicInteger();
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        guard.create(
                                attempt,
                                () -> {
                                    creates.incrementAndGet();
                                    throw new TimeoutException();
                                },
                                () -> {
                                    throw new IllegalStateException("network failure");
                                },
                                row -> Assert.fail(),
                                () -> {}));
        Assert.assertEquals(creates.get(), 1);
        Assert.assertEquals(attempt.get("creationStatus"), "UNRESOLVED");
        Assert.assertEquals(attempt.get("lookupOutcome"), "LOOKUP_ERROR");
    }

    @Test
    public void unverifiedReferenceIsNeverAdoptedOrJournaledForDeletion() {
        var attempt = attempt();
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        guard.create(
                                attempt,
                                () -> {
                                    throw new TimeoutException();
                                },
                                () ->
                                        List.of(
                                                new InvoiceCreationGuard.Candidate(
                                                        invoice("foreign"), false)),
                                row -> Assert.fail(),
                                () -> {}));
        Assert.assertEquals(attempt.get("lookupOutcome"), "OWNERSHIP_OR_VALUES_MISMATCH");
    }

    @Test
    public void recoveryResolvesAbsentOnlyAfterSettlementAndSuccessfulReferenceSearch() {
        var attempt = attempt();
        attempt.put("creationTimedOut", true);
        attempt.put("timeoutAt", "2026-11-12T09:58:00Z");
        var reads = new AtomicInteger();
        var result =
                guard.resolve(
                        attempt,
                        () -> {
                            reads.incrementAndGet();
                            return List.of();
                        },
                        row -> Assert.fail(),
                        () -> {},
                        false);
        Assert.assertTrue((Boolean) result.get("resolvedAbsent"));
        Assert.assertEquals(reads.get(), 3);
        Assert.assertEquals(attempt.get("lookupOutcome"), "RESOLVED_ABSENT");
        Assert.assertEquals(attempt.get("creationStatus"), "RESOLVED_ABSENT");
        Assert.assertTrue(attempt.containsKey("absenceConfirmedAt"));
    }

    @Test
    public void referencesAreUniqueAndOnlyInvoiceEndpointsAreManaged() {
        var a = new HashMap<String, Object>();
        var b = new HashMap<String, Object>();
        InvoiceCreationGuard.reference("Purchases", "run-owner", "case-1-seed", a);
        InvoiceCreationGuard.reference("Purchases", "run-owner", "case-1-seed", b);
        Assert.assertNotEquals(a.get("referenceNumber"), b.get("referenceNumber"));
        Assert.assertTrue(a.get("referenceNumber").toString().contains("run-owner-case-1"));
        InvoiceCreationGuard.reference("Items", "run", "case", a);
        Assert.assertFalse(InvoiceCreationGuard.invoice("Items"));
    }

    @Test
    public void httpTimeoutAlsoUsesReferenceLookupWithoutAnotherCreate() {
        var attempt = attempt();
        var creates = new AtomicInteger();
        var result =
                guard.create(
                        attempt,
                        () -> {
                            creates.incrementAndGet();
                            throw new FixtureApiFailure(504, "gateway timeout");
                        },
                        () -> List.of(new InvoiceCreationGuard.Candidate(invoice("one"), true)),
                        row -> {},
                        () -> {});
        Assert.assertEquals(creates.get(), 1);
        Assert.assertEquals(result.get("id"), "one");
        Assert.assertEquals(attempt.get("reportTag"), "create-timeout-adopted");
    }

    @Test
    public void adoptionTagRemainsVisibleInReportEvenWithoutAnActiveTestContext() throws Exception {
        var folder = java.nio.file.Files.createTempDirectory("invoice-report-contract-");
        java.nio.file.Files.createDirectories(folder.resolve("failure-review"));
        java.nio.file.Files.writeString(
                folder.resolve("failure-review/summary.html"), "<html><body></body></html>");
        java.nio.file.Files.writeString(folder.resolve("failure-review/summary.json"), "{}");
        java.nio.file.Files.writeString(
                folder.resolve("invoice-create-timeouts.jsonl"),
                new org.json.JSONObject()
                        .put("reference", "FI-owned")
                        .put("reportTag", "create-timeout-adopted")
                        .put("lookupOutcome", "ADOPTED")
                        .toString());
        InvoiceCreationGuard.report(folder);
        Assert.assertTrue(
                java.nio.file.Files.readString(folder.resolve("failure-review/summary.html"))
                        .contains("create-timeout-adopted"));
        Assert.assertEquals(
                new org.json.JSONObject(
                                java.nio.file.Files.readString(
                                        folder.resolve("failure-review/summary.json")))
                        .getJSONArray("invoiceCreateTimeouts")
                        .length(),
                1);
    }

    @Test
    public void ambiguousNonTimeoutErrorsAndMissingIdentityUseLookupWithoutResending() {
        for (String kind : List.of("http500", "network", "missingIdentity")) {
            var attempt = attempt();
            var calls = new AtomicInteger();
            var result =
                    guard.create(
                            attempt,
                            () -> {
                                calls.incrementAndGet();
                                if (kind.equals("http500"))
                                    throw new FixtureApiFailure(500, "lost commit result");
                                if (kind.equals("network"))
                                    throw new org.openqa.selenium.WebDriverException(
                                            "connection closed");
                                return Map.of();
                            },
                            () -> List.of(new InvoiceCreationGuard.Candidate(invoice("one"), true)),
                            row -> {},
                            () -> {});
            Assert.assertEquals(calls.get(), 1);
            Assert.assertEquals(result.get("id"), "one");
            Assert.assertEquals(attempt.get("creationStatus"), "ADOPTED");
            Assert.assertEquals(attempt.get("creationUncertain"), true);
            Assert.assertEquals(attempt.get("reportTag"), "create-error-adopted");
        }
    }

    @Test
    public void uncertainErrorsWithEmptyLookupKeepIntentAndNoSecondCreate() {
        var attempt = attempt();
        var calls = new AtomicInteger();
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        guard.create(
                                attempt,
                                () -> {
                                    calls.incrementAndGet();
                                    throw new FixtureApiFailure(0, "connection failed");
                                },
                                List::of,
                                row -> Assert.fail(),
                                () -> {}));
        Assert.assertEquals(calls.get(), 1);
        Assert.assertEquals(attempt.get("creationStatus"), "UNRESOLVED");
    }

    @Test
    public void unverifiedIdsPreventAbsenceResolutionAndNeverAuthorizeDeletion() {
        var attempt = attempt();
        attempt.put("timeoutAt", "2026-11-12T09:58:00Z");
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        guard.resolve(
                                attempt,
                                () ->
                                        List.of(
                                                new InvoiceCreationGuard.Candidate(
                                                        invoice("foreign"), false)),
                                row -> Assert.fail(),
                                () -> {},
                                false));
        Assert.assertEquals(attempt.get("unverifiedIds"), List.of("foreign"));
        Assert.expectThrows(
                AssertionError.class,
                () -> guard.resolve(attempt, List::of, row -> Assert.fail(), () -> {}, false));
        Assert.assertEquals(attempt.get("creationStatus"), "UNRESOLVED");
    }

    @Test
    public void recoveryBeforeSettlementOrOnLookupFailureStaysUnresolved() {
        var attempt = attempt();
        attempt.put("timeoutAt", "2026-11-12T09:59:59Z");
        Assert.expectThrows(
                AssertionError.class,
                () -> guard.resolve(attempt, List::of, row -> Assert.fail(), () -> {}, false));
        Assert.assertEquals(attempt.get("creationStatus"), "UNRESOLVED");
        attempt.put("timeoutAt", "2026-11-12T09:58:00Z");
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        guard.resolve(
                                attempt,
                                () -> {
                                    throw new IllegalStateException("read failed");
                                },
                                row -> Assert.fail(),
                                () -> {},
                                false));
        Assert.assertEquals(attempt.get("creationStatus"), "UNRESOLVED");
    }

    @Test
    public void absenceSettlementUsesTimeoutAtAndCannotBeAdvancedByOtherTimestamps() {
        var attempt = attempt();
        attempt.put("timeoutAt", "2026-11-12T09:59:59Z");
        attempt.put("uncertainAt", "2026-11-12T09:00:00Z");
        attempt.put("requestStartedAt", "2026-11-12T09:00:00Z");
        Assert.expectThrows(
                AssertionError.class,
                () -> guard.resolve(attempt, List::of, row -> Assert.fail(), () -> {}, false));
        Assert.assertEquals(attempt.get("creationStatus"), "UNRESOLVED");
        attempt.remove("timeoutAt");
        Assert.expectThrows(
                AssertionError.class,
                () -> guard.resolve(attempt, List::of, row -> Assert.fail(), () -> {}, false));
    }

    @Test
    public void uncertainHttpErrorSettlesFromFailureTimeOnlyDuringRecovery() {
        var attempt = attempt();
        attempt.put("creationTimedOut", false);
        attempt.put("creationUncertain", true);
        attempt.put("uncertainAt", "2026-11-12T09:59:59Z");
        Assert.expectThrows(
                AssertionError.class,
                () -> guard.resolve(attempt, List::of, row -> Assert.fail(), () -> {}, false));
        Assert.assertEquals(attempt.get("lookupOutcome"), "NOT_FOUND_SETTLING");
        attempt.put("uncertainAt", "2026-11-12T09:58:00Z");
        Assert.expectThrows(
                AssertionError.class,
                () -> guard.resolve(attempt, List::of, row -> Assert.fail(), () -> {}, true));
        Assert.assertEquals(attempt.get("lookupOutcome"), "NOT_FOUND_AFTER_SETTLEMENT");
        Assert.assertEquals(
                guard.resolve(attempt, List::of, row -> Assert.fail(), () -> {}, false),
                Map.of("resolvedAbsent", true));
    }

    @Test
    public void sharedPurchaseFiltersUseTheShortReferenceWithUniqueSuffixes() {
        var references = new HashSet<Object>();
        for (String group : List.of("payment-status", "document-type")) {
            for (int i = 0; i < 2; i++) {
                var values = new HashMap<String, Object>();
                InvoiceCreationGuard.reference(
                        "Purchases", "12345678-abc", "class-filter-" + group + "-seed-1", values);
                String reference = (String) values.get("referenceNumber");
                Assert.assertEquals(reference.length(), 46);
                Assert.assertTrue(reference.startsWith("FI-12345678-abc-case-1-seed-1-"));
                Assert.assertTrue(references.add(reference));
            }
        }
    }
}
