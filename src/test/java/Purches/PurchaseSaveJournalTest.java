package Purches;

import Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class PurchaseSaveJournalTest {
    @Test
    public void unresolvedDiscountOrRejectionWaitRetainsAttemptForLateCommitRecovery() {
        verifyLateCommit(false);
    }

    @Test
    public void teardownRetainsAttemptBeforePendingWaitFails() {
        verifyLateCommit(true);
    }

    @Test
    public void classCleanupDoesNotDeleteDependenciesWhileUiWriteRemainsPending() {
        var api = new PurchaseFixtureApiStub();
        var data = new PurchaseTestData(api.driver());
        var item = data.item(1);
        String marker = "QA-PU-pending-cleanup";
        var values =
                PurchaseTestData.fields(
                        "notes",
                        marker,
                        "storeId",
                        data.store(1).id(),
                        "lines",
                        List.of(Map.of("itemId", item.id(), "unitId", data.unit(1).id())));
        var scenario = new Probe();
        scenario.page = new PendingPage(marker, values);
        scenario.data = data;
        scenario.marker = marker;
        var failure = Assert.expectThrows(AssertionError.class, scenario::cleanPurchasePage);
        Assert.assertTrue(failure.getCause() instanceof TimeoutException);
        Assert.assertSame(scenario.data, data);
        Assert.assertTrue(api.deletes.isEmpty());
        var stored = new LinkedHashMap<>(values);
        stored.put("id", "late-cleanup");
        api.records.put("late-cleanup", stored);
        // Simulate the later, settled recovery stage through the existing owned-data path.
        data.beginScenario();
        data.close();
        Assert.assertTrue(api.records.isEmpty());
    }

    @Test
    public void nextCaseCannotOverwriteThePreviousPendingCaptureOrCreateNewFixtures() {
        var api = new PurchaseFixtureApiStub();
        var data = new PurchaseTestData(api.driver());
        var item = data.item(1);
        String marker = "QA-PU-pending-next-case";
        var values =
                PurchaseTestData.fields(
                        "notes",
                        marker,
                        "storeId",
                        data.store(1).id(),
                        "lines",
                        List.of(Map.of("itemId", item.id(), "unitId", data.unit(1).id())));
        var page = new PendingPage(marker, values);
        var scenario = new Probe();
        scenario.browser(api.driver());
        scenario.page = page;
        scenario.data = data;
        scenario.marker = marker;
        int records = api.records.size();
        Assert.expectThrows(TimeoutException.class, scenario::beginPurchaseScenario);
        Assert.assertSame(scenario.page, page);
        Assert.assertEquals(scenario.marker, marker);
        Assert.assertEquals(api.records.size(), records);
        Assert.assertTrue(api.deletes.isEmpty());
        var stored = new LinkedHashMap<>(values);
        stored.put("id", "late-next-case");
        api.records.put("late-next-case", stored);
        data.beginScenario();
        Assert.assertTrue(data.documentIdentities().contains("Purchases/late-next-case"));
        data.close();
        Assert.assertTrue(api.records.isEmpty());
    }

    private void verifyLateCommit(boolean teardown) {
        var api = new PurchaseFixtureApiStub();
        var data = new PurchaseTestData(api.driver());
        data.beginScenario();
        var item = data.item(1);
        String marker = "QA-PU-journal-late-commit";
        var values =
                PurchaseTestData.fields(
                        "notes",
                        marker,
                        "storeId",
                        data.store(1).id(),
                        "lines",
                        List.of(Map.of("itemId", item.id(), "unitId", data.unit(1).id())));
        var page = new PendingPage(marker, values);
        var scenario = new Probe();
        scenario.page = page;
        scenario.data = data;
        scenario.marker = marker;
        Assert.expectThrows(
                TimeoutException.class,
                () -> {
                    if (teardown) scenario.finishPurchaseCase(null);
                    else scenario.awaitSaveOutcome();
                });
        Assert.assertEquals(page.saveClicks, 0, "Observing a pending write must never resubmit it");
        var stored = new LinkedHashMap<>(values);
        stored.put("id", "late-commit");
        api.records.put("late-commit", stored);
        data.beginScenario();
        Assert.assertTrue(data.documentIdentities().contains("Purchases/late-commit"));
        Assert.assertTrue(api.deletes.isEmpty(), "Recovery must adopt before cleanup");
        data.close();
        Assert.assertTrue(api.records.isEmpty());
        Assert.assertTrue(api.deletes.indexOf("late-commit") < api.deletes.indexOf(item.id()));
    }

    private static final class Probe extends PurchaseScenarioTest {
        void browser(WebDriver value) {
            driver = value;
        }

        protected PurchaseDocumentKind kind() {
            return PurchaseDocumentKind.INVOICE;
        }
    }

    private static final class PendingPage extends PurchaseModulePage {
        private final String marker;
        private final Map<String, Object> values;
        int saveClicks;

        PendingPage(String marker, Map<String, Object> values) {
            super(
                    (WebDriver)
                            Proxy.newProxyInstance(
                                    WebDriver.class.getClassLoader(),
                                    new Class<?>[] {WebDriver.class},
                                    (p, m, a) -> {
                                        if (m.getName().equals("findElements")) return List.of();
                                        throw new AssertionError(m.getName());
                                    }));
            this.marker = marker;
            this.values = values;
            ready.withTimeout(Duration.ZERO);
        }

        @Override
        protected Object js(String script, Object... args) {
            return false;
        }

        @Override
        public String puCaptureMarker() {
            return marker;
        }

        @Override
        public List<Map<String, Object>> puAttempts() {
            return List.of(Map.of("endpoint", "Purchases", "values", values));
        }

        @Override
        public List<Map<String, Object>> puSaves() {
            return List.of();
        }

        @Override
        public void puCloseAuxiliaryWindows(String main) {}

        @Override
        public void puSettled() {
            throw new TimeoutException("Request still pending");
        }

        @Override
        public void puSave(boolean print) {
            saveClicks++;
        }
    }
}
