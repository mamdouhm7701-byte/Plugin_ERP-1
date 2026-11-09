/* شرح الملف: يمنع تزامن حذف المخازن مع بعضها أو مع تغيير روابط الفرع، ويسمح باستمرار تنظيف البيانات المستقلة ويحافظ على ظهور الأخطاء. */
package TestSupport;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class StoreCleanupSchedulingTest {
    private record Row(String endpoint, Object id, String name, Map<String, Object> values)
            implements OwnedFixtureRecord {}

    private void delete(String endpoint, Runnable remove) {
        var removed = new AtomicBoolean();
        FixtureRecordDeletion.delete(
                new Row(endpoint, UUID.randomUUID().toString(), "QA-owned", Map.of()),
                row -> removed.get() ? null : Map.of("owner", "ours"),
                (row, identity) -> "ours".equals(identity.get("owner")),
                row -> {
                    remove.run();
                    removed.set(true);
                });
    }

    private void await(CountDownLatch latch) {
        try {
            Assert.assertTrue(latch.await(5, TimeUnit.SECONDS));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AssertionError(interrupted);
        }
    }

    private void blocked(AtomicReference<Thread> worker) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            Thread thread = worker.get();
            if (thread != null && thread.getState() == Thread.State.BLOCKED) return;
            Thread.onSpinWait();
        }
        Assert.fail("Conflicting cleanup must wait for the branch/store monitor");
    }

    @Test
    public void storesAndMembershipWaitWhileIndependentItemsCanFinish() throws Exception {
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var secondThread = new AtomicReference<Thread>();
        var membershipThread = new AtomicReference<Thread>();
        var stores = new AtomicInteger();
        try (var executor = Executors.newFixedThreadPool(4)) {
            var first =
                    executor.submit(
                            () ->
                                    delete(
                                            "Stores",
                                            () -> {
                                                stores.incrementAndGet();
                                                entered.countDown();
                                                await(release);
                                            }));
            await(entered);
            var second =
                    executor.submit(
                            () -> {
                                secondThread.set(Thread.currentThread());
                                delete("Stores", stores::incrementAndGet);
                            });
            var membership =
                    executor.submit(
                            () -> {
                                membershipThread.set(Thread.currentThread());
                                synchronized (BranchMutationLock.monitor()) {
                                    return true;
                                }
                            });
            try {
                blocked(secondThread);
                blocked(membershipThread);
                Assert.assertEquals(stores.get(), 1);
                executor.submit(() -> delete("Items", () -> {})).get(5, TimeUnit.SECONDS);
                Assert.assertFalse(second.isDone());
                Assert.assertFalse(membership.isDone());
            } finally {
                release.countDown();
            }
            first.get(5, TimeUnit.SECONDS);
            second.get(5, TimeUnit.SECONDS);
            Assert.assertTrue(membership.get(5, TimeUnit.SECONDS));
            Assert.assertEquals(stores.get(), 2);
        }
    }

    @Test
    public void rejectedDeletionPreservesItsFailureAndReleasesTheStoreMonitor() throws Exception {
        var failure = new FixtureApiFailure(403, "forbidden");
        Assert.assertSame(
                Assert.expectThrows(
                        FixtureApiFailure.class,
                        () ->
                                delete(
                                        "Stores",
                                        () -> {
                                            throw failure;
                                        })),
                failure);
        try (var executor = Executors.newSingleThreadExecutor()) {
            executor.submit(() -> delete("Stores", () -> {})).get(5, TimeUnit.SECONDS);
        }
    }
}
