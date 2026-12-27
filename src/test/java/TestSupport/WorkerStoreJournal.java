/* شرح الملف: يحفظ ملكية مخازن التشغيل والمجموعات التي تستخدمها والبيانات الواجب تنظيفها قبل إتاحتها أو حذفها.
 * فائدته: يجعل استرجاع المخازن ممكنًا بعد الانقطاع، ويمنع خلط فروع أو تشغيلات مختلفة.
 */
package TestSupport;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.json.*;

public final class WorkerStoreJournal {
    public static final String OWNER = "worker-store";
    public static final String LEASE = "worker-store-lease";
    static final Set<String> MODULES =
            Set.of("sales", "purchase", "store", "products", "basic-data", "financial");

    public record Scope(
            String run, String origin, String branchId, String fingerprint, long worker) {
        public Scope {
            for (String value : List.of(run, origin, branchId, fingerprint))
                if (value.isBlank()) throw new IllegalArgumentException("Incomplete store scope");
            if (worker < 1) throw new IllegalArgumentException("Invalid store worker identity");
        }
    }

    public record Dependency(String module, String suffix) {
        public Dependency {
            if (!MODULES.contains(module))
                throw new IllegalArgumentException("Unsupported borrower module");
            requireSuffix(suffix);
        }
    }

    public record Store(
            Object id, String name, Map<String, Object> values, Map<String, Object> baseline) {
        public Store {
            if (id == null || name == null || !name.startsWith("QA-SL-"))
                throw new IllegalArgumentException("Invalid owned worker store");
            values = immutable(values);
            baseline = immutable(baseline);
        }
    }

    static final class Slot {
        final String owner;
        Store store;

        Slot(String owner) {
            requireSuffix(owner);
            this.owner = owner;
        }
    }

    static final class Borrower {
        final String type;
        final Set<Dependency> dependencies = new LinkedHashSet<>();
        boolean released;

        Borrower(String type) {
            if (type == null || type.isBlank())
                throw new IllegalArgumentException("Missing borrower class");
            this.type = type;
        }
    }

    final Path project;
    final String suffix;
    final Scope scope;
    final Map<Integer, Slot> slots = new LinkedHashMap<>();
    final Map<String, Borrower> borrowers = new LinkedHashMap<>();
    String blocked = "";
    long hits, creates, removals, refusals;

    WorkerStoreJournal(Path project, String suffix, Scope scope) {
        this.project = project.toAbsolutePath().normalize();
        requireSuffix(suffix);
        this.suffix = suffix;
        this.scope = Objects.requireNonNull(scope);
    }

    static String nextSuffix() {
        return UUID.randomUUID().toString().substring(0, 12);
    }

    public static void requireSuffix(String suffix) {
        if (suffix == null || !suffix.matches("[a-f0-9]{8}-[a-f0-9]{3}"))
            throw new IllegalArgumentException("Invalid worker store journal identity");
    }

    static Map<String, Object> immutable(Map<String, Object> source) {
        return Collections.unmodifiableMap(new JSONObject(source).toMap());
    }

    Path path() {
        return path(project, LEASE + "-fixtures", suffix);
    }

    static Path path(Path project, String folder, String suffix) {
        requireSuffix(suffix);
        Path root = project.toAbsolutePath().normalize();
        if (!folder.matches("[a-z][a-z-]*-(fixtures|attempts)"))
            throw new IllegalArgumentException("Invalid worker journal folder");
        Path file = root.resolve("target").resolve(folder).resolve(suffix + ".json").normalize();
        try {
            Path existing = file;
            while (!Files.exists(existing, LinkOption.NOFOLLOW_LINKS))
                existing = existing.getParent();
            if (!existing.toRealPath().startsWith(root.toRealPath()))
                throw new IllegalArgumentException("Worker recovery path is outside the workspace");
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot verify worker recovery path", failure);
        }
        return file;
    }

    void persist() {
        var values = new LinkedHashMap<String, Object>();
        values.put("version", 1);
        values.put("run", scope.run());
        values.put("fingerprint", scope.fingerprint());
        values.put("worker", scope.worker());
        values.put("blocked", blocked);
        values.put("hits", hits);
        values.put("creates", creates);
        values.put("removals", removals);
        values.put("refusals", refusals);
        var savedSlots = new ArrayList<Map<String, Object>>();
        slots.forEach(
                (index, slot) -> {
                    var row = new LinkedHashMap<String, Object>();
                    row.put("index", index);
                    row.put("owner", slot.owner);
                    if (slot.store != null)
                        row.put(
                                "store",
                                Map.of(
                                        "id",
                                        slot.store.id(),
                                        "name",
                                        slot.store.name(),
                                        "values",
                                        slot.store.values(),
                                        "baseline",
                                        slot.store.baseline()));
                    savedSlots.add(row);
                });
        values.put("slots", savedSlots);
        var savedBorrowers = new ArrayList<Map<String, Object>>();
        borrowers.forEach(
                (token, borrower) ->
                        savedBorrowers.add(
                                Map.of(
                                        "token",
                                        token,
                                        "type",
                                        borrower.type,
                                        "released",
                                        borrower.released,
                                        "dependencies",
                                        borrower.dependencies.stream()
                                                .map(
                                                        d ->
                                                                Map.of(
                                                                        "module",
                                                                        d.module(),
                                                                        "suffix",
                                                                        d.suffix()))
                                                .toList())));
        values.put("borrowers", savedBorrowers);
        FixtureJournals.write(
                path(),
                List.of(
                        Map.of(
                                "origin",
                                scope.origin(),
                                "branchId",
                                scope.branchId(),
                                "endpoint",
                                "WorkerStoreScope",
                                "id",
                                suffix,
                                "name",
                                "QA-WS-" + suffix,
                                "values",
                                values)));
    }

