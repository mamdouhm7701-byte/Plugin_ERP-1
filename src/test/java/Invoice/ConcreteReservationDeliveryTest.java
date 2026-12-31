package Invoice;

import static Invoice.ConcreteReservationFilterChecks.*;

import Invoice.ConcreteReservationFilterChecks.Booking;
import Plugin_ERP.System_Modules.Login.Coverage.ConcreteReviewPage;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.Util.AppDatePicker;
import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;
import TestSupport.BasicDataFixtures;
import TestSupport.ConcreteReviewScope;
import TestSupport.ReportTableAssertions;
import java.time.LocalDate;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

/** Azure 8630. Keep the new report distinct from the reservation value/progress reports. */
public final class ConcreteReservationDeliveryTest extends ConcreteOwnedReportScenario {
    private BasicDataFixtures references;
    private BasicDataFixtures.Record cement, project, secondProject;
    private ConcreteReviewPage ui;
    private LocalDate delivery, expiry, bookingDate;
    private boolean fromCard;

    @BeforeMethod(alwaysRun = true)
    public void prepareBooking() {
        ConcreteReviewScope.require(driver);
        ui = new ConcreteReviewPage(driver);
        delivery = LocalDate.now().plusDays(1);
        expiry = null;
        bookingDate = null;
        project = null;
        secondProject = null;
        cement = null;
        fromCard = false;
    }

    private void references(boolean useCard) {
        if (references == null) references = new BasicDataFixtures(driver);
        references.beginScenario();
        cement = references.fixture("cement", "CementTypes", Map.of());
        fromCard = useCard;
    }

    @Override
    @AfterClass(alwaysRun = true)
    public void retrySalesCleanup() {
        super.retrySalesCleanup();
        if (references != null) references.close();
    }

    @Override
    protected void configureReservationItem(Map<String, Object> values) {
        if (fromCard) values.put("cementTypeId", cement.id());
    }

    @Override
    protected void prepareReservationReferences() {
        if (project == null || project.equals(secondProject)) return;
        var linked = data.read(customer);
        Assert.assertEquals(linked.get("id"), customer.id());
        Assert.assertEquals(linked.get("arabicName"), customer.name());
        var projects = secondProject == null ? List.of(project) : List.of(project, secondProject);
        linked.put(
                "projects",
                projects.stream()
                        .map(
                                p ->
                                        Map.of(
                                                "projectId",
                                                p.id(),
                                                "arabicName",
                                                p.name(),
                                                "englishName",
                                                p.name()))
                        .toList());
        data.call("update", "Customers", linked);
    }

    @Override
    protected void selectReservationReferences() {
        if (project != null) page.slChoose("المشروع", project.name());
        var dates = new AppDatePicker(driver);
        if (bookingDate != null) {
            Assert.assertTrue(
                    dates.selectField("التاريخ", bookingDate.toString()),
                    "The owned test branch must allow editing transaction dates");
        }
        if (expiry != null) {
            Assert.assertTrue(
                    dates.selectField("تاريخ الانتهاء", expiry.toString()), "Missing expiry date");
        }
        Assert.assertTrue(
                dates.selectField("تاريخ التسليم", delivery.toString()), "Missing delivery date");
        if (expiry != null) {
            Assert.assertEquals(dates.fieldValue("تاريخ الانتهاء"), expiry.toString());
        }
    }

    @Override
    protected void configureReservationLine() {
        page.slSettled();
        Object cardType = data.read(item).get("cementTypeId");
        if (fromCard) {
            Assert.assertEquals(cardType, cement.id(), "Item card");
            Assert.assertEquals(ui.cement(item.name()), cement.name(), "Type from item card");
        } else {
            Assert.assertTrue(cardType == null || "0".equals(cardType.toString()));
            ui.selectCement(item.name(), cement.name());
        }
    }

    private SalesTestData.Record book(String key) {
        var reservation = saveOwnedReservation(key, "5");
        var saved = data.read(reservation);
        Assert.assertEquals(
                firstLine(saved).get("cementTypeId"), cement.id(), "Stored cement type");
        if (project != null) Assert.assertEquals(saved.get("projectId"), project.id());
        if (bookingDate != null) Assert.assertEquals(day(saved, "transactionDate"), bookingDate);
        Assert.assertEquals(day(saved, "deliveryDate"), delivery, "Planned delivery date");
        Assert.assertNotEquals(day(saved, "transactionDate"), delivery);
        sameNumber(data.balance(item, 1), "1000");
        return reservation;
    }

