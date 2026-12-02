package Purches;

import Plugin_ERP.Drivers.WebDriverFactory;
import Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage;
import Plugin_ERP.Util.VueComponentAccess;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.testng.Assert;

public final class CostV2PurchaseSmoke {
    @org.testng.annotations.Test(groups={"cost-v2","cost-smoke","average-cost",
            "direct-disbursement","purchase-module","sales-module","end-to-end","stock-reconciliation"})
    public void purchaseThenSaleHasExpectedCostAndBalance() throws Exception {
        main(new String[0]);
    }

    @org.testng.annotations.DataProvider
    public Object[][] returns() {
        return new Object[][] {{"linked", "2"}, {"linked", "4"}, {"free", "2"}};
    }

    @org.testng.annotations.Test(dataProvider="returns", groups={"cost-v2","sales-return-module","average-cost"})
    public void purchaseSaleAndReturnUseTodayCost(String mode, String quantity) throws Exception {
        run(new String[0], mode, quantity);
    }

    private static BigDecimal number(Object value) { return new BigDecimal(value.toString()); }
    private static void same(Object actual, String expected) {
        Assert.assertEquals(number(actual).compareTo(number(expected)), 0,
                "Actual " + actual + ", expected " + expected);
    }
    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        run(args, "", "0");
    }

    @SuppressWarnings("unchecked")
    private static void run(String[] args, String returnMode, String returnQuantity) throws Exception {
        final Path ROOT = Path.of(System.getProperty("costv2.evidence",
                "CostCalculationV2/evidence/attempt-" + UUID.randomUUID()));
        if (Files.isRegularFile(ROOT.resolve("result.json")))
            throw new IllegalArgumentException("Use a fresh evidence directory; previous attempts must be preserved");
        Files.createDirectories(ROOT);
        boolean recovery = args.length == 2 && args[0].equals("recover");
        if (args.length != 0 && !recovery) throw new IllegalArgumentException("Use recover followed by an explicit journal ID");
        if (!recovery) CostCalculationV2.CostV2Session.requireVersion();
        String suffix = recovery ? args[1] : UUID.randomUUID().toString().substring(0,12);
        var result = new LinkedHashMap<String,Object>();
        result.put("caseId",recovery ? "COST-V2-RECOVERY" : returnMode.isEmpty()
                ? "COST-V2-E2E-SMOKE-001" : returnMode.equals("linked")
                        ? "COST-V2-RET-LINKED-001" : "COST-V2-RET-FREE-001");
        if (!returnMode.isEmpty()) result.put("returnQuantity", returnQuantity);
        result.put("journal",suffix);
        result.put("prefix","COST_V2_TEST-");
        result.put("executionTarget",SuiteSupport.CostV2Target.configuration());
        result.put("versionEvidence",SuiteSupport.CostV2Target.preparation()
                ? "Ordinary Test preparation only; V2 qualification not claimed"
                : "Developer activation attestation relayed by user; evidence/version-confirmation.json");
        WebDriver driver = null;
        PurchaseTestData data = null;
        PurchaseModulePage page = null;
        Invoice.SalesWorkflow sales = null;
        Plugin_ERP.BranchProfiles.BranchProfile ownedBranch = null;
        String marker = "COST_V2_TEST-purchase-" + suffix;
        Throwable problem = null;
        try {
            driver = CostCalculationV2.CostV2Session.open();
            if (!recovery) {
                var request = new Plugin_ERP.BranchProfiles.BusinessRunRequest(
                        Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.PUBLIC,
                        Plugin_ERP.BranchProfiles.BranchPolicies.DiscountLevel.TRANSACTION,
                        Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy.NET_BASED,
                        Plugin_ERP.BranchProfiles.BranchPolicies.StocktakingMethod.PERIODIC, false);
                ownedBranch = SuiteSupport.BusinessBranchPreparation.prepareCostV2(driver, request,
                        Path.of("").toAbsolutePath(), ROOT.toAbsolutePath(), Map.of("costPricePolicy", "PricesAverage",
                                "immediatelyUpdateItemBalanceOnSales", true, "immediatelyUpdateItemBalanceOnPurch", true));
                result.put("ownedBranch", ownedBranch.name());
                driver.navigate().refresh();
                Plugin_ERP.BranchProfiles.BranchProfileReader.capture(driver, Duration.ofSeconds(45));
                Plugin_ERP.BranchProfiles.BranchSessionSelector.select(driver, ownedBranch);
                CostCalculationV2.CostV2Session.requireAutomaticPostingDisabled(driver);
            }
            var wait = new WebDriverWait(driver,Duration.ofSeconds(90));
            var policy = wait.until(d -> {
                var value=(Map<String,Object>)VueComponentAccess.execute(d,
                        "const b=erpVue.root()?.$store?.getters['app/currentBranch'];return b ? {cost:b.costPricePolicy,direct:b.immediatelyUpdateItemBalanceOnPurch,tax:b.taxPolicy} : null;");
                return value != null && value.get("cost") != null
                        && value.get("direct") != null && value.get("tax") != null ? value : null;
            });
            if (!recovery) {
                Assert.assertEquals(policy.get("cost"),"PricesAverage");
                Assert.assertEquals(policy.get("direct"),Boolean.TRUE);
            }
            result.put("policy",policy);
            if (recovery) {
                data = PurchaseTestData.resume(driver,suffix,"COST_V2_TEST-");
                result.put("status","Recovery Only");
                var ownedAccounts = new ArrayList<Map<String,Object>>();
                var journal = new org.json.JSONArray(Files.readString(
                        Path.of("target/purchase-fixtures/" + suffix + ".json")));
                for (int index=0;index<journal.length();index++) {
                    var row=journal.getJSONObject(index);
                    if (row.getString("endpoint").equals("Accounts")) {
                        var account=new PurchaseTestData.Record("Accounts",row.get("id"),
                                row.getString("name"),Map.of());
                        var stored=data.read(account);
                        Assert.assertTrue(data.owns(account,stored));
                        ownedAccounts.add(stored);
                    }
                }
                result.put("ownedAccountReadback",ownedAccounts);
                return;
            }
            data = new PurchaseTestData(driver,suffix,"COST_V2_TEST-");
            data.beginScenario();
            var itemValues = new PurchaseFixtureDefinitions(data).itemValues();
            if (Boolean.getBoolean("costv2.zero.initial.cost")) {
                var initialStores=(List<Map<String,Object>>)itemValues.get("stores");
                initialStores.forEach(row -> row.put("costPrice",0));
            }
            var item = data.fixture("zero-stock-item","Items",itemValues);
            var supplier = data.supplier();
            var agent = data.agent();
            var store = data.store(1);
            var before = data.read(item);
            result.put("before",before);
            same(data.balance(item,1),"0");
            page = new PurchaseModulePage(driver);
            page.puOpen("purch-invoice/new");
            page.puFormReady();
            page.puAwaitOwnedLookups(store.id(),supplier.id(),agent.id());
            page.puCapture(marker,store.id(),item.id(),"Purchases");
            page.puChoose("المخزن",store.name());
            page.puChoose("نوع السداد","آجل");
            page.puChoose("المورد",supplier.name());
            page.puChoose("مندوب",agent.name());
            page.puNotes(marker);
            page.puAddPicker(item.name());
            page.puQuantity(item.name(),"10");
            page.puSetLine(item.name(),"سعر الشراء","10");
            page.puWaitNet("100");
            page.puSave(false);
            page.puWaitSaveOutcome();
            page.puSettled();
            data.rememberAttempts(page.puAttempts(),page.puSaves(),marker);
            Assert.assertEquals(page.puSaves().size(),1);
            var saved = page.puSaves().getFirst();
            var values = (Map<String,Object>)saved.get("values");
            data.track("Purchases",saved.get("id"),marker,values);
            var invoice = data.read(new PurchaseTestData.Record("Purchases",saved.get("id"),marker,values));
            result.put("purchase",invoice);
            PurchaseTestData fixture = data;
            wait.until(d -> number(fixture.balance(item,1)).compareTo(number("10"))==0);
            var after = data.read(item);
            result.put("after",after);
            var stores = (List<Map<String,Object>>)after.get("stores");
            var stock = stores.stream().filter(row -> store.id().equals(row.get("storeId"))).findFirst().orElseThrow();
            result.put("expectedCost","10");
            result.put("expectedBalance","10");
            result.put("actualCost",stock.get("costPrice"));
            result.put("actualBalance",stock.get("currentBalance"));
            Files.write(ROOT.resolve("after-purchase.png"),((TakesScreenshot)driver).getScreenshotAs(OutputType.BYTES));
            same(stock.get("costPrice"),"10");
            same(stock.get("currentBalance"),"10");
            if (Boolean.getBoolean("costv2.refresh.before.sale")) {
                driver.navigate().refresh();
                wait.until(d -> Boolean.TRUE.equals(VueComponentAccess.execute(d,
                        "return !!erpVue.root()?.$store?.getters['app/currentBranch']?.id;")));
                result.put("refreshBeforeSale",true);
            }
            var customer = data.customer();
            var salesAgent = data.agent(false);
            sales = new Invoice.SalesWorkflow(driver,
                    new TestSupport.WorkflowEntity(item.id(),item.name()),
                    new TestSupport.WorkflowEntity(store.id(),store.name()),
                    new TestSupport.WorkflowEntity(customer.id(),customer.name()),
                    new TestSupport.WorkflowEntity(salesAgent.id(),salesAgent.name()),"COST_V2_TEST-");
            var sold = sales.sell("4");
            var persistedSale = data.read(new PurchaseTestData.Record(
                    sold.endpoint(),sold.id(),sold.note(),sold.values()));
            result.put("sale",persistedSale);
            var saleLines = (List<Map<String,Object>>)persistedSale.get("lines");
            result.put("actualSaleUnitCost",saleLines.getFirst().get("costPrice"));
            result.put("expectedSaleUnitCost","10");
            wait.until(d -> number(fixture.balance(item,1)).compareTo(number("6"))==0);
            same(data.balance(item,1),"6");
            result.put("actualFinalBalance",data.balance(item,1));
            result.put("afterSale",data.read(item));
            result.put("expectedFinalBalance","6");
            result.put("expectedCOGS","40");
            result.put("actualSaleUnitCost",saleLines.getFirst().get("costPrice"));
            Files.write(ROOT.resolve("after-sale.png"),((TakesScreenshot)driver).getScreenshotAs(OutputType.BYTES));
            if (!returnMode.isEmpty()) {
                var returned = returnMode.equals("linked") ? sales.returnPart(sold, returnQuantity)
                        : sales.freeReturn(returnQuantity);
                var savedReturn = sales.readOwned(returned);
                result.put("return", savedReturn);
                var returnLines = (List<Map<String,Object>>)savedReturn.get("lines");
                result.put("actualReturnUnitCost", returnLines.getFirst().get("costPrice"));
                result.put("expectedReturnUnitCost", "10");
                String returnedBalance = number("6").add(number(returnQuantity)).toPlainString();
                result.put("expectedAfterSaleBalance", "6");
                result.put("expectedFinalBalance", returnedBalance);
                wait.until(d -> number(fixture.balance(item,1)).compareTo(number(returnedBalance)) == 0);
                var afterReturn = data.read(item);
                result.put("afterReturn", afterReturn);
                result.put("actualFinalBalance", data.balance(item,1));
                var returnedStock = ((List<Map<String,Object>>)afterReturn.get("stores")).stream()
                        .filter(row -> store.id().equals(row.get("storeId"))).findFirst().orElseThrow();
                result.put("actualReturnInventoryCost", returnedStock.get("costPrice"));
                Files.write(ROOT.resolve("after-return.png"),((TakesScreenshot)driver).getScreenshotAs(OutputType.BYTES));
                same(returnLines.getFirst().get("costPrice"), "10");
                same(returnedStock.get("costPrice"), "10");
            }
            same(saleLines.getFirst().get("costPrice"),"10");
            result.put("status","Passed");
        } catch (Throwable error) {
            problem = error;
            result.put("status",error instanceof AssertionError ? "Failed – Needs Classification" : "Failed – Automation Issue");
            result.put("errorType",error.getClass().getSimpleName());
            String detail=Objects.toString(error.getMessage(),"");
            for(String key:List.of("ERP_TEST_USER","ERP_TEST_PASS")){
                String secret=System.getenv(key);
                if(secret!=null && !secret.isEmpty()) detail=detail.replace(secret,"[redacted]");
            }
            result.put("errorDetail",detail);
            if (driver instanceof TakesScreenshot camera)
                Files.write(ROOT.resolve("failure.png"),camera.getScreenshotAs(OutputType.BYTES));
        } finally {
            Files.writeString(ROOT.resolve("execution-before-cleanup.json"),new org.json.JSONObject(result).toString(2));
            boolean saleCleaned = true;
            if (sales != null) {
                try { sales.close(); result.put("salesCleanup","Completed"); }
                catch (Throwable cleanup) {
                    System.setProperty("costv2.cleanup.incomplete", "true");
                    saleCleaned = false;
                    result.put("salesCleanup","Retained sales journal");
                    result.put("cleanup","Purchase journal retained while dependent sales cleanup is incomplete");
                    result.put("businessVerification",result.get("status"));
                    result.put("status","Failed – Automation Issue");
                    result.put("salesCleanupError",cleanup.getMessage());
                    if (problem == null) problem = cleanup;
                }
            }
            if (data != null && saleCleaned) {
                try {
                    if (page != null) data.rememberAttempts(page.puAttempts(),page.puSaves(),marker);
                    data.close();
                    result.put("cleanup","Completed");
                } catch (Throwable cleanup) {
                    System.setProperty("costv2.cleanup.incomplete", "true");
                    result.put("cleanup","Retained journal; recovery required");
                    result.put("businessVerification",result.get("status"));
                    result.put("status","Failed – Automation Issue");
                    result.put("cleanupErrorType",cleanup.getClass().getSimpleName());
                    result.put("cleanupError",cleanup.getMessage());
                    if (problem == null) problem=cleanup;
                }
            }
            if (driver != null && ownedBranch != null) {
                try {
                    SuiteSupport.BusinessBranchPreparation.cleanupCostV2(driver,
                            Path.of("").toAbsolutePath(), ownedBranch, ROOT.toAbsolutePath());
                    result.put("branchCleanup", "Completed");
                } catch (Throwable cleanup) {
                    System.setProperty("costv2.cleanup.incomplete", "true");
                    result.put("branchCleanup", "Retained with recovery evidence");
                    if (problem == null) problem = cleanup;
                }
            }
            if (driver != null) {
                try { WebDriverFactory.quitDriver(driver); }
                catch (RuntimeException quitFailure) {
                    result.put("browserCloseErrorType",quitFailure.getClass().getSimpleName());
                    if (problem == null) problem = quitFailure;
                }
            }
            Files.writeString(ROOT.resolve("result.json"),new org.json.JSONObject(result).toString(2));
            if (recovery && problem != null)
                throw new AssertionError("Explicit owned recovery incomplete",problem);
        }
        if (problem != null) throw new AssertionError("Cost V2 smoke failed; inspect local evidence",problem);
    }
}
