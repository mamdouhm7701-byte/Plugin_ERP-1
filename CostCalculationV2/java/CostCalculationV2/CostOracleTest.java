package CostCalculationV2;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import static CostCalculationV2.CostOracle.*;

public final class CostOracleTest {
    private static BigDecimal n(String value) { return new BigDecimal(value); }
    private static Movement move(String id, int day, Kind kind, String quantity, String price) {
        return new Movement(id, LocalDate.of(2026, 11, day), 1, kind, n(quantity),
                price == null ? null : n(price));
    }
    private static void equal(BigDecimal actual, String expected) {
        Assert.assertEquals(actual.compareTo(n(expected)), 0, "Actual value " + actual + ", expected " + expected);
    }
    @DataProvider
    public Object[][] policies() {
        return new Object[][] {{Policy.AVERAGE, "15", "20", "10"}, {Policy.LAST_PRICE, "20", "30", "10"}};
    }
    @Test(dataProvider="policies")
    public void historicalEditAndDelete(Policy policy, String original, String edited, String removed) {
        var opening = move("R1", 1, Kind.RECEIPT, "10", "10");
        var middle = move("R2", 2, Kind.RECEIPT, "10", "20");
        var sale = move("S1", 3, Kind.ISSUE, "4", null);
        var returned = move("RT", 4, Kind.RETURN, "2", null);
        var originalSteps = replay(policy, List.of(returned, middle, sale, opening));
        equal(originalSteps.get(2).transactionCost(), original);
        Assert.assertFalse(originalSteps.get(2).inCostHistory());
        equal(originalSteps.get(3).after().quantity(), "18");
        equal(originalSteps.get(3).transactionCost(), original);
        Assert.assertTrue(originalSteps.get(3).inCostHistory());
        var revised = replay(policy, List.of(opening, move("R2", 2, Kind.RECEIPT, "10", "30"), sale, returned));
        equal(revised.get(2).transactionCost(), edited);
        equal(revised.get(3).after().unitCost(), edited);
        var deleted = replay(policy, List.of(opening, sale, returned));
        equal(deleted.get(1).transactionCost(), removed);
        equal(deleted.get(2).after().valuation(), "80");
    }
    @Test
    public void acceptedTransferConservesValueAtSourceCost() {
        var source = replay(Policy.AVERAGE, List.of(move("R",1,Kind.RECEIPT,"5","12"),
                move("OUT",2,Kind.ISSUE,"3",null))).getLast();
        var destination = replay(Policy.AVERAGE, List.of(move("DR",1,Kind.RECEIPT,"3","8"),
                move("IN",2,Kind.RECEIPT,"3",source.transactionCost().toPlainString()))).getLast();
        equal(destination.after().unitCost(), "10");
        equal(source.after().valuation().add(destination.after().valuation()), "84");
        equal(source.after().quantity().add(destination.after().quantity()), "8");
    }
    @Test
    public void bomUsesComponentQuantitiesAndYield() {
        equal(manufacturingUnitCost(List.of(new Component(n("2"),n("12")),
                       new Component(n("1.5"),n("4"))), n("3")), "10");
    }
    @Test
    public void negativeSaleRetainsLastKnownUnitCost() {
        var result = replay(Policy.AVERAGE,List.of(move("R",1,Kind.RECEIPT,"1","7.25"),
                move("S",2,Kind.ISSUE,"2.5",null))).getLast();
        equal(result.transactionCost(),"7.25");
        equal(result.after().quantity(),"-1.5");
    }
    @Test
    public void ambiguousHistoryIsRejected() {
        var receipt = move("R",1,Kind.RECEIPT,"1","1");
        Assert.expectThrows(IllegalArgumentException.class, () -> replay(Policy.AVERAGE, List.of(receipt,receipt)));
        Assert.expectThrows(IllegalArgumentException.class, () -> replay(Policy.AVERAGE,
                List.of(receipt, move("S",1,Kind.ISSUE,"1",null))));
        Assert.expectThrows(ArithmeticException.class, () -> replay(Policy.AVERAGE,
                List.of(receipt, move("R2",2,Kind.RECEIPT,"2","2"))));
    }

    @DataProvider
    public Object[][] purchaseTaxes() {
        return new Object[][] {{"NetBased", "100", "100"}, {"ItemBased", "100", "100"},
                {"PriceIncluded", "100", "86.96"}, {"PriceIncluded", "11.50", "10.00"}};
    }

    @Test(dataProvider = "purchaseTaxes")
    public void purchaseTaxCostMatchesConfirmedExamples(String policy, String price, String cost) {
        equal(purchaseUnitCost(policy, n(price), n("15")), cost);
    }

    @DataProvider
    public Object[][] openingBaselines() {
        return new Object[][] {
            {Policy.AVERAGE, "10", "13.333333", "400", "1600"},
            {Policy.LAST_PRICE, "10", "20", "600", "2400"},
            {Policy.AVERAGE, "15", "16.666667", "500", "2000"},
            {Policy.LAST_PRICE, "15", "20", "600", "2400"}};
    }

    @Test(dataProvider = "openingBaselines", groups = {"cost-v2", "Opening Balance & Cost Initialization"})
    public void openingReferenceRetainsPrecisionUntilFinalTotals(Policy policy, String openingCost,
            String average, String cogs, String value) {
        var result = openingReference(policy, n("100"), n(openingCost), n("50"), n("20"), n("30"));
        equal(result.quantity(), "120");
        equal(result.displayedUnitCost(), average);
        equal(result.saleCost(), cogs);
        equal(result.inventoryValue(), value);
        var beforeSale = openingReference(policy, n("100"), n(openingCost), n("50"), n("20"), n("0"));
        equal(beforeSale.quantity(), "150");
        equal(beforeSale.saleCost(), "0");
    }
}
