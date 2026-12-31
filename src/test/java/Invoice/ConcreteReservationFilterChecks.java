package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.Util.DocumentDates;
import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;
import Plugin_ERP.Util.ReportPageFooter;
import TestSupport.ReportTableAssertions;
import io.qameta.allure.Allure;
import java.time.LocalDate;
import java.util.*;
import org.testng.Assert;

/** Compare submitted filters and printed rows against the saved, owned reservations. */
final class ConcreteReservationFilterChecks {
    private ConcreteReservationFilterChecks() {}

    record Booking(
            Map<String, Object> saved,
            String itemName,
            String dealer,
            String projectName,
            int quantity) {
        String code() {
            return saved.get("code").toString();
        }

        LocalDate booked() {
            return day(saved, "transactionDate");
        }
    }

    static LocalDate day(Map<?, ?> values, String name) {
        var value = values.get(name);
        Assert.assertNotNull(value, "Missing " + name);
        return DocumentDates.parse(value.toString().split("[T ]")[0]);
    }

    static void checkFilters(Map<?, ?> actual, Map<String, ?> expected) {
        for (String key :
                List.of(
                        "code",
                        "dealerId",
                        "projectId",
                        "reservationFromDate",
                        "reservationToDate",
                        "deliveryFromDate",
                        "deliveryToDate")) {
            Assert.assertTrue(actual.containsKey(key), "Missing filter: " + key);
            var target = expected.get(key);
            if (target == null) Assert.assertNull(actual.get(key), "Unexpected filter: " + key);
            else if (target instanceof LocalDate date)
                Assert.assertEquals(day(actual, key), date, key);
            else
                Assert.assertEquals(
                        Objects.toString(actual.get(key), null), target.toString(), key);
        }
    }

    /** Close only the preview so the next query exercises the same filter form. */
    static List<Cell> read(ReportCataloguePage report, Map<String, ?> filters) {
        try (report) {
            report.show("استعراض");
            var request = report.requestedFilters();
            Assert.assertEquals(request.get("reportName"), "ConcreteReservationsReport-ar");
            checkFilters((Map<?, ?>) request.get("filters"), filters);
            Assert.assertTrue(report.renderingErrors().isEmpty(), "Report viewer error");
            var cells = new ArrayList<>(report.cells());
            Assert.assertTrue(
                    cells.stream().anyMatch(c -> c.text().strip().equals("تقرير حجوزات الخرسانة")),
                    "Missing report title");
            int pages =
                    ReportPageFooter.totalPages(cells)
                            .orElseThrow(() -> new AssertionError("Missing page count"));
            for (int page = 2; page <= pages; page++) {
                report.goToPage(page);
                Assert.assertTrue(report.renderingErrors().isEmpty(), "Report viewer error");
                cells.addAll(report.cells());
            }
            return cells;
        }
    }

    static String unusedCode(List<Cell> cells) {
        var values = new HashSet<String>();
        for (var cell : cells) values.add(cell.text().strip());
        for (int code = 900001; ; code++) {
            if (!values.contains(Integer.toString(code))) return Integer.toString(code);
        }
    }

    static void noBookings(List<Cell> cells, String previousItem) {
        ReportTableAssertions.excludes(cells, previousItem);
        for (Cell header : cells) {
            if (!header.text().strip().equals("الصنف")) continue;
            var bottom =
                    cells.stream()
                            .filter(
                                    c ->
                                            c.page().equals(header.page())
                                                    && c.text().strip().equals("صفحة"))
                            .mapToDouble(Cell::y)
                            .min()
                            .orElseThrow();
            Assert.assertFalse(
                    cells.stream()
                            .anyMatch(
                                    c ->
                                            c.page().equals(header.page())
                                                    && c.y() > header.y() + header.height() - 1
                                                    && c.y() < bottom
                                                    && Math.abs(c.x() - header.x()) < 3
                                                    && !c.text().isBlank()),
                    "Unexpected item in the empty report");
        }
    }

    static void review(
            ReportCataloguePage report,
            Map<String, ?> filters,
            Booking expected,
            Booking other,
            boolean both) {
        var cells = read(report, filters);
        verifyRow(cells, expected);
        if (both) verifyRow(cells, other);
        else ReportTableAssertions.excludes(cells, other.itemName());
    }

    static Cell verifyRow(List<Cell> cells, Booking expected) {
        var saved = expected.saved();
        var delivered = expected.quantity();
        var row = ReportTableAssertions.row(cells, expected.itemName(), "الصنف");
        ReportTableAssertions.text(cells, row, "رقم الحجز", saved.get("code").toString());
        ReportTableAssertions.text(cells, row, "العميل", expected.dealer());
        if (expected.projectName() != null)
            ReportTableAssertions.text(cells, row, "المشروع", expected.projectName());
        Assert.assertEquals(
                DocumentDates.parse(ReportTableAssertions.column(cells, row, "تاريخ الحجز")),
                day(saved, "transactionDate"));
        Assert.assertEquals(
                DocumentDates.parse(ReportTableAssertions.column(cells, row, "تاريخ التسليم")),
                day(saved, "deliveryDate"));
        // The two-line quantity heading extends below the top of the first item cell.
        var quantity = ReportTableAssertions.column(cells, row, "الكمية المسلمة", "الصنف");
        var status = ReportTableAssertions.column(cells, row, "الحالة");
        Allure.addAttachment(
                "Reservation delivery",
                "text/plain",
                "code=" + saved.get("code") + ", quantity=" + quantity + ", status=" + status,
                ".txt");
        SalesScenarioTest.sameNumber(quantity, Integer.toString(delivered));
        Assert.assertFalse(status.isBlank());
        if (delivered == 5) Assert.assertTrue(status.contains("تم الصرف بشكل كامل"), status);
        return row;
    }
}
