package StoreTest;

import CostCalculationV2.CostV2Session;
import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.System_Modules.Login.StoreModel.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

/** Reuses the native warehouse scenario base; only the explicitly included method is selected. */
public final class CostV2InventoryLifecycle extends StoreScenarioTest {
    private StoreMovementKind selected = StoreMovementKind.ADDITION;
    private Path batch;
    private String costPolicy = "PricesAverage";
    private boolean transferAcceptance;
    private BigDecimal receiptUnitCost;
    private Plugin_ERP.BranchProfiles.BranchProfile ownedBranch;

    @BeforeTest(alwaysRun = true)
    @Parameters({"costPolicy", "transferAcceptance"})
    public void selectCostPolicy(@org.testng.annotations.Optional("PricesAverage") String value,
            @org.testng.annotations.Optional("false") String acceptance) {
        if (!Set.of("PricesAverage", "LastPrice").contains(value))
            throw new IllegalArgumentException("Unknown cost policy");
        costPolicy = value;
        if (!Set.of("true", "false").contains(acceptance)) throw new IllegalArgumentException("Invalid acceptance flag");
        transferAcceptance = Boolean.parseBoolean(acceptance);
    }

    @Override
    @BeforeClass(alwaysRun = true)
    public void setup() throws Exception {
        if (driver != null) return;
        CostV2Session.requireVersion();
        batch = Path.of("CostCalculationV2/evidence/inventory-lifecycle-" + UUID.randomUUID());
        Files.createDirectories(batch);
        driver = CostV2Session.open();
        var request = new Plugin_ERP.BranchProfiles.BusinessRunRequest(
                Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.PUBLIC,
                Plugin_ERP.BranchProfiles.BranchPolicies.DiscountLevel.TRANSACTION,
                Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy.NET_BASED,
                Plugin_ERP.BranchProfiles.BranchPolicies.StocktakingMethod.PERIODIC, false);
        var settings = new LinkedHashMap<String, Object>(Map.of("costPricePolicy", costPolicy,
                "immediatelyUpdateItemBalanceOnSales", true, "immediatelyUpdateItemBalanceOnPurch", true));
        settings.put("enableStorageTransferAcceptance", transferAcceptance);
        ownedBranch = SuiteSupport.BusinessBranchPreparation.prepareCostV2(driver, request,
                Path.of("").toAbsolutePath(), batch.toAbsolutePath(), settings);
        driver.navigate().refresh();
        BranchProfileReader.capture(driver, Duration.ofSeconds(45));
        Plugin_ERP.BranchProfiles.BranchSessionSelector.select(driver, ownedBranch);
        CostV2Session.requireAutomaticPostingDisabled(driver);
    }

    @Override
    @BeforeClass(alwaysRun = true)
    public void awaitStoreSession() {
        try { setup(); } catch (Exception failure) { throw new IllegalStateException(failure); }
        super.awaitStoreSession();
    }

    @Override
    protected StoreMovementKind kind() { return selected; }

    @Override
    protected StoreModulePage movementPage() {
        return selected == StoreMovementKind.ADDITION ? new AdditionOrderPage(driver)
                : selected == StoreMovementKind.MANUFACTURING ? new ManufacturingPage(driver)
                : new StoreModulePage(driver);
    }

    @DataProvider
    public Object[][] movements() {
        String requested = System.getProperty("costv2.movements", "ADDITION,MANUFACTURING,EXCHANGE,DAMAGE,TRANSFER");
        return Arrays.stream(requested.split(",")).map(String::trim)
                .map(value -> new Object[] {StoreMovementKind.valueOf(value)}).toArray(Object[][]::new);
    }

    @DataProvider
    public Object[][] counts() {
        return java.util.stream.Stream.of(CostV2Stocktaking.Count.SURPLUS,CostV2Stocktaking.Count.SHORTAGE,
                        CostV2Stocktaking.Count.MATCH,CostV2Stocktaking.Count.MIXED)
                .map(count -> new Object[] {count}).toArray(Object[][]::new);
    }

