package TestSupport;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.file.Files;
import java.util.*;

public final class WorkerStoreDiagnosticsTest {
    @Test
    public void diagnosesReuseWithoutChangingOwnersRequestsOrJournalSchema() throws Exception {
        var data = new WorkerStoreTestData();
        String first = data.pool.begin("first");
        Object id = data.pool.borrow(first, 1, data.access).id();
        data.pool.borrow(first, 1, data.access);
        Assert.assertFalse(data.pool.availability().releasedHealthy());
        data.pool.release(first, data.access);
        Assert.assertTrue(data.pool.availability().releasedHealthy());
        String next = data.pool.begin("next");
        Assert.assertEquals(data.pool.borrow(next, 1, data.access).id(), id);
        data.pool.borrow(next, 2, data.access, 1);
        data.pool.release(next, data.access);
        String journal = Files.readString(data.pool.journal.path());
        var stats = new org.json.JSONObject(data.pool.metrics()).getJSONObject("diagnostics");
        Assert.assertEquals(stats.getInt("borrowersStarted"), 2);
        Assert.assertEquals(stats.getInt("borrowersReleased"), 2);
        Assert.assertEquals(stats.getInt("crossBorrowerSlotReuses"), 1);
        Assert.assertEquals(stats.getInt("repeatRequestsWithinBorrower"), 1);
        Assert.assertEquals(stats.getInt("creationAttempts"), 2);
        Assert.assertEquals(stats.getInt("createsWithOtherReleasedCandidate"), 1);
        Assert.assertEquals(data.access.creates, 2);
        Assert.assertEquals(Files.readString(data.pool.journal.path()), journal);
        Assert.assertFalse(journal.contains("crossBorrowerSlotReuses"));
        data.pool.clean(data.access);
        Assert.assertEquals(data.access.deletes.size(), 2);
        Assert.assertFalse(data.pool.availability().releasedHealthy());
    }

    @Test
    public void failedReleaseStaysUnavailableAndCannotBeCountedAsReleased() throws Exception {
        var data = new WorkerStoreTestData();
        String token = data.pool.begin("failed");
        data.pool.borrow(token, 1, data.access);
        data.access.drift = true;
        Assert.expectThrows(
                IllegalStateException.class, () -> data.pool.release(token, data.access));
        Assert.assertFalse(data.pool.availability().releasedHealthy());
        var stats = new org.json.JSONObject(data.pool.metrics()).getJSONObject("diagnostics");
        Assert.assertEquals(stats.getInt("borrowersUnresolved"), 1);
        Assert.assertEquals(stats.getInt("borrowersReleased"), 0);
        Assert.assertEquals(stats.getJSONObject("refusalStages").getInt("release"), 1);
    }
}
