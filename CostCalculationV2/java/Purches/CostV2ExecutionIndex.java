package Purches;

import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;

/** A completed numerical lifecycle is not retried automatically, including product failures. */
final class CostV2ExecutionIndex {
    private CostV2ExecutionIndex() {}
    static boolean completed(Path evidence,String scenario,String policy,String terminalPhase)throws Exception {
        if(!Files.isDirectory(evidence))return false;
        try(var paths=Files.newDirectoryStream(evidence,"remaining-"+scenario+"-*")) {
            for(Path path:paths) {
                Path file=path.resolve("result.json");if(!Files.isRegularFile(file))continue;
                JSONObject result;
                try{result=new JSONObject(Files.readString(file));}
                catch(org.json.JSONException unreadable){
                    throw new IllegalStateException("Unreadable cost execution evidence; preserve "+file
                            +" and reconcile its owned journals before selecting this scenario again",unreadable);
                }
                if(!policy.equals(result.optString("costPolicy"))||!scenario.equals(result.optString("scenario")))continue;
                String runScope=System.getProperty("costv2.execution.scope","");
                if(!runScope.isBlank()&&!runScope.equals(result.optString("runEvidence")))continue;
                var target=result.optJSONObject("executionTarget");
                if(target!=null&&!target.similar(SuiteSupport.CostV2Target.executionConfiguration()))continue;
                if(target==null&&!SuiteSupport.CostV2Target.HISTORICAL_ORIGIN.equals(SuiteSupport.CostV2Target.executionConfiguration().getString("origin")))continue;
                for(Object value:result.optJSONArray("steps")==null?new org.json.JSONArray():result.getJSONArray("steps")) {
                    var step=(JSONObject)value;
                    if(terminalPhase.equals(step.optString("phase"))&&step.has("numericalStatus"))return true;
                }
            }
        }
        return false;
    }
    static Object[][] pending(Path evidence,String scenario,String terminalPhase)throws Exception {
        if(!CostV2CaseApplicability.applies(scenario))return new Object[0][];
        var rows=new ArrayList<Object[]>();
        for(String policy:Plugin_ERP.BranchProfiles.CostPolicySelection.policies())
            if(!completed(evidence,scenario,policy,terminalPhase)&&!excludedPartial(evidence,scenario,policy))rows.add(new Object[]{policy});
        return rows.toArray(Object[][]::new);
    }
    private static boolean excludedPartial(Path evidence,String scenario,String policy)throws Exception{
        Path file=evidence.resolve("execution-exclusions-r6.json");if(!Files.isRegularFile(file))return false;
        var entries=new JSONObject(Files.readString(file)).getJSONArray("exclusions");
        var target=SuiteSupport.CostV2Target.executionConfiguration();
        for(Object row:entries){var entry=(JSONObject)row;
            if(scenario.equals(entry.getString("scenario"))&&policy.equals(entry.getString("policy"))
                    &&target.getString("origin").equals(entry.getString("origin"))&&target.getString("mode").equals(entry.getString("mode"))){
                Path proof=evidence.resolve(entry.getString("evidence")).normalize();
                if(!proof.startsWith(evidence.normalize())||!Files.isRegularFile(proof))
                    throw new IllegalStateException("Partial-execution exclusion requires its preserved evidence");
                var saved=new JSONObject(Files.readString(proof));
                if(!scenario.equals(saved.optString("scenario"))||!policy.equals(saved.optString("costPolicy")))
                    throw new IllegalStateException("Partial-execution exclusion evidence identity differs");
                return true;
            }
        }return false;
    }
}
