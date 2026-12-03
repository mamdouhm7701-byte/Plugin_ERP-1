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

    @Test public void costPreflightPreservesMalformedJournalBeforeBranchCreation()throws Exception{
        Path root=Files.createTempDirectory("cost-preflight-");
        Path journal=Files.createDirectories(root.resolve("target/purchase-fixtures")).resolve("interrupted.json");
        byte[] bytes=new byte[2118];Files.write(journal,bytes);
        Assert.expectThrows(org.json.JSONException.class,()->BusinessBranchPreparation.verifyCostV2CleanupReadable(root));
        Assert.assertEquals(Files.readAllBytes(journal),bytes);
    }

    @Test
    public void historyCannotExpandAnExactCostScopeIntoTheFullSuite() throws Exception {
        Path project=Files.createTempDirectory("cost-scoped-history-");
        String id=java.util.UUID.randomUUID().toString();
        Path runs=StudioRunHistory.runs(project);
        Path folder=Files.createDirectories(runs.resolve(id));
        var saved=new JSONObject().put("level",RunCodeFingerprint.COST_V2_LEVEL)
                .put("costV2TestNames",new org.json.JSONArray().put("Cost and stock purchase lifecycle"))
                .put("costV2PurchaseScope","linked-only").put("environment","Test").put("tenant","Test")
                .put("activity","PUBLIC").put("discount","TRANSACTION").put("tax","NET_BASED")
                .put("stocktaking","PERIODIC").put("workers",1).put("execution","LocalHeadless")
                .put("additionalTax",false).put("url",CostCalculationV2.CostV2Session.ORIGIN);
        Files.writeString(folder.resolve("request.json"),saved.toString(2));
        Files.writeString(folder.resolve("round-completion.json"),
                new JSONObject().put("cleaned",true).put("exitCode",1).put("stopped",false).toString());
        var history=new StudioRunHistory(project,new StudioAllureReport(runs));
        Assert.expectThrows(IllegalStateException.class,()->history.retry(id));
        Assert.expectThrows(IllegalStateException.class,()->history.retry(id,true));
        Assert.assertTrue(new JSONObject(Files.readString(folder.resolve("request.json"))).similar(saved),
                "Saved exact scope must remain unchanged");
    }

    @Test
    public void generalStudioRejectsUnqualifiedCostSuite() throws Exception {
        String previous = System.getProperty("costv2.localOnly");
        try {
            System.clearProperty("costv2.localOnly");
            Assert.assertFalse(StudioSelections.catalog(Path.of("")).toList().stream()
                    .map(value -> (Map<?, ?>) value).anyMatch(value -> SUITE.equals(value.get("path"))));
            Assert.expectThrows(IllegalArgumentException.class,
                    () -> StudioSelections.suite(new JSONObject().put("suite", SUITE)));
            Assert.expectThrows(IllegalArgumentException.class,
                    () -> XmlSuiteCatalog.plan(Path.of(""), SUITE, 1, Files.createTempDirectory("cost-rejected-")));
        } finally {
            if (previous == null) System.clearProperty("costv2.localOnly");
            else System.setProperty("costv2.localOnly", previous);
        }
    }

    @Test
    public void studioDiscoversExactlyOneFocusedSuite() {
        var catalog = StudioSelections.catalog(Path.of(""));
        Assert.assertEquals(catalog.length(), 1, "Isolated Studio must not offer ERP/HR suites");
        Assert.assertEquals(StudioRunHistory.runs(Path.of("")), Path.of("target/cost-v2-workspace/runs"));
        Assert.expectThrows(IllegalArgumentException.class, () -> XmlSuiteCatalog.plan(
                Path.of(""), "suites/levels/regression-testng.xml", 1, Path.of("target/unused-cost-plan")));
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
            Assert.assertEquals(classes.size(), 120);
            Assert.assertEquals(classes.stream().filter(c -> c.getIncludedMethods().stream()
                    .anyMatch(m -> m.getName().equals("manufactureFromDistinctComponentCosts"))).count(),2L);
            Assert.assertFalse(classes.stream().anyMatch(c -> c.getIncludedMethods().stream()
                    .anyMatch(m -> m.getName().equals("decideEntireTransfer"))),
                    "Pending decisions need a qualified fixture and must not use same-branch automatic acceptance");
            Assert.assertEquals(classes.stream().filter(c -> c.getIncludedMethods().stream()
                    .anyMatch(m -> m.getName().equals("transferToDifferentCostWarehouse"))).count(), 2L);
            Assert.assertEquals(classes.stream().filter(c -> c.getIncludedMethods().stream()
                    .anyMatch(m -> m.getName().equals("countAndReconcile"))).count(), 2L);
            Assert.assertEquals(classes.stream().map(c -> c.getName()).collect(java.util.stream.Collectors.toSet()),
                    java.util.Set.of("Purches.CostV2PurchaseSmoke", "Purches.CostV2PurchaseLifecycle",
                            "StoreTest.CostV2InventoryLifecycle", "CostCalculationV2.BranchLockProbe",
                            "Purches.CostV2OpeningBalanceLifecycle", "Purches.CostV2SupplyChainTest", "Purches.CostV2RemainingCasesTest", "Purches.CostV2GapCasesTest", "Purches.CostV2OutwardCasesTest", "Purches.CostV2TaxPurchaseTest", "Purches.CostV2ManufacturingGapsTest", "Purches.CostV2PurchaseReturnGapsTest", "Purches.CostV2ReceivingGapsTest", "Purches.CostV2ReportGapsTest", "Purches.CostV2QuantityLimitsTest", "Purches.CostV2HistoricalCostReadTest", "Purches.CostV2HistoryReportGapsTest", "Purches.CostV2CountReplacementTest", "Purches.CostV2NativeReopenTest", "Purches.CostV2DuplicatePurchaseLinesTest", "Purches.CostV2IndirectChainGapsTest", "Purches.CostV2PurchaseUnitsTest", "Purches.CostV2PurchaseDiscountTest", "Purches.CostV2ConfirmedRulesTest", "Purches.CostV2ConfirmedDeletionTest", "Purches.CostV2NegativeCasesTest", "Purches.CostV2LinkedSourceGuardTest", "Purches.CostV2PendingTransferTest", "Purches.CostV2NegativeCoverStudyTest", "Purches.CostV2PurchaseExpensesTest", "Purches.CostV2DateBehaviorStudyTest", "Purches.CostV2StocktakingChainTest", "Purches.CostV2MasterHistoryStudyTest", "Purches.CostV2BranchPolicyStudyTest", "Purches.CostV2ManufacturingIntegrationTest", "Purches.CostV2BranchIsolationTest", "Purches.CostV2ReceiptTransferChainTest", "Purches.CostV2IndirectSalesTest", "Purches.CostV2TaxPolicyStudyTest", "Purches.CostV2ClosedPeriodTest", "Purches.CostV2ManufacturingViewTest"));
            for (var type : classes) Assert.assertEquals(type.getIncludedMethods().size(),
                    type.getName().equals("Purches.CostV2PurchaseSmoke") ? 2 : 1);
            Assert.assertEquals(suites.size(), 1);
            var policies = suites.stream().flatMap(s -> s.getTests().stream())
                    .filter(t -> t.getXmlClasses().stream().anyMatch(c -> c.getName().equals("StoreTest.CostV2InventoryLifecycle")))
                    .map(t -> t.getLocalParameters().get("costPolicy")).collect(java.util.stream.Collectors.toSet());
            Assert.assertEquals(policies, java.util.Set.of("PricesAverage", "LastPrice"));
            var paths = suites.stream().flatMap(s -> s.getTests().stream())
                    .filter(t -> t.getXmlClasses().stream().anyMatch(c -> c.getName().equals("Purches.CostV2OpeningBalanceLifecycle")))
                    .map(t -> t.getLocalParameters().get("openingPath")).collect(java.util.stream.Collectors.toSet());
            Assert.assertEquals(paths, java.util.Set.of("master", "voucher", "combined", "paired", "backdated-voucher", "master-warehouses", "voucher-warehouses", "uom", "master-boundaries", "voucher-boundaries"));
            var history = suites.stream().flatMap(s -> s.getTests().stream())
                    .filter(t -> "true".equals(t.getLocalParameters().get("openingHistory"))).toList();
            Assert.assertEquals(history.size(), 1, "Historical baseline must not be duplicated");
            Assert.assertEquals(history.getFirst().getLocalParameters().get("openingPath"), "voucher");
            var guards = suites.stream().flatMap(s -> s.getTests().stream())
                    .filter(t -> "true".equals(t.getLocalParameters().get("openingMasterGuards"))).toList();
            Assert.assertEquals(guards.size(), 1, "Master restriction setup must not be duplicated");
            Assert.assertEquals(guards.getFirst().getLocalParameters().get("openingPath"), "master");
            Assert.assertEquals(suites.getFirst().getParallel(), org.testng.xml.XmlSuite.ParallelMode.NONE);
        }
    }

    @Test
    public void invalidCostSettingsAreRejectedBeforeOpeningBrowser() {
        for (var settings : java.util.List.<Map<String, Object>>of(
                Map.of("costPricePolicy", "LastPrice", "immediatelyUpdateItemBalanceOnSales", true,
                        "immediatelyUpdateItemBalanceOnPurch", true, "enableStorageTransferAcceptance", "true"),
                Map.of(),
                Map.of("costPricePolicy","LastPrice","immediatelyUpdateItemBalanceOnSales",true,"immediatelyUpdateItemBalanceOnPurch",true,
                        "enableClosedPeriod",true),
                Map.of("costPricePolicy","LastPrice","immediatelyUpdateItemBalanceOnSales",true,"immediatelyUpdateItemBalanceOnPurch",true,
                        "enableClosedPeriod",false,"closedPeriodFromDate","2026-12-02","closedPeriodToDate","2026-12-02"),
                Map.of("costPricePolicy","LastPrice","immediatelyUpdateItemBalanceOnSales",true,"immediatelyUpdateItemBalanceOnPurch",true,
                        "enableClosedPeriod",true,"closedPeriodFromDate","2026-12-03","closedPeriodToDate","2026-12-02"),
                Map.of("costPricePolicy","LastPrice","immediatelyUpdateItemBalanceOnSales",true,
                        "immediatelyUpdateItemBalanceOnPurch",true,"enablePurchaseCosts","true"),
                Map.of("costPricePolicy","LastPrice","immediatelyUpdateItemBalanceOnSales",true,
                        "immediatelyUpdateItemBalanceOnPurch",true,"negativeItemBalancePolicy",0),
                Map.of("costPricePolicy","LastPrice","immediatelyUpdateItemBalanceOnSales",true,
                        "immediatelyUpdateItemBalanceOnPurch",true,"negativeItemBalancePolicy","Allow"),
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
