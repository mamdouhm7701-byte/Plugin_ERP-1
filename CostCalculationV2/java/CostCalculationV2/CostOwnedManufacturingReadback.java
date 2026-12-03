package CostCalculationV2;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.Drivers.WebDriverFactory;
import Plugin_ERP.Util.VueComponentAccess;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.openqa.selenium.WebDriver;

/** Read only one exact manufacturing identity from an existing owned runtime journal.
 * Never resumes cleanup, writes ERP data, or accepts arbitrary endpoints/identities. */
public final class CostOwnedManufacturingReadback {
    public static void main(String[] args)throws Exception{
        if(args.length!=2)throw new IllegalArgumentException("Runtime UUID and case evidence directory required");
        UUID.fromString(args[0]);String caseName=args[1];
        if(!caseName.matches("remaining-manufacturing-consumed-view-[a-f0-9-]{36}"))throw new IllegalArgumentException("Owned manufacturing view case required");
        Path project=Path.of("").toAbsolutePath().normalize();Path runtime=project.resolve("target/cost-v2-isolated-runtime/"+args[0]);
        Path evidence=project.resolve("CostCalculationV2/evidence/"+caseName);var result=new JSONObject(Files.readString(evidence.resolve("result.json")));
        if(!runtime.equals(Path.of(result.getString("isolatedRuntimeRoot"))))throw new IllegalStateException("Runtime/case identity differs");
        if(!result.getJSONObject("executionTarget").similar(SuiteSupport.CostV2Target.configuration()))throw new IllegalStateException("Target differs");
        var profile=BranchProfiles.load(result.getString("ownedBranchProfile"),runtime.resolve("config/branch-profiles")).orElseThrow();
        if(!profile.expected().branchId().equals(result.getString("ownedBranchId")))throw new IllegalStateException("Branch identity differs");
        var owned=new ArrayList<JSONObject>();
        try(var paths=Files.newDirectoryStream(runtime.resolve("target/store-fixtures"),"*.json")){
            for(Path file:paths)for(Object row:new JSONArray(Files.readString(file))){var entry=(JSONObject)row;
                if("ManufacturingOrders".equals(entry.optString("endpoint"))){
                    if(!entry.getString("name").startsWith("COST_V2_TEST-")||!profile.expected().branchId().equals(entry.getString("branchId"))
                            ||!profile.expected().origin().equals(entry.getString("origin")))throw new IllegalStateException("Journal ownership differs");
                    owned.add(entry);
                }
            }
        }
        if(owned.size()!=1)throw new IllegalStateException("Exactly one journaled manufacturing document required");
        var record=owned.getFirst();WebDriver driver=null;var report=new JSONObject().put("scope","Exact owned manufacturing read-only diagnostic; no mutation/recovery")
                .put("runtime",args[0]).put("case",caseName).put("branchId",profile.expected().branchId()).put("journaledRecord",record);
        Path output=evidence.resolve("owned-manufacturing-readonly-"+UUID.randomUUID()+".json");
        try{
            driver=CostV2Session.open();BranchSessionSelector.select(driver,profile);
            Object response=VueComponentAccess.executeAsync(driver,"""
                const [id,respond]=arguments;erpVue.root().$store.dispatch('app/get',{url:'ManufacturingOrders',id})
                  .then(value=>{const s=value?.data||value;if(!s)return respond({found:false});
                    respond({found:true,id:s.id,storeId:s.storeId,notes:s.notes,
                      lines:(s.lines||[]).map(l=>({itemId:l.itemId,unitId:l.unitId,quantity:l.quantity,costPrice:l.costPrice,unitConversionRate:l.unitConversionRate}))});},
                    error=>respond({readFailed:true,status:error?.response?.status||error?.status||0}));
                """,record.get("id"));
            report.put("readback",new JSONObject((Map<?,?>)response));
            report.put("status","Read-only diagnostic completed; ownership/recovery decision remains separate");
        }finally{
            if(driver!=null)WebDriverFactory.quitDriver(driver);Files.writeString(output,report.toString(2));System.out.println(output);
        }
    }
}
