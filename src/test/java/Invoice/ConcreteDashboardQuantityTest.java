/* شرح الملف: يراجع كميات إحصائيات الخرسانة بعد حجز وتسليم مملوكين: الشهر والسائق والخامة وموقف المشروع وفترة السائقين. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.BranchProfiles.BranchProfiles;
import Plugin_ERP.Business.Calculator.BranchInvoiceCalculator;
import Plugin_ERP.Business.Calculator.PolicyInvoiceLine;
import Plugin_ERP.Models.DiscountType;
import Plugin_ERP.System_Modules.Login.Coverage.ConcreteDashboardPage;
import Plugin_ERP.System_Modules.Login.Coverage.ConcreteDashboardRows;
import Plugin_ERP.System_Modules.Login.Invoice.SalesModulePage;
import Plugin_ERP.Util.VueComponentAccess;
import TestSupport.BasicDataFixtures;
import TestSupport.FixtureSession;
import io.qameta.allure.Story;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.Test;

public final class ConcreteDashboardQuantityTest extends SalesScenarioTest {
    private BasicDataFixtures masters;
    private final List<BasicDataFixtures> ownedMasters = new ArrayList<>();
    private BasicDataFixtures.Record project, car, mixer;
    private BigDecimal monthBefore;
    private String driverFrom, driverTo;
    private String captureEndpoint = "ItemTransactions-Reservations";
    private boolean prepared;

    private ConcreteDashboardPage openDashboard() {
        if (!prepared) prepareOwnedDelivery();
        var dashboard = new ConcreteDashboardPage(driver);
        dashboard.open();
        return dashboard;
    }

    @Test
    @Story("إذن التسليم المملوك يزيد إنتاج الشهر الحالي بمقدار الكمية المسلّمة")
    public void ownedDeliveryIncreasesCurrentMonthProduction() {
        sameNumber(
                openDashboard().currentMonthProduction(),
                monthBefore.add(BigDecimal.ONE).toPlainString());
    }

    @Test
    @Story("السائق المملوك يظهر بعد التسليم بعدد الأمتار والأذونات")
    public void ownedDriverAppearsWithDeliveredMetersAndOnePermit() {
        var row = openDashboard().driver(mixer.name());
        Assert.assertNotNull(row, "Owned mixer driver is missing from the dashboard");
        sameNumber(row.get("totalQuantity"), "1");
        sameNumber(row.get("totalCount"), "1");
    }

    @Test
    @Story("الصنف المملوك يظهر في استهلاك الشهر الحالي بالكمية المسلّمة ورصيد المخزن")
    public void ownedItemAppearsInCurrentMonthRawMaterialConsumption() {
        var dashboard = openDashboard();
        var row = dashboard.item(item.name());
        Assert.assertNotNull(row, "Owned concrete item is missing from raw-material consumption");
        sameNumber(row.get("quantity"), "1");
        sameNumber(row.get("currentBalance"), "999");
        int otherMonth = LocalDate.now().getMonthValue() == 1 ? 2 : 1;
        dashboard.setItemsMonth(otherMonth);
        Assert.assertFalse(dashboard.itemVisible(item.name()));
        dashboard.setItemsMonth(LocalDate.now().getMonthValue());
        Assert.assertTrue(dashboard.itemVisible(item.name()));
    }

    @Test
    @Story("اختيار العميل يعرض مشروع الحجز بالكمية المحجوزة والمستهلكة")
    public void selectedCustomerShowsOwnedProjectReservedAndConsumedQuantities() {
        var dashboard = openDashboard();
        Assert.assertTrue(dashboard.asksForCustomer());
        var row = ConcreteDashboardRows.named(dashboard.projectsFor(customer.id()), project.name());
        Assert.assertNotNull(row, "Owned project is missing from customer project position");
        sameNumber(row.get("quantity"), "2");
        sameNumber(row.get("consumedQuantity"), "1");
    }

    @Test
    @Story("تبديل العميل يخفي مشروع الحجز ثم يعيده عند إعادة اختيار العميل المملوك")
    public void otherCustomerHidesOwnedProjectThenOwnedCustomerShowsIt() {
        var dashboard = openDashboard();
        var other = otherCustomer();
        Assert.assertNull(
                ConcreteDashboardRows.named(dashboard.projectsFor(other.id()), project.name()),
                "Owned project stayed visible for another customer");
        var row = ConcreteDashboardRows.named(dashboard.projectsFor(customer.id()), project.name());
        Assert.assertNotNull(row, "Owned project did not return for the owned customer");
        sameNumber(row.get("quantity"), "2");
        sameNumber(row.get("consumedQuantity"), "1");
    }

    @Test
    @Story("فترة السائقين تستبعد التسليم خارج التاريخ ثم تعيده بعد استعادة الفترة")
    public void driverRangeOutsideDeliveryHidesOwnedDriverThenRestoredRangeShowsIt() {
        var dashboard = openDashboard();
        Assert.assertTrue(dashboard.driverVisible(mixer.name()));
        String outside = LocalDate.now().minusYears(1).toString();
        dashboard.setDriverRange(outside, outside);
        Assert.assertFalse(dashboard.driverVisible(mixer.name()));
        dashboard.setDriverRange(driverFrom, driverTo);
        Assert.assertTrue(dashboard.driverVisible(mixer.name()));
    }

    private void prepareOwnedDelivery() {
        var profile = BranchProfiles.selected().orElseThrow();
        Assert.assertEquals(profile.expected().activityType(), ActivityType.CONCRETE);
        Assert.assertTrue(
                profile.name().matches("business-[a-f0-9]{16}"),
                "Concrete dashboard quantity checks require a fresh Business run branch");
        var before = new ConcreteDashboardPage(driver);
        before.open();
        monthBefore = before.currentMonthProduction();
        driverFrom = before.driverFromDate();
        driverTo = before.driverToDate();
        masters = new BasicDataFixtures(driver);
        ownedMasters.add(masters);
        project = masters.fixture("dashboard-project", "Projects", Map.of());
        String serial = Long.toString(System.nanoTime());
        car =
                masters.fixture(
                        "dashboard-mixer",
                        "Cars",
                        Map.of(
                                "carType",
                                "Mixer",
                                "plateNumber",
                                "7" + serial.substring(7, 13),
                                "formExpireDate",
                                LocalDate.now().plusYears(1).toString(),
                                "insuranceExpireDate",
                                LocalDate.now().plusYears(1).toString()));
        mixer =
                masters.fixture(
                        "dashboard-driver",
                        "Drivers",
                        Map.of(
                                "identityNumber",
                                "2" + serial.substring(4, 13),
                                "type",
                                "MixerDriver",
                                "carId",
                                car.id()));
        item =
                data.fixture(
                        "concrete-dashboard-quantity-item",
                        "Items",
                        TestSupport.PolicyItemRecipe.create(data.itemValues(), "100", false));
        customer = data.customer();
        agent = data.agent();
        linkProject();
        allowedItems.add(item.id());
        sameNumber(data.balance(item, 1), "1000");
        var reservation = saveReservation(profile);
        saveDelivery(reservation);
        sameNumber(data.balance(item, 1), "999");
        prepared = true;
    }

    private SalesTestData.Record otherCustomer() {
        var stored = data.read(customer);
        return data.fixture(
                "dashboard-other-customer",
                "Customers",
                SalesTestData.fields(
                        "discount",
                        0,
                        "applyDiscount",
                        false,
                        "isActive",
                        true,
                        "cashSales",
                        true,
                        "creditNote",
                        true,
                        "salesDiscount",
                        true,
                        "creditSales",
                        true,
                        "salesReturn",
                        true,
                        "quotation",
                        true,
                        "isTaxable",
                        true,
                        "isOnTheFly",
                        false,
                        "isClosed",
                        false,
                        "salesOrder",
                        true,
                        "dealerType",
                        "Customer",
                        "isSameBranch",
                        true,
                        "allowanceDays",
                        0,
                        "accountId",
                        stored.get("accountId")));
    }

    private void linkProject() {
        var linked = data.read(customer);
        linked.put(
                "projects",
                List.of(
                        Map.of(
                                "projectId",
                                project.id(),
                                "arabicName",
                                project.name(),
                                "englishName",
                                project.name())));
        var session = new FixtureSession(driver);
        new SalesFixtureApi(driver, session.origin, session.branchId, session::verify)
                .call("update", "Customers", linked);
    }

    private SalesTestData.Record saveReservation(Plugin_ERP.BranchProfiles.BranchProfile profile) {
        page = new SalesModulePage(driver);
        page.slOpen("reservations/new");
        driver.navigate().refresh();
        page.slFormReady();
        profile.verify(BranchProfileReader.capture(driver, Duration.ofSeconds(30)));
        captureEndpoint = "ItemTransactions-Reservations";
        page.slCapture(marker, data.store(1).id(), item.id(), captureEndpoint);
        page.slChoose("المخزن", data.store(1).name());
        page.slChoose("العميل", customer.name());
        page.slChoose("مندوب", agent.name());
        page.slChoose(translated("project"), project.name());
        page.slNotes(marker);
        add(item, "picker");
        page.slQuantity(item.name(), "2");
        page.slWaitNet(net("2", profile));
        var reservation = saveOwned();
        Assert.assertEquals(data.read(reservation).get("projectId"), project.id());
        page.slDismiss();
        return reservation;
    }

    private void saveDelivery(SalesTestData.Record reservation) {
        page.slOpen("concrete-exchange-order/new");
        driver.navigate().refresh();
        page.slFormReady();
        captureEndpoint = "ConcreteDelivery";
        page.slCapture(marker, data.store(1).id(), item.id(), captureEndpoint);
        page.slChoose("المخزن", data.store(1).name());
        page.slChoose("العميل", customer.name());
        new WebDriverWait(driver, Duration.ofSeconds(35))
                .until(
                        org.openqa.selenium.support.ui.ExpectedConditions.elementToBeClickable(
                                org.openqa.selenium.By.cssSelector(
                                        ".modal.show tr[data-pk='"
                                                + reservation.id()
                                                + "'] button")))
                .click();
        var quantity =
                new WebDriverWait(driver, Duration.ofSeconds(35))
                        .until(
                                org.openqa.selenium.support.ui.ExpectedConditions
                                        .elementToBeClickable(
                                                org.openqa.selenium.By.xpath(
                                                        "//tr[td[contains(.,'"
                                                                + item.name()
                                                                + "')]]//input[@type='number' and not(@disabled)]")));
        quantity.sendKeys(
                org.openqa.selenium.Keys.chord(org.openqa.selenium.Keys.CONTROL, "a"),
                "1",
                org.openqa.selenium.Keys.TAB);
        page.slChoose(translated("mixerDriver"), mixer.name());
        page.slNotes(marker);
        var delivery = saveOwned();
        var stored = data.read(delivery);
        Assert.assertEquals(stored.get("mixerDriverId"), mixer.id());
        Assert.assertEquals(stored.get("projectId"), project.id());
        page.slDismiss();
    }

    private String net(String quantity, Plugin_ERP.BranchProfiles.BranchProfile profile) {
        return BranchInvoiceCalculator.calculate(
                        List.of(
                                new PolicyInvoiceLine(
                                        "concrete-dashboard",
                                        new BigDecimal(quantity),
                                        new BigDecimal("100"),
                                        BigDecimal.ZERO,
                                        DiscountType.VALUE,
                                        false)),
                        profile.expected().taxPolicy(),
                        2,
                        BranchInvoiceCalculator.TaxRounding.INVOICE)
                .getNet()
                .toPlainString();
    }

    private String translated(String key) {
        return VueComponentAccess.execute(driver, "return erpVue.root().$t(arguments[0])", key)
                .toString()
                .trim();
    }

    @Override
    protected List<SalesTestData.Record> capture() {
        return ActivityDocumentCapture.collect(data, page, marker, captureEndpoint);
    }

    private SalesTestData.Record saveOwned() {
        page.slSave(false);
        new WebDriverWait(driver, Duration.ofSeconds(45))
                .withMessage("Owned concrete document save was not confirmed")
                .until(
                        d -> {
                            data.rememberAttempts(page.slAttempts(), page.slSaves(), marker);
                            return !page.slSaves().isEmpty();
                        });
        page.slSettled();
        return capture().getLast();
    }

    @AfterClass(alwaysRun = true)
    public void cleanupDashboardMasters() {
        if (data != null) data.close();
        var failures = new ArrayList<Throwable>();
        for (var context : new ArrayList<>(ownedMasters).reversed())
            try {
                context.close();
                ownedMasters.remove(context);
            } catch (RuntimeException | AssertionError failure) {
                failures.add(failure);
            }
        if (!failures.isEmpty()) {
            var failure = new AssertionError("Concrete dashboard master cleanup did not finish");
            failures.forEach(failure::addSuppressed);
            throw failure;
        }
    }
}