    @DataProvider
    public Object[][] transferDecisions() { return new Object[][] {{true}, {false}}; }

    @Test(groups={"cost-v2","inventory-module","multi-component-manufacturing"})
    public void manufactureFromDistinctComponentCosts() throws Exception {
        selected=StoreMovementKind.MANUFACTURING;
        page=movementPage();
        new CostV2MultiComponentManufacturing(this,batch.resolve("multi-component-manufacturing")).execute(costPolicy);
    }

    @Test(groups = {"cost-v2", "inventory-module", "warehouse-cost-transfer"})
    public void transferToDifferentCostWarehouse() throws Exception {
        Assert.assertFalse(transferAcceptance, "This case uses same-branch automatic acceptance");
        new CostV2TransferAcceptance(driver, batch.resolve("transfer-immediate")).executeImmediate(costPolicy);
    }

    @Test(dataProvider = "transferDecisions", groups = {"cost-v2", "inventory-module", "transfer-acceptance"})
    public void decideEntireTransfer(boolean accept) throws Exception {
        Assert.assertTrue(transferAcceptance, "Transfer decisions require the isolated acceptance context");
        Assert.assertEquals(Plugin_ERP.Util.VueComponentAccess.execute(driver,
                "return erpVue.root().$store.getters['app/currentBranch'].enableStorageTransferAcceptance;"), Boolean.TRUE);
        new CostV2TransferAcceptance(driver, batch.resolve(accept ? "transfer-accept" : "transfer-reject"))
                .execute(costPolicy, accept);
    }

    @Test(dataProvider = "counts", groups = {"cost-v2", "inventory-module", "stocktaking"})
    public void countAndReconcile(CostV2Stocktaking.Count count) throws Exception {
        new CostV2Stocktaking(driver, batch.resolve("stocktaking-" + count.name())).execute(count, costPolicy);
    }

