package Invoice;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import TestSupport.ConcreteReservationReportAssertions;
import java.util.*;
import org.openqa.selenium.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class ConcreteReservationReviewTest extends ConcreteReservationReportTest {
    @Test(description = "ERP-1771")
    public void onlyFirstReservationShowsConsumptionForSameCustomer() {
        TestSupport.ConcreteReviewScope.require(driver);
        var first = saveOwnedReservation("partial", "2");
        var firstItem = item;
        var party = customer;
        saveOwnedPartialDelivery(first);
        var second = saveOwnedReservation("untouched", "3");
        Assert.assertEquals(customer.id(), party.id());
        Assert.assertNotEquals(item.id(), firstItem.id());
        Assert.assertNotEquals(first.id(), second.id());
        preview(
                "استعراض تفصيلي",
                cells -> {
                    Assert.assertTrue(cells.stream().anyMatch(c -> c.text().equals(party.name())));
                    ConcreteReservationReportAssertions.verifyPair(
                            cells, firstItem.name(), item.name());
                });
        sameNumber(data.balance(firstItem, 1), "999");
        sameNumber(data.balance(item, 1), "1000");
    }
}
