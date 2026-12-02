/* شرح الملف: حذف فرع التجربة فقط بعد التأكد من انتهاء تنظيف بياناته.
 */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.Drivers.WebDriverFactory;
import Plugin_ERP.System_Modules.Login.Login.LoginPage;
import Plugin_ERP.Util.*;

import org.json.*;

import java.nio.file.*;
import java.time.Duration;
import java.util.*;

final class BusinessBranchCleanup {
    private BusinessBranchCleanup() {}

    static boolean deletionConfirmed(JSONObject evidence) {
        if ("DELETED".equals(evidence.optString("status"))) return true;
        var proof = evidence.optJSONObject("absence");
        return "ALREADY_ABSENT".equals(evidence.optString("status"))
                && proof != null
                && Boolean.TRUE.equals(proof.opt("complete"))
                && Boolean.FALSE.equals(proof.opt("idFound"))
                && Boolean.FALSE.equals(proof.opt("ownerFound"))
                && proof.opt("seen") instanceof Number seen
                && proof.opt("total") instanceof Number total
                && seen.longValue() >= 0
                && seen.doubleValue() == seen.longValue()
                && total.doubleValue() == total.longValue()
                && seen.longValue() == total.longValue();
    }

    static boolean pendingRecovery(Path project, String branchId) throws Exception {
        return !pendingRecoveryFiles(project, branchId).isEmpty();
    }

    static List<String> pendingRecoveryFiles(Path project, String branchId) throws Exception {
        return pendingRecoveryFiles(project,branchId,null);
    }

    static List<String> pendingRecoveryFiles(Path project,String branchId,String origin) throws Exception {
        var pending = new ArrayList<String>();
        Path target = project.resolve("target");
        if (!Files.isDirectory(target)) return pending;
        try (var directories = Files.list(target)) {
            for (var directory :
                    directories
                            .filter(Files::isDirectory)
                            .filter(
                                    p ->
                                            p.getFileName().toString().endsWith("fixtures")
                                                    || p.getFileName()
                                                            .toString()
                                                            .endsWith("attempts")
                                                    || Set.of(
                                                                    "dealer-page-records",
                                                                    "hr-case-movements",
                                                                    "hr-case-payrolls",
                                                                    "posting-recovery",
                                                                    "treasury-audit",
                                                                    "treasury-audit-masters",
                                                                    "treasury-audit-financial",
                                                                    "inventory-audit-documents",
                                                                    "inventory-audit-masters")
                                                            .contains(p.getFileName().toString()))
                            .toList()) {
                try (var files = Files.list(directory)) {
                    for (var file : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                        String text = Files.readString(file);
                        var rows = new JSONArray(text);
                        if (!rows.isEmpty() && text.contains(branchId) && !knownForeignCostJournal(rows,branchId,origin,directory.getFileName().toString()))
                            pending.add(project.relativize(file).toString().replace('\\', '/'));
                    }
                }
            }
        }
        return pending.stream().sorted().toList();
    }

    // Only direct, unprofiled Cost rows with a verified different authorized cost origin
    // are disjoint. Unknown/legacy/nested profile and HR owner references remain blocking.
    private static boolean knownForeignCostJournal(JSONArray rows,String branchId,String origin,String folder) {
        if(origin==null||!Set.of(CostV2Target.ORDINARY_TEST_ORIGIN,CostV2Target.HISTORICAL_ORIGIN).contains(origin))return false;
        for(Object value:rows){
            if(!(value instanceof JSONObject row)||!branchId.equals(row.optString("branchId"))
                    ||!row.keySet().equals(Set.of("branchId","origin","name","endpoint","id","values"))
                    ||!knownCostOwnership(row,folder)||row.has("_branchProfile")
                    ||!Set.of(CostV2Target.ORDINARY_TEST_ORIGIN,CostV2Target.HISTORICAL_ORIGIN).contains(row.optString("origin"))
                    ||origin.equals(row.optString("origin")))return false;
        }
        return true;
    }

    private static boolean knownCostOwnership(JSONObject row,String folder) {
        return row.optString("name").startsWith("COST_V2_TEST-")
                || (folder.equals("inventory-audit-documents")
                    && row.optString("endpoint").equals("Stocktakings")
                    && row.optString("name").matches("QA-BD-cost-v2-(MATCH|SURPLUS|SHORTAGE)-[a-f0-9-]+"));
    }

    static void recordPending(Path project, BranchProfile profile, Path output) throws Exception {
        var pending = pendingRecoveryFiles(project, profile.expected().branchId(),profile.expected().origin());
        if (pending.isEmpty()) return;
        Files.createDirectories(output);
        Files.writeString(
                output.resolve("branch-cleanup.json"),
                new JSONObject()
                        .put("status", "RECOVERY_REQUIRED")
                        .put("branchId", profile.expected().branchId())
                        .put("journals", pending)
                        .toString(2));
    }

    static void remove(Path project, BranchProfile profile, Path output) throws Exception {
        remove(project,profile,output,null);
    }

