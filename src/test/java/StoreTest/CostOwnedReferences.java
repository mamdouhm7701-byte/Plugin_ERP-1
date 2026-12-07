package StoreTest;

import TestSupport.WorkflowEntity;
import java.nio.file.*;
import java.util.*;
import java.util.function.Function;
import org.json.*;

/** Durable references to purchase-owned masters; never adds them to warehouse cleanup. */
final class CostOwnedReferences {
    private final Path root, file;
    private final String origin;
    private final Object branch;

    CostOwnedReferences(Path root, String suffix, String origin, Object branch) {
        this.root = root;
        this.origin = origin;
        this.branch = branch;
        file = root.resolve("store-borrowed-references").resolve(suffix + ".json");
    }

    void bind(
            WorkflowEntity item,
            WorkflowEntity store,
            Function<StoreTestData.Record, Map<String, Object>> read) {
        if (Files.exists(file))
            throw new IllegalStateException("Borrowed references already bound");
        var matches = new ArrayList<Map<String, Object>>();
        try (var files = Files.newDirectoryStream(root.resolve("purchase-fixtures"), "*.json")) {
            for (Path owner : files) {
                if (!owner.getFileName().toString().matches("[a-f0-9]{8}-[a-f0-9]{3}\\.json"))
                    continue;
                var rows = new JSONArray(TestSupport.FixtureJournals.read(owner)).toList();
                var refs = new ArrayList<Map<String, Object>>();
                for (var pair : List.of(Map.entry("Items", item), Map.entry("Stores", store))) {
                    var found =
                            rows.stream()
                                    .filter(
                                            v ->
                                                    v instanceof Map<?, ?> r
                                                            && pair.getKey()
                                                                    .equals(r.get("endpoint"))
                                                            && pair.getValue()
                                                                    .id()
                                                                    .equals(r.get("id"))
                                                            && pair.getValue()
                                                                    .name()
                                                                    .equals(r.get("name")))
                                    .toList();
                    if (found.size() != 1) break;
                    refs.add(new LinkedHashMap<>((Map<String, Object>) found.getFirst()));
                }
                if (refs.size() == 2)
                    matches.add(
                            Map.of("owner", owner.getFileName().toString(), "references", refs));
            }
            if (matches.size() != 1)
                throw new AssertionError("Unique original purchase owner required");
            verify(matches.getFirst(), read);
            TestSupport.FixtureJournals.write(file, List.of(matches.getFirst()));
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot prove borrowed ownership", e);
        }
    }

    List<StoreTestData.Record> verified(Function<StoreTestData.Record, Map<String, Object>> read) {
        if (!Files.exists(file)) return List.of();
        try {
            var entries = new JSONArray(TestSupport.FixtureJournals.read(file)).toList();
            if (entries.size() != 1) throw new AssertionError("Invalid borrowed ownership journal");
            return verify((Map<String, Object>) entries.getFirst(), read);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot read borrowed ownership", e);
        }
    }

    boolean ownsManufacturing(
            StoreTestData.Record record,
            Map<String, Object> stored,
            Function<StoreTestData.Record, Map<String, Object>> read) {
        var references = verified(read);
        if (!record.endpoint().equals("ManufacturingOrders")
                || !record.name().startsWith("COST_V2_TEST-")
                || stored == null
                || !Objects.equals(record.id(), stored.get("id"))
                || !Objects.equals(record.values().get("storeId"), stored.get("storeId")))
            return false;
        var store = references.stream().filter(r -> r.endpoint().equals("Stores")).findFirst();
        var item = references.stream().filter(r -> r.endpoint().equals("Items")).findFirst();
        if (store.isEmpty() || item.isEmpty() || !store.get().id().equals(stored.get("storeId")))
            return false;
        if (!(stored.get("lines") instanceof List<?> lines)
                || lines.size() != 1
                || !(record.values().get("lines") instanceof List<?> expected)
                || expected.size() != 1
                || !(lines.getFirst() instanceof Map<?, ?> line)
                || !(expected.getFirst() instanceof Map<?, ?> original)) return false;
        return item.get().id().equals(line.get("itemId"))
                && Objects.equals(original.get("itemId"), line.get("itemId"))
                && original.get("unitId") != null
                && Objects.equals(original.get("unitId"), line.get("unitId"));
    }

    private List<StoreTestData.Record> verify(
            Map<String, Object> proof, Function<StoreTestData.Record, Map<String, Object>> read)
            throws java.io.IOException {
        String owner = Objects.toString(proof.get("owner"), "");
        if (!owner.matches("[a-f0-9]{8}-[a-f0-9]{3}\\.json"))
            throw new AssertionError("Invalid owner path");
        var original =
                new JSONArray(
                                TestSupport.FixtureJournals.read(
                                        root.resolve("purchase-fixtures").resolve(owner)))
                        .toList();
        if (!(proof.get("references") instanceof List<?> refs) || refs.size() != 2)
            throw new AssertionError("Both item and store references required");
        var result = new ArrayList<StoreTestData.Record>();
        var endpoints = new HashSet<String>();
        for (Object value : refs) {
            var row = (Map<String, Object>) value;
            String endpoint = Objects.toString(row.get("endpoint"), ""),
                    name = Objects.toString(row.get("name"), "");
            var owners =
                    original.stream()
                            .filter(
                                    v ->
                                            v instanceof Map<?, ?> master
                                                    && List.of(
                                                                    "origin",
                                                                    "branchId",
                                                                    "endpoint",
                                                                    "id",
                                                                    "name")
                                                            .stream()
                                                            .allMatch(
                                                                    key ->
                                                                            Objects.equals(
                                                                                    row.get(key),
                                                                                    master.get(
                                                                                            key))))
                            .toList();
            if (!Set.of("Items", "Stores").contains(endpoint)
                    || !endpoints.add(endpoint)
                    || !(name.startsWith("COST_V2_TEST-") || name.startsWith("QA-PU-"))
                    || !origin.equals(row.get("origin"))
                    || !Objects.equals(branch, row.get("branchId"))
                    || row.get("id") == null
                    || owners.size() != 1)
                throw new AssertionError("Borrowed reference differs from original owner/context");
            var ownerRow = (Map<String, Object>) owners.getFirst();
            var record =
                    new StoreTestData.Record(
                            endpoint,
                            row.get("id"),
                            name,
                            (Map<String, Object>) ownerRow.get("values"));
            var stored = read.apply(record);
            if (stored == null
                    || !(name.equals(stored.get("arabicName"))
                            || name.equals(stored.get("englishName"))))
                throw new AssertionError("Borrowed master live identity differs");
            result.add(record);
        }
        return List.copyOf(result);
    }
}
