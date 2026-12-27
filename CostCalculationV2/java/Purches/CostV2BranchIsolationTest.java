package Purches;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.System_Modules.Login.purches.PurchaseModulePage;
import Plugin_ERP.Util.VueComponentAccess;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** One exact owned item identity, four owned warehouses, two sequential owned branch contexts.
 * No transfer between branches and no parallel writers. Uncertain second-branch creation is retained. */
public final class CostV2BranchIsolationTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"two-branch-owned-cost-isolation","two-branch-isolation-final");
    }
    @Test(dataProvider="missing",groups={"cost-v2","owned-branch-cost-isolation"})
    public void sameOwnedItemKeepsBranchAndWarehouseCostsSeparateAfterSourceEdit(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"two-branch-owned-cost-isolation",c->{
            c.result.put("caseIds",List.of("CV2-158","CV2-197"));
            var a1=c.data.store(1);var a2=c.data.store(2);var context=new SecondBranch(c);c.dependencies.add(context);
            context.prepare();var b1=context.data.store(1);var b2=context.data.store(2);
            context.selectA();var values=c.data.itemValues();values.put("isTaxable",false);values.put("itemTax",0);
            values.put("stores",List.of(CostV2OwnedCase.stock(a1,0,0),CostV2OwnedCase.stock(a2,7,70),
                    CostV2OwnedCase.stock(b1,0,0),CostV2OwnedCase.stock(b2,9,90)));
            var item=c.data.fixture("shared-owned-branch-identity","Items",values);
            // Same ID is passed to both native purchases; equal names are not treated as shared identity.
            c.result.put("sharedOwnedItemId",item.id());c.result.put("fourOwnedStoreIds",List.of(a1.id(),a2.id(),b1.id(),b2.id()));
            var purchases=new CostV2PurchaseGaps(c);var first=purchases.create(item,"10","10",today());
            check(c,c.data,item,a1,"branch-a-first-purchase","10","10");
            context.selectB();
            var second=new CostV2PurchaseLifecycle().openingFollowUp(new PurchaseModulePage(c.driver),context.data,item,
                    "QA-PU-branch-b-purchase-"+UUID.randomUUID().toString().substring(0,12),c.output,"20","20",today());
            var secondBefore=context.data.read(second);c.result.put("secondBranchPurchase",secondBefore);
            check(c,context.data,item,b1,"branch-b-first-purchase","20","20");
            context.selectA();check(c,c.data,item,a1,"branch-a-after-b-purchase","10","10");
            if(!purchases.editPrice(first,item,"15")){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","two-branch-isolation-final","numericalStatus","Observed","status","Blocked",
                        "caseIds",List.of("CV2-158","CV2-197"),"reason","Initial branch isolation observed; native historical source price editing unavailable. Do not replay those financial phases to hide the edit gap.")));c.persist();return;
            }
            check(c,c.data,item,a1,"branch-a-source-price-edited","10","15");
            check(c,c.data,item,a2,"branch-a-other-warehouse-unchanged","7","70");
            context.selectB();check(c,context.data,item,b1,"branch-b-source-price-unchanged","20","20");
            check(c,context.data,item,b2,"branch-b-other-warehouse-unchanged","9","90");
            var secondAfter=context.data.read(second);c.result.put("branchBPurchaseAfterBranchAEdit",secondAfter);
            Assert.assertTrue(CostV2SourceDocument.differences(secondBefore,secondAfter).isEmpty(),"Editing branch A changed branch B purchase financial history");
            context.selectA();c.snapshot(item,1,"two-branch-isolation-final","10","15","CV2-158","CV2-197");
        });
    }
    private static LocalDate today(){return LocalDate.now(ZoneId.of("Africa/Cairo"));}
    private static void check(CostV2OwnedCase c,PurchaseTestData data,PurchaseTestData.Record item,PurchaseTestData.Record store,
            String phase,String quantity,String cost)throws Exception{
        var stored=data.read(item);Assert.assertEquals(stored.get("id"),item.id());
        var rows=((List<?>)stored.get("stores")).stream().map(v->(Map<?,?>)v).filter(v->store.id().equals(v.get("storeId"))).toList();
        Assert.assertEquals(rows.size(),1,"Exact shared item/store identity must occur once");var row=rows.getFirst();
        boolean match=CostV2OwnedCase.number(row.get("currentBalance")).compareTo(new java.math.BigDecimal(quantity))==0
                &&CostV2OwnedCase.number(row.get("costPrice")).compareTo(new java.math.BigDecimal(cost))==0;
        c.steps.add(new LinkedHashMap<>(Map.of("phase",phase,"caseIds",List.of("CV2-158","CV2-197"),"storeId",store.id(),
                "expectedQuantity",quantity,"actualQuantity",row.get("currentBalance"),"expectedUnitCost",cost,"actualUnitCost",row.get("costPrice"),"numericalStatus",match?"Matched":"Mismatch")));
        if(!match)c.differences.add(phase+" branch/warehouse quantity or cost isolation");c.persist();
    }
    private static final class SecondBranch implements AutoCloseable{
        final CostV2OwnedCase c;final BranchProfile first;final Path project=Path.of("").toAbsolutePath();final Path output;
        final long journalStartMillis=System.currentTimeMillis()-5000;
        BranchProfile second;PurchaseTestData data;String secondPolicy;BranchProfileScope selectedScope;
        SecondBranch(CostV2OwnedCase c){this.c=c;first=c.ownedProfile();output=c.output.resolve("second-owned-branch");}
        void prepare()throws Exception{
            secondPolicy=c.policy.equals("LastPrice")?"PricesAverage":"LastPrice";
            second=SuiteSupport.CostBranchIsolationSteps.create(
                    new BusinessRunRequest(ActivityType.PUBLIC,DiscountLevel.TRANSACTION,TaxPolicy.NET_BASED,StocktakingMethod.PERIODIC,false),project,output);
            Assert.assertNotEquals(second.expected().branchId(),first.expected().branchId());
            c.result.put("secondOwnedBranchId",second.expected().branchId());c.result.put("secondOwnedBranchCostPolicy",secondPolicy);c.persist();
            c.driver.get(first.expected().origin()+"/#/");c.driver.navigate().refresh();selectB();
            data=new PurchaseTestData(c.driver);data.beginScenario();
            CostScenarioSettings.apply(c.driver,data::call,Map.of("costPricePolicy",secondPolicy,
                    "immediatelyUpdateItemBalanceOnSales",true,"immediatelyUpdateItemBalanceOnPurch",true),output.resolve("scenario-settings.json"));
        }
        void selectA(){select(first,c.policy);}
        void selectB(){select(Objects.requireNonNull(second),secondPolicy);}
        private void select(BranchProfile profile,String cost){
            if(selectedScope!=null){selectedScope.close();selectedScope=null;}
            BranchSessionSelector.select(c.driver,profile);
            if(profile==second)selectedScope=BranchProfileScope.bind(profile);
            Assert.assertEquals(VueComponentAccess.execute(c.driver,"return erpVue.root().$store.getters['app/currentBranch'].costPricePolicy;"),cost);
        }
        public void close()throws Exception{
            Throwable problem=null;
            try{
                if(second==null){
                    if(Files.exists(output.resolve("create-intent.json")))throw new IllegalStateException("Uncertain second branch creation; retain its original registry/response, no inferred deletion");
                }else if(TestSupport.RunCleanupPolicy.retainOwnedFixtures()){
                    selectB();
                    if(data!=null)data.close();
                    SuiteSupport.CostBranchIsolationSteps.retain(project,second,output,journalStartMillis);
                    c.result.put("secondBranchCleanup","RETAINED_BY_USER");
                }else{
                c.result.put("secondBranchCleanup","Pending dependency-order cleanup");
                selectB();if(data!=null)data.deleteOwnedMovements();
                // All B movements must be known removed before creator A may remove the shared item.
                selectA();c.data.close();selectB();if(data!=null)data.close();
                SuiteSupport.CostBranchIsolationSteps.clean(c.driver,project,second,output);
                c.result.put("secondBranchCleanup","Completed; B movements, A shared item/masters, B masters, then exact B branch");
                }
            }catch(Exception|AssertionError failure){problem=failure;c.result.put("secondBranchCleanup","Retained; inspect both original owned journals");}
            finally{
                try{selectA();}catch(Exception|AssertionError restore){if(problem==null)problem=restore;else problem.addSuppressed(restore);}
                c.persist();
            }
            if(problem!=null)throw new AssertionError("Owned cross-branch cleanup incomplete; preserve both journals",problem);
        }
    }
}
