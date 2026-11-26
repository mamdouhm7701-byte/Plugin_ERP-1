package SuiteSupport;

import Plugin_ERP.Util.FixtureSharingSettings;

import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.*;

import java.nio.file.*;
import java.util.*;

public final class NonHrPerformanceContractsTest {
    private static final List<String> MASTERS =
            List.of(
                    "CarColors",
                    "CastingTypes",
                    "CementTypes",
                    "MaxTemperatures",
                    "ConcreteCars",
                    "ConcreteDrivers",
                    "ConcreteProjects");

    private List<String> cases(List<XmlSuite> suites) {
        var result = new ArrayList<String>();
        for (var suite : suites) {
            for (var test : suite.getTests())
                for (var type : test.getXmlClasses())
                    for (String method : BusinessLevelContracts.methods(type))
                        result.add(type.getName() + "#" + method);
            result.addAll(cases(suite.getChildSuites()));
        }
        Collections.sort(result);
        return result;
    }

    @Test
    public void threeBrowsersKeepEverySmokeSanityE2eAndAffectedXmlCase() throws Exception {
        String previous = System.getProperty(FixtureSharingSettings.MASTER_PARALLEL);
        Path output = Files.createTempDirectory("non-hr-entrypoints-");
        try {
            for (String level : List.of("Smoke", "Sanity", "E2E")) {
                System.setProperty(FixtureSharingSettings.MASTER_PARALLEL, "false");
                var baseline =
                        NativeInteractiveSuiteListener.buildSuites(
                                Path.of(""), level, 1, output.resolve(level + "-serial"));
                System.setProperty(FixtureSharingSettings.MASTER_PARALLEL, "true");
                var parallel =
                        NativeInteractiveSuiteListener.buildSuites(
                                Path.of(""), level, 3, output.resolve(level + "-parallel"));
                Assert.assertEquals(cases(parallel), cases(baseline), level);
                Assert.assertFalse(
                        cases(parallel).stream()
                                .anyMatch(
                                        value ->
                                                value.contains("HumanResources")
                                                        || value.contains(".Hr")));
            }
            for (String suite :
                    List.of(
                            "additional/internal/reviews/business/concrete/concrete-master-list-review-testng.xml",
                            "additional/internal/reviews/business/concrete/concrete-extended-master-lists-review-testng.xml",
                            "additional/internal/reviews/business/carshowroom/car-color-list-review-testng.xml",
                            "suites/modules/purchases/purchase-list-testng.xml")) {
                // Resolve only files actually present; no live TestNG execution occurs.
                Path path = Path.of("src/test/resources", suite);
                Assert.assertTrue(
                        Files.isRegularFile(path), "Missing affected entry point: " + path);
                var expected = ParallelSuitePlanner.selected(path);
                System.setProperty(FixtureSharingSettings.MASTER_PARALLEL, "true");
                ParallelSuitePlanner.plan(path, output.resolve(suite), 3, Set.of());
                var actual = new LinkedHashMap<String, List<String>>();
                for (String stage : List.of("parallel", "exclusive"))
                    ParallelSuitePlanner.selected(output.resolve(suite).resolve(stage + ".xml"))
                            .forEach(
                                    (key, value) -> {
                                        Assert.assertFalse(actual.containsKey(key));
                                        actual.put(key, value);
                                    });
                Assert.assertEquals(actual, expected, suite);
            }
        } finally {
            if (previous == null) System.clearProperty(FixtureSharingSettings.MASTER_PARALLEL);
            else System.setProperty(FixtureSharingSettings.MASTER_PARALLEL, previous);
        }
    }

    @Test
    public void optionalParallelismChangesOnlyTheSevenReviewedReadOnlyClasses() {
        String previous = System.getProperty(FixtureSharingSettings.MASTER_PARALLEL);
        try {
            for (boolean enabled : List.of(false, true)) {
                System.setProperty(
                        FixtureSharingSettings.MASTER_PARALLEL, Boolean.toString(enabled));
                for (String master : MASTERS)
                    Assert.assertEquals(
                            BranchIsolationListener.independent(
                                    "CoverageTest." + master + "ListValuesTest"),
                            enabled);
                for (String unsafe :
                        List.of(
                                "SpecialSalesTest.PointOfSaleTest",
                                "GenralAccountantTest.VoucherContentTest",
                                "FinancialMovementsTest.FinancialTypedListValuesTest",
                                "CoverageTest.ConcreteCarsTest",
                                "HumanResourcesTest.HrReportsTest"))
                    Assert.assertFalse(BranchIsolationListener.independent(unsafe));
                Assert.assertTrue(
                        BranchIsolationListener.independent("Invoice.SalesListCoverageTest"));
            }
        } finally {
            if (previous == null) System.clearProperty(FixtureSharingSettings.MASTER_PARALLEL);
            else System.setProperty(FixtureSharingSettings.MASTER_PARALLEL, previous);
        }
    }

