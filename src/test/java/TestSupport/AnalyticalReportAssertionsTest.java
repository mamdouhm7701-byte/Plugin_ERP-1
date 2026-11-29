package TestSupport;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;

public final class AnalyticalReportAssertionsTest {
    private List<Cell> card(String value) {
        return new ArrayList<>(
                List.of(
                        new Cell("صافي المبيعات", 100, 20, 80, 16, "page1"),
                        new Cell("NET SALES", 110, 40, 60, 14, "page1"),
                        new Cell(value, 50, 48, 130, 30, "page1"),
                        new Cell("300.00", 250, 48, 130, 30, "page1"),
                        new Cell("300.00", 50, 150, 130, 30, "page1")));
    }

    @Test
    public void readsItsOwnValueAndRejectsAMatchingAmountInAnotherCardOrLowerBand() {
        AnalyticalReportAssertions.amount(card("300.00"), "صافي المبيعات", "NET SALES", "300");
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        AnalyticalReportAssertions.amount(
                                card("240.00"), "صافي المبيعات", "NET SALES", "300"));
        var missing = card("300.00");
        missing.remove(2);
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        AnalyticalReportAssertions.amount(
                                missing, "صافي المبيعات", "NET SALES", "300"));
    }

    @Test
    public void rejectsMissingDuplicateOrUnrelatedCaptions() {
        var duplicate = card("300.00");
        duplicate.add(duplicate.get(1));
        Assert.expectThrows(
                AssertionError.class,
                () -> AnalyticalReportAssertions.metric(duplicate, "صافي المبيعات", "NET SALES"));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        AnalyticalReportAssertions.metric(
                                card("300.00"), "عنوان غير موجود", "NET SALES"));
        var wrongColumn = card("300.00");
        wrongColumn.set(1, new Cell("NET SALES", 300, 40, 60, 14, "page1"));
        Assert.expectThrows(
                AssertionError.class,
                () -> AnalyticalReportAssertions.metric(wrongColumn, "صافي المبيعات", "NET SALES"));
    }

    @Test
    public void distinguishesPercentagesFromAmounts() {
        AnalyticalReportAssertions.percentage(card("20.0%"), "صافي المبيعات", "NET SALES", "20");
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        AnalyticalReportAssertions.amount(
                                card("20.0%"), "صافي المبيعات", "NET SALES", "20"));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        AnalyticalReportAssertions.percentage(
                                card("20.0"), "صافي المبيعات", "NET SALES", "20"));
    }
}
