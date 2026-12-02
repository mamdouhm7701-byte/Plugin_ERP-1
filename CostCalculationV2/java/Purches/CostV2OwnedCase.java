package Purches;

import CostCalculationV2.CostV2Session;
import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.Drivers.WebDriverFactory;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

/** Isolated remaining-case context using existing branch and purchase fixture lifecycles. */
final class CostV2OwnedCase implements AutoCloseable {
    @FunctionalInterface interface Scenario { void execute(CostV2OwnedCase c) throws Exception; }
    final Path output;
    final String policy;
    private TaxPolicy taxPolicy=TaxPolicy.NET_BASED;
    private DiscountLevel discountLevel=DiscountLevel.TRANSACTION;
    private boolean directPurchases=true;
    private boolean directSales=true;
    private String closedPeriodDay;
    private String negativePolicy;
    private boolean transferAcceptance;
    private boolean purchaseCosts;
    private boolean retainInventoryAudit;
    final Map<String,Object> result=new LinkedHashMap<>();
    final List<Map<String,Object>> steps=new ArrayList<>();
    final List<String> differences=new ArrayList<>();
    final List<AutoCloseable> dependencies=new ArrayList<>();
    WebDriver driver;
    PurchaseTestData data;
    private BranchProfile branch;
    private final Path project=Path.of("").toAbsolutePath();

    private CostV2OwnedCase(String policy,String name) throws Exception {
        this.policy=policy;output=project.resolve("CostCalculationV2/evidence/remaining-"+name+"-"+UUID.randomUUID());
        Files.createDirectories(output);result.put("scenario",name);result.put("costPolicy",policy);
        result.put("executionTarget",SuiteSupport.CostV2Target.configuration());
        if(System.getProperty("costv2.runtime.root")!=null){
            result.put("isolatedRuntimeRoot",System.getProperty("costv2.runtime.root"));
            result.put("sourceWorkspace",System.getProperty("costv2.source.root"));
        }
        String evidence=System.getProperty("erp.run.evidence.output","").strip();
        if(!evidence.isEmpty()){
            Path run=Path.of(evidence).toAbsolutePath().normalize();
            if(run.startsWith(project.resolve("target"))){
                String relative=project.relativize(run).toString().replace('\\','/');result.put("runEvidence",relative);
                if(Files.isRegularFile(run.resolve("code-fingerprint.json")))result.put("codeFingerprintEvidence",relative+"/code-fingerprint.json");
            }
        }
        result.put("steps",steps);result.put("differences",differences);
    }

