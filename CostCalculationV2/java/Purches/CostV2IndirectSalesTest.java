package Purches;

import StoreTest.CostV2WarehouseFlow;
import TestSupport.WorkflowEntity;
import java.nio.file.Path;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** Source-bound native issue, not a standalone outward movement relabelled as indirect sales. */
public final class CostV2IndirectSalesTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"indirect-sale-linked-issue","indirect-sale-linked-issue-final");
    }
    @Test(dataProvider="missing",groups={"cost-v2","indirect-sale-linked-issue"})
    public void indirectSaleChangesStockOnlyWhenItsExactLinkedIssueIsSaved(String policy)throws Exception{
        CostV2OwnedCase.runIndirectSales(this,policy,"indirect-sale-linked-issue",c->{
            String id="CV2-096";c.result.put("caseIds",List.of(id));var item=c.item("indirect-sale-source",100,10);var control=c.item("indirect-sale-control",17,7);
            var sales=CostV2GapCasesTest.flow(c,item);var sale=sales.sell("4");var before=sales.readOwned(sale);
            c.result.put("indirectSaleBeforeIssue",before);c.snapshot(item,1,"indirect-sale-has-no-stock-effect","100","10",id);
            var issue=new CostV2WarehouseFlow(c.driver,ref(item),ref(c.data.store(1)),ref(c.data.customer()),CostV2WarehouseFlow.Mode.EXCHANGE);
            c.dependencies.add(issue);var saved=issue.createLinkedSaleIssue(sale.id(),"4");c.result.put("exactSaleLinkedIssue",saved);
            c.result.put("linkedIssueSourceBinding",issue.linkedSaleSourceEvidence());c.persist();
            CostV2GapCasesTest.saleCost(c,saved,"4","10",id);var after=sales.readOwned(sale);c.result.put("saleAfterLinkedIssue",after);
            Assert.assertTrue(CostV2SourceDocument.differences(before,after).isEmpty(),"Linked issue changed source sale financial fields");
            var source=(Map<?,?>)((List<?>)after.get("lines")).getFirst();Assert.assertEquals(CostV2OwnedCase.number(source.get("quantity")).intValueExact(),4);
            boolean consumed=source.get("consumedQuantity")!=null&&CostV2OwnedCase.number(source.get("consumedQuantity")).intValueExact()==4;
            c.result.put("sourceConsumedQuantityMatchesIssue",consumed);
            if(source.get("consumedQuantity")!=null&&!consumed)c.differences.add("Linked issue did not consume source quantity4 exactly once");
            Object readbackSource=issue.linkedSaleSourceEvidence().get("readbackSourceId");
            if(readbackSource!=null&&!sale.id().equals(readbackSource))c.differences.add("Saved issue links to a different source sale");
            c.snapshot(control,1,"indirect-sale-control-unchanged","17","7",id);
            c.snapshot(item,1,"indirect-sale-linked-issue-final","96","10",id);
            if(!Boolean.TRUE.equals(issue.linkedSaleSourceEvidence().get("readbackQualified"))||!consumed){
                c.steps.add(new LinkedHashMap<>(Map.of("phase","indirect-linked-source-readback-unqualified","caseIds",List.of(id),"status","Blocked",
                        "reason","Numerical stock/cost checked and exact source sent, but persisted source identity/consumed quantity is missing or differs. No full linked-source case pass.")));c.persist();
            }
        });
    }
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}
