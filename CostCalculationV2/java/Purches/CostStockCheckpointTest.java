package Purches;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class CostStockCheckpointTest {
    @Test public void originalSettlementWaitAcceptsAConfirmedLaterReadWithoutChangingExpectedValues(){
        var calls=new AtomicInteger();var driver=new PurchaseFixtureApiStub().driver();
        var result=CostStockCheckpoint.await(driver,()->calls.incrementAndGet()==1?item("6","10"):item("8","10"),
                "owned","8","10");
        Assert.assertEquals(calls.get(),2);Assert.assertEquals(result.stock().get("currentBalance"),"8");
    }
    @Test public void settledStockNeedsOnlyOneReadAndPersistentMismatchStillFails(){
        var driver=new PurchaseFixtureApiStub().driver();var calls=new AtomicInteger();
        CostStockCheckpoint.await(driver,()->{calls.incrementAndGet();return item("8","10");},"owned","8","10");
        Assert.assertEquals(calls.get(),1);
        var failure=Assert.expectThrows(AssertionError.class,()->CostStockCheckpoint.await(driver,
                ()->item("6","10"),"owned","8","10",java.time.Duration.ZERO));
        Assert.assertTrue(failure.getMessage().contains("expected 8, actual 6"));
        Assert.expectThrows(AssertionError.class,()->CostStockCheckpoint.await(driver,
                ()->item("8","12"),"owned","8","10",java.time.Duration.ZERO));
    }
    @Test public void settlementWaitNeverIgnoresMissingOrForeignWarehouse(){
        var calls=new AtomicInteger();
        Assert.expectThrows(AssertionError.class,()->CostStockCheckpoint.await(new PurchaseFixtureApiStub().driver(),
                ()->{calls.incrementAndGet();return item("8","10");},"foreign","8","10"));
        Assert.assertEquals(calls.get(),1);
    }
    private static Map<String,Object> item(String quantity,String cost){
        return Map.of("stores",List.of(Map.of("storeId","owned","currentBalance",quantity,"costPrice",cost)));
    }
    @Test public void oneFreshReadChecksQuantityAndCostWithoutAnotherRequest(){
        var calls=new AtomicInteger();
        var result=CostStockCheckpoint.readOnce(()->{Assert.assertEquals(calls.incrementAndGet(),1);return item("6.000","10.00");},"owned","6","10");
        Assert.assertEquals(calls.get(),1);Assert.assertEquals(result.stock().get("currentBalance"),"6.000");
    }
    @Test public void mismatchFailsOnFirstReadInsteadOfWaitingUntilItMatches(){
        var calls=new AtomicInteger();
        Assert.expectThrows(AssertionError.class,()->CostStockCheckpoint.readOnce(
                ()->calls.incrementAndGet()==1?item("10","10"):item("6","10"),"owned","6","10"));
        Assert.assertEquals(calls.get(),1);
        Assert.expectThrows(AssertionError.class,()->CostStockCheckpoint.readOnce(()->item("6","20"),"owned","6","10"));
    }
    @Test public void missingOrAmbiguousWarehouseCannotPass(){
        Assert.expectThrows(AssertionError.class,()->CostStockCheckpoint.readOnce(()->item("6","10"),"foreign","6","10"));
        var row=Map.of("storeId","owned","currentBalance","6","costPrice","10");
        Assert.expectThrows(AssertionError.class,()->CostStockCheckpoint.readOnce(
                ()->Map.of("stores",List.of(row,row)),"owned","6","10"));
    }
}