    static void remove(Path project, BranchProfile profile, Path output,
                       org.openqa.selenium.WebDriver authenticated) throws Exception {
        if (!profile.name().matches("business-[a-f0-9]{16}")) return;
        Path registry =
                project.resolve("config/business-branch-state")
                        .resolve(profile.name().substring("business-".length()) + ".json");
        if (!Files.isRegularFile(registry)) return;
        var state = new JSONObject(Files.readString(registry));
        String id = profile.expected().branchId();
        if (!id.equals(state.optString("branchId"))
                || !profile.name().equals(state.optString("profile"))
                || !profile.expected().origin().equals(state.optString("origin")))
            throw new IllegalStateException("Branch cleanup registry identity mismatch");
        if ("DELETED".equals(state.optString("status"))) return;
        var pending = pendingRecoveryFiles(project, id,profile.expected().origin());
        if (!pending.isEmpty()) {
            Files.createDirectories(output);
            Files.writeString(
                    output.resolve("branch-cleanup.json"),
                    new JSONObject()
                            .put("status", "RECOVERY_REQUIRED")
                            .put("branchId", id)
                            .put("journals", pending)
                            .toString(2));
            System.out.println(
                    "تعذر حذف فرع التجربة: توجد سجلات استرجاع أو مراجعة محفوظة: " + pending);
            throw new IllegalStateException(
                    "Owned branch retained: pending fixture recovery for " + id);
        }
        boolean ownsDriver=authenticated==null;
        var driver = ownsDriver ? WebDriverFactory.initDriver() : authenticated;
        try {
            if (ownsDriver) {
                driver.get(PropertyReader.getApplicationUrl() + "/#/login");
                var login = new LoginPage(driver);
                login.Login(PropertyReader.getValidUsername(), PropertyReader.getValidPassword());
                login.AssertLoginPageTitle();
            }
            if (!profile.expected()
                    .origin()
                    .equals(BranchProfileReader.capture(driver, Duration.ofSeconds(30)).origin()))
                throw new IllegalStateException("Branch cleanup origin mismatch");
            Object result =
                    VueComponentAccess.executeAsync(
                            driver,
                            """
                            const respond=arguments[arguments.length-1],id=arguments[0],owner=arguments[1],s=erpVue.root().$store;
                            const samples=[],done=value=>respond({...value,_performanceRequests:samples});
                            const dispatch=async(action,data)=>{const start=performance.now();let failed=true;
                              try{const result=await s.dispatch(action,data);failed=false;return result;}
                              finally{samples.push({action:action.slice(4),milliseconds:performance.now()-start,failed});}};
                            const confirmAbsence=async()=>{
                              const seen=new Set();let total=null,idFound=false,ownerFound=false;
                              for(let page=1;page<=200;page++){
                                const dto=await dispatch('app/get',{url:'Branches?pageNumber='+page+'&pageSize=500'});
                                if(!Array.isArray(dto?.pageData)||!Number.isInteger(dto.totalRecords)||dto.totalRecords<0)
                                  return done({status:'ABSENCE_UNCERTAIN'});
                                if(total!==null&&total!==dto.totalRecords)return done({status:'ABSENCE_UNCERTAIN'});
                                total=dto.totalRecords;let added=0;
                                for(const branch of dto.pageData){
                                  if(!branch?.id)return done({status:'ABSENCE_UNCERTAIN'});
                                  if(!seen.has(branch.id)){seen.add(branch.id);added++;}
                                  idFound ||= branch.id===id;
                                  ownerFound ||= branch.arabicName===owner||branch.englishName===owner;
                                }
                                if(idFound||ownerFound)return done({status:'OWNERSHIP_REFUSED'});
                                if(seen.size===total)return done({status:'ALREADY_ABSENT',
                                  absence:{complete:true,idFound,ownerFound,seen:seen.size,total}});
                                if(!added||seen.size>total)return done({status:'ABSENCE_UNCERTAIN'});
                              }
                              done({status:'ABSENCE_UNCERTAIN'});
                            };
                            dispatch('app/get',{url:'Branches',id}).then(async raw=>{
                              const b=raw?.data||raw;
                              if(b==null||b===''||(typeof b==='object'&&!Array.isArray(b)&&Object.keys(b).length===0))
                                return confirmAbsence();
                              if(!b||b.id!==id||b.arabicName!==owner||b.englishName!==owner||b.isMaster===true)
                                return done({status:'OWNERSHIP_REFUSED'});
                              try {await dispatch('app/delete',{url:'Branches',id});
                                try {const raw=await dispatch('app/get',{url:'Branches',id}),b=raw?.data||raw;
                                  done({status:!b||b===''||!b.id?'DELETED':'STILL_PRESENT'});
                                }catch(e){done({status:[404,410].includes(e?.response?.status||e?.status)?'DELETED':'READBACK_UNCERTAIN'});}
                              }catch(e){done({status:'DELETE_REFUSED',error:JSON.stringify(e?.response?.data||e?.data||{message:e?.message})});}
                            },e=>[404,410].includes(e?.response?.status||e?.status)
                              ?confirmAbsence():done({status:'READ_REFUSED',error:String(e)}))
                              .catch(e=>done({status:'READ_REFUSED',error:String(e)}));
                            """,
                            id,
                            state.getString("owner"));
            var evidence = new JSONObject((Map<?, ?>) result).put("branchId", id);
            boolean confirmed = deletionConfirmed(evidence);
            if (confirmed && "ALREADY_ABSENT".equals(evidence.optString("status")))
                evidence.put("status", "DELETED").put("confirmation", "ALREADY_ABSENT");
            RunPerformance.branchRequests(((Map<?, ?>) result).get("_performanceRequests"));
            evidence.remove("_performanceRequests");
            Files.createDirectories(output);
            Files.writeString(output.resolve("branch-cleanup.json"), evidence.toString(2));
            if (!confirmed)
                throw new IllegalStateException(
                        "Owned branch cleanup requires recovery: " + evidence);
            state.put("status", "DELETED")
                    .put("retained", false)
                    .put("deletedUtc", java.time.Instant.now().toString());
            Files.writeString(registry, state.toString(2));
        } finally {
            if (ownsDriver) WebDriverFactory.quitDriver();
        }
    }
}
