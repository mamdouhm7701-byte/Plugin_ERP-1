package Purches;

import StoreTest.CostV2TransferAcceptance;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;
import org.testng.annotations.*;

/** Reuse the existing full-document decision journey; automatic acceptance is never a Pending pass. */
public final class CostV2PendingTransferTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] missing()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String mode:List.of("reject","accept","observe","delete"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"confirmed-pending-"+mode,"confirmed-pending-final"))
                rows.add(new Object[]{policy[0],mode});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="missing",groups={"cost-v2","conditional-genuine-pending-transfer"})
    public void genuinePendingTransferHasNoEffectUntilWholeDocumentAcceptance(String policy,String mode)throws Exception{
        CostV2OwnedCase.runPendingTransfers(this,policy,"confirmed-pending-"+mode,c->{
            var ids=switch(mode){case "accept"->List.of("CV2-034","CV2-036","CV2-130");case "reject"->List.of("CV2-033");
                case "observe"->List.of("CV2-123");case "delete"->List.of("CV2-124");default->throw new IllegalArgumentException("Unknown pending mode");};
            c.result.put("caseIds",ids);
            c.result.put("fixtureReadiness","Conditional: native owned branch acceptance setting must produce genuinely Pending; automatic acceptance is blocked, never passed");
            var flow=new CostV2TransferAcceptance(c.driver,c.output);
            String phase=mode.equals("accept")?"repeat-acceptance":mode.equals("reject")?"after-decision":mode.equals("delete")?"pending-deleted":"pending";
            try{
                if(mode.equals("accept")||mode.equals("reject"))flow.execute(policy,mode.equals("accept"));
                else flow.executePending(policy,mode.equals("delete"));
            }finally{
                // Preserve completion of the child numerical checks even when its assertion or
                // cleanup fails. A mismatch is terminal evidence, never an invitation to replay.
                Path file=c.output.resolve("transfer-result.json");
                if(Files.isRegularFile(file)){
                    var child=new JSONObject(Files.readString(file));
                    var finalRows=child.getJSONArray("steps").toList().stream().map(v->(Map<?,?>)v)
                            .filter(v->phase.equals(v.get("phase"))&&v.get("actualQuantity") instanceof Number&&v.get("actualUnitCost") instanceof Number).toList();
                    if(finalRows.size()==2&&finalRows.stream().map(v->v.get("warehouse")).collect(java.util.stream.Collectors.toSet()).equals(Set.of("source","destination"))){
                        c.steps.add(new LinkedHashMap<>(Map.of("phase","confirmed-pending-final","caseIds",ids,
                                "numericalStatus",child.getJSONArray("differences").isEmpty()?"Matched":"Mismatch",
                                "childEvidence","transfer-result.json","qualifiedPhase",phase)));c.persist();
                    }
                }
            }
            var child=new JSONObject(Files.readString(c.output.resolve("transfer-result.json")));
            if(!child.getJSONArray("differences").isEmpty())throw new AssertionError("Pending child journey recorded numerical differences");
            long rows=child.getJSONArray("steps").toList().stream().map(v->(Map<?,?>)v).filter(v->phase.equals(v.get("phase"))).count();
            if(rows!=2)throw new AssertionError("Both warehouse checkpoints required before terminal evidence");
        });
    }
}
