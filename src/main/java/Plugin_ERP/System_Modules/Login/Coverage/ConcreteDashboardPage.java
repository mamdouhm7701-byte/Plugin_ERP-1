/* شرح الملف: يفتح إحصائيات الخرسانة ويقرأ عناوين الأقسام والإنتاج اليومي والشهري والسائقين والخامات وموقف المشاريع. */
package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.Util.VueComponentAccess;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Source: ConcreteDashboards daily/monthly rows use transactionDate, month and quantity. Drivers
 * use arabicName, totalQuantity and totalCount. Items use arabicName, quantity and currentBalance.
 * Projects position uses arabicName, quantity and consumedQuantity after a customer is selected.
 */
public final class ConcreteDashboardPage {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final BranchProfileGuard guard = BranchProfileGuard.capture();

    public ConcreteDashboardPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
    }

    public void open() {
        guard.verify(driver);
        screen.open("concrete-dashboard", "إحصائيات الخرسانه");
        awaitLookups();
    }

    public void assertSourceSections() {
        guard.verify(driver);
        for (String title :
                List.of(
                        "معدل الاستهلاك من الخامات",
                        "الانتاج اليومي",
                        "الانتاج الشهري",
                        "السائقين",
                        "موقف المشاريع"))
            if (!driver.getPageSource().contains(title))
                throw new AssertionError("Concrete dashboard is missing source title: " + title);
        var headers =
                driver.findElements(By.cssSelector("table thead th")).stream()
                        .filter(header -> header.isDisplayed())
                        .map(header -> header.getText().replaceAll("\\s+", " ").trim())
                        .toList();
        if (headers.stream().noneMatch(header -> header.contains("الاسم"))
                || headers.stream().noneMatch(header -> header.contains("عدد الامتار"))
                || headers.stream().noneMatch(header -> header.contains("عدد الاذونات")))
            throw new AssertionError("Concrete driver table headers are unavailable");
    }

    public BigDecimal todaysProduction() {
        return dailyTotal(LocalDate.now().toString());
    }

    public BigDecimal currentMonthProduction() {
        return ConcreteDashboardRows.monthQuantity(
                rows("monthlyDataLookups"), LocalDate.now().getMonthValue());
    }

    public Map<?, ?> driver(String arabicName) {
        return ConcreteDashboardRows.named(rows("driversLookups"), arabicName);
    }

    public Map<?, ?> item(String arabicName) {
        return ConcreteDashboardRows.named(rows("itemsLookups"), arabicName);
    }

    public boolean driverVisible(String arabicName) {
        return driver(arabicName) != null;
    }

    public boolean itemVisible(String arabicName) {
        return item(arabicName) != null;
    }

    public String driverFromDate() {
        return selected("fromDate");
    }

    public String driverToDate() {
        return selected("toDate");
    }

    public void setDriverRange(String from, String to) {
        guard.verify(driver);
        execute(
                """
                const vm=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
                if(!vm||!vm.selectedItem)throw Error('Concrete dashboard range is unavailable');
                vm.$set(vm.selectedItem,'fromDate',arguments[0]);
                vm.$set(vm.selectedItem,'toDate',arguments[1]);
                return vm.getDriversData();
                """,
                from,
                to);
        awaitLookups();
    }

    public void setItemsMonth(int month) {
        guard.verify(driver);
        execute(
                """
                const vm=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
                if(!vm||!vm.selectedItem)throw Error('Concrete dashboard month is unavailable');
                vm.$set(vm.selectedItem,'month',arguments[0]);
                return vm.getItemsData();
                """,
                month);
        awaitLookups();
    }

    public List<?> projectsFor(Object customerId) {
        guard.verify(driver);
        Object value =
                execute(
                        """
                        const root=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
                        const q=[root];
                        while(q.length){const vm=q.shift();if(!vm)continue;q.push(...(erpVue.children(vm)||[]));
                          if(!Array.isArray(vm.projectsData)||typeof vm.getData!=='function')continue;
                          vm.dealer=arguments[0];
                          vm.getData();
                          return vm.projectsData;
                        }return null;
                        """,
                        customerId);
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(
                        d ->
                                execute(
                                                        """
                                                const root=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
                                                const q=[root];
                                                while(q.length){const vm=q.shift();if(!vm)continue;q.push(...(erpVue.children(vm)||[]));
                                                  if(Array.isArray(vm.projectsData)&&String(vm.dealer)===String(arguments[0]))return true;
                                                }return false;
                                                """,
                                                        customerId)
                                                instanceof Boolean ready
                                        && ready);
        Object loaded =
                execute(
                        """
                        const root=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
                        const q=[root];
                        while(q.length){const vm=q.shift();if(!vm)continue;q.push(...(erpVue.children(vm)||[]));
                          if(Array.isArray(vm.projectsData)&&String(vm.dealer)===String(arguments[0]))return vm.projectsData;
                        }return null;
                        """,
                        customerId);
        if (!(loaded instanceof List<?> rows))
            throw new IllegalStateException("Concrete project position rows are unavailable");
        screen.settled();
        return rows;
    }

    public boolean asksForCustomer() {
        return driver.getPageSource().contains("موقف المشاريع")
                && Boolean.TRUE.equals(
                        execute(
                                """
                                const root=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
                                const q=[root];
                                while(q.length){const vm=q.shift();if(!vm)continue;q.push(...(erpVue.children(vm)||[]));
                                  if(Array.isArray(vm.projectsData))return !vm.dealer && vm.projectsData.length===0;
                                }return false;
                                """));
    }

    private BigDecimal dailyTotal(String today) {
        BigDecimal total = BigDecimal.ZERO;
        for (Object row : rows("dailyDataLookups")) {
            if (!(row instanceof Map<?, ?> item)) continue;
            Object date = item.get("transactionDate");
            if (date != null && date.toString().startsWith(today) && item.get("quantity") != null)
                total = total.add(new BigDecimal(item.get("quantity").toString()));
        }
        return total;
    }

    @SuppressWarnings("unchecked")
    private List<?> rows(String field) {
        guard.verify(driver);
        Object value =
                execute(
                        """
                        const vm=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
                        const rows=vm&&vm[arguments[0]];
                        return Array.isArray(rows)?rows:[];
                        """,
                        field);
        if (!(value instanceof List<?> list))
            throw new IllegalStateException("Concrete dashboard rows are unavailable: " + field);
        return list;
    }

    private String selected(String field) {
        Object value =
                execute(
                        """
                        const vm=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
                        return vm&&vm.selectedItem?String(vm.selectedItem[arguments[0]]||''):'';
                        """,
                        field);
        return String.valueOf(value);
    }

    private Object execute(String script, Object... args) {
        return VueComponentAccess.execute(driver, script, args);
    }

    private void awaitLookups() {
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("Concrete dashboard lookups have not loaded")
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        execute(
                                                """
                                                const vm=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
                                                return Array.isArray(vm?.dailyDataLookups)
                                                  && Array.isArray(vm?.monthlyDataLookups)
                                                  && Array.isArray(vm?.driversLookups)
                                                  && Array.isArray(vm?.itemsLookups);
                                                """)));
        screen.settled();
    }
}
