package Purches;

import StoreTest.TransferWorkflow;
import TestSupport.WorkflowEntity;
import java.util.*;

/** CV2-058/035: three owned warehouses, return transfer and accepted-document reversal. */
final class CostV2ChainedTransfers {
    static void execute(CostV2OwnedCase c)throws Exception {
        c.result.put("caseIds",List.of("CV2-058","CV2-035"));
        var values=c.data.itemValues();values.put("isTaxable",false);values.put("itemTax",0);
        values.put("stores",List.of(CostV2OwnedCase.stock(c.data.store(1),100,10),
                CostV2OwnedCase.stock(c.data.store(2),0,0),CostV2OwnedCase.stock(c.data.store(3),0,0)));
        var item=c.data.fixture("three-warehouse-chain","Items",values);
        var control=c.item("control",17,7);Object controlBefore=c.data.read(control).get("stores");
        var first=transfer(c,item,1,2,"20");check(c,item,"first",80,20,0);
        var second=transfer(c,item,2,3,"10");check(c,item,"second",80,10,10);
        var third=transfer(c,item,3,1,"5");check(c,item,"returned-to-source",85,10,5);
        org.testng.Assert.assertEquals(c.data.read(control).get("stores"),controlBefore);
        third.close();c.dependencies.remove(third);check(c,item,"delete-return",80,10,10);
        second.close();c.dependencies.remove(second);check(c,item,"delete-second",80,20,0);
        first.close();c.dependencies.remove(first);check(c,item,"delete-first",100,0,0);
        c.result.put("deletionMode","Existing owned service deletion; UI accepted-transfer delete remains unqualified");
    }
    private static TransferWorkflow transfer(CostV2OwnedCase c,PurchaseTestData.Record item,int from,int to,String quantity){
        var flow=new TransferWorkflow(c.driver,ref(item),"COST_V2_TEST-");c.dependencies.add(flow);
        flow.transfer(ref(c.data.store(from)),ref(c.data.store(to)),quantity);return flow;
    }
    private static void check(CostV2OwnedCase c,PurchaseTestData.Record item,String phase,int a,int b,int third)throws Exception {
        int[] balances={a,b,third};String id=phase.startsWith("delete-")?"CV2-035":"CV2-058";
        for(int i=0;i<3;i++)c.snapshot(item,i+1,phase+"-store"+(i+1),String.valueOf(balances[i]),balances[i]==0?null:"10",id);
    }
    private static WorkflowEntity ref(PurchaseTestData.Record r){return new WorkflowEntity(r.id(),r.name());}
}
