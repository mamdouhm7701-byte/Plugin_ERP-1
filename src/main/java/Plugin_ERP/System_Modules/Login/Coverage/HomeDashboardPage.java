package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.Util.PropertyReader;
import Plugin_ERP.Util.VueComponentAccess;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Reads the native home cards in either source-verified home layout. */
public final class HomeDashboardPage {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final BranchProfileGuard guard = BranchProfileGuard.capture();

    public HomeDashboardPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
    }

    public void open() {
        guard.verify(driver);
        driver.get(PropertyReader.getApplicationUrl().replaceAll("/+$", "") + "/#/");
        awaitLoaded();
    }

    private void awaitLoaded() {
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        VueComponentAccess.execute(
                                                driver,
                                                """
                                                const r=erpVue.root()?.$router?.currentRoute;
                                                if(r?.path!=='/')return false;
                                                const q=[r.matched.at(-1)?.instances?.default];
                                                while(q.length){const vm=q.shift();if(!vm)continue;q.push(...(erpVue.children(vm)||[]));
                                                  if(vm.lookups?.totalNetSales && Object.hasOwn(vm.lookups.totalNetSales,'totalNet'))return true;}
                                                return false;
                                                """)));
        screen.settled();
    }

    public void reload() {
        guard.verify(driver);
        driver.navigate().refresh();
        awaitLoaded();
        guard.verify(driver);
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> snapshot() {
        guard.verify(driver);
        return (Map<String, Object>)
                VueComponentAccess.execute(
                        driver,
                        """
                        const r=erpVue.root().$router.currentRoute;
                        if(r.path!=='/')throw Error('Unexpected home route');
                        const q=[r.matched.at(-1)?.instances?.default];
                        while(q.length){const vm=q.shift();if(!vm)continue;q.push(...(erpVue.children(vm)||[]));
                          if(!vm.lookups?.totalNetSales)continue;
                          const requests=performance.getEntriesByType('resource').filter(e=>
                            new URL(e.name,location.origin).pathname.toLowerCase().endsWith('/maindashboard/data'))
                            .map(e=>{const u=new URL(e.name,location.origin);return {
                              from:u.searchParams.get('fromDate'),to:u.searchParams.get('toDate')};});
                          return {range:vm.selectedItem.rangeOptions,from:vm.fromDate,to:vm.toDate,
                            sales:vm.lookups.totalNetSales.totalNet,requests};
                        }throw Error('Home financial view is not loaded');
                        """);
    }

    public String amount(String kind) {
        guard.verify(driver);
        By card;
        if (kind.equals("sales")) card = By.cssSelector("#mainTable .home-card-sales__value");
        else {
            String key =
                    switch (kind) {
                        case "purchase" -> "purchase";
                        case "collections" -> "customersNotice";
                        case "payments" -> "suppliersNotice";
                        default -> throw new IllegalArgumentException("Unknown home card");
                    };
            String label =
                    String.valueOf(
                            VueComponentAccess.execute(
                                    driver, "return erpVue.root().$t(arguments[0]);", key));
            card =
                    By.xpath(
                            "//*[@id='mainTable']//*[contains(concat(' ',normalize-space(@class),'"
                                    + " '),' home-stat ')][.//span[contains(@class,'home-stat__label')"
                                    + " and normalize-space(.)="
                                    + ScreenPage.literal(label.trim())
                                    + "]]//*[contains(@class,'home-stat__value')]");
        }
        return screen.visibleElement(card).getText().replace("\uE900", "").replace(",", "").trim();
    }

    public void await(String kind, String expected) {
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage(
                        () ->
                                "Home card differs from independent amount: "
                                        + kind
                                        + ", expected="
                                        + expected
                                        + ", actual="
                                        + amount(kind))
                .until(d -> new BigDecimal(amount(kind)).compareTo(new BigDecimal(expected)) == 0);
    }
}
