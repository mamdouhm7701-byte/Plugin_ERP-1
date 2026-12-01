package CostCalculationV2;

import java.math.BigDecimal;
import org.testng.Assert;
import org.testng.annotations.*;

/** Independent vectors from the user-confirmed initialization and branch-precision rules. */
public final class OpeningInitializationOracleTest {
    @DataProvider public Object[][] initializationVectors() {
        return new Object[][] {
            {"0","10",2,"10.00","0.00"},
            {"100","10.123456",2,"10.12","1012.00"},
            {"100","10.123456",4,"10.1235","1012.3500"},
            {"100","10.123456",0,"10","1000"},
            {"100","0",2,"0.00","0.00"},
            {"1","10.125",2,"10.13","10.13"}
        };
    }
    @Test(dataProvider="initializationVectors")
    public void approvedManualInitialization(String quantity,String cost,int digits,String unit,String value) {
        var expected=CostOracle.openingInitialization(new BigDecimal(quantity),new BigDecimal(cost),digits);
        Assert.assertEquals(expected.quantity().compareTo(new BigDecimal(quantity)),0);
        Assert.assertEquals(expected.unitCost().compareTo(new BigDecimal(unit)),0);
        Assert.assertEquals(expected.inventoryValue().compareTo(new BigDecimal(value)),0);
    }
    @Test public void forbiddenQuantityAndInvalidPrecisionAreRejected() {
        Assert.expectThrows(IllegalArgumentException.class,() -> CostOracle.openingInitialization(new BigDecimal("-1"),BigDecimal.TEN,2));
        Assert.expectThrows(IllegalArgumentException.class,() -> CostOracle.openingInitialization(BigDecimal.ONE,BigDecimal.TEN,-1));
    }
}
