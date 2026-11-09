/* شرح الملف: يمنع حذف وحدتين معًا بين الموديولات، ويتأكد أن الملكية تُقرأ بعد الحصول على الدور، وأن انتظار التنظيف لا يمنع تنظيف بيانات مستقلة. */
package TestSupport;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class UnitCleanupSchedulingTest {
    private record Row(String endpoint, Object id, String name, Map<String, Object> values)
            implements OwnedFixtureRecord {}

    private Row unit(String id) {
        return new Row("Units", id, "QA-owned-" + id, Map.of());
    }

    private Map<String, Object> identity(Row row) {
        return Map.of("id", row.id(), "arabicName", row.name());
    }

    private void await(CountDownLatch latch) {
        try {
            Assert.assertTrue(latch.await(5, TimeUnit.SECONDS));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AssertionError(interrupted);
        }
    }

    private void waiting(AtomicReference<Thread> worker) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            Thread thread = worker.get();
            if (thread != null && thread.getState() == Thread.State.WAITING) return;
            Thread.onSpinWait();
        }
        Assert.fail("Unit cleanup must wait for the shared unit gate");
    }

    @Test
    public void waitingUnitRechecksOwnershipAndDoesNotBlockIndependentItems() throws Exception {
        var first = unit("first");
        var second = unit("second");
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var removed = new AtomicBoolean();
        var secondReads = new AtomicInteger();
        var secondRemoves = new AtomicInteger();
        var secondThread = new AtomicReference<Thread>();
        try (var executor = Executors.newFixedThreadPool(3)) {
            var a =
                    executor.submit(
                            () ->
                                    FixtureRecordDeletion.deleteNamedUnit(
                                            first,
                                            r -> removed.get() ? null : identity(first),
                                            r -> {
                                                entered.countDown();
                                                await(release);
                                                removed.set(true);
                                            }));
            await(entered);
            var b =
                    executor.submit(
                            () -> {
                                secondThread.set(Thread.currentThread());
                                return Assert.expectThrows(
                                        AssertionError.class,
                                        () ->
                                                FixtureRecordDeletion.deleteNamedUnit(
                                                        second,
                                                        r -> {
                                                            secondReads.incrementAndGet();
                                                            return Map.of(
                                                                    "id",
                                                                    second.id(),
                                                                    "arabicName",
                                                                    "foreign");
                                                        },
                                                        r -> secondRemoves.incrementAndGet()));
                            });
            try {
                waiting(secondThread);
                Assert.assertEquals(
                        secondReads.get(), 0, "Read ownership only after acquiring the unit gate");
                executor.submit(
                                () ->
                                        FixtureRecordDeletion.delete(
                                                new Row("Items", "item", "QA-item", Map.of()),
                                                r -> null,
                                                (r, v) -> false,
                                                r ->
                                                        Assert.fail(
                                                                "Missing item must not be deleted")))
                        .get(5, TimeUnit.SECONDS);
            } finally {
                release.countDown();
            }
            a.get(5, TimeUnit.SECONDS);
            Assert.assertTrue(
                    b.get(5, TimeUnit.SECONDS).getMessage().contains("ownership changed"));
            Assert.assertEquals(secondReads.get(), 1);
            Assert.assertEquals(secondRemoves.get(), 0);
        }
    }

    @Test
    public void interruptedWaiterNeverReadsOrDeletesItsUnit() throws Exception {
        var first = unit("holding");
        var second = unit("waiting");
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var removed = new AtomicBoolean();
        var reads = new AtomicInteger();
        var waiter = new AtomicReference<Thread>();
        var interrupted = new AtomicBoolean();
        try (var executor = Executors.newFixedThreadPool(2)) {
            var holding =
                    executor.submit(
                            () ->
                                    FixtureRecordDeletion.deleteNamedUnit(
                                            first,
                                            r -> removed.get() ? null : identity(first),
                                            r -> {
                                                entered.countDown();
                                                await(release);
                                                removed.set(true);
                                            }));
            await(entered);
            var blocked =
                    executor.submit(
                            () -> {
                                waiter.set(Thread.currentThread());
                                try {
                                    Assert.expectThrows(
                                            IllegalStateException.class,
                                            () ->
                                                    FixtureRecordDeletion.deleteNamedUnit(
                                                            second,
                                                            r -> {
                                                                reads.incrementAndGet();
                                                                return identity(second);
                                                            },
                                                            r ->
                                                                    Assert.fail(
                                                                            "No deletion after interruption")));
                                    interrupted.set(Thread.currentThread().isInterrupted());
                                } finally {
                                    Thread.interrupted();
                                }
                            });
            try {
                waiting(waiter);
                waiter.get().interrupt();
                blocked.get(5, TimeUnit.SECONDS);
            } finally {
                release.countDown();
            }
            holding.get(5, TimeUnit.SECONDS);
            Assert.assertEquals(reads.get(), 0);
            Assert.assertTrue(interrupted.get());
        }
    }

    @Test
    public void knownSqlFailureKeepsTheThreeAttemptLimitAndRequiresReadback() {
        var row = unit("sql");
        var deletes = new AtomicInteger();
        var reads = new AtomicInteger();
        var failure = new FixtureApiFailure(500, "EnableRetryOnFailure: transient failure");
        Assert.assertSame(
                Assert.expectThrows(
                        FixtureApiFailure.class,
                        () ->
                                FixtureRecordDeletion.deleteNamedUnit(
                                        row,
                                        r -> {
                                            reads.incrementAndGet();
                                            return identity(row);
                                        },
                                        r -> {
                                            deletes.incrementAndGet();
                                            throw failure;
                                        })),
                failure);
        Assert.assertEquals(deletes.get(), 3);
        Assert.assertEquals(reads.get(), 4);
    }

    @Test
    public void committedSqlFailureDoesNotCauseASecondDelete() {
        var row = unit("committed");
        var deleted = new AtomicBoolean();
        var deletes = new AtomicInteger();
        FixtureRecordDeletion.deleteNamedUnit(
                row,
                r -> deleted.get() ? null : identity(row),
                r -> {
                    deletes.incrementAndGet();
                    deleted.set(true);
                    throw new FixtureApiFailure(500, "transient failure");
                });
        Assert.assertEquals(deletes.get(), 1);
    }
}
