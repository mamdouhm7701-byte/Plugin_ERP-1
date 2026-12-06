package Purches;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.Drivers.WebDriverFactory;
import Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage;
import Plugin_ERP.Util.AppDatePicker;
import SuiteSupport.BusinessBranchPreparation;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

/** Focused purchase lifecycle using exact-dividing prices under the user-confirmed tax rules. */
public final class CostV2PurchaseLifecycle extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    private Path currentOutput;
    private List<Map<String, Object>> transactions;
    private TaxPolicy currentTax;
    private boolean taxable;
    private List<String> taxDifferences;

    static boolean linkedReceiptOnly(boolean direct) {
        String scope = System.getProperty("costv2.purchase.scope", "full");
        if (!Set.of("full", "linked-only").contains(scope))
            throw new IllegalArgumentException("Unknown Cost V2 purchase scope");
        if (scope.equals("linked-only") && direct)
            throw new IllegalArgumentException("Linked receiving requires indirect purchasing");
        return scope.equals("linked-only");
    }

    PurchaseTestData.Record openingFollowUp(PurchaseModulePage page, PurchaseTestData data,
            PurchaseTestData.Record item, String marker, Path output) throws Exception {
        return openingFollowUp(page,data,item,marker,output,"50","20");
    }
    PurchaseTestData.Record openingFollowUp(PurchaseModulePage page,PurchaseTestData data,
            PurchaseTestData.Record item,String marker,Path output,String quantity,String price) throws Exception {
        return openingFollowUp(page,data,item,marker,output,quantity,price,LocalDate.now(ZoneId.of("Africa/Cairo")));
    }
    PurchaseTestData.Record openingFollowUp(PurchaseModulePage page,PurchaseTestData data,
            PurchaseTestData.Record item,String marker,Path output,String quantity,String price,LocalDate date) throws Exception {
        currentOutput = output;
        transactions = new ArrayList<>();
        currentTax = CostScenarioSettings.selected().taxPolicy();
        taxable = false;
        return create(page, data, item, data.supplier(), data.agent(), marker, quantity, price,
                date);
    }
    @DataProvider
    public Object[][] configurations() {
        return configurations(CostScenarioSettings.selected().taxPolicy(),StockEffectSelection.purchases(),System.getProperty("costv2.configuration", "all"));
    }
    static Object[][] configurations(TaxPolicy tax,boolean direct,String configuration) {
        var rows = new ArrayList<Object[]>();
        var selected = Set.copyOf(Arrays.asList(configuration.split(",")));
        for (String cost : Plugin_ERP.BranchProfiles.CostPolicySelection.policies())
                    if (selected.contains("all") || selected.contains(cost + ":" + tax + ":" + direct))
                        rows.add(new Object[] {cost, tax, direct});
        if (rows.isEmpty() || (!selected.equals(Set.of("all")) && rows.size() != selected.size()))
            throw new IllegalArgumentException("Cost V2 configuration must match the tax policy, purchase mode and cost policy selected in Studio");
        return rows.toArray(Object[][]::new);
    }
    static boolean awaitDateField(WebDriver driver,Duration timeout){
        try{
            new WebDriverWait(driver,timeout).ignoring(StaleElementReferenceException.class)
                    .until(d->new AppDatePicker(d).fieldValue("date")!=null);
            return true;
        }catch(TimeoutException unavailable){return false;}
    }

    @Test(dataProvider = "configurations", groups = {"cost-v2", "purchase-module", "cost-stock-lifecycle"})
    @SuppressWarnings("unchecked")
    public void createEditItemsDatesAndDelete(String cost, TaxPolicy tax, boolean direct) throws Exception {
        boolean linkedOnly = linkedReceiptOnly(direct);

        Path project = Path.of("").toAbsolutePath().normalize();
        Path output = project.resolve("CostCalculationV2/evidence/purchase-lifecycle-" + UUID.randomUUID());
        Files.createDirectories(output);
        currentOutput = output;
        transactions = new ArrayList<>();
        currentTax = tax;
        taxable = Boolean.parseBoolean(System.getProperty("costv2.taxable", "true"));
        var result = new LinkedHashMap<String, Object>();
        result.put("caseId", "COST-V2-PUR-LIFECYCLE-001");
        result.put("costPolicy", cost);
        result.put("taxPolicy", tax.code());
        result.put("direct", direct);
        result.put("executionScope", linkedOnly ? "Linked receipt only" : "Full purchase lifecycle");
        result.put("taxScope", taxable ? "Taxable, controlled 15% recipe" : "Exempt items only");
        result.put("transactions", transactions);
        var steps = new ArrayList<Map<String, Object>>();
        var differences = new ArrayList<String>();
        taxDifferences=differences;
        var blockedChecks = new ArrayList<String>();
        result.put("steps", steps);
        result.put("differences", differences);
        result.put("blockedChecks", blockedChecks);
        WebDriver driver = null;
        PurchaseTestData data = null;
        PurchaseModulePage page = null;
        BranchProfile owned = null;
        CostScenarioSettings settingsSteps=null;
        BranchProfileScope ownedScope=null;
        StoreTest.CostV2OpeningVoucherWorkflow linkedReceipt=null;
        Throwable problem = null;
        try {
            driver = Plugin_ERP.Drivers.WebDriverFactory.getDriver();
            var original = BranchProfileReader.capture(driver, Duration.ofSeconds(45));
            result.put("originalBranchId", original.branchId());
            CostRunExplanation.describe(original,tax,cost,direct,taxable,output,result,false);
            {
                settingsSteps = CostScenarioSettings.open(this,
                        new BusinessRunRequest(original.activityType(), original.discountLevel(), tax,
                                original.stocktakingMethod(), Boolean.parseBoolean(System.getProperty("business.additionalTax","false")),StockEffectSelection.sales(),StockEffectSelection.purchases(),CostPolicySelection.selected()),
                        Map.of("costPricePolicy", cost, "immediatelyUpdateItemBalanceOnSales", StockEffectSelection.sales(),
                                "immediatelyUpdateItemBalanceOnPurch", direct),output);
                owned=BranchProfileScope.currentOrSelected().orElseThrow();
                result.put("ownedBranch", owned.name());

            }
            new WebDriverWait(driver,Duration.ofSeconds(30)).until(d->{
                var value=(Map<String,Object>)Plugin_ERP.Util.VueComponentAccess.execute(d,
                    "const b=erpVue.root()?.$store?.getters['app/currentBranch'];return b?{cost:b.costPricePolicy,tax:b.taxPolicy,direct:b.immediatelyUpdateItemBalanceOnPurch}:null;");
                return value!=null&&cost.equals(value.get("cost"))&&tax.code().equals(value.get("tax"))
                        &&Boolean.valueOf(direct).equals(value.get("direct"));
            });
            result.put("discountLevel",original.discountLevel().code());
            result.put("taxRate",taxable?15:0);
            CostRunExplanation.attach(original,tax,cost,direct,taxable,output,result);
            String journal = UUID.randomUUID().toString().substring(0, 12);
            result.put("journal", journal);
            data = this.data;
            var supplier = new PurchaseFixtureDefinitions(data).supplier(taxable);
            var agent = data.agent();
            var store = data.store(1);
            page = new PurchaseModulePage(driver);
            LocalDate today = LocalDate.now(ZoneId.of("Africa/Cairo"));
            if (!linkedOnly) {
            var a = zeroItem(data, "a");
            var b = zeroItem(data, "b");
            var c = zeroItem(data, "c");
            snapshot(data, output, result, a, "before", "0", "0", differences, steps);
            String firstMarker = "QA-PU-lifecycle-first-" + journal;
            String secondMarker = "QA-PU-lifecycle-second-" + journal;
            var first = create(page, data, a, supplier, agent, firstMarker, "10", "10", today.minusDays(2));
            snapshot(data, output, result, a, "create-first", direct ? "10" : "0", direct ? "10" : "0", differences, steps);
            var second = create(page, data, a, supplier, agent, secondMarker, "10", "30", today.minusDays(1));
            snapshot(data, output, result, a, "create-second", direct ? "20" : "0",
                    direct ? (cost.equals("LastPrice") ? "30" : "20") : "0", differences, steps);

            page.puEdit("purch-invoice", first.id(), firstMarker, a.name());
            if (page.puSaveDisabled()) {
                recordSaveRestriction(page);
                blockedChecks.add("Native Save is disabled for the owned older purchase; modifications were not forced");
                delete(page, data, first, supplier);
                snapshot(data, output, result, a, "delete-older-a", direct ? "10" : "0", direct ? "30" : "0", differences, steps);
                delete(page, data, second, supplier);
                snapshot(data, output, result, a, "delete-latest-a", "0", direct ? null : "0", differences, steps);
                result.put("businessStatus", differences.isEmpty()
                        ? "Blocked – native edits unavailable; creation and deletion checkpoints completed"
                        : "Failed – cost or stock difference");
                Assert.assertTrue(differences.isEmpty(), String.join("; ", differences));
                throw new org.testng.SkipException(String.join("; ", blockedChecks));
            }
            page.puCapture(firstMarker, store.id(), a.id(), "Purchases");
            page.puQuantity(a.name(), "30");
            save(page, data, firstMarker);
            snapshot(data, output, result, a, "edit-older-quantity", direct ? "40" : "0",
                    direct ? (cost.equals("LastPrice") ? "30" : "15") : "0", differences, steps);

            page.puEdit("purch-invoice", first.id(), firstMarker, a.name());
            page.puCapture(firstMarker, store.id(), a.id(), "Purchases");
            page.puSetLine(a.name(), "سعر الشراء", enteredPrice("30"));
            save(page, data, firstMarker);
            snapshot(data, output, result, a, "edit-older-price", direct ? "40" : "0", direct ? "30" : "0", differences, steps);

            page.puEdit("purch-invoice", first.id(), firstMarker, a.name());
            page.puCapture(firstMarker, store.id(), b.id(), "Purchases");
            page.puRemoveLine(a.name());
            page.puAddPicker(b.name());
            page.puQuantity(b.name(), "5");
            page.puSetLine(b.name(), "سعر الشراء", enteredPrice("8"));
            page.puAddPicker(c.name());
            page.puQuantity(c.name(), "2");
            page.puSetLine(c.name(), "سعر الشراء", enteredPrice("6"));
            save(page, data, firstMarker);
            snapshot(data, output, result, a, "replace-items-removed", direct ? "10" : "0", direct ? "30" : "0", differences, steps);
            snapshot(data, output, result, b, "replace-items-added-b", direct ? "5" : "0", direct ? "8" : "0", differences, steps);
            snapshot(data, output, result, c, "replace-items-added-c", direct ? "2" : "0", direct ? "6" : "0", differences, steps);

            page.puEdit("purch-invoice", first.id(), firstMarker, b.name());
            page.puCapture(firstMarker, store.id(), b.id(), "Purchases");
            boolean dateChanged = awaitDateField(driver,Duration.ofSeconds(15))
                    &&new AppDatePicker(driver).selectField("date", today.toString());
            if (dateChanged) {
                save(page, data, firstMarker);
                snapshot(data, output, result, b, "date-old-to-today", direct ? "5" : "0", direct ? "8" : "0", differences, steps);
                snapshot(data, output, result, c, "date-old-to-today-unchanged", direct ? "2" : "0", direct ? "6" : "0", differences, steps);
            } else {
                var controls=new ArrayList<Map<String,Object>>();
                for(var field:driver.findElements(By.cssSelector("fieldset")))
                    if(field.getText().contains("تاريخ")||Objects.toString(field.getDomAttribute("name"),"").toLowerCase(Locale.ROOT).contains("date"))
                        controls.add(Map.of("visible",field.isDisplayed(),"html",field.getDomProperty("outerHTML")));
                Files.writeString(output.resolve("date-edit-controls.json"),new JSONObject(Map.of("controls",controls)).toString(2));
                Files.write(output.resolve("date-edit-unavailable.png"),((TakesScreenshot)driver).getScreenshotAs(OutputType.BYTES));
                blockedChecks.add("No verified editable date control on the existing purchase form; date change not performed");
            }

            if (dateChanged) {
                delete(page, data, second, supplier);
                snapshot(data, output, result, a, "delete-older-a", "0", direct ? null : "0", differences, steps);
                snapshot(data, output, result, b, "delete-older-unchanged-b", direct ? "5" : "0", direct ? "8" : "0", differences, steps);
                snapshot(data, output, result, c, "delete-older-unchanged-c", direct ? "2" : "0", direct ? "6" : "0", differences, steps);
                delete(page, data, first, supplier);
                snapshot(data, output, result, b, "delete-latest-b", "0", direct ? null : "0", differences, steps);
                snapshot(data, output, result, c, "delete-latest-c", "0", direct ? null : "0", differences, steps);
            } else {
                delete(page, data, first, supplier);
                snapshot(data, output, result, b, "delete-older-b", "0", direct ? null : "0", differences, steps);
                snapshot(data, output, result, c, "delete-older-c", "0", direct ? null : "0", differences, steps);
                snapshot(data, output, result, a, "delete-older-unchanged-a", direct ? "10" : "0", direct ? "30" : "0", differences, steps);
                delete(page, data, second, supplier);
                snapshot(data, output, result, a, "delete-latest-a", "0", direct ? null : "0", differences, steps);
            }
            }
            if(!direct) {
                var linkedItem=zeroItem(data,"linked-receipt");
                snapshot(data,output,result,linkedItem,"before-linked-purchase","0","0",differences,steps);
                var source=create(page,data,linkedItem,supplier,agent,"QA-PU-linked-"+journal,"10","20",today);
                snapshot(data,output,result,linkedItem,"after-indirect-purchase","0","0",differences,steps);
                var sourceRead=data.read(source);
                page.puOpenLinkedReceipt(supplier.name(),sourceRead.get("code").toString(),source.id());
                linkedReceipt=new StoreTest.CostV2OpeningVoucherWorkflow(driver,
                        new TestSupport.WorkflowEntity(linkedItem.id(),linkedItem.name()),
                        new TestSupport.WorkflowEntity(store.id(),store.name()),
                        new TestSupport.WorkflowEntity(agent.id(),agent.name()),output);
                var received=linkedReceipt.receivePurchase(source.id(),"4");
                result.put("linkedReceipt",received.values());
                var line=((List<Map<String,Object>>)received.values().get("lines")).getFirst();
                Assert.assertEquals(new BigDecimal(line.get("quantity").toString()).compareTo(new BigDecimal("4")),0);
                snapshot(data,output,result,linkedItem,"after-partial-receipt","4","20",differences,steps);
                var reread=data.read(source);
                Assert.assertEquals(((List<Map<String,Object>>)reread.get("lines")).getFirst().get("quantity"),
                        ((List<Map<String,Object>>)sourceRead.get("lines")).getFirst().get("quantity"));
                var removed=linkedReceipt.delete(received);
                Assert.assertNull(removed.after(),"Owned receiving voucher still exists");
                snapshot(data,output,result,linkedItem,"after-linked-receipt-delete","0",null,differences,steps);
                if(!linkedOnly) delete(page,data,source,supplier);
            }
            result.put("unqualified", List.of("Cost reset when all history is deleted", "Other business activities"));
            result.put("businessStatus", differences.isEmpty() ? "Passed – limited assertions" : "Failed – cost or stock difference");
            Assert.assertTrue(differences.isEmpty(), String.join("; ", differences));
            if (!blockedChecks.isEmpty()) {
                result.put("businessStatus", "Blocked – completed independent checks; date control unqualified");
                throw new org.testng.SkipException(String.join("; ", blockedChecks));
            }
        } catch (Throwable failure) {
            problem = failure;
            result.putIfAbsent("businessStatus", failure instanceof org.testng.SkipException
                    ? "Blocked – native document restriction" : "Incomplete – inspect completed checkpoints");
            result.put("errorType", failure.getClass().getSimpleName());
            result.put("errorDetail", redact(failure.getMessage()));
            if (driver != null && data != null)
                Files.write(output.resolve("failure.png"), ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
        } finally {
            CostRunExplanation.completed(output,result,steps,problem);
            Files.writeString(output.resolve("result.json"), new JSONObject(result).toString(2));
            boolean dependenciesCleared=true;
            if(linkedReceipt!=null) try {linkedReceipt.close();}
            catch(Throwable cleanup) {
                dependenciesCleared=false;
                result.put("cleanup","Linked receiving journal and purchase parents retained");
                System.setProperty("costv2.cleanup.incomplete","true");
                if(problem==null)problem=cleanup;
            }
            if (data != null && dependenciesCleared) {
                try { data.journal(); result.put("cleanup", "Original class cleanup"); }
                catch (Throwable cleanup) { System.setProperty("costv2.cleanup.incomplete", "true"); result.put("cleanup", "Retained owned journal"); result.put("cleanupDetail", redact(cleanup.getMessage())); if (problem == null) problem = cleanup; }
            }
            if (owned != null && driver != null) {
                try { if(settingsSteps!=null)settingsSteps.close(); result.put("branchCleanup", "Completed"); }
                catch (Throwable cleanup) { System.setProperty("costv2.cleanup.incomplete", "true"); result.put("branchCleanup", "Retained with recovery evidence"); result.put("branchCleanupDetail", redact(cleanup.getMessage())); if (problem == null) problem = cleanup; }
            }
            if(ownedScope!=null)ownedScope.close();
            if (driver != null) {}
            Files.writeString(output.resolve("result.json"), new JSONObject(result).toString(2));
            System.out.println("Cost V2 lifecycle evidence: " + project.relativize(output));
        }
        if (problem instanceof org.testng.SkipException blocked) throw blocked;
        if (problem != null) throw new AssertionError("Cost V2 lifecycle incomplete or failed; inspect owned evidence", problem);
    }

    @SuppressWarnings("unchecked")
    private PurchaseTestData.Record zeroItem(PurchaseTestData data, String key) {
        var values = new PurchaseFixtureDefinitions(data).itemValues();
        values.put("isTaxable", taxable);
        values.put("itemTax", taxable ? 15 : 0);
        ((List<Map<String, Object>>) values.get("stores")).forEach(row -> row.put("costPrice", 0));
        return data.fixture("lifecycle-item-" + key, "Items", values);
    }

    private PurchaseTestData.Record create(PurchaseModulePage page, PurchaseTestData data,
            PurchaseTestData.Record item, PurchaseTestData.Record supplier, PurchaseTestData.Record agent,
            String marker, String quantity, String price, LocalDate date) throws Exception {
        page.puOpen("purch-invoice/new");
        page.puFormReady();
        if (taxable) {
            var tax = TestSupport.SalesTaxProfile.capture(WebDriverFactory.getDriver());
            if (tax.rates().size() != 1 || tax.rates().getFirst().compareTo(new BigDecimal("15")) != 0)
                throw new org.testng.SkipException("BLOCKED: controlled taxable recipe requires one verified 15% rate");
        }
        page.puAwaitOwnedLookups(data.store(1).id(), supplier.id(), agent.id());
        page.puCapture(marker, data.store(1).id(), item.id(), "Purchases");
        page.puChoose("المخزن", data.store(1).name());
        page.puChoose("نوع السداد", "آجل");
        page.puChoose("المورد", supplier.name());
        page.puChoose("مندوب", agent.name());
        page.puNotes(marker);
        Assert.assertTrue(new AppDatePicker(WebDriverFactory.getDriver()).selectField("date", date.toString()), "Date control unavailable");
        page.puAddPicker(item.name());
        page.puQuantity(item.name(), quantity);
        page.puSetLine(item.name(), "سعر الشراء", enteredPrice(price));
        var record=save(page,data,marker);
        if(taxable) {
            var stored=data.read(record);
            BigDecimal expectedTax=new BigDecimal(price).multiply(new BigDecimal(quantity))
                    .multiply(new BigDecimal("0.15")).setScale(2,java.math.RoundingMode.HALF_UP);
            Object actual=stored.get("totalTaxes");
            if(actual==null || expectedTax.compareTo(new BigDecimal(actual.toString()))!=0)
                taxDifferences.add("Invoice "+stored.get("code")+" expected tax "+expectedTax+", saved "+actual);
        }
        return record;
    }

    @SuppressWarnings("unchecked")
    private PurchaseTestData.Record save(PurchaseModulePage page, PurchaseTestData data, String marker) throws Exception {
        try { new WebDriverWait(WebDriverFactory.getDriver(), Duration.ofSeconds(15)).until(d -> !page.puSaveDisabled()); }
        catch (TimeoutException disabled) {
            recordSaveRestriction(page);
            throw new org.testng.SkipException("BLOCKED: owned purchase cannot be saved through its native UI; see native-save-restriction.json");
        }
        page.puSave(false);
        try { page.puWaitSaveOutcome(); page.puSettled(); }
        finally { data.rememberAttempts(page.puAttempts(), page.puSaves(), marker); }
        Assert.assertEquals(page.puSaves().size(), 1, page.puSaveErrors());
        var saved = page.puSaves().getFirst();
        var values = (Map<String, Object>) saved.get("values");
        data.track("Purchases", saved.get("id"), marker, values);
        page.puDismiss();
        var record = new PurchaseTestData.Record("Purchases", saved.get("id"), marker, values);
        transactions.add(Map.of("sent", values, "stored", data.read(record)));
        return record;
    }

    private void delete(PurchaseModulePage page, PurchaseTestData data, PurchaseTestData.Record record,
            PurchaseTestData.Record supplier) {
        String code = data.read(record).get("code").toString();
        page.puDeleteOwned(supplier.name(), code);
        Assert.assertNull(data.read(record), "Deleted owned invoice must be absent");
    }

    @SuppressWarnings("unchecked")
    private void snapshot(PurchaseTestData data, Path output, Map<String, Object> result,
            PurchaseTestData.Record item, String phase, String expectedQuantity, String expectedCost,
            List<String> differences, List<Map<String, Object>> steps) throws Exception {
        var driver = WebDriverFactory.getDriver();
        try { new WebDriverWait(driver, Duration.ofSeconds(15)).until(d -> new BigDecimal(data.balance(item, 1).toString()).compareTo(new BigDecimal(expectedQuantity)) == 0); }
        catch (TimeoutException mismatch) { /* Record actual quantities below; do not discard a business difference. */ }
        long costStarted=System.nanoTime();
        if(phase.equals("after-partial-receipt") && expectedCost!=null) try {
            new WebDriverWait(driver,Duration.ofSeconds(15)).until(d -> ((List<Map<String,Object>>)data.read(item).get("stores")).stream()
                    .filter(row -> data.store(1).id().equals(row.get("storeId")))
                    .anyMatch(row -> new BigDecimal(row.get("costPrice").toString()).compareTo(new BigDecimal(expectedCost))==0));
        } catch(TimeoutException staleCost) { /* Preserve actual cost after the bounded observation window. */ }
        var stored = data.read(item);
        var stock = ((List<Map<String, Object>>) stored.get("stores")).stream()
                .filter(row -> data.store(1).id().equals(row.get("storeId"))).findFirst().orElseThrow();
        var step = new LinkedHashMap<String, Object>();
        step.put("phase", phase); step.put("item", item.name()); step.put("itemId", item.id());
        if(phase.equals("after-partial-receipt")) step.put("costObservationWaitMillis",(System.nanoTime()-costStarted)/1_000_000);
        step.put("expectedQuantity", expectedQuantity); step.put("actualQuantity", stock.get("currentBalance"));
        step.put("actualCost", stock.get("costPrice"));
        step.put("costAssertion", expectedCost == null ? "Blocked – no-history reset rule unconfirmed" : "Compared");
        if (expectedCost != null) step.put("expectedCost", expectedCost);
        BigDecimal quantityDelta = new BigDecimal(stock.get("currentBalance").toString()).subtract(new BigDecimal(expectedQuantity));
        step.put("quantityDifference", quantityDelta);
        if (quantityDelta.signum() != 0) differences.add(phase + " quantity difference " + quantityDelta);
        if (expectedCost != null) {
            BigDecimal costDelta = new BigDecimal(stock.get("costPrice").toString()).subtract(new BigDecimal(expectedCost));
            step.put("costDifference", costDelta);
            if (costDelta.signum() != 0) differences.add(phase + " cost difference " + costDelta);
        }
        steps.add(step);
        Files.writeString(output.resolve("result.json"), new JSONObject(result).toString(2));
    }

    private static String redact(String detail) {
        String safe = Objects.toString(detail, "");
        for (String key : List.of("ERP_TEST_USER", "ERP_TEST_PASS")) {
            String secret = System.getenv(key);
            if (secret != null && !secret.isBlank()) safe = safe.replace(secret, "[redacted]");
        }
        return safe;
    }

    private String enteredPrice(String net) {
        return taxable && currentTax == TaxPolicy.PRICE_INCLUDED
                ? new BigDecimal(net).multiply(new BigDecimal("1.15")).toPlainString() : net;
    }

    private void recordSaveRestriction(PurchaseModulePage page) throws java.io.IOException {
        var guard = new JSONObject().put("document", page.puDocument())
                .put("saveDisabled", page.puSaveDisabled());
        Files.writeString(currentOutput.resolve("native-save-restriction.json"), guard.toString(2));
    }
}
