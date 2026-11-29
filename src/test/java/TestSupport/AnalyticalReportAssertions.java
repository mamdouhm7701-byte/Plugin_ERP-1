package TestSupport;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;

import org.testng.Assert;

import java.util.List;

/**
 * Reads bilingual KPI cards by their own caption and value band, never by a matching number
 * elsewhere.
 */
public final class AnalyticalReportAssertions {
    private AnalyticalReportAssertions() {}

    public static String metric(List<Cell> cells, String title, String caption) {
        var titles = cells.stream().filter(c -> c.text().strip().equals(title)).toList();
        var captions = cells.stream().filter(c -> c.text().strip().equals(caption)).toList();
        Assert.assertEquals(
                titles.size(), 1, "Analytical metric title is missing or ambiguous: " + title);
        Assert.assertEquals(
                captions.size(),
                1,
                "Analytical metric caption is missing or ambiguous: " + caption);
        var heading = titles.getFirst();
        var anchor = captions.getFirst();
        Assert.assertEquals(anchor.page(), heading.page());
        Assert.assertTrue(
                anchor.y() >= heading.y()
                        && anchor.y() - heading.y()
                                < 3 * Math.max(anchor.height(), heading.height()),
                "Analytical metric captions do not belong to the same card");
        Assert.assertTrue(
                anchor.x() < heading.x() + heading.width()
                        && anchor.x() + anchor.width() > heading.x(),
                "Analytical captions have different columns");
        double center = anchor.x() + anchor.width() / 2;
        var values =
                cells.stream()
                        .filter(c -> c.page().equals(anchor.page()))
                        .filter(c -> c.text().strip().matches("[+-]?\\d+(?:[,.]\\d+)*(?:%)?"))
                        .filter(c -> c.x() <= center && c.x() + c.width() >= center)
                        .filter(
                                c ->
                                        c.y() >= anchor.y() - anchor.height() / 2
                                                && c.y() < anchor.y() + 2 * anchor.height())
                        .toList();
        Assert.assertEquals(
                values.size(), 1, "Analytical metric value is missing or ambiguous: " + title);
        return values.getFirst().text().strip();
    }

    public static void amount(List<Cell> cells, String title, String caption, String expected) {
        String actual = metric(cells, title, caption);
        Assert.assertFalse(actual.endsWith("%"), "An amount must not be a percentage: " + title);
        DecimalAmountAssertions.amount(actual, expected);
    }

    public static void percentage(List<Cell> cells, String title, String caption, String expected) {
        String actual = metric(cells, title, caption);
        Assert.assertTrue(actual.endsWith("%"), "A percentage requires its percent sign: " + title);
        DecimalAmountAssertions.amount(actual.substring(0, actual.length() - 1), expected);
    }
}
