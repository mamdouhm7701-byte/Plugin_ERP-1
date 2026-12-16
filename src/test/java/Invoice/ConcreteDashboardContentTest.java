/* شرح الملف: يراجع إحصائيات الخرسانة على فرع خرسانة موثّق: عناوين المصدر وأعمدة السائقين، وزيادة الإنتاج اليومي بعد إذن تسليم مملوك. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.BranchProfiles.BranchProfiles;
import Plugin_ERP.Business.Calculator.BranchInvoiceCalculator;
import Plugin_ERP.Business.Calculator.PolicyInvoiceLine;
import Plugin_ERP.Models.DiscountType;
import Plugin_ERP.System_Modules.Login.Coverage.ConcreteDashboardPage;
import Plugin_ERP.System_Modules.Login.Invoice.SalesModulePage;
import io.qameta.allure.Story;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class ConcreteDashboardContentTest extends SalesScenarioTest {
    private BigDecimal productionBefore;
    private boolean prepared;

    private ConcreteDashboardPage openDashboard() {
        if (!prepared) {
            var profile = BranchProfiles.selected().orElseThrow();
            Assert.assertEquals(profile.expected().activityType(), ActivityType.CONCRETE);
            var before = new ConcreteDashboardPage(driver);
            before.open();
            productionBefore = before.todaysProduction();
            deliverOwnedQuantity();
            prepared = true;
        }
        var dashboard = new ConcreteDashboardPage(driver);
        dashboard.open();
        return dashboard;
    }

    @Test
    @Story("إحصائيات الخرسانة تعرض عناوين المصدر وأعمدة جدول السائقين")
    public void dashboardShowsSourceTitlesAndDriverColumns() {
        openDashboard().assertSourceSections();
    }

    @Test
    @Story("إذن تسليم خرسانة مملوك يزيد إنتاج اليوم بمقدار الكمية المسلّمة")
    public void ownedDeliveryIncreasesTodaysDailyProduction() {
        var dashboard = openDashboard();
        sameNumber(
                dashboard.todaysProduction(), productionBefore.add(BigDecimal.ONE).toPlainString());
    }

    private void deliverOwnedQuantity() {
        var profile = BranchProfiles.selected().orElseThrow();
        item =
                data.fixture(
                        "concrete-dashboard-item",
                        "Items",
                        TestSupport.PolicyItemRecipe.create(data.itemValues(), "100", false));
        customer = data.customer();
        agent = data.agent();
        allowedItems.add(item.id());
        sameNumber(data.balance(item, 1), "1000");
        page = new SalesModulePage(driver);
        page.slOpen("reservations/new");
        driver.navigate().refresh();
        page.slFormReady();
        profile.verify(BranchProfileReader.capture(driver, Duration.ofSeconds(30)));
        page.slCapture(marker, data.store(1).id(), item.id(), "ItemTransactions-Reservations");
        page.slChoose("المخزن", data.store(1).name());
        page.slChoose("العميل", customer.name());
        add(item, "picker");
        page.slQuantity(item.name(), "2");
        var reservationNet =
                BranchInvoiceCalculator.calculate(
                                List.of(
                                        new PolicyInvoiceLine(
                                                "reservation",
                                                new BigDecimal("2"),
                                                new BigDecimal("100"),
                                                BigDecimal.ZERO,
                                                DiscountType.VALUE,
                                                false)),
                                profile.expected().taxPolicy(),
                                2,
                                BranchInvoiceCalculator.TaxRounding.INVOICE)
                        .getNet()
                        .toPlainString();
        page.slWaitNet(reservationNet);
        var reservation = saveOwned();
        page.slDismiss();
        page.slOpen("concrete-exchange-order/new");
        driver.navigate().refresh();
        page.slFormReady();
        page.slCapture(marker, data.store(1).id(), item.id(), "ConcreteDelivery");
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
        page.slNotes(marker);
        saveOwned();
        sameNumber(data.balance(item, 1), "999");
        page.slDismiss();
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
}
