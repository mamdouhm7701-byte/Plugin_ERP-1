package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.Util.AppDatePicker;
import Plugin_ERP.Util.VueComponentAccess;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Native restaurant dashboard period controls and rendered financial/count cards. */
public final class RestaurantDashboardPage {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final BranchProfileGuard guard = BranchProfileGuard.capture();

    public RestaurantDashboardPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
    }

    private String label(String key) {
        return String.valueOf(
                VueComponentAccess.execute(driver, "return erpVue.root().$t(arguments[0]);", key));
    }

    public void open() {
        guard.verify(driver);
        screen.open("restaurant-dashboard", label("restaurantDashboard"));
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(d -> snapshot().get("loaded").equals(true));
    }

    public void range(String from, String to) {
        guard.verify(driver);
        new AppDatePicker(driver).selectRange(from, to);
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(
                        d -> {
                            var state = snapshot();
                            return state.get("from").toString().startsWith(from)
                                    && state.get("to").toString().startsWith(to);
                        });
        screen.settled();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> snapshot() {
        guard.verify(driver);
        return (Map<String, Object>)
                VueComponentAccess.execute(
                        driver,
                        """
                        const r=erpVue.root().$router.currentRoute;
                        if(r.path!=='/restaurant-dashboard')throw Error('Unexpected restaurant dashboard route');
                        const vm=r.matched.at(-1)?.instances?.default;
                        return {loaded:!!vm?.lookups?.TotalNetSales,from:vm.fromDate,to:vm.toDate,
                          total:vm.totalIvoicesCount,internal:vm.internalCount,
                          external:vm.externalCount,delivery:vm.deliveryCount};
                        """);
    }

    public String sales() {
        var card =
                By.xpath(
                        "//section[@id='mainTable']//span[contains(concat('"
                                + " ',normalize-space(@class),' '),' h2 ')][span[normalize-space(.)="
                                + ScreenPage.literal(label("totalSales") + " :")
                                + "]]");
        String text = screen.visibleElement(card).getText();
        return text.substring(text.lastIndexOf(':') + 1).trim().replace(",", "");
    }

    public String count(String kind) {
        if (!java.util.Set.of("internal", "external", "delivery").contains(kind))
            throw new IllegalArgumentException("Unknown restaurant order type");
        return screen.visibleElement(
                        By.xpath(
                                "//section[@id='mainTable']//h2[normalize-space(.)="
                                        + ScreenPage.literal(label(kind))
                                        + "]/following-sibling::p[1]"))
                .getText()
                .trim()
                .replace(",", "");
    }

    public void await(String expectedSales, String expectedCount) {
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("Restaurant dashboard differs from owned invoice totals/count")
                .until(
                        d ->
                                new BigDecimal(sales()).compareTo(new BigDecimal(expectedSales))
                                                == 0
                                        && new BigDecimal(snapshot().get("total").toString())
                                                        .compareTo(new BigDecimal(expectedCount))
                                                == 0);
    }
}
