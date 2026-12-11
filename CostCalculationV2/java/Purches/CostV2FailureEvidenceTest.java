package Purches;

import java.io.IOException;
import java.util.*;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

public final class CostV2FailureEvidenceTest {
    @Test public void evidenceAndCleanupFailuresRetainOriginalFinancialFailureAndRunEveryStep(){
        var original=new AssertionError("Saved cost differs from expected cost");
        var firstWrite=new IOException("Initial evidence unavailable");
        var cleanup=new AssertionError("Owned cleanup outcome unknown");
        var finalWrite=new IOException("Final evidence unavailable");
        var steps=new ArrayList<String>();
        Throwable problem=CostV2OwnedCase.completeStep(original,()->{steps.add("initial");throw firstWrite;});
        problem=CostV2OwnedCase.completeStep(problem,()->{steps.add("cleanup");throw cleanup;});
        problem=CostV2OwnedCase.completeStep(problem,()->{steps.add("final");throw finalWrite;});
        Assert.assertSame(problem,original);
        Assert.assertEquals(problem.getSuppressed(),new Throwable[]{firstWrite,cleanup,finalWrite});
        Assert.assertEquals(steps,List.of("initial","cleanup","final"));
    }
    @Test public void cleanupFailureRemainsPrimaryWhenFinalEvidenceCannotBeWritten(){
        var cleanup=new AssertionError("Retain owned journal");
        var write=new IOException("Evidence unavailable");
        Throwable problem=CostV2OwnedCase.completeStep(null,()->{throw cleanup;});
        problem=CostV2OwnedCase.completeStep(problem,()->{throw write;});
        Assert.assertSame(problem,cleanup);
        Assert.assertEquals(problem.getSuppressed(),new Throwable[]{write});
    }
    @Test public void evidenceFailureCannotBecomeSuccessOrReplaceNativeBlocker(){
        var write=new IOException("Evidence unavailable");
        Assert.assertSame(CostV2OwnedCase.completeStep(null,()->{throw write;}),write);
        var blocked=new SkipException("Native action unavailable");
        Assert.assertSame(CostV2OwnedCase.completeStep(blocked,()->{throw write;}),blocked);
        Assert.assertEquals(blocked.getSuppressed(),new Throwable[]{write});
        Assert.assertSame(CostV2OwnedCase.completeStep(blocked,()->{throw blocked;}),blocked);
        Assert.assertNull(CostV2OwnedCase.completeStep(null,()->{}));
    }
}
