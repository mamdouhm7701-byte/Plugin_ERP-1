package TestSupport;

import org.testng.Assert;
import org.testng.annotations.*;

import java.util.*;

public final class ReadOnlyMasterFixturesTest {
    private final Map<String, String> previous = new HashMap<>();

    @BeforeMethod
    public void isolateProperties() {
        for (String key : List.of("fixture.dataset.scope", "fixture.master.browse.scope")) {
            previous.put(key, System.getProperty(key));
            System.clearProperty(key);
        }
    }

    @AfterMethod(alwaysRun = true)
    public void restoreProperties() {
        previous.forEach(
                (key, value) -> {
                    if (value == null) System.clearProperty(key);
                    else System.setProperty(key, value);
                });
    }

    @DataProvider
    public Object[][] endpoints() {
        return new Object[][] {
            {"CarColors"},
            {"CarTypes"},
            {"TaxTypes"},
            {"MediatorSystems"},
            {"CastingTypes"},
            {"CementTypes"},
            {"MaxTemperatures"},
            {"Cars"},
            {"Drivers"},
            {"Projects"}
        };
    }

    @Test(dataProvider = "endpoints")
    public void sixBrowseCasesCreateAndDeleteOnlyTwoOwnedRecords(String endpoint) {
        var api = new BasicDataFixturesApiStub();
        api.records.put("foreign", Map.of("id", "foreign", "arabicName", "Existing business data"));
        var ids = new HashSet<Object>();
        try (var data = new BasicDataFixtures(api.driver())) {
            for (int i = 0; i < 6; i++) {
                data.beginScenario();
                for (String key : List.of("one", "two"))
                    ids.add(
                            data.readOnlyMasters()
                                    .fixture(key, endpoint, () -> Map.of("type", "reference"))
                                    .id());
                data.readOnlyMasters().verify();
            }
            Assert.assertEquals(ids.size(), 2);
            data.close();
            Assert.assertEquals(api.records.keySet(), Set.of("foreign"));
            Assert.assertEquals(api.deletes.size(), 2);
            Assert.assertTrue(api.deletes.containsAll(ids));
        }
    }

    @Test
    public void explicitCaseAndGlobalCaseKeepSeparateRecordsAndMutableFixturesStaySeparate() {
        for (String property : List.of("fixture.master.browse.scope", "fixture.dataset.scope")) {
            System.setProperty("fixture.master.browse.scope", "class");
            System.setProperty(property, "case");
            var api = new BasicDataFixturesApiStub();
            try (var data = new BasicDataFixtures(api.driver())) {
                data.beginScenario();
                var first = data.readOnlyMasters().fixture("one", "Cars", Map::of);
                var mutable = data.fixture("editable", "CarColors", Map.of());
                data.beginScenario();
                Assert.assertNotEquals(
                        data.readOnlyMasters().fixture("one", "Cars", Map::of).id(), first.id());
                Assert.assertNotEquals(
                        data.fixture("editable", "CarColors", Map.of()).id(), mutable.id());
                data.close();
                Assert.assertTrue(api.records.isEmpty());
            }
            System.clearProperty(property);
        }
    }

    @Test
    public void changingValuesIdentityCodeOrRemovingRecordIsDetected() {
        for (String field : List.of("arabicName", "code", "plateNumber", "missing")) {
            var api = new BasicDataFixturesApiStub();
            try (var data = new BasicDataFixtures(api.driver())) {
                data.beginScenario();
                var record =
                        data.readOnlyMasters()
                                .fixture("one", "Cars", () -> Map.of("plateNumber", "123"));
                var original = new LinkedHashMap<>(api.records.get(record.id()));
                if (field.equals("missing")) api.records.remove(record.id());
                else api.records.get(record.id()).put(field, "changed");
                Assert.expectThrows(AssertionError.class, () -> data.readOnlyMasters().verify());
                api.records.put(record.id().toString(), original);
            }
        }
    }

    @Test
    public void changedBranchAndUnreviewedEndpointsCannotReuseMasters() {
        var api = new BasicDataFixturesApiStub();
        try (var data = new BasicDataFixtures(api.driver())) {
            Assert.expectThrows(
                    IllegalArgumentException.class,
                    () -> data.readOnlyMasters().fixture("bank", "Banks", Map::of));
            data.readOnlyMasters().fixture("one", "Cars", Map::of);
            api.activeBranch = "foreign-branch";
            try {
                Assert.expectThrows(AssertionError.class, () -> data.readOnlyMasters().verify());
            } finally {
                api.activeBranch = "branch-test";
            }
        }
    }

    @Test
    public void reusedRecordsRemainJournaledWhenCleanupFails() throws Exception {
        var api = new BasicDataFixturesApiStub();
        var data = new BasicDataFixtures(api.driver());
        var record = data.readOnlyMasters().fixture("one", "Cars", Map::of);
        api.crashAtDelete = 1;
        Assert.expectThrows(Error.class, data::close);
        Assert.assertTrue(api.records.containsKey(record.id()));
        String suffix = record.name().substring(record.name().length() - 12);
        var journal = java.nio.file.Path.of("target", "basic-data-fixtures", suffix + ".json");
        Assert.assertTrue(java.nio.file.Files.readString(journal).contains(record.id().toString()));
        api.crashAtDelete = 0;
        data.close();
        Assert.assertTrue(api.records.isEmpty());
    }

    @Test
    public void separateOwnersNeverShareRecordsAndCrossThreadAccessIsRejected() throws Exception {
        var api = new BasicDataFixturesApiStub();
        try (var first = new BasicDataFixtures(api.driver());
                var second = new BasicDataFixtures(api.driver())) {
            var owned = first.readOnlyMasters().fixture("one", "Cars", Map::of);
            Assert.assertNotEquals(
                    second.readOnlyMasters().fixture("one", "Cars", Map::of).id(), owned.id());
            var crossThread =
                    new java.util.concurrent.FutureTask<Void>(
                            () -> {
                                first.readOnlyMasters().verify();
                                return null;
                            });
            new Thread(crossThread, "offline-fixture-thread-guard").start();
            var failure =
                    Assert.expectThrows(
                            java.util.concurrent.ExecutionException.class,
                            () -> crossThread.get(5, java.util.concurrent.TimeUnit.SECONDS));
            Assert.assertTrue(failure.getCause() instanceof IllegalStateException);
            first.readOnlyMasters().verify();
        }
        Assert.assertTrue(api.records.isEmpty());
    }
}
