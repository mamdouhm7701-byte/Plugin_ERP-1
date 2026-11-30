package SuiteSupport;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Local contracts only: no browser, application requests or Git commands. */
public final class CostV2SuiteContractTest {
    private static final String SUITE = "suites/features/cost-stock-v2-testng.xml";

    @Test
    public void studioDiscoversExactlyOneFocusedSuite() {
        var catalog = StudioSelections.catalog(Path.of(""));
        long matches = catalog.toList().stream()
                .map(value -> (Map<?, ?>) value)
                .filter(value -> SUITE.equals(value.get("path")))
                .peek(value -> Assert.assertEquals(value.get("label"), "Cost & Stock V2"))
                .count();
        Assert.assertEquals(matches, 1L);
        Assert.assertEquals(StudioSelections.suite(new JSONObject().put("suite", SUITE)), SUITE);
    }

    @Test
    public void focusedSelectionKeepsOnlyCostMethodsWithoutParallelRegression() throws Exception {
        for (int workers : new int[] {1, 3}) {
            var suites = XmlSuiteCatalog.plan(Path.of(""), SUITE, workers,
                    Files.createTempDirectory("cost-v2-selection-"));
            var classes = suites.stream().flatMap(s -> s.getTests().stream())
                    .flatMap(t -> t.getXmlClasses().stream()).toList();
            Assert.assertEquals(classes.size(), 5);
            Assert.assertEquals(classes.stream().map(c -> c.getName()).collect(java.util.stream.Collectors.toSet()),
                    java.util.Set.of("Purches.CostV2PurchaseSmoke", "Purches.CostV2PurchaseLifecycle",
                            "StoreTest.CostV2InventoryLifecycle", "CostCalculationV2.BranchLockProbe"));
            for (var type : classes) Assert.assertEquals(type.getIncludedMethods().size(),
                    type.getName().equals("Purches.CostV2PurchaseSmoke") ? 2 : 1);
            Assert.assertEquals(suites.size(), 1);
            var policies = suites.stream().flatMap(s -> s.getTests().stream())
                    .filter(t -> t.getXmlClasses().stream().anyMatch(c -> c.getName().equals("StoreTest.CostV2InventoryLifecycle")))
                    .map(t -> t.getLocalParameters().get("costPolicy")).collect(java.util.stream.Collectors.toSet());
            Assert.assertEquals(policies, java.util.Set.of("PricesAverage", "LastPrice"));
            Assert.assertEquals(suites.getFirst().getParallel(), org.testng.xml.XmlSuite.ParallelMode.NONE);
        }
    }

    @Test
    public void invalidCostSettingsAreRejectedBeforeOpeningBrowser() {
        for (var settings : java.util.List.<Map<String, Object>>of(
                Map.of(),
                Map.of("costPricePolicy", "Legacy", "immediatelyUpdateItemBalanceOnSales", true,
                        "immediatelyUpdateItemBalanceOnPurch", true),
                Map.of("costPricePolicy", "LastPrice", "immediatelyUpdateItemBalanceOnSales", "true",
                        "immediatelyUpdateItemBalanceOnPurch", true))) {
            Assert.expectThrows(IllegalArgumentException.class,
                    () -> BusinessBranchPreparation.prepareCostV2(null, null, Path.of(""),
                            Path.of("CostCalculationV2/evidence"), settings));
        }
    }

    @Test
    public void costStudioRequestUsesLocalHashesWithoutGitOrSecrets() {
        var policy = new Plugin_ERP.BranchProfiles.BusinessRunRequest(
                Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.PUBLIC,
                Plugin_ERP.BranchProfiles.BranchPolicies.DiscountLevel.TRANSACTION,
                Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy.NET_BASED,
                Plugin_ERP.BranchProfiles.BranchPolicies.StocktakingMethod.PERIODIC, false);
        var target = new BusinessRunTarget("Test", "CostV2",
                CostCalculationV2.CostV2Session.ORIGIN, "private-user", "private-password".toCharArray());
        try {
            var request = DesktopRunProcess.request(new BusinessRunDialog.Selection(policy,
                    RunCodeFingerprint.COST_V2_LEVEL, "LocalHeadless", target, 1, true));
            var fingerprint = request.getJSONObject("codeFingerprint");
            Assert.assertTrue(fingerprint.getBoolean("available"));
            Assert.assertEquals(fingerprint.getString("mode"), "LOCAL_COST_V2_NO_GIT");
            Assert.assertFalse(fingerprint.has("gitSha"));
            Assert.assertFalse(request.toString().contains("private-"));
            Assert.assertTrue(RunCodeFingerprint.differences(fingerprint,
                    RunCodeFingerprint.captureLocalCost(Path.of(""))).isEmpty());
            var changed = new JSONObject(fingerprint.toString());
            changed.getJSONObject("sourceSha256").put("CostCalculationV2/CostOracle", "changed");
            Assert.assertFalse(RunCodeFingerprint.differences(fingerprint, changed).isEmpty());
        } finally { target.clearSecrets(); }
    }
}
