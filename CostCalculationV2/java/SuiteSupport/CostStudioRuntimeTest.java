package SuiteSupport;

import java.nio.file.*;
import java.util.*;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Offline launch/selection tests; no browser or business test is invoked. */
public final class CostStudioRuntimeTest {
    @Test public void costCatalogHonorsExplicitRetentionWithoutExpandingRemoteScope() throws Exception {
        var entries=new JSONObject(Files.readString(Path.of("CostCalculationV2/catalog.json"))).getJSONArray("entries");
        Assert.assertTrue(entries.length()>0);
        for(int i=0;i<entries.length();i++){
            String path=entries.getJSONObject(i).getString("path");
            Assert.assertTrue(RunCodeFingerprint.isCostV2Path(path),path);
            var request=new JSONObject().put("level","XML:"+path);
            String level=System.getProperty(TestSupport.RunCleanupPolicy.LEVEL);
            String enabled=System.getProperty(TestSupport.RunCleanupPolicy.ENABLED);
            try{
                TestSupport.RunCleanupPolicy.install(request);
                Assert.assertTrue(TestSupport.RunCleanupPolicy.cleanupEnabled(),path);
                TestSupport.RunCleanupPolicy.install(request.put("cleanUpTestData",false));
                Assert.assertTrue(TestSupport.RunCleanupPolicy.retainOwnedFixtures(),path);
                TestSupport.RunCleanupPolicy.install(request.put("cleanUpTestData",true));
                Assert.assertTrue(TestSupport.RunCleanupPolicy.cleanupEnabled(),path);
            }finally{
                if(level==null)System.clearProperty(TestSupport.RunCleanupPolicy.LEVEL);
                else System.setProperty(TestSupport.RunCleanupPolicy.LEVEL,level);
                if(enabled==null)System.clearProperty(TestSupport.RunCleanupPolicy.ENABLED);
                else System.setProperty(TestSupport.RunCleanupPolicy.ENABLED,enabled);
            }
        }
    }
    @Test public void studioDispatchKeepsCostRetentionForBothSupportedSuites() throws Exception {
        for(String path:List.of("CostCalculationV2/suites/01-purchases-testng.xml",
                "CostCalculationV2/suites/02-sales-returns-testng.xml")){
            var sent=new java.util.concurrent.CompletableFuture<JSONObject>();
            var client=new DesktopGitHubClient(){
                @Override Connection check(String repo,String branch){
                    return new Connection("tester","main","offline",true,true);
                }
                @Override Receipt dispatch(DesktopGitHubRequest request){
                    sent.complete(request.payload().getJSONObject("inputs"));
                    return new Receipt("example/erp",0,"https://example.invalid");
                }
            };
            var run=new StudioGitHubRun(client);
            try{
                var input=new JSONObject().put("repository","example/erp").put("branch","main")
                        .put("runner","hosted").put("suite",path).put("environment","Cloud")
                        .put("tenant","Cost").put("activity","PUBLIC").put("discount","TRANSACTION")
                        .put("tax","NET_BASED").put("stocktaking","PERIODIC").put("additionalTax",false)
                        .put("workers",3).put("headless",true).put("resourceProtection",true)
                        .put("cleanUpTestData",false);
                run.check(input);
                run.start(input);
                var options=sent.get(5,java.util.concurrent.TimeUnit.SECONDS);
                Assert.assertTrue(options.getBoolean("retain_test_data"));
                Assert.assertEquals(options.getString("xml_path"),path);
                Assert.assertEquals(options.getString("tenant"),"Cost");
            }finally{run.close();}
        }
    }
    @Test public void githubPurchasePlanKeepsTheWholeFileAndSerialExecution()throws Exception{
        String path="CostCalculationV2/suites/01-purchases-testng.xml";
        var options=new JSONObject().put("suite","Custom XML").put("xml_path",path)
                .put("environment","Cloud").put("tenant","Cost").put("activity","PUBLIC")
                .put("tax","NET_BASED").put("discount","TRANSACTION")
                .put("stocktaking","PERIODIC").put("additional_tax",false).put("browsers",3);
        var choice=GitHubBusinessRun.selection(Map.of("ERP_RUN_OPTIONS",options.toString(),
                "ERP_URL",Plugin_ERP.Util.PropertyReader.getProperty("Cost"),
                "ERP_USERNAME","offline-fixture","ERP_PASSWORD","offline-fixture"));
        try{
            var unfiltered=XmlSuiteCatalog.plan(Path.of(""),path,1,Files.createTempDirectory("cost-direct-plan-"));
            Assert.assertEquals(BusinessRegressionMatrix.methods(unfiltered).size(),38);
            CostRunApplicability.apply(new Plugin_ERP.BranchProfiles.BusinessRunRequest(Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.PUBLIC,Plugin_ERP.BranchProfiles.BranchPolicies.DiscountLevel.TRANSACTION,Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy.NET_BASED,Plugin_ERP.BranchProfiles.BranchPolicies.StocktakingMethod.PERIODIC,false,true,true,"PricesAverage"),unfiltered);
            var expected=BusinessRegressionMatrix.methods(unfiltered);
            var actual=StudioHrRun.planRun(Path.of(""),choice,Files.createTempDirectory("cost-github-plan-"),true);
            Assert.assertEquals(BusinessRegressionMatrix.methods(actual),expected);
            Assert.assertEquals(expected.size(),35);
            for(var suite:actual){
                Assert.assertEquals(suite.getParallel(),org.testng.xml.XmlSuite.ParallelMode.NONE);
                Assert.assertEquals(suite.getDataProviderThreadCount(),1);
            }
        }finally{choice.target().clearSecrets();}
    }
    @Test public void splitFilesPreserveEveryCanonicalContextExactlyOnce()throws Exception{
        var expected=new LinkedHashMap<String,String>();
        for(var suite:XmlSuiteCatalog.plan(Path.of(""),"suites/features/cost-stock-v2-testng.xml",1,Path.of("target/unused-cost-plan")))
            for(var test:suite.getTests())expected.put(test.getName(),test.toXml("  "));
        var actual=new LinkedHashMap<String,String>();
        for(Object value:StudioSelections.catalog(Path.of(""))){
            String path=((JSONObject)value).getString("path");
            for(var suite:XmlSuiteCatalog.plan(Path.of(""),path,1,Path.of("target/unused-cost-plan")))
                for(var test:suite.getTests()){
                    Assert.assertNull(actual.put(test.getName(),test.toXml("  ")),"Repeated cost context: "+test.getName());
                }
        }
        Assert.assertEquals(actual,expected,"Parameters and method filters must survive partitioning");
    }
    @Test public void costIdentityCannotIncludeOtherSuitesOrTraversal(){
        Assert.assertTrue(RunCodeFingerprint.isCostV2Level("XML:CostCalculationV2/suites/01-purchases-testng.xml"));
        Assert.assertFalse(RunCodeFingerprint.isCostV2Level("XML:CostCalculationV2/suites/../other-testng.xml"));
        Assert.assertFalse(RunCodeFingerprint.isCostV2Level("XML:suites/levels/regression-testng.xml"));
    }
    @Test public void costLaunchUsesOriginalProjectAndCompiledClasspath()throws Exception{
        Path project=Path.of("").toAbsolutePath().normalize();
        Path output=project.resolve("target/cost-v2-workspace/runs/"+UUID.randomUUID());
        String cp=System.getProperty("java.class.path");
        var original=DesktopRunProcess.command(output,cp);
        var launched=DesktopRunProcess.launchCommand(original,project);
        Assert.assertEquals(launched.get(launched.indexOf("-cp")+1),
                DesktopRunProcess.launchCommand(List.of("-cp",cp),project).get(1));
        Assert.assertEquals(launched.getLast(),project.relativize(output).toString());
        Assert.assertFalse(launched.stream().anyMatch(v->v.contains("isolated-runtime")||v.contains("tests.jar")||v.contains("runtime.root")));
    }
    @Test public void actualChildPlansSelectedFileThroughOriginalProjectWithoutErp()throws Exception{
        Path project=Path.of("").toAbsolutePath().normalize();
        Path output=Files.createDirectories(project.resolve("target/cost-v2-workspace/preflight-"+UUID.randomUUID()));
        String part="CostCalculationV2/suites/03-manufacturing-testng.xml";
        var fingerprint=RunCodeFingerprint.capture(project);Assert.assertTrue(fingerprint.getBoolean("available"));
        Files.writeString(output.resolve("request.json"),new JSONObject().put("level","XML:"+part)
                .put("url",CostV2Target.origin()).put("codeFingerprint",fingerprint).toString(2));
        var original=new ArrayList<>(DesktopRunProcess.command(output,System.getProperty("java.class.path")));
        original.add(1,"-Dcostv2.preflightOnly=true");
        var process=new ProcessBuilder(DesktopRunProcess.launchCommand(original,project))
                .directory(project.toFile()).redirectErrorStream(true).start();
        String log=new String(process.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
        Files.writeString(output.resolve("preflight.log"),log);
        Assert.assertEquals(process.waitFor(),0,log);
        Assert.assertTrue(Files.isRegularFile(output.resolve("allure-results/categories.json")));
        var result=new JSONObject(Files.readString(output.resolve("cost-studio-preflight.json")));
        Assert.assertEquals(result.getString("selectedSuite"),part);
        Assert.assertEquals(Path.of(result.getString("projectRoot")).normalize(),project);
        Assert.assertTrue(result.getBoolean("sharedOriginalRunner"));Assert.assertFalse(result.getBoolean("erpAccessed"));
        Assert.assertEquals(result.getString("executionScope"),project.relativize(output).toString().replace('\\','/'),
                "A fresh Studio run must not disappear because a historical run completed the same recipe");
        Assert.assertFalse(Files.exists(output.resolve("runtime.json")));
    }
    @org.testng.annotations.Test public void directRunOmitsOnlyExplicitIndirectPrerequisites()throws Exception{
        var request=new Plugin_ERP.BranchProfiles.BusinessRunRequest(Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.PUBLIC,Plugin_ERP.BranchProfiles.BranchPolicies.DiscountLevel.TRANSACTION,Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy.NET_BASED,Plugin_ERP.BranchProfiles.BranchPolicies.StocktakingMethod.PERIODIC,false,true,true,"PricesAverage");
        var output=java.nio.file.Files.createTempDirectory("cost-mode-plan-");
        var suites=BusinessRunSuites.plan(java.nio.file.Path.of(""),request,"XML:CostCalculationV2/suites/01-purchases-testng.xml",1,output);
        var methods=BusinessRegressionMatrix.methods(suites);
        Assert.assertTrue(methods.contains("Purches.CostV2GapCasesTest#purchasePriceEditAfterSale"));
        Assert.assertTrue(methods.contains("Purches.CostV2ConfirmedRulesTest#sameDatePurchaseOrderUsesCreationSequence"));
        Assert.assertFalse(methods.contains("Purches.CostV2ConfirmedRulesTest#receivingCannotExceedRemainingPurchaseQuantity"));
        var omissions=new org.json.JSONObject(java.nio.file.Files.readString(output.resolve("activity-applicability.json"))).getJSONArray("notApplicable");
        Assert.assertEquals(omissions.length(),3);for(Object row:omissions)Assert.assertFalse(((org.json.JSONObject)row).getBoolean("countsAsPassed"));
        var canonical=BusinessRunSuites.plan(java.nio.file.Path.of(""),request,"XML:suites/features/cost-stock-v2-testng.xml",1,java.nio.file.Files.createTempDirectory("cost-canonical-mode-plan-"));
        Assert.assertFalse(BusinessRegressionMatrix.methods(canonical).contains("Purches.CostV2ConfirmedRulesTest#receivingCannotExceedRemainingPurchaseQuantity"),
                "The canonical Cost plan must honor the same immutable branch prerequisites as split files");
    }
}