    @Test(description = "CR-8630-01")
    public void reservationKeepsDeliveryAndExpiryDatesIndependent() {
        references(true);
        expiry = delivery.plusDays(1);
        var saved = data.read(book("dates"));
        Assert.assertEquals(day(saved, "expiryDate"), expiry, "Reservation expiry date");
        Assert.assertNotEquals(day(saved, "transactionDate"), expiry);
    }

    @Test(description = "CR-8630-02")
    public void unassignedItemAcceptsSelectedCement() {
        references(false);
        book("chosen");
    }

    @Test(description = "CR-8630-03")
    public void reservationPreservesItemCardCement() {
        references(true);
        book("assigned");
    }

    @Test(description = "CR-8630-04")
    public void datedReservationLinksPartialDelivery() {
        references(true);
        var reservation = book("linked");
        saveOwnedDelivery(reservation, "2");
        var saved = data.read(capture().getLast());
        Assert.assertEquals(saved.get("dealerId"), customer.id());
        Assert.assertEquals(day(data.read(reservation), "deliveryDate"), delivery);
        sameNumber(data.balance(item, 1), "998");
    }

    @Test(description = "CR-8630-05")
    public void reportMatchesPartialDeliveryWithAllFilters() {
        references(true);
        project = references.fixture("project", "Projects", Map.of());
        var reservation = book("partial");
        saveOwnedDelivery(reservation, "2");
        var saved = data.read(reservation);
        var code = saved.get("code").toString();
        var booked = day(saved, "transactionDate");
        try (var report = openReport()) {
            report.code(code);
            report.choose("العميل", customer.name());
            report.choose("المشروع", project.name());
            var dates = new AppDatePicker(driver);
            dates.selectNamedRange("تاريخ الحجز", booked, booked);
            dates.selectNamedRange("تاريخ التسليم", delivery, delivery);
            var cells = preview(report);
            var filters = (Map<?, ?>) report.requestedFilters().get("filters");
            Assert.assertEquals(String.valueOf(filters.get("code")), code);
            Assert.assertEquals(String.valueOf(filters.get("dealerId")), customer.id().toString());
            Assert.assertEquals(String.valueOf(filters.get("projectId")), project.id().toString());
            for (var bound : List.of("FromDate", "ToDate")) {
                Assert.assertEquals(day(filters, "reservation" + bound), booked);
                Assert.assertEquals(day(filters, "delivery" + bound), delivery);
            }
            verifyRow(cells, booking(saved, 2));
        }
        sameNumber(data.balance(item, 1), "998");
    }

    @Test(description = "CR-8630-06")
    public void deliveryRangeExcludesSiblingReservation() {
        references(true);
        var other = book("outside");
        var excluded = item;
        var party = customer;
        delivery = delivery.plusDays(1);
        var selected = book("inside");
        Assert.assertEquals(customer.id(), party.id());
        Assert.assertNotEquals(other.id(), selected.id());
        var saved = data.read(selected);
        try (var report = openReport()) {
            report.choose("العميل", customer.name());
            new AppDatePicker(driver).selectNamedRange("تاريخ التسليم", delivery, delivery);
            var cells = preview(report);
            ReportTableAssertions.excludes(cells, excluded.name());
            verifyRow(cells, booking(saved, 0));
        }
    }

    @Test(description = "CR-8630-07")
    public void fullDeliveryAppearsOnceUnderReservationNumber() {
        references(true);
        var reservation = book("complete");
        saveOwnedDelivery(reservation, "5");
        var saved = data.read(reservation);
        try (var report = openReport()) {
            report.code(saved.get("code").toString());
            var cells = preview(report);
            verifyRow(cells, booking(saved, 5));
        }
        sameNumber(data.balance(item, 1), "995");
    }

    private Booking booking(Map<String, Object> saved, int quantity) {
        return new Booking(
                saved,
                item.name(),
                customer.name(),
                project == null ? null : project.name(),
                quantity);
    }

    private Booking sample(String key, int quantity) {
        var reservation = book(key);
        if (quantity > 0) saveOwnedDelivery(reservation, Integer.toString(quantity));
        return booking(data.read(reservation), quantity);
    }

    @Test(description = "CR-8630-08")
    public void customerFilterSwitchesAndClearsWithoutOtherFilters() {
        references(true);
        var first = sample("dealer-a", 0);
        data.beginScenario();
        var second = sample("dealer-b", 0);
        Assert.assertNotEquals(first.saved().get("dealerId"), second.saved().get("dealerId"));
        Assert.assertEquals(first.booked(), second.booked());
        try (var report = openReport()) {
            review(report, Map.of(), first, second, true);
            report.choose("العميل", first.dealer());
            review(report, Map.of("dealerId", first.saved().get("dealerId")), first, second, false);
            report.choose("العميل", second.dealer());
            review(
                    report,
                    Map.of("dealerId", second.saved().get("dealerId")),
                    second,
                    first,
                    false);
            report.clearChoice("العميل");
            review(report, Map.of(), first, second, true);
        }
    }

