package Purches;

import java.nio.file.*;
import org.json.*;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Offline regression: failed but fully observed cycles must not be repeated as missing tests. */
public final class CostV2ExecutionIndexTest {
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
                .put("executionTarget",SuiteSupport.CostV2Target.configuration())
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
        result.getJSONObject("executionTarget").put("origin",SuiteSupport.CostV2Target.HISTORICAL_ORIGIN);
        Files.writeString(folder.resolve("result.json"),result.toString());
        Assert.assertEquals(CostV2ExecutionIndex.pending(evidence,"scope","final").length,2,
                "Old-domain terminal phases must not count as execution on ordinary Test");
    }
}
