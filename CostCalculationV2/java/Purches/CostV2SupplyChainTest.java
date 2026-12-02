package Purches;

import CostCalculationV2.CostV2Session;
import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.Drivers.WebDriverFactory;
import Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage;
import SuiteSupport.BusinessBranchPreparation;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

/** CV2-054: purchase, warehouse transfer and sale using existing native workflows. */
public final class CostV2SupplyChainTest {
    @DataProvider
    public Object[][] policies() { return new Object[][] {{"PricesAverage"}, {"LastPrice"}}; }

    @Test(dataProvider = "policies", groups = {"cost-v2", "compound-movements"})
    public void purchaseTransferAndSale(String policy) throws Exception {
        CostV2Session.requireVersion();
        Path project = Path.of("").toAbsolutePath();
        Path output = project.resolve("CostCalculationV2/evidence/supply-chain-" + UUID.randomUUID());
        Files.createDirectories(output);
        var result = new LinkedHashMap<String, Object>();
        result.put("caseId", "CV2-054");
        result.put("costPolicy", policy);
        var steps = new ArrayList<Map<String, Object>>();
        var differences = new ArrayList<String>();
        result.put("steps", steps);
        result.put("differences", differences);
        WebDriver driver = null;
        BranchProfile branch = null;
        PurchaseTestData data = null;
        CostV2PurchaseTransferSale chain = null;
        Throwable problem = null;
        try {
            driver = CostV2Session.open();
            branch = BusinessBranchPreparation.prepareCostV2(driver,
                    new BusinessRunRequest(ActivityType.PUBLIC, DiscountLevel.TRANSACTION,
                            TaxPolicy.NET_BASED, StocktakingMethod.PERIODIC, false), project, output,
                    Map.of("costPricePolicy", policy, "immediatelyUpdateItemBalanceOnSales", true,
                            "immediatelyUpdateItemBalanceOnPurch", true, "enableStorageTransferAcceptance", false));
            driver.navigate().refresh();
            BranchProfileReader.capture(driver, Duration.ofSeconds(45));
            BranchSessionSelector.select(driver, branch);
            CostV2Session.requireAutomaticPostingDisabled(driver);
            String journal = UUID.randomUUID().toString().substring(0, 12);
            result.put("journal", journal);
            data = new PurchaseTestData(driver, journal, "COST_V2_TEST-");
            data.beginScenario();
            var values = data.itemValues();
            values.put("isTaxable", false);
            values.put("itemTax", 0);
            values.put("stores", List.of(zero(data.store(1)), zero(data.store(2))));
            var item = data.fixture("supply-chain-item", "Items", values);
            var control = data.fixture("supply-chain-control", "Items", data.itemValues());
            Object controlBefore = data.read(control).get("stores");
            var page = new PurchaseModulePage(driver);
            new CostV2PurchaseLifecycle().openingFollowUp(page, data, item,
                    "COST_V2_TEST-chain-purchase-" + journal, output, "10", "20");
            chain = new CostV2PurchaseTransferSale(driver, data, item);
            final PurchaseTestData owned = data;
            final WebDriver browser = driver;
            chain.execute((warehouse, phase, quantity, cost) -> {
                try {
                    new WebDriverWait(browser, Duration.ofSeconds(15)).until(d ->
                            number(stock(owned, item, warehouse).get("currentBalance"))
                                    .compareTo(new BigDecimal(quantity)) == 0);
                } catch (org.openqa.selenium.TimeoutException mismatch) { /* Record actual values. */ }
                var actual = stock(owned, item, warehouse);
                var row = new LinkedHashMap<String, Object>();
                steps.add(row);
                row.put("phase", phase);
                row.put("warehouse", warehouse);
                row.put("expectedQuantity", quantity);
                row.put("actualQuantity", actual.get("currentBalance"));
                row.put("expectedUnitCost", cost);
                row.put("actualUnitCost", actual.get("costPrice"));
                row.put("expectedValue", new BigDecimal(quantity).multiply(new BigDecimal(cost)));
                row.put("actualValue", number(actual.get("currentBalance")).multiply(number(actual.get("costPrice"))));
                if (number(actual.get("currentBalance")).compareTo(new BigDecimal(quantity)) != 0)
                    differences.add(phase + " quantity");
                if (number(actual.get("costPrice")).compareTo(new BigDecimal(cost)) != 0)
                    differences.add(phase + " unit cost");
                Files.writeString(output.resolve("result.json"), new JSONObject(result).toString(2));
                Assert.assertEquals(owned.read(control).get("stores"), controlBefore,
                        "Compound journey changed the independent control item");
            }, result, differences);
            Assert.assertTrue(differences.isEmpty(), String.join("; ", differences));
            result.put("status", "Scoped purchase-transfer-sale checks matched");
        } catch (Throwable failure) {
            problem = failure;
            result.put("status", "Incomplete or failed; inspect completed checkpoints");
            result.put("errorType", failure.getClass().getSimpleName());
        } finally {
            try {
                if (chain != null) chain.close();
                if (data != null) data.close();
                result.put("cleanup", "Completed");
            } catch (Throwable failure) {
                System.setProperty("costv2.cleanup.incomplete", "true");
                result.put("cleanup", "Dependent journals retained");
                if (problem == null) problem = failure; else problem.addSuppressed(failure);
            }
            try {
                if (branch != null) BusinessBranchPreparation.cleanupCostV2(driver, project, branch, output);
                result.put("branchCleanup", "Completed or no owned branch created");
            } catch (Throwable failure) {
                System.setProperty("costv2.cleanup.incomplete", "true");
                result.put("branchCleanup", "Retained with recovery evidence");
                if (problem == null) problem = failure; else problem.addSuppressed(failure);
            }
            Files.writeString(output.resolve("result.json"), new JSONObject(result).toString(2));
            if (driver != null) WebDriverFactory.quitDriver(driver);
        }
        if (problem != null) throw new AssertionError("CV2-054 incomplete or failed; inspect isolated evidence", problem);
    }

    private static Map<String, Object> zero(PurchaseTestData.Record store) {
        return PurchaseTestData.fields("storeId", store.id(), "openingBalance", 0, "currentBalance", 0,
                "costPrice", 0, "isActive", true, "minimumLimit", 0, "reorderLimit", 0, "itemPlace", "QA");
    }

    private static Map<?, ?> stock(PurchaseTestData data, PurchaseTestData.Record item, int warehouse) {
        return ((List<?>) data.read(item).get("stores")).stream().map(v -> (Map<?, ?>) v)
                .filter(v -> data.store(warehouse).id().equals(v.get("storeId"))).findFirst().orElseThrow();
    }

    private static BigDecimal number(Object value) { return new BigDecimal(value.toString()); }
}
