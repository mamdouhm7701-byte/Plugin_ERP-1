package CostCalculationV2;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import static CostCalculationV2.CostOracle.*;

public final class CostOracleTest {
    @Test public void negativeSaleAndPartialReturnRetainKnownDayCost(){
        for(var policy:Policy.values()) {
            var steps=replay(policy,List.of(move("in",1,Kind.RECEIPT,"2","10"),
                    move("sale",2,Kind.ISSUE,"5",null),move("return",3,Kind.RETURN,"2",null)));
            equal(steps.get(1).transactionCost(),"10");equal(steps.get(1).after().quantity(),"-3");
            equal(steps.get(2).transactionCost(),"10");equal(steps.get(2).after().quantity(),"-1");
            equal(steps.get(2).after().unitCost(),"10");
            Assert.expectThrows(IllegalArgumentException.class,()->replay(policy,List.of(move("in",1,Kind.RECEIPT,"2","10"),
                    move("sale",2,Kind.ISSUE,"5",null),move("cover",3,Kind.RECEIPT,"10","20"))));
        }
    }
    @Test public void additionalCostsUseLineValueRatherThanQuantity(){
        var equalValues=allocateAdditionalCosts(List.of(n("100"),n("100")),n("20"));
        equal(equalValues.get(0),"10");equal(equalValues.get(1),"10");
        equal(n("100").add(equalValues.get(0)).divide(n("10")),"11");
        equal(n("100").add(equalValues.get(1)).divide(n("5")),"22");
        var different=allocateAdditionalCosts(List.of(n("100"),n("200"),n("0")),n("30"));
        equal(different.get(0),"10");equal(different.get(1),"20");equal(different.get(2),"0");
        Assert.expectThrows(IllegalArgumentException.class,()->allocateAdditionalCosts(List.of(n("0")),n("20")));
    }
    private static BigDecimal n(String value) { return new BigDecimal(value); }
    private static Movement move(String id, int day, Kind kind, String quantity, String price) {
        return new Movement(id, LocalDate.of(2026, 11, day), day, kind, n(quantity),
                price == null ? null : n(price));
    }
    private static void equal(BigDecimal actual, String expected) {
        Assert.assertEquals(actual.compareTo(n(expected)), 0, "Actual value " + actual + ", expected " + expected);
    }
    @Test public void backdatedDocumentAndDateEditsCannotReorderCreationHistory(){
        for(var policy:Policy.values()){
            var first=new Movement("first",LocalDate.of(2026,11,5),1,Kind.RECEIPT,n("10"),n("10"));
            var second=new Movement("second",LocalDate.of(2026,11,7),2,Kind.RECEIPT,n("10"),n("30"));
            var sale=new Movement("sale",LocalDate.of(2026,11,6),3,Kind.ISSUE,n("4"),null);
            var steps=replay(policy,List.of(sale,second,first));
            equal(steps.getLast().transactionCost(),policy==Policy.AVERAGE?"20":"30");
            equal(steps.getLast().after().quantity(),"16");
            var changedDate=new Movement("second",LocalDate.of(2026,11,9),2,Kind.RECEIPT,n("10"),n("30"));
            Assert.assertEquals(replay(policy,List.of(first,changedDate,sale)).getLast().after(),steps.getLast().after());
            var backdatedIncoming=new Movement("late-created",LocalDate.of(2026,11,1),4,Kind.RECEIPT,n("4"),n("10"));
            var appended=replay(policy,List.of(backdatedIncoming,sale,second,first));
            equal(appended.get(2).transactionCost(),policy==Policy.AVERAGE?"20":"30");
            equal(appended.getLast().after().unitCost(),policy==Policy.AVERAGE?"18":"10");
            Assert.expectThrows(IllegalArgumentException.class,()->replay(policy,List.of(first,
                    new Movement("ambiguous",LocalDate.of(2026,11,8),1,Kind.ISSUE,n("1"),null))));
        }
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
    @Test public void savedReturnDateChangeCannotRepriceOriginalSaleOrReorderReturn(){
        for(var policy:Policy.values()){
            var steps=replay(policy,List.of(move("first",1,Kind.RECEIPT,"10","10"),
                    move("sale",2,Kind.ISSUE,"4",null),move("second",3,Kind.RECEIPT,"10","30"),
                    new Movement("returned",LocalDate.of(2026,11,2),4,Kind.RETURN,n("1"),null)));
            equal(steps.get(1).transactionCost(),"10");
            equal(steps.getLast().transactionCost(),policy==Policy.LAST_PRICE?"30":"22.5");
            equal(steps.getLast().after().quantity(),"17");
            equal(steps.getLast().after().unitCost(),policy==Policy.LAST_PRICE?"30":"22.5");
        }
    }
}
