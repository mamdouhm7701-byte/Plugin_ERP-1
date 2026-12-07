/* شرح الملف: مراجعة ترتيب تنظيف البيانات، وحفظ السجل الأب إذا تعذّر حذف سجل تابع له، ثم استكمال المحاولة لاحقًا. */
package TestSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class FixtureCleanupTest {
    private record Row(String endpoint, Object id, String name, Map<String, Object> values)
            implements OwnedFixtureRecord {}

    @Test
    public void successfulCleanupPersistsEachRemovalWithoutRewritingIdenticalFinalState() {
        var first = new Row("Items", "first", "QA-first", Map.of());
        var second = new Row("Items", "second", "QA-second", Map.of());
        var records = new ArrayList<>(List.of(first, second));
        var fixtures = new LinkedHashMap<>(Map.of("first", first, "second", second));
        var snapshots = new ArrayList<List<Row>>();
        FixtureCleanup.run(
                records,
                fixtures,
                List.of(second, first),
                r -> {},
                () -> snapshots.add(List.copyOf(records)));
        Assert.assertEquals(snapshots, List.of(List.of(first), List.of()));
        FixtureCleanup.run(
                records, fixtures, List.of(), r -> {}, () -> snapshots.add(List.copyOf(records)));
        Assert.assertEquals(snapshots.size(), 3, "Empty recovery must still persist confirmation");
    }

    @Test
    public void removesOwnedRowsInProvidedOrderAndPersistsProgress() {
        var parent = new Row("Items", "parent", "QA-parent", Map.of());
        var child = new Row("Sales", "child", "QA-child", Map.of("itemId", "parent"));
        var records = new ArrayList<>(List.of(parent, child));
        var fixtures = new LinkedHashMap<>(Map.of("parent", parent, "child", child));
        var removed = new ArrayList<Object>();
        FixtureCleanup.run(
                records, fixtures, List.of(child, parent), r -> removed.add(r.id()), () -> {});
        Assert.assertEquals(removed, List.of("child", "parent"));
        Assert.assertTrue(records.isEmpty());
        Assert.assertTrue(fixtures.isEmpty());
    }

    @Test
    public void failedChildKeepsItsParentUntilRetryAndNeverDeletesOtherRowsTwice() {
        var parent = new Row("Items", "parent", "QA-parent", Map.of());
        var child = new Row("Sales", "child", "QA-child", Map.of("itemId", "parent"));
        var independent = new Row("Units", "unit", "QA-unit", Map.of());
        var records = new ArrayList<>(List.of(parent, child, independent));
        var fixtures =
                new LinkedHashMap<>(Map.of("parent", parent, "child", child, "unit", independent));
        var removed = new ArrayList<Object>();
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        FixtureCleanup.run(
                                records,
                                fixtures,
                                List.of(independent, child, parent),
                                r -> {
                                    if (r.equals(child)) throw new AssertionError("blocked");
                                    removed.add(r.id());
                                },
                                () -> {}));
        Assert.assertEquals(removed, List.of("unit"));
        Assert.assertEquals(records, List.of(parent, child));
        Assert.assertFalse(fixtures.containsKey("unit"));
        FixtureCleanup.run(
                records, fixtures, List.of(child, parent), r -> removed.add(r.id()), () -> {});
        Assert.assertEquals(removed, List.of("unit", "child", "parent"));
        Assert.assertTrue(records.isEmpty());
    }

    @Test
    public void aFailedChildPreservesTheSharedParentAfterTheOtherChildIsRemoved() {
        var parent = new Row("Accounts", "main", "QA-main", Map.of());
        var first = new Row("Accounts", "first", "QA-first", Map.of("parentId", "main"));
        var second = new Row("Accounts", "second", "QA-second", Map.of("parentId", "main"));
        var records = new ArrayList<>(List.of(parent, first, second));
        var fixtures =
                new LinkedHashMap<>(Map.of("main", parent, "first", first, "second", second));
        var removed = new ArrayList<Object>();
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        FixtureCleanup.run(
                                records,
                                fixtures,
                                List.of(second, first, parent),
                                row -> {
                                    if (row.equals(first))
                                        throw new AssertionError("Child is still in use");
                                    removed.add(row.id());
                                },
                                () -> {}));
        Assert.assertEquals(removed, List.of("second"));
        Assert.assertEquals(records, List.of(parent, first));
        FixtureCleanup.run(
                records, fixtures, List.of(first, parent), row -> removed.add(row.id()), () -> {});
        Assert.assertEquals(removed, List.of("second", "first", "main"));
        Assert.assertTrue(records.isEmpty());
    }

    @Test
    public void cyclicDependenciesRemainRecordedWhenNeitherCanBeRemoved() {
        var first = new Row("Items", "first", "QA-first", Map.of("otherId", "second"));
        var second = new Row("Items", "second", "QA-second", Map.of("otherId", "first"));
        var records = new ArrayList<>(List.of(first, second));
        var fixtures = new LinkedHashMap<>(Map.of("first", first, "second", second));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        FixtureCleanup.run(
                                records,
                                fixtures,
                                List.of(first, second),
                                r -> {
                                    throw new AssertionError("blocked");
                                },
                                () -> {}));
        Assert.assertEquals(records.size(), 2);
        Assert.assertEquals(fixtures.size(), 2);
    }

    @Test
    public void retainsNestedDeleteEvidenceAndIndependentFailuresWithoutRemovingParents() {
        var parent = new Row("Stores", "parent", "QA-parent", Map.of());
        var first = new Row("Sales", "first", "QA-first", Map.of("storeId", "parent"));
        var second = new Row("Sales", "second", "QA-second", Map.of("storeId", "parent"));
        var records = new ArrayList<>(List.of(parent, first, second));
        var fixtures =
                new LinkedHashMap<>(Map.of("parent", parent, "first", first, "second", second));
        var network = new IllegalStateException("Network Error during readback");
        var uncertain = new AssertionError("Delete outcome unknown; no second DELETE", network);
        var server = new IllegalStateException("HTTP 500");
        var removed = new ArrayList<Object>();
        var persisted = new int[1];
        var failure =
                Assert.expectThrows(
                        AssertionError.class,
                        () ->
                                FixtureCleanup.run(
                                        records,
                                        fixtures,
                                        List.of(first, second, parent),
                                        row -> {
                                            removed.add(row.id());
                                            if (row.equals(first)) throw uncertain;
                                            throw server;
                                        },
                                        () -> persisted[0]++));
        Assert.assertSame(failure.getCause(), uncertain);
        Assert.assertSame(failure.getCause().getCause(), network);
        Assert.assertEquals(failure.getSuppressed(), new Throwable[] {server});
        Assert.assertEquals(removed, List.of("first", "second"));
        Assert.assertEquals(records, List.of(parent, first, second));
        Assert.assertEquals(fixtures.size(), 3);
        Assert.assertTrue(persisted[0] > 0);
    }
}
