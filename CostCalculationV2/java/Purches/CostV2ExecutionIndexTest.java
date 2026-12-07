package Purches;

import java.nio.file.*;
import org.json.*;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Offline regression: failed but fully observed cycles must not be repeated as missing tests. */
public final class CostV2ExecutionIndexTest {
    @Test public void explicitFreshRunKeepsHistoricalEvidenceAndStopsSameRunReplay()throws Exception{
        Path evidence=Files.createTempDirectory("cost-fresh-run-");
        Path file=Files.createDirectories(evidence.resolve("remaining-scope-history")).resolve("result.json");
        var result=new JSONObject().put("scenario","scope").put("costPolicy","PricesAverage")
                .put("executionTarget",SuiteSupport.CostV2Target.executionConfiguration())
                .put("runEvidence","target/github-run/previous-1")
                .put("steps",new JSONArray().put(new JSONObject().put("phase","final").put("numericalStatus","Matched")));
        Files.writeString(file,result.toString());
        String previous=System.getProperty("costv2.execution.scope");
        try{
            System.setProperty("costv2.execution.scope","target/github-run/current-1");
            Assert.assertEquals(CostV2ExecutionIndex.pending(evidence,"scope","final").length,2);
            Assert.assertEquals(Files.readString(file),result.toString());
            result.put("runEvidence","target/github-run/current-1");Files.writeString(file,result.toString());
            Assert.assertEquals(CostV2ExecutionIndex.pending(evidence,"scope","final").length,1);
            Files.write(file,new byte[64]);
            Assert.expectThrows(IllegalStateException.class,()->CostV2ExecutionIndex.pending(evidence,"scope","final"));
        }finally{
            if(previous==null)System.clearProperty("costv2.execution.scope");else System.setProperty("costv2.execution.scope",previous);
        }
    }
    @Test public void preservedPartialFinancialObservationCanBlockReplayWithoutBecomingCompleted()throws Exception{
        Path evidence=Files.createTempDirectory("cost-partial-restriction-");
        Path source=Files.createDirectories(evidence.resolve("remaining-scope-partial")).resolve("result.json");
        var observed=new JSONObject().put("scenario","scope").put("costPolicy","LastPrice").put("steps",new JSONArray());
        Files.writeString(source,observed.toString());var target=SuiteSupport.CostV2Target.executionConfiguration();
        var entry=new JSONObject().put("scenario","scope").put("policy","LastPrice").put("origin",target.getString("origin"))
                .put("mode",target.getString("mode")).put("evidence","remaining-scope-partial/result.json");
        Files.writeString(evidence.resolve("execution-exclusions-r6.json"),new JSONObject().put("exclusions",new JSONArray().put(entry)).toString());
        Assert.assertFalse(CostV2ExecutionIndex.completed(evidence,"scope","LastPrice","final"));
        var pending=CostV2ExecutionIndex.pending(evidence,"scope","final");Assert.assertEquals(pending.length,1);Assert.assertEquals(pending[0][0],"PricesAverage");
        Assert.assertTrue(new JSONObject(Files.readString(source)).similar(observed));
    }
    @Test public void unreadableEvidenceBlocksReplayWithoutChangingOriginalBytes()throws Exception{
        Path evidence=Files.createTempDirectory("cost-unreadable-evidence-");
        Path file=Files.createDirectories(evidence.resolve("remaining-scope-interrupted")).resolve("result.json");
        byte[] damaged=new byte[2118];Files.write(file,damaged);
        var error=Assert.expectThrows(IllegalStateException.class,()->CostV2ExecutionIndex.pending(evidence,"scope","final"));
        Assert.assertTrue(error.getMessage().contains("reconcile its owned journals"));
        Assert.assertEquals(Files.readAllBytes(file),damaged);
        Assert.assertEquals(CostV2ExecutionIndex.pending(evidence,"independent-scope","final").length,2);
    }
    @Test public void completeFailedCycleIsExcludedButSetupOrPartialAttemptIsNot()throws Exception {
        Path evidence=Files.createTempDirectory("cost-execution-index-");
        Path folder=Files.createDirectories(evidence.resolve("remaining-scope-owned"));
        var result=new JSONObject().put("scenario","scope").put("costPolicy","PricesAverage")
                .put("executionTarget",SuiteSupport.CostV2Target.executionConfiguration())
                .put("status","Failed").put("cleanup","Dependencies retained")
                .put("steps",new JSONArray().put(new JSONObject().put("phase","before").put("numericalStatus","Matched")));
        Files.writeString(folder.resolve("result.json"),result.toString());
        Assert.assertEquals(CostV2ExecutionIndex.pending(evidence,"scope","final").length,2);
        result.getJSONArray("steps").put(new JSONObject().put("phase","final").put("numericalStatus","Mismatch"));
        Files.writeString(folder.resolve("result.json"),result.toString());
        var pending=CostV2ExecutionIndex.pending(evidence,"scope","final");
        Assert.assertEquals(pending.length,1);Assert.assertEquals(pending[0][0],"LastPrice");
        Assert.assertFalse(CostV2ExecutionIndex.completed(evidence,"different","PricesAverage","final"));
        Assert.assertEquals(new JSONObject(Files.readString(folder.resolve("result.json"))).getString("cleanup"),"Dependencies retained");
        result.getJSONObject("executionTarget").put("origin",SuiteSupport.CostV2Target.origin().equals(SuiteSupport.CostV2Target.HISTORICAL_ORIGIN)
                ?SuiteSupport.CostV2Target.ORDINARY_TEST_ORIGIN:SuiteSupport.CostV2Target.HISTORICAL_ORIGIN);
        Files.writeString(folder.resolve("result.json"),result.toString());
        Assert.assertEquals(CostV2ExecutionIndex.pending(evidence,"scope","final").length,2,
                "Old-domain terminal phases must not count as execution on ordinary Test");
    }
    @Test public void incompatibleIndirectCasesAreRecordedBeforeExecution()throws Exception{
        String old=System.getProperty("business.directPurchases"),output=System.getProperty("erp.run.evidence.output");
        Path evidence=Files.createTempDirectory("cost-mode-filter-");Path run=Files.createTempDirectory("cost-mode-output-");
        try{
            System.setProperty("business.directPurchases","true");System.setProperty("erp.run.evidence.output",run.toString());
            for(String scenario:java.util.List.of("indirect-chain-CV2-180","indirect-chain-CV2-229","confirmed-receiving-limit","indirect-source-delete-guard","purchase-return-study-CV2-144")){
                Assert.assertEquals(CostV2ExecutionIndex.pending(evidence,scenario,"final").length,0);
                var omission=new JSONObject(Files.readString(run.resolve("not-applicable").resolve(scenario+".json")));
                Assert.assertFalse(omission.getBoolean("requiredDirectPurchases"));Assert.assertTrue(omission.getString("outcome").contains("not passed"));
            }
            Assert.assertTrue(CostV2ExecutionIndex.pending(evidence,"purchase-return-study-CV2-140","final").length>0);
            System.setProperty("business.directPurchases","false");Assert.assertTrue(CostV2ExecutionIndex.pending(evidence,"indirect-chain-CV2-180","final").length>0);
        }finally{if(old==null)System.clearProperty("business.directPurchases");else System.setProperty("business.directPurchases",old);if(output==null)System.clearProperty("erp.run.evidence.output");else System.setProperty("erp.run.evidence.output",output);}
    }
    @Test public void savedCostReadbackWaitsButPreservesPersistentZeroAndIdentity(){
        var reads=new java.util.concurrent.atomic.AtomicInteger();var observation=new java.util.LinkedHashMap<String,Object>();
        java.util.function.Function<String,java.util.Map<String,Object>> document=cost->java.util.Map.of("id","same-owned-sale","lines",java.util.List.of(java.util.Map.of("quantity",4,"costPrice",cost)));
        var settled=CostSavedSaleReadback.await(()->document.apply(reads.incrementAndGet()==1?"0":"20"),"4","20",java.time.Duration.ofSeconds(1),observation);
        Assert.assertEquals(settled.get("id"),"same-owned-sale");Assert.assertEquals(observation.get("settledToExpected"),true);
        var zero=CostSavedSaleReadback.await(()->document.apply("0"),"4","20",java.time.Duration.ofMillis(1),observation);
        Assert.assertEquals(((java.util.Map<?,?>)((java.util.List<?>)zero.get("lines")).getFirst()).get("costPrice"),"0");Assert.assertEquals(observation.get("settledToExpected"),false);
    }
}