    static void run(String policy,String name,Scenario scenario) throws Exception {
        run(policy,name,TaxPolicy.NET_BASED,scenario);
    }
    static void run(String policy,String name,TaxPolicy tax,Scenario scenario) throws Exception {
        run(policy,name,tax,DiscountLevel.TRANSACTION,scenario);
    }
    static void run(String policy,String name,TaxPolicy tax,DiscountLevel discount,Scenario scenario) throws Exception {
        run(policy,name,tax,discount,true,scenario);
    }
    static void runIndirectPurchases(String policy,String name,Scenario scenario)throws Exception{
        run(policy,name,TaxPolicy.NET_BASED,DiscountLevel.TRANSACTION,false,scenario);
    }
    static void runIndirectSales(String policy,String name,Scenario scenario)throws Exception{
        run(policy,name,TaxPolicy.NET_BASED,DiscountLevel.TRANSACTION,true,null,false,false,false,scenario);
    }
    static void runOwnedClosedPeriod(String policy,String name,Scenario scenario)throws Exception{
        run(policy,name,TaxPolicy.NET_BASED,DiscountLevel.TRANSACTION,true,null,false,false,true,
                java.time.LocalDate.now(java.time.ZoneId.of("Africa/Cairo")).toString(),scenario);
    }
    static void runNegativePolicy(String policy,String name,String negativePolicy,Scenario scenario)throws Exception{
        run(policy,name,TaxPolicy.NET_BASED,DiscountLevel.TRANSACTION,true,negativePolicy,scenario);
    }
    static void runPendingTransfers(String policy,String name,Scenario scenario)throws Exception{
        run(policy,name,TaxPolicy.NET_BASED,DiscountLevel.TRANSACTION,true,null,true,scenario);
    }
    static void runIndirectPendingTransfers(String policy,String name,Scenario scenario)throws Exception{
        run(policy,name,TaxPolicy.NET_BASED,DiscountLevel.TRANSACTION,false,"None",true,false,scenario);
    }
    static void runPurchaseCosts(String policy,String name,Scenario scenario)throws Exception{
        run(policy,name,TaxPolicy.NET_BASED,DiscountLevel.TRANSACTION,true,null,false,true,scenario);
    }
    private static void run(String policy,String name,TaxPolicy tax,DiscountLevel discount,boolean directPurchases,Scenario scenario)throws Exception{
        run(policy,name,tax,discount,directPurchases,null,scenario);
    }
    private static void run(String policy,String name,TaxPolicy tax,DiscountLevel discount,boolean directPurchases,String negativePolicy,Scenario scenario)throws Exception{
        run(policy,name,tax,discount,directPurchases,negativePolicy,false,scenario);
    }
    private static void run(String policy,String name,TaxPolicy tax,DiscountLevel discount,boolean directPurchases,String negativePolicy,boolean transferAcceptance,Scenario scenario)throws Exception{
        run(policy,name,tax,discount,directPurchases,negativePolicy,transferAcceptance,false,scenario);
    }
    private static void run(String policy,String name,TaxPolicy tax,DiscountLevel discount,boolean directPurchases,String negativePolicy,boolean transferAcceptance,boolean purchaseCosts,Scenario scenario)throws Exception{
        run(policy,name,tax,discount,directPurchases,negativePolicy,transferAcceptance,purchaseCosts,true,scenario);
    }
    private static void run(String policy,String name,TaxPolicy tax,DiscountLevel discount,boolean directPurchases,String negativePolicy,boolean transferAcceptance,boolean purchaseCosts,boolean directSales,Scenario scenario)throws Exception{
        run(policy,name,tax,discount,directPurchases,negativePolicy,transferAcceptance,purchaseCosts,directSales,null,scenario);
    }
    private static void run(String policy,String name,TaxPolicy tax,DiscountLevel discount,boolean directPurchases,String negativePolicy,boolean transferAcceptance,boolean purchaseCosts,boolean directSales,String closedDay,Scenario scenario)throws Exception{
        var c=new CostV2OwnedCase(policy,name);c.taxPolicy=tax;c.discountLevel=discount;
        c.closedPeriodDay=closedDay;
        c.directSales=directSales;c.result.put("directSales",directSales);
        c.purchaseCosts=purchaseCosts;c.result.put("purchaseCostsEnabled",purchaseCosts);
        c.transferAcceptance=transferAcceptance;c.result.put("transferAcceptanceRequired",transferAcceptance);
        c.negativePolicy=negativePolicy;if(negativePolicy!=null)c.result.put("negativeItemBalancePolicy",negativePolicy);
        c.directPurchases=directPurchases;c.result.put("directPurchases",directPurchases);
        c.result.put("taxPolicy",tax.code());c.result.put("discountLevel",discount.name());Throwable problem=null;
        try {
            c.open();scenario.execute(c);
            Assert.assertTrue(c.differences.isEmpty(),String.join("; ",c.differences));
            c.result.put("status",c.steps.stream().anyMatch(row->"Blocked".equals(row.get("status")))
                    ? "Partial: completed numerical checks matched; native actions blocked" : "Scoped numerical checks matched");
        } catch(Throwable failure) {
            problem=failure;c.result.put("status","Incomplete or failed; inspect per-phase evidence");
            c.result.put("errorType",failure.getClass().getSimpleName());
            if(failure instanceof org.testng.SkipException)
                c.result.put("nativePreparationBlocker",failure.getMessage());
            c.persist();
        } finally {
            try {c.close();}catch(Throwable cleanup){if(problem==null)problem=cleanup;else problem.addSuppressed(cleanup);}
            c.persist();
        }
        if(problem instanceof org.testng.SkipException blocked)throw blocked;
        if(problem!=null)throw new AssertionError("Isolated cost case failed: "+name+"; inspect "+c.output.getFileName(),problem);
        if(c.steps.stream().anyMatch(row->"Blocked".equals(row.get("status"))))
            throw new org.testng.SkipException("Scoped numerical checks completed; native actions remain blocked; inspect "+c.output.getFileName());
    }

    private void open() throws Exception {
        if(Boolean.getBoolean("costv2.cleanup.incomplete"))
            throw new org.testng.SkipException("Earlier owned cleanup is incomplete; preserve journals before another cost case");
        try{SuiteSupport.BusinessBranchPreparation.verifyCostV2CleanupReadable(project);}
        catch(org.json.JSONException unreadable){
            throw new org.testng.SkipException("Owned live preparation held before login or branch creation: cleanup journals are unreadable. Offline preparation/read-only discovery remain available.",unreadable);
        }
        CostV2Session.requireVersion();driver=CostV2Session.open();
        var settings=new LinkedHashMap<String,Object>(Map.of("costPricePolicy",policy,"immediatelyUpdateItemBalanceOnSales",directSales,
                "immediatelyUpdateItemBalanceOnPurch",directPurchases,"enableStorageTransferAcceptance",transferAcceptance));
        if(negativePolicy!=null)settings.put("negativeItemBalancePolicy",negativePolicy);
        if(purchaseCosts)settings.put("enablePurchaseCosts",true);
        settings.put("enableClosedPeriod",closedPeriodDay!=null);
        if(closedPeriodDay!=null){settings.put("enableClosedPeriod",true);settings.put("closedPeriodFromDate",closedPeriodDay);settings.put("closedPeriodToDate",closedPeriodDay);}
        branch=SuiteSupport.BusinessBranchPreparation.prepareCostV2(driver,
                new BusinessRunRequest(ActivityType.PUBLIC,discountLevel,taxPolicy,StocktakingMethod.PERIODIC,false),
                project,output,settings);
        result.put("ownedBranchId",branch.expected().branchId());result.put("ownedBranchProfile",branch.name());
        driver.navigate().refresh();BranchProfileReader.capture(driver,Duration.ofSeconds(45));
        BranchSessionSelector.select(driver,branch);CostV2Session.requireAutomaticPostingDisabled(driver);
        String journal=UUID.randomUUID().toString().substring(0,12);result.put("journal",journal);
        data=new PurchaseTestData(driver,journal,"COST_V2_TEST-");data.beginScenario();
    }

