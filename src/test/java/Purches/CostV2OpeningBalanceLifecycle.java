package Purches;

import CostCalculationV2.CostOracle;
import CostCalculationV2.CostV2Session;
import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.Drivers.WebDriverFactory;
import Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage;
import TestSupport.WorkflowEntity;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

/** Native opening paths, reusing purchase/store fixtures and existing pages/workflows.
 * Direct database history inspection is replaced by the user's approved numerical proxy. */
public final class CostV2OpeningBalanceLifecycle {
    private PurchaseTestData.Record control;
    private PurchaseTestData.Record warehouseControl;
    private List<String> checkpointDifferences;
    private String openingPath = "master";
    private boolean historical;
    private boolean masterGuards;

    @BeforeTest(alwaysRun = true)
    @Parameters({"openingPath", "openingHistory", "openingMasterGuards"})
    public void selectOpeningPath(@org.testng.annotations.Optional("master") String value,
            @org.testng.annotations.Optional("false") String history,
            @org.testng.annotations.Optional("false") String guards) {
        openingPath = System.getProperty("costv2.opening.path", value);
        historical = Boolean.parseBoolean(System.getProperty("costv2.opening.history", history));
        masterGuards = Boolean.parseBoolean(System.getProperty("costv2.opening.masterGuards", guards));
        if (masterGuards && !openingPath.equals("master")) throw new IllegalArgumentException("Master guards require the master path");
        if (!Set.of("master", "voucher", "combined", "paired", "backdated-voucher", "master-warehouses", "voucher-warehouses", "uom", "master-boundaries", "voucher-boundaries").contains(openingPath))
            throw new IllegalArgumentException("Unknown opening entry path");
        if (historical && !openingPath.equals("voucher")) throw new IllegalArgumentException("Historical receiving requires the voucher path");
    }
    @DataProvider
    public Object[][] openingRecipes() {
        var rows = new ArrayList<Object[]>();
        String selection = System.getProperty("costv2.opening.selection", "all");
        var selections = Set.of(selection.split(","));
        for (String policy : List.of("PricesAverage", "LastPrice"))
            for (String next : List.of("purchase", "sale", "purchase-sale"))
                if ((!(historical || masterGuards || Set.of("combined", "paired", "backdated-voucher", "master-warehouses", "voucher-warehouses", "uom", "master-boundaries", "voucher-boundaries").contains(openingPath)) || next.equals("purchase-sale")) && (selection.equals("all") || selections.contains(policy + ":" + next)))
                    rows.add(new Object[] {policy, next});
        if (rows.isEmpty() || !selection.equals("all") && rows.size() != selections.size())
            throw new IllegalArgumentException("Unknown opening recipe");
        return rows.toArray(Object[][]::new);
    }

