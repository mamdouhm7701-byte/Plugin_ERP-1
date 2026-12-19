/* شرح الملف: يفتح إحصائيات الفروع ويقرأ صفوف الأصناف والمناديب من استجابة الشاشة بعد اكتمال التحميل. */
package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.Util.VueComponentAccess;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Source: BranchesDashboard maps itemsTotalSales and agentsTotalSalesAndReciepts. */
public final class BranchesDashboardPage {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final BranchProfileGuard guard = BranchProfileGuard.capture();

    public BranchesDashboardPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
    }

    public void open() {
        guard.verify(driver);
        screen.open("branches-dashboard", "إحصائيات الفروع");
        awaitLookups();
    }

    public void filterCurrentBranch(String branchName) {
        guard.verify(driver);
        screen.choose(translated("branches"), branchName);
        awaitLookups();
    }

    public List<Map<String, Object>> itemSales() {
        return series("itemsTotalSales");
    }

    public List<Map<String, Object>> agentSales() {
        return series("agentsTotalSalesAndReciepts");
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> series(String key) {
        return new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("Branches dashboard response missing " + key)
                .until(
                        d -> {
                            Object rows = lookups().get(key);
                            return rows instanceof List<?>
                                    ? (List<Map<String, Object>>) rows
                                    : null;
                        });
    }

    public boolean emptyItemsVisible() {
        return screen.visible(screen.button(translated("thereIsNoStatistics")))
                || driver.getPageSource().contains(translated("thereIsNoStatistics"));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> lookups() {
        guard.verify(driver);
        Object value =
                VueComponentAccess.execute(
                        driver,
                        """
                        const vm=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
                        return vm?.lookups||null;
                        """);
        if (!(value instanceof Map<?, ?> lookups))
            throw new IllegalStateException("Branches dashboard lookups are unavailable");
        return (Map<String, Object>) lookups;
    }

    private void awaitLookups() {
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("Branches dashboard response has not populated its chart series")
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        VueComponentAccess.execute(
                                                d,
                                                """
                                                const vm=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
                                                return Array.isArray(vm?.lookups?.itemsTotalSales)
                                                  && Array.isArray(vm?.lookups?.agentsTotalSalesAndReciepts);
                                                """)));
        screen.settled();
    }

    private String translated(String key) {
        Object value =
                VueComponentAccess.execute(driver, "return erpVue.root().$t(arguments[0]);", key);
        if (!(value instanceof String label) || label.isBlank())
            throw new IllegalStateException("Missing branches dashboard label: " + key);
        return label;
    }
}