    PurchaseTestData.Record item(String name,int quantity,int cost) {
        var values=data.itemValues();values.put("isTaxable",false);values.put("itemTax",0);
        values.put("stores",List.of(stock(data.store(1),quantity,cost)));
        return data.fixture("remaining-"+name,"Items",values);
    }

    static Map<String,Object> stock(PurchaseTestData.Record store,int quantity,int cost) {
        return PurchaseTestData.fields("storeId",store.id(),"openingBalance",quantity,"currentBalance",quantity,
                "costPrice",cost,"isActive",true,"minimumLimit",0,"reorderLimit",0,"itemPlace","QA");
    }

    void snapshot(PurchaseTestData.Record item,int warehouse,String phase,String quantity,String cost,String... caseIds) throws Exception {
        try {
            new WebDriverWait(driver,Duration.ofSeconds(15)).until(d->{var s=readStock(item,warehouse);
                return number(s.get("currentBalance")).compareTo(new BigDecimal(quantity))==0
                        &&(cost==null||number(s.get("costPrice")).compareTo(new BigDecimal(cost))==0);});
        }catch(org.openqa.selenium.TimeoutException mismatch){ /* Persist the final numerical readings. */ }
        var actual=readStock(item,warehouse);var row=new LinkedHashMap<String,Object>();steps.add(row);
        row.put("phase",phase);row.put("caseIds",List.of(caseIds));row.put("itemId",item.id());row.put("warehouse",warehouse);
        row.put("expectedQuantity",quantity);row.put("actualQuantity",actual.get("currentBalance"));
        row.put("expectedUnitCost",cost);row.put("actualUnitCost",actual.get("costPrice"));
        row.put("derivedInventoryValue",number(actual.get("currentBalance")).multiply(number(actual.get("costPrice"))));
        boolean mismatch=number(actual.get("currentBalance")).compareTo(new BigDecimal(quantity))!=0
                ||cost!=null&&number(actual.get("costPrice")).compareTo(new BigDecimal(cost))!=0;
        row.put("numericalStatus",mismatch?"Mismatch":"Matched");if(mismatch)differences.add(phase+" stock/cost");persist();
    }

    Map<?,?> readStock(PurchaseTestData.Record item,int warehouse) {
        return ((List<?>)data.read(item).get("stores")).stream().map(v->(Map<?,?>)v)
                .filter(v->data.store(warehouse).id().equals(v.get("storeId"))).findFirst().orElseThrow();
    }
    static BigDecimal number(Object value){return new BigDecimal(value.toString());}
    void persist() throws Exception {Files.writeString(output.resolve("result.json"),new JSONObject(result).toString(2));}
    void retainInventoryAudit(){retainInventoryAudit=true;result.put("auditRetention","Owned stocktaking close may retain immutable audit/source history; preserve original runtime journals and branch, no master deletion");}
    BranchProfile ownedProfile(){return Objects.requireNonNull(branch,"Owned branch preparation is incomplete");}

    @Override public void close() throws Exception {
        if(retainInventoryAudit){
            result.put("cleanup","Intentionally retained owned closed/uncertain inventory audit and source journals");
            result.put("branchCleanup","Intentionally retained audit owner branch; no deletion attempted");
            System.setProperty("costv2.cleanup.incomplete","true");
            if(driver!=null)WebDriverFactory.quitDriver(driver);
            return;
        }
        Throwable problem=null;
        try {
            for(var dependency:dependencies.reversed())dependency.close();
            if(data!=null)data.close();result.put("cleanup","Completed");
        }catch(Throwable failure){problem=failure;result.put("cleanup","Dependencies retained");System.setProperty("costv2.cleanup.incomplete","true");}
        try {
            if(branch!=null)SuiteSupport.BusinessBranchPreparation.cleanupCostV2(driver,project,branch,output);
            result.put("branchCleanup","Completed or no owned branch created");
        }catch(Throwable failure){if(problem==null)problem=failure;else problem.addSuppressed(failure);result.put("branchCleanup","Retained");System.setProperty("costv2.cleanup.incomplete","true");}
        finally {if(driver!=null)WebDriverFactory.quitDriver(driver);}
        if(problem!=null)throw new AssertionError("Owned case cleanup incomplete; preserve journals",problem);
    }
}
