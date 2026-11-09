/* شرح الملف: ينظف مجموعات المخازن المستقلة بالتوازي بحد محدود، وينتظر انتهاء الجميع قبل حذف الفرع، مع إبقاء كل متصفح وملف استرجاع مستقلًا. */
package TestSupport;

import Plugin_ERP.BranchProfiles.BranchProfileScope;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONArray;

final class WorkerStoreCleanup {
    @FunctionalInterface
    interface Cleaner {
        void clean(List<WorkerStorePool> pools) throws Exception;
    }

    private WorkerStoreCleanup() {}

    static int workers(List<WorkerStorePool> pools, int requested) throws Exception {
        if (requested < 1 || requested > 6)
            throw new IllegalArgumentException("Choose 1–6 cleanup workers");
        if (pools.isEmpty()) return 0;
        var first = pools.getFirst().scope();
        var selected = BranchProfileScope.currentOrSelected();
        if (selected.isPresent()
                && (!selected.get().expected().origin().equals(first.origin())
                        || !selected.get().expected().branchId().equals(first.branchId())
                        || !selected.get().fingerprint().equals(first.fingerprint())))
            throw new IllegalStateException(
                    "Cleanup pools do not match the selected branch profile");
        var owners = new HashSet<String>();
        var resources = new HashMap<String, WorkerStorePool>();
        var ownedIds = new HashMap<Object, WorkerStorePool>();
        var references = new HashMap<WorkerStorePool, List<Object>>();
        var workerIds = new HashSet<Long>();
        boolean uncertain = false;
        for (var pool : pools) {
            pool.requireReleased();
            if (!workerIds.add(pool.scope().worker())
                    || !pools.getFirst().journal.project.equals(pool.journal.project))
                throw new IllegalStateException(
                        "Cleanup pools repeat a worker or use another workspace");
            var scope = pool.scope();
            if (!first.run().equals(scope.run())
                    || !first.origin().equals(scope.origin())
                    || !first.branchId().equals(scope.branchId())
                    || !first.fingerprint().equals(scope.fingerprint()))
                throw new IllegalStateException(
                        "Cleanup pools belong to different runs or branches");
            for (var slot : pool.journal.slots.values()) {
                if (!owners.add(slot.owner))
                    throw new IllegalStateException("Duplicate store owner in cleanup");
                Path records =
                        WorkerStoreJournal.path(
                                pool.journal.project,
                                WorkerStoreJournal.OWNER + "-fixtures",
                                slot.owner);
                Path attempts =
                        WorkerStoreJournal.path(
                                pool.journal.project,
                                WorkerStoreJournal.OWNER + "-attempts",
                                slot.owner);
                if (!Files.isRegularFile(records) || slot.store == null) {
                    uncertain = true;
                    continue;
                }
                if (Files.exists(attempts)
                        && !new JSONArray(FixtureJournals.read(attempts)).isEmpty())
                    uncertain = true;
                var rows = new JSONArray(FixtureJournals.read(records));
                if (rows.isEmpty()) uncertain = true;
                boolean storeIdentity = false, accountIdentity = false;
                references.computeIfAbsent(pool, key -> new ArrayList<>()).add(slot.store.values());
                for (Object value : rows.toList()) {
                    if (!(value instanceof Map<?, ?> row)
                            || row.get("endpoint") == null
                            || row.get("id") == null)
                        throw new IllegalStateException("Invalid store owner recovery identity");
                    if (!scope.origin().equals(row.get("origin"))
                            || !scope.branchId().equals(row.get("branchId")))
                        throw new IllegalStateException(
                                "Store owner journal belongs to another branch");
                    if (!Set.of("Accounts", "Stores", "SalesBranchStoreMembership")
                            .contains(row.get("endpoint"))) uncertain = true;
                    if ("Stores".equals(row.get("endpoint"))
                            && slot.store.id().equals(row.get("id"))) storeIdentity = true;
                    if ("Accounts".equals(row.get("endpoint"))
                            && Objects.equals(slot.store.values().get("accountId"), row.get("id")))
                        accountIdentity = true;
                    ownedIds.putIfAbsent(row.get("id"), pool);
                    references
                            .computeIfAbsent(pool, key -> new ArrayList<>())
                            .add(row.get("values"));
                    String key = row.get("endpoint") + "/" + row.get("id");
                    var previous = resources.putIfAbsent(key, pool);
                    if (previous != null && previous != pool) uncertain = true;
                }
                if (!storeIdentity || !accountIdentity) uncertain = true;
            }
        }
        for (var entry : references.entrySet()) {
            for (var identity : ownedIds.entrySet()) {
                if (identity.getValue() != entry.getKey()
                        && entry.getValue().stream()
                                .anyMatch(
                                        value ->
                                                FixtureRecordSearch.references(
                                                        value, identity.getKey())))
                    uncertain = true;
            }
        }
        return uncertain ? 1 : Math.min(3, Math.min(requested, pools.size()));
    }

    static void run(List<WorkerStorePool> pools, int requested, Cleaner cleaner) throws Exception {
        int workers = workers(pools, requested);
        if (workers == 0) return;
        System.out.println(
                "التنظيف النهائي للمخازن: "
                        + pools.size()
                        + " مجموعات؛ عدد المتصفحات المستقلة: "
                        + workers);
        if (workers == 1) {
            cleaner.clean(List.copyOf(pools));
            return;
        }
        var profile = BranchProfileScope.currentOrSelected();
        var groups = new ArrayList<List<WorkerStorePool>>();
        for (int index = 0; index < workers; index++) groups.add(new ArrayList<>());
        for (int index = 0; index < pools.size(); index++)
            groups.get(index % workers).add(pools.get(index));
        Throwable failure = null;
        boolean interrupted = false;
        try (var executor = Executors.newFixedThreadPool(workers)) {
            var futures = new ArrayList<Future<?>>();
            for (var group : groups)
                futures.add(
                        executor.submit(
                                () -> {
                                    try (var scope =
                                            profile.map(BranchProfileScope::bind).orElse(null)) {
                                        cleaner.clean(List.copyOf(group));
                                    }
                                    return null;
                                }));
            for (var future : futures) {
                boolean finished = false;
                while (!finished) {
                    try {
                        future.get();
                        finished = true;
                    } catch (InterruptedException stop) {
                        interrupted = true;
                        if (failure == null) failure = stop;
                        else failure.addSuppressed(stop);
                    } catch (ExecutionException failed) {
                        finished = true;
                        if (failure == null) failure = failed.getCause();
                        else if (failure != failed.getCause())
                            failure.addSuppressed(failed.getCause());
                    }
                }
            }
        } finally {
            if (interrupted) Thread.currentThread().interrupt();
        }
        if (failure instanceof Error error) throw error;
        if (failure instanceof Exception exception) throw exception;
        if (failure != null)
            throw new IllegalStateException("Worker store cleanup failed", failure);
    }
}
