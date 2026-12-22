package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.*;
import Plugin_ERP.System_Modules.Login.Invoice.SalesModulePage;
import TestSupport.*;
import java.time.LocalDate;
import java.util.*;
import org.openqa.selenium.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class ConcreteSalesReviewTest extends ConcreteOwnedReportScenario {
    private ConcreteReviewPage ui;
    private final List<BasicDataFixtures> references = new ArrayList<>();
    private String cement;
    private Object cementTypeId;
    private boolean stoppedReservation;

    @BeforeMethod(alwaysRun = true)
    public void checkScope() {
        ConcreteReviewScope.require(driver);
        ui = new ConcreteReviewPage(driver);
        cement = null;
        cementTypeId = null;
    }

    private BasicDataFixtures masters() {
        var owner = new BasicDataFixtures(driver);
        owner.beginScenario();
        references.add(owner);
        return owner;
    }

    @Override
    @AfterClass(alwaysRun = true)
    public void retrySalesCleanup() {
        super.retrySalesCleanup();
        for (var owner : references.reversed()) owner.close();
    }

    private void form(String route) {
        page = new SalesModulePage(driver);
        page.slOpen(route);
        page.slFormReady();
        ConcreteReviewScope.require(driver);
    }

    @Test(description = "ERP-1755")
    public void ordinaryAndConcreteInvoiceHaveDifferentSources() {
        form("invoice/new");
        Assert.assertTrue(ui.hasColumn("الكمية"));
        Assert.assertFalse(ui.hasColumn("نوع الأسمنت"));
        Assert.assertFalse(ui.visible(ui.button(ConcreteBlockSystemPage.DELIVERY_BUTTON)));
        form("concrete-sales-invoice/new");
        Assert.assertTrue(ui.hasColumn("نوع الأسمنت"));
        Assert.assertTrue(ui.visible(ui.button(ConcreteBlockSystemPage.DELIVERY_BUTTON)));
    }

    @Test(description = "ERP-1756")
    public void stoppedReservationFilterAndReset() {
        stoppedReservation = true;
        SalesTestData.Record stopped;
        try {
            stopped = saveOwnedReservation("stopped", "2");
        } finally {
            stoppedReservation = false;
        }
        var active = saveOwnedReservation("active", "3");
        page.slListScope(customer.name());
        ui.orderType("الحجوزات");
        var both = Set.of(stopped.id(), active.id());
        page.slWaitListIds(both);
        String code = data.read(stopped).get("code").toString();
        String other = data.read(active).get("code").toString();
        ui.requireStopped(code, true);
        page.slListText("filteredCode", code);
        page.slWaitListIds(Set.of(stopped.id()));
        ui.requireStopped(code, true);
        page.slListText("filteredCode", "");
        page.slWaitListIds(both);
        ui.requireStopped(code, true);
        ui.requireStopped(other, false);
    }

    @Test(description = "ERP-1757, ERP-1774")
    public void quotationKeepsEachListedCementAfterQuantityChange() {
        var owner = masters();
        var a = owner.fixture("cement-a", "CementTypes", Map.of());
        var b = owner.fixture("cement-b", "CementTypes", Map.of());
        ui.open("cementTypes", "نوع الأسمنت");
        for (var record : List.of(a, b)) {
            var row = Plugin_ERP.Util.DisplayedTableRow.findByText(driver, "الاسم", record.name());
            Assert.assertEquals(row.get("الكود"), owner.read(record).get("code").toString());
        }
        var first = ownItem(1);
        var second = ownItem(2);
        customer = data.customer();
        form("quotation/new");
        page.slChoose("المخزن", data.store(1).name());
        page.slChoose("العميل", customer.name());
        add(first, "picker");
        ui.selectCement(first.name(), a.name());
        add(second, "picker");
        ui.selectCement(second.name(), b.name());
        page.slQuantity(second.name(), "3");
        sameNumber(page.slLineValues(second.name()).get("الكمية"), "3");
        Assert.assertEquals(ui.cement(first.name()), a.name());
        Assert.assertEquals(ui.cement(second.name()), b.name());
    }

    @Test(description = "ERP-1760")
    public void dashboardDayChangeExcludesThePreviousDay() {
        var today = LocalDate.now();
        var other = today.getDayOfYear() == 1 ? today.plusDays(1) : today.minusDays(1);
        var dashboard = new TransactionDashboardPage(driver);
        dashboard.open(TransactionDashboardPage.Dashboard.SALES);
        ui.customPeriod();

        Assert.assertTrue(
                Plugin_ERP.Util.AppDatePicker.hasRange(driver),
                "ERP-1760: dashboard has no visible period selector");
        var baseline = new HashMap<LocalDate, java.math.BigDecimal>();
        for (var day : List.of(other, today)) {
            ui.dashboardDay(day);
            ui.settled();
            baseline.put(
                    day,
                    Plugin_ERP.Util.DecimalAmountComparison.decimal(
                            dashboard.amount("totalSales")));
        }
        var seeds = new SalesSeedInvoices(data);
        var a = seeds.forList(1, "Sales", other.toString(), "1", "0");
        var b = seeds.forList(2, "Sales", today.toString(), "3", "0");
        Assert.assertNotEquals(a.id(), b.id());
        var netByDay =
                Map.of(
                        other,
                        number(data.read(a).get("net")),
                        today,
                        number(data.read(b).get("net")));
        Assert.assertEquals(netByDay.get(other).compareTo(new java.math.BigDecimal("115")), 0);
        Assert.assertEquals(netByDay.get(today).compareTo(new java.math.BigDecimal("345")), 0);
        dashboard.open(TransactionDashboardPage.Dashboard.SALES);
        ui.customPeriod();
        for (var day : List.of(other, today, other)) {
            ui.dashboardDay(day);
            String expected = baseline.get(day).add(netByDay.get(day)).toPlainString();
            dashboard.awaitAmount("totalSales", expected);
            DecimalAmountAssertions.amount(dashboard.amount("totalSales"), expected);
        }
    }

    @Test(description = "ERP-1777")
    public void ordinaryExchangeDoesNotImportReservationLines() {
        var reservation = saveOwnedReservation();
        var ordinary = ownItem(2);
        var store = new Plugin_ERP.System_Modules.Login.StoreModel.StoreModulePage(driver);
        store.smOpen("exchange-order/new");
        store.smChoose("المخزن", data.store(1).name());
        store.smChoose("نوع البند", "العملاء");
        store.smChoose("العملاء", customer.name());
        store.smAddPicker(ordinary.name());
        store.smQuantity(ordinary.name(), "1");
        Assert.assertTrue(driver.getCurrentUrl().endsWith("#/exchange-order/new"));
        Assert.assertFalse(ui.visible(ui.button("الحجوزات")));
        Assert.assertEquals(store.smLineCount(ordinary.name()), 1);
        Assert.assertEquals(store.smLineCount(item.name()), 0);
        Assert.assertEquals(firstLine(data.read(reservation)).get("itemId"), item.id());
        sameNumber(data.balance(item, 1), "1000");
    }

    @Test(description = "ERP-1782")
    public void warehouseFilterSeparatesDeliveryFromOrdinaryIssue() {
        var reservation = saveOwnedReservation();
        saveOwnedPartialDelivery(reservation);
        var delivery = capture().getLast();
        var code = data.read(delivery).get("code").toString();
        StoreTest.InventoryPostingDocuments.withOwned(
                driver,
                "EXCHANGE",
                issue -> {
                    String issueCode = issue.read().get().get("code").toString();
                    ui.open("orders/", "استعراض الأذونات");
                    ui.orderType("إذن تسليم خرسانة");
                    ui.verifyOrderType(code, "إذن تسليم خرسانة", "إذن صرف");
                    ui.orderType("إذن صرف");
                    ui.verifyOrderType(issueCode, "إذن صرف", "إذن تسليم خرسانة");
                });
    }

    @Test(description = "ERP-1765")
    public void reservationDatesRemainStableAcrossFreshPageContexts() {
        var date = LocalDate.now();
        var initial = readDates(driver, date);
        var profile = Plugin_ERP.BranchProfiles.BranchProfiles.selected().orElseThrow();
        var other =
                Plugin_ERP.Util.BrowserSessionHealth.decorate(
                        new Plugin_ERP.Drivers.Chrome().createDriver());
        try {
            other.get(
                    Plugin_ERP.Util.PropertyReader.getApplicationUrl().replaceAll("/+$", "")
                            + "/#/login");
            var login = new Plugin_ERP.System_Modules.Login.Login.LoginPage(other);
            login.Login(
                    Plugin_ERP.Util.PropertyReader.getValidUsername(),
                    Plugin_ERP.Util.PropertyReader.getValidPassword());
            login.AssertLoginPageTitle();
            Plugin_ERP.BranchProfiles.BranchSessionSelector.select(other, profile);
            ConcreteReviewScope.require(other);
            Assert.assertEquals(LocalDate.now(), date, "Sessions crossed midnight");
            Assert.assertEquals(
                    readDates(other, date), initial, "Initial reservation dates changed");
        } finally {
            other.quit();
        }
    }

    private List<String> readDates(WebDriver browser, LocalDate date) {
        var reservation = new SalesModulePage(browser);
        reservation.slOpen("reservations/new");
        reservation.slFormReady();
        reservation.slSettled();
        ConcreteReviewScope.require(browser);
        var controls = new ConcreteReviewPage(browser);
        var dates = controls.reservationDates();
        controls.chooseReservationDay(date);
        return dates;
    }

    @Override
    protected void configureReservationItem(Map<String, Object> values) {
        if (cementTypeId != null) values.put("cementTypeId", cementTypeId);
    }

    @Override
    protected void configureReservationLine() {
        if (stoppedReservation) ui.stopCurrentReservation();
        if (cement != null) {
            Assert.assertEquals(
                    data.read(item).get("cementTypeId"), cementTypeId, "Item cement link");
            page.slSettled();
            ui.awaitReservationCement(item.name(), cement);
        }
    }

    private SalesTestData.Record cementReservation() {
        var type = masters().fixture("delivery-cement", "CementTypes", Map.of());
        cement = type.name();
        cementTypeId = type.id();
        return saveOwnedReservation("delivery-item", "5");
    }

    @Test(description = "ERP-1766")
    public void partialDeliveryKeepsOriginalAndConsumedQuantitiesSeparate() {
        var reservation = cementReservation();
        saveOwnedDelivery(reservation, "2");
        prepareOwnedDelivery(reservation, "3");
        var row = page.slLineValues(item.name());
        sameNumber(row.get("اصل الكمية"), "5");
        sameNumber(row.get("الكمية المنصرفة"), "2");
        sameNumber(row.get("الكمية"), "3");
        Assert.assertEquals(ui.cement(item.name()), cement);
        sameNumber(data.balance(item, 1), "998");
    }

    @Test(description = "ERP-1763")
    public void invoiceTakesOneLineFromSelectedDelivery() {
        var reservation = cementReservation();
        saveOwnedDelivery(reservation, "3");
        var delivery = capture().getLast();
        openBilling("concrete-sales-invoice/new");
        ConcreteInvoiceControls.selectOwnedDelivery(driver, page, delivery, item);
        assertBilling("3");
        Assert.assertEquals(ui.cement(item.name()), cement);
    }

    private void openBilling(String route) {
        form(route);
        page.slChoose("المخزن", data.store(1).name());
        page.slChoose("العميل", customer.name());
        page.slChoose("مندوب", agent.name());
    }

    private void assertBilling(String quantity) {
        var doc = page.slDocument();
        Assert.assertEquals(doc.get("dealerId"), customer.id());
        Assert.assertEquals(((List<?>) doc.get("lines")).size(), 1);
        Assert.assertEquals(firstLine(doc).get("itemId"), item.id());
        sameNumber(firstLine(doc).get("quantity"), quantity);
        Assert.assertEquals(page.slLineCount(item.name()), 1);
        sameNumber(page.slLineValues(item.name()).get("الكمية"), quantity);
    }

    @Test(description = "ERP-1764")
    public void cancellingUnderReviewPickerDoesNotRetainFirstDelivery() {
        var first = saveOwnedReservation("first-delivery", "2");
        saveOwnedDelivery(first, "1");
        var excluded = item;
        var second = saveOwnedReservation("second-delivery", "3");
        saveOwnedDelivery(second, "2");
        var delivery = capture().getLast();
        openBilling("concrete-under-review/new");
        page.slButton(ConcreteBlockSystemPage.DELIVERY_BUTTON);
        for (var owned : List.of(excluded, item))
            ui.visibleElement(
                    By.xpath(
                            "//div[contains(@class,'modal') and"
                                    + " contains(@class,'show')]//tr[td[contains(.,"
                                    + ScreenPage.literal(owned.name())
                                    + " )]]"));
        ui.closeModal();
        Assert.assertTrue(((List<?>) page.slDocument().get("lines")).isEmpty());
        ConcreteInvoiceControls.selectOwnedDelivery(driver, page, delivery, item);
        assertBilling("2");
        Assert.assertEquals(page.slLineCount(excluded.name()), 0);
    }

    @Test(description = "ERP-1772")
    public void analyticalRouteDoesNotRetainOperationalReport() {
        for (boolean analytical : new boolean[] {true, false, true}) {
            String route = analytical ? "analytical-concrete-reports" : "concrete-reports";
            ui.open(route, "تقارير الخرسانة");
            Assert.assertTrue(driver.getCurrentUrl().endsWith("#/" + route));
            ui.visibleElement(
                    By.xpath(
                            "//*[contains(@class,'breadcrumb-item') and normalize-space(.)="
                                    + ScreenPage.literal(
                                            analytical ? "التقارير التحليلية" : "التقارير")
                                    + "]"));
            Assert.assertEquals(ui.visible(By.cssSelector("li.nav-item-report")), !analytical);
        }
    }
}