    void confirmDependencies(Borrower borrower) {
        for (var dependency : borrower.dependencies)
            for (String kind : List.of("fixtures", "attempts")) {
                Path file = path(project, dependency.module() + "-" + kind, dependency.suffix());
                if (!Files.exists(file)) continue;
                try {
                    if (!new JSONArray(FixtureJournals.read(file)).isEmpty()
                            && !RunCleanupPolicy.retainOwnedFixtures())
                        throw new IllegalStateException(
                                "Worker store retained: pending "
                                        + dependency.module()
                                        + " "
                                        + dependency.suffix());
                } catch (IOException failure) {
                    throw new IllegalStateException("Cannot verify borrower cleanup", failure);
                }
            }
    }

    public static WorkerStoreJournal load(Path project, String suffix, Scope expected)
            throws IOException {
        var rows = new JSONArray(FixtureJournals.read(path(project, LEASE + "-fixtures", suffix)));
        if (rows.length() != 1)
            throw new IllegalStateException("Expected one exact worker scope record");
        var row = rows.getJSONObject(0);
        if (!"WorkerStoreScope".equals(row.getString("endpoint"))
                || !suffix.equals(row.getString("id"))
                || !("QA-WS-" + suffix).equals(row.getString("name")))
            throw new IllegalStateException("Worker scope journal identity mismatch");
        var values = row.getJSONObject("values");
        if (values.getInt("version") != 1)
            throw new IllegalStateException("Unsupported worker store journal version");
        var scope =
                new Scope(
                        values.getString("run"),
                        row.getString("origin"),
                        row.getString("branchId"),
                        values.getString("fingerprint"),
                        values.getLong("worker"));
        if (expected != null && !scope.equals(expected))
            throw new IllegalStateException("Worker store scope mismatch");
        var profile = Plugin_ERP.BranchProfiles.BranchProfileScope.currentOrSelected();
        if (profile.isPresent()
                && (!profile.get().fingerprint().equals(scope.fingerprint())
                        || !profile.get().expected().origin().equals(scope.origin())
                        || !profile.get().expected().branchId().equals(scope.branchId())))
            throw new IllegalStateException("Worker store recovery profile mismatch");
        var result = new WorkerStoreJournal(project, suffix, scope);
        result.blocked = values.getString("blocked");
        result.hits = values.getLong("hits");
        result.creates = values.getLong("creates");
        result.removals = values.getLong("removals");
        result.refusals = values.getLong("refusals");
        for (Object item : values.getJSONArray("slots")) {
            var saved = (JSONObject) item;
            int index = saved.getInt("index");
            if (index < 1 || index > 2 || result.slots.containsKey(index))
                throw new IllegalStateException("Invalid worker store slot");
            var slot = new Slot(saved.getString("owner"));
            if (result.slots.values().stream().anyMatch(s -> s.owner.equals(slot.owner)))
                throw new IllegalStateException("Duplicate worker store owner");
            if (saved.has("store")) {
                var store = saved.getJSONObject("store");
                slot.store =
                        new Store(
                                store.get("id"),
                                store.getString("name"),
                                store.getJSONObject("values").toMap(),
                                store.getJSONObject("baseline").toMap());
                if (!slot.store.name().endsWith("-" + slot.owner))
                    throw new IllegalStateException("Worker store owner name mismatch");
            }
            result.slots.put(index, slot);
        }
        for (Object item : values.getJSONArray("borrowers")) {
            var saved = (JSONObject) item;
            String token = saved.getString("token");
            requireSuffix(token);
            var borrower = new Borrower(saved.getString("type"));
            borrower.released = saved.getBoolean("released");
            for (Object reference : saved.getJSONArray("dependencies")) {
                var dependency = (JSONObject) reference;
                borrower.dependencies.add(
                        new Dependency(
                                dependency.getString("module"), dependency.getString("suffix")));
            }
            if (result.borrowers.putIfAbsent(token, borrower) != null)
                throw new IllegalStateException("Duplicate worker store borrower");
        }
        return result;
    }

    public Scope scope() {
        return scope;
    }

    public Set<String> owners() {
        return slots.values().stream()
                .map(s -> s.owner)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    public static List<String> pending(Path project) throws IOException {
        Path folder = project.resolve("target/" + LEASE + "-fixtures");
        if (!Files.isDirectory(folder)) return List.of();
        try (var files = Files.list(folder)) {
            var result = new ArrayList<String>();
            for (Path file : files.filter(p -> p.toString().endsWith(".json")).sorted().toList())
                if (!new JSONArray(Files.readString(file)).isEmpty()) {
                    String suffix = file.getFileName().toString().replaceFirst("\\.json$", "");
                    path(project, LEASE + "-fixtures", suffix);
                    result.add(suffix);
                }
            return List.copyOf(result);
        }
    }
}