    @Test(dataProvider = "openingRecipes", groups = {"cost-v2", "Opening Balance & Cost Initialization"})
    @SuppressWarnings("unchecked")
    public void itemMasterOpeningThenTransactions(String policy, String next) throws Exception {
        CostV2Session.requireVersion();
        control = null; warehouseControl = null;
        Path output = Path.of("CostCalculationV2/evidence/opening-master-" + UUID.randomUUID());
        Files.createDirectories(output);
        JSONObject resumed = null;
        String resume = System.getProperty("costv2.opening.resume.evidence");
        if (resume != null) {
            if (!openingPath.equals("master")) throw new IllegalArgumentException("Only the native master save supports this guarded continuation");
            Path source = Path.of(resume).toAbsolutePath().normalize();
            if (!source.startsWith(Path.of("CostCalculationV2/evidence").toAbsolutePath().normalize())
                    || !source.getFileName().toString().equals("execution-before-cleanup.json"))
                throw new IllegalArgumentException("Explicit owned opening evidence required");
            resumed = new JSONObject(Files.readString(source));
            if (!policy.equals(resumed.getString("costPolicy")) || !next.equals(resumed.getString("followUp"))
                    || resumed.has("purchase") || resumed.has("sale")
                    || !resumed.getString("journal").matches("[a-f0-9]{8}-[a-f0-9]{3}")
                    || !resumed.getString("ownedBranch").matches("business-[a-f0-9]{16}"))
                throw new IllegalArgumentException("Refuse completed or mismatched opening continuation");
        }
        String suffix = resumed == null ? UUID.randomUUID().toString().substring(0, 12) : resumed.getString("journal");
        String marker = "COST_V2_TEST-opening-" + suffix;
        var result = new LinkedHashMap<String, Object>();
        result.put("caseId", openingPath.equals("master")
                ? next.equals("sale") ? "COST-V2-OPEN-02" : "COST-V2-OPEN-01"
                : next.equals("sale") ? "COST-V2-OPEN-07" : "COST-V2-OPEN-06");
        result.put("group", "Opening Balance & Cost Initialization");
        if (historical) { result.put("caseId", "COST-V2-OPEN-08"); result.put("coveredCaseIds", List.of("COST-V2-OPEN-08", "COST-V2-OPEN-09", "COST-V2-OPEN-10")); }
        if (masterGuards) { result.put("caseId", "COST-V2-OPEN-03"); result.put("coveredCaseIds", List.of("COST-V2-OPEN-03", "COST-V2-OPEN-04", "COST-V2-OPEN-05")); }
        if (openingPath.equals("combined")) result.put("caseId", "COST-V2-OPEN-11");
        result.put("path", openingPath.equals("paired") ? "Paired Item Master / Opening Receiving Voucher" : openingPath.equals("backdated-voucher") ? "Backdated Opening Receiving Voucher" : openingPath.equals("combined") ? "Item Master + independent Opening Receiving Voucher" : openingPath.equals("master") ? "Item Master" : "Opening Receiving Voucher");
        if (openingPath.equals("paired")) result.put("caseId", "COST-V2-OPEN-15");
        if (openingPath.equals("backdated-voucher")) result.put("caseId", "COST-V2-OPEN-14");
        result.put("scenario",openingPath);
        if(openingPath.endsWith("-warehouses")) { result.put("caseId","COST-V2-OPEN-12"); result.put("path",openingPath); }
        if(openingPath.equals("uom")) { result.put("caseId","COST-V2-OPEN-13"); result.put("path","Native master and receiving units"); }
        if(openingPath.endsWith("-boundaries")) { result.put("caseId",openingPath.startsWith("master")?"COST-V2-OPEN-01":"COST-V2-OPEN-06"); result.put("path",openingPath); }
        result.put("costPolicy", policy);
        result.put("followUp",openingPath.endsWith("-boundaries")?"opening-boundary-variants":openingPath.equals("uom")?"normalized-unit-openings-purchase-and-sales":openingPath.equals("backdated-voucher")?"purchase-sale-then-backdated-opening":openingPath.equals("combined")?"independent-opening-voucher-sale":next);
        result.put("taxPolicy", "NetBased");
        result.put("taxScope", "Use persisted item flags and document totalTaxes; positive-tax coverage is not implied");
        result.put("journal", suffix);
        var snapshots = new ArrayList<Map<String, Object>>();
        result.put("steps", snapshots);
        result.put("historyVerification", "User-approved functional proxy: reconciled stock/cost/historical transaction values; database rows not inspected");
        result.put("blockedChecks", List.of("Other warehouse/branch controls and remaining configuration coverage not qualified"));
        var differences = new ArrayList<String>();
        checkpointDifferences = differences;
        result.put("differences", differences);
        WebDriver driver = null;
        PurchaseTestData data = null;
        Invoice.SalesWorkflow sales = null;
        CostV2OpeningPaired paired = null;
        CostV2OpeningUnits unitsFlow = null;
        CostV2OpeningWarehouses warehouseFlow = null;
        CostV2OpeningBoundaries boundariesFlow = null;
        boolean warehouses=openingPath.endsWith("-warehouses");
        boolean backdated = openingPath.equals("backdated-voucher");
        StoreTest.CostV2OpeningVoucherWorkflow voucher = null;
        StoreTest.CostV2OpeningVoucherWorkflow.Document openingDocument = null;
        Invoice.SalesWorkflow.Document soldDocument = null;
        BranchProfile branch = null;
        Throwable failure = null;
        boolean salesClean = true;
        try {
            driver = CostV2Session.open();
            branch = resumed != null ? BranchProfiles.selected(resumed.getString("ownedBranch"),
                    Path.of("config/branch-profiles"), null).orElseThrow()
                    : SuiteSupport.BusinessBranchPreparation.prepareCostV2(driver,
                    new BusinessRunRequest(ActivityType.PUBLIC, DiscountLevel.TRANSACTION,
                            TaxPolicy.NET_BASED, StocktakingMethod.PERIODIC, false),
                    Path.of("").toAbsolutePath(), output.toAbsolutePath(), Map.of("costPricePolicy", policy,
                            "immediatelyUpdateItemBalanceOnSales", true,
                            "immediatelyUpdateItemBalanceOnPurch", true));
            result.put("ownedBranch", branch.name());
            driver.navigate().refresh();
            BranchProfileReader.capture(driver, Duration.ofSeconds(45));
            BranchSessionSelector.select(driver, branch);
            CostV2Session.requireAutomaticPostingDisabled(driver);
            data = resumed == null ? new PurchaseTestData(driver, suffix, "COST_V2_TEST-")
                    : PurchaseTestData.resume(driver, suffix, "COST_V2_TEST-");
            PurchaseTestData.Record item;
            PurchaseTestData.Record store;
            PurchaseTestData.Record secondStore=null;
            if (resumed != null) {
                result.put("continuedFrom", resume);
                data.recoverAttemptedItems((List<Map<String, Object>>) (List<?>) resumed.getJSONArray("openingSaveAttempts").toList());
                var journal = new org.json.JSONArray(Files.readString(Path.of("target/purchase-fixtures/" + suffix + ".json")));
                var records = journal.toList().stream().map(v -> (Map<String, Object>) v).toList();
                var recovered = records.stream().filter(r -> r.get("endpoint").equals("Items") && marker.equals(r.get("name"))).findFirst().orElseThrow();
                item = new PurchaseTestData.Record("Items", recovered.get("id"), marker, (Map<String, Object>) recovered.get("values"));
                var warehouse = records.stream().filter(r -> r.get("endpoint").equals("Stores")
                        && ("COST_V2_TEST-store-1-" + suffix).equals(r.get("name"))).findFirst().orElseThrow();
                store = new PurchaseTestData.Record("Stores", warehouse.get("id"), warehouse.get("name").toString(), (Map<String, Object>) warehouse.get("values"));
                data.reuseRecoveredStore(1, store);
                data.store(1); // restore only the owned branch/store membership through its existing journal guard
                Assert.assertTrue(data.owns(item, data.read(item)));
            } else {
            data.beginScenario();
            store = data.store(1);
            if(warehouses)secondStore=data.store(2);
            var controlRecipe = new PurchaseFixtureDefinitions(data).itemValues();
            ((List<Map<String, Object>>) controlRecipe.get("stores")).forEach(row -> row.put("costPrice", 7));
            if(secondStore!=null)appendStore(controlRecipe,secondStore,"7");
            control = data.fixture("opening-unaffected-control", "Items", controlRecipe);
            result.put("controlBeforeOpening", data.read(control));
            if (openingPath.equals("voucher") || backdated || openingPath.equals("voucher-warehouses")) {
                var recipe = new PurchaseFixtureDefinitions(data).itemValues();
                ((List<Map<String, Object>>) recipe.get("stores")).forEach(row -> row.put("costPrice", 0));
                if(secondStore!=null)appendStore(recipe,secondStore,"0");
                item = data.fixture("v-item", "Items", recipe);
                snapshot(data, item, store, "before-opening-voucher", "0", "0", output, snapshots);
                if (!backdated) {
                var agent = data.agent();
                voucher = new StoreTest.CostV2OpeningVoucherWorkflow(driver,
                        new WorkflowEntity(item.id(), item.name()), new WorkflowEntity(store.id(), store.name()),
                        new WorkflowEntity(agent.id(), agent.name()), output);
                var received = voucher.create("100", "10", java.time.LocalDate.now(java.time.ZoneId.of("Africa/Cairo")));
                openingDocument = received;
                result.put("openingVoucher", received.values());
                }
            } else {
            result.put("beforeOpening", Map.of("identity", marker, "state", "New unique native form; no saved item yet"));
            if(openingPath.equals("uom"))data.unit(2);
            var extra=secondStore; var setupData=data;
            item = CostV2NativeMasterOpening.create(driver,data,marker,suffix,store,result,page -> {
                if(extra!=null)page.prStock(extra.name(),"50","0","20");
                if(openingPath.equals("uom"))page.prSubunit(setupData.unit(2).name(),"CV2U"+UUID.randomUUID().toString().replace("-",""),"10");
            });
            }
            }
            snapshot(data, item, store, "after-opening", backdated ? "0" : "100", backdated ? "0" : "10", output, snapshots);
            if(warehouses) {
                var fixture=data;
                warehouseFlow=new CostV2OpeningWarehouses(driver,data,item,store,secondStore,output);
                result.put("secondaryOpening",warehouseFlow.initialize(openingPath.equals("voucher-warehouses"),
                        (checked,checkedStore,phase,quantity,cost) -> snapshot(fixture,checked,checkedStore,phase,quantity,cost,output,snapshots)));
                warehouseControl=secondStore;
                snapshot(data,item,store,"secondary-control-main","100","10",output,snapshots);
            }
            if (openingPath.equals("uom")) {
                var fixture=data;var ownedStore=store;var ownedDriver=driver;
                unitsFlow=new CostV2OpeningUnits(driver,data,item,store,output,differences);
                result.put("unitNormalization",unitsFlow.execute(policy,
                        (checked,phase,quantity,cost) -> snapshot(fixture,checked,ownedStore,phase,quantity,cost,output,snapshots),
                        (checked,reference,reportPath,reportResult) -> valuation(ownedDriver,checked,ownedStore,reference,reportPath,reportResult)));
            } else if(openingPath.endsWith("-boundaries")) {
                boundariesFlow=new CostV2OpeningBoundaries(driver,data,item,store,output,differences);
                result.put("boundaryVariants",boundariesFlow.execute(openingPath.startsWith("voucher")));
            } else if (openingPath.equals("paired")) {
                var fixture=data; var ownedStore=store; var ownedDriver=driver;
                paired=new CostV2OpeningPaired(driver,data,item,store,output,differences);
                result.put("pairedComparison",paired.execute(policy,
                        (checked,phase,quantity,cost) -> snapshot(fixture,checked,ownedStore,phase,quantity,cost,output,snapshots),
                        (checked,reference,reportPath,reportResult) -> valuation(ownedDriver,checked,ownedStore,reference,reportPath,reportResult)));
            } else {
            CostV2OpeningMasterGuard masterGuard = null;
            boolean purchase = next.contains("purchase");
            if (purchase) {
                snapshot(data, item, store, openingPath.equals("combined") ? "before-independent-opening" : "before-purchase", backdated ? "0" : "100", backdated ? "0" : "10", output, snapshots);
                PurchaseTestData.Record document = null;
                if (openingPath.equals("combined")) {
                    var agent = data.agent();
                    voucher = new StoreTest.CostV2OpeningVoucherWorkflow(driver, new WorkflowEntity(item.id(), item.name()),
                            new WorkflowEntity(store.id(), store.name()), new WorkflowEntity(agent.id(), agent.name()), output);
                    openingDocument = CostV2OpeningCombination.save(voucher, data, item, control, output);
                    result.put("openingVoucher", openingDocument.values());
                } else document = new CostV2PurchaseLifecycle().openingFollowUp(
                        new PurchaseModulePage(driver), data, item, marker + "-purchase", output);
                if (document != null) result.put("purchase", data.read(document));
                if (masterGuards) {
                    var operations = new ArrayList<Map<String, Object>>();
                    result.put("masterGuardOperations", operations);
                    masterGuard = new CostV2OpeningMasterGuard(driver, data, item, store, document, control, output, operations, differences);
                    masterGuard.check("COST-V2-OPEN-03", false, null, null);
                }
                snapshot(data, item, store, openingPath.equals("combined") ? "after-independent-opening" : "after-purchase", backdated ? "50" : "150",
                        backdated || policy.equals("LastPrice") ? "20" : "13.333333", output, snapshots);
            }
            var expected = CostOracle.openingReference(policy.equals("LastPrice")
                    ? CostOracle.Policy.LAST_PRICE : CostOracle.Policy.AVERAGE,
                    new BigDecimal(backdated ? "0" : "100"), backdated ? BigDecimal.ZERO : BigDecimal.TEN, new BigDecimal(purchase ? "50" : "0"),
                    new BigDecimal("20"), new BigDecimal(next.contains("sale") ? "30" : "0"));
            result.put("expectedUnitCostBeforeSystemRounding", expected.displayedUnitCost());
            result.put("expectedCOGS", expected.saleCost());
            result.put("expectedInventoryValue", expected.inventoryValue());
            if (next.contains("sale")) {
                var before = snapshot(data, item, store, "before-sale", backdated ? "50" : purchase ? "150" : "100",
                        backdated ? "20" : !purchase ? "10" : policy.equals("LastPrice") ? "20" : "13.333333", output, snapshots);
                var customer = data.customer();
                var agent = data.agent(false);
                sales = new Invoice.SalesWorkflow(driver, new WorkflowEntity(item.id(), item.name()),
                        new WorkflowEntity(store.id(), store.name()), new WorkflowEntity(customer.id(), customer.name()),
                        new WorkflowEntity(agent.id(), agent.name()), "COST_V2_TEST-");
                var sold = sales.sell("30");
                soldDocument = sold;
                var stored = sales.readOwned(sold);
                result.put("sale", stored);
                var line = ((List<Map<String, Object>>) stored.get("lines")).getFirst();
                result.put("actualSaleUnitCost", line.get("costPrice"));
                result.put("actualCOGS", new BigDecimal(line.get("costPrice").toString()).multiply(new BigDecimal("30")));
                snapshot(data, item, store, "after-sale", backdated ? "20" : purchase ? "120" : "70",
                        backdated ? "20" : !purchase ? "10" : policy.equals("LastPrice") ? "20" : "13.333333", output, snapshots);
                if (new BigDecimal(line.get("costPrice").toString()).compareTo(
                        new BigDecimal(before.get("costPrice").toString())) != 0)
                    differences.add("Sale unit cost differs from today's warehouse item cost");
                if (((BigDecimal) result.get("actualCOGS")).setScale(2, java.math.RoundingMode.HALF_UP)
                        .compareTo(expected.saleCost()) != 0) differences.add("Sale COGS differs from independent opening oracle");
            }
            if (masterGuard != null) {
                masterGuard.check("COST-V2-OPEN-04", false, sales, soldDocument);
                masterGuard.check("COST-V2-OPEN-05", true, sales, soldDocument);
            }
            if (historical) {
                var operations = new ArrayList<Map<String, Object>>();
                result.put("historicalOperations", operations);
                var fixture = data; var ownedItem = item; var ownedStore = store;
                expected = new CostV2OpeningVoucherHistory(data, item, store, sales, soldDocument, voucher,
                        openingDocument, policy, output, differences, operations,
                        (phase, reference) -> snapshot(fixture, ownedItem, ownedStore, phase,
                                reference.quantity().toPlainString(), reference.displayedUnitCost().toPlainString(), output, snapshots)).execute();
                result.put("historicalFinalExpected", Map.of("quantity", expected.quantity(), "unitCost", expected.displayedUnitCost(),
                        "COGS", expected.saleCost(), "inventoryValue", expected.inventoryValue()));
            }
            if (backdated) {
                var agent=data.agent();
                voucher=new StoreTest.CostV2OpeningVoucherWorkflow(driver,new WorkflowEntity(item.id(),item.name()),
                        new WorkflowEntity(store.id(),store.name()),new WorkflowEntity(agent.id(),agent.name()),output);
                var fixture=data; var ownedStore=store;
                var inserted=CostV2OpeningBackdated.insert(driver,voucher,data,item,sales,soldDocument,policy,output,differences,
                        (checked,phase,quantity,cost) -> snapshot(fixture,checked,ownedStore,phase,quantity,cost,output,snapshots));
                openingDocument=inserted.document(); expected=inserted.expected();
                result.put("backdatedFinalExpected",Map.of("quantity",expected.quantity(),"unitCost",expected.displayedUnitCost(),"COGS",expected.saleCost()));
            }
            if(warehouseFlow!=null) {
                var ownedDriver=driver;
                warehouseFlow.valuation(policy,(checked,checkedStore,reference,reportPath,reportResult) ->
                        valuation(ownedDriver,checked,checkedStore,reference,reportPath,reportResult),differences,result);
            }
            valuation(driver, item, store, expected, output, result);
            }
            Assert.assertTrue(differences.isEmpty(), String.join("; ", differences));
            result.put("numericalVerification", "Matched independent reference and final valuation report");
            result.put("status", "Blocked");
        } catch (Throwable problem) {
            failure = problem;
            result.put("status", "Failed – pending evidence classification");
            result.put("failureType", problem.getClass().getName());
            String detail = Objects.toString(problem.getMessage(), "");
            for (String key : List.of("ERP_TEST_USER", "ERP_TEST_PASS")) {
                String secret = System.getenv(key);
                if (secret != null && !secret.isBlank()) detail = detail.replace(secret, "[redacted]");
            }
            result.put("failureDetail", detail);
            if (driver != null) try {
                result.put("failureUrl", driver.getCurrentUrl());
                Files.write(output.resolve("failure.png"), ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
            } catch (RuntimeException unavailable) { result.put("failureScreenshot", "Unavailable"); }
        } finally {
            Files.writeString(output.resolve("execution-before-cleanup.json"), new JSONObject(result).toString(2));
            if (unitsFlow != null) try { unitsFlow.close(); result.put("unitsCleanup","Completed"); }
            catch(Throwable cleanup) { salesClean=false;result.put("unitsCleanup","Retained owned dependencies"); }
            if (boundariesFlow != null) try { boundariesFlow.close(); result.put("boundariesCleanup","Completed"); }
            catch(Throwable cleanup) { salesClean=false;result.put("boundariesCleanup","Retained owned dependencies"); }
            if (paired != null) try { paired.close(); result.put("pairedCleanup", "Completed"); }
            catch (Throwable cleanup) { salesClean=false; result.put("pairedCleanup", "Retained owned dependencies"); }
            if (sales != null) try { sales.close(); result.put("salesCleanup", "Completed"); }
            catch (Throwable cleanup) { salesClean = false; result.put("salesCleanup", "Retained owned dependencies"); }
            if(warehouseFlow!=null && salesClean)try { warehouseFlow.close();result.put("warehouseCleanup","Completed"); }
            catch(Throwable cleanup) { salesClean=false;result.put("warehouseCleanup","Retained owned dependencies"); }
            if (voucher != null && salesClean) try { voucher.close(); result.put("voucherCleanup", "Completed"); }
            catch (Throwable cleanup) { salesClean = false; result.put("voucherCleanup", "Retained owned dependencies"); }
            if (data != null && salesClean) try { data.close(); result.put("cleanup", "Completed"); }
            catch (Throwable cleanup) { result.put("cleanup", "Retained owned journal"); result.put("cleanupErrorType", cleanup.getClass().getName()); }
            if (!salesClean) result.put("cleanup", "Held until dependent sales/opening voucher cleanup");
            if (branch != null && driver != null) try {
                SuiteSupport.BusinessBranchPreparation.cleanupCostV2(driver, Path.of("").toAbsolutePath(),
                        branch, output.toAbsolutePath());
                result.put("branchCleanup", "Completed");
            } catch (Throwable cleanup) { result.put("branchCleanup", "Retained under ownership/recovery guards"); }
            boolean noBusinessSession = driver == null && branch == null && data == null
                    && !Files.exists(output.resolve("create-intent.json"));
            if (noBusinessSession) {
                result.put("cleanup", "No fixture or branch creation started");
                result.put("status", "Blocked – ERP session setup failed before any movement");
            } else if (!"Completed".equals(result.get("cleanup")) || !"Completed".equals(result.get("branchCleanup")))
                System.setProperty("costv2.cleanup.incomplete", "true");
            Files.writeString(output.resolve("result.json"), new JSONObject(result).toString(2));
            if (driver != null) WebDriverFactory.quitDriver(driver);
        }
        if (failure != null) throw new AssertionError("Opening path incomplete; inspect " + output, failure);
        throw new org.testng.SkipException("BLOCKED: numerical checkpoints executed; other warehouse/branch/configuration verification incomplete");
    }

    private Map<String, Object> snapshot(PurchaseTestData data, PurchaseTestData.Record item,
            PurchaseTestData.Record store, String phase, String quantity, String cost,
            Path output, List<Map<String, Object>> steps) throws Exception {
        var checks=new CostV2OpeningCheckpoints(control,checkpointDifferences);
        var stock=checks.snapshot(data,item,store,phase,quantity,cost,output,steps);
        if(warehouseControl!=null && !store.id().equals(warehouseControl.id()))
            checks.snapshot(data,item,warehouseControl,"other-warehouse-"+phase,"50","20",output,steps);
        return stock;
    }

    @SuppressWarnings("unchecked")
    private static void appendStore(Map<String,Object> recipe,PurchaseTestData.Record store,String cost) {
        var rows=new ArrayList<>((List<Map<String,Object>>)recipe.get("stores"));
        var row=new LinkedHashMap<>(rows.getFirst());row.put("storeId",store.id());row.put("openingBalance",0);row.put("costPrice",new BigDecimal(cost));
        rows.add(row);recipe.put("stores",rows);
    }

    private void valuation(WebDriver driver, PurchaseTestData.Record item, PurchaseTestData.Record store,
            CostOracle.OpeningReference expected, Path output, Map<String, Object> result) throws Exception {
        try (var report = new Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage(driver)) {
            report.open("items-reports", "تقارير الأصناف", "تقرير تقييم المخزن", "storeEvalutionReport");
            report.choose("المخزن", store.name());
            report.show("استعراض تقييم المخزن بسعر التكلفة");
            var filters = report.requestedFilters();
            result.put("valuationRequestedFilters", filters);
            Assert.assertEquals(((Map<?, ?>) filters.get("filters")).get("storeId"), store.id(), "Valuation must use the exact owned warehouse");
            var cells = report.cells();
            var evidenceCells = cells.stream().map(c -> Map.of("text", c.text(), "x", c.x(), "y", c.y(),
                    "width", c.width(), "height", c.height(), "page", c.page())).toList();
            Files.writeString(output.resolve("valuation-report-cells.json"), new JSONObject(Map.of(
                    "filters", filters, "cells", evidenceCells, "renderingErrors", report.renderingErrors())).toString(2));
            Files.write(output.resolve("valuation-report.png"), ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
            var row = TestSupport.ReportTableAssertions.row(cells, item.name(), "الصنف");
            result.put("valuationReport", Map.of("quantity", TestSupport.ReportTableAssertions.column(cells, row, "رصيد"),
                    "unitCost", TestSupport.ReportTableAssertions.column(cells, row, "تكلفة"),
                    "value", TestSupport.ReportTableAssertions.column(cells, row, "اجمالي تكلفه")));
            TestSupport.ReportTableAssertions.amount(cells, row, "رصيد", expected.quantity().toPlainString());
            TestSupport.ReportTableAssertions.amount(cells, row, "اجمالي تكلفه", expected.inventoryValue().toPlainString());
        }
    }
}
