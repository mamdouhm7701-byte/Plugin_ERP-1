package SuiteSupport;

import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.testng.*;
import org.testng.xml.*;

/** One bounded cost preparation selection in a fresh working directory with its own durable journals. */
public final class CostV2PreparationRuntime {
    public static void main(String[] args)throws Exception {
        Path runtime=Path.of("").toAbsolutePath().normalize();
        var descriptor=new JSONObject(Files.readString(runtime.resolve("runtime.json")));
        Path source=Path.of(descriptor.getString("sourceRoot")).toAbsolutePath().normalize();
        validateLocation(source,runtime,descriptor);
        var target=CostV2Target.configuration();
        if(!target.similar(new JSONObject(Files.readString(source.resolve("CostCalculationV2/target.json"))))
                ||!CostV2Target.preparation()||target.optBoolean("integrationAuthorized"))
            throw new IllegalStateException("Runtime target differs from the isolated preparation authorization");
        var request=new JSONObject(Files.readString(runtime.resolve("request.json")));
        String type=request.getString("testClass"),method=request.getString("method"),policy=request.getString("policy");
        var catalog=new JSONObject(Files.readString(source.resolve("CostCalculationV2/catalog.json")));
        validateSelection(catalog,type,method,policy);
        var fingerprint=RunCodeFingerprint.captureLocalCost(source);
        if(!fingerprint.optBoolean("available"))throw new IllegalStateException("Fresh source/class fingerprint unavailable");
        Path pinned=runtime.resolve("fingerprint.json");
        if(Files.exists(pinned)&&!RunCodeFingerprint.differences(new JSONObject(Files.readString(pinned)),fingerprint).isEmpty())
            throw new IllegalStateException("Source or compiled snapshot changed; prepare a new runtime, never silently refresh this one");
        if(!Files.exists(pinned))Files.writeString(pinned,fingerprint.toString(2),StandardOpenOption.CREATE_NEW);
        if(args.length==1&&args[0].equals("--check")){System.out.println("Isolated runtime checked without login or business writes: "+runtime);return;}
        if(args.length!=1||!args[0].equals("--run"))throw new IllegalArgumentException("Use --check or --run");
        Path lock=source.resolve("target/cost-v2-isolated-runtime/run.lock");
        try(var channel=FileChannel.open(lock,StandardOpenOption.CREATE,StandardOpenOption.WRITE);var acquired=channel.tryLock()) {
            if(acquired==null)throw new IllegalStateException("Another isolated cost preparation worker is active");
            loadLocalCredentials(source);
            System.setProperty("Environment","Test");System.setProperty("TestURL",CostV2Target.origin());
            System.setProperty("ExecutionType","LocalHeadless");System.setProperty("report.mail.enabled","false");
            System.setProperty("costv2.localOnly","true");System.setProperty("costv2.runtime.root",runtime.toString());
            System.setProperty("costv2.source.root",source.toString());System.setProperty("chrome.noProxyServer","true");
            Path evidence=Files.createDirectories(runtime.resolve("target/run"));
            System.setProperty("erp.run.evidence.output",evidence.toString());
            Files.writeString(evidence.resolve("code-fingerprint.json"),fingerprint.toString(2),StandardOpenOption.CREATE_NEW);
            var suite=new XmlSuite();suite.setName("Isolated cost preparation");suite.setParallel(XmlSuite.ParallelMode.NONE);
            suite.setThreadCount(1);suite.setDataProviderThreadCount(1);
            var test=new XmlTest(suite);test.setName(type+"#"+method);
            var selected=new XmlClass(type);selected.setIncludedMethods(List.of(new XmlInclude(method)));test.setXmlClasses(List.of(selected));
            var testng=new TestNG();testng.setXmlSuites(List.of(suite));testng.setOutputDirectory(runtime.resolve("target/testng").toString());
            var invocations=new TestListenerAdapter();testng.addListener(invocations);
            String variant=request.optString("variant","");
            testng.addListener((IDataProviderInterceptor)(original,provider,testMethod,context)->filter(original,policy,variant));
            var outcome=new JSONObject().put("request",request).put("runtimeRoot",runtime.toString())
                    .put("origin",CostV2Target.origin()).put("mode","preparation").put("integrationAuthorized",false)
                    .put("historicalRecoveryAccess",false).put("completed",false);
            Path audit=source.resolve("CostCalculationV2/evidence/isolated-runtime-"+runtime.getFileName());Files.createDirectories(audit);
            Files.writeString(audit.resolve("runtime.json"),descriptor.toString(2));
            Files.writeString(audit.resolve("fingerprint.json"),fingerprint.toString(2));
            try{testng.run();int passed=invocations.getPassedTests().size(),failed=invocations.getFailedTests().size(),skipped=invocations.getSkippedTests().size();
                outcome.put("completed",true).put("testngStatus",testng.getStatus())
                    .put("hasFailure",testng.hasFailure()).put("hasSkip",testng.hasSkip())
                    .put("passed",passed).put("failed",failed).put("skipped",skipped)
                    .put("status",testng.hasFailure()?"FAILED":testng.hasSkip()?"BLOCKED":passed==0?"NO_PENDING_SELECTION":"SCOPED_CHECKS_PASSED");}
            finally{outcome.put("cleanupIncomplete",Boolean.getBoolean("costv2.cleanup.incomplete"));
                if(Boolean.getBoolean("costv2.cleanup.incomplete"))outcome.put("status","OWNED_AUDIT_OR_RECOVERY_RETAINED_REVIEW_REQUIRED");
                Files.writeString(audit.resolve("result.json"),outcome.toString(2));}
            if(testng.hasFailure()||Boolean.getBoolean("costv2.cleanup.incomplete"))throw new AssertionError("Scoped preparation failed; preserve runtime and inspect "+audit);
            if(testng.hasSkip())throw new IllegalStateException("Scoped preparation blocked; no full pass claim; inspect "+audit);
        }
    }
    static void validateLocation(Path source,Path runtime,JSONObject descriptor){
        if(!"COST_V2_ISOLATED_PREPARATION".equals(descriptor.optString("purpose"))
                ||!runtime.startsWith(source.resolve("target/cost-v2-isolated-runtime"))
                ||runtime.equals(source.resolve("target/cost-v2-isolated-runtime")))
            throw new IllegalArgumentException("Runtime must be a dedicated child of the source cost runtime directory");
    }
    static void validateSelection(JSONObject catalog,String type,String method,String policy){
        if(!Set.of("PricesAverage","LastPrice").contains(policy)||!type.startsWith("Purches.CostV2"))
            throw new IllegalArgumentException("Only explicit cost preparation methods/policies are supported");
        if(!catalog.getJSONArray("entries").getJSONObject(0).getJSONArray("methods").toList().contains(type+"#"+method))
            throw new IllegalArgumentException("Method is not in the isolated canonical cost selection");
    }
    static Iterator<Object[]> filter(Iterator<Object[]> original,String policy,String variant){
        var rows=new ArrayList<Object[]>();
        original.forEachRemaining(row->{
            if(row.length>0&&policy.equals(row[0])&&(variant.isBlank()||row.length>1&&variant.equals(row[1])))rows.add(row);
        });return rows.iterator();
    }
    private static void loadLocalCredentials(Path source)throws Exception{
        Path file=source.resolve("config/Login.local.properties");if(!Files.isRegularFile(file))return;
        var values=new Properties();try(var reader=Files.newBufferedReader(file)){values.load(reader);}
        for(String key:List.of("Test.Username","Test.Password"))
            if(values.getProperty(key)!=null)System.setProperty(key,values.getProperty(key));
    }
}
