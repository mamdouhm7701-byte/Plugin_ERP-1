package Invoice;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.System_Modules.Login.Coverage.ConcreteDashboardPage;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Util.DisplayedTableRow;
import TestSupport.ConcreteOperationalReportAssertions;
import TestSupport.ConcreteOperationalReportAssertions.Expected;
import TestSupport.ConcreteOperationalReportAssertions.Kind;
import TestSupport.ReportTableAssertions;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.openqa.selenium.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class ConcreteOperationsReviewTest extends ConcreteOperationalReportTest {
    private Expected issue(String key, int quantity) {
        String q = Integer.toString(quantity);
        var reservation = saveOwnedReservation(key, q);
        saveOwnedDelivery(reservation, q);
        var saved = data.read(capture().getLast());
        Assert.assertEquals(saved.get("mixerDriverId"), mixer.id());
        Assert.assertEquals(saved.get("projectId"), project.id());
        Assert.assertEquals(saved.get("carId"), car.id());
        return new Expected(
                item.name(),
                customer.name(),
                project.name(),
                car.name(),
                mixer.name(),
                saved.get("code").toString(),
                BigDecimal.valueOf(quantity),
                BigDecimal.ONE);
    }

    @Test(description = "ERP-1767")
    public void twoPermitsContributeFiveMetersToOneDriverToday() {
        startReferences();
        driverPair("daily");
        var dashboard = new ConcreteDashboardPage(driver);
        dashboard.open();
        var before = dashboard.todaysProduction();
        var a = issue("daily-a", 2);
        var b = issue("daily-b", 3);
        Assert.assertNotEquals(a.deliveryCode(), b.deliveryCode());
        dashboard.open();
        sameNumber(dashboard.todaysProduction(), before.add(BigDecimal.valueOf(5)).toPlainString());
        String today = LocalDate.now().toString();
        dashboard.setDriverRange(today, today);
        var row = dashboard.driver(mixer.name());
        Assert.assertNotNull(row);
        sameNumber(row.get("totalQuantity"), "5");
        sameNumber(row.get("totalCount"), "2");
    }

    @Test(description = "ERP-1769")
    public void eachDriverOwnsOnlyTheirDeliveredMeters() {
        startReferences();
        driverPair("first");
        var a = issue("first-driver", 2);
        driverPair("second");
        var b = issue("second-driver", 4);
        Assert.assertNotEquals(a.driver(), b.driver());
        preview(
                Kind.DRIVERS,
                cells -> {
                    ConcreteOperationalReportAssertions.verify(Kind.DRIVERS, cells, a);
                    ConcreteOperationalReportAssertions.verify(Kind.DRIVERS, cells, b);
                });
    }

    @Test(description = "ERP-1770")
    public void projectTotalsMatchBothDetailsAndExcludeSiblingProject() {
        startReferences();
        driverPair("projects");
        var a = issue("meters-three", 3);
        var b = issue("meters-four", 4);
        project = masters.fixture("other-project", "Projects", Map.of());
        var other = issue("meters-one", 1);
        Assert.assertEquals(other.customer(), a.customer());
        Assert.assertNotEquals(other.project(), a.project());
        var expected = List.of(a, b, other);
        preview(
                Kind.PROJECT_DETAIL,
                cells ->
                        expected.forEach(
                                e ->
                                        ConcreteOperationalReportAssertions.verify(
                                                Kind.PROJECT_DETAIL, cells, e)));
        preview(
                Kind.PROJECT_TOTAL,
                cells -> ConcreteOperationalReportAssertions.verifyProjectGroups(cells, expected));
    }

    @Test(description = "ERP-1761")
    public void concreteBillingAppearsOnceForSelectedCustomer() {
        startReferences();
        driverPair("sales");
        var reservation = saveOwnedReservation();
        saveOwnedPartialDelivery(reservation);
        var invoice = saveInvoice(capture().getLast());
        var saved = data.read(invoice);
        try (var report = new ReportCataloguePage(driver)) {
            report.open("sales-reports", "تقارير المبيعات", "تقرير المبيعات", "invoiceReport");
            report.choose("العميل", customer.name());
            String day = saved.get("transactionDate").toString().substring(0, 10);
            report.period(day, day);
            report.show("استعراض تفصيلي");
            var cells = report.cells();
            Assert.assertEquals(
                    cells.stream().filter(c -> item.name().equals(c.text())).count(), 1L);
            Assert.assertTrue(cells.stream().anyMatch(c -> customer.name().equals(c.text())));
            Assert.assertTrue(
                    cells.stream().anyMatch(c -> saved.get("code").toString().equals(c.text())));
            var row = ReportTableAssertions.row(cells, item.name(), "اسم الصنف");
            ReportTableAssertions.amount(cells, row, "الصافي", "115");
            ReportTableAssertions.total(cells, "الاجمالي العام :", "الصافي", "115");
        }
    }

    @Test(description = "ERP-1780")
    public void deliveryUsesSecondVehiclePlate() {
        startReferences();
        driverPair("control");
        var other = car;
        driverPair("selected");
        var delivery = issue("plate-check", 1);
        var carRecordDelivery = capture().getLast();
        String plate = masters.read(car).get("plateNumber").toString();
        Assert.assertNotEquals(plate, masters.read(other).get("plateNumber").toString());
        var screen = new ScreenPage(driver);
        screen.open("cars/", "السيارات");
        var row = DisplayedTableRow.findByText(driver, "الاسم", car.name());
        Assert.assertEquals(row.get("رقم السيارة"), plate);
        Assert.assertEquals(row.get("الكود"), masters.read(car).get("code").toString());
        screen.open("orders/", "استعراض الأذونات");
        screen.click(By.xpath("//label[normalize-space(.)='إذن تسليم خرسانة']"));
        var order = DisplayedTableRow.findByText(driver, "الكود", delivery.deliveryCode());
        Assert.assertEquals(order.get("نوع الحركة"), "إذن تسليم خرسانة");
        Assert.assertEquals(order.get("السيارة"), car.name());
        var linkedId = data.read(carRecordDelivery).get("carId");
        Assert.assertEquals(linkedId, car.id());
        Assert.assertNotEquals(linkedId, other.id());
        // The orders list displays the name. Resolve the plate through the delivery's car ID.
        var linked =
                new TestSupport.BasicDataFixtures.Record("Cars", linkedId, car.name(), Map.of());
        Assert.assertEquals(
                masters.read(linked).get("plateNumber").toString(), row.get("رقم السيارة"));
    }
}