    @Test
    public void studioForwardsAndRecordsFallbacksAndRejectsChangedReplaySettings() {
        var input =
                new JSONObject()
                        .put("masterBrowseScope", "case")
                        .put("purchaseFilterScope", "class")
                        .put("parallelActivityMasters", true);
        var options = StudioRunOptions.from(input);
        var command =
                DesktopRunProcess.studioCommand(Path.of("target/offline-only"), "unused", options);
        Assert.assertTrue(command.contains("-Dfixture.master.browse.scope=case"));
        Assert.assertTrue(command.contains("-Dfixture.purchase.filters.scope=class"));
        Assert.assertTrue(command.contains("-Dsuite.activityMasters.parallel=true"));
        Assert.assertFalse(
                command.stream()
                        .anyMatch(value -> value.startsWith("-Dfixture.purchase.browse.scope=")));
        Assert.assertEquals(StudioRunOptions.from(options.json()), options);
        var saved =
                new JSONObject(input.toString())
                        .put("sharingSettingsVersion", FixtureSharingSettings.VERSION)
                        .put("sharingSettings", new JSONObject(options.sharingSettings()));
        for (String key :
                List.of("masterBrowseScope", "purchaseFilterScope", "parallelActivityMasters")) {
            var changed = new JSONObject(input.toString());
            changed.put(
                    key,
                    key.equals("parallelActivityMasters")
                            ? false
                            : key.equals("masterBrowseScope") ? "class" : "case");
            Assert.expectThrows(
                    IllegalArgumentException.class,
                    () -> StudioFailedReplay.validateSelection(changed, saved));
        }
        var legacy = new JSONObject(saved.toString()).put("sharingSettingsVersion", 3);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> StudioFailedReplay.validateSelection(input, legacy));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> StudioRunOptions.from(new JSONObject().put("masterBrowseScope", "all")));
    }

    @Test
    public void newScopeDefaultsFallbacksAndInvalidValuesAreExplicit() {
        var previous = new HashMap<String, String>();
        var keys =
                List.of(
                        "fixture.dataset.scope",
                        FixtureSharingSettings.MASTER_BROWSE,
                        FixtureSharingSettings.PURCHASE_FILTERS);
        keys.forEach(
                key -> {
                    previous.put(key, System.getProperty(key));
                    System.clearProperty(key);
                });
        try {
            Assert.assertTrue(FixtureSharingSettings.sharedMasterBrowse());
            Assert.assertFalse(FixtureSharingSettings.sharedPurchaseFilters());
            System.setProperty(FixtureSharingSettings.PURCHASE_FILTERS, "class");
            Assert.assertTrue(FixtureSharingSettings.sharedPurchaseFilters());
            System.setProperty("fixture.dataset.scope", "case");
            Assert.assertFalse(FixtureSharingSettings.sharedMasterBrowse());
            Assert.assertFalse(FixtureSharingSettings.sharedPurchaseFilters());
            System.clearProperty("fixture.dataset.scope");
            System.setProperty(FixtureSharingSettings.MASTER_BROWSE, "all");
            Assert.expectThrows(
                    IllegalArgumentException.class, FixtureSharingSettings::sharedMasterBrowse);
            System.clearProperty(FixtureSharingSettings.MASTER_BROWSE);
            System.setProperty(FixtureSharingSettings.PURCHASE_FILTERS, "all");
            Assert.expectThrows(
                    IllegalArgumentException.class, FixtureSharingSettings::sharedPurchaseFilters);
        } finally {
            previous.forEach(
                    (key, value) -> {
                        if (value == null) System.clearProperty(key);
                        else System.setProperty(key, value);
                    });
        }
    }
}
