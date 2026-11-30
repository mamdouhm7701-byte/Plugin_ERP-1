package SpecialSalesTest;

import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.Business.Calculator.BranchInvoiceCalculator;
import Plugin_ERP.Business.Calculator.PolicyInvoiceLine;
import Plugin_ERP.Models.DiscountType;
import Plugin_ERP.System_Modules.Login.Coverage.RestaurantDashboardPage;
import Plugin_ERP.System_Modules.Login.SpecialSales.RestaurantInvoicePage;
import Plugin_ERP.System_Modules.Login.SpecialSales.SpecialSalesPage;

import io.qameta.allure.Story;

import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Two completed, owned external orders provide independent dashboard amounts and count controls.
 */
public final class RestaurantDashboardContentTest extends SpecialSalesScenario {
    private boolean attempted;
    private SpecialSalesTestData.Record first, second;
    private Map<String, Object> firstStored, secondStored;
    private LocalDate day;
    private String net;

    protected SpecialSalesPage createPage() {
        return new RestaurantInvoicePage(driver);
    }

    protected boolean requiresRestaurantProfile() {
        return true;
    }

    @Override
    @BeforeMethod(alwaysRun = true)
    public void scenario(java.lang.reflect.Method method) {
        if (!attempted) super.scenario(method);
        else requirePreparedSession();
    }

    @Override
    protected SpecialSalesTestData.Record prepareDefaultItem(java.lang.reflect.Method method) {
        var values = data.itemValues();
        values.put("isAdditionalTaxable", false);
        var owned = data.fixture("dashboard-restaurant-item", "Items", values);
        Assert.assertEquals(data.read(owned).get("isAdditionalTaxable"), false);
        return owned;
    }

    private String expected(String quantity) {
        return BranchInvoiceCalculator.calculate(
                        List.of(
                                new PolicyInvoiceLine(
                                        "owned-dashboard-line",
                                        new BigDecimal(quantity),
                                        new BigDecimal("100"),
                                        BigDecimal.ZERO,
                                        DiscountType.VALUE,
                                        true)),
                        BranchProfileReader.capture(driver, Duration.ofSeconds(30)).taxPolicy(),
                        2,
                        BranchInvoiceCalculator.TaxRounding.INVOICE)
                .getNet()
                .toPlainString();
    }

    private SpecialSalesTestData.Record invoice(String quantity) {
        var payment = data.payment();
        restartPage();
        add();
        page.quantity(item.name(), quantity);
        String amount = expected(quantity);
        page.waitNet(amount);
        ((RestaurantInvoicePage) page).openPayment();
        page.addOtherPayment(payment.name(), amount);
        prepareSave();
        ((RestaurantInvoicePage) page).payAndClose();
        var record = saved();
        var stored = data.read(record);
        number(stored.get("net"), amount);
        Assert.assertEquals(stored.get("transactionChannel"), "Resturant");
        // The detail DTO does not expose the order type. Reuse the native save capture;
        // the dashboard's independent external/internal/delivery counts verify its grouping.
        Assert.assertEquals(record.values().get("restaurantInvoiceType"), "External");
        if (!Boolean.TRUE.equals(stored.get("isComplete"))) {
            var stock = data.balance(item, 1);
            new Plugin_ERP.System_Modules.Login.Coverage.KitchenOrderCompletionPage(driver)
                    .complete(
                            record.id(),
                            stored.get("code").toString(),
                            record.name(),
                            item.id(),
                            item.name(),
                            () -> ownedSource(record, data.read(record)),
                            flag -> {
                                var readback = data.read(record);
                                if (!ownedSource(record, readback)) return false;
                                var persisted = (List<?>) readback.get("lines");
                                return !persisted.isEmpty()
                                        && persisted.stream()
                                                .allMatch(
                                                        v ->
                                                                v instanceof Map<?, ?> line
                                                                        && item.id()
                                                                                .equals(
                                                                                        line.get(
                                                                                                "itemId"))
                                                                        && Boolean.TRUE.equals(
                                                                                line.get(flag)));
                            });
            new org.openqa.selenium.support.ui.WebDriverWait(driver, Duration.ofSeconds(30))
                    .until(d -> Boolean.TRUE.equals(data.read(record).get("isComplete")));
            stored = data.read(record);
            number(data.balance(item, 1), stock.toString());
        }
        Assert.assertEquals(stored.get("isComplete"), true);
        number(stored.get("net"), amount);
        number(stored.get("paid"), amount);
        return record;
    }

    private boolean ownedSource(SpecialSalesTestData.Record record, Map<String, Object> stored) {
        return stored != null
                && TestSupport.FixtureOwnership.owns(
                        "QA-SP-", java.util.Set.of(), record, stored, List.of())
                && stored.get("lines") instanceof List<?> lines
                && !lines.isEmpty()
                && lines.stream()
                        .allMatch(
                                v ->
                                        v instanceof Map<?, ?> line
                                                && item.id().equals(line.get("itemId")));
    }

    private RestaurantDashboardPage open() {
        if (second == null) {
            if (attempted)
                throw new IllegalStateException(
                        "Owned dashboard sources incomplete; inspect original failure");
            attempted = true;
            first = invoice("3");
            second = invoice("2");
            // Establish read-only baselines after all source writes have finished.
            firstStored = data.read(first);
            secondStored = data.read(second);
            day = LocalDate.parse(firstStored.get("transactionDate").toString().substring(0, 10));
            Assert.assertEquals(
                    secondStored.get("transactionDate").toString().substring(0, 10),
                    day.toString());
            net = expected("5");
        }
        var dashboard = new RestaurantDashboardPage(driver);
        dashboard.open();
        return dashboard;
    }

    private void verify(RestaurantDashboardPage dashboard, String sales, String count) {
        dashboard.await(sales, count);
        number(dashboard.sales(), sales);
        number(dashboard.count("external"), count);
        number(dashboard.count("internal"), "0");
        number(dashboard.count("delivery"), "0");
        Assert.assertEquals(data.read(first), firstStored, "Dashboard must preserve first source");
        Assert.assertEquals(
                data.read(second), secondStored, "Dashboard must preserve second source");
    }

    private void included(RestaurantDashboardPage dashboard) {
        dashboard.range(day.minusDays(1).toString(), day.plusDays(1).toString());
        verify(dashboard, net, "2");
    }

    @Test
    @Story(
            "لوحة المطعم تجمع صافي فاتورتين خارجيتين محفوظتين وتعرض نوع الطلب وعدده دون احتساب"
                    + " داخلي أو توصيل")
    public void completedExternalOrdersContributeIndependentNetAndTypeCounts() {
        included(open());
    }

    @Test
    @Story("تغيير فترة لوحة المطعم يستبعد فواتير اليوم ثم يعيد قيمها وأعدادها دون تعديل الفواتير")
    public void emptyPeriodClearsCountsAndNetAndRestoredPeriodReturnsOwnedOrders() {
        var dashboard = open();
        included(dashboard);
        dashboard.range(day.minusDays(7).toString(), day.minusDays(6).toString());
        verify(dashboard, "0", "0");
        included(dashboard);
    }
}
