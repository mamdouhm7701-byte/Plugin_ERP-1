package Invoice;

import org.testng.Assert;
import org.testng.annotations.Test;

public final class ConcreteReturnReviewTest extends LinkedSalesReturnTest {
    @Test(description = "ERP-1758")
    public void abandoningOneUnitReturnLeavesAllThreeSourceUnits() {
        TestSupport.ConcreteReviewScope.require(driver);
        linked();
        page.slQuantity(item.name(), "1");
        page.slWaitNet(salesNet("100"));
        sameNumber(firstLine(page.slDocument()).get("quantity"), "1");
        TestSupport.DecimalAmountAssertions.amount(
                page.slLineValues(item.name()).get("الاجمالى"), "100");
        page.slOpen("invoice-list");
        page.slAwaitSession();
        var original = data.read(source);
        Assert.assertEquals(firstLine(original).get("itemId"), item.id());
        sameNumber(firstLine(original).get("quantity"), "3");
        sameNumber(data.balance(item, 1), initialBalances.get(1).toPlainString());
    }
}