    @Test(dataProvider = "movements", groups = {"cost-v2", "inventory-module", "cost-stock-lifecycle"})
    @SuppressWarnings("unchecked")
    public void costAndStockLifecycle(StoreMovementKind movement) throws Exception {
        selected = movement;
        page = movementPage();
        var output = batch.resolve(movement.name());
        Files.createDirectories(output);
        var result = new LinkedHashMap<String, Object>();
        result.put("caseId", "COST-V2-" + movement + "-LIFECYCLE-001");
        result.put("movement", movement.name());
        result.put("policy", BranchProfileReader.capture(driver, Duration.ofSeconds(30)).fields());
        result.put("costPolicy", Plugin_ERP.Util.VueComponentAccess.execute(driver,
                "return erpVue.root().$store.getters['app/currentBranch'].costPricePolicy;"));
        var steps = new ArrayList<Map<String, Object>>();
        var differences = new ArrayList<String>();
        result.put("steps", steps);
        result.put("differences", differences);
        try {
            prepare(null, defaultParty());
            result.put("ownedItem", item.name());
            result.put("marker", marker);
            snapshot(result, steps, differences, item, 1, "before", movement == StoreMovementKind.MANUFACTURING ? "0" : "1000", "80");
            fill("picker");
            if(movement==StoreMovementKind.ADDITION) {
                var receiving=(AdditionOrderPage)page;
                boolean editable=receiving.lineEditable(item.name(),"سعر التكلفة");
                result.put("receiptCostEditable",editable);
                receiptUnitCost=editable?new BigDecimal("120"):null;
                if(editable) receiving.costPrice(item.name(),"120");
            }
            result.put("inputLines", page.smLineValues(item.name()));
            var document = save(false);
            var createdDocument=data.read(document);result.put("createdDocument",createdDocument);
            if(movement==StoreMovementKind.TRANSFER){
                result.put("caseIds",List.of("CV2-125"));
                Assert.assertEquals(createdDocument.get("storageTransferStatus"),"Accepted","CV2-125 requires an already accepted transfer");
            }
            if(movement==StoreMovementKind.ADDITION) verifyReceivedPrice(data.read(document),differences);
            verifyPhase(result, steps, differences, "create", "3");

            page.smEdit(kind().route, document.id(), document.name(), item.name());
            page.smCapture(marker, data.store(1).id(), item.id());
            page.smQuantity(item.name(), "5");
            var edited = save(false);
            Assert.assertEquals(edited.id(), document.id());
            result.put("updatedDocument", data.read(edited));
            verifyPhase(result, steps, differences, "update-quantity", "5");
            if(movement==StoreMovementKind.ADDITION && Boolean.TRUE.equals(result.get("receiptCostEditable"))) {
                page.smEdit(kind().route,document.id(),document.name(),item.name());
                page.smCapture(marker,data.store(1).id(),item.id());
                var receiving=(AdditionOrderPage)page;
                if(receiving.lineEditable(item.name(),"سعر التكلفة")) {
                    receiving.costPrice(item.name(),"160");
                    receiptUnitCost=new BigDecimal("160");
                    var priced=save(false);
                    Assert.assertEquals(priced.id(),document.id());
                    result.put("repricedDocument",data.read(priced));
                    verifyReceivedPrice(data.read(priced),differences);
                    verifyPhase(result,steps,differences,"update-price","5");
                } else result.put("receiptPriceUpdate","Blocked: saved receipt cost field is read-only");
            }

            find(document);
            page.smDeleteOwn(document.name(), true);
            new WebDriverWait(driver, Duration.ofSeconds(30)).until(d -> data.read(document) == null);
            snapshot(result, steps, differences, item, 1, "delete",
                    movement == StoreMovementKind.MANUFACTURING ? "0" : "1000",
                    movement == StoreMovementKind.MANUFACTURING ? null : "80");
            if (movement == StoreMovementKind.MANUFACTURING)
                snapshot(result, steps, differences, data.item(2), 1, "delete-component", "1000", "80");
            if (movement == StoreMovementKind.TRANSFER)
                snapshot(result, steps, differences, item, 2, "delete-destination", "0", null);
            result.put("businessStatus", differences.isEmpty() ? "Passed – limited assertions" : "Failed – cost or stock difference");
            result.put("remaining", List.of("Historical dates and component cost changes", "Cost History",
                    "Opening versus regular receipt", "Transfer acceptance enabled", "Other cost policies and activities"));
            Assert.assertTrue(differences.isEmpty(), String.join("; ", differences));
            if (steps.stream().anyMatch(row -> row.containsKey("costAssertion"))) {
                result.put("businessStatus", "Blocked – some cost assertions remain unqualified");
                throw new org.testng.SkipException("BLOCKED: quantity checkpoints completed, but one or more cost rules remain unqualified");
            }
        } catch (Throwable failure) {
            result.putIfAbsent("businessStatus", "Incomplete – inspect completed checkpoints");
            result.put("errorType", failure.getClass().getSimpleName());
            throw failure;
        } finally {
            result.put("cleanup", "Owned data retained until existing class cleanup completes");
            Files.writeString(output.resolve("result.json"), new JSONObject(result).toString(2));
            if(!differences.isEmpty() || result.containsKey("errorType"))
                Files.write(output.resolve("screen.png"), ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
        }
    }

    private void verifyPhase(Map<String, Object> result, List<Map<String, Object>> steps,
            List<String> differences, String phase, String quantity) throws Exception {
        BigDecimal q = new BigDecimal(quantity);
        String balance = switch (kind()) {
            case MANUFACTURING -> quantity;
            case ADDITION -> new BigDecimal("1000").add(q).toPlainString();
            default -> new BigDecimal("1000").subtract(q).toPlainString();
        };
        snapshot(result, steps, differences, item, 1, phase, balance,
                kind() == StoreMovementKind.MANUFACTURING ? "160"
                        : kind() == StoreMovementKind.ADDITION ? receiptCost(q) : "80");
        if (kind() == StoreMovementKind.MANUFACTURING)
            snapshot(result, steps, differences, data.item(2), 1, phase + "-component",
                    new BigDecimal("1000").subtract(q.multiply(new BigDecimal("2"))).toPlainString(), "80");
        if (kind() == StoreMovementKind.TRANSFER)
            snapshot(result, steps, differences, item, 2, phase + "-destination", quantity, "80");
    }

    private void verifyReceivedPrice(Map<String,Object> document,List<String> differences) {
        var line=(Map<?,?>)((List<?>)document.get("lines")).getFirst();
        if(receiptUnitCost!=null && (line.get("costPrice")==null || number(line.get("costPrice")).compareTo(receiptUnitCost)!=0))
            differences.add("Saved regular receipt unit cost differs from the input");
    }

    private String receiptCost(BigDecimal received) {
        if(receiptUnitCost==null) return null;
        var policy=costPolicy.equals("LastPrice")?CostCalculationV2.CostOracle.Policy.LAST_PRICE:CostCalculationV2.CostOracle.Policy.AVERAGE;
        return CostCalculationV2.CostOracle.openingReference(policy,new BigDecimal("1000"),new BigDecimal("80"),
                received,receiptUnitCost,BigDecimal.ZERO).displayedUnitCost().toPlainString();
    }

    @SuppressWarnings("unchecked")
    private void snapshot(Map<String, Object> result, List<Map<String, Object>> steps,
            List<String> differences, StoreTestData.Record record, int store, String phase,
            String quantity, String cost) throws Exception {
        try { new WebDriverWait(driver, Duration.ofSeconds(15)).until(d -> number(data.balance(record, store)).compareTo(number(quantity)) == 0); }
        catch (TimeoutException mismatch) { /* Preserve actual business differences. */ }
        var stock = ((List<Map<String, Object>>) data.read(record).get("stores")).stream()
                .filter(row -> data.store(store).id().equals(row.get("storeId"))).findFirst().orElseThrow();
        var row = new LinkedHashMap<String, Object>();
        row.put("phase", phase); row.put("item", record.name()); row.put("warehouse", data.store(store).name());
        row.put("expectedQuantity", quantity); row.put("actualQuantity", stock.get("currentBalance"));
        row.put("actualCost", stock.get("costPrice"));
        BigDecimal delta = number(stock.get("currentBalance")).subtract(number(quantity));
        row.put("quantityDifference", delta);
        if (delta.signum() != 0) differences.add(phase + " quantity difference " + delta);
        if (cost != null) {
            row.put("expectedCost", cost); delta = number(stock.get("costPrice")).subtract(number(cost));
            row.put("costDifference", delta);
            if (delta.signum() != 0) differences.add(phase + " cost difference " + delta);
        } else row.put("costAssertion", "Blocked – receipt cost input or zero-history reset not yet qualified");
        steps.add(row);
        Files.writeString(batch.resolve(selected.name()).resolve("checkpoint.json"), new JSONObject(result).toString(2));
    }

    @Override
    @AfterClass(alwaysRun = true)
    public void retryStoreCleanup() {
        String status = "Completed";
        try { super.retryStoreCleanup(); }
        catch (RuntimeException | AssertionError failure) { System.setProperty("costv2.cleanup.incomplete", "true"); status = "Retained owned journals"; throw failure; }
        finally {
            if (driver != null && ownedBranch != null) try {
                SuiteSupport.BusinessBranchPreparation.cleanupCostV2(driver,
                        Path.of("").toAbsolutePath(), ownedBranch, batch.toAbsolutePath());
            } catch (Exception failure) {
                System.setProperty("costv2.cleanup.incomplete", "true");
                status = "Retained owned branch or journals";
            }
            if (batch != null) try {
                Files.writeString(batch.resolve("cleanup.json"), new JSONObject().put("status", status).toString(2));
            } catch (java.io.IOException failure) { throw new IllegalStateException(failure); }
        }
    }
}
