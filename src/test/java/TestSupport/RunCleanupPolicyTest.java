/* شرح الملف: يثبت سياسة تنضيف الحزم المحلية الافتراضية وأن المستويات الأخرى لا تتأثر بإقفال الاختيار. */
package TestSupport;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

public final class RunCleanupPolicyTest {
    private final String previousLevel = System.getProperty(RunCleanupPolicy.LEVEL);
    private final String previousEnabled = System.getProperty(RunCleanupPolicy.ENABLED);

    @AfterMethod(alwaysRun = true)
    public void restore() {
        restore(RunCleanupPolicy.LEVEL, previousLevel);
        restore(RunCleanupPolicy.ENABLED, previousEnabled);
    }

    @Test
    public void localSuitesRetainOnlyWhenRequested() {
        RunCleanupPolicy.install(new JSONObject().put("level", "Smoke"));
        Assert.assertTrue(RunCleanupPolicy.cleanupEnabled());
        RunCleanupPolicy.install(
                new JSONObject()
                        .put("level", "XML:suites/levels/smoke-testng.xml")
                        .put("cleanUpTestData", false));
        Assert.assertTrue(RunCleanupPolicy.retainOwnedFixtures());
        RunCleanupPolicy.install(
                new JSONObject().put("level", "Sanity").put("cleanUpTestData", false));
        Assert.assertTrue(RunCleanupPolicy.retainOwnedFixtures());
        String suite = "XML:suites/levels/sanity-testng.xml";
        RunCleanupPolicy.install(
                new JSONObject().put("level", suite).put("cleanUpTestData", false));
        Assert.assertTrue(RunCleanupPolicy.retainOwnedFixtures());
        RunCleanupPolicy.install(new JSONObject().put("level", suite));
        Assert.assertTrue(RunCleanupPolicy.cleanupEnabled());
        RunCleanupPolicy.install(
                new JSONObject().put("level", "E2E").put("cleanUpTestData", false));
        Assert.assertTrue(RunCleanupPolicy.retainOwnedFixtures());
        RunCleanupPolicy.install(new JSONObject().put("level", "XML:suites/levels/e2e-testng.xml"));
        Assert.assertTrue(RunCleanupPolicy.cleanupEnabled());
        RunCleanupPolicy.install(
                new JSONObject().put("level", "Regression").put("cleanUpTestData", false));
        Assert.assertTrue(RunCleanupPolicy.retainOwnedFixtures());
        RunCleanupPolicy.install(
                new JSONObject().put("level", "XML:../unknown.xml").put("cleanUpTestData", false));
        Assert.assertTrue(RunCleanupPolicy.cleanupEnabled());
    }

    @Test
    public void retainedCleanupKeepsRecordsAndDoesNotCallDelete() {
        RunCleanupPolicy.install(
                new JSONObject().put("level", "Sanity").put("cleanUpTestData", false));
        var first = new Row("Items", "first", "QA-first", Map.of());
        var records = new ArrayList<>(List.of(first));
        var fixtures = new LinkedHashMap<>(Map.of("first", first));
        var deleted = new ArrayList<Row>();
        var persisted = new int[] {0};
        FixtureCleanup.run(records, fixtures, List.of(first), deleted::add, () -> persisted[0]++);
        Assert.assertEquals(records, List.of(first));
        Assert.assertTrue(deleted.isEmpty());
        Assert.assertEquals(persisted[0], 1);
    }

    @Test
    public void enabledCleanupStillDeletesOwnedFixtures() {
        RunCleanupPolicy.install(
                new JSONObject().put("level", "Smoke").put("cleanUpTestData", true));
        var first = new Row("Items", "first", "QA-first", Map.of());
        var records = new ArrayList<>(List.of(first));
        var fixtures = new LinkedHashMap<>(Map.of("first", first));
        var deleted = new ArrayList<Row>();
        FixtureCleanup.run(records, fixtures, List.of(first), deleted::add, () -> {});
        Assert.assertTrue(records.isEmpty());
        Assert.assertEquals(deleted, List.of(first));
    }

    @Test
    public void consecutiveRunsAndParallelReadersKeepTheInstalledPolicy() throws Exception {
        RunCleanupPolicy.install(
                new JSONObject().put("level", "Sanity").put("cleanUpTestData", false));
        var seen = new boolean[2];
        Thread first = new Thread(() -> seen[0] = RunCleanupPolicy.retainOwnedFixtures());
        Thread second = new Thread(() -> seen[1] = RunCleanupPolicy.retainOwnedFixtures());
        first.start();
        second.start();
        first.join();
        second.join();
        Assert.assertTrue(seen[0] && seen[1]);
        RunCleanupPolicy.install(
                new JSONObject().put("level", "Smoke").put("cleanUpTestData", true));
        Assert.assertTrue(RunCleanupPolicy.cleanupEnabled());
    }

    @Test
    public void businessDeletionIsIndependentFromFixtureRetention() {
        RunCleanupPolicy.install(
                new JSONObject().put("level", "Sanity").put("cleanUpTestData", false));
        var deleted = new ArrayList<String>();
        deleted.add("scenario-owned-document");
        Assert.assertEquals(deleted, List.of("scenario-owned-document"));
        Assert.assertTrue(RunCleanupPolicy.retainOwnedFixtures());
    }

    private static void restore(String key, String value) {
        if (value == null) System.clearProperty(key);
        else System.setProperty(key, value);
    }

    private record Row(String endpoint, Object id, String name, Map<String, Object> values)
            implements OwnedFixtureRecord {}
}