    @Test(description = "CR-8630-09")
    public void projectFilterIsolatesBookingsForTheSameCustomer() {
        references(true);
        project = references.fixture("project-a", "Projects", Map.of());
        secondProject = references.fixture("project-b", "Projects", Map.of());
        Assert.assertNotEquals(project.id(), secondProject.id());
        var first = sample("project-a", 2);
        project = secondProject;
        var second = sample("project-b", 0);
        var dealer = first.saved().get("dealerId");
        Assert.assertEquals(second.saved().get("dealerId"), dealer);
        Assert.assertEquals(first.booked(), second.booked());
        try (var report = openReport()) {
            report.choose("العميل", first.dealer());
            review(report, Map.of("dealerId", dealer), first, second, true);
            report.choose("المشروع", first.projectName());
            review(
                    report,
                    Map.of("dealerId", dealer, "projectId", first.saved().get("projectId")),
                    first,
                    second,
                    false);
            report.choose("المشروع", second.projectName());
            review(
                    report,
                    Map.of("dealerId", dealer, "projectId", second.saved().get("projectId")),
                    second,
                    first,
                    false);
            report.clearChoice("العميل");
            review(
                    report,
                    Map.of("projectId", second.saved().get("projectId")),
                    second,
                    first,
                    false);
        }
    }

    @Test(description = "CR-8630-10")
    public void reservationPeriodIsIndependentOfSharedDeliveryDay() {
        references(true);
        delivery = delivery.plusDays(1);
        var first = sample("period-a", 0);
        var day = first.booked();
        bookingDate = day.getDayOfMonth() == 1 ? day.plusDays(1) : day.minusDays(1);
        var second = sample("period-b", 0);
        Assert.assertEquals(first.saved().get("dealerId"), second.saved().get("dealerId"));
        var dates = new AppDatePicker(driver);
        var booked = Map.of("reservationFromDate", day, "reservationToDate", day);
        var delivered = Map.of("deliveryFromDate", delivery, "deliveryToDate", delivery);
        try (var report = openReport()) {
            dates.selectNamedRange("تاريخ الحجز", day, day);
            review(report, booked, first, second, false);
            dates.selectNamedRange("تاريخ التسليم", delivery, delivery);
            var combined = new LinkedHashMap<>(booked);
            combined.putAll(delivered);
            review(report, combined, first, second, false);
        }
        // The deployed range picker has no clear action. Reopen for a delivery-only query.
        try (var report = openReport()) {
            dates.selectNamedRange("تاريخ التسليم", delivery, delivery);
            review(report, delivered, first, second, true);
        }
    }

    @Test(description = "CR-8630-11")
    public void missingReservationNumberClearsPreviousRowsAndRestoresMatch() {
        references(true);
        var reservation = book("code-match");
        var known = booking(data.read(reservation), 0);
        try (var report = openReport()) {
            var baseline = read(report, Map.of());
            verifyRow(baseline, known);
            var unused = unusedCode(baseline);
            report.code(known.code());
            verifyRow(read(report, Map.of("code", known.code())), known);
            report.code(unused);
            var empty = read(report, Map.of("code", unused));
            noBookings(empty, known.itemName());
            report.code(known.code());
            verifyRow(read(report, Map.of("code", known.code())), known);
        }
        var after = data.read(reservation);
        for (var key : List.of("id", "code", "dealerId", "transactionDate", "deliveryDate", "net"))
            Assert.assertEquals(after.get(key), known.saved().get(key), key);
        Assert.assertEquals(firstLine(after).get("itemId"), item.id());
        sameNumber(firstLine(after).get("quantity"), "5");
        sameNumber(data.balance(item, 1), "1000");
    }

    private ReportCataloguePage openReport() {
        var report = new ReportCataloguePage(driver);
        report.open(
                "concrete-reports",
                "تقارير الخرسانة",
                "تقرير حجوزات الخرسانة",
                "concreteReservationsReport");
        return report;
    }

    private List<Cell> preview(ReportCataloguePage report) {
        report.show("استعراض");
        Assert.assertEquals(
                report.requestedFilters().get("reportName"), "ConcreteReservationsReport-ar");
        Assert.assertTrue(report.renderingErrors().isEmpty(), "Report viewer error");
        return report.cells();
    }
}
