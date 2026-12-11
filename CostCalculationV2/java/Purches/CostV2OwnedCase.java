package Purches;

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
    private final PurchaseScenarioTest owner;
    private CostScenarioSettings settingsSteps;
    private final Path project=Path.of("").toAbsolutePath();

    private CostV2OwnedCase(PurchaseScenarioTest owner,String policy,String name) throws Exception {
        this.owner=owner;this.policy=policy;output=project.resolve("CostCalculationV2/evidence/remaining-"+name+"-"+UUID.randomUUID());
        Files.createDirectories(output);result.put("scenario",name);result.put("costPolicy",policy);
        result.put("executionTarget",SuiteSupport.CostV2Target.executionConfiguration());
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

    static void run(PurchaseScenarioTest owner,String policy,String name,Scenario scenario) throws Exception {
        run(owner,policy,name,CostScenarioSettings.selected().taxPolicy(),scenario);
    }
    static void run(PurchaseScenarioTest owner,String policy,String name,TaxPolicy tax,Scenario scenario) throws Exception {
        run(owner,policy,name,tax,CostScenarioSettings.selected().discountLevel(),scenario);
    }
    static void run(PurchaseScenarioTest owner,String policy,String name,TaxPolicy tax,DiscountLevel discount,Scenario scenario) throws Exception {
        run(owner,policy,name,tax,discount,true,scenario);
    }
    static void runIndirectPurchases(PurchaseScenarioTest owner,String policy,String name,Scenario scenario)throws Exception{
        run(owner,policy,name,CostScenarioSettings.selected().taxPolicy(),CostScenarioSettings.selected().discountLevel(),false,scenario);
    }
    static void runIndirectSales(PurchaseScenarioTest owner,String policy,String name,Scenario scenario)throws Exception{
        run(owner,policy,name,CostScenarioSettings.selected().taxPolicy(),CostScenarioSettings.selected().discountLevel(),true,null,false,false,false,scenario);
    }
    static void runOwnedClosedPeriod(PurchaseScenarioTest owner,String policy,String name,Scenario scenario)throws Exception{
        run(owner,policy,name,CostScenarioSettings.selected().taxPolicy(),CostScenarioSettings.selected().discountLevel(),true,null,false,false,true,
                java.time.LocalDate.now(java.time.ZoneId.of("Africa/Cairo")).toString(),scenario);
    }
    static void runNegativePolicy(PurchaseScenarioTest owner,String policy,String name,String negativePolicy,Scenario scenario)throws Exception{
        run(owner,policy,name,CostScenarioSettings.selected().taxPolicy(),CostScenarioSettings.selected().discountLevel(),true,negativePolicy,scenario);
    }
    static void runPendingTransfers(PurchaseScenarioTest owner,String policy,String name,Scenario scenario)throws Exception{
        run(owner,policy,name,CostScenarioSettings.selected().taxPolicy(),CostScenarioSettings.selected().discountLevel(),true,null,true,scenario);
    }
    static void runIndirectPendingTransfers(PurchaseScenarioTest owner,String policy,String name,Scenario scenario)throws Exception{
        run(owner,policy,name,CostScenarioSettings.selected().taxPolicy(),CostScenarioSettings.selected().discountLevel(),false,"None",true,false,scenario);
    }
    static void runPurchaseCosts(PurchaseScenarioTest owner,String policy,String name,Scenario scenario)throws Exception{
        run(owner,policy,name,CostScenarioSettings.selected().taxPolicy(),CostScenarioSettings.selected().discountLevel(),true,null,false,true,scenario);
    }
    private static void run(PurchaseScenarioTest owner,String policy,String name,TaxPolicy tax,DiscountLevel discount,boolean directPurchases,Scenario scenario)throws Exception{
        run(owner,policy,name,tax,discount,directPurchases,null,scenario);
    }
    private static void run(PurchaseScenarioTest owner,String policy,String name,TaxPolicy tax,DiscountLevel discount,boolean directPurchases,String negativePolicy,Scenario scenario)throws Exception{
        run(owner,policy,name,tax,discount,directPurchases,negativePolicy,false,scenario);
    }
    private static void run(PurchaseScenarioTest owner,String policy,String name,TaxPolicy tax,DiscountLevel discount,boolean directPurchases,String negativePolicy,boolean transferAcceptance,Scenario scenario)throws Exception{
        run(owner,policy,name,tax,discount,directPurchases,negativePolicy,transferAcceptance,false,scenario);
    }
    private static void run(PurchaseScenarioTest owner,String policy,String name,TaxPolicy tax,DiscountLevel discount,boolean directPurchases,String negativePolicy,boolean transferAcceptance,boolean purchaseCosts,Scenario scenario)throws Exception{
        run(owner,policy,name,tax,discount,directPurchases,negativePolicy,transferAcceptance,purchaseCosts,true,scenario);
    }
    private static void run(PurchaseScenarioTest owner,String policy,String name,TaxPolicy tax,DiscountLevel discount,boolean directPurchases,String negativePolicy,boolean transferAcceptance,boolean purchaseCosts,boolean directSales,Scenario scenario)throws Exception{
        run(owner,policy,name,tax,discount,directPurchases,negativePolicy,transferAcceptance,purchaseCosts,directSales,null,scenario);
    }
    private static void run(PurchaseScenarioTest owner,String policy,String name,TaxPolicy tax,DiscountLevel discount,boolean directPurchases,String negativePolicy,boolean transferAcceptance,boolean purchaseCosts,boolean directSales,String closedDay,Scenario scenario)throws Exception{
        var c=new CostV2OwnedCase(owner,policy,name);c.taxPolicy=tax;c.discountLevel=discount;
        CostScenarioSettings.requireSelectedStockEffects(Map.of("immediatelyUpdateItemBalanceOnSales",directSales,"immediatelyUpdateItemBalanceOnPurch",directPurchases,"costPricePolicy",policy));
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
            problem=completeStep(problem,c::persist);
        } finally {
            problem=completeStep(problem,c::close);
            problem=completeStep(problem,c::persist);
        }
        if(problem instanceof org.testng.SkipException blocked)throw blocked;
        if(problem!=null)throw new AssertionError("Isolated cost case failed: "+name+"; inspect "+c.output.getFileName(),problem);
        if(c.steps.stream().anyMatch(row->"Blocked".equals(row.get("status"))))
            throw new org.testng.SkipException("Scoped numerical checks completed; native actions remain blocked; inspect "+c.output.getFileName());
    }

    /** Evidence failures must not replace the scenario or cleanup failure. */
    static Throwable completeStep(Throwable original,AutoCloseable action){
        try{action.close();}
        catch(Throwable failure){
            if(original==null)return failure;
            if(original!=failure)original.addSuppressed(failure);
        }
        return original;
    }

    private void open() throws Exception {
        var settings=new LinkedHashMap<String,Object>(Map.of("costPricePolicy",policy,"immediatelyUpdateItemBalanceOnSales",directSales,
                "immediatelyUpdateItemBalanceOnPurch",directPurchases,"enableStorageTransferAcceptance",transferAcceptance));
        if(negativePolicy!=null)settings.put("negativeItemBalancePolicy",negativePolicy);
        if(purchaseCosts)settings.put("enablePurchaseCosts",true);
        settings.put("enableClosedPeriod",closedPeriodDay!=null);
        if(closedPeriodDay!=null){settings.put("enableClosedPeriod",true);settings.put("closedPeriodFromDate",closedPeriodDay);settings.put("closedPeriodToDate",closedPeriodDay);}
        var request=businessRequest(taxPolicy,discountLevel);
        settingsSteps=CostScenarioSettings.open(owner,request,settings,output);
        driver=Plugin_ERP.Drivers.WebDriverFactory.getDriver();
        branch=BranchProfileScope.currentOrSelected().orElseThrow();data=owner.data;
        result.put("ownedBranchId",branch.expected().branchId());result.put("ownedBranchProfile",branch.name());
        result.put("fixtureLifecycle","PurchaseScenarioTest");
    }

    static BusinessRunRequest businessRequest(TaxPolicy tax,DiscountLevel discount){
        var selected=CostScenarioSettings.selected();
        return new BusinessRunRequest(selected.activityType(),discount,tax,selected.stocktakingMethod(),Boolean.parseBoolean(System.getProperty("business.additionalTax","false")),StockEffectSelection.sales(),StockEffectSelection.purchases(),CostPolicySelection.selected());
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
    void retainUncertainWrite(String reason){
        if(reason==null||reason.isBlank())throw new IllegalArgumentException("Retention reason required");
        retainInventoryAudit=true;
        result.put("auditRetention",reason+"; preserve owned intents, documents, masters and branch; no cleanup while commit outcome is uncertain");
    }
    BranchProfile ownedProfile(){return Objects.requireNonNull(branch,"Owned branch preparation is incomplete");}

    @Override public void close()throws Exception {
        if(retainInventoryAudit){
            data.journal();result.put("cleanup","Original recovery journals retained for audit/uncertain write");
            throw new AssertionError("Audit/uncertain write requires original recovery before cleanup");
        }
        for(var dependency:dependencies.reversed())dependency.close();
        if(data!=null)data.journal();
        if(settingsSteps!=null)settingsSteps.close();
        result.put("cleanup","Original purchase class cleanup owns journaled records");
    }
}
