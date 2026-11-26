package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.Util.FixtureSharingSettings;

import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.*;

import java.nio.file.*;
import java.util.*;

public final class MinPerfEvidenceTest {
    @Test
    public void measuredPolicyEvidenceNamesOnlyTheQualifiedCases() {
        var settings = new JSONObject(FixtureSharingSettings.studioSnapshot(true, "case"));
        var sales = settings.getJSONObject("salesBrowse");
        Assert.assertEquals(sales.getString("scope"), FixtureSharingSettings.MEASURED);
        Assert.assertEquals(sales.getString("qualifiedClass"), "Invoice.SalesListCoverageTest");
        Assert.assertEquals(sales.getJSONArray("qualifiedMethods").length(), 7);
        Assert.assertEquals(sales.getString("qualifiedScope"), "class");
        Assert.assertEquals(sales.getString("otherScope"), "case");
        Assert.assertEquals(settings.getJSONObject("purchaseBrowse").getString("scope"), "case");
        Assert.assertEquals(settings.getJSONObject("pagination").getString("scope"), "case");
    }

    @Test
    public void savedMatrixSharingIsReadableWithoutRewritingHistoricalEvidence() throws Exception {
        Path folder = Files.createTempDirectory("min-perf-matrix-sharing-");
        String matrix =
                new JSONObject()
                        .put(
                                "sharingSettings",
                                new JSONObject(FixtureSharingSettings.studioSnapshot(true, "case")))
                        .toString();
        Files.writeString(folder.resolve("matrix-summary.json"), matrix);
        Assert.assertTrue(
                StudioFailedReplay.sharingSettings(folder)
                        .getJSONObject("salesBrowse")
                        .getString("scope")
                        .equals(FixtureSharingSettings.MEASURED));
        var effective =
                new JSONObject()
                        .put(
                                "sharingSettings",
                                new JSONObject(
                                        FixtureSharingSettings.studioSnapshot(false, "case")));
        Files.writeString(folder.resolve("effective-settings.json"), effective.toString());
        Assert.assertTrue(
                StudioFailedReplay.sharingSettings(folder)
                        .getJSONObject("salesBrowse")
                        .getString("scope")
                        .equals("case"));
        Assert.assertEquals(Files.readString(folder.resolve("matrix-summary.json")), matrix);
    }

    @Test
    public void childChecksActualSettingsBeforeReplayPreparation() {
        var input =
                new JSONObject()
                        .put("rerunContexts", new org.json.JSONArray())
                        .put(
                                "expectedSharingSettings",
                                new JSONObject(FixtureSharingSettings.snapshot()));
        BusinessStabilityChild.validateSharing(input);
        input.getJSONObject("expectedSharingSettings")
                .getJSONObject("purchaseBrowse")
                .put("scope", "impossible-scope");
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> BusinessStabilityChild.validateSharing(input));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        BusinessStabilityChild.validateSharing(
                                new JSONObject().put("rerunContexts", new org.json.JSONArray())));
    }

    @Test
    public void unsupportedRemoteSharingIsRejectedBeforeDispatchOrStateChange() {
        var run = new StudioGitHubRun(new DesktopGitHubClient());
        try {
            for (var input :
                    List.of(
                            new JSONObject().put("shareSalesBrowseData", true),
                            new JSONObject().put("paginationScope", "class"))) {
                Assert.expectThrows(IllegalArgumentException.class, () -> run.start(input));
                Assert.assertFalse(run.active());
            }
        } finally {
            run.close();
        }
    }

    @Test
    public void replayRejectsLegacyAndChangedEffectiveSharing() {
        var saved = new JSONObject().put("shareSalesBrowseData", true);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        StudioFailedReplay.validateSelection(
                                new JSONObject(saved.toString()), saved));
        saved.put("sharingSettingsVersion", FixtureSharingSettings.VERSION)
                .put(
                        "sharingSettings",
                        new JSONObject(FixtureSharingSettings.studioSnapshot(true, "case")));
        StudioFailedReplay.validateSelection(new JSONObject(saved.toString()), saved);
        var legacy = new JSONObject(saved.toString()).put("sharingSettingsVersion", 2);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        StudioFailedReplay.validateSelection(
                                new JSONObject(legacy.toString()), legacy));
        saved.getJSONObject("sharingSettings")
                .getJSONObject("purchaseBrowse")
                .put("scope", "class");
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        StudioFailedReplay.validateSelection(
                                new JSONObject(saved.toString()), saved));
    }

    @Test
    public void xmlEvidenceDescribesActualPlannedCeilingWithoutChangingMethods() throws Exception {
        Path output = Files.createTempDirectory("min-perf-xml-");
        var suites =
                XmlSuiteCatalog.plan(
                        Path.of(""), "suites/modules/sales/under-review-testng.xml", 3, output);
        var evidence = new JSONObject(Files.readString(output.resolve("xml-selection.json")));
        Assert.assertEquals(
                evidence.getInt("selectedBrowsers"), RunSettingsEvidence.plannedBrowsers(suites));
        Assert.assertTrue(RunSettingsEvidence.plannedBrowsers(suites) > 1);
    }

    @Test
    public void finalSettingsKeepLimitsAndSharingWithoutPersistingPrivateTargetValues()
            throws Exception {
        Path output = Files.createTempDirectory("min-perf-settings-");
        var business =
                new BusinessRunRequest(
                        ActivityType.PUBLIC,
                        DiscountLevel.TRANSACTION,
                        TaxPolicy.NET_BASED,
                        StocktakingMethod.PERIODIC,
                        false);
        var choice =
                new BusinessRunDialog.Selection(
                        business,
                        "Smoke",
                        "LocalHeadless",
                        new BusinessRunTarget(
                                "Cloud",
                                "Demo",
                                "https://private.invalid",
                                "private-user",
                                "private-secret".toCharArray()),
                        3);
        var profile =
                BranchProfiles.load("demo-concrete-reference", Path.of("config/branch-profiles"))
                        .orElseThrow();
        var suite = new XmlSuite();
        var test = new XmlTest(suite);
        test.setXmlClasses(List.of(new XmlClass(WorkerResourcePolicyTest.class)));
        RunSettingsEvidence.write(output, choice, profile, 2, 2, List.of(suite));
        String text = Files.readString(output.resolve("effective-settings.json"));
        var evidence = new JSONObject(text);
        Assert.assertEquals(evidence.getInt("requestedBrowsers"), 3);
        Assert.assertEquals(evidence.getInt("workers"), 2);
        Assert.assertEquals(evidence.getInt("plannedBrowserLimit"), 1);
        Assert.assertEquals(
                evidence.getJSONArray("reductionReasons").toList(), List.of("resourceProtection"));
        Assert.assertTrue(evidence.getJSONObject("sharingSettings").has("purchaseBrowse"));
        Assert.assertTrue(Files.isRegularFile(output.resolve("selection-manifest.json")));
        for (String privateValue : List.of("private.invalid", "private-user", "private-secret"))
            Assert.assertFalse(text.contains(privateValue));
    }
}
