package TestSupport;

import java.util.*;
import java.util.function.Supplier;

/**
 * Class-owned browse records; creation, identity guards and recovery remain with the fixture owner.
 */
public final class ReadOnlyMasterFixtures {
    private static final Set<String> ENDPOINTS =
            Set.of(
                    "CarColors",
                    "CarTypes",
                    "TaxTypes",
                    "MediatorSystems",
                    "CastingTypes",
                    "CementTypes",
                    "MaxTemperatures",
                    "Cars",
                    "Drivers",
                    "Projects");
    private final BasicDataFixtures data;
    private final Map<String, BasicDataFixtures.Record> records = new LinkedHashMap<>();
    private final Map<String, Map<String, Object>> snapshots = new LinkedHashMap<>();
    private final long ownerThread = Thread.currentThread().threadId();

    ReadOnlyMasterFixtures(BasicDataFixtures data) {
        this.data = data;
    }

    public BasicDataFixtures.Record fixture(
            String key, String endpoint, Supplier<Map<String, Object>> values) {
        requireOwner();
        if (!ENDPOINTS.contains(endpoint))
            throw new IllegalArgumentException("Unreviewed master browse endpoint: " + endpoint);
        if (!Plugin_ERP.Util.FixtureSharingSettings.sharedMasterBrowse())
            return data.fixture(key, endpoint, values.get());
        String identity = endpoint + "/" + key;
        var record = records.get(identity);
        if (record == null) {
            record = data.fixture("browse-" + endpoint + "-" + key, endpoint, values.get());
            records.put(identity, record);
        }
        verify(identity, record);
        return record;
    }

    public void verify() {
        requireOwner();
        records.forEach(this::verify);
    }

    private void requireOwner() {
        if (ownerThread != Thread.currentThread().threadId())
            throw new IllegalStateException("Master browse fixtures cannot cross worker threads");
    }

    private void verify(String identity, BasicDataFixtures.Record record) {
        var stored = data.read(record);
        if (stored == null
                || !record.id().equals(stored.get("id"))
                || !record.name().equals(stored.get("arabicName")))
            throw new AssertionError("Master browse dataset identity changed: " + identity);
        var selected = new LinkedHashMap<String, Object>();
        selected.put("code", stored.get("code"));
        if (stored.get("code") == null)
            throw new AssertionError("Master browse dataset has no code: " + identity);
        record.values().keySet().forEach(key -> selected.put(key, stored.get(key)));
        var snapshot = new org.json.JSONObject(selected).toMap();
        var original = snapshots.putIfAbsent(identity, snapshot);
        if (original != null && !original.equals(snapshot))
            throw new AssertionError("Master browse dataset values changed: " + identity);
    }
}
