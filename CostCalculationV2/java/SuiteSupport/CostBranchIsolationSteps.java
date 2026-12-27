package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import java.nio.file.Path;
import java.util.concurrent.Executors;
import org.openqa.selenium.WebDriver;

/** The two-branch financial scenario uses the ordinary creator/cleaner, without replacing the test's browser owner. */
public final class CostBranchIsolationSteps {
    private CostBranchIsolationSteps(){}
    public static BranchProfile create(BusinessRunRequest request,Path project,Path output)throws Exception {
        try(var originalPreparation=Executors.newSingleThreadExecutor()){
            try{return originalPreparation.submit(()->BusinessBranchPreparation.prepare(request,project,output)).get();}
            catch(java.util.concurrent.ExecutionException failure){
                if(failure.getCause() instanceof Exception cause)throw cause;
                if(failure.getCause() instanceof Error cause)throw cause;
                throw new IllegalStateException(failure.getCause());
            }
        }
    }
    public static void retain(Path project,BranchProfile profile,Path output,long since)throws Exception {
        RunOwnedFixtureRetention.complete(project,profile,output,System.nanoTime(),since);
    }
    public static void clean(WebDriver driver,Path project,BranchProfile profile,Path output)throws Exception {
        BusinessBranchCleanup.remove(project,profile,output,driver);
    }
}
