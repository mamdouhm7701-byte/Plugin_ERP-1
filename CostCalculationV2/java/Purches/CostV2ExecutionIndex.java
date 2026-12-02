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
                var target=result.optJSONObject("executionTarget");
                if(target!=null&&!target.similar(SuiteSupport.CostV2Target.configuration()))continue;
                if(target==null&&!SuiteSupport.CostV2Target.HISTORICAL_ORIGIN.equals(SuiteSupport.CostV2Target.origin()))continue;
                for(Object value:result.optJSONArray("steps")==null?new org.json.JSONArray():result.getJSONArray("steps")) {
                    var step=(JSONObject)value;
                    if(terminalPhase.equals(step.optString("phase"))&&step.has("numericalStatus"))return true;
                }
            }
        }
        return false;
    }
    static Object[][] pending(Path evidence,String scenario,String terminalPhase)throws Exception {
        var rows=new ArrayList<Object[]>();
        for(String policy:List.of("PricesAverage","LastPrice"))
            if(!completed(evidence,scenario,policy,terminalPhase))rows.add(new Object[]{policy});
        return rows.toArray(Object[][]::new);
    }
}
