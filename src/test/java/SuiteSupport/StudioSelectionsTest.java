/* شرح الملف: يثبت اختيار الحزم الصحيحة وتطابق إعداداتها ومنع مسارات خارج دليل التشغيل. */
package SuiteSupport;

import org.json.*;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.file.Files;
import java.nio.file.Path;

public final class StudioSelectionsTest {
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
        for (var entry : XmlSuiteCatalog.load(Path.of(""))) {
            Assert.assertEquals(
                    StudioSelections.suite(input().put("suite", entry.path())), entry.path());
            Assert.assertFalse(entry.path().startsWith("hr-"));
        }
        Assert.assertEquals(
                catalog.length(),
                XmlSuiteCatalog.load(Path.of("")).size()
                        + StudioHrRun.entries(Path.of("")).size()
                        + 2);
        Assert.assertEquals(
                StudioSelections.suite(input().put("suite", StudioSelections.MATRIX)),
                StudioSelections.MATRIX);
    }

    @Test
    public void hrChoicesAreLocalSerialAndKeepTheirExistingMethods() throws Exception {
        Path project = Path.of("").toAbsolutePath();
        var catalog = StudioSelections.catalog(project);
        var hr =
                java.util.stream.IntStream.range(0, catalog.length())
                        .mapToObj(catalog::getJSONObject)
                        .filter(item -> item.optBoolean("hr"))
                        .toList();
        Assert.assertTrue(hr.size() > 10);
        Assert.assertTrue(
                hr.stream()
                        .anyMatch(item -> item.getString("path").equals(StudioHrRun.REGRESSION)));
        for (var entry : hr) {
            String path = entry.getString("path");
            Assert.assertEquals(StudioSelections.suite(input().put("suite", path)), path);
            Assert.assertFalse(entry.getBoolean("remote"));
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
        Assert.expectThrows(IllegalArgumentException.class, () -> run.requestStop(true));
        run.requestStop(false);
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
    public void hrSelectionUsesChosenCloudAndTestTargetsAndKeepsSecretsOutOfTheRequest() {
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
                var input =
                        input().put("suite", StudioHrRun.REGRESSION)
                                .put("environment", environment)
                                .put("tenant", tenant);
                var defaultChoice = ReactStudioServer.selection(input);
                Assert.assertEquals(
                        defaultChoice.target().description().get("url"),
                        "https://configured.example.invalid/erp");
                input.put("loginUrl", "https://override.example.invalid:8443/erp/#/login");
                var choice = ReactStudioServer.selection(input);
                var saved = DesktopRunProcess.request(choice);
                Assert.assertEquals(
                        saved.getString("url"), "https://override.example.invalid:8443/erp");
                Assert.assertEquals(saved.getString("tenant"), tenant);
                Assert.assertEquals(saved.getInt("workers"), 1);
                Assert.assertFalse(saved.toString().contains("contract-password"));
                String prefix = environment.equals("Cloud") ? tenant : "Test";
                Assert.assertEquals(
                        choice.target().settings().get(prefix + ".Username"), "contract-user");
                input.put("loginUrl", "https://user:secret@override.example.invalid");
                Assert.expectThrows(
                        IllegalArgumentException.class, () -> ReactStudioServer.selection(input));
                System.clearProperty(tenant);
                input.put("loginUrl", "https://override.example.invalid/erp");
                Assert.assertEquals(
                        ReactStudioServer.selection(input).target().description().get("tenant"),
                        tenant);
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
        Assert.assertEquals(StudioSelections.suite(input().put("suite", file)), file);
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
}
