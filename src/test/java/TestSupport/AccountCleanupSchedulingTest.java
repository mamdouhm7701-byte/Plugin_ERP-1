/* شرح الملف: يمنع حذف حسابين معًا داخل التشغيل، ويترك تنظيف الأصناف والوحدات يعمل دون انتظار الحسابات. */
package TestSupport;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class AccountCleanupSchedulingTest {
    private record Row(String endpoint, Object id, String name, Map<String, Object> values)
            implements OwnedFixtureRecord {}

    private void delete(String endpoint, Runnable removal) {
        var removed = new AtomicBoolean();
        FixtureRecordDeletion.delete(
                new Row(endpoint, 1, "owned", Map.of()),
                r -> removed.get() ? null : Map.of("name", "owned"),
                (r, data) -> true,
                r -> {
                    removal.run();
                    removed.set(true);
                });
    }

    private void await(CountDownLatch latch) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS))
                throw new AssertionError("Cleanup gate timed out");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }

    @Test
    public void serializesAccountDeletesWithoutBlockingOtherEndpoints() throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var secondStarted = new CountDownLatch(1);
        var secondRemoved = new AtomicBoolean();
        try {
            var first =
                    pool.submit(
                            () ->
                                    delete(
                                            "Accounts",
                                            () -> {
                                                entered.countDown();
                                                await(release);
                                            }));
            await(entered);
            var second =
                    pool.submit(
                            () -> {
                                secondStarted.countDown();
                                delete("Accounts", () -> secondRemoved.set(true));
                            });
            await(secondStarted);
            Assert.expectThrows(
                    TimeoutException.class, () -> second.get(200, TimeUnit.MILLISECONDS));
            delete("Units", () -> {});
            Assert.assertFalse(secondRemoved.get());
            release.countDown();
            first.get(5, TimeUnit.SECONDS);
            second.get(5, TimeUnit.SECONDS);
            Assert.assertTrue(secondRemoved.get());
        } finally {
            release.countDown();
            pool.shutdownNow();
        }
    }
}
