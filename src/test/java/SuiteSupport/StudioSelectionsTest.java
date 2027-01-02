/* شرح الملف: يثبت اختيار الحزم الصحيحة وتطابق إعداداتها ومنع مسارات خارج دليل التشغيل. */
package SuiteSupport;

import java.nio.file.Files;
import java.nio.file.Path;
import org.json.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class StudioSelectionsTest {
    @org.testng.annotations.Test
    public void everyLocalCatalogSuiteSupportsExplicitRetention() {
        var catalog = StudioSelections.catalog(java.nio.file.Path.of(""));
        org.testng.Assert.assertTrue(catalog.length() > 0);
        String level = System.getProperty(TestSupport.RunCleanupPolicy.LEVEL);
        String enabled = System.getProperty(TestSupport.RunCleanupPolicy.ENABLED);
        try {
            for (int i = 0; i < catalog.length(); i++) {
                String path = catalog.getJSONObject(i).getString("path");
                var request = new org.json.JSONObject().put("level", "XML:" + path);
                TestSupport.RunCleanupPolicy.install(request);
                org.testng.Assert.assertTrue(TestSupport.RunCleanupPolicy.cleanupEnabled(), path);
                TestSupport.RunCleanupPolicy.install(request.put("cleanUpTestData", false));
                org.testng.Assert.assertTrue(
                        TestSupport.RunCleanupPolicy.retainOwnedFixtures(), path);
                TestSupport.RunCleanupPolicy.install(request.put("cleanUpTestData", true));
                org.testng.Assert.assertTrue(TestSupport.RunCleanupPolicy.cleanupEnabled(), path);
            }
        } finally {
            if (level == null) System.clearProperty(TestSupport.RunCleanupPolicy.LEVEL);
            else System.setProperty(TestSupport.RunCleanupPolicy.LEVEL, level);
            if (enabled == null) System.clearProperty(TestSupport.RunCleanupPolicy.ENABLED);
            else System.setProperty(TestSupport.RunCleanupPolicy.ENABLED, enabled);
        }
    }

    @org.testng.annotations.Test
    public void formerRootSelectionsResolveToExistingOrganizedFiles() throws Exception {
        var project = java.nio.file.Path.of("");
        var aliases =
                new org.json.JSONObject(
                        java.nio.file.Files.readString(
                                project.resolve("src/test/resources/suites/path-aliases.json")));
        for (String previous : aliases.keySet()) {
            String current = SuiteOrganization.canonicalPath(project, previous);
            org.testng.Assert.assertNotEquals(current, previous);
            org.testng.Assert.assertTrue(
                    java.nio.file.Files.isRegularFile(
                            project.resolve("src/test/resources").resolve(current)),
                    current);
            org.testng.Assert.assertFalse(
                    java.nio.file.Files.exists(
                            project.resolve("src/test/resources").resolve(previous)),
                    previous);
        }
    }

    static JSONObject input() {
        return new JSONObject()
                .put("environment", "Cloud")
                .put("tenant", "Demo")
                .put("activity", "RESTAURANT")
                .put("tax", "NET_BASED")
                .put("discount", "ITEMS")
                .put("stocktaking", "PERIODIC")
                .put("additionalTax", true)
                .put("workers", 3)
                .put("headless", true)
                .put("resourceProtection", false);
    }

    @Test
    public void exposesEveryExistingErpSuiteAndSeparateHrPackages() {
        var catalog = StudioSelections.catalog(Path.of(""));
        var organized = SuiteOrganization.entries(Path.of(""));
        var sprints =
                SprintMatrixListener.entries(Path.of("")).stream()
                        .map(XmlSuiteCatalog.Entry::path)
                        .toList();
        Assert.assertEquals(catalog.length(), organized.size() + sprints.size());
        for (Object row : catalog) {
            var entry = (JSONObject) row;
            String path = entry.getString("path");
            Assert.assertTrue(organized.containsKey(path) || sprints.contains(path), path);
            Assert.assertFalse(path.contains("/reviews/") || path.contains("/internal/"), path);
            Assert.assertEquals(StudioSelections.suite(input().put("suite", path)), path);
        }
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> StudioSelections.suite(input().put("suite", StudioSelections.MATRIX)));
    }

    @Test
    public void hrChoicesUseBothRunnersAndKeepTheirExistingMethods() throws Exception {
        Path project = Path.of("").toAbsolutePath();
        var catalog = StudioSelections.catalog(project);
        var hr =
                java.util.stream.IntStream.range(0, catalog.length())
                        .mapToObj(catalog::getJSONObject)
                        .filter(item -> StudioHrRun.MODULE.equals(item.optString("module")))
                        .toList();
        Assert.assertTrue(hr.size() > 10);
        Assert.assertTrue(
                hr.stream()
                        .anyMatch(
                                item ->
                                        item.getString("path")
                                                .equals("suites/hr/screens/all-testng.xml")));
        for (var entry : hr) {
            String path = entry.getString("path");
            Assert.assertEquals(StudioSelections.suite(input().put("suite", path)), path);
            Assert.assertTrue(entry.getBoolean("remote"));
            Assert.assertTrue(DesktopGitHubRequest.supported(path));
            var suites = StudioHrRun.plan(project, path);
            assertSerial(suites);
            var methods = BusinessRegressionMatrix.methods(suites);
            var organized = SuiteOrganization.entries(project).get(path);
            if (organized != null)
                Assert.assertEquals(methods.size(), organized.getInt("count"), path);
        }
        var regression =
                BusinessRegressionMatrix.methods(StudioHrRun.plan(project, StudioHrRun.REGRESSION));
        Assert.assertTrue(regression.size() > 100);
        Assert.assertTrue(
                regression.stream()
                        .anyMatch(m -> m.startsWith("HumanResourcesTest.HrEndToEndTest#")));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> StudioHrRun.plan(project, "suites/hr/screens/../../../smoke-testng.xml"));
        var run =
                new StudioSmokeRun(
                        Files.createTempDirectory("studio-hr-stop-"), StudioHrRun.REGRESSION);
        run.requestStop(true);
        Assert.assertTrue(run.snapshot().getBoolean("stopRequested"));
    }

    private static void assertSerial(java.util.List<org.testng.xml.XmlSuite> suites) {
        for (var suite : suites) {
            Assert.assertEquals(suite.getParallel(), org.testng.xml.XmlSuite.ParallelMode.NONE);
            Assert.assertEquals(suite.getThreadCount(), 1);
            Assert.assertEquals(suite.getDataProviderThreadCount(), 1);
            assertSerial(suite.getChildSuites());
        }
    }

    @Test
    public void hrAndErpPreferSuppliedTargetsAndOnlyFallBackWhenTheUrlIsAbsent() {
        for (String environment : java.util.List.of("Cloud", "Test")) {
            String tenant =
                    environment.equals("Cloud") ? "StudioHrContract" : "StudioHrContractTestURL";
            var properties =
                    java.util.Map.of(
                            tenant,
                            "https://configured.example.invalid/erp",
                            tenant + ".Username",
                            "contract-user",
                            tenant + ".Password",
                            "contract-password");
            var previous = new java.util.HashMap<String, String>();
            properties.forEach((key, value) -> previous.put(key, System.setProperty(key, value)));
            try {
                for (String suite :
                        java.util.List.of(
                                "suites/hr/screens/all-testng.xml",
                                "suites/levels/smoke-testng.xml")) {
                    var input =
                            input().put("suite", suite)
                                    .put("environment", environment)
                                    .put("tenant", tenant)
                                    .put("loginUrl", "https://override.example.invalid/erp");
                    var choice = ReactStudioServer.selection(input);
                    var saved = DesktopRunProcess.request(choice);
                    Assert.assertEquals(
                            saved.getString("url"), "https://override.example.invalid/erp");
                    String urlKey = environment.equals("Test") ? "TestURL" : tenant;
                    Assert.assertEquals(
                            choice.target().settings().get(urlKey), saved.getString("url"));
                    Assert.assertEquals(saved.getString("tenant"), tenant);
                    Assert.assertEquals(saved.getInt("workers"), 3);
                    Assert.assertFalse(saved.toString().contains("contract-password"));
                    input.put("loginUrl", "file:///not-a-login");
                    Assert.expectThrows(
                            IllegalArgumentException.class,
                            () -> ReactStudioServer.selection(input));
                    input.remove("loginUrl");
                    Assert.assertEquals(
                            ReactStudioServer.selection(input).target().description().get("url"),
                            "https://configured.example.invalid/erp");
                    input.put("tenant", "UnconfiguredStudioContract");
                    Assert.expectThrows(
                            IllegalArgumentException.class,
                            () -> ReactStudioServer.selection(input));
                }
            } finally {
                previous.forEach(
                        (key, value) -> {
                            if (value == null) System.clearProperty(key);
                            else System.setProperty(key, value);
                        });
                Plugin_ERP.Util.PropertyReader.loadProperties();
            }
        }
    }

    @Test
    public void salesListMatrixRunsEachActivityOnceWithItsOwnApplicableCases() throws Exception {
        var file = SalesListActivityMatrixListener.FILE;
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> StudioSelections.suite(input().put("suite", file)));
        var first = StudioSelections.draft(input()).business();
        var rounds =
                SalesListActivityMatrixListener.plan(
                        first, java.nio.file.Files.createTempDirectory("sales-list-matrix-"));
        Assert.assertEquals(rounds.size(), 5);
        Assert.assertEquals(rounds.getFirst().business(), first);
        Assert.assertEquals(
                rounds.stream().map(r -> r.business().activity()).distinct().count(), 5L);
        for (var round : rounds) {
            Assert.assertEquals(round.business().tax(), first.tax());
            Assert.assertEquals(round.business().discount(), first.discount());
            Assert.assertEquals(round.business().stocktaking(), first.stocktaking());
            Assert.assertEquals(
                    round.methods()
                            .contains(
                                    "Invoice.SalesListCoverageTest#paymentStatusesMatchOwnedAmounts"),
                    round.business().activity()
                            != Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.CAR_SHOWROOM);
            Assert.assertEquals(
                    round.methods().stream()
                            .anyMatch(m -> m.startsWith("SpecialSalesTest.RestaurantInvoiceTest#")),
                    round.business().activity() == first.activity());
            Assert.assertEquals(
                    round.methods()
                            .contains(
                                    "Invoice.CarShowroomSalesTest#chassisInvoiceMatchesOwnedSalesListFilters"),
                    round.business().activity()
                            == Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.CAR_SHOWROOM);
        }
    }

    @Test
    public void rejectsForgedPathsAndPreservesBusinessSettingsForGitHub() {
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> StudioSelections.suite(input().put("suite", "../ci-testng.xml")));
        var draft = StudioSelections.draft(input());
        Assert.assertTrue(draft.business().additionalTax());
        Assert.assertFalse(draft.resourceProtection());
        Assert.assertEquals(draft.workers(), 3);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> StudioSelections.draft(input().put("workers", 7)));
    }

    @Test
    public void matrixCompletionRequiresNonemptyConfirmedRounds() throws Exception {
        var output = java.nio.file.Files.createTempDirectory("studio-matrix-completion-");
        var summary =
                new JSONObject()
                        .put("plannedRounds", 2)
                        .put("complete", false)
                        .put("blocked", true);
        java.nio.file.Files.writeString(output.resolve("matrix-summary.json"), summary.toString());
        Assert.assertFalse(BusinessStabilityChild.matrixCompleted(output));
        summary.put("complete", true).put("blocked", false);
        java.nio.file.Files.writeString(output.resolve("matrix-summary.json"), summary.toString());
        Assert.assertTrue(BusinessStabilityChild.matrixCompleted(output));
        summary.put("plannedRounds", 0);
        java.nio.file.Files.writeString(output.resolve("matrix-summary.json"), summary.toString());
        Assert.assertFalse(BusinessStabilityChild.matrixCompleted(output));
    }

    @Test
    public void independentStockModesReachTheGitHubPayload() {
        for (boolean sales : new boolean[] {true, false})
            for (boolean purchases : new boolean[] {true, false}) {
                var input = input().put("directSales", sales).put("directPurchases", purchases);
                var draft = StudioSelections.draft(input);
                Assert.assertEquals(draft.business().directSales(), sales);
                Assert.assertEquals(draft.business().directPurchases(), purchases);
                var payload =
                        new DesktopGitHubRequest(
                                        "owner/repo",
                                        "codex/test",
                                        "hosted",
                                        "CostCalculationV2/suites/01-purchases-testng.xml",
                                        draft)
                                .payload()
                                .getJSONObject("inputs");
                Assert.assertEquals(payload.getBoolean("direct_sales"), sales);
                Assert.assertEquals(payload.getBoolean("direct_purchases"), purchases);
            }
    }

    @Test
    public void costPolicySurvivesTheStudioAndGitHubPayload() {
        for (String policy : java.util.List.of("PricesAverage", "LastPrice")) {
            var draft = StudioSelections.draft(input().put("costPolicy", policy));
            Assert.assertEquals(draft.business().costPolicy(), policy);
            var payload =
                    new DesktopGitHubRequest(
                                    "owner/repo",
                                    "codex/test",
                                    "hosted",
                                    "CostCalculationV2/suites/01-purchases-testng.xml",
                                    draft)
                            .payload()
                            .getJSONObject("inputs");
            Assert.assertEquals(payload.getString("cost_policy"), policy);
        }
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> StudioSelections.draft(input().put("costPolicy", "unsupported")));
    }
}
