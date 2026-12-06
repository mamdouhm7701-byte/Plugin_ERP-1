package Purches;

import StoreTest.CostV2Stocktaking;
import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;
import org.testng.annotations.*;

/** Native draft replacements reuse the count/adjustment oracle and preserve closed audit journals. */
public final class CostV2CountReplacementTest extends PurchaseScenarioTest {
    @Override protected PurchaseDocumentKind kind(){return PurchaseDocumentKind.INVOICE;}
    @DataProvider public Object[][] closedDeletion()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-029","CV2-030"))for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"closed-count-delete-"+id,"closed-count-delete-final"))
            rows.add(new Object[]{policy[0],id});return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="closedDeletion",groups={"cost-v2","closed-stocktaking-deletion","retained-inventory-audit"})
    public void nativeClosedCountDeletionReversesOneAdjustmentWhenSupported(String policy,String id)throws Exception{
        CostV2OwnedCase.run(this,policy,"closed-count-delete-"+id,c->{
            c.result.put("caseIds",List.of(id));c.result.put("auditRetention","Only test-owned closed count native Delete is attempted; historical audit/refs/journals stay preserved; unavailable/rejected Delete is conditional, not passed");
            try{new CostV2Stocktaking(c.driver,c.output).executeClosedDeletion(policy,id.equals("CV2-029"));}
            finally{captureChild(c,id,"closed-delete-checked","closed-count-delete-final");}
        });
    }
    @DataProvider public Object[][] repeatedClose()throws Exception{
        return CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"count-repeat-closing","count-repeat-close-final");
    }
    @Test(dataProvider="repeatedClose",groups={"cost-v2","repeated-stocktaking-close","retained-inventory-audit"})
    public void closedStocktakingCannotApplyItsAdjustmentTwice(String policy)throws Exception{
        CostV2OwnedCase.run(this,policy,"count-repeat-closing",c->{
            c.result.put("caseIds",List.of("CV2-120"));c.result.put("auditRetention","Closed audit and its reference data remain preserved; owner branch retention is expected and separate from numerical outcome");
            try{new CostV2Stocktaking(c.driver,c.output).executeRepeatedClosing(policy);}
            finally{captureChild(c,"CV2-120","repeat-close-checked","count-repeat-close-final");}
        });
    }
    @DataProvider public Object[][] missing()throws Exception{
        var rows=new ArrayList<Object[]>();
        for(String id:List.of("CV2-028","CV2-116"))
            for(var policy:CostV2ExecutionIndex.pending(Path.of("CostCalculationV2/evidence"),"count-replacement-"+id,"count-replacement-final"))
                rows.add(new Object[]{policy[0],id});
        return rows.toArray(Object[][]::new);
    }
    @Test(dataProvider="missing",groups={"cost-v2","stocktaking-replacement","retained-inventory-audit"})
    public void draftSurplusShortageReplacementHasOneAdjustment(String policy,String id)throws Exception{
        CostV2OwnedCase.run(this,policy,"count-replacement-"+id,c->{
            c.result.put("caseIds",List.of(id));c.result.put("auditRetention","Existing immutable audit documents/references are preserved; branch cleanup will retain their owner");
            try{new CostV2Stocktaking(c.driver,c.output).executeReplacement(policy,id.equals("CV2-028"));}
            finally{
                captureChild(c,id,"reopen-list","count-replacement-final");
            }
        });
    }
    private static void captureChild(CostV2OwnedCase c,String id,String requiredPhase,String terminal)throws Exception{
                Path child=c.output.resolve("stocktaking-result.json");
                if(Files.isRegularFile(child)){
                    var result=new JSONObject(Files.readString(child));c.result.put("stocktakingResult",result.toMap());
                    var steps=result.optJSONArray("steps");boolean complete=result.optBoolean("checksCompleted")&&steps!=null&&steps.toList().stream()
                            .anyMatch(v->v instanceof Map<?,?> row&&requiredPhase.equals(row.get("phase")));
                    if(complete){
                        boolean matched=result.optJSONArray("differences")!=null&&result.getJSONArray("differences").isEmpty();
                        c.steps.add(new LinkedHashMap<>(Map.of("phase",terminal,"caseIds",List.of(id),
                                "numericalStatus",matched?"Matched":"Mismatch","auditCleanup","Preserved closed inventory audit; see module journals")));
                    }
                    c.persist();
                }
    }
}
