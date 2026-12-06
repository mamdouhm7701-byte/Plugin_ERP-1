package CostCalculationV2;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.Test;
import static CostCalculationV2.CostIntegrityOracle.*;

/** Independent fixture vectors and adversarial traces; offline tests are not live-case coverage claims. */
public final class CostIntegrityOracleTest {
    private static BigDecimal n(String value){return new BigDecimal(value);}
    private static Stock stock(String quantity,String cost){return new Stock(n(quantity),n(cost));}
    private static Purchase purchase(String id,String time,String price){return new Purchase(id,Instant.parse(time),n("10"),n(price));}
    private static final Purchase A=purchase("a","2026-12-01T10:00:00Z","10");
    private static final Purchase B=purchase("b","2026-12-01T10:00:01Z","30");
    @Test public void responseLossRequiresDefinitiveReconciliationWithoutDuplicateCreates(){
        interruptedCreate(true,List.of(),stock("0","10"));interruptedCreate(true,List.of(A),stock("10","10"));
        Assert.expectThrows(IllegalStateException.class,()->interruptedCreate(false,List.of(),stock("0","0")));
        Assert.expectThrows(AssertionError.class,()->interruptedCreate(true,List.of(A,A),stock("20","10")));
        Assert.expectThrows(AssertionError.class,()->interruptedCreate(true,List.of(A),stock("0","10")));
        Assert.expectThrows(AssertionError.class,()->interruptedCreate(true,List.of(),stock("10","10")));
    }
    @Test public void responseOrderCannotChooseLastPriceOrLoseOnePurchase(){
        concurrentPurchases(CostOracle.Policy.LAST_PRICE,List.of(B,A),stock("20","30"));
        concurrentPurchases(CostOracle.Policy.AVERAGE,List.of(B,A),stock("20","20"));
        var laterA=purchase("a","2026-12-01T10:00:02Z","10");
        concurrentPurchases(CostOracle.Policy.LAST_PRICE,List.of(laterA,B),stock("20","10"));
        Assert.expectThrows(AssertionError.class,()->concurrentPurchases(CostOracle.Policy.LAST_PRICE,List.of(B,A),stock("20","10")));
        Assert.expectThrows(AssertionError.class,()->concurrentPurchases(CostOracle.Policy.AVERAGE,List.of(B,A),stock("10","20")));
        Assert.expectThrows(IllegalStateException.class,()->concurrentPurchases(CostOracle.Policy.LAST_PRICE,
                List.of(A,purchase("b","2026-12-01T10:00:00Z","30")),stock("20","30")));
    }
    @Test public void negativePreventionMustHoldAcrossBothCommittedSaleResults(){
        concurrentSales(true,1,1,n("4"),n("40"),stock("1","10"));
        Assert.expectThrows(AssertionError.class,()->concurrentSales(true,2,0,n("8"),n("80"),stock("-3","10")));
        Assert.expectThrows(AssertionError.class,()->concurrentSales(true,1,1,n("4"),n("40"),stock("-3","10")));
        Assert.expectThrows(IllegalStateException.class,()->concurrentSales(false,1,1,n("4"),n("40"),stock("1","10")));
    }
    @Test public void deleteEditCannotLeaveAnOrphanOrResurrectTheSource(){
        editVersusDelete(true,true,false,null,stock("0","20"));
        editVersusDelete(false,true,false,null,stock("0","10"));
        editVersusDelete(true,false,true,n("20"),stock("10","20"));
        editVersusDelete(false,false,true,n("10"),stock("10","10"));
        Assert.expectThrows(AssertionError.class,()->editVersusDelete(true,true,true,n("20"),stock("10","20")));
        Assert.expectThrows(AssertionError.class,()->editVersusDelete(false,true,false,null,stock("10","10")));
        Assert.expectThrows(AssertionError.class,()->editVersusDelete(true,false,true,n("10"),stock("10","20")));
    }
    @Test public void consumedQuantityIsTotalTwelveNotCoefficientThreeOrDoubleConsumption(){
        consumedLine(stock("88","10"),stock("4","30"),n("12"),n("120"));
        Assert.expectThrows(AssertionError.class,()->consumedLine(stock("97","10"),stock("4","7.5"),n("3"),n("30")));
        Assert.expectThrows(AssertionError.class,()->consumedLine(stock("80","10"),stock("4","30"),n("12"),n("120")));
    }
}
