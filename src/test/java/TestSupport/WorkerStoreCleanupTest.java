/* شرح الملف: يراجع تسريع التنظيف النهائي دون مشاركة متصفح أو خلط فروع، ويمنع إنهاء التشغيل قبل اكتمال التنظيف أو حفظ فشله. */
package TestSupport;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.json.JSONArray;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class WorkerStoreCleanupTest {
    private List<WorkerStorePool> pools(int count) throws Exception {
        Path project = Files.createTempDirectory(Path.of("target"), "parallel-store-cleanup-");
        var result = new ArrayList<WorkerStorePool>();
        for (int index = 1; index <= count; index++) {
            var selected = Plugin_ERP.BranchProfiles.BranchProfileScope.currentOrSelected();
            var scope =
                    selected.isEmpty()
                            ? WorkerStoreTestData.scope("same-run", index)
                            : new WorkerStoreJournal.Scope(
                                    "same-run",
                                    selected.get().expected().origin(),
                                    selected.get().expected().branchId(),
                                    selected.get().fingerprint(),
                                    index);
            var pool = new WorkerStorePool(project, scope);
            var access = new WorkerStoreTestData.Access();
            String token = pool.begin("test-class");
            var store = pool.borrow(token, 1, access);
            pool.release(token, access);
            String owner = pool.journal.slots.get(1).owner;
            FixtureJournals.write(
                    ownerJournal(pool, owner),
                    List.of(
                            row(
                                    pool,
                                    "Stores",
                                    store.id(),
                                    Map.of("accountId", store.values().get("accountId"))),
                            row(pool, "Accounts", store.values().get("accountId"), Map.of())));
            result.add(pool);
        }
        return result;
    }

    private Path ownerJournal(WorkerStorePool pool, String owner) {
        return WorkerStoreJournal.path(pool.journal.project, "worker-store-fixtures", owner);
    }

    private Map<String, Object> row(
            WorkerStorePool pool, String endpoint, Object id, Map<String, Object> values) {
        return Map.of(
                "origin",
                pool.scope().origin(),
                "branchId",
                pool.scope().branchId(),
                "endpoint",
                endpoint,
                "id",
                id,
                "values",
                values);
    }

    @Test
    public void incompleteStoreOrAccountOwnershipKeepsCleanupSequential() throws Exception {
        var pools = pools(2);
        var pool = pools.getFirst();
        var slot = pool.journal.slots.get(1);
        Path journal = ownerJournal(pool, slot.owner);
        FixtureJournals.write(
                journal,
                List.of(row(pool, "Accounts", slot.store.values().get("accountId"), Map.of())));
        Assert.assertEquals(WorkerStoreCleanup.workers(pools, 2), 1);
        FixtureJournals.write(
                journal, List.of(row(pool, "Stores", slot.store.id(), slot.store.values())));
        Assert.assertEquals(WorkerStoreCleanup.workers(pools, 2), 1);
    }

    @Test
    public void selectedProfileIsPropagatedOnlyToItsCleanupOwnerThreads() throws Exception {
        var profile =
                new Plugin_ERP.BranchProfiles.BranchProfile(
                        "cleanup-contract",
                        Plugin_ERP.BranchProfiles.BranchSnapshot.from(
                                Map.of(
                                        "origin",
                                        "https://worker.example",
                                        "branchId",
                                        "owned-branch",
                                        "activityType",
                                        "Public",
                                        "discountLevel",
                                        "Items",
                                        "taxPolicy",
                                        "NetBased",
                                        "stocktakingMethod",
                                        "Periodic")));
        var previous = Plugin_ERP.BranchProfiles.BranchProfileScope.current();
        try (var binding = Plugin_ERP.BranchProfiles.BranchProfileScope.bind(profile)) {
            WorkerStoreCleanup.run(
                    pools(2),
                    2,
                    group ->
                            Assert.assertEquals(
                                    Plugin_ERP.BranchProfiles.BranchProfileScope.current()
                                            .orElseThrow(),
                                    profile));
            Assert.assertEquals(
                    Plugin_ERP.BranchProfiles.BranchProfileScope.current().orElseThrow(), profile);
        }
        Assert.assertEquals(Plugin_ERP.BranchProfiles.BranchProfileScope.current(), previous);
    }

    @Test
    public void interruptionWaitsForStartedGroupsAndRetainsTheInterruptFlag() throws Exception {
        var pools = pools(2);
        var ready = new CountDownLatch(2);
        var release = new CountDownLatch(1);
        var interrupted = new AtomicBoolean();
        var failure = new AtomicReference<Throwable>();
        var caller =
                new Thread(
                        () -> {
                            try {
                                WorkerStoreCleanup.run(
                                        pools,
                                        2,
                                        group -> {
                                            ready.countDown();
                                            Assert.assertTrue(release.await(5, TimeUnit.SECONDS));
                                        });
                            } catch (Throwable problem) {
                                failure.set(problem);
                            } finally {
                                interrupted.set(Thread.currentThread().isInterrupted());
                            }
                        });
        caller.start();
        try {
            Assert.assertTrue(ready.await(5, TimeUnit.SECONDS));
            caller.interrupt();
            Assert.assertTrue(caller.isAlive(), "No early branch deletion while cleanup is active");
        } finally {
            release.countDown();
            caller.join(5000);
        }
        Assert.assertFalse(caller.isAlive());
        Assert.assertTrue(interrupted.get());
        Assert.assertTrue(failure.get() instanceof InterruptedException);
    }

    @Test
    public void selectedBrowserLimitAndThreeSessionCeilingAreRespected() throws Exception {
        var pools = pools(4);
        Assert.assertEquals(WorkerStoreCleanup.workers(pools, 1), 1);
        Assert.assertEquals(WorkerStoreCleanup.workers(pools, 2), 2);
        Assert.assertEquals(WorkerStoreCleanup.workers(pools, 6), 3);
        Assert.assertEquals(WorkerStoreCleanup.workers(List.of(), 3), 0);
        Assert.expectThrows(
                IllegalArgumentException.class, () -> WorkerStoreCleanup.workers(pools, 0));
    }

    @Test
    public void independentGroupsRunOnSeparateOwnerThreadsAndCompleteExactlyOnce()
            throws Exception {
        var pools = pools(3);
        var ready = new CountDownLatch(3);
        var threads = ConcurrentHashMap.<Long>newKeySet();
        var cleaned = ConcurrentHashMap.<String>newKeySet();
        long caller = Thread.currentThread().threadId();
        WorkerStoreCleanup.run(
                pools,
                3,
                group -> {
                    threads.add(Thread.currentThread().threadId());
                    Assert.assertNotEquals(Thread.currentThread().threadId(), caller);
                    ready.countDown();
                    Assert.assertTrue(
                            ready.await(5, TimeUnit.SECONDS),
                            "All independent groups must overlap");
                    for (var pool : group) Assert.assertTrue(cleaned.add(pool.suffix()));
                });
        Assert.assertEquals(threads.size(), 3);
        Assert.assertEquals(cleaned.size(), 3);
    }

    @Test
    public void failureWaitsForOtherGroupsAndLeavesTheirRecoveryJournals() throws Exception {
        var pools = pools(2);
        var ready = new CountDownLatch(2);
        var release = new CountDownLatch(1);
        var failure = new IllegalStateException("Store deletion refused");
        try (var executor = Executors.newSingleThreadExecutor()) {
            var result =
                    executor.submit(
                            () -> {
                                try {
                                    WorkerStoreCleanup.run(
                                            pools,
                                            2,
                                            group -> {
                                                ready.countDown();
                                                if (group.contains(pools.getFirst())) throw failure;
                                                Assert.assertTrue(
                                                        release.await(5, TimeUnit.SECONDS));
                                            });
                                    return null;
                                } catch (Exception problem) {
                                    return problem;
                                }
                            });
            try {
                Assert.assertTrue(ready.await(5, TimeUnit.SECONDS));
                Assert.assertFalse(
                        result.isDone(), "Do not allow branch deletion while a group is active");
            } finally {
                release.countDown();
            }
            Assert.assertSame(result.get(5, TimeUnit.SECONDS), failure);
        }
        for (var pool : pools)
            Assert.assertFalse(new JSONArray(Files.readString(pool.journal.path())).isEmpty());
    }

    @Test
    public void unreleasedBorrowerPreventsEveryCleanupGroup() throws Exception {
        var pools = pools(2);
        pools.getLast().begin("unfinished-class");
        var calls = new AtomicInteger();
        Assert.expectThrows(
                IllegalStateException.class,
                () -> WorkerStoreCleanup.run(pools, 2, group -> calls.incrementAndGet()));
        Assert.assertEquals(calls.get(), 0);
    }

    @Test
    public void overlappingResourcesOrReferencesFallBackToSequentialCleanup() throws Exception {
        var pools = pools(2);
        var first = pools.getFirst();
        var second = pools.getLast();
        Object account = first.journal.slots.get(1).store.values().get("accountId");
        Path journal = ownerJournal(second, second.journal.slots.get(1).owner);
        FixtureJournals.write(
                journal,
                List.of(row(second, "Accounts", "another-account", Map.of("parentId", account))));
        Assert.assertEquals(WorkerStoreCleanup.workers(pools, 3), 1);
        FixtureJournals.write(journal, List.of(row(second, "Accounts", account, Map.of())));
        Assert.assertEquals(WorkerStoreCleanup.workers(pools, 3), 1);
    }

    @Test
    public void foreignJournalAndDifferentRunAreRefusedBeforeAnyCleanup() throws Exception {
        var pools = pools(2);
        var second = pools.getLast();
        Path journal = ownerJournal(second, second.journal.slots.get(1).owner);
        FixtureJournals.write(
                journal,
                List.of(
                        Map.of(
                                "origin",
                                "https://foreign.invalid",
                                "branchId",
                                "foreign",
                                "endpoint",
                                "Stores",
                                "id",
                                "foreign-store")));
        var calls = new AtomicInteger();
        Assert.expectThrows(
                IllegalStateException.class,
                () -> WorkerStoreCleanup.run(pools, 2, group -> calls.incrementAndGet()));
        Assert.assertEquals(calls.get(), 0);
        var foreign =
                new WorkerStorePool(
                        pools.getFirst().journal.project,
                        WorkerStoreTestData.scope("other-run", 3));
        Assert.expectThrows(
                IllegalStateException.class,
                () -> WorkerStoreCleanup.workers(List.of(pools.getFirst(), foreign), 2));
    }

    @Test
    public void uncertainOwnerAttemptKeepsTheExistingSequentialRecoveryPath() throws Exception {
        var pools = pools(2);
        var pool = pools.getFirst();
        String owner = pool.journal.slots.get(1).owner;
        FixtureJournals.write(
                WorkerStoreJournal.path(pool.journal.project, "worker-store-attempts", owner),
                List.of(Map.of("endpoint", "Stores", "name", "QA-owned")));
        Assert.assertEquals(WorkerStoreCleanup.workers(pools, 2), 1);
    }
}
