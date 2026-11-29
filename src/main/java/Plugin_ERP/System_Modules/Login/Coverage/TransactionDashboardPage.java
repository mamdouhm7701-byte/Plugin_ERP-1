package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.Util.DecimalAmountComparison;
import Plugin_ERP.Util.VueComponentAccess;

import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/** Reads the rendered financial cards used by the sales and purchase dashboards. */
public final class TransactionDashboardPage {
    public enum Dashboard {
        SALES("sales-dashboard", "إحصائيات المبيعات", "SalesTotalNet"),
        PURCHASES("purchase-dashboard", "إحصائيات المشتريات", "PurchTotalNet");
        private final String route, title, loadedKey;

        Dashboard(String route, String title, String loadedKey) {
            this.route = route;
            this.title = title;
            this.loadedKey = loadedKey;
        }
    }

    private final WebDriver driver;
    private final BranchProfileGuard guard = BranchProfileGuard.capture();

    public TransactionDashboardPage(WebDriver driver) {
        this.driver = driver;
    }

    public void open(Dashboard dashboard) {
        guard.verify(driver);
        new ScreenPage(driver).open(dashboard.route, dashboard.title);
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("Dashboard response has not populated its financial cards")
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        VueComponentAccess.execute(
                                                d,
                                                """
                                                const vm=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
                                                return !!vm?.lookups && Object.hasOwn(vm.lookups,arguments[0]);
                                                """,
                                                dashboard.loadedKey)));
    }

    private By card(String labelKey) {
        String title =
                String.valueOf(
                        VueComponentAccess.execute(
                                driver, "return erpVue.root().$t(arguments[0]);", labelKey));
        return By.xpath(
                "//section[@id='mainTable']//h3[normalize-space(.)="
                        + ScreenPage.literal(title)
                        + "]/following-sibling::p[1]");
    }

    public String amount(String labelKey) {
        guard.verify(driver);
        return new ScreenPage(driver).visibleElement(card(labelKey)).getText().trim();
    }

    public void awaitAmount(String labelKey, String expected) {
        By locator = card(labelKey);
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .ignoring(StaleElementReferenceException.class)
                .withMessage("Dashboard card differs from independent expected amount: " + labelKey)
                .until(
                        d -> {
                            guard.verify(d);
                            var cards =
                                    d.findElements(locator).stream()
                                            .filter(e -> e.isDisplayed())
                                            .toList();
                            if (cards.size() != 1 || cards.getFirst().getText().isBlank())
                                return false;
                            try {
                                return DecimalAmountComparison.matches(
                                        cards.getFirst().getText().trim(), expected);
                            } catch (NumberFormatException invalid) {
                                Plugin_ERP.Bots.LogUtils.debug(
                                        "Waiting for numeric dashboard card: " + labelKey);
                                return false;
                            }
                        });
    }
}
