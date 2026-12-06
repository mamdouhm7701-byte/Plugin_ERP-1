package Purches;

import static Purches.PurchaseFixtureEndpoints.*;
import static Purches.PurchaseTestData.fields;

import Purches.PurchaseTestData.Record;
import java.util.*;
import org.openqa.selenium.WebDriver;

/** Owns uncertain-write reconciliation while preserving the fixture owner's journals. */
final class PurchasePendingRecovery {
    private static final String BRANCH_STORE_LINK = "PurchaseBranchStoreMembership";
    private final PurchaseTestData data;
    private final WebDriver driver;
    private final List<Record> created;
    private final List<Map<String, Object>> uncertainDocuments;
    private final Object sessionBranchId;

    PurchasePendingRecovery(
            PurchaseTestData data,
            WebDriver driver,
            List<Record> created,
            List<Map<String, Object>> uncertainDocuments,
            Object sessionBranchId) {
        this.data = data;
        this.driver = driver;
        this.created = created;
        this.uncertainDocuments = uncertainDocuments;
        this.sessionBranchId = sessionBranchId;
    }

    void recoverAttemptedItems(List<Map<String, Object>> attempts) {
        TestSupport.PartialItemRecovery.recover(
                attempts,
                new TestSupport.PartialItemRecovery.Access<Record>(
                        data.prefix,
                        created,
                        (url, query) -> data.call("get", url, query),
                        Record::new,
                        data::read,
                        record -> {
                            created.add(record);
                            data.journal();
                        }));
    }

    void trackCreatedInvoice(String endpoint, Object id, String name, Map<String, Object> values) {
        boolean alreadyRecorded =
                created.stream()
                        .anyMatch(
                                record ->
                                        endpoint.equals(record.endpoint())
                                                && id.equals(record.id()));
        if (!alreadyRecorded) data.track(endpoint, id, name, values);
    }

    List<TestSupport.InvoiceCreationGuard.Candidate> findInvoiceByReference(
            Map<String, Object> attempt) {
        String endpoint = (String) attempt.get("endpoint");
        String name = (String) attempt.get("name");
        var expected = (Map<String, Object>) attempt.get("values");
        try {
            Object timing =
                    Plugin_ERP.Util.VueComponentAccess.execute(
                            driver,
                            "return window.__invoiceCreateTimings?.[arguments[0]] ||"
                                    + " {available:false};",
                            expected.get("referenceNumber"));
            if (timing != null) attempt.put("browserTiming", timing);
        } catch (RuntimeException timingUnavailable) {
            attempt.put("browserTiming", Map.of("available", false));
        }
        return TestSupport.InvoiceReferenceLookup.find(
                attempt,
                (url, query) -> data.call("get", url, query),
                id -> data.read(new Record(endpoint, id, name, expected)),
                stored -> data.owns(new Record(endpoint, stored.get("id"), name, expected), stored),
                stored -> trackCreatedInvoice(endpoint, stored.get("id"), name, stored));
    }

    Map<String, Object> resolveInvoiceAttempt(Map<String, Object> attempt) {
        return new TestSupport.InvoiceCreationGuard()
                .resolve(
                        attempt,
                        () -> findInvoiceByReference(attempt),
                        stored ->
                                trackCreatedInvoice(
                                        (String) attempt.get("endpoint"),
                                        stored.get("id"),
                                        (String) attempt.get("name"),
                                        stored),
                        data::journalAttempts,
                        false);
    }

    @SuppressWarnings("unchecked")
    void recoverFixtureAttempt(Map<String, Object> attempt) {
        String endpoint = (String) attempt.get("endpoint"), name = (String) attempt.get("name");
        Map<String, Object> values = (Map<String, Object>) attempt.get("values");
        var recovered =
                TestSupport.FixtureMasterRecovery.find(
                        attempt,
                        new TestSupport.FixtureMasterRecovery.Access<Record>(
                                data.prefix,
                                MASTERS,
                                sessionBranchId,
                                (url, query) -> data.call("get", url, query),
                                Record::new,
                                data::read,
                                data::owns,
                                true));
        if (recovered.isPresent()) {
            Record found = recovered.orElseThrow();
            data.track(endpoint, found.id(), name, values);
            if (endpoint.equals("Stores")) {
                Record link =
                        new Record(
                                BRANCH_STORE_LINK,
                                found.id(),
                                name,
                                fields("branchId", sessionBranchId, "storeId", found.id()));
                if (data.branchStores()
                        .containsStore(data.branchStores().branchFor(link), found.id()))
                    data.track(BRANCH_STORE_LINK, found.id(), name, link.values());
            }
        }
        uncertainDocuments.remove(attempt);
        data.journalAttempts();
    }

    void recoverUncertainDocuments() {
        var movements =
                new PurchaseMovementRecovery(
                        data, created, (url, values) -> data.call("get", url, values));
        for (var attempt : new ArrayList<>(uncertainDocuments)) {
            if (Boolean.TRUE.equals(attempt.get("factory"))) {
                recoverFixtureAttempt(attempt);
                continue;
            }
            if (TestSupport.InvoiceCreationGuard.manages(attempt)) resolveInvoiceAttempt(attempt);
            else movements.recover(attempt);
            uncertainDocuments.remove(attempt);
            data.journalAttempts();
        }
    }

    void deleteRecord(Record record) {
        if (record.endpoint().equals(BRANCH_STORE_LINK)
                && data.read(
                                new Record(
                                        "Stores",
                                        record.values().get("storeId"),
                                        record.name(),
                                        fields()))
                        == null) {
            // The owned store may already be gone; remove only its journaled membership ID.
            data.branchStores().changeBranchStore(record, false);
            return;
        }
        TestSupport.FixtureRecordDeletion.delete(
                record,
                data::read,
                data::owns,
                owned -> {
                    if (owned.endpoint().equals(BRANCH_STORE_LINK))
                        data.branchStores().changeBranchStore(owned, false);
                    else data.call("delete", owned.endpoint(), fields("id", owned.id()));
                });
    }
}
