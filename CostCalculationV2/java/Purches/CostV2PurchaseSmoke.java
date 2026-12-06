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

public final class CostV2PurchaseSmoke extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @org.testng.annotations.Test(groups={"cost-v2","cost-smoke","average-cost",
            "direct-disbursement","purchase-module","sales-module","end-to-end","stock-reconciliation"})
    public void purchaseThenSaleHasExpectedCostAndBalance() throws Exception {
        run(new String[0], "", "0");
    }

    @org.testng.annotations.DataProvider
    public Object[][] returns() {
        return new Object[][] {{"linked", "2"}, {"linked", "4"}, {"free", "2"}};
    }

    @org.testng.annotations.Test(dataProvider="returns", groups={"cost-v2","sales-return-module","average-cost"})
    public void purchaseSaleAndReturnUseTodayCost(String mode, String quantity) throws Exception {
        run(new String[0], mode, quantity);
    }

    protected static BigDecimal number(Object value) { return new BigDecimal(value.toString()); }
    private static void same(Object actual, String expected) {
        Assert.assertEquals(number(actual).compareTo(number(expected)), 0,
                "Actual " + actual + ", expected " + expected);
    }
    @SuppressWarnings("unchecked")
    private void run(String[] args, String returnMode, String returnQuantity) throws Exception {
        final Path ROOT = Path.of(System.getProperty("costv2.evidence",
                "CostCalculationV2/evidence/attempt-" + UUID.randomUUID()));
        if (Files.isRegularFile(ROOT.resolve("result.json")))
            throw new IllegalArgumentException("Use a fresh evidence directory; previous attempts must be preserved");
        Files.createDirectories(ROOT);
        boolean recovery = args.length == 2 && args[0].equals("recover");
        if (args.length != 0 && !recovery) throw new IllegalArgumentException("Use recover followed by an explicit journal ID");
        String suffix = recovery ? args[1] : UUID.randomUUID().toString().substring(0,12);
        var result = new LinkedHashMap<String,Object>();
        var phaseMilliseconds=new LinkedHashMap<String,Long>();
        result.put("phaseMilliseconds",phaseMilliseconds);
        long phaseStarted=System.nanoTime();
        result.put("caseId",recovery ? "COST-V2-RECOVERY" : returnMode.isEmpty()
                ? "COST-V2-E2E-SMOKE-001" : returnMode.equals("linked")
                        ? "COST-V2-RET-LINKED-001" : "COST-V2-RET-FREE-001");
        if (!returnMode.isEmpty()) result.put("returnQuantity", returnQuantity);
        result.put("journal",suffix);
        result.put("prefix","QA-PU-");
        result.put("executionTarget",SuiteSupport.CostV2Target.executionConfiguration());
        result.put("versionEvidence",SuiteSupport.CostV2Target.preparation()
                ? "Ordinary Test preparation only; V2 qualification not claimed"
                : "Developer activation attestation relayed by user; evidence/version-confirmation.json");
        WebDriver driver = null;
        PurchaseTestData data = null;
        PurchaseModulePage page = null;
        Invoice.SalesWorkflow sales = null;
        Plugin_ERP.BranchProfiles.BranchProfile ownedBranch = null;
        CostScenarioSettings settingsSteps=null;
        String marker = "QA-PU-purchase-" + suffix;
        Throwable problem = null;
        try {
            if (!recovery) {
                var selected=CostScenarioSettings.selected();
                var request = new Plugin_ERP.BranchProfiles.BusinessRunRequest(selected.activityType(),selected.discountLevel(),selected.taxPolicy(),selected.stocktakingMethod(),Boolean.getBoolean("business.additionalTax"),
                        Plugin_ERP.BranchProfiles.StockEffectSelection.sales(),Plugin_ERP.BranchProfiles.StockEffectSelection.purchases(),Plugin_ERP.BranchProfiles.CostPolicySelection.selected());
                var settings=Map.<String,Object>of("costPricePolicy", "PricesAverage",
                        "immediatelyUpdateItemBalanceOnSales", true, "immediatelyUpdateItemBalanceOnPurch", true);
                settingsSteps=CostScenarioSettings.open(this,request,settings,ROOT);
                driver=Plugin_ERP.Drivers.WebDriverFactory.getDriver();
                ownedBranch=Plugin_ERP.BranchProfiles.BranchProfileScope.currentOrSelected().orElseThrow();
                result.put("ownedBranch",ownedBranch.name());
            } else {
                driver = Plugin_ERP.Drivers.WebDriverFactory.getDriver();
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
            phaseMilliseconds.put("browser-login-branch",(System.nanoTime()-phaseStarted)/1_000_000);
            phaseStarted=System.nanoTime();
            if (recovery) {
                data = PurchaseTestData.resume(driver,suffix,"QA-PU-");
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
            data = this.data;
            result.put("fixtureLifecycle","PurchaseScenarioTest");
            var itemValues = new PurchaseFixtureDefinitions(data).itemValues();
            if (Boolean.getBoolean("costv2.zero.initial.cost")) {
                var initialStores=(List<Map<String,Object>>)itemValues.get("stores");
                initialStores.forEach(row -> row.put("costPrice",0));
            }
            var item = data.fixture("zero-stock-item","Items",itemValues);
            var supplier = data.supplier();
            var agent = data.agent();
            var store = data.store(1);
            PurchaseTestData fixture=data;
            java.util.function.Supplier<Map<String,Object>> readItem=()->{
                var value=fixture.read(item);result.put("lastOwnedItemReadback",value);return value;
            };
            var before=CostStockCheckpoint.await(driver,readItem,store.id(),"0",null);
            result.put("before",before.item());
            phaseMilliseconds.put("owned-master-setup",(System.nanoTime()-phaseStarted)/1_000_000);
            phaseStarted=System.nanoTime();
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
            var after=CostStockCheckpoint.await(driver,readItem,store.id(),"10","10");
            result.put("after",after.item());
            var stock=after.stock();
            result.put("expectedCost","10");
            result.put("expectedBalance","10");
            result.put("actualCost",stock.get("costPrice"));
            result.put("actualBalance",stock.get("currentBalance"));
            Files.write(ROOT.resolve("after-purchase.png"),((TakesScreenshot)driver).getScreenshotAs(OutputType.BYTES));
            same(stock.get("costPrice"),"10");
            same(stock.get("currentBalance"),"10");
            phaseMilliseconds.put("purchase-ui-and-readback",(System.nanoTime()-phaseStarted)/1_000_000);
            phaseStarted=System.nanoTime();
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
                    new TestSupport.WorkflowEntity(salesAgent.id(),salesAgent.name()));
            var sold = sales.sell("4");
            var persistedSale = data.read(new PurchaseTestData.Record(
                    sold.endpoint(),sold.id(),sold.note(),sold.values()));
            result.put("sale",persistedSale);
            var saleLines = (List<Map<String,Object>>)persistedSale.get("lines");
            result.put("actualSaleUnitCost",saleLines.getFirst().get("costPrice"));
            result.put("expectedSaleUnitCost","10");
            var afterSale=CostStockCheckpoint.await(driver,readItem,store.id(),"6","10");
            result.put("actualFinalBalance",afterSale.stock().get("currentBalance"));
            result.put("afterSale",afterSale.item());
            result.put("expectedFinalBalance","6");
            result.put("expectedCOGS","40");
            result.put("actualSaleUnitCost",saleLines.getFirst().get("costPrice"));
            Files.write(ROOT.resolve("after-sale.png"),((TakesScreenshot)driver).getScreenshotAs(OutputType.BYTES));
            phaseMilliseconds.put("sale-fixtures-ui-and-readback",(System.nanoTime()-phaseStarted)/1_000_000);
            phaseStarted=System.nanoTime();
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
                var afterReturn=CostStockCheckpoint.await(driver,readItem,store.id(),returnedBalance,"10");
                result.put("afterReturn",afterReturn.item());
                result.put("actualFinalBalance",afterReturn.stock().get("currentBalance"));
                var returnedStock=afterReturn.stock();
                result.put("actualReturnInventoryCost", returnedStock.get("costPrice"));
                Files.write(ROOT.resolve("after-return.png"),((TakesScreenshot)driver).getScreenshotAs(OutputType.BYTES));
                same(returnLines.getFirst().get("costPrice"), "10");
                same(returnedStock.get("costPrice"), "10");
            }
            same(saleLines.getFirst().get("costPrice"),"10");
            if(!returnMode.isEmpty())phaseMilliseconds.put("return-ui-and-readback",(System.nanoTime()-phaseStarted)/1_000_000);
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
            try {
                if(page!=null&&data!=null)data.rememberAttempts(page.puAttempts(),page.puSaves(),marker);
                if(sales!=null)sales.close();
                if(data!=null)data.journal();
                if(settingsSteps!=null)settingsSteps.close();
                result.put("cleanup","Original purchase class lifecycle owns remaining records");
            }catch(Throwable cleanup){
                result.put("cleanup","Original recovery journals preserved");
                if(problem==null)problem=cleanup;else problem.addSuppressed(cleanup);
            }
            Files.writeString(ROOT.resolve("result.json"),new org.json.JSONObject(result).toString(2));
            if (recovery && problem != null)
                throw new AssertionError("Explicit owned recovery incomplete",problem);
        }
        if (problem != null) throw new AssertionError("Cost V2 smoke failed; inspect local evidence",problem);
    }
}
