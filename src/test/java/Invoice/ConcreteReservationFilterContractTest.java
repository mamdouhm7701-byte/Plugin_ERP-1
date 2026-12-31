package Invoice;

import static Invoice.ConcreteReservationFilterChecks.*;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;
import java.time.LocalDate;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Offline checks of the comparisons used by CR-8630-08 through CR-8630-11. */
public final class ConcreteReservationFilterContractTest {
    private static Map<String, Object> emptyFilters() {
        var values = new LinkedHashMap<String, Object>();
        for (var key :
                List.of(
                        "code",
                        "dealerId",
                        "projectId",
                        "reservationFromDate",
                        "reservationToDate",
                        "deliveryFromDate",
                        "deliveryToDate")) values.put(key, null);
        return values;
    }

    @Test
    public void rejectsStaleCustomerAndChecksProjectEvenAfterCustomerClears() {
        var sent = emptyFilters();
        sent.put("dealerId", "21");
        sent.put("projectId", "35");
        checkFilters(sent, Map.of("dealerId", 21, "projectId", 35));
        Assert.expectThrows(
                AssertionError.class, () -> checkFilters(sent, Map.of("projectId", 35)));
        sent.put("dealerId", null);
        checkFilters(sent, Map.of("projectId", 35));
        Assert.expectThrows(
                AssertionError.class, () -> checkFilters(sent, Map.of("projectId", 36)));
        sent.put("projectId", null);
        checkFilters(sent, Map.of());
    }

    @Test
    public void rejectsLeakedOrDroppedPeriodBoundaries() {
        var sent = emptyFilters();
        var day = LocalDate.of(2026, 12, 31);
        var expected = Map.of("deliveryFromDate", day, "deliveryToDate", day);
        sent.put("deliveryFromDate", day + "T00:00:00");
        sent.put("deliveryToDate", day + "T23:59:59");
        checkFilters(sent, expected);
        sent.put("reservationFromDate", day.minusDays(2).toString());
        Assert.expectThrows(AssertionError.class, () -> checkFilters(sent, expected));
        sent.put("reservationFromDate", null);
        sent.remove("deliveryToDate");
        Assert.expectThrows(AssertionError.class, () -> checkFilters(sent, expected));
    }

    @Test
    public void emptyPreviewCannotKeepAnEarlierItemOrReturnADifferentBooking() {
        var header = new Cell("الصنف", 820, 420, 100, 18, "1");
        var footer = new Cell("صفحة", 1305, 511, 28, 12, "1");
        var item = new Cell("owned-item", 820, 449, 100, 20, "1");
        noBookings(List.of(header, footer), "owned-item");
        var rows = List.of(header, item, footer);
        Assert.expectThrows(AssertionError.class, () -> noBookings(rows, "owned-item"));
        Assert.expectThrows(AssertionError.class, () -> noBookings(rows, "other-item"));
        var code = new Cell("900001", 1288, 453, 30, 10, "2");
        Assert.assertNotEquals(unusedCode(List.of(header, code)), code.text());
    }
}
